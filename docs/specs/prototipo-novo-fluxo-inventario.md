# Protótipo throwaway do novo fluxo de inventário por Fazenda e Ciclo produtivo

## Problem Statement

O protótipo atual ainda representa o inventário como uma sequência linear de etapas globais. Essa estrutura mistura Projeto, Fazenda, Talhão, Ciclo produtivo, insumos, contexto ambiental, resultados e exportações em um único assistente, força retornos desnecessários e não demonstra com clareza os dois modos territoriais possíveis.

O Assistente técnico precisa validar o fluxo do front-end antes de implementar backend ou cálculos. O protótipo deve responder, no navegador, se a organização Projeto > Fazenda > Inventário, o preenchimento progressivo por Ciclo produtivo e a navegação entre resultados fazem sentido. A planilha de inventário serve como referência de cobertura dos dados, mas não deve ditar a arquitetura das telas.

A hipótese visual aceita é o design do Protótipo A. A nova rodada precisa manter essa linguagem, mas substituir o fluxo antigo por uma experiência centrada na Fazenda e no Ciclo produtivo. O trabalho deve permanecer isolado da aplicação original e dos protótipos anteriores.

## Solution

Criar um novo protótipo throwaway e navegável, voltado exclusivamente ao Assistente técnico, com dados simulados e sem backend. O protótipo deve oferecer dois percursos completos: inventário com talhões e inventário sem talhões.

A navegação principal será Projeto > Fazenda > Inventário. O Projeto funcionará apenas como pasta de fazendas. Cada Fazenda terá ambiente próprio e isolado. Dentro do Inventário existirão Visão geral, Escopo e contexto, Ciclos produtivos, Resultados e Exportações.

Novo Inventário terá uma preparação curta e única. Depois dela, o Assistente técnico preencherá um Ciclo produtivo do início ao fim antes de avançar. O contexto ambiental regional será mostrado uma vez por Inventário, com ajustes de solo opcionais por Talhão. Etapas agrícolas organizarão os insumos dentro do Ciclo produtivo, sem recriar uma aba global de operações agrícolas.

O protótipo simulará salvamento automático, retomada, estados de ciclo, resultados parciais e consolidados, exportação modular e criação de revisão. Todos os controles apresentados deverão responder no navegador. O objetivo é validar o fluxo e a compreensão, não implementar cálculo ambiental ou persistência real.

## User Stories

