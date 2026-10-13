# Simplificar o preenchimento: remover citações, recolher ajuda e adotar fatores automáticos

https://github.com/moments342/AgriCycle-Calc/issues/53

# Simplificação integral do preenchimento e fatores personalizados

Data: 13/10/2026 · Plano de produto confirmado pelo usuário · Especificação de implementação futura.

## Problem Statement

O Assistente técnico precisa preencher dados agrícolas para produzir resultados ambientais, mas o percurso atual exige citações para numerosos valores, apresenta explicações extensas durante a entrada e expõe parâmetros que o sistema já consegue obter de referências. Essas exigências interrompem o preenchimento sem atender à necessidade do cliente.

A obrigatoriedade de fontes está distribuída entre formulários, validação HTTP, diagnóstico de requisitos, preparação dos cálculos, alguns motores e resumos. Remover apenas os campos deixaria bloqueios ou diferenças de comportamento. A confirmação adicional para adotar fatores regionais de erosão também mantém uma etapa manual para referências já disponíveis.

Personalizações já salvas têm prioridade por sua existência. Para permitir desativá-las sem apagá-las, é necessário distinguir armazenamento, seleção e uso efetivo. Essa distinção deve ser consistente no formulário, no diagnóstico, na execução e na indicação de resultados desatualizados.

## Solution

Substituir o preenchimento atual por uma experiência simplificada em todo o sistema. Remover todos os campos de citação e seus bloqueios; recolher ajuda explicativa em ícones de interrogação próximos do conteúdo explicado; adotar automaticamente as referências existentes e válidas, incluindo as de erosão.

Disponibilizar a opção **Usar fatores personalizados** por bloco e contexto correspondente. A opção muda quais valores o cálculo utiliza: desativada, ignora os ajustes locais e herda as referências aplicáveis; ativada, permite selecionar ajustes específicos e mantém os demais fatores automáticos. Desativar preserva os valores guardados. Reativar recupera a seleção e os ajustes anteriores.

Campos sem referência válida continuam visíveis quando necessários. Apagar o número de um ajuste ativo mantém uma pendência e oferece **Voltar ao automático** naquele campo. As referências automáticas e as fontes históricas permanecem preservadas internamente e disponíveis em consulta secundária, sem solicitar citações ao usuário.

A simplificação alcança novos preenchimentos e rascunhos existentes. Preserva ajustes anteriores, permissões, fórmulas, significado dos dados, versões históricas e resultados oficiais.

## User Stories

