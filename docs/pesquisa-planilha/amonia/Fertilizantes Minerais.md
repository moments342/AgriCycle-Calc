# Fertilizantes minerais - emissao de amonia

Este documento mapeia o calculo de emissao de amonia para fertilizantes minerais.
A regra de leitura usada aqui e importante:

- Quando o calculo tecnico aponta para um valor da coluna `I` do `Input Data`, a coluna `I` e o valor consolidado usado no calculo.
- O nome real do item deve ser lido na coluna `C` do `Input Data`.
- Em varias linhas de nitrogenio, a propria linha usada pelo calculo tem `C = %N`; nesse caso, o nome do fertilizante esta na linha imediatamente acima, tambem na coluna `C`.

## Formula geral

O calculo soma a emissao de cada grupo de fertilizante mineral nitrogenado.

```text
emissaoDoGrupo_gNH3 = nitrogenioAplicado_kgN * fatorEmissao_gNH3PorKgN

emissaoMineral_kgNH3 = soma(emissaoDoGrupo_gNH3) / 1000
```

Observacao: a divisao por `1000` converte `g NH3` para `kg NH3`. Ela nao converte para toneladas.

## Variaveis principais

### Nitrogenio aplicado

Para cada grupo, o valor de nitrogenio aplicado vem do `Input Data` na coluna `I`.
Esse valor representa o total consolidado em `kg-N` para aquele fertilizante ou subgrupo.

A coluna `I` segue esta logica geral:

```text
se o valor calculado automaticamente existir:
  usar valor automatico
senao, se houver valor direto informado:
  usar valor direto
senao:
  usar valor por kg de producao multiplicado pela producao de referencia
```

Na pratica, para este calculo, o caminho principal e:

```text
Primary Data -> Data processing -> Input Data coluna I -> calculo de amonia
```

### Fator de emissao

O fator de emissao e escolhido por:

- grupo de fertilizante;
- condicao climatica da regiao;
- pH do solo.

O pH separa dois casos:

```text
pH maior que 7 = High
pH ate 7 = Normal
```

A condicao climatica vem da unidade territorial selecionada.
As condicoes usadas no fator sao:

- Cool;
- Temperate;
- Warm.

## Inputs necessarios para o usuario

Para a interface do sistema, o usuario nao deve preencher a estrutura tecnica da planilha.
Ele deve informar aplicacoes de fertilizantes minerais.

Para cada aplicacao, os campos recomendados sao:

- fertilizante aplicado;
- quantidade aplicada;
- unidade da quantidade;
- densidade em `kg/m3`, somente quando a unidade for volumetrica, como `L/ha`;
- composicao `N-P2O5-K2O`, quando o fertilizante for formulado;
- fonte de nitrogenio, quando o fertilizante formulado exigir essa classificacao;
- tempo de beneficio ou periodo de alocacao, quando uma aplicacao valer para mais de um ciclo.

Campos de contexto necessarios:

- localizacao ou unidade territorial, para descobrir a condicao climatica;
- pH do solo, se o usuario tiver essa informacao;
- caso o pH nao seja informado, o sistema pode usar o valor regional padrao, se existir.

## Conversao da aplicacao para kg de nitrogenio

A planilha primeiro transforma a aplicacao agricola em fluxo convertido.

Para fertilizantes:

```text
se unidade = kg/ha:
  fluxoConvertido = quantidadeAplicada

se unidade = L/ha:
  fluxoConvertido = quantidadeAplicada * densidade / 1000
```

Depois, o nitrogenio e obtido de duas formas principais:

```text
fertilizante simples:
  nitrogenioAplicado = fluxoConvertido * fracaoDeN

fertilizante formulado NK, NP ou NPK:
  nitrogenioAplicado = fluxoConvertido * fracaoDeN
  e a fonte de nitrogenio define em qual categoria esse N sera contabilizado
```

A composicao `N-P2O5-K2O` e lida como porcentagem de nutrientes do produto.
Exemplo conceitual: uma composicao `20-05-20` indica 20% de N.

## Mapeamento dos grupos do calculo

A tabela abaixo usa a regra correta: o calculo puxa a coluna `I`, mas o nome agricola vem da coluna `C` do `Input Data`, geralmente na linha pai acima do campo `%N`.

