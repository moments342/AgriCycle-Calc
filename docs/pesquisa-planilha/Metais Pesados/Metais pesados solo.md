# Emissoes de metais pesados para o solo agricola - WFLDB adaptado ao Brasil

Este documento mapeia o subcalculo `Emissions of Heavy Metals to the soil - WFLDB adapted to Brazil`, localizado nas linhas 265 a 308 do bloco BR.

O subcalculo faz parte do bloco maior `Emissions of Heavy Metals to Agricultural Soil and Through erosion - SALCA-heavy metal - WFLDB adapted to Brazil`, iniciado na linha 229.

O objetivo e registrar a formula ativa que calcula o saldo de metais pesados acumulado no solo agricola, considerando entradas por fertilizantes minerais e dejetos organicos, menos a retirada pela colheita.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario ou sobrescritas manuais.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Quando a formula puxa `Input Data!I`, a coluna `I` e o valor consolidado usado e a coluna `C` traz o nome real do item quando existir.
- Nunca copiar valor por proximidade visual; usar apenas as referencias exatas das formulas ativas.
- Este subcalculo usa `F287:F292` como saidas. Nao confundir com `D250:D255`, que pertencem ao subcalculo de erosao para agua superficial.

## Saidas do bloco

Formula conceitual do bloco:

```text
Msoil i = acumulacao no solo do metal pesado i
```

Formula ativa por metal:

```text
Msoil_i =
  entrada_mineral_i
  + entrada_manure_i
  - retirada_colheita_i
```

Na planilha:

```text
F287: =C287+D287-(E287*$C$233)
F288: =C288+D288-(E288*$C$233)
F289: =C289+D289-(E289*$C$233)
F290: =C290+D290-(E290*$C$233)
F291: =C291+D291-(E291*$C$233)
F292: =C292+D292-(E292*$C$233)
```

Saidas ativas:

| Metal | Celula | Descricao | Unidade inferida |
| --- | --- | --- | --- |
| `Cd` | `F287` | Saldo de cadmio acumulado no solo agricola | `mg/ha*ano` |
| `Cu` | `F288` | Saldo de cobre acumulado no solo agricola | `mg/ha*ano` |
| `Pb` | `F289` | Saldo de chumbo acumulado no solo agricola | `mg/ha*ano` |
| `Cr` | `F290` | Saldo de cromo acumulado no solo agricola | `mg/ha*ano` |
| `Hg` | `F291` | Saldo de mercurio acumulado no solo agricola | `mg/ha*ano` |
| `As` | `F292` | Saldo de arsenio acumulado no solo agricola | `mg/ha*ano` |

Metais presentes como saida neste subcalculo:

```text
Cd, Cu, Pb, Cr, Hg e As
```

As tabelas tecnicas tambem possuem colunas para `Zn` e `Ni`, mas nao ha linhas de saida para `Zn` ou `Ni` em `F287:F292`.

## Saidas usadas no LCI

A secao LCI encontrada para este subcalculo fica em:

```text
BR - LCI!C1325 = Emissions to agricultural soil, kg
```

Mapeamento:

| Metal | LCI | Formula LCI | Conversao |
| --- | --- | --- | --- |
| `Cd` | `BR - LCI!D1326` | `='BR - Calc'!F287/1000000` | `mg` para `kg` |
| `Cu` | `BR - LCI!D1327` | `='BR - Calc'!F288/1000000` | `mg` para `kg` |
| `Pb` | `BR - LCI!D1328` | `='BR - Calc'!F289/1000000` | `mg` para `kg` |
| `Cr` | `BR - LCI!D1329` | `='BR - Calc'!F290/1000000` | `mg` para `kg` |
| `Hg` | `BR - LCI!D1330` | `='BR - Calc'!F291/1000000` | `mg` para `kg` |
| `As` | `BR - LCI!D1331` | `='BR - Calc'!F292/1000000` | `mg` para `kg` |

Contexto da secao:

```text
BR - LCI!C1326 = Cadmium
BR - LCI!C1327 = Copper
BR - LCI!C1328 = Lead
BR - LCI!C1329 = Chromium
BR - LCI!C1330 = Mercury
BR - LCI!C1331 = Arsenic
```

As celulas `E1326:E1331` dividem cada saida por `D14`, gerando a versao por unidade de produto.

## Parte 1 - estrutura da formula

Cabecalhos ativos:

```text
C286 = A*Acontent i
D286 = B*Bcontent i
E286 = D content i
F286 = M soil i
```

Formula teorica das entradas:

```text
Soma_inputs_i = A * Acontent i + B * Bcontent i + C
```

Onde:

```text
A = fertilizer application
Acontent i = heavy metal content i for fertilizer applied
B = manure application
Bcontent i = heavy metal content i for manure applied
C = deposition = 0
```

