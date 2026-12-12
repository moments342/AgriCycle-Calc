# Nitrogênio na ICVCalc e no AgriCycle

Os [sete cenários](../../Backend/src/test/resources/icvcalc/nitrogenio.json) usam a base de 1 ha. Os [testes dos quatro motores](../../Backend/src/test/java/com/agricycle/p03/emissoes/IcvCalcNitrogenioTest.java) e o [teste do teor da vinhaça](../../Backend/src/test/java/com/agricycle/p03/trabalho/IcvCalcVinhacaTest.java) cobrem 36 saídas. Há 27 concordâncias diretas, seis diferenças intencionais e três resultados afetados pela mesma questão em aberto. Das seis diferenças intencionais, uma corresponde ao total de NH₃ do nitrato de potássio e cinco refletem a decisão sobre a deposição de N₂O.

Cada cenário é independente. As entradas de um motor podem vir de células intermediárias fixadas para isolar a fórmula que se quer validar. As comparações abaixo usam `BR - Calc` quando a aba não está indicada. A aba ` Input Data` tem um espaço inicial no arquivo.

**Compatibilidade com o Excel.** O arquivo armazena fórmulas com `IFNA` sem o prefixo de compatibilidade, inclusive em `C11` e ` Input Data!E668`. No primeiro recálculo, houve erros `#NOME?` em amônia e N₂O. Para reproduzir os valores numéricos, use a opção `-ReinterpretarIfna` do [script de conferência](recalcular.ps1). O Excel recebe o mesmo texto de fórmula em uma cópia em memória. A coluna ICVCalc mostra o resultado dessa interpretação, sem tratar erro como zero.

| Cenário | Grandeza | ICVCalc | AgriCycle | Leitura |
|---|---|---:|---:|---|
| `nh3-tres-fontes` | NH₃ em kg/ha, `BR - LCI!D796` | 26,745314286 | 26,745315 | Diferença de arredondamento inferior a 0,000001 kg/ha |
| `nh3-nitrato-potassio` | NH₃ em kg/ha, `E24` | 1,752 | 1,512 ou 0,240 | Escolha de um grupo por aplicação |
| `no2-vinhaca` | NO₂ em kg/ha, `D54` e `BR - LCI!D798` | 6,236672269 | 6,236672 | Concordância sem queima |
| `no3-sqcb` | NO₃ no inventário em kg/ha/ano, `BR - LCI!D975` | 174,162674603 | 174,162675 | Concordância |
| `no3-sqcb` | NO₃ total técnico em kg/ha/ano, `E61` | 386,734103175 | 386,734103 | Concordância |
| `n2o-vinhaca-padrao` | N₂O direto em kg para 1 ha, `E96` | 0 | 0,716571 | Teor em branco, decisão em aberto |
| `n2o-vinhaca-explicita` | N₂O direto em kg para 1 ha, `E96` | 0,716571429 | 0,716571 | Teor explícito igual ao padrão |
| `n2o-deposicao` | N₂O direto em kg/ano, `E96` | 2,907142857 | 2,907143 | Concordância sem pastejo e solo orgânico |
| `n2o-deposicao` | N₂O indireto em kg/ano, `E153` | 2,929142857 | 0,596326 | Diferença intencional de deposição |
| `n2o-deposicao` | N₂O total em kg/ano, `BR - LCI!D797` | 5,836285714 | 3,503469 | Mesmo efeito da deposição, sem queima |

## Amônia

Em `nh3-tres-fontes`, a mesorregião Agreste Alagoano fornece clima quente em `R951`. O pH manual de 7,1 seleciona o fator de 210 g NH₃/kg N da ureia em `H1284`. A planilha recebe 100 kg/ha de ureia e 45 kg N/ha na coluna G. O [catálogo do sistema](../../Backend/src/main/java/com/agricycle/p03/fertilizantes/CatalogoComposicaoFertilizantes.java) fornece a fração de 45% e o teste confere a massa de N resultante. O esterco bovino sólido é do tipo `Staple Manure`, com 1.000 kg/ha e fator sazonal de 100%. Para os 120 m³/ha de vinhaça, `C45` fica em branco e `D45` adota 0,38 kg N/m³.

