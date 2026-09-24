# Issue 33 — esclarecimento das referências da planilha

Conferência: 24/09/2026, no arquivo `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`.

**As colunas M, N e O citadas pertencem à aba `BR - Calc`.** As fórmulas que as consultam ficam na coluna D da aba `BR - LCI`. A explicação anterior não separou essas duas abas com clareza.

## O que foi encontrado

| Fórmula na aba BR - LCI | Índice do PROCV | Coluna consultada na aba BR - Calc | Cabeçalho encontrado |
|---|---:|---|---|
| D1339 — solo agrícola | 12 | M | Soil pH |
| D1510 — solo natural | 13 | N | Corg |
| D1157 — água superficial | 14 | O | Solo agropecuário |

Por exemplo, a fórmula de `BR - LCI!D1339` contém:

```excel
VLOOKUP('BR - Calc'!$C$5,'BR - Calc'!$B$950:$P$1114,12,FALSE)
```

A contagem começa em **B = 1**; portanto, **12 = M**, dentro de `BR - Calc`.

Os cabeçalhos de solo agrícola, solo natural e água estão em `BR - Calc!O949`, `P949` e `Q949`. Há, portanto, um desencontro entre os destinos e os dados buscados. Um deslocamento de duas colunas é uma hipótese de causa, ainda não confirmada.

## Efeito na implementação

O cadastro manual foi implementado. As contas literais de solo/água ficaram consultáveis como diagnóstico, fora das contribuições ambientais validadas; o ar foi validado separadamente. A planilha original não foi alterada.

O erro de comunicação foi não identificar claramente **a aba da fórmula** e **a aba dos dados consultados**. O desencontro das referências foi reconferido no arquivo original.
