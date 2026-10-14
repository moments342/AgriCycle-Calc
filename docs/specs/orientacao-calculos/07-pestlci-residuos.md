<!-- orientacao-calculos-v1:07-pestlci-residuos -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo preservam a orientação original. A [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), a [matriz](../../implementacao/matriz-fatores-personalizados.md) e a [nota comum](README.md#contrato-corrente-de-preenchimento--13102026) substituem a cobrança de citação, inclusive opcional; fontes antigas permanecem em consulta secundária.

A [entrega #63](../../implementacao/issue-63.md) conserva substância/CAS/modelo, vetores externos, seleção inicial/secundária, zero explícito, unidade/base e destinos regionais congelados. Não há override novo nem importação/integração PestLCI. Resíduos conservam nome livre, quantidade, natureza, destino, observação e identidade lógica de versão; esta não é bibliografia. As ADRs 0028/0029 e seus limites continuam, sem motor, Snapshot ou zero ambiental fictício para declarações sem projeção.

## What to build

Como Assistente técnico, quero saber quais resultados externos e declarações preciso informar e como entram na prévia, sem imaginar que o sistema gera distribuições PestLCI ou calcula um motor de resíduos.

Completar a orientação do catálogo com PestLCI manual e, em seção declarativa identificada, resíduos sólidos. Reutilizar os módulos de entrada existentes, separando requisitos de cadastro, projeção regional e declaração. A base comum deve comportar essa diferença sem inventar motor ou snapshot para resíduos. Preservar o executor efetivamente usado nos Ciclos e os resultados externos digitados pelo usuário.

Preservar #33, #34 e ADRs 0028/0029. Resíduos usam nome livre e natureza explícita; a decisão 0029 substitui a exigência anterior de catálogo/OUTRO. PestLCI é manual, sem importação de arquivo ou integração externa.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Expor PestLCI no diagnóstico de cálculos e resíduos numa seção declarativa claramente distinta, com requisitos, versões, fontes e navegação para aplicação/registro/declaração corretos.
- [ ] Orientar substância, fonte e vetores externos efetivamente exigidos; preservar unidade kg/ha, ausência versus zero, precedência inicial/secundária e dose apenas como metadado, sem multiplicá-la nas distribuições.
- [ ] Diagnosticar fatores regionais de destino ausentes/inválidos e suas origens congeladas; preservar repartição O/P/Q e tolerância aprovadas, sem somar vetores nem publicar projeção parcial inválida.
- [ ] Manter o executor manual de Ciclos e modularizar seus requisitos/preparação/projeção reutilizados pela consulta, sem substituí-lo silenciosamente pelo motor legado de cadastro isolado.
- [ ] Orientar resíduos com nome livre, quantidade positiva em kg/ha, natureza, destino e observação opcional; diferenciar aplicado ao solo de gerado para destino, sem catálogo obrigatório, categoria especial Outro ou novo fator/motor.
- [ ] Preservar projeção direta DECLARADA sem snapshot de motor para resíduos aplicados ao solo; gerados para destino permanecem sem projeção e sem zero ambiental, com identidade individual e limites do perfil legado explícitos.
- [ ] Preservar regras atuais de conclusão e contribuição mínima da Revisão, histórico, permissões, dados compartilhados, autosave e retomada; documentar cobertura final dos doze cálculos e declarações sem promover módulo ainda pendente a entregue.
- [ ] Validar por HTTP consultas sem efeitos, precedências, fatores, limites de resíduos e oráculos independentes de projeção; demonstrar no navegador correção guiada, consulta da prévia e três tamanhos de tela.
- [ ] Documentar a matriz integral de requisitos externos/declarativos e as evidências, executar testes/builds/regressões pertinentes e revisão Standards/Spec, sem certificar PDF/ICV ou o MVP inteiro.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

- #46 — Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo: https://github.com/moments342/AgriCycle-Calc/issues/46

As demais famílias não são bloqueadoras deste ticket. A dependência matemática entre motores já existentes permanece preservada.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/LPe9zZdi/54-52-orientar-resultados-externos-pestlci-e-declara%C3%A7%C3%B5es-de-res%C3%ADduos-no-ciclo)
