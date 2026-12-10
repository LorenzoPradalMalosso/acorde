# Relatório final de entrega e diagnóstico de testes — Acorde 2.0

**Revisão documental:** 10 de dezembro de 2026

**Escopo:** consolidação do relatório de prática e diagnóstico da equipe e das evidências técnicas existentes

**Estado:** parcialmente homologado, conforme o relatório fornecido; validações manuais, visuais, metodológicas e operacionais continuam pendentes.

## Base do diagnóstico

Esta revisão utiliza o [Relatório de Prática e Diagnóstico de Testes — Acorde](https://docs.google.com/document/d/16DUghwjAgeoO6jGor9rHxy16Ip1Lu6KJ6cNZahCYUK0/edit), fornecido pelo solicitante. A fonte não informa uma data de execução válida (`00/00/00`) e mantém diversos resultados e anexos como `File`. A revisão de 10/12/2026 é documental: nenhum teste do sistema foi reexecutado para produzi-la.

Na tabela de execução do relatório, CT-01 a CT-10 e CT-13 estão **Pendentes**; CT-11, CT-12 e CT-14 estão **Não Executados**. Não há caso marcado como Passou ou Falhou. O checklist assinala ambiente implementado e verificações automatizadas executadas, ainda com logs a anexar. O preenchimento dos resultados funcionais, a conferência de isolamento/RBAC e as validações manuais permanecem em aberto.

## Entrega

O repositório contém backend Spring Boot, PostgreSQL/Flyway, cliente Web React, aplicativo Flutter, contratos da API, Compose de desenvolvimento e preparação de produção, CI e documentação de execução. A presença da implementação e os builds não concluem a homologação dos fluxos integrados.

A demonstração usa dados e fatores sintéticos, sem comprovar resultado ambiental real. O perfil `local-demo` cria contas de exemplo quando as tabelas de organizações, usuários e membros estão vazias; a carga dos fatores fictícios de teste é documentada separadamente na metodologia. A aprovação de fontes reais e do método permanece em P-003. A conclusão de uma ação representa andamento operacional e não comprova redução de emissões.

## Casos de teste e evidências da entrega

A matriz usa os requisitos oficiais do Acorde 2.0. Os IDs CT e os estados vêm da tabela de execução do relatório da equipe. A coluna de resultados registra o que é verificável nas evidências do projeto e o que falta para fechar cada caso. [Rastreabilidade completa e divergências da fonte](plano-testes.md#rastreabilidade-e-divergências-da-fonte)

| Caso, requisito e plataforma | Verificação esperada | Resultado documentado e pendência | Estado no relatório |
|---|---|---|---|
| CT-01 · RF-v2-01 · Web e Mobile | Entrar com perfil correto, restaurar a sessão Web válida após F5 e exigir login após reinício do Mobile. | A API aceitou o login de gestor. No Chrome, a sessão foi restaurada duas vezes e o logout impediu nova restauração. Falta evidência de reinício e expiração no Mobile. [Fase 02](evidencias-fase-02.md#persistência-da-sessão-web) | Pendente |
| CT-02 · RF-v2-01/02 · API, Web e Mobile | Bloquear recurso de outra organização e operações exclusivas do gestor para colaboradores. | O teste HTTP registrou 403 para colaborador e 404 para leitura de outra organização. Falta conferir a matriz completa e anexar os registros HTTP da execução da equipe. [Fase 02](evidencias-fase-02.md#backend-e-postgresql) | Pendente |
| CT-03 · RF-v2-03/04/05 · Web | Salvar energia com kWh, período e rede, aplicando o fator versionado compatível. | Registro com fator sintético salvo no Chrome com API e banco isolados. A seleção de fator aprovado foi verificada na API com fixture. Falta anexar a jornada exigida pelo relatório. [Fase 02](evidencias-fase-02.md#seleção-de-fator-de-energia) | Pendente |
| CT-04 · RF-v2-03 · Web e Mobile | Registrar deslocamento na API compartilhada, vinculado ao autor e à organização. | O registro com e sem fator compatível tem cobertura na API. Falta evidência do envio e da consulta entre Web e Mobile nativo. [Fases 08–09](evidencias-fases-08-09.md#cadastro-de-deslocamento-na-web-d-014) | Pendente |
| CT-05 · RF-v2-04/05 · API | Aplicar `E = Q × FE` com fator compatível e manter pendência sem resultado numérico na ausência de fator. | A demonstração de 26/11 registrou **10 kg CO₂e para 100 kWh** e **5 kg CO₂e para 100 passageiro-km**, com o fator sintético `TESTE-LOCAL-1`. A suíte cobre pendência e recálculo. Faltam os payloads da execução da equipe. [Fases 08–09](evidencias-fases-08-09.md#verificação-dos-cálculos-em-26-de-novembro-de-2026) | Pendente |
| CT-06 · RF-v2-04/05/06 · API e Web | Preservar valor e fator utilizados no cálculo anterior após mudança de versão. | A suíte verificou revisão, troca de fator e preservação do histórico. Faltam consultas antes/depois e verificação da exibição dos metadados na Web. [Fase 03](evidencias-fase-03.md#execução-automatizada) | Pendente |
| CT-07 · RF-v2-06/09 · Web | Somar registros válidos vigentes, indicar cobertura parcial e sinalizar comparação indisponível. | A API verificou filtro temporal, isolamento e agregação de válidos e pendentes. Há captura com API simulada. Falta a jornada integrada com API e dados de dois períodos. [Fases 05–07](evidencias-fases-05-07.md#validações-executadas), [captura Web](../prototipos/capturas/2026-12-08/web-dashboard-1440.png) | Pendente |
| CT-08 · RF-v2-07 · Web | Criar e listar meta com período-base, alvo e prazo na organização. | Há teste de API de criação de meta com base zero e verificação Web de edição e exclusão. Em 10/12/2026 foi identificado e corrigido limite de datas (máximo 20 anos e piso em 2000-01-01), coberto por `DateBoundsTest`; falta evidência do roteiro completo e reexecução PostgreSQL. [Fases 05–07](evidencias-fases-05-07.md#validações-executadas), [Acessibilidade e datas](evidencias-acessibilidade-datas.md) | Pendente |
| CT-09 · RF-v2-08 · Web e Mobile | Atribuir ação, atualizar estado pelo responsável e acompanhar o progresso operacional. | A API verificou a sequência planejada → em andamento → concluída e a restrição ao responsável. Falta comprovar o fluxo entre interfaces. [Fases 08–09](evidencias-fases-08-09.md#ações-atribuídas-na-web-d-015) | Pendente |
| CT-10 · RF-v2-03/05 · API | Rejeitar entradas inválidas com 400 estruturado e sem persistência. | A suíte cobre consumo negativo; `DateBoundsTest` cobre datas extremas em atividades, metas e ações. Faltam os registros por entrada do roteiro (distância zero, obrigatórios nulos, JSON malformado e integração PostgreSQL). [Fase 03](evidencias-fase-03.md#execução-automatizada), [Acessibilidade e datas](evidencias-acessibilidade-datas.md) | Pendente |
| CT-11 · RF-v2-01 e RNF04/06 · Android/iOS | Validar conexão local, expiração e novo login nos alvos nativos. | Há registro de compilação do APK. Falta execução em Android/iOS com registro de dispositivo, transporte e expiração. [Fases 08–09](evidencias-fases-08-09.md#finalização-local-em-24-de-novembro-de-2026) | Não executado |
| CT-12 · RNF02/03 · Web | Verificar responsividade, teclado, foco, contraste, semântica e identidade visual. | Em 10/12/2026 foram adicionados painel de acessibilidade (Web/Mobile), VLibras na Web, alto contraste, escala de texto, leitura espaçada, diálogos acessíveis e testes de guidelines Flutter (`9/9`). Faltam execução do roteiro em 1366 × 768 / 375 × 812 e auditoria manual com leitores de tela. [Acessibilidade e datas](evidencias-acessibilidade-datas.md) | Não executado |
| CT-13 · RNF06 · Backend e repositório | Verificar hash seguro, configuração local de segredos e minimização da coleta. | Há evidência de BCrypt em banco isolado e registro de que o deslocamento dispensa GPS e endereço. Falta concluir a inspeção documentada do banco e do repositório. [Fase 02](evidencias-fase-02.md#backend-e-postgresql), [Fases 05–07](evidencias-fases-05-07.md#alterações-entregues) | Pendente |
| CT-14 · RNF01/05 · API e Web | Medir respostas, confirmação visual e uso de recursos em condições reproduzíveis. | O health check retornou HTTP 200. Faltam tempos de resposta, confirmação visual em até 5 s nas condições documentadas e avaliação de Green IT. [Fases 08–09](evidencias-fases-08-09.md#finalização-local-em-24-de-novembro-de-2026), [RNF01/05](../requisitos/requisitos-nao-funcionais.md) | Não executado |

## Anexos técnicos

- **Ambiente e execução:** instruções de PostgreSQL, API, Web e Mobile, massa sintética e comandos das verificações. [Guia de demonstração](../../iniciar.md)
- **Autenticação, isolamento e sessão Web:** resultados da execução HTTP e testes de integração em PostgreSQL. [Evidências da Fase 02](evidencias-fase-02.md)
- **Cálculo e integração:** comandos, ambiente, cobertura, dados sintéticos e resultados históricos. [Fase 03](evidencias-fase-03.md), [Fases 05–07](evidencias-fases-05-07.md), [Fases 08–09](evidencias-fases-08-09.md)
- **Interface:** capturas da Web e do Flutter no Chrome com API simulada e verificações pontuais de responsividade, foco e contraste. [Capturas e verificações](evidencias-refinamento-visual.md#capturas-selecionadas)

### Extrato dos resumos Maven disponíveis

Os arquivos de resumo do Maven Surefire foram localizados em `backend/target/surefire-reports/` e têm data de modificação de 03/12/2026. O extrato abaixo copia os contadores desses arquivos locais para esta entrega. O commit da execução não está identificado nos resumos consultados.

| Classe registrada | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| `AuthenticationApiIntegrationTest` | 40 | 0 | 0 | 0 |
| `EmissionCalculationTest` | 5 | 0 | 0 | 0 |
| `FactorMigrationIntegrationTest` | 1 | 0 | 0 | 0 |
| **Total** | **46** | **0** | **0** | **0** |

Os contadores são de uma execução histórica e pertencem à suíte técnica. Os arquivos locais de build não são necessários para consultar este extrato. Para reproduzir a suíte em PostgreSQL temporário, use `backend/scripts/test-postgres.ps1`. [Guia de verificações](../../iniciar.md#6-executar-as-verificações)

## Checklist de entrega e homologação

- [x] Consolidar CT-01 a CT-14 com requisitos, resultado documentado e estado da fonte.
- [x] Referenciar preparação local, verificações automatizadas registradas e capturas disponíveis.
- [x] Vincular a evidência técnica de isolamento e autorização por papel aos casos correspondentes.
- [ ] Registrar a data real, versão/commit, responsáveis e resultados da rodada de homologação da equipe. Substituir os campos `File` pelos logs e capturas pertinentes quando disponíveis.
- [ ] Conferir a matriz de papéis e concluir as jornadas integradas em navegador e Android/iOS, incluindo expiração, falha de rede e recuperação.
- [ ] Concluir a auditoria de acessibilidade, a medição de desempenho e Green IT e a revisão de segurança e privacidade.
- [ ] Validar recorte acadêmico, piloto, protótipos, metodologia e fontes reais (P-001/P-002/P-003/P-008). Revisar as regras provisórias de metas e ações (D-012/P-004).

A seção de defeitos do relatório fonte contém campos de anexo sem identificação e retestes pendentes. A equipe ainda precisa registrar as ocorrências, correções e retestes quando houver evidência. Para a demonstração acadêmica, use uma base isolada e fatores sintéticos. Para uma publicação, consulte os requisitos de assinatura, TLS, segredos, monitoramento e recuperação. [Preparação de implantação](../implantacao-preparacao.md)

**Status registrado:** parcialmente homologado, com 11 casos pendentes e 3 não executados. O material de entrega reúne as evidências disponíveis e indica as validações ainda em aberto.

## Como iniciar a demonstração

Use o guia de execução local para preparar o banco, iniciar a API e a Web, carregar as contas de exemplo e apontar o Mobile para a mesma API. É possível demonstrar energia, deslocamento, total parcial e andamento das ações com dados sintéticos. [Guia de demonstração](../../iniciar.md)
