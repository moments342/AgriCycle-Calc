# Contrato de previa, consolidacao e recalculo do issue #17

> A [ADR 0031](../adr/0031-calculo-automatico-em-revisao-editavel.md) substitui os passos manuais de conclusão, reabertura e recálculo dos ciclos. A finalização continua manual no inventário.

Status: entendimento de dominio confirmado para o issue #17.

## Contextualização da atualidade em 13/10/2026

O corpo abaixo preserva o contrato original do #17. A [spec de simplificação](simplificacao-preenchimento-fatores-personalizados.md) e a [matriz integrada #54–#65](../implementacao/matriz-fatores-personalizados.md) refinam “corresponde integralmente ao Documento agrícola”: a correspondência é com a projeção efetivamente consumida por cada motor, incluindo valores, unidades/bases, escolhas, origens, referências, versões de adaptador/motor/grafo e dependências relevantes.

Citações descritivas sem efeito, consulta de ajuda e valores guardados inativos não invalidam resultados. Ativar/desativar, selecionar/deselecionar ou editar um ajuste invalida consumidores e dependentes somente quando muda a decisão efetivamente consumida; ativar sem seleção conserva referências. Ajuste ativo vazio permanece pendente, sem substituição silenciosa. Diagnóstico, preparação, resumo e assinatura usam a mesma resolução por família, respeitando herança territorial e sem inventar referências.

As regras de recálculo mínimo, versões obrigatórias, falhas independentes, recortes obrigatórios, contribuição numérica mínima e prévia permanecem. Compatibilidade de assinatura não torna rascunho elegível para a prévia. Oficial e Snapshots históricos não são reescritos; cópia/correção conserva contexto e catálogos originais e não leva resultados como atuais. Salvar e consultar requisitos/ajuda continuam sem executar motores. As antigas pendências exclusivamente por citação não são requisitos novos de conclusão ou finalização.

## Objetivo

Este documento define quando um Ciclo pode ser concluido, como os motores aplicaveis sao executados, quando um resultado deixa de ser atual, como ocorre o recalculo e quais dados entram na Previa e no Resultado consolidado do Inventario. O criterio central e simples: nenhum resultado produzido com dados anteriores pode ser apresentado como atual.

