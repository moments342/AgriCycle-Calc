# Issue 52 — orientação PestLCI e resíduos declarados

Implementação local sobre a integração das issues 48–51, preservando a base `62ba6302b12e7a885ccb40603241730c565cbf9e`. Contratos: especificação `07-pestlci-residuos`, ADRs 0028/0029 e comportamentos HTTP das issues 33/34. Não inclui publicação, sincronização de trackers, certificação de PDF/ICV ou do MVP.

## Fronteiras e invariantes

- `RequisitosCalculo` passa a `requisitos-calculo-v3`: mantém `calculos` com os doze motores e adiciona `declaracoes`, separada, para resíduos. Não adiciona valor a `MotorCiclo`, migração ou snapshot de resíduos.
- `PreparacaoPestLciCiclo` extrai somente a seleção inicial/secundária e a validade O/P/Q do executor manual. O diagnóstico e a execução usam essa seleção; `PestLciAgricola.pendencias` também. A validação dos fatores coleta os três erros e confere a soma com tolerância `1e-9`; não calcula quantidades.
- `ExecucaoPestLciCiclo` continua o executor real, versão `pestlci-manual-destinos-v2`. Fórmulas, índices 14/15/16, projeções diagnósticas M/N/O, arredondamentos, doses e identidades são preservados. Falha de fator continua uma tentativa com erro, sem contribuições parciais e sem desfazer motores independentes.
- `ResiduoSolido.camposPendentes` dá identidade de campo às regras agrícolas existentes; `pendencias` da conclusão consome a mesma validade. `ProjecaoResiduos` mantém exatamente a projeção direta existente. Consulta não chama executor, projeção ou Lote.
- Leituras atuais são autorizadas, transacionais e somente leitura. Documentos legados e Ciclos/Revisões históricos retornam cobertura preservada sem novos requisitos. O hook aceita somente v3 e mantém o recibo de autosave e a rejeição de respostas atrasadas.
- Atalhos de PestLCI combinam etapa, aplicação, Talhão e UUID da substância no campo; resíduos usam seu UUID próprio. A mesma edição retorna à consulta e à retomada existente. Condições e origem `DECLARADA` são legíveis no painel.

## Matriz integral de requisitos

Todos os destinos são os formulários existentes. A base temporal é Ciclo. PestLCI usa o recorte da aplicação; resíduos usam o Ciclo inteiro. Os campos informados mantêm escala, unidade, fonte e conteúdo alternativo persistido.

