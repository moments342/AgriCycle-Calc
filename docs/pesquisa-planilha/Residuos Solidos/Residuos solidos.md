# Residuos solidos

> Atualização de 24/09/2026: a ADR 0029 substitui a exigência de catálogo e OUTRO por nome livre conforme decisão do usuário para a issue 34. A evidência da planilha abaixo permanece válida.

Fonte auditada: `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`.

## Tratamento real na planilha

O bloco `BR - Calc!B310:C317` oferece cinco posicoes manuais. `B313:B317` recebe o nome do residuo e `C313:C317` recebe a quantidade em `kg/ha`. Essas celulas nao possuem formula, fator ou validacao de lista.

O `BR - LCI` consome as cinco declaracoes diretamente:

| Linha ICV | Nome | Para 1 ha | Para 1 kg de produto |
| --- | --- | --- | --- |
| `1332` | nome de `BR - Calc!B313` ou `Solid Waste 1` | `BR - Calc!C313` | `D1332 / D14` |
| `1333` | nome de `BR - Calc!B314` ou `Solid Waste 2` | `BR - Calc!C314` | `D1333 / D14` |
| `1334` | nome de `BR - Calc!B315` ou `Solid Waste 3` | `BR - Calc!C315` | `D1334 / D14` |
| `1335` | nome de `BR - Calc!B316` ou `Solid Waste 4` | `BR - Calc!C316` | `D1335 / D14` |
| `1336` | nome de `BR - Calc!B317` ou `Solid Waste 5` | `BR - Calc!C317` | `D1336 / D14` |

As linhas ficam abaixo do cabecalho `BR - LCI!C1325 = Emissions to agricultural soil, kg`. `F:J` recebe a Pedigree Matrix. A aba `Emissions Comparison` volta a consumir os nomes e as quantidades por hectare e por quilograma de produto em `A752:M756`.

O par duplicado `BR - Calc (2)` e `BR - LCI (2)` repete as quantidades, mas as formulas dos nomes em `BR - LCI (2)!C1332:C1336` apontam para `BR - Calc`, nao para `BR - Calc (2)`. Essa inconsistencia nao deve ser reproduzida no produto.

## O que a planilha nao faz

Nao existe:

- motor de calculo;
- fator de emissao;
- conversao da quantidade declarada;
- taxonomia do residuo;
- tratamento ou destino;
- distincao entre residuo gerado e residuo aplicado ao solo.

A quantidade e copiada diretamente ao ICV. Portanto, Residuos Solidos e uma declaracao ambiental com fluxo ICV direto, nao uma emissao calculada.

## Regra para o produto

- persistir uma Declaracao ambiental versionada com identificador e versao do catalogo de residuos, natureza `APLICADO_AO_SOLO` ou `GERADO_PARA_DESTINO`, quantidade em `kg/ha`, tratamento ou destino e observacao;
- nao criar motor nem Snapshot de calculo;
- adaptar a declaracao para Contribuicao de resultado somente quando o mapeamento de fluxo e compartimento estiver validado; apenas `APLICADO_AO_SOLO` pode usar o compartimento de solo agricola legado;
- preservar `DECLARADA` como proveniencia da contribuicao;
- bloquear quantidade negativa; zero segue o contrato especifico da declaracao;
- agrupar somente declaracoes com o mesmo identificador e a mesma versao do catalogo, alem das demais dimensoes ambientais compativeis; rotulos livres nunca estabelecem identidade;
- permitir `OUTRO` com descricao livre na Revisao rascunho e concluir o Ciclo com essa declaracao, mas manter seu mapeamento `AUSENTE` e bloquear a publicacao enquanto ele nao for substituido, removido ou reconhecido por uma versao futura do catalogo;
- classificar um tipo catalogado `GERADO_PARA_DESTINO` sem fluxo ambiental aplicavel como `SEM_PROJECAO_AMBIENTAL`, sem bloqueio individual de publicacao, sem entrada nos totais e sem valor zero;
- permitir a Conclusao do ciclo quando uma Declaracao ambiental completa for sua unica contribuicao, inclusive `OUTRO`, apresentando-a separadamente na Previa se estiver sem projecao;
- exigir ao menos uma contribuicao numerica atual e valida na Revisao para finalizar o Inventario; zero legitimamente calculado conta, mas campo ausente, `NAO_OCORREU`, `NAO_APLICAVEL` e declaracao sem projecao nao contam;
- se todas as contribuicoes estiverem sem projecao, informar `SEM_CONTRIBUICOES_NUMERICAS` como orientacao durante o preenchimento e bloquear somente a Finalizacao do inventario, direcionando a primeira entrada agricola incompleta capaz de tornar um motor aplicavel sem expor seletor tecnico;
- adotar reconhecimento de uma versao futura do catalogo somente por Atualizacao explicita do contexto em Revisao rascunho, sem alterar Revisoes oficiais;
- nao inferir natureza, emissao, fator ou compartimento a partir de tratamento, destino ou observacao informados;
- nao limitar a quantidade de declaracoes no dominio.

A planilha comporta cinco posicoes, mas esse limite e uma restricao do layout legado, nao evidencia suficiente para limitar o modelo de dominio. O perfil de projecao compativel com o workbook aceita no maximo cinco fluxos distintos mapeados depois da consolidacao do escopo exportado. A Previa informa `LIMITE_RESIDUOS_LEGADO_EXCEDIDO`, a exportacao revalida a regra e somente essa projecao e bloqueada; o consolidado canonico permanece disponivel sem truncar ou omitir declaracoes.

## Decisao de dominio

O workbook posiciona todo residuo declarado sob emissoes ao solo agricola. O produto aceita destinos mais amplos, como reciclagem, aterro ou logistica reversa, e por isso exige a natureza explicita `APLICADO_AO_SOLO` ou `GERADO_PARA_DESTINO`. Uma declaracao catalogada `GERADO_PARA_DESTINO` sem mapeamento ambiental permanece registrada e visivel como `SEM_PROJECAO_AMBIENTAL`, fora dos totais e sem representar zero; isso e distinto de `OUTRO`, que continua bloqueante por falta de identidade. Ela nao bloqueia por si so, mas um Inventario sem nenhuma contribuicao numerica nao pode ser finalizado.
