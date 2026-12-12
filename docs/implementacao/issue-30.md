# Issue #30 — fósforo e metais no Ciclo real

## Entrega e limite de aceite

Implementação na aplicação real: Documento agrícola schema 7, formulário, autosave, conclusão, snapshots, contribuições canônicas e prévia. O contexto de erosão é único e reutilizado pelos dois motores existentes, cujas fórmulas não foram alteradas. Código e verificação foram registrados no commit `3147175753bd4a3fc1662ba662da53e82788c76d`.

**A pendência de fontes foi resolvida e publicada em 18/09/2026 no escopo de um cenário bibliográfico completo e reproduzível; a #30 está concluída com 10/10 critérios.** O cenário usa fontes originais para os seis metais em nitrato de amônio, esterco bovino e trigo; área, doses e condições de simulação estão explicitamente identificadas. API e navegador conferem entradas, retirada, água, saldo e proveniência. Não se trata de observação real de campo, equivalência analítica total entre materiais ou validação de todo o catálogo. Publicação, encerramento como `completed` e atualização do Trello foram autorizados após a validação e conferidos nos sistemas remotos.

A #30 havia sido reaberta nesta data com nove dos dez critérios originais concluídos e o último bloqueado pelas fontes. O caminho implementado continua exigindo análise manual com unidade e fonte explícitas. Os testes sintéticos anteriores não foram promovidos a dados agronômicos; o novo [cenário de referência](../pesquisa-planilha/Metais%20Pesados/Cenario%20de%20referencia%20-%20issue%2030.md) acrescenta a evidência bibliográfica que faltava.

### Histórico de publicação e encerramento administrativo

Em 18/09/2026, após a comunicação dessa lacuna, o responsável solicitou explicitamente commit, push, fechamento da issue e atualização do Trello com a documentação. Essa autorização amplia o limite anterior de entrega exclusivamente local. A publicação usa a branch atual `main`, preservando as alterações e os protótipos alheios; não envolve PR, merge ou implantação.

O encerramento inicial foi administrativo e não certificou o aceite integral: o GitHub usou o motivo `not_planned`, mantendo o último critério desmarcado. Naquela entrega, o cartão do Trello permaneceu com aceite bloqueado pela fonte externa, nove critérios concluídos e o último pendente. Ainda em 18/09/2026, a reabertura foi autorizada para concentrar a implementação e a pendência obrigatória no ticket original. O fechamento administrativo anterior não transforma a ausência de fonte em zero nem habilita contribuições sem teores válidos.

- Issue: https://github.com/moments342/AgriCycle-Calc/issues/30
- Cartão: https://trello.com/c/UEtcsTbl
- Mapa do MVP, cujo aceite não é encerrado por esta entrega: https://github.com/moments342/AgriCycle-Calc/issues/13
- Dependência #25 já concluída; a pendência documental/agronômica motivou o plano abaixo, posteriormente executado.

Para completar o aceite afetado, eram necessárias fontes verificáveis para Cd, Cu, Pb, Cr, Hg e As nas aplicações efetivamente usadas e na colheita, declarando base de concentração e matéria seca/densidade quando aplicáveis. As fontes deveriam permitir repetir um cenário de referência completo pela API e pela prévia. Os testes sintéticos publicados demonstram o comportamento e as conversões, mas não substituem essa evidência.

### Plano executado para concluir o último critério

O detalhamento abaixo foi incorporado do desdobramento temporário da issue 43 à #30. São sete etapas do único critério original que estava pendente; os nove já atendidos e suas evidências permanecem preservados. A dependência específica de metais foi resolvida; o [aceite integrado #41](https://github.com/moments342/AgriCycle-Calc/issues/41) e o [mapa #13](https://github.com/moments342/AgriCycle-Calc/issues/13) permanecem abertos pelos demais critérios.

