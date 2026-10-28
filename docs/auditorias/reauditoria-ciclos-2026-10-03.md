# Reauditoria do fluxo de Ciclos

3 de outubro de 2026 · Impeccable audit · código local e build de produção.

## Veredito de integridade

**Aprovado com ressalvas no escopo examinado.** O fluxo conserva uma linguagem própria do AgriCycle: documento agrícola, unidades e fontes, dados mínimos separados dos requisitos dos cálculos, confirmação do salvamento, consulta e histórico. As correções de maior risco da auditoria de preenchimento foram verificadas com persistência real em H2. Não foi encontrado bloqueio P0 nem defeito P1 confirmado nos percursos executados.

O detector encontrou duas bordas laterais em `ciclos.css:92` e `:187`. Elas identificam conclusão e resultados históricos fora dos totais. São sinais de estado coerentes com o produto, acompanhados de texto; o alerta heurístico `side-tab` **não foi promovido a defeito**. O detector não substitui os testes nem a avaliação humana.

## Resultado executivo

O preenchimento, a recuperação de falha de salvamento, a retomada, a correção e a conclusão funcionaram nos cenários fictícios. A reabertura retirou os resultados antigos dos totais; corrigir, concluir novamente e recalcular recuperou resultados atuais, mantendo o histórico.

Restam **5 achados: 0 P0, 0 P1, 3 P2 e 2 P3**. Os mais relevantes são a perda momentânea de foco ao escolher/trocar um produto, três cenários de teste que não acompanharam o recolhimento dos formulários e a orientação dos cálculos ainda separada da revisão final. Os outros dois dizem respeito à semântica das regiões e aos nomes de catálogo em confirmações.

| Dimensão | Nota | Evidência principal |
| --- | ---: | --- |
| Acessibilidade | 3/4 | Erros associados, diálogos e retorno de foco funcionam; seleção de produto ainda deixa o foco no BODY. |
| Desempenho | 3/4 | Build aprovado; apresentação de um grupo ambiental por vez; sem erro JavaScript na inspeção. Sem benchmark de carga ou medição de Core Web Vitals. |
| Responsividade | 3/4 | Sem overflow ou controles cortados nos 70 estados; botões e expansores medidos ≥44 px. A ampliação extrema de texto deixa o percurso muito fragmentado. |
| Tematização | 3/4 | Estados centrais usam tokens; restam literais em superfícies compartilhadas. Não há requisito de modo escuro. |
| Integridade da implementação | 3/4 | Dados e intenção de edição preservados; suíte de navegador parcialmente desatualizada e alguns textos ainda usam nomes internos. |
| **Total** | **15/20** | **Bom: corrigir as dimensões mais fracas.** |

Notas são julgamento técnico da amostra e não certificação WCAG, validação científica ou comparação estatística com a auditoria anterior. A cobertura mudou entre as rodadas.

## Ambiente, método e evidências

- Checkout com HEAD `12ad6ed41922e3f066fc0d39e6100614a130396b` **mais as alterações locais preexistentes**. A auditoria não representa somente esse commit. Nenhum arquivo do produto ou teste original foi corrigido nesta tarefa.
- Spring Boot iniciado pelo `Frontend/scripts/start-e2e-backend.mjs`, com `jdbc:h2:mem:agricycle_e2e`, porta 18081. O log confirmou H2 2.3 e `/actuator/health` retornou `UP`.
- Build compilado com `VITE_API_URL=http://127.0.0.1:18081` e servido por Vite preview na porta 15173, HTTP 200. Nenhuma requisição de teste foi dirigida ao PostgreSQL de desenvolvimento.
- Contas, Fazendas, Inventários, Ciclos, Talhões e fontes fictícios. Cenários incluem Milho, 2 ha, 6 t e ureia a 100 kg/ha. A conclusão foi confirmada também pela API: `CONCLUIDO`, com área, produto e quantidade preservados.
- Chrome/Chromium `154.0.8037.97`, axe-core `4.10.3`. Inspeção em 1440×1000, 1280×720, 768×1024, 390×844 e 320×720. Os testes de adaptação também mudaram para 844×390 durante a edição.
- Uma rodada de inspeção abrangente e uma confirmação dirigida às dúvidas encontradas. Sem alterações de UI ou ciclo de polimento.

