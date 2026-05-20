# Manure - emissao de amonia

## Formula geral

A formula do bloco AGRAMMON e:

```text
emissaoManure_kgNH3Ha = soma(TAN_kgN * (er + c_app) * cx) * (17 / 14)
```

Onde:

```text
TAN = nitrogenio amoniacal total disponivel
er = taxa de emissao do tipo de manure
c_app = fator de correcao da aplicacao
cx = fator de correcao do sistema de aplicacao
17 / 14 = conversao de NH3-N para NH3
```

O resultado final deste bloco sai em:

```text
kg NH3 / ha
```

Este resultado e a parte de manure dentro da emissao total de amonia.
A soma geral de amonia usa:

```text
amoniaTotal = fertilizanteMineral + vinasse + manure
```

## Variaveis principais

### Quantidade de manure aplicada

A coluna `I` segue esta logica geral:

```text
se o valor calculado automaticamente existir:
  usar valor automatico
senao, se houver valor direto informado:
  usar valor direto
senao:
  usar valor por kg de producao multiplicado pela producao de referencia
```

Na pratica, o caminho principal e:

```text
Primary Data -> Data processing -> Input Data coluna I -> calculo AGRAMMON
```

### TAN

O TAN nao vem direto do `Input Data`.
Ele e calculado a partir da quantidade de manure e de um coeficiente por tipo de material.

Para manure liquido, a densidade entra no calculo:

```text
TAN_kgN = quantidadeManure_kg * coeficienteTAN_kgNPorM3 / densidade_kgM3
```

Para manure solido, a quantidade em kg e convertida para toneladas:

```text
TAN_kgN = quantidadeManure_kg * coeficienteTAN_kgNPorTonelada / 1000
```

### er

`er` e a taxa de emissao do TAN.
Na tabela tecnica ela aparece como porcentagem, mas no calculo e usada em decimal.

Exemplo:

```text
50% = 0.50
80% = 0.80
```

### c_app

`c_app` e um fator de correcao que altera a taxa de emissao.
No bloco atual:

```text
manure liquido de cattle ou pigs: -0.029
outros tipos: 0
```

### cx

`cx` e o fator de correcao do sistema de aplicacao.
Ele muda conforme o tipo de manure.

Para manure liquido:

```text
cx = c_tech * c_soft * c_season
```

Para manure solido de cattle ou pigs:

```text
cx = c_incorp_time * c_season
```

Para poultry:

```text
cx = 0.82 * c_season
```

Valores constantes usados:

```text
c_tech = 0.97
c_soft = 0.96
c_incorp_time cattle/pigs = 0.88
c_incorp_time poultry = 0.82
```

### c_season

`c_season` e input direto do usuario na planilha.
Ele representa a proporcao/fator sazonal da aplicacao de manure.

No produto, em vez de pedir `c_season` como campo tecnico, podemos pedir uma informacao mais natural, como:

```text
periodo da aplicacao
mes da aplicacao
percentual aplicado em periodo quente/verao
```

Depois o sistema converte isso para o fator usado pelo motor.

## Inputs necessarios para o usuario

Para a interface do sistema, o usuario nao deve preencher a estrutura tecnica da planilha.
Ele deve informar aplicacoes de manure/esterco.

Para cada aplicacao, os campos recomendados sao:

- grupo animal: cattle, pigs ou poultry;
- tipo de manure aplicado;
- quantidade aplicada;
- unidade da quantidade;
- densidade em `kg/m3`, obrigatoria quando o manure for liquido;
- periodo ou mes da aplicacao, para derivar o fator sazonal;
- se nao derivarmos automaticamente, pedir o fator sazonal como percentual de 0 a 100%.

Campos que o sistema calcula internamente:

- TAN;
- er;
- c_app;
- cx;
- conversao de NH3-N para NH3.

## Conversao da aplicacao para quantidade de manure

O caminho mais comum da planilha e o usuario informar uma aplicacao agricola em `Primary Data`.
Depois a planilha converte isso para a quantidade consolidada em `Input Data`.

Para um insumo que nao e pesticide:

```text
se unidade = kg/ha:
  quantidadeConvertida = quantidadeAplicada

se unidade = L/ha:
  quantidadeConvertida = quantidadeAplicada * densidade / 1000
```

Depois o `Input Data` consolida a quantidade na coluna `I`.

No produto, podemos aceitar unidades mais amigaveis, desde que o motor normalize tudo antes do calculo:

```text
kg/ha -> usar direto
T/ha -> multiplicar por 1000
L/ha -> exigir densidade e converter para kg/ha
m3/ha -> multiplicar pela densidade para obter kg/ha
```

