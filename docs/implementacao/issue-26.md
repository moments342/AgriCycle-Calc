# Issue #26: Ciclos distribuídos por Talhão

Base: `1d1313164aaf77075bcbf2da89445cc87434e42e`. Implementação dos 12 critérios concluída, com certificação completa e revisões independentes aprovadas. A autorização vigente limita esta execução ao #26, com commit, push, fechamento e atualização do mapa pai após a validação. Nenhum issue seguinte será iniciado.

## Fronteiras declaradas antes dos testes

Fechamento dos limites pela mesma API pública: uma soma de produções válidas pode superar 18 dígitos inteiros, sem perder a produção real da subexecução consolidada. Teste `preservaProducaoDerivadaMaiorQueLimiteDeUmaEntrada`.

Ocupação parcial pela mesma seam: Norte com 2 ha conhecidos conta para a capacidade mesmo quando Sul ainda não possui área. Outro Ciclo com 2 ha separados no Norte de 3 ha deve continuar impedido de concluir. Teste `consideraAreasConhecidasMesmoQuandoOutroRecorteEstaIncompleto`.

O issue autoriza testes pelas APIs públicas de preparação de Inventário, criação/salvamento de Ciclo, conclusão e prévia, com banco real H2 e motores reais. Chrome comprovará o percurso em desktop, tablet e 390 px. PostgreSQL persistente verificará as mudanças de persistência. Sem mocks de domínio ou consultas a tabelas como oráculo.

Primeiro incremento: salvar e consultar parcelas de área em `PUT /api/trabalho/ciclos/{id}/documento` e `GET /api/trabalho/ciclos/{id}`. Rascunho permanece salvável quando a soma diverge; sua pendência deve explicar a divergência. Comando estreito: Maven `-Dtest=TerritorialidadeCicloIntegrationTest#salvaParcelasEApontaDivergenciaDecimalExata test`.

## Fontes

- Contrato #14, seções Recorte territorial e Invariantes agrícolas: área canônica positiva, parcelas positivas, capacidade congelada e igualdade decimal exata.
- ADR 0003: fonte única por bloco, cobertura completa, troca explícita sem rateio, overview derivado e produção distribuída positiva.
- ADR 0007: contexto explícito do bloco, ajuste de Talhão para blocos distribuídos, ajuste da Revisão e referência regional; consolidado ignora ajustes de Talhão.
- ADR 0008 e CONTEXT: intervalos civis inclusivos; simultaneidade classificada por relação entre Ciclos e por Talhão compartilhado.
- Contrato #17: tentativa imutável com todas as subexecuções; erro em recorte obrigatório impede qualquer subtotal daquele motor.

## Rastreabilidade dos 12 critérios

| Critério | Implementação e evidência |
| --- | --- |
| 1. Cultura única e datas na Revisão | Documento mantém um código de cultura; validações HTTP de Ciclos e intervalos civis inclusivos, sem corte temporal |
| 2. Área, capacidade e soma decimal exata | Parcelas positivas, capacidade congelada, soma sem tolerância; HTTP detecta diferença de 0,000001 ha e Chrome retoma as mesmas parcelas |
| 3. Fonte única por bloco e troca explícita | Modos C/D independentes por etapa/produção; diálogo informa retirada dos dados anteriores; API aponta origens concorrentes como pendência e impede conclusão |
| 4. Cobertura e produção positiva | Cada participante declarado; Não ocorreu não vira zero informado; soma em toneladas, sem aceitar produção total zero |
| 5. Overview derivado | Soma de totais, doses ponderadas por área, composição por massa, concentração por volume; fatores/grupos preservados por entrada e Varia por Talhão |
| 6. Temporalidade e simultaneidade | Reutilização sem sobreposição, classificação por Fazenda/Talhão, soma de todos os ocupantes ativos, grupos de consórcio coerentes; áreas conhecidas de rascunhos também contam |
| 7. Contexto e origem | pH explícito do bloco > solo do Talhão em D > Revisão > referência regional com precisão integral; fonte preservada no Snapshot |
| 8. Recortes separados e consolidado | HTTP e Chrome verificam 17,82/28,35 kg nos recortes e 44,55 kg no consolidado; consolidado ignora solos dos Talhões |
| 9. Tentativa imutável e compatibilidade | Um Snapshot contém todas as subexecuções; soma de massas do mesmo motor/versão; uma contribuição canônica NH3_AR |
| 10. Falha sem subtotal | Erro determinístico em recorte obrigatório mantém o histórico completo e elimina o resultado canônico da tentativa; repetição idempotente não duplica |
| 11. Área/produção e normalizações | Massas absolutas divididas pela área canônica e produção real; sem média de razões ou produção rateada; recorte sem colheita mantém emissão sem razão por produto |
| 12. API, navegador e contrato reutilizável | Amônia C/D/mista em HTTP e Chrome; `RecortesCiclo` compartilhado por adaptação e apresentação |

