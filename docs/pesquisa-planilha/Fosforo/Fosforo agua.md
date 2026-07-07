# Emissoes de fosforo para a agua - WFLDB adaptado ao Brasil

Este documento mapeia o calculo `Emissions of Phosphorus to the Water - WFLDB adapted to Brazil`, localizado nas linhas 169 a 186 do bloco BR.

O objetivo e registrar a formula ativa que estima fosforo emitido para agua superficial por erosao.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario ou sobrescritas manuais.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Quando uma formula puxa tabela regional, usar a celula exata referenciada pela formula, nao valores vizinhos.
- A selecao territorial em `C5` e a chave usada para buscar fatores regionais.

## Saida do bloco

Formula ativa:

```text
E177 =
  IF(
    E173="",
    0,
    E173
    * IF(D174<>"",D174,E174)
    * IF(D175<>"",D175,E175)
    * IF(D176<>"",D176,E176)
  )
```

Em linguagem de dominio:

```text
Per =
  solo_erodido
  * teor_fosforo_topsoil
  * fator_enriquecimento_P
  * fracao_solo_erodido_que_chega_ao_rio
```

Onde:

| Variavel | Celula | Descricao | Unidade |
| --- | --- | --- | --- |
| `Per` | `E177` | Fosforo emitido por erosao para rios/agua superficial | `kg P / ha * ano` |
| `Ser` | `E173` | Quantidade de solo erodido | `kg solo / ha * ano` |
| `Pcs` | `D174` ou `E174` | Teor de P no solo superficial | `kg P / kg solo` |
| `Fr` | `D175` ou `E175` | Fator de enriquecimento para P | adimensional |
| `Ferw` | `D176` ou `E176` | Fracao do solo erodido que chega ao rio | adimensional |

## Saida usada no LCI

A linha LCI encontrada para este bloco e:

```text
BR - LCI!D1147 = 'BR - Calc'!E177
```

Contexto da linha:

```text
BR - LCI!C1146 = Emissions to surface water (erosion), kg
BR - LCI!C1147 = Per
BR - LCI!E1147 = D1147 / D14
```

Ou seja:

```text
saida_LCI_fosforo_agua = E177
```

`E1147` e a versao por unidade de produto, pois divide por `D14`.

## Parte 1 - Per, fosforo emitido por erosao

Formula teorica do bloco:

```text
Per = Ser * Pcs * Fr * Ferw
```

Formula ativa:

```text
E177 =
  E173
  * Pcs_ativo
  * Fr_ativo
  * Ferw_ativo
```

Com:

```text
Pcs_ativo = D174 se informado; senao E174
Fr_ativo = D175 se informado; senao E175
Ferw_ativo = D176 se informado; senao E176
```

Valores padrao rastreados:

| Variavel | Celula padrao | Valor | Unidade |
| --- | --- | ---: | --- |
| `Pcs` | `E174` | 0.00055 | `kg P / kg solo` |
| `Fr` | `E175` | 1.86 | adimensional |
| `Ferw` | `E176` | 0.2 | adimensional |

Inputs diretos de sobrescrita:

| Celula | Descricao | Unidade |
| --- | --- | --- |
| `D173` | Solo erodido informado diretamente | `kg solo / ha * ano` |
| `D174` | Teor de P no solo superficial | `kg P / kg solo` |
| `D175` | Fator de enriquecimento para P | adimensional |
| `D176` | Fracao do solo erodido que chega ao rio | adimensional |

## Parte 2 - Ser, perda anual potencial de solo

`E173` escolhe entre valor informado e valor calculado:

```text
E173 = IF(D173<>"",D173,E186)
```

Se `D173` estiver preenchido, a planilha usa o solo erodido informado diretamente.
Se `D173` estiver vazio, usa `E186`.

Formula ativa de `E186`:

```text
E186 =
  IF(
    E180=0,
    0,
    1000 * E185 * E180 * E181 * E182 * E183 * E184
  )
```

Em linguagem de dominio:

```text
Ser =
  1000
  * R_erosividade
  * k_erodibilidade
  * LS_declividade
  * c1_fator_cultura
  * c2_fator_preparo_solo
  * P_pratica_conservacionista
```

O fator `1000` converte a perda estimada para `kg solo / ha * ano`.

## Parte 3 - fatores regionais e sobrescritas

As celulas `E180:E185` usam sobrescrita manual quando existe valor em `D180:D185`.
Quando nao ha sobrescrita, `E180:E183` e `E185` buscam valor regional pela unidade territorial selecionada em `C5`; `E184` usa o padrao fixo `0.5`.

