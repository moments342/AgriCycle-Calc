# Emissoes por queima de biomassa em area agricola - IPCC 2006/2019

Este documento mapeia o calculo `Emissions from Biomass Burning in Cropland - IPCC 2006/2019`, localizado nas linhas 203 a 216 do bloco BR.

O objetivo e registrar a formula ativa que calcula emissoes de gases pela queima de biomassa/residuos em area agricola.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario ou selecoes.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Neste bloco, `E208` e `F208` sao listas de selecao por validacao, mas nao estao pintadas como `#f2f2f2`; devem ser tratadas como selecoes do usuario mesmo assim.
- Sempre usar a formula ativa da coluna `G`, nao apenas a formula conceitual escrita em `B205`.

## Saidas do bloco

Formula teorica do bloco:

```text
Lfire = A * MB * Cf * Gef * 10^-3
```

Em linguagem de dominio:

```text
emissao_gas_kg =
  area_queimada_ha
  * massa_combustivel_kg_ha
  * fator_combustao
  * fator_emissao_g_kg
  * 10^-3
```

O fator `10^-3` converte o fator de emissao de `g/kg` para `kg/kg`.

Saidas ativas por gas:

| Gas | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `CO2` | `G212` | CO2 biogenico da queima | `kg` |
| `CO` | `G213` | Monoxido de carbono biogenico da queima | `kg` |
| `CH4` | `G214` | Metano biogenico da queima | `kg` |
| `N2O` | `G215` | Oxido nitroso da queima | `kg` |
| `NOx` | `G216` | Oxidos de nitrogenio da queima | `kg` |

## Saidas usadas no LCI

As saidas do bloco entram no LCI em linhas diferentes:

```text
BR - LCI!D799 = 'BR - Calc'!G212
BR - LCI!D802 = 'BR - Calc'!G213
BR - LCI!D803 = 'BR - Calc'!G214
BR - LCI!D797 = 'BR - Calc'!E96 + 'BR - Calc'!E153 + 'BR - Calc'!G215
BR - LCI!D798 = 'BR - Calc'!D54 + 'BR - Calc'!G216
```

Contexto das linhas:

```text
BR - LCI!C797 = Dinitrogen monoxide - N2O
BR - LCI!C798 = Nitrogen Oxides - NO2
BR - LCI!C799 = Carbon dioxide - CO2 biogenic
BR - LCI!C802 = Carbon monoxide - CO biogenic
BR - LCI!C803 = Methane - CH4 biogenic
```

Ponto importante:

```text
G215 e G216 sao saidas isoladas da queima de biomassa.
D797 e D798 sao saidas consolidadas do LCI, porque somam outros modulos.
```

## Parte 1 - entradas diretas do bloco

| Variavel | Celula | Descricao | Unidade | Observacao |
| --- | --- | --- | --- | --- |
| `A` | `G206` | Area queimada | `ha` | Input direto `#f2f2f2` |
| `MB` | `G207` | Massa de combustivel disponivel para combustao | `kg/ha` | Input direto `#f2f2f2` |
| tipo de vegetacao | `E208` | Grupo usado para filtrar a lista de subtipo | lista | Tem validacao, mas nao esta pintado como input |
| subtipo/fonte de Cf | `F208` | Chave usada para buscar `Cf` | lista | Tem validacao, mas nao esta pintado como input |
| categoria de Gef | `F211` | Categoria usada para buscar fatores de emissao | lista | Input direto `#f2f2f2` |

Validacoes rastreadas:

```text
E208 = lista em B824:Y824
F208 = lista dinamica baseada em E208
F211 = lista em B814:B819
```

Categorias de `F211`:

| Categoria | CO2 | CO | CH4 | N2O | NOx |
| --- | ---: | ---: | ---: | ---: | ---: |
| `Agricultural residues` | 1515 | 92 | 2.7 | 0.07 | 2.5 |
| `Biofuel burning` | 1550 | 78 | 6.1 | 0.06 | 1.1 |
| `Extra tropical forest` | 1569 | 107 | 4.7 | 0.26 | 3 |
| `Savanna and grassland` | 1613 | 65 | 2.3 | 0.21 | 3.9 |
| `Tropical Forest` | 1580 | 104 | 6.8 | 0.2 | 1.6 |

Unidade dos fatores de emissao:

```text
g gas / kg materia seca queimada
```

## Parte 2 - fator de combustao Cf

Formula ativa:

```text
G208 = IF(F208="[Select]","",VLOOKUP(F208,C835:D886,2,FALSE))
```

Ou seja:

```text
Cf = fator encontrado na tabela C835:D886 pela chave F208
```

Valores relevantes para residuos agricolas:

| Chave em `F208` | Celula na tabela | `Cf` |
| --- | --- | ---: |
| `Wheat residues ` | `D882` | 0.9 |
| `Maize residues` | `D883` | 0.8 |
| `Rice residues` | `D884` | 0.8 |
| `Sugarcane` | `D885` | 0.8 |
| `Other Crops` | `D886` | 0.85 |

A tabela `C835:D886` tambem contem fatores para florestas, savanas, pastagens, arbustais, peatland e wetlands. O motor futuro nao deve copiar a tabela inteira sem curadoria; deve declarar quais opcoes agricolas serao aceitas.

## Parte 3 - fatores de emissao Gef

`F209` apenas exibe os fatores selecionados por categoria:

