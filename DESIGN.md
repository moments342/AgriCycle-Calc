---
name: AgriCycle
description: Caderno técnico de campo — sóbrio, claro e acolhedor.
colors:
  mt-green: "#1d6b54"
  mt-dark: "#103b31"
  mt-ink: "#17322d"
  mt-muted: "#526b63"
  mt-soft: "#f3f7f4"
  mt-line: "#dfe7e3"
  surface: "white"
  field: "#fbfcfa"
  control-border: "#789087"
  selection: "#e8f5ed"
  context: "#e8f0e8"
  cycle-guide: "#f9fbf9"
  cycle-context-text: "#d7ece3"
  focus: "#165dbe"
  error-text: "#9d302b"
  error-surface: "#ffebe7"
  pending-surface: "#fff8e8"
  pending-border: "#d8c38a"
  pending-text: "#83530e"
  ready-text: "#155043"
  guidance-surface: "#f3f6f0"
  guidance-ink: "#24392a"
  forest-950: "#0a291d"
  forest-900: "#103a29"
  leaf-600: "#397f4b"
  login-land: "#dfeadc"
  login-action: "#dce9d5"
  login-action-hover: "#f2f7ed"
  login-title: "#f6faef"
typography:
  headline:
    fontFamily: "Georgia, serif"
    fontSize: "36px"
    fontWeight: 400
    lineHeight: 1.2
    letterSpacing: "-0.6px"
  headline-mobile:
    fontFamily: "Georgia, serif"
    fontSize: "30px"
    fontWeight: 400
    lineHeight: 1.2
    letterSpacing: "-0.6px"
  cycle-title:
    fontFamily: "Georgia, serif"
    fontSize: "32px"
    fontWeight: 400
    lineHeight: 1.2
    letterSpacing: "-0.5px"
  title:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "19px"
    lineHeight: 1.35
  body:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "15px"
    lineHeight: 1.5
  paragraph:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "15px"
    lineHeight: 1.65
  label:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "13px"
    fontWeight: 600
  button:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "14px"
    fontWeight: 600
  field:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "16px"
  caption:
    fontFamily: '"Segoe UI", Arial, sans-serif'
    fontSize: "12px"
  login-display:
    fontFamily: '"Iowan Old Style", "Palatino Linotype", Georgia, serif'
    fontSize: "clamp(2.25rem, 4.5vw, 4.25rem)"
    fontWeight: 500
    lineHeight: 0.98
    letterSpacing: "-0.045em"
  login-body:
    fontFamily: 'Aptos, "Segoe UI Variable", "Segoe UI", system-ui, sans-serif'
    lineHeight: 1.5
rounded:
  login-control: "3px"
  guidance: "6px"
  control: "8px"
  inset: "10px"
  context: "12px"
  panel: "14px"
spacing:
  gap-4: "4px"
  gap-8: "8px"
  gap-12: "12px"
  gap-16: "16px"
  gap-18: "18px"
  gap-20: "20px"
  gap-22: "22px"
  gap-24: "24px"
  gap-28: "28px"
  gap-32: "32px"
  gap-36: "36px"
