# Nitrate Leaching - SQCB-NO3 - WFLDB adaptado ao Brasil

Este documento mapeia o calculo `Nitrate Leaching - The SQCB-NO3 model - WFLDB adapted and modified to Brazil`, localizado nas linhas 56 a 87 do bloco BR.

O objetivo e registrar a regra de calculo em linguagem agricola, separando:

- lixiviacao direta de nitrato pelo modelo SQCB-NO3;
- nitrato vindo de nitrogenio mineralizado em manure, residuos de cultura e solo.

## Regra de leitura da planilha

Convencao visual usada durante o rastreamento:

- celulas `#f2f2f2`: inputs diretos do usuario;
- celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha;
- celulas cinza/intermediarias: totais tecnicos ou resultados calculados.

Regra especifica para `Input Data`:

- quando uma formula puxa um valor da coluna `I`, a coluna `I` e o valor consolidado usado no calculo;
- o nome real do item deve ser procurado na coluna `C`;
- quando a linha usada pela formula diz apenas `N`, olhar a linha pai imediatamente acima para descobrir o item real.

## Saida do bloco

O bloco calcula:

```text
NO3_total_kgHaAno =
  NO3_lixiviado_direto_kgHaAno
  + NO3_residuos_solo_kgHaAno
```

Formula rastreada:

```text
E61 = E59 + E60
```

Onde:

| Saida | Formula rastreada | Significado |
| --- | --- | --- |
| `E59` | `F71` | Nitrato lixiviado diretamente pelo modelo SQCB-NO3 |
| `E60` | `E87` | Nitrato vindo de N mineralizado/residuos/solo |
| `E61` | `E59 + E60` | Total de NO3 lixiviado |

Unidade:

```text
kg NO3 / ha * ano
```

### Saida usada no LCI

A verificacao final encontrou uma diferenca importante entre o total tecnico do bloco e a saida que aparece no LCI:

```text
BR - LCI!D975 = IF('BR - Calc'!F71="",0,'BR - Calc'!F71)
```

Ou seja, a linha LCI `Nitrate - NO3` usa somente `F71`, que corresponde a `NO3_lixiviado_direto_kgHaAno`.
Ela nao usa `E61`.

Consequencia:

```text
saida_LCI_NO3 = NO3_lixiviado_direto
total_tecnico_do_bloco = NO3_lixiviado_direto + NO3_residuos_solo
```

Para reproduzir a saida atual do LCI, o valor comparavel e `F71`.
Para usar o total tecnico calculado no bloco, o valor e `E61`.
Essa diferenca precisa virar decisao explicita antes da implementacao do motor.

## Parte 1 - Lixiviacao direta de NO3

### Formula geral

Formula rastreada:

```text
NO3_lixiviado_kgHaAno =
  (62 / 14)
  * (
      21.37
      + (P / (c * L))
        * (
            0.0037 * S
            + 0.0000601 * Norg
            - 0.00362 * U
          )
    )
```

A planilha retorna `0` quando `c` ou `L` sao `0`:

```text
se argila = 0 ou profundidadeRaiz = 0:
  NO3_lixiviado = 0
```

### Variaveis da formula

| Variavel | Nome tecnico | Significado agricola | Unidade |
| --- | --- | --- | --- |
| `P` | irrigation + precipitation | agua anual recebida pela area | `mm/ano` |
| `c` | clay content | teor de argila do solo | `%` |
| `L` | rooting depth | profundidade efetiva de raiz | `m` |
| `S` | nitrogen supply through fertilizers | suprimento de N via fertilizantes/organicos | `kg N/ha` |
| `Norg` | nitrogen in organic matter | N organico estimado no solo | `kg N/ha` |
| `U` | nitrogen uptake by crop | N absorvido pela cultura | `kg N/ha` |

### P - irrigacao + precipitacao

Formula rastreada:

```text
P = precipitacao + irrigacao
```

Na planilha:

```text
P = (precipitacao informada ou precipitacao regional) + irrigacao informada
```

Inputs diretos:

- irrigacao anual;
- precipitacao anual, se o usuario quiser sobrescrever o valor regional.

Se a precipitacao nao for informada, a planilha busca o valor regional pela unidade territorial selecionada.

### c - teor de argila

O teor de argila pode ser informado diretamente.
Se nao for informado, a planilha busca o valor regional pela unidade territorial selecionada.

```text
se argila informada:
  usar argila informada
senao:
  usar argila regional
```

### L - profundidade de raiz

`L` e input direto do usuario.
Nao foi encontrada regra de fallback no bloco rastreado.

Se `L = 0`, a lixiviacao direta retorna `0`.

