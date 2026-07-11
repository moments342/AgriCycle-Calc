# Fertilizantes - catalogo NPK

Este documento mapeia a aba `Fertilizers`, que funciona como catalogo de composicao de fertilizantes e fontes de nutrientes.

Este bloco nao e uma emissao isolada. Ele deve alimentar outros motores, como amonia, NO2, N2O, nitrate leaching, fosforo, CO2 de ureia/calcario e metais pesados.

## Papel no sistema

Criar um catalogo:

```text
FertilizerCompositionCatalog
```

Ele deve responder:

```text
qual fracao de N, P2O5 e K2O existe em cada fertilizante?
qual fonte tecnica deve ser usada para N, P2O5 e K2O?
```

## Tabela de composicao

Cabecalhos rastreados:

| Celula | Valor |
| --- | --- |
| `Fertilizers!C3` | `Unspecified` |
| `Fertilizers!G3` | `%N` |
| `Fertilizers!H3` | `%P2O5` |
| `Fertilizers!I3` | `%K2O` |
| `Fertilizers!J3` | `Informacao` |

Valores rastreados:

| Fertilizante | N | P2O5 | K2O | Fonte observada |
| --- | ---: | ---: | ---: | --- |
| Ammonium nitrate (AN) | 0.32 | 0 | 0 | MAPA |
| Ammonium sulphate (AS) | 0.20 | 0 | 0 | MAPA |
| Calcium ammonium nitrate (CAN) | 0.20 | 0 | 0 | MAPA |
| Calcium Nitrate | 0.14 | 0 | 0 | MAPA |
| Di-Ammonium Phosphate (DAP) | 0.17 | 0.45 | 0 | MAPA |
| Hyperphosphate | 0 | 0.26 | 0 | WFLDB |
| Magnesium ammonium nitrate | 0.10 | 0 | 0 | MAPA |
| Mono-ammonium phosphate (MAP) | 0.09 | 0.48 | 0 | MAPA |
| Potassium chloride (KCl) | 0 | 0 | 0.50 | MAPA |
| Potassium nitrate | 0.12 | 0 | 0.44 | MAPA |
| Potassium sulphate | 0 | 0 | 0.48 | MAPA |
| Raw potassium | 0 | 0 | 0.26 | WFLDB |
| Single Superphosphate (SSP) | 0 | 0.18 | 0 | MAPA |
| Thomas meal | 0 | 0.16 | 0 | WFLDB |
| Triple superphosphate (TSP) | 0 | 0.41 | 0 | MAPA |
| Urea | 0.45 | 0 | 0 | MAPA |
| Urea Ammonium Nitrate (UAN) | 0.30 | 0 | 0 | Crop Nutrition |
| Urea Ammonium Sulphate (UAS) | 0.38 | 0 | 0 | fonte web indicada na planilha |

## Listas de fontes

A planilha tambem traz listas por nutriente:

```text
Fertilizers!B28 = FONTE DE N
Fertilizers!F28 = FONTE DE P2O5
Fertilizers!I28 = FONTE DE K2O
```

Exemplos:

```text
FONTE DE N:
[Select], Unspecified, Ammonium nitrate (AN), Ammonium sulphate (AS),
Calcium ammonium nitrate (CAN), Calcium Nitrate, Magnesium ammonium nitrate,
Urea, Urea Ammonium Nitrate (UAN)

FONTE DE P2O5:
[Select], Unspecified, Hyperphosphate, Single Superphosphate (SSP),
Thomas meal, Triple superphosphate (TSP)

FONTE DE K2O:
[Select], Unspecified, Potassium chloride (KCl), Potassium sulphate,
Raw potassium
```

## Regra de normalizacao

Quando o usuario informa uma quantidade de fertilizante comercial:

```text
nutrienteKgHa = fertilizanteKgHa * fracaoNutriente
```

Exemplos:

```text
N_ureia = kgUreiaHa * 0.45
P2O5_DAP = kgDapHa * 0.45
K2O_KCl = kgKclHa * 0.50
```

Para fertilizantes compostos customizados, a planilha usa percentuais informados no `Input Data`.

Exemplos ja observados em outros blocos:

```text
NK fertilizer:
  N = I298 * I299
  K2O = I298 * I300

NP fertilizer:
  N = I309 * I310
  P2O5 = I309 * I311

NPK fertilizer:
  N = I320 * I321
  P2O5 = I320 * I322
  K2O = I320 * I323
```

## Implementacao recomendada

Modelos:

```text
FertilizerComposition
- name
- nitrogenFraction
- p2o5Fraction
- k2oFraction
- source

FertilizerApplication
- fertilizerName
- amountKgHa
- customNPercent
- customP2o5Percent
- customK2oPercent
```

Servico:

```text
FertilizerNutrientNormalizer.normalize(application)
```

Saida:

```text
nitrogenKgHa
p2o5KgHa
k2oKgHa
```

Este servico deve ser usado pelos motores de emissao, mas nao deve gerar uma emissao propria.

## Inputs recomendados para o usuario

Fluxo:

```text
Qual fertilizante foi aplicado?
Qual quantidade em kg/ha?
O produto e uma formula customizada NK, NP ou NPK?
Se sim, informar %N, %P2O5 e %K2O.
```

Para insumos padronizados:

```text
usar a composicao do catalogo
```

Para `Unspecified`:

```text
exigir composicao manual antes de calcular nutrientes
```

## Pontos de atencao

- `P2O5` e `K2O` nao sao P e K elementares. Nao converter sem decisao tecnica explicita.
- A tabela e fonte de composicao, nao de fator de emissao.
- Alguns motores existentes usam grupos de fertilizantes, nao apenas nutrientes; preservar o nome do fertilizante original.
- `Unspecified` nao deve assumir fracao zero se o usuario estiver tentando calcular nutriente.
- Fertilizantes customizados devem validar percentuais entre 0 e 1.

## Verificacao programatica

- formula ativa conferida em: nao ha formula ambiental ativa; tabela de composicao conferida em `Fertilizers!C3:J21`.
- precedentes criticos conferidos: `Fertilizers!B28:I37`, e padroes de composicao customizada ja usados em `Input Data!I298:I323`.
- saida LCI conferida em: nao aplicavel; este bloco e catalogo de apoio.
- divergencias entre bloco e LCI: nao aplicavel.
