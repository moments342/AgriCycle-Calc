# Reauditoria de Ciclos após harden, clarify e polish

4 de outubro de 2026 · Impeccable audit · checkout local e build de produção · ambiente descartável.

## Veredito de integridade

**O sistema de interface permanece coerente com o produto, com ressalvas.** Os cinco achados da [reauditoria de 03/10](reauditoria-ciclos-2026-10-03.md) foram **resolvidos no escopo exercitado**. Preenchimento, correção, retomada, conclusão, reabertura e recálculo funcionaram com persistência real em H2. Unidades, fontes, confirmação explícita de erosão e histórico foram preservados nos casos testados.

**A auditoria encontrou uma nova regressão P1:** ações do resumo de requisitos têm nomes acessíveis que não contêm seu texto visível. As correções de foco e landmarks passaram; isso não elimina a divergência entre o nome programático e o texto dos novos botões.

O detector Impeccable retornou três alertas `side-tab`, nas bordas de conclusão, resultado pendente e somente leitura. Essas bordas usam tokens, acompanham mensagens textuais e expressam estados reais. Os alertas heurísticos não foram classificados como defeitos. [Saída integral do detector](evidencias-reauditoria-ciclos-2026-10-04/detector.json).

## Resultado executivo e notas

**14/20 — Bom, com uma correção de acessibilidade prioritária.** Inventário atual: **0 P0, 1 P1, 1 P2 e 2 P3**. Os três últimos itens são resíduos das auditorias originais; não representam falhas de persistência ou cálculo.

| Dimensão | Nota | Fundamentação e limite |
| --- | ---: | --- |
| Acessibilidade | **2/4** | Foco, erros associados, diálogos e landmarks funcionam; há violação confirmada de nome acessível no novo resumo. Sem ensaio com leitor de tela ou comando de voz real. |
| Desempenho | **3/4** | Build aprovado, formulários ambientais progressivos e ausência de erros JavaScript na inspeção. Bundle único; sem perfil de CPU, rede lenta ou benchmark de carga. |
| Responsividade | **3/4** | Sem overflow horizontal nem controles medidos fora da largura em 118 estados. Alvos medidos ≥44 px; rolagem ambiental ainda extensa. Emulação Chromium, sem dispositivo físico ou zoom nativo. |
| Tematização | **3/4** | Estados de Ciclos e requisitos usam tokens; alguns estilos compartilhados repetem cores literais. Não há requisito confirmado de modo escuro. |
| Integridade da implementação | **3/4** | Os 90 testes originais atuais passaram; preservação de dados e histórico confirmada. Restam a regressão de nomes e oportunidades de clareza/manutenção descritas abaixo. |
| **Total** | **14/20** | **Bom — atender os pontos fracos.** |

A nota é um julgamento da amostra, não certificação WCAG nem validação científica. Os 15/20 de 03/10 não são diretamente comparáveis: esta rodada examinou o novo resumo e acionou uma regra de acessibilidade que não fazia parte da varredura padrão. A redução não significa que as cinco correções anteriores falharam.

## Ambiente e método

- HEAD `12ad6ed41922e3f066fc0d39e6100614a130396b` **mais as alterações locais preexistentes**, inclusive arquivos ainda não versionados. A auditoria não representa somente esse commit.
- Contexto do Impeccable carregado uma vez para `Frontend/src/Ciclos.tsx`; playbook `audit` aplicado. Modo da superfície: operação. Nenhuma edição de UI, alteração de testes originais ou reparo de configuração.
- Spring/H2 em memória, iniciado por `Frontend/scripts/start-e2e-backend.mjs`, porta **18081**. O log confirma `jdbc:h2:mem:agricycle_e2e`, H2 2.3 e saúde `UP`.
- Frontend compilado com `VITE_API_URL=http://127.0.0.1:18081` e servido por Vite preview em **15173**, HTTP 200. Dados de teste não foram enviados ao PostgreSQL de desenvolvimento.
- Chrome/Chromium **154.0.8037.97**, axe-core **4.10.3**. Telas de 1440×1000, 1280×720, 768×1024, 390×844 e 320×720; testes também redimensionaram para 844×390. Ensaio de fontes a 200% por CSS em 320 px.
- Contas, fontes, Fazendas, Inventários, Talhões e Ciclos fictícios. Cenário complementar: Milho, 2 ha, 6 t, ureia de 100 para 200 kg/ha, pH 6 com fonte fictícia.
- Uma inspeção agrupada de **70 estados gerais + 48 estados do resumo/polish**, seguida de confirmação dirigida dos nomes e da persistência do ciclo de vida. As contagens incluem estados e larguras diferentes, não 118 funcionalidades independentes.

