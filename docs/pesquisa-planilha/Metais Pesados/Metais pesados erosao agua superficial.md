# Emissoes de metais pesados por erosao para agua superficial - SALCA-heavy metal / WFLDB adaptado ao Brasil

Este documento mapeia o subcalculo `Heavy metal emissions through erosion to surface water`, localizado nas linhas 243 a 263 do bloco BR.

O subcalculo faz parte do bloco maior `Emissions of Heavy Metals to Agricultural Soil and Through erosion - SALCA-heavy metal - WFLDB adapted to Brazil`, iniciado na linha 229.

O objetivo e registrar a formula ativa que calcula emissao de metais pesados transportados por erosao para agua superficial.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario ou sobrescritas manuais.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Nunca copiar valor por proximidade visual; usar apenas as referencias exatas das formulas ativas.
- Neste subcalculo, os inputs de cultura e teor de metais no produto agricola (`C232`, `C236:C241`) nao alimentam `D250:D255`; eles pertencem ao subcalculo posterior de acumulacao no solo.

## Saidas do bloco

Formula teorica do bloco:

```text
Merosion i = ctot i * Ser * a * ferosion * A i
```

Formula ativa na planilha:

```text
Merosion i =
  IF(
    Ser = 0,
    0,
    ctot_i * Ser * a_ativo * ferosion_ativo
  )
```

O fator `A i` aparece na formula teorica, mas nao aparece explicitamente nas formulas ativas `D250:D255`.
A linha `B262` registra:

```text
A i = allocation factor = 1 (due to deposition is considered 0)
```

Ou seja, a formula ativa equivale a usar `A i = 1`.

Saidas ativas:

| Metal | Celula | Formula ativa resumida | Unidade do bloco |
| --- | --- | --- | --- |
| `Cd` | `D250` | `C250 * D247 * a_ativo * ferosion_ativo` | `mg/ha*yr` |
| `Cu` | `D251` | `C251 * D247 * a_ativo * ferosion_ativo` | `mg/ha*yr` |
| `Pb` | `D252` | `C252 * D247 * a_ativo * ferosion_ativo` | `mg/ha*yr` |
| `Cr` | `D253` | `C253 * D247 * a_ativo * ferosion_ativo` | `mg/ha*yr` |
| `Hg` | `D254` | `C254 * D247 * a_ativo * ferosion_ativo` | `mg/ha*yr` |
| `As` | `D255` | `C255 * D247 * a_ativo * ferosion_ativo` | `mg/ha*yr` |

Metais presentes neste subcalculo:

```text
Cd, Cu, Pb, Cr, Hg e As
```

Nao foram encontradas saidas de erosao para `Ni` ou `Zn` neste sub-bloco.

## Saidas usadas no LCI

A secao LCI encontrada para este subcalculo fica em `Emissions to surface water (erosion), kg`.

Mapeamento:

| Metal | LCI | Formula LCI | Conversao |
| --- | --- | --- | --- |
| `Cd` | `BR - LCI!D1148` | `'BR - Calc'!D250/1000000` | `mg` para `kg` |
| `Cu` | `BR - LCI!D1149` | `'BR - Calc'!D251/1000000` | `mg` para `kg` |
| `Pb` | `BR - LCI!D1150` | `'BR - Calc'!D252/1000000` | `mg` para `kg` |
| `Cr` | `BR - LCI!D1151` | `'BR - Calc'!D253/1000000` | `mg` para `kg` |
| `Hg` | `BR - LCI!D1152` | `'BR - Calc'!D254/1000000` | `mg` para `kg` |
| `As` | `BR - LCI!D1153` | `'BR - Calc'!D255/1000000` | `mg` para `kg` |

Contexto da secao:

```text
BR - LCI!C1146 = Emissions to surface water (erosion), kg
BR - LCI!C1148 = Cadmium
BR - LCI!C1149 = Copper
BR - LCI!C1150 = Lead
BR - LCI!C1151 = Chromium
BR - LCI!C1152 = Mercury
BR - LCI!C1153 = Arsenic
```

