# Diesel BX projeta a massa dos componentes

## Evidência

O workbook `ICVCalc_jun2025_v1.1 (1).xlsx` declara litros em `' Input Data'!C923` e transporta `I926` diretamente para `BR - LCI!D787`, sob o cabeçalho kg de `C785`. Já `Vehicle_Fuel_emissions!B2/B4` contém as massas de diesel/biodiesel. O [rastreamento das células](../pesquisa-planilha/Operacoes%20Agricolas/Mapeamento%20Diesel%20BX%20issue%2031.md) registra arquivo, hash, fórmulas e oráculos.

A [Circular Técnica 32 da Embrapa](https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/1148618/1/Matsuura-ICVCalc-ferramenta-2022.pdf#page=32), pp. 31–33, separa Tier 2 e Tier 3 e explicita saídas de combustível em kg/ha. A [ANP, especificação de óleo diesel, Tabela 1, Nota 9](https://www.gov.br/anp/pt-br/assuntos/producao-de-derivados-de-petroleo-e-processamento-de-gas-natural/producao-de-derivados-de-petroleo-e-processamento-de-gas-natural/oleo-diesel) usa densidades ponderadas pelos teores da mistura; a tabela da página expressa esses teores em volume. A [pesquisa bibliográfica](../pesquisa-planilha/Operacoes%20Agricolas/Referencias%20Diesel%20BX.md) registra os limites dessa evidência. Não foi encontrada errata pública específica do workbook.

## Decisão

- Corrigir dimensionalmente a projeção do AgriCycle: `massaBX = massaDiesel + massaBiodiesel`, usando os componentes já convertidos e alocados pelo motor. O resultado é apresentado em kg/ha, kg no Ciclo e kg/kg de produto. Área e produtividade são as mesmas congeladas na adaptação.
- Manter `Input Data!I926 → BR - LCI!D787` como diagnóstico volumétrico. Para os dados do Ciclo, reconstruir o volume pela regra de origem: consumo informado no resumo, ou `dieselKgHa / 0,85 + biodieselKgHa / 0,88` no detalhe. Não apresentar essa reconstrução como leitura de um cache recalculado do XLSX. A unidade efetiva é L/ha; o rótulo de destino é kg/ha.
- Respeitar o escopo da fórmula: resumo ou somente Tier 2. Tier 3 permanece nas contribuições individuais. Quando todas as operações são Tier 3, a projeção BX é `NAO_APLICAVEL`, sem massa substituta igual a zero. Fator zero legitimamente calculado em Tier 2 continua sendo massa zero válida.
- A soma é uma projeção de leitura no Snapshot, com versão e UUIDs das origens. Não gerar uma terceira contribuição de combustível: as entradas canônicas continuam sendo diesel e biodiesel, preservando a ADR 0023. Poluentes e fatores de emissão permanecem inalterados.
- Preservar as densidades de compatibilidade 0,85 e 0,88 kg/L usadas pelo workbook. A pesquisa confirma a necessidade de conversão, não que esses valores sejam densidades normativas universais. Não substituir a fração informada por percentuais legais atuais.
- Preservar o contrato atual de entrada em kg/ha: o motor reparte a massa pela fração informada e não reaplica densidade. Essa fração sobre massa não equivale ao teor volumétrico comercial Bxx. A nova projeção soma os componentes existentes sem reinterpretar esse ramo. O volume reconstruído é diagnóstico segundo essas massas.
- Gerar o mapeamento somente para resultado válido. Resultado com alocação negativa ou falha de execução não recebe projeção validada. Novos Snapshots usam adaptador `ciclo-operacoes-agricolas-v2`, mapeamento `operacoes-agricolas-canonico-v2` e regra `diesel-bx-massa-v1`.
- Preservar Snapshots anteriores e seus bloqueios. Nova execução produz a projeção corrigida; não migrar histórico nem editar o XLSX original. A resolução desta pendência não habilita capacidades de publicação/exportação ainda ausentes no MVP.

## Exemplos independentes

| Entrada | Massa BX | Volume diagnóstico |
| --- | --- | --- |
| 100 L/ha; biodiesel 0,1; área 2 ha; produto 6 t | 85,3 kg/ha; 170,6 kg no Ciclo; 0,028433333333 kg/kg de produto | 100 L/ha |
| 100 L/ha; biodiesel 0,2; área 10 ha; produto 20 t | 85,6 kg/ha; 856 kg no Ciclo; 0,0428 kg/kg de produto | 100 L/ha |
| Tier 2: 100 kg/ha; fração 0,1; alocação 0,5; área 10 ha; produto 20 t, junto a Tier 3 de 100 L/ha | Subtotal BX: 50 kg/ha; 500 kg no Ciclo; 0,025 kg/kg de produto. Tier 3 excluído do subtotal. | 58,622994652406 L/ha |
| Tier 2: 100 L/ha sem biodiesel; alocação avançada com fator efetivo 0,363013698630 | 30,856164383550 kg/ha | 36,301369863000 L/ha |

As verificações atravessam os endpoints públicos de Documento, conclusão e prévia, e o percurso real de navegador. Os esperados são literais, não calculados pelos testes a partir da implementação.
