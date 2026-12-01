# Metodologia e catálogo de carbono do Acorde 2.0

Os cálculos e totais atuais usam fatores fictícios para teste em todas as organizações. A aprovação da representatividade, fontes, gases, períodos e metodologia ambiental de produto permanece em [P-003](decisoes.md).

## Energia elétrica com fatores reais

Para uso futuro, o método `LOCATION_BASED` aplica `kWh × kg CO₂e/kWh` com o fator de geração da rede que atende ao consumo. A aplicação a sistemas isolados depende de fonte específica. [GHG Protocol Scope 2 Guidance, caps. 4 e 8](https://ghgprotocol.org/scope-2-guidance).

O [MCTI/SIRENE publica fatores para geração elétrica do SIN](https://www.gov.br/mcti/pt-br/acompanhe-o-mcti/sirene/dados-e-ferramentas/fatores-de-emissao). Para uma série mensal aprovada, registre uma linha por mês e use consumo medido no mesmo período. Um registro que atravesse meses sem fator comum deve ser desagregado conforme os consumos conhecidos. O motor não rateia kWh por dias nem extrapola meses ausentes. A aprovação bloqueia a publicação de fatores mensais e anuais sobrepostos para a mesma rede, de modo que o catálogo tenha uma granularidade definida para cada janela.

O [manifesto candidato SIN 2023](../backend/scripts/factors/mcti-sin-2023.candidate.json) reproduz o fator anual publicado de `0,0385 t CO₂/MWh`. A conversão de t para kg e MWh para kWh se cancela e resulta em `0,0385 kg CO₂/kWh`. Seu alcance é janeiro a dezembro de 2023. Como o GWP do CO₂ é 1, o campo comum de kg CO₂e representa apenas o CO₂ da geração nesse cálculo. A cobertura dos gases fica explícita nos metadados e no histórico. Para anos posteriores, valide a planilha e a versão publicadas para o período. [Publicação oficial do MCTI sobre o SIN em 2023](https://www.gov.br/mcti/pt-br/acompanhe-o-mcti/noticias/2024/02/fator-de-emissao-de-co2-na-geracao-de-energia-eletrica-no-brasil-em-2023-e-o-menor-em-12-anos).

## Mobilidade com fatores reais

- A distância de ida e volta multiplicada pelos dias dá a distância percorrida pelo colaborador. Fatores por `passageiro-km` já atribuem emissões ao passageiro. Use o método `DISTANCIA_PASSAGEIRO` e preserve a ocupação média ou dados de passageiros da fonte nas premissas, quando houver.
- Carro e moto com fator em `veiculo-km` exigem combustível ou propulsão e ocupação informada, incluindo condutor. O método `DISTANCIA_VEICULO_ALOCADA` divide a distância pela ocupação antes de aplicar o fator do veículo. Cada colaborador registra a própria participação. A aplicação não identifica viagens coincidentes entre pessoas nem deduplica envios com chaves distintas.
- Modalidade e combustível precisam corresponder. Sem combustível informado, somente um fator médio documentado para aquela modalidade pode ser usado. A preferência é região exata frente a `*` e, na mesma região, passageiro-km frente a veículo-km. Valores em litros no arquivo de origem exigem dados ou conversão metodológica validados antes de uma importação por distância. Frota elétrica exige verificar a energia utilizada e a fronteira da fonte.
- Caminhada e bicicleta exclusivamente a propulsão humana usam regras versionadas de zero na fronteira direta da propulsão. Fabricação, manutenção, infraestrutura e ciclo de vida ficam fora dessa estimativa. A trilha registra a regra utilizada, inclusive unidade, escopo, premissas e referência.

O guia do GHG Protocol descreve a abordagem por distância e fatores por modo. O Programa Brasileiro GHG Protocol publica uma ferramenta de cálculo atualizada por ciclo. Registre a edição, aba/célula, o combustível e os gases cobertos para cada candidato. O estudo do BNDES ilustra a diferença entre ônibus a diesel, ônibus elétrico e metrô com hipóteses específicas de ocupação. A equipe precisa verificar se essas hipóteses descrevem o contexto do piloto antes de utilizar esses coeficientes. [GHG Protocol, Categoria 7, pp. 87–92](https://ghgprotocol.org/sites/default/files/standards/Scope3_Calculation_Guidance_0.pdf#page=87) · [Programa Brasileiro GHG Protocol e ferramenta de cálculo](https://eaesp.fgv.br/centros/centro-estudos-sustentabilidade/projetos/programa-brasileiro-ghg-protocol) · [Estudo do BNDES, tabela 3](https://web.bndes.gov.br/bib/jspui/bitstream/1408/27427/1/PRCapLiv_216304_%C3%94nibus%20el%C3%A9tricos%20e%20a%20descarboniza%C3%A7%C3%A3o%20da%20mobilidade%20urbana.pdf#page=6).

## Cálculos de teste atuais

Todas as organizações usam o lote `DEMO-ACADEMICA-2`. O fator fictício de energia cobre qualquer rede e tem validade aberta a partir do ano 1. O deslocamento usa um fator fictício por modalidade, em passageiro-km. Combustível e ocupação informados ficam no snapshot. Caminhada e bicicleta sem motor usam zero operacional direto, com o ciclo de vida fora da cobertura. As estimativas são calculadas ao salvar e entram nos totais e gráficos do dashboard principal, identificado como teste. [Guia de implantação](implantacao-preparacao.md#atualização-no-render-neon-e-vercel)

## Carga controlada

1. Prepare um manifesto JSON versionado com `schemaVersion: 1`, `batch` e uma lista `factors` de até 500 entradas. Cada fator tem UUID estável, categoria, rede/região, unidade e valor decimal em kg CO₂e por unidade, validade inclusiva, fonte, URL HTTPS, referência na fonte, versão, gases, método e premissas. Deslocamento exige `mode`. Use `fuel` quando o fator tiver combustível específico. Informe no campo de premissas a unidade/valor de origem, conversões, cobertura, região, eventuais GWPs e tecnologia/ocupação aplicáveis.
2. Com o vínculo habilitado, escolha **Fatores de emissão → Curadoria para uso futuro → Importar rascunhos** ou use o script abaixo. A API valida e grava o lote em uma transação. Reenviar um manifesto idêntico preserva as versões. Mesmo UUID com conteúdo diferente ou chave de versão em uso gera conflito. [Variável de curadoria no Render](implantacao-preparacao.md#atualização-no-render-neon-e-vercel)
3. Confira os rascunhos com a equipe. Use **Aprovar e publicar fator** com a referência da decisão metodológica para preparar o catálogo futuro. Para corrigir uma versão, retire a anterior com justificativa e aprove a sucessora. O serviço registra vínculos e datas de importação, aprovação e retirada. Os cálculos atuais continuam usando os fatores de teste.

```powershell
.\backend\scripts\import-factors.ps1 -Manifest .\backend\scripts\factors\mcti-sin-2023.candidate.json -ValidateOnly
.\backend\scripts\import-factors.ps1 -ApiBase https://acorde-api.onrender.com -Manifest .\backend\scripts\factors\mcti-sin-2023.candidate.json
```

O script solicita login e senha no terminal e usa a API autorizada para gravar no PostgreSQL configurado, inclusive Neon. `-ValidateOnly` verifica a estrutura básica localmente. A validação completa e as regras de aprovação são do backend. Se o curador tiver mais de uma organização, passe `-OrganizationId`. O deploy não importa o manifesto automaticamente nem aprova fatores de produto.
