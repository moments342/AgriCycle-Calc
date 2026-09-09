# Inventario e montado progressivamente

O fluxo do Inventario nao exige que o usuario configure antecipadamente todos os talhoes, ciclos e culturas antes de preencher os dados. Depois das escolhas iniciais de periodo e modo territorial, o usuario cria e detalha o primeiro recorte e continua passo a passo, adicionando os demais conforme necessario.

Uma visao geral do Inventario deve ser atualizada automaticamente com os recortes ja cadastrados. Ela funciona como orientacao, retomada e acesso a correcoes, mas nao como uma barreira obrigatoria nem como um ponto ao qual o usuario precise retornar para prosseguir.

Cada Ciclo produtivo e preenchido do inicio ao fim antes da passagem ao proximo. O usuario permanece no contexto do ciclo para informar caracterizacao, producao, insumos e dados especificos do manejo, em vez de preencher uma mesma etapa para todos os ciclos e alternar repetidamente entre eles. O contexto ambiental regional nao faz parte desse preenchimento repetitivo.

Um Ciclo produtivo pode ser criado vazio e imediatamente preservado como rascunho. Cultura, datas, area e producao tornam-se obrigatorias somente na acao explicita de conclusao.

Ao concluir um Ciclo produtivo, o fluxo oferece diretamente as proximas acoes pertinentes: adicionar outro Ciclo, revisar sua distribuicao territorial quando aplicavel ou encerrar o cadastro. Talhao nao e unidade de conclusao nem dono do Ciclo. O resumo geral permanece acessivel, mas nao e uma passagem obrigatoria.

Durante o percurso, o Ciclo produtivo e salvo automaticamente como rascunho, mesmo quando estiver incompleto ou contiver inconsistencias semanticas. As pendencias acompanham o rascunho, mas nao provocam calculo nem impedem sua preservacao. Ao reabrir o Inventario, o usuario pode retomar diretamente o ciclo e a subsecao em que parou. A visao geral deriva ciclos ainda nao criados, em preenchimento e concluidos para orientacao, sem transformar essas apresentacoes em estados persistidos nem reintroduzir uma etapa separada de qualidade dos dados.

O estado concluido exige que todos os campos obrigatorios estejam preenchidos e que o usuario acione Concluir ciclo. Cultura, datas contidas no Inventario, area cultivada maior que zero, producao maior que zero e pelo menos uma contribuicao ambiental calculavel ou declarada sao obrigatorios em todos os Ciclos; producao zero nunca permite conclusao, mesmo com justificativa. Quando houver uma pendencia obrigatoria, o fluxo leva diretamente ao primeiro campo faltante; campos opcionais nao bloqueiam a conclusao.
