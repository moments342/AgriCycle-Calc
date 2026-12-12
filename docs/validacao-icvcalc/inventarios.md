# Validação integrada de inventários contra a ICVCalc

Em 12/12/2026, três inventários sintéticos passaram pelo cadastro, cálculo, prévia, finalização e download de PDF e ICV via API. As **100 contribuições ambientais** chegaram aos arquivos com a cultura, o talhão, a unidade e a base temporal esperados. Foram conferidas também as cinco aplicações de ureia e as cinco produções. Nos casos testados, não houve perda nem duplicação de fluxos.

A conferência revelou uma falha na apresentação. Antes da correção, **14 valores positivos apareciam como zero nas tabelas do PDF**. Um deles se repetia nos destaques. O CSV conservava as quantidades corretas. Os novos testes cobrem as duas formas de exibição.

A [homologação integrada](../implementacao/homologacao-integrada.md) reúne os quatro perfis abaixo em uma única fazenda com três talhões. Ela acrescenta as exportações por cultura, talhão e ciclo no Chrome e um caso de milho com queima e PestLCI via API. As contagens desta página descrevem os três ensaios originais.

## Cenários e entradas

O período de referência é o ano agrícola 2023/2024 em Mato Grosso. Os valores foram escolhidos para tornar detectáveis uma troca de talhão, uma média simples de produtividades ou uma dupla contagem. São dados de teste, sem finalidade de recomendação agronômica.

| Inventário | Talhão, cultura e período | ha | kg de produto/ha | Produção em kg | Ureia em kg/ha | Solo erodido em kg/ha/ano | LUC em t CO₂/ha/ano |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Soja | Norte, soja de 01/10/23 a 20/01/24 | 2 | 3.200 | 6.400 | 30 | 600 | 0,25 |
| Sucessão | Norte, mesma soja do primeiro caso | 2 | 3.200 | 6.400 | 30 | 600 | 0,25 |
| Sucessão | Norte, milho de 21/01/24 a 05/06/24 | 2 | 6.500 | 13.000 | 160 | 400 | 0,15 |
| Dois talhões | Leste, soja de 01/10/23 a 20/01/24 | 1,5 | 2.800 | 4.200 | 20 | 700 | 0,20 |
| Dois talhões | Oeste, soja de 01/10/23 a 20/01/24 | 3,5 | 3.650 | 12.775 | 40 | 1.250 | 0,45 |

A soja do Norte foi repetida em dois inventários independentes. Assim é possível verificar se adicionar o milho muda o primeiro ciclo. São cinco ciclos e [quatro perfis de cálculo](../../Backend/src/test/resources/icvcalc-integrado/ciclos.json). As medições anuais em sucessão são parcelas distintas de cada ciclo. Não se pode usar o mesmo total anual integral nos dois ciclos.

### Como a planilha foi preenchida