1. Como Assistente técnico, quero visualizar meus Projetos, para organizar as fazendas pelas quais sou responsável.
2. Como Assistente técnico, quero abrir um Projeto e visualizar todas as suas Fazendas, para escolher onde trabalhar.
3. Como Assistente técnico, quero editar qualquer Fazenda de um Projeto sob minha responsabilidade, para inserir todos os dados sem permissões fragmentadas.
4. Como Assistente técnico, quero que dados agrícolas de Fazendas diferentes permaneçam isolados, para não misturar inventários ou resultados.
5. Como Assistente técnico, quero abrir o ambiente de uma Fazenda, para acessar sua visão geral, inventários, talhões e demais informações.
6. Como Assistente técnico, quero visualizar os inventários existentes de uma Fazenda com nome, período, abrangência, estado e versão, para identificar rapidamente o trabalho correto.
7. Como Assistente técnico, quero criar inventários com períodos sobrepostos, para atender avaliações completas, culturais ou finalidades diferentes.
8. Como Assistente técnico, quero que inventários sobrepostos permaneçam independentes, para evitar consolidações implícitas.
9. Como Assistente técnico, quero iniciar um novo Inventário informando nome, data inicial e data final, para definir exatamente o período avaliado.
10. Como Assistente técnico, quero que as datas do Inventário sejam obrigatórias, para não depender apenas de rótulos vagos de safra.
11. Como Assistente técnico, quero definir exatamente uma cultura em cada Ciclo, para avaliar várias culturas no mesmo Inventário sem misturar seus dados.
12. Como Assistente técnico, quero escolher se o Inventário utilizará talhões, para adequar o fluxo à forma como a Fazenda organiza seus dados.
13. Como Assistente técnico, quero alterar o modo territorial livremente antes do preenchimento, para corrigir uma escolha inicial sem custo.
14. Como Assistente técnico, quero receber uma confirmação antes de trocar o modo territorial depois de iniciar o preenchimento, para compreender que os dados dependentes serão reiniciados.
15. Como Assistente técnico, quero conferir o contexto ambiental regional uma única vez, para evitar preencher clima e precipitação em todos os ciclos.
16. Como Assistente técnico, quero ajustar valores ambientais quando houver informação mais específica, para representar a realidade disponível.
17. Como Assistente técnico, quero iniciar o primeiro Ciclo produtivo imediatamente após a preparação, para não montar antecipadamente uma matriz completa.
18. Como Assistente técnico, quero que os Talhões pertençam permanentemente à Fazenda, para reutilizá-los em diferentes inventários.
19. Como Assistente técnico, quero selecionar os Talhões participantes do Inventário, para definir o escopo territorial do período.
20. Como Assistente técnico, quero cadastrar um Talhão ausente sem abandonar o fluxo, para continuar a preparação do Inventário.
21. Como Assistente técnico, quero ajustar dados de solo por Talhão, para usar pH, argila, carbono orgânico e erodibilidade mais específicos.
22. Como Assistente técnico, quero que os dados de Ciclo distribuídos em um Talhão reutilizem seu contexto de solo, para evitar repetição.
23. Como Assistente técnico, quero trabalhar sem Talhões quando essa granularidade não estiver disponível, para avaliar a Fazenda por Ciclo produtivo e cultura.
24. Como Assistente técnico, quero informar separadamente cada Ciclo produtivo no modo sem Talhões, para não depender de rateio automático entre culturas.
25. Como Assistente técnico, quero que um único Ciclo produtivo possa representar toda a área produtiva considerada, para suportar Fazendas com apenas uma cultura no período.
26. Como Assistente técnico, quero distribuir dados de vários Ciclos produtivos em um mesmo Talhão, para representar verão, safrinha e cobertura sem tornar o Talhão dono dos Ciclos.
27. Como Assistente técnico, quero informar cultura, época e área ao criar um Ciclo produtivo, para identificá-lo no fluxo.
28. Como Assistente técnico, quero informar data inicial e data final obrigatórias no Ciclo produtivo, para definir seu intervalo exato.
29. Como Assistente técnico, quero ser impedido de manter um Ciclo produtivo fora do período do Inventário, para evitar avaliações temporais parciais implícitas.
30. Como Assistente técnico, quero receber atalhos para ajustar o Ciclo ou ampliar o Inventário quando as datas conflitarem, para resolver o problema sem procurar outra tela.
31. Como Assistente técnico, quero criar Ciclos produtivos com datas sobrepostas, para representar culturas simultâneas.
32. Como Assistente técnico, quero classificar uma sobreposição como consórcio na mesma área ou cultivo em áreas separadas, para deixar a ocupação física explícita.
33. Como Assistente técnico, quero preencher um Ciclo produtivo do início ao fim, para permanecer no mesmo contexto e evitar alternância entre ciclos.
34. Como Assistente técnico, quero informar produção, produtividade e umidade do grão em cada Ciclo produtivo, para caracterizar seu resultado agrícola.
35. Como Assistente técnico, quero selecionar quais Etapas agrícolas ocorreram, para abrir somente os blocos relevantes.
36. Como Assistente técnico, quero organizar insumos por correção, plantio, fertilização, irrigação, defensivos, colheita e transporte interno, para localizar cada entrada pelo manejo.
37. Como Assistente técnico, quero cadastrar vários insumos dentro de uma Etapa agrícola, para representar o manejo realizado.
38. Como Assistente técnico, quero copiar uma Etapa agrícola preenchida para outros ciclos ou talhões, para reduzir digitação repetitiva.
39. Como Assistente técnico, quero que cada cópia seja independente, para ajustar um destino sem modificar a origem.
40. Como Assistente técnico, quero concluir um Ciclo produtivo somente quando os campos obrigatórios estiverem preenchidos, para evitar ciclos formalmente completos com lacunas essenciais.
41. Como Assistente técnico, quero ser levado diretamente ao primeiro campo obrigatório pendente, para corrigir a lacuna sem procurar manualmente.
42. Como Assistente técnico, quero que campos opcionais não bloqueiem a conclusão, para não transformar sugestões em barreiras.
43. Como Assistente técnico, quero confirmar explicitamente a conclusão do Ciclo produtivo, para diferenciar preenchimento salvo de trabalho encerrado.
44. Como Assistente técnico, quero adicionar outro Ciclo, revisar a distribuição territorial quando aplicável ou encerrar o cadastro diretamente após uma conclusão, para evitar retornos desnecessários.
45. Como Assistente técnico, quero que o preenchimento seja salvo automaticamente, para não depender de um botão de salvar.
46. Como Assistente técnico, quero retomar o Inventário no Ciclo produtivo e na subseção exatos em que parei, para continuar sem reconstruir meu contexto.
47. Como Assistente técnico, quero ver ciclos como não iniciados, em preenchimento ou concluídos, para compreender o progresso.
48. Como Assistente técnico, quero usar a Visão geral como orientação e retomada, para acessar correções sem torná-la uma passagem obrigatória.
49. Como Assistente técnico, quero abrir Resultados antes de concluir tudo, para acompanhar uma prévia do trabalho.
50. Como Assistente técnico, quero que a prévia informe quantos ciclos concluídos estão incluídos e quantos permanecem pendentes, para não confundi-la com o resultado final.
51. Como Assistente técnico, quero que ICV e relatório PDF finais permaneçam indisponíveis enquanto houver ciclos pendentes, para não emitir entregas incompletas.
52. Como Assistente técnico, quero acessar o resultado consolidado quando todos os ciclos estiverem concluídos, para avaliar a Fazenda no período completo.
53. Como Assistente técnico, quero começar pelo resultado consolidado da Fazenda e detalhar por cultura, Talhão quando aplicável e Ciclo produtivo, para compreender o todo antes do detalhe.
54. Como Assistente técnico, quero navegar pelos resultados sem um Talhão permanentemente fixado na lateral, para manter o foco coerente com o recorte escolhido.
55. Como Assistente técnico, quero abrir um único Centro de exportações, para não navegar por telas separadas de PDF e ICV.
56. Como Assistente técnico, quero selecionar o escopo entre Fazenda, cultura, Talhão e Ciclo produtivo, para produzir a entrega necessária.
57. Como Assistente técnico, quero selecionar módulos de conteúdo, para compor uma entrega adequada.
58. Como Assistente técnico, quero começar com Inventário completo selecionado por padrão, para emitir a entrega integral sem configuração extra.
59. Como Assistente técnico, quero alternar entre PDF e ICV no mesmo fluxo, para preservar uma experiência modular e consistente.
60. Como Assistente técnico, quero que a emissão simulada apresente confirmação e resultado visual, para validar o fluxo mesmo sem gerar um arquivo real.
61. Como Assistente técnico, quero que um Inventário finalizado seja somente leitura, para preservar a rastreabilidade das entregas.
62. Como Assistente técnico, quero criar uma nova revisão para corrigir um Inventário finalizado, para manter as versões anteriores intactas.
63. Como Assistente técnico, quero visualizar qual revisão está atual e acessar as anteriores, para compreender o histórico.
64. Como Assistente técnico, quero navegar por Projeto, Fazenda e Inventário por meio de contexto visível, para nunca perder a localização.
65. Como Assistente técnico, quero que o Inventário tenha apenas Visão geral, Escopo e contexto, Ciclos produtivos, Resultados e Exportações, para não voltar ao menu linear antigo.
66. Como Assistente técnico, quero que o passo a passo detalhado apareça somente dentro do Ciclo produtivo, para separar navegação global de preenchimento local.
67. Como Assistente técnico, quero que Operações agrícolas não apareça como aba global, para manter o manejo junto aos insumos do ciclo.
68. Como Assistente técnico, quero que Qualidade dos dados não apareça como etapa separada, para receber orientação no próprio campo ou ciclo.
69. Como Assistente técnico, quero que todos os controles visíveis respondam a cliques e escolhas, para avaliar um protótipo real e não uma tela cenográfica.
70. Como Assistente técnico, quero conteúdo visível mesmo se animações não executarem, para não perder informações por falhas de movimento.
71. Como Assistente técnico, quero usar o protótipo em telas de trabalho grandes e menores sem conteúdo cortado ou sobreposto, para validar o fluxo em condições reais.
72. Como Assistente técnico, quero uma interface profissional, coesa e específica ao Agricycle, para confiar na ferramenta durante uma tarefa longa.
73. Como Assistente técnico, quero ver nomes, culturas, áreas, datas e estados realistas nos mockups, para avaliar o fluxo com contexto agrícola reconhecível.

