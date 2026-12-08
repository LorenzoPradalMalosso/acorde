# Direção visual — Acorde 2.0

**Data:** 8 de dezembro de 2026. **Autoria:** Codex, a pedido do solicitante. **Decisão:** D-026.

## Contexto e objetivo

Uma interface corporativa, sóbria e acessível para registrar atividades, acompanhar estimativas parciais de carbono e organizar ações. O [README](../../README.md) orienta a apresentação do produto. O usuário delegou a escolha visual; a implementação aplica a skill [Corporate, de awesome-design-skills](https://github.com/bergside/awesome-design-skills/tree/main/skills/corporate).

A skill foi instalada no Codex e lida na execução. Seus princípios de hierarquia, grade de 8 pontos, estados explícitos e consistência foram adaptados ao Brand Kit Acorde. As sugestões genéricas de azul, roxo, Open Sans e Poppins da skill são substituídas pela identidade oficial, conforme AGENTS.md. Nenhuma dependência de aplicação foi adicionada.

## Tokens e fundamentos

| Fundamento | Aplicação |
|---|---|
| Paleta | Tokens oficiais de Verde Profundo, Verde Médio, Menta, Verde Claro, Off-white, Grafite, Cinza e Borda |
| Tipografia | Manrope em títulos; Inter nos controles e textos; fontes locais existentes e suas licenças |
| Espaçamento | Ritmo principal de 8, 16, 24 e 32 px; espaçamento adicional conforme contexto e escala de texto |
| Superfícies | Fundo off-white, cartões brancos, bordas sutis; tons derivados dos tokens no modo escuro |
| Forma | Cartões de 16 px; controles de 10 px; sombras discretas na Web |
| Estados | Cores funcionais de erro, alerta e sucesso centralizadas, sempre acompanhadas de texto |
| Contraste em verde profundo | Texto branco e branco com transparência, independente dos tokens que mudam no tema escuro |

Os logotipos são os arquivos oficiais, sem alterações de geometria ou cor. As famílias de fonte e os ativos permanecem locais. Textos longos e indicadores indisponíveis podem ocupar mais de uma linha.

## Regras dos componentes

- **Login:** identidade e proposta do produto sobre a paisagem original à esquerda no desktop Web, com sobreposição verde para legibilidade; formulário em cartão. Em telas estreitas, a marca acompanha o formulário. O Mobile apresenta a mesma hierarquia, sem as faixas decorativas anteriores.
- **Navegação:** contexto da organização no topo Web, item atual destacado no menu lateral e navegação adaptada à largura. No Mobile, barra inferior com ícones e rótulos e separação da área de conteúdo.
- **Dashboard:** destaque para estimativas de teste, cartão separado para fatores aprovados e agrupamento de fontes/pendências. Indicadores ausentes continuam indisponíveis; as unidades, notas de cobertura e limitações permanecem visíveis.
- **Mobile:** início com último deslocamento calculado, atalhos para registro e ações e quantidade de ações abertas. Conteúdo rolável e cartões com preenchimento consistente.
- **Formulários:** rótulos persistentes, contorno legível, foco evidente e erro associado à mensagem existente. Botões com estados desabilitado/carregando; nenhuma nova regra de cálculo ou autorização.
- **Histórico, fatores e metas:** cabeçalhos claros, linhas e agrupamentos com maior espaçamento, tabelas com rolagem interna e ações com rótulos explícitos. Progresso operacional não é apresentado como redução de emissões.
- **Interações:** hover e active na Web, foco de teclado, feedback Material no Mobile e preferência de movimento reduzido respeitada na Web.

## Acessibilidade e critérios verificáveis

- Controles principais Web têm altura mínima de 44 px; botões Mobile têm alvo mínimo de 48 px. Links textuais e controles em tabelas também precisam de espaço para uso por toque.
- Navegação e formulários mantêm rótulos, semântica, feedback de erro e indicação textual dos estados.
- O tema escuro deve manter contraste de texto também nos blocos com fundo verde profundo fixo. O roteiro visual verifica amostras desses pares com razão mínima de 4,5:1.
- Não deve haver rolagem horizontal do documento Web em 320, 390, 768 e 1440 px. Tabelas podem rolar dentro da própria região.
- No Flutter, login, início e abertura do formulário devem funcionar em 320 px com texto a 150%, nos dois temas, sem exceções de overflow nos testes.
- Os checks automatizados são amostrais. Leitor de tela, teclado completo, alto contraste, zoom e dispositivos Android/iOS continuam exigindo revisão específica.

## Conteúdo e tom

Usar frases curtas e termos concretos: “Registrar deslocamento”, “Ver histórico” e “Sem cálculo válido”. Conforme D-028, usar “Total de emissões estimadas” no dashboard e “Emissões estimadas” no Mobile, preservando as notas de cobertura parcial e a identificação da origem dos fatores nos detalhes. Não prometer redução ambiental sem dados comparáveis nem substituir pendência por zero.

## Migração e padrões a evitar

A direção refina a apresentação de D-013. Após o feedback do solicitante em 08/12/2026, a paisagem original foi restaurada no login Web, mantendo a hierarquia e os componentes refinados. As faixas decorativas do Mobile deixam de ser exibidas. Os arquivos históricos permanecem no repositório. Não introduzir novas tonalidades por tela, trocar fontes, redesenhar a marca, acrescentar animações decorativas ou instalar bibliotecas de componentes para reproduzir controles já existentes.

## Checklist de revisão

- [x] Inspecionar amostras das capturas nos temas e larguras cobertos.
- [x] Executar build e lint Web, analyze e testes Flutter.
- [x] Verificar vazios, falha de API, foco e amostras de contraste dos blocos em verde profundo.
- [x] Conferir 320 px e texto ampliado sem ocultar o caminho de registro.
- [ ] Validar em Android/iOS e com leitores de tela antes de declarar conformidade.

Resultados e limites de execução em [evidências do refinamento](../testes/evidencias-refinamento-visual.md).
