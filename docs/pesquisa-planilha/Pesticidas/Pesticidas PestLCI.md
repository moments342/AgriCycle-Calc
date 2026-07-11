# Pesticidas - PestLCI

Este documento mapeia o bloco `Pesticides - PestLCI`, localizado em `BR - Calc!B319:I797`, e suas saidas relacionadas no `BR - LCI`.

O bloco representa emissoes e distribuicoes ambientais de pesticidas. Diferente dos blocos de nitrogenio ou carbono, a planilha nao calcula os fatores PestLCI internamente a partir de propriedades fisico-quimicas completas; ela organiza nomes de substancias e usa valores de distribuicao/emissao quando esses valores existem nas celulas do bloco.

## Papel no sistema

Este deve virar um motor separado:

```text
PesticidePestLciCalculator
```

O motor precisa consumir:

- pesticidas cadastrados no inventario;
- principio ativo ou substancia;
- quantidade aplicada;
- resultados de distribuicao inicial e/ou emissoes secundarias;
- unidade territorial para fatores regionais usados no LCI.

Ponto critico:

```text
se o produto ainda nao tiver uma fonte PestLCI para preencher as distribuicoes, implementar apenas o cadastro/importacao dos valores, nao inventar fatores.
```

## Estrutura do bloco

O bloco possui duas partes principais.

### Parte 1 - Initial Distribution Estimates

Cabecalhos:

| Celula | Valor |
| --- | --- |
| `B320` | `Initial Distribution Estimates` |
| `C322` | `Air [kg/ha]` |
| `D322` | `Field soil surface [kg/ha]` |
| `E322` | `Leaf surface [kg/ha]` |
| `F322` | `Off-field surface [kg/ha]` |

Grupos de pesticidas:

| Linhas | Grupo | Origem dos nomes |
| --- | --- | --- |
| `B323:B414` | Inventoried Pesticides | `Input Data!C673:C763` |
| `B415:B461` | Non-inventoried pesticides | `Input Data!C766:C811` |
| `B462:B493` | Other pesticides | `Input Data!C813:C842` observado no padrao inicial |

Exemplos rastreados:

```text
B324 = ' Input Data'!C673
B325 = ' Input Data'!C674
B416 = IF(' Input Data'!C766="[Select]","",' Input Data'!C766)
B417 = IF(' Input Data'!C767="[Select]","",' Input Data'!C767)
B463 = IF(' Input Data'!C813="","",' Input Data'!C813)
```

### Parte 2 - Secondary Emissions

Cabecalhos:

| Celula | Valor |
| --- | --- |
| `B494` | `Secondary Emissions` |
| `C496` | `Air [kg/ha]` |
| `D496` | `Field soil [kg/ha]` |
| `E496` | `Field crop leaf surfaces [kg/ha]` |
| `F496` | `Leaf field crop leaf (via leaf uptake) [kg/ha]` |
| `G496` | `Groundwater [kg/ha]` |
| `H496` | `Off-field surfaces [kg/ha]` |
| `I496` | `Field soil and crop (via degradation) [kg/ha]` |

Grupos de pesticidas:

| Linhas | Grupo | Origem dos nomes |
| --- | --- | --- |
| `B497:B588` | Inventoried Pesticides | mesmos nomes dos pesticidas inventariados |
| `B589:B635` | Non-inventoried pesticides | mesmos nomes dos nao inventariados |
| `B636:B797` | Other pesticides | nomes adicionais quando existirem |

Exemplos rastreados:

```text
B498 = ' Input Data'!C673
B590 = IF(' Input Data'!C766="[Select]","",' Input Data'!C766)
B637 = IF(' Input Data'!C813="","",' Input Data'!C813)
```

## Regra de saida no LCI

O `BR - LCI` usa os valores de distribuicao inicial quando eles existem. Quando nao existem, usa as emissoes secundarias correspondentes.

Exemplo em `BR - LCI!D1156`:

```text
IF(
  'BR - Calc'!F324<>"",
  'BR - Calc'!F324
    * IF('BR - Calc'!$C$5="[Select]",0,VLOOKUP('BR - Calc'!$C$5,'BR - Calc'!$B$950:$Q$1114,14,FALSE)),
  'BR - Calc'!H498
    * IF('BR - Calc'!$C$5="[Select]",0,VLOOKUP('BR - Calc'!$C$5,'BR - Calc'!$B$950:$Q$1114,14,FALSE))
)
```

Interpretacao operacional:

```text
se distribuicaoInicial estiver preenchida:
  saida = distribuicaoInicial * fatorRegional
senao:
  saida = emissaoSecundaria * fatorRegional
```

