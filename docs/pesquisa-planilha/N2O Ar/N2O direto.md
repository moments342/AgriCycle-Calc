# N2O para o ar - emissao direta - IPCC 2019 adaptado

Este documento mapeia a parte de emissao direta do bloco `Emissions of N2O to the air - TIER 1 - IPCC 2019 - Adapted`, localizada nas linhas 89 a 146 do bloco BR.

O objetivo e registrar a regra ativa de calculo em linguagem agricola, separando os fatos da planilha das decisoes futuras de produto.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Quando uma formula puxa `Input Data!I`, a coluna `I` e o valor consolidado usado.
- O nome real do item do `Input Data` deve ser conferido na coluna `C`.
- Se a linha do `Input Data` disser apenas `N`, o nome real vem da linha pai imediatamente acima.

## Saida da emissao direta

Formula ativa:

```text
E96 = IF(E95="",0,(SUM(E93:E95))*(44/28))
```

Em linguagem de dominio:

```text
N2O_direto_kg =
  (N2O_N_por_insumos
   + N2O_N_solos_organicos
   + N2O_N_urina_esterco_pastejo)
  * (44 / 28)
```

Onde:

| Saida | Formula rastreada | Significado | Unidade |
| --- | --- | --- | --- |
| `E93` | `E109` | N2O-N direto vindo de insumos de nitrogenio em solos manejados | `kg N2O-N` |
| `E94` | `E101` | N2O-N direto vindo de solos organicos manejados | `kg N2O-N` |
| `E95` | `E146` | N2O-N direto vindo de urina e esterco depositados em solos pastejados | `kg N2O-N` |
| `E96` | `(E93 + E94 + E95) * 44/28` | Emissao direta de N2O | `kg N2O` |

Observacao importante: `44/28` converte `N2O-N` para `N2O`.

## Saida usada no LCI

A linha LCI encontrada para N2O e:

```text
BR - LCI!D797 = 'BR - Calc'!E96 + 'BR - Calc'!E153 + 'BR - Calc'!G215
```

Consequencia:

```text
saida_LCI_N2O =
  N2O_direto
  + N2O_indireto
  + N2O_queima_biomassa
```

Este documento cobre apenas a contribuicao direta `E96`.
A parcela `E153` fica no documento de emissao indireta.
A parcela `G215` vem do bloco de queima de biomassa em area agricola, fora do recorte de linhas 89 a 168.

## Parte 1 - N2O-N de solos organicos manejados

Formula ativa:

```text
E101 = IF(AND(E99="",E100=""),0,E99*E100)
```

Em linguagem de dominio:

```text
N2O_N_solos_organicos =
  area_solo_organico_ha
  * fator_emissao_solo_organico
```

### Inputs e constantes

| Celula | Papel | Descricao | Unidade |
| --- | --- | --- | --- |
| `E99` | input direto | Area de solo organico manejado | `ha` |
| `D100` | input direto | Tipo de solo organico/manejo | lista |
| `E100` | calculo | Fator de emissao conforme `D100` | `kg N2O-N / ha * ano` |

Lista observada em `D100`:

```text
[Select], Grassland, Peatlands Managed for Extraction
```

Formula do fator:

```text
se D100 = "[Select]":
  EF2 = 0
se D100 = "Grassland":
  EF2 = 5
senao:
  EF2 = 3.6
```

## Parte 2 - N2O-N por insumos de nitrogenio

Formula ativa:

```text
E109 = SUM(E104:E107) * E108
```

Em linguagem de dominio:

```text
N2O_N_por_insumos =
  (FSN + FON + FCR + FSOM) * EF1
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `FSN` | `E104` | Nitrogenio de fertilizantes minerais aplicados ao solo | `kg N` |
| `FON` | `E105` | Nitrogenio de manure, compostos, lodo, filter cake, vinhaca e outros organicos | `kg N` |
| `FCR` | `E106` | Nitrogenio em residuos de cultura | `kg N` |
| `FSOM` | `E107` | Nitrogenio mineralizado em solos minerais por perda de carbono | `kg N` |
| `EF1` | `E108 = 0.01` | Fator de emissao para insumos de N | `kg N2O-N / kg N input` |

### FSN - fertilizantes minerais

Formula ativa:

```text
E104 = ' Input Data'!I149
```

Nome real no `Input Data`:

```text
Total mineral fertilisers applied, kg of N
```

No produto, isso deve vir do cadastro de fertilizantes minerais, em `kg N`.

### FON - fontes organicas de nitrogenio

Formula ativa:

```text
E105 =
  SUM(
    I477, I488, I499, I510, I521, I532,
    I543, I554, I565, I576, I656, I668
  )