As celulas `E1148:E1153` dividem cada saida por `D14`, gerando a versao por unidade de produto.

## Parte 1 - formula ativa por metal

Formula de `Cd`:

```text
D250 =
  IF(
    $D$247=0,
    0,
    C250
    * $D$247
    * IF($C$245<>"",$C$245,$D$245)
    * IF($C$246<>"",$C$246,$D$246)
  )
```

As formulas dos demais metais repetem a mesma estrutura:

```text
D251 = IF($D$247=0,0,C251*$D$247*IF($C$245<>"",$C$245,$D$245)*IF($C$246<>"",$C$246,$D$246))
D252 = IF($D$247=0,0,C252*$D$247*IF($C$245<>"",$C$245,$D$245)*IF($C$246<>"",$C$246,$D$246))
D253 = IF($D$247=0,0,C253*$D$247*IF($C$245<>"",$C$245,$D$245)*IF($C$246<>"",$C$246,$D$246))
D254 = IF($D$247=0,0,C254*$D$247*IF($C$245<>"",$C$245,$D$245)*IF($C$246<>"",$C$246,$D$246))
D255 = IF($D$247=0,0,C255*$D$247*IF($C$245<>"",$C$245,$D$245)*IF($C$246<>"",$C$246,$D$246))
```

Em linguagem de dominio:

```text
emissao_metal_mg_ha_ano =
  teor_total_metal_solo_mg_kg
  * solo_erodido_kg_ha_ano
  * fator_acumulacao
  * fator_erosao_ate_agua
```

## Parte 2 - solo erodido usado no calculo

Formula ativa:

```text
D247 = IF(E173="",0,E173)
```

`E173` vem do bloco de erosao usado tambem no calculo de fosforo:

```text
E173 = IF(D173<>"",D173,E186)
```

Ou seja:

```text
Ser = D173 se o usuario informou solo erodido diretamente;
      senao E186, que calcula perda de solo por fatores regionais.
```

Formula ativa de `E186`:

```text
E186 = IF(E180=0,0,1000*E185*E180*E181*E182*E183*E184)
```

Ponto importante:

```text
Se `E173` for 0, todas as saidas `D250:D255` retornam 0.
```

## Parte 3 - fator de acumulacao `a`

Celulas:

```text
C245 = sobrescrita manual de a
D245 = 1.86
```

Formula usada dentro de `D250:D255`:

```text
a_ativo = IF($C$245<>"",$C$245,$D$245)
```

Ou seja:

```text
a_ativo = C245 se informado; senao 1.86
```

`C245` e input direto `#f2f2f2`.
`D245` e valor padrao `#d8d8d8`.

## Parte 4 - fator de erosao ate agua `ferosion`

Celulas:

```text
C246 = sobrescrita manual de ferosion
D246 = 0.2
```

Formula usada dentro de `D250:D255`:

```text
ferosion_ativo = IF($C$246<>"",$C$246,$D$246)
```

Ou seja:

```text
ferosion_ativo = C246 se informado; senao 0.2
```

`C246` e input direto `#f2f2f2`.
`D246` e valor padrao `#d8d8d8`.

## Parte 5 - teor total de metal no solo `ctot i`

As celulas `C250:C255` puxam os valores de `E1261:E1266`:

```text
C250 = E1261
C251 = E1262
C252 = E1263
C253 = E1264
C254 = E1265
C255 = E1266
```

Tabela rastreada:

| Metal | SP | MG | Formula ativa | Valor usado |
| --- | ---: | ---: | --- | ---: |
| `Cd` | 0.5 | 0.4 | `C1261*0.35 + D1261*0.65` | 0.435 |
| `Cu` | 35 | 49 | `C1262*0.35 + D1262*0.65` | 44.1 |
| `Pb` | 17 | 19.5 | `C1263*0.35 + D1263*0.65` | 18.625 |
| `Cr` | 40 | 75 | `C1264*0.35 + D1264*0.65` | 62.75 |
| `Hg` | 0.05 | 0.05 | `C1265*0.35 + D1265*0.65` | 0.05 |
| `As` | 3.5 | 8 | `C1266*0.35 + D1266*0.65` | 6.425 |

