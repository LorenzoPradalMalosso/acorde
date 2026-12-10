# Plano e diagnóstico de testes — Acorde 2.0

> **Versão do sistema: 2.0. Revisão documental: 10/12/2026.** Diagnóstico alinhado ao [Relatório de Prática e Diagnóstico de Testes fornecido pela equipe](https://docs.google.com/document/d/16DUghwjAgeoO6jGor9rHxy16Ip1Lu6KJ6cNZahCYUK0/edit). O relatório classifica o sistema como **parcialmente homologado**; seus casos CT-01 a CT-14 não têm aprovação final registrada. Esta revisão não executou testes do sistema.

## Fonte e critério de leitura

Para avaliação, consulte o [relatório final de entrega](relatorio-final-entrega.md), que reúne os casos CT, os resultados documentados, o checklist e os anexos. Este plano preserva o roteiro detalhado e a matriz técnica T-01 a T-26.

O relatório identifica Ana Sofhia Leonardi de Morais, Higor Bovolini e Lorenzo Pradal Malosso como integrantes da equipe, da turma Técnico em Desenvolvimento de Sistemas, SENAI 2026. A data de execução está preenchida como `00/00/00`, o status do produto na identificação está em branco e diversos resultados/anexos contêm apenas `File`. A data desta revisão não é a data de execução dos testes.

Na tabela de execução da fonte, **11 casos estão Pendentes** (CT-01 a CT-10 e CT-13) e **3 estão Não Executados** (CT-11, CT-12 e CT-14). Nenhum caso está marcado como Passou ou Falhou. Isso não permite concluir ausência de defeitos nem homologação integral. O checklist reconhece ambiente local implementado e verificações automatizadas executadas, mas ainda pede os logs, a conferência de RBAC e o preenchimento dos resultados pelo grupo.

Os estados abaixo representam a homologação registrada nesse relatório. Resultados automatizados e verificações visuais anteriores do repositório continuam como evidências de alcance limitado na matriz T-01 a T-26; não concluem automaticamente os CTs. As contagens das suítes nas evidências são de execuções distintas e não devem ser somadas.

## Casos do relatório e evidências necessárias

Os IDs CT foram preservados. A coluna de requisitos usa o [catálogo oficial do projeto](../requisitos/requisitos-funcionais.md); as divergências de numeração da fonte estão explicitadas na seção seguinte.

| Caso / requisitos do projeto | Cenário e plataforma | Verificação esperada | Resultado registrado e complemento necessário | Estado no relatório |
|---|---|---|---|---|
| CT-01 / RF-v2-01 | Autenticação e sessão — Web e Mobile | Login válido libera o perfil correto; verificar reload Web e reinício Mobile conforme D-021 | A fonte cita evidência automatizada de API, mas deixa o comportamento visual como `File`. Anexar a jornada por plataforma, expiração e logout; corrigir a expectativa de reload Web | Pendente |
| CT-02 / RF-v2-01/02 | Isolamento organizacional e RBAC — API, Web e Mobile | Organização A não acessa dados da B; colaborador recebe 403 em operação exclusiva do gestor; recurso de outra organização não é exposto | A fonte reconhece validação de API em PostgreSQL e pede logs de respostas 403/404 a partir das evidências da Fase 02 | Pendente |
| CT-03 / RF-v2-03/04/05 | Registro de energia — Web, gestor | Registrar kWh, período e rede/região; persistir atividade e cálculo com fator compatível e versionado | Motor e persistência validados via API segundo a fonte; falta anexar a execução do formulário Web | Pendente |
| CT-04 / RF-v2-03 | Registro de deslocamento — Web e Mobile, colaborador | Registrar modalidade, ida/volta, dias e ocupação quando aplicável, vinculado ao autor e à organização na API compartilhada | A fonte informa implementação nos clientes, sem resultado anexado da execução cruzada Web × Mobile | Pendente |
| CT-05 / RF-v2-04/05 | Cálculo e pendência sem fator — API | Com 100 kWh e fator fictício compatível, calcular `E = Q × FE` com metadados; sem fator compatível, manter pendente sem zero artificial | A fonte informa regra implementada, mas não preenche valores obtidos. Anexar entradas, fator/versão, resultado exato e resposta do cenário pendente | Pendente |
| CT-06 / RF-v2-04/05/06 | Histórico de fatores e cálculos — API e Web | Após cadastrar fator v2, preservar valor e metadados do cálculo antigo com v1, sem sobrescrita silenciosa | Resultado histórico e integridade dos metadados estão como `File`; anexar consultas antes/depois | Pendente |
| CT-07 / RF-v2-06/09 | Dashboard parcial e comparabilidade — Web | Total inclui somente registros válidos vigentes, informa fontes/cobertura e indisponibilidade de comparação sem método compatível | A fonte informa dashboard implementado e validação visual pendente; faltam resultados e captura da jornada integrada | Pendente |
| CT-08 / RF-v2-07 | Metas de redução — Web, gestor | Criar e listar meta da organização com base, alvo e prazo, sem declarar redução automática | Criação e listagem sem resultado preenchido; anexar requisição, persistência e interface. D-012 permanece provisória em P-004 | Pendente |
| CT-09 / RF-v2-08 | Ações e transições — Web e Mobile | Gestor atribui ação; responsável atualiza estado; consulta reflete andamento sem alterar emissões automaticamente | Transição pelo colaborador está como `File`; anexar criação, atualização e reflexo entre clientes | Pendente |
| CT-10 / RF-v2-03/05 | Entradas inválidas e erros — API; partição e valor limite | kWh negativo, distância zero, obrigatórios nulos ou JSON malformado retornam 400 estruturado, sem persistir registro inválido | Código HTTP e payload não preenchidos; anexar resposta e verificação de ausência de gravação para cada entrada | Pendente |
| CT-11 / RF-v2-01 e RNF04/06 | Conectividade local, expiração e relogin — Android/iOS | HTTP apenas nos destinos de desenvolvimento permitidos; ao expirar JWT, limpar sessão Mobile e exigir login sem falha | A fonte cita build Android, mas não apresenta execução em Android/iOS ou dispositivo físico | Não executado |
| CT-12 / RNF02/03 | Responsividade, marca e acessibilidade — Web | Conferir 1366 × 768 e 375 × 812, teclado, foco, contraste, semântica e tokens oficiais | A fonte declara revisão visual e acessibilidade manual pendentes; anexar o roteiro completo nessas condições | Não executado |
| CT-13 / RNF06 | Senhas, segredos e minimização — backend e repositório | Conferir hash seguro, `.env` ignorado, exemplo sem segredos reais e coleta de mobilidade restrita ao necessário | A fonte cita hash e geração local de JWT configurados, mas não anexa a inspeção do banco/repositório. Evidenciar sem expor senhas, tokens ou dados pessoais | Pendente |
| CT-14 / RNF01/05 | Desempenho e Green IT — API e Web | Medir health, listagens e cálculo; examinar payload, polling e assets. Para RNF01, medir também confirmação visual em até 5 s nas condições documentadas | A fonte declara medições formais pendentes; faltam ambiente, volume, procedimento, tempos e análise de recursos | Não executado |

## Rastreabilidade e divergências da fonte

O relatório associa alguns números RF-v2 a funcionalidades diferentes das definidas no projeto. Essa divergência foi normalizada apenas nesta documentação, sem renumerar requisitos nem modificar o Google Docs:

| Caso | Associação na fonte | Correspondência no catálogo do projeto |
|---|---|---|
| CT-04 | RF-v2-04 — deslocamento | RF-v2-03 — registro de atividades |
| CT-06 | RF-v2-06 — histórico de fatores | RF-v2-04/05/06 — fatores, cálculo rastreável e histórico |
| CT-07 | RF-v2-07 — dashboard | RF-v2-06/09 — dashboard/histórico e indicadores |
| CT-08 | RF-v2-08 — metas | RF-v2-07 — metas de redução |
| CT-09 | RF-v2-09 — ações | RF-v2-08 — planos de ação |

| Requisito oficial | Casos do relatório | Homologação documentada |
|---|---|---|
| RF-v2-01 — autenticação e perfis | CT-01, CT-02, CT-11 | Parcial: evidências de API citadas; jornadas por plataforma incompletas |
| RF-v2-02 — organizações e membros | CT-02 | Parcial: API citada; anexos de isolamento/RBAC a conferir |
| RF-v2-03 — registro de atividades | CT-03, CT-04, CT-10 | Pendente de resultados detalhados e integração dos clientes |
| RF-v2-04 — fatores | CT-03, CT-05, CT-06 | Pendente de evidências detalhadas; sem aprovação metodológica de fatores reais |
| RF-v2-05 — cálculo rastreável | CT-03, CT-05, CT-06, CT-10 | Parcial: cálculo sintético citado; resultados do relatório incompletos |
| RF-v2-06 — dashboard e histórico | CT-06, CT-07 | Pendente de evidência detalhada e jornada visual integrada |
| RF-v2-07 — metas | CT-08 | Pendente de evidência detalhada; D-012/P-004 permanece provisória |
| RF-v2-08 — ações | CT-09 | Pendente de evidência detalhada e fluxo entre clientes |
| RF-v2-09 — indicadores ambientais | CT-07 | Comparabilidade e cobertura ainda sem homologação integral |
| RNF01 — desempenho | CT-14 | Não executado no relatório |
| RNF02 — acessibilidade | CT-12 | Não executado no relatório |
| RNF03 — usabilidade/responsividade | CT-12 | Não executado no relatório |
| RNF04 — multiplataforma | CT-11 | Não executado no relatório; build Android não valida Android/iOS |
| RNF05 — Green IT | CT-14 | Não executado no relatório |
| RNF06 — segurança e LGPD | CT-01, CT-02, CT-11, CT-13 | Parcial: implementação citada; inspeção e auditoria pendentes |

Outros ajustes necessários para a próxima execução:

- **CT-01:** a fonte espera novo login após F5 na Web. D-021 e o contrato atual determinam restauração por cookie HttpOnly enquanto a sessão for válida; o Mobile mantém bearer em memória e exige login após reinício. T-23/T-24 e as [evidências da Fase 02](evidencias-fase-02.md) registram a validação Web anterior. Corrigir o roteiro antes de classificar esse comportamento como defeito.
- **CT-05/CT-10:** distinguir ausência de fator compatível (atividade válida fica pendente) de entrada obrigatória inválida (400, sem gravação). Dados obrigatórios ausentes não devem ser usados indistintamente como cenário de pendência.
- **CT-07:** a tabela de execução o marca Pendente, enquanto a matriz da fonte diz Não executado para sua validação visual. Mantém-se Pendente para o caso completo, com a jornada visual sem execução comprovada no relatório.
- **CT-12:** o relatório declara Não executado, mas o repositório contém capturas e verificações amostrais em Chrome, inclusive as de 08/12/2026 com API simulada. Essas evidências são preservadas; não comprovam todo o roteiro, auditoria WCAG/eMAG ou execução nativa Android/iOS.
- **Ambiente Mobile:** para repetir a integração local, fornecer `ACORDE_API_URL` explicitamente. D-027 define uma API hospedada como destino padrão; os endereços locais da fonte não são o padrão atual. Ver [configuração Mobile](../../mobile/README.md).
- **Defeitos e retestes:** a seção de erros da fonte contém somente `File` e retestes Pendentes. Não há defeito específico nem correção/reteste demonstrados por essa tabela; completar logs, causa, correção e nova evidência sem inventar ocorrências.

## Matriz técnica anterior — T-01 a T-26

Os IDs e resultados anteriores foram preservados para rastreabilidade. “Passou” nesta matriz refere-se ao recorte técnico descrito e às execuções históricas, sem aprovar os CTs do relatório. RF-v2-01/02 foram exercitados em PostgreSQL 18 isolado; T-05 a T-12 têm evidências em PostgreSQL 17 isolado com fatores sintéticos; T-13 a T-16 têm cobertura de API adicionada na Fase 7. Ver também as evidências incrementais das fases posteriores.

| ID | Cenário | Resultado esperado | Estado |
|---|---|---|---|
| T-01 | Login válido e perfil/vínculo coerentes | JWT válido, perfil conforme vínculo do banco e leitura limitada à organização | Passou — PostgreSQL 18.6 |
| T-02 | Login inválido ou organização sem vínculo | Resposta genérica 401, sem autenticar nem revelar conta/organização | Passou — PostgreSQL 18.6 |
| T-03 | Colaborador tenta operação exclusiva do gestor | API responde 403; tentativa não depende da interface | Passou — PostgreSQL 18.6 |
| T-04 | Usuário tenta consultar/alterar membro de outra organização | API responde 404; nenhum dado é exposto ou alterado | Passou — PostgreSQL 18.6 |
| T-05 | Gestor registra consumo de energia válido | Atividade e período persistem com organização correta | Passou — PostgreSQL 17 isolado; 20 testes totais |
| T-06 | Colaborador registra deslocamento válido no Mobile | Atividade persiste e aparece no histórico autorizado | Passou na API com conta sintética isolada; fluxo visual em Android/iOS pendente |
| T-07 | Quantidade negativa, unidade incompatível ou dados obrigatórios ausentes | Validação rejeita ou mantém pendente; nenhum cálculo inválido é exibido | Passou — negativo rejeitado; fator incompatível permanece pendente |
| T-08 | Não existe fator aplicável à categoria/região/período | Estado pendente, nunca zero artificial | Passou — PostgreSQL 17 isolado |
| T-09 | Cálculo com fator de teste conhecido | `E = Q × FE` resulta em valor e unidade esperados | Passou — valores decimais sintéticos; precisão persistida |
| T-10 | Fator revisado após cálculo | Histórico preserva fator e resultado anteriores; novo cálculo é versionado | Passou — reprocessamento explícito e snapshot preservado |
| T-11 | Edição/revisão da atividade | Somente registro vigente entra no total; sem duplicação | Passou — revisão explícita cria novo snapshot e substitui o anterior |
| T-12 | Registro duplicado de deslocamento/caronas | Regra de duplicidade evita dupla contagem conforme método aprovado | Parcial — repetição com mesma chave comprovadamente não duplica; chaves diferentes/caronas seguem pendentes conforme D-009 |
| T-13 | Dashboard sem cobertura completa | Total identificado como parcial e lacunas sinalizadas | Passou no endpoint — atividade pendente separada, nota de cobertura e agregação só de válida vigente; revisão Web manual pendente |
| T-14 | Comparação de períodos não equivalentes | Sistema não apresenta redução enganosa; informa comparação indisponível | Parcial — comparação não é calculada nem mostrada; revisão visual ainda pendente |
| T-15 | Base de meta ausente ou igual a zero | Percentual de redução fica indefinido; sem divisão por zero | Passou parcialmente — API aceita base zero e não calcula progresso; teste visual/métrica futura não se aplica ainda |
| T-16 | Ação concluída | Estado operacional atualiza; conclusão não altera emissões sem novo dado | Passou na API — transição/autorização cobertas; cálculo de emissão não é ligado ao estado da ação |
| T-17 | Falha de rede/API | Interface informa erro e permite recuperação sem duplicar envio | Parcial — handling/código de idempotência implementados; teste de falha E2E pendente |
| T-18 | Uso por teclado, leitor de tela e contraste | Fluxos principais têm operação e feedback acessíveis | Não executado — precisa revisão manual nos clientes |
| T-19 | Gestor cadastra colaborador ou gestor | API cria conta e vínculo ativo na própria organização; membro aparece na equipe e autentica com o perfil escolhido | Passou na API, na Web em Chrome e no teste Flutter de criação de gestor com API simulada |
| T-20 | Cadastro sem permissão, com dados inválidos ou e-mail duplicado | API recusa a operação. Envios simultâneos com o mesmo e-mail criam uma única conta e um único vínculo | Passou na API em PostgreSQL 18.6 isolado. A Web exibiu o erro de e-mail duplicado no Chrome. |
| T-21 | Cadastro público de empresa e primeiro gestor | A empresa e a conta são criadas com vínculo de gestor. O novo gestor entra e acessa apenas sua organização | Passou na API em PostgreSQL 18.6 isolado e na Web em Chrome |
| T-22 | Cadastro de empresa com dados inválidos ou e-mail existente | A API recusa a requisição sem criar empresa, usuário ou vínculo adicionais | Passou na API em PostgreSQL 18.6 isolado |
| T-23 | Atualização da página durante sessão Web válida | A sessão é revalidada e o usuário continua autenticado | Passou no Chrome com API e PostgreSQL isolados |
| T-24 | Logout ou mudança de papel em sessão Web | Cookie deixa de autenticar. Alterações sem cabeçalho de proteção são recusadas | Passou na API em PostgreSQL 18.6 isolado; logout também verificado no Chrome |
| T-25 | Editar e excluir emissão própria | Edição gera revisão. Exclusão retira a atividade das consultas e do dashboard e preserva os cálculos | Passou na API em PostgreSQL 18.6 isolado e no Chrome |
| T-26 | Editar e excluir metas, ações e membros | API mantém isolamento organizacional, preserva vínculos, revoga sessões removidas e exclui ações vinculadas à meta | Passou na API em PostgreSQL 18.6 isolado e no Chrome |

## Método e dados de teste

Separar fatores fictícios de testes automatizados e fatores reais aprovados para uso. Identificar qualquer dado de demonstração como fictício. Cobrir unidades, fronteiras de validade temporal/regional, precisão decimal, estados pendente/vigente/substituído, isolamento entre organizações e transições permitidas.

O teste unitário de cálculo deve usar valores conhecidos e verificar a unidade. A atualização do catálogo de fatores não pode alterar silenciosamente cálculos históricos. Comparações devem exigir metodologia e cobertura compatíveis.

Os testes de autenticação usam quatro usuários fictícios em duas organizações semeados em banco isolado; nenhum dado foi incluído na base PostgreSQL preexistente do ambiente. Consulte [`evidencias-fase-02.md`](evidencias-fase-02.md) para expiração/revogação de token, ausência de autenticação, migrações e validação dos clientes.

## Medição de desempenho RNF01

Definir dispositivo, rede, ambiente, volume de dados, operação medida e procedimento repetível. Registrar tempo e evidência para consultas, gravações e dashboard. Não afirmar conformidade sem medições.

## Acessibilidade e segurança

Verificar WCAG 2.1/2.2 A/AA e eMAG aplicáveis, navegação por teclado, rótulos, feedback de erros, contraste, leitor de tela quando possível, autorização no backend, isolamento de organização, minimização de dados e ausência de segredos em logs.

## Registro de execução e fechamento

O refinamento visual D-026 foi verificado em 08/12/2026 com builds/lint/analyze, sete testes de widget Flutter, capturas em Chrome e fixtures sintéticas de API. Inclui tela de 320 px com texto a 150%, estados vazio/erro e amostras de foco/contraste. Ver [evidências do refinamento](evidencias-refinamento-visual.md). Esse recorte não encerra T-18 nem substitui integração com API real, leitor de tela ou dispositivos Android/iOS.

Para concluir os CTs, a equipe deve substituir os campos `File` por evidência acessível e registrar, por execução: data real, responsável, versão/commit, plataforma/dispositivo, ambiente e massa sintética, passos, resultado esperado e obtido, logs/capturas e reteste quando aplicável. Não atribuir a data de revisão documental às execuções do relatório.

O fechamento continua **parcialmente homologado**: faltam resultados dos CTs, validação cruzada dos clientes, Android/iOS, acessibilidade manual, desempenho/Green IT, auditoria de segurança/privacidade, validação piloto e confirmação dos protótipos. Fatores reais e metodologia seguem em P-003; metas/ações em D-012/P-004. Conclusão de ação é indicador operacional, sem comprovar redução ambiental. As entregas incrementais de acessibilidade (Web/Mobile + VLibras) e limites de data (máximo 20 anos para metas/ações) de 10/12/2026 estão registradas em [evidências de acessibilidade e datas](evidencias-acessibilidade-datas.md). Ver [relatório de entrega](relatorio-final-entrega.md).