```

Mapeamento pelo `Input Data`:

| Referencia | Nome real | Observacao |
| --- | --- | --- |
| `I477` | Cattle liquid manure - N | linha `N` vinculada a `Cattle liquid manure` |
| `I488` | Cattle slurry - N | linha `N` vinculada a `Cattle slurry` |
| `I499` | Cattle staple manure - N | linha `N` vinculada a `Cattle staple manure` |
| `I510` | Cattle manure form loose housing - N | linha `N` vinculada a `Cattle manure form loose housing` |
| `I521` | Litter from laying hens - N | linha `N` vinculada a `Litter from laying hens` |
| `I532` | Litter from broilers - N | linha `N` vinculada a `Litter from broilers` |
| `I543` | Manure from laying hens - N | linha `N` vinculada a `Manure from laying hens` |
| `I554` | Pig liquid manure - N | linha `N` vinculada a `Pig liquid manure` |
| `I565` | Pig solid manure - N | linha `N` vinculada a `Pig solid manure` |
| `I576` | Litter from pullets - N | linha `N` vinculada a `Litter from pullets` |
| `I656` | Filter cake - N, kg | linha `N, kg` vinculada a `Filter cake, kg` |
| `I668` | Vinasse - N, kg | linha `N, kg` vinculada a `Vinasse, m3` |

No produto, isso deve ser calculado a partir dos cadastros de manure/esterco/dejetos, filter cake e vinhaca.

Ponto de revisao: o rotulo da linha `B105` menciona manure, compost, sewage sludge e outros organicos.
Porem, a formula ativa de `E105` soma somente as referencias listadas acima.
Na busca feita no `Input Data`, nao apareceu uma linha propria de compost ou sewage sludge dentro dessa soma.
Se esses materiais existirem no produto, precisam ser mapeados para uma das referencias ja usadas ou virar nova decisao tecnica.

### FSOM - mineralizacao em solos minerais

Formula ativa:

```text
E113 = IF(E112="",0,E111*(1/E112)*1000)
E107 = E113
```

Em linguagem de dominio:

```text
FSOM =
  perda_anual_carbono_solo_tC
  * (1 / razao_CN_materia_organica)
  * 1000
```

Inputs diretos:

| Celula | Descricao | Unidade |
| --- | --- | --- |
| `E111` | Perda anual media de carbono do solo | `t C` |
| `E112` | Relacao C/N da materia organica do solo | adimensional |

Se `E112` estiver vazio, a planilha retorna `0`.

## Parte 3 - FCR, nitrogenio em residuos de cultura

Formula ativa:

```text
E106 = IF(D106<>"",D106,E124)
```

Ou seja:

```text
se FCR informado diretamente:
  usar D106
senao:
  calcular FCR por cultura em E124
```

Formula ativa de `E124`:

```text
FCR =
  AGR * NAG * (1 - FracRemove - (FracBurnt * Cf))
  + BGR * NBG
```

Na planilha:

```text
E124 = (E117*E118*(1-E119-(E120*E121)))+(E122*E123)
```

### Componentes do FCR

| Variavel | Celula | Origem ativa | Unidade |
| --- | --- | --- | --- |
| `AGR` | `E117` | `E129 * RAG(T)` pelo catalogo `FCR_data` | `kg d.m. yr-1` |
| `NAG` | `E118` | teor de N acima do solo pelo `FCR_data` | `kg N / kg d.m.` |
| `FracRemove` | `E119` | input direto | adimensional |
| `FracBurnt` | `E120` | `G206 / Input Data!I8` | adimensional |
| `Cf` | `E121` | lookup por `F208` na tabela `C835:D886` | adimensional |
| `BGR` | `E122` | `E134` | `kg d.m. yr-1` |
| `NBG` | `E123` | teor de N abaixo do solo pelo `FCR_data` | `kg N / kg d.m.` |

Formulas ativas dos componentes:

```text
E117 =
  E129
  * IF(
      E116="[Select]",
      0,
      INDEX(
        FCR_data,
        MATCH(E116,B1307:B1327,0),
        MATCH("Ratio of aboveground residue dry matter to harvested yield (RAG (T))",C1306:G1306,0)
      )
    )

