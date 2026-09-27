# N2O para o ar - emissao indireta - IPCC 2019 adaptado

> Atualização de implementação (26/09/2026): a expressão legada de FracGASF/FracGASM descrita abaixo foi substituída no motor v2 pelo N efetivamente volatilizado como NH₃-N + NOx-N. Ver [ADR 0030](../../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md) e [auditoria Casa Amarela](../../validacao/n2o-casa-amarela-2026-09-26.md). Este documento preserva o rastreamento original, inclusive a inconsistência da fonte.

Este documento mapeia a parte de emissao indireta do bloco `Emissions of N2O to the air - TIER 1 - IPCC 2019 - Adapted`, localizada nas linhas 148 a 167 do bloco BR.

A emissao indireta e separada da emissao direta porque ela depende de dois caminhos diferentes:

- deposicao atmosferica de nitrogenio volatilizado;
- lixiviacao/escoamento de nitrogenio.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Quando uma formula puxa `Input Data!I`, a coluna `I` e o valor consolidado usado.
- O nome real do item do `Input Data` deve ser conferido na coluna `C`.
- Se a linha do `Input Data` disser apenas `N`, o nome real vem da linha pai imediatamente acima.

## Saida da emissao indireta

Formula ativa:

```text
E153 = SUM(E151:E152) * (44/28)
```

Em linguagem de dominio:

```text
N2O_indireto_kg =
  (N2O_N_deposicao_atmosferica
   + N2O_N_lixiviacao_escoamento)
  * (44 / 28)
```

Onde:

| Saida | Formula rastreada | Significado | Unidade |
| --- | --- | --- | --- |
| `E151` | `E162` | N2O-N produzido por deposicao atmosferica de N volatilizado | `kg N2O-N` |
| `E152` | `E167` | N2O-N produzido por lixiviacao/escoamento de N | `kg N2O-N` |
| `E153` | `(E151 + E152) * 44/28` | Emissao indireta de N2O | `kg N2O` |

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

Este documento cobre apenas a contribuicao indireta `E153`.
A parcela direta `E96` fica no documento de emissao direta.
A parcela `G215` vem do bloco de queima de biomassa em area agricola, fora do recorte de linhas 89 a 168.

## Parte 1 - deposicao atmosferica de N volatilizado

Formula ativa:

```text
E162 = ((E156*E158)+((E157+E160)*E159))*E161
```

Em linguagem de dominio:

```text
N2O_N_deposicao_atmosferica =
  (
    FSN * FracGASF
    + (FON + FPRP) * FracGASM
  )
  * EF4
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `FSN` | `E156 = E104` | Nitrogenio de fertilizantes minerais aplicados ao solo | `kg N` |
| `FON` | `E157 = E105` | Nitrogenio de fontes organicas aplicadas ao solo | `kg N` |
| `FPRP` | `E160` | N de urina e esterco depositado por animais em pastejo | `kg N` |
| `FracGASF` | `E158` | Fracao de N mineral volatilizada como NH3/NOx | adimensional |
| `FracGASM` | `E159` | Fracao de N organico/FPRP volatilizada como NH3/NOx | adimensional |
| `EF4` | `E161 = 0.01` | Fator de emissao por deposicao atmosferica de N | `kg N2O-N / kg N volatilizado` |

Ponto de revisao de unidade: a linha `F162` exibe `[kg N]`, mas `E151` e `E153` tratam `E162` como `kg N2O-N`.
Para o motor, o significado coerente com a formula final e:

```text
E162 = kg N2O-N
```

### FSN e FON

Formulas ativas:

```text
E156 = E104
E157 = E105
```

`E104` vem de:

```text
' Input Data'!I149
```

Nome real:

```text
Total mineral fertilisers applied, kg of N
```

`E105` soma as fontes organicas:

```text
I477 + I488 + I499 + I510 + I521 + I532
+ I543 + I554 + I565 + I576 + I656 + I668
```

Nomes reais:

| Referencia | Nome real |
| --- | --- |
| `I477` | Cattle liquid manure - N |
| `I488` | Cattle slurry - N |
| `I499` | Cattle staple manure - N |
| `I510` | Cattle manure form loose housing - N |
| `I521` | Litter from laying hens - N |
| `I532` | Litter from broilers - N |
| `I543` | Manure from laying hens - N |
| `I554` | Pig liquid manure - N |
| `I565` | Pig solid manure - N |
| `I576` | Litter from pullets - N |
| `I656` | Filter cake - N, kg |
| `I668` | Vinasse - N, kg |

Ponto de revisao: o rotulo de `E157/E105` menciona manure, compost, sewage sludge e outros organicos.
Porem, a formula ativa de `E105` soma somente as referencias listadas acima.
Se compost ou sewage sludge existirem no produto, precisam ser mapeados para uma dessas referencias ou virar decisao tecnica separada.

## Parte 2 - FracGASF

Formula ativa:

```text
E158 = IFERROR(((E24*(14/17))+D51)/E156,0)
```

Em linguagem de dominio fiel a formula ativa:

```text
FracGASF =
  (
    NH3_mineral_convertido_para_N
    + D51
  )
  / FSN
