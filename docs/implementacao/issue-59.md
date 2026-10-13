# Issue #59 — análises de metais sem citações

Implementação local de 13/10/2026 da [issue #59](https://github.com/moments342/AgriCycle-Calc/issues/59), sobre a integração `9134a8d` com #54, #56 e #58. A [spec aprovada](../specs/simplificacao-preenchimento-fatores-personalizados.md) e a [matriz comum](matriz-fatores-personalizados.md) definem o recorte.

## Contrato entregue

Os teores dos seis metais nas aplicações e na colheita, a matéria seca analítica, a densidade e o período anual são aceitos sem citação. Os inputs de fonte e as pendências exclusivamente textuais foram retirados. Fontes históricas continuam no Documento e nos Snapshots; a interface as apresenta somente em consulta secundária, sem pedir bibliografia nova ou ocultar números pela sua ausência.

Não há catálogo universal de Cd, Cu, Pb, Cr, Hg e As. Os seis valores e a base do laudo continuam sendo entradas necessárias explícitas. Vazio, `na`, zero, valor inválido e declaração de não ocorrência mantêm significados diferentes. Ano e confirmação de totais anuais continuam necessários; não existe extrapolação por dias. Bases `mg/kg produto`, `mg/kg MS`, `mg/L`, `mg/kg N`, `mg/kg P2O5` e `mg/kg K2O` foram preservadas.

A matéria seca da **colheita** vem de `FatoresProducao` (#56). A matéria seca e a densidade do **produto aplicado** são medidas analíticas distintas: MS é consumida apenas na base seca, e densidade somente quando é necessário converter massa/volume. A densidade original da aplicação é reutilizada; uma análise duplicada preenchida continua inválida quando essa conversão a consome. A interface oferece a retirada explícita dessa duplicação e conserva a densidade original. Medidas fora da base escolhida ficam guardadas, sem pendência de uso ou efeito na assinatura.

Não foi criado controle para desligar uma análise obrigatória sem referência. Os controles e parâmetros substituíveis de erosão/metais são os de #58, e produção usa o bloco próprio de #56. Erosão permanece independente do motor de Fósforo; parâmetros exclusivos inválidos de Fósforo não bloqueiam Metais.

`ciclo-metais-v3` mantém fórmulas, fatores e arredondamentos. Requisitos, preparação, resumos e assinatura consideram as mesmas bases e medidas condicionais. A assinatura exclui citações, medidas fora da base, entradas explicitamente sem ocorrência e composição NPK manual ignorada pelo catálogo congelado. Alterar um teor ativo invalida somente Metais; fontes históricas e backups sem efeito conservam os resultados atuais. Consulta/ajuda/autosave continuam sem execução.

Hunk compartilhado com #57: o consumidor de metais aceita composição NPK numericamente válida sem fonte textual na conversão por nutriente. O catálogo congelado continua prevalecendo e percentuais ausentes continuam pendentes. Composição/UI das aplicações permanece no ticket #57; nenhum default ou override adicional foi criado aqui.

## Compatibilidade e interface

Documento 11/contexto 2 permanecem vigentes. Esta família remove uma exigência textual de dados existentes e não cria um estado novo de personalização. A migração explícita reaproveita #56/#58, é idempotente, preserva teores incompletos/fontes antigas e não cria execução nem altera o histórico anterior. A cópia corretiva preserva análises, medidas guardadas e modos, mantém a cópia em rascunho e sem resultados. A adoção explícita de contexto preserva o Documento copiado; resultados oficiais continuam idênticos. Os controles versionados anteriores conservam a proteção contra cliente que os omita no schema 11.

A ajuda das análises usa `AjudaContextual`: clique, toque, Enter, Escape e retorno de foco. Os nomes acessíveis identificam substância, produto, entrada, etapa e Talhão/consolidado. Unidades, obrigatoriedade e erros continuam visíveis; navegar de uma pendência abre a aplicação/recorte e foca o teor correto. Selecionar o parâmetro em edição e consultar ajuda permanecem apresentação, sem alterar o Documento.

## Evidências dos critérios da issue

| Critério | Evidência pública |
| --- | --- |
| 1 — remover citações sem perder bases/ano | `Issue59MetaisIntegrationTest.seisMetaisSemCitacao...`, regressões de #30, browser `metais-simplificados`/`erosao-ciclo`; nenhum input de fonte nas análises |
| 2 — reutilizar MS e erosão sem dependência artificial | `Issue56ProducaoIntegrationTest`, `Issue58ErosaoIntegrationTest`, `RequisitosFosforoMetaisIntegrationTest`; mesma matéria seca efetiva e parâmetros exclusivos de Fósforo independentes |
| 3 — falta de análise distinta de zero, sem default | Ausência de As/Hg e valores inválidos em #30/requisitos; zero explícito nos requisitos; browser corrige Hg/As necessários, sem catálogo inferido |
| 4 — personalização só onde já admitida | Controles de #56/#58 preservados; análises sem default visíveis independentemente desses controles; medidas de produto condicionais à base |
| 5 — requisitos/normalização/cálculo/assinatura | Assinaturas de fontes, backup MS/densidade, NPK catalogado e entrada sem ocorrência; alteração de teor invalida somente Metais; quatro conversões analíticas sem fonte |
| 6 — alternância, migração, cópia e histórico | Suítes #56/#58 mais migração/cópia corretiva/adoção explícita de contexto próprios de #59; oficial e histórico preservados, cópia sem resultados |
| 7 — ajuda contextual e pendências acessíveis | Browser em desktop/tablet/celular: Enter/toque/Escape/foco, navegação a substância/aplicação/Talhão correto, sem mutação por ajuda |
| 8 — bases e seis resultados por HTTP/browser | Ficha CONTASOL/IPE556: 42 comparações literais HTTP e 30 no percurso novo de navegador; base fresca/seca, volume/densidade, período, referências e recarga |
| 9 — recorte inválido sem subtotal e independentes/oficiais | #30 e #58: recorte incompleto, saldo negativo sem compensação territorial e Fósforo independente; teste próprio de finalização/cópia conserva o oficial |

Os critérios da spec exercitados são AC01–09, AC11–18, AC20–22 e AC24, no alcance desta família. AC10 e os demais escopos/superfícies são conferidos na integração #66; não se declara aceite global do MVP.

## Validação executada e limites

As contagens por rodada, comandos, correções de fixtures e caminhos das capturas estão em `.scratch/simplificacao-execucao/59/README.md` no checkout principal. Os oráculos são os literais da ficha bibliográfica já rastreada, não expectativas geradas pelos resolvedores. Esse cenário não é uma observação de campo nem uma referência universal de teores.

Foram verificados **80 casos distintos de backend**, **141 testes frontend em 28 arquivos** e **30 jornadas distintas de navegador**. A rodada backend de 79 teve 78 verdes e uma asserção textual legada de densidade; a repetição focal confirmou sua correção. O décimo caso próprio de #59 foi acrescentado depois e passou separadamente. A adoção explícita de clima na cópia passou no focal; a comparação sem diferença havia corretamente recebido conflito. As primeiras fixtures de Não ocorreu tinham quantidades incompatíveis e foram corrigidas para respeitar o contrato agrícola existente, sem modificar a regra do produto.

No navegador, a primeira rodada foi interrompida após seis verdes de desktop e quatro falhas de teste: seletor exato de label em select e fixtures sem marcador de produção #56. Foram preservados logs/traces e executados somente os 24 falhos/não executados, todos verdes. Não foram somadas repetições como casos novos. Capturas e inspeção visual em 1440×1000, 768×1024 e 390×844, teclado/toque/Escape/foco e ausência de rolagem horizontal foram conferidos. O build frontend e `mvn -DskipTests package` passaram; o package não é apresentado como nova rodada de testes.

Integrações mutáveis usam H2 descartável. A evidência não certifica PostgreSQL nativo. O build mantém o aviso existente de chunk acima de 500 kB. O detector de interface retornou `[]`; foram preservados identidade visual e componentes existentes. A dependência frontend do worktree é uma junction para `Frontend/node_modules` do checkout principal; remover somente o vínculo na limpeza.

Não houve publicação, push, PR, fechamento de issue, Trello ou deploy. Testes globais da integração pertencem a #66.