E118 =
  IF(
    E116="[Select]",
    0,
    INDEX(
      FCR_data,
      MATCH(E116,B1307:B1327,0),
      MATCH("N content of above-ground residues (N AG(T))",C1306:G1306,0)
    )
  )

E120 = IFERROR(G206 / ' Input Data'!I8, 0)

E121 =
  IF(
    F208="[Select]",
    0,
    VLOOKUP(F208,C835:D886,2,FALSE)
  )

E122 = E134

E123 =
  IF(
    E116="[Select]",
    0,
    INDEX(
      FCR_data,
      MATCH(E116,B1307:B1327,0),
      MATCH("N content of below-ground residues (N BG(T))",C1306:G1306,0)
    )
  )
```

`Input Data!I8` tem nome real `Productive Area, ha`.
Logo, `FracBurnt` e calculado como:

```text
FracBurnt = area_queimada_ha / hectares_produtivos
```

### Subcalculo de biomassa seca

Formulas ativas:

```text
E127 = ' Input Data'!I14
E128 = IFNA(IF(D128<>0,D128,DRY_do_FCR_data),0)
E129 = IF(E116="[Select]",0,E127*E128)
E130 = E139
E131 = RS_do_FCR_data
E132 = 1
E133 = input direto, default 1
E134 = (E129+E130)*E131*E132*E133
E137 = E129
E138 = RAG_do_FCR_data
E139 = E138*E137
```

Formulas ativas do catalogo e da biomassa:

```text
E128 =
  IFNA(
    IF(
      D128<>0,
      D128,
      INDEX(
        FCR_data,
        MATCH(E116,B1307:B1327,0),
        MATCH("Dry matter fraction of harvested product (DRY)",C1306:G1306,0)
      )
    ),
    0
  )

E131 =
  IF(
    E116="[Select]",
    0,
    INDEX(
      FCR_data,
      MATCH(E116,B1307:B1327,0),
      MATCH("Ratio of belowground biomass to above-ground biomass (RS (T))",C1306:G1306,0)
    )
  )

E138 =
  IF(
    E116="[Select]",
    0,
    INDEX(
      FCR_data,
      MATCH(E116,B1307:B1327,0),
      MATCH("Ratio of aboveground residue dry matter to harvested yield (RAG (T))",C1306:G1306,0)
    )
  )
