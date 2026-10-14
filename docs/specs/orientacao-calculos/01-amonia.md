<!-- orientacao-calculos-v1:01-amonia -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo registram a orientação original. Para o preenchimento corrente, prevalecem a [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), a [matriz de fatores](../../implementacao/matriz-fatores-personalizados.md) e a [nota comum](README.md#contrato-corrente-de-preenchimento--13102026): nenhuma citação é solicitada ou contada como pendência; fontes antigas e referências técnicas permanecem consultáveis, com ajuda `?` acessível.

pH e teor N da vinhaça usam referências aplicáveis ou ajustes selecionados em blocos ativos, preservando medidas ao desativar. Clima, composição não catalogada, N total distinto de TAN, densidade necessária, sazonalidade e confirmações agrícolas reais continuam conforme seus contratos. Não há pH regional presumido no percurso avulso. Escopos, fórmulas e dependências permanecem; ver entregas [#54](../../implementacao/issue-54.md), [#57](../../implementacao/issue-57.md) e [#64](../../implementacao/issue-64.md).

## What to build

Como Assistente técnico, quero saber se tenho os dados necessários para Amônia, identificar o que falta e ir ao campo certo, sem perder o preenchimento ou alterar o resultado calculado.

Entregar a primeira utilização completa do diagnóstico: rascunho salvo → consulta de requisitos de Amônia → navegação/correção → conclusão → prévia existente. Estabelecer o contrato HTTP de leitura e a apresentação reutilizável, aprofundando o módulo de Amônia dentro do Lote. A consulta proposta é GET /api/trabalho/ciclos/{id}/requisitos-calculo, com versões e diagnósticos estruturados. Os demais cálculos continuam funcionando; informar explicitamente quando sua orientação detalhada ainda não estiver coberta. O registro de motores e dependências existente permanece a fonte única.

#25, #26 e #44 são referências da funcionalidade e da experiência já entregues; não são novos trabalhos deste ticket.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Expor a leitura de requisitos de Amônia com versões de Ciclo/Revisão/schema/avaliação, aplicabilidade, suficiência dos dados, requisitos, origens, consumidores, dependências e destinos identificados por IDs estáveis; autorizar pelo escopo existente.
- [ ] Mostrar a consulta durante o preenchimento e na revisão final sem criar etapa obrigatória; distinguir dados suficientes de resultado calculado e cobertura detalhada ausente de não aplicabilidade.
- [ ] Inventariar todas as entradas efetivamente consumidas por Amônia: aplicações minerais, esterco e vinhaça, dose/unidade, composição, grupo/tipo, densidade condicional, clima explícito e pH com sua precedência; exibir fontes e defaults somente quando previstos.
- [ ] Reutilizar um único conjunto de regras de preenchimento/preparação no diagnóstico e na execução de Amônia; extrair a coordenação específica antes de ampliar a UI, mantendo o Lote como autoridade transacional e os motores numéricos intactos.
- [ ] Coletar todas as pendências determináveis de documentos incompletos ou inválidos sem erro 500, consulta com efeitos de escrita ou migração implícita; retornos para dados legados legíveis devem ser explícitos.
- [ ] Oferecer navegação até campo, aplicação, etapa, Talhão ou contexto correto com foco e retorno; preservar autosave, retomada e reconciliação e rejeitar diagnósticos de versões anteriores ou de outro Ciclo.
- [ ] Manter ausência, zero permitido e não ocorrência distintos, contexto congelado, equivalência territorial e consulta somente leitura sem ações de mutação; não inferir clima a partir da ecozona nem mudar bloqueios de conclusão.
- [ ] Comprovar por HTTP que consultas repetidas não criam tentativas/snapshots nem mudam versões e que as mesmas entradas normalizadas produzem os mesmos resultados de Amônia na conclusão e no recálculo, com oráculos independentes.
- [ ] Exercitar no navegador o percurso rascunho → diagnóstico → correção → conclusão → prévia, inclusive retomada, conflito/resposta atrasada, com/sem Talhões, distribuição quando aplicável, permissões e os três tamanhos de tela.
- [ ] Documentar o contrato reutilizável, a matriz completa de requisitos de Amônia e a cobertura incremental dos demais motores; executar testes/builds relevantes e revisão Standards/Spec com evidências honestas.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

None - can start immediately. Nenhum bloqueador aberto.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/27BxfE3Y/48-46-orientar-o-preenchimento-de-am%C3%B4nia-e-estabelecer-o-diagn%C3%B3stico-por-c%C3%A1lculo)
