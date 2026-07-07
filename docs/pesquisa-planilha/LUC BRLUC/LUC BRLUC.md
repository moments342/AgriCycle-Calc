# LUC BRLUC - emissao de CO2 por mudanca de uso da terra

Este documento mapeia o bloco `LUC - BRLUC`, localizado nas linhas 224 a 227 da aba `BR - Calc`.

O objetivo deste bloco e registrar a emissao de `Carbon dioxide, land transformation` associada a mudanca de uso da terra. Diferente dos blocos anteriores, este bloco nao calcula internamente o valor: ele recebe um resultado externo do BRLUC.

## Regra de leitura usada

- Celulas `#f2f2f2`: inputs diretos do usuario ou sobrescritas manuais.
- Celulas `#d8d8d8`: constantes, valores calculados ou valores puxados de outras partes da planilha.
- Celulas `#bfbfbf`: totais tecnicos ou resultados intermediarios/finais.
- Quando a formula puxa `Input Data!I`, a coluna `I` e o valor consolidado usado e a coluna `C` traz o nome real do item quando existir.
- Nunca copiar valor por proximidade visual; usar apenas as referencias exatas das formulas ativas.

## Bloco na BR - Calc

Cabecalhos rastreados:

```text
BR - Calc!B224 = LUC - BRLUC
BR - Calc!B226 = Emissions to atmosphere
BR - Calc!B227 = Carbon dioxide, land transformation
BR - Calc!E227 = tCO2ha-1yr-1
```

Input direto:

| Celula | Cor | Descricao | Unidade |
| --- | --- | --- | --- |
| `D227` | `#f2f2f2` | Resultado externo de emissao por mudanca de uso da terra | `tCO2/ha/ano` |

Ponto importante:

```text
BR - Calc!D227 nao possui formula, comentario ou validacao na planilha.
```

Portanto, este bloco nao deve ser implementado como uma formula interna derivada de outros campos da `BR - Calc`. O motor futuro precisa tratar `D227` como input informado pelo usuario ou importado de uma fonte tecnica aprovada.

## Origem tecnica do valor

A orientacao interna da planilha indica que o valor deve vir do BRLUC.

Resumo da orientacao rastreada:

```text
Usar a ferramenta BRLUC para estimar a taxa de emissao por mudanca de uso da terra.
Selecionar periodo, variavel "emission rate", produto agricola e geografia.
Usar o valor apresentado em tCO2 ha-1 yr-1.
Inserir esse resultado no campo Carbon dioxide, land transformation da BR - Calc.
```

Referencias internas encontradas:

```text
Guidance!D426 = Land Use Change using BRLUC
Guidance!E442 = instrucoes de uso do BRLUC
Guidance!E519 = inserir o resultado do BRLUC no campo Carbon dioxide, land transformation
Methodologies!C77 = BRLUC - method for estimating land use change and CO2 emissions associated to agriculture in Brazil
```

## Saida usada no LCI

O LCI usa diretamente o input `D227`:

| Saida | Formula | Interpretacao |
| --- | --- | --- |
| `BR - LCI!D801` | `='BR - Calc'!D227*1000` | Converte `tCO2/ha/ano` para `kg CO2/ha/ano` |
| `BR - LCI!E801` | `=D801/$D$14` | Converte para unidade de produto usando `BR - LCI!D14` |

Contexto rastreado:

```text
BR - LCI!C801 = Carbon dioxide - CO2 due LUC
BR - LCI!D14 = 'Input Data'!I14
```

## Formula de dominio

Formula ativa do bloco:

```text
co2_luc_kg_ha_ano = co2_luc_t_ha_ano * 1000
co2_luc_por_produto = co2_luc_kg_ha_ano / quantidade_produto
```

Onde:

```text
co2_luc_t_ha_ano = valor informado em BR - Calc!D227
quantidade_produto = BR - LCI!D14 = Input Data!I14
```

## Inputs recomendados para o usuario

Fluxo recomendado:

```text
Houve inclusao de emissoes diretas de CO2 por mudanca de uso da terra?
Qual fonte sera usada para o valor de LUC?
Se a fonte for BRLUC, qual periodo foi usado?
Qual produto agricola foi selecionado?
Qual municipio, estado ou geografia foi selecionado?
Qual taxa de emissao foi obtida em tCO2/ha/ano?
```

Campo principal para o P0.3:

| Campo de dominio | Unidade | Obrigatorio? | Observacao |
| --- | --- | --- | --- |
| `emissaoLucTco2HaAno` | `tCO2/ha/ano` | Nao, depende do caso | Equivale ao valor de `BR - Calc!D227` |

## Pontos de atencao e lacunas

- Este bloco nao calcula o resultado do BRLUC; ele apenas recebe o valor.
- Se `D227` ficar vazio, `BR - LCI!D801` resulta em zero na planilha.
- `BR - LCI!E801` pode gerar erro se `BR - LCI!D14` estiver vazio ou igual a zero.
- A orientacao da planilha tambem menciona uso de LUC para `Delta CMineral LU`, mas isso pertence ao bloco de N2O direto e nao a este bloco curto de `LUC - BRLUC`.
- Para o sistema futuro, guardar apenas o numero nao basta: tambem deve haver auditoria da fonte, periodo, produto e geografia usados para obter a taxa.
- Nao ha tabela interna, fator padrao ou formula de busca que gere `D227` automaticamente.

## Verificacao programatica

- Titulo do bloco conferido em: `BR - Calc!B224`.
- Campo de emissao conferido em: `BR - Calc!D227`.
- Unidade conferida em: `BR - Calc!E227`.
- Saida LCI conferida em: `BR - LCI!D801`.
- Formula por produto conferida em: `BR - LCI!E801`.
- Nenhuma formula ativa foi encontrada em `BR - Calc!D227`.