## Implementation Decisions

- O trabalho será um protótipo throwaway isolado. A aplicação original e os protótipos anteriores permanecerão inalterados.
- Haverá uma única hipótese de fluxo nesta rodada, correspondente à evolução da antiga variante C. Não haverá seletor entre variantes A, B e C.
- A linguagem visual partirá do design aprovado do Protótipo A, mas será reorganizada para o novo fluxo.
- O ator único será o Assistente técnico. O Produtor será informação da Fazenda e destinatário de entregas, sem login ou navegação própria.
- Projeto será apenas uma pasta organizacional. Não haverá consolidação agrícola entre Fazendas.
- A navegação principal será Projeto > Fazenda > Inventário.
- O Inventário conterá Visão geral, Escopo e contexto, Ciclos produtivos, Resultados e Exportações.
- Novo Inventário terá preparação única com identificação, intervalo obrigatório, abrangência cultural, modo territorial, seleção de Talhões e contexto ambiental.
- Os modos com Talhões e sem Talhões serão caminhos reais do mesmo produto, não variantes visuais.
- Talhões serão cadastros persistentes da Fazenda. O Inventário apenas selecionará os participantes.
- O preenchimento será progressivo e orientado por Ciclo produtivo.
- Cada Ciclo produtivo terá cultura, época, área, data inicial e data final obrigatórias e contidas no Inventário.
- Sobreposições serão permitidas e exigirão classificação entre mesma área em consórcio ou áreas separadas.
- Produção, produtividade e umidade do grão pertencerão ao Ciclo produtivo.
- Insumos serão organizados por Etapas agrícolas selecionadas dentro do Ciclo produtivo.
- A cópia de uma Etapa agrícola criará dados independentes nos destinos selecionados.
- Clima e precipitação pertencerão ao contexto geral. Dados de solo poderão ser ajustados por Talhão e reutilizados pelos dados de Ciclo distribuídos naquele recorte.
- O protótipo simulará salvamento automático e retomada em memória ou armazenamento local, sem serviço externo.
- Os estados observáveis do Ciclo serão não iniciado, em preenchimento e concluído.
- A conclusão será explícita, bloqueará apenas por obrigatórios e direcionará ao primeiro campo pendente.
- Resultados parciais e consolidados terão tratamentos visuais inequivocamente diferentes.
- Resultados serão navegáveis do consolidado da Fazenda para cultura, Talhão quando aplicável e Ciclo produtivo.
- O Centro de exportações combinará escopo, módulos de conteúdo e formato. A emissão poderá ser simulada.
- Inventário finalizado será somente leitura. Corrigir criará uma nova revisão em rascunho.
- A navegação e os estados poderão ser codificados na URL para permitir deep links de revisão.
- Todos os controles apresentados como interativos deverão funcionar. Elementos cenográficos não usarão aparência de controle.
- O conteúdo será visível por padrão. Animações não serão requisito para texto ou controles aparecerem.
- A interface obedecerá integralmente às regras visuais do repositório, sem fórmulas visuais genéricas ou proibidas.
- A paleta, tipografia, geometria, navegação e microinterações formarão um sistema visual único e específico ao Agricycle.
- A estrutura funcionará nos viewports de avaliação sem cortes, sobreposições ou colunas desalinhadas.
- O protótipo não dependerá de rede durante a execução.