| Campo / requisito | Condição e unidade/base | Origem / precedência | Consumidor e destino | Evidência |
|---|---|---|---|---|
| Situação dos defensivos | Ausência não é não ocorrência | Declaração agrícola | PestLCI; etapas/recorte correto | HTTP ausência e caracterização |
| Não ocorrência de entradas/recortes | Toda cobertura explicitamente não ocorreu; sem contradições | Declaração agrícola, nunca lista vazia | PestLCI não aplicável | HTTP cinco variantes de coerência |
| Coerência da dose e das áreas | Metadados/áreas respeitam validade agrícola já existente | Reuso de pendências por entrada e área | Aplicação ou perfil produtivo | HTTP dose negativa, área incompatível, registro contraditório |
| Cobertura distribuída | Todos os Talhões participantes têm declaração | Mesma validade agrícola da conclusão | PestLCI; etapa | HTTP recortes; issue 33 |
| Resultado externo por aplicação | Aplicação DEFENSIVO informada | Registro manual com UUID | PestLCI; Adicionar substância | HTTP incompleto; navegador |
| Substância | Obrigatória por registro | Manual, nome livre | PestLCI; substância correta | HTTP par inicial; navegador segunda substância |
| Fonte | Complementar, não cria bloqueio novo | Texto externo informado | PestLCI; fonte da substância | HTTP fonte vazia com resultado atual |
| CAS | Opcional | Identificador informado | PestLCI; CAS | Registro preservado nos snapshots da issue 33 |
| Versão externa | Opcional, distinta da versão do executor | Informada | PestLCI; versão | HTTP metadados e histórico |
| Ar inicial | kg/ha, zero válido | Inicial prevalece quando presente | PestLCI/ar; inicial AIR | HTTP zero e dose 999 |
| Ar secundário | kg/ha; usado apenas sem inicial | Secundária | PestLCI/ar; secundaria AIR | HTTP recortes com secundários |
| Solo do campo inicial | kg/ha; obrigatório se qualquer membro inicial existe | Par inicial inteiro | PestLCI/solo agrícola | HTTP inicial parcial |
| Fora do campo inicial | kg/ha; obrigatório para completar par inicial | Inicial; também usado em solo natural/água | PestLCI; inicial OFF_FIELD_SURFACE | HTTP e navegador correção guiada |
| Solo do campo secundário | kg/ha; obrigatório sem membros iniciais | Par secundário inteiro | PestLCI/solo agrícola | HTTP oráculos literais |
| Fora do campo secundário | kg/ha; obrigatório sem membros iniciais | Secundário somente sem inicial aplicável | PestLCI; três destinos | HTTP oráculos literais |
| Superfície foliar inicial/secundária | kg/ha, opcional | Evidência preservada | Sem contribuição canônica adicional; próprio campo | Caracterização SC65, issue 33 |
| Absorção foliar secundária | kg/ha, opcional | Evidência preservada | Sem contribuição adicional | Validação estrutural issue 33 |
| Água subterrânea secundária | kg/ha, opcional | Evidência preservada | Sem contribuição adicional | Validação estrutural issue 33 |
| Degradação secundária | kg/ha, opcional | Evidência preservada | Sem contribuição adicional | Validação estrutural issue 33 |
| Produto e dose | Metadados, dose não multiplica vetor | Entrada agrícola existente | Snapshot/adaptação; aplicação | HTTP dose 999, issue 33 |
| Unidade/escala/válido | kg/ha, não negativo, escala 0–12, até 18 dígitos inteiros | Validação estrutural antes do salvamento | Registro PestLCI | Issue 33 negativos/unidade/escala/IDs |
| Fator solo agrícola | Fração 0–1, índice 14/O | Região congelada na Revisão | Destino solo agrícola; contexto | HTTP fator e origem |
| Fator solo natural | Fração 0–1, índice 15/P | Região congelada | Destino solo natural; contexto | HTTP ausência/inválidos |
| Fator água superficial | Fração 0–1, índice 16/Q | Região congelada | Destino água superficial; contexto | HTTP seis casos regionais |
| Soma das três frações | Um com tolerância `0,000000001` | Validação, sem projeção | PestLCI inteiro | HTTP dentro/fora da tolerância |
| Área da aplicação | ha, positiva, Ciclo ou Talhão | Perfil produtivo compartilhado | Massa absoluta PestLCI; área existente | HTTP três modos territoriais |
| Produção própria | kg ou t; somente normalização por kg | Total na consolidada, própria parcela na distribuída | PestLCI; Produção colhida | HTTP sem ratear total aos Talhões |
| Nome do resíduo | Livre, obrigatório; até 240 caracteres | Declarada, sem catálogo/Outro | Declaração individual; nome | HTTP nomes repetidos, issue 34 |
| Natureza do resíduo | Aplicado ao solo / gerado para destino | Escolha explícita, nunca texto inferido | Projeção direta ou nenhuma; natureza | HTTP destino textual “Aplicação ao solo” |
| Quantidade do resíduo | Maior que zero em kg/ha, precisão declarada | Declarada | Projeção direta quando aplicado; quantidade | HTTP zero; issue 34 inválidos |
| Tratamento/destino | Obrigatório, até 500 caracteres | Declarada | Registro; destino | HTTP múltiplas faltas; navegador segunda declaração |
| Observação | Opcional, até 2000 caracteres | Declarada | Registro, sem alterar projeção | HTTP vazio suficiente; issue 34 |
| Referência da declaração | Versão suportada e contexto quando disponível | Adoção explícita no cadastro | Declaração; referência | HTTP referência inválida; issue 34 |
| Área e produção para resíduo aplicado | ha e kg/t compartilhados | Perfil produtivo já usado na projeção direta | Massa absoluta/normalização; campos existentes | HTTP rascunho incompleto |
| Identidade por declaração | Mesmo nome não agrupa identidades | UUID da declaração e Ciclo | Fluxo `RESIDUO_DECLARADO` | HTTP e issue 34 seis nomes iguais |
| Limite legado | Cinco posições em toda a Revisão | Restrição somente do perfil legado | Prévia; mantém contribuições canônicas | Issue 34 seis fluxos; orientação explícita |