Evidências de ambiente: [saúde e HTTP](evidencias-reauditoria-ciclos-2026-10-04/ambiente.json), [backend](evidencias-reauditoria-ciclos-2026-10-04/backend.log), [resumo estruturado](evidencias-reauditoria-ciclos-2026-10-04/resumo.json).

## Cinco achados de 03/10: classificação

“Resolvido” vale para o problema e a cobertura indicados, sem pressupor todas as combinações do sistema.

| ID anterior | Situação | Evidência atual | Limitação |
| --- | --- | --- | --- |
| 1. P2 — escolha/troca de produto deixava foco no BODY | **Resolvido** | `distill-ciclos.spec.ts:161`: escolha inicial, mesma escolha, troca confirmada, cancelamento, Escape e Fechar; foco em Quantidade, busca ou produto conforme a ação. Duas aplicações e recortes por Talhão; **6/6 execuções**. `clarify-ciclos.spec.ts:199` confirma Quantidade após troca e preservação de identidade/dose. | Chromium; não foi avaliado anúncio por leitor de tela. |
| 2. P2 — três cenários pressupunham formulários abertos | **Resolvido** | Os arquivos originais agora abrem a aplicação ou usam `selecionarGrupoAmbiental`. O cenário de correção e os dois de erosão passaram nas três telas: **9/9**, dentro dos 90 testes. Não foram usadas cópias corrigidas para substituir esses resultados. | A suíte executada é o recorte de Ciclos listado abaixo, não toda a suíte E2E do repositório. |
| 3. P2 — revisão exigia outra consulta para conhecer pendências dos cálculos | **Resolvido** | `ResumoRequisitosCiclo` aparece na revisão e na confirmação, identifica documento/versões, distingue dados e resultado, lista pendências e oferece retorno ao campo. Os **21/21** testes de clarify também exercitam erro 503, resposta atrasada, mudança da Revisão, histórico e recuperação. | Orientação continua limitada a quatro famílias, com ausência explicitamente comunicada. A nova falha de nome acessível é registrada separadamente como A1. |
| 4. P3 — landmarks redundantes e dependências indistinguíveis | **Resolvido** | Percurso em contêiner neutro com `nav` nomeado; dependências sem landmark repetido. Nenhum aviso anterior nas 118 inspeções. Confirmação adicional com **duas dependências reais na prévia**, em 1440 e 390 px: zero `landmark-unique`, `landmark-complementary-is-top-level` e `heading-order`. | Sem leitor de tela real. A prévia desta auditoria veio dos motores e da API, sem interceptação de resultados. |
| 5. P3 — confirmações voltavam ao nome original do catálogo | **Resolvido** | Troca mostra “Fosfato monoamônico (MAP)” → “Ureia”; remoção usa o mesmo nome humano. O teste confirma que `Mono-ammonium phosphate (MAP)`/`Urea`, IDs e quantidade persistidos seguem o contrato. **3/3 execuções**. | Exemplos MAP e ureia; não certifica tradução integral do catálogo. |

Bases: [produto e foco](../../Frontend/src/ProdutoDaEntrada.tsx), [resumo de requisitos](../../Frontend/src/ResumoRequisitosCiclo.tsx), [testes originais](evidencias-reauditoria-ciclos-2026-10-04/tests.json), [confirmação real](evidencias-reauditoria-ciclos-2026-10-04/confirmacao.json).

## Correções da auditoria de 01/10

Referência: [auditoria original e complemento de implementação](ciclos-2026-10-01.md).

