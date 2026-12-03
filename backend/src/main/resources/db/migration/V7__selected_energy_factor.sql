ALTER TABLE dados_energia ADD COLUMN fator_selecionado_id UUID REFERENCES fatores_emissao(id);
