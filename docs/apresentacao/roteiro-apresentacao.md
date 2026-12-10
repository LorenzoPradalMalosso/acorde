# Storyboard visual da apresentação — Acorde 2.0

Este documento especifica o conteúdo e a composição visual de cada slide. Não inclui roteiro de fala. A proposta tem 18 slides em formato 16:9; pode ser reduzida se o tempo da turma for curto, mantendo problema, produto, funcionamento, arquitetura, demonstração, validação e limites.

## Direção visual do deck

### Identidade e componentes

- **Marca:** usar o logo oficial em SVG de `assets/branding/Acorde_Brand_Kit/logos/svg/acorde-horizontal-digital.svg`. Aplicar os tokens da marca descritos em `assets/branding/Acorde_Brand_Kit/tokens/acorde.css` e seguir `assets/branding/Acorde_Brand_Kit/documentacao/GUIA_DA_MARCA.md`.
- **Paleta:** Verde Profundo `#0F3D34` para títulos e áreas de destaque; Verde Médio `#1F6B58` para ações; Menta `#7FD8B0` somente em elementos grandes/ícones, nunca em texto pequeno sobre branco; Verde Claro `#E8F6F0` e Off-white `#F7FAF8` como superfícies; Grafite `#1F2A28` para texto e Cinza `#66746D` para texto secundário. Cores de erro/alerta devem manter seu sentido funcional.
- **Tipografia:** Manrope em títulos; Inter em corpo, rótulos e tabelas. Como ponto de partida para tela 16:9: títulos 30–36 pt, texto principal 20–24 pt, rótulos e referências nunca abaixo de 14 pt.
- **Grade:** margens generosas e grade de 12 colunas; alinhar títulos, capturas, diagramas e cartões. Cada slide deve ter uma ideia principal, no máximo 3–5 blocos de texto curtos e bastante espaço vazio.
- **Código:** mostrar de 4 a 8 linhas reais, com fonte monoespaçada, fundo Grafite/Verde Profundo e realce de no máximo duas linhas. Ao lado, colocar uma explicação curta e a referência clicável `arquivo:linha`. Não colar um arquivo inteiro nem reescrever código como se fosse implementação.
- **Logos de tecnologia:** usar o símbolo/wordmark oficial de cada tecnologia, preservando cor e proporção. Não misturar logos em tamanhos diferentes: alinhar em cartões com o mesmo espaço visual e sempre escrever o nome por extenso. Logos não substituem as descrições de função.
- **Acessibilidade do deck:** contraste legível, nunca depender apenas de cor, não usar texto pequeno em screenshots, descrever gráficos com título/legenda e inserir texto alternativo em imagens se a ferramenta de slides permitir.

### Estrutura recorrente

1. Título curto no topo esquerdo.
2. Conteúdo principal em uma composição assimétrica de duas áreas (aprox. 7/5 colunas) ou um diagrama central.
3. Rodapé discreto com “Acorde 2.0”, número do slide e referência do repositório quando houver código/evidência.
4. Usar transição simples; evitar animação decorativa, sombras pesadas e fundos com textura.

## Roteiro slide a slide

### Slide 1 — Acorde 2.0

**Título exibido:** Acorde 2.0  
**Subtítulo:** Monitoramento da pegada de carbono operacional  
**Também incluir:** integrantes, curso/turma, instituição e data da apresentação.

**Composição:** fundo Off-white; faixa vertical Verde Profundo à esquerda ocupando cerca de 20% da tela; logo oficial grande no centro-esquerda; título e subtítulo alinhados na metade direita. Um único detalhe gráfico abstrato de linhas conectadas pode sugerir “sintonia”, sem redesenhar o monograma.

**Elementos:** logo horizontal Acorde; ícones pequenos de energia, mobilidade e metas. Sem logos de tecnologia ainda.

**Arquivo de marca:** `assets/branding/Acorde_Brand_Kit/logos/svg/acorde-horizontal-digital.svg`.

### Slide 2 — O desafio

**Título exibido:** Como acompanhar as emissões da rotina de trabalho?

**Texto do slide:**

- Dados de fontes diferentes dificultam uma visão conjunta.
- Sem histórico e contexto, fica difícil acompanhar a evolução.
- Organizar ações exige conectar indicadores a responsáveis e prazos.

**Composição:** três cartões horizontais grandes, cada um com um ícone e uma frase. À direita ou na base, uma pergunta em faixa Verde Profundo: **“Como tornar visíveis fontes selecionadas e apoiar ações de redução?”**

**Visual:** ícones lineares de documento, gráfico e lista de tarefas; sem números ou alegações de impacto que não tenham pesquisa de campo para sustentar.

