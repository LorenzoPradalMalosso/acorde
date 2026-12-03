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

Opcionalmente, `factorId` seleciona um fator listado por `GET /api/factors/energy-choices?region=SIN&start=2023-01-01&end=2023-12-31`. A lista inclui fatores aprovados e o fator sintético, com origem e validade. A API valida rede, unidade, escopo e cobertura integral do período. Quando omitido por clientes anteriores, preserva o cálculo sintético anterior. A seleção fica persistida para correções e recálculos. Fator retirado ou incompatível em uma correção mantém o cálculo pendente.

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

A quantidade da atividade em `passageiro-km` é a distância de ida e volta multiplicada pelos dias. `fuel` e `occupancy` são opcionais. Quando informados, ficam no snapshot. O cálculo de teste aplica um fator por modalidade e usa a distância por passageiro.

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

`canReprocess` indica que o membro autenticado é o autor da atividade e tem o perfil exigido para a categoria. A API verifica essas condições novamente a cada alteração e retorna os dados editáveis em `inputs` para o autor autorizado. `synthetic` identifica a natureza do fator usado. Um novo registro válido já retorna `VALIDA` com o valor calculado.

## Consulta e histórico

- `GET /api/carbon/activities`: lista as atividades visíveis ao membro autenticado. O comportamento atual de gestor (organização inteira) e colaborador (somente próprias) está sujeito à validação do item P-004.
- `GET /api/carbon/activities/{activityId}`: consulta detalhe; outra organização ou atividade sem permissão retorna 404.
- `GET /api/carbon/activities/{activityId}/calculations` lista revisões e snapshots. `factorQuantity` é a quantidade efetivamente aplicada na unidade do fator. Modalidade, combustível, ocupação, distância e dias são preservados nas novas revisões. A referência imutável fornece validade, fronteira, método, gases e fonte.
- `PUT /api/carbon/activities/{activityId}`: revisa os dados da própria atividade. Mantém a categoria original, recalcula a quantidade a partir dos campos tipados, substitui a revisão anterior e gera uma nova revisão auditável. O papel exigido continua sendo gestor para energia e colaborador para deslocamento.
- `DELETE /api/carbon/activities/{activityId}`: o autor com papel compatível exclui logicamente a atividade. Ela deixa de aparecer nas consultas e no dashboard, e as revisões de cálculo permanecem armazenadas. A chave de idempotência continua reservada.
- `POST /api/carbon/activities/{activityId}/reprocess`: reavalia a atividade com o catálogo atual. Por ora, somente o membro que registrou a atividade pode solicitar o reprocessamento. A matriz completa de permissões de negócio permanece pendente em P-004.

O reprocessamento bloqueia a atividade na transação. Com fator, quantidade aplicada, resultado e justificativa idênticos, devolve a última revisão. Se houver mudança, cria nova revisão e encerra a vigência da válida anterior. O índice parcial limita o cálculo vigente a um por atividade. A inicialização preserva cálculos vigentes não sintéticos e atividades com fator explicitamente escolhido.

## Consulta do catálogo

### `GET /api/factors?category=ENERGIA_ELETRICA&region=SIN&date=2026-01-31`

Consulta os fatores de teste disponíveis para a categoria, data e rede/região. O endpoint é somente de leitura.

### Curadoria autorizada

- `GET /api/factors/catalog` lista o catálogo para gestores, com situação e natureza dos fatores.
- `GET /api/factors/energy-regions` lista as redes com fatores aprovados utilizáveis, além de SIN quando há fator sintético de teste. A escolha do fator continua sujeita à rede e ao período completos.
- `POST /api/factors/manage/imports` aceita rascunhos enviados por gestores. Gestores também podem aprovar e retirar fatores.

- `GET /api/factors/manage/access` informa se o perfil autenticado pode gerenciar fatores.
- `GET /api/factors/manage?status=RASCUNHO&offset=0` lista versões e situação em páginas de 50.
- `POST /api/factors/manage/imports` importa um manifesto como rascunho e retorna as contagens `inserted` e `unchanged`.
- `POST /api/factors/manage/{id}/approve` publica o fator após validação de sobreposição. `POST /api/factors/manage/{id}/retire` o retira. Ambos recebem `{"reference":"…"}` e respondem `204`.

Gestores de qualquer organização podem gerenciar o catálogo global. Colaboradores não podem alterá-lo. Consulte o [procedimento de carga](../metodologia-carbono.md#carga-controlada).

## Seleção e cálculo

O motor centralizado no backend aplica `E = Q × FE` usando `BigDecimal` e persiste valores `NUMERIC`. O catálogo ativo cobre qualquer rede de energia e cada modalidade de deslocamento. Na mobilidade, a unidade é passageiro-km. O cálculo preserva o combustível e a ocupação informados. Validade cobre todo o período. Ambiguidade, fator indisponível e dados insuficientes mantêm o registro pendente. O resultado é arredondado a 8 casas decimais com `HALF_UP`. Caminhada e bicicleta sem motor usam zero operacional direto. [Método e fronteiras](../metodologia-carbono.md)

Para a implementação atual, as categorias são mapeadas provisoriamente a `ESCOPO_2` (energia elétrica) e `ESCOPO_3` (deslocamento casa–trabalho). Essa correspondência segue a classificação do GHG Protocol para eletricidade adquirida e deslocamento de empregados, mas a validação acadêmica do recorte e das opções metodológicas continua pendente em P-003. Não há fatores reais cadastrados; as fixtures automatizadas são sintéticas e isoladas em banco de teste. [GHG Protocol — Scope 2 Guidance](https://ghgprotocol.org/scope-2-guidance), [GHG Protocol — Category 7: Employee Commuting](https://ghgprotocol.org/sites/default/files/standards/Scope3_Calculation_Guidance_0.pdf?3caa887c_page=1).

Fator ausente, unidade ou escopo incompatível, validade parcial ou candidatos ambíguos resultam em estado pendente. Fatores com validade ou versão revisada não sobrescrevem snapshots de cálculo; um reprocessamento explícito cria uma nova revisão.

## Erros principais

As respostas de erro seguem `status`, `code` e `message` conforme o handler comum da API: `400 validation_error`, `401 unauthorized`, `403 forbidden`, `404 resource_not_found` e `409` para conflitos aplicáveis.