## Contratos da implementação

- Schema 3 acrescenta áreas, produção territorial, recortes, contexto explícito do bloco e ocupações. Adoção é um comando versionado/auditado; histórico schema 1/2 permanece intacto. Não é necessária migração SQL além da V14 existente.
- `RecortesCiclo.daEtapa` recebe Documento com geometria/cobertura válidas e Revisão congelada. Entrega UUID do Talhão, declaração, entradas, área efetiva, produção conhecida opcional e solo territorial. Consolidado tem Talhão/solo territorial nulos. Produção ausente nunca é rateada nem preenchida com zero. `OverviewCiclo` e `AdaptadorAmoniaCiclo` consomem esse contrato; futuros adaptadores podem reutilizá-lo sem copiar a resolução territorial.
- Rascunhos incompletos continuam salváveis e visíveis. Dados de um participante retirado permanecem expostos até remoção explícita. Cópia gera UUIDs independentes; comparação entre abas apresenta áreas, produção, recortes, contexto e aplicações completos.
- Consórcio declara compartilhamento dos mesmos hectares: o grupo ocupa a maior área de seus membros; grupos separados somam suas áreas. Todos os pares do grupo precisam ser coerentes. Os extremos das datas são inclusivos. A conclusão confere a versão da Revisão, abrangendo alterações concorrentes dos demais Ciclos.
- Overview é apresentação derivada, não fonte de motor. Conversões preservam casas decimais adicionais; percentuais NPK ponderam massa, vinhaça pondera volume e fatores sazonais/grupos animais mantêm sua origem. Campo incompleto permanece pendente.
- Adaptador `documento-amonia-v2`; fórmulas e motor `amonia-br-v1` preservados. A chamada por área compartilha o mesmo cálculo e a integração normaliza pela produção real após a execução. O grafo `mvp-amonia-v1` continua com o único motor Amônia.
- O erro determinístico de um recorte invalida a tentativa inteira. Suas subexecuções permanecem diagnósticos históricos, sem contribuição parcial. Falha de infraestrutura mantém o rollback transacional já certificado no #25.
- Demais motores, reabertura/recalculo, finalização e exportações continuam pendentes no mapa #13. Esta entrega não representa o MVP completo.


## Incrementos e evidências

1. Área territorial: RED HTTP 400 por Documento ainda sem schema 3; GREEN com parcelas preservadas e pendência para diferença de 0,000001 ha. A representação mantém a área canônica do Ciclo e apenas a explica por recortes. Valores incompletos permanecem salváveis. Logs `Backend/.runtime/issue26-area-{red,green}.log`.
2. Regressões estreitas: 23 testes HTTP aprovados (1 territorial, 5 de Ciclos e 17 de conclusão), sem falhas/erros/ignorados. Log `issue26-area-regressoes.log`. A migração de Documento continua explícita e auditada, sem reescrever histórico.
3. Interface de áreas: RED na ausência do campo de área por Talhão; GREEN em desktop/tablet/390 px com preenchimento, salvamento, novo carregamento e retomada das mesmas parcelas. TypeScript/build aprovados. Logs `issue26-area-browser-{red,green}.log` e `issue26-area-build.log`.
4. Produção: RED HTTP 400 para a fonte distribuída; GREEN com 2 t + 3000 kg = 5 t derivados, mantendo o campo consolidado vazio. RED Chrome na ausência da escolha de fonte; GREEN em três tamanhos com cancelamento, confirmação, retirada da origem anterior e retomada. TypeScript/build aprovados; imagens de desktop e 390 px conferidas. Logs `issue26-producao-{red,green}.log`, `issue26-producao-browser-{red,green}.log` e `issue26-producao-build.log`.

