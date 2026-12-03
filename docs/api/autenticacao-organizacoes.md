# API de autenticação e organizações — Acorde 2.0

**Estado:** implementado para RF-v2-01/RF-v2-02 no backend Spring Boot. A API usa JSON em `/api`; autenticação usa bearer token JWT.

## Sessão e segurança

- Login por e-mail/senha; senhas armazenadas com BCrypt (custo 12). E-mail é normalizado para minúsculas. A mensagem para e-mail/senha/membro inválidos é uniforme.
- A resposta do login contém JWT HS256 válido por 15 minutos. O segredo HMAC deve ser Base64 com pelo menos 32 bytes aleatórios e vem de `JWT_SECRET_BASE64`; nunca reutilize o valor de exemplo.
- Cada sessão é vinculada ao membro e persistida em `sessoes_autenticacao`. A API consulta a sessão e os estados do usuário/vínculo em cada validação do JWT. Logout revoga a sessão no servidor imediatamente; mudança de papel também revoga as sessões do membro alterado.
- Sessões expiradas e revogadas são removidas periodicamente; a validação exige registro de sessão ativo e `exp` válido.
- A Web guarda a sessão em cookie HttpOnly, SameSite=Strict, com Secure fora do acesso local. Ao abrir ou atualizar a página, consulta a API para verificar a sessão. O cookie tem a mesma validade de 15 minutos do JWT. O Mobile mantém o token em memória. Não há refresh token.
- A Web acessa a API pela mesma origem, por meio dos proxies configurados. Requisições de alteração autenticadas pelo cookie e o login Web exigem o cabeçalho `X-Acorde-Request: 1`; o backend mantém o suporte a bearer token para os demais clientes.
- Produção deve usar HTTPS e segredo próprio, rotacionável e guardado fora do repositório. Não habilite o perfil `local-demo` fora do desenvolvimento local.

## Matriz RBAC implementada nesta fase

| Operação | Anônimo | GESTOR | COLABORADOR |
|---|---:|---:|---:|
| `GET /api/health` | Permitido | Permitido | Permitido |
| `POST /api/auth/login` | Permitido | Permitido | Permitido |
| `POST /api/auth/web/login` | Permitido com cabeçalho Web | Permitido com cabeçalho Web | Permitido com cabeçalho Web |
| `GET /api/auth/web/session` | 401 | Sessão e perfil próprios | Sessão e perfil próprios |
| `POST /api/organizations` | Permitido | Permitido | Permitido |
| `GET /api/auth/me` | 401 | Próprio perfil e vínculo | Próprio perfil e vínculo |
| `POST /api/auth/logout` | 401 | Revoga a própria sessão | Revoga a própria sessão |
| `GET /api/organizations/{organizationId}/members` | 401 | Lista membros da organização da sessão | 403 |
| `POST /api/organizations/{organizationId}/members` | 401 | Cadastra colaborador ou gestor na organização da sessão | 403 |
| `PUT /api/organizations/{organizationId}/members/{memberId}` | 401 | Edita nome, e-mail e papel de membro da organização | 403 |
| `DELETE /api/organizations/{organizationId}/members/{memberId}` | 401 | Desativa vínculo de outro membro da organização | 403 |
| `PATCH /api/organizations/{organizationId}/members/{memberId}/role` | 401 | Altera papel de outro membro ativo da própria organização | 403 |

O identificador de organização no caminho é conferido contra o vínculo gravado e validado no login; ele nunca define o escopo sozinho. A consulta de membros filtra pela organização autenticada e o membro alvo do PATCH é carregado por `(memberId, organizationId)`. Acesso a outra organização retorna 404 para não revelar se o recurso existe. Um gestor não pode alterar o próprio papel nem rebaixar o último gestor ativo. Mudanças de papel invalidam as sessões anteriores do membro.

Esta matriz cobre as permissões formalizadas para autenticação e organizações. Os módulos de negócio foram implementados depois com base nos fluxos do MVP; sua matriz e estados permanecem provisórios conforme D-008/D-012 e P-004.

