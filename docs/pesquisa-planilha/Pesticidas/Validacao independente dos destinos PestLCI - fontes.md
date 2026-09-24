# Validação independente dos destinos PestLCI — fontes

Consulta de 24/09/2026. Escopo restrito ao vínculo entre fatores regionais e destinos ambientais nas fórmulas legadas de `BR - LCI`. Nenhuma fórmula, produção ou workbook foi alterado.

## Resultado

A suspeita estrutural é confirmada no arquivo local: os `PROCV` de `BR - LCI!D1339`, `D1510` e `D1157` resolvem, respectivamente, as colunas `M`, `N` e `O` da matriz iniciada em `BR - Calc!B`. Porém os cabeçalhos de destinos estão em `O`, `P` e `Q`.

| Saída e destino declarado | Fórmula local | Índice do `PROCV` | Coluna efetivamente lida | Cabeçalho local lido |
| --- | --- | ---: | --- | --- |
| `D1339`, solo agrícola | `VLOOKUP(...,'BR - Calc'!$B$950:$P$1114,12,FALSE)` | 12 | `M` | `Soil pH` |
| `D1510`, solo natural | `VLOOKUP(...,'BR - Calc'!$B$950:$P$1114,13,FALSE)` | 13 | `N` | `Corg` |
| `D1157`, água superficial | `VLOOKUP(...,'BR - Calc'!$B$950:$Q$1114,14,FALSE)` | 14 | `O` | `Solo agropecuário` |

Na mesma linha da fonte, `BR - Calc!O949:Q949` identifica `Solo agropecuário`, `Solo vegetação natural` e `Água`. Para o registro `WHOLE BRAZIL` (`B950`), os valores armazenados são `M950=4,897221866` (pH), `N950=41,970032` (Corg), `O950=0,3126066333`, `P950=0,6688206855` e `Q950=0,01857268118`. Os três últimos somam aproximadamente 1; pH e Corg não são frações de destino. O cache de `D1339`, `D1510` e `D1157` está em zero porque `BR - Calc!C5` permanece `[Select]`; isso não é um resultado científico.

Isso demonstra um desencontro de referências, mas não prova que a planilha contenha uma errata reconhecida. A hipótese operacional compatível com os cabeçalhos seria usar os destinos `O/P/Q` — índices `14/15/16` em um intervalo iniciado em `B` —, mas essa é uma inferência para teste, não uma correção aprovada nem uma instrução para editar o workbook.

## O que as fontes primárias sustentam

### Método e semântica dos campos

- **Melero, Gentil, Peña, Renaud-Gentié e Fantke, OLCA-Pest D3.3, V10, 2020**, pp. 7–8, Equações 1–2: o PestLCI trabalha com frações `kg emitido/kg aplicado` e exige balanço de massa. A distribuição inicial inclui ar, solo superficial de campo, folhas/cultura e superfícies fora do campo; a secundária inclui ar, solo, folhas, água subterrânea, superfícies fora do campo e degradação. [Documento D3.3][d33]
- **D3.3, p. 12, Equação 1.4**: as superfícies fora do campo são tratadas como uma fração de deriva; isso não transforma pH ou Corg em compartimentos ambientais. [Documento D3.3][d33]
- **D3.3, p. 46, Equação 45; p. 48, Equação 50**: a água superficial decorre de escoamento; pH e carbono orgânico entram no cálculo de `K_D` por `K_D = K_OC,pH × f_OC,1`. Portanto pH/Corg são parâmetros edáficos de destino/fate, não os rótulos de solo agrícola/natural/água usados na matriz de resultados. [Documento D3.3][d33]
- **Barizon et al., Embrapa, Documentos 132, 2021**, pp. 12–13 e 17: o modelo estima frações para ar, solo, água superficial/subterrânea e compartimentos vegetais; pH, textura e carbono orgânico são levantados como parâmetros de solo para o modelo. [Registro oficial da Embrapa][embrapa]

### Oracle publicado e cacheado independentemente

O artigo [**Nemecek et al. (2022), Tabela 3, p. 10**][nemecek] publica um exemplo de distribuição inicial para `Cereals (Pooideae) / Herbicide (post-emergence)`:

