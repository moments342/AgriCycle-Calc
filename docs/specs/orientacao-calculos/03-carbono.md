<!-- orientacao-calculos-v1:03-carbono -->

## Contextualização do preenchimento — 13/10/2026

O corpo e os critérios abaixo registram a orientação original. “Entrada manual exige fonte”, “fonte exigida” e o requisito bibliográfico de LUC foram substituídos pela [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md), pela [matriz](../../implementacao/matriz-fatores-personalizados.md) e pela [nota comum](README.md#contrato-corrente-de-preenchimento--13102026), sem reescrever evidências anteriores.

Produção conserva massa fresca explícita, matéria seca do catálogo ou dado necessário e carbono metodológico, com ajustes ativos/selecionados conforme [#56](../../implementacao/issue-56.md). CO₂ conserva as classificações reais das aplicações ([#57](../../implementacao/issue-57.md)). LUC continua uma taxa externa sem catálogo ou default: positivo exige período, produto e geografia; zero explícito dispensa esses metadados ([#60](../../implementacao/issue-60.md)). Citações históricas ficam em consulta secundária; base anual, unidade, direção e independência dos três resultados permanecem.

## What to build

Como Assistente técnico, quero distinguir dados já disponíveis da produção, dados dos insumos e referências externas necessárias para cada cálculo de carbono.

Cobrir Carbon Uptake, CO₂ fóssil e LUC/BRLUC no diagnóstico comum e nas seções de preenchimento existentes. Organizar internamente requisitos e preparação por responsabilidade, compartilhando produção e aplicações sem misturar os três resultados. A consulta deve indicar quando a referência congelada resolve o campo, quando uma entrada manual exige fonte e quando a taxa de uso da terra deve ser obtida externamente.

A #28 e o contexto congelado já definem os motores e as fontes. Este trabalho melhora orientação e organização, sem gerar taxas BRLUC, trocar fatores ou redesenhar o histórico da #45.

### Contrato comum obrigatório

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

O Assistente continua preenchendo dados agrícolas uma vez, no percurso aprovado do Ciclo. A consulta “Cálculos deste Ciclo” orienta sem virar etapa obrigatória. Cada requisito informa finalidade, unidade/base, condição, origem, consumidores e destino para preenchimento; referências válidas já congeladas não exigem redigitação.

O diagnóstico é uma leitura HTTP autorizada do Documento salvo, identificada pelas versões do Ciclo, Revisão, schema e avaliação. Não executa fórmulas nem produz lote, snapshot, contribuição, auditoria de cálculo ou atualização de versões. A UI espera autosave confirmado, rejeita respostas atrasadas e identifica edição não salva/conflito. A navegação usa IDs estáveis, preserva retomada e foca o campo correto.

Aplicabilidade, suficiência de dados e situação do resultado são eixos distintos. “Dados suficientes; será calculado ao concluir” não significa resultado atual. Ausência não vira zero/não ocorrência/não aplicabilidade; defaults somente quando já previstos. Coletar as pendências determináveis sem parar na primeira. Reutilizar no diagnóstico e na preparação as mesmas regras; manter guardas matemáticas no motor e a validação autoritativa na conclusão.

O Lote continua coordenando a transação, permissões, idempotência, versões, atualidade, snapshots e recálculo mínimo. Módulos especializados retornam avaliações/tentativas e não persistem isoladamente. Preservar fórmulas, unidades, fatores, arredondamentos, projeções, assinaturas de atualidade e contextos congelados em refatoração equivalente. Uma falha não apaga resultados independentes; recorte obrigatório inválido não publica subtotal.

Rascunho incompleto continua salvável. Pendência de motor não se torna um novo bloqueio agrícola de conclusão; preservar os critérios atuais do Ciclo e da prontidão/finalização da Revisão. Histórico, Revisões oficiais e Cálculos anteriores não são reinterpretados com requisitos novos. Cobertura detalhada ainda não entregue deve ser explícita, nunca “Não aplicável”.

Dentro desta entrega, caracterizar os caminhos públicos e realizar a extração interna necessária antes de ampliar o comportamento. Não criar uma refatoração global, catálogo paralelo de motores ou segunda coordenação de autosave. Migração de persistência só se indispensável, aditiva, versionada e sem reescrever dados históricos.

## Acceptance criteria

- [ ] Disponibilizar requisitos acionáveis dos três cálculos por HTTP e interface, com cobertura, aplicabilidade, suficiência, origens, versões e navegação no contrato comum.
- [ ] Guiar produção, base em massa fresca, matéria seca e fração de carbono conforme as condições reais; mostrar referência da cultura, padrão permitido ou valor manual e a fonte exigida sem solicitar dados derivados novamente.
- [ ] Relacionar as aplicações agrícolas ao CO₂ fóssil, com quantidade, tipo/composição e unidade requeridos, distinguindo aplicações ausentes, declaradas não ocorridas e informadas com erro.
- [ ] Explicar que LUC/BRLUC recebe taxa externa e exigir, nas condições já previstas, fonte, período, produto e geografia; preservar a unidade anual e não inferir taxa pela região ou pelos dias do Ciclo.
- [ ] Manter um único local de edição para produção e aplicações; vincular cada campo aos consumidores e permitir correção e retorno preservando autosave/retomada e dados condicionais já preenchidos.
- [ ] Concentrar requisitos e preparação nos módulos de carbono e reutilizá-los no diagnóstico/execução, conservando a coordenação transacional do Lote, versões e independência dos três cálculos.
- [ ] Preservar sinais, fatores, arredondamentos, normalizações por área/produto, recortes territoriais, não aplicabilidade comprovada, critérios de conclusão e histórico imutável, sem contribuição parcial inválida.
- [ ] Verificar por HTTP diagnóstico sem efeitos e equivalência numérica com oráculos independentes, incluindo referência/manual, ausência/zero/inválido e recálculo; demonstrar a correção guiada no navegador com/sem Talhões e nos três tamanhos.
- [ ] Documentar a matriz completa dos três cálculos e suas condições, executar testes/builds pertinentes e revisão Standards/Spec e registrar evidências e limitações.

### Verificação e limites

Validar pela interface pública HTTP e pelo navegador real; usar oráculos numéricos independentes e expectativas literais, além de comparar entradas normalizadas e resultados antes/depois. Cobrir com/sem Talhões e modos permitidos, fontes herdadas/manuais, vazio/zero/inválido, condições, permissões, concorrência e histórico nos caminhos afetados. Verificar 1440×1000, 768×1024 e tarefas essenciais em 390×844, teclado, foco e rótulos; executar testes relevantes e builds e registrar limitações, distinguindo H2 de PostgreSQL nativo.

Entregar matriz dos campos consumidos (condição, unidade/base, origem/precedência, consumidores, destino e casos de teste) e evidências da entrega. Este ticket planeja implementação local futura; publicação de código, encerramento de tickets e sincronização de entrega exigem autorização correspondente. Não amplia o escopo de PDF/ICV, auditoria administrativa ou certificação do MVP (#38–#41).

## Blocked by

- #46 — Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo: https://github.com/moments342/AgriCycle-Calc/issues/46

As demais famílias não são bloqueadoras deste ticket. A dependência matemática entre motores já existentes permanece preservada.


## Acompanhamento

- [Cartão no Trello](https://trello.com/c/JDV01Zas/50-48-orientar-os-c%C3%A1lculos-de-carbono-com-produ%C3%A7%C3%A3o-insumos-e-taxa-luc-rastre%C3%A1veis)
