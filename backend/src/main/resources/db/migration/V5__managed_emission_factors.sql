ALTER TABLE fatores_emissao
    DROP CONSTRAINT fatores_emissao_valor_check,
    DROP CONSTRAINT fatores_emissao_categoria_escopo_unidade_atividade_unidade__key,
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'LEGADO',
    ADD COLUMN modalidade VARCHAR(40),
    ADD COLUMN combustivel VARCHAR(40),
    ADD COLUMN limite VARCHAR(30),
    ADD COLUMN gases VARCHAR(120),
    ADD COLUMN metodo VARCHAR(120),
    ADD COLUMN fonte_url VARCHAR(1000),
    ADD COLUMN referencia_fonte VARCHAR(250),
    ADD COLUMN lote VARCHAR(100),
    ADD COLUMN importado_por UUID REFERENCES membros(id),
    ADD COLUMN aprovado_por UUID REFERENCES membros(id),
    ADD COLUMN aprovado_em TIMESTAMPTZ,
    ADD COLUMN referencia_aprovacao VARCHAR(250),
    ADD COLUMN retirado_por UUID REFERENCES membros(id),
    ADD COLUMN retirado_em TIMESTAMPTZ,
    ADD COLUMN motivo_retirada VARCHAR(250),
    ADD COLUMN regra_operacional BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN sintetico BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT ck_fator_catalogo_status CHECK (status IN ('LEGADO', 'RASCUNHO', 'APROVADO', 'RETIRADO', 'TESTE')),
    ADD CONSTRAINT ck_fator_nao_negativo CHECK (valor >= 0 AND valor <> 'NaN'::numeric),
    ADD CONSTRAINT ck_fator_sintetico CHECK (
        (status <> 'TESTE' OR (sintetico AND lote IS NOT NULL))
          AND (NOT sintetico OR status IN ('LEGADO', 'TESTE'))),
    ADD CONSTRAINT ck_fator_regra_operacional CHECK (
        NOT regra_operacional OR (valor = 0 AND status = 'APROVADO' AND modalidade IS NOT NULL
          AND modalidade IN ('A_PE', 'BICICLETA') AND combustivel IS NULL AND regiao = '*'
          AND categoria = 'DESLOCAMENTO' AND escopo = 'ESCOPO_3' AND unidade_atividade = 'passageiro-km'
          AND limite IS NOT DISTINCT FROM 'OPERACIONAL_DIRETA')),
    ADD CONSTRAINT ck_fator_aprovacao CHECK (
        status <> 'APROVADO' OR (referencia_aprovacao IS NOT NULL AND aprovado_em IS NOT NULL
          AND (regra_operacional OR aprovado_por IS NOT NULL))),
    ADD CONSTRAINT ck_fator_metadados_curados CHECK (
        status NOT IN ('RASCUNHO', 'APROVADO', 'RETIRADO') OR
          (limite IS NOT NULL AND gases IS NOT NULL AND metodo IS NOT NULL AND fonte_url IS NOT NULL
           AND referencia_fonte IS NOT NULL AND lote IS NOT NULL)),
    ADD CONSTRAINT ck_fator_retirada CHECK (
        status <> 'RETIRADO' OR (retirado_por IS NOT NULL AND retirado_em IS NOT NULL AND motivo_retirada IS NOT NULL));

UPDATE fatores_emissao SET sintetico = TRUE
WHERE versao = 'TESTE-LOCAL-1'
  AND id IN ('f0000000-0000-0000-0000-000000000001', 'f0000000-0000-0000-0000-000000000002');

CREATE UNIQUE INDEX uq_fator_versao
    ON fatores_emissao (categoria, escopo, unidade_atividade, unidade_resultado, fonte, versao, regiao,
                        COALESCE(modalidade, ''), COALESCE(combustivel, ''), valido_desde);
CREATE INDEX ix_fator_aplicavel
    ON fatores_emissao (categoria, regiao, modalidade, valido_desde, valido_ate)
    WHERE status = 'APROVADO';

ALTER TABLE dados_deslocamento ADD COLUMN combustivel VARCHAR(40);

