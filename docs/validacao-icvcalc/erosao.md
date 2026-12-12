# Erosão, fósforo e metais pesados

Os cinco cenários cobrem 54 comparações de células, incluindo transferências de unidade e resultados intermediários. Os dois casos regionais dependem da interpretação de `IFNA` pelo Excel. O caso de saldo negativo evidencia uma diferença intencional na publicação dos resultados de metais.

[Entradas e resultados de referência](../../Backend/src/test/resources/icvcalc/erosao.json) e [testes dos dois motores](../../Backend/src/test/java/com/agricycle/p03/emissoes/IcvCalcErosaoTest.java). Os testes usam 2 ha e 3 t de produto por hectare. A produção para as comparações por kg entra em ` Input Data!G14`, passa por `I14` e chega a `BR - LCI!D14`.

## Fósforo na água

| Caso e grandeza | Células | ICVCalc | AgriCycle | Unidade |
| --- | --- | ---: | ---: | --- |
| Medição de solo erodido | `BR - Calc!D173` e `E173` | 1.000 | 1.000 | kg de solo/ha/ano |
| Fósforo com fatores padrão | `BR - Calc!E177` e `BR - LCI!D1147` | 0,2046 | 0,204600 | kg P/ha/ano |
| Fósforo por kg de produto | `BR - LCI!E1147` | 0,0000682 | 0,0000682 | kg P/kg de produto |
| Erosão estimada em Mato Grosso | `BR - Calc!E186` e `E173` | 108,458067519483 | 108,458068 | kg de solo/ha/ano |
| Fósforo regional com ajustes | `BR - Calc!E177` e `BR - LCI!D1147` | 0,037960323632 | 0,037960 | kg P/ha/ano |

Com medição, `E173` prioriza `D173`. O [motor de fósforo](../../Backend/src/main/java/com/agricycle/p03/emissoes/fosforoagua/MotorFosforoAgua.java) multiplica 1.000 kg de solo por 0,00055 kg de P/kg de solo, enriquecimento de 1,86 e fração de transporte de 0,2. São os valores de `E174:E176`. Para comparar com a coluna E do inventário, o teste divide o resultado de 0,0682 kg P/t por 1.000.

Sem medição, `BR - Calc!C5` seleciona Mato Grosso. A linha 1098 fornece os fatores de cultura, preparo, erodibilidade, erosividade e declividade em `F`, `G`, `H`, `J` e `K`. A expressão de `E186` é `1.000 × R × K × LS × C1 × C2 × P`, com prática conservacionista de 0,5 em `E184`. Os motores consultam o [catálogo regional](../../Backend/src/main/resources/fatores-regionais-br.csv) com a mesma chave. Para fósforo, os ajustes de `D174:D176` são 0,0007, 2 e 0,25.

**Compatibilidade do arquivo.** No Excel 16, compilação 20625, a abertura direta apresentou `#NOME?` na consulta regional de `E180:E183` e `E185`. Os valores regionais deste capítulo usam a reinterpretação do mesmo texto de fórmula em memória descrita no índice. Isso afeta `p-regional` e `metais-regional`. Os valores medidos usam outro caminho de cálculo.

## Metais na água superficial e no solo

Em `BR - Calc!E1261:E1266`, cada teor do solo resulta de 35% do valor de SP e 65% do valor de MG. O [motor de metais](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MotorMetaisPesados.java) mantém os [seis teores fixos](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MetaisPesadosMath.java). A região altera a estimativa de erosão, enquanto os teores do solo permanecem iguais. Cada perda para a água é o produto do teor, da massa erodida em `D247`, da acumulação e da fração de transporte.

O caso medido usa 1.000 kg de solo/ha/ano e os padrões de `D245:D246` de 1,86 e 0,2. O caso regional usa os 108,458067519483 kg de solo/ha/ano de Mato Grosso e os ajustes de 2 e 0,25 em `C245:C246`. As perdas para a água estão em `D250:D255`. O saldo de cada espécie em `F287:F292` é o aporte mineral mais o orgânico, menos a retirada pela colheita. Os valores abaixo estão em **mg/ha/ano**.

