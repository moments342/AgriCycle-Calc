# Ciclo produtivo possui intervalo obrigatorio

Todo Ciclo produtivo concluido possui data inicial e data final obrigatorias, representadas como datas civis sem horario ou fuso e com ambos os extremos inclusivos. A data inicial nao pode ser posterior a final. Um rascunho pode existir antes dessas informacoes; depois de preenchido, o intervalo temporal permite ordenar e distinguir cultivos sucessivos, simultaneos ou repetidos dentro da mesma Revisao do Inventario. Dois intervalos se sobrepoem quando compartilham pelo menos um dia.

Cultura, epoca e area cultivada continuam no cadastro inicial, mas nenhuma delas substitui as datas. O fluxo nao cria um ciclo incompleto sem seu intervalo temporal definido.

Intervalos sobrepostos sao validos, inclusive quando as distribuicoes territoriais dos Ciclos alcancam um mesmo Talhao, porque podem representar culturas simultaneas. Ciclos nao sobrepostos podem reutilizar a mesma area. Para intervalos simultaneos, o usuario classifica a ocupacao como mesma area, para cultivo consorciado, ou areas separadas: no consorcio, os mesmos hectares podem ser compartilhados; em areas separadas, a soma simultanea nao pode superar a capacidade disponivel. Essa classificacao ocorre por Talhao compartilhado no modo com Talhoes e no nivel da area produtiva da Fazenda no modo sem Talhoes.

As datas inicial e final de cada Ciclo produtivo devem ficar completamente dentro do intervalo do Inventario. Quando nao ficarem, o fluxo orienta o usuario a ajustar as datas do ciclo ou ampliar o periodo do inventario; nao existe corte temporal ou alocacao parcial implicita.

Eventos tecnicos e de auditoria nao usam essas datas agricolas: autosaves, comandos, tentativas de calculo e mudancas de estado registram instantes em UTC, apresentados ao usuario em seu fuso.