## Mapeamento dos grupos do calculo

A tabela abaixo usa a regra correta: o calculo puxa a coluna `I`, mas o nome agricola vem da coluna `C` do `Input Data`.

| Grupo animal | Tipo usado no calculo | Valores consolidados usados | Nome real no Input Data |
| --- | --- | --- | --- |
| Cattle | Liquid Manure | `I476` | Cattle liquid manure |
| Cattle | Low-excrement liquid manure | `I476` | Cattle liquid manure |
| Cattle | Staple manure | `I498` | Cattle staple manure |
| Cattle | Solid manure form loose housing | `I509` | Cattle manure form loose housing |
| Pigs | Liquid Manure | `I553` | Pig liquid manure |
| Pigs | Solid Manure | `I564` | Pig solid manure |
| Poultry | Broiler Manure | `I531 + I575` | Litter from broilers + Litter from pullets |
| Poultry | Laying hen manure | `I542` | Manure from laying hens |
| Poultry | Laying hen litter | `I520` | Litter from laying hens |
| Poultry | Dried poultry litter | `I531` | Litter from broilers |

## Coeficientes de TAN

Estes coeficientes transformam a quantidade de manure em TAN.

| Grupo animal | Tipo usado no calculo | Coeficiente TAN | Unidade do coeficiente | Como calcula TAN |
| --- | --- | ---: | --- | --- |
| Cattle | Liquid Manure | 2.3 | kg N/m3 | `quantidade_kg * 2.3 / densidade` |
| Cattle | Low-excrement liquid manure | 3.2 | kg N/m3 | `quantidade_kg * 3.2 / densidade` |
| Cattle | Staple manure | 0.8 | kg N/t | `quantidade_kg * 0.8 / 1000` |
| Cattle | Solid manure form loose housing | 1.3 | kg N/t | `quantidade_kg * 1.3 / 1000` |
| Pigs | Liquid Manure | 4.2 | kg N/m3 | `quantidade_kg * 4.2 / densidade` |
| Pigs | Solid Manure | 2.3 | kg N/t | `quantidade_kg * 2.3 / 1000` |
| Poultry | Broiler Manure | 10.0 | kg N/t | `(I531 + I575) / 1000 * 10.0` |
| Poultry | Laying hen manure | 6.3 | kg N/t | `I542 / 1000 * 6.3` |
| Poultry | Laying hen litter | 7.0 | kg N/t | `I520 / 1000 * 7.0` |
| Poultry | Dried poultry litter | 9.0 | kg N/t | `I531 / 1000 * 9.0` |

## Taxas de emissao e fatores

Tabela dos principais fatores usados no calculo:

| Grupo animal | Tipo usado no calculo | er usado | c_app | cx usado |
| --- | --- | ---: | ---: | --- |
| Cattle | Liquid Manure | 0.50 | -0.029 | `0.97 * 0.96 * c_season` |
| Cattle | Low-excrement liquid manure | 0.50 | -0.029 | `0.97 * 0.96 * c_season` |
| Cattle | Staple manure | 0.80 | 0 | `0.88 * c_season` |
| Cattle | Solid manure form loose housing | 0.80 | 0 | `0.88 * c_season` |
| Pigs | Liquid Manure | 0.35 | -0.029 | `0.97 * 0.96 * c_season` |
| Pigs | Solid Manure | 0.80 | 0 | `0.88 * c_season` |
| Poultry | Broiler Manure | 0.65 | 0 | `0.82 * c_season` |
| Poultry | Laying hen manure | 0.30 | 0 | `0.82 * c_season` |
| Poultry | Laying hen litter | 0.30 | 0 | `0.82 * c_season` |
| Poultry | Dried poultry litter | 0.30 | 0 | `0.82 * c_season` |

## Passo a passo do calculo

1. Identificar todas as aplicacoes de manure do usuario.
2. Classificar cada aplicacao por grupo animal: cattle, pigs ou poultry.
3. Classificar o tipo de manure dentro do grupo animal.
4. Converter a quantidade aplicada para `kg/ha` quando necessario.
5. Se o manure for liquido, exigir densidade em `kg/m3`.
6. Calcular o TAN do tipo de manure.
7. Buscar `er` e `c_app` pelo grupo e tipo de manure.
8. Calcular `cx` usando `c_season` e os fatores aplicaveis.
9. Calcular a emissao do tipo:

```text
emissaoTipo_kgNH3 = TAN_kgN * (er + c_app) * cx * (17 / 14)
```

10. Somar as emissoes de cattle, pigs e poultry.

```text
emissaoManure_kgNH3Ha = soma(emissaoTipo_kgNH3)
```

