package br.com.acorde.fatores.service;

import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(0)
public class AcademicDemoFactors implements ApplicationRunner {
    public static final String BATCH = "DEMO-ACADEMICA-2";
    private final NamedParameterJdbcTemplate jdbc;

    public AcademicDemoFactors(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbc.update("""
                INSERT INTO fatores_emissao (
                    id, categoria, escopo, valor, unidade_atividade, unidade_resultado, fonte, versao,
                    valido_desde, valido_ate, regiao, premissas, status, modalidade, limite, lote, sintetico)
                SELECT id, categoria, escopo, valor, unidade, 'kg CO2e', 'SINTÉTICO — demonstração acadêmica',
                       :batch, DATE '0001-01-01', NULL, '*', premissas,
                       'TESTE', modalidade, limite, :batch, TRUE
                FROM (VALUES
                    ('f2000000-0000-0000-0000-000000000001'::uuid, 'ENERGIA_ELETRICA', 'ESCOPO_2', 0.10, 'kWh',
                        NULL, 'GERACAO_REDE', 'Valor fictício por kWh para qualquer rede de demonstração. Fora dos totais ambientais.'),
                    ('f2000000-0000-0000-0000-000000000002'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.11, 'passageiro-km',
                        'CARRO', 'OPERACAO_TRANSPORTE', :motorized),
                    ('f2000000-0000-0000-0000-000000000003'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.07, 'passageiro-km',
                        'MOTO', 'OPERACAO_TRANSPORTE', :motorized),
                    ('f2000000-0000-0000-0000-000000000004'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.05, 'passageiro-km',
                        'ONIBUS', 'OPERACAO_TRANSPORTE', :motorized),
                    ('f2000000-0000-0000-0000-000000000005'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.02, 'passageiro-km',
                        'METRO', 'OPERACAO_TRANSPORTE', :motorized),
                    ('f2000000-0000-0000-0000-000000000006'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.03, 'passageiro-km',
                        'TREM', 'OPERACAO_TRANSPORTE', :motorized),
                    ('f2000000-0000-0000-0000-000000000007'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0, 'passageiro-km',
                        'A_PE', 'OPERACIONAL_DIRETA', :humanPowered),
                    ('f2000000-0000-0000-0000-000000000008'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0, 'passageiro-km',
                        'BICICLETA', 'OPERACIONAL_DIRETA', :humanPowered)
                ) AS exemplos(id, categoria, escopo, valor, unidade, modalidade, limite, premissas)
                ON CONFLICT (id) DO NOTHING
                """, Map.of("batch", BATCH,
                "motorized", "Valor fictício por modalidade e passageiro-km, independente de combustível e ocupação. Fora dos totais ambientais.",
                "humanPowered", "Zero operacional direto da propulsão humana na demonstração. Ciclo de vida não calculado."));
    }
}