```

Onde:

| Referencia | Origem | Significado rastreado |
| --- | --- | --- |
| `E24` | bloco de amonia mineral | Emissoes de NH3 de fertilizante mineral, em `kg NH3` |
| `14/17` | constante | Conversao de `NH3` para `N` |
| `D51` | bloco de NO2 | Amount of N applied as mineral fertilizer, vindo de `Input Data!I149` |
| `E156` | bloco N2O indireto | `FSN`, nitrogenio mineral aplicado |

Ponto critico: a descricao de `FracGASF` fala em N volatilizado como `NH3` e `NOx`, mas a formula ativa soma `D51`, que e o nitrogenio mineral aplicado, nao uma emissao de NOx.
Para o motor, a implementacao deve reproduzir a formula ativa apenas se essa decisao for confirmada tecnicamente.

Quando `E156` for zero ou causar erro, `IFERROR` retorna `0`.

Como `D51 = E156 = FSN`, quando existe fertilizante mineral aplicado, a formula ativa se simplifica para:

```text
FracGASF =
  1
  + (NH3_mineral_convertido_para_N / FSN)
```

Isso pode gerar valor maior que `1`, apesar do nome dizer `fraction`.
Nao assumir limite entre `0` e `1` sem validacao tecnica.

## Parte 3 - FracGASM

Formula ativa:

```text
E159 = IFERROR((((I40+D46)*14/17)+D52)/E157,0)
```

Em linguagem de dominio fiel a formula ativa:

```text
FracGASM =
  (
    NH3_organico_vinhaca_convertido_para_N
    + D52
  )
  / FON
```

Onde:

| Referencia | Origem | Significado rastreado |
| --- | --- | --- |
| `I40` | bloco de amonia por manure | Emissoes de NH3 de manure pelo modelo AGRAMMON |
| `D46` | bloco de amonia por vinhaca | Emissoes de NH3 de vinhaca |
| `14/17` | constante | Conversao de `NH3` para `N` |
| `D52` | bloco de NO2 | Amount of N applied as organic fertilizer |
| `E157` | bloco N2O indireto | `FON`, nitrogenio organico aplicado |

`D52` soma nitrogenio organico aplicado:

```text
I477 + I488 + I499 + I510 + I521 + I532
+ I543 + I554 + I565 + I576
+ IF(I668<>0,I668,D45*D44)
+ I656
```

Obsevação: assim como em `FracGASF`, a formula ativa soma o N organico aplicado (`D52`) no numerador da fracao de volatilizacao.

Quando `E157` for zero ou causar erro, `IFERROR` retorna `0`.

### Diferenca entre E157 e D52

`E157` vem de `E105`.
`E105` usa:

```text
I668
```

para o N de vinhaca.

Ja `D52` usa:

```text
IF(I668<>0,I668,D45*D44)
```

Ou seja:

```text
se I668 existe:
  D52 usa I668
