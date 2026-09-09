# Contexto ambiental pertence ao inventario

Clima, precipitacao, erodibilidade e demais fatores regionais derivados da localizacao sao apresentados uma vez como Contexto ambiental do Inventario. Eles nao formam uma etapa obrigatoria dentro de cada Ciclo produtivo.

O fluxo utiliza os valores territoriais como referencia e oferece uma acao opcional para ajusta-los quando o usuario possuir informacao mais especifica e o dado aceitar substituicao manual. Irrigacao, umidade do grao e outros dados proprios da producao ou do manejo permanecem no Ciclo produtivo.

No modo com talhoes, pH, argila, carbono organico, erodibilidade e outros dados de solo podem ser substituidos opcionalmente para um Talhao. Os dados de Ciclo distribuidos nesse recorte reutilizam seu contexto de solo, enquanto clima e precipitacao continuam definidos na Revisao do Inventario. No modo sem talhoes, os ajustes de solo sao feitos uma unica vez na propria Revisao.

Para cada campo ambiental que aceite substituicao, a precedencia e: entrada explicita no bloco de dados, ajuste do Talhao quando o bloco estiver distribuido, ajuste geral da Revisao e valor do catalogo regional. Um bloco consolidado nao consome ajustes de Talhao, pois nao existe base territorial para escolher ou ponderar esses valores. Todo Snapshot registra tanto o valor resolvido quanto a origem que venceu essa precedencia.