## Oráculos independentes e provas públicas

Os testes HTTP usam valores literais; não importam constantes, fatores ou fórmulas da implementação como expectativa.

- Vetor secundário `ar=0,1`, `campo=0,8`, `fora=0,2` com referência MT: solo agrícola `0,87189884940625848`, solo natural `0,12647326616141504`, água `0,0016278844323264742` kg/ha. Ar absoluto `0,2 kg` no Ciclo de 2 ha; `0,1 kg` no Talhão de 1 ha. Sem produção própria, normalização por kg permanece ausente.
- Inicial `0/0/0`, secundário `2/2/2`, dose `999`: ar e três destinos iguais a zero, dose preservada como metadado, sem substituição pelo secundário nem soma dos vetores.
- Resíduo aplicado `12,5 kg/ha`, área 2 ha, produção 6 t: `25 kg` e `0,004166666667 kg/kg`. Proveniência DECLARADA, sem motor/snapshot. Outro registro de mesmo nome, gerado para destino, não recebe contribuição numérica.
- Referência `.4/.58/.020000001` é válida; `.4/.58/.020000002` é inválida. Ausência, ilegível, negativa e maior que um são diagnosticadas. Uma operação independente continua atual quando PestLCI falha.
- GET repetido preserva documento, versões, auditoria e resultados vazios; não produz contribuição. Sem token 403, outra autoria 404, admin somente leitura; PUT de versão antiga 409. Após conclusão, orientação histórica não reavalia requisitos.

## Validação local e limites

- Caracterização prévia: `Issue33PestLciIntegrationTest` 24 cenários e `Issue34ResiduosIntegrationTest` 7, todos verdes em H2 descartável.
- TDD: PestLCI inicialmente `NAO_DISPONIVEL` (RED); primeiro cenário verde após extrair a preparação. Resíduos inicialmente sem contrato v3 (RED); dois cenários novos e 41 regressões HTTP verdes depois da seção declarativa. Terceiro RED: faltavam área/produção da declaração direta; GREEN com 13 cenários novos, cobrindo também três modos territoriais e seis variantes de fatores. A tolerância numérica dos oráculos de projeção é `1e-12`, sem alterar as fórmulas.
- Validação pós-união: 54 testes HTTP verdes (24 issue 33, 7 issue 34, 10 contrato comum, 13 novos). Revisão de leitura apontou coerência da entrada/área e não ocorrência distribuída; quatro reproduções RED confirmadas, correção reaproveita as mesmas pendências agrícolas e acrescenta a variante de não ocorrência da entrada. Validação final dessa borda: 18 novos cenários mais 10 comuns, todos verdes.
- Frontend: build e 140 testes Vitest verdes após unir todas as famílias. Na integração `69ca6eb`, os 57 cenários de navegador de `orientacao-pestlci-residuos.spec.ts`, `pestlci-ciclo.spec.ts`, `residuos-ciclo.spec.ts`, `requisitos-calculo.spec.ts` e `requisitos-nitrogenio.spec.ts` passaram. Incluem as duas jornadas novas × 1440×1000, 768×1024 e 390×844, teclado/foco por identidade, retomada, prévia numérica, overflow e captura. Log: `.scratch/implement-48-52/e2e-pestlci-residuos-comum.log`; capturas em `evidence/e2e-pestlci-residuos-comum/` da mesma pasta.
- A união da issue 50 completa os doze motores: Amônia, Nitrate Leaching, NO2, N2O Ar, Carbon Uptake, CO2 Fossil, LUC BRLUC, Fósforo Água, Metais Pesados, Biomassa Queimada, Operações Agrícolas e PestLCI. O teste comum exige cobertura DISPONIVEL para os doze no rascunho atual, além da seção declarativa de resíduos. Documentos legados/históricos continuam identificados separadamente.
- PostgreSQL nativo não executado. Os testes de referência histórica e limite legado são os públicos existentes das issues 33/34, reexecutados após a extração. A revisão Standards/Spec independente e a validação final estão no [relatório conjunto](issues-48-52.md).
