# Fontes de insumos para o cenário de metais da issue 30

Consulta realizada em 18/09/2026. Escopo: localizar vetores documentados de Cd, Cu, Pb, Cr, Hg e As, preservando material, base e método. Esta nota não aprova um catálogo nem comprova, por si, o aceite do sistema.

## Resultado e decisão de uso

Foram encontrados vetores completos em fertilizante mineral comercial e esterco bovino no relatório primário CONTASOL. Há, porém, uma diferença metodológica importante: a extração declarada é **pseudototal**. O conjunto EOM4SOIL republica o esterco em variáveis com sufixo `_total`, o que não elimina essa limitação do original.

Uma simulação que utilize esses vetores deve declarar a extração e o alcance. Se o cenário exigir concentrações totais sem essa ressalva, esses candidatos ficam pendentes de compatibilidade metodológica. Não completar um vetor combinando indiscriminadamente os resultados de laboratórios com extrações diferentes.

## 1. CONTASOL: dados primários de materiais agrícolas

Fonte: [relatório final CONTASOL, 31/08/2012, disponibilizado pelo participante Agra-Ost](https://agraost.be/assets/pdf/projets_termines/3%29%20CONTASOL%20Rapport%20final.pdf). Página de acesso: [projetos concluídos da Agra-Ost](https://agraost.be/projets_termines.html).

| Campo | Mineral | Orgânico |
| --- | --- | --- |
| Material | Nitrato de amônio, sem suplemento de MgO | Esterco bovino de corte de região de pastagem, Wallonie |
| Tabela / página impressa | 49 / 117 | 101 / 142, terceiro grupo |
| Base | mg/kg de matéria bruta | mg/kg de matéria seca |
| Amostras declaradas no grupo | 4 | 11 |
| Laboratório | CARAH | Centre de Michamps |
| Cd, média ± desvio-padrão | 0,184 ± 0,023 | 0,22 ± 0,17 |
| Cu | 0,179 ± 0,007 | 34,63 ± 20,69 |
| Pb | 0,299 ± 0,059 | 0,12 ± 0,09 |
| Cr | 0,524 ± 0,024 | 8,24 ± 4,70 |
| Hg | 0,014 ± 0,004 | 0,06 ± 0,01 |
| As | 0,099 ± 0,061 | 0,34 ± 0,47 |

O nitrato tem 27% N e 0% P2O5/K2O (tabela 46, p.109). Os seis metais do esterco foram analisados por Michamps (p.113). A p.114 distingue água régia/pseudototal de fusão alcalina/total e relaciona a primeira aos metais clássicos dos orgânicos. As tabelas foram conferidas visualmente.

## 2. Limites analíticos: o que permanece sem comprovação

No CONTASOL, os seis valores selecionados são médias numéricas; não foram substituídos aqui por zero. A p.114 explica a indicação `< L.D.` quando todos os resultados ficam abaixo da determinação; a p.141 demonstra, para Li/V, médias calculadas apenas com resultados quantificáveis. Logo, **o tamanho do grupo não comprova igual número de quantificações para cada metal**.

Os limites numéricos e resultados individuais são remetidos aos anexos 2–5 e 11–13. Esses anexos não estão no PDF obtido. O tratamento de resultados individuais censurados dos seis metais selecionados permanece não verificado. Não declarar que todos estavam acima do limite.

## 3. EOM4SOIL: localização reproduzível do esterco

Fonte institucional publicada pelos autores: [EOM4SOIL, registro Zenodo 13969793](https://doi.org/10.5281/zenodo.13969793). Arquivo: `EOM4SOIL_WP1_data_EU_PropertiesData_Zenodo_V1_20241025.csv`, delimitador `;`, codificação Windows-1252.

Chave da seleção:

- país: Belgium - Wallonie; parceiro: CRAW;
- origem: Livestock manure; processo: unprocessed;
- matéria principal: manure; precisão: cattle; classe de MS: 15–25%;
- fonte registrada: CONTASOL report (2012) - CRAW;
- descrição: `Cattle manure in grassland areas for meat production`.

| Variável | Linha física do CSV | Média | Base |
| --- | --- | --- | --- |
| Cd_total | 487 | 0.220 | mg/kg MS |
| Cu_total | 499 | 34.630 | mg/kg MS |
| Pb_total | 533 | 0.120 | mg/kg MS |
| Cr_total | 495 | 8.240 | mg/kg MS |
| Hg_total | 507 | 0.060 | mg/kg MS |
| As_total | 477 | 0.340 | mg/kg MS |

Esse recorte não fornece percentual exato de MS, densidade ou NPK. A classe 15–25% não é medição de 20%. Uma escolha interna de 20% seria hipótese explícita do cenário. O dataset não registra método específico nem limite analítico nessas linhas; prevalece a informação recuperada no CONTASOL.

O [artigo dos autores, Michaud et al. (2025), Data in Brief 60, 111585](https://doi.org/10.1016/j.dib.2025.111585), p.3, apresenta o conjunto como referência para parametrizar cenários e modelos; a p.11 descreve harmonização e limitações entre países/métodos. [PDF no repositório institucional Luke](https://jukuri.luke.fi/server/api/core/bitstreams/d5214c29-d386-465c-921a-d0e9130e10df/content).

## 4. Reserva metrológica: NIST SRM 695

O [certificado NIST SRM 695, emitido em 20/01/2026](https://tsapps.nist.gov/srmext/certificates/695.pdf), tabela 1, p.1, contém concentrações **totais certificadas**, em mg/kg MS:

| Cd | Cu | Pb | Cr | Hg | As |
| --- | --- | --- | --- | --- | --- |
| 16,9 ± 0,2 | 1225 ± 9 | 273 ± 17 | 244 ± 6 | 1,955 ± 0,036 | 200 ± 5 |

As incertezas são expandidas, fator de cobertura 2. N=13,9% e P=7,2% são valores não certificados (tabela A1, p.4); K=11,65% é certificado (p.1). P/K são elementos, não P2O5/K2O. A perda média de massa na secagem foi 1,34% (p.2); o certificado exige correção determinada no momento da análise.

O material foi preparado para avaliação analítica, a partir de fertilizante multinutriente e sulfatos metálicos (p.7). **Não foi escolhido como representante agronômico do cenário**. Pode servir a uma verificação metrológica adicional identificada como tal. Não aplicar suas concentrações a um produto comercial genérico.

## 5. Referências rastreadas e lacunas preservadas

| Referência | Evidência encontrada | Decisão |
| --- | --- | --- |
| [SALCA/Freiermuth 2006](https://ira.agroscope.ch/de-CH/Page/Einzelpublikation/Download?einzelpublikationId=46261), tabela 10, p.34 | Minerais em base nutriente; apenas Cd, Cu, Zn, Pb, Ni e Cr | Não fornece vetor completo de insumo para os seis metais do sistema |
| SALCA, tabela 11, p.35 | Esterco com MS e Cd, Cu, Zn, Pb, Ni, Cr, Hg; sem As | Não preencher As por zero |
| SALCA, tabelas 12–14, pp.35–37 | Composto, lodo, resíduos e cinzas; sem coluna As | Não resolve sozinho a lacuna de As |
| [Epelde et al. 2018](https://doi.org/10.3389/fsufs.2018.00044), tabela 2 | Seis metais em compostos agrícolas; unidade publicada mg/kg | Não selecionado: a leitura consultada não esclareceu diretamente a base seca/fresca nem os limites para os valores repetidos |

## Regras para construir o cenário a partir desta pesquisa

1. Identificar o cenário como simulação bibliográfica. Dose, área, produção e período são entradas independentes das concentrações e precisam de fontes ou hipóteses explícitas.
2. Registrar como não ocorrido todo grupo de insumo realmente ausente. A ausência de aplicação dispensa concentração; a aplicação com concentração desconhecida continua pendente.
3. Conservar os seis valores de um mesmo material, fonte e recorte. Não substituir pseudototal por total no rótulo da fonte.
4. Se a dose estiver em massa fresca e o teor em MS, mostrar a multiplicação pela fração de MS. Não usar densidade quando a dose já estiver em massa.
5. Não alterar doses para eliminar saldos negativos. Confrontar o saldo literal com o tratamento previsto pelo motor.
6. A pesquisa fornece candidatos e limites de evidência. O aceite integrado depende ainda de compatibilidade metodológica, memória independente e reprodução no sistema.

## Verificação dos arquivos consultados

Downloads e imagens de conferência ficam em `.scratch/issue30-fontes/insumos/`, sem alterar a planilha original. Hashes SHA-256:

| Arquivo | SHA-256 |
| --- | --- |
| `contasol-2012.pdf` | `6c570b304f3254d39ca9a07c6e58572d7a3eca35964bcacf0286807ae67704ce` |
| `EOM4SOIL_WP1_data_EU_PropertiesData_Zenodo_V1_20241025.csv` | `81bcd789c3feaf7750db568d51b366b6266d6653528a3510766502b6ce393d55` |
| `nist-srm695-20260120.pdf` | `dc6f79d527ef8d3303ef0418acff23b44b87b3b24a2f45f75cd0e2327ad41e89` |

O PDF CONTASOL disponibilizado contém objetos de páginas inválidos; pypdf e Poppler divergem na contagem ordinal. Por isso os localizadores acima usam **página impressa e número de tabela**, confirmados nas imagens `contasol-t49-p117.png` e `contasol-t101-p142.png`.