Formula teorica das saidas:

```text
Soma_outputs_i = D * Dcontent i
```

Onde:

```text
D = yield [kg DM/ha/yr]
Dcontent i = heavy metal content i for crop [mg/kg DM]
```

Formula ativa final:

```text
Msoil_i = (A*Acontent_i) + (B*Bcontent_i) - (D*Dcontent_i)
```

Como `C = deposition = 0`, a deposicao nao aparece nas formulas finais.

Ponto importante:

```text
O resultado pode ser negativo se a retirada pela colheita for maior que as entradas por fertilizante e manure.
```

## Parte 2 - entrada por fertilizantes minerais `C287:C292`

As celulas `C287:C292` calculam:

```text
entrada_mineral_i =
  soma(
    quantidade_fertilizante
    * teor_metal_no_fertilizante
  )
```

O padrao da formula e:

```text
C287 =
  SUM(
    $C$268 * INDEX($C$898:$J$914, MATCH($B$268,$B$898:$B$914,0), MATCH(B287,$C$897:$J$897,0)),
    ...
    $C$284 * INDEX($C$898:$J$914, MATCH($B$284,$B$898:$B$914,0), MATCH(B287,$C$897:$J$897,0))
  )
```

As formulas `C288:C292` repetem a mesma estrutura, trocando o metal de busca por `B288:B292`.

### Quantidades de fertilizantes minerais

| Celula | Grupo usado no calculo | Formula de quantidade |
| --- | --- | --- |
| `C268` | `Ammonium nitrate (AN)` | `Input Data!I152 + I184 + I194 + I425 + I384 + I288` |
| `C269` | `Ammonium sulphate (AS)` | `Input Data!I174 + I435` |
| `C270` | `Limestone` | `Input Data!I108` |
| `C271` | `Lime` | `Input Data!I99` |
| `C272` | `Gypsum` | `Input Data!I89` |
| `C273` | `Calcium and Magnesium Silicate` | `Input Data!I88` |
| `C274` | `Potassium chloride (KCl)` | `Input Data!I332 + I465 + (I298*I300) + (I320*I323)` |
| `C275` | `Triple superphosphate (TSP)` | `Input Data!I404` |
| `C276` | `Di-Ammonium Phosphate (DAP)` | `Input Data!I224` |
| `C277` | `Calcium ammonium nitrate (CAN)` | `Input Data!I204 + I214` |
| `C278` | `Magnesium ammonium nitrate` | `Input Data!I246` |
| `C279` | `Potassium sulphate` | `Input Data!I342 + I363` |
| `C280` | `Potassium nitrate` | `Input Data!I352` |
| `C281` | `Hyperphosphate` | `Input Data!I236 + I256` |
| `C282` | `Single Superphosphate (SSP)` | `Input Data!I373 + I394 + I455 + (I309*I311) + (I320*I322)` |
| `C283` | `Mono-Ammonium Phosphate (MAP)` | `Input Data!I266 + I163` |
| `C284` | `Urea` | `Input Data!I415 + I278 + I445 + (I298*I299) + (I309*I310) + (I320*I321)` |

### Nomes reais dos principais `Input Data!I`

| Referencia | Nome real em `Input Data!C` |
| --- | --- |
| `I88` | `Calcium and Magnesium Silicate` |
| `I89` | `Gypsum, kg` |
| `I99` | `Lime (CaO), kg` |
| `I108` | `Limestone (CaCO3), kg` |
| `I152` | `Ammonium Nitrate (AN)` |
| `I163` | `Ammonium Phosphate (AP)` |
| `I174` | `Ammonium Sulphate (AS)` |
| `I184` | `Anhydrous Ammonia` |
| `I194` | `Aqua-Ammonia` |
| `I204` | `Calcium Ammonium Nitrate (CAN)` |
| `I214` | `Calcium Nitrate` |
| `I224` | `Di-Ammonium Phosphate (DAP)` |
| `I236` | `Hyperphosphate` |
| `I246` | `Magnesium Ammonium Nitrate` |
| `I256` | `Magnesium Thermophosphate` |
| `I266` | `Mono-Ammonium Phosphate (MAP)` |
| `I278` | `N Solutions` |
| `I288` | `Nitric Acid` |
| `I298` | `NK fertilizer` |
| `I299` | `%N` |
| `I300` | `%K2O` |
| `I309` | `NP fertilizer` |
| `I310` | `%N` |
| `I311` | `%P2O5` |
| `I320` | `NPK fertilizer` |
| `I321` | `%N` |
| `I322` | `%P2O5` |
| `I323` | `%K2O` |
| `I332` | `Potassium Chloride (KCl)` |
| `I342` | `Potassium Magnesium Sulfate` |
| `I352` | `Potassium Nitrate` |
| `I363` | `Potassium Sulphate` |
| `I373` | `Single Superphosphate (SSP)` |
| `I384` | `Sodium Nitrate` |
| `I394` | `Thomas Meal` |
| `I404` | `Triple Superphosphate (TSP)` |
| `I415` | `Urea` |
| `I425` | `Urea Ammonium Nitrate (UAN)` |
| `I435` | `Urea Ammonium Sulphate (UAS)` |
| `I445` | `Other straight N compounds` |
| `I455` | `Other straight P compounds` |
| `I465` | `Other straight K compounds` |

