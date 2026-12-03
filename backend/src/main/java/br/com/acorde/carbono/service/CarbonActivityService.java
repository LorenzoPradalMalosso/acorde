package br.com.acorde.carbono.service;

import br.com.acorde.carbono.dto.ActivityRequest;
import br.com.acorde.carbono.dto.ActivityRevisionRequest;
import br.com.acorde.carbono.dto.ActivityResponse;
import br.com.acorde.carbono.dto.CalculationResponse;
import br.com.acorde.carbono.dto.Transport;
import br.com.acorde.calculos.EmissionCalculation;
import br.com.acorde.fatores.repository.FactorRepository;
import br.com.acorde.organizacoes.model.MemberRole;
import br.com.acorde.organizacoes.repository.OrganizationMemberRepository;
import br.com.acorde.platform.errors.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CarbonActivityService {
    private static final String ACTIVITY_ROWS = """
            SELECT a.id, a.membro_id, a.categoria, a.periodo_inicio, a.periodo_fim, a.quantidade, a.unidade,
                   a.estado, a.justificativa_pendencia, r.revisao, r.resultado_kg_co2e, r.vigente,
                   COALESCE(e.regiao_rede, d.regiao) AS regiao, d.modalidade, d.combustivel,
                   d.distancia_ida_volta_km, d.dias_viagens, d.ocupacao, COALESCE(f.sintetico, FALSE) AS sintetico
            FROM atividades_emissoras a
            LEFT JOIN dados_energia e ON e.atividade_id = a.id
            LEFT JOIN dados_deslocamento d ON d.atividade_id = a.id
            LEFT JOIN registros_emissao r ON r.atividade_id = a.id
                AND r.revisao = (SELECT MAX(ultima.revisao) FROM registros_emissao ultima WHERE ultima.atividade_id = a.id)
            LEFT JOIN fatores_emissao f ON f.id = r.fator_id
            """;

    private final JdbcTemplate jdbc;
    private final FactorRepository factors;
    private final OrganizationMemberRepository members;

    public CarbonActivityService(JdbcTemplate jdbc, FactorRepository factors, OrganizationMemberRepository members) {
        this.jdbc = jdbc;
        this.factors = factors;
        this.members = members;
    }

    @Transactional
    public ActivityResponse registerEnergy(ActivityRequest request, Jwt jwt) {
        requireRole(jwt, MemberRole.GESTOR);
        validatePeriod(request);
        if (request.consumptionKwh() == null || request.consumptionKwh().signum() <= 0
                || request.mode() != null || request.roundTripDistanceKm() != null || request.commutingDays() != null
                || request.fuel() != null || request.occupancy() != null) {
            throw invalid("Energia exige consumo positivo em kWh e não aceita campos de deslocamento");
        }
        String region = activityRegion(request.region());
        return persist("ENERGIA_ELETRICA", new CalculationInput(request.consumptionKwh(), "kWh", region, null, null,
                        null, null, null, request.periodStart(), request.periodEnd()), request.idempotencyKey(), jwt, request.factorId(),
                activityId -> jdbc.update("INSERT INTO dados_energia(atividade_id, consumo_kwh, regiao_rede, fator_selecionado_id) VALUES (?, ?, ?, ?)",
                        activityId, request.consumptionKwh(), region, request.factorId()));
    }

    @Transactional
    public ActivityResponse registerCommute(ActivityRequest request, Jwt jwt) {
        requireRole(jwt, MemberRole.COLABORADOR);
        validatePeriod(request);
        if (request.factorId() != null || request.mode() == null || request.mode().isBlank() || request.roundTripDistanceKm() == null
                || request.commutingDays() == null || request.consumptionKwh() != null) {
            throw invalid("Deslocamento exige modalidade, distância de ida e volta e dias com viagem");
        }
        String mode = Transport.code(request.mode());
        String fuel = Transport.code(request.fuel());
        validateTransport(mode, fuel);
        String region = activityRegion(request.region());
        BigDecimal quantity = commuteQuantity(request.roundTripDistanceKm(), request.commutingDays());
        return persist("DESLOCAMENTO", new CalculationInput(quantity, "passageiro-km", region, mode, fuel,
                        request.occupancy(), request.roundTripDistanceKm(), request.commutingDays(),
                        request.periodStart(), request.periodEnd()), request.idempotencyKey(), jwt, null,
                activityId -> jdbc.update("""
                        INSERT INTO dados_deslocamento(atividade_id, modalidade, regiao, distancia_ida_volta_km,
                                                       dias_viagens, ocupacao, combustivel)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """, activityId, mode, region, request.roundTripDistanceKm(), request.commutingDays(),
                        request.occupancy(), fuel));
    }

    private ActivityResponse persist(String category, CalculationInput input, UUID idempotencyKey,
                                     Jwt jwt, UUID selectedFactor, Consumer<UUID> saveDetails) {
        UUID organizationId = claimUuid(jwt, "organization_id");
        UUID memberId = claimUuid(jwt, "member_id");
        UUID existing = jdbc.query("""
                SELECT id FROM atividades_emissoras WHERE organizacao_id = ? AND membro_id = ? AND chave_idempotencia = ?
                """, rs -> rs.next() ? rs.getObject(1, UUID.class) : null, organizationId, memberId, idempotencyKey);
        if (existing != null) return find(existing, organizationId, jwt);

        if (selectedFactor != null && factors.selectedEnergy(selectedFactor, input.region(), input.start(), input.end()).isEmpty()) {
            throw invalid("Fator indisponível ou incompatível com a rede e o período");
        }

        UUID activityId = UUID.randomUUID();
        EmissionCalculation calculation = evaluate(category, input, selectedFactor);
        int inserted = jdbc.update("""
                INSERT INTO atividades_emissoras(id, organizacao_id, membro_id, categoria, periodo_inicio, periodo_fim,
                    quantidade, unidade, estado, justificativa_pendencia, chave_idempotencia)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (organizacao_id, membro_id, chave_idempotencia) DO NOTHING
                """, activityId, organizationId, memberId, category, input.start(), input.end(),
                input.quantity(), input.unit(), calculation.state(), calculation.reason(), idempotencyKey);
        if (inserted == 0) {
            UUID concurrentDuplicate = jdbc.query("""
                    SELECT id FROM atividades_emissoras
                    WHERE organizacao_id = ? AND membro_id = ? AND chave_idempotencia = ?
                    """, rs -> rs.next() ? rs.getObject(1, UUID.class) : null,
                    organizationId, memberId, idempotencyKey);
            return find(concurrentDuplicate, organizationId, jwt);
        }
        saveDetails.accept(activityId);
        insertCalculation(activityId, organizationId, 1, input, calculation);
        return find(activityId, organizationId, jwt);
    }

    private void insertCalculation(UUID activityId, UUID organizationId, int revision, CalculationInput input,
                                   EmissionCalculation calculation) {
        Map<String, Object> factor = calculation.factor() == null ? Map.of() : calculation.factor();
        jdbc.update("""
                INSERT INTO registros_emissao(id, atividade_id, organizacao_id, revisao, fator_id,
                    fator_valor_aplicado, fator_fonte_aplicada, fator_versao_aplicada, fator_escopo_aplicado,
                    fator_regiao_aplicada, fator_premissas_aplicadas, fator_unidade_aplicada,
                    unidade_atividade_aplicada, quantidade_aplicada, periodo_inicio_aplicado, periodo_fim_aplicado,
                    regiao_aplicada, resultado_kg_co2e, unidade_resultado,
                    estado, vigente, justificativa, modalidade_aplicada, combustivel_aplicado,
                    ocupacao_aplicada, quantidade_fator_aplicada, distancia_ida_volta_aplicada, dias_viagens_aplicados)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), activityId, organizationId, revision,
                factor.get("id"), factor.get("valor"), factor.get("fonte"), factor.get("versao"), factor.get("escopo"),
                factor.get("regiao"), factor.get("premissas"), factor.get("unidade_atividade"),
                input.unit(), input.quantity(), input.start(), input.end(), Objects.toString(input.region(), ""),
                calculation.result(), factor.get("unidade_resultado"), calculation.state(), calculation.factor() != null,
                calculation.reason(), input.mode(), input.fuel(), input.occupancy(), calculation.appliedQuantity(),
                input.distance(), input.days());
    }

    private EmissionCalculation evaluate(String category, CalculationInput input, UUID selectedFactor) {
        if ("DESLOCAMENTO".equals(category) && !Transport.isMode(input.mode())) {
            return new EmissionCalculation(null, null, null, "Informe uma modalidade de transporte suportada.");
        }
        var catalog = selectedFactor == null ? factors.findForCalculation(category, expectedScope(category), input.region(), input.mode())
                : factors.selectedEnergy(selectedFactor, input.region(), input.start(), input.end());
        return EmissionCalculation.evaluate(catalog, input.region(), input.mode(), null,
                input.occupancy(), input.quantity(), input.start(), input.end());
    }

    private static String expectedScope(String category) {
        return switch (category) {
            case "ENERGIA_ELETRICA" -> "ESCOPO_2";
            case "DESLOCAMENTO" -> "ESCOPO_3";
            default -> "ESCOPO_NAO_DEFINIDO";
        };
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> list(Jwt jwt) {
        UUID organization = claimUuid(jwt, "organization_id");
        UUID member = claimUuid(jwt, "member_id");
        boolean manager = "GESTOR".equals(jwt.getClaimAsString("role"));
        return jdbc.query(ACTIVITY_ROWS + """
                WHERE a.organizacao_id = ? AND a.excluido_em IS NULL AND (? = TRUE OR a.membro_id = ?)
                ORDER BY a.periodo_inicio DESC, a.criado_em DESC
                """, mapper(member, manager), organization, manager, member);
    }

    @Transactional(readOnly = true)
    public ActivityResponse find(UUID activityId, Jwt jwt) {
        return find(activityId, claimUuid(jwt, "organization_id"), jwt);
    }

    @Transactional
    public void delete(UUID activityId, Jwt jwt) {
        UUID organizationId = claimUuid(jwt, "organization_id");
        UUID memberId = claimUuid(jwt, "member_id");
        String category = lockOwnedActivity(activityId, organizationId, memberId);
        requireRole(jwt, "ENERGIA_ELETRICA".equals(category) ? MemberRole.GESTOR : MemberRole.COLABORADOR);
        jdbc.update("UPDATE atividades_emissoras SET excluido_em = CURRENT_TIMESTAMP WHERE id = ? AND organizacao_id = ?",
                activityId, organizationId);
    }

    @Transactional
    public ActivityResponse revise(UUID activityId, ActivityRevisionRequest request, Jwt jwt) {
        UUID organizationId = claimUuid(jwt, "organization_id");
        UUID memberId = claimUuid(jwt, "member_id");
        String category = lockOwnedActivity(activityId, organizationId, memberId);
        requireRole(jwt, "ENERGIA_ELETRICA".equals(category) ? MemberRole.GESTOR : MemberRole.COLABORADOR);
        if (request.periodEnd().isBefore(request.periodStart())) throw invalid("Período final deve ser igual ou posterior ao inicial");

        BigDecimal quantity;
        String unit;
        String region = activityRegion(request.region());
        if ("ENERGIA_ELETRICA".equals(category)) {
            if (request.consumptionKwh() == null || request.consumptionKwh().signum() <= 0
                    || request.mode() != null || request.roundTripDistanceKm() != null || request.commutingDays() != null
                    || request.fuel() != null || request.occupancy() != null) {
                throw invalid("Energia exige consumo positivo em kWh e não aceita campos de deslocamento");
            }
            quantity = request.consumptionKwh();
            unit = "kWh";
            jdbc.update("UPDATE dados_energia SET consumo_kwh = ?, regiao_rede = ? WHERE atividade_id = ?",
                    quantity, region, activityId);
        } else {
            if (request.mode() == null || request.mode().isBlank() || request.roundTripDistanceKm() == null
                    || request.commutingDays() == null || request.consumptionKwh() != null) {
                throw invalid("Deslocamento exige modalidade, distância de ida e volta e dias com viagem");
            }
            String mode = Transport.code(request.mode());
            String fuel = Transport.code(request.fuel());
            validateTransport(mode, fuel);
            quantity = commuteQuantity(request.roundTripDistanceKm(), request.commutingDays());
            unit = "passageiro-km";
            jdbc.update("""
                    UPDATE dados_deslocamento
                    SET modalidade = ?, regiao = ?, distancia_ida_volta_km = ?, dias_viagens = ?, ocupacao = ?, combustivel = ?
                    WHERE atividade_id = ?
                    """, mode, region, request.roundTripDistanceKm(), request.commutingDays(), request.occupancy(), fuel, activityId);
        }
        jdbc.update("""
                UPDATE atividades_emissoras
                SET periodo_inicio = ?, periodo_fim = ?, quantidade = ?, unidade = ?
                WHERE id = ? AND organizacao_id = ? AND membro_id = ?
                """, request.periodStart(), request.periodEnd(), quantity, unit, activityId, organizationId, memberId);
        updateCalculation(activityId, organizationId, category, true);
        return find(activityId, organizationId, jwt);
    }

    @Transactional
    public ActivityResponse reprocess(UUID activityId, Jwt jwt) {
        UUID organizationId = claimUuid(jwt, "organization_id");
        UUID memberId = claimUuid(jwt, "member_id");
        String category = lockOwnedActivity(activityId, organizationId, memberId);
        requireRole(jwt, "ENERGIA_ELETRICA".equals(category) ? MemberRole.GESTOR : MemberRole.COLABORADOR);
        updateCalculation(activityId, organizationId, category, false);
        return find(activityId, organizationId, jwt);
    }

    @Transactional
    public void reprocessLegacy(UUID activityId) {
        var activity = jdbc.query("""
                SELECT a.organizacao_id, a.categoria FROM atividades_emissoras a
                WHERE a.id = ? AND a.excluido_em IS NULL AND a.estado IN ('PENDENTE', 'VALIDA')
                FOR UPDATE
                """, rs -> rs.next() ? new LegacyActivity(rs.getObject("organizacao_id", UUID.class),
                rs.getString("categoria")) : null, activityId);
        if (activity != null) updateCalculation(activityId, activity.organizationId(), activity.category(), false);
    }

    private record LegacyActivity(UUID organizationId, String category) {}

    private void updateCalculation(UUID activityId, UUID organizationId, String category, boolean revisedInputs) {
        CalculationInput input = jdbc.queryForObject("""
                SELECT a.periodo_inicio, a.periodo_fim, a.quantidade, a.unidade,
                       COALESCE(e.regiao_rede, d.regiao) AS regiao, d.modalidade, d.combustivel, d.ocupacao,
                       d.distancia_ida_volta_km, d.dias_viagens, e.fator_selecionado_id
                FROM atividades_emissoras a
                LEFT JOIN dados_energia e ON e.atividade_id = a.id
                LEFT JOIN dados_deslocamento d ON d.atividade_id = a.id
                WHERE a.id = ? AND a.organizacao_id = ?
                """, (rs, row) -> new CalculationInput(rs.getBigDecimal("quantidade"), rs.getString("unidade"),
                Transport.code(rs.getString("regiao")), Transport.code(rs.getString("modalidade")),
                Transport.code(rs.getString("combustivel")), rs.getBigDecimal("ocupacao"),
                rs.getBigDecimal("distancia_ida_volta_km"), rs.getBigDecimal("dias_viagens"),
                rs.getObject("periodo_inicio", LocalDate.class), rs.getObject("periodo_fim", LocalDate.class)),
                activityId, organizationId);
        if ("ENERGIA_ELETRICA".equals(category)) {
            jdbc.update("""
                    UPDATE dados_energia SET fator_selecionado_id = (
                        SELECT r.fator_id FROM registros_emissao r JOIN fatores_emissao f ON f.id = r.fator_id
                        WHERE r.atividade_id = ? AND r.vigente AND NOT f.sintetico
                    ) WHERE atividade_id = ? AND fator_selecionado_id IS NULL
                    """, activityId, activityId);
        }
        UUID selectedFactor = "ENERGIA_ELETRICA".equals(category) ? jdbc.queryForObject(
                "SELECT fator_selecionado_id FROM dados_energia WHERE atividade_id = ?", UUID.class, activityId) : null;
        EmissionCalculation calculation = input.region() == null
                ? new EmissionCalculation(null, null, null, "Informe a região ou rede elétrica para calcular.")
                : evaluate(category, input, selectedFactor);
        if (!revisedInputs && sameCalculation(activityId, calculation)) return;
        Integer nextRevision = jdbc.queryForObject(
                "SELECT COALESCE(MAX(revisao), 0) + 1 FROM registros_emissao WHERE atividade_id = ?", Integer.class, activityId);

        jdbc.update("UPDATE registros_emissao SET estado = 'SUBSTITUIDA', vigente = FALSE WHERE atividade_id = ? AND vigente = TRUE",
                activityId);
        insertCalculation(activityId, organizationId, nextRevision, input, calculation);
        jdbc.update("UPDATE atividades_emissoras SET estado = ?, justificativa_pendencia = ? WHERE id = ?",
                calculation.state(), calculation.reason(), activityId);
    }

    private boolean sameCalculation(UUID activityId, EmissionCalculation calculation) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT COALESCE((
                    SELECT estado = ? AND fator_id IS NOT DISTINCT FROM CAST(? AS UUID)
                      AND resultado_kg_co2e IS NOT DISTINCT FROM CAST(? AS NUMERIC)
                      AND quantidade_fator_aplicada IS NOT DISTINCT FROM CAST(? AS NUMERIC)
                      AND justificativa IS NOT DISTINCT FROM CAST(? AS TEXT)
                    FROM registros_emissao WHERE atividade_id = ?
                    ORDER BY revisao DESC LIMIT 1), FALSE)
                """, Boolean.class, calculation.state(), calculation.factor() == null ? null : calculation.factor().get("id"),
                calculation.result(), calculation.appliedQuantity(), calculation.reason(), activityId));
    }

    private String lockOwnedActivity(UUID activityId, UUID organizationId, UUID memberId) {
        String category = jdbc.query("""
                SELECT categoria FROM atividades_emissoras
                WHERE id = ? AND organizacao_id = ? AND membro_id = ? AND excluido_em IS NULL
                FOR UPDATE
                """, rs -> rs.next() ? rs.getString("categoria") : null, activityId, organizationId, memberId);
        if (category == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "resource_not_found", "Recurso não encontrado");
        }
        return category;
    }

    @Transactional(readOnly = true)
    public List<CalculationResponse> calculations(UUID activityId, Jwt jwt) {
        UUID organizationId = claimUuid(jwt, "organization_id");
        UUID memberId = claimUuid(jwt, "member_id");
        boolean manager = "GESTOR".equals(jwt.getClaimAsString("role"));
        find(activityId, organizationId, jwt);
        return jdbc.query("""
                SELECT r.revisao, r.fator_id, r.fator_valor_aplicado, r.fator_fonte_aplicada,
                       r.fator_versao_aplicada, r.fator_escopo_aplicado, r.fator_regiao_aplicada,
                       r.fator_premissas_aplicadas, r.fator_unidade_aplicada,
                       r.unidade_atividade_aplicada, r.quantidade_aplicada, r.periodo_inicio_aplicado,
                       r.periodo_fim_aplicado, r.regiao_aplicada, r.resultado_kg_co2e,
                       r.unidade_resultado, r.estado, r.vigente, r.justificativa, r.calculado_em,
                       r.modalidade_aplicada, r.combustivel_aplicado, r.ocupacao_aplicada, r.quantidade_fator_aplicada,
                       r.distancia_ida_volta_aplicada, r.dias_viagens_aplicados,
                       f.valido_desde, f.valido_ate, f.fonte_url, f.referencia_fonte, f.limite, f.gases, f.metodo,
                       COALESCE(f.sintetico, FALSE) AS sintetico
                FROM registros_emissao r JOIN atividades_emissoras a ON a.id = r.atividade_id
                LEFT JOIN fatores_emissao f ON f.id = r.fator_id
                WHERE r.atividade_id = ? AND a.organizacao_id = ? AND (? = TRUE OR a.membro_id = ?)
                ORDER BY r.revisao
                """, (rs, row) -> new CalculationResponse(
                rs.getInt("revisao"), rs.getObject("fator_id", UUID.class), rs.getBigDecimal("fator_valor_aplicado"),
                rs.getString("fator_fonte_aplicada"), rs.getString("fator_versao_aplicada"),
                rs.getString("fator_escopo_aplicado"), rs.getString("fator_regiao_aplicada"),
                rs.getString("fator_premissas_aplicadas"), rs.getString("fator_unidade_aplicada"),
                rs.getString("unidade_atividade_aplicada"), rs.getBigDecimal("quantidade_aplicada"),
                rs.getObject("periodo_inicio_aplicado", LocalDate.class), rs.getObject("periodo_fim_aplicado", LocalDate.class),
                rs.getString("regiao_aplicada"),
                rs.getBigDecimal("resultado_kg_co2e"), rs.getString("unidade_resultado"),
                rs.getString("estado"), rs.getBoolean("vigente"), rs.getString("justificativa"),
                rs.getObject("calculado_em", OffsetDateTime.class), rs.getString("modalidade_aplicada"),
                rs.getString("combustivel_aplicado"), rs.getBigDecimal("ocupacao_aplicada"),
                rs.getBigDecimal("quantidade_fator_aplicada"), rs.getObject("valido_desde", LocalDate.class),
                rs.getObject("valido_ate", LocalDate.class), rs.getString("fonte_url"),
                rs.getString("referencia_fonte"), rs.getString("limite"), rs.getString("gases"),
                rs.getString("metodo"), rs.getBoolean("sintetico"), rs.getBigDecimal("distancia_ida_volta_aplicada"),
                rs.getBigDecimal("dias_viagens_aplicados")), activityId, organizationId, manager, memberId);
    }

    private ActivityResponse find(UUID id, UUID organization, Jwt jwt) {
        boolean manager = "GESTOR".equals(jwt.getClaimAsString("role"));
        UUID member = claimUuid(jwt, "member_id");
        List<ActivityResponse> rows = jdbc.query(ACTIVITY_ROWS + """
                WHERE a.id = ? AND a.organizacao_id = ? AND a.excluido_em IS NULL AND (? = TRUE OR a.membro_id = ?)
                """, mapper(member, manager), id, organization, manager, member);
        if (rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "resource_not_found", "Recurso não encontrado");
        return rows.getFirst();
    }

    private RowMapper<ActivityResponse> mapper(UUID member, boolean manager) {
        return (rs, row) -> {
            String category = rs.getString("categoria");
            boolean canReprocess = member.equals(rs.getObject("membro_id", UUID.class))
                    && (manager ? "ENERGIA_ELETRICA" : "DESLOCAMENTO").equals(category);
            var inputs = canReprocess ? new ActivityResponse.Inputs(rs.getString("regiao"), rs.getString("modalidade"),
                    rs.getString("combustivel"), rs.getBigDecimal("distancia_ida_volta_km"),
                    rs.getBigDecimal("dias_viagens"), rs.getBigDecimal("ocupacao")) : null;
            return new ActivityResponse(rs.getObject("id", UUID.class), category,
                    rs.getObject("periodo_inicio", LocalDate.class), rs.getObject("periodo_fim", LocalDate.class),
                    rs.getBigDecimal("quantidade"), rs.getString("unidade"), rs.getString("estado"),
                    rs.getString("justificativa_pendencia"), (Integer) rs.getObject("revisao"),
                    rs.getBigDecimal("resultado_kg_co2e"), rs.getBoolean("vigente"), canReprocess, inputs,
                    rs.getBoolean("sintetico"));
        };
    }

    private void requireRole(Jwt jwt, MemberRole required) {
        MemberRole actual;
        try { actual = MemberRole.valueOf(jwt.getClaimAsString("role")); }
        catch (RuntimeException ex) { throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "Perfil não permitido"); }
        if (actual != required) throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "Perfil não permitido");
        UUID org = claimUuid(jwt, "organization_id");
        UUID member = claimUuid(jwt, "member_id");
        if (members.findByIdAndOrganization_IdAndActiveTrueAndUser_ActiveTrue(member, org).isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Vínculo inativo");
        }
    }

    private static UUID claimUuid(Jwt jwt, String name) { return UUID.fromString(jwt.getClaimAsString(name)); }
    private static String activityRegion(String value) {
        String region = Transport.code(value);
        if (region == null || region.length() > 160 || "*".equals(region)) {
            throw invalid("Informe o código de uma região ou rede elétrica específica");
        }
        return region;
    }

    private static void validateTransport(String mode, String fuel) {
        if (!Transport.isMode(mode)) throw invalid("Modalidade de transporte inválida");
        if (fuel != null && (!Transport.isFuel(fuel) || Transport.isHumanPowered(mode))) {
            throw invalid("Combustível ou fonte de propulsão incompatível com a modalidade");
        }
    }

    private static BigDecimal commuteQuantity(BigDecimal roundTripDistance, BigDecimal days) {
        BigDecimal quantity = roundTripDistance.multiply(days).setScale(6, RoundingMode.HALF_UP);
        if (quantity.signum() == 0 || quantity.precision() > 20) {
            throw invalid("A distância total está fora da precisão suportada");
        }
        return quantity;
    }

    private record CalculationInput(BigDecimal quantity, String unit, String region, String mode, String fuel,
                                    BigDecimal occupancy, BigDecimal distance, BigDecimal days, LocalDate start,
                                    LocalDate end) {}

    private static void validatePeriod(ActivityRequest request) {
        if (request.periodEnd().isBefore(request.periodStart())) throw invalid("Período final deve ser igual ou posterior ao inicial");
    }
    private static ApiException invalid(String message) { return new ApiException(HttpStatus.BAD_REQUEST, "validation_error", message); }
}