A coluna `E` do LCI divide por produtividade:

```text
BR - LCI!E1156 = D1156 / $D$14
```

Outros exemplos rastreados:

```text
BR - LCI!D1463 =
  IF(
    OR('BR - Calc'!D449<>"",'BR - Calc'!F449<>""),
    'BR - Calc'!D449 + 'BR - Calc'!F449 * fatorRegional,
    'BR - Calc'!D623 + 'BR - Calc'!H623 * fatorRegional
  )

BR - LCI!D1665 =
  IF(
    'BR - Calc'!F480<>"",
    'BR - Calc'!F480 * fatorRegional,
    'BR - Calc'!H654 * fatorRegional
  )
```

## Fatores regionais

Os fatores regionais sao buscados em `BR - Calc!B950:Q1114`, usando `BR - Calc!C5` como chave.

Padrao observado:

```text
IF('BR - Calc'!$C$5="[Select]",0,VLOOKUP(...))
```

Ponto de atencao:

```text
os indices de VLOOKUP observados foram 12, 13 e 14, com intervalos que variam entre B:P e B:Q.
```

Antes de nomear esses fatores no codigo, validar a coluna exata retornada pelo intervalo usado. A implementacao deve registrar o indice bruto e a coluna resolvida em teste, porque a semantica nao deve ser inferida por proximidade visual.

## Formula conceitual

Para cada pesticida e compartimento:

```text
valorBase =
  valorInicial, se preenchido
  senao valorSecundario

emissaoCompartimentoKgHa =
  valorBase * fatorRegional

emissaoCompartimentoKgPorKgProduto =
  emissaoCompartimentoKgHa / produtividadeKgHa
```

Algumas saidas somam campo e off-field:

```text
saida =
  campoDireto
  + offField * fatorRegional
```

## Inputs recomendados para o usuario

Fluxo principal:

```text
Qual pesticida foi aplicado?
Qual principio ativo?
Qual quantidade aplicada por hectare?
O pesticida esta no catalogo inventariado?
Ha resultado PestLCI/importacao para distribuicao inicial?
Ha resultado PestLCI/importacao para emissoes secundarias?
Qual a unidade territorial da area?
```

Campos tecnicos por pesticida:

```text
initial.airKgHa
initial.fieldSoilSurfaceKgHa
initial.leafSurfaceKgHa
initial.offFieldSurfaceKgHa
secondary.airKgHa
secondary.fieldSoilKgHa
secondary.fieldCropLeafSurfacesKgHa
secondary.leafUptakeKgHa
secondary.groundwaterKgHa
secondary.offFieldSurfacesKgHa
secondary.fieldSoilAndCropDegradationKgHa
```

## Implementacao recomendada

Separar em tres responsabilidades:

```text
PesticideApplication
- substanceName
- catalogType: INVENTORIED | NON_INVENTORIED | OTHER
- appliedAmount
- unit

PestLciDistribution
- initial values
- secondary values

PesticidePestLciCalculator
- escolhe initial quando preenchido
- cai para secondary quando initial esta vazio
- aplica fator regional
- gera saidas por hectare e por kg de produto
```

Nao misturar com o motor de metais pesados ou com N2O/NO2. Pesticidas tem saidas por substancia e compartimento, e devem gerar linhas dinamicas no snapshot.

## Pontos de atencao

- O bloco possui nomes de pesticidas puxados do `Input Data`, mas varias celulas de distribuicao/emissao podem estar vazias.
- Nao usar `0` e vazio como sinonimos. Na planilha, vazio aciona fallback; `0` pode ser um valor valido.
- O LCI usa `D` como kg/ha e `E` como kg/kg yield.
- Se `C5 = [Select]`, os fatores regionais usados nessas formulas retornam `0`.
- A origem dos valores PestLCI precisa ser definida antes da implementacao completa.
- O produto pode implementar primeiro a importacao/manual de fatores e depois acoplar um gerador PestLCI real.

## Verificacao programatica

- formula ativa conferida em: `BR - LCI!D1156`, `BR - LCI!D1463`, `BR - LCI!D1665`.
- precedentes criticos conferidos: `BR - Calc!B319:I797`, `BR - Calc!C5`, `BR - Calc!B950:Q1114`, `Input Data!C673:C813`.
- saida LCI conferida em: `BR - LCI!D1156:E1156`, `D1463:E1463`, `D1665:E1665`.
- divergencias entre bloco e LCI: sim; o bloco guarda distribuicao inicial e secundaria, mas o LCI escolhe uma delas por fallback e aplica fator regional.