1. Como Assistente técnico, quero usar um único percurso simplificado, para preencher o sistema sem escolher entre versões simples e completas.
2. Como Assistente técnico, quero informar dados agrícolas sem preencher citações, para avançar com os dados que possuo.
3. Como Assistente técnico, quero informar análises e fatores personalizados sem citação obrigatória, para não interromper o trabalho por documentação bibliográfica.
4. Como Assistente técnico, quero salvar, concluir e calcular sem bloqueios exclusivos por falta de fonte, para que a interface e o servidor apliquem a mesma regra.
5. Como Assistente técnico, quero preparar os metadados e a qualidade da entrega sem campos de citação, para não encontrar essa exigência em outra etapa.
6. Como Assistente técnico, quero usar o percurso de Cálculos anteriores sem informar fonte textual, para ter a mesma simplificação nas novas execuções ali admitidas.
7. Como Assistente técnico, quero que fontes já registradas permaneçam preservadas, para manter o histórico do trabalho sem redigitá-las.
8. Como Assistente técnico, quero consultar a origem automática de um fator quando necessário, para compreender o resultado sem preencher sua referência.
9. Como Assistente técnico, quero ver a ajuda somente ao acionar o ícone de interrogação ao lado do campo ou grupo, para reduzir o texto durante o preenchimento.
10. Como Assistente técnico usando teclado, quero abrir e fechar a ajuda com foco identificável, para acessar as explicações sem depender do mouse.
11. Como Assistente técnico usando toque, quero acionar a mesma ajuda, para não depender de passar o cursor sobre um elemento.
12. Como Assistente técnico, quero manter rótulos, unidades, erros, avisos de ação e salvamento visíveis, para saber o que informar e o que corrigir.
13. Como Assistente técnico, quero usar automaticamente os fatores regionais disponíveis na Revisão, para não redigitar referências existentes.
14. Como Assistente técnico, quero aproveitar também os padrões metodológicos e do catálogo da cultura, para preencher apenas os dados que precisam de intervenção.
15. Como Assistente técnico, quero que a erosão utilize as referências disponíveis sem confirmação separada, para evitar uma etapa adicional de preenchimento.
16. Como Assistente técnico, quero que um dado necessário sem referência apareça para preenchimento, para resolver a falta sem procurar um campo escondido.
17. Como Assistente técnico, quero ativar fatores personalizados apenas no bloco desejado, para não mudar o modo de trabalho do Inventário inteiro.
18. Como Assistente técnico, quero personalizar um fator e manter os demais automáticos, para alterar somente o que conheço com mais precisão.
19. Como Assistente técnico, quero desativar um bloco personalizado sem perder os valores, para voltar às referências e poder recuperar os ajustes depois.
20. Como Assistente técnico, quero reativar o bloco e recuperar sua seleção anterior, para retomar uma personalização sem reconstruí-la.
21. Como Assistente técnico, quero desativar a personalização de um Talhão e herdar o contexto acima, para preservar os ajustes gerais que continuam válidos.
22. Como Assistente técnico, quero aplicar o mesmo mecanismo aos ajustes por Etapa agrícola já existentes, para não manter personalizações invisíveis ao controle.
23. Como Assistente técnico, quero apagar um número para substituí-lo mantendo a indicação de pendência, para não adotar outra referência silenciosamente durante a edição.
24. Como Assistente técnico, quero escolher Voltar ao automático para um único campo, para abandonar esse ajuste sem desligar os demais.
25. Como Assistente técnico, quero ver os ajustes ativos incompletos dos rascunhos antigos, para resolver o que falta sem perder a intenção registrada.
26. Como Assistente técnico, quero retomar novos e antigos rascunhos com suas escolhas salvas, para continuar o preenchimento após recarregar ou entrar novamente.
27. Como Assistente técnico, quero copiar ou corrigir uma Revisão preservando o modo e os ajustes guardados, para manter a continuidade do trabalho.
28. Como Assistente técnico, quero que dados insuficientes ou inválidos continuem sendo identificados, para não confundir simplificação com suficiência para calcular.
29. Como Assistente técnico, quero que zero, ausência, Não ocorreu e Não aplicável conservem seus significados, para interpretar corretamente o Inventário.
30. Como Assistente técnico, quero ver no diagnóstico e na prévia os mesmos valores efetivos utilizados pelos cálculos, para não receber orientações contraditórias.
31. Como Assistente técnico, quero que alterar apenas valores guardados e inativos não torne resultados desatualizados, para evitar recálculos desnecessários.
32. Como Assistente técnico, quero que mudanças efetivas invalidem os consumidores afetados e seus dependentes, para recalcular o que precisa ser atualizado.
33. Como Assistente técnico, quero salvar e consultar requisitos sem executar motores, para continuar distinguindo preenchimento de cálculo.
34. Como Assistente técnico, quero manter versões de catálogos e referências congeladas na Revisão, para evitar alterações silenciosas nos dados usados.
35. Como Assistente técnico, quero que resultados oficiais e Snapshots anteriores permaneçam imutáveis, para consultar o que foi efetivamente utilizado.
36. Como Assistente técnico, quero preencher com e sem Talhões respeitando as origens territoriais existentes, para não criar rateios ou misturar dados de escopos diferentes.
37. Como Assistente técnico, quero que conflitos de edição e falhas de salvamento sejam explícitos, para não sobrescrever escolhas feitas em outra sessão.
38. Como Administrador, quero consultar fatores efetivos, personalizações e resultados em somente leitura, para supervisionar o trabalho sem receber permissão de edição agrícola.
39. Como Assistente técnico, quero que os mesmos dados efetivos continuem produzindo os mesmos resultados, para simplificar a operação preservando os cálculos estabelecidos.
40. Como Assistente técnico, quero concluir e finalizar pelos critérios agrícolas e ambientais aplicáveis, para que a retirada das citações não elimine validações necessárias.