Próxima fronteira já autorizada: salvar/consultar etapas com entradas distintas por Talhão pela API de Documento. Primeiro comportamento: uma aplicação no Norte e declaração Não ocorreu no Sul, mantendo cobertura completa e nenhuma entrada consolidada concorrente. Comando estreito: Maven `-Dtest=TerritorialidadeCicloIntegrationTest#salvaEtapaDistribuidaComDeclaracaoEmCadaTalhao test`.

5. Cobertura da produção: 3 testes territoriais aprovados, incluindo ausência de recorte, Não ocorreu, zero e origens concorrentes (`issue26-producao-cobertura.log`).
6. Etapas distribuídas: RED HTTP 400 por recortes desconhecidos; GREEN com declaração completa e pendência para recorte omitido. Regressões: 4 territoriais + 5 de Ciclos aprovadas (`issue26-etapas-green.log`). Chrome RED por troca sem confirmação; GREEN nos três tamanhos com aplicações independentes e retomada (`issue26-etapas-browser-{red,green}.log`). Build aprovado.

Próximo incremento pela preparação pública de Inventário: preservar ajustes opcionais de pH e fonte em cada Talhão congelado, separados do ajuste geral da Revisão, conforme ADR 0007. Comando estreito: Maven `-Dtest=TerritorialidadeCicloIntegrationTest#preservaAjustesDeSoloPorTalhaoNaPreparacao test`.

7. Solo territorial: RED por ajuste não preservado; GREEN por HTTP. Chrome RED por campos ausentes, GREEN nos três tamanhos com preenchimento e consulta após recarga. Build aprovado e formulário em 390 px conferido. Logs `issue26-solo-{red,green}.log`, `issue26-solo-browser-{red,green}.log` e `issue26-solo-build.log`.

Próximo comportamento pela conclusão pública: bloco consolidado em Inventário com Talhões usa pH geral 6,2, ignorando pH 5,5/7,1 dos recortes. Referência independente: tabela de Urea em `amonia/Fertilizantes Minerais.md`, Warm/Normal = 198 g NH3/kg N; catálogo N45 e dose 100 kg/ha resultam em 8,91 kg/ha e 44,55 kg nos 5 ha. Produção distribuída 2 + 3 t fornece 8,91 kg/t, sem rateio territorial. Teste estreito `TerritorialidadeCicloIntegrationTest#calculaBlocoConsolidadoSemConsumirAjustesDosTalhoes`.

8. Ajustes inválidos: teste HTTP aprovado (`issue26-solo-validacao.log`). Consolidado: RED 422 na restrição territorial anterior; GREEN com 44,55 kg e contexto geral preservado, junto de 17 regressões de conclusão aprovadas (`issue26-consolidado-{red,green}.log`).

Próxima conclusão pública: ureia N45 a 100 kg/ha em Norte (2 ha, pH 5,5, produção 1 t) e Sul (3 ha, pH 7,1, produção 4 t). A tabela Warm fornece 198 e 210 g NH3/kg N: recortes 17,82 e 28,35 kg, soma 46,17 kg; intensidade 9,234 kg/ha e 9,234 kg/t. As subexecuções devem ficar na mesma tentativa. Teste estreito `TerritorialidadeCicloIntegrationTest#calculaRecortesSeparadosEConsolidaMassasComProducaoReal`.

9. Recortes com fatores distintos: RED 422 por distribuição ainda não executável; GREEN HTTP com as massas, produção real e intensidades acima, duas subexecuções em um Snapshot (`issue26-recortes-{red,green}.log`).

Próximo comportamento pela mesma conclusão pública: produção consolidada de 10 t não pode ser rateada entre os recortes. Devem existir resultados territoriais de massa e por área, com produção e indicador por tonelada ausentes em cada recorte; no Ciclo, 46,17 kg / 10 t = 4,617 kg/t. Teste `TerritorialidadeCicloIntegrationTest#calculaRecortesSemRatearProducaoConsolidada`.

