# Operações agrícolas e pesticidas

## Operações agrícolas

O [registro do Ciclo](../../Backend/src/main/java/com/agricycle/p03/trabalho/MotorCiclo.java) mantém operações agrícolas fora da lista de motores ativos. A comparação exercita o [motor de operações](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/MotorOperacoesAgricolas.java) diretamente, sem ativá-lo. Os [dois casos de combustível](../../Backend/src/test/resources/icvcalc/operacoes.json) cobrem 52 leituras de fórmulas. O [teste](../../Backend/src/test/java/com/agricycle/p03/emissoes/IcvCalcOperacoesTest.java) compara 50 massas ou intensidades e reconstrói o volume original em dois casos.

| Grandeza | Referência | Resumo | Detalhe Tier 2 | Unidade |
| --- | --- | ---: | ---: | --- |
| Volume transportado pela ICVCalc | `BR - LCI!D787` | 100 | 10 | L/ha |
| Diesel em ambos | `Vehicle_Fuel_emissions!B2` | 68 | 7,225 | kg/ha |
| Biodiesel em ambos | `Vehicle_Fuel_emissions!B4` | 17,6 | 1,32 | kg/ha |
| Massa BX calculada pela soma no AgriCycle | `B2 + B4` | **85,6** | **8,545** | kg/ha |
| CO₂ fóssil em ambos | `Vehicle_Fuel_emissions!C9` | 212,16 | 22,542 | kg/ha |
| CO₂ biogênico em ambos | `Vehicle_Fuel_emissions!C10` | 48,62 | 3,6465 | kg/ha |

Em `bx-resumo`, a entrada de 100 L/ha em ` Input Data!G926` inclui 20% de biodiesel por volume em `D926`. A planilha e o motor convertem os componentes por 0,85 e 0,88 kg/L. Com produção de 10.000 kg/ha, `B3` e `B5` resultam em 0,0068 e 0,00176 kg/kg de produto. O teste percorre as 20 linhas de poluentes de `C9:C28` e `H9:H28`, por hectare e por kg de produto. Os fatores de `Lista_eqps!B26:C47` estão em gramas por kg de combustível. As parcelas de N₂O dos dois combustíveis somam 0,008557913472 kg/ha em `C13`.

Em `bx-detalhado`, o plantio em `Primary Data!P9:AC9` usa 20 L/h e 2 ha/h, com 15% de biodiesel e alocação integral. O teste confere a passagem das massas de `Data processing!AF6:AG6` para `Vehicle_Fuel_emissions`. O escopo desses dois casos inclui apenas entradas em litros, sem mistura de operações Tier 2 e Tier 3.

**Decisão de unidade.** A ICVCalc copia ` Input Data!I926` para `BR - LCI!D787`, sob o cabeçalho de kg em `C785`. O valor continua em litros. A [ADR 0027](../adr/0027-diesel-bx-projeta-massa-dos-componentes.md) determina que a massa BX use a soma das massas dos dois componentes. O volume permanece disponível como diagnóstico. O teste recupera os litros dividindo cada massa pela respectiva densidade. Tratar o número 100 como kg no primeiro exemplo acrescentaria 14,4 kg/ha à massa calculada. A projeção BX não cria uma terceira entrada de combustível.

## Pesticidas PestLCI

O [cenário SC42 de Mato Grosso](../../Backend/src/test/resources/icvcalc/pesticidas.json) mostra por que a [ADR 0028](../adr/0028-pestlci-reparte-fora-do-campo-por-destino-regional.md) alterou a repartição. A carga inicial soma 1 kg/ha. A soma das quatro linhas originais do Excel dá **1,555137278 kg/ha**. As quatro contribuições do AgriCycle somam **1 kg/ha**. Essa soma serve para conferir o balanço deste caso com massa nas folhas igual a zero.

O [teste de integração](../../Backend/src/test/java/com/agricycle/p03/Issue33PestLciIntegrationTest.java) executa o fluxo manual da [versão usada pelo Ciclo](../../Backend/src/main/java/com/agricycle/p03/trabalho/ExecucaoPestLciCiclo.java). A área é 2 ha e a produção é 6 t. Na planilha, ` Input Data!G14` recebe 3.000 kg/ha. A linha 325 de `BR - Calc` serve apenas para exercitar as fórmulas de destino com o vetor genérico SC42. A comparação não atribui ao cenário a identidade química da substância dessa linha.

| Parcela de entrada | Célula | kg/ha |
| --- | --- | ---: |
| Ar | `C325` | 0,1 |
| Solo do campo | `D325` | 0,888763865 |
| Folhas | `E325` | 0 |
| Fora do campo | `F325` | 0,011236135 |

| Destino | Células em `BR - LCI` | ICVCalc em kg/ha | AgriCycle em kg/ha |
| --- | --- | ---: | ---: |
| Ar | `D806:E806` | 0,100000000 | 0,100000000 |
| Solo agrícola | `D1339:E1339` | 0,949255810 | 0,892803191 |
| Solo natural | `D1510:E1510` | 0,501842143 | 0,007105353 |
| Água superficial | `D1157:E1157` | 0,004039326 | 0,000091456 |

**Decisão de repartição.** Com a busca regional iniciando em B, os índices 12, 13 e 14 usados pela planilha retornam `M1098:O1098`. São o pH de 5,383697, o carbono orgânico de 44,663235 e a fração agrícola de 0,359494. Para cada linha, o Excel multiplica a parcela fora do campo por um desses valores. O AgriCycle usa os índices 14, 15 e 16 de `O1098:Q1098`, que contêm as três frações de destino, aproximadamente 0,359494, 0,632366 e 0,008139. Em ambos, o solo agrícola também recebe a massa que já estava no campo.

As duas células de ar concordam diretamente. Para os três destinos restantes, o teste confere os seis valores originais nas projeções de diagnóstico do sistema, em kg/ha na coluna D e em kg/kg de produto na coluna E. Em separado, confere as quantidades adotadas, os compartimentos, as quatro contribuições e a massa final de 2 kg na área. A comparação começa com o vetor fornecido e não estima esse vetor a partir de uma dose comercial. A [validação de origem](../implementacao/issue-33-validacao-referencias.md) documenta os casos SC42 e SC65 e a escolha das colunas.