## Implementation Decisions

### 1. Escopo, termos e invariantes

- A mudança substitui o preenchimento principal e alcança todas as superfícies operacionais que exponham citações, ajuda ou ajustes automáticos: preparação e contexto da Revisão, Talhões selecionados, Ciclos, Etapas e entradas, orientação de cálculos, revisão, prévia, preparação da entrega e novas execuções admitidas em Cálculos anteriores. Componentes reutilizados devem seguir a mesma regra.
- Protótipos descartáveis e telas legadas sem navegação ativa não são novas superfícies de produto a entregar. Seus componentes ou contratos compartilhados que afetem o percurso ativo precisam ser compatibilizados.
- Fonte do dado significa citação ou referência textual. Origem territorial, tipo de insumo, classificação de CO₂ fóssil, modelo, unidade, base de massa, período e demais escolhas que determinam o cálculo permanecem quando exigidos. Não remover validações por mera coincidência de nome com fonte.
- Preservar as responsabilidades do Assistente técnico e do Administrador, o isolamento entre Fazendas e Revisões, as regras de contribuição mínima, a independência dos motores e os critérios de publicação de resultados.
- Preservar fórmulas, fatores de referência existentes, conversões, precisão, arredondamentos e semântica específica de zero. A simplificação não cria novos métodos nem permite editar constantes internas que o contrato atual não ofereça como ajustes.

### 2. Remoção das citações de preenchimento

- Remover inputs, textareas, requisitos de formulário, erros por campo, mensagens de próxima ação e contadores que solicitem fontes ou referências textuais. Não oferecer os mesmos campos em uma área avançada.
- Remover a exigência correspondente nos contratos HTTP, validações de documento/contexto, diagnóstico, adaptadores e motores que hoje bloqueiam unicamente por citação ausente.
- Resumos e projeções não podem descartar uma medida ou composição exclusivamente por ausência de fonte textual.
- Preparação da entrega deve separar campos ativos de preenchimento/completude dos metadados históricos aceitos. Retirar a citação da interface e da contagem sem rejeitar ou apagar documentos antigos.
- Novos dados manuais registram internamente sua origem manual, identidade do campo, escopo e autoria pelos mecanismos existentes. Não preencher fonte bibliográfica fictícia nem exigir um texto substituto para satisfazer validações antigas.
- Preservar fontes já armazenadas e referências automáticas. A ausência de citação não gera advertência de ação, pendência, bloqueio de cálculo, conclusão ou finalização; isso não certifica qualidade ou verificação externa do dado.
- Atualizar o vocabulário de consulta para não apresentar Fonte pendente como tarefa. Referências e versões automáticas permanecem acessíveis em detalhe secundário.

### 3. Matriz dos fatores e dados necessários

A implementação deve manter uma matriz única dos campos afetados, com referência aplicável, escopo, precedência, unidade/base, possibilidade atual de ajuste, condição de exigência, consumidores e casos de teste. A classificação inicial confirmada é:

