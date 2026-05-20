# Vinhaca - emissao de amonia

Este documento mapeia o calculo de emissao de amonia por aplicacao de vinhaca ao solo.
A regra de leitura usada aqui segue o mesmo padrao dos documentos anteriores:

- Quando o calculo tecnico aponta para um valor da coluna `I` do `Input Data`, a coluna `I` e o valor consolidado usado no calculo.
- O nome real do item deve ser lido na coluna `C` do `Input Data`.
- Neste calculo, o valor puxado da coluna `I` representa volume consolidado de vinhaca aplicado, em `m3/ha`.
- O nitrogenio total da vinhaca entra depois como concentracao em `kg N/m3`.

## Formula geral

A formula do bloco de vinhaca e:

```text
emissaoVinhaca_kgNH3Ha =
  volumeVinhaca_m3Ha
  * nitrogenioTotalVinhaca_kgNM3
  * fracaoTAN
  * fatorEmissaoTAN
  * (17 / 14)
```

Onde:

```text
volumeVinhaca_m3Ha = volume de vinhaca aplicado por hectare
nitrogenioTotalVinhaca_kgNM3 = concentracao de N total na vinhaca
fracaoTAN = fracao do N total que esta como TAN
fatorEmissaoTAN = fracao do TAN emitida como NH3-N
17 / 14 = conversao de NH3-N para NH3
```

O resultado final deste bloco sai em:

```text
kg NH3 / ha
```

Este resultado e a parte de vinhaca dentro da emissao total de amonia.
A soma geral de amonia usa:

```text
amoniaTotal = fertilizanteMineral + vinhaca + manure
```

## Variaveis principais

### Volume de vinhaca

O volume de vinhaca vem do `Input Data`, coluna `I`.
O nome real do item na coluna `C` e:

```text
Vinasse, m3
```

Esse valor representa o volume consolidado de vinhaca aplicado por hectare.

A coluna `I` segue esta logica geral:

```text
se o valor calculado automaticamente existir:
  usar valor automatico
senao, se houver valor direto informado:
  usar valor direto
senao:
  usar valor por kg de producao multiplicado pela producao de referencia
```

Na pratica, para este calculo, existem dois caminhos possiveis:

```text
Primary Data -> Data processing -> Input Data coluna I -> calculo de vinhaca
```

ou:

```text
Input Data direto -> coluna I -> calculo de vinhaca
```

### Nitrogenio total da vinhaca

O nitrogenio total da vinhaca e usado como concentracao:

```text
kg N / m3 de vinhaca
```

No bloco BR rastreado, o calculo usa:

```text
se o usuario informar um valor:
  usar valor informado
senao:
  usar 0.38 kg N/m3
```

### Fracao TAN

A fracao de TAN do N total e:

```text
0.5
```

Ou seja, 50% do nitrogenio total da vinhaca e tratado como TAN.

### Fator de emissao do TAN

O fator de emissao do TAN e:

```text
0.6
```

Ou seja, 60% do TAN e emitido como NH3-N.

### Conversao de NH3-N para NH3

A conversao final usa:

```text
17 / 14
```

Isso converte massa de nitrogenio em massa de amonia.

## Inputs necessarios para o usuario

Para a interface do sistema, o usuario nao deve preencher a estrutura tecnica da planilha.
Ele deve informar a aplicacao de vinhaca.

Campos recomendados:

- volume de vinhaca aplicado;
- unidade do volume;
- data ou periodo da aplicacao;
- talhao/fazenda onde a vinhaca foi aplicada;
- teor de nitrogenio total da vinhaca, se conhecido.

Campos que podem ter valor padrao:

- teor de nitrogenio total da vinhaca;
- fracao TAN;
- fator de emissao do TAN.

Campos que o sistema calcula internamente:

- TAN;
- NH3-N emitido;
- NH3 emitido;
- emissao por hectare;
- emissao total do talhao, se multiplicar pela area.

## Conversao da aplicacao para volume de vinhaca

O valor consolidado usado no calculo esta em:

```text
m3/ha
```

No produto, podemos aceitar unidades mais amigaveis, desde que o motor normalize tudo antes do calculo:

```text
m3/ha -> usar direto
L/ha -> dividir por 1000
mm/ha -> converter para m3/ha se a area estiver definida
```

