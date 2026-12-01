package br.com.acorde.fatores.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

    private MapSqlParameterSource catalogParameters(String category, String region) {
        return new MapSqlParameterSource().addValue("category", category).addValue("region", region)
                .addValue("batch", AcademicDemoFactors.BATCH);
    }
}