10. Sem rateio: RED 422; GREEN com massa/área dos recortes, produção territorial ausente e indicador por produto apenas no Ciclo. A chamada antiga do motor continua exigindo produtividade positiva; a nova chamada por área compartilha as mesmas fórmulas e omite a razão sem produção. 38 testes passaram (9 territoriais, 17 de conclusão e 12 numéricos de Amônia), log `issue26-sem-rateio-green.log`.

Próximo comportamento pela conclusão pública: pH explícito do bloco 8 com fonte prevalece sobre os ajustes territoriais 5,5/7,1 e geral 6,2. Ureia Warm/High = 210 g/kg N; 5 ha dão 47,25 kg NH3. Teste `TerritorialidadeCicloIntegrationTest#ajusteExplicitoDoBlocoPrevaleceSobreOsSolosTerritoriais`.

11. Limites da tentativa: dois testes HTTP passaram para emissão sem colheita no recorte e falha de recorte obrigatório. Na falha, ambas as subexecuções permanecem no Snapshot, a prévia não contém contribuição parcial e repetir a chave preserva a mesma tentativa (`issue26-recortes-limites.log`).
12. Precedência explícita: RED HTTP 400 por campo ainda desconhecido; GREEN com pH do bloco e fonte registrados nos dois recortes, total 47,25 kg (`issue26-bloco-solo-{red,green}.log`). Próxima verificação é seu preenchimento e retomada no percurso Chrome de etapas.
13. pH da etapa no Chrome: RED por controle ausente; GREEN nos três tamanhos com valor e fonte retomados. Build aprovado (`issue26-bloco-solo-browser-{red,green}.log`, `issue26-bloco-solo-build.log`). A inspeção visual levou ao ajuste de alinhamento do checkbox.
14. Contexto do único bloco consolidado: após corrigir um e-mail inválido da fixture, RED confirmou que o resumo dizia POR_RECORTE; GREEN preserva o pH explícito e sua fonte na projeção consolidada (`issue26-projecao-contexto-red-confirmado.log`, `issue26-projecao-contexto-green.log`).
15. Conclusão distribuída no Chrome: RED por ação ainda indisponível; GREEN em desktop/tablet/390 px com 46,17 kg, recortes de 17,82/28,35 kg, pH e fontes distintos, produção consolidada sem rateio. Build aprovado e imagens de desktop/celular conferidas (`issue26-conclusao-browser-{red,green}.log`, `issue26-conclusao-build.log`).

### Continuação dos incrementos

Próximo incremento pela consulta pública de resultados: ligar a aplicação normalizada ao UUID de entrada, etapa, Talhão e área da subexecução. O diagnóstico do Norte deve guardar 45 kg N/ha na base de 2 ha, sem virar uma segunda contribuição canônica. Teste estreito: `TerritorialidadeCicloIntegrationTest#calculaRecortesSeparadosEConsolidaMassasComProducaoReal`.

16. Rastreabilidade normalizada: RED por lista vazia; GREEN com UUID, Talhão, área e nutrientes na base do recorte. 30 testes HTTP aprovados (13 territoriais + 17 de conclusão), log `issue26-normalizadas-green.log`. Chrome RED por diagnóstico sem identificação territorial; GREEN nos três tamanhos, com build aprovado (`issue26-normalizadas-browser-{red,green}.log`, `issue26-normalizadas-build.log`).

Próxima fronteira: overview derivado na resposta pública de salvamento/consulta do Ciclo. Exemplo independente: doses 100 e 200 kg/ha em áreas 2 e 3 ha resultam em 160 kg/ha; quantidades totais 2 e 3 kg resultam em 5 kg. Produtos distintos devem indicar Varia por Talhão. Esses dados de apresentação não são uma segunda fonte nem entram no motor. Teste estreito `TerritorialidadeCicloIntegrationTest#derivaOverviewComSomaPonderacaoECategoriasDistintas`.

17. Primeiro overview: RED por resposta sem resumo; GREEN com 160 kg/ha ponderados, 5 kg somados e produtos distintos (`issue26-overview-{red,green}.log`). Próxima verificação na mesma seam: converter 1 t/ha e 500 kg/ha para 700 kg/ha ponderados; lâmina 10 mm equivale a 100 m3/ha e, com 20 m3/ha no segundo recorte, resulta em 52 m3/ha. Regra de lâmina consta em `amonia/vinhaca.md`; teste `normalizaUnidadesAntesDaPonderacaoTerritorial`.

