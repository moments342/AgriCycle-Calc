# Operacoes agricolas e combustiveis

Este documento mapeia o calculo de combustiveis e emissoes de operacoes agricolas encontrado nas abas `Vehicle_Fuel_emissions`, `Agri_Op_emissions`, `Primary Data` e `Data processing`.

Este calculo nao fica no bloco principal `BR - Calc`, mas possui formulas ativas e deve ser tratado como um motor faltante da codebase.

Atualização da issue 31: o motor existente está integrado ao Documento persistente, à conclusão do Ciclo e à prévia da Revisão, com consumo resumido/detalhado e alocação simples/manual/avançada. O [rastreamento de Diesel (BX)](Mapeamento%20Diesel%20BX%20issue%2031.md) registra a divergência L/kg e sua resolução: projeção em massa pela soma dos componentes já alocados, com volume legado mantido como diagnóstico e Tier 3 separado, conforme a [ADR 0027](../../adr/0027-diesel-bx-projeta-massa-dos-componentes.md). A recomendação histórica de motor faltante abaixo não representa o estado atual da implementação. Consulte o [registro da integração e verificação](../../implementacao/issue-31.md).

## Papel no sistema

Criar um motor:

```text
AgriculturalOperationEmissionCalculator
```

Responsabilidades:

- converter operacoes agricolas em consumo de diesel e biodiesel;
- aplicar fatores de emissao por combustivel/equipamento;
- gerar emissoes por poluente em `kg/ha`;
- gerar emissoes por `kg/kg yield` dividindo pela produtividade.

## Entradas de operacao

A entrada operacional vem de `Primary Data`.

Cabecalhos rastreados:

| Celula | Valor |
| --- | --- |
| `Primary Data!P7` | `Agricultural Operation modeling` |
| `Primary Data!O9` | aviso para leitura da guidance |
| `Primary Data!P9` | `[Select]` |
| `Primary Data!S9` | nome da operacao, quando preenchido |
| `Primary Data!Y9` | quantidade operacional, quando preenchida |

O `Data processing` normaliza essas linhas.

Exemplo:

```text
Data processing!AC6 = 'Primary Data'!P9
```

`AC` classifica o tipo de modelagem da operacao, como `Tier 2` ou `Tier 3`.

## Consumo de combustivel

Saidas principais em `Vehicle_Fuel_emissions`:

| Celula | Saida |
| --- | --- |
| `B2` | Diesel `[kg/ha]` |
| `B3` | Diesel `[kg/kg yield]` |
| `B4` | Biodiesel `[kg/ha]` |
| `B5` | Biodiesel `[kg/kg yield]` |

Formula de diesel por hectare:

```text
B2 =
IF(
  ' Input Data'!$F$926<>0,
  SUMIF('Data processing'!$AC$6:$AC$338,"Tier 2",'Data processing'!$AF$6:$AF$338)
    + IF('Data processing'!$C$61=$C$8,'Data processing'!$AF$61,0),
  ' Input Data'!$I$926*(1-' Input Data'!$D$926)*0.85
)
```

Formula de biodiesel por hectare:

```text
B4 =
IF(
  ' Input Data'!$F$926<>0,
  SUMIF('Data processing'!$AC$6:$AC$338,"Tier 2",'Data processing'!$AG$6:$AG$338)
    + IF('Data processing'!$C$61="Diesel (BX)",'Data processing'!$AG$61,0),
  ' Input Data'!$I$926*' Input Data'!$D$926*0.88
)
```

Em linguagem de dominio:

```text
se existem operacoes detalhadas:
  diesel = soma do diesel processado para Tier 2
  biodiesel = soma do biodiesel processado para Tier 2
senao:
  diesel = combustivel_total * (1 - fracao_biodiesel) * densidade_diesel
  biodiesel = combustivel_total * fracao_biodiesel * densidade_biodiesel
```

Constantes observadas:

| Constante | Valor | Uso |
| --- | ---: | --- |
| densidade diesel | `0.85` | converter volume para kg |
| densidade biodiesel | `0.88` | converter volume para kg |

As saidas por kg de produto dividem por:

```text
' Input Data'!$I$14
```

## Processamento de diesel e biodiesel por operacao

Exemplo em `Data processing!AF6`:

```text
AF6 =
IFERROR(
  IF(
    AND('Primary Data'!Z9="[Select]",'Primary Data'!AB9="[Select]"),
    0,
    IF(
      'Primary Data'!Z9="L/ha",
      'Primary Data'!Y9,
      'Primary Data'!Y9*(1/IF('Primary Data'!AA9="",1,'Primary Data'!AA9))*IF('Primary Data'!AB9="ha/h",1,'Primary Data'!$D$4)
    )
    *(1-'Primary Data'!AC9)*0.85
  )
  * fatorAlocacao,
  0
)
```

Exemplo em `Data processing!AG6`:

```text
AG6 =
IFERROR(
  valorOperacionalNormalizado
  * 'Primary Data'!AC9
  * 0.88
  * fatorAlocacao,
  0
)
```

Onde:

```text
AF = diesel kg/ha
AG = biodiesel kg/ha
AC = tipo/modelagem da operacao
```

`fatorAlocacao` vem da aba `Allocation` quando a operacao precisa ser rateada entre culturas/ciclos.