| Achado anterior | Situação | Evidência e limite atuais |
| --- | --- | --- |
| 1. P1 — remoção imediata sem confirmação/desfazer | **Resolvido** | Confirmação antes da remoção; cancelar/Escape preservam etapa, entrada e resíduo no servidor. Remoção confirmada é persistida. Testes de acessibilidade: **12/12**. Outros grupos têm proteção no código, mas nem todo tipo de remoção foi repetido nesta rodada. |
| 2. P1 — nome acessível divergente do texto visível | **Parcial** | “Retomar preenchimento” e “Consultar Ciclo” estão corrigidos e passaram. O padrão reapareceu nos novos botões de requisitos: **A1**. Não é uma regressão desses dois botões antigos. |
| 3. P2 — fechar conclusão perdia foco | **Resolvido** | Escape, Fechar e retorno ao preenchimento preservam o acionador nos testes; navegação por pendência chega ao campo e retorna ao título do resumo. |
| 4. P2 — erro numérico genérico e unidade sem associação | **Resolvido** | Área inválida salva como rascunho, erro associado, atalho para o campo, unidade/ajuda acessíveis; pendência territorial abre a entrada e o Talhão corretos. Não significa que texto inválido seja aceito pelo motor. |
| 5. P2 — expansores pequenos | **Resolvido** | Nenhum botão/`summary` inspecionado abaixo de 44×44 px; diálogos, revisão e grupos incluídos. Rótulos de checkboxes não foram tratados como alvos limitados à caixa nativa isolada. |
| 6. P2 — cores recorrentes dispersas | **Parcial** | Cores de estado, foco e requisitos centralizadas; literais compartilhados ainda persistem em `meuTrabalho.css`. Resíduo de manutenção **A4/P3**, sem quebra visual demonstrada. |
| 7. P3 — saltos de títulos | **Resolvido** | `heading-order` não reapareceu nos estados examinados, inclusive prévia real e requisitos. Afirmativa limitada à amostra. |

## Achados da auditoria de preenchimento de 02/10

Referência: [auditoria de usabilidade](usabilidade-preenchimento-ciclos-2026-10-02.md).

| Achado anterior | Situação | Evidência e limite atuais |
| --- | --- | --- |
| Unidade selecionada antes do número era perdida | **Resolvido** | `cm` persiste antes do número; apagar conserva unidade e fonte. API, reload/retomada e redigitação conferidos. |
| Correção numérica apagava fonte | **Resolvido** | Raiz, carbono, erosão e metais preservam origem durante apagar/redigitar; `31.25 cm` mantém “Perfil de solo fictício”. Ausência permanece distinta de zero. |
| Apagar medida de erosão confirmava referência | **Resolvido** | Campo vazio mantém `fatoresRegionaisConfirmados` ausente/falso. Adoção exige confirmação própria; cancelamento preserva ajustes; limpeza pede confirmação. Por Talhão, Norte confirma sem autorizar Sul. **32/32** testes do backend de erosão e cenários numéricos no navegador. |
| Ficha ambiental extensa sem priorização | **Parcial** | Sete grupos, um formulário ativo, dados preservados entre grupos e atalhos para requisitos conhecidos. Erosão continua com 24 inputs e página extensa; orientação não cobre todos os motores. **A2/P2**. Não foi medido tempo de tarefa com assistentes técnicos. |
| Zero pendências parecia equivaler a cálculos prontos | **Resolvido** | Escopo do preenchimento explicado; revisão e diálogo mostram requisitos/resultados e cobertura. Ciclo concluiu com **3 motores atuais, 7 pendentes e 2 não aplicáveis** no cenário complementar, sem afirmar Inventário pronto. |
| Enums, nomes em inglês e formatos técnicos | **Parcial** | Produtos, cultura e confirmações usam nomes humanos; dados originais continuam rastreáveis. Datas da revisão/comparação permanecem ISO: **A3/P3**. |
| Escolha redundante de produto/tipo/catalogação | **Resolvido** | Busca por nome humano, produto selecionado e composição reconhecida no percurso testado. Grupo metodológico permanece escolha explícita; não foi inferido cientificamente pela interface. |
| Validação decimal inconsistente | **Resolvido** | `CampoDecimal`, mensagens, `aria-invalid`, descrições, escala persistida e limites exercitados. PestLCI conserva doze casas; zeros explícitos não viram ausência. |
| Contexto/cabeçalhos competiam com o trabalho | **Parcial** | Revisão administrativa recolhida, salvamento visível e percurso compacto melhoram o computador. Celular ainda tem contexto e rolagem extensos; não há evidência de controle inacessível. Considerado junto da carga de preenchimento em A2, sem duplicar a contagem. |
| Produção total confundida com produtividade | **Resolvido** | “Produção total colhida no Ciclo”, explicação do total versus kg/ha e exemplo de conversão observados. Não há divisão/rateio implícito. |
| Aplicações sempre abertas e revisão sem atalhos | **Parcial** | Resumos fechados, produto/dose/situação, “Editar esta aplicação” e retorno à revisão preservam IDs e dados. A proposta adicional de duplicar no mesmo Ciclo não foi implementada; é uma oportunidade ainda aberta, sem novo defeito funcional demonstrado. |