components:
  button-primary:
    backgroundColor: "{colors.mt-green}"
    textColor: "{colors.surface}"
    typography: "{typography.button}"
    rounded: "{rounded.control}"
    padding: "10px 16px"
  button-primary-hover:
    backgroundColor: "{colors.mt-dark}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.mt-ink}"
    typography: "{typography.button}"
    rounded: "{rounded.control}"
    padding: "10px 16px"
  button-secondary-hover:
    backgroundColor: "{colors.selection}"
  button-text:
    backgroundColor: "transparent"
    textColor: "{colors.mt-ink}"
    typography: "{typography.button}"
    rounded: "{rounded.control}"
    padding: "10px 16px"
  input:
    backgroundColor: "{colors.field}"
    textColor: "{colors.mt-ink}"
    typography: "{typography.field}"
    rounded: "{rounded.control}"
    padding: "10px 12px"
  navigation-active:
    backgroundColor: "{colors.selection}"
    textColor: "{colors.mt-dark}"
    typography: "{typography.button}"
    rounded: "{rounded.control}"
  form-panel:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.panel}"
    padding: "28px"
  cycle-guide:
    backgroundColor: "{colors.cycle-guide}"
    rounded: "{rounded.panel}"
    padding: "20px 12px"
  cycle-head:
    backgroundColor: "{colors.mt-dark}"
    textColor: "{colors.surface}"
    rounded: "{rounded.context}"
    padding: "22px 26px"
  pending:
    backgroundColor: "{colors.pending-surface}"
    rounded: "{rounded.inset}"
    padding: "20px"
  login-button:
    backgroundColor: "{colors.login-action}"
    textColor: "{colors.forest-950}"
    rounded: "{rounded.login-control}"
    padding: "10px 15px"
---

# Design System: AgriCycle

## Overview

**Creative North Star: "Caderno técnico de campo"**

O AgriCycle tem uma presença sóbria, clara e acolhedora. Títulos com serifa dão identidade aos lugares de trabalho; texto e controles sem serifa sustentam o preenchimento de dados agrícolas. Verdes profundos marcam ações e contexto, enquanto superfícies claras organizam formulários extensos.

O sistema trabalha com camadas tonais discretas. Botões, campos e painéis são claros, firmes e levemente arredondados. A densidade varia conforme a tarefa: os cadastros usam blocos espaçosos; parâmetros, resultados e histórico admitem mais informação, com divisórias e detalhes expansíveis. Não há uma antirreferência visual expressamente definida.

**Key Characteristics:**

- Verde de manejo nas ações e verde profundo no contexto do Ciclo.
- Papel de campo claro, painéis brancos e bordas suaves.
- Georgia nos títulos de orientação; Segoe UI nos dados e controles.
- Rótulos, unidades e estados escritos por extenso.
- Navegação do Inventário separada do percurso numerado do Ciclo.

### Escopo e fontes

Registro do frontend de produção em **1º de outubro de 2026**, a partir do checkout `9986e83`. A metáfora, o tom e os nomes descritivos foram escolhidos pelo usuário. Os tokens vêm do código; não são uma proposta de redesign. `PRODUCT.md` não existia nesta extração.

Orientação de ajuda e personalização atualizada por leitura dos contratos e do código integrado de #54–#65 em **13/10/2026**. As capturas e medidas da extração original permanecem históricas; a verificação transversal de interação pertence ao #66.

| Fonte | Autoridade visual |
| --- | --- |
| [Meu trabalho](Frontend/src/meuTrabalho.css) e [componente](Frontend/src/MeuTrabalho.tsx) | Base do fluxo autenticado: cores `mt-*`, tipografia, controles, cabeçalho, cadastros e diálogos. |
| [Ciclos](Frontend/src/ciclos.css) e [editor](Frontend/src/Ciclos.tsx) | Percurso numerado, contexto, medidas agrícolas, resultados e pendências. |
| [Cálculos anteriores](Frontend/src/calculosAnteriores.css) | Listas, filtros, consulta e nova execução dentro do mesmo ambiente claro. |
| [Orientação](Frontend/src/calculosDoCiclo.css), [Revisões](Frontend/src/revisoes.css) e [Entrega](Frontend/src/preparacaoEntrega.css) | Variações locais de leitura, estados e formulários. |
| [Estilos globais](Frontend/src/styles.css), [App](Frontend/src/App.tsx) e [entrada](Frontend/src/main.tsx) | Login, primeiro acesso, heranças e estilos legados. |
| [Logotipo](Frontend/src/assets/agricycle-logo.png) e [ícone da aba](Frontend/public/favicon.png) | Marca colorida. O login exibe o PNG transparente sobre o painel verde escuro, com brilho ajustado para a leitura. |

