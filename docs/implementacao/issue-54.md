# Issue #54 — pH automático e personalizado

Implementação local de 13/10/2026 da [issue #54](https://github.com/moments342/AgriCycle-Calc/issues/54), conforme [spec aprovada](../specs/simplificacao-preenchimento-fatores-personalizados.md). O recorte converte pH em preparação/contexto da Revisão, Talhões aplicáveis e Etapas. As demais famílias continuam no contrato anterior; a retirada global de citações pertence às próximas fatias.

## Comportamento e API

- Novos Documentos começam em schema 11 e Revisões em contexto 2. Modo, seleção e valores guardados são independentes; ativar sem seleção não muda o pH. Desativar mantém números, seleção e fontes anteriores. Voltar ao automático deseleciona somente pH.
- A resolução é Etapa → Talhão distribuído → Revisão → regional. Etapas consolidadas não adotam ajustes territoriais. Ajuste ativo vazio ou inválido é salvável e permanece pendente; ajuste inativo não bloqueia uma herança válida.
- A citação de pH saiu dos inputs e das exigências de preparação, documento, diagnóstico e Amônia. Fonte antiga permanece em consulta secundária e nos registros anteriores; novos números não recebem texto bibliográfico substituto.
- `PUT /api/trabalho/revisoes/{id}/personalizacao` recebe `schemaVersao: 2`, ajuste `solo`, ajustes `solosTalhoes`, versão esperada e chave idempotente. Atualiza somente pH/controle, preservando outras medidas e catálogos. Omitir `ph` mantém o backup; `null`/`""` explícito apaga o número. A chave idempotente distingue as duas intenções. O servidor mantém autoria, isolamento, somente leitura e conflito atômico.
- `POST /api/trabalho/revisoes/{id}/migracao-personalizacao` migra explicitamente contexto 1 em Revisão rascunho autorizada. O antes/depois fica na auditoria. Não atualiza catálogos.
- `POST /api/trabalho/ciclos/{id}/migracao` cria outra versão do Documento. Valores válidos e ajustes iniciados vazios permanecem selecionados; `ph: null` explícito também preserva a pendência nos três escopos. Fonte histórica sozinha não cria ajuste. Repetição do comando mantém o recibo, e migrar novamente um rascunho já atual é uma consulta sem nova versão.
- Clientes 10 continuam legíveis e podem salvar seus campos enquanto não há controle novo a apagar. O servidor rejeita downgrade que perderia seleção/mode já persistidos. Cópia de Etapa e Revisão migra o novo Documento, conservando valores/fontes e deixando Ciclos em rascunho, sem resultados atuais copiados.
- A Revisão corretiva começa com o retrato e os catálogos da oficial. A adoção de novos cadastros/catálogos continua sendo a ação explícita já existente. Consultas e migração não alteram oficial, Documento concluído nem Snapshots.

O contrato extensível, os consumidores e os oráculos estão na [matriz comum](matriz-fatores-personalizados.md). Não houve alteração de fórmula, fator regional, conversão ou arredondamento. O adaptador Amônia passou a `documento-amonia-v3`, tornando resultados anteriores de rascunhos elegíveis ao recálculo explícito; os oficiais continuam congelados.

## Interface e testes

`PhPersonalizado`/`PhResumo` estão na preparação, contexto corrente e Etapas. O pH efetivo herdado tem origem visível; referências e fontes anteriores ficam em detalhe secundário. Na distribuição, a apresentação mantém cada Talhão e não inventa uma média. Ajuda em `?` opera por clique/toque/teclado, Escape e retorno de foco. Unidade, erro, salvamento e ações continuam visíveis. O mesmo padrão permite consulta administrativa sem controles de edição.

Fronteiras confirmadas: HTTP público e navegador Chrome real, com H2 descartável. Testes não consultam banco para observar o resultado; JDBC aparece apenas para preparar fixtures de contratos/catalogação anteriores ou referência indisponível. As expectativas numéricas são literais independentes já estabelecidas.

| Critério do ticket | Evidência |
| --- | --- |
| Automático/manual com/sem Talhões; matriz | `Issue54PhIntegrationTest` e `TerritorialidadeCicloIntegrationTest`; Amônia e territorialidade no navegador; matriz comum |
| Versionamento aditivo / contratos anteriores | Migração 10→11 e contexto 1→2; teste de downgrade; testes anteriores continuam na regressão |
| Edição autorizada / versões / idempotência | `editarBackupInativoMantemResultadoEMudarPhEfetivoInvalidaConsumidores`; suites de Revisão/acesso/conflito |
| Modo, seleção, apagar, desativar/reativar | `desativarEtapaPreservaAjusteVazioEHerdaRevisaoAteReativar`; `mudarSomenteModoDoContextoPreservaBackupEChaveDistingueLimpezaExplicita`; percursos `ph-personalizado` |
| Precedência / consolidado | `precedenciaEtapaTalhaoRevisaoRegionalNaoMisturaBlocoConsolidado`; blocos consolidados, distribuídos e mistos na suíte territorial |
| Sem citação / fontes preservadas | `usaPhManualSemCitacaoNaRevisaoDiagnosticoECalculo`; fontes antigas na migração/correção; ausência de input no navegador |
| Pendência ativa / herança válida / referência ausente | `referenciaAusenteEncaminhaAoContextoEAjusteSelecionadoInvalidoContinuaSalvavel`; campo e erro visíveis no navegador |
| Diagnóstico/resumo/Amônia/atualidade | Projeção comum de pH; teste inativo→atual / ativo→desatualizado / fonte histórica somente→atual; oráculos 8.91 e 9.45 |
| Ajuda / foco / teclado / toque | `ph-personalizado` com `hasTouch: true`, `tap`, Enter/Escape, recarga e checagem de overflow em 1440×1000, 768×1024, 390×844 |
| Migração / cópia / preservação | Testes explícitos do #54, inclusive `phNuloLegadoNaRevisaoETalhaoPermaneceSelecionadoEPendente` e fonte histórica sozinha; cópia de Etapa; `correcaoPreservaPhInativoEContextoCongeladoSemAdotarCatalogoNovo`, com adoção posterior explícita preservando modo/seleção/backup |
| Percurso, permissão, oficial e sem execuções por consulta | HTTP de conclusão/recálculo/finalização; histórico preservado; navegador até prévia; consulta de ajuda/diagnóstico sem Lote |
| Extensão operante / testes e builds | Contrato `camposConvertidos` e matriz; regressões de backend/frontend e suítes browser pertinentes |

Validação executada:

- Maven completo final isolado: 61 suítes / 496 testes, sem falhas, erros ou skips, em H2. A seleção pertinente de HTTP passou com 83 testes em cinco suítes, incluindo os onze novos do #54. Após acrescentar somente observações de fonte/adoção de contexto aos testes, as duas suítes afetadas passaram novamente com 25 testes.
- Vitest: 28 arquivos / 141 testes verdes. Build frontend passou; conserva o aviso já existente de chunk maior que 500 kB. Backend empacotado com `mvn -DskipTests package`.
- Playwright: 84 casos verdes em seis suítes (`amonia-ciclo`, `ciclos-acessibilidade`, `nitrogenio-ciclo`, `ph-personalizado`, `requisitos-calculo`, `territorialidade-ciclo`) e três tamanhos. A confirmação final dos três percursos próprios de pH passou com nove casos, incluindo referência indisponível na apresentação.
- Mais 33 casos verdes nas três suítes com fixtures versionadas atualizadas: `composicoes-ciclo`, `operacoes-ciclo`, `queima-ciclo`, nos mesmos três tamanhos. Esses percursos confirmam a preservação das famílias ainda não convertidas.
- Inspeção visual batelada dos três tamanhos, com ajuda fechada e aberta. Sem overflow global; controles, unidades, erros e ações legíveis. O detector Impeccable reportou apenas duas bordas laterais preexistentes de `ciclos.css`, preservadas por pertencerem à identidade atual; não criou exigência de redesign.

Comandos de reprodução: `mvn test`; `mvn -Dtest=Issue54PhIntegrationTest,Issue37RevisoesIntegrationTest,TerritorialidadeCicloIntegrationTest,RequisitosCalculoIntegrationTest,CorrecaoCicloIntegrationTest test`; `npm test -- --run`; `npm run build`; `npm run test:e2e -- tests/ph-personalizado.spec.ts tests/amonia-ciclo.spec.ts tests/territorialidade-ciclo.spec.ts tests/nitrogenio-ciclo.spec.ts tests/requisitos-calculo.spec.ts tests/ciclos-acessibilidade.spec.ts`; `npm run test:e2e -- tests/composicoes-ciclo.spec.ts tests/operacoes-ciclo.spec.ts tests/queima-ciclo.spec.ts`.

Os testes browser mais amplos antecederam o último ajuste de leitura/serialização de contrato legado; a rodada final dos nove casos de pH verifica a interface corrente, que envia strings e controle explícito. Referência regional ausente no servidor foi preparada por fixture H2 e observada pelo HTTP. No navegador, um teste intercepta GETs de Inventário/Revisão apenas como fixture de apresentação sem referência, observa o campo/erro com modo desativado, salva pelo comando real e confirma a persistência pelo HTTP real. Ele não altera o catálogo do servidor E2E: a referência regional original continua preservada nesse servidor. Não foi criado endpoint de fixture no produto.

Evidências locais foram preservadas no checkout principal em `.scratch/simplificacao-execucao/54`, com índice, logs finais e seis capturas dos três tamanhos. Não executar dois compiladores Maven/iniciadores E2E sobre o mesmo `Backend/target`: uma tentativa concorrente afetou a descoberta de classes da última suíte, e a confirmação completa isolada acima resolveu essa interferência sem mudança no produto.

H2 não certifica PostgreSQL nativo. Esta entrega não publica código, fecha a issue ou sincroniza Trello, e não declara a simplificação global dos fatores ainda não convertidos.