| Grupo | Comportamento |
| --- | --- |
| pH, precipitação, argila e carbono orgânico do solo | Usar referências válidas da Revisão e ajustes ativos conforme a precedência territorial existente. |
| K, LS, C1, C2 e R da erosão | Adotar referências regionais disponíveis automaticamente no novo contrato, sem confirmação regional separada. |
| Prática conservacionista, parâmetros de fósforo e transporte/acumulação de metais já padronizados | Usar os padrões metodológicos existentes; ajustes permitidos ficam na personalização do bloco correspondente. |
| Fração de carbono, renovação anual e matéria seca da cultura | Usar padrões ou catálogo quando previstos e disponíveis, mantendo as regras particulares de cada campo. |
| Fatores regionais de destino PestLCI e demais referências já derivadas | Recolher sua apresentação técnica e manter a resolução e validação existentes; oferecer ajuste apenas quando o contrato suportar substituição. |
| Irrigação, profundidade de raiz, N absorvido/pastejo e dados de manejo sem referência | Continuar solicitando quando aplicáveis. Não inventar defaults nem presumir zero. |
| Condição climática, base de massa fresca, teores analíticos, taxa externa LUC e outros dados sem referência automática | Preservar escolhas e entradas necessárias; não inferir clima da ecozona nem taxa, composição ou base analítica ausente. |

A existência de um catálogo não garante referência para toda cultura/região. Dado necessário sem referência aparece fora da área recolhida, inclusive com a personalização desativada. Ele é uma entrada necessária, não um ajuste de um padrão inexistente. Referências indisponíveis ou inválidas continuam explicitamente diagnosticadas.

### 4. Contrato da personalização

- Persistir separadamente o modo do bloco, a seleção de quais campos estão personalizados e os valores/unidades guardados. A presença de um valor armazenado deixa de significar, isoladamente, autorização para utilizá-lo.
- O controle se chama Usar fatores personalizados. Sua ativação é uma alteração persistente de uso, diferente de simplesmente abrir ou fechar uma área visual.
- Novos blocos começam automáticos. Ativar sem selecionar ajustes não altera os valores efetivos nem exige preencher todos os campos.
- Selecionar um ajuste e informar um valor válido faz apenas esse campo substituir a referência aplicável. Os demais continuam automáticos.
- Desativar o bloco ignora seus ajustes locais, preservando valores, unidades, seleção e referências antigas. Reativar recupera esse estado, incluindo pendências previamente existentes.
- Um ajuste ativo incompleto ou inválido permanece salvável como rascunho, produz diagnóstico visível e não utiliza silenciosamente o default para contornar o problema.
- Apagar o número de um ajuste ativo preserva a seleção e os metadados guardados e mantém a pendência. Não equivale a voltar ao automático.
- Voltar ao automático desativa a seleção daquele campo; não apaga silenciosamente o registro guardado nem desliga outros ajustes. Se não houver referência válida, o dado continua explicitamente necessário.
- Valores inativos não participam da suficiência nem da execução, sem dispensar validações estruturais, de integridade e de acesso ao documento.

| Estado | Valor usado | Visibilidade e pendência |
| --- | --- | --- |
| Bloco desativado com referência válida | Referência herdada aplicável | Editores personalizados recolhidos; ajustes guardados sem pendência de uso. |
| Bloco ativado sem ajustes selecionados | Mesmas referências automáticas | Editores disponíveis; ativar sozinho não muda resultados. |
| Ajuste selecionado e válido | Valor personalizado conforme contrato do campo | Unidade e estado do ajuste visíveis; citação nunca exigida. |
| Ajuste selecionado e vazio/inválido | Não substituir silenciosamente por referência | Pendência visível e ação Voltar ao automático. |
| Campo sem ajuste selecionado | Referência aplicável | Não exige preencher o restante do bloco. |
| Campo obrigatório sem referência válida | Nenhum valor inventado | Entrada necessária visível e orientação para resolvê-la. |

### 5. Herança e resolução efetiva