1. Documentar uma matriz de cobertura das fontes de aplicações minerais, orgânicas e colheita. Separar registros sustentados por evidência daqueles sem cobertura e identificar precisamente lacunas de As/Hg, matéria seca e densidade. A validação de um cenário não comprova todo o catálogo.
2. Obter fontes primárias verificáveis suficientes para as seis espécies em cada aplicação utilizada e na colheita do cenário. Registrar autor/instituição, versão/data, referência acessível ou identificador, página/tabela/registro, material/cultura e contexto de aplicação. Uma referência genérica a WFLDB ou Agribalyse não basta.
3. Registrar cada valor, unidade e base de concentração (produto, matéria seca, volume ou nutriente), massa/volume original, composição NPK e matéria seca/densidade quando necessárias, com suas fontes. Resolver divergências de base por evidência documental. Vazio, `na`, ausência e valores abaixo do limite de detecção/quantificação não viram zero arbitrariamente; qualquer tratamento exige fundamento explícito na fonte/metodologia.
4. Produzir memória de cálculo independente da implementação, com entradas e resultados esperados literais para Cd, Cu, Pb, Cr, Hg e As. Conferir erosão para água, entradas mineral/orgânica aplicáveis, retirada da colheita e saldo no solo, com unidade, área, ano/período e precisão declarados. Identificar os teores fixos do solo como parâmetros herdados do motor, sem apresentá-los como medição ou regionalização do cenário. Hipóteses de simulação devem ser identificadas; o conjunto não pode ser apresentado como observação real de campo se contiver essas hipóteses.
5. Reproduzir o cenário pela API HTTP pública e pela interface real: preencher, salvar, retomar, concluir e consultar snapshots, contribuições e prévia. Conferir as seis espécies, compartimentos, resultados esperados e proveniência congelada e visível em desktop 1440 px, tablet 768 px e tarefas essenciais em 390 px, preservando a fonte manual rastreável existente.
6. Preservar regressões de dados/fonte ausentes, bases incompatíveis, confirmação anual, território incompleto e saldo negativo. Ausência não produz zero nem contribuição parcial; saldo negativo permanece diagnóstico. Manter a regressão de fósforo e a independência entre motores. Corrigir somente falhas demonstradas pela nova evidência, pela fronteira pública e sem substituir fórmulas silenciosamente.
7. Registrar fontes, alcance, memória de cálculo e resultados de execução, com comandos e resultados de testes/build separados por suíte, atualizando esta documentação e o acompanhamento do MVP/#41. Se faltar fonte indispensável ao cenário completo, registrar exatamente o dado/documento necessário e manter a #30 aberta e o aceite afetado bloqueado.

A implementação-base foi reutilizada. A pesquisa e o cenário estão registrados na seção seguinte; limites de acesso às fontes estão identificados nas notas. Permanecem as bases anuais e a ausência de rateio automático por dias ou por Talhão. Refatorações arquiteturais não bloqueantes e a certificação geral do MVP em PostgreSQL continuam fora desta pendência. Novas alterações preservam autorização, somente leitura, versão esperada, idempotência e auditoria; publicação e fechamento seguem autorização própria.

Testes existentes para a retomada: `Backend/src/test/java/com/agricycle/p03/Issue30ErosaoIntegrationTest.java`, `Frontend/src/ErosaoCiclo.test.ts` e `Frontend/tests/erosao-ciclo.spec.ts`. As contagens das seções históricas de entrega ao final são da implementação já publicada; a verificação desta retomada está separada abaixo.

## Retomada: fontes e cenário bibliográfico

Três frentes de pesquisa trataram fontes de colheita, insumos e metodologia/proveniência. A integração e a correção da interface foram realizadas no trabalho principal; uma conferência documental e aritmética independente revisou o cenário antes dos testes. As revisões finais Standards/Spec usam Luna com esforço máximo.

