# NOx de biomassa permanece distinto de NO2

Complementado pela [decisão da issue #42, ADR 0026](./0026-composicoes-legadas-exigem-bases-explicitas.md): massa NOx da queima na base NO, normalização territorial e reconciliação separada da soma literal. A identidade e os fluxos canônicos deste ADR permanecem preservados.

A planilha completa `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, auditada com SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`, possui duas semanticas diferentes. Em `BR - Calc!D54`, o fator esta expresso como `NOx-N` e o calculo aplica `46/14` para produzir massa de NO2. Em `BR - Calc!G216`, a queima de biomassa produz um fluxo rotulado explicitamente como `NOx`, sem essa conversao final.

O `BR - LCI!D798`, rotulado `Nitrogen Oxides - NO2`, soma explicitamente `BR - Calc!D54 + BR - Calc!G216`. O catalogo preserva NO2 e NOx de biomassa como Contribuicoes de resultado distintas e representa a linha final como uma composicao versionada que mantem a origem e a especie de cada parcela, nunca como alias que renomeia NOx para NO2. A formula da fonte esta verificada; o mapeamento de execucao somente se torna validado junto com um teste de regressao que proteja essa composicao exata.