```

Ponto de revisao sobre `E127`:

```text
E127 = ' Input Data'!I14
```

A linha `Input Data!14` nao tem nome na coluna `C` e, na planilha revisada, `F14`, `G14` e o valor cacheado de `I14` aparecem vazios.
Mesmo assim, `BR - Calc!B127` descreve `E127` como `Yield Fresh(T) = harvested fresh yield for crop T`.
Para o motor, isso deve ser tratado como lacuna critica: confirmar de onde vira a produtividade fresca antes de implementar o FCR.
No produto P0.3, o candidato natural e a produtividade cadastrada da fazenda/talhao, mas isso e uma decisao de dominio, nao um fato confirmado pela formula ativa.

Inputs diretos relacionados:

| Celula | Descricao | Unidade |
| --- | --- | --- |
| `D106` | FCR informado diretamente, opcional | `kg N` |
| `E116` | Cultura ou tipo de cultivo | lista `FCR_data` |
| `E119` | Fracao dos residuos acima do solo removida | adimensional |
| `D128` | Fracao de materia seca para sobrescrever o catalogo | adimensional |
| `E133` | Fracao da area renovada anualmente | adimensional |
| `G206` | Area queimada, usada no subcalculo de `FracBurnt` | `ha` |
| `F208` | Tipo de vegetacao/residuo para fator de combustao | lista |

Ponto de atencao: a lista `FCR_data` rastreada nao tem `Cana-de-acucar` explicitamente.
O catalogo de fator de combustao tem `Sugarcane`, mas isso afeta `Cf`, nao os coeficientes de residuos de cultura do `FCR_data`.

### Lista FCR_data rastreada

A validacao de `E116` usa a lista `H1306:H1327`, que contem:

```text
[Select]
Alfafa
Barley
Beans and Pulses
Generic grains
Generic value
Grass-Clover Mixtures
Maize
Millet
N-fixing forages
Non-legume hay
Non-N-fixing gorages
Oats
Peanuts
Perennial grasses
Potatoes and Tubers
Rice
Rye
Sorghum
Soybeans
Spring wheat
Winter wheat
```

Tabela tecnica usada pelo `INDEX(FCR_data,...)`:

| Cultura | NAG | NBG | RAG | RS | DRY |
| --- | ---: | ---: | ---: | ---: | ---: |
| Alfafa | 0.027 | 0.019 | 1.0 | 0.4 | 0.9 |
| Barley | 0.007 | 0.014 | 1.2 | 0.22 | 0.89 |
| Beans and Pulses | 0.008 | 0.008 | 2.1 | 0.19 | 0.91 |
| Generic grains | 0.006 | 0.009 | 1.3 | 0.22 | 0.88 |
| Generic value | 0.008 | 0.009 | 1.0 | 0.22 | 0.85 |
| Grass-Clover Mixtures | 0.025 | 0.016 | 0.3 | 0.8 | 0.9 |
| Maize | 0.006 | 0.007 | 1.0 | 0.22 | 0.87 |
| Millet | 0.007 | 0.009 | 1.4 | 0.22 | 0.9 |
| N-fixing forages | 0.027 | 0.022 | 0.3 | 0.4 | 0.9 |
| Non-legume hay | 0.015 | 0.012 | 1.0 | 0.54 | 0.9 |
| Non-N-fixing gorages | 0.015 | 0.012 | 0.3 | 0.54 | 0.9 |
| Oats | 0.007 | 0.008 | 1.3 | 0.25 | 0.89 |
| Peanuts | 0.016 | 0.009 | 1.0 | 0.22 | 0.94 |
| Perennial grasses | 0.015 | 0.012 | 0.3 | 0.8 | 0.9 |
| Potatoes and Tubers | 0.019 | 0.014 | 0.4 | 0.2 | 0.22 |
| Rice | 0.007 | 0.009 | 1.4 | 0.16 | 0.89 |
| Rye | 0.005 | 0.011 | 1.6 | 0.22 | 0.88 |
| Sorghum | 0.007 | 0.006 | 1.4 | 0.22 | 0.89 |
| Soybeans | 0.008 | 0.008 | 2.1 | 0.19 | 0.91 |
| Spring wheat | 0.006 | 0.009 | 1.3 | 0.28 | 0.89 |
| Winter wheat | 0.006 | 0.009 | 1.3 | 0.23 | 0.89 |

### Fator de combustao usado no FCR

`E121` usa `F208` para buscar o fator em `C835:D886`.
A validacao de `F208` e dinamica e depende de `E208`, mas a tabela de fatores contem, entre outras opcoes:

```text
Wheat residues = 0.9
Maize residues = 0.8
Rice residues = 0.8
Sugarcane = 0.8
Other Crops = 0.85
```

Isso reforca a separacao:

```text
Sugarcane existe na tabela de combustao.
Sugarcane nao apareceu na lista FCR_data de residuos de cultura.
```

## Parte 4 - N2O-N por urina e esterco em pastejo

Formula ativa:

```text
E146 = (E142*E144)+(E143*E145)
```

Em linguagem de dominio:

```text
N2O_N_pastejo =
  (N_urina_esterco_CPP * EF3_CPP)
  + (N_urina_esterco_SO * EF3_SO)
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `FPRP_CPP` | `E142` | N de bovinos, bubalinos, aves e suinos depositado em solo pastejado | `kg N` |
| `FPRP_SO` | `E143` | N de ovinos e outros animais depositado em solo pastejado | `kg N` |
| `EF3_CPP` | `E144 = 0.004` | Fator de emissao para CPP | `kg N2O-N / kg N` |
| `EF3_SO` | `E145 = 0.003` | Fator de emissao para SO | `kg N2O-N / kg N` |

