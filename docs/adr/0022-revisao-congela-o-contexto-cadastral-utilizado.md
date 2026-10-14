# Revisao congela o contexto cadastral utilizado

## Contextualização em 13/10/2026

O congelamento abaixo permanece na [spec de simplificação](../specs/simplificacao-preenchimento-fatores-personalizados.md). Modo, seleção, medidas guardadas e fontes antigas fazem parte do contexto preservado, sem confundir armazenamento com uso efetivo. Cópia/correção conserva o retrato e catálogos originais; abrir, desligar/reativar ajustes ou consultar ajuda não adota cadastro atual. A atualização explícita conserva estados ativos/inativos e invalida apenas o que o novo contexto efetivamente afeta, sem reescrever oficial ou histórico; detalhes por família na [matriz corrente](../implementacao/matriz-fatores-personalizados.md).

Cada Revisao persiste um retrato dos dados cadastrais usados no trabalho: nome da Fazenda, produtor, areas total e produtiva, Regiao fatorial e, para cada Talhao selecionado, UUID, nome, area e contexto de solo. Os UUIDs mantem a ligacao com os cadastros principais, mas leituras historicas, calculos, resultados e exportacoes usam o retrato congelado, nunca os valores correntes desses cadastros.

Alteracoes posteriores na Fazenda ou nos Talhoes nao reescrevem nenhuma Revisao. Uma Revisao rascunho pode comparar e adotar explicitamente as mudancas, aplicando invalidacoes e reaberturas necessarias; Revisoes finalizadas permanecem imutaveis e reproduziveis com os dados efetivamente utilizados.
