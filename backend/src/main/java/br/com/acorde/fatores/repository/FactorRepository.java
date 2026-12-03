package br.com.acorde.fatores.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import br.com.acorde.fatores.service.AcademicDemoFactors;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FactorRepository {
    private static final String CATALOG_FILTER = """
              AND status = 'TESTE' AND lote = :batch AND sintetico = TRUE
              AND regiao IN (:region, '*')
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public FactorRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> list(String category, String region, LocalDate date) {
        return jdbc.queryForList("""
                SELECT id, categoria, escopo, valor, unidade_atividade, unidade_resultado, fonte, versao,
                       valido_desde, valido_ate, regiao, premissas, modalidade, combustivel, limite,
                       gases, metodo, fonte_url, referencia_fonte, sintetico
                FROM fatores_emissao
                WHERE categoria = :category
                """ + CATALOG_FILTER + """
                  AND valido_desde <= :date AND (valido_ate IS NULL OR valido_ate >= :date)
                ORDER BY modalidade, combustivel, regiao, valido_desde DESC, id
                """, catalogParameters(category, region).addValue("date", date));
    }

    public List<Map<String, Object>> findForCalculation(String category, String scope, String region, String mode) {
        var params = catalogParameters(category, region).addValue("scope", scope).addValue("mode", mode);
        return jdbc.queryForList("""
                SELECT id, valor, unidade_atividade, unidade_resultado, fonte, versao, escopo,
                       regiao, premissas, valido_desde, valido_ate, combustivel
                FROM fatores_emissao
                WHERE categoria = :category AND escopo = :scope AND unidade_resultado = 'kg CO2e'
                  AND modalidade IS NOT DISTINCT FROM :mode
                """ + CATALOG_FILTER + """
                  AND ((categoria = 'ENERGIA_ELETRICA' AND unidade_atividade = 'kWh' AND limite = 'GERACAO_REDE')
                    OR (categoria = 'DESLOCAMENTO' AND unidade_atividade = 'passageiro-km'
                       AND limite IN ('OPERACAO_TRANSPORTE', 'OPERACIONAL_DIRETA')))
                """, params);
    }

    public List<Map<String, Object>> energyChoices(String region, LocalDate start, LocalDate end) {
        return jdbc.queryForList("""
                SELECT id, categoria, escopo, valor, unidade_atividade, unidade_resultado, fonte, versao,
                       valido_desde, valido_ate, regiao, premissas, gases, metodo, fonte_url, referencia_fonte, sintetico
                FROM fatores_emissao WHERE categoria = 'ENERGIA_ELETRICA' AND escopo = 'ESCOPO_2'
                  AND unidade_atividade = 'kWh' AND unidade_resultado = 'kg CO2e' AND limite = 'GERACAO_REDE'
                  AND modalidade IS NULL AND combustivel IS NULL AND regiao IN (:region, '*')
                  AND ((status = 'APROVADO' AND NOT sintetico) OR (status = 'TESTE' AND sintetico AND lote = :batch))
                  AND valido_desde <= :start AND (valido_ate IS NULL OR valido_ate >= :end)
                ORDER BY sintetico, valido_desde DESC, fonte, id
                """, catalogParameters("ENERGIA_ELETRICA", region).addValue("start", start).addValue("end", end));
    }

    public List<Map<String, Object>> selectedEnergy(UUID id, String region, LocalDate start, LocalDate end) {
        return energyChoices(region, start, end).stream().filter(factor -> id.equals(factor.get("id"))).toList();
    }

    public List<Map<String, Object>> allFactors() {
        return jdbc.queryForList("""
                SELECT id, categoria, escopo, valor, unidade_atividade, unidade_resultado, fonte, versao,
                       valido_desde, valido_ate, regiao, premissas, modalidade, combustivel, limite,
                       gases, metodo, fonte_url, referencia_fonte, sintetico, status
                FROM fatores_emissao ORDER BY categoria, regiao, valido_desde DESC, fonte, id
                """, Map.of());
    }

    public List<String> energyRegions() {
        return jdbc.queryForList("""
                SELECT DISTINCT CASE WHEN regiao = '*' THEN 'SIN' ELSE regiao END AS regiao FROM fatores_emissao
                WHERE categoria = 'ENERGIA_ELETRICA' AND escopo = 'ESCOPO_2'
                  AND unidade_atividade = 'kWh' AND unidade_resultado = 'kg CO2e' AND limite = 'GERACAO_REDE'
                  AND modalidade IS NULL AND combustivel IS NULL
                  AND ((status = 'APROVADO' AND NOT sintetico AND regiao <> '*') OR (status = 'TESTE' AND sintetico AND lote = :batch))
                ORDER BY regiao
                """, Map.of("batch", AcademicDemoFactors.BATCH), String.class);
    }

    private MapSqlParameterSource catalogParameters(String category, String region) {
        return new MapSqlParameterSource().addValue("category", category).addValue("region", region)
                .addValue("batch", AcademicDemoFactors.BATCH);
    }
}