| Etapa do plano | Evidência produzida |
| --- | --- |
| 1. Cobertura | [Matriz de 41 registros](../pesquisa-planilha/Metais%20Pesados/Matriz%20de%20cobertura%20-%20issue%2030.md); nenhum com os seis teores numéricos; hash do XLSX preservado |
| 2. Fontes primárias | [CONTASOL para os insumos](../pesquisa-planilha/Metais%20Pesados/Fontes%20de%20insumos%20-%20issue%2030.md), tabelas 49/p.117 e 101/p.142; [IPE1994 material556](../pesquisa-planilha/Metais%20Pesados/Fontes%20de%20colheita%20-%20issue%2030.md), p.19, para trigo |
| 3. Bases | Mineral mg/kg produto; orgânico e colheita mg/kg MS; NPK27/0/0 do CONTASOL; MS20% hipotética do esterco e MS85% referencial SALCA; doses em massa dispensam densidade |
| 4. Memória | [Cenário](../pesquisa-planilha/Metais%20Pesados/Cenario%20de%20referencia%20-%20issue%2030.md), ficha JSON literal e script Decimal independente; [revisão aritmética](../pesquisa-planilha/Metais%20Pesados/Revisao%20do%20cenario%20-%20issue%2030.md) |
| 5. Integração | Novo teste HTTP salva/relê documento, conclui com idempotência, consulta snapshot e prévia, confere 42 parcelas e 12 contribuições; navegador preenche/salva/retoma/conclui e confere números/fontes em 1440/768/390px |
| 6. Regressões | Preservados os 26 testes HTTP anteriores, inclusive ausências, incompatibilidade, anualidade, território, saldo negativo e independência do fósforo; percursos existentes de navegador preservados |
| 7. Registro | Pesquisa, cenário, regressões e correção da prévia publicados em `75cab3f`; #30 fechada como `completed`, 10/10 critérios; #13/#41 atualizadas e abertas; Trello conferido em Concluídos, cartão completo e checklist 10/10 |

O novo percurso revelou uma falha real: a fração de MS do insumo e sua fonte estavam congeladas em `composicaoMetais`, mas ausentes da prévia. O teste falhou ao procurar a hipótese de MS20% após concluir o Ciclo (`browser-red.log`). `ResultadosCiclo.tsx` passou a exibir valor, unidade e fonte do snapshot quando a base é mg/kg MS. O mesmo percurso passou nos três tamanhos. Não houve mudança de fórmula, default, schema ou catálogo.

Os insumos CONTASOL usam extração **pseudototal**. O IPE reporta resultados interlaboratoriais com métodos próprios; não se demonstrou equivalência de recuperação total entre matrizes. Os anexos com limites individuais CONTASOL não estavam no original disponibilizado. O cenário usa estatísticas numéricas publicadas e preserva esses qualificadores, sem inventar zeros ou afirmar ausência de censura analítica.

O [rastreio metodológico](../pesquisa-planilha/Metais%20Pesados/Metodologia%20e%20proveniencia%20-%20issue%2030.md) identificou que os teores fixos SP/MG vêm de referências normativas CETESB/COPAM. O legado perdeu `<` nos limites de Cd e utiliza pesos35/65 sem justificativa externa recuperada. A memória os mantém explicitamente como parâmetros herdados; a validação computacional não certifica sua representação de solo real. Não se altera silenciosamente o contrato SALCA/WFLDB adaptado.

### Verificação desta retomada

- `python "docs/pesquisa-planilha/Metais Pesados/scripts/rastrear_planilha.py"`: 41 registros, seis campos numéricos completos em zero registros, hash original preservado.
- `python "docs/pesquisa-planilha/Metais Pesados/scripts/conferir_cenario.py"`: PASS, seis metais, sete parcelas por metal e rendimento de MS, sem dependência da implementação.
- `mvn -f Backend/pom.xml -Dtest=Issue30ErosaoIntegrationTest test`: **27 testes, zero falhas/erros/ignorados**.
- `mvn -f Backend/pom.xml test`: **310 testes, zero falhas/erros/ignorados**; suíte completa em 4min10s.
- `npm run test -- --run`, em `Frontend`: **105 testes em 22 arquivos, todos aprovados**.
- `npm run build`, em `Frontend`: **TypeScript e Vite aprovados**.
- `npm run test:e2e -- tests/erosao-ciclo.spec.ts`: **15 percursos aprovados**, incluindo o cenário bibliográfico e as regressões em desktop1440/tablet768/celular390px. Sem erro JavaScript nem transbordamento horizontal; inspeção visual das capturas de formulário e resultados.
- `npm run test:e2e`: **114 percursos aprovados**, suíte completa nos três tamanhos em aproximadamente 5 minutos.
- HTTP e navegador usam Spring real com H2 em modo PostgreSQL. Esta retomada não certifica o MVP geral em PostgreSQL.
- Evidências locais: `.scratch/issue30-fontes/`, incluindo logs, PDFs, extrações e capturas em `navegador/`. Os PDFs de consulta não integram o catálogo nem os testes.