Evidências: [70 estados e medições](evidencias-reauditoria-ciclos-2026-10-03/evidencias.json), [confirmação de foco e contraste](evidencias-reauditoria-ciclos-2026-10-03/confirmacao-foco.json), [detector](evidencias-reauditoria-ciclos-2026-10-03/detector.json), [build](evidencias-reauditoria-ciclos-2026-10-03/build.log) e [testes unitários](evidencias-reauditoria-ciclos-2026-10-03/unit.log).

## Conferência dos achados de 2 de outubro

Referência: [auditoria original de preenchimento](usabilidade-preenchimento-ciclos-2026-10-02.md). “Corrigido” abaixo vale para os exemplos efetivamente exercitados, não para todas as combinações possíveis de campos.

| Achado original | Situação atual | Conferência |
| --- | --- | --- |
| P1: unidade escolhida antes do número era descartada | **Corrigido nos testes** | `cm` continua selecionado com valor vazio; fonte e unidade sobrevivem ao autosave e à retomada. Ausência não vira zero. |
| P1: corrigir número apagava fonte | **Corrigido nos testes** | Apagar e redigitar medidas preserva a origem no documento salvo, incluindo erosão e metais. |
| P1: apagar erosão confirmava referência regional | **Corrigido nos testes** | Apagar medida mantém referência não confirmada; cancelar substituição preserva dados; adotar fatores exige confirmação. Conferido também por Talhão. |
| P1: ficha ambiental extensa sem priorização | **Melhora comprovada; priorização ainda limitada** | Sete grupos, somente um formulário ativo; índice recolhível e retomada do grupo. Seus resumos contam registros/pendências do documento, não a suficiência dos motores. |
| P1: zero pendências parecia significar cálculos prontos | **Ambiguidade corrigida; antecipação parcial** | Aviso explícito sobre o alcance da contagem e ação “Consultar requisitos dos cálculos”. O resumo concreto dos motores ainda exige abrir a consulta; ver achado 3. |
| P2: enums, inglês e formatos técnicos | **Parcial** | Milho, Ureia e situações em português nas escolhas e resumos. Confirmações ainda exibem nomes originais de produtos; ver achado 5. Datas do resumo final continuam em formato ISO. |
| P2: escolha do produto redundante | **Melhorado** | Busca por “ureia”, escolha e composição reconhecida; tipo e produto do catálogo não são solicitados novamente. Grupo metodológico continua explícito, sem inferência científica automática. |
| P2: validação decimal inconsistente | **Corrigido nos testes** | Área e medidas ambientais têm mensagens, `aria-invalid` e descrição acessível; texto inválido pode ser preservado como rascunho. PestLCI conserva doze casas. |
| P2: contexto/cabeçalhos competiam com o trabalho | **Melhorado, especialmente no computador** | Administração da Revisão recolhida, barra de salvamento, percurso compacto e formas adaptativas. No celular ainda há bastante contexto antes dos campos; não foi medido tempo de tarefa. |
| P2: total colhido versus produtividade | **Corrigido no conteúdo observado** | “Produção total colhida no Ciclo”, explicação de kg/ha versus total e exemplo de conversão, sem rateio automático. |
| P2: entradas sempre abertas e revisão sem atalhos | **Corrigido em parte** | Aplicações recolhidas com produto/dose/situação; “Editar esta aplicação” e “Salvar e voltar à revisão” preservam identidade e foco. Não foi implementada duplicação no mesmo Ciclo; a cópia existente continua entre Ciclos. |

A comparação da quantidade de campos é descritiva: o estado anterior mostrava 65 inputs e 13 selects simultaneamente. Nesta rodada, “Produção e carbono” tinha 5 inputs e 2 selects; cada grupo variou de 4 a 24 inputs. Erosão ainda é o grupo mais extenso: 24 inputs, página de 3.557 px no desktop e 5.832 px em 390 px. Os formulários foram divididos; isso não demonstra, por si só, ganho medido de tempo ou compreensão.

## Conferência dos achados técnicos de 1º de outubro

Referência: [primeira auditoria técnica](ciclos-2026-10-01.md).