### Slide 3 — A proposta

**Título exibido:** Um fluxo colaborativo para acompanhar fontes selecionadas

**Texto do slide:** “Registrar → estimar → acompanhar → organizar ações”.

**Composição:** quatro etapas em uma linha de leitura da esquerda para a direita, conectadas por uma linha fina. Usar cartões claros, ícones Verde Médio e um indicador de cobertura parcial no último cartão.

**Rótulos dos cartões:**

1. Registrar energia e deslocamentos.
2. Validar dados e fator compatível.
3. Acompanhar histórico e estimativas.
4. Organizar metas e ações.

**Chamada lateral:** “MVP focado em energia elétrica e deslocamento casa–trabalho.”

### Slide 4 — Quem usa e o que cada perfil faz

**Título exibido:** Duas experiências, uma mesma organização

**Composição:** tela dividida em duas colunas com silhuetas/ícones de perfil, sem fotos de pessoas genéricas.

**Coluna Gestor:** registra consumo de energia; acompanha dashboard e histórico; gerencia equipe; cria metas e atribui ações.

**Coluna Colaborador:** registra deslocamento casa–trabalho; consulta o próprio histórico; vê e atualiza ações atribuídas.

**Faixa inferior:** “A autorização é verificada pela API, além dos controles da interface.”

### Slide 5 — Escopo do MVP

**Título exibido:** Um recorte claro para a primeira versão

**Composição:** dois painéis lado a lado, com o painel incluído ocupando mais espaço.

**Painel “Incluído no recorte”:** autenticação e organizações; energia elétrica; deslocamento casa–trabalho; fatores e cálculo rastreáveis; dashboard parcial; metas e ações.

**Painel “Fora do recorte inicial”:** inventário corporativo completo; GPS/endereço automáticos; compensações e créditos; frota própria, viagens, papel, resíduos e demais fontes.

**Nota pequena, mas legível:** “O escopo acadêmico e a necessidade em campo ainda precisam de validação.”

### Slide 6 — Fluxo completo do sistema

**Título exibido:** Da atividade ao acompanhamento

**Diagrama central:**

```text
Gestor / Colaborador
        ↓ registra
Web ou Mobile
        ↓ REST/JSON
API valida perfil, organização e dados
        ↓ consulta fator compatível
Cálculo versionado ou estado PENDENTE
        ↓ persiste
PostgreSQL
        ↓ agrega registros válidos vigentes
Dashboard + histórico + metas/ações
```

**Tratamento visual:** usar ícones simples de usuário, navegador/celular, servidor, banco e painel; verde para fluxo normal e âmbar para o ramo “dados/fator insuficientes → PENDENTE”. Colocar a regra “sem fator compatível não há zero artificial” em uma chamada destacada.

### Slide 7 — Demonstração visual do produto

**Título exibido:** O produto em uso

**Composição:** mosaico editorial de três capturas: Web Dashboard (maior, à esquerda); Web login ou registro de energia (superior direita); tela Mobile de início/deslocamento (inferior direita). Incluir moldura de navegador/celular apenas se não reduzir a legibilidade.

**Rótulos sobre as capturas:** “Dashboard parcial”, “Registro Web”, “Registro Mobile”.

**Arquivos disponíveis:**

- `docs/prototipos/capturas/2026-12-08/web-dashboard-1440.png`
- `docs/prototipos/capturas/2026-12-08/web-login-1440.png`
- `docs/prototipos/capturas/2026-12-08/mobile-inicio-390.png`
- `docs/prototipos/capturas/2026-12-08/mobile-deslocamento-320.png`

**Nota junto às imagens:** “Capturas de interface; conferir versão e ambiente antes de apresentá-las como demonstração integrada.” Se exibirem valores, adicionar “dados/fatores sintéticos de teste”.

### Slide 8 — Arquitetura em uma tela

**Título exibido:** Clientes Web e Mobile usam a mesma API

**Diagrama:**

```text
┌─────────────────┐     ┌─────────────────┐
│ Web             │     │ Mobile          │
│ React + TS      │     │ Flutter         │
└────────┬────────┘     └────────┬────────┘
         └──────── REST/JSON ────┘
                    ↓
      ┌──────────────────────────────┐
      │ API Java + Spring Boot       │
      │ auth · carbono · metas · ... │
      └──────────────┬───────────────┘
                     ↓
               PostgreSQL
```

**Chamada lateral:** “Monólito modular em camadas: Controller → Service → Repository.”