Ponto importante:

```text
As formulas com `I298*I299`, `I309*I310` e `I320*I321` usam fertilizantes mistos/customizados multiplicados por sua composicao.
```

## Parte 3 - teores de metais em fertilizantes minerais

A tabela de teores usada pelas formulas `C287:C292` fica em:

```text
B897:J914
```

Cabecalhos:

```text
C897 = Cd
D897 = Cu
E897 = Zn
F897 = Pb
G897 = Ni
H897 = Cr
I897 = Hg
J897 = As
```

Embora a tabela contenha `Zn` e `Ni`, as saidas finais do subcalculo usam apenas `Cd`, `Cu`, `Pb`, `Cr`, `Hg` e `As`.

Alguns valores da tabela estao vazios. Quando usados dentro de `SUM(...)`, esses vazios se comportam como zero na agregacao.

## Parte 4 - entrada por manure `D287:D292`

As celulas `D287:D292` calculam:

```text
entrada_manure_i =
  soma(
    quantidade_manure
    * teor_metal_no_manure
  )
```

O padrao da formula e:

```text
D287 =
  SUM(
    $E$268 * INDEX($C$917:$J$925, MATCH($D$268,$B$917:$B$925,0), MATCH(B287,$C$916:$J$916,0)),
    ...
    $E$275 * INDEX($C$917:$J$925, MATCH($D$275,$B$917:$B$925,0), MATCH(B287,$C$916:$J$916,0))
  )
```

As formulas `D288:D292` repetem a mesma estrutura, trocando o metal de busca por `B288:B292`.

### Quantidades de manure

| Celula | Grupo usado no calculo | Formula de quantidade |
| --- | --- | --- |
| `E268` | `Cattle liquid manure` | `Input Data!I476` |
| `E269` | `Cattle slurry` | `Input Data!I487` |
| `E270` | `Cattle staple manure` | `Input Data!I498` |
| `E271` | `Cattle manure form loose housing` | `Input Data!I509` |
| `E272` | `Litter from laying hens` | `Input Data!I520 + I575 + I542` |
| `E273` | `Litter from broilers` | `Input Data!I531` |
| `E274` | `Pig liquid manure` | `Input Data!I553` |
| `E275` | `Pig solid manure` | `Input Data!I564` |

### Nomes reais dos `Input Data!I` de manure

| Referencia | Nome real em `Input Data!C` |
| --- | --- |
| `I476` | `Cattle liquid manure` |
| `I487` | `Cattle slurry` |
| `I498` | `Cattle staple manure` |
| `I509` | `Cattle manure form loose housing` |
| `I520` | `Litter from laying hens` |
| `I531` | `Litter from broilers` |
| `I542` | `Manure from laying hens` |
| `I553` | `Pig liquid manure` |
| `I564` | `Pig solid manure` |
| `I575` | `Litter from pullets` |

## Parte 5 - teores de metais em manure

A tabela de teores usada pelas formulas `D287:D292` fica em:

```text
B916:J925
```

Cabecalhos:

```text
C916 = Cd
D916 = Cu
E916 = Zn
F916 = Pb
G916 = Ni
H916 = Cr
I916 = Hg
J916 = As
```

Embora a tabela contenha `Zn` e `Ni`, as saidas finais do subcalculo usam apenas `Cd`, `Cu`, `Pb`, `Cr`, `Hg` e `As`.

Ponto importante:

```text
A coluna `As` da tabela de manure esta vazia para os grupos rastreados.
```

## Parte 6 - retirada pela colheita `E287:E292 * C233`

O termo de retirada da colheita e:

```text
retirada_colheita_i = Dcontent_i * D
```

Na planilha:

```text
D = C233
Dcontent_i = E287:E292
```

Inputs diretos:

| Celula | Descricao |
| --- | --- |
| `C232` | Cultura usada para buscar `Dcontent i` na tabela de crop |
| `C233` | `D`, rendimento em `kg DM/ha/yr` |
| `C236` | Teor manual de `Cd` no crop |
| `C237` | Teor manual de `Cu` no crop |
| `C238` | Teor manual de `Pb` no crop |
| `C239` | Teor manual de `Cr` no crop |
| `C240` | Teor manual de `Hg` no crop |
| `C241` | Teor manual de `As` no crop |

