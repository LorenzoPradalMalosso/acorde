package br.com.acorde.fatores.service;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AcademicDemoFactors implements ApplicationRunner {
    private static final String BATCH = "DEMO-ACADEMICA-1";
    private final JdbcTemplate jdbc;
    private final Set<UUID> demoOrganizations;
    private final boolean localDemo;

    public AcademicDemoFactors(JdbcTemplate jdbc, Environment environment,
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
        if (demoOrganizations.contains(organizationId)) return BATCH;
        return localDemo ? "LOCAL-DEMO" : "";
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
                       ?, DATE '2000-01-01', DATE '2099-12-31', regiao,
                       'Valor fictício para exercitar o sistema. Sem significado ambiental; excluído dos totais ambientais.',
                       'TESTE', modalidade, limite, ?, TRUE
                FROM (VALUES
                    ('f1000000-0000-0000-0000-000000000001'::uuid, 'ENERGIA_ELETRICA', 'ESCOPO_2', 0.10, 'kWh', 'SIN', NULL, 'GERACAO_REDE'),
                    ('f1000000-0000-0000-0000-000000000002'::uuid, 'ENERGIA_ELETRICA', 'ESCOPO_2', 0.10, 'kWh', 'BR-SP', NULL, 'GERACAO_REDE'),
                    ('f1000000-0000-0000-0000-000000000003'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.11, 'passageiro-km', '*', 'CARRO', 'OPERACAO_TRANSPORTE'),
                    ('f1000000-0000-0000-0000-000000000004'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.07, 'passageiro-km', '*', 'MOTO', 'OPERACAO_TRANSPORTE'),
                    ('f1000000-0000-0000-0000-000000000005'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.05, 'passageiro-km', '*', 'ONIBUS', 'OPERACAO_TRANSPORTE'),
                    ('f1000000-0000-0000-0000-000000000006'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.02, 'passageiro-km', '*', 'METRO', 'OPERACAO_TRANSPORTE'),
                    ('f1000000-0000-0000-0000-000000000007'::uuid, 'DESLOCAMENTO', 'ESCOPO_3', 0.03, 'passageiro-km', '*', 'TREM', 'OPERACAO_TRANSPORTE')
                ) AS exemplos(id, categoria, escopo, valor, unidade, regiao, modalidade, limite)
                ON CONFLICT (id) DO NOTHING
                """, BATCH, BATCH);
    }
}