`App` encaminha a sessão autenticada para `MeuTrabalho`. O antigo `Shell`, com sidebar escura, continua definido, mas não é montado por esse caminho. Não tratá-lo como navegação atual. Administração ainda reutiliza painéis globais dentro de `mt-app`; a cascata combina essas famílias. Os protótipos `prototype-front-*` não são a fonte normativa deste documento.

Conferência visual com as capturas versionadas [Perfil produtivo em desktop](docs/implementacao/evidencias-issue44/real-perfil-desktop-viewport.png) e [orientação em celular](docs/implementacao/evidencias-issue47/celular-orientacao-sem%20Talh%C3%B5es.png), comparadas aos estilos atuais. São evidências históricas, não novas capturas nem certificação integral de acessibilidade. O login foi documentado por leitura do código.

O frontmatter concentra os valores reutilizáveis conforme o [formato DESIGN.md](https://raw.githubusercontent.com/google-labs-code/design.md/main/docs/spec.md). Prefixos `mt-*` e nomes de variáveis globais foram preservados. Outros nomes identificam literais observados; não indicam que novas variáveis CSS tenham sido implementadas. A extensão [.impeccable/design.json](.impeccable/design.json) contém estados, movimento, breakpoints e amostras estáticas dos componentes.

## Colors

A paleta combina verdes de vegetação com papel de campo claro; cores de estado têm funções locais e explícitas.

### Primary

| Token | Nome descritivo | Aplicação |
| --- | --- | --- |
| `mt-green` | Verde de manejo | Ação principal, número da seção ativa, realces de resultado e controles de seleção. |
| `mt-dark` | Verde profundo | Faixa de contexto do Ciclo, texto da navegação selecionada e hover da ação principal. |
| `selection` | Verde de seleção | Fundo da navegação atual, hover dos botões comuns e confirmação de Ciclo. |

### Neutral

| Token | Nome descritivo | Aplicação |
| --- | --- | --- |
| `mt-soft` | Papel de campo | Fundo do ambiente de trabalho. |
| `surface` | Branco de formulário | Painéis, cartões, listas e controles secundários. |
| `field` | Branco de entrada | Fundo dos campos. |
| `mt-ink` | Tinta verde | Texto principal. |
| `mt-muted` | Tinta secundária | Ajuda, metadados e descrições. |
| `mt-line` | Divisória suave | Contornos de painéis e separação de registros. |
| `control-border` | Contorno de controle | Borda dos campos e botões secundários. |
| `context` | Papel de contexto | Resumo da Fazenda e orientação de Cálculos anteriores. |
| `cycle-guide` | Papel de percurso | Superfície lateral do percurso do Ciclo. |
| `cycle-context-text` | Texto sobre verde profundo | Salvamento e metadados na faixa do Ciclo. |

### Estados e orientação

`focus` é o azul de foco dos controles do fluxo atual. `error-text` e `error-surface` identificam erros apresentados em mensagens. `pending-surface` e `pending-border` enquadram pendências; `pending-text` e `ready-text` distinguem os itens “Pendente” e “Conferido” da revisão. A situação continua escrita: verde sozinho não significa que um cálculo foi executado.

`guidance-surface` e `guidance-ink` pertencem ao painel “Cálculos deste Ciclo”. Esse painel tem suas próprias divisórias e foco de destino; não substituir essas diferenças por uma paleta global inventada.

### Login e primeiro acesso

`forest-950` sustenta o plano escuro; `forest-900` e `leaf-600` aparecem na composição tipográfica lateral. `login-land` forma o plano claro, com curvas feitas por gradientes radiais. `login-action`, `login-action-hover` e `login-title` mantêm ação e título claros sobre o fundo escuro. Essa composição não estabelece um tema escuro alternativo para o ambiente autenticado.

**The Estado explícito Rule.** A cor acompanha um rótulo ou uma mensagem; não substitui a distinção entre dados suficientes, resultado ainda não calculado, pendência e conclusão.

## Typography

**Display Font:** Georgia no fluxo atual. Login e primeiro acesso usam Iowan Old Style, Palatino Linotype e Georgia como alternativas locais.

**Body Font:** Segoe UI, Arial e sans-serif no ambiente de trabalho. A base global usada pelo login é Aptos, Segoe UI Variable, Segoe UI, system-ui e sans-serif. Não há download de fontes ou `@font-face` nos estilos examinados; a fonte efetiva depende do sistema operacional.

**Character:** títulos editoriais moderados convivem com texto utilitário. Não há fonte monoespaçada global nem progressão tipográfica por razão única.

| Papel | Token / regra | Uso |
| --- | --- | --- |
| Título de página | `headline`; `headline-mobile` até 600 px | Localização principal, com quebra de nomes longos. |
| Título de seção do Ciclo | `cycle-title`; 28 px até 480 px | Orientação da etapa atual. |
| Título interno | `title` | Seções e grupos de dados; pesos seguem o elemento e os overrides locais. |
| Corpo e parágrafos | `body`, `paragraph` | Texto normal e explicativo. |
| Rótulo | `label` | Nome visível acima do campo. |
| Controle | `button`, `field` | Ações e entrada de dados. |
| Metadado | `caption` | Ajuda e informação complementar. |
| Título de entrada | `login-display` | Login; existe ajuste adicional em telas baixas. |

Outras hierarquias reais: nomes de Fazenda e estados vazios usam Georgia a 26 px; retomada usa 25 px; títulos de consulta anterior usam 28 px. Os valores principais de resultado usam `clamp(24px, 3vw, 36px)` e peso 650. Não há limite único de linha: contexto agrícola usa 72ch; orientação de cálculo usa 75ch.

**The Título orienta Rule.** Usar serifa para orientar a leitura nos níveis já estabelecidos; manter rótulos, unidades e controles na família sem serifa do ambiente.

## Layout

O ambiente atual tem cabeçalho horizontal e área central limitada. O cabeçalho chega a 1344 px, com padding de 16 × 32 px; a área de trabalho chega a 1280 px, com padding de 28 px no topo, 32 px nas laterais e 60 px na base. Esses limites incluem padding pela regra de `box-sizing` existente.

Projetos ocupam três colunas; Fazendas e grupos de campos, duas. Formulários com contexto usam uma coluna principal de até 760 px e apoio de no mínimo 220 px, separados por 28 px. O editor de Ciclo usa guia de 215 px, conteúdo flexível e intervalo de 32 px. Seu guia fica sticky a 20 px do topo no desktop. Etapas agrícolas têm uma segunda organização local de 230 px mais conteúdo.

O espaçamento é contextual, sem escala rígida de múltiplos de oito. O frontmatter registra passos recorrentes; 18 px e 22 px são parte real da implementação. Há também valores locais, como 7 px entre rótulo e campo, 10 px entre ações e 26 px em cartões de Fazenda.

| Condição CSS | Transformação observada |
| --- | --- |
| Até 1050 px | Cabeçalho quebra; navegação ocupa outra linha; Projetos passam a duas colunas; contexto do formulário sobe. |
| Até 1000 px | Etapas agrícolas empilham navegação e conteúdo. |
| Até 900 px | Percurso do Ciclo deixa de ser sticky e vira grade de duas colunas acima do conteúdo. |
| Até 850 px | Filtros e registros de Cálculos anteriores se reorganizam; pares de dados empilham. |
| Até 760 px | Login fica em uma coluna escura, sem texto paisagístico lateral ou corte diagonal. |
| Até 700 px | Componentes e detalhes de resultados passam a uma coluna. |
| Até 600 px | Cadastros e campos principais ficam em uma coluna; margem lateral de 20 px; ações e orientação quebram. |
| Até 580 px | Campos de entrega e totais da prévia empilham; checklist de revisão fica mais compacto. |
| Até 480 px | Título do Ciclo reduz; filtros e campos de históricos ficam em uma coluna; marca do login empilha. |
| Até 390 px | Blocos técnicos de metais e erosão reduzem padding. |

A largura mínima global é 320 px. Nomes e metadados longos usam `overflow-wrap: anywhere` nos pontos definidos. Tabelas de Operações agrícolas mantêm largura mínima de 660 px dentro de um contêiner com rolagem horizontal local; não estender essa largura à página.

## Elevation & Depth

**Camadas tonais discretas.** Fundos, bordas e separadores constroem a profundidade dos painéis. Os estilos examinados não definem sombras de elevação para cartões ou botões. O único `box-shadow` encontrado corrige o preenchimento automático do login (`0 0 0 1000px var(--forest-900) inset`); não é um token de elevação.

O diálogo nativo usa backdrop `rgb(16 59 49 / 40%)`. O login organiza planos com pseudoelemento, gradientes e recorte diagonal; não transferir essa composição de entrada para todos os formulários.

**The Camada tonal Rule.** Para repetir um contêiner existente, usar sua superfície, borda e espaçamento; não adicionar sombra como requisito de pertencimento ao sistema.

## Shapes

Os controles do ambiente de trabalho usam cantos suaves (`control`); painéis, cartões de Projeto/Fazenda e diálogos usam `panel`. Resumos e históricos usam `context`; aplicações e pendências usam `inset`. O painel de orientação usa `guidance`. Login mantém controles mais retos, com `login-control`.

Contornos são geralmente de 1 px. Faixas de somente leitura e conclusão usam borda lateral de 4 px; pendências de resultado usam 3 px. Os números do percurso aparecem em círculos de 30 px, sem converter os botões inteiros em cápsulas. A superfície do login tem recorte próprio, removido no celular.

## Components

### Buttons

Claros, firmes e levemente arredondados. O botão comum tem altura **mínima** de 44 px, borda de controle e tokens de `button-secondary`. A ação principal usa `button-primary` e escurece no hover. A ação textual remove fundo e borda em repouso, mantendo a região clicável. Hover comum usa a superfície de seleção.

O foco por teclado é um contorno de 3 px em `focus`, afastado 3 px. Estado desabilitado usa opacidade 0,7 e cursor de espera no ambiente `mt-app`; esse é o comportamento observado, inclusive onde a indisponibilidade tem outro motivo. Ações compactas de Revisões chegam a 36 px de altura mínima: 44 px não é uma garantia universal do código atual.

A transição de fundo dura 150 ms. Campos herdam transições globais de 160 ms. A preferência por movimento reduzido remove a transição dos botões atuais e reduz durações globais. Não há animação de entrada estabelecida para os painéis.

### Inputs / Fields

Campos têm fundo `field`, borda de controle, raio `control`, padding de 10 × 12 px e altura mínima de 46 px. O rótulo fica acima com intervalo de 7 px. O valor usa `field` da tipografia. Ajuda explicativa fica recolhida em `?` adjacente ao rótulo, grupo ou ação, usando [AjudaContextual](Frontend/src/AjudaContextual.tsx): nome acessível contextual, clique/toque/teclado, Escape e retorno de foco. Unidades aparecem ao lado do número ou em seletor fechado, conforme o componente de medida existente; rótulos, erros, avisos de ação e estado de salvamento permanecem visíveis.

A [simplificação do preenchimento](docs/specs/simplificacao-preenchimento-fatores-personalizados.md) distingue consulta de ajuda e alteração persistente de uso. Abrir ajuda não modifica dados; **Usar fatores personalizados** muda o uso dos ajustes selecionados do bloco e preserva os valores ao desligar. Campos necessários sem referência ficam acessíveis fora da área recolhida. A consulta em somente leitura mantém a ajuda acionável fora dos controles agrícolas desabilitados.

Textareas de pesticidas e resíduos têm altura mínima de 78 px e redimensionamento vertical. Checkbox e radio usam dimensões locais de 20 px. Foco por teclado segue o azul do ambiente; o foco de destino da orientação usa contorno verde próprio, com scroll-margin de 5rem. Não há variante global de borda vermelha por campo inválido: erros também aparecem em mensagens de alerta.

### Cards / Containers

Painéis de formulário têm superfície branca, borda suave, raio `panel` e padding de 28 px, reduzido a 20 px em telas até 600 px. Cartões de Projeto são botões completos, com padding de 24 px e altura mínima de 165 px. Cartões de Fazenda são artigos com ação interna e padding de 26 px. Não transformar automaticamente todo contêiner em alvo clicável.

Listas de Talhões, Inventários e históricos priorizam linhas com divisórias. Estados vazios mantêm título, explicação e relação com a ação disponível; não exigem ilustração decorativa.

### Navigation

O cabeçalho usa marca à esquerda, botões de navegação e identificação da conta. `aria-current="page"` recebe fundo de seleção e texto verde profundo. Breadcrumbs permitem voltar ao contexto anterior e quebram em múltiplas linhas.

O percurso do Ciclo é uma navegação numerada separada. A seção atual combina fundo de seleção com círculo verde e número branco. Os quatro passos observados são Perfil produtivo, Insumos agrícolas, Parâmetros ambientais e Revisão e conclusão. O número indica posição; não prova conclusão nem percentual de preenchimento.

Navegações locais variam: manejo selecionado usa verde profundo; abas e etapas selecionadas usam verde de manejo. Não foi encontrada uma biblioteca independente de chips ou tooltips; não inventar seus contratos a partir desses botões.

### Contexto, salvamento e orientação

A faixa do Ciclo usa `cycle-head`, com nome, situação e mensagem de salvamento. Preservar `role="status"` nas mensagens dinâmicas. Pendências usam superfície âmbar e texto explicativo; erros usam `role="alert"` e a combinação vermelha local.

“Cálculos deste Ciclo” apresenta requisitos, situação do resultado e navegação até os campos. Usa leitura progressiva por `details`/`summary`. Dados suficientes e resultado calculado continuam visualmente separados. Blocos de prévia exibem valor, unidade, base e origem com detalhamento expansível.

### Dialogs

O formulário de Projeto usa `dialog` nativo, largura `min(520px, calc(100vw - 32px))`, altura máxima `calc(100dvh - 32px)`, rolagem interna, raio `panel` e padding de 28 px (24 px até 600 px). Manter a semântica modal e o retorno de foco do componente existente.

### Login

Login e troca inicial de senha compartilham a composição escura e o painel limitado a 510 px. O botão claro usa `login-button`; seu hover usa `login-action-hover`. Controles têm altura mínima de 43 px para botões e 45 px para campos; em telas de até 820 px de altura e no mínimo 761 px de largura, essa altura cai para 40 px. O título é fluido, com ajuste específico nessa condição.

## Do's and Don'ts

### Do:

- **Do** usar a família visual do componente ativo e conferir sua cascata antes de repetir um padrão.
- **Do** manter títulos com serifa, controles sem serifa e os valores documentados para cada ambiente.
- **Do** conservar rótulos visíveis, unidades explícitas, foco de teclado e mensagens escritas de estado.
- **Do** distinguir seleção de seção, salvamento, suficiência de dados e conclusão.
- **Do** permitir quebra de nomes longos e empilhar conteúdo nos breakpoints da superfície existente.
- **Do** reutilizar o logotipo e o símbolo da AgriCycle mantendo as proporções originais.

### Don't:

- **Don't** promover o Shell antigo ou os protótipos a referência de navegação atual.
- **Don't** trocar campos numéricos vazios por zero nem esconder unidades para simplificar o visual.
- **Don't** comunicar erro, pendência ou resultado disponível somente pela cor.
- **Don't** acrescentar sombras, cápsulas, fontes remotas ou animações como se já fossem convenções implementadas.
- **Don't** confundir a composição escura do login com um tema escuro disponível em todo o produto.
- **Don't** tratar as rampas cromáticas sintetizadas no sidecar como tokens existentes ou pares com contraste validado.
