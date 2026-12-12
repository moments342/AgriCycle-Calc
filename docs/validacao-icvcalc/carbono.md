# Carbono e queima de biomassa

O caso de captura sem perfil de cultura apresenta uma diferença intencional de **1.320 kg de CO₂/ha**. Os outros cinco cenários comparam os mesmos dados e as mesmas unidades nos dois sistemas. As 32 saídas incluem resultados intermediários e transferências para o inventário, portanto não representam 32 experimentos independentes.

[Entradas e referências por célula](../../Backend/src/test/resources/icvcalc/carbono.json) e [testes dos quatro motores](../../Backend/src/test/java/com/agricycle/p03/emissoes/IcvCalcCarbonoTest.java). Os casos são sintéticos. A aba ` Input Data` tem um espaço inicial no nome. A coluna G recebe as quantidades por hectare, a coluna I consolida os dados e `BR - LCI!D14` recebe a produção de ` Input Data!I14`.

| Cenário | Saída comparada | ICVCalc | AgriCycle | Unidade |
| --- | --- | ---: | ---: | --- |
| Milho com perfil de referência | `BR - Calc!E222` e `BR - LCI!D30` | 9.091,5 | 9.091,5 | kg CO₂/ha |
| Soja com frações medidas | `BR - Calc!E222` e `BR - LCI!D30` | 3.960 | 3.960 | kg CO₂/ha |
| Cultura sem perfil, com frações medidas | `BR - Calc!E222` e `BR - LCI!D30` | 0 | 1.320 | kg CO₂/ha |
| Cinco fontes de CO₂ fóssil | `BR - Calc!E201` e `BR - LCI!D800` | 773,322664245473 | 773,322664 | kg CO₂ em 1 ha |
| Cinco fontes por produto | `BR - LCI!E800` | 0,1546645328490946 | 0,154664533 | kg CO₂/kg de produto |
| Mudança de uso da terra | `BR - LCI!D801` | 1.250 | 1.250 | kg CO₂/ha/ano |
| Mudança de uso da terra por produto | `BR - LCI!E801` | 0,25 | 0,25 | kg CO₂/kg de produto na base anual |
| Queima de resíduos de milho | `BR - Calc!G212:G216` | 0 / 36,8 / 1,08 / 0,028 / 1 | 0 / 36,8 / 1,08 / 0,028 / 1 | kg por ocorrência, na ordem CO₂, CO, CH₄, N₂O e NOx |

O teste converte as intensidades do motor em kg/t para kg/kg de produto dividindo por 1.000. Nesses dois campos a tolerância absoluta é de 0,000000001 kg/kg, correspondente a 0,000001 kg/t. A diferença de CO₂ fóssil cabe no arredondamento de seis casas do motor.

## Captura pela produção

**Limite do recálculo.** Nos três cenários de captura, os números da tabela correspondem à interpretação das fórmulas com `IFNA` reconhecida. O XML armazena essa função sem o prefixo de compatibilidade `_xlfn.` em `BR - Calc!E128` e `E221`. O recálculo direto no Excel 16, compilação 20625, apresentou `#NOME?`. A opção `-ReinterpretarIfna` do [script de conferência](recalcular.ps1) reenvia o texto dessas fórmulas ao Excel em uma cópia temporária. Esse problema de leitura é distinto da decisão de aceitar culturas sem perfil.

Em `BR - Calc`, a produtividade fresca de `E127` multiplica a fração de matéria seca de `E128`. O carbono de `E221` é convertido em CO₂ por 44/12. No milho, 6.000 kg/ha, a fração de 0,87 em `G1313` e o padrão de 0,475 dão 5.220 kg de matéria seca e 2.479,5 kg de C por hectare. Na soja, 3.000 kg/ha e os ajustes em `D128` e `D221` de 0,8 e 0,45 dão 2.400 kg de matéria seca e 1.080 kg de C por hectare. O fluxo de captura permanece positivo com direção de remoção do ar.

