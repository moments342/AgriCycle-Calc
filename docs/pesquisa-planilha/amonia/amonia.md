# Pesquisa da planilha - emissoes de amonia

Este documento consolida os tres componentes de emissao de amonia mapeados na planilha:

- fertilizantes minerais nitrogenados;
- manure/esterco/dejetos aplicados;
- vinhaca.

O objetivo e transformar a logica da planilha em regras agricolas claras, sem copiar a estrutura da planilha para o produto.
O motor futuro deve receber inputs de dominio agricola, normalizar unidades e calcular os resultados sem expor celulas, abas ou campos tecnicos ao usuario final.

## Regra de leitura da planilha

Convencao visual usada durante o rastreamento:

- celulas `#f2f2f2`: inputs diretos do usuario;
- celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.

Regra especifica para `Input Data`:

- quando uma formula puxa um valor da coluna `I`, a coluna `I` e o valor consolidado usado no calculo;
- o nome real do item deve ser procurado na coluna `C`;
- em alguns casos, a linha usada pela formula diz apenas `%N`, `N`, `P2O5` ou outro campo auxiliar; nesses casos, olhar a linha pai imediatamente acima para descobrir o nome real.

Essa regra foi decisiva para separar corretamente:

- fertilizante mineral: a coluna `I` representa `kg-N` consolidado por categoria;
- manure: a coluna `I` representa quantidade de manure aplicada, e o TAN e calculado depois;
- vinhaca: a coluna `I` representa volume consolidado de vinhaca em `m3/ha`.

## Resultado total de amonia no bloco BR

A saida de amonia no inventario BR soma tres componentes:

```text
amonia_total =
  amonia_fertilizante_mineral
  + amonia_vinhaca
  + amonia_manure
```

Formula rastreada:

```text
amonia_total = E24 + D46 + I40
```

Onde:

| Componente | Saida rastreada | Significado |
| --- | --- | --- |
| Fertilizantes minerais | `E24` | Emissao por fertilizantes minerais nitrogenados |
| Vinhaca | `D46` | Emissao por aplicacao de vinhaca |
| Manure | `I40` | Emissao por manure/esterco/dejetos aplicados |

No produto, esses tres blocos devem ser implementados separadamente e depois somados.

## 1. Fertilizantes minerais nitrogenados - EMEP/EEA 2019

### Formula geral

O calculo soma a emissao por grupo de fertilizante mineral nitrogenado:

```text
emissaoGrupo_gNH3 =
  nitrogenioAplicado_kgN * fatorEmissao_gNH3PorKgN

emissaoMineral_kgNH3 =
  soma(emissaoGrupo_gNH3) / 1000
```

A divisao por `1000` converte `g NH3` para `kg NH3`.
Ela nao converte para toneladas.

Como os dados do bloco BR estao normalizados para a base agricola da planilha, no motor devemos tratar o resultado como `kg NH3/ha` quando a entrada estiver em base por hectare.

### Variaveis principais

O nitrogenio aplicado por grupo vem do `Input Data`, coluna `I`.
Nesse bloco, os valores usados representam `kg-N` consolidados.

O fator de emissao depende de:

- grupo do fertilizante;
- condicao climatica;
- pH do solo.

Regra do pH:

```text
se pH > 7:
  usar fator High
senao:
  usar fator Normal
```

Condicoes climaticas usadas:

- Cool;
- Temperate;
- Warm.

### Inputs necessarios para o usuario

O usuario deve informar aplicacoes de fertilizantes, nao categorias tecnicas da planilha.

Campos recomendados:

- fertilizante aplicado;
- quantidade aplicada;
- unidade da quantidade;
- densidade em `kg/m3`, quando a unidade for volumetrica, como `L/ha`;
- composicao `N-P2O5-K2O`, quando o fertilizante for formulado;
- fonte de nitrogenio, quando o fertilizante formulado exigir essa classificacao;
- periodo/tempo de beneficio, quando a aplicacao valer para mais de um ciclo;
- localizacao ou unidade territorial, para resolver condicao climatica;
- pH do solo, se disponivel.

O sistema deve normalizar tudo para:

```text
kgNPorHaPorGrupoDeFator
```

### Conversao da aplicacao

Para fertilizantes:

```text
se unidade = kg/ha:
  fluxoConvertido = quantidadeAplicada

se unidade = L/ha:
  fluxoConvertido = quantidadeAplicada * densidade / 1000
```

Depois:

```text
fertilizante simples:
  nitrogenioAplicado = fluxoConvertido * fracaoDeN

fertilizante formulado NK, NP ou NPK:
  nitrogenioAplicado = fluxoConvertido * fracaoDeN
  fonteDeN define a categoria em que o N sera contabilizado
```

### Mapeamento dos grupos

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

### Fatores de emissao

Unidade:

```text
g NH3 / kg N aplicado
```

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

### Pontos de atencao

- `Potassium Nitrate` aparece em `N solutions` e tambem em `NK fertilizer`; o motor deve evitar dupla contagem.
- Para fertilizantes formulados, `N-P2O5-K2O` e fonte de N sao essenciais.
- Densidade e obrigatoria para fertilizante liquido quando nao houver densidade confiavel em catalogo.
- O usuario nao deve ver `EMEP/EEA`, `Tier 2` ou fatores `g NH3/kg N` no fluxo principal.

## 2. Manure/esterco/dejetos aplicados - AGRAMMON

### Formula geral

Formula do bloco AGRAMMON:

```text
emissaoManure_kgNH3Ha =
  soma(TAN_kgN * (er + c_app) * cx) * (17 / 14)
```

Onde:

```text
TAN = nitrogenio amoniacal total disponivel
er = taxa de emissao do tipo de manure
c_app = fator de correcao da aplicacao
cx = fator de correcao do sistema de aplicacao
17 / 14 = conversao de NH3-N para NH3
```

Resultado:

```text
kg NH3 / ha
```

### Diferenca importante em relacao aos fertilizantes minerais

Neste bloco, os valores puxados da coluna `I` do `Input Data` representam quantidade de manure aplicada.
Eles nao representam diretamente kg de N.

O TAN e calculado depois, usando coeficientes fixos por tipo de material.

### Inputs necessarios para o usuario

Campos recomendados:

- grupo animal: cattle, pigs ou poultry;
- tipo de manure aplicado;
- quantidade aplicada;
- unidade da quantidade;
- densidade em `kg/m3`, obrigatoria quando o manure for liquido;
- periodo ou mes da aplicacao, para derivar `c_season`;
- se nao derivarmos automaticamente, fator sazonal como percentual entre 0 e 100%.

Campos calculados internamente:

- TAN;
- er;
- c_app;
- cx;
- conversao de NH3-N para NH3.

### Conversao da aplicacao

Para um insumo que nao e pesticide:

```text
se unidade = kg/ha:
  quantidadeConvertida = quantidadeAplicada

se unidade = L/ha:
  quantidadeConvertida = quantidadeAplicada * densidade / 1000
```

No produto, podemos aceitar:

```text
kg/ha -> usar direto
t/ha -> multiplicar por 1000
L/ha -> exigir densidade e converter para kg/ha
m3/ha -> multiplicar pela densidade para obter kg/ha
```

### Mapeamento dos grupos

| Grupo animal | Tipo usado no calculo | Valores consolidados usados | Nome real no Input Data |
| --- | --- | --- | --- |
| Cattle | Liquid Manure | `I476` | Cattle liquid manure |
| Cattle | Low-excrement liquid manure | `I476` | Cattle liquid manure |
| Cattle | Staple manure | `I498` | Cattle staple manure |
| Cattle | Solid manure form loose housing | `I509` | Cattle manure form loose housing |
| Pigs | Liquid Manure | `I553` | Pig liquid manure |
| Pigs | Solid Manure | `I564` | Pig solid manure |
| Poultry | Broiler Manure | `I531 + I575` | Litter from broilers + Litter from pullets |
| Poultry | Laying hen manure | `I542` | Manure from laying hens |
| Poultry | Laying hen litter | `I520` | Litter from laying hens |
| Poultry | Dried poultry litter | `I531` | Litter from broilers |

### Coeficientes de TAN

| Grupo animal | Tipo usado no calculo | Coeficiente TAN | Unidade | Como calcula TAN |
| --- | --- | ---: | --- | --- |
| Cattle | Liquid Manure | 2.3 | kg N/m3 | `quantidade_kg * 2.3 / densidade` |
| Cattle | Low-excrement liquid manure | 3.2 | kg N/m3 | `quantidade_kg * 3.2 / densidade` |
| Cattle | Staple manure | 0.8 | kg N/t | `quantidade_kg * 0.8 / 1000` |
| Cattle | Solid manure form loose housing | 1.3 | kg N/t | `quantidade_kg * 1.3 / 1000` |
| Pigs | Liquid Manure | 4.2 | kg N/m3 | `quantidade_kg * 4.2 / densidade` |
| Pigs | Solid Manure | 2.3 | kg N/t | `quantidade_kg * 2.3 / 1000` |
| Poultry | Broiler Manure | 10.0 | kg N/t | `(I531 + I575) / 1000 * 10.0` |
| Poultry | Laying hen manure | 6.3 | kg N/t | `I542 / 1000 * 6.3` |
| Poultry | Laying hen litter | 7.0 | kg N/t | `I520 / 1000 * 7.0` |
| Poultry | Dried poultry litter | 9.0 | kg N/t | `I531 / 1000 * 9.0` |