- Centralizar a política de resolução dos fatores efetivos, reutilizando os módulos especializados existentes. Diagnóstico, preparação dos motores, resumos e verificação de atualidade devem consumir a mesma decisão de valor, unidade/base, escopo, origem e disponibilidade.
- Desativar uma personalização local remove somente sua precedência. O nível seguinte pode ser um ajuste ativo do contexto acima; desativar no Talhão não força o catálogo e não desativa o Inventário.
- Preservar as precedências suportadas por campo. Para pH, considerar Etapa, Talhão quando territorialmente aplicável, Revisão e referência regional. Para solo, respeitar os ajustes de Talhão/Revisão existentes; precipitação permanece no contexto da Revisão.
- Blocos consolidados não consomem ou ponderam ajustes de Talhões sem base territorial autorizada. Não criar ajuste universal de Ciclo para fatores que hoje pertencem à Revisão.
- Na erosão, preservar a prioridade da medição ativa de solo erodido, inclusive zero permitido, seguida dos fatores personalizados ativos e das referências regionais/metodológicas.
- A antiga confirmação regional deixa de ser requisito no novo preenchimento, inclusive quando o bloco de erosão ainda não foi criado. Sua informação permanece preservada em registros antigos; adotá-la automaticamente não inventa uma medição.
- Preservar exceções existentes em que zero tem função específica, como o retorno ao padrão em determinadas frações. Não uniformizar todos os zeros como override, ausência ou Não ocorreu.
- Referências continuam vinculadas às versões congeladas na Revisão. Abrir o formulário, consultar ajuda, migrar apresentação ou ativar um bloco não busca silenciosamente catálogos novos.

### 6. Ajuda e interação

- Criar um padrão reutilizável de ajuda com ícone de interrogação adjacente ao rótulo do campo, título do grupo ou ação explicada. Recolher instruções, exemplos e explicações técnicas repetidas.
- Rótulos visíveis, unidades, obrigatoriedade real, erros, avisos que exigem ação, estado de salvamento e ações principais permanecem fora da ajuda.
- O acionador possui nome acessível contextual, foco visível e operação por clique, toque e teclado. A ajuda não depende exclusivamente de hover, permite fechamento com Escape e conserva/retorna foco de maneira previsível.
- Conteúdo extenso permanece legível em região apropriada, sem corte, rolagem horizontal global ou diálogos encadeados. Preservar associações acessíveis entre campo, ajuda e erro.
- Acionar ajuda ou abrir apenas uma consulta não altera documento, personalização, confirmação ou resultado.
- Navegar de uma pendência abre o bloco necessário e leva ao campo correto. Não deixar erro obrigatório escondido atrás do controle ou de um ícone.
- Preservar identidade visual, português, retomada, estados de somente leitura e interação responsiva. Não transformar a tarefa em reformulação de marca.

### 7. Persistência, APIs e compatibilidade

- Evoluir de modo aditivo e versionado o Documento agrícola do Ciclo e o contexto da Revisão, incluindo os ajustes de Talhões e Etapas nos escopos já suportados. A versão de partida inspecionada usa Documento agrícola 10 e contexto da Revisão 1; conferir o schema vigente antes de reservar a próxima versão.
- Os contratos de salvar, ler, atualizar contexto, copiar e corrigir Revisão devem transportar modo, seleção e valores guardados. O estado deve sobreviver a autosave, recarga, nova sessão e cópia autorizada.
- Disponibilizar edição autorizada da personalização do contexto da Revisão corrente, sem confundi-la com adotar uma nova versão de catálogo. Manter versões esperadas, idempotência, autoria e tratamento de conflitos.
- Migrar rascunhos existentes por procedimento explícito, idempotente, auditável e sem sobrescrever versões anteriores. Ajustes existentes permanecem ativos; objetos de ajuste iniciados e incompletos permanecem ativos e pendentes.
- Metadados históricos sem indicação de ajuste numérico não devem, sozinhos, criar uma personalização nova. Preservar o dado antigo e distinguir ausência de ajuste de um ajuste explicitamente iniciado.
- Valores ainda não personalizados adotam referências válidas. Não interpretar limpeza de um ajuste antigo como autorização para descartá-lo.
- Documentos concluídos e Revisões oficiais não são migrados por consulta. Reabertura autorizada ou criação de Revisão corretiva segue as transições existentes e prepara o novo rascunho.
- Preservar ajustes ativos e inativos em atualização de contexto e cópia de Revisão. Novos Ciclos copiados continuam em rascunho, sem copiar resultados como atuais.
- Manter compatibilidade de leitura dos campos de fonte históricos e impedir que clientes de schema anterior apaguem silenciosamente estados novos.

