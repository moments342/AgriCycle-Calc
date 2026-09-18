# Convenção de massa dos fatores de NOx da queima - issue #42

Pesquisa documental realizada em 17/09/2026. Escopo: identificar a convenção de massa da fonte dos fatores usados na planilha e registrar documento, tabela e página.

## Resultado

**Os cinco fatores representam NOx expresso como massa de NO:** `g de NOx como NO / kg de matéria seca queimada`. A identificação explícita está na linha **“NOx (as NO)”**, Tabela 1, continuação, página impressa **959** de Andreae e Merlet (2001), página **5 de 12** do PDF. A nota `a` da tabela define o denominador como quilograma de matéria seca queimada. [Artigo original, PDF editorial](https://agupubs.onlinelibrary.wiley.com/doi/pdf/10.1029/2000GB001382#page=5).

A documentação resolve a dúvida sobre a convenção dos fatores. Para esta pergunta específica, não é necessário recorrer ao responsável metodológico.

## Cadeia de referência

| Documento | Localização | Página impressa | Página do PDF | Evidência |
| --- | --- | --- | --- | --- |
| IPCC, *2006 IPCC Guidelines for National Greenhouse Gas Inventories*, Volume 4, Capítulo 2 | Tabela 2.5 | 2.47 | 47 de 59 | Contém os cinco fatores e atribui sua origem à revisão de Andreae e Merlet (2001). [PDF oficial](https://www.ipcc-nggip.iges.or.jp/public/2006gl/pdf/4_Volume4/V4_02_Ch2_Generic.pdf#page=47). |
| IPCC, *2019 Refinement to the 2006 IPCC Guidelines for National Greenhouse Gas Inventories*, Volume 4, Capítulo 2 | Tabela 2.5 | 2.54 | 54 de 96 | Mantém os cinco fatores e a mesma atribuição. [PDF oficial](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch02_Generic%20Methods.pdf#page=54). |
| Andreae, M. O.; Merlet, P. (2001), *Emission of trace gases and aerosols from biomass burning*. Global Biogeochemical Cycles, 15(4), 955–966. DOI: 10.1029/2000GB001382 | Tabela 1, continuação; linha de NOx e nota `a` | 959 | 5 de 12 | Declara NOx como NO e a unidade por matéria seca queimada. [PDF editorial](https://agupubs.onlinelibrary.wiley.com/doi/pdf/10.1029/2000GB001382#page=5); [cópia institucional UCAR do artigo](https://ftp.acom.ucar.edu/user/jamesw/ConnorD/Andreae-GBC_2001.pdf#page=5). |

As páginas de PDF acima usam contagem iniciada em 1 e se referem aos arquivos vinculados, não aos volumes completos concatenados.

As tabelas do IPCC usam apenas o rótulo `NOx`; suas notas tratam da categoria de floresta extratropical e do balanço de CO2. A convenção de massa foi confirmada seguindo a referência até o artigo, não inferida do rótulo genérico do IPCC. [IPCC 2006, Tabela 2.5](https://www.ipcc-nggip.iges.or.jp/public/2006gl/pdf/4_Volume4/V4_02_Ch2_Generic.pdf#page=47); [IPCC 2019, Tabela 2.5](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch02_Generic%20Methods.pdf#page=54).

## Correspondência com a planilha

A planilha `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx` (3.860.189 bytes, arquivo local ignorado pelo Git) foi conferida pelo agente principal por leitura programática de seu XML, incluindo textos, fatores e fórmulas armazenadas, sem recálculo. SHA-256 do arquivo auditado:

```text
9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec
```

O vínculo direto registrado na planilha é `BR - Calc!B203`, que identifica o bloco como IPCC 2006/2019. Não foram localizadas menções a Andreae ou Merlet nas células ou comentários pesquisados; a ponte até o artigo vem da atribuição feita pelo próprio IPCC.

| Categoria da planilha | Célula em `BR - Calc` | Fator armazenado | Fator do artigo, com desvio-padrão |
| --- | --- | ---: | ---: |
| Agricultural residues | G815 | 2.5 | 2.5 ± 1.0 |
| Biofuel burning | G816 | 1.1 | 1.1 ± 0.6 |
| Extra tropical forest | G817 | 3 | 3.0 ± 1.4 |
| Savanna and grassland | G818 | 3.9 | 3.9 ± 2.4 |
| Tropical Forest | G819 | 1.6 | 1.6 ± 0.7 |

Fonte da última coluna: [Andreae e Merlet (2001), Tabela 1, p. 959](https://agupubs.onlinelibrary.wiley.com/doi/pdf/10.1029/2000GB001382#page=5). Os valores também coincidem com as duas tabelas do IPCC indicadas acima.

Na planilha, `B209` descreve o fator por matéria seca queimada e `H209` informa `[g/kg]`. A fórmula armazenada de `G216` é:

```excel
IF(E208="[Select](Vegetation type)",0,G206*G207*(VLOOKUP(F208,C835:D886,2,FALSE))*(VLOOKUP(F211,B815:G819,6,FALSE))*10^-3)
```

`H206` informa `[ha]`, `H207` informa `[kg/ha]`, `F216` identifica `NOx` e `H216` informa `[kg]`. Portanto, por análise dimensional da fórmula e da convenção comprovada da fonte, essa saída é **kg de NOx como NO**. O fator `10^-3` converte gramas em quilogramas; não converte NO em NO2.

O mapeamento existente está descrito também em [Biomassa queimada.md](./Biomassa%20queimada.md). A leitura do XML confirmou `BR - LCI!C798 = Nitrogen Oxides - NO2` e a fórmula de `BR - LCI!D798`:

```excel
'BR - Calc'!D54+'BR - Calc'!G216
```

## Consequência para o próximo passo

Continuidade desta pesquisa: a base de área, a regra temporal e a reconciliação foram tratadas no [ADR 0026](../../adr/0026-composicoes-legadas-exigem-bases-explicitas.md) e na [entrega da #42](../../implementacao/issue-42.md). O restante desta seção descreve o limite da etapa inicial de investigação.

**Derivação estequiométrica:** para expressar a mesma quantidade de NOx em massa de NO2, partindo de massa de NO, a conversão é `massa_NOx_como_NO2 = massa_NOx_como_NO × 46/30`, usando massas molares nominais. Não se deve aplicar `46/14` diretamente a essa saída, pois ela não está em massa de N.

Essa troca de base de massa não declara que toda a mistura emitida seja NO2 puro. O próprio artigo distingue NO e NO2 no texto sobre espécies nitrogenadas. [Andreae e Merlet (2001), seção 3.2, p. 960, PDF p. 6](https://agupubs.onlinelibrary.wiley.com/doi/pdf/10.1029/2000GB001382#page=6).

A pesquisa resolve a convenção do fator, mas não implementa a reconciliação entre a saída da queima e o fluxo do inventário. Permanecem para a issue #42:

- Verificar a base de área da contribuição de `D54` na composição de `D798`, inclusive a conversão de `kg/ha` para `kg`.
- Compatibilizar as bases temporais de N2O anual e por evento antes da composição em `D797`.
- Definir e implementar o contrato de composição e suas validações.

Esses pontos não foram resolvidos por esta pesquisa. Nenhuma fórmula, código de produção ou estado externo da issue foi alterado nesta etapa.

## Verificação programática

Conferência do XML realizada pelo agente principal, sem recálculo do workbook:

- Fórmula ativa conferida em: `BR - Calc!G216`.
- Precedentes críticos e metadados conferidos: `BR - Calc!B203`, `B209`, `H209`, `B814:G819`, `G206`, `H206`, `G207`, `H207`, `G208`, `E208`, `F208`, `F211` e tabela `C835:D886`.
- Saída LCI conferida em: `BR - LCI!D798`; rótulo conferido em `C798`.
- Divergências entre bloco e LCI: **sim**, a saída da queima está em base de massa NO e a linha do LCI está rotulada como NO2; a fórmula armazenada de `D798` soma `G216` diretamente.

Essa conferência verifica a rastreabilidade documental e as fórmulas armazenadas; não representa execução do motor nem certificação da composição do LCI.