| Variavel | Celula ativa | Formula ativa resumida | Unidade |
| --- | --- | --- | --- |
| `k` | `E180` | `D180` ou regional `k_Erodibility factor` | `t*h*MJ-1*mm-1` |
| `LS` | `E181` | `D181` ou regional `LS_Slope Factor` | adimensional |
| `c1` | `E182` | `D182` ou regional `c1_Crop factor` | adimensional |
| `c2` | `E183` | `D183` ou regional `c2_Tillage factor` | adimensional |
| `P_practice` | `E184` | `D184` ou padrao `0.5` | adimensional |
| `R` | `E185` | `D185` ou regional `R_Erosivity factor` | `MJ*mm*ha-1*h-1*yr-1` |

Formulas ativas:

```text
E180 =
  IF(
    D180<>"",
    D180,
    IFNA(INDEX(C950:Q1114,MATCH(C5,B950:B1114,0),MATCH("k_Erodibility factor",C949:Q949,0)),0)
  )

E181 =
  IF(
    D181<>"",
    D181,
    IFNA(INDEX(C950:Q1114,MATCH(C5,B950:B1114,0),MATCH("LS_Slope Factor",C949:Q949,0)),0)
  )

E182 =
  IF(
    D182<>"",
    D182,
    IFNA(INDEX(C950:Q1114,MATCH(C5,B950:B1114,0),MATCH("c1_Crop factor",C949:Q949,0)),0)
  )

E183 =
  IF(
    D183<>"",
    D183,
    IFNA(INDEX(C950:Q1114,MATCH(C5,B950:B1114,0),MATCH("c2_Tillage factor",C949:Q949,0)),0)
  )

E184 = IF(D184<>"",D184,0.5)

E185 =
  IF(
    D185<>"",
    D185,
    IFNA(INDEX(C950:Q1114,MATCH(C5,B950:B1114,0),MATCH("R_Erosivity factor",C949:Q949,0)),0)
  )
```

## Parte 4 - selecao territorial

As formulas regionais dependem de:

```text
C3 = pais
C4 = tipo de unidade territorial
C5 = unidade territorial selecionada
```

Validacoes rastreadas:

```text
C3: [Select], Brazil
C4: [Select], Federated unit, Mesoregion, Whole country
C5: lista dinamica baseada em C4
```

Se `C5` estiver como `[Select]` ou nao encontrar correspondencia em `B950:B1114`, as formulas regionais retornam `0` por `IFNA`.
Nesse caso, se `D173` tambem estiver vazio, `Ser` vira `0` e `Per` vira `0`.

## Inputs recomendados para o usuario

Fluxo recomendado:

```text
Qual fazenda/talhao sera calculado?
Qual e a localizacao territorial do talhao?
O usuario tem valor medido de solo erodido?
Se sim, informar solo erodido em kg solo/ha*ano.
Se nao, usar fatores regionais de erosao.
Deseja sobrescrever teor de P no solo superficial?
Deseja sobrescrever fator de enriquecimento de P?
Deseja sobrescrever fracao do solo erodido que chega ao rio?
Deseja sobrescrever k, LS, c1, c2, pratica conservacionista ou R?
```

O fluxo principal deve preferir valores regionais e mostrar as sobrescritas em modo avancado.

## Pontos de atencao e lacunas

- A saida comparavel no bloco e `E177`.
- A saida LCI usa `BR - LCI!D1147 = E177`.
- O nome `P` na formula de erosao `Ser = 1000*R*k*LS*c1*c2*P` significa fator de pratica conservacionista, nao fosforo.
- `D173` tem prioridade sobre todo o subcalculo regional de erosao.
- `D174`, `D175` e `D176` sobrescrevem os padroes `E174`, `E175` e `E176`.
- `D180:D183` e `D185` sobrescrevem os fatores regionais.
- `D184` sobrescreve o fator de pratica conservacionista; `E184` usa padrao `0.5` quando `D184` esta vazio.
- Se a localizacao `C5` nao estiver configurada e nao houver sobrescritas, o resultado tende a `0`.
- O rotulo da planilha escreve `Phorsphorous`; o documento usa `fosforo`, mas preserva a formula ativa.

## Verificacao programatica

- Formula ativa conferida em: `E177`.
- Formula de perda de solo conferida em: `E186`.
- Fatores regionais conferidos em: `E180`, `E181`, `E182`, `E183`, `E185`.
- Fator de pratica conferido em: `E184`.
- Inputs diretos conferidos por cor `#f2f2f2`: `D173`, `D174`, `D175`, `D176`, `D180`, `D181`, `D182`, `D183`, `D184`, `D185`, `C3`, `C4`, `C5`.
- Tabela regional conferida em: `B950:Q1114` com cabecalhos `C949:Q949`.
- Saida LCI conferida em: `BR - LCI!D1147`.
- Divergencia entre bloco e LCI: nao. O LCI usa diretamente `E177`.
