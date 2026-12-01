package br.com.acorde.fatores.service;

import br.com.acorde.carbono.dto.Transport;
import br.com.acorde.fatores.dto.FactorImportRequest;
import br.com.acorde.platform.errors.ApiException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FactorCatalogService {
    private static final int PAGE_SIZE = 50;
    private static final Set<String> STATUSES = Set.of("LEGADO", "RASCUNHO", "APROVADO", "RETIRADO");
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;
    private final Set<UUID> operators;

    public FactorCatalogService(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc,
                                @Value("${acorde.factors.operator-member-ids:}") String configuredOperators) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
        this.operators = Arrays.stream(configuredOperators.split(",")).map(String::trim).filter(id -> !id.isEmpty())
                .map(UUID::fromString).collect(Collectors.toUnmodifiableSet());
    }

    public boolean canManage(Jwt jwt) {
        return "GESTOR".equals(jwt.getClaimAsString("role"))
                && operators.contains(UUID.fromString(jwt.getClaimAsString("member_id")));
    }

    @Transactional(readOnly = true)
    public CatalogPage list(Jwt jwt, String status, int offset) {
        requireOperator(jwt);
        if ((status != null && !STATUSES.contains(status)) || offset < 0) {
            throw invalid("Filtro de situação ou paginação inválido");
        }
        var params = new MapSqlParameterSource().addValue("filter", status == null ? "" : status)
                .addValue("limit", PAGE_SIZE + 1).addValue("offset", offset);
        var rows = namedJdbc.queryForList("""
                SELECT id, categoria, escopo, valor, unidade_atividade, unidade_resultado, fonte, versao,
                       valido_desde, valido_ate, regiao, premissas, modalidade, combustivel, limite, gases,
                       metodo, fonte_url, referencia_fonte, lote, status, regra_operacional,
                       importado_por, aprovado_por, aprovado_em, referencia_aprovacao, retirado_por,
                       retirado_em, motivo_retirada
                FROM fatores_emissao
                WHERE status <> 'TESTE' AND (:filter = '' OR status = :filter)
                ORDER BY criado_em DESC, id
                LIMIT :limit OFFSET :offset
                """, params);
        boolean more = rows.size() > PAGE_SIZE;
        return new CatalogPage(more ? rows.subList(0, PAGE_SIZE) : rows, more);
    }

    @Transactional
    public ImportResult importDrafts(Jwt jwt, FactorImportRequest request) {
        UUID operator = requireOperator(jwt);
        if (request.schemaVersion() != 1) throw invalid("Versão de manifesto de fatores não suportada");
        lockCatalog();
        int inserted = 0;
        for (var factor : request.factors()) {
            inserted += importDraft(factor, request.batch().trim(), operator);
        }
        return new ImportResult(inserted, request.factors().size() - inserted);
    }

    private int importDraft(FactorImportRequest.Factor factor, String batch, UUID operator) {
        var params = draftParameters(factor, batch, operator);
        int inserted = namedJdbc.update("""
                INSERT INTO fatores_emissao (id, categoria, escopo, valor, unidade_atividade, unidade_resultado,
                    fonte, versao, valido_desde, valido_ate, regiao, premissas, status, modalidade, combustivel,
                    limite, gases, metodo, fonte_url, referencia_fonte, lote, importado_por)
                VALUES (:id, :category, :scope, :value, :unit, 'kg CO2e', :source, :version, :from, :until,
                    :region, :assumptions, 'RASCUNHO', :mode, :fuel, :boundary, :gases, :method, :url, :reference,
                    :batch, :operator)
                ON CONFLICT DO NOTHING
                """, params);
        if (inserted == 0 && !sameDraft(params)) {
            throw conflict("O identificador ou a versão de " + factor.id() + " já está em uso com outros dados.");
        }
        return inserted;
    }

    private boolean sameDraft(MapSqlParameterSource params) {
        return Boolean.TRUE.equals(namedJdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM fatores_emissao WHERE id = :id AND lote = :batch
                      AND categoria = :category AND escopo = :scope AND valor = :value AND unidade_atividade = :unit
                      AND unidade_resultado = 'kg CO2e' AND regiao = :region
                      AND fonte = :source AND versao = :version AND valido_desde = :from AND valido_ate = :until
                      AND modalidade IS NOT DISTINCT FROM :mode AND combustivel IS NOT DISTINCT FROM :fuel
                      AND limite = :boundary AND gases = :gases AND metodo = :method AND fonte_url = :url
                      AND referencia_fonte = :reference AND premissas = :assumptions)
                """, params, Boolean.class));
    }

    @Transactional
    public void approve(Jwt jwt, UUID id, String reference) {
        UUID operator = requireOperator(jwt);
        lockCatalog();
        String state = currentState(id);
        if ("APROVADO".equals(state) && Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT referencia_aprovacao = ? FROM fatores_emissao WHERE id = ?
                """, Boolean.class, reference, id))) return;
        if (!"RASCUNHO".equals(state)) throw conflict("Somente um rascunho pode ser aprovado.");
        boolean overlaps = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM fatores_emissao draft JOIN fatores_emissao approved
                      ON approved.status = 'APROVADO' AND approved.categoria = draft.categoria
                      AND approved.regiao = draft.regiao AND approved.unidade_atividade = draft.unidade_atividade
                      AND approved.modalidade IS NOT DISTINCT FROM draft.modalidade
                      AND approved.combustivel IS NOT DISTINCT FROM draft.combustivel
                      AND daterange(approved.valido_desde, approved.valido_ate, '[]')
                          && daterange(draft.valido_desde, draft.valido_ate, '[]')
                    WHERE draft.id = ?)
                """, Boolean.class, id));
        if (overlaps) throw conflict("Já existe fator aprovado com a mesma aplicação e validade sobreposta.");
        jdbc.update("""
                UPDATE fatores_emissao SET status = 'APROVADO', referencia_aprovacao = ?,
                    aprovado_por = ?, aprovado_em = CURRENT_TIMESTAMP WHERE id = ?
                """, reference, operator, id);
    }

    @Transactional
    public void retire(Jwt jwt, UUID id, String reason) {
        UUID operator = requireOperator(jwt);
        lockCatalog();
        String state = currentState(id);
        if ("RETIRADO".equals(state) && Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT motivo_retirada = ? FROM fatores_emissao WHERE id = ?
                """, Boolean.class, reason, id))) return;
        int updated = jdbc.update("""
                UPDATE fatores_emissao SET status = 'RETIRADO', motivo_retirada = ?,
                    retirado_por = ?, retirado_em = CURRENT_TIMESTAMP
                WHERE id = ? AND status IN ('APROVADO', 'RASCUNHO') AND NOT regra_operacional
                """, reason, operator, id);
        if (updated == 0) throw conflict("O fator não está disponível para retirada.");
    }

    private void lockCatalog() {
        jdbc.execute("LOCK TABLE fatores_emissao IN SHARE ROW EXCLUSIVE MODE");
    }

    private String currentState(UUID id) {
        String state = jdbc.query("SELECT status FROM fatores_emissao WHERE id = ? AND status <> 'TESTE'",
                rs -> rs.next() ? rs.getString(1) : null, id);
        if (state == null) throw new ApiException(HttpStatus.NOT_FOUND, "resource_not_found", "Fator não encontrado");
        return state;
    }

    private UUID requireOperator(Jwt jwt) {
        if (!canManage(jwt)) throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "Acesso restrito à curadoria de fatores");
        return UUID.fromString(jwt.getClaimAsString("member_id"));
    }

    private static MapSqlParameterSource draftParameters(FactorImportRequest.Factor factor, String batch, UUID operator) {
        String category = Transport.code(factor.category());
        boolean energy = "ENERGIA_ELETRICA".equals(category);
        if (!energy && !"DESLOCAMENTO".equals(category)) throw invalid("Categoria de fator inválida");
        String region = Transport.code(factor.region());
        String mode = Transport.code(factor.mode());
        String fuel = Transport.code(factor.fuel());
        String unit = factor.unit().trim();
        if (factor.validTo().isBefore(factor.validFrom()) || factor.validFrom().getYear() < 1 || factor.validTo().getYear() > 9999) {
            throw invalid("Validade do fator inválida");
        }
        if (energy && (mode != null || fuel != null || !"kWh".equals(unit) || "*".equals(region))) {
            throw invalid("Energia exige rede específica e unidade kWh, sem modalidade ou combustível");
        }
        if (!energy && (!Transport.isMode(mode) || Transport.isHumanPowered(mode)
                || (fuel != null && !Transport.isFuel(fuel))
                || (!"passageiro-km".equals(unit) && !("veiculo-km".equals(unit)
                    && Transport.supportsOccupancyAllocation(mode) && fuel != null)))) {
            throw invalid("Fator de deslocamento exige modalidade motorizada e unidade compatível. Veículo-km exige carro ou moto e combustível.");
        }
        if (region == null || region.length() > 160) throw invalid("Rede ou região do fator inválida");
        String method = energy ? "LOCATION_BASED"
                : "passageiro-km".equals(unit) ? "DISTANCIA_PASSAGEIRO" : "DISTANCIA_VEICULO_ALOCADA";
        if (!method.equals(factor.method().trim())) {
            throw invalid("Use o método " + method + " para a categoria e unidade informadas.");
        }
        String url = factor.sourceUrl().trim();
        if (!isWebSource(url)) throw invalid("Informe uma URL HTTPS pública da fonte");
        return new MapSqlParameterSource().addValue("id", factor.id()).addValue("batch", batch)
                .addValue("operator", operator).addValue("category", category).addValue("region", region)
                .addValue("scope", energy ? "ESCOPO_2" : "ESCOPO_3").addValue("mode", mode)
                .addValue("fuel", fuel).addValue("unit", unit).addValue("value", factor.value())
                .addValue("from", factor.validFrom()).addValue("until", factor.validTo())
                .addValue("source", factor.source().trim()).addValue("version", factor.version().trim())
                .addValue("gases", factor.gases().trim()).addValue("method", method)
                .addValue("boundary", energy ? "GERACAO_REDE" : "OPERACAO_TRANSPORTE")
                .addValue("url", url).addValue("reference", factor.sourceReference().trim())
                .addValue("assumptions", factor.assumptions().trim());
    }

    private static boolean isWebSource(String url) {
        try {
            URI uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "validation_error", message);
    }

    private static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "factor_conflict", message);
    }

    public record CatalogPage(List<Map<String, Object>> factors, boolean hasMore) {}
    public record ImportResult(int inserted, int unchanged) {}
}
