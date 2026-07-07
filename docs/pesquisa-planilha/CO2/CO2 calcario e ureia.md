# Release of Fossil CO2 after Limestone and Urea Applications - IPCC 2006

Este documento mapeia o calculo `Release of Fossil CO2 after Limestone and Urea Applications - IPCC 2006`, localizado nas linhas 188 a 201 do bloco BR.

O objetivo e registrar a formula ativa que calcula emissao fossil de CO2 por aplicacao de calcario/dolomita e fertilizantes com ureia.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Neste bloco, nao foram encontrados inputs diretos `#f2f2f2`; os dados vem do `Input Data` e do `BR - LCI`.
- Quando uma formula puxa `Input Data!I`, a coluna `I` e o valor consolidado usado e a coluna `C` traz o nome real do item.

## Saida do bloco

Formula ativa:

```text
E201 =
  44/12
  * (
      (E191*E196)
      + (E192*E197)
      + (E193*E198)
      + (E194*E199)
      + (E195*E200)
    )
```

Em linguagem de dominio:

```text
CO2_fossil_kg =
  (44 / 12)
  * carbono_emitido_por_calcario_dolomita_ureia
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `E201` | `E201` | CO2 fossil emitido por calcario, dolomita, ureia, UAN e UAS | `kg CO2` |
| `MLimestone` | `E191` | Quantidade de calcario tratada com fator de limestone | `kg` |
| `MDolomite` | `E192` | Quantidade de calcario dolomitico/dolomita | `kg` |
| `MUrea` | `E193` | Quantidade de ureia | `kg` |
| `MUAN` | `E194` | Quantidade de urea ammonium nitrate | `kg` |
| `MUAS` | `E195` | Quantidade de urea ammonium sulphate | `kg` |

O fator `44/12` converte carbono para CO2.

## Saida usada no LCI

A linha LCI encontrada para este bloco e:

```text
BR - LCI!D800 = 'BR - Calc'!E201
```

Contexto da linha:

```text
BR - LCI!C800 = Carbon dioxide - CO2 fossil
BR - LCI!E800 = D800 / D14
```

Ou seja:

```text
saida_LCI_CO2_fossil = E201
```

`E800` e a versao por unidade de produto, pois divide por `D14`.

## Parte 1 - massas usadas no calculo

### Limestone

Formula ativa:

```text
E191 = ' Input Data'!I108 - ' Input Data'!I118
```

Nomes reais no `Input Data`:

```text
I108 = Limestone (CaCO3), kg
I118 = Limestone, Dolomitic (CaCO3 + MgCO3), kg
```

Ponto de revisao:

```text
E191 = total_limestone - limestone_dolomitic
```

Como `I108` e o total de limestone, `E191` representa o limestone total menos o dolomitico.
Na pratica, isso pode incluir calcitic, magnesian e unspecified limestone sob o fator `EFLimestone = 0.12`.

### Dolomite

Formula ativa:

```text
E192 = 'BR - LCI'!D90
```

Mas `BR - LCI!D90` e:

```text
BR - LCI!D90 = ' Input Data'!I118
```

Logo:

```text
E192 = Limestone, Dolomitic (CaCO3 + MgCO3), kg
```

Ponto de revisao: `E192` usa `BR - LCI!D90` como atalho intermediario para chegar em `Input Data!I118`.
Para o motor, e melhor depender diretamente do dado de entrada consolidado, nao da linha LCI.

### Ureia, UAN e UAS

Formulas ativas:

```text
E193 = ' Input Data'!I415
E194 = ' Input Data'!I425
E195 = ' Input Data'!I435
```

Nomes reais:

| Celula | Nome real no Input Data |
| --- | --- |
| `I415` | Urea |
| `I425` | Urea Ammonium Nitrate (UAN) |
| `I435` | Urea Ammonium Sulphate (UAS) |

Ponto de revisao: o titulo do bloco fala em limestone e urea, mas a formula ativa tambem inclui `UAN` e `UAS`.

## Parte 2 - fatores de emissao

Fatores ativos:

| Fator | Celula | Formula/valor | Unidade |
| --- | --- | ---: | --- |
| `EFLimestone` | `E196` | 0.12 | `kg C / kg limestone` |
| `EFDolomite` | `E197` | 0.13 | `kg C / kg dolomite` |
| `EFUrea` | `E198` | 0.2 | `kg C / kg urea` |
| `EFUAN` | `E199` | `12/138.08` | `kg C / kg UAN` |
| `EFUAS` | `E200` | `12/192.2` | `kg C / kg UAS` |

Formula consolidada:

```text
CO2_fossil_kg =
  44/12
  * (
      MLimestone * 0.12
      + MDolomite * 0.13
      + MUrea * 0.2
      + MUAN * (12/138.08)
      + MUAS * (12/192.2)
    )