| Parcela | Fórmula ou cadeia | ICVCalc em kg NH₃/ha | AgriCycle em kg NH₃/ha |
|---|---|---:|---:|
| Ureia | `C23 × D23` em gramas, convertidos em `E24` | 9,450000 | 9,450000 |
| Esterco | `E32 × (E33 + E34) × E39 × 17/14` em `I40` | 0,683885714 | 0,683886 |
| Vinhaça | `D44 × D45 × 0,5 × 0,6 × 17/14` em `D46` | 16,611428571 | 16,611429 |

O [motor de amônia](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/MotorAmoniaBr.java) soma componentes já arredondados a seis casas. A planilha soma os valores com precisão interna.

### Nitrato de potássio tratado uma única vez

Em `nh3-nitrato-potassio`, uma dose de 100 kg/ha fornece 12 kg N/ha. Com pH 7 e clima quente, `C18` e `C19` leem a mesma massa de ` Input Data!I353`. A linha de soluções nitrogenadas gera 1.512 g em `E18`, e a de NK gera 240 g em `E19`. O total da planilha incorpora as duas parcelas.

O [cálculo mineral](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/FertilizanteMineralAmoniaCalculator.java) exige a escolha de um grupo. O teste executa cada alternativa separadamente e confirma os valores de cada linha. O total do sistema fica 0,240 kg/ha abaixo do Excel ao selecionar soluções nitrogenadas ou 1,512 kg/ha abaixo ao selecionar NK. A [decisão de evitar a dupla contagem](../pesquisa-planilha/amonia/amonia.md#pontos-de-atencao) não determina qual grupo deve ser escolhido para cada aplicação.

## NO₂

Em `no2-vinhaca`, o [motor de NO₂](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/MotorNo2.java) recebe 100 kg N/ha mineral e 35 kg N/ha de outros insumos orgânicos, sendo 10 e 5 de dejetos bovinos e 20 de torta de filtro. Com ` Input Data!I668` igual a zero e `C45` em branco, `D52` soma ainda 100 m³/ha de vinhaça × 0,38 kg N/m³. O total orgânico chega a 73 kg N/ha.

As parcelas de NH₃ de 10, 5 e 3 kg/ha em `E24`, `I40` e `D46` são entradas fixadas para o ensaio de NO₂. Em `D54`, o cálculo é `(173 − 18 × 14/17) × 0,012 × 46/14`. A planilha acrescenta a queima de `G216` em `BR - LCI!D798`. O cenário mantém a queima em zero. Com queima, o [contrato de composição](../specs/contrato-previa-consolidacao-recalculo-issue-17.md) preserva os dois fluxos e converte o NOx da biomassa expresso como NO por 46/30 antes de compor as massas absolutas em base NO₂. A soma direta da planilha não faz essa conversão.

## Nitrato

Em `no3-sqcb`, fixaram-se os aportes de N da coluna I em kg/ha. O suprimento de `F68` usa os coeficientes das células `E786`, `E788` e `C811`. O cálculo é `100 + 10 × 2,3 + 5 × 0,8 + (20 + 30) × 0,6 = 157`. A coluna F da tabela de coeficientes é uma comparação paralela, conforme o [rastreamento da planilha](../pesquisa-planilha/metodologia-rastreamento.md).

Com 900 mm de chuva e 100 mm de irrigação, `F65` resulta em 1.000 mm/ano. Os demais dados são 20% de argila, 1,5 m de raiz, 39 t C/ha e 80 kg N/ha de absorção. A conversão do carbono em `E83` e o cálculo de `E79` fornecem 4.116,666667 kg N/ha de N orgânico no solo.

O [motor de nitrato](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java) mantém dois resultados. A contribuição ao inventário usa a lixiviação direta de `F71`. Os 50 kg N de resíduos e os 150 kg N mineralizados decorrentes da perda de 1,5 t C com relação C/N de 10 geram mais 212,571429 kg NO₃/ha/ano em `E87`. Essa parcela entra no total técnico de `E61`, usado pelo N₂O. Somar os dois resultados no inventário repetiria a lixiviação direta.

## N₂O

### Vinhaça sem teor informado

**Questão em aberto.** Os dois ensaios usam 120 m³/ha em ` Input Data!G667`, sem outras fontes de N. A única mudança é preencher ` Input Data!D668` com 0,38 kg N/m³ no segundo ensaio. Em ambos, `D45` vale 0,38 e `D52` inclui 45,6 kg N/ha para NO₂. A fórmula de `F68` para nitrato também prevê o uso do volume e do teor padrão.

Para N₂O, `E105` soma diretamente ` Input Data!I668`. Com o teor em branco, a contribuição é zero. Com o teor preenchido, chegam 45,6 kg N a `E105`, 0,456 kg N₂O-N a `E109` e 0,716571429 kg N₂O a `E96`. A comparação isola a emissão direta. O efeito sobre o total com deposição e lixiviação depende das demais entradas.

O [adaptador de nitrogênio](../../Backend/src/main/java/com/agricycle/p03/trabalho/AdaptadorNitrogenioCiclo.java) compartilha a massa de N derivada do volume e do [teor efetivo](../../Backend/src/main/java/com/agricycle/p03/trabalho/FatoresAplicacoes.java) entre os motores. O [teste integrado](../../Backend/src/test/java/com/agricycle/p03/CadeiaNitrogenioIntegrationTest.java) confere que os mesmos 120 m³/ha com teor padrão chegam ao N₂O como 91,2 kg N em 2 ha. Para reproduzir o aporte do AgriCycle no Excel, explicite o teor usado. Falta confirmar com o responsável pela metodologia se a omissão do padrão em `E105` foi deliberada.

### Emissão direta e lixiviação

Em `n2o-deposicao`, fixaram-se 100 kg N mineral, 50 kg N orgânico, 25 kg N de resíduos, perda de 0,15 t C e C/N de 15, 17 kg NH₃ mineral, 8,5 kg NH₃ orgânico e 62 kg NO₃ no total técnico. A entrada de 62 kg em `E61` isola o consumo do nitrato. O cenário não usa queima, pastejo ou solo orgânico.

O aporte direto gera 1,85 kg N₂O-N em `E109`. A lixiviação gera 0,154 kg N₂O-N em `E167` pela conversão `62 × 14/62 × 0,011`. O [motor de N₂O](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/MotorN2OAr.java) reproduz as duas parcelas.

### Deposição atmosférica

A conversão da amônia fornece 14 kg N mineral e 7 kg N orgânico. O Excel soma a essas massas os 100 e 50 kg N aplicados de `D51` e `D52`. As frações de `E158` e `E159` chegam a 1,14. A deposição em `E162` chega a 1,710000 kg N₂O-N.

A [ADR 0030](../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md) substitui o N aplicado nesse termo pelo NOx-N emitido. A massa volatilizada é `21 + (150 − 21) × 0,012 = 22,548` kg N. As duas frações passam a 0,15032 e a deposição a 0,225480 kg N₂O-N. Após a conversão por 44/28, o total do cenário fica **2,332817 kg N₂O abaixo do Excel**. O teste fixa os valores de referência da planilha e verifica a regra corrigida em separado.

Nesse cenário, `G215` e `G216` ficam em zero pela seleção de `E208`. Quando há queima, a [composição de N₂O](../../Backend/src/main/java/com/agricycle/p03/trabalho/ReconciliacaoComposicoesCiclo.java) no sistema exige o ano civil completo para juntar o saldo anual do solo às emissões de eventos. Essa condição pertence à composição de N₂O e é independente do ano agrícola usado no balanço de metais.

## Limites de aplicação

- A [decisão de escopo vigente](../specs/implementacao-prototipo-a-insumos.md) congela pastejo e solos orgânicos. O motor de nitrato exclui a parcela de pastejo de `E86`. O de N₂O mantém zeradas as parcelas de solos orgânicos e pastejo de `E101`, `E146` e o aporte de pastejo de `E160`. Essa decisão é posterior ao tratamento do pastejo descrito na ADR 0030. Os valores desta comparação não quantificam cenários com essas fontes positivas.
- A base de 1 ha permite comparar diretamente os componentes. O ensaio não certifica todas as composições de fertilizantes, perfis de resíduos de culturas, regiões ou conversões territoriais. Os testes de recorte e de integração do Ciclo continuam necessários.
