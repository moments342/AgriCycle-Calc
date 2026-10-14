# Contexto ambiental pertence ao inventario

## Contextualização em 13/10/2026

A [spec de simplificação](../specs/simplificacao-preenchimento-fatores-personalizados.md) e a [matriz integrada](../implementacao/matriz-fatores-personalizados.md) refinam a precedência abaixo: presença de medida guardada não basta, somente seleção em bloco ativo autoriza um ajuste local. Desativar preserva o registro e herda o nível aplicável acima; bloco consolidado continua sem consumir ajustes de Talhão. Irrigação, clima explícito, unidade/base e dados necessários sem referência conservam seus contratos. Erosão adota referências válidas sem confirmação regional adicional; citação textual não é entrada exigida. O corpo original registra a decisão de escopo e não é reescrito como evidência nova.

Clima, precipitacao, erodibilidade e demais fatores regionais derivados da localizacao sao apresentados uma vez como Contexto ambiental do Inventario. Eles nao formam uma etapa obrigatoria dentro de cada Ciclo produtivo.

O fluxo utiliza os valores territoriais como referencia e oferece uma acao opcional para ajusta-los quando o usuario possuir informacao mais especifica e o dado aceitar substituicao manual. Irrigacao, umidade do grao e outros dados proprios da producao ou do manejo permanecem no Ciclo produtivo.

No modo com talhoes, pH, argila, carbono organico, erodibilidade e outros dados de solo podem ser substituidos opcionalmente para um Talhao. Os dados de Ciclo distribuidos nesse recorte reutilizam seu contexto de solo, enquanto clima e precipitacao continuam definidos na Revisao do Inventario. No modo sem talhoes, os ajustes de solo sao feitos uma unica vez na propria Revisao.

Para cada campo ambiental que aceite substituicao, a precedencia e: entrada explicita no bloco de dados, ajuste do Talhao quando o bloco estiver distribuido, ajuste geral da Revisao e valor do catalogo regional. Um bloco consolidado nao consome ajustes de Talhao, pois nao existe base territorial para escolher ou ponderar esses valores. Todo Snapshot registra tanto o valor resolvido quanto a origem que venceu essa precedencia.