18. Unidades do overview: RED com unidades separadas e lâmina somada; GREEN com os valores acima (`issue26-overview-unidades-{red,green}.log`). Chrome RED por resumo ausente; GREEN nos três tamanhos com 40 kg/ha no exemplo de aplicação apenas nos 2 dos 5 ha e Não ocorreu no restante. Build aprovado e recorte visual de 390 px conferido (`issue26-overview-browser-{red,green}.log`, `issue26-overview-build.log`).

### Verificações complementares durante os incrementos

Retomada autorizada: finalizar somente o #26, publicar e encerrar o issue; depois desligar o computador. Próxima seam é salvar/consultar Documento pela API HTTP: 0,000001 L em cada um de dois recortes deve preservar o total exato de 0,000000002 m3 com escala 9 no overview derivado. Teste estreito `TerritorialidadeCicloIntegrationTest#preservaEscalaDoVolumeDerivado`.

19. Escala derivada: RED confirmou escala 6 incorreta; GREEN preserva o volume exato com escala 9 (`issue26-escala-{red,green}.log`). Próxima seam HTTP: salvar um recorte ainda não declarado e, depois, uma entrada incompleta deve apontar a etapa correta em `pontoRetomada`, sem anexar o caminho territorial ao UUID.

20. Retomada territorial: RED no identificador indevido; GREEN na etapa do recorte e da entrada (`issue26-retoma-{red,green}.log`). Próxima seam Chrome: retirar Sul dos participantes deve preservar área, produção e entradas, inclusive ao editar Norte, até a remoção explícita dos dados de Sul.

21. Participantes: RED por área perdida ao desmarcar Sul; GREEN em desktop/tablet/390 px preserva os três blocos até confirmação, inclusive após edição de Norte e retomada (`issue26-participantes-{red,green}.log`, build aprovado). Próxima seam HTTP: Ciclos com um dia civil em comum exigem classificação por Talhão; iniciar o segundo no dia seguinte permite reutilizar os hectares sem classificação. Rascunhos continuam salváveis, mas pendências de ocupação impedem conclusão.

22. Temporalidade: RED por ausência de pendência no dia compartilhado; GREEN com intervalos inclusivos e reutilização no dia seguinte (`issue26-simultaneidade-{red,green}.log`). Próximo comportamento HTTP: dois Ciclos ocupam 2 ha cada no Norte de 3 ha; áreas separadas impedem conclusão, enquanto consórcio explícito no Norte e áreas separadas no Sul (3 + 3 <= 7 ha) permitem concluir.

23. Consórcio por Talhão: RED por campo ainda desconhecido; GREEN com rejeição da conclusão excedente, ausência de tentativa nessa rejeição e conclusão após classificação compatível (`issue26-consorcio-{red,green}.log`). Próxima seam HTTP: três ocupações de 1,2 ha no Norte excedem 3 ha, embora cada par caiba; a conferência deve somar todos os Ciclos ativos no mesmo dia.

24. Capacidade simultânea: RED confirmou que conferir apenas pares aceitava 3,6 ha em 3 ha; GREEN considera todos os ocupantes ativos e grupos de consórcio consistentes (`issue26-capacidade-{red,green}.log`). Próxima seam Chrome: o segundo Ciclo deve mostrar os Talhões compartilhados, permitir classificações distintas por Talhão, mostrar o excesso e eliminá-lo após declarar consórcio no Norte.

Verificação adicional na seam HTTP da ocupação: sem Talhões, duas áreas de 6 ha em Fazenda produtiva de 10 ha são incompatíveis como áreas separadas e válidas como consórcio. A classificação usa escopo Fazenda, com `talhaoId` nulo.

25. Chrome: a primeira execução detectou seletor sem rótulo explícito; após correção, a jornada inteira passou nos três tamanhos (`issue26-ocupacao-browser-green-final.log`), com recorte visual de 390 px conferido. Capacidade da Fazenda passou em HTTP (`issue26-capacidade-fazenda.log`). Próxima seam HTTP: relação de ocupação não pode referenciar o próprio Ciclo nem outro fora da Revisão; o Documento em rascunho deve apresentar a pendência correspondente.

