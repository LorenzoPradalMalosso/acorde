# Evidências — Acessibilidade (Web e Mobile) e Limites de Data

**Data:** 10 de dezembro de 2026  
**Escopo:** implementação de recursos de acessibilidade (RNF02 — WCAG 2.1/2.2 A/AA e eMAG) nos clientes Web e Mobile e correção do defeito de limite de datas identificado durante teste funcional em metas, ações e atividades (CT-08 / CT-10 / T-07).

## 1. Recursos de acessibilidade implementados

### Frontend Web (`frontend/src/`)
- **Central de Acessibilidade (`accessibility.tsx` / `accessibilityContext.ts`):** botão dedicado **Acessibilidade** no cabeçalho e na tela de entrada (atalho `Alt + A`), com persistência em `localStorage` (`acorde-a11y`).
  - **Tamanho do texto:** Padrão (`100%`), Grande (`115%`) e Extra (`130%`).
  - **Alto contraste:** variantes dedicadas para temas claro e escuro em `index.css` e `App.css`, com reforço de bordas e anéis de foco.
  - **Reduzir animações:** controle manual somado a `@media (prefers-reduced-motion: reduce)`.
  - **Espaçamento de leitura:** ampliação de altura de linha e espaçamento entre letras/palavras.
  - **Tradutor em Libras (VLibras):** carregamento sob demanda do widget oficial (`https://vlibras.gov.br/app/vlibras-plugin.js`) quando ativado pelo usuário, com aviso de estado em tempo real.
- **Semântica, foco e eMAG (`App.tsx`, `DashboardPage.tsx`, `CarbonPages.tsx`, `GoalsActionsPage.tsx`, `MembersPage.tsx`):**
  - Barra de links de salto (`.skip-links`): ir para `#main-content`, `#main-nav` e abrir acessibilidade.
  - Atualização dinâmica de `document.title` e anúncios de navegação/preferências em região `aria-live="polite"`.
  - Substituição de `window.confirm` por `<ConfirmDialog>` modal acessível com retorno de foco.
  - Retorno de foco ao fechar `CalculationDialog` e `PlanDialog`, e movimentação de foco ao editar membro em `MembersPage`.
  - Menu de conta acessível com fechamento via `Esc` e clique externo.
  - Tabelas com `<caption>` oculto visualmente (`.sr-only`), indicação `(abre em nova aba)` em links externos e descrição acessível no gráfico de rosca e tendência do dashboard.

### Aplicativo Mobile Flutter (`mobile/lib/`)
- **Central de Acessibilidade (`accessibility.dart`, `main.dart`, `acorde_theme.dart`, `screens.dart`):** botão de acessibilidade na tela de login, início, perfil de gestor e perfil de colaborador.
  - **Tamanho do texto** (`100%`, `115%`, `130%`), **Alto contraste** (claro/escuro), **Reduzir animações** e **Espaçamento de leitura** aplicados via `MediaQuery` (`textScaler`, `disableAnimations`, `highContrast`) e `acordeTheme`.
- **Semântica (`screens.dart`):** agrupamento semântico em cartões clicáveis (`_Surface`), exclusão de ícones decorativos redundantes (`ExcludeSemantics`), rótulos descritivos por etapa em `_actionDetail` e `tooltip` contextual no menu de membros.

## 2. Achado de teste e correção — Limite de datas (CT-08 / CT-10)

- **Defeito observado em teste exploratório:** o formulário de metas aceitava qualquer ano futuro (como +100 anos) ou datas muito antigas, validando apenas se o início do período-base era posterior ao fim.
- **Correção aplicada:**
  - **Backend (`DateBounds.java`, `GoalService.java`, `ActionService.java`, `CarbonActivityService.java`):**
    - Piso mínimo de `2000-01-01` para períodos e prazos.
    - Teto máximo de **20 anos** a partir da data atual para metas (`basePeriodStart`, `basePeriodEnd`, `dueDate`) e ações (`dueDate`), exigindo ainda que o prazo da meta seja igual ou posterior ao fim do período-base.
    - Teto máximo de **5 anos** a partir da data atual para períodos de atividades operacionais (cobrindo o lote sintético até 2030 e bloqueando anos inválidos como `2126`).
  - **Web e Mobile (`format.ts`, `GoalsActionsPage.tsx`, `CarbonPages.tsx`, `mobile/lib/main.dart`):** aplicação de `min`/`max` nos campos `type="date"` e mensagens de erro claras antes do envio.

## 3. Verificações executadas em 10/12/2026

| Verificação | Resultado e alcance |
|---|---|
| `frontend`: `npm run lint` (Oxlint) | Passou: 0 avisos e 0 erros em 12 arquivos. |
| `frontend`: `npm run build` (`tsc -b && vite build`) | Passou: build de produção gerado sem erros. |
| `mobile`: `flutter analyze --no-pub` | Passou: `No issues found!`. |
| `mobile`: `flutter test --no-pub` | Passou: 9 testes aprovados (7 anteriores + 2 novos testes de acessibilidade, incluindo `androidTapTargetGuideline`, `iOSTapTargetGuideline`, `labeledTapTargetGuideline` e `textContrastGuideline` na tela de login). |
| `backend`: `.\mvnw.cmd -o test "-Dtest=DateBoundsTest,EmissionCalculationTest"` | Passou: 8 testes unitários (`DateBoundsTest`: 3; `EmissionCalculationTest`: 5), 0 falhas, 0 erros, 0 ignorados. |

## 4. Limites e pendências mantidos

- O daemon do Docker não estava em execução neste ambiente; portanto, `AuthenticationApiIntegrationTest` (integração com PostgreSQL, incluindo o novo cenário de meta +10/+100 anos) não foi reexecutado nesta rodada.
- A validação manual com leitores de tela (NVDA/TalkBack/VoiceOver), tradução em tempo real do VLibras em navegador com acesso à internet e testes em dispositivo físico Android/iOS continuam necessários para encerramento completo de CT-11 e CT-12.