## Emissoes por combustivel

Cabecalhos em `Vehicle_Fuel_emissions`:

| Linha | Conteudo |
| --- | --- |
| `A7` | `Vehicle fuels emissions` |
| `B7` | `[kg/ha]` |
| `G7` | `[kg/kg yield]` |
| `A8:K8` | combustiveis: Biomethane, Diesel (BX), Ethanol, Gasoline, Methane |

Poluentes rastreados em `A9:A28`:

```text
Carbon dioxide, fossil
Carbon dioxide, biogenic
Methane, fossil
Methane, biogenic
Dinitrogen monoxide
Ammonia
Sulfur dioxide
Benzene
Cadmium
Chromium
Copper
Nickel
Selenium
Zinc
Benzo(a)pyrene
PAH (polycyclic aromatic hydrocarbons)
Hydrocarbons, unspecified
Carbon monoxide, fossil
Nitrogen oxides
Particulates, <2.5 um
```

Formula conceitual:

```text
AE = FC * EF
```

Onde:

```text
AE = quantidade do gas/poluente [kg/ha]
FC = consumo de combustivel [kg/ha]
EF = fator de emissao [g poluente/kg combustivel]
```

Exemplo em `Vehicle_Fuel_emissions!C9`:

```text
dieselKgHa
* INDEX(Lista_eqps!$B$26:$C$47,
        MATCH(A9,Lista_eqps!$A$26:$A$47,0),
        MATCH("g poluente/kg diesel",Lista_eqps!$B$25:$C$25,0))
/ 1000
```

Exemplo para poluente com diesel e biodiesel em `C13`:

```text
biodieselKgHa * fatorBiodiesel / 1000
+ dieselKgHa * fatorDiesel / 1000
```

## Operacoes Tier 3

A aba `Agri_Op_emissions` detalha operacoes Tier 3.

Indicador:

```text
Agri_Op_emissions!A3 =
IF(SUMIF('Primary Data'!$P$9:$P$341,"Tier 3",'Primary Data'!$Y$9:$Y$341)<>0,"Yes","No")
```

Exemplo de diesel Tier 3 por operacao:

```text
Agri_Op_emissions!C8 =
SUMPRODUCT(
  ('Data processing'!$Z$6:$Z$338=Agri_Op_emissions!$C$1)
  *('Data processing'!$AA$6:$AA$338=Agri_Op_emissions!C2)
  *('Data processing'!$AC$6:$AC$338="Tier 3")
  *'Data processing'!$AF$6:$AF$338
)
```

Exemplo de emissao Tier 3:

```text
Agri_Op_emissions!C27 =
C8
* INDEX(Lista_eqps!$B$26:$C$47,
        MATCH(Agri_Op_emissions!$A27,Lista_eqps!$A$26:$A$47,0),
        MATCH("g poluente/kg diesel",Lista_eqps!$B$25:$C$25,0))
/ 1000
```

## Saidas esperadas

O motor deve gerar linhas por poluente:

```text
operationOrFuel
pollutant
emissionKgHa
emissionKgPerKgYield
sourceTier
fuelType
```

Para combustivel consolidado:

```text
dieselKgHa
biodieselKgHa
dieselKgPerKgYield
biodieselKgPerKgYield
```

## Implementacao recomendada

Separar:

```text
AgriculturalOperationInput
- operationName
- tier
- fuelAmount
- fuelUnit
- biodieselFraction
- equipment
- allocationTarget

FuelConsumptionNormalizer
- converte L/ha, kg/ha e operacoes por hora
- aplica densidade
- aplica fracao biodiesel
- aplica alocacao

OperationEmissionFactorCatalog
- fatores de Lista_eqps

AgriculturalOperationEmissionCalculator
- calcula emissoes por poluente
```

O motor deve aceitar dois caminhos:

```text
modo resumido:
  combustivel total informado em Input Data

modo detalhado:
  operacoes em Primary Data/Data processing
```

## Pontos de atencao

- `Vehicle_Fuel_emissions` e `Agri_Op_emissions` sao abas de calculo ativas fora do `BR - Calc`.
- As formulas usam `Input Data` com espaco inicial no nome da aba: `' Input Data'`.
- A densidade de diesel e biodiesel esta hard-coded nas formulas.
- A divisao por produtividade usa `Input Data!I14`.
- O fator de alocacao entra dentro do processamento de combustivel.
- Nao foi encontrada referencia direta de `Vehicle_Fuel_emissions` ou `Agri_Op_emissions` dentro de `BR - LCI` no rastreamento atual; tratar como saida de inventario propria ate validar a integracao final.

## Verificacao programatica

- formula ativa conferida em: `Vehicle_Fuel_emissions!B2:B5`, `C9`, `C13`, `C27`, `Agri_Op_emissions!A3`, `C8`, `C27`.
- precedentes criticos conferidos: `Primary Data!P7:S9`, `Data processing!AC6:AG6`, `Allocation`, `Lista_eqps!B25:C47`.
- saida LCI conferida em: nao foi encontrada referencia direta no `BR - LCI` durante a busca por `Vehicle_Fuel_emissions` e `Agri_Op_emissions`.
- divergencias entre bloco e LCI: sim; ha calculo ativo em abas proprias, mas sem conexao LCI direta identificada.