```text
F209 =
  IF(
    F211="[Select] (Category)",
    "",
    "CO2 = " & INDEX(C815:G819,...)
    & "; CO = " & INDEX(C815:G819,...)
    & "; CH4 = " & INDEX(C815:G819,...)
    & "; N2O = " & INDEX(C815:G819,...)
    & "; NOx = " & INDEX(C815:G819,...)
  )
```

`F209` nao e a saida do calculo. As saidas reais estao em `G212:G216`.

## Parte 4 - formulas ativas por gas

### CO2

Formula ativa:

```text
G212 =
  IF(
    E208="[Select](Vegetation type)",
    0,
    IF(
      OR(
        E208="All savanna grasslands (early dry season burns)",
        E208="Savanna Grasslands/Pastures (mid/late dry season burns)",
        E208="All savanna grasslands (mid/late dry season burns)",
        E208="Other vegetation types",
        E208="Agricultural residues (Post-harvest field burning)"
      ),
      0,
      G206*G207*VLOOKUP(F208,C835:D886,2,FALSE)*VLOOKUP(F211,B815:C819,2,FALSE)*10^-3
    )
  )
```

Ponto importante:

```text
Para E208 = Agricultural residues (Post-harvest field burning), CO2 biogenico vira 0.
```

Isso afeta diretamente o caso de residuos agricolas como cana, se o usuario escolher esse grupo em `E208`.

### CO, CH4, N2O e NOx

Formulas ativas:

```text
G213 =
  IF(E208="[Select](Vegetation type)",0,
    G206*G207*VLOOKUP(F208,C835:D886,2,FALSE)*VLOOKUP(F211,B815:D819,3,FALSE)*10^-3
  )

G214 =
  IF(E208="[Select](Vegetation type)",0,
    G206*G207*VLOOKUP(F208,C835:D886,2,FALSE)*VLOOKUP(F211,B815:E819,4,FALSE)*10^-3
  )

G215 =
  IF(E208="[Select](Vegetation type)",0,
    G206*G207*VLOOKUP(F208,C835:D886,2,FALSE)*VLOOKUP(F211,B815:F819,5,FALSE)*10^-3
  )

G216 =
  IF(E208="[Select](Vegetation type)",0,
    G206*G207*VLOOKUP(F208,C835:D886,2,FALSE)*VLOOKUP(F211,B815:G819,6,FALSE)*10^-3
  )
```

Estas formulas nao zeram para `Agricultural residues (Post-harvest field burning)`. O zero especial aparece apenas em `G212`.

## Inputs recomendados para o usuario

Fluxo recomendado:

```text
Houve queima de residuos ou biomassa no talhao?
Qual area foi queimada em hectares?
Qual massa seca de biomassa/residuo ficou disponivel para queima em kg/ha?
Qual tipo de biomassa/residuo foi queimado?
Qual categoria de fator de emissao se aplica?
```

Para cana-de-acucar, o caminho mais provavel na planilha e:

```text
E208 = Agricultural residues (Post-harvest field burning)
F208 = Sugarcane
F211 = Agricultural residues
```

Com essa selecao, `Cf = 0.8`, `CO2 biogenico = 0` e os demais gases usam a categoria `Agricultural residues`.

## Pontos de atencao e lacunas

- As saidas comparaveis do bloco sao `G212`, `G213`, `G214`, `G215` e `G216`.
- `F209` e apenas uma visualizacao textual dos fatores, nao uma saida de emissao.
- `E208` e `F208` sao selecoes de usuario por validacao, mas nao estao pintadas como `#f2f2f2`.
- Se `E208` estiver como `[Select](Vegetation type)`, todas as saidas retornam `0`.
- Se `F208` ficar como `[Select]` enquanto `E208` nao esta selecionado como placeholder, as formulas podem retornar erro `#N/A`.
- O CO2 biogenico (`G212`) e zerado para alguns grupos, incluindo `Agricultural residues (Post-harvest field burning)`.
- No LCI, N2O e NOx da queima entram somados a outros modulos em `D797` e `D798`; para auditar somente queima, usar `G215` e `G216`.
- A linha `BR - LCI!C798` fala em `NO2`, mas a saida do bloco e `NOx` (`G216`). Essa diferenca precisa ser preservada como alerta.
- A [pesquisa da issue #42 sobre a convencao de massa](Convencao%20de%20massa%20NOx%20-%20issue%2042.md) rastreou os fatores ate Andreae e Merlet (2001), Tabela 1, p. 959: `NOx (as NO)`. A [entrega da #42](../../implementacao/issue-42.md) documenta a normalizacao de area e massa e as condicoes da reconciliacao, mantendo a soma original como diagnostico.

## Verificacao programatica

- Formula conceitual conferida em: `B205`.
- Inputs diretos conferidos por cor `#f2f2f2`: `G206`, `G207`, `F211`.
- Selecoes com validacao, mas sem cor de input, conferidas em: `E208`, `F208`.
- Fator de combustao conferido em: `G208` e tabela `C835:D886`.
- Fatores de emissao conferidos em: `B814:G819`.
- Saidas ativas conferidas em: `G212`, `G213`, `G214`, `G215`, `G216`.
- Saidas LCI conferidas em: `D797`, `D798`, `D799`, `D802`, `D803`.
- Divergencia entre bloco e LCI: parcial. `CO2`, `CO` e `CH4` entram diretamente; `N2O` e `NOx` entram somados a outros modulos.
