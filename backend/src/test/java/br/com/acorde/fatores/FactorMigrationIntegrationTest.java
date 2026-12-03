package br.com.acorde.fatores;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FactorMigrationIntegrationTest {
    @Test
    void upgradesPopulatedV4WithoutChangingCredentialsActivitiesOrPriorResults() throws SQLException {
        String url = System.getenv().getOrDefault("ACORDE_TEST_DB_URL", "jdbc:postgresql://localhost:5434/acorde_test");
        String username = System.getenv().getOrDefault("ACORDE_TEST_DB_USERNAME", "acorde_test");
        String password = System.getenv().getOrDefault("ACORDE_TEST_DB_PASSWORD", "acorde_test");
        String schema = "v5_fixture_" + UUID.randomUUID().toString().replace("-", "");

        try (var connection = DriverManager.getConnection(url, username, password);
             var sql = connection.createStatement()) {
            assertEquals("acorde_test", value(sql, "SELECT current_database()"));
            var flyway = Flyway.configure().dataSource(url, username, password)
                    .schemas(schema).defaultSchema(schema).cleanDisabled(false).load();
            try {
                Flyway.configure().configuration(flyway.getConfiguration()).target("4").load().migrate();
                connection.setSchema(schema);
                String hash = new BCryptPasswordEncoder().encode("somente-fixture-de-migracao");
                seedV4(sql, hash);
                assertEquals(2, flyway.migrate().migrationsExecuted);
                assertEquals(hash, value(sql, "SELECT senha_hash FROM usuarios"));
                assertEquals("Organização de teste", value(sql, "SELECT nome FROM organizacoes"));
                assertEquals("1", value(sql, "SELECT COUNT(*) FROM sessoes_autenticacao"));
                assertEquals("2", value(sql, "SELECT COUNT(*) FROM atividades_emissoras"));
                assertEquals("PENDENTE", value(sql, "SELECT estado FROM atividades_emissoras WHERE NOT EXISTS "
                        + "(SELECT 1 FROM registros_emissao WHERE atividade_id = atividades_emissoras.id AND vigente)"));
                assertEquals("10.00000000", value(sql, "SELECT resultado_kg_co2e FROM registros_emissao WHERE vigente"));
                assertEquals("true", value(sql, "SELECT (fator_valor_aplicado = 0.1 AND fator_id IS NOT NULL)::text "
                        + "FROM registros_emissao WHERE vigente"));
                assertEquals("LEGADO", value(sql, "SELECT status FROM fatores_emissao WHERE NOT regra_operacional"));
                assertEquals("2", value(sql, "SELECT COUNT(*) FROM fatores_emissao WHERE regra_operacional AND valor = 0"));
                assertEquals(0, flyway.migrate().migrationsExecuted);
            } finally {
                connection.setSchema("public");
                flyway.clean();
            }
        }
    }

    private static String value(Statement sql, String query) throws SQLException {
        try (var result = sql.executeQuery(query)) {
            result.next();
            return result.getString(1);
        }
    }

    private static void seedV4(Statement sql, String hash) throws SQLException {
        sql.execute("""
                INSERT INTO organizacoes(id, nome)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Organização de teste');
                INSERT INTO usuarios(id, nome, email, senha_hash)
                VALUES ('00000000-0000-0000-0000-000000000002', 'Conta de teste', 'migracao@example.test', '%s');
                INSERT INTO membros(id, organizacao_id, usuario_id, papel)
                VALUES ('00000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000001',
                        '00000000-0000-0000-0000-000000000002', 'GESTOR');
                INSERT INTO sessoes_autenticacao(id, membro_id, criado_em, expira_em)
                VALUES ('00000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000003',
                        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '1 hour');
                INSERT INTO fatores_emissao(id, categoria, escopo, valor, unidade_atividade, unidade_resultado,
                    fonte, versao, valido_desde, valido_ate, regiao, premissas)
                VALUES ('00000000-0000-0000-0000-000000000005', 'ENERGIA_ELETRICA', 'ESCOPO_2', 0.1, 'kWh', 'kg CO2e',
                        'Fixture sintética', 'Teste V4', DATE '2026-01-01', DATE '2026-12-31', 'SIN', 'Somente teste');
                INSERT INTO atividades_emissoras(id, organizacao_id, membro_id, categoria, periodo_inicio, periodo_fim,
                    quantidade, unidade, estado, chave_idempotencia)
                SELECT id, '00000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000003',
                       'ENERGIA_ELETRICA', DATE '2026-01-01', DATE '2026-01-31', 100, 'kWh', estado, id
                FROM (VALUES ('00000000-0000-0000-0000-000000000006'::uuid, 'VALIDA'),
                             ('00000000-0000-0000-0000-000000000007'::uuid, 'PENDENTE')) AS fixture(id, estado);
                INSERT INTO dados_energia(atividade_id, consumo_kwh, regiao_rede)
                SELECT id, quantidade, 'SIN' FROM atividades_emissoras;
                INSERT INTO registros_emissao(id, atividade_id, organizacao_id, revisao, fator_id,
                    fator_valor_aplicado, fator_fonte_aplicada, fator_versao_aplicada, fator_escopo_aplicado,
                    fator_regiao_aplicada, fator_premissas_aplicadas, fator_unidade_aplicada, unidade_atividade_aplicada,
                    quantidade_aplicada, periodo_inicio_aplicado, periodo_fim_aplicado, regiao_aplicada,
                    resultado_kg_co2e, unidade_resultado, estado, vigente)
                VALUES ('00000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000006',
                        '00000000-0000-0000-0000-000000000001', 1, '00000000-0000-0000-0000-000000000005',
                        0.1, 'Fixture sintética', 'Teste V4', 'ESCOPO_2', 'SIN', 'Somente teste', 'kWh', 'kWh',
                        100, DATE '2026-01-01', DATE '2026-01-31', 'SIN', 10, 'kg CO2e', 'VALIDA', TRUE);
                """.formatted(hash));
    }
}
