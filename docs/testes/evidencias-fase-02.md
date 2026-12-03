# Evidências de validação — Fase 02

**Data:** 24 de novembro de 2026 · **Versão:** Acorde 2.0 · **Escopo:** RF-v2-01 e RF-v2-02.

## Backend e PostgreSQL

- `backend/mvnw.cmd test -q` passou: 8 testes, 0 falhas, 0 erros. A suíte sobe o Spring Boot com H2 isolado por padrão para validação rápida.
- A mesma suíte foi executada com `ACORDE_TEST_DB_URL=jdbc:postgresql://127.0.0.1:55432/acorde`, `ACORDE_TEST_DDL_AUTO=validate` e `ACORDE_TEST_FLYWAY_ENABLED=true` contra um cluster PostgreSQL 18.6 temporário criado para a validação: 8 testes, 0 falhas, 0 erros.
- Flyway executou `V1` e `V2` com sucesso no PostgreSQL 18.6; `flyway_schema_history` registrou ambas com `success=true`. Hibernate validou o mapeamento (`ddl-auto=validate`). Tabelas resultantes: `organizacoes`, `usuarios`, `membros`, `sessoes_autenticacao` e `flyway_schema_history`.
- API Spring Boot iniciada conectada a PostgreSQL 18.6 e smoke check HTTP passou: `/api/health` retornou `UP`; login GESTOR retornou token; lista devolveu dois membros da própria organização; COLABORADOR recebeu 403; leitura cross-organization recebeu 404; logout respondeu 204 e o mesmo token passou a receber 401.
- Perfil `local-demo` iniciado num banco PostgreSQL isolado vazio, aplicou migrations e criou duas organizações/quatro contas fictícias. A senha da massa local veio de variável de ambiente temporária e foi armazenada como BCrypt; não foi versionada. As credenciais fixas da suíte são sintéticas e limitadas ao fixture de teste.
- T-01/T-02: login válido, credencial inválida e seleção de organização não vinculada.
- T-03/T-04: autorização de gestor, negação a colaborador e tentativas cross-organization de leitura e alteração.
- Cenários adicionais: JWT inválido/expirado, endpoint autenticado sem bearer, logout com revogação imediata, alteração de papel invalidando sessões anteriores e proteção do último gestor.

O PostgreSQL 18.6 temporário foi encerrado após o teste. O serviço PostgreSQL 18 já existente no computador permaneceu intacto. A pasta temporária isolada não foi removida: o ambiente bloqueou a limpeza recursiva automática. Docker não está instalado, então `docker compose up` não foi validado; a conexão, as migrações e os cenários foram verificados diretamente em PostgreSQL isolado.

## Clientes

- `frontend/npm run build`: passou (TypeScript e Vite).
- `mobile/flutter analyze`: passou, sem issues.
- `mobile/flutter test`: passou, 1 widget test para formulário inicial acessível de login.
- O login foi exercitado por HTTP contra o backend/PostgreSQL; as telas Web/Mobile passaram build/análise, mas não houve teste E2E com navegador/dispositivo real nesta fase.

## Limites

A validação de 24 de novembro deixou pendentes criação e convite de usuários, recuperação de senha, MFA, refresh token, CORS de produção e autorização de módulos de negócio. O MVP exige novo login quando o access token de 15 minutos expira. Compatibilidade de release Android/iOS e conformidade integral WCAG/eMAG continuam sem validação.

## Cadastro de membros em 3 de dezembro de 2026

- T-19 e T-20, conforme D-019. `backend/mvnw.cmd test` passou em PostgreSQL 18.6 isolado com 38 testes. A suíte verifica cadastro e login de ambos os perfis, hash da senha, vínculo à organização da sessão, negação a anônimo/colaborador/gestor de outra organização, dados inválidos e unicidade sob concorrência.
- Web: `npm run lint` e `npm run build` passaram. Em Chrome com a API e um banco isolado com dados sintéticos, a tela **Equipe** cadastrou os dois perfis, listou os membros e exibiu a rejeição de e-mail duplicado. As duas contas novas entraram com suas permissões. A tela também foi verificada em largura de 390 px quanto a transbordamento horizontal da página.
- Mobile: `flutter analyze` e `flutter test` passaram com quatro testes de widget. O teste de cadastro verifica a seleção de Gestor, a requisição autenticada ao endpoint da organização e a atualização da lista com a resposta simulada da API. A validação em dispositivo Android/iOS segue pendente.

### Cadastro de empresa e primeiro gestor

- T-21 e T-22, conforme D-020. `backend/mvnw.cmd test` passou com 40 testes em PostgreSQL 18.6 isolado. A suíte verifica o cadastro público, o login como gestor, o isolamento da empresa e a rejeição de dados inválidos e e-mail existente sem criar registros adicionais.
- Web: `npm run lint` e `npm run build` passaram. Em Chrome com API e dados sintéticos isolados, a empresa foi cadastrada e o primeiro gestor entrou e consultou sua equipe.
- Mobile: `flutter analyze` e cinco testes de widget passaram. O novo teste verifica o envio do cadastro e o retorno ao login com API simulada. A validação em dispositivo permanece pendente.

### Persistência da sessão Web

- T-23 e T-24, conforme D-021. Em Chrome com API e dados sintéticos isolados, a sessão permaneceu ativa após duas atualizações e o logout impediu sua restauração posterior.
- A suíte de backend em PostgreSQL 18.6 isolado passou com 42 testes, incluindo cookie HttpOnly, restauração, proteção de requisições, logout e revogação após mudança de papel. O login bearer continua coberto pela suíte. Web lint e build passaram.

### Edição e exclusão de registros

- T-25 e T-26, conforme D-022. A suíte do backend passou com 44 testes em PostgreSQL 18.6 isolado, incluindo V6 sobre dados existentes. Os testes verificam isolamento, preservação de cálculo e retirada do dashboard, edição e exclusão de metas e ações, revogação de sessão após exclusão de membro e conflito por e-mail duplicado.
- Web: lint e build passaram. No Chrome com dados sintéticos e API isolada, edição e exclusão de emissão, meta, ação e membro foram exercitadas nas telas.
- Mobile: `flutter analyze` e cinco testes existentes passaram. A edição/exclusão de membro e a exclusão de deslocamento foram integradas ao aplicativo. A validação desses fluxos em dispositivo segue pendente.

### Seleção de fator de energia

- D-023 e V7. A suíte de backend passou com 45 testes em PostgreSQL isolado. O teste usa um fator aprovado de fixture, verifica seleção e incompatibilidade de período, separação de totais e preservação após inicialização. Dois cenários específicos passaram novamente após o ajuste de recálculo de fatores antigos.
- Web: lint e build passaram. Em Chrome e banco isolado, o fator sintético foi selecionado e o registro de energia foi salvo. A seleção de fator aprovado foi verificada na API com fixture; a interface com fator aprovado ainda requer validação visual.

### Catálogo e redes cadastradas

- D-024. A suíte PostgreSQL isolada passou com 46 testes, incluindo consulta do catálogo, listagem de redes, envio de rascunho por gestor e restrição de aprovação à curadoria. Web lint e build passaram.
- Em Chrome com dados fictícios e API isolada, a listagem do catálogo, o envio de um rascunho e a seleção inicial da rede SIN foram exercitados.

### Aprovação por gestores

- D-025. A suíte do backend passou com 46 testes em PostgreSQL isolado, sem configurar IDs de curadoria. O teste verifica aprovação e retirada por gestor de outra organização, registro do vínculo responsável e negação a colaboradores. O lint e o build Web passaram. A alteração visual do atalho não foi exercitada em navegador nesta validação.