| Achado | Resultado atual |
| --- | --- |
| Remoção imediata de etapa/entrada/resíduo | Confirmação exigida; cancelar e Escape preservam dados no servidor. Remoção confirmada de resíduo volta o foco para “Adicionar resíduo”. |
| Nome acessível divergente de “Retomar”/“Consultar” | Ações atuais usam “Retomar preenchimento do Ciclo 1” e “Consultar Ciclo 1”, coerentes com o texto visível. |
| Escape da conclusão devolvia foco ao BODY | Corrigido para esse diálogo: Escape, Voltar ao preenchimento e Fechar restauram o acionador. A nova seleção de produto possui uma falha distinta, descrita abaixo. |
| Erro numérico genérico e unidade sem associação | Área negativa preservada no rascunho, erro identificado, atalho de correção focaliza Área do Ciclo e associa unidade/ajuda. Correção permite concluir. |
| Expansores pequenos | Nos estados medidos, botões e `summary` do editor e botões dos diálogos têm pelo menos 44×44 px. Não foram contados checkboxes isolados como alvo completo, pois seus rótulos também são acionáveis. |
| Cores de estado dispersas | Pendência, erro, foco e orientação agora usam variáveis nos CSS de Ciclos/consulta. Restam literais em superfícies compartilhadas de `meuTrabalho.css`; não é uma falha visual comprovada nesta rodada. |
| Saltos de títulos | `heading-order` não reapareceu nos estados inspecionados. Restam avisos distintos de landmarks. |

## Achados atuais

### 1. [P2] Escolher ou confirmar troca de produto deixa o foco sem destino explícito

**Categoria:** acessibilidade. **Local:** `Frontend/src/ProdutoDaEntrada.tsx:25–29` e `:45–48`; retorno padrão em `Frontend/src/Organizacao.tsx:19–29`.

**Reprodução:** buscar ureia, usar Tab para alcançar Ureia e Enter para escolher. Repetir em Trocar produto, selecionar MAP e confirmar. Em 1440 e 390 px, o elemento ativo passa a `BODY` porque o controle acionador sai do DOM. O próximo Tab alcança “Trocar produto” na mesma aplicação: **não há bloqueio nem reinício comprovado no topo**.

**Impacto:** após a ação, desaparece a indicação de foco; falta um destino claro para continuar preenchendo. É uma falha de continuidade, não a falha antiga do diálogo de conclusão. Não foi testado anúncio com leitor de tela.

**Recomendação:** colocar foco em Quantidade após a escolha e devolver para um controle estável da aplicação após confirmar a troca. Reutilizar a estratégia de retorno explícito dos outros diálogos. **Comando:** `$impeccable harden`.