| Metal | Perda para a água com solo medido, nos dois cálculos | Perda regional na ICVCalc | Perda regional no AgriCycle | Saldo no solo nos dois cálculos, caso medido |
| --- | ---: | ---: | ---: | ---: |
| Cd | 161,82 | 23,589629685 | 23,589630 | 402,95 |
| Cu | 16.405,2 | 2.391,500388805 | 2.391,500389 | 160.453,7 |
| Pb | 6.928,5 | 1.010,015753775 | 1.010,015754 | 179,7 |
| Cr | 23.343 | 3.402,871868424 | 3.402,871868 | 40.592,2 |
| Hg | 18,6 | 2,711451688 | 2,711452 | 288,9 |
| As | 2.390,1 | 348,421541906 | 348,421542 | 796,4 |

O teste também verifica a conversão de mg para kg em `BR - LCI!D1148:D1153` e `D1326:D1331`. A tolerância absoluta dos vetores é de meia unidade na sexta casa decimal de cada base. A verificação em mg evita que o arredondamento em kg esconda diferenças em fluxos pequenos.

**Limite do caso de solo.** O cenário [CONTASOL/IPE 556](../../Backend/src/test/resources/metais-cenario-bibliografico.json) fornece os aportes em mg/ha/ano. Somente no caso `metais-medido` esses aportes são fixados em `C287:D292` na cópia de teste, antes do saldo. O rendimento de matéria seca é 2.550 kg/ha em `C233`, e os teores de colheita entram em `C236:C241`. Para Cd, por exemplo, o saldo é `55,2 + 1.100 − 2.550 × 0,295 = 402,95`. O ensaio avalia a retirada e o saldo a partir das massas já normalizadas. Não cobre a equivalência de todos os produtos, concentrações ou conversões de nutrientes do catálogo.

## Diferenças de aplicação das regras

- **Saldo negativo.** Sem adubação, 3.000 kg de matéria seca/ha e 0,1 mg Cd/kg geram −300 mg Cd/ha/ano nos dois cálculos. A ICVCalc transfere −0,0003 kg/ha/ano para `BR - LCI!D1326` e −0,0000001 kg/kg para `E1326`. O motor Java mantém o saldo técnico. A [execução no Ciclo](../../Backend/src/main/java/com/agricycle/p03/trabalho/ExecucaoMetaisCiclo.java) impede a publicação de todas as contribuições de metais quando uma espécie de um recorte tem saldo negativo, inclusive antes do arredondamento. Essa decisão está registrada na [issue 30](../implementacao/issue-30.md) e coberta pelo [teste de integração](../../Backend/src/test/java/com/agricycle/p03/Issue30ErosaoIntegrationTest.java) `saldoNegativoPermaneceDiagnosticoENaoPublicaNemAguaNemSolo`.
- **Teor ausente.** Em `E287:E292`, sem cultura selecionada e sem teor manual, o ramo padrão devolve zero. Há ainda lacunas como Hg da ureia em `I898` e As do esterco bovino em `J919`. O [adaptador de metais](../../Backend/src/main/java/com/agricycle/p03/trabalho/AdaptadorMetaisCiclo.java) exige os seis teores para uma aplicação relevante e para a colheita. Um zero informado é aceito. A regra evita que uma lacuna analítica seja interpretada como ausência medida do elemento.
- **Base anual.** A [regra de período](../../Backend/src/main/java/com/agricycle/p03/trabalho/MetaisAgricolas.java) exige confirmação de ano civil ou agrícola para metais. O balanço em `BR - Calc!B286:F308` usa quantidades anuais sem validar as datas. A aplicação preserva o período declarado e não rateia por dias. A atribuição de uma medição compartilhada a duas culturas continua dependendo da informação por Ciclo.
