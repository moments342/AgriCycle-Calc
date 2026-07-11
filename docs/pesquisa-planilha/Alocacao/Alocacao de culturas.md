# Alocacao de culturas

Este documento mapeia a aba `Allocation`, usada para ratear cargas, insumos e operacoes entre culturas de um sistema produtivo.

Este bloco nao e uma emissao isolada. Ele e um modulo de normalizacao que pode alterar o valor final de combustiveis, operacoes e outros insumos quando um mesmo ciclo ou area serve a mais de uma cultura.

## Papel no sistema

Criar um modulo:

```text
CropAllocationCalculator
```

Ele deve responder:

```text
qual fracao da carga total pertence a cada cultura?
```

O resultado deve ser usado pelos motores antes de calcular emissoes por produto.

## Inputs principais

Cabecalhos rastreados:

| Celula | Valor |
| --- | --- |
| `Allocation!C2` | `Cropping system years` |
| `Allocation!C3` | `Planting date of the first crop of the production system [dd/mm/yyyy]` |
| `Allocation!C4` | `Harvest date of the last crop in the production system [dd/mm/yyyy]` |
| `Allocation!C5` | `Total of days` |
| `Allocation!C6` | `Total of years` |

Formulas:

```text
D5 = IF(D2<>0,D2*365,D4-D3)
D6 = D5/365
```

Em linguagem de dominio:

```text
se anosDoSistema foi informado:
  diasTotais = anosDoSistema * 365
senao:
  diasTotais = dataColheitaUltimaCultura - dataPlantioPrimeiraCultura

anosTotais = diasTotais / 365
```

## Tabela de culturas

Cabecalhos em `Allocation!C8:I8`:

| Coluna | Cabecalho |
| --- | --- |
| `C` | `Crops` |
| `D` | `%Area` |
| `E` | `days_input` |
| `F` | `days_default (Crop System)` |
| `G` | `Load of the crop` |
| `H` | `Treatment of the load` |
| `I` | `Allocation factor` |

Linhas rastreadas:

```text
Crop 1 ... Crop 10
Pasture
Cover crop
Fallow
Intercrop period
```

## Calculo da carga da cultura

Exemplo em `Allocation!G9`:

```text
G9 =
IFERROR(
  (D9/1) * ((IF(E9<>"",E9,F9)) / $D$5),
  0
)
```

Em linguagem de dominio:

```text
loadCrop =
  areaPercentual
  * diasDaCultura
  / diasTotaisDoSistema
```

Onde:

```text
diasDaCultura = days_input, se preenchido; senao days_default
```

## Tratamento da carga

`Allocation!H9:H21` pode receber:

```text
Donate Loads
Neutral
Receive Loads
```

Formula do fator em `I9`:

```text
I9 =
IF(
  H9="Donate Loads",
  0,
  IF(
    H9="Neutral",
    G9,
    IF(
      H9="Receive Loads",
      ((G9/(SUMIF(Allocation!$H$9:$H$21,"Receive Loads",Allocation!$G$9:$G$22)))
        *($G$22+SUMIF($H$9:$H$21,"Donate Loads",$G$9:$G$21)))+G9,
      0
    )
  )
)
```

Interpretacao:

```text
Donate Loads:
  fator = 0

Neutral:
  fator = carga da propria cultura

Receive Loads:
  fator = carga da propria cultura
          + parte proporcional do periodo intercrop e das cargas doadas
```

O `Intercrop period` e calculado em:

```text
G22 = 1 - SUM(G9:G21)
```

## Relacao com outros calculos

O fator de alocacao aparece dentro do processamento de operacoes agricolas.

Exemplo em `Data processing!AF6`:

```text
... * INDEX(Allocation!$D$9:$I$18,
            MATCH(Allocation!$D$65,Allocation!$C$9:$C$18,0),
            MATCH("Allocation Factor",Allocation!$D$8:$I$8,0))
    * (Allocation!$D$6/'Primary Data'!F9)
```

Ou seja:

```text
combustivelOuInsumoAlocado =
  valorNormalizado
  * allocationFactor
  * ajusteDeAnos
```

## Implementacao recomendada

Modelos:

```text
CroppingSystem
- years
- firstPlantingDate
- lastHarvestDate
- crops

CropAllocationLine
- cropName
- areaFraction
- daysInput
- daysDefault
- treatment: DONATE_LOADS | NEUTRAL | RECEIVE_LOADS

CropAllocationResult
- cropName
- cropLoad
- allocationFactor
```

Servico:

```text
CropAllocationCalculator.calculate(system)
```

O resultado deve ser consumido pelos motores que processam insumos compartilhados.

## Inputs recomendados para o usuario

Fluxo:

```text
O sistema tem mais de uma cultura no ciclo?
Qual a data de plantio da primeira cultura?
Qual a data de colheita da ultima cultura?
Ou quantos anos possui o sistema?
Para cada cultura: area percentual, dias no sistema e tratamento da carga.
```

Modo simples:

```text
uma unica cultura = allocationFactor 1
```

Modo avancado:

```text
permitir Donate Loads, Neutral e Receive Loads
```

## Pontos de atencao

- O fator de alocacao nao e emissao; ele multiplica entradas antes dos motores.
- Se `D5` for zero, `G9:G21` retornam zero por `IFERROR`.
- A planilha usa valores default de dias, como `125` para Crop 1..10 e `240*anos` para Pasture/Fallow.
- Cargas doadas sao redistribuidas para culturas que recebem carga.
- Nao aplicar alocacao duas vezes no mesmo motor.

## Verificacao programatica

- formula ativa conferida em: `Allocation!D5`, `D6`, `G9`, `I9`, `G22`.
- precedentes criticos conferidos: `Allocation!C2:I22`, `Data processing!AF6:AG6`.
- saida LCI conferida em: nao aplicavel; este bloco e normalizador compartilhado.
- divergencias entre bloco e LCI: nao aplicavel.
