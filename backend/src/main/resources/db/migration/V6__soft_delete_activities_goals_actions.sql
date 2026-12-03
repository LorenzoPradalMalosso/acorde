ALTER TABLE atividades_emissoras ADD COLUMN excluido_em TIMESTAMPTZ;
ALTER TABLE metas_carbono ADD COLUMN excluido_em TIMESTAMPTZ;
ALTER TABLE acoes_reducao ADD COLUMN excluido_em TIMESTAMPTZ;