**Diferença intencional.** Se `E116` permanece em `[Select]`, `E129` zera a produção seca mesmo quando há medição manual. Com 3.000 kg/ha, 30% de matéria seca e 40% de C na matéria seca, o AgriCycle aceita os dados medidos de uma cultura sem perfil FCR. O cálculo resulta em 900 kg de matéria seca e 1.320 kg de CO₂ por hectare. Sem perfil nem medição, o Ciclo mantém a pendência. O teste separa explicitamente os zeros da planilha das quantidades do software. A [regra de produção](../implementacao/issue-28.md) e o [teste integrado da cana](../../Backend/src/test/java/com/agricycle/p03/Issue28CarbonoIntegrationTest.java) registram essa escolha.

## CO₂ fóssil

O cenário usa 1 ha com 5.000 kg de produção, 1.000 kg de calcário calcítico, 500 kg de dolomítico e 100, 50 e 25 kg de ureia, UAN e UAS. A planilha subtrai a parcela dolomítica do total em `E191` e a traz separadamente de `BR - LCI!D90` em `E192`. As cinco massas de `E191:E195` recebem os fatores de `E196:E200` e o carbono total é multiplicado por 44/12.

O [adaptador do Ciclo](../../Backend/src/main/java/com/agricycle/p03/trabalho/AdaptadorCo2FossilCiclo.java) classifica cada aplicação uma vez e converte a dose em massa da área ocupada. O motor recebe os cinco grupos já separados. A comparação cobre a soma com os cinco fatores, sem certificar a classificação de todos os nomes comerciais ou misturas.

## Mudança de uso da terra

A célula `BR - Calc!D227` recebe uma taxa externa. O caso usa 1,25 t CO₂/ha/ano e produtividade de 5 t/ha. O teste confere a multiplicação por 1.000 em `D801`, a divisão pela produção em `E801` e, separadamente, o total de 2.500 kg CO₂/ano em 2 ha no software. A estimativa original do BRLUC fica fora deste ensaio.

**Diferença intencional.** A multiplicação de `D227` vazia por 1.000 pode resultar em zero no Excel. O [Ciclo](../../Backend/src/main/java/com/agricycle/p03/trabalho/DadosLucBrlucCiclo.java) exige taxa explícita, aceita zero e preserva a taxa anual integral. Uma taxa positiva exige período, produto e geografia. O [motor legado isolado](../../Backend/src/main/java/com/agricycle/p03/emissoes/lucbrluc/MotorLucBrluc.java) ainda converte taxa ausente em zero com alerta. A comparação usa taxa preenchida.

## Queima de biomassa

O cenário usa 0,5 ha, 1.000 kg de resíduos de milho por hectare e fator de combustão de 0,8 em `D883`. A massa queimada é 400 kg. Os fatores da linha 815 estão em g/kg. A condição de resíduos agrícolas de `G212` zera o CO₂ biogênico. O teste também confere as transferências de CO₂, CO e CH₄ para `BR - LCI!D799, D802 e D803`. O escopo do [motor](../../Backend/src/main/java/com/agricycle/p03/emissoes/biomassaqueimada/MotorBiomassaQueimada.java) se limita a resíduos agrícolas. As demais vegetações da planilha ficam fora da comparação.

**Diferenças intencionais na composição.** A linha 794 do LCI indica base por hectare, mas a área já entrou em `G206`. O sistema mantém as massas absolutas por ocorrência. A [decisão sobre composição](../adr/0026-composicoes-legadas-exigem-bases-explicitas.md) e a [implementação](../../Backend/src/main/java/com/agricycle/p03/trabalho/ReconciliacaoComposicoesCiclo.java) distinguem os dois casos abaixo. Essas regras pertencem à integração dos motores e ficam fora das 32 saídas comparadas.

- `D798` soma literalmente `D54` em kg de NO₂/ha e `G216` em kg de NOx por evento. Para a composição em base comum, o software usa a massa territorial de NO₂ e converte a contribuição de NOx expressa como NO por 46/30. O 1 kg de NOx deste evento equivale a 1,533333 kg na base NO₂.
- `D797` reúne `E96`, `E153` e `G215`. Para compor o N₂O anual do solo com as queimas, o software exige o mesmo território e um ano civil completo. Em safras que atravessam dezembro, as parcelas permanecem separadas. A referência agrícola de metais não muda essa convenção.