### RBAC dos módulos de negócio (implementado provisoriamente)

Esta matriz registra o comportamento atual dos endpoints. D-012 continua aguardando revisão; implementação não equivale a aprovação de produto ou acadêmica.

| Domínio/ação | GESTOR | COLABORADOR | Estado |
|---|---|---|---|
| Energia elétrica | Registra e consulta dados autorizados da organização | Sem escrita de energia | Implementado; endpoint exige GESTOR |
| Deslocamento casa–trabalho | Consulta atividades da organização | Registra e consulta os próprios deslocamentos | Implementado; detalhe individual fica restrito ao próprio membro |
| Fatores de emissão | Consulta. Curadoria apenas para vínculo habilitado no backend | Consulta | A curadoria é global, auditada e exige habilitação do vínculo. O uso de fatores reais depende de P-003. |
| Cálculos | Gerados no backend com snapshots de fator e atividade | Sem edição direta | Implementado; dados incompatíveis permanecem pendentes |
| Dashboard | Consulta indicadores agregados da própria organização | Sem acesso ao painel gerencial | Implementado; totais parciais e pendências explícitas |
| Metas | Cria e acompanha metas da organização | Sem gestão direta | Implementado conforme D-012 provisória |
| Ações | Cria, atribui e acompanha ações | Consulta e avança somente ações atribuídas | Implementado conforme D-012 provisória |

Transições de metas/ações seguem provisoriamente D-012. A manutenção de fatores reais segue pendente em P-003; não existe endpoint de edição do catálogo.

## Endpoints

### Sessão Web

`POST /api/auth/web/login` recebe os mesmos campos do login e exige `X-Acorde-Request: 1`. Retorna `profile` e `expiresAt` e define o cookie de sessão HttpOnly. `GET /api/auth/web/session` valida esse cookie e retorna o perfil e a expiração. O logout com cookie exige o mesmo cabeçalho, revoga a sessão e remove o cookie. O login bearer existente continua disponível ao Mobile.

### `POST /api/organizations`

Cadastro público de uma empresa e da conta de seu primeiro gestor.

```json
{
  "organizationName": "Empresa de teste",
  "managerName": "Gestor de teste",
  "email": "gestor-novo@example.test",
  "password": "<senha de teste>"
}
```

Responde `201` sem corpo após criar a organização, a conta e o vínculo de gestor na mesma transação. O e-mail é normalizado e precisa estar disponível. E-mail existente retorna `409 email_unavailable`. A senha precisa ter entre 12 e 72 caracteres e até 72 bytes em UTF-8. Depois do cadastro, o gestor entra pelo endpoint de login.

### `POST /api/auth/login`

Request:

```json
{
  "email": "gestor@example.test",
  "password": "senha informada localmente",
  "organizationId": "uuid-opcional"
}
```

`organizationId` é opcional e serve apenas para selecionar um vínculo existente. O servidor valida usuário, senha e vínculo ativo antes de emitir token. Com um vínculo ativo, a organização é selecionada automaticamente. Com vários vínculos e sem seleção, responde `409 organization_selection_required` incluindo as opções que pertencem ao usuário autenticado. Um UUID de outra organização ou credenciais inválidas respondem `401 invalid_credentials`.

