# Issue #50 — orientação de fósforo e metais

## Contrato entregue

O diagnóstico HTTP do Documento salvo inclui `FOSFORO_AGUA` e `METAIS_PESADOS`, com aplicabilidade, suficiência e situação do resultado separadas. Ausência de erosão ou do bloco anual de metais permanece indeterminada/pendente, nunca vira não aplicabilidade. A resposta conserva as versões do contrato comum e a proteção de autorização, leitura consistente e histórico de `RequisitosCalculoService`.

`ModuloFosforoMetaisCiclo` recebe o Documento, a Revisão congelada e o conjunto mínimo de motores a executar. O bloco anterior do Lote foi extraído conservando a ordem: preparar erosão compartilhada; tentar P; preparar/tentar metais independentemente do sucesso de P. O Lote continua responsável por permissões, transação, versões, idempotência, atualidade, snapshots e contribuições. Não houve alteração de fórmulas, versões de motor/adaptador, fatores, arredondamentos, schema ou migração.

`RequisitosFosforoMetaisCiclo` coleta as pendências determináveis por campo e por identidade de entrada/Talhão, reutiliza os resolvedores de erosão, validação decimal, fração de matéria seca e catálogo congelado dos adaptadores. Antes de declarar suficiência, executa a **preparação pura existente** de cada família, sem chamar motores. Essa preparação inclui normalização das entradas, mas não produz emissões, lote, persistência ou tentativa. As guardas numéricas e o critério de saldo negativo continuam nos executores/motores durante a conclusão. A consulta não se torna requisito agrícola para salvar ou concluir.

Destinos ambientais usam `PARAMETROS` e campos prefixados `erosao.`, `metais.` ou `contextoAmbiental.`. Aplicações usam IDs de etapa, entrada e Talhão; a edição permanece no cadastro original. A navegação reutiliza o percurso e o autosave existentes. Foram acrescentados destinos nos campos de teores, MS, densidade e respectivas fontes, incluindo a fonte comum da colheita. A seção de erosão explica os dois consumidores e a seção de metais explicita os limites das referências de solo.

## Matriz integral de dados consumidos

Todas as medidas mantêm valor, unidade e escala do Documento; a precisão aceita continua sendo a dos adaptadores existentes. `E` indica o editor compartilhado de erosão; `M`, o grupo de metais; `P`, produção/contexto; `A`, aplicação original. Os destinos por Talhão carregam seu UUID. Os testes H1–H7 abaixo identificam a cobertura nova; R indica regressões públicas da #30, executadas novamente.

