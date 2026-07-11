# Territorializacao e fatores regionais

Este documento mapeia o bloco compartilhado de territorializacao da planilha, localizado em `BR - Calc!B1:C5` e na tabela regional `BR - Calc!B948:Q1114`.

Este bloco nao e uma emissao isolada. Ele e uma tabela de apoio usada por varios calculos para buscar fatores regionais quando o usuario seleciona uma mesorregiao brasileira ou quando um input agricola nao foi informado diretamente.

## Papel no sistema

O modulo deve existir como um catalogo compartilhado:

```text
RegionalFactorCatalog
```

Ele deve fornecer fatores regionais para motores como:

- nitrate leaching;
- fosforo por erosao;
- metais pesados por erosao;
- PestLCI/pesticidas;
- qualquer calculo futuro que use solo, precipitacao, erosividade, Corg, argila ou fracao regional.

O produto nao deve pedir que o usuario informe os codigos internos da planilha. O usuario deve escolher:

```text
pais = Brasil
tipo de unidade territorial = Mesoregion
unidade territorial = nome da mesorregiao
```

## Inputs do bloco

Celulas principais:

| Celula | Valor observado | Papel |
| --- | --- | --- |
| `BR - Calc!C3` | `Brazil` | Pais em estudo |
| `BR - Calc!C4` | `Mesoregion` | Tipo de unidade territorial |
| `BR - Calc!C5` | `[Select]` | Unidade territorial selecionada |

`C5` e a celula critica. Muitas formulas usam:

```text
IF('BR - Calc'!$C$5="[Select]",0,VLOOKUP(...))
```

Ou seja, quando nenhuma regiao foi selecionada, esses calculos regionais retornam `0`.

## Tabela regional

A tabela principal comeca em:

```text
BR - Calc!B948:Q1114
```

Cabecalhos rastreados:

| Coluna | Cabecalho | Uso esperado |
| --- | --- | --- |
| `B` | `NM_MESO` | Nome da mesorregiao |
| `C` | `Predominant ecozone` | Ecozona predominante |
| `D` | `Area_ha` | Area em hectares |
| `E` | `Carbon Content [t/ha in upper 30cm = t/3000 m3]` | Carbono no solo |
| `F` | `c1_Crop factor` | Fator de cultura |
| `G` | `c2_Tillage factor` | Fator de preparo do solo |
| `H` | `k_Erodibility factor` | Fator de erodibilidade |
| `I` | `P'_Precipitation factor` | Fator/valor de precipitacao |
| `J` | `R_Erosivity factor` | Fator de erosividade |
| `K` | `LS_Slope Factor` | Fator topografico |
| `L` | `Clay content` | Teor de argila |
| `M` | `Soil pH` | pH do solo |
| `N` | `Corg` | Carbono organico |
| `O` | `Solo agropecuario` | Fator/fracao regional |
| `P` | `Solo vegetacao natural` | Fator/fracao regional |
| `Q` | `Agua` | Fator/fracao regional |

Ponto de atencao: algumas formulas de pesticidas usam indices numericos de `VLOOKUP` sobre esta tabela. Antes de transformar esses indices em nomes de dominio, validar a coluna exata pelo intervalo usado na formula, porque o mesmo indice pode mudar de significado se o intervalo terminar em `P` ou em `Q`.

## Linha agregada do Brasil

A linha `950` representa `WHOLE BRAZIL`.

Exemplos de formulas:

```text
E950 = SUMPRODUCT(E951:E1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
F950 = SUMPRODUCT(F951:F1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
G950 = SUMPRODUCT(G951:G1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
H950 = SUMPRODUCT(H951:H1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
I950 = SUMPRODUCT(I951:I1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
J950 = SUMPRODUCT(J951:J1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
K950 = SUMPRODUCT(K951:K1087,$D$951:$D$1087)/SUM($D$951:$D$1087)
```

Em linguagem de dominio:

```text
fator_Brasil = media ponderada por area das mesorregioes
```

Exemplo de linha regional:

```text
B951 = AGRESTE ALAGOANO
C951 = Tropical Dry
D951 = 576972.794592
E951 = VLOOKUP(C951,$C$890:$D$894,2,FALSE)
```

## Regra de calculo

Este bloco nao calcula emissao. Ele resolve fatores regionais.

Padrao geral:

```text
se unidadeTerritorial == "[Select]":
  fatorRegional = 0
senao:
  fatorRegional = procurar unidadeTerritorial em B950:Q1114 e retornar coluna desejada
```

Para fatores nacionais:

```text
fatorNacional = SUMPRODUCT(fatorMesoregiao, areaMesoregiao) / SUM(areaMesoregiao)
```

## Implementacao recomendada

Criar uma estrutura de dominio separada dos motores de emissao:

```text
RegionalUnit
- country
- unitType
- name
- predominantEcozone
- areaHa
- carbonContentUpper30cm
- cropFactor
- tillageFactor
- erodibilityFactor
- precipitationFactor
- erosivityFactor
- slopeFactor
- clayContent
- soilPh
- corg
- agriculturalSoilFactor
- naturalVegetationFactor
- waterFactor
```

Servicos recomendados:

```text
RegionalFactorCatalog.findByName(name)
RegionalFactorCatalog.requireFactor(name, factor)
RegionalFactorCatalog.optionalFactorOrZero(name, factor)
RegionalFactorCatalog.wholeBrazilWeightedAverage(factor)
```

Regra importante:

```text
nao deixar cada motor fazer VLOOKUP proprio
```

Os motores devem pedir fatores por nome sem conhecer celulas da planilha.

## Inputs recomendados para o produto

Fluxo de usuario:

```text
Onde fica a area calculada?
- Brasil
- Mesorregiao
- Nome da mesorregiao
```

Fluxo avancado:

```text
Permitir sobrescrever argila, precipitacao, Corg, pH ou outros fatores somente quando o calculo especifico aceitar input manual.
```

## Pontos de atencao

- `C5 = [Select]` faz varios calculos regionais retornarem `0`.
- `WHOLE BRAZIL` e calculado por media ponderada de area.
- Nao usar nomes de colunas por proximidade visual; usar o intervalo exato de cada `VLOOKUP`.
- Este modulo deve ser implementado antes de motores que dependem de fallback regional.
- O catalogo deve preservar a grafia dos nomes de mesorregiao para bater com a planilha.

## Verificacao programatica

- formula ativa conferida em: `BR - Calc!E950:J950` para medias ponderadas nacionais.
- precedentes criticos conferidos: `BR - Calc!C3:C5`, `BR - Calc!B948:Q1114`.
- saida LCI conferida em: nao aplicavel; este bloco e catalogo compartilhado.
- divergencias entre bloco e LCI: nao aplicavel.