### S - suprimento de nitrogenio

`S` soma nitrogenio mineral e fontes organicas ponderadas por coeficientes tecnicos.

Formula rastreada:

```text
S =
  N_mineral
  + N_manure_ponderado
  + N_vinhaca_ponderado
  + N_filter_cake_ponderado
```

Na planilha:

```text
S =
  I149
  + I477 * E786
  + I488 * E786
  + I499 * E788
  + I510 * E789
  + I521 * E794
  + I532 * E792
  + I543 * E793
  + I554 * E790
  + I565 * E791
  + I576 * E795
  + N_vinhaca * C811
  + I656 * C811
```

Para vinhaca:

```text
se I668 for diferente de zero:
  N_vinhaca = I668
senao:
  N_vinhaca = D45 * D44
```

### Norg - nitrogenio organico no solo

Formula rastreada:

```text
Norg = ((Corg_percentual / 100 * V * Db) / rC_N) * rNorg
```

Constantes usadas:

| Variavel | Valor | Unidade |
| --- | ---: | --- |
| `V` | 5000 | `m3/ha` |
| `Db` | 1300 | `kg/m3` |
| `rC_N` | 15 | adimensional |
| `rNorg` | 0.95 | adimensional |

`Corg_percentual` vem de uma conversao do carbono organico:

```text
Corg_percentual = Corg / 3000 * 100 * (1 / 1.3)
```

O `Corg` pode ser informado diretamente.
Se nao for informado, a planilha busca o valor regional pela unidade territorial selecionada.

### U - nitrogenio absorvido pela cultura

`U` e input direto do usuario.

No produto, esse campo deve virar uma pergunta agricola como:

```text
Quanto nitrogenio a cultura absorveu no ciclo?
```

ou ser calculado por:

```text
produtividade * coeficiente de extracao de N da cultura
```

## Parte 2 - Nleach_residues_soil

### Formula geral

Formula rastreada:

```text
NO3_residuos_solo_kgHaAno =
  ((FPRP + FCR + FSOM) * FracLEACH) * (62 / 14)
```

Na planilha:

```text
E86 = (E160 + E106 + E107) * E165
E87 = E86 * (62 / 14)
```

Onde:

| Variavel | Origem rastreada | Significado |
| --- | --- | --- |
| `FPRP` | `E160` | N de urina e fezes depositado por animais em pastejo |
| `FCR` | `E106` | N em residuos de cultura |
| `FSOM` | `E107` | N mineralizado em solos minerais |
| `FracLEACH` | `E165 = 0.24` | fracao de N perdida por lixiviacao/escoamento |

### FPRP

`FPRP` e input direto do usuario no bloco rastreado.

Significado:

```text
N de urina e esterco depositado por animais em pastagem, piquete ou area de pastejo
```

No produto, isso deve ser uma pergunta separada apenas se houver pastejo/deposicao animal direta.

### FCR - residuos de cultura

`FCR` pode ser informado diretamente.
Se nao for informado, a planilha calcula por cultura.

Formula rastreada:

```text
FCR =
  AGR * NAG * (1 - FracRemove - (FracBurnt * Cf))
  + BGR * NBG
```

Onde:

| Variavel | Significado |
| --- | --- |
| `AGR` | residuo seco acima do solo |
| `NAG` | teor de N dos residuos acima do solo |
| `FracRemove` | fracao de residuo removida |
| `FracBurnt` | fracao da area queimada |
| `Cf` | fator de combustao |
| `BGR` | residuo seco abaixo do solo |
| `NBG` | teor de N dos residuos abaixo do solo |

Inputs ou escolhas relevantes:

- cultura ou tipo de cultivo;
- produtividade fresca;
- fracao de materia seca, se quiser sobrescrever o catalogo;
- fracao de residuos removidos;
- area queimada ou fracao queimada, se houver queima;
- fator de combustao, se houver queima;
- entrada direta de FCR, para modo avancado/validacao.

### FSOM

`FSOM` vem de mineralizacao associada a perda de carbono do solo:

```text
FSOM = perdaCarbonoSolo * (1 / razaoCN) * 1000
```

Na planilha:

```text
FSOM = E111 * (1 / E112) * 1000
```

Inputs diretos:

- perda anual media de carbono do solo;
- razao C/N da materia organica do solo.

Se a razao C/N estiver vazia, `FSOM` retorna `0`.

### FracLEACH

Valor rastreado:

```text
FracLEACH = 0.24
```

Esse valor e constante no bloco.

## Mapeamento dos valores usados em S