### Revisão Standards da retomada

Revisão independente em GPT-5.6 Luna Max, base `dea9838e5372f5185ed6dfed96119951d7ca6749`, limitada aos arquivos desta retomada: **zero violações documentadas**. Fronteiras públicas, oráculos literais e correção mínima preservados; `git diff --check` limpo. Uma heurística não bloqueante: duas decisões sobre o compartimento `AGUA` no teste HTTP poderiam usar um mapa comum. Mantidas por serem duas asserções locais simples, sem impacto no produto.

### Revisão Spec da retomada

Revisão independente em GPT-5.6 Luna Max contra os sete passos: **zero achados técnicos confirmados**. Fontes, limites, memória, reprodução pública e regressões cobertos, sem ampliação para catálogo universal ou substituição de fórmulas. No momento da revisão, a etapa administrativa de publicação/atualização remota ainda estava pendente; foi autorizada e concluída posteriormente, conforme o registro abaixo.

Resultado da revisão desta retomada: Standards — zero violações e uma heurística não bloqueante; Spec — zero achados técnicos. A publicação posterior concluiu a etapa administrativa restante.

### Publicação e encerramento conferidos

Após autorização explícita do responsável, o commit [75cab3f6a1d7ef82c0ea8784b5beb56bded649d4](https://github.com/moments342/AgriCycle-Calc/commit/75cab3f6a1d7ef82c0ea8784b5beb56bded649d4) foi publicado na `main`; HEAD, `origin/main` e a referência remota foram conferidos. O commit contém somente os 13 arquivos desta retomada, preservando o trabalho local alheio.

Em 18/09/2026, os dez critérios originais da #30 foram marcados e a issue foi fechada com estado `closed` e motivo `completed`. O [comentário de conclusão](https://github.com/moments342/AgriCycle-Calc/issues/30#issuecomment-5735064097) registra fontes, alcance e resultados. Os corpos de #13 e #41 foram atualizados; ambas permanecem abertas, com seus 11 e 8 critérios integrados, respectivamente, ainda desmarcados.

No Trello, o cartão da #30 está em **Concluídos**, marcado como completo e com **10/10 itens** no checklist original. Os cartões de #13 e #41 tiveram as referências atualizadas, mantendo **Mapa** e **Bloqueados**, respectivamente; o checklist da #41 permaneceu inalterado. Descrições, listas, conclusão e checklists foram relidos após as alterações. O aceite continua limitado ao cenário bibliográfico e à integração descritos nesta documentação.

## Fontes conferidas

- `docs/pesquisa-planilha/Fosforo/Fosforo agua.md`: `BR - Calc!D173:E186`, saída `E177` e `BR - LCI!D1147`.
- `docs/pesquisa-planilha/Metais Pesados/Metais pesados erosao agua superficial.md`: `BR - Calc!D245:D255`, `E1261:E1266` e `BR - LCI!D1148:D1153`.
- `docs/pesquisa-planilha/Metais Pesados/Metais pesados solo.md`: aplicações, retirada e balanço de `BR - Calc!D287:D308`.
- Workbook local `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, 3.860.189 bytes, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`, inspecionado somente para leitura.
- ADR 0023: resultados derivam de contribuições canônicas versionadas; saldo negativo invalida a tentativa e permanece diagnóstico bruto.

### Lacuna dos teores e divergência de bases

`Input Data!C154`, `C269`, `C406` e `C417` dizem **mg de metal/kg de produto ou corretivo**. As massas aplicadas vêm de `Input Data!I...`; `Primary Data!J9` normaliza kg/ha ou L/ha com densidade. Porém `BR - Calc!D300` rotula **mg/kg nutriente** e `Guidance!E647` descreve a lógica antiga, enquanto `Input Data!C87` registra em 2025 o uso do produto comercial. A aplicação não escolhe uma base por inferência: o laudo declara produto, matéria seca, volume, N, P₂O₅ ou K₂O.

A tabela `BR - Calc!B916:J925` não possui As para os grupos de esterco. `B928:J943` não possui As para as culturas; Hg consta como `na` em várias delas. Até o exemplo Gypsum em `B914:J914` não contém Hg. Há referências WFLDB/Agribalyse em algumas linhas minerais, sem cobertura completa por registro. Vazio e `na` não viram zero. Os teores de esterco e colheita usados pela fórmula são por kg de matéria seca (`D302`, `D308`), e a planilha não fornece uma conversão completa de MS associada a cada aplicação de esterco.

## Persistência e autorização

`erosao` tem modo `CONSOLIDADA` (um bloco `consolidada`) ou `DISTRIBUIDA` (um bloco por Talhão ocupado). As duas fontes não coexistem. Cada medida contém valor decimal, unidade e escala declarada; `origens` contém a fonte dos valores manuais. Um bloco vazio confirmado permite fallback; contexto ausente permanece pendente. Trocar a fonte na interface requer confirmação e não distribui dados anteriores.

`metais` do Ciclo guarda ano, confirmação da base anual, fonte do período e teores de colheita. Cada aplicação original recebe apenas `metais.teores` e, quando necessários, MS/densidade e respectivas fontes. Quantidade, produto, tipo, NPK e densidade já existentes são reutilizados. Copiar etapa preserva suas análises e fontes, gerando novos identificadores; o contexto do Ciclo de destino é preservado.

O JSON permanece nas tabelas existentes; não é necessária migração SQL. Documentos anteriores continuam legíveis. Autosave, cópia e conclusão usam os comandos existentes, incluindo responsável, bloqueio de leitura, versão esperada, idempotência e auditoria. A interface de leitura apresenta o resumo do documento e mantém os formulários desabilitados, seguindo o comportamento existente de consulta sem mutação.

## Resolução da erosão e fósforo

1. Medição explícita de solo erodido em kg solo/ha/ano prevalece, inclusive zero. Fatores não utilizados não exigem fontes para esse cálculo.
2. Sem medição, cada K, LS, C1, C2 e R manual prevalece sobre seu fator da Revisão congelada; a prática conservacionista P manual prevalece sobre 0,5 (`E184`). A fonte manual é obrigatória.
3. O motor existente calcula `1000 × R × K × LS × C1 × C2 × P` e aplica teor de P, enriquecimento e fração até o rio. Defaults: 0,00055 kg P/kg solo (`E174`), 1,86 (`E175`) e 0,2 (`E176`); sobrescritas exigem fonte.
4. Fontes exclusivas do fósforo não bloqueiam metais. Fatores a/erosão exclusivos dos metais não bloqueiam fósforo.
5. Recortes exigem cobertura exata dos Talhões. A taxa anual multiplica a área real; não multiplica dias do Ciclo. Sem produção territorial, não há normalização por tonelada de cada recorte; a normalização total usa a produção real total.

## Resolução dos metais

- Seis espécies obrigatórias: Cd, Cu, Pb, Cr, Hg, As. Uma referência comum de análise acompanha o vetor, com todos os valores explícitos. Zero é aceito; ausência mantém pendência.
- `mg/kg produto`: massa original de produto. `mg/kg MS`: massa original × fração MS explícita. `mg/L`: volume original em litros. Densidade é exigida apenas para converter entre massa e volume, e reutiliza a aplicação quando já existe.
- `mg/kg N`, `mg/kg P2O5` e `mg/kg K2O`: somente fertilizante mineral, com composição NPK original resolvida pelo normalizador existente e catálogo congelado, ou composição manual completa e fonte. O catálogo NPK não fornece nenhum teor de metais.
- As massas de metais são normalizadas explicitamente para mg/ha/ano nos agregados mineral/orgânico do motor, preservando quantidade/unidade original, composição, fontes, etapa, entrada e Talhão.
- Colheita: produção em massa fresca confirmada e fonte; MS manual positiva com fonte, ou perfil FCR da cultura congelado conforme a precedência ambiental existente. Teor da colheita em mg/kg MS; retirada em mg/ha/ano.
- A base anual dos metais admite ano civil (`2024`) ou ano agrícola com dois anos consecutivos (`2023/2024`). A referência deve abranger as duas datas do Ciclo, cuja duração máxima é um ano incluindo início e fim. Por exemplo, de 01/07/2023 até 30/06/2024 cabe em uma base anual. A interface sugere a referência pelas datas e pede nova confirmação ao alterá-las ou trocar a referência. A fonte do período é preservada quando informada.
- Soja de 01/10/2023 a 20/01/2024 e milho de segunda safra plantado e colhido em 2024 podem usar `2023/2024` no mesmo Talhão. Cada Ciclo mantém suas aplicações, sua colheita e a erosão correspondente. Quem confirma a base deve atribuir a cada cultura somente sua parcela de uma medição compartilhada. A estimativa regional é calculada por Ciclo. O sistema não divide uma taxa anual por dias nem deduz que valores iguais representam a mesma medição.
- Erosão distribuída exige aplicações e produção distribuídas. `Não ocorreu` é uma declaração explícita; fonte consolidada não é rateada automaticamente. Com erosão consolidada, aplicações distribuídas podem ser somadas com suas massas reais.
- Água usa os teores fixos do motor de SP 35%/MG 65% (`E1261:E1266`): Cd 0,435; Cu 44,1; Pb 18,625; Cr 62,75; Hg 0,05; As 6,425 mg/kg. Não se apresentam como regionalização pela localização da fazenda.
- Saídas separadas: erosão para água superficial, entradas mineral/orgânica, retirada na colheita e saldo técnico no solo. Retirada não é uma contribuição adicional. Qualquer espécie com saldo negativo, inclusive antes do arredondamento ou em apenas um recorte, invalida todas as contribuições dessa tentativa de metais. O snapshot preserva os resultados brutos e o erro; fósforo e outros motores independentes podem permanecer atuais.
- Tentativa válida publica doze contribuições, uma por espécie/compartimento (água superficial e solo agrícola), em kg e base `ANUAL`. Fósforo publica `P_AGUA_SUPERFICIAL`. A prévia continua identificando capacidades ainda não integradas e não representa aceite completo do MVP.

## Oráculos independentes pela API HTTP

`Backend/src/test/java/com/agricycle/p03/Issue30ErosaoIntegrationTest.java` cria a cadeia real usuário → Projeto → Fazenda → Inventário/Revisão → Ciclo; salva/relê documento, conclui, repete a chave idempotente, lê snapshots e consulta prévia.

| Cenário | Entrada literal | Resultado esperado |
| --- | --- | --- |
| Fósforo medido | 2 ha; 1.000 kg solo/ha/ano; defaults | 0,409200 kg P/ano, mesmo com Ciclo de seis meses |
| Fósforo regional | 2 ha; mesorregião Agreste Alagoano; fatores congelados | 246,886241 kg solo/ha/ano; 0,101026 kg P/ano |
| Fatores manuais | K 0,02; LS 1,5; C1 0,3; C2 0,4; R 500; P 0,5 | 900 kg solo/ha/ano; fração até o rio zero produz P zero |
| Fósforo territorial | 1 ha com Ser 1.000; 1 ha com Ser 2.000; produção total 6 t | 0,613800 kg P/ano; 0,102300 kg P/t; sem rateio da produção |
| Cd, aplicação por produto | 2 t de produto, 2 ha, teor 1 mg/kg; 6 t colhidas, MS 50%, teor 0,1 mg/kg MS | entrada 1.000 mg/ha; retirada 150 mg/ha; saldo 0,001700 kg/ano; água 0,000324 kg/ano |
| Esterco por MS | 2 t, MS 50%, 2 mg/kg MS, 2 ha | entrada orgânica 1.000 mg/ha/ano |
| Aplicação líquida | 2 m³, 2 mg/L, 2 ha | entrada 2.000 mg/ha/ano; não precisa densidade |
| Base NPK explícita | 2 t; NPK manual 10/20/30%; 2 mg/kg do nutriente escolhido; 2 ha | entradas 200/400/600 mg/ha; saldos 0,000100/0,000500/0,000900 kg/ano |
| Metais territoriais | 1/2 t aplicadas nos dois recortes de 1 ha; 2/4 t colhidas; MS 50%; Cd produto 1 e colheita 0,1 | saldo Cd 0,002700 kg/ano; água 0,000486 kg/ano |
| Recorte negativo | primeiro recorte com apenas 0,05 t aplicadas, demais dados anteriores | saldo total positivo 0,001750 kg/ano não compensa recorte negativo; nenhuma contribuição de metais |
| Balanço negativo | exemplo consolidado com teor Cd colheita 1 mg/kg MS | saldo -0,001000 kg/ano preservado; metais com erro e sem contribuições |

Os testes também verificam ausência de fonte/As/Hg, unidade que exige densidade ausente, MS inválida, confirmação/fonte anual ausentes, contexto territorial incompleto sem contribuição parcial, medição zero e independência das fontes exclusivas. Os vetores de teste são rotulados como sintéticos, sem aproveitamento como defaults de produção.

## Verificação da entrega

Verificação local em 18/09/2026:

- Backend: `mvn -f Backend/pom.xml test` — **309 testes, zero falhas/erros/ignorados**. Após a revisão de nomes e separação dos cenários de pendência, `-Dtest=Issue30ErosaoIntegrationTest` — **26 testes, zero falhas**.
- Frontend: `npm run build` — TypeScript e Vite concluídos; `npm run test -- --run` — **105 testes em 22 arquivos, zero falhas**.
- Navegador: `npm run test:e2e` — **111 percursos passaram** em Chrome desktop 1440 px, tablet 768 px e celular 390 px. Após os ajustes de apresentação e proveniência, os **12 percursos da issue** foram repetidos nos três tamanhos. Cobrem preenchimento, retomada, confirmação regional, troca territorial sem rateio, fontes visíveis, matéria seca em porcentagem escolhida antes do valor e diagnóstico negativo sem contribuição.
- As integrações HTTP e navegador usam H2 em modo PostgreSQL e a aplicação Spring real; não houve certificação adicional contra uma instância PostgreSQL neste trabalho.
- Inspeção visual das capturas de formulário, resultado territorial e metais em desktop/tablet/390 px; verificações de largura e ausência de erro JavaScript nos percursos. Corrigidos rótulos de unidade da massa aplicada e compartimento do fósforo, além da visibilidade das fontes congeladas.
- Regressão RED/GREEN adicional confirma que, quando só o contexto de fósforo foi informado, a conclusão aponta sua fonte ausente em vez de devolver pendência de Amônia; nenhuma tentativa ou contribuição é publicada nesse caso.
- Logs e capturas locais em `.scratch/issue30/`; não integram o commit. `git diff --check` limpo.

## Revisão Standards

Revisão independente em Luna, esforço máximo, contra o HEAD inicial `ce225a21e78a3b68d357cc16efa26691225e0f26` e as alterações locais da issue. O conjunto exclui arquivos, protótipos e alterações alheios.

- Resolvido: oito lacunas parametrizadas por um switch foram separadas em testes nomeados, cada um com o motivo esperado, conforme `.agents/tdd-instructions.md:28-34`.
- Resolvido: variáveis abreviadas do adaptador de metais foram renomeadas para entrada de erosão, acumulação e fração até a água.
- Heurísticas não bloqueantes: o adaptador reúne responsabilidades de normalização; cadastrar motores ainda exige pontos explícitos em serviço/projeção/interface. Mantido o padrão dos módulos vizinhos. Extrações amplas e registro dinâmico exigem escopo próprio, conforme a separação de refatoração maior em `.agents/tdd-instructions.md:24`.
- Rechecagem do revisor: **sem violações documentadas pendentes**.

## Revisão Spec

Revisão independente em Luna, esforço máximo, contra a issue e suas fontes:

- Resolvido: o detalhe da prévia agora exibe ano, fonte do período anual, laudo da colheita e referência fixa dos teores do solo, já congelados no snapshot.
- Resolvido: a interface exige MS e fonte para qualquer aplicação com teores em mg/kg MS.
- Corrigida a descrição documental da leitura: resumo e formulários desabilitados, conforme o comportamento existente.
- Oráculos independentes conferidos pelo revisor: fósforo 0,409200 kg/ano e Cd para água 0,000324 kg/ano.
- A ausência de fontes completas para As/Hg e de catálogo verificável está explicitamente registrada; não é substituída por dados inventados.
- Rechecagem do revisor: **nenhum achado confirmado restante**.

Resultado da revisão da implementação inicial: Standards — zero violações pendentes e duas heurísticas de arquitetura não bloqueantes; Spec — zero achados confirmados restantes. Naquela entrega faltavam fontes agronômicas completas. A seção de retomada acima registra a evidência bibliográfica produzida posteriormente e seu alcance.