senao:
  D52 usa D45 * D44
```

Isso cria uma diferenca importante:

```text
E157 pode nao incluir o fallback D45 * D44
D52 pode incluir o fallback D45 * D44
```

Portanto, quando `I668 = 0` e ha vinhaca calculada por `D45 * D44`, `FracGASM` pode ter numerador e denominador com bases diferentes.
Esse comportamento deve ser reproduzido apenas se for confirmado como intencional.

Como `D52` normalmente representa o mesmo conjunto de N organico aplicado, quando `D52` e `E157` forem equivalentes a formula se aproxima de:

```text
FracGASM =
  1
  + (NH3_organico_vinhaca_convertido_para_N / FON)
```

Isso tambem pode gerar valor maior que `1`, apesar do nome dizer `fraction`.

## Parte 4 - FPRP usado na emissao indireta

`E160` e input direto:

```text
FPRP = amount of urine and dung N deposited by grazing animals on pasture, range and paddock
```

Pela formula de `E162`, `FPRP` entra somado a `FON`:

```text
(FON + FPRP) * FracGASM
```

Unidade recomendada para o produto:

```text
kg N
```

Ponto de atencao: a unidade exibida na linha 160 da planilha parece descrever fator de emissao, nao quantidade de N.
Como a formula trata `E160` como quantidade somada a `FON`, o produto deve tratar esse campo como `kg N` ate validacao contraria.

### Relacao com a emissao direta

Na emissao direta, o N de urina e esterco em pastejo e separado em:

```text
E142 = FPRP,CPP
E143 = FPRP,SO
```

No indireto, a planilha nao calcula `E160` a partir de `E142 + E143`.
`E160` e outro input direto.

Isso cria uma decisao importante para o produto:

```text
nao perguntar duas vezes o mesmo N de pastejo
```

O produto deve ter uma unica entrada agricola para N depositado em pastejo e, depois, decidir como alimentar:

```text
E142/E143 para emissao direta
E160 para emissao indireta e nitrate leaching
```

## Parte 5 - lixiviacao e escoamento

Formula ativa:

```text
E167 = (E61*(14/62))*E166
```

Em linguagem de dominio:

```text
N2O_N_lixiviacao_escoamento =
  NO3_lixiviado_total
  * (14 / 62)
  * EF5
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `NO3_lixiviado_total` | `E61` | Total tecnico do bloco de Nitrate Leaching | `kg NO3 / ha * ano` |
| `14/62` | constante | Conversao de `NO3` para `N` |
| `EF5` | `E166 = 0.011` | Fator de emissao para N2O por lixiviacao/escoamento | `kg N2O-N / kg N` |

Ponto importante: a formula indireta usa `E61`, que e o total tecnico do bloco de Nitrate Leaching.
Isso e diferente da linha LCI de nitrato rastreada anteriormente, que usava apenas `F71`.

Ou seja:

```text
para N2O indireto:
  usar E61 do bloco de nitrato

para a linha LCI de Nitrate - NO3:
  a planilha rastreada usava F71
```

O valor `E165 = 0.24` aparece no bloco como `FracLEACH`, mas nao entra diretamente na formula ativa de `E167`.
Ele ja participa do bloco de Nitrate Leaching na parcela de residuos/solo.
Nao multiplicar por `E165` novamente na implementacao de `E167`.

### Como E160 tambem chega em E167

`E61` e:

```text
E61 = E59 + E60
E59 = F71
E60 = E87
```

E a parcela `E87` vem de:

```text
E87 = E86 * (62/14)
E86 = (E160 + E106 + E107) * E165
```

Portanto, `E160` afeta a emissao indireta por dois caminhos:

```text
1. caminho atmosferico:
   E160 entra diretamente em E162

2. caminho lixiviacao/escoamento:
   E160 entra em E87, depois E61, depois E167
```

Isso nao e circular, mas e uma dupla propagacao do mesmo dado de pastejo.
O motor precisa deixar essa dependencia explicita na auditoria.

## Inputs recomendados para o usuario