Formula ativa de `Dcontent i`:

```text
E287 =
  IF(
    AND($C$232="[Select]", C236=""),
    0,
    IF(
      AND($C$232<>"[Select]", C236=""),
      INDEX(Cust_HM_crop, MATCH($C$232,$B$929:$B$943,0), MATCH(B287,$C$928:$J$928,0)),
      C236
    )
  )
```

As formulas `E288:E292` repetem a mesma estrutura usando `C237:C241` e `B288:B292`.

Em linguagem de dominio:

```text
Dcontent_i =
  0, se nenhuma cultura foi selecionada e nenhum teor manual foi informado;
  valor da tabela de crop, se a cultura foi selecionada e o teor manual esta vazio;
  valor manual, se o usuario informou teor manual.
```

Validacao rastreada:

```text
C232 = lista B928:B943
```

## Parte 7 - tabela de teores em crop

A tabela usada para `Dcontent i` fica em:

```text
B928:J943
```

Cabecalhos:

```text
C928 = Cd
D928 = Cu
E928 = Zn
F928 = Pb
G928 = Ni
H928 = Cr
I928 = Hg
J928 = As
```

Culturas/opcoes rastreadas:

```text
Grass/Hay
Maize grains
Maize silage
Wheat grains
Wheat straw
Barley grains
Barley straw
Rye straw
Potatoes
Rape seed
Faba beans
Soya beans
Protein peas
Sugar beets
Rice grains
```

Pontos criticos:

```text
Sugarcane nao aparece na lista de crop usada por este subcalculo.
Algumas linhas de `Hg` contem `na`.
A coluna `As` da tabela de crop esta vazia para as culturas rastreadas.
```

Se uma cultura com `Hg = na` for usada e `C233` estiver preenchido, `F291 = C291 + D291 - (E291*C233)` pode gerar erro por multiplicar texto.
Para o motor futuro, isso precisa virar validacao explicita ou valor nulo tratado.

## Inputs recomendados para o usuario

Fluxo recomendado:

```text
Quais fertilizantes/corretivos foram aplicados e em quais quantidades?
Quais dejetos organicos/manures foram aplicados e em quais quantidades?
Qual cultura/produto colhido representa a retirada de metais?
Qual o rendimento em kg de materia seca por hectare por ano?
O usuario possui analise propria de teor de metais no crop?
Se sim, permitir informar Cd, Cu, Pb, Cr, Hg e As manualmente.
```

Para cana-de-acucar, ha uma lacuna importante:

```text
Sugarcane nao existe na lista de crop do subcalculo.
```

Entao o P0.3 nao deve escolher automaticamente uma cultura substituta sem decisao tecnica.
Opcoes futuras:

```text
usar teores manuais por analise;
criar fator curado para cana;
ou deixar retirada por crop como 0 quando nao houver fator aprovado.
```

## Pontos de atencao e lacunas

- As saidas comparaveis do subcalculo sao `F287:F292`.
- O LCI converte `mg` para `kg` dividindo por `1.000.000`.
- `C287:C292` representam entradas por fertilizantes minerais.
- `D287:D292` representam entradas por manure.
- `E287:E292 * C233` representa retirada pela colheita.
- `C = deposition = 0`; deposicao nao entra na formula ativa.
- O resultado pode ser negativo.
- As tabelas tecnicas possuem `Zn` e `Ni`, mas o subcalculo nao tem saidas finais para esses metais.
- `Sugarcane` nao aparece na lista de crop.
- `Hg` pode retornar `na` para algumas culturas.
- `As` esta vazio na tabela de crop e na tabela de manure rastreada.
- Fertilizantes mistos/customizados entram por multiplicacoes como `I298*I299`, `I309*I310` e `I320*I321`; esses termos misturam quantidade e composicao.

## Verificacao programatica

- Titulo do subcalculo conferido em: `B265`.
- Saidas ativas conferidas em: `F287`, `F288`, `F289`, `F290`, `F291`, `F292`.
- Formulas de entrada mineral conferidas em: `C287:C292`.
- Formulas de entrada por manure conferidas em: `D287:D292`.
- Formulas de retirada por crop conferidas em: `E287:E292` e `C233`.
- Quantidades de fertilizantes minerais conferidas em: `C268:C284`.
- Quantidades de manure conferidas em: `E268:E275`.
- Tabelas de teor conferidas em: `B897:J914`, `B916:J925` e `B928:J943`.
- Saidas LCI conferidas em: `D1326:D1331`.
- Divergencia entre bloco e LCI: nao. O LCI usa `F287:F292 / 1000000`.