ALTER TABLE registros_emissao
    DROP CONSTRAINT registros_emissao_check1,
    ADD COLUMN modalidade_aplicada VARCHAR(40),
    ADD COLUMN combustivel_aplicado VARCHAR(40),
    ADD COLUMN ocupacao_aplicada NUMERIC(12,4),
    ADD COLUMN distancia_ida_volta_aplicada NUMERIC(20,6),
    ADD COLUMN dias_viagens_aplicados NUMERIC(12,4),
    ADD COLUMN quantidade_fator_aplicada NUMERIC(26,12),
    ADD CONSTRAINT ck_registro_resultado CHECK (
        (estado = 'VALIDA' AND fator_id IS NOT NULL AND fator_valor_aplicado IS NOT NULL
          AND fator_valor_aplicado >= 0 AND fator_valor_aplicado <> 'NaN'::numeric
          AND resultado_kg_co2e IS NOT NULL AND resultado_kg_co2e >= 0 AND unidade_resultado IS NOT NULL)
        OR estado = 'SUBSTITUIDA'
        OR (estado = 'PENDENTE' AND resultado_kg_co2e IS NULL));

-- Zero derivado da fronteira física de propulsão humana, sem estimar o ciclo de vida.
INSERT INTO fatores_emissao (
    id, categoria, escopo, valor, unidade_atividade, unidade_resultado, fonte, versao, valido_desde,
    regiao, premissas, status, modalidade, limite, gases, metodo, fonte_url, referencia_fonte,
    lote, aprovado_em, referencia_aprovacao, regra_operacional
)
SELECT id, 'DESLOCAMENTO', 'ESCOPO_3', 0, 'passageiro-km', 'kg CO2e',
       'Acorde — regra de propulsão humana', 'OPERACIONAL-1', DATE '0001-01-01', '*',
       'Somente caminhada e bicicleta exclusivamente a propulsão humana. Sem emissões diretas da propulsão. Ciclo de vida não calculado.',
       'APROVADO', modalidade, 'OPERACIONAL_DIRETA', 'GEE diretos da propulsão', 'Distância — propulsão humana',
       'https://ghgprotocol.org/sites/default/files/standards/Scope3_Calculation_Guidance_0.pdf#page=88',
       'Categoria 7, pp. 87–90 — referência para a fronteira de transporte e método por distância',
       'REGRA-V5', CURRENT_TIMESTAMP, 'D-016 — fronteira operacional', TRUE
FROM (VALUES ('f0000000-0000-0000-0000-000000000005'::uuid, 'A_PE'),
             ('f0000000-0000-0000-0000-000000000006'::uuid, 'BICICLETA')) AS regra(id, modalidade);

CREATE FUNCTION preservar_fator_versionado() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF (to_jsonb(OLD) - ARRAY['status', 'aprovado_por', 'aprovado_em', 'referencia_aprovacao',
                             'retirado_por', 'retirado_em', 'motivo_retirada'])
        IS DISTINCT FROM
       (to_jsonb(NEW) - ARRAY['status', 'aprovado_por', 'aprovado_em', 'referencia_aprovacao',
                             'retirado_por', 'retirado_em', 'motivo_retirada']) THEN
        RAISE EXCEPTION 'A versão do fator de emissão é imutável';
    END IF;
    IF OLD.aprovado_em IS NOT NULL AND
       (OLD.aprovado_por, OLD.aprovado_em, OLD.referencia_aprovacao)
        IS DISTINCT FROM (NEW.aprovado_por, NEW.aprovado_em, NEW.referencia_aprovacao) THEN
        RAISE EXCEPTION 'A aprovação do fator de emissão é imutável';
    END IF;
    IF OLD.status = 'RETIRADO' AND OLD IS DISTINCT FROM NEW THEN
        RAISE EXCEPTION 'A retirada do fator de emissão é imutável';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_preservar_fator_versionado
    BEFORE UPDATE ON fatores_emissao
    FOR EACH ROW EXECUTE FUNCTION preservar_fator_versionado();