O usuario nao deve preencher `E153`, `E162`, `E167`, `FracGASF` ou `FracGASM` diretamente no fluxo principal.

Perguntas agricolas recomendadas:

```text
Quais fertilizantes minerais foram aplicados?
Quais fontes organicas foram aplicadas?
Houve aplicacao de manure/esterco/dejetos?
Houve aplicacao de vinhaca?
Houve aplicacao de filter cake?
Houve urina/esterco depositado por animais em pastejo?
Quanto N foi depositado em pastejo?
Os dados de amonia por fertilizante mineral foram calculados?
Os dados de amonia por manure e vinhaca foram calculados?
O calculo de nitrate leaching ja foi executado para obter o total E61?
```

No produto, a melhor experiencia e reaproveitar resultados ja calculados:

```text
FracGASF depende do bloco de amonia mineral e do N mineral aplicado.
FracGASM depende dos blocos de amonia por manure/vinhaca e do N organico aplicado.
N2O_N_lixiviacao_escoamento depende do total tecnico de nitrate leaching.
```

## Formula consolidada

```text
N2O_indireto_kg =
  (
    (
      FSN * FracGASF
      + (FON + FPRP) * FracGASM
    )
    * EF4
    +
    (
      NO3_lixiviado_total * (14 / 62) * EF5
    )
  )
  * (44 / 28)
```

Com:

```text
EF4 = 0.01
EF5 = 0.011
```

## Pontos de atencao e lacunas

- A emissao indireta comparavel no bloco e `E153`.
- A linha LCI `D797` soma `E96 + E153 + G215`; portanto, `E153` sozinho nao fecha a emissao total de N2O no LCI.
- `E158` e `E159` usam formulas ativas que somam `D51` e `D52`, ambos descritos como quantidade de N aplicada. Isso precisa de validacao tecnica porque a descricao das fracoes fala em N volatilizado como `NH3` e `NOx`.
- `E158` e `E159` podem gerar valores maiores que `1`, apesar do nome `Frac`.
- `D52` pode diferir de `E157/E105` quando `I668 = 0` e a vinhaca entra pelo fallback `D45 * D44`.
- `E167` usa `E61` do bloco de nitrate leaching, nao a saida LCI de nitrato `F71`.
- `E165 = 0.24` nao entra diretamente em `E167`; nao duplicar esse fator.
- `E160` aparece como input direto e deve ser tratado como `kg N`, apesar da unidade exibida na linha estar inconsistente com o uso na formula.
- `E160` se sobrepoe semanticamente a `E142 + E143`, mas nao e calculado por eles na planilha; o produto deve evitar dupla pergunta e garantir consistencia.
- `E160` tambem afeta `E167` via `E61`, porque entra no bloco de Nitrate Leaching em `E86`.
- `IFERROR` em `E158` e `E159` transforma divisao por zero ou erro em `0`; o produto deve mostrar alerta em vez de esconder silenciosamente quando os dados-base estiverem ausentes.

## Verificacao programatica

- Formula ativa conferida em: `E153`.
- Formulas de componentes conferidas em: `E162`, `E167`, `E158`, `E159`.
- Input direto conferido por cor `#f2f2f2` no bloco indireto: `E160`.
- Outros inputs necessarios entram por blocos dependentes ja rastreados, principalmente amonia, NO2, Nitrate Leaching e a emissao direta.
- Precedentes criticos conferidos: `E151`, `E152`, `E156`, `E157`, `E158`, `E159`, `E160`, `E161`, `E166`, `E167`, `E61`, `E24`, `I40`, `D46`, `D51`, `D52`.
- Dependencias de segunda ordem conferidas: `E104`, `E105`, `D44`, `D45`, `I668`, `E59`, `E60`, `F71`, `E87`, `E86`, `E165`, `E106`, `E107`.
- Saida LCI conferida em: `BR - LCI!D797`.
- Divergencia entre bloco e LCI: sim. O LCI usa `E96 + E153 + G215`, enquanto este documento cobre apenas `E153`.