| Grupo usado no calculo | Valores consolidados usados | Nome real no Input Data | Campo calculado |
| --- | --- | --- | --- |
| Ammonium nitrate (AN) | `I153` | Ammonium Nitrate (AN) | `%N` |
| Ammonium nitrate (AN) | `I247` | Magnesium Ammonium Nitrate | `%N` |
| Ammonium Phosphate (AP) | `I164` | Ammonium Phosphate (AP) | `%N` |
| Ammonium Phosphate (AP) | `I225` | Di-Ammonium Phosphate (DAP) | `%N` |
| Ammonium Phosphate (AP) | `I267` | Mono-Ammonium Phosphate (MAP) | `%N` |
| Ammonium sulphate (AS) | `I175` | Ammonium Sulphate (AS) | `%N` |
| Anhydrous Ammonia | `I185` | Anhydrous Ammonia | `%N` |
| Anhydrous Ammonia | `I195` | Aqua-Ammonia | `%N` |
| Calcium ammonium nitrate (CAN) | `I205` | Calcium Ammonium Nitrate (CAN) | `%N` |
| N solutions | `I279` | N Solutions | `%N` |
| N solutions | `I289` | Nitric Acid | `%N` |
| N solutions | `I215` | Calcium Nitrate | `%N` |
| N solutions | `I353` | Potassium Nitrate | `%N` |
| NK fertilizer | `I299` | NK fertilizer | `%N` |
| NK fertilizer | `I353` | Potassium Nitrate | `%N` |
| NP fertilizer | `I310` | NP fertilizer | `%N` |
| NPK fertilizer | `I321` | NPK fertilizer | `%N` |
| Other straight compounds | `I446` | Other straight N compounds | `%N` |
| Urea | `I416` | Urea | `%N` |
| Urea | `I436` | Urea Ammonium Sulphate (UAS) | `%N` |
| Urea | `I426` | Urea Ammonium Nitrate (UAN) | `%N` |

## Fatores de emissao

O fator usado tem unidade:

```text
g NH3 / kg N aplicado
```

Tabela de fatores por grupo, clima e pH:

| Grupo | Cool Normal | Cool High | Temperate Normal | Temperate High | Warm Normal | Warm High |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Anhydrous Ammonia | 19 | 35 | 20 | 36 | 25 | 46 |
| Ammonium nitrate (AN) | 15 | 32 | 16 | 33 | 20 | 41 |
| Ammonium Phosphate (AP) | 50 | 91 | 51 | 94 | 64 | 117 |
| Ammonium sulphate (AS) | 90 | 165 | 92 | 170 | 115 | 212 |
| Calcium ammonium nitrate (CAN) | 8 | 17 | 8 | 17 | 10 | 21 |
| NK fertilizer | 15 | 32 | 22 | 33 | 20 | 41 |
| NPK fertilizer | 50 | 91 | 67 | 94 | 64 | 117 |
| NP fertilizer | 50 | 91 | 67 | 94 | 64 | 117 |
| N solutions | 98 | 95 | 100 | 97 | 126 | 122 |
| Other straight compounds | 10 | 19 | 14 | 20 | 13 | 25 |
| Urea | 155 | 164 | 159 | 168 | 198 | 210 |

## Passo a passo do calculo

1. Identificar todas as aplicacoes de fertilizantes minerais do usuario.
2. Converter a dose aplicada para `kg/ha` quando necessario.
3. Calcular o nitrogenio aplicado em `kg-N`.
4. Classificar o nitrogenio no grupo correto de fertilizante.
5. Buscar o fator de emissao pelo grupo, condicao climatica e pH.
6. Calcular a emissao do grupo:

```text
emissaoGrupo_gNH3 = kgNDoGrupo * fator_gNH3PorKgN
```

7. Somar todos os grupos.
8. Converter o resultado final para `kg NH3`:

```text
emissaoMineral_kgNH3 = somaGrupos_gNH3 / 1000
```

## Pontos de atencao para o sistema

- A tela do usuario deve pedir aplicacoes de fertilizante, nao linhas da planilha.
- O sistema deve esconder nomes internos como `Input Data`, `BR Calc` e referencias de celula.
- A coluna `I` deve ser entendida como valor consolidado, nao como nome do dado.
- Para descobrir o nome real, olhar a coluna `C` do `Input Data`.
- Quando a linha usada for `%N`, olhar a linha pai imediatamente acima para identificar o fertilizante.
- `Potassium Nitrate` aparece em mais de um agrupamento tecnico; isso precisa ser tratado com cuidado para nao duplicar nitrogenio em uma implementacao propria.
- Para fertilizantes liquidos, densidade e obrigatoria quando a unidade for volumetrica e nao houver base confiavel de densidade no catalogo.
- Para fertilizantes formulados, a composicao `N-P2O5-K2O` e a fonte de N sao essenciais para classificar corretamente o nitrogenio.

## Forma recomendada para o produto

No produto final, o usuario deveria preencher algo como:

```text
Aplicacao de fertilizante mineral
- Fertilizante: Urea
- Quantidade aplicada: 120
- Unidade: kg/ha
- Data ou periodo da aplicacao
- Talhao/fazenda
- pH do solo, se disponivel
```

Para fertilizante formulado:

```text
Aplicacao de fertilizante mineral
- Fertilizante: NPK fertilizer
- Quantidade aplicada: 300
- Unidade: kg/ha
- Composicao: 20-05-20
- Fonte de N: Urea
```

Para fertilizante liquido:

```text
Aplicacao de fertilizante mineral
- Fertilizante: UAN
- Quantidade aplicada: 150
- Unidade: L/ha
- Densidade: informar em kg/m3
- Composicao ou teor de N, se necessario
```

A partir disso, o motor calcula internamente os grupos e fatores sem expor a planilha ao usuario.