Resposta `200`:

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresAt": "2026-11-24T15:15:00Z",
  "profile": {
    "userId": "uuid",
    "name": "Nome",
    "email": "gestor@example.test",
    "organizationId": "uuid",
    "organizationName": "Organização",
    "memberId": "uuid",
    "role": "GESTOR"
  }
}
```

### `GET /api/auth/me`

Requer `Authorization: Bearer <accessToken>`. Devolve o perfil e vínculo atualmente ativos no banco; não usa nome, papel ou organização fornecidos pelo cliente.

### `POST /api/auth/logout`

Requer bearer token. Responde `204 No Content` e revoga o `jti` persistido. Reapresentar o mesmo token retorna `401`.

### `GET /api/organizations/{organizationId}/members`

Requer papel `GESTOR` e organização igual à sessão. Responde lista de `id`, `name`, `email`, `role` e `joinedAt`. Não retorna hashes de senha nem membros inativos.

### `POST /api/organizations/{organizationId}/members`

```json
{
  "name": "Novo membro de teste",
  "email": "membro@example.test",
  "password": "<senha inicial de teste>",
  "role": "COLABORADOR"
}
```

O papel é obrigatório e aceita `COLABORADOR` ou `GESTOR`. A senha inicial precisa ter pelo menos 12 caracteres e até 72 bytes em UTF-8. O gestor define a senha no cadastro e a entrega ao novo membro por um canal privado.

A resposta `201` usa o mesmo objeto da listagem (`id`, `name`, `email`, `role`, `joinedAt`). A conta e o vínculo ativo são criados na mesma transação. O novo membro pode usar o login existente imediatamente. Um e-mail já cadastrado retorna `409 email_unavailable`, inclusive quando a diferença é de maiúsculas ou minúsculas. Uma senha que excede o limite de bytes retorna `400 invalid_password` se passar pela validação do limite de caracteres.

### `PUT` e `DELETE /api/organizations/{organizationId}/members/{memberId}`

Um gestor edita o nome, e-mail e papel com `{"name":"Nome","email":"membro@example.test","role":"COLABORADOR"}`. Alterar o próprio papel e rebaixar o último gestor seguem as restrições existentes. Contas com vínculos ativos em mais de uma organização não podem ter nome ou e-mail alterados por esse endpoint. Um e-mail já utilizado gera conflito.

Excluir desativa o vínculo, mantém atividades e ações associadas e revoga as sessões do membro. Não é permitido remover o próprio vínculo nem o último gestor ativo. As ações existentes continuam com o responsável original e podem ser reatribuídas por um gestor.

### `PATCH /api/organizations/{organizationId}/members/{memberId}/role`

Requer papel `GESTOR` e escopo da própria organização.

```json
{ "role": "COLABORADOR" }
```

Papel deve ser `GESTOR` ou `COLABORADOR`. Responde `200` com o membro atualizado. Alterar o próprio papel ou remover o último gestor ativo responde `409` (`self_role_change_not_allowed` ou `last_manager_required`). Membro de outra organização ou inexistente responde `404 resource_not_found`.

## Erros padronizados

```json
{ "status": 403, "code": "forbidden", "message": "A operação não é permitida para este perfil" }
```

O mesmo formato é usado para `400 validation_error`/`invalid_request`, `401 invalid_credentials`/`unauthorized`, `404 resource_not_found`, `409` e `500 internal_error`. Respostas 500 não incluem stack trace, SQL, tokens ou dados pessoais.

## Dados isolados de demonstração e testes

`local-demo` é um perfil explícito. Execute `backend/run-local.ps1 -DemoData` após configurar uma senha local de pelo menos 12 bytes UTF-8 e no máximo 72 bytes em `.env` (`ACORDE_DEMO_PASSWORD`). Em banco vazio, cria duas organizações e quatro contas fictícias: `gestor-a@acorde.local`, `colaborador-a@acorde.local`, `gestor-b@acorde.local`, `colaborador-b@acorde.local`; todas usam a senha local informada e são armazenadas como BCrypt. No mesmo banco novo, se o catálogo estiver vazio, carrega dois fatores sintéticos para `BR-SP`, com fonte, versão e premissas que identificam claramente que são fictícios e exclusivos de teste local. Não são fatores ambientais reais e não devem ser usados em produção. Se já houver organizações, usuários ou membros, o perfil retorna sem inserir ou alterar dados.

Os testes atuais usam massa isolada (`@example.test`), senha sintética e PostgreSQL efêmero dedicado; nenhuma credencial de teste serve como credencial de ambiente. Ver evidências de cada fase em `docs/testes/`.
