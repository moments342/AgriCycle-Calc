<!-- orientacao-calculos-v1:02-nitrogenio -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo preservam a orientação original; as cláusulas de “massa fresca e fonte” e “fontes efetivamente exigidas” não são exigências atuais de citação. Prevalecem a [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), a [matriz](../../implementacao/matriz-fatores-personalizados.md) e a [nota comum](README.md#contrato-corrente-de-preenchimento--13102026).

Massa fresca, N total, bases e manejo continuam dados/declarações reais. Solo, precipitação, renovação e matéria seca usam a resolução efetiva entregue em [#55](../../implementacao/issue-55.md)/[#56](../../implementacao/issue-56.md), com seleção, backups preservados e dados necessários visíveis sem referência. Não inferir clima da ecozona nem manejo zero. Ajuda é consulta sem execução; N₂O conserva fornecedores Amônia/nitrato, a base anual e o método da ADR 0030, sem dependência de NO₂.

## What to build

Como Assistente técnico, quero entender quais dados de água, solo e nitrogênio faltam e quais resultados serão reaproveitados automaticamente entre os cálculos.

Ampliar a consulta comum para Lixiviação de nitrato, NO₂ e N₂O. Concentrar requisitos e preparação da família em módulos que compartilham aplicações, produção e contexto, mantendo os motores existentes e as diferenças entre eles. A tela deve mostrar campos manuais, referências herdadas e dados derivados separadamente. A ausência de execução de Amônia/Nitrato num rascunho completo é uma dependência a executar na conclusão, não uma solicitação de NH₃/NO₃ manual nem um bloqueio circular.

Preservar as decisões e os oráculos da #27 e as bases das composições da #42. Amônia → NO₂/N₂O e Lixiviação → N₂O; Lixiviação é independente do sucesso de Amônia.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Cobrir os três cálculos no contrato HTTP e na consulta de preenchimento, usando a estrutura da primeira entrega e o mesmo registro de dependências empregado pelo Lote e pela atualidade.
- [ ] Documentar e diagnosticar todas as entradas consumidas: base de produção em massa fresca e fonte, composição de N total, água/solo/raiz, N absorvido, matéria seca, resíduos, pastejo, queima e solo orgânico, com condições, unidades e fontes efetivamente exigidas.
- [ ] Distinguir N total de TAN; reutilizar as aplicações persistidas e as referências de chuva, argila e carbono do contexto congelado, preservando precedências, base anual, conversões territoriais e defaults existentes.
- [ ] Apresentar condições específicas, incluindo C/N quando há perda de carbono e tipo quando há área de solo orgânico; coletar pendências determináveis com navegação ao campo e sem transformar ausente em zero.
- [ ] Explicar Amônia → NO₂/N₂O e Lixiviação → N₂O com o escopo correspondente; distinguir dados do fornecedor incompletos, cálculo ainda não executado e resultado inválido/desatualizado, sem redigitação de NH₃ ou NO₃.
- [ ] Modularizar requisitos/preparação/execução da família dentro do Lote e reutilizar regras no diagnóstico; preservar a execução independente de Lixiviação quando Amônia falha, recálculo mínimo, projeções, versões e tentativas reais.
- [ ] Preservar conclusão de Ciclo, prontidão da Revisão, fontes, imutabilidade histórica, não publicação de subtotal territorial inválido e equivalência das entradas/saídas dos três motores; não criar uma dependência entre NO₂ e N₂O.
- [ ] Validar por HTTP casos completos, incompletos, condicionais e fornecedor com falha, consultas sem efeitos de cálculo e oráculos numéricos independentes; demonstrar no navegador correção guiada e preenchimento único com/sem Talhões nos três tamanhos.
- [ ] Atualizar a matriz integral da família e as evidências, rodar regressões de conclusão/recálculo e cadeia de nitrogênio, testes/builds pertinentes e revisão Standards/Spec.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

- #46 — Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo: https://github.com/moments342/AgriCycle-Calc/issues/46

As demais famílias não são bloqueadoras deste ticket. A dependência matemática entre motores já existentes permanece preservada.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/9yx70cMT/49-47-orientar-lixivia%C3%A7%C3%A3o-no%E2%82%82-e-n%E2%82%82o-com-dados-compartilhados-e-depend%C3%AAncias-expl%C3%ADcitas)
