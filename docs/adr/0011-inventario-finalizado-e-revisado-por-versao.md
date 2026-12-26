# Inventario finalizado e revisado por versao

> A [ADR 0031](0031-calculo-automatico-em-revisao-editavel.md) substitui os passos manuais de conclusão, reabertura e recálculo dos ciclos. A finalização continua manual no inventário.

Um Inventario finalizado nao pode ser editado diretamente. Quando uma correcao for necessaria, a acao Corrigir inventario cria uma nova Revisao completa em estado de rascunho, sempre baseada na Revisao oficial finalizada mais recente; versoes historicas permanecem consultaveis, mas nao podem originar ramos alternativos. Cada Ciclo copiado possui identidade propria, preserva a referencia ao Ciclo de origem e inicia em `RASCUNHO` com seus documentos agricolas, areas, distribuicoes e demais referencias, sem herdar resultados atuais nem snapshots.

Criar um Inventario cria automaticamente sua Revisao numero um em `RASCUNHO`. A numeracao e crescente e nunca reutilizada: descartar uma Revisao preserva seu numero, e a proxima Revisao recebe o seguinte.

A versao anterior permanece imutavel e conserva seus resultados consolidados, snapshots e exportacoes emitidas. O Inventario mantem separadamente o ponteiro para a Revisao oficial e para sua unica Revisao rascunho ativa. Resultados e exportacoes finais continuam usando a oficial, enquanto o rascunho produz apenas previas identificadas; antes da primeira finalizacao, nao existe versao oficial. Depois que os Ciclos do rascunho forem novamente concluidos e calculados, a finalizacao troca atomicamente o ponteiro oficial sem apagar o historico anterior.

Uma Revisao persiste somente como `RASCUNHO`, `FINALIZADA` ou `DESCARTADA`, e um Ciclo como `RASCUNHO`, `CONCLUIDO` ou `DESCARTADO`. Prontidao para finalizar, pendencias e desatualizacao de resultados sao condicoes derivadas. Arquivar um Inventario, descartar uma Revisao em rascunho ou descartar um Ciclo e uma operacao logica e recuperavel; nenhum registro e removido fisicamente depois do primeiro salvamento, e Revisoes finalizadas, resultados e snapshots permanecem imutaveis. Um Ciclo concluido deve ser reaberto antes de ser descartado; Ciclos descartados nao participam da finalizacao nem disparam calculos e podem ser restaurados enquanto a Revisao estiver em rascunho.

Dentro de uma Revisao em rascunho, editar um Ciclo concluido exige a acao explicita Reabrir ciclo. A reabertura devolve o Ciclo a `RASCUNHO` e torna seus resultados atuais desatualizados sem apagar os snapshots que os produziram.

Finalizar uma Revisao e uma acao atomica e idempotente que exige ao menos um Ciclo ativo, todos os Ciclos ativos concluidos, contribuicoes validas e resultados atuais de todos os motores aplicaveis, sem resultado pendente, desatualizado ou com erro. Ciclos descartados sao ignorados por essa verificacao. A finalizacao torna a Revisao imutavel e nao recalcula motores.

Uma Revisao descartada pode voltar a `RASCUNHO` somente se o Inventario nao possuir outro rascunho ativo. A restauracao preserva o numero e todo o conteudo da Revisao descartada.

Cada Ciclo possui UUID proprio e numero sequencial imutavel dentro da Revisao, sem reutilizar numeros descartados. O nome e opcional; na ausencia dele, a apresentacao deriva um rotulo da cultura e do periodo. Ao copiar uma Revisao, cada Ciclo recebe novo UUID, preserva o numero de exibicao quando possivel e mantem a referencia ao Ciclo de origem.
