# Talhoes pertencem a fazenda

Talhoes sao recortes territoriais persistentes cadastrados na Fazenda e reutilizaveis em varias Revisoes. Possuem nome unico na Fazenda, area positiva e contexto de solo opcional, sem geometria, cultura, producao ou estado de arquivamento; a soma das areas dos Talhoes nao pode superar a area produtiva da Fazenda. Um Talhao pode ser excluido fisicamente somente se nunca tiver sido selecionado ou referenciado por nenhuma Revisao; depois da primeira referencia, deve permanecer no historico e nao pode ser excluido nem arquivado. No modo com Talhoes, a Revisao seleciona os recortes disponiveis e um mesmo Ciclo pode distribuir dados entre varios deles, sem pertencer a um Talhao especifico.

Quando o talhao necessario ainda nao existir, o fluxo do Inventario deve permitir cadastra-lo sem abandonar a tarefa e entao inclui-lo na selecao. O Inventario referencia o escopo escolhido, enquanto o cadastro territorial continua pertencendo a Fazenda.

Uma Revisao em rascunho pode incluir novos Talhoes a qualquer momento. A retirada de um Talhao selecionado e permitida diretamente apenas quando nenhum Ciclo, bloco ou resultado atual o referencia; caso contrario, os Ciclos afetados devem ser reabertos, seus dados removidos ou redistribuidos e seus resultados invalidados antes da retirada. Revisoes finalizadas nunca alteram a selecao territorial congelada.

Ao selecionar um Talhao, a Revisao congela seu UUID, nome, area e contexto de solo. Alteracoes futuras no cadastro principal nao reescrevem Revisoes existentes; um rascunho pode comparar e adotar explicitamente a mudanca, mas uma Revisao finalizada preserva para sempre o retrato utilizado.