Não houve achado anterior integralmente persistente nos mesmos termos. As partes ainda presentes estão indicadas nas linhas **Parcial**, sem reatribuir automaticamente a severidade antiga.

## Achados atuais por prioridade

### A1. [P1] Nome acessível substitui parte do texto das ações de requisitos

**Categoria:** acessibilidade. **Local:** `Frontend/src/ResumoRequisitosCiclo.tsx:42–44`.

**Reprodução:** abrir Revisão e conclusão de um Ciclo com ureia e parâmetros incompletos; expandir pendências de Lixiviação de nitrato e N₂O. Repetir no diálogo Concluir Ciclo.

| Texto visível | Nome acessível confirmado no navegador |
| --- | --- |
| Preencher dado | Preencher Irrigação anual (mm/ano) para Lixiviação de nitrato |
| Corrigir dados de origem | Conferir origem de Resultado de Lixiviação de nitrato para N₂O no ar |

Foram confirmadas **14 ações afetadas em cada um de quatro estados**: revisão e diálogo, desktop e celular. O snapshot acessível e `toHaveAccessibleName` confirmam o nome; a execução explícita de `label-content-name-mismatch` também retorna os 14 nós. São repetições da mesma causa, não 56 defeitos distintos.

**Impacto:** quem tenta acionar pelo texto que vê pode precisar adivinhar outro comando; a fala programática também diverge do rótulo. O critério [WCAG 2.5.3, nível A](https://www.w3.org/WAI/WCAG22/Understanding/label-in-name.html) exige que o nome contenha o texto visível. A incompatibilidade está demonstrada; não se afirma ensaio com software de voz real.

**Recomendação:** formar o nome a partir da ação visível exata e acrescentar campo/cálculo depois, por exemplo “Preencher dado: Irrigação anual…”. Aplicar a mesma regra às três variantes da ação e cobri-las nos testes. O padrão já existe em `CalculosDoCiclo.tsx:56–69`.

**Comando sugerido:** `$impeccable harden`. Prioridade antes de liberar a nova superfície para uso acessível.

Evidências: [DOM, snapshot acessível e axe dirigido](evidencias-reauditoria-ciclos-2026-10-04/confirmacao.json), [botão na revisão](evidencias-reauditoria-ciclos-2026-10-04/1440-revisao-nome-acessivel.png), [botão no diálogo em celular](evidencias-reauditoria-ciclos-2026-10-04/390-dialogo-nome-acessivel.png).

### A2. [P2] Priorização ambiental ainda é parcial nos grupos extensos

**Categoria:** integridade do fluxo e responsividade. **Local:** grupos em `Frontend/src/Ciclos.tsx:217–232`, formulário de `Frontend/src/ErosaoCiclo.tsx` e cobertura mostrada em `ResumoRequisitosCiclo.tsx`.

A divisão em grupos resolve a ficha simultânea original, mas Erosão ainda exibe **24 inputs**, com altura total de página de **3.557 px em 1440** e **5.832 px em 390**. “Produção e carbono” exibe 5 inputs e 2 seletores. Os resumos dos grupos não equivalem à suficiência dos motores; a orientação detalhada cobre quatro famílias e declara a ausência nas outras oito.

**Impacto:** para famílias sem orientação detalhada, o operador ainda precisa interpretar a ficha e decidir quais informações obter. Há caminho de trabalho e não foi demonstrado bloqueio; a sobrecarga e o ganho de tempo não foram medidos com usuários. Não se propõe inventar requisitos científicos no frontend.

**Recomendação:** planejar a próxima informação e a apresentação de referências/ajustes nos grupos longos, respeitando cobertura e backend; validar com tarefa representativa antes de ampliar regras. **Comando:** `$impeccable shape`.

Evidências: [controles e alturas por grupo](evidencias-reauditoria-ciclos-2026-10-04/resumo.json), [erosão em celular](evidencias-reauditoria-ciclos-2026-10-04/390-grupo-5.png).

### A3. [P3] Datas dos resumos continuam no formato ISO

**Categoria:** clareza. **Local:** `Frontend/src/Ciclos.tsx:601` e `:635`.

Revisão e comparação interpolam `dataInicial`/`dataFinal`, exibindo `2026-01-01 a 2026-06-30`. O período está correto, mas o formato exige interpretação diferente do restante da interface em português. Não foi observada inversão ou perda de data.

**Recomendação:** apresentar datas locais legíveis sem transformar a data civil por fuso horário; conservar o valor canônico. **Comando:** `$impeccable clarify`.

### A4. [P3] Estilos compartilhados repetem cores que já têm tokens

**Categoria:** tematização. **Local:** `Frontend/src/meuTrabalho.css:16`, `:30` e `:39`, além das superfícies em `:76–112`.

`#e8f5ed` reaparece em hover/navegação apesar de `--mt-selection`; `#fbfcfa` reaparece em campos apesar de `--mt-field`. Ciclos e requisitos estão mais consistentes, mas esses literais compartilhados podem divergir em futura manutenção. Não houve falha visual ou de contraste atribuída a isso nesta rodada.

**Recomendação:** consolidar aliases equivalentes em uma futura passada, preservando a aparência e verificando os consumidores compartilhados. **Comando:** `$impeccable polish`.

## Resultados reais dos testes

| Execução | Resultado |
| --- | --- |
| `npm run build` com API em 18081 | **Aprovado**, TypeScript + Vite. JS **474,76 kB / 137,82 kB gzip**; CSS **58,95 kB / 11,78 kB gzip**. |
| `npm test -- --run` | **123/123**, 24 arquivos. |
| Maven `-Dtest=Issue30ErosaoIntegrationTest,CicloIntegrationTest test` | **38/38**: 32 de erosão + 6 de Ciclos; zero falhas/erros/ignorados. |
| `adapt-ciclos.spec.ts` | **3/3**. |
| `ciclos-acessibilidade.spec.ts` | **12/12**. |
| `clarify-ciclos.spec.ts` | **21/21**. |
| `correcao-ciclo.spec.ts` | **6/6**. |
| `distill-ciclos.spec.ts` | **15/15**. |
| `preenchimento-flow-a.spec.ts` | **18/18**. |
| `preenchimento-numerico.spec.ts` | **15/15**. |
| **Navegador: 30 cenários × 3 telas** | **90/90**, zero falhos, ignorados ou flaky; **219,3 s**, sem retries. |
| Inspeção geral + resumo | **70 + 48 estados**, zero overflow horizontal, controles medidos fora da largura ou erros JavaScript. |
| Axe padrão | Zero violações retornadas nos 118 estados; **15 estados com contraste inconclusivo**. Essa saída não cobre automaticamente a regra de nomes acima. |
| Confirmação dirigida de nomes | `label-content-name-mismatch`: **14 nós por estado**, em quatro estados. Achado confirmado por texto visível e nome acessível. |
| Confirmação complementar do ciclo de vida | **2 jornadas completas**, desktop/celular; resultados e documentos registrados pela API. |
| Preservação do checkout | SHA-256 dos **443 arquivos existentes** em `Frontend/src`, `Frontend/tests` e `Backend/src` iguais antes/depois. `git diff --check` sem erros. |

Comando do navegador: `node node_modules/@playwright/test/cli.js test --config ../.scratch/audit-ciclos-20261004/playwright.config.cjs`, executado em `Frontend`. Essa configuração usa os arquivos originais atuais, um worker, três projetos e os serviços isolados previamente iniciados.

Os testes verdes não certificam acessibilidade: os testes atuais de requisitos buscam os controles pelo nome programático e não verificam se esse nome inclui o rótulo visível. Essa lacuna explica a convivência de 90 aprovações com A1.

Logs: [build](evidencias-reauditoria-ciclos-2026-10-04/build.log), [unitários](evidencias-reauditoria-ciclos-2026-10-04/unit.log), [backend](evidencias-reauditoria-ciclos-2026-10-04/backend-tests.log), [navegador](evidencias-reauditoria-ciclos-2026-10-04/tests.log), [JSON do navegador](evidencias-reauditoria-ciclos-2026-10-04/tests.json), [integridade de fontes](evidencias-reauditoria-ciclos-2026-10-04/integridade-fontes.json).

### Ocorrências da execução

Build e Vitest inicialmente encontraram `spawn EPERM` no sandbox; a repetição autorizada fora dessa restrição passou. Os logs iniciais foram preservados como `build-sandbox.log` e `unit-sandbox.log`. Não foi uma falha do produto.

O roteiro temporário geral parou porque “Amônia” passou a identificar dois títulos após o clarify. O seletor foi limitado à região correta; a retomada preservou as 14 medições já feitas, sem contá-las duas vezes. A confirmação auxiliar precisou aguardar a carga de requisitos e a resposta persistida da reabertura; as duas tentativas interrompidas estão registradas em `confirmacao-tentativa-inicial.*` e `confirmacao-tentativa-2.*`. Depois dessas correções exclusivamente no roteiro temporário, as duas jornadas concluíram. Nenhuma dessas tentativas foi apresentada como teste original aprovado ou como defeito do produto.

## Persistência e comportamento observado

- **Salvar e recuperar:** falha de transporte interceptada no navegador; área editada de 2 para 3,75 permaneceu local, com “Alterações sem confirmação”, enquanto a API continuava em 2. Após liberar a comunicação e “Tentar salvar novamente”, a API retornou 3.75 e a UI confirmou o salvamento. Falha de retomada também foi exercitada e recuperada. Não é teste de conectividade física ou funcionamento offline.
- **Fontes e unidades:** seleção de unidade com número vazio, apagar/redigitar, troca de grupos, reload e retomada mantiveram unidade, escala e origem nos exemplos de raiz, carbono, erosão e metais. PestLCI preservou doze casas. Texto inválido continuou rascunho com erro acessível.
- **Erosão:** apagar não confirmou fatores; cancelar substituição manteve o documento; adotar fatores e limpar contexto exigiram as ações explícitas; confirmação e ajustes manuais permaneceram independentes por Talhão.
- **Conclusão e correção:** nas duas jornadas complementares, `CONCLUIDO → RASCUNHO → CONCLUIDO`. Reabrir deixou três motores desatualizados e os sucessos antigos fora dos totais. A dose passou de 100 para 200 kg/ha, mantendo ID, unidade e escala.
- **Recálculo e histórico:** quantidade de lotes `1 → 2 → 3`; o lote original permaneceu idêntico na comparação dos JSONs. Amônia passou de **8,91 para 17,82 kg NH₃/ha** no cenário de pH 6; o histórico conserva ambos. O recálculo recuperou três motores atuais, mantendo sete pendentes e dois não aplicáveis. São resultados fictícios da execução, não validação da metodologia científica.

As respostas completas estão em [confirmacao.json](evidencias-reauditoria-ciclos-2026-10-04/confirmacao.json); a comparação de lotes e estados está em [resumo.json](evidencias-reauditoria-ciclos-2026-10-04/resumo.json). Capturas selecionadas dos testes originais estão na [pasta de evidências](evidencias-reauditoria-ciclos-2026-10-04/testes/).

## Teclado, contraste, semântica e responsividade

O percurso por Tab registrou 25 posições no perfil e 35 na aplicação, em desktop e celular, incluindo a saída final do documento para o navegador. Esse BODY terminal não é a perda de foco após escolher produto. Os testes específicos dessa escolha verificaram o destino esperado e a continuidade entre aplicações/Talhões.

Foram medidos 36 destinos de foco no resumo e no percurso: todos com contorno, nenhum inteiramente coberto pela barra de salvamento. Enter acionou expansores e botões; os diálogos mantiveram Tab/Shift+Tab internamente, e Escape restaurou o acionador. A passagem para Irrigação e o retorno ao título de requisitos foram confirmados.

Os pares de texto medidos no resumo têm contraste mínimo de **5,33:1**. O axe deixou resultados inconclusivos em 9 estados gerais e 6 estados de diálogo com pendências expandidas, incluindo conteúdo recortado/rolado e caracteres curtos. Capturas foram examinadas; não se converteu “inconclusivo” em aprovação integral nem em falha automática. Não houve contraste insuficiente confirmado nesta amostra.

Botões e expansores medidos atingiram o alvo do projeto de 44 px. Isso é diferente do mínimo de 24 px, com exceções, da [WCAG 2.5.8](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html). Houve toque sintetizado nos grupos ambientais e no percurso em tablet/celular; não foram exercitados gestos complexos nem aparelhos físicos.

Em 320 px com fontes ampliadas por CSS, o percurso se organizou em uma coluna e os números permaneceram acomodados, sem overflow horizontal. Há mais rolagem; o ensaio não equivale a zoom nativo. A preferência de movimento reduzido foi exercitada: os estados textuais e o foco permaneceram disponíveis. A regra global de `0.01ms` em `styles.css:789–795` continua presente; não se demonstrou perda de feedback para classificá-la como defeito.

Evidências: [inspeção geral](evidencias-reauditoria-ciclos-2026-10-04/evidencias.json), [resumo, foco e contraste](evidencias-reauditoria-ciclos-2026-10-04/resumo/inspection.json), [revisão desktop](evidencias-reauditoria-ciclos-2026-10-04/resumo/1440-revisao.png), [texto ampliado](evidencias-reauditoria-ciclos-2026-10-04/resumo/320-text200-perfil.png), [prévia real](evidencias-reauditoria-ciclos-2026-10-04/1440-previa-real.png).

## Prioridades recomendadas e limites

1. **[P1] `$impeccable harden`** — alinhar texto visível e nome acessível nas variantes dos atalhos de requisitos; acrescentar verificação desse contrato.
2. **[P2] `$impeccable shape`** — planejar a priorização dos grupos ambientais extensos, com cobertura real e tarefa representativa, antes de ampliar a implementação.
3. **[P3] `$impeccable clarify`** — humanizar as datas dos resumos sem mudar valores persistidos.
4. **[P3] `$impeccable polish`** — consolidar tokens residuais e conferir visualmente as alterações eventualmente autorizadas.

Os comandos podem ser solicitados um por vez, juntos ou em outra ordem. Depois das correções, repetir `$impeccable audit` no recorte afetado. Nesta etapa, nenhuma correção foi implementada.

Não houve teste com leitor de tela, software de voz, Safari/Firefox, dispositivos físicos, zoom nativo, rede lenta real, grande volume de aplicações, PostgreSQL nativo ou todos os motores. Não foram repetidos todos os módulos e testes E2E globais do repositório. A ausência de erro na amostra não prova conformidade integral, prontidão de produção nem correção científica de todas as famílias.

**Serviços temporários encerrados.** A árvore de processos criada para H2/Vite foi identificada e encerrada; não restaram listeners em 18081/15173, e ambas as conexões TCP foram recusadas. [Encerramento](evidencias-reauditoria-ciclos-2026-10-04/encerramento.json) · [verificação das portas](evidencias-reauditoria-ciclos-2026-10-04/portas-encerradas.json).

**Sem commit, push ou alterações de produto/testes originais.** Entrega restrita ao relatório, evidências e roteiros temporários da auditoria.
