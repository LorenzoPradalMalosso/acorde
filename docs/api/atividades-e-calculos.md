# API de atividades e cálculos — Acorde 2.0

**Versão:** 2.0 · **Estado:** contrato implementado em desenvolvimento; escopos e matriz RBAC de negócio ainda aguardam validação acadêmica.

Todas as rotas usam `/api` e exigem `Authorization: Bearer <accessToken>`, salvo indicação em contrário. A organização e o membro são sempre derivados das claims validadas contra a sessão ativa; o cliente não escolhe o escopo organizacional.

## Registro de atividade

### `POST /api/carbon/activities/energy`

Requer perfil `GESTOR`. Registra energia da organização autenticada.

```json
{
  "idempotencyKey": "uuid",
  "periodStart": "2026-01-01",
  "periodEnd": "2026-01-31",
  "region": "SIN",
  "consumptionKwh": "125.500000"
}
```

`consumptionKwh` deve ser positivo. Rede elétrica e período são obrigatórios. A resposta é `201 Created`. Repetir a mesma chave para o mesmo membro e organização devolve a atividade original.

### `POST /api/carbon/activities/commutes`

Requer perfil `COLABORADOR`. A atividade pertence ao membro autenticado.

```json
{
  "idempotencyKey": "uuid",
  "periodStart": "2026-01-01",
  "periodEnd": "2026-01-31",
  "region": "BR-SP",
  "mode": "ONIBUS",
  "roundTripDistanceKm": "18.250000",
  "commutingDays": "20"
}
```

A quantidade da atividade em `passageiro-km` é a distância de ida e volta multiplicada pelos dias. `fuel` e `occupancy` são opcionais na requisição. Se estiverem faltando e forem exigidos pelo fator, a atividade fica pendente com justificativa. Um fator por `passageiro-km` já incorpora a alocação. Um fator em `veiculo-km` para carro ou moto exige combustível e divide a distância pela ocupação, incluindo condutor.

### Resposta

```json
{
  "id": "uuid",
  "category": "ENERGIA_ELETRICA",
  "periodStart": "2026-01-01",
  "periodEnd": "2026-01-31",
  "quantity": 125.500000,
  "unit": "kWh",
  "state": "PENDENTE",
  "justification": "...",
  "revision": 1,
  "emissionsKgCo2e": null,
  "current": false,
  "canReprocess": true
}
```

Estados de cálculo: `PENDENTE`, `VALIDA` e `SUBSTITUIDA`. Uma pendência nunca retorna emissão zero artificial. Uma revisão válida vigente é a única que pode ser agregada.

`canReprocess` indica que o membro autenticado é o autor da atividade e tem o perfil exigido para a categoria. A API verifica essas condições novamente a cada alteração e retorna os dados editáveis em `inputs` para o autor autorizado. `synthetic` identifica uma revisão calculada com fator de demonstração, inclusive após desligar o modo acadêmico. Na organização de demonstração, um novo registro válido já retorna `VALIDA` com o valor calculado. O catálogo sintético cobre todas as redes informadas e modalidades suportadas.

## Consulta e histórico

- `GET /api/carbon/activities`: lista as atividades visíveis ao membro autenticado. O comportamento atual de gestor (organização inteira) e colaborador (somente próprias) está sujeito à validação do item P-004.
- `GET /api/carbon/activities/{activityId}`: consulta detalhe; outra organização ou atividade sem permissão retorna 404.
- `GET /api/carbon/activities/{activityId}/calculations` lista revisões e snapshots. `factorQuantity` é a quantidade efetivamente aplicada na unidade do fator. Modalidade, combustível, ocupação, distância e dias são preservados nas novas revisões. A referência imutável fornece validade, fronteira, método, gases e fonte.
- `PUT /api/carbon/activities/{activityId}`: revisa os dados da própria atividade. Mantém a categoria original, recalcula a quantidade a partir dos campos tipados, substitui a revisão anterior e gera uma nova revisão auditável. O papel exigido continua sendo gestor para energia e colaborador para deslocamento.
- `POST /api/carbon/activities/{activityId}/reprocess`: reavalia a atividade com o catálogo atual. Por ora, somente o membro que registrou a atividade pode solicitar o reprocessamento. A matriz completa de permissões de negócio permanece pendente em P-004.

O reprocessamento bloqueia a atividade na transação. Com fator, quantidade aplicada, resultado e justificativa idênticos, devolve a última revisão. Se houver mudança, cria nova revisão e encerra a vigência da válida anterior. Revisões pendentes anteriores permanecem para auditoria. O índice parcial limita o cálculo vigente a um por atividade.

## Consulta do catálogo

### `GET /api/factors?category=ENERGIA_ELETRICA&region=SIN&date=2026-01-31`

Consulta os fatores disponíveis para a data, rede/região e catálogo da organização autenticada. `sintetico` diferencia fatores acadêmicos dos ambientais. O endpoint é somente de leitura.

### Curadoria autorizada

- `GET /api/factors/manage/access` informa se o gestor pertence à lista de vínculos habilitados.
- `GET /api/factors/manage?status=RASCUNHO&offset=0` lista versões e situação em páginas de 50.
- `POST /api/factors/manage/imports` importa um manifesto como rascunho e retorna as contagens `inserted` e `unchanged`.
- `POST /api/factors/manage/{id}/approve` publica o fator após validação de sobreposição. `POST /api/factors/manage/{id}/retire` o retira. Ambos recebem `{"reference":"…"}` e respondem `204`.

A lista de vínculos é configurada no backend. Gestores comuns e colaboradores não alteram o catálogo global. Consulte o [procedimento de carga](../metodologia-carbono.md#carga-controlada).

## Seleção e cálculo

O motor centralizado no backend aplica `E = Q × FE` usando `BigDecimal` e persiste valores `NUMERIC`. Energia exige rede exata. Mobilidade exige modalidade e combustível compatíveis, com preferência pela região exata e, dentro dela, pela unidade por passageiro. Validade cobre todo o período. Ambiguidade, fator indisponível e dados insuficientes mantêm o registro pendente. O resultado é arredondado a 8 casas decimais com `HALF_UP`. Caminhada e bicicleta sem motor usam zero operacional direto. Consulte [método e fronteiras](../metodologia-carbono.md).

Para a implementação atual, as categorias são mapeadas provisoriamente a `ESCOPO_2` (energia elétrica) e `ESCOPO_3` (deslocamento casa–trabalho). Essa correspondência segue a classificação do GHG Protocol para eletricidade adquirida e deslocamento de empregados, mas a validação acadêmica do recorte e das opções metodológicas continua pendente em P-003. Não há fatores reais cadastrados; as fixtures automatizadas são sintéticas e isoladas em banco de teste. [GHG Protocol — Scope 2 Guidance](https://ghgprotocol.org/scope-2-guidance), [GHG Protocol — Category 7: Employee Commuting](https://ghgprotocol.org/sites/default/files/standards/Scope3_Calculation_Guidance_0.pdf?3caa887c_page=1).

Fator ausente, unidade ou escopo incompatível, validade parcial ou candidatos ambíguos resultam em estado pendente. Fatores com validade ou versão revisada não sobrescrevem snapshots de cálculo; um reprocessamento explícito cria uma nova revisão.

## Erros principais

As respostas de erro seguem `status`, `code` e `message` conforme o handler comum da API: `400 validation_error`, `401 unauthorized`, `403 forbidden`, `404 resource_not_found` e `409` para conflitos aplicáveis.
