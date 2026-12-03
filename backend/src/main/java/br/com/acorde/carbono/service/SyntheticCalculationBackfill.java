package br.com.acorde.carbono.service;

import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class SyntheticCalculationBackfill implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final CarbonActivityService activities;

    public SyntheticCalculationBackfill(JdbcTemplate jdbc, CarbonActivityService activities) {
        this.jdbc = jdbc;
        this.activities = activities;
    }

    @Override
    public void run(ApplicationArguments args) {
        UUID cursor = null;
        List<UUID> ids;
        do {
            ids = jdbc.queryForList("""
                    SELECT a.id FROM atividades_emissoras a
                    WHERE (CAST(? AS UUID) IS NULL OR a.id > ?) AND a.excluido_em IS NULL AND a.estado IN ('PENDENTE', 'VALIDA')
                      AND NOT EXISTS (SELECT 1 FROM dados_energia e WHERE e.atividade_id = a.id AND e.fator_selecionado_id IS NOT NULL)
                      AND NOT EXISTS (SELECT 1 FROM registros_emissao r JOIN fatores_emissao f ON f.id = r.fator_id
                          WHERE r.atividade_id = a.id AND r.vigente = TRUE AND NOT f.sintetico)
                      AND NOT EXISTS (
                        SELECT 1 FROM registros_emissao r JOIN fatores_emissao f ON f.id = r.fator_id
                        WHERE r.atividade_id = a.id AND r.vigente = TRUE AND f.sintetico = TRUE
                      )
                    ORDER BY a.id
                    LIMIT 100
                    """, UUID.class, cursor, cursor);
            if (ids.isEmpty()) return;
            ids.forEach(activities::reprocessLegacy);
            cursor = ids.getLast();
        } while (ids.size() == 100);
    }
}