| Campo(s) | Condição, unidade e base | Origem e precedência | Consumidores / destino | Verificação |
| --- | --- | --- | --- | --- |
| `area` | Área positiva, ha; integração anual uma vez | Documento | P e metais / Perfil produtivo | H1, H2, H4, R |
| `producao`, `producaoTerritorial.parcelas` | kg ou t fresca; total positivo para normalização | Total informado ou soma das parcelas; sem rateio | P e metais / Perfil produtivo | H4, H6, R territorial |
| `talhaoIds`, `areasTalhoes[].area` | Erosão distribuída: cobertura exata e área ocupada por UUID | Documento; não usa a área inteira da fazenda | P e metais / Perfil produtivo, Talhão | H6, R recorte incompleto |
| `erosao.modo`, `recortes[].talhaoId`, `consolidada`/`dados` | Consolidada ou distribuída; fontes exclusivas | Escolha explícita, sem redistribuição automática | P e metais / E | H1, H6, R |
| `soloErodidoMedidoKgHaAno` e sua fonte | kg solo/ha/ano; zero permitido; fonte obrigatória quando informado | Medição prevalece sobre todos os fatores, inclusive zero; medida vazia preservada não ativa fallback | P e metais / E, recorte | H2, R medição zero/apagada |
| `fatoresRegionaisConfirmados` | Sem medição e faltando algum dos cinco fatores manuais | Consentimento explícito; consultar referências não adota valores | P e metais / E | H5, R confirmação |
| `kErodibilidade` e fonte | t h/MJ/mm; sem medição | Manual com fonte > `erodibilityFactor` congelado e confirmado | P e metais / E | H2, H5, R manual |
| `lsDeclividade` e fonte | Fração; sem medição | Manual com fonte > `slopeFactor` congelado e confirmado | P e metais / E | H5, R manual |
| `c1FatorCultura` e fonte | Fração; sem medição | Manual com fonte > `cropFactor` congelado e confirmado | P e metais / E | H5, R manual |
| `c2FatorPreparoSolo` e fonte | Fração; sem medição | Manual com fonte > `tillageFactor` congelado e confirmado | P e metais / E | H5, R manual |
| `rErosividade` e fonte | MJ mm/ha/h/ano; sem medição | Manual com fonte > `erosivityFactor` congelado e confirmado | P e metais / E | H5, R regional |
| `fatorPraticaConservacionista` e fonte | Fração; sem medição | Manual com fonte > padrão existente 0,5 | P e metais / E | H5, R fatores manuais |
| `teorFosforoTopsoilKgPKgSolo` e fonte | kg P/kg solo, intervalo 0–1 | Manual com fonte > padrão existente 0,00055 | Somente P / E | H2, H4, R |
| `fatorEnriquecimentoFosforo` e fonte | Fração não negativa | Manual com fonte > padrão existente 1,86 | Somente P / E | H4, R |
| `fracaoSoloErodidoChegaRio` e fonte | Fração 0–1 | Manual com fonte > padrão existente 0,2; zero não vira padrão | Somente P / E | R zero/manual |
| `fatorAcumulacaoMetais` e fonte | Fração não negativa | Manual com fonte > padrão existente 1,86 | Somente metais / E | H4, R independência |
| `fatorErosaoMetais` e fonte | Fração 0–1 | Manual com fonte > padrão existente 0,2 | Somente metais / E | H4, R independência |
| `metais.anoReferencia` | Ano civil `AAAA` ou agrícola `AAAA/AAAA` com anos consecutivos que incluam as datas do Ciclo de até um ano | Sugestão pelas datas ou preenchimento manual, sem rateio por dias | Metais / M | H3, H4, R anualidade |
| `metais.baseAnualConfirmada`, `fontePeriodo` | Confirmação dos totais atribuídos ao Ciclo na base anual, com preservação da fonte quando informada | Confirmação manual explícita | Metais / M | H3, R confirmação/fonte |
| `contextoAmbiental.baseProducao`, `origens.baseProducao` | Produção confirmada como massa fresca, com fonte | Contexto original do Ciclo | Metais, carbono e lixiviação / P | H3, H4, R |
| `fracaoMateriaSecaManual`, unidade, escala e fonte | Fração >0 até1 ou >0 até100%; manual positiva | Manual positiva com fonte > perfil FCR congelado compatível. O fallback quando a fração é zero/vazia já existia; preservado, identificado e não ampliado | Metais / P | H4, R MS101%, referência |
| `culturaCodigo`, perfil FCR e versão congelada | Necessários quando não há fração manual positiva | Cultura congelada; ausência de perfil exige manual/fonte; não infere perfil por nome | Metais / P ou contexto | H4, R |
| `teoresColheita.valores.cd` | mg Cd/kg MS; anual; zero é valor explícito | Laudo/fonte comum da colheita; sem catálogo inferido | Metais / M | H1, H3, H4, R oráculo |
| `teoresColheita.valores.cu` | mg Cu/kg MS; anual | Mesma regra; ausência não é zero | Metais / M | H1, H4, R oráculo |
| `teoresColheita.valores.pb` | mg Pb/kg MS; anual | Mesma regra; ausência não é zero | Metais / M | H1, H4, R oráculo |
| `teoresColheita.valores.cr` | mg Cr/kg MS; anual | Mesma regra; ausência não é zero | Metais / M | H1, H4, R oráculo |
| `teoresColheita.valores.hg` | mg Hg/kg MS; anual | Mesma regra; `na` é inválido, não zero | Metais / M | H1, H3, R Hg ausente/oráculo |
| `teoresColheita.valores.as` | mg As/kg MS; anual | Mesma regra; vazio é pendente | Metais / M | H1, H3, R As ausente/oráculo |
| `teoresColheita.unidade`, `.fonte` | Somente mg/kg MS para colheita; fonte comum obrigatória | Manual rastreável, sem inventar equivalência analítica | Metais / M | H3, H4, R fonte |
| `etapas[].tipo`, declaração, fonte, recortes | Fertilizantes/corretivos ou declaração explícita de não ocorrência | Mesmas etapas/aplicações; distribuída exige cobertura de cada Talhão | Metais / etapa original | H6, R território |
| `entradas[].tipo`, `produto`, declaração | Mineral, orgânico ou corretivo informado | Identidade da aplicação original; nome só resolve NPK, nunca concentração de metal | Metais / A | H3, H7, R |
| `quantidade.valor`, unidade, escala | kg, t, L, m³; total ou /ha; totais anuais confirmados | Dose original; área do próprio recorte para /ha | Metais / A | H3, R bases |
| `metais.teores.valores.cd` | mg Cd por base explicitamente declarada | Análise da aplicação; zero permitido; ausência pendente | Metais / A | H3, H7, R oráculo |
| `metais.teores.valores.cu` | mg Cu por base explícita | Mesma regra, sem aproximação de outro elemento | Metais / A | H7, R oráculo |
| `metais.teores.valores.pb` | mg Pb por base explícita | Mesma regra | Metais / A | H7, R oráculo |
| `metais.teores.valores.cr` | mg Cr por base explícita | Mesma regra | Metais / A | H7, R oráculo |
| `metais.teores.valores.hg` | mg Hg por base explícita | Mesma regra; `na` não vira zero | Metais / A | H7, R Hg/oráculo |
| `metais.teores.valores.as` | mg As por base explícita | Mesma regra; vazio não vira zero | Metais / A | H7, R As/oráculo |
| `metais.teores.unidade`, `.fonte` | mg/kg produto, mg/kg MS, mg/L ou mg/kg N/P₂O₅/K₂O | Base e fonte explícitas; bases de nutriente só para mineral com composição original | Metais / A | H3, H7, R seis bases |
| `metais.fracaoMateriaSeca`, unidade, fonte | Somente mg/kg MS; >0 até1 ou100% | MS e fonte da própria aplicação; sem inferir do tipo de esterco | Metais / A | H3, R MS/esterco |
| `mineral.densidadeKgM3`, `esterco.densidadeKgM3` | kg/m³ positivo; conversão massa↔volume | Densidade original tem prioridade; duplicação da análise rejeitada | Metais / A | H3, R volume |
| `metais.densidadeKgM3`, unidade, escala, fonte | kg/m³ positivo quando conversão necessária e densidade original ausente | Manual com fonte. mg/L + volume não exige densidade | Metais / A | H3, R volume/densidade |
| `mineral.composicaoManual.percentualN`, `.percentualP2o5`, `.percentualK2o`, `.fonte` | Somente base por nutriente; composição completa e fonte | Catálogo congelado reconhecido > manual. NPK não fornece teores de metais | Metais / A | H7, R N/P₂O₅/K₂O |
| Teores fixos do solo Cd/Cu/Pb/Cr/Hg/As | mg/kg solo; parâmetros anuais herdados | Referência fixa SP35%/MG65%; não é amostra local nem regionalização | Metais / explicação M, sem novo campo editável | H4, R cenário bibliográfico |

