# Revisao congela o contexto cadastral utilizado

Cada Revisao persiste um retrato dos dados cadastrais usados no trabalho: nome da Fazenda, produtor, areas total e produtiva, Regiao fatorial e, para cada Talhao selecionado, UUID, nome, area e contexto de solo. Os UUIDs mantem a ligacao com os cadastros principais, mas leituras historicas, calculos, resultados e exportacoes usam o retrato congelado, nunca os valores correntes desses cadastros.

Alteracoes posteriores na Fazenda ou nos Talhoes nao reescrevem nenhuma Revisao. Uma Revisao rascunho pode comparar e adotar explicitamente as mudancas, aplicando invalidacoes e reaberturas necessarias; Revisoes finalizadas permanecem imutaveis e reproduziveis com os dados efetivamente utilizados.
