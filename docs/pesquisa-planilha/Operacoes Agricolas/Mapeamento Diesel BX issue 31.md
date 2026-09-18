# Diesel (BX): componentes calculados e projeção legada

Rastreamento em 18/09/2026 do arquivo `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. As fórmulas foram lidas do XLSX original, incluindo a expansão das fórmulas compartilhadas. O arquivo não foi alterado nem recalculado; valores em cache não são evidência de cálculo novo.

## Evidência e alcance

| Localização exata | Evidência | Consequência |
| --- | --- | --- |
| `' Input Data'!C923` | `Vehicle fuels, L` | O bloco de combustível é volumétrico. |
| `' Input Data'!C926` e `D924` | `Diesel (BX)` e `%Biodiesel` | BX identifica a mistura; a fração distingue os componentes. |
| `' Input Data'!F926` | Soma diesel Tier 2 em `Data processing!AF6:AF338` dividida por 0,85 e biodiesel em `AG6:AG338` dividido por 0,88, mais o combustível avulso da linha 61 com as mesmas conversões | Recupera litros por hectare dos componentes já alocados. Tier 3 fica fora dessa soma. |
| `' Input Data'!I926` | `=IF(F926<>0,F926,IF(G926<>"",G926,H926*$I$14))` | Mantém o total volumétrico processado ou o informado. |
| `Vehicle_Fuel_emissions!B2` | No resumo: `I926*(1-D926)*0.85`; no detalhado, usa AF processado | Massa de diesel em kg/ha. |
| `Vehicle_Fuel_emissions!B4` | No resumo: `I926*D926*0.88`; no detalhado, usa AG processado | Massa de biodiesel em kg/ha. |
| `Vehicle_Fuel_emissions!C8:C13` | C8 identifica BX; C9 usa diesel para CO₂ fóssil; C10 usa biodiesel para CO₂ biogênico; C13 compõe N₂O com fatores distintos | Os poluentes preservam a origem fóssil/biogênica e o combustível. |
| `Lista_eqps!A25:C47` | Fatores em g de poluente/kg de diesel ou biodiesel | Conversão para kg de poluente divide por 1.000; reutilizar o catálogo existente. |
| `Agri_Op_emissions!C8:C9` e `C27` | Consumos filtrados por Tier 3, operação e grupo; emissão usa massa × fator/1.000 | Tier 3 permanece rastreável por operação, separado de Tier 2. |
| `Data processing!AF61:AG61` | Fator de Allocation multiplicado por `Allocation!D6 / 'Primary Data'!F64` | Alocação de carga e ajuste temporal pertencem ao consumo, antes das emissões. |
| `BR - LCI!C785:C787` e `D787` | Cabeçalho `Vehicle fuels, kg`; linha `Diesel (BX)`; `D787=' Input Data'!I926` | Existe divergência entre a unidade do precedente (L) e a unidade declarada no destino (kg). Não há conversão nessa ligação. |

## Contrato da integração

A decomposição BX → diesel e biodiesel e os fatores de emissão são comprovados pelas fórmulas. O sistema mantém os dois consumos canônicos como entradas da tecnosfera em kg e cada poluente como saída para o ar em kg, com origem e Tier explícitos. Esses fluxos não são somados aos de outros motores.

A projeção legada para `BR - LCI!D787` **não é validada**. Somar as massas de diesel e biodiesel e chamar essa soma de I926 alteraria o contrato volumétrico observado. Copiar litros e declarar kg reproduziria a inconsistência. A prévia deve manter `MAPEAMENTO_DIESEL_BX_PENDENTE` enquanto faltar uma decisão metodológica respaldada sobre a unidade do destino. A funcionalidade calculada não resolve esse bloqueio e não autoriza declarar aceite integral da issue.

Biomethane, Ethanol, Gasoline, Methane e Others não possuem entradas/fatores implementados por este motor. Nenhum desses combustíveis é convertido ou tratado como diesel por semelhança de rótulo.

## Oráculos de integração

Valores esperados definidos antes da implementação do fluxo do Ciclo, com os fatores do catálogo conferidos nas células acima:

| Cenário | Resultado esperado |
| --- | --- |
| Resumo 100 L/ha, fração de biodiesel 0,1, 2 ha e 6 t de produto | Diesel 76,5 kg/ha e 153 kg no Ciclo; biodiesel 8,8 kg/ha e 17,6 kg no Ciclo; CO₂ fóssil 238,68 kg/ha; CO₂ biogênico 24,31 kg/ha. |
| 100 kg/ha, fração 0,1, fator manual 0,5 | Diesel 45 kg/ha; biodiesel 5 kg/ha. Não aplicar densidade. |
| 20 L/h, rendimento 2 ha/h, fração 0 | Diesel 8,5 kg/ha. |
| 20 L/h, rendimento 2 t/h, produtividade 3 t/ha, fração 0 | Diesel 25,5 kg/ha. |
| Sistema 1 ano; culturas Donate, Neutral e Receive com área 1 e 100 dias cada; operação Receive de 2 anos e 100 L/ha sem biodiesel | Carga 0,273972602740; fator Receive 0,726027397260; fator com ajuste temporal 0,363013698630; diesel 30,856164383550 kg/ha. |

O último cenário preserva as doze casas do contrato existente; a exibição com seis casas não modifica o cálculo. A alocação de carga não substitui nem modifica a ocupação territorial.
