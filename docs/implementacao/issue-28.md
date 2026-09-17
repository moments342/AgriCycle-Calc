# Issue #28: carbono da produção, insumos e uso da terra

Registro de implementação e verificação local da [issue #28](https://github.com/moments342/AgriCycle-Calc/issues/28). A entrega integra três fluxos independentes ao percurso de Ciclos. Não define um saldo de carbono nem um total de CO₂e.

## Fontes e oráculos

As fórmulas são as dos motores existentes. O Documento agrícola e o contexto congelado da Revisão fornecem entradas, áreas, produção e catálogos; a adaptação não consulta a produtividade corrente da Fazenda.

| Fluxo | Fonte rastreada | Caso de regressão | Resultado esperado |
| --- | --- | --- | --- |
| Remoção pela produção | [Carbon Uptake](../pesquisa-planilha/Carbon%20Uptake/Carbon%20uptake.md), `BR - Calc!E127:E129`, `E221:E222` e `BR - LCI!D30` | Milho, 6 t frescas em 2 ha, matéria seca FCR 0,87, carbono 0,475 | 9.091,500000 kg CO₂ removidos; 4.545,750000 kg CO₂/ha |
| Remoção com matéria seca manual | Mesmas células, precedência `D128` | 6 t frescas em 2 ha, matéria seca manual 0,5, carbono 0,475 | 5.225,000000 kg CO₂ removidos |
| Calcário não dolomítico | [CO₂ fóssil](../pesquisa-planilha/CO2/CO2%20calcario%20e%20ureia.md), `E191`, `E196`, `E201` | 100 kg do produto no escopo | 44,000000 kg CO₂ |
| Calcário dolomítico | Mesma fonte, `E192`, `E197`, `E201` | 100 kg do produto no escopo | 47,666667 kg CO₂ |
| Ureia | Mesma fonte, `E193`, `E198`, `E201` | 100 kg/ha em 2 ha, uma única aplicação | 146,666667 kg CO₂ |
| UAN | Mesma fonte, `E194`, `E199`, `E201` | 100 kg do produto no escopo | 31,865585 kg CO₂ |
| UAS | Mesma fonte, `E195`, `E200`, `E201` | 100 kg do produto no escopo | 22,892820 kg CO₂ |
| Cinco origens fósseis juntas | Mesmas fontes, total `E201` | 100 kg de cada calcário, UAN e UAS; 200 kg de ureia; 2 ha e 6 t produzidas | 293,091738 kg CO₂; 146,545869 kg CO₂/ha; 48,848623 kg CO₂/t |
| Mudança de uso da terra | [LUC BRLUC](../pesquisa-planilha/LUC%20BRLUC/LUC%20BRLUC.md), `BR - Calc!D227`, `BR - LCI!D801:E801` | Taxa de teste 1,25 t CO₂/ha/ano, 2 ha, 6 t produzidas, Ciclo de seis meses | 2.500,000000 kg CO₂/ano; 416,666667 kg CO₂/t/ano, sem reduzir pela duração do Ciclo |

Os valores acima são oráculos sintéticos de regressão, calculados a partir das relações documentadas antes da verificação. A taxa 1,25 é uma entrada de teste, não uma taxa BRLUC validada para uma Fazenda real. O sistema registra a taxa externa e os metadados declarados; não calcula BRLUC a partir de um histórico de uso do solo.

O total das cinco origens é calculado antes do arredondamento final. Somar os componentes já apresentados com seis casas daria uma diferença de 0,000001 kg e não constitui o oráculo do total.

## Matriz de aceite

| Critério da issue | Comportamento | Evidência |
| --- | --- | --- |
| 1.1 | Produção fresca, matéria seca FCR e precedência manual | HTTP `Issue28CarbonoIntegrationTest`: FCR, manual, zero como fallback e base/origem ausentes |
| 1.2 | Área e produção do Ciclo, com ou sem Talhão cadastral | HTTP com 2 ha/6 t sem Talhão e recortes de 3 ha/4 t + 5 ha/2 t; área cadastral não substitui ocupação |
| 1.3 | Remoção positiva com direção própria | Contribuição `CO2_REMOCAO_AR`, tipo `REMOCAO`, direção `REMOCAO_DO_AR`; quantidade 9.091,5 |
| 1.4 | Snapshot, contribuição, conclusão e prévia | HTTP e percurso `carbono-ciclo.spec.ts`; contribuição vinculada ao snapshot atual |
| 1.5 | Perfil FCR, manual e cultura sem perfil documentado | Cana com MS 0,3/C 0,4: 2.640 kg; sem MS e sem FCR fica pendente sem snapshot |
| 2.1 | Cinco origens fósseis existentes | HTTP `Issue28Co2FossilIntegrationTest`: parcelas e total independente de 293,091738 kg |
| 2.2 | Normalização compartilhada, composição e ausência de duplicação | `NormalizadorNutrientesFertilizante` recebe a quantidade da mesma entrada; uma origem por aplicação; fonte manual de classificação preservada separadamente da fonte da composição |
| 2.3 | Contexto congelado, unidades e recortes | HTTP densidade L/ha, catálogo do snapshot e área de cada recorte; produção consolidada e recorte sem colheita não são rateados |
| 2.4 | Resultado atual e detalhes após conclusão | HTTP e navegador: valor canônico, parcelas diagnósticas, quantidade original, massa normalizada e fontes |
| 2.5 | Operações independentes e regressão por origem | Operação excluída; corretivo sem classificação, mineral desconhecido sem mapeamento, conflito com catálogo ou recorte sem fonte bloqueiam todo o fluxo afetado; ausência conhecida não oculta lacuna em outro insumo |
| 3.1 | Taxa BRLUC e fonte, período, produto, geografia | HTTP `Issue28LucBrlucIntegrationTest` e formulário/retomada no navegador |
| 3.2 | Adaptação da taxa externa | Snapshot mantém taxa original e metadados; adaptador não contém estimativa por histórico de uso do solo |
| 3.3 | Unidade, zero, metadados positivos e proveniência | HTTP: duas unidades incompatíveis rejeitadas; zero explícito válido; ausência, negativo, precisão inválida e cada metadado positivo ausente não viram zero |
| 3.4 | Base anual sem rateio pela duração do Ciclo | Ciclo de seis meses mantém 2.500 kg/ano e 416,666667 kg/t/ano; contribuição `ANUAL` |
| 3.5 | Entrada, retomada, conclusão e prévia | Navegador preenche, salva, recarrega, retoma e conclui; HTTP confirma idempotência e um único lote |

## Contratos preservados

O Documento usa schema 5, com `contextoCarbono` opcional e classificação `co2Fossil` na própria entrada agrícola. Quantidade, unidade e composição continuam únicas. O schema permanece no armazenamento JSON versionado existente; não há migração SQL nova. Os comandos já autorizados de edição, cópia e conclusão mantêm responsabilidade, somente leitura, versão, idempotência e auditoria.

Os três adaptadores são independentes no grafo `mvp-carbono-v1`. Falhas anteriores à chamada do motor geram avaliação pendente sem snapshot de execução fictícia. A ausência de taxa LUC não equivale a zero. Um corretivo informado sem classificação ou mineral desconhecido sem mapeamento impede subtotal fóssil; classificação manual conflitante com o catálogo congelado exige correção. Classificação manual compatível preserva sua fonte, enquanto a composição mantém a origem congelada. Declarar uma aplicação conhecida como não ocorrida não encobre outra aplicação sem mapeamento.

CO₂ fóssil agrega as massas normalizadas dos recortes e invoca o motor no Ciclo; cada recorte mantém sua origem e área, sem resultado local inventado. Carbon Uptake usa a produção real declarada; um recorte com produção `NAO_OCORREU` preserva produção nula e não invoca o motor local, enquanto o Ciclo usa o total válido colhido e toda sua área de atividade.

Os indicadores por tonelada dividem a massa canônica pela produção real do Ciclo. O teste de 3 ha e 0,000001 t demonstrou RED de 3.750.003.750,003750 kg/t/ano em LUC quando a produtividade intermediária era arredondada; GREEN preserva 3.750.000.000,000000. A mesma produção com 300 kg de ureia resulta em 220 kg de CO₂ e 220.000.000 kg/t. As fórmulas em `emissoes/carbonouptake`, `emissoes/co2fossil` e `emissoes/lucbrluc` não foram alteradas.

## Estado da verificação

O teste inicial de navegador chegou à prévia do Ciclo e falhou pela ausência da remoção de carbono, conforme esperado antes da integração (`.scratch/issue28-browser-red.log`). Os focos HTTP passaram após os ciclos RED/GREEN, incluindo 34 testes de carbono e regressão territorial em `issue28-limites-green.log`.

A revisão final reproduziu quatro falhas pela fronteira HTTP (`issue28-review-final-red.log`): escala declarada de LUC menor que as casas informadas, ausência conhecida mascarando mineral sem mapeamento em dois modos territoriais e substituição da fonte manual de classificação pela fonte da composição. As correções passaram nos 36 testes HTTP da issue em PostgreSQL 18.4 (`issue28-postgres-tests.log`). Valores negativos e acima de seis casas já eram recusados pelo decimal comum, antes do motor.

O PostgreSQL usa banco local isolado `issue28_test`, porta 15428. O Flyway emite aviso de que sua versão ainda não certifica PostgreSQL 18; a inicialização, validação do schema e os testes passaram com PostgreSQL 18.4. Não há migração nova nesta entrega.

| Verificação final | Resultado | Log local em `.scratch/` |
| --- | --- | --- |
| Backend, Maven `test` | 254 testes aprovados, sem falhas, erros ou ignorados | `issue28-backend-final-review.log` |
| Frontend, `npm run test -- --run` | 92 testes, 21 arquivos, todos aprovados | `issue28-frontend-tests-final.log` |
| TypeScript e produção, `npm run build` | Aprovado | `issue28-frontend-build.log` |
| Chrome, `npm run test:e2e` | 81 percursos aprovados, incluindo 9 novos de carbono nos três tamanhos | `issue28-browser-final.log` |
| HTTP da issue em PostgreSQL 18.4 | 36 testes aprovados: 10 remoção, 12 fóssil e 14 LUC | `issue28-postgres-tests.log` |

O foco PostgreSQL executou `Issue28CarbonoIntegrationTest,Issue28Co2FossilIntegrationTest,Issue28LucBrlucIntegrationTest` via Maven, com `spring.datasource.url=jdbc:postgresql://127.0.0.1:15428/issue28_test` e usuário local `postgres`. A instância temporária foi encerrada após a verificação. Logs, banco e capturas são evidência local; não integram o commit.

As capturas dos novos percursos foram conferidas em desktop (1440 px), tablet (768 px) e celular (390 px). Formulário de carbono, corretivos, remoção, CO₂ fóssil e LUC mantêm campos e fontes legíveis; a unidade anual aparece por extenso e os percursos verificam ausência de rolagem horizontal. As imagens estão nos artefatos locais de `Frontend/test-results/`.

## Revisão Standards

A revisão independente não encontrou violações documentadas remanescentes. Foram removidos classificação duplicada, conversão de toneladas repetida e parâmetro/helper sem uso. O único julgamento leve remanescente é o dispatch por motor repetido em `ResultadosCiclo.tsx` (*possible Repeated Switches*), seguindo a estrutura existente; uma remodelagem geral da tela foi deixada fora desta entrega. A rechecagem do último delta não encontrou novo smell relevante. A revisão estática não substitui as execuções registradas acima.

## Revisão Spec

A rechecagem independente terminou sem achados remanescentes nos deltas corrigidos. Confirmou o bloqueio do conflito manual/catálogo, a preservação das fontes de classificação e composição, a pendência de mineral sem mapeamento inclusive em recortes, a escala declarada da taxa LUC e a ausência de execução local de Carbon Uptake em recorte `NAO_OCORREU`. O apontamento inicial sobre negativos e mais de seis casas foi retirado após conferir a validação compartilhada já existente. Os testes RED e GREEN foram executados pela implementação; o parecer independente é estático.

Resultado por eixo: Standards com zero violações documentadas e um julgamento leve; Spec sem achados remanescentes. Os subagentes usaram GPT-5.6 Luna com esforço máximo, conforme solicitado.

Base da revisão de código: `3a6cf294b2ae391a1600c38029d02bd0c1aa5db7`. Mudanças locais anteriores de `.gitignore`, documentos e protótipos não pertencem a esta entrega.

## Entrega local e publicação

A etapa inicial concluiu implementação, testes e commit local na `main`, conforme o escopo original da issue, sem publicação ou alteração de trackers. O commit de implementação é [`8177787ee239de2974cef10084a1ab7cab5cf976`](https://github.com/moments342/AgriCycle-Calc/commit/8177787ee239de2974cef10084a1ab7cab5cf976).

Em 17/09/2026, o usuário autorizou em seguida o push e a atualização da issue e de seu cartão no Trello. O registro dessa publicação e do aceite está na [issue #28](https://github.com/moments342/AgriCycle-Calc/issues/28) e no [cartão correspondente](https://trello.com/c/oOF7Lx63). A publicação preserva o código testado; esta atualização é documental. A entrega não inclui implantação nem conclui os demais critérios do MVP #13.