| Ar, baixa densidade populacional | Solo agrícola | Solo natural/floresta | Água superficial/rio | Cultura | Soma |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 0,100 | 0,671 | 0,00611 | 0,000211 | 0,222 | 1 |

O XLSX oficial de frações padrão da DTU contém o mesmo caso com mais precisão. Em `NoBufferRes!66` (`SC65`, `O66=Pooideae`, `P66=Hrb-post`):

| Célula | Fórmula/valor cacheado | Interpretação |
| --- | --- | --- |
| `R66` | `0,1` | `air, low population density` |
| `S66` | `=C66+E66*AgriSoil` → `0,6713153794` | `soil, agricultural` |
| `T66` | `=E66*NatSoil` → `0,00610594188` | `soil, natural/forest` |
| `U66` | `=E66*Water` → `0,00021054972` | `water, surface/river` |
| `V66` | `0,222368128` | `Crop` |
| `W66` | `SUM(R66:V66)` → `0,999999999` | balanço armazenado |

`NoBufferRes!R1:W1` traz os cabeçalhos acima, sem depender de interpretação de posição. `Params!A3:A5` e `B3:C5` registram os defaults usados na repartição fora do campo: `0,40` para solo agrícola, `0,58` para solo natural e `0,02` para água superficial. O workbook informa em `Info!B7` que `NoBufferRes` contém resultados/frações padrão sem faixa de proteção. [XLSX oficial de frações padrão da DTU][dtu]

O caso publicado e o cache DTU são um oracle de destino, não um oracle para as entradas brasileiras específicas do `ICVCalc`. Eles demonstram que os três fatores devem ser frações de compartimentos nomeados e que a soma precisa conservar a massa. Não autorizam substituir automaticamente os dados da planilha por `0,40/0,58/0,02`.

## Limites e encaminhamento

- A evidência confirma a coluna retornada e a incompatibilidade semântica; não localizei uma errata pública específica do `ICVCalc_jun2025_v1.1` que autorize corrigir os índices.
- O exemplo Nemecek/DTU é um cenário genérico sem faixa de proteção e não valida qualquer pesticida, cultura, região ou valor secundário brasileiro.
- A Embrapa documenta cenários brasileiros e o fluxo de resultados, mas a tabela publicada de moléculas (p. 18) não fornece uma fração universal para preencher `O/P/Q` do `ICVCalc`.
- O valor `M950=4,897221866` é pH e `N950=41,970032` é Corg; multiplicá-los como se fossem emissões ou fatores de destino não tem suporte nas fontes consultadas.
- A validação numérica específica do software deve usar os valores `O/P/Q` e um caso controlado, mantendo fórmulas literais como diagnóstico até a decisão de integração. Este documento não altera fórmula, workbook ou produção.

## Referências e rastreabilidade

- Workbook auditado: `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`; células `BR - LCI!D1339`, `D1510`, `D1157` e `BR - Calc!B949:Q950`.
- Fonte local DTU: `.scratch/issue32/fontes/olca-default-emissions-v1-0.xlsx`; abas/células `Info!A1:B9`, `NoBufferRes!R1:W66` e `Params!A3:C6`.
- Fonte local D3.3: `.scratch/issue32/fontes/olca-d3-3.pdf`/`.txt`; páginas impressas 7–8, 12, 46 e 48.
- Fonte local Embrapa: `.scratch/issue32/fontes/embrapa-2021-pestlci.pdf`/`.txt`; páginas impressas 12–13, 17 e 20–27.

[d33]: https://backend.orbit.dtu.dk/ws/portalfiles/portal/337036784/OLCA-Pest_D3-3_Public.pdf
[dtu]: https://backend.orbit.dtu.dk/ws/portalfiles/portal/337037590/OLCA-Pest_DefaultEmissions_V1-0.xlsx
[embrapa]: https://www.infoteca.cnptia.embrapa.br/infoteca/handle/doc/1134598
[nemecek]: https://doi.org/10.1007/s11367-022-02048-7