### 8. Atualidade, execução e resultados

- Construir a assinatura de atualidade com a projeção efetivamente consumida: valores, unidades/bases, escolhas e referências/versões relevantes. Excluir backups inativos, textos de citação sem efeito e estado puramente visual.
- Guardar ou alterar apenas um ajuste inativo não invalida resultados. Ativar, desativar, mudar herança ou editar ajuste ativo invalida apenas quando a entrada ou decisão efetivamente consumida mudar.
- Manter versões de adaptador, motor e grafo na avaliação de atualidade. Mudanças obrigatórias nessas versões podem exigir recálculo dos rascunhos, sem reinterpretar históricos oficiais.
- A invalidação alcança os consumidores afetados e seus dependentes segundo o grafo existente. O recálculo continua explícito e mínimo, sem repetir motores independentes ainda atuais.
- Autosave e diagnóstico permanecem sem execução de motores. Conclusão, Lote, Snapshots, prévia e finalização conservam suas transações, permissões e regras de suficiência.
- Uma falha de motor não apaga sucessos independentes; um recorte obrigatório inválido não publica subtotal daquele motor. Remover citação obrigatória não altera esse contrato.
- Preservar proveniência técnica, histórico de tentativas e resultados oficiais. Não fabricar novas contribuições, totais genéricos, cálculos de resíduos ou vetores PestLCI.

### 9. Sequência de entrega e documentação

1. Caracterizar os caminhos públicos existentes e completar a matriz de campos, referências, precedência e consumidores.
2. Introduzir o contrato versionado de personalização e a resolução efetiva comum, com compatibilidade e migração de rascunhos.
3. Remover exigências de citação em toda a cadeia e integrar a resolução aos requisitos, cálculos, resumos e atualidade.
4. Aplicar a interface simplificada, os controles por bloco e a ajuda acessível nas superfícies do escopo.
5. Validar persistência, herança, resultados, migração, concorrência e percurso completo; atualizar a documentação vigente sem apagar decisões históricas.

As etapas são uma sequência técnica desta especificação, não novos tickets ou uma autorização para modificar fórmulas. As novas decisões substituem as antigas exigências de citação e confirmação regional de erosão no novo contrato. Atualizar as descrições correntes do produto e do domínio quando a implementação for entregue, distinguindo comportamento novo de registro histórico.

## Testing Decisions

### Fronteiras e método

- Fronteira principal: percurso real do Assistente técnico no navegador, atravessando a API e a persistência existentes, de preparação do Inventário à conclusão, prévia e finalização. Essa fronteira, junto dos testes HTTP, foi confirmada pelo usuário no plano; não é necessária uma nova entrevista.
- Complementar pelos endpoints públicos de salvar/ler, diagnosticar, concluir, recalcular, copiar/corrigir e atualizar contexto para cobrir estados, escopos, permissões, conflitos e idempotência com precisão.
- Testar comportamento observável: dados persistidos após nova leitura, valores/origens efetivos, pendências, resultados, atualidade, histórico e interação acessível. Não acoplar os testes à estrutura interna do resolvedor, nomes de helpers ou cópias das fórmulas implementadas.
- Reutilizar as suítes existentes de Contexto de nitrogênio, Requisitos por cálculo, Territorialidade, Erosão, Carbono, Correção de Ciclo, Revisões, Cálculos anteriores, Preenchimento numérico, Prévia/entrega e Acessibilidade. Componentes recebem testes focados somente onde acrescentarem cobertura útil de interação.
- Usar exemplos numéricos independentes e expectativas literais já estabelecidas. Comparar o mesmo conjunto de entradas efetivas com os oráculos existentes, inclusive significado particular de zero, sem gerar a expectativa chamando a mesma implementação.
- Executar integrações mutáveis em H2 descartável e navegador ligado ao backend de testes; não usar PostgreSQL de desenvolvimento. Evidências em H2 não certificam PostgreSQL nativo.
- Verificar desktop 1440 × 1000, tablet 768 × 1024 e celular 390 × 844, incluindo teclado, toque, foco e recarga.
- Executar testes relevantes, compilação/backend e build/frontend; registrar resultados reais, limitações e falhas, sem apresentar o plano como validação executada.

