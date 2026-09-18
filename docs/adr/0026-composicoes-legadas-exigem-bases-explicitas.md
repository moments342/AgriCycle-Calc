# Composições legadas exigem bases de massa, área e período explícitas

Decisão da issue #42, em 17/09/2026. Complementa o ADR 0024. O usuário autorizou investigar e resolver a questão com as fontes e, para D54, recorrer ao registro da planilha apenas se a pesquisa não fosse conclusiva.

## Evidência

Na planilha auditada, a aba se chama ` Input Data` (com espaço inicial). Seu cabeçalho `I12` declara dados para um hectare. `BR - Calc!D51` consome `I149`, soma do N mineral nessa coluna; `D52` consome N orgânico da mesma base. A fórmula `D54` aplica `0.012` e `46/14`, sem alterar a base territorial, e `E54` declara `kg NO2/ha`. Isso concorda com WFLDB v3.5, seção 3.9.4, p. 38, e definições da seção 3.9.5.1, p. 39. A divergência em D798 é falta de normalização entre parcelas; não se corrige trocando o rótulo de D54. [WFLDB](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf#page=38).

Os fatores da queima expressam NOx como NO, conforme Andreae e Merlet (2001), Tabela 1, p. 959, retomada pela Tabela 2.5 do IPCC 2006/2019. A conversão de base de massa para NO2 é `46/30`, derivada das massas molares nominais. Não transforma a identidade do fluxo em NO2 puro. [Pesquisa dos fatores](../pesquisa-planilha/Emissão%20de%20Biomassa%20queimando/Convencao%20de%20massa%20NOx%20-%20issue%2042.md).

O IPCC define as entradas e saídas do cálculo de N2O do solo em base anual, incluindo taxa por hectare e ano para solo orgânico. A equação da queima fornece massa por ocorrência. O N dos resíduos queimados é descontado no FCR para evitar contabilizá-lo também como resíduo retornado ao solo. [IPCC 2019, cap. 11, pp. 11.5–11.7 e 11.16–11.17](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf); [cap. 2, eq. 2.27, p. 2.50](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch02_Generic%20Methods.pdf#page=50).

## Decisão

- Preservar `somaNumericaLegada` e cada parcela original de D798/D797, com unidade, espécie, base temporal e Snapshot. A soma literal continua sendo diagnóstico.
- Acrescentar uma reconciliação versionada a novos Snapshots. Ela nunca é uma contribuição canônica e não é somada novamente pela Prévia.
- Para D798, usar o total absoluto de NO2 já calculado pelo motor, que normaliza a aplicação por hectare e integra a área uma única vez. Acrescentar o NOx da queima multiplicado por `46/30`. Registrar a base comum como NOx expresso em NO2, mantendo as identidades NO2 e NOx nas parcelas.
- Para D797, aceitar a reconciliação somente quando o Ciclo cobre exatamente um ano civil completo, de 1º de janeiro a 31 de dezembro do mesmo ano. Este calendário é uma convenção conservadora do software, não uma exigência textual do IPCC. As ocorrências pertencem ao período declarado do Ciclo; o cadastro atual não possui data independente do evento.
- Ciclos menores, intervalos que cruzam anos e períodos multianuais não recebem quantidade composta de N2O. Exibir a incompatibilidade conhecida, preservando as massas de origem. Não multiplicar emissões por dias, por número de anos ou por número de eventos.
- A composição só usa os resultados completos do mesmo Ciclo e lote. A cobertura da queima deve corresponder ao escopo do Ciclo, incluindo recortes explicitamente sem queima. Registrar área, Talhões, intervalo e identidades das ocorrências. Eventos distintos em recortes distintos são somados uma vez; IDs repetidos e duas ocorrências no mesmo recorte são rejeitados pelo contrato existente. Não criar um segundo cadastro nem inferir um evento ausente.
- A composição é local ao Ciclo. Não consolida totais anuais entre Ciclos, nem deduz que dois Ciclos com o mesmo ano sejam parcelas anuais independentes. Essa extensão exige dados de cobertura que o contrato atual não oferece.
- Componente ausente ou inválido impede a quantidade reconciliada. Não substituir ausência por zero nem publicar soma parcial.
- Snapshots existentes continuam imutáveis e exibem o diagnóstico da versão em que foram gerados. Somente nova execução produz a nova reconciliação.

## Exemplo independente

O caso territorial publicado na #29 tem 2 ha, NO2 de 2,743533 kg/ha e total absoluto de 5,487066 kg, além de 1 kg de NOx como NO. A soma literal permanece 3,743533. A reconciliação em base NO2 resulta em **7,020399 kg**, com arredondamento final a seis casas; não multiplica novamente os 5,487066 kg pela área.

Para o mesmo caso em um ano civil completo, N2O do solo de 8,188784 kg e da queima de 0,028 kg produzem **8,216784 kg**. Com datas semestrais, as mesmas massas permanecem visíveis, mas não há composição anual validada. Duas ocorrências territoriais não duplicam a parcela anual.

## Limite de aceite

A decisão documental resolve as ambiguidades necessárias para esta implementação. O aceite depende das regressões HTTP com oráculos independentes, preservação dos fluxos/histórico e verificação da interface em desktop, tablet e 390 px. A issue #41 permanece o aceite integrado do MVP.
