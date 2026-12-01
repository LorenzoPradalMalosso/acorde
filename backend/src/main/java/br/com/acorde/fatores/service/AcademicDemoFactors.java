package br.com.acorde.fatores.service;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AcademicDemoFactors implements ApplicationRunner {
    private static final String BATCH = "DEMO-ACADEMICA-2";
    private final NamedParameterJdbcTemplate jdbc;
    private final Set<UUID> demoOrganizations;
    private final boolean localDemo;

    public AcademicDemoFactors(NamedParameterJdbcTemplate jdbc, Environment environment,
                               @Value("${acorde.factors.academic-demo-enabled:false}") boolean enabled,
                               @Value("${acorde.factors.academic-demo-organization-ids:}") String organizationIds) {
        this.jdbc = jdbc;
        this.localDemo = environment.acceptsProfiles(Profiles.of("local-demo"));
        this.demoOrganizations = enabled
                ? Arrays.stream(organizationIds.split(",")).map(String::trim).filter(id -> !id.isEmpty())
                    .map(UUID::fromString).collect(Collectors.toUnmodifiableSet())
                : Set.of();
        if (enabled && demoOrganizations.isEmpty()) {
            throw new IllegalStateException("Configure ACORDE_ACADEMIC_DEMO_ORGANIZATION_IDS para habilitar a demonstração");
        }
    }

    public String batchFor(UUID organizationId) {
        if (isEnabledFor(organizationId)) return BATCH;
        return localDemo ? "LOCAL-DEMO" : "";
    }

    public boolean isEnabledFor(UUID organizationId) {
        return demoOrganizations.contains(organizationId);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (demoOrganizations.isEmpty()) return;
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
