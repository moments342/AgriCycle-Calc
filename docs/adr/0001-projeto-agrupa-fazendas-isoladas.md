# Projeto agrupa fazendas isoladas

O Projeto existe apenas como pasta organizacional para as fazendas atendidas ou pertencentes a um produtor ou assistente tecnico. Cada Fazenda e uma unidade autonoma: seus inventarios e demais informacoes nao sao compartilhados nem consolidados automaticamente com os de outras fazendas do mesmo Projeto, evitando que o agrupamento administrativo seja confundido com um escopo agricola ou de calculo.

A tela do Projeto pode exibir navegacao, status e atalhos para suas fazendas. Ao selecionar uma Fazenda, o usuario entra em um ambiente isolado com visao geral, inventarios, talhoes e demais informacoes proprias; cadastros, resultados e exportacoes agricolas nao sao realizados no nivel do Projeto.

Cada Fazenda pertence a exatamente um Projeto e pode ser movida somente para outro Projeto do mesmo Assistente tecnico. Como o Projeto e organizacional, essa mudanca nao altera Inventarios nem calculos; mover uma Fazenda para responsabilidade de outro Assistente tecnico e proibido.

Elementos ativos no mesmo nivel nao repetem nomes depois de ignorar maiusculas, minusculas e espacos nas extremidades: Projetos por Assistente tecnico, Fazendas por Projeto e Inventarios por Fazenda. Talhoes da mesma Fazenda tambem possuem nomes unicos. Elementos arquivados nao reservam o nome, e a identidade persistente continua sendo o UUID.