## Testing Decisions

- A única seam pública de aceitação será o fluxo real no navegador servido pelo protótipo.
- Os testes observarão tela, navegação, estado, campos, mensagens, habilitação de ações e mudanças visíveis, nunca funções internas.
- Um percurso completo cobrirá Inventário com Talhões, sobreposição, cópia de Etapa agrícola, conclusão, resultado e exportação.
- Outro percurso completo cobrirá Inventário sem Talhões, culturas separadas, ausência da camada territorial, resultado e exportação.
- A retomada será validada recarregando ou reabrindo o protótipo e confirmando o retorno ao ponto simulado.
- A prévia parcial será validada com ciclos pendentes. O consolidado e as exportações finais serão validados com todos os ciclos concluídos.
- A troca tardia de modo territorial apresentará confirmação e efeito visível sobre os dados dependentes.
- Datas inválidas e obrigatórios ausentes produzirão orientação localizada e levarão ao ponto pendente.
- Todos os controles visíveis serão exercitados com ponteiro real. Nenhum controle morto será aceito.
- O QA visual será realizado em viewport amplo e reduzido de trabalho, preservando legibilidade, alinhamento e acesso às ações.
- O QA final percorrerá integralmente as regras de design do repositório e corrigirá cada falha encontrada.
- Capturas demonstrarão preparação, ciclo, insumos, prévia parcial, consolidado e exportação nos dois modos.
- Não serão adicionados testes unitários de helpers, mocks de domínio ou contratos de backend.
- Os testes continuarão válidos se a implementação interna for reorganizada e o percurso observável permanecer igual.

## Out of Scope

- Backend, banco de dados, APIs e integração com a aplicação original.
- Migração ou alteração dos protótipos anteriores.
- Cálculos da planilha, alocação, ICV e fatores de emissão.
- Geração real de PDF ou arquivo de ICV.
- Autenticação, autorização granular e permissões por Fazenda.
- Portal, login ou aprovação para Produtor.
- Revisor obrigatório ou etapa separada de qualidade dos dados.
- Consolidação de resultados entre Fazendas.
- Sincronização real de cópias entre ciclos.
- Histórico persistido de auditoria.
- Contratos definitivos de produção, schema ou regras de cálculo.
- Otimização completa para celulares pequenos.
- Publicação do protótipo em ambiente externo.

## Further Notes

- O glossário de domínio e as ADRs existentes são a fonte de verdade para os termos usados nesta especificação.
- A planilha e sua documentação servem como lista de cobertura dos dados, não como mapa de navegação.
- O protótipo atual serve como referência visual e histórica. Esta especificação deve ser implementada de forma isolada.
- Os mockups usarão Fazenda, Talhões, culturas, períodos, áreas e responsáveis consistentes entre as telas.
- Decisões de lógica que não sejam necessárias para demonstrar o fluxo continuarão simuladas e fora do escopo.
