# Evidências — refinamento visual Web e Mobile

**Data:** 8 de dezembro de 2026. **Responsável:** Codex, a pedido do solicitante.

**Branch local:** `feat/refinamento-visual-web-mobile`, criada a partir de `feat/cadastro-membros` com working tree limpo. Alterações locais para revisão, sem push, merge ou publicação.

## Escopo

D-026 e [direção visual](../prototipos/direcao-visual.md): apresentação das telas existentes, hierarquia do dashboard, login, navegação, cartões, tabelas, formulários e temas. Requisitos de apresentação RF-v2-01–09 e RNF02–05. Nenhum endpoint, fator, cálculo, regra de autorização ou dependência de aplicação foi alterado. P-003 e P-004 conservam seu estado.

A skill [Corporate](https://github.com/bergside/awesome-design-skills/tree/main/skills/corporate) foi instalada em `~/.codex/skills/corporate`, com SKILL.md, DESIGN.md e licença MIT. O instalador Python não pôde executar por ausência de Python; os arquivos foram baixados diretamente do mesmo repositório. As orientações foram adaptadas à paleta e às fontes oficiais Acorde.

## Verificações

| Verificação | Resultado e alcance |
|---|---|
| `npm run build` em `frontend/` | Passou: TypeScript e Vite 8.3.8; CSS gerado de 23,79 kB / 5,88 kB gzip |
| `npm run lint` em `frontend/` | Passou: Oxlint |
| `flutter analyze --no-pub` em `mobile/` | Passou: sem problemas na implementação visual |
| `flutter test --no-pub` em `mobile/` | Passou: 7 testes, incluindo os 5 anteriores e 2 cenários novos de layout |
| `flutter build web --no-pub` em `mobile/` | Passou: build de apoio à revisão visual do Flutter no Chrome |
| Roteiro visual Web | Login, dashboard, histórico, energia, metas, equipe e fatores em 1440, 768, 390 e 320 px; inclui tema escuro e dashboard vazio/com falha simulada |
| Foco e contraste Web | Indicação `:focus-visible` após Tab; amostras de texto no login escuro, cartão principal e navegação ativa com razão mínima de 4,5:1 |
| Roteiro visual Flutter | Login, início, início escuro e abertura de deslocamento em 390 e 320 px, no Chrome; não é execução nativa Android/iOS |
| Layout Flutter ampliado | Login, início, rolagem até o atalho e abertura do formulário em 320 × 700 px e texto a 150%, nos dois temas, sem exceções de overflow |
| Revisão visual | Amostras de login, dashboard, metas, início Mobile e formulário Mobile; correção de contraste em fundos fixos e organização dos indicadores estreitos |

O roteiro usa **exclusivamente fixtures sintéticas**, com contas `example.test`, fator/resultado fictício e ações identificadas como teste. As requisições da API são interceptadas no navegador; o banco e a API reais não são acessados. Os números das capturas não são resultados ambientais ou de piloto. Tabelas podem rolar internamente; as verificações Web recusam rolagem horizontal do documento.

A execução final completa de `check-visual.mjs` terminou com código 0: 52 capturas, sem falha nas asserções de overflow, foco ou contraste e sem erros JavaScript de página capturados. A análise final direta do Dart (`dart analyze mobile`, pelo executável do SDK) também terminou sem problemas após a inclusão dos testes de layout.

Durante a preparação, os novos roteiros precisaram de ajustes de seletores, digitação e rolagem: títulos Web/Mobile diferem, os cartões do ListView são construídos sob demanda, e o deslocamento usa TextField. Os resultados acima se referem às execuções corrigidas. O teste de widget verifica hit test do atalho antes de abrir o formulário.

## Reprodução

```powershell
# Em frontend/
npm run build
npm run lint

# Em mobile/
flutter analyze --no-pub
flutter test --no-pub
flutter build web --no-pub

# Na raiz: informar uma instalação local de playwright-core usada para QA.
node frontend/scripts/check-visual.mjs C:\caminho\node_modules\playwright-core\index.mjs
```

O roteiro [check-visual.mjs](../../frontend/scripts/check-visual.mjs) serve apenas os builds locais em portas aleatórias de loopback, abre o Chrome headless e encerra os recursos ao final. Não adiciona Playwright às dependências do produto. Nesta execução foi reutilizada a instalação de `playwright-core` 1.65.1 já disponível em uma pasta temporária de QA. Para outro ambiente, informar o caminho do módulo; `ACORDE_CHROME_PATH` permite indicar outro Chrome/Chromium instalado.

As capturas ficam em `%TEMP%/acorde-visual-20261208`, ou no diretório indicado por `ACORDE_VISUAL_OUTPUT`. `--mobile-only` após o caminho do módulo executa somente o Flutter; a etapa Mobile depende do build em `mobile/build/web`. A etapa Web tem 44 capturas e a Mobile tem 8. Os testes são de apresentação com API simulada e não substituem testes de integração.

## Capturas selecionadas

Todas usam dados sintéticos para revisão visual:

- [Login Web](../prototipos/capturas/2026-12-08/web-login-1440.png)
- [Dashboard Web](../prototipos/capturas/2026-12-08/web-dashboard-1440.png)
- [Dashboard Web escuro](../prototipos/capturas/2026-12-08/web-dashboard-escuro-1440.png)
- [Início Mobile](../prototipos/capturas/2026-12-08/mobile-inicio-390.png)
- [Início Mobile escuro](../prototipos/capturas/2026-12-08/mobile-inicio-escuro-390.png)
- [Deslocamento Mobile em 320 px](../prototipos/capturas/2026-12-08/mobile-deslocamento-320.png)

## Limites e pendências

Validação nativa em Android/iOS, leitores de tela, teclado completo, alto contraste e zoom do navegador permanecem pendentes. As verificações de contraste são amostrais, e ausência de overflow no documento Flutter não garante ausência de recorte no canvas; por isso foram usados também testes de widget e inspeção de capturas. Não se declara conformidade integral WCAG/eMAG, aceite acadêmico ou validação ambiental. Não houve execução adicional de testes de backend, pois esta fatia altera somente apresentação e documentação.

## Ajuste após feedback — paisagem no login Web

Em 08/12/2026, o solicitante preferiu a tela de entrada com a imagem anterior. A paisagem local `floresta-acorde.jpg` foi restaurada como fundo do painel do login, sob uma sobreposição verde. Os demais componentes refinados foram preservados. A captura de login vinculada acima foi atualizada.

Validação deste ajuste: `npm run build` e `npm run lint` passaram. O Chrome headless carregou e decodificou a imagem e verificou o login em 1440, 768, 390 e 320 px nos dois temas (8 capturas), sem rolagem horizontal do documento nem erros JavaScript de página. A versão desktop foi inspecionada visualmente. O cálculo de contraste baseado em cores CSS não avalia os pixels da fotografia; a inspeção não representa auditoria integral de contraste. Não foram repetidos testes Mobile ou de backend para esta alteração restrita ao fundo Web.

## Rótulos das estimativas — D-028

A pedido do solicitante, em 08/12/2026 os resultados passaram a usar “Total de emissões estimadas” na Web e “Emissões estimadas” no Mobile; mensagens de cadastro/atualização e valores do histórico deixaram de exibir “teste”. A origem dos fatores, as notas de cobertura e os dados do cálculo foram preservados. Build e lint Web, análise Dart e os 7 testes Flutter passaram. Não foram adicionados testes para substituições textuais. As capturas anteriores de dashboard e início Mobile são históricas e antecedem esta troca de rótulos.
