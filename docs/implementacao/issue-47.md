# Issue #47 — orientação da cadeia de nitrogênio

Implementação local de [#47](https://github.com/moments342/AgriCycle-Calc/issues/47), sobre `f4e5071ce91386102d0a42baf24b7f40df2e2c01`. A consulta opcional **Cálculos deste Ciclo**, entregue em #46, passa a detalhar Lixiviação de nitrato, NO₂ e N₂O no ar. O percurso agrícola continua sendo a fonte única de preenchimento.

## Contrato e limites

O `GET /api/trabalho/ciclos/{id}/requisitos-calculo` preserva autorização, leitura repetível, Documento salvo e versões de Ciclo/Revisão/schema; `avaliacaoVersao` passa a `requisitos-calculo-v2`. Não chama motores nem cria documentos, lotes, avaliações, snapshots, contribuições, auditoria ou versões. Não há migração de persistência. Documentos legados e Ciclos/Revisões históricos continuam com cobertura explícita `LEGADO`/`HISTORICO_PRESERVADO`, sem aplicar requisitos novos. As demais famílias conservam `NAO_DISPONIVEL`.

Aplicabilidade, suficiência dos dados e situação do resultado continuam independentes. A suficiência cobre os requisitos determináveis; não certifica as guardas matemáticas dos motores. A conclusão permanece autoritativa e aceita rascunhos agrícolas válidos mesmo que um motor não produza resultado. As regras de prontidão/finalização não foram ampliadas.

O registro `MotorCiclo` define o grafo: Amônia → NO₂ e N₂O; Lixiviação → N₂O. Não há NO₂ → N₂O. As dependências apresentam:

| Estado da dependência | Significado e ação |
|---|---|
| `FORNECEDOR_PENDENTE` | Há dado ausente/inválido no fornecedor; o destino aponta para o campo agrícola correspondente. |
| `A_EXECUTAR` | Fornecedor tem dados completos, sem resultado anterior; será tentado na conclusão, sem pedir NH₃/NO₃ manual. |
| `DISPONIVEL` | Resultado atual, reaproveitável segundo os mecanismos existentes. |
| `DESATUALIZADO` | Resultado anterior será reavaliado na conclusão. |
| `RESULTADO_INVALIDO` | Última tentativa não produziu resultado válido; mantém motivo anterior e acesso à orientação do fornecedor. |
| `FORNECEDOR_SEM_ESCOPO` | Não existe aplicação que produza Amônia no escopo exigido por N₂O. Explica a limitação do contrato atual, sem inventar emissão zero ou instruir a registrar aplicação inexistente. |

## Separação interna

- `DadosNitrogenioCiclo`: leitura, fontes, unidades, precedências, perfis congelados, frações e compatibilidade territorial compartilhadas entre diagnóstico e preparação. A extração inicial foi mecânica, após caracterizar os caminhos HTTP existentes.
- `RequisitosNitrogenioCiclo`: coleta todos os requisitos determináveis. Reutiliza os requisitos das aplicações de Amônia para dados comuns, separando N total de TAN, clima, pH e sazonalidade. Não chama preparação numérica nem motores para diagnosticar.
- `AdaptadorNitrogenioCiclo` e executores existentes: mantêm conversões, fórmulas, precisão, fatores, snapshots e guardas matemáticas. A fonte numérica de N total permanece a composição, jamais TAN.
- `ModuloNitrogenioCiclo`: reúne a coordenação das tentativas já existentes. `LoteCalculo` continua responsável pela transação, permissões, idempotência, snapshots, contribuições, atualidade e seleção de recálculo mínimo. O módulo não persiste.

Uma falha de Amônia não impede a tentativa independente de Lixiviação. Recorte obrigatório inválido não publica subtotal. As versões numéricas de motores/adaptadores, as projeções e as assinaturas de atualidade não foram modificadas.

## Matriz integral dos dados

As fontes científicas permanecem os documentos de [Lixiviação](../pesquisa-planilha/Nitrate%20Leaching/Nitrate%20Leaching.md), [NO₂](../pesquisa-planilha/NO2/NO2.md), [bases das composições](../pesquisa-planilha/NO2/Unidades%20e%20periodo%20das%20composicoes%20-%20issue%2042.md), [N₂O direto](../pesquisa-planilha/N2O%20Ar/N2O%20direto.md) e [N₂O indireto](../pesquisa-planilha/N2O%20Ar/N2O%20indireto.md). A matriz de [Amônia](issue-46.md) continua válida para o fornecedor. Nesta tabela, L = Lixiviação, O = NO₂, N = N₂O; o consumo indireto ocorre pelas dependências do grafo.

| Entrada | Condição, unidade e base | Origem / precedência e conversão preservada | Consumidores / destino | Evidência |
|---|---|---|---|---|
| Área, cultura, período, Talhões, declarações | ha positivos, datas e identidades válidas; validade agrícola já existente | Documento e contexto congelado; sem rateio automático | L/O/N; Perfil produtivo ou etapa por UUID | HTTP incompleto, conclusão e territorialidade |
| Produção por escopo | t ou kg; L exige produção positiva no mesmo escopo | Total consolidado ou parcela do Talhão; kg ÷ 1000, sem truncar precisão convertida | L → N; produção do escopo | HTTP `6.000123456 t`, produção distribuída; navegador três modos |
| Base fresca e fonte | `MASSA_FRESCA` e fonte explícita | Ciclo > Revisão; nenhuma inferência por cultura | L → N; confirmação e fonte em Dados ambientais | HTTP fonte/base ausentes; cadeia completa |
| Produto, dose, unidade, grupo mineral | Aplicação `INFORMADO`; dose ≥ 0 kg/ha ou L/ha | Registro único; catálogo congelado pelo nome; grupo validado no adaptador | L/O/N; aplicação por etapa/entrada/Talhão | Catálogo, manual e oráculos #27 |
| N total mineral e fonte | Catálogo reconhecido ou N manual 0–100% e fonte | N congelado prevalece; kg produto/ha × N/100. P/K continuam pertencendo ao contrato de Amônia, não ao N total de L | L/O/N; composição da aplicação | Urea 45%; cadeias e requisitos |
| Densidade mineral | kg/m³ > 0 quando dose em L/ha | L/ha × kg/m³ ÷ 1000; N total não consome densidade dispensada em dose mássica | L/O/N; densidade | Regressões de normalização |
| Grupo/tipo de esterco | Combinação reconhecida para categoria de N total | Mesma seleção persistida; tabela de categorias compartilhada com preparação | L/O/N; grupo/tipo | Fornecedor CATTLE_SLURRY falha sem apagar L |
| N total do esterco e fonte | Percentual explícito 0–100%; fonte obrigatória, inclusive zero | Composição × massa aplicada; TAN é somente a referência usada por Amônia | L/O/N; `esterco.percentualN` e `esterco.fonte` | Testes HTTP da cadeia e fornecedor com falha |
| Dose/densidade de esterco | kg/ha, t/ha, L/ha, m³/ha; densidade > 0 para volume | t × 1000; L × densidade/1000; m³ × densidade. Densidade extra para TAN líquido é requisito do fornecedor | L/O/N; aplicação | Regressões #27 e orientação de Amônia |
| Vinhaça: origem, teor, fonte, volume | PADRAO_BR ou MANUAL; kg N/m³ ≥ 0; fonte quando manual | Padrão 0,38 só após escolha explícita; L/ha ÷ 1000, mm × 10; zero manual preservado | L/O/N; aplicação | Oráculo 120 m³/ha; regressão de fonte/origem |
| Clima, pH, TAN, sazonalidade | Somente requisitos de Amônia; veja matriz #46 | Sem substituir N total nem bloquear L por ausência de clima/pH | Amônia → O/N; destino original do fornecedor | Amônia com falha e L válido; navegador contexto |
| Irrigação | mm/ano explícitos, ≥ 0, fonte | Medida própria do Ciclo; ausência não é zero | L → N; valor/fonte em Dados ambientais | Correção por teclado nos três tamanhos |
| Chuva | mm/ano e fonte quando manual | Revisão (`precipitacao`, depois campo legado) > fator regional congelado | L → N; referência no contexto | Navegador foca referência; regressão de contexto |
| Argila | % e fonte quando manual | Solo do Talhão > solo da Revisão > campo da Revisão > Ciclo > fator regional; resolução original preservada | L → N; referência de solo | HTTP origem `AJUSTE_REVISAO`, navegador Talhão; contexto #27 |
| Carbono orgânico | t C/ha e fonte quando manual | Mesma precedência de argila; não é perda anual de carbono | L → N; referência de solo | Regressões de contexto e oráculos |
| Raiz | m ou cm, fonte explícita | cm ÷ 100; mantém a unidade informada no diagnóstico | L → N; valor/unidade/fonte | HTTP 100 cm; navegador fonte pendente |
| N absorvido | kg N/ha ≥ 0, fonte | Medida própria do Ciclo | L → N; Dados ambientais | HTTP incompleto/completo e oráculos |
| Perfil dos resíduos | Cultura com perfil no catálogo congelado | Referência existente de matéria seca, resíduos acima/abaixo do solo e teores de N | L → N; cultura/referência | Milho e caracterização #27 |
| Matéria seca manual | fração ou %; fonte se informada | Fração percentual ÷ 100; ausência ou zero usa o perfil existente, mantendo o zero salvo visível | L → N; valor/fonte e referência separada | HTTP zero manual + referência 0,87 |
| Resíduos removidos | fração ou %, fonte; entrada explícita | 0–1 ou 0–100%; zero é válido | L → N; Dados ambientais | Completude e oráculos |
| Renovação anual | fração ou %; fonte se informada | Ausência usa padrão existente 1; não aplica duração do Ciclo | L → N; Dados ambientais | HTTP default 1 separado como referência |
| Perda de C do solo | t C, t C/ha, kg C, kg C/ha; fonte | kg ÷ 1000; extensivo ÷ área. Extensivo positivo não se replica em Talhões | L → N; valor/unidade/fonte | HTTP condicionais; navegador correção |
| Relação C/N | C/N ou razão; > 0 quando perda C positiva; fonte quando informada | Mesma medida alimenta preparação de L e N; não é pedida a partir de NH₃/NO₃ | L/N; valor e fonte | HTTP coleta simultânea; navegador foco |
| Pastejo CPP e SO | kg N ou kg N/ha explícitos, fontes | CPP + SO deriva total; kg N/ha × área para N; L usa soma por hectare. Extensivo positivo não se replica em Talhões | L/N; dois campos e fontes | Cadeia, territorialidade e ausência/zero |
| Área queimada e tipo | ha, declaração compartilhada; tipo quando área > 0 | Ocorrência canônica > legado; não ocorrência explícita preservada; fonte da ocorrência ou marcador já existente no motor | L/N; Queima por UUID; registro anterior exige migração explícita da UI | HTTP queima global positiva não replicada; regressão de queima |
| Limites de queima | Área ≤ escopo; queima positiva consolidada não se replica em Talhões | Mesma guarda compartilhada com preparação | L → N; Queima do escopo | Dois requisitos territoriais no HTTP, sem subtotal |
| Área/tipo de solo orgânico | ha e fonte; tipo quando área > 0 | Campo próprio de N₂O; tipo não exige fonte textual adicional no motor. Área global positiva em Talhões permanece bloqueada pelo contrato existente | N; valor/fonte/tipo | HTTP condição e limitação territorial; navegador foco do tipo |
| NH₃ mineral/orgânico | kg NH₃/ha do mesmo escopo | Resultado de Amônia originado no Ciclo; N usa componentes × área em base anual, sem rateio pelos dias | O/N; conferir fornecedor, sem campo manual | Dois fornecedores A_EXECUTAR; falha e escopo ausente |
| Nitrato técnico, N dos resíduos, N mineralizado | kg NO₃/ano e kg N/ha | Resultado técnico de L, não apenas parcela projetada no ICV; N multiplica N/ha pela área | N; conferir fornecedor | Oráculos #27 e independência de NO₂ |

Todas as medidas ambientais manuais informadas, inclusive zero, mantêm a exigência de fonte do adaptador. Fonte faltante e valor faltante são requisitos distintos quando determináveis. Os fatores herdados não são pedidos novamente. A base anual dos modelos não é repartida pela duração do Ciclo.

## Evidências e verificação

- Caracterização antes da extração: 52 testes aprovados (`Issue27NitrogenioIntegrationTest`, cadeia, contexto, correção e conclusão). Após a extração mecânica, 20 testes de cadeia/contexto aprovados.
- TDD pela interface HTTP: cobertura, múltiplas pendências, fornecedor com falha, incompatibilidade de escopo, defaults, precisão, fornecedor ausente no escopo e queima territorial. A rodada de `RequisitosNitrogenioIntegrationTest` + `CadeiaNitrogenioIntegrationTest` aprovou 19 testes. Após a revisão, dois testes adicionais demonstraram as falhas de fornecedor sem aplicação e destino da referência antes das correções.
- Oráculos literais: NO₂ `5.487066 kg`; nitrato técnico `304.103985 kg NO₃/ano`; N₂O `8.188783 kg` no cenário consolidado. Cenário distribuído sem queima: `310.761722` e `8.313204`, respectivamente. São valores da caracterização #27, não expectativas calculadas pelo diagnóstico.
- Navegador real: três modos (sem Talhões, com Talhões consolidado, distribuído) em 1440×1000, 768×1024 e 390×844; correção de irrigação, fonte da raiz, C/N e tipo de solo orgânico; teclado, foco, retorno, referência congelada, dependências e conclusão com os mesmos oráculos. A regressão #46 cobre respostas atrasadas, conflitos, contexto adotado em outra sessão, leitura administrativa e retomada.
- Vitest: 109 testes em 23 arquivos aprovados. TypeScript/Vite: build aprovado.
- Backend completo: 413 testes aprovados, sem falhas. Após corrigir os achados de revisão do diagnóstico, a rodada direcionada de requisitos de Amônia/nitrogênio aprovou 20 testes, incluindo os dois novos casos. Os totais se sobrepõem; não representam 433 testes diferentes.
- Navegador direcionado inicial: 36 casos aprovados (orientação de Amônia e nitrogênio). A execução completa teve **228 aprovações e três falhas entre 231 casos**: o teste antigo de Amônia usava um seletor de botão que passou a existir nos quatro artigos. O seletor foi delimitado ao artigo de Amônia, mantendo foco e oráculos originais. A rodada final aprovou **42/42 casos**: todos os cenários de orientação, os três de Amônia afetados e três novos de N total/fonte do esterco. Inclui os testes das correções de revisão em desktop, tablet e celular. Há evidência de aprovação dos 234 casos atuais entre as execuções, sem alegar uma nova execução integral de 234 casos.

Os testes de persistência usam **H2 em modo PostgreSQL**; esta entrega não certifica PostgreSQL nativo. Não amplia PDF/ICV, auditoria administrativa, MVP ou Cálculos anteriores. Logs locais em `.scratch/issue47-*.log`; [capturas selecionadas](evidencias-issue47/README.md) acompanham este documento. O `CONTEXT.md` local foi atualizado; permanece ignorado pelo Git, conforme a configuração existente.

Comandos reproduzíveis (na pasta pertinente):

```text
mvn test
mvn -Dtest=RequisitosNitrogenioIntegrationTest,CadeiaNitrogenioIntegrationTest test
npm test -- --run
npm run build
npm run test:e2e
npm run test:e2e -- tests/requisitos-nitrogenio.spec.ts tests/requisitos-calculo.spec.ts tests/amonia-ciclo.spec.ts
```

## Standards

Revisão obrigatória independente com GPT-6 Sol, esforço ultra: um achado de violação da regra de rótulos de domínio (`CONTEXT.md`). Enums e marcadores de origem apareciam literalmente ao expandir as referências. A apresentação passou a reutilizar rótulos agrícolas e traduzir marcadores de proveniência, preservando códigos e valores técnicos no contrato/persistência. A reavaliação confirmou a resolução, inclusive de `CATTLE_SLURRY`, sem outros problemas concretos. O teste de navegador verifica os rótulos e a preservação do enum e da composição pela leitura HTTP.

## Spec

Revisão obrigatória independente com GPT-6 Sol, esforço ultra: dois achados P2. A dependência prometia executar Amônia mesmo quando não havia aplicações; o destino de argila/Corg focava o Talhão genérico, inclusive quando a referência vinha da Revisão. As correções distinguem ausência declarada do fornecedor, escolhem o destino pela origem efetivamente consumida e mostram valor/fonte dos ajustes de solo do Talhão em elementos focáveis. Dois testes HTTP falharam antes e passaram depois; o navegador verifica foco/valor/fonte. A reavaliação confirmou os dois P2 resolvidos, sem problemas concretos remanescentes nesses achados.

Achados: Standards 1 corrigido; Spec 2 P2 corrigidos. Nenhum achado de revisão permanece aberto; as revisões estáticas não substituem os testes registrados acima.

## Entrega remota — 26/09/2026

- Após autorização do usuário, o commit de implementação `b09e82fa7341a96526cfc1693998ddf075c918c6` foi publicado na `main`. O SHA local e o remoto foram relidos e coincidiram após o push.
- A [issue #47](https://github.com/moments342/AgriCycle-Calc/issues/47) recebeu os nove critérios marcados e o relatório com commit, validações e limites; foi encerrada como `completed`. Estado e corpo foram relidos para confirmar.
- O [cartão do Trello](https://trello.com/c/9yx70cMT) recebeu o resumo da entrega, ficou com checklist 9/9, foi movido para **Concluídos** e marcado como completo. Descrição, lista, conclusão e cada item foram conferidos após as alterações.
- Na execução local posterior aos testes, o backend conectou ao PostgreSQL 18.4 e respondeu `UP`; o frontend respondeu HTTP 200. Isso é evidência de inicialização, não de execução da suíte em PostgreSQL nativo. Backend/frontend foram encerrados a pedido do usuário; as portas 8080 e 5173 ficaram livres.
- As alterações locais preexistentes foram preservadas fora dos commits. A etapa de entrega não executou novos testes nem alterou a implementação validada; este registro documental acompanha a publicação.
