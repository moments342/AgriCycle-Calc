# Mapa de entradas compartilhadas dos motores para o primeiro MVP

Este documento responde ao issue [#16 - Mapear entradas agricolas compartilhadas aos motores existentes](https://github.com/moments342/AgriCycle-Calc/issues/16) a partir de fontes primarias da codebase. A auditoria foi feita sobre `origin/main` no commit [`00d83455dfb52abaa7ac5ac796aaea3a79a6f788`](https://github.com/moments342/AgriCycle-Calc/commit/00d83455dfb52abaa7ac5ac796aaea3a79a6f788), confirmado como a ponta remota em 2 de setembro de 2026.

O objetivo e identificar quais dados agricolas podem ser coletados uma unica vez no Ciclo produtivo e adaptados aos contratos atuais dos motores. As formulas e os fatores de cada motor ficam fora do escopo: este mapa descreve contratos, unidades, normalizacoes, dependencias, saidas e lacunas de integracao.

## Escopo, fontes e dependencias do ticket

- O [mapa pai #13](https://github.com/moments342/AgriCycle-Calc/issues/13) fixa a primeira fatia vertical como `Login -> Projeto -> Fazenda -> Inventario -> um Ciclo -> entradas agricolas -> motores existentes -> previa`, inclui todos os motores atuais e proibe alterar formulas.
- O [issue #16](https://github.com/moments342/AgriCycle-Calc/issues/16) esta aberto, sem bloqueadores nativos e sem comentarios. A relacao nativa do GitHub registra que ele bloqueia o [issue #17](https://github.com/moments342/AgriCycle-Calc/issues/17), que definira previa, consolidacao, invalidacao e recalculo. O [issue #14](https://github.com/moments342/AgriCycle-Calc/issues/14) continua responsavel pelo contrato persistente e pelas transicoes de Projeto, Inventario, Ciclo e Revisao; este documento nao antecipa essas decisoes.
- A fonte executavel e o backend Java, seus testes e as migracoes V1-V8. Os documentos de `docs/pesquisa-planilha` foram usados como rastreamento tecnico complementar, seguindo a regra de separar formula ativa, entrada, constante, valor regional, lacuna e decisao ([`metodologia-rastreamento.md:1-61`](metodologia-rastreamento.md#L1-L61)).
- O checkout principal possuia ADRs e especificacoes locais ainda nao rastreados por Git. Eles foram lidos como contexto de trabalho, mas nao sao tratados como evidencia versionada do baseline `origin/main`; as restricoes confirmadas e citadas aqui vem dos issues vivos ou do codigo auditado.
- Nao foi necessaria uma fonte tecnica externa para inferir contratos: DTOs, motores e testes do proprio repositorio sao a fonte que possui o comportamento atual. As fontes fora do repositorio usadas neste documento sao somente os issues oficiais acima.

## Como ler os status

- **Implementado**: existe contrato executavel no backend e evidencia de teste.
- **Documentado**: existe rastreamento em `docs/pesquisa-planilha`, mas isso nao implica integracao no fluxo do MVP.
- **Lacuna**: o dado, adaptador, persistencia ou orquestracao necessario ao fluxo ainda nao existe.
- **Decisao**: o produto precisa escolher um contrato antes da implementacao sem alterar a formula do motor.

## Resumo executivo

O backend possui 12 tipos calculaveis e um tipo apenas declarado. O enum inclui Amonia, Carbon Uptake, CO2 fossil, biomassa queimada, fosforo para agua, LUC BRLUC, metais pesados, N2O, nitrate leaching, NO2, operacoes agricolas, pesticidas PestLCI e residuos solidos; somente residuos solidos e marcado como nao calculavel ([`TipoCalculoEmissao.java:5-18`](../../Backend/src/main/java/com/agricycle/p03/emissoes/TipoCalculoEmissao.java#L5-L18)). O catalogo exige que todos os tipos calculaveis tenham motor registrado ([`CatalogoCalculosEmissao.java:56-72`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L56-L72)).

Os motores nao formam, hoje, um inventario integrado. Cada `CadastroEmissao` guarda exatamente um `tipo_calculo` e um `entrada_json` ([`CadastroEmissao.java:37-45`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java#L37-L45)); trocar o tipo sobrescreve esses dois campos ([`CadastroEmissao.java:81-84`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java#L81-L84)). O retorno tambem expoe, no maximo, a entrada do tipo corrente e um resultado ativo ([`EmissaoWorkflow.java:198-232`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java#L198-L232)). Portanto, reutilizar uma aplicacao agricola entre varios motores exige um novo contrato de Ciclo e adaptadores; nao basta reutilizar os DTOs atuais.

O frontend confirma o mesmo limite na experiencia atual. Ele mantem um intake separado para cada tipo ([`emissionsWorkspaceCatalog.ts:30-44`](../../Frontend/src/emissionsWorkspaceCatalog.ts#L30-L44)), pede ao usuario escolher um unico calculo e renderiza apenas o formulario selecionado ([`emissionsWorkspace.tsx:153-184`](../../Frontend/src/emissionsWorkspace.tsx#L153-L184), [`emissionsWorkspace.tsx:219-234`](../../Frontend/src/emissionsWorkspace.tsx#L219-L234)). Cada modulo envia diretamente o DTO do respectivo motor ([`emissionsWorkspaceCatalog.ts:61-220`](../../Frontend/src/emissionsWorkspaceCatalog.ts#L61-L220)). Assim, o frontend existente serve como cliente dos contratos tecnicos, mas nao como modelo para o formulario agricola compartilhado do MVP.

Ha outra incompatibilidade com o autosave definido para o MVP: salvar uma entrada calculavel chama o motor antes de persistir, para validar o objeto completo ([`EmissaoWorkflow.java:103-114`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java#L103-L114)). Um rascunho parcial nao pode ser salvo por esse caminho. A persistencia de rascunho deve ser separada da validacao de conclusao e do calculo, preservando os motores.

## Matriz rastreavel: entrada agricola para motores

| Entrada coletada no Ciclo | Unidade canonica recomendada para o contrato de integracao | Contratos backend atuais | Motores consumidores | Normalizacao/dependencia ja implementada | Saidas relacionadas | Status e lacuna |
| --- | --- | --- | --- | --- | --- | --- |
| Area do talhao ou area do escopo equivalente | `ha` | `Talhao.hectares`; parametro injetado pelo catalogo | Todos os calculaveis, exceto Operacoes, que usa apenas produtividade; Residuos apenas declara `kg/ha` | O catalogo injeta hectares em 11 motores calculaveis ([`CatalogoCalculosEmissao.java:105-225`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L105-L225)) | Totais por talhao e indicadores por ha | **Implementado** para cadastro com talhao. **Lacuna P0** para Inventario/Ciclo sem talhoes, pois `CadastroEmissao.talhao` e obrigatorio ([`CadastroEmissao.java:33-35`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java#L33-L35)). |
| Produtividade da cultura | `t produto/ha` como dado persistido; adaptador explicita conversao para `kg/ha` onde necessario | `Fazenda.produtividadeTonHa` | Todos os calculaveis; Operacoes e PestLCI convertem para `kg/ha` | Injetada pelo catalogo; Operacoes multiplica por 1000 ([`MotorOperacoesAgricolas.java:31-34`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/MotorOperacoesAgricolas.java#L31-L34)); PestLCI tambem ([`MotorPesticidasPestLci.java:44-46`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java#L44-L46)) | Resultados por tonelada ou por kg de produto | **Implementado**, mas hoje pertence a Fazenda, nao ao Ciclo. **Decisao P0**: snapshot de produtividade por Ciclo para impedir que editar a Fazenda altere um recalculo historico. |
| Cultura | identificador de catalogo, com perfil FCR associado | `Talhao.cultura.perfilFcr`; `culturaFcr` opcional nos DTOs | Carbon Uptake, N2O e Nitrate Leaching | Se o DTO nao informar cultura FCR, o catalogo injeta o perfil do talhao ([`CatalogoCalculosEmissao.java:115-123`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L115-L123), [`CatalogoCalculosEmissao.java:176-195`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L176-L195)) | Materia seca, carbono capturado e N de residuos | **Implementado** com talhao. **Lacuna P0** para Ciclo sem talhao e para culturas sem perfil FCR. |
| Rendimento fresco | `kg/ha` | `rendimentoFrescoKgHa` em Carbon Uptake, N2O e Nitrate | Carbon Uptake, N2O, Nitrate Leaching | Carbon Uptake usa diretamente; N2O/Nitrate derivam FCR se N de residuos nao for informado ([`EntradaCarbonUptakeRequest.java:7-12`](../../Backend/src/main/java/com/agricycle/p03/emissoes/carbonouptake/EntradaCarbonUptakeRequest.java#L7-L12), [`MotorN2OAr.java:133-167`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/MotorN2OAr.java#L133-L167), [`MotorNitrateLeaching.java:192-226`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java#L192-L226)) | `kg CO2/ha`, N de residuos, N2O e NO3 | **Implementado** dentro de tres DTOs. **Lacuna P0**: nao ha uma fonte unica nem adaptador; o mesmo valor pode divergir entre motores. |
| Fracao de materia seca | fracao `0..1` | `fracaoMateriaSecaManual` em Carbon Uptake, N2O e Nitrate | Carbon Uptake, N2O, Nitrate Leaching | Zero/nulo usa FCR; Carbon Uptake valida limite unitario ([`MotorCarbonUptake.java:70-85`](../../Backend/src/main/java/com/agricycle/p03/emissoes/carbonouptake/MotorCarbonUptake.java#L70-L85)) | Materia seca, captura e N de residuos | **Implementado** de forma repetida. **Lacuna P1**: normalizacao compartilhada e validacao uniforme para os tres adaptadores. |
| Aplicacao de fertilizante mineral | produto, quantidade e unidade original; normalizado para `kg produto/ha` e `kg N/ha` | `FertilizanteMineralEntrada`; `AplicacaoFertilizante`/`NormalizadorNutrientesFertilizante`; campos agregados de N nos motores de nitrogenio | Amonia, CO2 fossil para ureia/UAN/UAS, N2O, Nitrate, NO2 e Metais Pesados | Amonia converte `L/ha` por densidade e usa composicao de catalogo/manual ([`FertilizanteMineralAmoniaCalculator.java:61-100`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/FertilizanteMineralAmoniaCalculator.java#L61-L100)); o normalizador gera N/P2O5/K2O ([`NormalizadorNutrientesFertilizante.java:16-41`](../../Backend/src/main/java/com/agricycle/p03/fertilizantes/NormalizadorNutrientesFertilizante.java#L16-L41)) | NH3, CO2 fossil, N2O, NO3, NO2 e saldo de metais | **Parcialmente implementado**. **Lacuna P0**: nao existe adaptador unico da aplicacao para todos os DTOs; N2O/Nitrate/NO2 e metais recebem agregados manuais. O controller de fertilizantes apenas lista o catalogo ([`FertilizanteController.java:19-22`](../../Backend/src/main/java/com/agricycle/p03/fertilizantes/FertilizanteController.java#L19-L22)). |
| Aplicacao de manure/esterco | tipo, grupo animal, quantidade, unidade e densidade; derivacoes em `kg N/ha` | `ManureEntrada` na Amonia; onze campos por tipo em Nitrate e NO2; agregado em N2O | Amonia, N2O, Nitrate, NO2 e Metais Pesados | Amonia normaliza `kg/ha`, `t/ha`, `L/ha`, `m3/ha` e aplica coeficiente TAN ([`ManureAmoniaCalculator.java:51-95`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/ManureAmoniaCalculator.java#L51-L95)); Nitrate pondera tipos em campos separados ([`MotorNitrateLeaching.java:157-175`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java#L157-L175)) | NH3, N2O, NO3, NO2 e metais | **Motores implementados**. **Lacuna P0**: o usuario teria de redigitar a mesma aplicacao em formas incompatíveis. |
| Aplicacao de vinhaca | volume e unidade original; normalizado para `m3/ha` e `kg N/ha` | `VinhacaEntrada`; `vinhacaKgNHa`/`nitrogenioVinhacaKgNHa` | Amonia, Nitrate, NO2 e indiretamente N2O | Amonia aceita `m3/ha`, `L/ha` e `mm` e usa teor default se ausente ([`VinhacaAmoniaCalculator.java:25-50`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/VinhacaAmoniaCalculator.java#L25-L50), [`VinhacaAmoniaCalculator.java:53-72`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/VinhacaAmoniaCalculator.java#L53-L72)); NO2 pode derivar N de volume e teor ([`MotorNo2.java:115-132`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/MotorNo2.java#L115-L132)) | NH3, NO3, NO2 e N2O indireto | **Implementado por motor**. **Lacuna P0**: falta normalizador unico e regra de origem para o teor de N. |
| Emissoes de NH3 por origem | `kg NH3/ha` para NO2; o contrato de N2O atual usa nomes sem `/ha` | Resultado de Amonia; campos `amonia*KgNh3Ha` em NO2 e `emissaoNh3*Kg` em N2O | NO2 e N2O indireto | Amonia devolve componentes mineral/vinhaca/manure por ha ([`AmoniaResultado.java:6-13`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/AmoniaResultado.java#L6-L13)); NO2 consome os tres ([`EntradaNo2Request.java:18-23`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/EntradaNo2Request.java#L18-L23)); N2O consome dois agregados ([`EntradaN2OArRequest.java:23-29`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/EntradaN2OArRequest.java#L23-L29)) | NO2 e N2O indireto | **Dependencia matematica implementada, orquestracao ausente**. **Decisao P0**: resolver explicitamente a base de unidade esperada pelo N2O antes do adaptador. |
| Agua e solo para lixiviacao | irrigacao e precipitacao `mm/ano`; argila `%`; raiz `m`; carbono organico conforme contrato tecnico atual | `EntradaNitrateLeachingRequest` | Nitrate Leaching | Manual tem precedencia; precipitacao, argila e Corg podem vir do catalogo regional ([`MotorNitrateLeaching.java:43-53`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java#L43-L53), [`MotorNitrateLeaching.java:304-324`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java#L304-L324)) | `kg NO3/ha/ano`, por talhao e por tonelada | **Implementado**. **Lacuna P1**: contrato agricola precisa registrar origem manual/regional e unidade real do Corg sem expor o DTO tecnico. |
| Fatores de erosao e solo erodido | solo erodido `kg solo/ha/ano`; K, LS, C1, C2, P e R conforme catalogo | `EntradaFosforoAguaRequest` e `EntradaMetaisPesadosRequest` | Fosforo para agua e Metais Pesados | Medicao tem precedencia; na ausencia, ambos repetem a mesma resolucao manual/regional de K, LS, C1, C2 e R ([`MotorFosforoAgua.java:120-166`](../../Backend/src/main/java/com/agricycle/p03/emissoes/fosforoagua/MotorFosforoAgua.java#L120-L166), [`MotorMetaisPesados.java:163-209`](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MotorMetaisPesados.java#L163-L209)) | `kg P/ha/ano` e seis metais para agua | **Implementado em duplicidade**. **Lacuna P1**: produzir um snapshot comum do contexto de erosao e adaptar aos dois motores. |
| Unidade territorial regional | nome canonico do catalogo | string em Fosforo, Metais, Nitrate e PestLCI | Fosforo, Metais, Nitrate, PestLCI | Catalogo normaliza acentos/caixa e carrega 14 fatores de CSV ([`CatalogoFatoresRegionais.java:17-54`](../../Backend/src/main/java/com/agricycle/p03/emissoes/territorializacao/CatalogoFatoresRegionais.java#L17-L54), [`FatorRegional.java:3-16`](../../Backend/src/main/java/com/agricycle/p03/emissoes/territorializacao/FatorRegional.java#L3-L16)) | Fatores regionais e resultados dependentes | **Implementado internamente**. **Lacuna P1**: nao existe endpoint para listar unidades/fatores; Amonia nao reaproveita `SOIL_PH` do catalogo e exige pH explicito. |
| Queima de residuos da cultura | area queimada `ha`, massa combustivel `kg/ha`, tipo e categoria; fracao queimada derivavel | `EntradaBiomassaQueimadaRequest`; campos correlatos em N2O/Nitrate | Biomassa Queimada, N2O, Nitrate | Biomassa valida area contra talhao ([`MotorBiomassaQueimada.java:22-33`](../../Backend/src/main/java/com/agricycle/p03/emissoes/biomassaqueimada/MotorBiomassaQueimada.java#L22-L33)); N2O/Nitrate usam area, hectares produtivos e tipo para FCR | CO, CH4, N2O, NOx e ajuste de N de residuos | **Implementado em contratos separados**. **Lacuna P0**: uma ocorrencia de queima deve alimentar os tres adaptadores sem redigitacao. |
| Mudanca de uso da terra | taxa externa `t CO2/ha/ano` mais fonte, periodo, produto e geografia | `EntradaLucBrlucRequest` | LUC BRLUC | O motor apenas converte a taxa e exige metadados quando positiva ([`MotorLucBrluc.java:23-63`](../../Backend/src/main/java/com/agricycle/p03/emissoes/lucbrluc/MotorLucBrluc.java#L23-L63)) | `kg CO2/ha/ano`, por talhao/ano e por tonelada | **Implementado como adaptador de taxa**. **Lacuna P1**: o backend nao deriva BRLUC de um historico de uso do solo; decidir origem autorizada da taxa no MVP. |
| Metais em fertilizantes, manure e cultura | seis metais em `mg/ha/ano` e teores em `mg/kg materia seca`; rendimento seco `kg/ha/ano` | `EntradaMetaisPesadosRequest`/`MetaisPesadosValores` | Metais Pesados | O motor recebe agregados prontos e calcula erosao, retirada e saldo ([`MotorMetaisPesados.java:58-103`](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MotorMetaisPesados.java#L58-L103)) | Cd, Cu, Pb, Cr, Hg e As em agua/solo | **Motor implementado**. **Lacuna P1**: nao ha adaptador das aplicacoes de fertilizante/manure nem catalogo de teores para produzir os agregados. |
| Operacao agricola e combustivel | resumo em `L/ha`; detalhe em `L/ha`, `kg/ha` ou `L/h`, com rendimento `ha/h` ou `t/h` | `EntradaOperacoesAgricolasRequest`/`OperacaoAgricolaRequest` | Operacoes Agricolas | Escolhe modo detalhado se houver operacoes; converte unidades, densidades, biodiesel e alocacao ([`MotorOperacoesAgricolas.java:31-61`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/MotorOperacoesAgricolas.java#L31-L61), [`MotorOperacoesAgricolas.java:133-196`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/MotorOperacoesAgricolas.java#L133-L196)) | diesel/biodiesel `kg/ha`; emissoes por poluente `kg/ha` e `kg/kg produto` | **Implementado e integrado**. **Decisao P1**: operacoes pertencem a etapa/ciclo e devem ter identidade estavel para edicao, nao apenas posicao na lista. |
| Sistema de alocacao de culturas | anos ou datas, fracao de area, dias e tratamento de carga | `SistemaAlocacaoCulturasRequest` dentro de Operacoes | Operacoes Agricolas | Calculadora compartilhada produz fator por cultura; Operacoes combina fator e ajuste temporal ([`SistemaAlocacaoCulturasRequest.java:7-12`](../../Backend/src/main/java/com/agricycle/p03/alocacao/SistemaAlocacaoCulturasRequest.java#L7-L12), [`MotorOperacoesAgricolas.java:199-220`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/MotorOperacoesAgricolas.java#L199-L220)) | Consumos e emissoes alocados | **Implementado** dentro de Operacoes. **Lacuna P1**: definir se o sistema de culturas e contexto comum do Ciclo, pois tambem influencia area, FCR e simultaneidade. |
| Aplicacao de pesticida | produto/substancia/dose e unidade; valores PestLCI tecnicos em `kg/ha` por compartimento | `EntradaPesticidasPestLciRequest` e DTOs aninhados | Pesticidas PestLCI | Motor escolhe distribuicao inicial ou secundaria e aplica fator regional ([`MotorPesticidasPestLci.java:99-160`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java#L99-L160), [`MotorPesticidasPestLci.java:227-260`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java#L227-L260)) | Emissoes por compartimento `kg/ha`, `kg/talhao`, `kg/kg produto` | **Motor implementado**. **Lacuna P0**: `quantidadeAplicada` e apenas metadado; nao gera os valores PestLCI. Falta fonte/catalogo/importacao para o usuario nao preencher compartimentos tecnicos. |
| Residuo solido | `kg/ha`, tipo catalogado, natureza, tratamento/destino e observacao | `EntradaResiduosSolidosRequest` | Residuos Solidos | Persiste como `DADO_DECLARADO`, sem motor nem resultado calculado ([`EmissaoWorkflow.java:25-26`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java#L25-L26), [`EmissaoWorkflow.java:96-100`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java#L96-L100)) | Fluxo ICV declarado quando houver mapeamento validado; caso catalogado sem fluxo aplicavel, `SEM_PROJECAO_AMBIENTAL` | **Implementado parcialmente como declaracao**. O contrato atual ainda usa tipo livre e nao possui natureza, catalogo versionado ou situacao de projecao. A planilha transporta ate cinco quantidades diretamente para `BR - LCI!C1332:E1336`, sem fator; somente `APLICADO_AO_SOLO` pode usar esse compartimento e o limite de cinco pertence apenas a projecao legada ([`Residuos solidos.md`](Residuos%20Solidos/Residuos%20solidos.md)). |

## Inventario dos contratos e saidas por motor

### 1. Amonia BR

- Entrada: contexto climatico e pH; listas de fertilizantes minerais, manures e vinhacas ([`EntradaAmoniaRequest.java:5-10`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/EntradaAmoniaRequest.java#L5-L10)).
- Unidades: fertilizante aceita `kg/ha` ou `L/ha`; manure aceita `kg/ha`, `t/ha`, `L/ha` ou `m3/ha`; vinhaca aceita `m3/ha`, `L/ha` ou `mm` ([`UnidadeAplicacao.java:3-8`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/UnidadeAplicacao.java#L3-L8)).
- Normalizacao: composicao NPK catalogada/manual, densidade para liquidos, TAN para manure e teor default de N para vinhaca. Clima e pH so sao obrigatorios quando existe fertilizante mineral ([`FertilizanteMineralAmoniaCalculator.java:21-40`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/FertilizanteMineralAmoniaCalculator.java#L21-L40)).
- Saida: componentes mineral/vinhaca/manure em `kg NH3/ha`, total por ha, total do talhao e por tonelada ([`AmoniaResultado.java:6-13`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/AmoniaResultado.java#L6-L13)).
- Testes: conversoes, defaults, catalogo, manure, soma e invalidos em [`AmoniaBrMotorTest.java:20-262`](../../Backend/src/test/java/com/agricycle/p03/emissoes/amonia/AmoniaBrMotorTest.java#L20-L262); workflow HTTP em [`EmissoesDashboardIntegrationTest.java:18-34`](../../Backend/src/test/java/com/agricycle/p03/EmissoesDashboardIntegrationTest.java#L18-L34).

### 2. Carbon Uptake

- Entrada: cultura FCR, rendimento fresco `kg/ha`, fracao seca manual e fracao de carbono ([`EntradaCarbonUptakeRequest.java:7-23`](../../Backend/src/main/java/com/agricycle/p03/emissoes/carbonouptake/EntradaCarbonUptakeRequest.java#L7-L23)).
- Normalizacao: cultura vem do talhao se ausente; fracao seca manual prevalece sobre FCR; carbono ausente/zero usa padrao WFLDB ([`MotorCarbonUptake.java:70-85`](../../Backend/src/main/java/com/agricycle/p03/emissoes/carbonouptake/MotorCarbonUptake.java#L70-L85)).
- Saida: rendimento seco, carbono e captura em `kg CO2/ha`, `kg CO2/talhao` e `kg CO2/t produto` ([`CarbonUptakeResultado.java:8-23`](../../Backend/src/main/java/com/agricycle/p03/emissoes/carbonouptake/CarbonUptakeResultado.java#L8-L23)).
- Lacuna documentada: a pesquisa registra ausencia de cana na lista FCR rastreada ([`Carbon uptake.md:301-312`](Carbon%20Uptake/Carbon%20uptake.md#L301-L312)).

### 3. CO2 fossil

- Entrada: massas totais em `kg` de calcario nao dolomitico, calcario dolomitico, ureia, UAN e UAS ([`EntradaCo2FossilRequest.java:5-11`](../../Backend/src/main/java/com/agricycle/p03/emissoes/co2fossil/EntradaCo2FossilRequest.java#L5-L11)). Campos nulos viram zero e negativos sao rejeitados ([`MotorCo2Fossil.java:29-36`](../../Backend/src/main/java/com/agricycle/p03/emissoes/co2fossil/MotorCo2Fossil.java#L29-L36)).
- Saida: componentes, carbono emitido e CO2 em `kg` total, `kg/ha` e `kg/t produto` ([`Co2FossilResultado.java:6-19`](../../Backend/src/main/java/com/agricycle/p03/emissoes/co2fossil/Co2FossilResultado.java#L6-L19)).
- Decisao: o contrato do Ciclo deve dizer se a quantidade agricola e por ha ou total; o adaptador e responsavel por entregar massa total ao motor atual.

### 4. Biomassa queimada

- Entrada: area queimada `ha`, massa combustivel `kg/ha`, tipo de residuo e categoria de fator ([`EntradaBiomassaQueimadaRequest.java:5-10`](../../Backend/src/main/java/com/agricycle/p03/emissoes/biomassaqueimada/EntradaBiomassaQueimadaRequest.java#L5-L10)).
- Normalizacao: exige area positiva e nao maior que o talhao; aplica fatores catalogados de combustao e emissao.
- Saida: massa queimada e CO2 biogenico, CO, CH4, N2O e NOx em `kg` ([`BiomassaQueimadaResultado.java:6-19`](../../Backend/src/main/java/com/agricycle/p03/emissoes/biomassaqueimada/BiomassaQueimadaResultado.java#L6-L19)). O motor zera CO2 biogenico e preserva NOx por decisao ja rastreada ([`MotorBiomassaQueimada.java:72-75`](../../Backend/src/main/java/com/agricycle/p03/emissoes/biomassaqueimada/MotorBiomassaQueimada.java#L72-L75)).

### 5. Fosforo para agua

- Entrada: solo erodido medido `kg/ha/ano` ou fatores de erosao; teor de P em `kg P/kg solo`; fatores de enriquecimento, transporte e pratica; unidade regional ([`EntradaFosforoAguaRequest.java:5-17`](../../Backend/src/main/java/com/agricycle/p03/emissoes/fosforoagua/EntradaFosforoAguaRequest.java#L5-L17)).
- Normalizacao: medicao prevalece; fatores manuais prevalecem sobre regional; defaults sao usados para teor, enriquecimento, fracao que chega ao rio e pratica ([`MotorFosforoAgua.java:44-67`](../../Backend/src/main/java/com/agricycle/p03/emissoes/fosforoagua/MotorFosforoAgua.java#L44-L67)).
- Saida: `kg P/ha/ano`, `kg P/talhao/ano` e `kg P/t produto` ([`FosforoAguaResultado.java:6-26`](../../Backend/src/main/java/com/agricycle/p03/emissoes/fosforoagua/FosforoAguaResultado.java#L6-L26)).

### 6. LUC BRLUC

- Entrada: taxa `t CO2/ha/ano` e metadados de fonte, periodo, produto e geografia ([`EntradaLucBrlucRequest.java:5-11`](../../Backend/src/main/java/com/agricycle/p03/emissoes/lucbrluc/EntradaLucBrlucRequest.java#L5-L11)).
- Normalizacao: nulo vira zero; taxa positiva exige todos os metadados.
- Saida: `kg CO2/ha/ano`, `kg CO2/talhao/ano` e `kg CO2/t produto` ([`LucBrlucResultado.java:6-17`](../../Backend/src/main/java/com/agricycle/p03/emissoes/lucbrluc/LucBrlucResultado.java#L6-L17)).

### 7. Metais pesados

- Entrada: erosao, seis metais em entrada mineral/manure, rendimento seco, teor da cultura e unidade regional ([`EntradaMetaisPesadosRequest.java:5-21`](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/EntradaMetaisPesadosRequest.java#L5-L21)); o vetor contem Cd, Cu, Pb, Cr, Hg e As ([`MetaisPesadosValores.java:5-12`](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MetaisPesadosValores.java#L5-L12)).
- Normalizacao: entradas ausentes viram zero; fatores de erosao seguem a mesma precedencia de Fosforo; o saldo no solo pode ser negativo, mas entradas negativas sao rejeitadas.
- Saida: por metal, erosao para agua e saldo no solo em `mg/ha/ano`, `kg/ha/ano`, `kg/talhao/ano` e `kg/t produto` ([`MetaisPesadosResultado.java:6-36`](../../Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MetaisPesadosResultado.java#L6-L36)).

### 8. N2O para o ar

- Entrada: N mineral, organico e de residuos em `kg N`; dados FCR; queima; mineralizacao do solo; solo organico; pastejo; NH3 mineral/organico e nitrato lixiviado ([`EntradaN2OArRequest.java:7-30`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/EntradaN2OArRequest.java#L7-L30)).
- Dependencias: pode derivar FCR de cultura/rendimento/queima; usa NH3 para deposicao atmosferica e NO3 para lixiviacao indireta ([`MotorN2OAr.java:28-70`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/MotorN2OAr.java#L28-L70)).
- Saida: N2O direto, indireto e total em `kg`, `kg/ha` e `kg/t produto`, com FracGASF/FracGASM auditaveis ([`N2OArResultado.java:6-30`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/N2OArResultado.java#L6-L30)).
- Decisao critica: os nomes dos campos principais nao indicam `/ha`, enquanto os motores fornecedores emitem por ha. O adaptador deve fixar base e escopo sem mudar a formula.

### 9. Nitrate Leaching

- Entrada: agua/solo, N absorvido, suprimento manual ou N por fonte em `kg N/ha`, pastejo, FCR, queima, mineralizacao e unidade regional ([`EntradaNitrateLeachingRequest.java:7-41`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/EntradaNitrateLeachingRequest.java#L7-L41)).
- Normalizacao: suprimento manual prevalece; caso contrario, o motor pondera cada fonte de N ([`MotorNitrateLeaching.java:157-175`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java#L157-L175)). Precipitacao, argila e Corg podem vir da regiao.
- Saida: NO3 direto, de residuos/solo e total tecnico em `kg NO3/ha/ano`, `kg NO3/talhao/ano` e `kg NO3/t produto` ([`NitrateLeachingResultado.java:6-33`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/NitrateLeachingResultado.java#L6-L33)). O `nitratoLci` preserva apenas o componente direto ([`MotorNitrateLeaching.java:96-103`](../../Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/MotorNitrateLeaching.java#L96-L103)).

### 10. NO2

- Entrada: N mineral e organico por fonte em `kg N/ha`, vinhaca direta ou volume/teor e os tres componentes de NH3 em `kg NH3/ha` ([`EntradaNo2Request.java:5-24`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/EntradaNo2Request.java#L5-L24)).
- Dependencia: subtrai N volatilizado calculado a partir da Amonia ([`MotorNo2.java:28-42`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/MotorNo2.java#L28-L42)). Sem NH3, calcula e gera alerta ([`MotorNo2.java:155-163`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/MotorNo2.java#L155-L163)).
- Saida: `kg NO2/ha`, `kg NO2/talhao` e `kg NO2/t produto` ([`No2Resultado.java:6-28`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/No2Resultado.java#L6-L28)).

### 11. Operacoes agricolas

- Entrada resumida: combustivel total `L/ha` e fracao de biodiesel. Entrada detalhada: nome, tier, consumo, unidade, rendimento, alocacao, anos e equipamento ([`EntradaOperacoesAgricolasRequest.java:8-13`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/EntradaOperacoesAgricolasRequest.java#L8-L13), [`OperacaoAgricolaRequest.java:5-17`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/OperacaoAgricolaRequest.java#L5-L17)).
- Normalizacao: lista detalhada prevalece sobre resumo; aceita `L/ha`, `kg/ha` ou `L/h` com rendimento; converte diesel/biodiesel por densidade, alocacao e fator por poluente.
- Saida: combustiveis `kg/ha` e `kg/kg produto`; emissoes por operacao, poluente e combustivel em `kg/ha` e `kg/kg produto` ([`OperacoesAgricolasResultado.java:6-17`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/OperacoesAgricolasResultado.java#L6-L17), [`EmissaoOperacaoAgricola.java:5-12`](../../Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/EmissaoOperacaoAgricola.java#L5-L12)).

### 12. Pesticidas PestLCI

- Entrada: unidade regional e uma ou mais aplicacoes com metadados, distribuicao inicial e emissoes secundarias em `kg/ha` ([`EntradaPesticidasPestLciRequest.java:5-8`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/EntradaPesticidasPestLciRequest.java#L5-L8), [`PesticidaPestLciAplicacaoRequest.java:5-14`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/PesticidaPestLciAplicacaoRequest.java#L5-L14)).
- Normalizacao: exige ao menos uma aplicacao; para cada compartimento usa distribuicao inicial quando nao nula, senao secundaria; aplica fator regional. Unidade regional ausente zera o fator e gera alerta ([`MotorPesticidasPestLci.java:47-59`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java#L47-L59)).
- Saida: por compartimento e total em `kg/ha`, `kg/talhao` e `kg/kg produto` ([`PesticidasPestLciResultado.java:6-18`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/PesticidasPestLciResultado.java#L6-L18)).
- Lacuna: nao existe servico que transforme produto, substancia, dose e unidade nos valores PestLCI. A dose e preservada no resultado, mas nao entra na soma dos compartimentos ([`MotorPesticidasPestLci.java:149-160`](../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java#L149-L160)).

### 13. Residuos solidos declarados

- Entrada implementada: tipo livre, quantidade positiva em `kg/ha`, tratamento/destino e observacoes ([`EntradaResiduosSolidosRequest.java:10-15`](../../Backend/src/main/java/com/agricycle/p03/emissoes/residuossolidos/EntradaResiduosSolidosRequest.java#L10-L15)). O contrato-alvo acrescenta identificador e versao de catalogo e natureza explicita `APLICADO_AO_SOLO` ou `GERADO_PARA_DESTINO`; `OUTRO` e permitido na Revisao rascunho e pode permanecer em Ciclo concluido, mas bloqueia publicacao.
- Saida: nenhuma emissao calculada. O registro permanece em estado `DADO_DECLARADO`, e tentar calcula-lo retorna erro de negocio ([`EmissaoWorkflow.java:235-249`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java#L235-L249)). Um mapeamento validado pode projeta-lo como fluxo ICV direto com proveniencia declarada, sem Snapshot de motor. Um tipo catalogado `GERADO_PARA_DESTINO` sem fluxo aplicavel fica `SEM_PROJECAO_AMBIENTAL`, nao bloqueia por si so e aparece fora dos totais sem valor zero; `OUTRO` bloqueia publicacao. A Revisao ainda exige ao menos uma contribuicao numerica atual e valida, incluindo zero legitimamente calculado. Caso contrario, a Previa informa `SEM_CONTRIBUICOES_NUMERICAS` sem bloquear autosave ou conclusao e direciona a primeira entrada agricola incompleta; somente a Finalizacao do inventario e bloqueada, sem selecao manual de motor. O dominio nao limita declaracoes; somente o perfil compativel com o workbook bloqueia a projecao quando houver mais de cinco fluxos distintos depois da consolidacao, com diagnostico na Previa e sem truncamento.

## Contrato transversal existente

### Endpoints e estados

O controller permite salvar entrada por rota tipada ou generica, calcular uma entrada previamente salva e salvar/calcular em uma chamada ([`EmissaoController.java:188-203`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java#L188-L203), [`EmissaoController.java:205-333`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java#L205-L333)). Os estados atuais sao `RASCUNHO`, `PRONTO_PARA_CALCULO`, `CALCULADO`, `DADO_DECLARADO` e `ERRO` ([`EstadoCadastroEmissao.java:3-8`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EstadoCadastroEmissao.java#L3-L8)).

Esse fluxo e valido para um formulario completo de um motor. Ele nao representa o Ciclo do MVP: nao ha estado por etapa agricola, completude conjunta de motores, versao de rascunho nem dependencia automatica entre resultados.

### Persistencia e rastreabilidade

Cada calculo cria um novo snapshot e desativa resultados ativos anteriores do mesmo cadastro ([`EmissaoWorkflow.java:256-266`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java#L256-L266)). O snapshot registra fazenda, talhao, cultura, hectares, produtividade, entrada e resultado JSON ([`ResultadoGerado.java:49-100`](../../Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoGerado.java#L49-L100)).

As migracoes persistem entrada/resultado JSON e colunas projetadas para Amonia, Carbon Uptake, CO2, biomassa, fosforo e LUC ([`V2__amonia_br.sql:5-22`](../../Backend/src/main/resources/db/migration/V2__amonia_br.sql#L5-L22), [`V3__carbon_uptake.sql:1-6`](../../Backend/src/main/resources/db/migration/V3__carbon_uptake.sql#L1-L6), [`V4__co2_fossil.sql:1-3`](../../Backend/src/main/resources/db/migration/V4__co2_fossil.sql#L1-L3), [`V5__biomassa_queimada.sql:1-5`](../../Backend/src/main/resources/db/migration/V5__biomassa_queimada.sql#L1-L5), [`V6__fosforo_agua.sql:1-3`](../../Backend/src/main/resources/db/migration/V6__fosforo_agua.sql#L1-L3), [`V7__luc_brluc.sql:1-3`](../../Backend/src/main/resources/db/migration/V7__luc_brluc.sql#L1-L3)). Os motores posteriores dependem do `resultado_json` para o resultado tipado; o projetor cobre todos os 12 tipos e falha se o catalogo ficar incompleto ([`ResultadoEmissaoProjector.java:30-48`](../../Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoProjector.java#L30-L48)).

Isso oferece uma base de auditoria reutilizavel, mas ainda falta associar snapshots a uma revisao de Ciclo/Inventario e preservar varias entradas de motor simultaneamente.

## Desenho recomendado para a integracao

### 1. Contrato agricola canonico

Coletar e versionar a informacao no idioma do Ciclo, sem expor nomes de campos de motor. O contrato de aplicacao, ainda independente da entidade persistente que sera decidida no #14, deve separar:

```text
EntradasAgricolasCiclo
  contextoProducao
    areaEscopoHa, cultura/perfilFcr, rendimentoFrescoKgHa,
    produtividadeTonHa, periodo, fracaoMateriaSeca opcional
  contextoAmbiental
    unidadeTerritorial, clima, precipitacao, solo e overrides com origem
  aplicacoesMinerais[]
    produto, quantidade, unidadeOriginal, densidade/composicao e origem
  aplicacoesOrganicas[]
    tipo, grupoAnimal, quantidade, unidadeOriginal, densidade, N e origem
  aplicacoesVinhaca[]
    volume, unidadeOriginal, teorN e origem
  queimas[]
    area, massaCombustivel, residuo e categoria
  operacoesAgricolas[] / alocacao
  pesticidas[]
    produto, substancia, dose, unidade e valores PestLCI com fonte
  soloErosao, mudancaUsoTerra, residuosSolidos
```

Cada quantidade deve preservar `valor informado + unidade original + valor canonico + regra/fonte da conversao`. Isso e necessario porque Amonia ja aceita quatro bases de aplicacao, CO2 fossil recebe massa total e os motores de nitrogenio alternam entre `kg N`, `kg N/ha`, `kg NH3/ha` e `kg NO3` ([`FertilizanteMineralEntrada.java:5-13`](../../Backend/src/main/java/com/agricycle/p03/emissoes/amonia/FertilizanteMineralEntrada.java#L5-L13), [`EntradaCo2FossilRequest.java:5-10`](../../Backend/src/main/java/com/agricycle/p03/emissoes/co2fossil/EntradaCo2FossilRequest.java#L5-L10), [`EntradaN2OArRequest.java:7-29`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/EntradaN2OArRequest.java#L7-L29), [`EntradaNo2Request.java:5-23`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/EntradaNo2Request.java#L5-L23)).

### 2. Seam entre Ciclo e motores

Nao fazer o agregado de Ciclo depender de `CadastroEmissao`. Hoje o catalogo calcula recebendo essa entidade e extrai dela Talhao, Fazenda, hectares, produtividade e FCR ([`CatalogoCalculosEmissao.java:75-99`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L75-L99), [`CatalogoCalculosEmissao.java:105-225`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L105-L225)). Essa dependencia impede o caminho sem Talhoes e mistura contexto historico com entidade mutavel.

A seam minima recomendada e:

```text
ContextoExecucaoMotor(areaHa, produtividadeTonHa, perfilFcr)

AdaptadorEntradaMotor<E>
  tipo(): TipoCalculoEmissao
  adaptar(EntradasAgricolasCiclo, ResultadosPreRequisitos): AdaptacaoMotor<E>

AdaptacaoMotor<E>
  entrada: E                  // DTO atual, sem mudar formula
  versaoAdaptador: String
  conversoes/proveniencia[]
  pendencias[]
```

`CatalogoCalculosEmissao` deve receber `ContextoExecucaoMotor` para invocar os motores. O workflow legado pode continuar criando esse contexto a partir de `CadastroEmissao`, mantendo as rotas atuais compativeis, enquanto o novo orquestrador cria o mesmo contexto a partir do snapshot do Ciclo. Os motores e seus DTOs permanecem inalterados.

### 3. Ordem explicita de execucao

O plano nao e uma lista plana. A ordem minima e:

```text
normalizar contexto e aplicacoes uma vez
  -> executar Amonia
  -> executar Nitrate Leaching
  -> adaptar NO2 com os componentes de Amonia
  -> adaptar N2O com Amonia e Nitrate, apos fechar a base de unidades

em paralelo, quando as entradas existirem:
  Carbon Uptake, CO2 fossil, Biomassa queimada, Fosforo,
  LUC BRLUC, Metais, Operacoes e PestLCI

registrar Residuos Solidos como dado declarado, sem motor
```

Essa ordem decorre dos contratos atuais: NO2 recebe tres componentes de NH3 ([`EntradaNo2Request.java:18-23`](../../Backend/src/main/java/com/agricycle/p03/emissoes/no2/EntradaNo2Request.java#L18-L23)); N2O recebe NH3 e nitrato ([`EntradaN2OArRequest.java:23-29`](../../Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/EntradaN2OArRequest.java#L23-L29)). O encadeamento deve copiar resultados calculados, nunca pedir os mesmos valores novamente ao usuario.

### 4. Resultado da adaptacao antes do resultado ambiental

Persistir ou tornar auditavel, junto ao futuro snapshot do Ciclo, a entrada canonica, o DTO produzido para cada motor, `versaoAdaptador`, conversoes/defaults e `versaoMotor`. O snapshot atual ja conserva o JSON de entrada, o JSON de resultado e a versao do motor ([`ResultadoGerado.java:9-47`](../../Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoGerado.java#L9-L47)); falta distinguir alteracao de mapeamento de alteracao de formula.

## Lacunas priorizadas para a primeira fatia vertical

### P0 - bloqueiam o caminho Ciclo para resultados

1. **Persistencia multi-motor por Ciclo.** Criar um agregado ou conjunto de entidades em que um Ciclo mantenha entradas agricolas, adaptacoes por motor e varios resultados. Nao reutilizar `CadastroEmissao.tipoCalculo + entradaJson` como armazenamento do Ciclo, pois ele comporta apenas um motor.
2. **Autosave de rascunho incompleto.** Separar persistencia de rascunho da validacao de conclusao. Hoje `salvarEntrada` executa o motor e rejeita objeto parcial. O motor deve continuar sendo chamado somente no gate de validacao/conclusao ou em uma pre-validacao explicita.
3. **Adaptadores de entrada compartilhada.** Materializar uma camada que transforme Aplicacao de fertilizante, Aplicacao organica/vinhaca, Queima, Producao/cultura e Contexto de solo nos DTOs atuais. Os DTOs e formulas dos motores nao precisam mudar.
4. **Orquestracao de dependencias.** Executar Amonia antes de NO2/N2O e Nitrate antes do componente indireto de N2O, copiando saidas com unidade e escopo explicitos. Hoje esses valores sao campos manuais independentes.
5. **Escopo sem talhao.** Definir a fonte de area/cultura quando o Inventario opera sem talhoes; o cadastro atual exige um `talhao_id` e o catalogo deriva dele hectares e FCR.
6. **Fonte PestLCI utilizavel.** Definir catalogo, importacao ou servico que produza os compartimentos tecnicos a partir da aplicacao agricola. Sem isso, o motor existe, mas o usuario nao consegue alimenta-lo apenas com produto e dose.

### P1 - necessarias para cobrir todos os motores sem redigitacao

1. **Snapshot de contexto do Ciclo.** Cultura, produtividade, area, periodo e localizacao precisam ser versionados junto ao Ciclo, mesmo quando vierem da Fazenda/Talhao.
2. **Catalogo regional via API.** Expor lista canonica de unidades territoriais e registrar a origem manual/regional de cada fator. Reaproveitar pH regional para Amonia somente por adaptador e com regra explicita.
3. **Normalizacao unica de fertilizantes, manure e vinhaca.** Preservar a unidade informada e gravar valores canonicos derivados. Evitar que cada motor receba agregados digitados separadamente.
4. **Adaptador de metais pesados.** Derivar entradas minerais/manure e retirada pela cultura a partir dos insumos do Ciclo ou declarar, no gate do MVP, quais valores continuarao tecnicos/manuais.
5. **Origem da taxa LUC BRLUC.** Definir se sera entrada tecnica manual com metadados ou resultado de um servico externo futuro. O motor atual nao calcula a taxa.
6. **Contrato de consolidacao.** Resultados usam poluentes, bases e periodos diferentes. A previa deve agrupar por fluxo/unidade e nunca somar indiscriminadamente NH3, NO2, N2O, NO3, P, metais, pesticidas e CO2.

### P2 - robustez e evidencia de entrega

1. Testar, em integracao, que uma unica aplicacao gera entradas consistentes para todos os motores consumidores.
2. Testar ordem, invalidacao e recalculo das dependencias Amonia -> NO2/N2O e Nitrate -> N2O.
3. Testar rascunho parcial, conclusao, edicao de Ciclo calculado e novo snapshot sem alterar versoes antigas.
4. Registrar no resultado consolidado a versao do adaptador alem da `versaoMotor`, para distinguir mudanca de mapeamento de mudanca de formula.

## Plano de implementacao e arquivos

O primeiro incremento pode ser implementado sem aguardar a persistencia completa do #14, desde que permaneça como camada pura e testada:

1. **Desacoplar o contexto de execucao.** Criar `Backend/src/main/java/com/agricycle/p03/emissoes/ContextoExecucaoMotor.java`; adaptar `CatalogoCalculosEmissao.java` para aceitar o novo valor e manter uma ponte legada a partir de `CadastroEmissao`. Cobrir o caminho com e sem Talhao em `Backend/src/test/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissaoTest.java`.
2. **Criar os tipos agricolas compartilhados.** Adicionar records pequenos em `Backend/src/main/java/com/agricycle/p03/ciclos/entradas/`, sem anotacoes JPA e sem regras de formula. Comecar por contexto de producao, fertilizante mineral, manure/vinhaca, queima e contexto ambiental, pois esses grupos alimentam mais de um motor.
3. **Criar um adaptador por motor.** Adicionar `Backend/src/main/java/com/agricycle/p03/ciclos/adaptadores/AdaptadorEntradaMotor.java` e implementacoes por tipo. Reutilizar `NormalizadorNutrientesFertilizante`, `CatalogoFatoresRegionais` e `CalculadoraAlocacaoCulturas` em vez de duplicar conversoes ([`NormalizadorNutrientesFertilizante.java:8-41`](../../Backend/src/main/java/com/agricycle/p03/fertilizantes/NormalizadorNutrientesFertilizante.java#L8-L41), [`CatalogoFatoresRegionais.java:17-54`](../../Backend/src/main/java/com/agricycle/p03/emissoes/territorializacao/CatalogoFatoresRegionais.java#L17-L54), [`CalculadoraAlocacaoCulturas.java:16-99`](../../Backend/src/main/java/com/agricycle/p03/alocacao/CalculadoraAlocacaoCulturas.java#L16-L99)).
4. **Materializar o plano de dependencias.** Criar `Backend/src/main/java/com/agricycle/p03/ciclos/calculo/PlanoExecucaoMotores.java` e `OrquestradorMotoresCiclo.java`. A primeira prova vertical deve alimentar Amonia -> NO2 e Amonia/Nitrate -> N2O, com conversoes assertadas. Nao consolidar poluentes nesse componente; isso pertence ao #17.
5. **Integrar persistencia e API depois do #14.** A futura migracao, entidades e controller de Ciclo devem armazenar a entrada canonica e snapshots por motor, sem reutilizar `cadastros_emissao` como agregado multi-motor. Os endpoints antigos de `EmissaoController` podem continuar como compatibilidade ate o frontend migrar ([`EmissaoController.java:188-333`](../../Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java#L188-L333)).
6. **Trocar o intake tecnico do frontend.** Criar modelos de formulario agricola por contexto/Etapa em `Frontend/src/ciclos/` e uma unica API de rascunho/conclusao quando o contrato do #14/#17 existir. Remover a redigitacao entre os modulos sem apagar os intakes legados ate haver paridade. A base atual e React/TypeScript/Vite e ja possui Vitest; o desenho nao exige dependencia nova ([`Frontend/package.json:6-25`](../../Frontend/package.json#L6-L25)).

O backend atual usa Java 21, Spring Boot 3.5, JPA, Flyway e validation ([`pom.xml:7-22`](../../Backend/pom.xml#L7-L22), [`pom.xml:24-67`](../../Backend/pom.xml#L24-L67)). Records, componentes Spring e testes existentes bastam para a camada proposta; nenhuma biblioteca adicional e necessaria para a primeira prova.

## Riscos e decisoes que o contrato de dominio ainda precisa fechar

1. Qual e a base canonica para quantidades do Ciclo: por hectare, total do escopo ou ambas com origem preservada?
2. Um Ciclo sem talhao usa area total da Fazenda, hectares produtivos ou uma area de escopo informada no Inventario?
3. A produtividade pertence ao Ciclo/cultura ou continua herdada da Fazenda apenas como valor inicial?
4. Quais aplicacoes e operacoes pertencem a uma Etapa agricola e quais pertencem ao Ciclo inteiro?
5. Como representar aplicacoes compartilhadas sem perder tipo, unidade original, densidade, composicao e origem dos defaults?
6. Para N2O, os campos sem sufixo `/ha` serao adaptados como totais do escopo ou como valores por hectare convertidos antes da chamada?
7. Qual fonte de dados PestLCI e aceita para o primeiro MVP local?
8. Quais resultados entram na previa e no PDF/ICV apenas como fluxo individual, sem conversao para um indicador comum?

Riscos de implementacao que devem permanecer visiveis:

- **Divergencia silenciosa de unidade:** nomes sem `/ha` em N2O nao autorizam inferir a base. O teste do adaptador deve falhar ate a decisao 6 estar fechada.
- **Mudanca retroativa de contexto:** area, cultura e produtividade lidas diretamente de Fazenda/Talhao podem alterar um recalculo historico; o Ciclo precisa fornecer um snapshot imutavel ao `ContextoExecucaoMotor`.
- **Parcial confundido com zero:** varios motores convertem nulo em zero. O rascunho deve preservar `nao informado` e somente o gate de conclusao pode aplicar defaults permitidos.
- **PestLCI tecnicamente inalcançavel:** dose/produto nao bastam para calcular os compartimentos. Nao liberar a conclusao desse modulo sem fonte/importacao rastreavel.
- **Consolidacao dimensionalmente invalida:** manter cada fluxo e unidade separados ate o #17 definir qualquer conversao ou indicador agregado.

## Criterios de aceite da primeira prova vertical

1. Uma unica aplicacao de fertilizante mineral, com quantidade e unidade original, gera DTOs coerentes para todos os motores consumidores aplicaveis sem redigitacao; cada conversao e origem fica inspecionavel.
2. Uma unica aplicacao de manure/vinhaca e uma unica ocorrencia de queima alimentam todos os adaptadores correspondentes; alterar a entrada canonica invalida todos os DTOs/resultados derivados.
3. `ContextoExecucaoMotor` executa a mesma fixture com Talhao e sem Talhao, sem mudar os resultados matematicos quando area, produtividade e FCR sao equivalentes.
4. Amonia executa antes de NO2/N2O e Nitrate antes de N2O; nenhum campo derivavel de NH3/NO3 e solicitado novamente ao usuario.
5. Os testes comparam cada DTO adaptado e o resultado de cada motor com uma chamada direta ao contrato legado para a mesma fixture. A saida deve ser identica; somente a origem do DTO muda.
6. Rascunho parcial pode ser serializado sem invocar motor. Conclusao ou pre-validacao explicita continua rejeitando entradas obrigatorias ausentes.
7. A suite de completude falha quando um novo valor de `TipoCalculoEmissao` calculavel nao possui adaptador, do mesmo modo que o catalogo atual falha quando falta motor ([`CatalogoCalculosEmissao.java:56-72`](../../Backend/src/main/java/com/agricycle/p03/emissoes/CatalogoCalculosEmissao.java#L56-L72)).
8. Residuos Solidos permanece `DADO_DECLARADO`; nenhuma emissao artificial e criada, mas uma declaracao com identidade e compartimento validados pode originar um fluxo ICV direto.

## Cobertura de testes encontrada

- Ha testes unitarios para os 12 motores calculaveis e para os tres suportes compartilhados: catalogo regional, normalizador de fertilizantes e calculadora de alocacao.
- Ha testes HTTP de Amonia, Carbon Uptake, CO2, biomassa, fosforo, LUC, metais, N2O, Nitrate e NO2 em [`EmissoesDashboardIntegrationTest.java:18-413`](../../Backend/src/test/java/com/agricycle/p03/EmissoesDashboardIntegrationTest.java#L18-L413).
- Operacoes, PestLCI e residuos possuem suites de integracao proprias ([`OperacoesAgricolasIntegrationTest.java:16-111`](../../Backend/src/test/java/com/agricycle/p03/OperacoesAgricolasIntegrationTest.java#L16-L111), [`PesticidasPestLciIntegrationTest.java:16-79`](../../Backend/src/test/java/com/agricycle/p03/PesticidasPestLciIntegrationTest.java#L16-L79), [`ResiduosSolidosIntegrationTest.java:17-85`](../../Backend/src/test/java/com/agricycle/p03/ResiduosSolidosIntegrationTest.java#L17-L85)).
- O construtor do projetor exige que seu catalogo cubra os 12 tipos calculaveis ([`ResultadoEmissaoProjector.java:30-48`](../../Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoProjector.java#L30-L48)). O teste unitario projeta explicitamente 11 tipos, de Amonia a PestLCI ([`ResultadoEmissaoProjectorTest.java:55-203`](../../Backend/src/test/java/com/agricycle/p03/emissoes/ResultadoEmissaoProjectorTest.java#L55-L203)); Operacoes nao possui fixture explicita nesse teste, embora sua projecao exista e o caminho HTTP seja coberto pela suite de integracao. Adicionar a fixture de Operacoes e uma lacuna P2 de cobertura, nao de motor.
- Nao foi encontrado teste de uma unica entrada agricola alimentando mais de um motor, porque esse contrato ainda nao existe.

## Verificacao final contra a codebase

- Tipos calculaveis conferidos no enum e comparados com o catalogo: 12 calculaveis e 1 dado declarado.
- DTO de entrada, motor, resultado e teste conferidos para cada tipo.
- Dependencias de Fazenda/Talhao/Cultura conferidas no catalogo e nas entidades.
- Normalizacoes compartilhadas conferidas no catalogo regional, fertilizantes e alocacao.
- Persistencia conferida nas entidades, workflow e migracoes V1 a V8.
- Suite backend completa executada no baseline auditado: `mvn -q test` passou 121/121 testes em 29 suites, com 0 falhas, 0 erros e 0 skips, usando H2 e aplicando Flyway V1-V8. Isso valida o comportamento atual; nao valida PostgreSQL real nem a integracao multi-motor ainda inexistente.
- Links locais e intervalos de linha deste Markdown foram verificados programaticamente contra os arquivos do worktree.
- Nenhuma formula, constante, fator ou implementacao de motor foi alterada por esta pesquisa.
