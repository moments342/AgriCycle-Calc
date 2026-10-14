<!-- orientacao-calculos-v1:06-operacoes -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo preservam a orientação original. A [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), a [matriz](../../implementacao/matriz-fatores-personalizados.md) e a [nota comum](README.md#contrato-corrente-de-preenchimento--13102026) retiram citações de inputs, requisitos, contadores e resumos, mantendo fontes históricas em consulta secundária.

A [entrega #62](../../implementacao/issue-62.md) conserva consumo/unidade, combustível, fração de biodiesel, Tier e alocação; L/h exige rendimento. O texto histórico “horas/potência quando exigidas” não autoriza novos campos: o caminho implementado usa consumo/rendimento, sem potência ou horas separadas. Somente substituições de dias já admitidas recebem personalização por cultura da alocação avançada. Referências de emissão/densidade, método Diesel BX, bases e contribuições permanecem; ajuda e backups inativos não alteram resultados.

## What to build

Como Assistente técnico, quero saber quais dados são necessários para o modo de operações escolhido e como a alocação interfere no resultado, sem repetir consumo nem misturar métodos.

Integrar Operações agrícolas ao diagnóstico comum e à edição existente. Organizar as regras de preparo e execução conforme modo resumido/detalhado, Tier e alocação realmente suportados, preservando os campos já preenchidos ao orientar mudanças. A interface deve explicar unidade, fonte, opções incompatíveis e consumidores, sem introduzir novos métodos de cálculo.

Preservar #31 e ADR 0027: resultados de Diesel (BX) por Tier, fração de biodiesel, alocação e normalização; volume legado é diagnóstico, nunca uma terceira contribuição.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Disponibilizar diagnóstico HTTP e orientação no formulário para modo resumido/detalhado, Tier e alocação existentes, com versões, requisitos condicionais e origens.
- [ ] Inventariar consumo/unidade, combustível, fração de biodiesel, horas/potência quando exigidas, produtividade e fontes; mostrar só as exigências do caminho escolhido sem apagar campos preenchidos silenciosamente.
- [ ] Distinguir alocação manual e avançada, indicando fator, cultura alvo, sistema de culturas, período/anos e demais dados aplicáveis, com navegação ao local correto.
- [ ] Preservar exclusividade de alternativas e comportamento de troca já previsto, sem duplicar consumo entre modos nem inferir alocação ou fator por ausência de informação.
- [ ] Concentrar requisitos/preparação/execução de operações em módulo especializado, reutilizando regras no diagnóstico e mantendo Lote, snapshots, versões e recálculo como autoridades existentes.
- [ ] Manter números, unidades e projeções Diesel (BX) aprovadas: distinção Tier 2/Tier 3, alocação uma vez, normalização por produto e volume legado exclusivamente diagnóstico.
- [ ] Preservar falta/zero permitido/não ocorrência, campos condicionais, regras de conclusão, permissões, histórico e diagnóstico sem efeitos de cálculo; não inventar distribuição territorial não suportada.
- [ ] Comprovar por HTTP os ramos suportados e oráculos independentes da #31; demonstrar no navegador diagnóstico → correção → conclusão, troca de modos conforme contrato, retomada e três tamanhos de tela.
- [ ] Atualizar matriz de requisitos e exemplos por modo/Tier/alocação, executar testes/builds/regressões pertinentes e revisão Standards/Spec e registrar evidências.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

- #46 — Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo: https://github.com/moments342/AgriCycle-Calc/issues/46

As demais famílias não são bloqueadoras deste ticket. A dependência matemática entre motores já existentes permanece preservada.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/uz2SRDGb/53-51-orientar-opera%C3%A7%C3%B5es-e-combust%C3%ADveis-por-modo-tier-e-aloca%C3%A7%C3%A3o)