26. Referências de ocupação: após corrigir duplicidade de nome na fixture, RED confirmou ausência de validação; GREEN rejeita a referência para si e fora da Revisão como pendências, junto de regressões de capacidade (`issue26-ocupacao-referencias-red-confirmado.log`, `issue26-ocupacao-referencias-green.log`). Próxima seam Chrome: duas abas alteram a dose territorial; a comparação deve mostrar as duas doses, parcelas de área, produção distribuída e pH com fonte antes da escolha explícita.

Próxima verificação HTTP de escala: 0,000001 L/ha em ambos os recortes resulta em 0,000000001 m3/ha no overview; a ponderação deve preservar as casas criadas pela conversão, sem transformar uma dose positiva em zero.

27. Comparação: RED na ausência de resumo territorial; GREEN nas três telas mostra versões completas, permite escolha explícita e salva a versão escolhida (`issue26-comparacao-{red,green}.log`), com build e imagem de 390 px conferidos. Escala de dose: RED confirmou zero indevido; GREEN preserva 0,000000001 m3/ha (`issue26-escala-dose-{red,green}.log`). Verificação adicional HTTP: três Ciclos em consórcio exigem declarações compatíveis entre todos os pares; alteração de outro Ciclo após preparar conclusão provoca conflito de versão da Revisão.

28. Grupos e concorrência passaram (`issue26-grupos-concorrencia.log`). Próxima seam HTTP do overview: percentuais N/P₂O₅/K₂O representam massa de nutriente por massa de produto (`Fertilizantes Minerais.md`, composição NPK). O resumo pondera pela massa efetivamente aplicada: 100 kg/ha em 2 ha a 10% N e 200 kg/ha em 3 ha a 20% N dão 17,5% N. É apenas resumo de composição das aplicações, nunca entrada de motor. Campo incompleto deixa o resumo pendente, sem impedir autosave.

29. Composição mineral: RED por campos ausentes; GREEN com 17,5% N ponderado pela massa e resumo pendente para teor incompleto (`issue26-composicao-{red,green}.log`). Próxima seam HTTP: concentração de vinhaça em kg N/m³ usa volume como base (`amonia/vinhaca.md`). Volumes 20 e 60 m³, com 0,2 e 0,6 kg N/m³, resultam em concentração média de 0,5 kg N/m³ no resumo.

30. Concentração: RED por campo ausente; GREEN com 0,5 kg N/m³ ponderado por volume, incluindo L/ha e mm (`issue26-concentracao-{red,green}.log`). Próxima seam HTTP: fatores sazonais e grupos animais distintos permanecem identificados por entrada/recorte; não são misturados em fator fictício antes de executar. O overview deve mostrar Varia por Talhão e as origens.

31. Fatores e categorias: RED por ausência no overview; GREEN preserva valores 25%/75% e grupos animais por recorte, com Varia por Talhão e sem média artificial (`issue26-fatores-overview-{red,green}.log`). Próxima seam Chrome: o resumo da etapa mostra a composição catalogada 45% de N, a ponderação por massa e a origem de cada valor.

32. Campos no Chrome: RED por resumo incompleto; GREEN nos três tamanhos com composição e regra de ponderação (`issue26-campos-browser-{red,green}.log`, build aprovado). Verificação HTTP de blocos mistos: os recortes de 17,82 + 28,35 kg coexistem com aplicação consolidada de 47,25 kg (pH explícito 8). Total 93,42 kg, 18,684 kg/ha e kg/t nos 5 ha e 5 t; três subexecuções, sem aplicar o pH do bloco consolidado às parcelas distribuídas.

33. Blocos mistos passaram por HTTP (`issue26-mistos-http.log`). Próximos percursos Chrome verificam consolidado com Talhões (44,55 kg pelo pH geral 6,2) e blocos mistos (93,42 kg), com produção consolidada de 10 t. A interface deve expor as bases e contextos corretos sem somar áreas de etapas repetidas.

Próxima seam HTTP de normalização: uma aplicação consolidada de ureia em 3 ha produz 26,73 kg NH₃. Com produção positiva de 0,000001 t, a razão deve ser exatamente 26.730.000 kg/t. Dividir por produtividade previamente arredondada introduz erro; a razão deve usar massa absoluta e produção real, conforme contrato #17.