**Referência:** [W3C: foco visível](https://www.w3.org/WAI/WCAG22/Understanding/focus-visible.html). O achado não é apresentado como certificação ou prova isolada de falha normativa. [Evidência](evidencias-reauditoria-ciclos-2026-10-03/confirmacao-foco.json).

### 2. [P2] Três cenários de regressão ainda pressupõem formulários expandidos

**Categoria:** integridade da implementação. **Local:** `Frontend/tests/correcao-ciclo.spec.ts:46` e `Frontend/tests/preenchimento-numerico.spec.ts:127` e `:163`.

O teste de correção tenta preencher Quantidade sem abrir o resumo da aplicação. Os dois de erosão tentam clicar em “Erosão e fósforo” dentro do índice ambiental inicialmente fechado. A suíte original falha por timeout nesses caminhos nas três classes de tela.

**Impacto:** os testes param antes da operação que deveriam validar e produzem uma suíte vermelha, ocultando regressões futuras. Não se confunde esse resultado com quebra do preenchimento real.

**Confirmação:** cópias em `.scratch/audit-ciclos-20261003` adicionaram somente a abertura da aplicação ou o uso do helper existente `selecionarGrupoAmbiental`. Os nove casos correspondentes passaram. Os testes originais foram preservados.

**Recomendação:** atualizar os três cenários para o percurso visível atual, mantendo todas as verificações de persistência, erosão e histórico. **Comando:** `$impeccable harden`.

### 3. [P2] A revisão ainda exige outra consulta para saber quais cálculos estão pendentes

**Categoria:** integridade da implementação e clareza. **Local:** `Frontend/src/Ciclos.tsx:257–269`, `Frontend/src/CalculosDoCiclo.tsx:98–122` e `Frontend/src/ResultadosCiclo.tsx:99–114`.

**Observação:** com perfil e aplicação preenchidos, a revisão informa zero pendências e ressalva corretamente seu escopo. Ela mostra resumos dos dados e o botão para consultar requisitos. O diálogo de conclusão continua genérico: não apresenta os nomes nem as pendências conhecidas dos cálculos daquele documento. É necessário abrir “Cálculos deste Ciclo”. A cobertura limitada da orientação aparece nessa consulta.

**Impacto:** o risco de interpretar zero como sucesso total foi reduzido, mas o operador ainda precisa relacionar duas telas para decidir se deseja completar os dados antes de concluir. É uma melhoria pendente em relação à aceitação proposta na auditoria original; não impede a conclusão nem comprova resultado ambiental incorreto.

**Recomendação:** trazer para a revisão um resumo curto dos requisitos já disponíveis, com atalhos e a limitação da cobertura. Manter distintas suficiência de dados, sucesso do cálculo e prontidão do Inventário. **Comando:** `$impeccable clarify`, com integração ao estado já consultado.

### 4. [P3] Landmarks redundantes na edição e indistinguíveis na prévia

**Categoria:** acessibilidade. **Local:** `Frontend/src/Ciclos.tsx:184` e `Frontend/src/ResultadosCiclo.tsx:172`.

O percurso principal da edição está em um `aside` dentro de `main`, originando `landmark-complementary-is-top-level`. Na prévia há regiões repetidas com o mesmo nome “Dependências do motor”, originando `landmark-unique`.

**Impacto:** a navegação por regiões é mais ruidosa e os blocos de dependências não se distinguem pelo nome. São avisos de boa prática do axe, **não violações WCAG automáticas**.

**Recomendação:** usar um contêiner neutro ao redor do `nav` do percurso; associar as regiões de dependências ao cálculo/Ciclo correspondente ou retirar o landmark extra se ele não ajudar. **Comando:** `$impeccable polish`. [Referência W3C sobre região complementar](https://www.w3.org/WAI/ARIA/apg/patterns/landmarks/examples/complementary.html).

### 5. [P3] Confirmações voltam ao nome original do catálogo

**Categoria:** clareza e integridade da implementação. **Local:** `Frontend/src/ProdutoDaEntrada.tsx:46` e `Frontend/src/Ciclos.tsx:572`.

A escolha e o resumo humanizam produtos, mas o diálogo de troca e a descrição da remoção interpolam `item.produto`. Após escolher MAP, a remoção exibiu “Mono-ammonium phosphate (MAP)”.

**Impacto:** a pessoa precisa reconhecer que o nome em inglês identifica o mesmo produto selecionado em português, justamente durante uma confirmação. A sigla ajuda, e não foi observada exclusão equivocada.

**Recomendação:** usar o rótulo humano nas confirmações e conservar o nome original como informação secundária quando necessário à rastreabilidade. **Comando:** `$impeccable clarify`. [Captura](evidencias-reauditoria-ciclos-2026-10-03/1440-dialogo-detalhe.png).

## Teclado, contraste, toque e responsividade

- Tab percorreu 25 posições do perfil e 35 da aplicação em cada uma das duas larguras principais. Nenhum foco medido ficou inteiramente sob a barra fixa. Enter operou botões e expansores; Escape fechou os diálogos testados. O diálogo modal manteve a navegação interna, sem prender o usuário após fechar.
- A medição de `outline: none` em segmentos nativos de data não foi tratada como defeito: a confirmação visual mostrou o segmento selecionado e borda azul. [Campo de data focalizado](evidencias-reauditoria-ciclos-2026-10-03/1440-foco-data.png).
- Axe não encontrou violações marcadas como WCAG A/AA na amostra. Os únicos IDs de violação foram os dois avisos de landmarks acima. Houve resultados **inconclusivos** de contraste em itens parcialmente cobertos/recortados, diálogos e números do percurso no texto ampliado; não foram convertidos em falhas.
- O par medido no texto do diálogo foi `rgb(23,50,45)` sobre branco, contraste calculado de **13,72:1**; a captura não mostrou a sobreposição sugerida pelo detector. Essa confirmação não resolve automaticamente todos os itens inconclusivos.
- Botões e expansores medidos atingem o padrão de conforto de 44 px. O mínimo AA da [WCAG 2.5.8](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html) é 24 px, com exceções; os dois critérios não foram confundidos.
- Houve toque sintetizado nos grupos ambientais em 390, 768 e 320 px; os testes de adaptação também usaram `tap` em tablet/celular. Trata-se de emulação Chromium, não de aparelho físico ou prova de gestos complexos.
- Uma simulação de texto a 200% por estilos, em viewport de 320 px, não gerou overflow da página nem controles fora da largura. O texto do percurso ficou muito fragmentado. É um ensaio de estresse por estilos, não zoom nativo nem uma certificação de redimensionamento de texto.
- `prefers-reduced-motion` mantém estados textuais e foco. Ainda existe a regra global de transição a `0.01ms` em `styles.css:789`; a regra local de `transition: none` não é a duração efetiva medida. Não foi demonstrada perda de feedback nesta amostra, portanto não se atribuiu falha de acessibilidade só pelo padrão de código.

## Desempenho e apresentação

O build produziu **468,44 kB de JavaScript / 136,25 kB gzip** e **57,25 kB de CSS / 11,51 kB gzip**. O aplicativo continua com um bundle principal. Isso registra o custo transferido; não demonstra lentidão por si só. Não foram executados Lighthouse, rede lenta, perfil de CPU, análise de renders ou carga representativa com dezenas de aplicações.

A disposição em grupos reduz o número de controles simultâneos. A identidade, os rótulos, a barra de salvamento e o agrupamento se mantiveram coerentes nas capturas. O computador segue sendo o ambiente principal do produto; o celular funciona nos caminhos testados, mas ainda exige rolagem extensa.

## Evidência funcional e limites

- **123 testes unitários aprovados em 24 arquivos.**
- A contagem final da suíte de navegador e das confirmações está registrada no quadro de execução abaixo.
- Testes confirmaram cancelamento/remoção, erros numéricos, retorno para correção, grupos com e sem Talhões, unidades/fontes vazias, zeros explícitos, falha de transporte e reenvio, retomada após recarregar, conclusão, consulta e reabertura com recálculo.
- Os nove testes de confirmação são execuções adicionais de três cenários; não são nove funcionalidades distintas. A suíte original não foi “corrigida” pela auditoria nem declarada verde.
- Não houve teste com leitor de tela, Safari/Firefox, dispositivos físicos, baixa conectividade real, todos os motores, todos os módulos ou grande volume de dados. Nenhuma conclusão científica, ambiental ou jurídica foi inferida dos testes fictícios.
- Não foram alterados os arquivos de produto, publicados resultados, criadas issues, feitos commits ou usados cadastros reais.

## Próximas ações

1. **[P2] `$impeccable harden`** — estabilizar o foco da escolha/troca do produto e atualizar os três cenários de navegador.
2. **[P2/P3] `$impeccable clarify`** — antecipar os requisitos conhecidos na revisão e usar rótulos humanos nas confirmações.
3. **[P3] `$impeccable polish`** — ajustar a semântica dos landmarks e conferir a apresentação final das correções.

Os comandos podem ser solicitados individualmente, juntos ou em outra ordem. Depois das correções, repetir `$impeccable audit` no mesmo recorte permite comparar os resultados. Esta entrega documenta os achados; não implementa essas correções.

## Quadro de execução

| Execução | Resultado |
| --- | --- |
| Build de produção, incluindo TypeScript | Aprovado. A primeira tentativa foi bloqueada por `spawn EPERM` do esbuild no sandbox; a execução autorizada fora dessa restrição passou. Isso não foi classificado como defeito do produto. |
| Testes unitários do frontend | **123/123**, em 24 arquivos. |
| Suíte original de navegador: 21 cenários × 3 telas | **54 aprovados, 9 falhos**, nenhum ignorado; 11,8 minutos. As nove falhas correspondem aos três cenários desatualizados descritos no achado 2. |
| Confirmação de reabertura/correção com aplicação expandida | **3/3**, uma por tela; 7,7 segundos. |
| Confirmação de erosão com índice expandido | **6/6**, duas por tela; 26,6 segundos. |
| Inspeção complementar | **70 estados**, zero overflow da página e zero erros JavaScript; 58 ocorrências do aviso de região complementar e duas do aviso de nomes repetidos. |
| Contraste automatizado inconclusivo | **15 estados** exigiram avaliação manual de pelo menos um elemento; o par do diálogo foi confirmado, sem alegação de cobertura integral dos demais. |

Arquivos: [suíte original](evidencias-reauditoria-ciclos-2026-10-03/tests.json), [log das falhas](evidencias-reauditoria-ciclos-2026-10-03/tests.log), [confirmação de correção](evidencias-reauditoria-ciclos-2026-10-03/confirmation-tests.json), [confirmação de erosão](evidencias-reauditoria-ciclos-2026-10-03/numeric-confirmation-tests.json), [resumo da inspeção](evidencias-reauditoria-ciclos-2026-10-03/resumo-inspecao.json) e [hashes de fontes centrais](evidencias-reauditoria-ciclos-2026-10-03/fontes-sha256.json).

Os serviços temporários foram encerrados após os testes, com verificação de ausência de listeners nas portas 15173 e 18081. [Registro de encerramento](evidencias-reauditoria-ciclos-2026-10-03/encerramento.json).