### Critérios de aceite verificáveis

- [ ] AC01 — Nenhuma superfície operacional do escopo oferece campo para preencher citação, mesmo opcional ou em área avançada.
- [ ] AC02 — Entradas válidas sem citação são aceitas pela API e não recebem pendências exclusivamente por fonte ausente, incluindo contexto, análises, LUC, Cálculos anteriores e preparação da entrega.
- [ ] AC03 — Fonte ausente não elimina medidas dos resumos, nem bloqueia cálculo, conclusão ou finalização quando todos os demais requisitos estão satisfeitos.
- [ ] AC04 — Fontes antigas e referências automáticas continuam preservadas; novos dados manuais não recebem bibliografia inventada.
- [ ] AC05 — Fatores regionais/metodológicos/de cultura disponíveis são usados sem redigitação; erosão funciona sem a confirmação regional separada e sem bloco manual artificial.
- [ ] AC06 — Referência ausente ou inválida continua diagnosticada e o campo necessário fica acessível mesmo com personalização desativada.
- [ ] AC07 — Cada controle afeta apenas seu bloco e escopo; ativá-lo sem ajustes selecionados não modifica os valores efetivos.
- [ ] AC08 — Um ajuste ativo altera somente o fator escolhido; os demais continuam utilizando as referências aplicáveis.
- [ ] AC09 — Desativar e reativar preserva valores, unidades e seleção depois de salvar, recarregar e retomar a sessão.
- [ ] AC10 — Desativar ajuste de Talhão/Etapa herda o contexto acima; bloco consolidado não incorpora ajustes territoriais indevidos.
- [ ] AC11 — Apagar ajuste ativo mantém pendência. Voltar ao automático remove sua precedência sem afetar os demais; reativação de ajuste incompleto volta a apresentar a pendência.
- [ ] AC12 — Incompletude de valores guardados e inativos não bloqueia cálculo baseado em referências válidas.
- [ ] AC13 — Zero, vazio, valor inválido, Não ocorreu e Não aplicável preservam a semântica por campo; a medição zero de erosão e as exceções de frações são cobertas.
- [ ] AC14 — Diagnóstico, resumo e cálculo concordam quanto a valor, unidade/base, origem, escopo e pendência efetivos.
- [ ] AC15 — Alteração somente descritiva ou de backup inativo mantém resultados atuais; alteração efetiva invalida os consumidores/dependentes corretos.
- [ ] AC16 — Salvar, consultar ajuda e consultar requisitos não criam execução, Lote ou Snapshot.
- [ ] AC17 — Migração repetida é idempotente, preserva versões/fontes antigas e mantém ativos os ajustes válidos ou incompletos já iniciados.
- [ ] AC18 — Cópia/correção e atualização autorizada de contexto preservam estados ativos e inativos; não adotam novos catálogos silenciosamente nem copiam resultados como atuais.
- [ ] AC19 — Histórico, Documento concluído e resultado oficial permanecem imutáveis em consultas e migrações; nova execução registra novas versões quando aplicável.
- [ ] AC20 — Ajuda funciona por clique, toque e teclado, com nome acessível, foco e Escape; rótulos/unidades/erros/avisos de ação permanecem visíveis.
- [ ] AC21 — Ir de uma pendência ao preenchimento revela o campo e o contexto corretos, sem esconder o problema no ícone ou provocar mutação ao navegar.
- [ ] AC22 — Percursos com/sem Talhões completam salvamento, retomada, conclusão, prévia e finalização; as mesmas entradas efetivas mantêm os resultados numéricos esperados.
- [ ] AC23 — Acesso em somente leitura, isolamento, versões esperadas, idempotência e conflitos preservam os controles atuais, sem sobrescritas ou efeitos parciais.
- [ ] AC24 — Falhas independentes, recortes incompletos, dependências de motores e contribuição numérica mínima continuam seguindo os contratos existentes.

