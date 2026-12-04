# Pedidos dos clientes: alterações confirmadas

Fonte: PDF local `Anotações de mudança 1 com o everton.pdf`, cinco páginas, analisado nesta conversa. Autorização: implementar os pedidos inequívocos. Complemento explícito do usuário: retirar a escolha de clima e fixar Quente em todos os novos cadastros e cálculos.

## Alterações aplicadas

| Pedido | Implementação |
| --- | --- |
| Retirar solo, ciclo e resultado da entrada | Removidos os três textos decorativos do login. |
| Retirar Gestão ambiental agrícola | Removido o subtítulo da marca no login. |
| Meu trabalho → Meus projetos | Navegação, título, localização e textos de retorno atualizados. |
| Cálculos anteriores → Projetos cadastrados no topo | Rótulo da navegação e título atualizados; endereços e registros existentes preservados. |
| Projetos e inventários redundantes | Retirada a listagem duplicada de inventários do início. Inventários ficam acessíveis dentro da Fazenda. |
| Cadastrar projetos, fazendas e inventários | Mantidas as ações existentes do Assistente técnico; incluído atalho para novo inventário em cada Fazenda na página do Projeto. |
| Alterar o cadastro da Fazenda | Edição de nome, produtor, áreas total e produtiva e Município, com versão, idempotência e auditoria. A movimentação entre Projetos já existente continua disponível. |
| Alterar a quantidade de Talhões | Inclusão de novos Talhões após cadastrar a Fazenda. Exclusão mantém a proteção existente para Talhões já utilizados. |
| Editar o Talhão na página completa | Edição dos atributos cadastrais existentes em página própria, com endereço e navegação de volta à Fazenda. O diálogo de confirmação fica apenas na exclusão. |
| Mostrar a soma antes de cadastrar a Fazenda | Soma em tempo real com precisão decimal de seis casas, sem arredondamento binário. Campo incompleto continua pendente. |
| Implementar Municípios e conectá-los à UF | Preservada e integrada a implementação local já existente de catálogo, seleção, persistência e referências regionais. |
| Abrir pela visão geral | Abertura e criação de inventários passam a iniciar na Visão geral. Endereços explícitos para outras seções continuam funcionando. |
| Mostrar Talhões na visão geral | Lista dos Talhões preservados na Revisão e suas áreas, inclusive antes do primeiro Ciclo. |
| Explicar entrada única ou por Talhão | Opções e orientação visíveis reformuladas, sem criar inventários independentes por Talhão ou ratear valores automaticamente. |
| Esconder Ver fatores regionais PestLCI | Removida a consulta da interface de contexto. Referências continuam preservadas e utilizadas pelos cálculos. |
| Clima Quente fixo | Sem seletores na preparação, revisão ou nova execução avulsa. Backend fixa WARM na preparação, cópia e adoção do contexto e nas novas execuções de Amônia. O adaptador foi versionado para distinguir resultados antigos. |
| Solo e nitrogênio da Revisão → Teor de argila | Bloco renomeado, com subtítulos próprios para argila e carbono orgânico do solo. |
| Retirar textos redundantes da argila | Removidos o detalhe Ajuste guardado de teor de argila e a linha de valor efetivo duplicado dentro do formulário de personalização. Valores e escolhas persistidos são preservados. |
| Voltar ao automático → Voltar ao valor default | Ações, nomes acessíveis e orientações correspondentes atualizados. |
| Subtítulo Carbono orgânico do solo | Incluído no formulário de fatores. |
| Soja, milho e sorgo primeiro | Seleção de cultura começa por Soja, Milho e Sorgo; demais culturas ordenadas pelos nomes apresentados em português. Catálogos congelados não são reordenados na persistência. |

## Pontos mantidos pendentes por falta de definição

- Vídeo na primeira tela: o documento diz “talvez”.
- Nome do Ciclo: o documento pede rever a necessidade; não determina remoção ou substituição.
- Ocupação simultânea: há um relato de confusão, sem regra nova definida.
- Repetição de parâmetros e “carry data”: falta definir campos, origem, destino e tratamento de dados já preenchidos.
- Área produtiva dentro do Talhão: é necessário distinguir a edição da área já existente de um novo atributo separado da área total do Talhão. Nenhum atributo agrícola novo foi inventado.
- “Passo 6”: não foi identificada uma posição inequívoca além do pedido repetido de abrir primeiro a Visão geral, já aplicado.

As capturas do PDF mostram supervisão administrativa somente leitura. Os novos cadastros e edições seguem as permissões vigentes do Assistente técnico responsável; a anotação não autoriza ampliar o papel do Administrador.

## Histórico e validação

Edições cadastrais não reescrevem o contexto já congelado nas Revisões. Resultados emitidos e documentos históricos permanecem preservados. Novos cálculos usam a regra de clima Quente; os motores científicos mantêm a capacidade técnica de testar suas tabelas climáticas sem expor a escolha ao usuário.

Verificações locais:

- Frontend: 197 testes aprovados em 33 arquivos e build de produção concluído.
- Backend: a execução inicial foi parcialmente invalidada por uma compilação concorrente. Os testes afetados e os testes novos foram repetidos em sequência: 193 casos, sem falhas nem erros, com 2 ignorados pelo próprio conjunto. Os relatórios consolidados das 84 classes registram 658 casos, 627 executados com sucesso e 31 ignorados, sem falhas ou erros restantes.
- Integrações locais executadas em H2 com modo PostgreSQL. Isso não representa uma verificação em PostgreSQL real nem no ambiente publicado.
- Testes no navegador: 64 cenários aprovados em computador e celular, cobrindo cadastro, edição, permissões, conflitos, preservação do histórico, clima fixo, personalização e retomada dos Ciclos. Rechecagem final de 4 casos de entrada e cadastro também aprovada, incluindo o atalho de novo Inventário na página do Projeto. Capturas das telas conferidas visualmente.

Nenhuma publicação ou alteração no servidor de produção faz parte desta entrega.