```

## Parte 3 - origem dos dados no Input Data

Mapeamento rastreado:

| Referencia | Nome real | Formula consolidada observada |
| --- | --- | --- |
| `I108` | Limestone (CaCO3), kg | `IF(F108<>0,F108,IF(G108<>0,G108,H108*I14))` |
| `I118` | Limestone, Dolomitic (CaCO3 + MgCO3), kg | `IF(F118<>0,F118,IF(G118<>"",G118,H118*I14))` |
| `I415` | Urea | `IF(F415<>0,F415,IF(G415<>"",G415,H415*I14))` |
| `I425` | Urea Ammonium Nitrate (UAN) | `IF(F425<>0,F425,IF(G425<>"",G425,H425*I14))` |
| `I435` | Urea Ammonium Sulphate (UAS) | `IF(F435<>0,F435,IF(G435<>"",G435,H435*I14))` |

`I108` agrega linhas de limestone, incluindo:

```text
I109 = Limestone, Calcitic
I118 = Limestone, Dolomitic
I128 = Limestone, Magnesian
I137 = Limestone, Unspecified
```

## Inputs recomendados para o usuario

No produto, o usuario nao deve preencher a formula.
Ele deve cadastrar os corretivos e fertilizantes aplicados.

Perguntas agricolas recomendadas:

```text
Houve aplicacao de calcario?
Qual tipo de calcario foi aplicado?
Qual quantidade aplicada?
Houve aplicacao de ureia?
Houve aplicacao de UAN?
Houve aplicacao de UAS?
Qual quantidade de cada fertilizante foi aplicada?
```

O sistema deve classificar os insumos nos grupos:

```text
limestone nao dolomitico
limestone dolomitico/dolomita
ureia
UAN
UAS
```

## Pontos de atencao e lacunas

- A saida comparavel no bloco e `E201`.
- A saida LCI usa `BR - LCI!D800 = E201`.
- O bloco nao tem inputs diretos `#f2f2f2`; depende de dados consolidados no `Input Data`.
- `E191` subtrai somente o dolomitico (`I118`) do total de limestone (`I108`).
- Como consequencia, calcitic, magnesian e unspecified limestone podem cair no fator `EFLimestone = 0.12`.
- `E192` usa `BR - LCI!D90` como atalho, mas a origem real e `Input Data!I118`.
- O titulo fala em limestone e urea, mas a formula ativa inclui tambem `UAN` e `UAS`.
- As formulas do `Input Data` podem depender de `I14` quando o valor vem de coluna `H`; `Input Data!I14` ja foi marcado em revisoes anteriores como lacuna de origem.

## Verificacao programatica

- Formula ativa conferida em: `E201`.
- Massas conferidas em: `E191`, `E192`, `E193`, `E194`, `E195`.
- Fatores conferidos em: `E196`, `E197`, `E198`, `E199`, `E200`.
- Referencias do `Input Data` conferidas: `I108`, `I118`, `I415`, `I425`, `I435`.
- Atalho via LCI conferido: `BR - LCI!D90 = Input Data!I118`.
- Saida LCI conferida em: `BR - LCI!D800`.
- Divergencia entre bloco e LCI: nao. O LCI usa diretamente `E201`.
