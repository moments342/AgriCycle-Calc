<!-- orientacao-calculos-v1:05-fosforo-metais -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo preservam a orientação original, inclusive seu cenário bibliográfico. Para requisitos atuais, a [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), a [matriz](../../implementacao/matriz-fatores-personalizados.md) e a [nota comum](README.md#contrato-corrente-de-preenchimento--13102026) substituem citação e confirmação regional adicional; nenhuma ausência de fonte textual oculta medida ou cria pendência.

A [entrega #58](../../implementacao/issue-58.md) usa medição ativa de erosão, inclusive zero, antes da estimativa com fatores efetivos; referências regionais/metodológicas válidas são automáticas. A [entrega #59](../../implementacao/issue-59.md) mantém Cd, Cu, Pb, Cr, Hg e As e bases analíticas como dados necessários sem catálogo universal. Matéria seca do produto aplicado e da colheita são distintas; densidade e confirmação anual continuam exigidas quando consumidas. Fonte antiga, pesquisa e limites científicos permanecem; retirar citação não certifica equivalência analítica/territorial nem torna Fósforo fornecedor de Metais.

## What to build

Como Assistente técnico, quero saber quais dados de erosão e teores faltam, suas unidades e fontes, sem preencher o mesmo contexto duas vezes nem confundir ausência com teor zero.

Cobrir Fósforo na água e Metais pesados na consulta comum, ligando seus requisitos às seções de erosão, aplicações, contexto e colheita. Manter erosão como contexto compartilhado, com preparação especializada e critérios próprios de cada cálculo. A orientação deve explicar a origem e a base dos dados, sem transformar o cenário bibliográfico existente em catálogo universal.

A #30 define o cenário e os limites de Cd, Cu, Pb, Cr, Hg e As, com fontes e memória independente; não ampliar sua validade analítica ou territorial nesta refatoração.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Expor os dois cálculos no diagnóstico HTTP e na interface com requisitos, unidades/bases, fontes, condições, versões e destinos corretos de navegação.
- [ ] Orientar os modos de erosão já suportados, inclusive estimativa/fonte manual quando aplicável, reutilizando o contexto compartilhado sem duplicar entrada ou exigir o cálculo de fósforo como fornecedor artificial de metais.
- [ ] Inventariar todos os campos de fósforo e dos seis metais nas aplicações e na retirada pela cultura, incluindo quantidade, concentração, base seca/fresca, matéria seca, unidades, fontes e dependências condicionais.
- [ ] Mostrar precedência de referências/manuais e limitações de solo/base analítica existentes; manter vazio/na distinto de zero, não preencher metais ausentes por aproximação e não criar catálogo novo.
- [ ] Permitir ir ao insumo, colheita, campo de erosão ou Talhão correto e voltar à consulta preservando autosave/retomada; explicar os consumidores do contexto compartilhado.
- [ ] Modularizar requisitos/preparação/execução preservando adaptadores e a coordenação do Lote, independência entre cálculos, versões, recálculo mínimo e rejeição de subtotal territorial inválido.
- [ ] Preservar fórmulas, unidades anuais, projeções de todos os metais/compartimentos, critérios de conclusão, permissões e histórico; dados suficientes não certificam equivalência científica das fontes.
- [ ] Verificar por HTTP diagnóstico sem efeitos, casos condicionais/ausentes/zero/inválidos e os oráculos independentes da #30; demonstrar no navegador correção guiada com/sem Talhões e nos três tamanhos.
- [ ] Documentar a matriz integral, as limitações das fontes e as evidências, executar testes/builds/regressões pertinentes e revisão Standards/Spec.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

- #46 — Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo: https://github.com/moments342/AgriCycle-Calc/issues/46

As demais famílias não são bloqueadoras deste ticket. A dependência matemática entre motores já existentes permanece preservada.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/lCiyqwym/52-50-orientar-f%C3%B3sforo-e-metais-com-eros%C3%A3o-compartilhada-unidades-e-fontes-expl%C3%ADcitas)