A tabela abaixo usa a regra correta: a formula puxa a coluna `I`, mas o nome agricola vem da coluna `C` do `Input Data`.
Quando a linha usada e `N`, o nome real vem da linha pai.

| Variavel em S | Valor consolidado usado | Nome real no Input Data | Observacao |
| --- | --- | --- | --- |
| N mineral | `I149` | Total mineral fertilisers applied, kg of N | Entra direto |
| N de cattle liquid manure | `I477` | Cattle liquid manure | Multiplica por `E786` |
| N de cattle slurry | `I488` | Cattle slurry | Multiplica por `E786` |
| N de cattle staple manure | `I499` | Cattle staple manure | Multiplica por `E788` |
| N de cattle loose housing manure | `I510` | Cattle manure form loose housing | Multiplica por `E789` |
| N de laying hen litter | `I521` | Litter from laying hens | Multiplica por `E794` |
| N de broiler litter | `I532` | Litter from broilers | Multiplica por `E792` |
| N de laying hen manure | `I543` | Manure from laying hens | Multiplica por `E793` |
| N de pig liquid manure | `I554` | Pig liquid manure | Multiplica por `E790` |
| N de pig solid manure | `I565` | Pig solid manure | Multiplica por `E791` |
| N de pullet litter | `I576` | Litter from pullets | Multiplica por `E795` |
| N de filter cake | `I656` | Filter cake, kg | Multiplica por `C811` |
| N de vinhaca | `I668` ou `D45 * D44` | Vinasse, m3 | Multiplica por `C811` |

## Coeficientes usados em S

Os coeficientes usados no `S` vem da tabela tecnica do bloco de manure/vinhaca.

| Fonte | Coeficiente usado |
| --- | ---: |
| Cattle liquid manure | `E786 = 2.8` |
| Cattle slurry | `E786 = 2.8` |
| Cattle staple manure | `E788 = 1.1` |
| Cattle manure form loose housing | `E789 = 1.1` |
| Litter from laying hens | `E794 = 10.0` |
| Litter from broilers | `E792 = 10.0` |
| Manure from laying hens | `E793 = 7.0` |
| Pig liquid manure | `E790 = 4.2` |
| Pig solid manure | `E791 = 2.3` |
| Litter from pullets | `E795 = 0.6` |
| Filter cake | `C811 = 0.6` |
| Vinhaca | `C811 = 0.6` |

Ponto de atencao: esses coeficientes precisam de validacao tecnica antes de virar nomes de dominio no motor.
Na planilha, eles aparecem reutilizados de tabelas auxiliares, e alguns nomes de cabecalho nao descrevem perfeitamente o uso no SQCB-NO3.

## Inputs necessarios para o usuario

O usuario nao deve preencher a formula SQCB-NO3 diretamente.
Ele deve informar dados agricolas que permitam calcular as variaveis.

Campos recomendados:

- localizacao/unidade territorial;
- irrigacao anual em `mm/ano`;
- precipitacao anual, se quiser sobrescrever a regional;
- teor de argila, se quiser sobrescrever o regional;
- profundidade efetiva de raiz;
- carbono organico do solo, se quiser sobrescrever o regional;
- nitrogenio absorvido pela cultura;
- fertilizantes aplicados;
- manure/esterco/dejetos aplicados;
- vinhaca aplicada;
- filter cake aplicado;
- dados de residuos de cultura, se nao usar modo simplificado;
- FPRP, se houver deposicao direta por animais em pastejo;
- perda anual de carbono do solo e razao C/N, se for calcular FSOM.

## Forma recomendada para o produto

No produto, o fluxo poderia ser:

```text
Lixiviacao de nitrato
- Fazenda/talhao
- Cultura atual
- Localizacao
- Irrigacao anual
- Precipitacao anual, opcional
- Argila do solo, opcional
- Profundidade efetiva de raiz
- Carbono organico do solo, opcional
- Nitrogenio absorvido pela cultura
- Usar insumos ja cadastrados: fertilizantes, manure, vinhaca e filter cake
```

Para o usuario avancado:

```text
- Informar FCR diretamente
- Informar FPRP diretamente
- Informar FSOM ou parametros para FSOM
- Informar kg N/ha diretamente para validacao contra a planilha
```

## Passo a passo do calculo

1. Obter `P`:

```text
P = irrigacao_mmAno + precipitacao_mmAno
```

2. Obter `c`:

```text
c = teor de argila em %
```

3. Obter `L`:

```text
L = profundidade efetiva de raiz em m
```

4. Calcular `S`:

```text
S = N_mineral + N_organico_ponderado
```

5. Calcular `Norg`:

```text
Norg = ((Corg_percentual / 100 * 5000 * 1300) / 15) * 0.95
```

6. Obter `U`:

```text
U = nitrogenio absorvido pela cultura
```

7. Calcular lixiviacao direta:

```text
NO3_lixiviado =
  (62 / 14)
  * (
      21.37
      + (P / (c * L))
        * (
            0.0037 * S
            + 0.0000601 * Norg
            - 0.00362 * U
          )
    )
```

8. Calcular complemento de residuos/solo:

```text
NO3_residuos_solo =
  ((FPRP + FCR + FSOM) * 0.24) * (62 / 14)
```

9. Somar:

```text
NO3_total =
  NO3_lixiviado + NO3_residuos_solo
```

10. Guardar tambem a saida comparavel com o LCI atual:

```text
NO3_saida_LCI_atual =
  NO3_lixiviado
```

## Pontos de atencao para o sistema

- Se argila ou profundidade de raiz forem zero, a planilha retorna zero para a lixiviacao direta.
- `P`, `c`, `Corg` podem vir de valores regionais quando nao informados pelo usuario.
- `L` e `U` aparecem como inputs diretos, sem fallback observado.
- `D106` permite sobrescrever FCR diretamente; se vazio, calcula por residuos de cultura.
- `E160` permite informar FPRP diretamente.
- `E165 = 0.24` e constante no bloco.
- O resultado esta em `kg NO3/ha*ano`.
- A conversao `62 / 14` aparece duas vezes: na lixiviacao direta e na conversao do complemento de residuos/solo.
- A linha LCI rastreada usa `F71`, nao `E61`; portanto, o complemento `NO3_residuos_solo` e calculado no bloco, mas nao entra nessa saida LCI observada.
- A tabela de cultura do FCR nao tem cana-de-acucar explicitamente no trecho rastreado; isso precisa ser decidido antes do motor real.
- Os coeficientes usados no `S` para manure, filter cake e vinhaca precisam de validacao tecnica antes de virar catalogo definitivo.

## Lacunas e validacoes pendentes

- Definir como obter profundidade efetiva de raiz por cultura/talhao.
- Definir como calcular ou perguntar `U`, nitrogenio absorvido pela cultura.
- Decidir se precipitacao, argila e Corg serao sempre regionais, sempre editaveis ou ambos.
- Criar regra para cana-de-acucar na tabela de residuos de cultura, ja que ela nao apareceu explicitamente na lista FCR rastreada.
- Validar os coeficientes de ponderacao usados em `S`, principalmente para vinhaca e filter cake.
- Decidir se FPRP entra no P0.3 ou se fica fora ate haver modulo de pastejo.
- Definir se valores negativos de lixiviacao devem ser bloqueados ou mantidos para reproduzir a planilha.
- Decidir se o motor P0.3 deve reproduzir a saida LCI atual (`F71`) ou expor tambem o total tecnico do bloco (`E61`).

## Perguntas recomendadas para o produto

```text
Qual talhao esta sendo calculado?
Qual cultura esta no talhao?
Qual foi a irrigacao anual?
Deseja informar precipitacao ou usar valor regional?
Deseja informar teor de argila ou usar valor regional?
Qual a profundidade efetiva de raiz?
Deseja informar carbono organico do solo ou usar valor regional?
Qual foi o nitrogenio absorvido pela cultura?
Houve aplicacao de fertilizante, manure, vinhaca ou filter cake?
Houve pastejo/deposicao direta de animais na area?
```

O usuario nao deve ver `SQCB-NO3`, `FCR`, `FSOM`, `FPRP`, `FracLEACH`, `62/14` ou coeficientes internos no fluxo principal.
Esses termos devem ficar no motor e na auditoria tecnica.

## Verificacao e lacunas corrigidas

Durante a revisao deste documento, os seguintes pontos foram explicitados para evitar erro de implementacao:

- o resultado total foi separado em `NO3_lixiviado` e `NO3_residuos_solo`;
- `S` foi separado de `Norg`, porque sao variaveis diferentes dentro da formula;
- os inputs diretos `D65`, `E65`, `E66`, `F67`, `F70`, `D82`, `D106` e `E160` foram identificados;
- a dependencia regional de precipitacao, argila e Corg foi marcada;
- `FCR`, `FSOM`, `FPRP` e `FracLEACH` foram rastreados para a segunda parte do calculo;
- a diferenca entre total tecnico `E61` e saida LCI `D975 = F71` foi marcada;
- a ausencia de cana-de-acucar na tabela FCR rastreada foi marcada como lacuna;
- a necessidade de validar os coeficientes de `S` foi registrada.