A [ICVCalc de referência](README.md#como-a-referência-foi-verificada) foi recalculada uma vez por perfil em base de 1 ha. O teste expande a coluna D de `BR - LCI` pela área de cada ciclo e compara o resultado com as massas absolutas do sistema. A normalização por produto usa os kg efetivamente produzidos. A planilha não executa a consolidação de ciclos e talhões do AgriCycle. Os testes calculam os totais esperados de forma independente.

- Em ` Input Data`, a produtividade fresca entra em `G14`, a dose de ureia em `G415` e sua massa de nitrogênio em `G416` com fração de 45%. No software, a massa de nitrogênio vem do catálogo.
- Em `BR - Calc`, a região em `C5` fornece pH, precipitação, argila e carbono orgânico. A célula de pH manual `D10` foi limpa na cópia para herdar a região. Nos ensaios sem esterco, `E30`, `G30` e `I30` ficam em `[Select]`. Manter as seleções de dejetos do arquivo sem doses produziu `#DIV/0!` em NH₃ e NO₂ no ensaio preliminar.
- O cálculo usa 60 kg N/ha de absorção, 1 m de raiz, irrigação e perda de carbono iguais a zero, C/N de 15, renovação integral e resíduos sem remoção nem queima. `E116` seleciona o perfil de cultura. A planilha calcula matéria seca, N de resíduos, amônia e lixiviação antes de calcular N₂O.
- As concentrações da ureia são 0,03 de Cd, 3,94 de Cu, 0,72 de Pb e 1,31 de Cr em mg/kg de produto, conforme as constantes da linha 898. Para as lacunas de Hg e As, a cópia recebe medições sintéticas de 0,2 e 0,6 mg/kg em `I898` e `J898`. Os mesmos teores são informados ao sistema. A retirada pela colheita foi declarada zero para os seis metais. O caso não testa a retirada positiva, coberta no [ensaio de metais](erosao.md).
- Nenhuma entrada substitui fórmula. O script interrompe o ensaio integrado se isso acontecer. As saídas incluem oito intermediários de `BR - Calc`, a produção de `BR - LCI!D14` e 20 fluxos de inventário por perfil.

O Excel 16.0, compilação 20625, confirmou 68 de 116 leituras com o arquivo como recebido. As outras 48 deram `#NOME?`, 12 em cada perfil. A reinterpretação do mesmo texto das fórmulas com `IFNA` nas cópias temporárias reproduziu **116 de 116**. A conferência do hash protege o arquivo original. Os números abaixo usam essa segunda execução.

## Conferência numérica

Massas absolutas em kg no respectivo ciclo ou base anual. O valor de N₂O na coluna ICVCalc já incorpora a área e conserva a deposição original. A coluna AgriCycle segue a [ADR 0030](../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md).

| Perfil | NH₃ | NO₂ | NO₃ no inventário | N₂O ICVCalc | N₂O AgriCycle | CO₂ removido | CO₂ fóssil | P na água |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Soja Norte | 5,346 | 0,890984 | 246,340078 | 4,367812 | 3,947787 | 10.143,466667 | 44 | 0,24552 |
| Milho Norte | 28,512 | 4,751913 | 352,735298 | 8,311311 | 6,071180 | 19.698,25 | 234,666667 | 0,16368 |
| Soja Leste | 2,673 | 0,445492 | 178,6168725 | 2,789161 | 2,579149 | 6.656,65 | 22 | 0,21483 |
| Soja Oeste | 12,474 | 2,078962 | 445,4175705 | 8,847344 | 7,867287 | 20.247,310417 | 102,666667 | 0,895125 |

**N₂O.** Nos cinco ciclos, o teste retira de `D797` a diferença entre a deposição de `BR - Calc!E162` e a deposição revista, multiplicada por 44/28. A deposição revista em kg N₂O-N/ha é `(D796 × 14/17 + D798 × 14/46) × 0,01` para esses cenários sem queima. O teste compara também a emissão direta em `E96` e a lixiviação em `E167`. As outras 95 massas seguem as referências da planilha com as conversões de unidade e precisão do motor.

**Precisão.** O nitrato do inventário usa seis casas por hectare antes da multiplicação pela área. Os metais passam de mg para kg com 12 casas antes da expansão territorial. As demais massas e os resultados de metais usam seis casas após a multiplicação. A conferência das massas entregues exige igualdade nessa base. As normalizações usam 12 casas e arredondamento `HALF_UP`. Os intermediários dos motores admitem diferença absoluta de 0,000001 na unidade conferida.

### Consolidação, PDF e pacote ICV

| Inventário | Contribuições | Grupos consolidados | Normalizações por produto | Linhas de dados em fluxos.csv | Falsos zeros nas tabelas antes → depois |
| --- | ---: | ---: | ---: | ---: | ---: |
| Soja | 20 | 20 | 20 | 22 | 3 → 0 |
| Sucessão | 40 | 36 | 40 | 44 | 7 → 0 |
| Dois talhões | 40 | 20 | 20 | 44 | 4 → 0 |

- **Sucessão.** Os 2 ha são reutilizados em datas diferentes. As bases anuais conservam as datas, e quatro grupos de base de ciclo admitem soma. A amônia soma 33,858 kg. A normalização da soja usa 6.400 kg de produto e a do milho usa 13.000 kg. O teste verifica a contribuição de cada cultura por identificador.
- **Dois talhões.** A produção é 16.975 kg em 5 ha, com produtividade ponderada de 3.395 kg/ha. Na amônia, 2,673 + 12,474 = 15,147 kg, equivalentes a 3,0294 kg/ha e 0,000892312224 kg/kg. O CSV mantém separadas as duas aplicações.
- **Apresentação.** A soja do Norte tinha 0,002868 kg de arsênio na água, exibidos como `0,00`. O novo PDF mostra `2,87 x 10^-3`. A amônia do milho por kg de produto passou a `2,19 x 10^-3` no destaque e na tabela. A [regra de duas casas](../contrato-pdf-icv-mvp.md) permanece para inventários com talhões. A tradução de `Soybeans` foi unificada em “Soja” nas novas referências de produção, CSV e PDF. O código da cultura permanece `soybeans`.
- **Integridade.** O ensaio confere a prévia contra o inventário final, os identificadores dos fluxos, as massas, as bases por hectare e por kg, o manifesto, as assinaturas SHA-256 dos downloads, do snapshot e da tabela de fluxos, além das linhas efetivamente extraídas dos PDFs. O pacote contém também `declaracoes.csv`, sem declarações nesses perfis.

## Como repetir

Execute os comandos do Excel na raiz do projeto. O primeiro detecta a incompatibilidade de leitura e retorna erro na instalação usada. Execute o segundo separadamente para conferir a referência numérica.

```powershell
powershell.exe -NoProfile -File .\docs\validacao-icvcalc\recalcular.ps1 -Integrado
powershell.exe -NoProfile -File .\docs\validacao-icvcalc\recalcular.ps1 -Integrado -ReinterpretarIfna -Detalhes
```

Na pasta `Backend`, com Java 21 e Maven, rode o [teste de integração](../../Backend/src/test/java/com/agricycle/p03/Issue38ExportacoesIntegrationTest.java). Ele usa os [valores de referência](../../Backend/src/test/java/com/agricycle/p03/IcvCalcInventario.java) e a [leitura do PDF e do CSV](../../Backend/src/test/java/com/agricycle/p03/ConferenciaEntregasIcv.java). A opção de evidências grava os documentos em `.scratch/icv-integrado/{soja,sucessao,talhoes}` na raiz. Omita-a para executar sem salvar cópias.

```powershell
mvn "-Dtest=Issue38ExportacoesIntegrationTest#reconciliaInventarioComIcvCalc" "-Dicv.evidencias=true" test
```

O perfil padrão de testes usa H2. A verificação adicional em PostgreSQL 17.5 usou uma instância local vazia e descartável, com as propriedades de teste `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` restritas ao processo do Maven. Foram confirmadas 19 migrações, três inventários, cinco ciclos e três exportações. A instância foi encerrada após o teste.

Os três ensaios também passaram na regressão local com H2. A seleção abaixo executou 103 testes em 13 classes, sem falhas, erros ou testes ignorados. A exceção de banco esperada em `falhaDePersistenciaReverteArtefatosReciboEAuditoria` verifica a reversão de uma exportação interrompida.

```powershell
mvn "-Dtest=IcvCalc*Test,Issue38ExportacoesIntegrationTest,Issue33PestLciIntegrationTest,RelatorioPdfTest,PacoteIcvTest,Issue35PreviaIntegrationTest,CadeiaNitrogenioIntegrationTest,RequisitosFosforoMetaisIntegrationTest" test
```

## Limites

Os três cenários usam nove motores com contribuições positivas. Queima e PestLCI permaneceram não aplicáveis, e operações agrícolas está fora do Ciclo ativo. A [validação por motor](README.md) cobre esses cálculos separadamente. Os ensaios usam a API HTTP do backend e dados sintéticos. A [homologação integrada](../implementacao/homologacao-integrada.md) detalha a verificação posterior dos critérios da [issue 41](https://github.com/moments342/AgriCycle-Calc/issues/41).