### Taxas e fatores

| Grupo animal | Tipo usado no calculo | er usado | c_app | cx usado |
| --- | --- | ---: | ---: | --- |
| Cattle | Liquid Manure | 0.50 | -0.029 | `0.97 * 0.96 * c_season` |
| Cattle | Low-excrement liquid manure | 0.50 | -0.029 | `0.97 * 0.96 * c_season` |
| Cattle | Staple manure | 0.80 | 0 | `0.88 * c_season` |
| Cattle | Solid manure form loose housing | 0.80 | 0 | `0.88 * c_season` |
| Pigs | Liquid Manure | 0.35 | -0.029 | `0.97 * 0.96 * c_season` |
| Pigs | Solid Manure | 0.80 | 0 | `0.88 * c_season` |
| Poultry | Broiler Manure | 0.65 | 0 | `0.82 * c_season` |
| Poultry | Laying hen manure | 0.30 | 0 | `0.82 * c_season` |
| Poultry | Laying hen litter | 0.30 | 0 | `0.82 * c_season` |
| Poultry | Dried poultry litter | 0.30 | 0 | `0.82 * c_season` |

### Sobre `c_season`

`c_season` e input direto na planilha.
Ele e obrigatorio para o calculo sair diferente de zero quando ha manure aplicado.

No produto, nao devemos expor `c_season` como nome tecnico.
Melhores opcoes de pergunta:

```text
mes da aplicacao
periodo da aplicacao
percentual aplicado em periodo quente/verao
```

Depois o motor converte para o fator usado na formula.

### Pontos de atencao

- Densidade e obrigatoria para qualquer manure liquido.
- As celulas de densidade aparecem como apoio tecnico, mas a formula de TAN depende delas.
- `Cattle slurry` existe no `Input Data`, mas o bloco AGRAMMON rastreado usa `Cattle liquid manure`; validar antes de incluir no motor.
- `Broiler Manure` esta corrigido e usa `Litter from broilers + Litter from pullets`.
- As linhas de nutrientes abaixo dos manures, como `N` e `P2O5`, nao sao usadas diretamente neste calculo de amonia.

## 3. Vinhaca - Nemecek 2012 / bloco BR

### Formula geral

Formula do bloco BR:

```text
emissaoVinhaca_kgNH3Ha =
  volumeVinhaca_m3Ha
  * nitrogenioTotalVinhaca_kgNM3
  * fracaoTAN
  * fatorEmissaoTAN
  * (17 / 14)
```

Na formula rastreada:

```text
emissaoVinhaca_kgNH3Ha =
  volumeVinhaca_m3Ha * nitrogenioTotalVinhaca_kgNM3 * 0.5 * 0.6 * (17 / 14)
```

Resultado:

```text
kg NH3 / ha
```

### Variaveis principais

O volume de vinhaca vem de:

```text
Input Data coluna I
```

Nome real:

```text
Vinasse, m3
```

Mapeamento:

| Variavel | Valor consolidado usado | Nome real no Input Data | Unidade |
| --- | --- | --- | --- |
| Volume de vinhaca | `I667` | Vinasse, m3 | `m3/ha` |

### Parametros usados

| Parametro | Valor usado | Unidade | Observacao |
| --- | ---: | --- | --- |
| Nitrogenio total da vinhaca | 0.38 | `kg N/m3` | Default do bloco BR quando o usuario nao informa valor |
| Fracao TAN | 0.5 | fracao | 50% do N total |
| Fator de emissao do TAN | 0.6 | fracao | 60% do TAN |
| Conversao NH3-N para NH3 | 17 / 14 | fator | Converte massa de N para massa de NH3 |

### Inputs necessarios para o usuario

Campos recomendados:

- volume de vinhaca aplicado;
- unidade do volume;
- data ou periodo da aplicacao;
- talhao/fazenda;
- teor de nitrogenio total da vinhaca, se conhecido.

Unidades aceitas pelo produto:

```text
m3/ha -> usar direto
L/ha -> dividir por 1000
mm de lamina -> multiplicar por 10 para obter m3/ha
```

### Ponto critico sobre o default de N

