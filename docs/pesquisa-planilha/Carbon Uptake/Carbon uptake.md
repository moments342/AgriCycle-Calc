# Captura de carbono pelas plantas - WFLDB 2019

Este documento mapeia o calculo `Carbon Uptake - WFLDB 2019`, localizado nas linhas 218 a 222 do bloco BR.

O objetivo e registrar a formula ativa que calcula a captura de CO2 pelas plantas a partir do conteudo de carbono na materia seca vegetal.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario ou sobrescritas manuais.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Quando a formula puxa `Input Data!I`, a coluna `I` e o valor consolidado usado e a coluna `C` traz o nome real do item quando existir.
- Neste calculo, `Input Data!C14` esta vazio; o significado de `Input Data!I14` vem do contexto de `BR - Calc!B127`.

## Saida do bloco

Formula ativa:

```text
E222 = E221 * (44/12)
```

Em linguagem de dominio:

```text
CO2_capturado_kg_ha =
  carbono_na_materia_seca_kg_ha
  * (44 / 12)
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `CO2, uptake` | `E222` | Captura de CO2 pelas plantas | `kg/ha` |
| `Ccontent` | `E221` | Carbono contido na materia seca da planta | `kg C/ha` |

O fator `44/12` converte carbono para CO2.

## Saida usada no LCI

A linha LCI encontrada para este bloco e:

```text
BR - LCI!D30 = 'BR - Calc'!E222
```

Contexto da linha:

```text
BR - LCI!C30 = CO2, in air, kg
```

Ponto importante:

```text
Na planilha, o valor de captura sai positivo em E222 e entra em D30 como fluxo "CO2, in air".
```

O motor futuro deve decidir se a apresentacao ao usuario mostra esse valor como captura positiva ou como remocao/credito, mas o fato da planilha e `D30 = E222`.

## Parte 1 - conteudo de carbono na materia seca

Formula ativa:

```text
E221 =
  IFNA(
    IF(D221<>0,D221,0.475) * E129,
    0
  )
```

Em linguagem de dominio:

```text
Ccontent =
  fracao_carbono_materia_seca
  * rendimento_materia_seca_kg_ha
```

Com:

```text
fracao_carbono_materia_seca = D221 se D221 for diferente de 0; senao 0.475
rendimento_materia_seca_kg_ha = E129
```

Input direto:

| Celula | Descricao | Observacao |
| --- | --- | --- |
| `D221` | Fracao de carbono na materia seca vegetal | Se vazio ou `0`, a planilha usa `0.475` |

Ponto importante:

```text
D221 nao permite informar zero como valor efetivo, porque zero aciona o padrao 0.475.
```

## Parte 2 - rendimento anual de materia seca da cultura

`E221` depende de `E129`.

Formula ativa de `E129`:

```text
E129 = IF(E116="[Select]",0,E127*E128)
```

Em linguagem de dominio:

```text
rendimento_materia_seca_kg_ha =
  rendimento_fresco_kg_ha
  * fracao_materia_seca
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| cultura | `E116` | Tipo de cultura/forragem usado para buscar fatores FCR | lista |
| `Yield Fresh(T)` | `E127` | Rendimento fresco colhido da cultura | `kg fresh weight/ha` |
| `Dry matter fraction` | `E128` | Fracao de materia seca do produto colhido | adimensional, apesar de `F128` mostrar unidade divergente |
| `Crop(T)` | `E129` | Rendimento anual de materia seca | `kg d.m./ha` |

## Parte 3 - cultura usada na tabela FCR

Input direto:

```text
E116 = T = crop or forage type
```

Validacao rastreada:

```text
E116 = lista H1306:H1327
```

A formula usa `MATCH(E116,B1307:B1327,0)` para buscar os fatores na tabela `FCR_data`.

Lista rastreada:

```text
Alfafa
Barley
Beans and Pulses
Generic grains
Generic value
Grass-Clover Mixtures
Maize
Millet
N-fixing forages
Non-legume hay
Non-N-fixing gorages
Oats
Peanuts
Perennial grasses
Potatoes and Tubers
Rice
Rye
Sorghum
Soybeans
Spring wheat
Winter wheat
```

Ponto critico:

```text
Sugarcane nao aparece na lista `FCR_data` usada por este calculo.
```

Para cana-de-acucar, o motor futuro nao deve fingir que existe fator especifico na planilha. Sera preciso definir uma regra de produto: usar valor manual, usar uma categoria generica assumida, ou curar um fator tecnico externo.

## Parte 4 - rendimento fresco

Formula ativa:

```text
E127 = ' Input Data'!I14
```

Formula consolidada rastreada:

```text
Input Data!I14 = IF(F14<>0,F14,G14)
```

Leitura dos precedentes:

```text
Input Data!F14 = fonte tecnica/calculada, com cor #d8d8d8
Input Data!G14 = input manual, com cor #f2f2f2
Input Data!I14 = valor consolidado usado pelo calculo
```

Contexto:

```text
BR - Calc!B127 = Yield Fresh(T) = harvested fresh yield for crop T
BR - Calc!F127 = [ kg fresh weight ha-1]
```

Lacuna:

```text
Input Data!C14 esta vazio.
```

Ou seja, neste caso o nome real nao vem da coluna `C` do `Input Data`; ele vem do rotulo da celula que referencia `I14` no `BR - Calc`.

## Parte 5 - fracao de materia seca

Formula ativa:

```text
E128 =
  IFNA(
    IF(
      D128<>0,
      D128,
      INDEX(
        FCR_data,
        MATCH(E116,B1307:B1327,0),
        MATCH("Dry matter fraction of harvested product (DRY)",C1306:G1306,0)
      )
    ),
    0
  )
```

Em linguagem de dominio:

```text
fracao_materia_seca =
  D128 se D128 for diferente de 0;
  senao valor da tabela FCR_data para a cultura E116;
  senao 0 em caso de erro.
```

Input direto:

| Celula | Descricao | Observacao |
| --- | --- | --- |
| `D128` | Fracao de materia seca informada manualmente | Se vazio ou `0`, usa tabela FCR |

Ponto importante:

```text
D128 nao permite informar zero como valor efetivo, porque zero aciona a busca na tabela.
```

Inconsistencia de unidade:

```text
BR - Calc!B128 = Dry matter fraction
BR - Calc!F128 = [kg DM/ha*yr]
```

Pela formula `E129 = E127 * E128` e pelo cabecalho da tabela `Dry matter fraction of harvested product (DRY)`, `E128` funciona como fracao adimensional. O rotulo de unidade em `F128` parece incoerente com a formula ativa.

## Formula consolidada

```text
CO2_capturado_kg_ha =
  (
    (D221 se D221 <> 0; senao 0.475)
    *
    (
      0 se E116 = "[Select]";
      senao InputData_I14
            *
            (D128 se D128 <> 0; senao fracao_materia_seca_FCR(E116))
    )
  )
  * (44/12)
```

## Inputs recomendados para o usuario

Fluxo recomendado:

```text
Qual cultura esta sendo avaliada?
Qual foi a produtividade/rendimento fresco em kg/ha?
Deseja informar a fracao de materia seca manualmente?
Deseja informar a fracao de carbono na materia seca manualmente?
```

Para o produto, a produtividade em toneladas por hectare pode alimentar este calculo se for convertida para:

```text
kg fresh weight/ha = toneladas_por_hectare * 1000
```

Mas, para cana-de-acucar, ainda falta resolver o fator de materia seca, porque `Sugarcane` nao existe na tabela FCR usada por este bloco.

## Pontos de atencao e lacunas

- A saida comparavel do bloco e `E222`.
- A saida LCI usa `BR - LCI!D30 = E222`.
- `E222` sai positivo na planilha, apesar de representar captura de CO2.
- `E221` usa fator padrao `0.475` quando `D221` esta vazio ou igual a zero.
- `E129` retorna `0` se `E116 = "[Select]"`.
- `E128` usa `D128` se informado; caso contrario, busca `Dry matter fraction of harvested product (DRY)` na tabela `FCR_data`.
- `F128` mostra uma unidade incoerente com o uso de `E128` como fracao de materia seca.
- `Input Data!I14` usa `F14` quando existe valor tecnico diferente de zero; caso contrario, usa o input manual `G14`.
- `Input Data!C14` esta vazio; o significado de `I14` precisa ser inferido pelo rotulo de `BR - Calc!B127`.
- `Sugarcane` nao aparece na lista `FCR_data`; isso e uma lacuna relevante para cana.

## Verificacao programatica

- Formula ativa conferida em: `E222`.
- Precedente direto conferido em: `E221`.
- Rendimento de materia seca conferido em: `E129`.
- Cultura e tabela FCR conferidas em: `E116`, `H1306:H1327`, `B1307:B1327` e `C1306:G1306`.
- Rendimento fresco conferido em: `E127`, `Input Data!F14`, `Input Data!G14` e `Input Data!I14`.
- Fracao de materia seca conferida em: `E128` e `D128`.
- Fracao de carbono conferida em: `D221`.
- Saida LCI conferida em: `BR - LCI!D30`.
- Divergencia entre bloco e LCI: nao. O LCI usa diretamente `E222`.