Para reproduzir o comportamento rastreado, o motor deve chegar a:

```text
volumeVinhaca_m3Ha
```

## Mapeamento do calculo

A tabela abaixo usa a regra correta: o calculo puxa a coluna `I`, mas o nome agricola vem da coluna `C` do `Input Data`.

| Variavel do calculo | Valor consolidado usado | Nome real no Input Data | Unidade |
| --- | --- | --- | --- |
| Volume de vinhaca | `I667` | Vinasse, m3 | `m3/ha` |

## Parametros usados

Tabela dos parametros rastreados:

| Parametro | Valor usado | Unidade | Observacao |
| --- | ---: | --- | --- |
| Nitrogenio total da vinhaca | 0.38 | `kg N/m3` | Default usado pelo bloco BR quando o usuario nao informa valor |
| Fracao TAN | 0.5 | fracao | 50% do N total |
| Fator de emissao do TAN | 0.6 | fracao | 60% do TAN |
| Conversao NH3-N para NH3 | 17 / 14 | fator | Converte massa de N para massa de NH3 |

## Passo a passo do calculo

1. Identificar a aplicacao de vinhaca do usuario.
2. Converter o volume para `m3/ha`.
3. Identificar o teor de nitrogenio total da vinhaca.
4. Se o usuario nao informou o teor de N, usar o valor padrao.
5. Calcular o N total aplicado:

```text
nitrogenioTotalAplicado_kgNHa =
  volumeVinhaca_m3Ha * nitrogenioTotalVinhaca_kgNM3
```

6. Calcular o TAN:

```text
TAN_kgNHa = nitrogenioTotalAplicado_kgNHa * 0.5
```

7. Calcular a emissao como NH3-N:

```text
emissaoNH3N_kgNHa = TAN_kgNHa * 0.6
```

8. Converter para NH3:

```text
emissaoVinhaca_kgNH3Ha = emissaoNH3N_kgNHa * (17 / 14)
```

Formula compacta:

```text
emissaoVinhaca_kgNH3Ha =
  volumeVinhaca_m3Ha * nitrogenioTotalVinhaca_kgNM3 * 0.5 * 0.6 * (17 / 14)
```

## Pontos de atencao para o sistema

- A tela do usuario deve pedir aplicacao de vinhaca, nao linhas da planilha.
- O sistema deve esconder nomes internos como `Input Data`, `BR Calc` e referencias de celula.
- A coluna `I` deve ser entendida como valor consolidado, nao como nome do dado.
- Para descobrir o nome real, olhar a coluna `C` do `Input Data`.
- Neste bloco, o valor puxado da coluna `I` e volume de vinhaca, nao kg de N.
- O teor de N total da vinhaca e um input opcional no bloco BR: se ficar vazio, o calculo usa default.
- O default rastreado no bloco BR e `0.38 kg N/m3`.
- A tabela de metodologia tambem cita `0.27 g/L`, que e equivalente a `0.27 kg/m3`; isso precisa ser validado antes de decidir o valor padrao definitivo do produto.
- O bloco Nemecek original da planilha usa diretamente `0.27`, enquanto o bloco BR usa `0.38` quando o usuario nao informa valor.
- Para reproduzir o resultado do bloco BR, usar `0.38` como default.
- Para reproduzir estritamente o bloco Nemecek original, usar `0.27`.
- O resultado deste bloco e `kg NH3/ha`; se o produto precisar de emissao total do talhao, deve multiplicar pela area do talhao.

## Forma recomendada para o produto

No produto final, o usuario deveria preencher algo como:

```text
Aplicacao de vinhaca
- Volume aplicado: 120
- Unidade: m3/ha
- Data ou periodo da aplicacao
- Talhao/fazenda
- Teor de N total da vinhaca: opcional
```

Se o teor de N total nao for informado:

```text
usar valor padrao do motor
```

Para auditoria, o resultado pode mostrar:

```text
Volume de vinhaca aplicado: 120 m3/ha
N total usado: 0.38 kg N/m3
Fracao TAN: 0.5
Fator de emissao TAN: 0.6
Emissao: resultado em kg NH3/ha
```

A partir disso, o motor calcula internamente N total, TAN, NH3-N e NH3 final sem expor a planilha ao usuario.