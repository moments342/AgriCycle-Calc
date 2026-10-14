<!-- orientacao-calculos-v1:04-queima -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo preservam a orientação original. A [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), a [matriz](../../implementacao/matriz-fatores-personalizados.md) e a [nota comum](README.md#contrato-corrente-de-preenchimento--13102026) retiram a citação dos requisitos; a ocorrência agrícola continua registrada uma vez, com área, massa seca, tipo de resíduo, categoria e cobertura territorial reais.

A [entrega #61](../../implementacao/issue-61.md) conserva Não ocorreu explícito, a exigência de área positiva para ocorrência Informada, referências existentes e fontes históricas consultáveis. Não foi criado controle para editar fatores de queima. Ajuda não altera a ocorrência; identidades, bases temporais, recortes e consumidores continuam, incluindo a distinção entre NOx de biomassa e NO₂.

## What to build

Como Assistente técnico, quero declarar corretamente se houve queima, saber quais dados faltam em cada recorte e entender os cálculos afetados pela mesma ocorrência.

Adicionar diagnóstico detalhado de Biomassa queimada ao percurso e à consulta comum. Reutilizar a ocorrência agrícola já persistida e seus consumidores atuais. Modularizar requisitos/preparação/execução da queima sem recriar seu cadastro nos formulários de nitrogênio. Explicar os limites das composições de NOx/NO₂ e N₂O quando consultados, preservando o resultado canônico e o diagnóstico histórico.

Preservar #29 e #42: distinção NOx como NO versus NO₂, ocorrência única, cobertura territorial, bases de massa/área e reconciliação de N₂O apenas no calendário admitido.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Cobrir Biomassa queimada por HTTP e interface, distinguindo ocorrência não declarada, não ocorrência explícita, dados incompletos e dados suficientes, com motivo e destinos de preenchimento.
- [ ] Inventariar e orientar área efetivamente queimada, quantidade/base de massa seca, fator de combustão, tipo de resíduo e fontes conforme o contrato; apresentar obrigatoriedade condicional sem inserir defaults novos.
- [ ] Identificar pendências por Talhão e exigir a cobertura já prevista; preservar exclusividade entre consolidado/distribuído, limites de área e ausência distinta de não ocorrência, sem rateio automático.
- [ ] Reutilizar uma única ocorrência nos consumidores de nitrogênio e nas composições existentes; mostrar consumidores sem pedir novamente área, massa ou tipo de resíduo e sem duplicar contribuições.
- [ ] Explicar as bases dos resultados e limites de reconciliação quando aplicáveis: NOx/NO₂ e N₂O anual versus por ocorrência, sem mudar a conversão aprovada, anualizar por dias ou publicar composição parcial.
- [ ] Extrair primeiro a coordenação específica necessária e concentrar requisitos/preparação/execução no módulo de queima, mantendo Lote, assinaturas de atualidade, recálculo e snapshots históricos.
- [ ] Preservar os números do motor, distinção entre dados suficientes e resultado atual, regras de conclusão e comportamento de falha por recorte, inclusive os consumidores já existentes mesmo sem seu diagnóstico detalhado migrado.
- [ ] Validar por HTTP diagnóstico sem cálculo e oráculos independentes de queima/composições, não ocorrência, dados condicionais e falha territorial; demonstrar no navegador correção guiada e retomada com/sem Talhões nos três tamanhos.
- [ ] Documentar todos os requisitos/consumidores da ocorrência e evidências, executar testes/builds e regressões pertinentes de conclusão/recálculo/composições e revisão Standards/Spec.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

- #46 — Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo: https://github.com/moments342/AgriCycle-Calc/issues/46

As demais famílias não são bloqueadoras deste ticket. A dependência matemática entre motores já existentes permanece preservada.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/B70GAGOJ/51-49-orientar-queima-de-biomassa-e-reutilizar-sua-ocorr%C3%AAncia-nos-c%C3%A1lculos-consumidores)