O contrato complementa o [contrato persistente do issue #14](./contrato-persistente-issue-14.md), usa o [mapa de entradas e motores do issue #16](../pesquisa-planilha/Mapa%20de%20entradas%20compartilhadas%20do%20MVP.md) e preserva as formulas existentes. Exportacao PDF/ICV segue o [contrato do issue #18](../contrato-pdf-icv-mvp.md).

## Fronteiras do modelo

Tres dimensoes permanecem separadas:

1. o estado agricola do Ciclo: `RASCUNHO`, `CONCLUIDO` ou `DESCARTADO`;
2. a situacao de cada motor: `PENDENTE`, `ATUAL`, `DESATUALIZADO`, `COM_ERRO` ou `NAO_APLICAVEL`;
3. a Prontidao da revisao, sempre derivada e nunca persistida como estado manual.

Concluir um Ciclo nao significa que todos os calculos tiveram sucesso. Um erro de motor nao reabre o Ciclo. Da mesma forma, possuir um Snapshot bem-sucedido nao significa que seu resultado ainda seja atual.

## Registros persistentes necessarios

### Lote de calculo

Cada comando de Conclusao ou Recalculo persiste um Lote de calculo contendo:

- Revisao, Ciclo e suas versoes esperadas;
- chave idempotente, autor e horarios;
- versoes do grafo de dependencias, adaptadores e catalogos;
- um desfecho para cada motor avaliado;
- referencias para Snapshots ou Avaliacoes de aplicabilidade.

O lote e todos os seus efeitos confirmam ou sofrem rollback juntos. Nao existe lote parcial.

### Avaliacao de aplicabilidade

Para cada motor avaliado, o sistema persiste regra e versao, fatos considerados, decisao e motivo. Os desfechos possiveis no lote sao:

| Desfecho | Significado | Snapshot |
| --- | --- | --- |
| `EXECUTADO` | O motor foi invocado e terminou com sucesso ou erro deterministico | Sim |
| `NAO_APLICAVEL` | A regra concluiu que o motor nao participa do Ciclo | Nao |
| `INDETERMINADO` | Faltam fatos para decidir a aplicabilidade | Nao |
| `BLOQUEADO_POR_DEPENDENCIA` | Uma dependencia aplicavel nao possui resultado atual | Nao |

Somente execucao efetiva cria Snapshot. O Assistente tecnico nao escolhe motores nem pode marcar manualmente `NAO_APLICAVEL`.

### Snapshot de calculo

Cada tentativa de motor cria um Snapshot imutavel com entrada validada, contexto congelado, versoes, subexecucoes territoriais, resultado ou erro, autoria e horario. Falha em qualquer recorte obrigatorio torna a tentativa inteira malsucedida; subtotais daquele motor nao entram na Previa.

O ultimo sucesso conhecido permanece consultavel mesmo depois de invalidado, mas nunca entra em totais sem tambem satisfazer o contrato de Resultado atual do motor.

### Contribuicao de resultado

Cada resultado bruto e cada Declaracao ambiental projetavel sao adaptados para Contribuicoes de resultado canonicas. Cada contribuicao registra:

- origem exata: motor e Snapshot ou Declaracao ambiental;
- versao do adaptador e do mapeamento;
- codigo e versao semantica do fluxo;
- tipo, substancia, Regiao, compartimento, subcompartimento e direcao;
- quantidade absoluta, unidade canonica e base temporal;
- area de atividade, producao real, produto de referencia e regra de alocacao usados na normalizacao;
- proveniencia `CALCULADA` ou `DECLARADA`;
- classificacao canonica ou diagnostica;
- mapeamento `VALIDADO`, `PROVISORIO` ou `AUSENTE`.

As contribuicoes sao a fonte de verdade dos totais. Qualquer materializacao da Previa ou do consolidado e reconstruivel e vinculada a versao exata da Revisao.

## Estados e comandos do Ciclo

| Origem | Comando | Destino | Efeitos |
| --- | --- | --- | --- |
| inexistente | Iniciar | `RASCUNHO` | Cria Documento agricola incompleto e numero sequencial |
| `RASCUNHO` | Autosave | `RASCUNHO` | Persiste incompletude; nao executa motores e nao exige contribuicao numerica |
| `RASCUNHO` | Concluir | `CONCLUIDO` | Valida obrigatorios, cria Lote e executa sincronamente os motores aplicaveis |
| `CONCLUIDO` | Recalcular | `CONCLUIDO` | Executa somente o fechamento minimo de motores nao atuais e seus dependentes |
| `CONCLUIDO` | Reabrir | `RASCUNHO` | Invalida imediatamente a atualidade dos resultados afetados, preservando Snapshots |
| `RASCUNHO` | Descartar | `DESCARTADO` | Retira o Ciclo da prontidao e dos resultados sem apagar dados |
| `DESCARTADO` | Restaurar | `RASCUNHO` | Restaura Documento e identidade enquanto a Revisao for editavel |

Um Ciclo concluido nao pode ser editado nem descartado diretamente. Primeiro deve ser reaberto.

## Conclusao e execucao sincrona

Concluir o Ciclo executa uma unica transacao:

1. valida ownership, versoes esperadas e idempotencia;
2. valida cultura, periodo, area, producao, territorialidade e campos obrigatorios;
3. exige ao menos uma contribuicao ambiental calculavel ou uma Declaracao ambiental completa;
4. deriva aplicabilidade e dependencias por regras versionadas;
5. adapta as entradas agricolas aos DTOs tecnicos dos motores;
6. executa os motores independentes possiveis na ordem do grafo;
7. persiste Lote, Avaliacoes, Snapshots, ponteiros, Contribuicoes e auditoria;
8. confirma o Ciclo como `CONCLUIDO` mesmo quando houver erro deterministico de motor.

`OUTRO` e `SEM_PROJECAO_AMBIENTAL` podem satisfazer a contribuicao declarativa minima do Ciclo. Isso nao implica Prontidao da revisao.

Falha de infraestrutura provoca rollback integral. O cliente pode repetir o comando com a mesma chave idempotente. Nao existem fila, job duravel, estado persistente “Em execucao”, cancelamento ou repeticao automatica de motor no MVP.

## Dependencias entre motores

### Reconciliação das composições legadas de nitrogênio (#42)

Novas execuções preservam as somas literais de D798/D797 em `somaNumericaLegada`, com `validacao=DIAGNOSTICO_LEGADO`, e acrescentam `reconciliacao` em `composicoes-legadas-v2`. A reconciliação só recebe `quantidadeComposta` quando suas parcelas completas vêm do mesmo Ciclo/lote e cobrem a mesma área. Registra intervalo, Talhões, ocorrências, Snapshots e conversões. Sua função é conferir compatibilidade; não cria contribuição canônica nem agrega Ciclos.

- NOx: massa absoluta de NO₂ do motor mais NOx da queima como NO multiplicado por `46/30`; base comum `NOX_COMO_NO2`. D54 por hectare e NOx original continuam rastreáveis.
- N₂O: massa anual do solo mais a massa de cada queima uma vez. A convenção suportada exige exatamente um ano civil completo; intervalos curtos, cruzando anos ou multianuais recebem `PERIODO_ANUAL_INCOMPATIVEL`, sem rateio ou total composto.
- Ausência/erro de uma parcela recebe `PENDENTE_COMPONENTE_OBRIGATORIO`; área incompatível recebe `ESCOPO_TERRITORIAL_INCOMPATIVEL`. Ausência não vira zero. Uma declaração explícita de não ocorrência em outro Talhão integra a cobertura, mas não a lista de eventos.
- `COMPATIVEL` refere-se somente às bases desta projeção, dentro do período declarado. Não certifica medições de campo nem autoriza a publicação integral da Revisão. O calendário é decisão do produto documentada no [ADR 0026](../adr/0026-composicoes-legadas-exigem-bases-explicitas.md).
- Snapshots v1 permanecem imutáveis e legíveis, inclusive com as antigas pendências de fonte. Somente nova execução produz v2. Motores e contribuições originais mantêm fórmulas, identidades e valores.

### Ordem de execução

A ordem minima confirmada e:

```text
normalizar contexto e aplicacoes
  -> Amonia
     -> NO2
     -> N2O
  -> Nitrate Leaching
     -> N2O
```

NO2 consome componentes atuais de Amonia. N2O consome componentes atuais de Amonia e Nitrate Leaching; N2O nao depende de NO2.

Motores independentes continuam quando outro falha. Um dependente sem pre-requisito atual recebe `BLOQUEADO_POR_DEPENDENCIA`, sem Snapshot ficticio. A falha e seus bloqueios impedem a Prontidao da revisao.

## Atualidade e invalidacao

Um Snapshot e atual somente quando ainda corresponde integralmente ao Documento agricola, ao contexto congelado, aos catalogos, adaptadores, dependencias e versao obrigatoria do motor.

| Mudanca | Efeito minimo |
| --- | --- |
| Entrada exclusiva de um motor | Invalida esse motor e seus dependentes transitivos |
| Entrada agricola compartilhada | Invalida todos os motores consumidores e seus dependentes |
| Area, producao, cultura ou periodo do Ciclo | Exige reabertura e invalida todos os resultados que usam o dado |
| Contexto da Revisao ou do Talhao | Invalida somente consumidores; mudanca que rompe invariante exige reabertura |
| Nova versao obrigatoria de motor | Invalida resultados antigos apenas em Revisao rascunho |
| Atualizacao explicita de catalogo | Invalida resultados e projecoes afetados |
| Revisao finalizada | Nunca e recalculada ou reescrita por mudanca posterior |

Invalidar nao apaga Snapshot nem ultimo sucesso conhecido. O ponteiro historico pode permanecer, mas a situacao corrente passa imediatamente a `DESATUALIZADO` e sua contribuicao sai dos totais.

## Recalculo minimo

Recalculo e permitido somente para Ciclo `CONCLUIDO` com ao menos um motor aplicavel `PENDENTE`, `DESATUALIZADO` ou `COM_ERRO`. O sistema calcula automaticamente:

1. os motores nao atuais;
2. suas dependencias necessarias ainda nao atuais;
3. seus dependentes transitivos;
4. nenhum motor independente que ja esteja `ATUAL`.

O usuario nao seleciona motores. Cada recalculo cria novo Lote e novos Snapshots para as execucoes realizadas; nunca modifica os anteriores.

## Previa parcial

A Previa pertence exclusivamente a Revisao rascunho e informa sua identidade e numero. Ela inclui nos totais somente Contribuicoes de resultado atuais de Ciclos `CONCLUIDO`.

| Situacao | Entra no subtotal validado | Apresentacao |
| --- | --- | --- |
| Contribuicao atual com mapeamento `VALIDADO` | Sim | Total e detalhe |
| Contribuicao atual com mapeamento `PROVISORIO` | Nao | Estimativa separada |
| Mapeamento `AUSENTE` | Nao | Detalhe tecnico e contagem de ausencia |
| Resultado `PENDENTE`, `DESATUALIZADO` ou `COM_ERRO` | Nao | Situacao, motivo e acao de retomada |
| Ultimo sucesso conhecido nao atual | Nao | Historico, com data e motivo da exclusao |
| Declaracao `SEM_PROJECAO_AMBIENTAL` | Nao | Secao declarativa, sem subtotal e sem zero |
| Declaracao `OUTRO` | Nao | Secao declarativa e bloqueio de publicacao |
| Ciclo `RASCUNHO` ou `DESCARTADO` | Nao | Fora dos totais; rascunho aparece como pendencia de fluxo |

A Previa informa quantos Ciclos e motores estao incluidos, pendentes, com erro, desatualizados ou nao aplicaveis. Ela nunca cria Resultado oficial, PDF, ICV ou URL de download.

## Contribuicao numerica minima

Uma Revisao somente pode ser finalizada quando possuir ao menos uma Contribuicao de resultado atual, valida e numerica.

Conta para esse requisito:

- resultado positivo calculado ou declarado com mapeamento validado;
- zero legitimamente produzido por execucao aplicavel e completa.

Nao conta:

- campo ausente;
- valor fabricado para completar o resultado;
- `NAO_OCORREU`;
- `NAO_APLICAVEL`;
- Declaracao `SEM_PROJECAO_AMBIENTAL`;
- mapeamento `PROVISORIO` ou `AUSENTE`.

Enquanto o requisito nao for satisfeito, a Previa informa `SEM_CONTRIBUICOES_NUMERICAS` apenas como orientacao. Autosave e Conclusao do ciclo continuam permitidos. A tentativa de Finalizacao do inventario e bloqueada.

A orientacao leva a primeira entrada agricola incompleta capaz de tornar um motor aplicavel, seguindo a ordem do fluxo do Ciclo. A interface nunca oferece seletor de motor tecnico.

## Declaracoes ambientais e residuos solidos

> Decisão posterior (24/09/2026): a [ADR 0029](../adr/0029-residuos-mantem-declaracao-livre-da-planilha.md) substitui, para resíduos, catálogo de tipos e a categoria OUTRO por nome livre como na planilha. A referência manual é versionada, a natureza continua explícita e nomes iguais não autorizam agrupamento. Os requisitos de catálogo/OUTRO abaixo registram o contrato original.

Declaracao ambiental nao cria motor nem Snapshot. Quando possui identidade e mapeamento validado, pode originar Contribuicao de resultado com proveniencia `DECLARADA`.

Para Residuos Solidos:

- a natureza e explicitamente `APLICADO_AO_SOLO` ou `GERADO_PARA_DESTINO`;
- somente `APLICADO_AO_SOLO` pode usar o compartimento agricola legado;
- tipo e agrupamento usam identificador e versao do catalogo, nunca rotulo livre;
- `OUTRO` pode permanecer em Ciclo concluido, mas bloqueia a publicacao da Revisao;
- tipo catalogado `GERADO_PARA_DESTINO` sem fluxo aplicavel fica `SEM_PROJECAO_AMBIENTAL` e nao bloqueia por si so;
- uma nova versao do catalogo so e adotada por Atualizacao explicita do contexto em Revisao rascunho;
- Revisao oficial nunca muda quando o catalogo evolui.

O dominio nao limita declaracoes. O perfil compativel com o workbook aceita no maximo cinco fluxos distintos mapeados depois da consolidacao do escopo exportado. A Previa informa `LIMITE_RESIDUOS_LEGADO_EXCEDIDO`, e somente essa projecao e bloqueada, sem truncamento.

## Consolidacao deterministica

Contribuicoes absolutas so podem ser agrupadas quando coincidem:

- codigo e versao semantica do fluxo;
- tipo e substancia;
- Regiao, compartimento e subcompartimento;
- direcao e unidade canonica;
- base temporal;
- identificador e versao do catalogo, quando declaradas.

Motor, Snapshot, Ciclo e Talhao preservam proveniencia e filtros, mas nao fragmentam um total absoluto semanticamente igual. Total e parcelas diagnosticas nunca sao contados juntos.

Regras de normalizacao:

- primeiro somar quantidades absolutas compativeis;
- por hectare, usar a area de atividade congelada de cada Ciclo;
- por produto, usar a producao real congelada do Ciclo;
- no consolidado, somar numeradores e denominadores compativeis e recalcular a razao;
- nunca calcular media de indicadores;
- nunca somar bases anuais, de evento ou de Ciclo sem compatibilidade explicita;
- nunca ratear automaticamente uma taxa anual pela duracao do Ciclo;
- quantidade negativa calculada ou declarada e invalida e bloqueia publicacao;
- remocao usa quantidade positiva e direcao propria.

## Prontidao e finalizacao

A Prontidao da revisao e derivada. Finalizar exige simultaneamente:

- ao menos um Ciclo ativo;
- todos os Ciclos ativos `CONCLUIDO`;
- ao menos uma Contribuicao de resultado atual, valida e numerica;
- todo motor aplicavel `ATUAL`;
- nenhum motor pendente, indeterminado, bloqueado, com erro ou desatualizado;
- todas as contribuicoes obrigatorias validas;
- todos os mapeamentos obrigatorios `VALIDADO`;
- nenhuma Declaracao ambiental bloqueante, incluindo `OUTRO`;
- nenhuma quantidade negativa ou temporalidade indeterminada;
- versoes esperadas da Revisao e de todos os Ciclos ainda correntes.

Finalizar e atomico e idempotente, nao recalcula motores e torna a Revisao imutavel. O Resultado oficial deriva exclusivamente dessa Revisao. Se existir nova Revisao rascunho depois disso, sua Previa e consultada separadamente e nunca e somada ou usada como fallback do oficial.

## Contrato recomendado de comandos e consultas

| Operacao | Efeito principal |
| --- | --- |
| `PUT /api/ciclos/{id}/documento` | Autosave com `versaoEsperada` e `chaveIdempotente`; nunca calcula |
| `POST /api/ciclos/{id}/conclusao` | Valida, cria Lote e executa motores aplicaveis |
| `POST /api/ciclos/{id}/recalculos` | Executa o fechamento minimo do grafo |
| `POST /api/ciclos/{id}/reabertura` | Volta a rascunho e invalida resultados afetados |
| `GET /api/revisoes/{id}/previa` | Retorna totais, declaracoes, estados, historico e orientacoes |
| `POST /api/revisoes/{id}/atualizacoes-contexto` | Compara e adota explicitamente catalogos ou contexto atuais |
| `POST /api/revisoes/{id}/finalizacao` | Valida a prontidao e publica o Resultado oficial |

Falhas de dominio usam `422`; conflitos de versao ou idempotencia usam `409`; ausencia ou falta de ownership nao revela existencia indevida do recurso. Respostas de leitura apresentam rotulos naturais e preservam codigos estaveis para a interface.

## Forma minima da consulta de Previa

```text
revisao
resultadoOficialSeparado
resumoCiclos
resumoMotores
subtotalValidado
estimativaProvisoria
declaracoesSemProjecao
bloqueiosPublicacao
orientacoes
historicoResultadosExcluidos
```

Cada item de motor informa situacao corrente, ultima tentativa, ultimo sucesso conhecido, contribuicao atual e motivo. Um ultimo sucesso desatualizado nunca ocupa o campo de contribuicao atual.

## Cenarios minimos de aceitacao

1. Autosave incompleto persiste sem executar motor.
2. Conclusao valida cria um unico Lote e um desfecho para cada motor avaliado.
3. Repetir a mesma chave e conteudo nao duplica Lote, Snapshot ou auditoria.
4. Mesma chave com conteudo diferente ou versao concorrente rejeita o comando inteiro.
5. Falha deterministica de um motor preserva sucessos independentes e bloqueia dependentes sem Snapshot ficticio.
6. Falha de infraestrutura nao deixa Ciclo concluido, Lote ou Snapshot parcial.
7. Reabrir um Ciclo retira imediatamente seus resultados afetados dos totais.
8. Recalculo executa motores nao atuais e dependentes transitivos, sem repetir motor independente atual.
9. Ultimo sucesso conhecido desatualizado aparece apenas no historico.
10. Previa soma apenas contribuicoes atuais e validadas de Ciclos concluidos.
11. Mapeamento provisorio aparece em estimativa separada; ausente nao vira zero.
12. Zero legitimamente calculado entra no total e satisfaz a contribuicao numerica minima.
13. Campo ausente, `NAO_OCORREU`, `NAO_APLICAVEL` e `SEM_PROJECAO_AMBIENTAL` nao satisfazem o minimo numerico.
14. `SEM_CONTRIBUICOES_NUMERICAS` nao bloqueia autosave ou Conclusao do ciclo, mas bloqueia Finalizacao do inventario.
15. A orientacao numerica abre a primeira entrada agricola incompleta e nunca um seletor de motor.
16. `OUTRO` permite concluir o Ciclo, aparece na Previa e bloqueia a publicacao da Revisao.
17. Atualizacao de catalogo so altera Revisao rascunho depois de confirmacao explicita.
18. Mais de cinco fluxos distintos de residuos bloqueiam somente a projecao legada e nunca sao truncados.
19. Consolidacao soma absolutos compativeis e recalcula indicadores; nunca calcula media de razoes.
20. Quantidade negativa invalida a contribuicao; remocao permanece positiva com direcao propria.
21. Finalizacao exige todos os Ciclos concluidos, todos os motores aplicaveis atuais e nenhum bloqueio de publicacao.
22. Resultado oficial e Previa de nova Revisao permanecem separados.

## Sequencia recomendada de implementacao

1. Implementar as identidades persistentes do issue #14 e o Documento agricola versionado.
2. Implementar Avaliacao de aplicabilidade, Lote de calculo e estados por motor.
3. Adaptar as entradas compartilhadas do issue #16 sem alterar formulas.
4. Implementar o orquestrador sincrono e o grafo versionado de dependencias.
5. Implementar Contribuicoes de resultado e seus mapeamentos versionados.
6. Implementar invalidacao seletiva e Recalculo minimo.
7. Implementar a consulta reconstruivel de Previa e a consolidacao canonica.
8. Implementar Prontidao da revisao e Finalizacao atomica.
9. Integrar a interface com estados, orientacoes e historico legiveis.
10. Cobrir os cenarios de aceitacao com testes unitarios, de integracao e de navegador.

## Compatibilidade com a implementacao atual

O backend auditado ainda usa um `CadastroEmissao` com exatamente um `tipo_calculo` e um `entrada_json`; nao representa uma Revisao com varios Ciclos e motores. O salvamento atual pode validar e executar motor, portanto nao satisfaz o autosave parcial. Existe Snapshot por calculo e resultado ativo, mas nao existem Lote de calculo, grafo persistido, Contribuicao de resultado canonica, Previa multimotor, consolidacao de Revisao ou recalculo minimo.

`RESIDUOS_SOLIDOS` ja e `DADO_DECLARADO` e nao calculavel, mas o DTO atual usa tipo livre e nao possui natureza, catalogo versionado ou situacao de projecao. Essas lacunas devem permanecer explicitas; o contrato nao declara como implementado o que ainda nao existe.

## Fora do escopo

- alterar formulas ambientais ou fatores dos motores existentes;
- calcular categoria de impacto ou total generico em CO2e;
- permitir escolha manual de motores ou dispensa de calculo;
- executar motores em fila ou servico externo sem necessidade comprovada;
- gerar os bytes de PDF/A ou do pacote ICV, tratados pelo issue #18;
- recalcular ou migrar silenciosamente Revisoes oficiais.

## Criterio de encerramento

O issue #17 esta contratualmente resolvido quando backend e interface compartilham esta maquina de estados, nenhum resultado desatualizado pode aparecer como atual, toda inclusao ou exclusao da Previa e deterministica, o recalculo executa o fechamento minimo do grafo e a Finalizacao do inventario exige uma Revisao completa, numerica e publicavel.
