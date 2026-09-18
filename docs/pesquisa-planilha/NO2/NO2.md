# NO2 - emissao para o ar - WFLDB 2019

A [pesquisa da issue #42](./Unidades%20e%20periodo%20das%20composicoes%20-%20issue%2042.md) confirma D54 por hectare, rastreia seus precedentes e documenta a composição com NOx da queima em uma base de massa comum, preservando a soma literal como diagnóstico.

Este documento mapeia o calculo `Emissions of NO2 to the Air - WFLDB (2019)`, localizado nas linhas 48 a 54 do bloco BR.

O objetivo e registrar a regra de calculo em linguagem agricola, separando este bloco do calculo de amonia.
O NO2 deve ser tratado como uma parte propria do motor, ainda que ele dependa das emissoes de NH3 ja calculadas.

## Regra de leitura da planilha

Convencao visual usada durante o rastreamento:

- celulas `#f2f2f2`: inputs diretos do usuario;
- celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha;
- celulas cinza escuro/intermediarias: totais tecnicos ou resultados calculados.

Regra especifica para `Input Data`:

- quando uma formula puxa um valor da coluna `I`, a coluna `I` e o valor consolidado usado no calculo;
- o nome real do item deve ser procurado na coluna `C`;
- quando a linha usada pela formula diz apenas `N`, olhar a linha pai imediatamente acima para descobrir o item real.

## Escopo deste documento

Este documento cobre somente o bloco das linhas 48 a 54:

```text
Emissions of NO2 to the Air - WFLDB (2019)
```

No inventario BR, a linha final de `Nitrogen Oxides - NO2` tambem soma outro componente de queima/fogo:

```text
NO2_total_LCI = NO2_WFLDB + NOx_de_queima
```

Esse segundo componente aparece fora das linhas 48 a 54 e nao faz parte deste documento.
Ele deve ser mapeado separadamente quando chegarmos nos calculos de queima/biomassa.

Tambem existe uma aba/metodologia WFLDB original com fatores separados para manure liquido e manure solido.
O bloco BR das linhas 48 a 54 nao usa esses fatores separados.
Neste bloco, a regra aplicada e um fator unico `0.012` sobre o N aplicado depois da subtracao do N volatilizado como NH3.

## Formula geral

Formula rastreada:

```text
emissaoNO2_kgHa =
  (
    nitrogenioMineral_kgN
    + nitrogenioOrganico_kgN
    - nitrogenioVolatilizadoComoNH3N_kgN
  )
  * fatorEmissaoNOxN
  * (46 / 14)
```

Onde:

```text
nitrogenioMineral_kgN = N aplicado como fertilizante mineral
nitrogenioOrganico_kgN = N aplicado como manure, filter cake e vinhaca
nitrogenioVolatilizadoComoNH3N_kgN = NH3 emitido convertido de volta para N
fatorEmissaoNOxN = 0.012 kg NOx-N / kg N
46 / 14 = conversao de NOx-N para NO2
```

Formula compacta rastreada:

```text
emissaoNO2_kgHa =
  ((D51 + D52) - ((E24 + I40 + D46) * (14 / 17))) * 0.012 * (46 / 14)
```

Resultado:

```text
kg NO2 / ha
```

## Ideia do calculo

O calculo parte do nitrogenio aplicado no campo.
Depois subtrai a parte do nitrogenio que ja foi emitida como amonia.
O restante e multiplicado por um fator de emissao de NOx-N e convertido para NO2.

Em outras palavras:

```text
N aplicado total
- N perdido como NH3
= N disponivel para emissao de NOx/NO2
```

Depois:

```text
N disponivel * fator 0.012 * conversao 46/14
```

## Variaveis principais

### Nitrogenio mineral

O nitrogenio mineral vem do total de fertilizantes minerais aplicados:

```text
nitrogenioMineral_kgN = I149
```

Nome real no `Input Data`:

```text
Total mineral fertilisers applied, kg of N
```

Esse total ja consolida o N dos fertilizantes minerais nitrogenados.
Ele reaproveita a mesma base de fertilizantes minerais mapeada no calculo de amonia.

### Nitrogenio organico

O nitrogenio organico e a soma de:

- N de manures/dejetos;
- N de filter cake;
- N de vinhaca.

Formula rastreada:

```text
nitrogenioOrganico_kgN =
  I477 + I488 + I499 + I510 + I521
  + I532 + I543 + I554 + I565 + I576
  + N_da_vinhaca
  + I656
```

Para vinhaca:

```text
se I668 for diferente de zero:
  N_da_vinhaca = I668
senao:
  N_da_vinhaca = nitrogenioTotalVinhaca_kgNM3 * volumeVinhaca_m3Ha
```

No bloco BR, essa fallback usa:

```text
N_da_vinhaca = D45 * D44
```

Onde:

```text
D44 = volume de vinhaca
D45 = teor de N total da vinhaca, com default 0.38 kg N/m3 se nao informado
```

### Nitrogenio volatilizado como NH3-N

O calculo subtrai o nitrogenio que ja saiu como amonia.

As emissoes de amonia estao em massa de NH3.
Para voltar para massa de N, a formula usa:

```text
NH3N_kgN = NH3_kg * (14 / 17)
```

No bloco rastreado:

```text
nitrogenioVolatilizadoComoNH3N_kgN =
  (amoniaMineral + amoniaManure + amoniaVinhaca) * (14 / 17)
```

Formula:

```text
nitrogenioVolatilizadoComoNH3N_kgN =
  (E24 + I40 + D46) * (14 / 17)
```

### Fator de emissao

O fator de emissao usado e constante:

```text
0.012 kg NOx-N / kg N
```

Depois o resultado e convertido para NO2:

```text
NO2 = NOx-N * (46 / 14)
```

## Mapeamento dos valores usados

| Variavel do calculo | Valor consolidado usado | Nome real no Input Data ou origem | Observacao |
| --- | --- | --- | --- |
| N mineral | `I149` | Total mineral fertilisers applied, kg of N | Total de N mineral |
| N de cattle liquid manure | `I477` | Cattle liquid manure | Linha `N` da linha pai |
| N de cattle slurry | `I488` | Cattle slurry | Linha `N` da linha pai |
| N de cattle staple manure | `I499` | Cattle staple manure | Linha `N` da linha pai |
| N de cattle loose housing manure | `I510` | Cattle manure form loose housing | Linha `N` da linha pai |
| N de laying hen litter | `I521` | Litter from laying hens | Linha `N` da linha pai |
| N de broiler litter | `I532` | Litter from broilers | Linha `N` da linha pai |
| N de laying hen manure | `I543` | Manure from laying hens | Linha `N` da linha pai |
| N de pig liquid manure | `I554` | Pig liquid manure | Linha `N` da linha pai |
| N de pig solid manure | `I565` | Pig solid manure | Linha `N` da linha pai |
| N de pullet litter | `I576` | Litter from pullets | Linha `N` da linha pai |
| N de filter cake | `I656` | Filter cake, kg | Linha `N` da linha pai |
| N de vinhaca | `I668` ou `D45 * D44` | Vinasse, m3 | Usa `I668`; se zero, calcula por volume e teor de N |
| NH3 mineral | `E24` | Calculo de amonia mineral | Convertido para N com `14 / 17` |
| NH3 manure | `I40` | Calculo de amonia de manure | Convertido para N com `14 / 17` |
| NH3 vinhaca | `D46` | Calculo de amonia de vinhaca | Convertido para N com `14 / 17` |
| Fator NOx-N | `0.012` | Constante WFLDB | kg NOx-N/kg N |
| Conversao NOx-N para NO2 | `46 / 14` | Fator estequiometrico | kg NO2 por kg N |

## Diferenca importante em relacao ao calculo de amonia

No calculo de amonia por manure, a formula usa a quantidade de manure aplicada e calcula o TAN.

Neste calculo de NO2, a formula usa as linhas de `N` dos manures:

```text
I477, I488, I499, I510, I521, I532, I543, I554, I565, I576
```

Portanto:

```text
amonia_manure:
  usa quantidade de manure + coeficientes TAN

NO2:
  usa N total dos manures
```

Essa diferenca deve ser preservada no motor para evitar mistura de unidades.

## Inputs necessarios para o usuario

O usuario nao deve preencher `D51`, `D52`, `D53` ou a formula de NO2 diretamente.
Ele deve preencher os dados agricolas que alimentam os blocos anteriores.

Campos reaproveitados dos fertilizantes minerais:

- fertilizante aplicado;
- quantidade aplicada;
- unidade;
- densidade se for liquido;
- composicao `N-P2O5-K2O` ou teor de N;
- fonte de N quando for formulado.

Campos reaproveitados de manure:

- grupo animal;
- tipo de manure;
- quantidade aplicada;
- unidade;
- teor de N, se conhecido;
- densidade quando necessario para converter quantidade;
- periodo da aplicacao, se usado em outros blocos.

Campos reaproveitados de vinhaca:

- volume aplicado;
- unidade;
- teor de N total da vinhaca, se conhecido.

Campo adicional para filter cake:

- quantidade de filter cake aplicada;
- unidade;
- teor de N, se conhecido.

## Conversoes e normalizacao

O motor deve normalizar todos os insumos para:

```text
kg N / ha
```

Para fertilizantes minerais:

```text
kgN = quantidadeAplicadaNormalizada * fracaoN
```

Para manure e filter cake:

```text
kgN = quantidadeAplicadaNormalizada * teorN
```

Para vinhaca:

```text
kgN = volumeVinhaca_m3Ha * nitrogenioTotalVinhaca_kgNM3
```

Para NH3 ja emitido:

```text
kgNComoNH3 = kgNH3 * (14 / 17)
```

Para NO2 final:

```text
kgNO2 = kgNOxN * (46 / 14)
```

## Passo a passo do calculo

1. Calcular o N mineral aplicado.
2. Calcular o N organico aplicado por manure, filter cake e vinhaca.
3. Somar N mineral e N organico:

```text
nitrogenioAplicadoTotal_kgNHa =
  nitrogenioMineral_kgNHa + nitrogenioOrganico_kgNHa
```

4. Calcular a amonia total dos tres blocos ja mapeados:

```text
amoniaTotal_kgNH3Ha =
  amoniaMineral_kgNH3Ha
  + amoniaManure_kgNH3Ha
  + amoniaVinhaca_kgNH3Ha
```

5. Converter amonia para nitrogenio volatilizado:

```text
nitrogenioVolatilizadoComoNH3N_kgNHa =
  amoniaTotal_kgNH3Ha * (14 / 17)
```

6. Subtrair esse N do N aplicado:

```text
nitrogenioBaseNO2_kgNHa =
  nitrogenioAplicadoTotal_kgNHa - nitrogenioVolatilizadoComoNH3N_kgNHa
```

7. Aplicar fator WFLDB:

```text
emissaoNOxN_kgNHa =
  nitrogenioBaseNO2_kgNHa * 0.012
```

8. Converter para NO2:

```text
emissaoNO2_kgHa =
  emissaoNOxN_kgNHa * (46 / 14)
```

## Formula final recomendada para o motor

```text
emissaoNO2_kgHa =
  (
    (nitrogenioMineral_kgNHa + nitrogenioOrganico_kgNHa)
    - (amoniaTotal_kgNH3Ha * (14 / 17))
  )
  * 0.012
  * (46 / 14)
```

## Pontos de atencao para o sistema

- Este bloco depende dos resultados de amonia mineral, amonia manure e amonia vinhaca.
- Se a amonia ainda nao tiver sido calculada, o NO2 nao deve ser considerado completo.
- O fator `0.012` esta em `kg NOx-N/kg N`, nao em `kg NO2/kg N`.
- A conversao `46 / 14` e obrigatoria para chegar em NO2.
- A conversao `14 / 17` e obrigatoria para transformar NH3 em NH3-N antes da subtracao.
- A linha de NO2 no LCI soma outro componente de queima (`G216`), fora do escopo deste documento.
- `Cattle slurry` entra no NO2 organico, mesmo que nao tenha entrado diretamente no AGRAMMON de amonia mapeado anteriormente.
- Para vinhaca, se o N direto (`I668`) estiver zerado, o calculo usa volume vezes teor de N total da vinhaca.
- Para reproduzir o bloco BR de vinhaca, o teor padrao de N total e `0.38 kg N/m3` quando o usuario nao informa valor.
- A linha de `filter cake` deve ser normalizada com cuidado no nosso motor; na planilha, a linha de N do `filter cake` tem formulas auxiliares diferentes das linhas vizinhas quando usa entradas diretas por hectare ou por producao.
- O bloco BR das linhas 48 a 54 foi priorizado sobre a aba WFLDB original, porque foi o escopo solicitado e e a formula conectada ao inventario BR neste ponto.

## Lacunas e validacoes pendentes

- Confirmar se o produto deve permitir entrada direta de `kg N/ha` para validar o calculo contra a planilha.
- Definir catalogo em portugues para `filter cake`.
- Validar se o fator `0.012` deve ficar fixo por metodologia WFLDB ou parametrizavel por versao do motor.
- Validar se o resultado negativo deve ser bloqueado caso a amonia convertida para N seja maior que o N aplicado total.
- Mapear separadamente o componente `G216` de NOx por queima antes de consolidar o NO2 total do LCI.
- Validar a linha de N do `filter cake` antes de permitir entrada direta avancada, para nao herdar uma formula auxiliar inconsistente.

## Perguntas recomendadas para o produto

```text
Houve aplicacao de fertilizante mineral?
Quais fertilizantes foram aplicados?
Houve aplicacao de manure/esterco/dejeto?
Quais tipos e quantidades?
Houve aplicacao de vinhaca?
Qual volume e teor de N?
Houve aplicacao de filter cake?
Qual quantidade e teor de N?
```

O usuario nao precisa responder perguntas sobre `NOx-N`, `NO2`, `14/17` ou `46/14`.
Essas conversoes devem ficar no motor de calculo.

## Verificacao e lacunas corrigidas

Durante a revisao deste documento, os seguintes pontos foram explicitados para evitar erro de implementacao:

- NO2 foi tratado como bloco separado de amonia;
- a dependencia dos tres resultados de NH3 foi documentada;
- a subtracao de NH3 foi escrita em base de N, usando `14 / 17`;
- a conversao final para NO2 foi escrita com `46 / 14`;
- manure no NO2 usa linhas de `N`, nao quantidade de manure nem TAN;
- `Cattle slurry` foi marcado como entrada do NO2 organico;
- `filter cake` foi incluido como fonte organica de N;
- vinhaca usa `I668` quando disponivel e fallback `D45 * D44` quando nao ha N direto;
- o componente de queima `G216` foi marcado como fora do escopo das linhas 48 a 54.
- a diferenca entre o bloco BR e a aba WFLDB original foi marcada para evitar uso dos fatores separados de manure no lugar da formula das linhas 48 a 54.