Cabecalho da tabela:

```text
C1260 = SP
D1260 = MG
E1260 = Media Ponderada (SP:35%; MG: 65%)
```

Ponto importante:

```text
O `ctot i` usado neste subcalculo nao e regionalizado pela selecao territorial do usuario.
Ele usa uma media ponderada fixa SP/MG.
```

## Parte 6 - inputs do bloco maior que nao entram neste subcalculo

O bloco de metais pesados tem inputs em:

```text
C232 = Crop
C233 = D
C236:C241 = D content i
```

Esses campos sao `#f2f2f2`, mas nao aparecem nas formulas `D250:D255`.

Eles aparecem mais tarde no subcalculo de acumulacao no solo, por exemplo:

```text
E287 usa C232 e C236
E288 usa C232 e C237
E289 usa C232 e C238
E290 usa C232 e C239
E291 usa C232 e C240
E292 usa C232 e C241
```

Portanto, para `Heavy metal emissions through erosion to surface water`, o usuario nao precisa preencher `Crop` nem `D content i`.

## Inputs recomendados para o usuario

Fluxo recomendado:

```text
Qual talhao/fazenda sera calculado?
O usuario tem solo erodido medido em kg/ha*ano?
Se sim, informar solo erodido diretamente.
Se nao, usar o mesmo fluxo de erosao ja mapeado no fosforo para calcular Ser.
Deseja alterar o fator de acumulacao a?
Deseja alterar o fator de erosao ate rios/lagos?
```

Para P0.3, o fluxo principal deve esconder os metais individuais como constantes tecnicas, porque a planilha usa `ctot i` fixo.
Como modo avancado futuro, pode existir revisao de `ctot i` por analise de solo, mas isso nao esta implementado como input direto neste subcalculo da planilha.

## Pontos de atencao e lacunas

- As saidas comparaveis do subcalculo sao `D250:D255`.
- A saida LCI converte `mg` para `kg` dividindo por `1.000.000`.
- O solo erodido vem de `E173`, que depende do mesmo bloco de erosao usado no fosforo.
- `C245` sobrescreve o fator `a`; se vazio, usa `D245 = 1.86`.
- `C246` sobrescreve `ferosion`; se vazio, usa `D246 = 0.2`.
- `A i` aparece na formula teorica, mas nao aparece nas formulas ativas porque `A i = 1`.
- `ctot i` vem de uma media ponderada fixa SP/MG, nao de localizacao do usuario.
- `C232`, `C233` e `C236:C241` pertencem ao bloco maior, mas nao entram no subcalculo de erosao para agua superficial.
- O subcalculo cobre `Cd`, `Cu`, `Pb`, `Cr`, `Hg` e `As`; nao foram encontradas saidas de erosao para `Ni` ou `Zn`.

## Verificacao programatica

- Titulo do subcalculo conferido em: `B243`.
- Formula teorica conferida em: `B257`.
- Saidas ativas conferidas em: `D250`, `D251`, `D252`, `D253`, `D254`, `D255`.
- Precedentes de solo erodido conferidos em: `D247`, `E173` e `E186`.
- Fatores `a` e `ferosion` conferidos em: `C245`, `D245`, `C246`, `D246`.
- `ctot i` conferido em: `C250:C255` e `E1261:E1266`.
- Tabela fixa SP/MG conferida em: `C1260:E1266`.
- Saidas LCI conferidas em: `D1148:D1153`.
- Inputs do bloco maior que nao entram no subcalculo conferidos por busca de precedentes: `C232`, `C233`, `C236:C241`.
- Divergencia entre bloco e LCI: nao para os metais; o LCI usa `D250:D255 / 1000000`.
