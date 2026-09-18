# Unidades e período das composições - issue #42

Pesquisa documental de 17/09/2026. As fontes metodológicas foram consultadas primeiro; a planilha foi usada depois para comprovar a normalização específica de suas células. Este registro distingue evidência publicada, rastreamento do workbook e decisões de suporte do software.

## Conclusões

1. O fator WFLDB não introduz uma divisão por hectare: o resultado herda a base espacial dos dados de N e NH3. A metodologia apresenta esses dados por hectare. Na planilha auditada, a cadeia de `D54` também está por hectare; não é apenas uma interpretação do rótulo da saída.
2. A composição de NOx exige massa absoluta no mesmo território/período e na mesma convenção química. A parcela WFLDB já está expressa como NO2; a parcela de queima está expressa como NO e requer `46/30` para ser apresentada na base NO2.
3. O IPCC define N2O de solos em base anual e estima emissões de fogo pela biomassa efetivamente queimada. A soma é defensável quando as contribuições representam o mesmo ano de inventário e território, sem repetir eventos ou resíduos. A duração de um Ciclo, isoladamente, não fornece dados para distribuir emissões anuais.

## Fontes primárias e localização

As páginas de PDF usam contagem iniciada em 1 nos arquivos vinculados.

| Fonte | Localização | Página impressa / PDF | Evidência relevante |
| --- | --- | --- | --- |
| Nemecek et al., WFLDB, *Methodological Guidelines for the Life Cycle Inventory of Agricultural Products*, v3.5, dezembro de 2019, atualizada em fevereiro de 2020; Agroscope e Quantis | Seção 3.9.4 | 38 / 38 de 88 | `0.012 kg NOx-N/kg N`, subtração prévia de NH3-N e conversão para a base NO2 por `46/14`. [Documento original distribuído pelo SimaPro](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf#page=38). |
| Mesmo documento WFLDB | Seção 3.9.5.1 | 39 / 39 de 88 | Define `Ntot` em kg N/ha, NH3 em kg NH3/ha e NOx em kg NO2/ha. [Fonte](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf#page=39). |
| Mesmo documento WFLDB | Seções 2.3 e 2.5.2 | 12 e 16 / 12 e 16 | O inventário final agrícola usa 1 kg de produto fresco na saída da fazenda; a representatividade usa dados de vários anos. Isso é distinto da base intermediária por hectare. [Seção 2.3](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf#page=12); [seção 2.5.2](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf#page=16). |
| IPCC 2006, Volume 4, Capítulo 11 | Seção 11.2; Equações 11.1, 11.9 e 11.10 | 11.6-11.7 e 11.21-11.22 / 6-7 e 21-22 de 54 | Define entradas/saídas de N2O anuais e atribui N2O direto de resíduos ao ano em que retornam ao solo. [Fonte](https://www.ipcc-nggip.iges.or.jp/public/2006gl/pdf/4_Volume4/V4_11_Ch11_N2O%26CO2.pdf#page=6). |
| IPCC 2019, Volume 4, Capítulo 11 | Seção 11.2; Equação 11.1 e definições | 11.5-11.7 / 5-7 de 48 | Mantém atribuição anual; `EF1` depende da massa de N e `EF2` de solos orgânicos é taxa por hectare e ano. [Fonte](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=5). |
| Mesmo capítulo IPCC 2019 | Equações 11.9 e 11.10 | 11.22-11.24 / 22-24 | Deposição e lixiviação também usam quantidades anuais. [Fonte](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=22). |
| Mesmo capítulo IPCC 2019 | Equação 11.6 e texto precedente | 11.16-11.17 / 16-17 | Desconta resíduos removidos/queimados do retorno ao solo e exige cruzamento para evitar dupla contagem; a área é a área anual colhida. [Fonte](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=16). |
| IPCC 2019, Volume 4, Capítulo 2 | Equação 2.27 | 2.50 / 50 de 96 | A emissão por fogo depende de área, combustível, combustão e fator de emissão; não contém multiplicador de duração. [Fonte](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch02_Generic%20Methods.pdf#page=50). |

A representatividade multianual do WFLDB não transforma uma dose aplicada em taxa diária e não autoriza repetir a mesma dose a cada ano. Essa é uma distinção dimensional usada nesta análise.

## Base espacial de D54

**Derivação dimensional:** se `N` e `NH3` entram em kg/ha, a expressão abaixo devolve kg de NOx como NO2/ha. Se entram como massas absolutas, devolve kg de NOx como NO2. Os fatores `14/17`, `0.012` e `46/14` não mudam a base de área:

```text
NOx_como_NO2 = (N_mineral + N_organico - NH3 * 14/17) * 0.012 * 46/14
```

Depois da pesquisa das fontes, o agente principal conferiu o XML de `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, sem recálculo. SHA-256: `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`.

| Célula | Conteúdo relevante verificado |
| --- | --- |
| `' Input Data'!I12` | `For 1 ha production` |
| `' Input Data'!F12` | Identifica a entrada ICVPrima por hectare. |
| `' Input Data'!G12` | Identifica dados para produção de 1 ha. |
| `' Input Data'!H12` | Identifica dados por produção de 1 kg. |
| `BR - Calc!D51` | Referencia `' Input Data'!I149`, total consolidado de N mineral na coluna I. |
| `BR - Calc!D53` | `0.012` |
| `BR - Calc!D54` | `((D51+D52)-((E24+I40+D46)*(14/17)))*D53*(46/14)` |
| `BR - Calc!E54` | `[kg-NO2/ha]` |
| `BR - LCI!D798` | Soma `BR - Calc!D54` e `BR - Calc!G216`. |

A expansão das fórmulas compartilhadas com `openpyxl` em modo somente leitura confirmou os precedentes abaixo, sem salvar ou recalcular o arquivo:

| Trecho da cadeia | Normalização verificada |
| --- | --- |
| `Data processing!G4` | `Dose converted to kg and allocated [kg/ha]`: as doses processadas já são por hectare. |
| `' Input Data'!F415` e `F416` (ureia e N da ureia) | `F415` soma doses de `Data processing!G/U`; `F416` usa teor de N × dose ou N de `K/O` da mesma origem. |
| `' Input Data'!I416` | `IF(F416<>0,F416,IF(G416<>"",G416,H416*$I$14))`: usa entrada por hectare de F/G ou converte a entrada por kg de produto de H pela produtividade consolidada `I14`. |
| `' Input Data'!I149` → `D51` | Soma o N mineral da coluna I, incluindo `I416`. |
| `' Input Data'!I477` (N de esterco) | A mesma seleção F/G/H × `I14`; `F477`, `G477` e `H477` multiplicam a dose correspondente pelo teor `E477`. |
| `D52` | Soma N de estercos `I477:I576` (linhas específicas da fórmula), torta de filtro `I656` e vinhaça `I668`; as fórmulas de `I656` e `I668` também seguem a seleção F/G/H × `I14`. |
| Alternativa de vinhaça | Se `I668=0`, `D52` usa `D44*D45`: dose `I667` por hectare × teor informado ou padrão `0.38`. |
| NH3 subtraído em `D54` | `E24=SUM(E13:E23)/1000`; `I40` agrega as parcelas de esterco; `D46=D44*D45*0.5*0.6*(17/14)`. São as emissões por hectare das mesmas doses. |

Não foi encontrada uma divisão adicional por área após D54. A área efetivamente queimada de G206 pertence somente à parcela da queima; não substitui a área representada pelos insumos em D54.

O nome da aba tem um espaço inicial: `' Input Data'`. Os rótulos abreviados de linhas de N não anulam a normalização indicada pelo cabeçalho da coluna consolidada. A cadeia de N mineral/orgânico nessa coluna, a unidade de `E54` e o contexto publicado pelo WFLDB convergem para **D54 em kg NO2/ha**. O mapeamento detalhado dos precedentes está em [NO2.md](./NO2.md).

Para reproduzir essas parcelas da planilha em massa absoluta, a derivação é:

```text
NOx_total_como_NO2_kg = D54_kgNO2Ha * area_representada_ha + G216_kgNOxComoNO * 46/30
```

`area_representada` é a área coberta pela dose de `D54`, não automaticamente a área queimada. Com recortes de Talhão, cada parcela usa sua própria área. Se o motor já calculou a parcela WFLDB em massa absoluta a partir dos insumos normalizados, não deve multiplicá-la por área novamente.

A base química da queima foi comprovada na [pesquisa original de NOx](../Emiss%C3%A3o%20de%20Biomassa%20queimando/Convencao%20de%20massa%20NOx%20-%20issue%2042.md). Essa conversão expressa a mesma quantidade de NOx na base NO2; não afirma que toda a mistura seja NO2 puro.

## Regra de composição proposta para o software

As regras a seguir são **decisões de suporte propostas para o AgriCycle**, fundamentadas na compatibilidade dimensional e temporal acima. O IPCC não define o objeto Ciclo nem exige que um Ciclo agrícola coincida com o ano civil.

| Situação | Regra proposta |
| --- | --- |
| NOx de insumos e queima do mesmo Ciclo | Converter cada contribuição para massa absoluta na base NO2, exigir o mesmo recorte territorial e período declarado e somar cada ocorrência uma vez. |
| N2O de um único ano civil completo | Aceitar a composição quando o Ciclo começa em 1º de janeiro e termina em 31 de dezembro do mesmo ano, os dados anuais representam esse ano e as queimas pertencem a ele. Essa escolha de calendário é do produto. |
| Ciclo menor que um ano | Manter as parcelas auditáveis; sinalizar a composição anual de N2O como pendente. Não cortar uma taxa ou total anual proporcionalmente aos dias do Ciclo. |
| Ciclo que cruza anos ou é multianual | Sinalizar a composição anual como pendente enquanto não houver suporte a conjuntos de dados por ano com cobertura comprovada. Não repetir uma parcela anual nem multiplicá-la pela duração. |
| Dados com período ou área desconhecidos | Não produzir total composto que pareça certificado. Registrar precisamente a incompatibilidade ou a informação ausente. |

Um total de insumos ou de eventos já atribuído ao período é uma massa. Uma taxa `kg/ano` é outra grandeza. Sua transformação em massa exige cobertura temporal explícita; a existência das datas do Ciclo não prova essa cobertura. Eventual suporte futuro a parcelas por ano deverá preservar a origem das quantidades e somar cada parcela uma vez, sem converter automaticamente o intervalo em fração de ano.

Para múltiplas queimas, a proposta é identificar cada ocorrência, data, recorte, massa de combustível e fator de combustão. Somar as emissões das ocorrências admitidas, sem multiplicador anual e sem reutilizar a mesma massa de resíduo. Várias queimas na mesma área podem corresponder a biomassas distintas: a soma de áreas queimadas não basta para demonstrar nem excluir dupla contagem. No FCR, o vínculo com o estoque/resíduo de origem precisa reconciliar o que foi retornado ao solo, removido e consumido no fogo.

Essa regra não amplia por si só o cadastro atual de eventos. Uma entrada consolidada deve declarar o conjunto que representa e não pode coexistir na composição com as próprias ocorrências já contadas individualmente.

## Verificação programática e limite da pesquisa

- Fórmula ativa conferida pelo agente principal em: `BR - Calc!D54`.
- Precedentes críticos e metadados conferidos: `' Input Data'!F12:I12`, `I149`; `BR - Calc!D51:D53`, `E24`, `I40`, `D46` e `E54`; demais parcelas orgânicas conforme [NO2.md](./NO2.md).
- Saídas LCI rastreadas: `BR - LCI!D798` para NOx e `D797` para N2O, conforme os documentos de [N2O direto](../N2O%20Ar/N2O%20direto.md) e [N2O indireto](../N2O%20Ar/N2O%20indireto.md).
- Divergências entre bloco e LCI: **sim**, a soma literal de `D798` mistura a parcela WFLDB por hectare com massa absoluta de queima e mistura as bases NO2/NO; `D797` requer compatibilidade entre dados anuais e eventos do período.

A verificação do workbook lê fórmulas e metadados armazenados, sem recálculo. A decisão adotada está no [ADR 0026](../../adr/0026-composicoes-legadas-exigem-bases-explicitas.md); a implementação e sua verificação são registradas separadamente na [entrega da #42](../../implementacao/issue-42.md).