**Composição:** ocupar 8 colunas com o diagrama; nas 4 restantes explicar “uma API compartilhada”, “regras no backend” e “dados persistidos em PostgreSQL”. Não desenhar microsserviços.

**Referência da arquitetura:** `docs/arquitetura/arquitetura.md`.

### Slide 9 — Tecnologias e linguagens

**Título exibido:** A stack e o papel de cada tecnologia

**Composição:** grade 3 × 3 de cartões. Cada cartão tem logo oficial, nome, categoria e explicação com uma linha. Preferir as versões monocromáticas ou originais da marca, sempre no mesmo tamanho visual.

| Logo/nome no cartão | Categoria | Descrição no slide |
|---|---|---|
| React | Biblioteca de interface | Componentes da aplicação Web |
| TypeScript | Linguagem | Tipos e lógica do cliente Web |
| Vite | Ferramenta Web | Desenvolvimento local e build da Web |
| Flutter | Framework UI | Aplicativo Mobile multiplataforma |
| Dart | Linguagem | Implementação do cliente Flutter |
| Java | Linguagem | Backend e regras de negócio |
| Spring Boot | Framework backend | API REST, serviços e integração |
| PostgreSQL | Banco de dados | Persistência relacional |
| Flyway | Migrações | Evolução versionada do esquema SQL |

**Rodapé opcional:** ícone Docker + “Compose integra os serviços no ambiente local e em validações isoladas.” Docker é ferramenta de empacotamento/execução, não linguagem ou framework.

**Arquivos para confirmar versões/dependências:** `frontend/package.json`, `mobile/pubspec.yaml`, `backend/pom.xml`.

### Slide 10 — Como o código está organizado

**Título exibido:** Separação de responsabilidades no backend

**Composição:** três colunas conectadas, com ícone e descrição breve.

- **Controller:** recebe rota HTTP, valida entrada e delega.
- **Service:** aplica regra de negócio e autorização.
- **Repository/SQL:** consulta ou grava dados.

**Trecho real para destacar no slide (Controller delega ao Service):**

```java
@PostMapping("/energy")
public ActivityResponse energy(..., Jwt jwt) {
    return activities.registerEnergy(request, jwt);
}
```

**Legenda ao lado:** “A rota recebe o pedido de energia e entrega o processamento ao serviço; a regra não fica na tela.”