## Fontes e limites preservados

As fontes, bases e memória independente permanecem em [issue-30.md](issue-30.md) e no [cenário bibliográfico](../pesquisa-planilha/Metais%20Pesados/Cenario%20de%20referencia%20-%20issue%2030.md). CONTASOL fornece extração pseudototal dos insumos; IPE556 fornece o material de trigo com métodos interlaboratoriais próprios. Não foi demonstrada equivalência analítica total entre matrizes. O cenário não cobre todo o catálogo nem constitui medição de campo.

Os parâmetros fixos de solo mantêm as limitações históricas, inclusive a perda de qualificadores e os pesos SP/MG sem justificativa externa recuperada. Nenhuma concentração foi aproximada, completada com zero ou ampliada territorialmente nesta entrega. Saldo negativo continua sendo diagnóstico bruto de tentativa inválida, sem contribuição parcial; suficiência de entradas não promete saldo válido.

## Evidência local

Seams acordadas na especificação: HTTP público real e navegador real. Base preservada: `62ba6302b12e7a885ccb40603241730c565cbf9e`, incluindo o consentimento explícito de erosão e os editores de parâmetros existentes.

- Caracterização anterior: `Issue30ErosaoIntegrationTest`, **32 testes, zero falhas/erros/ignorados**. Inclui cenário bibliográfico de seis metais/sete parcelas, 12 contribuições, oráculos anuais, ausência/fonte, bases, território, saldo negativo, independência e idempotência.
- TDD novo: primeiro RED por cobertura `NAO_DISPONIVEL`; GREEN com orientação de ausências. Segundo RED por ausência dos dados/precedência de medição; GREEN com medição zero e referências. Terceiro RED por não coletar condições anuais e bases da aplicação; GREEN com todas as pendências determináveis.
- `RequisitosFosforoMetaisIntegrationTest`, **8 testes, zero falhas/erros/ignorados**, repetidos após integração de carbono/queima: H1 ausência e leitura sem efeitos; H2 medição zero e fatores não usados; H3 pendências simultâneas, `na`, ausência e zero; H4 independência P/metais, Cd solo `0.001700`/água `0.000324` e histórico preservado; H5 fatores confirmados e precedência manual; H6 recorte ausente e não rateio; H7 catálogo NPK sem inferência de metais; H8 rascunho distribuído com `areasTalhoes` ausente e IDs únicos de requisitos.
- Regressão conjunta anterior ao H8: **39 testes HTTP, zero falhas/erros/ignorados**. H8 confirmou RED HTTP 500; a coleta agora trata a lista ausente como pendências por UUID, e a suíte de oito passou. Todos usam Spring real com **H2**, não PostgreSQL nativo.
- `ErosaoCiclo.test.ts` e `OrientacaoMetais.test.ts`: **12 testes aprovados**. Build TypeScript/Vite aprovado.
- Navegador na integração: **24/24 jornadas aprovadas**, com os nove percursos de `requisitos-fosforo-metais.spec.ts` e quinze regressões de `erosao-ciclo.spec.ts`. Abrange sem Talhões, com Talhões consolidado e distribuído em 1440×1000, 768×1024 e 390×844. Corrige fonte de erosão, As da colheita e fontes das aplicações; verifica foco, teclado, autosave, retomada, conclusão e resultado anual. Preserva o cenário bibliográfico dos seis metais, saldos positivos e negativos e confirmação regional.

Logs e capturas do navegador foram preservados em `.scratch/implement-48-52/evidence/e2e-fosforo-metais` na integração. Logs HTTP locais `.issue50-*.log` não integram o Git. Os testes compartilhados e a revisão Standards/Spec são registrados pela entrega conjunta #48–#52. Esta nota não certifica PostgreSQL nativo, o MVP, publicação, encerramento de issue ou sincronização de Trello.
