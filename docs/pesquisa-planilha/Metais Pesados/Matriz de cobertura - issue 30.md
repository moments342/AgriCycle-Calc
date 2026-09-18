# Matriz de cobertura — issue 30

Leitura em 18/09/2026 do arquivo `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. Original preservado. O script [rastrear_planilha.py](scripts/rastrear_planilha.py) confere o hash antes/depois, extrai valores, comentários, fórmulas e referências sem salvar o XLSX. Artefatos brutos locais: `.scratch/issue30-fontes/planilha/`.

Nenhum dos **41 registros** de `BR - Calc` possui seis teores numéricos. Dos 17 minerais/corretivos, 15 não têm Hg e 10 não têm As. Os nove orgânicos e as quinze colheitas não têm As; cinco colheitas trazem `na` para Hg. Campos numéricos indicam presença na planilha, não validação independente da análise ou do método. `—` significa vazio; `na` foi preservado literalmente; zero não foi inferido de nenhum dos dois.

## Registros da planilha

Concentrações copiadas sem conversão; colunas originais Cd=C, Cu=D, Pb=F, Cr=H, Hg=I, As=J. A base precisa ser resolvida pela fonte, não pelo título da coluna.

| Grupo | Linha | Material | Cd | Cu | Pb | Cr | Hg | As | Fonte na linha |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| mineral/corretivo | 898 | Urea | 0.03 | 3.94 | 0.72 | 1.31 | — | — | — |
| mineral/corretivo | 899 | Ammonium nitrate (AN) | 0.03 | 4.78 | 1.29 | 2.73 | — | 2.71 | — |
| mineral/corretivo | 900 | Mono-Ammonium Phosphate (MAP) | 13.19 | 33.61 | 16.11 | 142.86 | — | 8.2 | — |
| mineral/corretivo | 901 | Ammonium sulphate (AS) | 0.05 | 4.0 | 1.1 | 1.99 | — | — | WFLDB |
| mineral/corretivo | 902 | Calcium ammonium nitrate (CAN) | 0.25 | 60.0 | 5.5 | 10.0 | — | — | WFLDB |
| mineral/corretivo | 903 | Di-Ammonium Phosphate (DAP) | — | — | — | — | — | 5.2 | — |
| mineral/corretivo | 904 | Magnesium ammonium nitrate | 0.43 | 56.52 | 4.35 | 6.09 | — | — | WFLDB |
| mineral/corretivo | 905 | Triple superphosphate (TSP) | 0.12 | 0.88 | 0.44 | 0.68 | — | 8.2 | — |
| mineral/corretivo | 906 | Single Superphosphate (SSP) | 3.39 | 26.78 | 87.32 | 30.98 | — | 2.3 | — |
| mineral/corretivo | 907 | Potassium chloride (KCl) | 0.05 | 4.36 | 4.8 | 1.74 | — | — | — |
| mineral/corretivo | 908 | Potassium sulphate | 0.1 | 4.0 | 6.6 | 4.0 | — | — | WFLDB |
| mineral/corretivo | 909 | Potassium nitrate | 6.17 | 16.89 | 2.51 | 84.35 | 0.22 | — | Agribalyse |
| mineral/corretivo | 910 | Hyperphosphate | 50.0 | 115.38 | 23.85 | 611.54 | — | — | WFLDB |
| mineral/corretivo | 911 | Limestone | — | 6.0 | — | 9.9 | — | — | — |
| mineral/corretivo | 912 | Lime | — | 6.0 | — | 9.9 | — | — | — |
| mineral/corretivo | 913 | Calcium and Magnesium Silicate | 4.47 | — | 49.92 | 1335.1 | 0.08 | 0.8 | — |
| mineral/corretivo | 914 | Gypsum | 0.8 | 10.0 | 9.9 | 9.9 | — | 10.7 | — |
| organico | 917 | Cattle liquid manure | 0.18 | 37.1 | 3.77 | 3.9 | 0.4 | — | — |
| organico | 918 | Cattle slurry | 0.16 | 19.1 | 2.92 | 2.1 | 0.6 | — | — |
| organico | 919 | Cattle staple manure | 0.17 | 23.9 | 3.77 | 3.9 | 0.4 | — | — |
| organico | 920 | Cattle manure form loose housing | 0.15 | 22.0 | 2.81 | 3.9 | 0.4 | — | — |
| organico | 921 | Pig liquid manure | 0.21 | 115.3 | 1.76 | 6.7 | 0.8 | — | — |
| organico | 922 | Pig solid manure | 0.21 | 115.3 | 1.76 | 6.7 | 0.8 | — | — |
| organico | 923 | Litter from broilers | 0.29 | 43.8 | 2.92 | 10.0 | 0.2 | — | — |
| organico | 924 | Litter from laying hens | 0.25 | 39.6 | 2.24 | 5.5 | 0.2 | — | — |
| organico | 925 | Litter from deep pits from laying hens | 0.25 | 39.6 | 2.24 | 5.5 | 0.2 | — | — |
| colheita | 929 | Grass/Hay | 0.13 | 8.6 | 1.2 | 1.09 | 0.15 | — | — |
| colheita | 930 | Maize grains | 0.03 | 2.5 | 0.3 | 0.32 | 0.0 | — | — |
| colheita | 931 | Maize silage | 0.1 | 5.0 | 1.61 | 0.7 | 0.01 | — | — |
| colheita | 932 | Wheat grains | 0.1 | 3.3 | 0.2 | 0.2 | 0.01 | — | — |
| colheita | 933 | Wheat straw | 0.2 | 2.5 | 0.6 | 0.7 | na | — | — |
| colheita | 934 | Barley grains | 0.03 | 4.3 | 0.2 | 0.1 | na | — | — |
| colheita | 935 | Barley straw | 0.1 | 4.8 | 0.6 | 1.2 | na | — | — |
| colheita | 936 | Rye straw | 0.1 | 3.2 | 0.4 | 0.5 | na | — | — |
| colheita | 937 | Potatoes | 0.04 | 6.45 | 0.55 | 0.57 | 0.09 | — | — |
| colheita | 938 | Rape seed | 1.6 | 3.3 | 5.25 | 0.5 | 0.1 | — | — |
| colheita | 939 | Faba beans | 0.04 | 6.0 | 0.87 | 0.69 | 0.0 | — | — |
| colheita | 940 | Soya beans | 0.06 | 15.1 | 0.08 | 0.52 | 0.0 | — | — |
| colheita | 941 | Protein peas | 0.09 | 10.0 | 0.16 | 0.32 | 0.01 | — | — |
| colheita | 942 | Sugar beets | 0.4 | 12.0 | 1.16 | 1.775 | 0.095 | — | — |
| colheita | 943 | Rice grains | 0.02 | 5.27 | 0.96 | 0.49 | na | — | — |

## Base e rastreabilidade

A aba ` Input Data` tem espaço inicial no nome. C154/C269/C406/C417 declaram metais por kg de produto/corretivo; C87 registra atualização de 2025 para produto comercial. `BR - Calc!D300` e `Guidance!E647` mantêm a lógica anterior de nutriente. Portanto nenhum valor mineral é convertido ou aprovado em bloco por inferência. `D301:D302` usam massa seca do esterco e `D307:D308` usam colheita seca, mas falta MS associada a cada aplicação original. Densidade é necessária apenas para converter massa/volume.

`Methodologies!N18/C108` cita WFLDB **3.0, julho/2015**. A versão3.5 consultada é comparação explicitamente posterior, não a versão literal da planilha. C89 cita Freiermuth/SALCA2006; N26 cita Agribalyse agricultura3.0/2020. C73/C111 citam COPAM166/2011 e CETESB256/2016. Consulte [metodologia e proveniência](Metodologia%20e%20proveniencia%20-%20issue%2030.md) para páginas/tabelas e distinções do solo fixo.

## Cobertura obtida fora da planilha

| Uso | Fonte primária | Cobertura | Base e limite |
| --- | --- | --- | --- |
| Mineral selecionado | CONTASOL2012, tabela49/p.117 | Seis valores numéricos para nitrato de amônio sem MgO | mg/kg produto; pseudototal; NPK tabela46/p.109 |
| Orgânico selecionado | CONTASOL2012, tabela101/p.142, terceiro grupo | Seis valores numéricos para esterco bovino | mg/kgMS; pseudototal; MS20% é hipótese dentro da classe EOM4SOIL15–25%, não medida |
| Colheita selecionada | Houba/Uittenbogaard IPE1994, registro556/p.19 | Seis medianas de grãos de trigo | MS; métodos interlaboratoriais; umidade85% transferida de SALCAtabela6/p.30 |
| Outros registros originais | Fontes incompletas por registro | Não validados por este cenário | Não preencher As/Hg desconhecidos nem replicar as composições selecionadas para outros produtos/culturas |

As fontes externas substituem **o vetor inteiro do material escolhido no cenário**, não remendam a linha incompleta da planilha. As notas [de insumos](Fontes%20de%20insumos%20-%20issue%2030.md) e [de colheita](Fontes%20de%20colheita%20-%20issue%2030.md) registram material, amostragem, páginas, bases, métodos e limitações analíticas. Veja o [cenário de referência](Cenario%20de%20referencia%20-%20issue%2030.md) para as hipóteses, cálculo e alcance do aceite.
