# Metais pesados: metodologia e proveniência para a issue #30

Pesquisa em 18/09/2026. Escopo: localizar as referências originais da planilha, distinguir concentrações de parâmetros do modelo e documentar bases e lacunas. Este documento não altera fórmulas nem certifica o catálogo inteiro.

## Resultado que muda a investigação

**O modelo SALCA seleciona sete metais sem As, mas seu anexo contém dados de As para algumas culturas.** A exclusão está no §5.2, p.8; a tabela 7, pp.31–32, reúne concentrações de mais elementos que os efetivamente modelados. Portanto, a ausência de As no modelo ou na tabela resumida do WFLDB não comprova ausência de dados na referência original. [Freiermuth, 2006](https://ira.agroscope.ch/de-CH/Page/Einzelpublikation/Download?einzelpublikationId=46261).

Há caminhos documentais concretos para a colheita, incluindo o original [Houba e Uittenbogaard, 1994](https://edepot.wur.nl/411319). Para fertilizantes minerais e estercos, as tabelas SALCA/WFLDB/Agribalyse consultadas continuam sem vetor completo de Cd, Cu, Pb, Cr, Hg e As. Um vetor de cultura não supre o vetor de aplicação.

## Referências e localização exata

| Documento | Relação com a planilha | Localização consultada | Situação |
| --- | --- | --- | --- |
| Freiermuth, R. (2006), *Modell zur Berechnung der Schwermetallflüsse in der Landwirtschaftlichen Ökobilanz – SALCA-Schwermetall*, Agroscope, abril de 2006 | `Methodologies!C89` | §5.2 p.8; §5.4 p.12; tabelas 5–7 pp.29–32; legenda p.33; tabelas 10–11 pp.34–35 | Original institucional lido e tabelas conferidas visualmente; 42 páginas no arquivo, 38 numeradas |
| Nemecek et al. (2015), WFLDB v3.0, julho de 2015 | `Methodologies!N18` e `C108` | Versão bibliográfica identificada na planilha | URL histórica da Quantis atualmente devolve HTML da página do produto. Não se atribuem páginas da v3.5 à v3.0 |
| Nemecek et al. (2019), WFLDB v3.5, atualizado em 29/02/2020 | Comparação posterior explícita | §3.9.9 pp.55–59; tabelas 23–28 | Original Agroscope/Quantis distribuído pelo SimaPro, lido; não substitui silenciosamente a versão citada |
| Koch e Salou (2020), AGRIBALYSE v3.0, *Rapport Méthodologique – Volet Agriculture*, ADEME, 319 p. | `Methodologies!N26`; `BR - Calc!K909` registra Agribalyse | Ficha 4, pp.157–165; tabela 72 pp.160–162; tabela 74 p.163 | Versão exata obtida no repositório institucional, texto e tabelas conferidos |
| CETESB, Decisão de Diretoria 256/2016/E | `Methodologies!C111` | Anexo único, p.1, segunda página do PDF | Texto original acessível; download local retornou 403 |
| COPAM, Deliberação Normativa 166/2011 | `Methodologies!C73` | Anexo único, tabela de inorgânicos e nota (2) | Original HTML do SIAM consultado e guardado; a URL termina em `.pdf`, mas entrega HTML |

Links verificáveis: [registro SALCA](https://ira.agroscope.ch/de-CH/publication/44070), [PDF SALCA](https://ira.agroscope.ch/de-CH/Page/Einzelpublikation/Download?einzelpublikationId=46261), [URL histórica WFLDB v3.0](https://quantis.com/wp-content/uploads/2017/02/wfldb_methodologicalguidelines_v3.0.pdf), [WFLDB v3.5](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf), [registro Agribalyse 3.0/3.0.1](https://doi.org/10.57745/IX0U1R), [PDF agrícola Agribalyse 3.0](https://entrepot.recherche.data.gouv.fr/api/access/datafile/594497), [CETESB 2016](https://cetesb.sp.gov.br/aguas-subterraneas/wp-content/uploads/sites/13/2013/11/dd256_2016_e_valoresorientadoresdioxinasefuranos2016.pdf), [COPAM 166/2011](https://www.siam.mg.gov.br/sla/download.pdf?idNorma=18414).

As normas acima são usadas como documentos históricos de proveniência, sem afirmar que são a legislação vigente em 2026.

## Culturas: vetores encontrados no anexo SALCA

Valores em **mg/kg de matéria seca**, na ordem usada pelo aplicativo. As linhas são compilações bibliográficas; `n` é a coluna do relatório, não garantia de que todos os elementos tenham o mesmo número de determinações. [Tabela 7, pp.31–32](https://ira.agroscope.ch/de-CH/Page/Einzelpublikation/Download?einzelpublikationId=46261).

| Linha original | p. | n | Cd | Cu | Pb | Cr | Hg | As | Fonte indicada na linha |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Gras / Heu | 31 | 11 | 0.13 | 8.6 | 1.2 | 1.09 | 0.15 | 0.28 | IPE94, NFP22, UBA2004 para Pb |
| Silomais | 31 | 14 | 0.1 | 5 | 1.61 | 0.7 | 0.01 | 0.22 | IPE94, IPE95, IPE96, IPE97, NFP22 |
| Weizenkörner | 31 | 15 | 0.15 | 5 | 0.16 | 0.3 | 0.01 | 0.22 | IPE94 |
| Weizenstroh, linha NFP22 | 31 | 4 | 0.21 | 4.15 | 2.85 | 0.35 | 0.06 | 0.17 | NFP22 |
| Gerstenkörner | 31 | 6 | 0.08 | 6 | 0.41 | 0.37 | 0.06 | 0.17 | IPE94 |
| Kartoffeln | 31 | 6 | 0.04 | 6.45 | 0.55 | 0.57 | 0.09 | 0.09 | IPE94, NFP22 |
| Erbsen | 32 | 2 | 0.09 | 10 | 0.16 | 0.32 | 0.01 | 0.09 | IPE94 |

Outras linhas contêm As mas Hg igual a zero, por exemplo milho em grão, soja e fava. Um zero impresso precisa manter seu contexto analítico; não demonstra, isoladamente, concentração nula medida.

A legenda da p.33 identifica IPE94–97 como Houba e Uittenbogaard (1994–1997), NFP22 como von Steiger e Baccini (1990) e UBA2004 como Schultheiss et al. (2004). O [registro institucional de IPE94](https://research.wur.nl/en/publications/chemical-composition-of-various-plant-species/) confirma autores, instituição e 226 páginas. O original completo está [disponível na Wageningen](https://edepot.wur.nl/411319).

**Regra para o cenário:** usar uma linha completa ou um registro original identificado. Não acrescentar As de `Weizenkörner` ao vetor de `Weizen`, pois são linhas e fontes diferentes. A definição da amostra e a auditoria dos valores originais da colheita ficam na nota específica de fontes de colheita da #30.

## Bases das concentrações e conversões

SALCA tabela 10, p.34, expressa minerais por **kg de nutriente**, com N, P₂O₅, K₂O ou CaO indicado na linha. Tabela 11, p.35, expressa estercos por **kg de matéria seca**. A tabela mineral não fornece Hg nem As; a orgânica não fornece As. [Original SALCA](https://ira.agroscope.ch/de-CH/Page/Einzelpublikation/Download?einzelpublikationId=46261).

WFLDB v3.5 confirma essas bases nas tabelas 26–28, pp.58–59. Sua tabela 27 declara a falta de Hg. Culturas e estercos são em matéria seca. Esses fatos da v3.5 corroboram SALCA, mas não provam que todos os valores da planilha foram transcritos corretamente da v3.0. [WFLDB v3.5](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf).

AGRIBALYSE v3.0 tem uma diferença explícita: a tabela 72, pp.160–162, traz mg/kg MS, mas o texto da p.160 assume matéria bruta para minerais sólidos, tratando a diferença MB/MS como aproximação. Para KNO₃, p.161, a fonte indicada é a categoria **NK/NPK de SOGREAH 2007**, não uma determinação exclusiva de KNO₃. O vetor Cd/Cu/Pb/Cr/Hg é `6.17 / 16.89 / 2.51 / 84.35 / 0.22`, sem As. [AGRIBALYSE agrícola v3.0](https://entrepot.recherche.data.gouv.fr/api/access/datafile/594497).

As relações abaixo são análise dimensional, não novas fórmulas de emissão:

```text
mg_metal = kg_produto × fracao_nutriente × mg_metal_por_kg_nutriente
mg_metal = kg_materia_fresca × fracao_MS × mg_metal_por_kg_MS
mg_metal = litros × densidade_kg_por_litro × mg_metal_por_kg_produto
kg_metal = mg_metal / 1_000_000
```

Se a fonte e a quantidade já estiverem na mesma base seca, não aplicar MS outra vez. A fração de P₂O₅ não é a fração de P; K₂O não é K. Toda conversão precisa de composição, umidade ou densidade que pertença ao material escolhido. Bases mistas por metal podem exigir conversão explícita para uma base comum antes do preenchimento.

## Limites analíticos e lacunas

AGRIBALYSE v3.0, fim da p.162 e início da p.163, estabelece para os dados vegetais abaixo do limite de detecção o uso do próprio limite, **quando conhecido**. Isso documenta uma convenção de limite superior naquele inventário. Não fornece um LD ausente nem transforma uma coluna não analisada em dado disponível. [Original, ficha 4 e tabela 74](https://entrepot.recherche.data.gouv.fr/api/access/datafile/594497).

Para a #30, registrar separadamente: valor medido, estatística publicada, `<LD`, `<LQ`, zero publicado, não analisado e ausente. Preservar o qualificador e o limite numérico da fonte. Se for indispensável transportar uma convenção de outro inventário para o cenário, registrá-la como hipótese metodológica e mostrar seu efeito; não apresentá-la como medição.

Um cenário com valores numéricos documentados para todos os metais evita essa decisão adicional. A disponibilidade de tal cenário não autoriza substituir os demais vazios do catálogo.

## O que a fórmula original comprova e o que é adaptação

WFLDB v3.5, pp.56–57, contabiliza fertilizantes, sementes, pesticidas e deposição, saídas por biomassa, erosão e lixiviação, com alocação da contribuição agrícola. Seu modelo de erosão utiliza `ctot × Ser × 1.86 × 0.2 × Ai`, com possibilidade de outros fatores documentados; saldo de solo pode ser negativo. [§3.9.9](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf).

A planilha atual usa:

```text
BR - Calc!F287 = C287 + D287 - (E287 × C233)
BR - Calc!F292 = C292 + D292 - (E292 × C233)
```

Assim, o saldo ativo é **entrada mineral + entrada orgânica − retirada da colheita**, com erosão calculada separadamente em `D250:D255`. Não se deve descrevê-lo como reprodução integral de SALCA/WFLDB. Tampouco a divergência autoriza mudar o motor nesta investigação: a memória independente precisa conferir o contrato efetivamente adotado e declarar suas fronteiras. Ver [rastreamento do solo](Metais%20pesados%20solo.md) e [rastreamento da erosão](Metais%20pesados%20erosao%20agua%20superficial.md).

## Proveniência dos parâmetros fixos de solo

A bibliografia da planilha cita COPAM166/2011 em `Methodologies!C73` e CETESB256/2016 em `C111`. Os números de `BR - Calc!C1261:D1266` correspondem aos **valores de referência de qualidade** dessas normas, com perda do sinal `<` para Cd. Não são uma análise de solo do cenário.

| Metal | VRQ SP, CETESB 2016 | VRQ MG, COPAM 2011 | Parâmetro ativo SP 35% + MG 65% |
| --- | ---: | ---: | ---: |
| Cd | **<0.5** | **<0.4** | 0.435 |
| Cu | 35 | 49 | 44.1 |
| Pb | 17 | 19.5 | 18.625 |
| Cr | 40 | 75 | 62.75 |
| Hg | 0.05 | 0.05 | 0.05 |
| As | 3.5 | 8 | 6.425 |

Unidade: mg/kg de solo seco. Fontes: [CETESB, anexo único p.1/PDF2](https://cetesb.sp.gov.br/aguas-subterraneas/wp-content/uploads/sites/13/2013/11/dd256_2016_e_valoresorientadoresdioxinasefuranos2016.pdf) e [COPAM, anexo único](https://www.siam.mg.gov.br/sla/download.pdf?idNorma=18414).

A nota (2) de COPAM explica que o Cr75 foi limitado ao valor de prevenção porque a concentração obtida na análise estatística o excedia. Isso reforça que a tabela é normativa, não uma lista de médias regionais. [COPAM166/2011](https://www.siam.mg.gov.br/sla/download.pdf?idNorma=18414).

`E1260` identifica os pesos 35%/65% e `E1261:E1266` os aplica, mas as referências consultadas não justificam essa ponderação nem a substituição de `<0.5` e `<0.4` por igualdades. Para validar o funcionamento atual, conservar os seis números como **parâmetros herdados explicitamente assumidos**. Para afirmar que a erosão resultante representa um solo real, falta essa validação metodológica ou um contrato revisado com fonte. Nenhuma fórmula foi alterada neste trabalho.

## Evidência local e verificação

Os originais e extrações de apoio estão em `.scratch/issue30-fontes/metodologia/`, fora da documentação de entrega. SHA-256 dos PDFs obtidos:

| Arquivo | SHA-256 |
| --- | --- |
| `SALCA_2006.pdf` | `7fc074a3a90452e3a5c476900b686be7cdc37385eebfed11384ecf404fb79ebb` |
| `WFLDB_v3.5.pdf` | `732c3622056c4e8d81fa1eda007e79751548ca08d739455bf58322238e854285` |
| `Agribalyse_v3.0_agriculture.pdf` | `050f9c598bf96233cd01ef7e895a93cfad83fb831592c1c43ca335b56301ef9f` |

O MD5 do Agribalyse local (`add3190d8f6755f46a63430bfd13e45c`) coincide com o repositório. O arquivo provisório chamado `WFLDB_v3.0.pdf` é uma resposta HTML e **não é evidência de leitura da v3.0**.

Verificação programática na planilha `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`:

- Fórmulas ativas conferidas em `BR - Calc!F287`, `F292`, `D250` e `D255`.
- Precedentes de solo conferidos em `C1260:E1266`, com fórmulas e constantes preservadas.
- Referências bibliográficas conferidas em `Methodologies!N18`, `N26`, `C73`, `C89`, `C108` e `C111`.
- Saídas LCI conferidas em `BR - LCI!D1148`, `D1153`, `D1326` e `D1331`: divisão por 1.000.000.
- Extração de apoio: `celulas-metodologia.json`; conferência visual de SALCA pp.31,32,34 e Agribalyse pp.161,163.
- Divergência comprovada de significado: VRQs/limites normativos usados como parâmetros constantes de solo; modelo ativo mais restrito que WFLDB/SALCA. Não foi executada certificação do aplicativo nesta nota.

## Decisões que esta pesquisa permite

1. Avançar com uma colheita rastreável até um registro IPE94 ou outro estudo original com os seis metais, sem preencher As por analogia.
2. Continuar a busca de um material de aplicação com os seis metais, preservando material, base e qualificadores do mesmo registro.
3. Montar a memória de cálculo em bases compatíveis e testar o contrato atual, identificando quantidades de simulação e solo fixo como hipóteses.
4. Manter separada a validação do cenário, a cobertura do catálogo e uma eventual revisão científica dos parâmetros/fórmulas herdados.