Cobrir os critérios pela matriz: bloco automático/personalizado; campo selecionado/não selecionado; escopo Revisão/Talhão/Ciclo/Etapa aplicável; novo/migrado; válido/zero/vazio/inválido; referência disponível/ausente. Selecionar combinações que exercitem regras distintas, sem repetir o produto cartesiano sem necessidade.

## Out of Scope

- Criar um segundo modo de produto, um protótipo substituto ou uma aplicação paralela.
- Alterar fórmulas, métodos, fatores de catálogo, arredondamentos ou invariantes numéricos; oferecer edição indiscriminada de constantes internas.
- Inventar referências, preencher lacunas com zero, inferir Não ocorreu ou resolver automaticamente dados de manejo sem referência.
- Atualizar catálogos ou cadastros congelados sem a adoção explícita prevista no domínio.
- Apagar fontes históricas, personalizações guardadas, Documentos anteriores, Lotes, Snapshots ou resultados oficiais.
- Recalcular no autosave, acrescentar filas ou mudar a coordenação transacional dos cálculos.
- Criar novos perfis, permissões, métodos de rateio, motores de resíduos ou integração/importação PestLCI.
- Implementar exportação PDF/ICV, certificar todo o MVP, implantar o sistema ou publicar código como parte da produção desta especificação.
- Criar tickets filhos, dependências de implementação, PRs, commits, push ou sincronização de outros quadros nesta etapa de especificação.

## Further Notes

### Decisões aprovadas

| Decisão | Resolução |
| --- | --- |
| Q1 | Simplificar o uso total do sistema atual. |
| Q2 | Remover toda opção de preencher citações, e não apenas torná-las opcionais. |
| Q3 | Recolher ajuda nos ícones de interrogação e manter unidades, erros e avisos de ação. |
| Q4 | Abranger todos os valores automáticos existentes, inclusive padrões metodológicos e de cultura. |
| Q5 | Adotar referências automaticamente em novos preenchimentos, inclusive erosão. |
| Q6 | Controle real de uso, preservando valores ao desativar. |
| Q7 | Controle por bloco e contexto correspondente. |
| Q8 | Aplicar a rascunhos existentes, preservando ajustes e histórico. |
| Q9 | Desativação local herda o contexto acima. |
| Q10 | Valor personalizado apagado fica pendente até novo preenchimento ou Voltar ao automático. |

O plano consolidado e suas fronteiras de validação foram confirmados em 13/10/2026. Esta spec sintetiza essas decisões e o levantamento estático; não declara implementação ou testes concluídos.

A base local inspecionada é 07ca6fde1cd0cb76e6ab13754aec8a8e28f871fa. Havia alterações locais anteriores à tarefa; a implementação deverá preservá-las e conferir o contrato vigente antes de editar.

Preservar as decisões de domínio sobre contexto ambiental (ADR 0007), rascunho/cálculo/Snapshot e documentos versionados (ADRs 0016–0017), catálogos e retrato congelado (ADRs 0021–0022), contribuições canônicas (ADR 0023), bases explícitas (ADR 0026), repartição PestLCI (ADR 0028), resíduos declarativos (ADR 0029) e N₂O (ADR 0030). A retirada da citação textual não elimina base temporal, identidade de substância, unidade, versão metodológica ou proveniência técnica.

Documentos anteriores que exigem fonte textual ou confirmação regional registram o comportamento anterior. A implementação desta spec deve atualizar a documentação vigente para o novo contrato sem reescrever evidências históricas. Nenhuma dessas referências históricas deve reintroduzir um campo de citação na nova experiência.

O tracker configurado é GitHub Issues de moments342/AgriCycle-Calc. A classificação desta especificação é ready-for-agent: indica prontidão da especificação, não implementação entregue nem resultado científico validado.

