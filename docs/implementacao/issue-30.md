# Issue #30 — fósforo e metais no Ciclo real

## Entrega e limite de aceite

Implementação na aplicação real: Documento agrícola schema 7, formulário, autosave, conclusão, snapshots, contribuições canônicas e prévia. O contexto de erosão é único e reutilizado pelos dois motores existentes, cujas fórmulas não foram alteradas. Código e verificação foram registrados no commit `3147175753bd4a3fc1662ba662da53e82788c76d`.

Há uma lacuna documental para um catálogo completo e verificável de teores das seis espécies. O caminho implementado exige análise manual com unidade e fonte explícitas; os números sintéticos dos testes não constituem um catálogo agronômico. O aceite que depende de uma fonte real completa continua pendente, conforme o último critério do ticket.

### Publicação e encerramento solicitados

Em 18/09/2026, após a comunicação dessa lacuna, o responsável solicitou explicitamente commit, push, fechamento da issue e atualização do Trello com a documentação. Essa autorização amplia o limite anterior de entrega exclusivamente local. A publicação usa a branch atual `main`, preservando as alterações e os protótipos alheios; não envolve PR, merge ou implantação.

O encerramento solicitado é administrativo e não certifica o aceite integral: o GitHub usa o motivo `not_planned`, mantendo o último critério desmarcado. O cartão do Trello permanece com aceite bloqueado pela fonte externa, nove critérios concluídos e o último pendente. Fechar a issue não transforma a ausência de fonte em zero nem habilita contribuições sem teores válidos.

- Issue: https://github.com/moments342/AgriCycle-Calc/issues/30
- Cartão: https://trello.com/c/UEtcsTbl
- Mapa do MVP, cujo aceite não é encerrado por esta entrega: https://github.com/moments342/AgriCycle-Calc/issues/13
- Dependência #25 já concluída; a pendência restante é documental/agronômica, descrita abaixo.

Para completar o aceite afetado, é necessária uma fonte verificável para Cd, Cu, Pb, Cr, Hg e As nas aplicações e na colheita, declarando base de concentração e matéria seca/densidade quando aplicáveis. A fonte deve permitir repetir um cenário real pela API e pela prévia. Os testes sintéticos publicados demonstram o comportamento e as conversões, mas não substituem essa evidência.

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
- A base anual exige confirmação de que aplicações e colheita representam os totais do ano declarado, fonte do período e datas do Ciclo nesse ano. Não há extrapolação proporcional pelos dias nem suporte implícito a balanço que atravesse anos.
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

Resultado da revisão: Standards — zero violações pendentes e duas heurísticas de arquitetura não bloqueantes; Spec — zero achados confirmados restantes. O limite de aceite por falta de fonte agronômica completa continua indicado no início deste documento.
