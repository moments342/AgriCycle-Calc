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
| `Guidance!E134`, STEP 10 | Orienta os níveis Tier 1/2/3, a apresentação das saídas de Tier 3 em kg/ha e a aplicação da alocação e do período às saídas | É a fonte da separação dos níveis; as massas numéricas de Tier 2 continuam vindo de `Vehicle_Fuel_emissions!B2/B4`. |
| `Data processing!AF61:AG61` | Fator de Allocation multiplicado por `Allocation!D6 / 'Primary Data'!F64` | Alocação de carga e ajuste temporal pertencem ao consumo, antes das emissões. |
| `BR - LCI!C785:C787` e `D787` | Cabeçalho `Vehicle fuels, kg`; linha `Diesel (BX)`; `D787=' Input Data'!I926` | Existe divergência entre a unidade do precedente (L) e a unidade declarada no destino (kg). Não há conversão nessa ligação. |

## Contrato da integração

A decomposição BX → diesel e biodiesel e os fatores de emissão são comprovados pelas fórmulas. O sistema mantém os dois consumos canônicos como entradas da tecnosfera em kg e cada poluente como saída para o ar em kg, com origem e Tier explícitos. Esses fluxos não são somados aos de outros motores.

A pendência foi resolvida pela [ADR 0027](../../adr/0027-diesel-bx-projeta-massa-dos-componentes.md), fundamentada na [pesquisa bibliográfica](Referencias%20Diesel%20BX.md). O AgriCycle projeta **massa BX = diesel kg + biodiesel kg já alocados**, conservando o vínculo volumétrico de I926/D787 como diagnóstico em L/ha. A massa corrigida tem identidade própria; não é chamada de I926 nem inserida como terceira contribuição canônica. O mapeamento registra versão, massas por hectare/por produto/no Ciclo e UUIDs das origens.

Para os dados novos do Ciclo, o volume diagnóstico é reconstruído pela regra da planilha: no resumo, o valor informado; no detalhe, diesel/0,85 + biodiesel/0,88, restrito a Tier 2. Não é leitura de um cache recalculado do workbook. Só Tier 3 implica `NAO_APLICAVEL` para esse subtotal. Resultados inválidos não recebem projeção validada. O bloqueio antigo continua nos Snapshots anteriores, que permanecem imutáveis; novos resultados válidos usam `VALIDADA_EM_MASSA`.

A divergência original é comprovada; a correção dimensional é uma decisão documentada do software, não uma errata atribuída à Embrapa. A Circular Técnica 32, pp. 31–33, confirma a separação dos níveis e saídas de combustível em kg/ha; a ANP e o DOE/NREL confirmam a convenção volumétrica da mistura BX. As constantes 0,85/0,88 permanecem as do workbook. O ramo já existente em kg/ha conserva sua fração sobre massa e não recebe densidade novamente; esse parâmetro não é reinterpretado como percentual volumétrico comercial.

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
