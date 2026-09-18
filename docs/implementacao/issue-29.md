# Issue #29: registro único de queima e emissões de biomassa

Atualização: a [entrega da #42](./issue-42.md) complementa este registro histórico com a convenção dos fatores, a base por hectare de D54 e as projeções reconciliadas. As pendências descritas abaixo correspondem ao estado no encerramento da #29; os Snapshots v1 continuam preservados.

Especificação: [issue #29](https://github.com/moments342/AgriCycle-Calc/issues/29), consultada em 17/09/2026. A dependência #25 está fechada. Base de implementação e revisão: `942202dac3132d11c57d3b7158b579a830099aca`, branch `main`.

## Escopo

Registrar a queima uma única vez no Documento agrícola do Ciclo e reutilizar sua área e tipo nos cálculos de resíduos de Nitrate Leaching e N₂O, além de calcular as emissões de Biomassa. A entrega inclui preenchimento, retomada, conclusão, proveniência e contribuições por substância e compartimento. NOx da biomassa permanece distinto de NO₂ da fertilização.

O escopo inicial da issue era implementação e verificação local, com commit na branch atual pela skill `implement`. Em 17/09/2026, após examinar a pendência metodológica, o usuário autorizou sua transferência para uma issue derivada, a publicação na `main`, o encerramento da #29 e a atualização do Trello. Essa autorização não inclui implantação.

## Fontes do contrato

- [Queima de biomassa e fórmulas rastreadas](../pesquisa-planilha/Emissão%20de%20Biomassa%20queimando/Biomassa%20queimada.md).
- [ADR 0023: contribuições canônicas](../adr/0023-resultados-derivam-de-contribuicoes-canonicas-versionadas.md).
- [ADR 0024: NOx e NO₂](../adr/0024-nox-de-biomassa-permanece-distinto-de-no2.md).
- [Contrato de prévia e resultados](../specs/contrato-previa-consolidacao-recalculo-issue-17.md).

## Oráculo numérico independente

Caso de regressão: Ciclo de 2 ha e 6 t; queima em 0,5 ha; 1.000 kg de matéria seca disponível por hectare; resíduos de milho com fator de combustão 0,8; categoria de fatores de emissão de resíduos agrícolas. A massa efetivamente queimada é 400 kg. Os fatores publicados na pesquisa são 92 g CO/kg, 2,7 g CH₄/kg, 0,07 g N₂O/kg e 2,5 g NOx/kg.

| Fluxo | Quantidade esperada | Compartimento |
| --- | ---: | --- |
| CO₂ biogênico | 0 kg | Ar |
| CO | 36,8 kg | Ar |
| CH₄ | 1,08 kg | Ar |
| N₂O de biomassa | 0,028 kg | Ar |
| NOx de biomassa | 1 kg | Ar |

O zero de CO₂ biogênico preserva a fórmula ativa do motor. Os números esperados dos testes são literais derivados deste exemplo documental; não são gerados chamando a implementação testada.

## Registro e compatibilidade

O schema 6 acrescenta `queima` ao Documento agrícola. A fonte é `CONSOLIDADA` com uma ocorrência, ou `DISTRIBUIDA` com uma ocorrência para cada Talhão participante. Cada ocorrência preserva identidade, declaração, área em ha, massa seca disponível em kg/ha, tipo de resíduo, categoria dos fatores de emissão e fonte. Os dois modos não mantêm representações concorrentes.

A UI apresenta a seção **Queima de biomassa** e permite retomar diretamente seu preenchimento. Os campos antigos de área e resíduo deixam de ser editados no formulário de contexto ambiental. Documentos antigos mantêm leitura e histórico; o usuário migra explicitamente seu registro anterior para o novo bloco. A migração reaproveita área, tipo reconhecido e fontes, deixando massa e categoria pendentes. Ausência explícita não equivale a valor vazio.

O armazenamento utiliza o JSON versionado de `documentos_ciclo`. A passagem para schema 6 usa o comando de salvamento existente, suas verificações de acesso e versão, idempotência e auditoria de migração. Nenhuma migração SQL reescreve documentos concluídos ou snapshots históricos.

Referências de queima em rascunhos também impedem excluir o Talhão relacionado, mesmo fora do contexto congelado. A área queimada é confrontada com a área ocupada no Ciclo, não com toda a área cadastral do Talhão.

Queima distribuída pode ser calculada com produção consolidada: o total real de produção aparece na origem do Ciclo, sem inventar parcelas para os Talhões. Já Nitrate Leaching bloqueia a combinação de queima distribuída com aplicações consolidadas antes de chamar o motor; N₂O permanece bloqueado pela dependência. O usuário precisa informar fontes de escopos compatíveis, sem rateio automático. Erros em um recorte obrigatório impedem publicar uma contribuição parcial do motor afetado.

As novas versões de rastreabilidade são `mvp-queima-v1` para o grafo, `ciclo-nitrogenio-v2` para a adaptação de Nitrogênio e `ciclo-queima-fluxo-v1` para o mapeamento canônico da Biomassa. As fórmulas dos motores existentes não foram modificadas.

## Composições legadas e limites da fonte

A leitura direta do workbook `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx` confirmou o SHA-256 registrado no ADR 0024: `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. Foram inspecionadas as fórmulas e suas células de unidade, sem alterar ou recalcular a planilha:

| Saída legada | Fórmula da fonte | Unidades e bases preservadas |
| --- | --- | --- |
| `BR - LCI!D798` | `BR - Calc!D54 + BR - Calc!G216` | `E54` declara kg NO₂/ha; `H216` declara kg de NOx. |
| `BR - LCI!D797` | `BR - Calc!E96 + BR - Calc!E153 + BR - Calc!G215` | N₂O direto e indireto anual; N₂O da queima por evento. |

Por isso, a projeção de D798 usa `emissaoNo2KgHa`, sem substituir D54 pelo total multiplicado pela área. A API preserva cada `quantidadeFonte`, unidade, espécie, base temporal e Snapshot de origem. A soma aritmética é exposta apenas como `somaNumericaLegada`, acompanhada de `PENDENTE_UNIDADE_FONTE` ou `PENDENTE_TEMPORALIDADE_FONTE`. Não existe uma `quantidadeComposta` ambiental homogênea nem uma contribuição adicional para essas somas.

O valor de N₂O direto + indireto mantém o total técnico do motor, que soma antes do arredondamento final; os componentes internos continuam rastreáveis. Nos resultados distribuídos, a soma dos resultados arredondados de cada Talhão pode diferir na sexta casa da execução consolidada. A regressão usa os valores correspondentes a cada execução, sem alterar fórmulas dos motores.

O caso territorial reutiliza o exemplo documental da issue #27 com dois recortes de 1 ha: NO₂ de 2,743533 kg/ha (5,487066 kg no Ciclo), NOx da queima de 1 kg e soma técnica D798 de 3,743533. N₂O anual dos dois recortes totaliza 8,188784 kg; somado numericamente a 0,028 kg por evento de biomassa, D797 resulta em 8,216784. A execução consolidada de N₂O do exemplo anterior preserva 8,188783 kg, devido ao arredondamento em fronteiras diferentes.

A UI mostra as parcelas, a soma técnica e a pendência de compatibilidade. A validação dessas somas como agregados ambientais permanece impedida pela incompatibilidade de unidade/base da fonte, conforme o limite da issue. Resolver essa interpretação exige uma decisão metodológica explícita; o código não inventa conversão ou rateio temporal. Isso não impede os cinco fluxos canônicos de Biomassa, separados por espécie, em kg e por evento.

## Desdobramento e publicação autorizados

A pendência foi transferida para [#42 — Validar unidades e período das composições legadas de NO₂/NOx e N₂O](https://github.com/moments342/AgriCycle-Calc/issues/42), subissue nativa da #29 e dependência do aceite integrado #41. O [cartão de acompanhamento](https://trello.com/c/oNU6DUzR) está em **A Fazer**: a investigação pode começar com as fontes disponíveis.

O encerramento da #29 cobre a entrega funcional e a regressão das projeções diagnósticas, sem declarar validada a composição ambiental homogênea de D797/D798. A #42 deve conferir a cadeia de unidades de D54, distinguir possível erro de rótulo de falta de normalização e definir a correspondência entre bases anuais e eventos de queima. Somar N₂O anual e de evento pode ser válido quando período e escopo forem explicitamente compatíveis. Eventuais ajustes de projeção, API, UI e testes pertencem ao desdobramento.

Implementação: `572aebf8717cab19315ecdcb47bf1d4a0dbebe5f`. O commit de documentação deste desdobramento acompanha sua publicação na `main`. O [cartão original da #29](https://trello.com/c/c8Si4Qzf) registra a conclusão com vínculo à pendência aberta. O Wayfinder #13 e o aceite integrado #41 permanecem abertos.

## Estado da verificação

Resultados observados em 17/09/2026:

| Verificação | Resultado |
| --- | --- |
| Backend completo, `mvn test` | 274 testes, nenhuma falha ou erro. |
| Aceitação HTTP da issue, `mvn -Dtest=Issue29QueimaAcceptanceIntegrationTest test` | 20 testes aprovados, incluídos na suíte completa. |
| Mesma aceitação HTTP em PostgreSQL 18.4 isolado | 20 testes aprovados; Flyway e persistência reais. |
| Frontend completo, `npm run test -- --run` | 95 testes em 21 arquivos aprovados. |
| Resultados após os ajustes de revisão | 8 testes aprovados. |
| Typecheck e produção, `npm run build` | Aprovados. |
| Navegador completo, `npm run test:e2e` | 90 testes aprovados: desktop 1440 px, tablet 768 px e celular 390 px. |
| Queima e Nitrogênio após as correções finais, `npm run test:e2e -- tests/queima-ciclo.spec.ts tests/nitrogenio-ciclo.spec.ts` | 15 testes aprovados nas mesmas três resoluções. |

As regressões HTTP verificam números independentes, área ocupada, ausência explícita, dados incompletos, escopos mistos, não publicação de subtotais inválidos, isolamento de acesso, somente leitura, versão, idempotência, auditoria e proteção de referências históricas. O teste de exclusão demonstrou `200` indevido antes da correção e `409` depois. O teste de escopos sobrepostos demonstrou o Snapshot parcial anterior e sua ausência após a correção.

O navegador exercitou registro, salvamento, retomada, conclusão, origem, migração explícita do documento antigo e preenchimento por Talhão. Capturas foram inspecionadas nas três resoluções, sem transbordamento horizontal. A rodada completa foi seguida de nova verificação dos fluxos de queima e Nitrogênio após as correções finais da revisão.

As evidências locais estão em `.scratch/issue29-backend-final.log`, `.scratch/issue29-postgres-final.log`, `.scratch/issue29-frontend-full.log`, `.scratch/issue29-results-review.log`, `.scratch/issue29-build-review.log`, `.scratch/issue29-browser-full.log` e `.scratch/issue29-browser-review.log`. São artefatos locais de execução, não arquivos de produção.

## Revisão Standards

Revisão independente por subagente Luna, esforço máximo. Foram encontrados três desvios: referência de queima ausente na proteção de exclusão de Talhão, versão técnica da composição exposta na UI e fallback de nome que mostrava UUID. Todos foram corrigidos e a reverificação limitada confirmou sua resolução. A duplicação da projeção dos cinco fluxos, apontada como smell, foi reduzida para uma tabela de espécies com projeção comum.

## Revisão Spec

Revisão independente por subagente Luna, esforço máximo. Foi encontrado um problema de sobreposição de escopos ao combinar queima distribuída com aplicação consolidada. O plano agora bloqueia essa combinação antes de invocar Nitrate Leaching. O teste HTTP reproduziu a invocação parcial anterior e passou após a correção. A reverificação limitada confirmou a resolução do achado. A incompatibilidade metodológica das composições legadas continua explícita e impede o aceite dessas somas como agregados ambientais homogêneos.