## Inputs recomendados para o usuario

O usuario nao deve preencher `E96`, `E109`, `E101`, `E146`, `FCR`, `FSOM` ou nomes tecnicos no fluxo principal.

Perguntas agricolas recomendadas:

```text
Existe solo organico manejado neste talhao?
Qual a area de solo organico manejado?
O tipo e pastagem/grassland ou turfa manejada para extracao?
Quais fertilizantes minerais foram aplicados?
Quais fontes organicas foram aplicadas?
Deseja informar o N em residuos de cultura diretamente?
Se nao, qual cultura/tipo de cultivo sera usado para residuos?
Qual foi a produtividade fresca da cultura?
Qual fracao dos residuos foi removida?
Houve queima de residuos/biomassa? Qual area?
Qual tipo de vegetacao/residuo foi queimado?
Houve perda anual de carbono do solo?
Qual a relacao C/N usada?
Houve urina/esterco depositado por animais em pastejo?
Quanto N veio de bovinos/bubalinos/aves/suinos?
Quanto N veio de ovinos/outros animais?
```

## Formula consolidada

```text
N2O_direto_kg =
  (
    ((FSN + FON + FCR + FSOM) * EF1)
    + (area_solo_organico_ha * EF2)
    + ((FPRP_CPP * EF3_CPP) + (FPRP_SO * EF3_SO))
  )
  * (44 / 28)
```

Com:

```text
EF1 = 0.01
EF2 = 5 se Grassland, 3.6 se Peatlands Managed for Extraction, 0 se [Select]
EF3_CPP = 0.004
EF3_SO = 0.003
```

## Pontos de atencao e lacunas

- A emissao direta comparavel no bloco e `E96`.
- A linha LCI `D797` soma `E96 + E153 + G215`; portanto, `E96` sozinho nao fecha a emissao total de N2O no LCI.
- `E95` nunca fica vazio porque referencia `E146`; a protecao `IF(E95="",0,...)` provavelmente quase sempre segue para a soma.
- `FCR_data` nao tem `Cana-de-acucar` explicitamente no trecho rastreado.
- `Input Data!I14`, usado como `Yield Fresh(T)`, esta sem nome na coluna `C` e sem valor cacheado na planilha revisada; a origem da produtividade fresca precisa ser confirmada.
- O rotulo de `FON` fala em compost e sewage sludge, mas a formula ativa de `E105` nao mostrou linhas proprias para esses itens.
- `D106` permite sobrescrever `FCR` diretamente; isso pode ser util para validacao, mas no produto normal deve ser evitado ou ficar em modo avancado.
- `E112` vazio zera `FSOM`.
- `E119`, `E142`, `E143` e outros campos vazios podem ser tratados como zero pelo Excel em operacoes matematicas, mas o produto deve validar isso explicitamente.
- A area queimada `G206` e o tipo de combustao `F208` pertencem ao bloco de queima, mas tambem influenciam `FCR` via `FracBurnt` e `Cf`.

## Verificacao programatica

- Formula ativa conferida em: `E96`.
- Formulas de componentes conferidas em: `E101`, `E109`, `E113`, `E124`, `E146`.
- Cadeia completa de `FCR` conferida em: `E106`, `E117`, `E118`, `E120`, `E121`, `E122`, `E123`, `E124`, `E127`, `E128`, `E129`, `E130`, `E131`, `E132`, `E133`, `E134`, `E137`, `E138`, `E139`.
- Inputs diretos conferidos por cor `#f2f2f2`: `E99`, `D100`, `D106`, `E111`, `E112`, `E116`, `E119`, `D128`, `E133`, `E142`, `E143`.
- Inputs/dependencias externas do FCR conferidos: `G206`, `F208`, `Input Data!I8`, `Input Data!I14`, tabela `FCR_data`, tabela `C835:D886`.
- Precedentes criticos conferidos: `E104`, `E105`, `E106`, `E107`, `E108`, `E142`, `E143`, `E144`, `E145`.
- Saida LCI conferida em: `BR - LCI!D797`.
- Divergencia entre bloco e LCI: sim. O LCI usa `E96 + E153 + G215`, enquanto este documento cobre apenas `E96`.