**Referência:** [CarbonActivityController.java:24](../../backend/src/main/java/br/com/acorde/carbono/controller/CarbonActivityController.java#L24).

**Detalhe visual:** mostrar a assinatura `POST /api/carbon/activities/energy` como etiqueta acima do trecho; manter a referência curta no rodapé.

### Slide 11 — Um contrato, dois clientes

**Título exibido:** A Web e o Mobile conversam com a mesma API REST

**Composição:** à esquerda, cartões React/Web e Flutter/Mobile; no centro, setas HTTPS/JSON para endpoint; à direita, resposta com estado e valor. Abaixo, incluir um recorte minúsculo do contrato de rota.

**Trecho para destacar:**

```java
@RequestMapping("/api/carbon/activities")
@PostMapping("/energy")
@PostMapping("/commutes")
```

**Legenda:** “A API expõe endpoints para registrar energia e deslocamentos e retorna dados serializados em JSON.”

**Referência:** [CarbonActivityController.java:24](../../backend/src/main/java/br/com/acorde/carbono/controller/CarbonActivityController.java#L24). Para o cliente Web, consultar [api.ts:1](../../frontend/src/api.ts#L1); para o Mobile, [main.dart:14](../../mobile/lib/main.dart#L14).

### Slide 12 — Cálculo rastreável e estados pendentes

**Título exibido:** O cálculo só acontece com compatibilidade

**Composição:** painel esquerdo com a fórmula `E = Q × FE`; abaixo da fórmula, legenda de unidade; painel direito com trecho do código real e caminho de decisão.

**Trecho sugerido (do código de cálculo):**

```java
if ("veiculo-km".equals(factor.get("unidade_atividade"))) {
    if (occupancy == null) return pending("...");
    applied = quantity.divide(occupancy, 12, RoundingMode.HALF_UP);
}
BigDecimal value = (BigDecimal) factor.get("valor");
return new EmissionCalculation(factor, applied,
    applied.multiply(value).setScale(8, RoundingMode.HALF_UP), null);
```

**Legenda:** “Para fatores por veículo-km, o sistema exige ocupação e aloca a distância antes da multiplicação. Fator ausente ou ambíguo mantém o registro PENDENTE.”

**Referência:** [EmissionCalculation.java:34](../../backend/src/main/java/br/com/acorde/calculos/EmissionCalculation.java#L34).

**Aviso visual fixo:** “Os fatores atualmente usados na demonstração são sintéticos/de teste. Não é resultado ambiental real.”

### Slide 13 — Histórico, banco e migrations

**Título exibido:** Cada estimativa mantém seu contexto

**Diagrama de dados:** `Atividade → Fator (fonte/versão/validade) → Revisão do cálculo → Dashboard`. Adicionar pequenos atributos: unidade, período, região, premissas e estado. Indicar que alterações geram revisão e que o histórico não é silenciosamente sobrescrito.

**Faixa inferior:** “PostgreSQL guarda os dados; Flyway aplica migrations SQL versionadas.”

**Composição:** usar 5 entidades no máximo, com linhas simples. Não usar print ilegível do DER completo; se quiserem mostrar o DER, recortar somente entidades ligadas à jornada.

**Referências:** migrations `backend/src/main/resources/db/migration/V2__authentication_and_organizations.sql`, `V3__carbon_activity_and_calculation.sql`, `V4__goals_and_reduction_actions.sql`, `V5__managed_emission_factors.sql`; diagrama `docs/der/DER_Acorde.md`.

### Slide 14 — Segurança e isolamento organizacional

**Título exibido:** A API verifica identidade, perfil e organização

**Composição:** trilha em quatro passos: senha → validação BCrypt → JWT/sessão → autorização por perfil e organização. No lado direito, código curto; no rodapé, três garantias implementadas.

**Trecho de código para mostrar:**

```java
boolean active = sessions.countActiveSession(
    sessionId, organizationId, memberId, userId, role, Instant.now()) == 1;
return active ? OAuth2TokenValidatorResult.success()
    : invalidToken("Session is expired or revoked");
```

**Legenda:** “O token é aceito se a sessão correspondente continuar ativa; logout e revogação impedem reutilização.”

**Referência:** [SecurityConfig.java:70](../../backend/src/main/java/br/com/acorde/config/SecurityConfig.java#L70). O encoder BCrypt aparece nas linhas 96–99.

**Chips de rodapé:** “RBAC no backend” · “isolamento por organização” · “JWT com validade e revogação”.

### Slide 15 — Dashboard, metas e ações

**Título exibido:** Indicadores parciais ligados a trabalho operacional

**Composição:** esquerda com captura do dashboard; direita com mini fluxo “meta → ação → responsável → prazo → estado”. Abaixo da captura, uma faixa que diga “Cobertura parcial; pendências são exibidas separadamente”.

**Código curto para apoiar o conceito de total vigente:**

```sql
LEFT JOIN registros_emissao r
  ON r.atividade_id = a.id
 AND r.vigente = TRUE
 AND r.estado = 'VALIDA'
```

**Legenda:** “A agregação considera revisões válidas vigentes; registros pendentes são contabilizados à parte.”

**Referência:** [DashboardService.java:21](../../backend/src/main/java/br/com/acorde/dashboard/service/DashboardService.java#L21); visual Web em [DashboardPage.tsx:11](../../frontend/src/DashboardPage.tsx#L11); metas e ações em `frontend/src/GoalsActionsPage.tsx`.

**Nota obrigatória:** “Conclusão de ação é andamento operacional, não comprovação de redução de emissões.”

### Slide 16 — Acessibilidade e experiência

**Título exibido:** Acessibilidade considerada na interface

**Composição:** quatro cartões com ícones e exemplos visuais da interface: teclado/foco visível; contraste e temas claro/escuro; escala de texto; estados claros de erro, vazio e carregamento. Use capturas ampliadas, sem encolher texto.

**Texto de apoio:** “A interface inclui recursos de acessibilidade e feedback; a auditoria manual completa continua pendente.”

**Referências:** `frontend/src/accessibility.tsx`, `mobile/lib/accessibility.dart`, evidências recentes em `docs/testes/evidencias-acessibilidade-datas.md` e `docs/testes/evidencias-refinamento-visual.md`.

**Limite a manter explícito:** evidência de implementação/verificações visuais não equivale a homologação completa com teclado, leitor de tela e dispositivos reais.

### Slide 17 — Hospedagem e execução

**Título exibido:** Como a aplicação chega ao usuário

**Composição principal:** três caixas em linha: **Web — Vercel** → **API — Render** → **Banco — Neon**. Abaixo, uma segunda faixa “Stack Docker Compose preparado para validação local/isolada”: Web/nginx → API Spring → PostgreSQL, com API e banco em rede interna.

**Legenda de estado junto ao diagrama superior:** “Vercel/Render/Neon constam como publicação informada pela equipe; validar disponibilidade, versão e fluxo de deploy antes da apresentação.”

**Código/configuração para mostrar se houver espaço:** `frontend/vercel.json` redireciona `/api/:path*` para a API do Render; referência [vercel.json:1](../../frontend/vercel.json#L1). O Mobile usa `https://acorde-api.onrender.com` como URL padrão em [main.dart:131](../../mobile/lib/main.dart#L131).

**Nota na faixa Compose:** “Imagens e stack tiveram validação isolada documentada; backup/restauração, TLS, workflow hospedado e operação de produção não devem ser apresentados como plenamente verificados.”

**Fontes internas:** `docs/implantacao-preparacao.md`, `docs/planejamento/plano-implementacao.md`, `docker-compose.production.yml`.

### Slide 18 — Implementação, validação e próximos passos

**Título exibido:** O que está implementado e o que falta validar

**Composição:** quadro de três colunas, com status por texto e ícone, não só por cor.

**Implementado com evidências:** API e persistência; clientes Web/Mobile; cálculo e histórico; dashboard parcial; metas e ações; builds e verificações automatizadas documentadas.

**Validação parcial:** jornadas integradas; inspeção visual; stack Compose isolado; alguns fluxos Web/API.

**Pendente:** homologação completa dos CTs; validação em Android/iOS e acessibilidade manual; medição de desempenho/Green IT; fatores/metodologia reais e validação de campo; confirmar operação e backup do ambiente publicado.

**Nota de fonte:** usar o relatório de entrega e plano de testes atualizados no dia. O relatório documental de 10/12/2026 registra CTs pendentes e não executados; não converter isso em “testes passaram” por causa de outras verificações técnicas.

**Referências:** `docs/testes/relatorio-final-entrega.md`, `docs/testes/plano-testes.md`, `docs/planejamento/plano-implementacao.md`.

### Slide 19 — Síntese e perguntas

**Título exibido:** Identificar. Acompanhar. Organizar ações.

**Texto curto:** “Acorde conecta fontes selecionadas, estimativas rastreáveis e ações colaborativas em Web e Mobile.”

**Composição:** retorno ao visual da capa, com logo oficial, a linha de quatro etapas do slide 3 em versão reduzida e “Perguntas” em destaque. Não acrescentar métricas de impacto.

## Regras para exibir código e referências

- Recortar o trecho exatamente do arquivo referenciado; manter sintaxe e não remover a condição que muda o sentido da regra.
- Limitar cada trecho a uma ideia. Se o bloco ultrapassar 8 linhas, dividir em dois slides ou trocar por diagrama.
- Identificar a linguagem no bloco (`Java`, `SQL`, `TypeScript` ou `Dart`) e adicionar legenda humana em uma frase.
- Referenciar o caminho do repositório e as linhas, por exemplo `backend/src/main/java/br/com/acorde/calculos/EmissionCalculation.java:34`.
- Não inserir `.env`, segredo JWT, senha, tokens, e-mails ou contas de pessoas reais nos slides.
- Capturas de tela precisam mostrar apenas ambiente e dados sintéticos autorizados; esconder identificadores pessoais.

## Checklist de produção dos slides

- Conferir se o deck está em 16:9, usa a paleta e as fontes oficiais, e mantém títulos/rodapés alinhados.
- Conferir todos os caminhos e números de linha dos trechos pouco antes de fechar o deck, porque o código pode mudar.
- Usar logos oficiais e não alterar as proporções; deixar nomes por extenso legíveis.
- Conferir a versão e estado real dos serviços Vercel/Render/Neon antes de exibir o diagrama de hospedagem como estado atual.
- Rotular valores do dashboard como sintéticos/de teste quando for o caso.
- Conferir a atualidade do status de testes, acessibilidade, fatores, piloto e implantação.
- Levar capturas como alternativa para a demonstração ao vivo; fazer a apresentação legível em projetor e não depender de conexão com a internet.

## Referências do projeto

- [Escopo do MVP](../planejamento/escopo-mvp.md)
- [Requisitos funcionais](../requisitos/requisitos-funcionais.md)
- [Arquitetura](../arquitetura/arquitetura.md)
- [Metodologia de carbono](../metodologia-carbono.md)
- [Preparação de implantação](../implantacao-preparacao.md)
- [Plano de implementação](../planejamento/plano-implementacao.md)
- [Plano de testes](../testes/plano-testes.md)
- [Relatório final de entrega](../testes/relatorio-final-entrega.md)
- [Guia da marca](../../assets/branding/Acorde_Brand_Kit/documentacao/GUIA_DA_MARCA.md)