Ha uma divergencia dentro da propria planilha:

- o bloco BR usa `0.38 kg N/m3` quando o usuario nao informa N total;
- o bloco Nemecek original e a tabela metodologica citam `0.27 g/L`, equivalente a `0.27 kg/m3`.

Decisao para o motor:

```text
para reproduzir o bloco BR:
  usar 0.38 kg N/m3 como default

para reproduzir estritamente o bloco Nemecek original:
  usar 0.27 kg N/m3
```

Como estamos mapeando o bloco BR de amonia, o default documentado para P0.3 deve ser `0.38 kg N/m3`, com alerta de auditoria sobre a divergencia.

### Ponto critico sobre entrada via Primary Data

O catalogo lista vinhaca com unidade `m3/ha`.
Entretanto, a formula generica de conversao observada em `Primary Data` trata explicitamente `kg/ha` e `L/ha`.

Para o nosso motor, a recomendacao e nao copiar essa fragilidade.
Devemos aceitar volume de vinhaca no formulario e normalizar diretamente para `m3/ha`.

### Passo a passo

1. Identificar aplicacao de vinhaca.
2. Converter volume para `m3/ha`.
3. Identificar teor de N total da vinhaca.
4. Se o usuario nao informou N total, usar default do bloco BR.
5. Calcular N total aplicado:

```text
nitrogenioTotalAplicado_kgNHa =
  volumeVinhaca_m3Ha * nitrogenioTotalVinhaca_kgNM3
```

6. Calcular TAN:

```text
TAN_kgNHa = nitrogenioTotalAplicado_kgNHa * 0.5
```

7. Calcular emissao como NH3-N:

```text
emissaoNH3N_kgNHa = TAN_kgNHa * 0.6
```

8. Converter para NH3:

```text
emissaoVinhaca_kgNH3Ha = emissaoNH3N_kgNHa * (17 / 14)
```

## Perguntas recomendadas para o produto

### Fertilizante mineral

```text
Houve aplicacao de fertilizante mineral nitrogenado?
Qual fertilizante foi aplicado?
Qual quantidade foi aplicada?
Qual unidade?
Se for liquido, qual densidade?
Qual composicao N-P2O5-K2O ou teor de N?
Se for formulado, qual a fonte de N?
Qual o pH do solo?
```

### Manure/esterco/dejetos

```text
Houve aplicacao de esterco/dejeto?
Qual a origem animal?
Qual o tipo de dejeto?
Qual quantidade foi aplicada?
Qual unidade?
Se for liquido, qual densidade?
Qual mes ou periodo da aplicacao?
```

### Vinhaca

```text
Houve aplicacao de vinhaca?
Qual volume foi aplicado?
Qual unidade?
Qual talhao/fazenda recebeu a aplicacao?
Qual o teor de N total, se conhecido?
```

## Verificacao e lacunas corrigidas

Durante a revisao deste consolidado, os seguintes pontos foram corrigidos ou explicitados:

- vinhaca deixou de estar como pendente e foi integrada ao calculo total;
- a saida mineral foi descrita como `kg NH3` a partir de `g NH3`, sem chamar de tonelada;
- a regra `Input Data coluna I` + nome real na coluna `C` foi adicionada ao topo do documento;
- manure foi corrigido para deixar claro que `Input Data I` representa quantidade aplicada, nao TAN nem kg N direto;
- `Broiler Manure` foi atualizado para usar `I531 + I575`;
- densidade obrigatoria para manures liquidos ficou explicita;
- o default de N da vinhaca foi documentado como `0.38 kg N/m3` para o bloco BR;
- a divergencia com `0.27 kg N/m3` do Nemecek original foi marcada como ponto de auditoria;
- a fragilidade da entrada de vinhaca via `Primary Data` em `m3/ha` foi marcada para nao ser copiada no produto;
- `Potassium Nitrate` em duas categorias foi mantido como alerta para evitar dupla contagem.

## Lacunas que ainda exigem decisao de produto ou validacao tecnica

- Traduzir `c_season` para uma pergunta agricola simples e defensavel.
- Decidir se `Cattle slurry` deve entrar no mesmo grupo de `Cattle liquid manure`, apesar de nao aparecer diretamente na formula AGRAMMON rastreada.
- Decidir se o default oficial da vinhaca no motor sera o default BR `0.38` ou se havera parametrizacao por metodologia.
- Criar catalogos internos em portugues para fertilizantes, manures e vinhaca, sem expor nomes de planilha.
- Definir quando permitir modo avancado com entrada direta, util para validacao contra a planilha.
