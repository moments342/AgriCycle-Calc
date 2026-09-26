# Issue #46 — orientação de Amônia no Ciclo

Implementação de [#46](https://github.com/moments342/AgriCycle-Calc/issues/46), sobre `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`. A consulta opcional **Cálculos deste Ciclo** acompanha o preenchimento e a revisão final. Não constitui nova etapa nem altera os critérios agrícolas de conclusão.

## Contrato de leitura

`GET /api/trabalho/ciclos/{id}/requisitos-calculo` examina exclusivamente o Documento persistido. Retorna `cicloId`, `revisaoId`, `cicloVersao`, `revisaoVersao`, `schemaVersao`, `avaliacaoVersao = requisitos-calculo-v1`, `somenteLeitura`, `aviso` e `calculos`.

- Cada cálculo informa motor/nome/finalidade, cobertura, aplicabilidade, situação dos dados, situação do resultado, motivo, dependências, consumidores e requisitos.
- Cada requisito tem ID derivado do código e dos IDs de etapa/aplicação/Talhão, rótulo, finalidade, unidade, bases territorial e temporal, condição, situação, motivo, origem/valor/fonte, consumidores e destino (`secao`, `campo`, `etapaId`, `entradaId`, `talhaoId`). Validações agrícolas existentes também identificam a mensagem, porque o mesmo campo pode ter mais de uma pendência.
- `cobertura`: `DISPONIVEL` para Amônia em rascunho atual; `NAO_DISPONIVEL` para os demais motores; `LEGADO` para schema anterior a 10; `HISTORICO_PRESERVADO` para Ciclo/Revisão fora de rascunho. O endpoint não migra dados.
- `aplicabilidade`: `APLICAVEL`, `INDETERMINADA` ou `NAO_APLICAVEL`, independentemente da suficiência. Nos cálculos sem avaliação detalhada, `NAO_AVALIADA`.
- `situacaoDados`: `PENDENTES` ou `SUFICIENTES`; sem avaliação detalhada, `NAO_AVALIADOS`. Requisito ausente/inválido é pendência; valor disponível, referência, dispensa condicional e não ocorrência continuam distintos.
- `situacaoResultado`: `NAO_CALCULADO` quando não há avaliação registrada; caso contrário preserva a situação registrada, considerando desatualização do rascunho/contexto pelo mecanismo existente. Suficiência não declara resultado atual nem garante sucesso das verificações matemáticas.

A autorização usa o escopo existente de Projeto/Fazenda/Revisão, permitindo leitura administrativa e negando acesso a outro Assistente. A transação de consulta usa leitura repetível e não escreve versões, documentos, lotes, avaliações, snapshots, contribuições ou auditoria. Os testes comparam respostas e leituras públicas antes/depois, inclusive auditoria administrativa.

`MotorCiclo` continua sendo o registro único de motores, nomes e dependências. Amônia fornece resultados para NO₂ e N₂O no ar. A lista de consumidores dos requisitos inclui os consumidores compartilhados conhecidos e os dependentes de Amônia; não significa que sua orientação detalhada esteja implementada.

## Matriz dos dados consumidos

Todas as aplicações são lidas somente quando declaradas `INFORMADO`. Campos ausentes não são preenchidos com zero. As bases de área e produção correspondem ao mesmo Ciclo/recorte; datas não determinam clima ou sazonalidade.

| Dados / código | Condição e unidade/base | Origem e precedência | Consumidores e destino | Evidência principal |
|---|---|---|---|---|
| Área / `AREA`, `LIMITE_AREA` | ha positivos, dentro da área produtiva congelada | Documento e contexto da Revisão | Bases comuns dos motores; Perfil produtivo | Rascunho incompleto; regressão territorial |
| Produção / `PRODUCAO`, `PRODUCAO_TALHAO`, `DECLARACAO_PRODUCAO` | t ou kg positivos; total derivado quando distribuída; recorte sem colheita conserva resultado por área | Total informado ou soma das parcelas; a soma não recebe o limite de uma única entrada | Bases comuns; quantidade ou declaração do Talhão identificado por UUID | Regressão HTTP de parcelas incompletas, correção e literal 9,45; foco no navegador |
| Cultura, período, Talhões e parcelas de área | Identidades congeladas; datas dentro do Inventário; parcelas fecham a área | Validação agrícola existente (`VALIDADE_AGRICOLA`) | Preparação comum; Perfil produtivo e respectiva seção | Suítes de territorialidade e conclusão |
| Declarações da etapa/recorte/aplicação / `APLICACOES` | Ausência é indeterminada; não ocorrência precisa ser declarada | Documento salvo | Amônia e cadeia de nitrogênio; etapa/recorte por UUID | Ausência versus não ocorrência, distribuída no navegador |
| Produto / `PRODUTO` | Identificação da aplicação | Registro único compartilhado | Amônia, NO₂, nitrato, N₂O, metais; CO₂ fóssil em mineral; aplicação | Manual e catálogo |
| Dose e unidade / `DOSE`, `UNIDADE` | Decimal não negativo; zero permitido; até 6 casas e 18 inteiros | Documento; quantidade por hectare do Ciclo ou Talhão | Mesmos consumidores compartilhados; quantidade/unidade da aplicação | Dose vazia/zero; três modos territoriais |
| Grupo mineral / `GRUPO_MINERAL` | Enum do motor, distinto da composição | Escolha manual explícita | Amônia e dependentes; grupo da aplicação | Enum ausente e correção no editor |
| Composição / `COMPOSICAO` | kg nutriente/kg produto no catálogo | Catálogo de fertilizantes congelado prevalece sobre composição manual | Normalização compartilhada; produto da aplicação | Urea preservada com N = 0,45; sem redigitação |
| N, P₂O₅, K₂O / `N_MANUAL`, `P_MANUAL`, `K_MANUAL`, `FONTE_COMPOSICAO` | Produto fora do catálogo: cada percentual 0–100 e fonte; N alimenta NH₃, NPK completo atende o normalizador compartilhado | Teores e fonte manuais; zeros explícitos aceitos | Amônia/cadeia N, metais e CO₂ fóssil; composição da aplicação | Mistura manual N45/P0/K0; resultado literal 9,45 |
| Densidade mineral / `DENSIDADE_MINERAL` | kg/m³ positivos em L/ha; massa = L/ha × densidade / 1000 | Manual; dispensada em kg/ha se vazia; se preenchida mantém validação decimal preexistente | Conversões compartilhadas; densidade da aplicação | L/ha sem densidade e densidade zero; manual 1000 |
| Clima / `CLIMA` | Apenas mineral; COOL/TEMPERATE/WARM explícito | Revisão; nunca ecozona | Amônia e dependentes; contexto da Revisão | Contexto regional sem clima permanece ausente; comparar/adotar no navegador |
| pH e fonte / `PH`, `FONTE_PH` | Apenas mineral; 0–14, fonte de ajuste manual | Etapa > Talhão de aplicação distribuída > Revisão > referência regional congelada; precisão regional preservada | Amônia e dependentes; ajuste da etapa ou referência de contexto/Talhão | Regional 5,383696842944581, Revisão/Talhão 7,1, etapa zero e fonte ausente |
| Grupo animal e tipo / `GRUPO_ANIMAL`, `TIPO_ESTERCO` | Enum confirmado; combinações e limites científicos continuam no motor | Manual | Amônia e dependentes; aplicação de esterco | Esterco sólido e líquido; regressão numérica |
| Densidade do esterco / `DENSIDADE_ESTERCO` | kg/m³ positivos em L/ha ou m³/ha e em tipos líquidos, inclusive dose em massa | Manual | Conversão compartilhada da aplicação; campo densidade | Líquido em kg/ha exige densidade; sólido t/ha dispensa |
| Fator sazonal / `SAZONAL` | Percentual explícito 0–100; sem inferência por data | Manual | Amônia e dependentes; aplicação de esterco | Vazio, 101 inválido, zero válido e 100 |
| TAN / `TAN_ESTERCO` | kg TAN-N/t para sólidos ou kg TAN-N/m³ para líquidos | Referência AGRAMMON do método, por grupo/tipo; não é N total do esterco | Amônia e dependentes; referência do tipo de esterco | Bovino sólido 1 t/ha gera 0,683886 kg NH₃/ha |
| Volume da vinhaça / `DOSE`, `UNIDADE` | m³/ha direto; L/ha ÷ 1000; mm × 10 | Dose manual | Amônia e cadeia N; aplicação de vinhaça | 120 m³/ha padrão e 120000 L/ha manual |
| Origem e teor de N / `ORIGEM_N_VINHACA`, `N_VINHACA`, `FONTE_N_VINHACA` | Escolha explícita PADRAO_BR ou MANUAL; manual ≥ 0 kg N/m³ com fonte | 0,38 somente após escolher padrão; zero manual não aciona padrão; teor manual junto ao padrão precisa conciliação | Amônia e cadeia N; origem, teor e fonte da aplicação | Vazio; padrão 0,38; manual zero com fonte; literal 16,611429 no padrão |

Os fatores científicos (fatores minerais, parâmetros TAN/ER/Capp/Cx, 0,5 TAN e 0,6 volatilização da vinhaça, conversão 17/14) continuam nos motores existentes. A consulta descreve suas referências e os campos necessários; não executa fórmulas nem mantém uma cópia das tabelas de cálculo. Combinações de esterco não admitidas e demais guardas matemáticas continuam produzindo a tentativa de cálculo correspondente. Referências: `docs/pesquisa-planilha/amonia/Fertilizantes Minerais.md`, `Manure.md`, `vinhaca.md`, ADRs 0016, 0022 e 0026.

## Fronteiras de implementação

`RequisitosAmoniaCiclo` reúne regras de preenchimento, composição congelada e precedência do pH. O adaptador exige essa mesma avaliação antes da preparação. `ModuloAmoniaCiclo` coordena preparação, execução/restauração e retorna plano/tentativa. O `LoteCalculo` mantém a transação e toda a persistência, permissões, idempotência, concorrência, assinaturas de atualidade, recálculo mínimo e independência dos demais motores. Motores científicos, versões numéricas, projeções e estrutura dos snapshots não foram alterados. Não houve migração.

O formulário continua com seu único coordenador de autosave/retomada. `CalculosDoCiclo` só consulta após recibo de salvamento, oculta dados durante edição/conflito, valida identidades/versões e cancela a aceitação de respostas de consultas superadas. Confere também o contexto usado pelo editor; adoção em outra sessão exige reabrir o Inventário. A navegação usa os UUIDs, salva pelo coordenador existente, confirma retomada, foca o campo e oferece retorno à consulta. O pH de referência abre seu contexto; ajuste pendente abre o campo da etapa. Administrador, documentos antigos e histórico não recebem botões de alteração na consulta.

A preparação original não oferecia alteração posterior do clima. O fluxo existente de **Comparar contexto → Confirmar atualização** passou a aceitar `condicaoClimatica` opcional, tanto na comparação GET quanto no comando POST. Selecionar um clima não grava nada. A adoção continua exigindo digest da comparação, versão esperada e chave idempotente, preservando o contexto até a confirmação. O clima não é inferido automaticamente.

## Validação

Testes de integração públicos: `RequisitosCalculoIntegrationTest`. Testes de navegador reais: `Frontend/tests/requisitos-calculo.spec.ts`. As expectativas numéricas são literais, independentes da implementação: mineral 9,45; esterco 0,683886; vinhaça padrão 16,611429; soma orgânica 17,295315 kg NH₃/ha; zero manual preservado. O recálculo compara o snapshot/entrada normalizada anterior e confirma ausência de novo snapshot para Amônia atual.

As execuções desta entrega usam **H2 em modo PostgreSQL**; não constituem validação PostgreSQL nativo. A publicação e a atualização dos trackers foram autorizadas pelo usuário após a implementação local; o registro da entrega está abaixo.

Resultados de 26/09/2026:

- Caracterização inicial: 63 testes de conclusão, territorialidade e correção aprovados antes das alterações.
- Suíte completa do backend: 404 testes, sem falhas, erros ou skips. Depois dos ajustes da revisão, 56 testes de requisitos/territorialidade/correção passaram; após corrigir o destino da pendência agrícola de quantidade, os 10 testes HTTP de requisitos passaram novamente. Os totais se sobrepõem: não representam 470 testes diferentes nem uma segunda execução completa.
- Vitest: 109 testes em 23 arquivos aprovados. Build TypeScript/Vite aprovado.
- A execução completa inicial do navegador teve 201 aprovados e 15 falhas entre 216 casos. Nove falhas eram um seletor de texto ambíguo nos novos cenários, três eram um seletor antigo de clima e três exigiam atualizar a ação explícita de limpeza do teor manual antes de usar o padrão de vinhaça. Os seletores foram delimitados ao componente pertinente; as expectativas numéricas originais foram mantidas.
- Reexecução dos 33 cenários afetados: 30 aprovados e três timeouts na preparação do teste novo de produção distribuída, que tentava reabrir uma aba já ativa. Depois de usar o botão real **Voltar aos Ciclos**, os três casos passaram em desktop, tablet e celular. Assim, todos os 33 cenários afetados ficaram aprovados nas reexecuções. Com os demais 189 cenários da suíte inicial, há evidência de aprovação dos 222 casos atuais, distribuída entre execuções; não houve uma nova execução integral de 222 casos.
- Foram conferidos teclado, foco, rótulos, retomada e ausência de rolagem horizontal nas janelas 1440×1000, 768×1024 e 390×844. As [18 capturas selecionadas](evidencias-issue46/README.md) mostram pendências e dados suficientes nos três modos territoriais; a inspeção visual cobriu os três tamanhos.

Comandos reproduzíveis, dentro de `Backend` ou `Frontend`, respectivamente:

```text
mvn test
mvn -Dtest=RequisitosCalculoIntegrationTest,TerritorialidadeCicloIntegrationTest,CorrecaoCicloIntegrationTest test
npm test -- --run
npm run build
npm run test:e2e
npm run test:e2e -- tests/requisitos-calculo.spec.ts tests/meu-trabalho.spec.ts tests/amonia-ciclo.spec.ts --grep "requisitos-calculo|prepara Inventários independentes|login até prévia real"
```

No Windows desta execução, os testes de backend usaram o Maven 3.9.9 do cache do wrapper; o inicializador do navegador selecionou automaticamente o Maven 3.8.7 também disponível no cache. Vite/Playwright precisaram executar fora do sandbox para iniciar seus subprocessos; falhas `spawn EPERM` do ambiente não foram contabilizadas como testes aprovados. Os logs completos permanecem em `.scratch/issue46-*.log`; a documentação e as capturas selecionadas são versionadas.

## Standards

Revisão por subagente GPT-6 Luna, esforço máximo: nenhum achado de padrões documentados ou smell acionável. A revisão considerou as interfaces públicas, a separação entre avaliação e persistência e o registro único de motores.

## Spec

Revisão independente por subagente GPT-6 Luna, esforço máximo: dois achados P2, ambos corrigidos e reavaliados. Produção distribuída precisava de destinos para quantidade/declaração por Talhão; o estado de retorno do contexto precisava ser limpo na navegação comum para não reabrir o Ciclo. Foram acrescentados testes HTTP e de navegador. A inspeção visual identificou ainda uma pendência agrícola genérica de quantidade que apontava para produto; o destino foi corrigido e coberto pelo HTTP e pelo navegador.

Achados de revisão: Standards 0; Spec 2 P2 corrigidos, nenhum desses achados pendente. As revisões estáticas não substituem as execuções registradas acima.

## Entrega remota — 26/09/2026

- Código publicado em `main`: commits `94e86a2` e `3eeec516ef61168087790afbd6d578d0dacfb094`. O primeiro push levou também o ancestral local `b019e1e`, usado como base da implementação; o SHA `3eeec51` foi conferido em `HEAD` e na main remota após o envio.
- [Issue #46](https://github.com/moments342/AgriCycle-Calc/issues/46) atualizado com relatório, evidências e 10/10 critérios; encerrado como `completed` e relido para confirmar.
- [Cartão no Trello](https://trello.com/c/27BxfE3Y) atualizado com escopo, commits, testes e limites; checklist 10/10, lista **Concluídos**, cartão marcado como completo. Descrição, checklist, lista e conclusão foram conferidos após as alterações.
- O GitHub confirmou, por `blockedBy`, que #47–#52 têm somente #46 como dependência, agora encerrada. Os seis cartões foram atualizados e movidos de **Bloqueados** para **A Fazer**, mantendo seus critérios pendentes e os issues abertos.
- As alterações locais preexistentes ficaram fora dos commits desta entrega. Não foram executados novos testes nesta etapa, que publicou o código já validado e atualizou somente o registro de entrega.