34. Normalização: RED confirmou 26.730.000,000027 indevido; GREEN divide massa pela produção real após o motor, preservando suas fórmulas. Passaram 28 testes territoriais e 17 regressões de conclusão (`issue26-producao-real-{red,green}.log`). Os seis percursos Chrome consolidados/mistos passaram (`issue26-contextos-browser.log`), com inspeção visual do caso misto em 390 px.

Na revisão de estrutura, `codebase-design` orienta reunir a expansão de recortes, área, produção opcional e solo territorial no módulo compartilhado pelos resumos e pela Amônia. As provas HTTP permanecem as mesmas; não serão introduzidos testes em uma seam interna.

Verificação HTTP de cópia: copiar etapa distribuída para Ciclo que seleciona somente Norte preserva os recortes, gera identidades novas e deixa Sul pendente para correção explícita. Alterar a origem depois da cópia não muda as quantidades do destino; repetir a chave não duplica a etapa.

35. Contrato territorial compartilhado passou em 28 testes HTTP (`issue26-contrato-territorial.log`); cópia independente passou na fronteira pública (`issue26-copia-territorial.log`).
36. Soma de produção acima de 18 dígitos: RED confirmou perda da produção na subexecução consolidada; GREEN preserva o total derivado (`issue26-producao-soma-{red,green}.log`).
37. Área parcial: RED confirmou que um recorte incompleto retirava também as áreas conhecidas da conferência; GREEN considera Norte mesmo com Sul incompleto. Todos os 31 testes territoriais passaram (`issue26-area-parcial-red.log`, `issue26-limites-green.log`).

## Certificação final

- Backend completo: **37 classes, 200 testes aprovados; zero falhas, erros ou ignorados**, exit 0. Inclui 31 testes territoriais, 17 regressões de conclusão, rollback/permissões/idempotência e os motores existentes. Log `Backend/.runtime/issue26-backend-final.log`; contagens preservadas em `issue26-backend-final-summary.json`.
- Frontend: **18 arquivos, 81 testes aprovados**, TypeScript e build aprovados, exit 0. Logs `issue26-frontend-final.log` e `issue26-build-final.log`.
- Chrome instalado: **66 percursos aprovados**, 22 cenários em desktop, tablet e 390 px, incluindo 30 percursos territoriais. Execução completa em 2,3 min, exit 0, log `issue26-browser-final.log`.
- PostgreSQL 18.4 isolado e persistente: **31 testes territoriais aprovados**, zero falhas/erros/ignorados; V14 confirmada. Todas as provas passam pela HTTP pública; consulta administrativa do Flyway usada apenas para confirmar a versão do schema. Log `issue26-postgres-final.log`, relatório `issue26-postgres-final.xml`.
- A revisão visual reconferiu as regras de `.agents/AGENTS.md` na aplicação real, respeitando a direção já aprovada do flow-a: mesma tipografia/paleta/navegação, conteúdo visível, controles com rótulos e foco, áreas de toque, alinhamento, margens, quebra de textos e ausência de cortes/rolagem horizontal. Preparação de solo, áreas, produção, participantes, comparação, ocupação, overview e resultados foram inspecionados nos três tamanhos ao longo da implementação e da certificação. Imagens estão em `Frontend/test-results/` (não versionadas).
- Revisão Standards independente, GPT-5.6 Luna em Max: **PASS**, sem violações obrigatórias ou smells acionáveis restantes. As duas sugestões P3 de duplicação foram resolvidas: `copiarEntrada` compartilha a construção de entradas C/D e `DialogoTrocaFonte` compartilha a confirmação, com textos próprios de cada bloco. O revisor conferiu as extrações no staged.
- Revisão Spec independente, GPT-5.6 Luna em Max: **PASS**, sem requisito ausente/parcial, sem scope creep material e sem semântica aprovada alterada. Cópia de etapa distribuída para contexto incompatível permanece visivelmente pendente, podendo ser removida e substituída explicitamente, conforme contrato #23.
- Após as extrações: seis testes HTTP de Ciclos/cópia, TypeScript/build e seis percursos Chrome de troca de fonte novamente aprovados (`issue26-copia-review.log`, `issue26-build-review.log`, `issue26-dialogos-review.log`). Todos terminaram com exit 0; sem alteração de comportamento.
