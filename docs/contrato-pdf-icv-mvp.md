# Contrato real de PDF e ICV para o primeiro MVP

## Contextualização da preparação em 13/10/2026

Este documento conserva a pesquisa, o contrato proposto e as lacunas datadas do #18; não é inventário atualizado de um exportador. A geração de PDF/ICV continua indisponível no percurso integrado. Preparação de metadados, qualidade, prontidão e finalização são capacidades distintas de gerar arquivos.

A [spec de simplificação](specs/simplificacao-preenchimento-fatores-personalizados.md), a [matriz corrente](implementacao/matriz-fatores-personalizados.md) e a [entrega #65](implementacao/issue-65.md) substituem as antigas exigências de citação no preenchimento/completude. O contrato aceita os 39 campos históricos, mas considera 36 ativos: 21 metadados, seis campos de fluxo de referência e nove de qualidade por contribuição. `metadados.fonte`, `metadados.referencias` e `qualidade.fonte` permanecem aceitos/preservados para compatibilidade, fora da interface, das pendências e dos contadores; ausência de citação não cria um gate de finalização. Unidade SI, produto/quantidade de referência, coberturas, notas, tipo e incerteza conservam seus critérios reais, sem defaults fabricados.

As referências obrigatórias observadas no workbook e os campos de fontes/referências propostos abaixo para manifesto, Snapshot ou PDF são evidência estrutural e proveniência técnica/histórica, sem autorizar sua cobrança como entrada nova. Um futuro exportador deve conservar referências automáticas, versões, autoria, escopo e fontes textuais existentes, representando ausência de citação sem inventar bibliografia. A regra de não remover o envelope técnico por seleção de módulo continua válida, sem reintroduzir bloqueios exclusivos por fonte textual ausente.

Para LUC, a [entrega #60](implementacao/issue-60.md) mantém a taxa externa anual sem referência automática: positivo exige período, produto e geografia; zero explícito dispensa esses metadados. `fonteLuc` é histórico opcional. Esta contextualização não altera fórmulas, mapeamentos, hashes, oráculos, bases temporais ou exigências técnicas de um formato futuro e não reescreve testes antigos nem certifica exportação ou PostgreSQL nativo.

## Objetivo e base da pesquisa

Este documento responde ao [issue #18 - Definir o contrato real de PDF e ICV do primeiro MVP](https://github.com/moments342/AgriCycle-Calc/issues/18), consultado aberto, sem comentarios, em 2026-09-02 (America/Cuiaba). A ponta remota de `origin/main` confirmada na mesma consulta foi [`d758873f7b910b4481f6fccf5cbfba34923efff5`](https://github.com/moments342/AgriCycle-Calc/commit/d758873f7b910b4481f6fccf5cbfba34923efff5). Esse merge acrescentou apenas o [mapa de entradas compartilhadas do MVP](https://github.com/moments342/AgriCycle-Calc/blob/d758873f7b910b4481f6fccf5cbfba34923efff5/docs/pesquisa-planilha/Mapa%20de%20entradas%20compartilhadas%20do%20MVP.md); o codigo executavel auditado e identico ao pai `00d83455dfb52abaa7ac5ac796aaea3a79a6f788` usado por este worktree.

Tambem foram auditadas fontes primarias locais que ainda nao pertencem a essa revisao:

- a planilha ignorada `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9A2373172FCB05CD200376A93E013AC790FB89EAD97D6DD8E8F96917EDE9F6EC`;
- `CONTEXT.md`, os ADRs 0009, 0010, 0011 e 0013 e a especificacao `docs/specs/prototipo-novo-fluxo-inventario.md`, todos locais e ainda nao versionados no checkout no momento da pesquisa;
- o prototipo local `prototype-front-flow-a`, tambem nao versionado no checkout.

Essas fontes locais sao citadas como evidencia de produto ou planilha, mas seu estado nao deve ser confundido com capacidade publicada em `origin/main`.

O objetivo e separar:

- **implementado**: comportamento executavel na aplicacao atual;
- **especificado**: comportamento registrado em codigo, testes ou documentacao do repositorio, ainda que esteja apenas no prototipo;
- **inferido**: consequencia sustentada pelas fontes, mas ainda nao decidida como contrato;
- **recomendado**: contrato proposto para o primeiro MVP local;
- **ausente**: capacidade necessaria que nao existe ou nao esta definida.

Nenhuma formula ou constante de motor e alterada por este contrato. A camada de exportacao deve consumir resultados persistidos, nunca recalcular um motor.

## Conclusao executiva

Hoje nao existe PDF ou ICV real. Nao ha endpoint de exportacao, gerador, template, dependencia PDF ou teste de arquivo. O frontend tambem so consome JSON e nao possui chamada de download (`Backend/pom.xml:24-68`, `Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java:34-351`, `Frontend/src/api.ts:29-45`, `Frontend/src/api.ts:47-233`). No prototipo versionado, as ocorrencias de `.pdf` sao nomes simulados de documentos da Fazenda. O prototipo local `prototype-front-flow-a` mostra `Relatorio PDF`, `PDF/A` e `CSV + JSON`, mas seus botoes usam `fake-open`; isso e uma hipotese visual, nao um arquivo nem um contrato executavel (`prototype-front-flow-a/app.js:506-531`).

Ha, entretanto, uma base importante para rastreabilidade: cada resultado guarda tipo de calculo, versao do motor, contexto congelado de Fazenda, Talhao e cultura, hectares, produtividade, JSON de entrada, JSON de resultado, status, alertas e data de criacao (`Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissao.java:23-68`, `Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissao.java:139-145`). A projecao cobre os 12 tipos calculaveis e preserva o resultado completo em JSON (`Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoProjector.java:30-48`, `Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoProjector.java:220-241`).

Essa base ainda nao basta para uma entrega real porque:

1. o cadastro atual representa um unico tipo de calculo por vez e guarda um unico `entrada_json`, nao um Inventario com varios Ciclos e motores (`Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java:25-59`, `Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java:81-85`);
2. Projeto, Inventario, Ciclo, revisao do Ciclo e revisao do Inventario nao existem no modelo persistente auditado;
3. a planilha possui linhas ICV para amonia, combustiveis e residuos solidos, mas o adaptador entre os resultados tipados atuais e essas linhas nao existe; outros mapeamentos continuam incompletos ou exigem consolidacao entre motores;
4. resultados antigos ficam inativos internamente, mas so o resultado ativo e consultado e nao ha endpoint de historico (`Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java:198-207`, `Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java:256-265`, `Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoRepository.java:9-15`);
5. a data de geracao existe na entidade, mas nao aparece na resposta publica, que tambem nao expoe os snapshots completos (`Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissao.java:144-191`, `Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoResponse.java:32-81`).

O contrato recomendado e gerar **PDF/A-2b e pacote Agricycle ICV v1 a partir do mesmo snapshot imutavel de uma revisao finalizada do Inventario**. O PDF/A e a entrega humana. O ICV local e um ZIP aberto e inspecionavel, contendo `manifest.json`, `snapshot.json`, `fluxos.csv`, `declaracoes.csv` e `checksums.sha256`. Ele e explicitamente o formato proprio **Agricycle ICV v1**, nao ILCD/eILCD, openLCA ou EcoSpold. Resultados parciais permanecem apenas como previa na interface; nenhum PDF/ICV e gerado enquanto houver Ciclo pendente, resultado atual invalido ou fluxo obrigatorio sem mapeamento validado (`CONTEXT.md:109-130`, `docs/adr/0009-resultados-distinguem-previa-e-consolidado.md:3-5`, `docs/adr/0010-exportacoes-combinam-escopo-e-conteudo.md:3-5`, `docs/specs/prototipo-novo-fluxo-inventario.md:71-82`).

## Inventario das capacidades atuais

### Geradores, endpoints, templates, schemas e testes

| Item | Classificacao | Evidencia |
| --- | --- | --- |
| Gerador PDF | **Ausente** | O `pom.xml` contem web, validacao, JPA, seguranca, actuator, Flyway e bancos, mas nenhuma biblioteca PDF ou HTML para PDF (`Backend/pom.xml:24-68`). |
| Endpoint PDF ou ICV | **Ausente** | O controller de emissoes lista, cria, salva entradas, calcula, arquiva e busca cadastros, sem rota de exportacao (`Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java:46-55`, `Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java:188-203`, `Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoController.java:336-345`). |
| Download no frontend | **Ausente** | O cliente sempre trata respostas de sucesso como JSON e o catalogo de chamadas termina nos calculos e dashboards (`Frontend/src/api.ts:29-45`, `Frontend/src/api.ts:217-233`). |
| Template de relatorio | **Ausente** | A busca reproduzivel ao fim deste documento nao encontra template ou view de PDF. |
| Referencia de linhas ICV | **Especificada em ativo local** | A planilha tem 30 abas; `BR - LCI` ocupa `A1:K1677`, distingue valores por hectare e por kg de produto e mantem metadados de qualidade por fluxo (`Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, abas `BR - LCI!C795:K1677` e `Metadata!A1:J62`). Isso nao e gerador nem schema de arquivo. |
| Exemplo de exportacao valida | **Ausente** | O workbook local contem valores cacheados como `#DIV/0!`, `#N/A` e `[Select]` em linhas ICV; portanto ele e referencia estrutural e de formulas, nao um exemplo aprovavel de entrega final (`BR - LCI!C795:K805`, `BR - LCI!C1325:J1340`). |
| Hipotese visual de formato | **Especificada apenas no prototipo local** | `prototype-front-flow-a` mostra PDF/A e ICV `CSV + JSON`, mas as acoes sao `fake-open` e nao geram bytes (`prototype-front-flow-a/app.js:506-531`). As fontes atuais nao definem o nivel PDF/A nem schema externo; este documento recomenda PDF/A-2b e um schema Agricycle proprio para fechar essa lacuna. |
| Schema de resultado por motor | **Implementado** | `ResultadoEmissaoResponse` projeta 12 resultados tipados com versao, detalhes e alertas (`Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoResponse.java:32-81`, `Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoResponse.java:83-245`). |
| Snapshot de entrada e resultado | **Implementado** | O projector serializa o resultado, captura a versao do motor e persiste a entrada e o contexto corrente (`Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoProjector.java:220-231`, `Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoGerado.java:49-101`). |
| Teste de PDF/ICV | **Ausente** | Nao ha teste que valide MIME type, assinatura PDF, nome de arquivo, CSV, ZIP ou download. |
| Teste de invalidacao e recalculo | **Implementado** | Alterar a entrada remove o resultado da resposta ate novo calculo (`Backend/src/test/java/com/agricycle/p03/FluxoP03IntegrationTest.java:126-132`). |
| Preservacao de snapshot | **Implementado parcialmente** | Alterar a Fazenda depois do calculo nao muda o resultado ja persistido (`Backend/src/test/java/com/agricycle/p03/FluxoP03IntegrationTest.java:114-124`). O snapshot nao inclui Projeto, Inventario, Ciclo, responsavel ou revisao. |
| Consolidacao de todos os motores | **Ausente** | O dashboard atual filtra somente `AMONIA_BR` e soma metricas NH3 (`Backend/src/main/java/com/agricycle/p03/dashboards/DashboardService.java:47-53`, `Backend/src/main/java/com/agricycle/p03/dashboards/DashboardService.java:65-74`). |

### O que a planilha realmente especifica

O workbook local nao define um arquivo de intercambio pronto, mas oferece evidencia primaria que deve orientar o adaptador:

- `BR - LCI!C795:K795` separa, por fluxo, `For 1 ha`, `For 1 kg`, cinco dimensoes da Pedigree Matrix (`Reliability`, `Completeness`, `Temporal differences`, `Geographical differences`, `Further technological differences`) e comentarios;
- `BR - LCI!C12:E15` mostra que o inventario tambem cobre saidas para tecnosfera, fluxo de referencia e entradas ambientais; `fluxos.csv` nao pode representar somente emissoes;
- `BR - LCI!D796 = 'BR - Calc'!E24 + 'BR - Calc'!D46 + 'BR - Calc'!I40` define a linha `Amonia - NH3`, enquanto `E796 = D796 / $D$14` normaliza por kg de produto;
- `BR - LCI!D786:D791` recebe seis combustiveis de `Input Data!I925:I930`, incluindo `Diesel (BX)`;
- `BR - LCI!D1332:D1336` recebe cinco quantidades `Solid Waste` de `BR - Calc!C313:C317`; sao declaracoes no ICV, nao evidencia de um motor de emissao;
- a aba `Metadata!A1:J62` marca como obrigatorios identificacao e administracao do dataset, referencias, coberturas temporal, tecnologica e geografica, representatividade, abordagem, cutoff, agregacao, fronteira, validacao, qualidade e varios metadados por fluxo; nela, unidade SI, regiao, compartimentos, dados ausentes, tipo de dado e incerteza por fluxo tambem aparecem como obrigatorios.

Logo, exportar apenas `nome + valor + unidade` seria insuficiente. O contrato precisa representar os metadados gerais, a qualidade por fluxo e a diferenca entre valor ausente, placeholder, erro e zero calculado. Nenhum valor `#DIV/0!`, `#N/A` ou `[Select]` e elegivel para uma exportacao final.

### Estados e invalidacao

O backend possui os estados `RASCUNHO`, `PRONTO_PARA_CALCULO`, `CALCULADO`, `DADO_DECLARADO` e `ERRO` (`Backend/src/main/java/com/agricycle/p03/emissoes/EstadoCadastroEmissao.java:3-8`). Salvar uma entrada calculavel valida a entrada, muda o estado para pronto e desativa resultados anteriores; calcular cria um novo snapshot ativo (`Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java:103-133`). Residuos solidos sao a excecao: ficam como dado declarado, sem resultado calculado (`Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java:25-26`, `Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java:96-100`).

O prototipo especifica conclusao explicita do Ciclo e impede forjar um resultado por deep link incompleto (`prototype-front-inventory-flow/tests/navigation.test.mjs:543-556`). Ele tambem separa as areas **Resultados** e **Exportacoes**, e afirma que encerrar o cadastro com restante pendente nao gera resultado final nem exportacao naquele momento (`prototype-front-inventory-flow/app.js:1063-1068`, `prototype-front-inventory-flow/app.js:1120-1125`). Isso define uma fronteira de UX, mas nao define ainda o gate de um Inventario final.

## Matriz de saidas e aderencia ao ICV

Esta matriz distingue resultado de motor de linha ICV. Um resultado calculado nao pode ser promovido automaticamente a ICV quando a documentacao da planilha exige soma, fallback, conversao ou compartimento especifico.

| Motor ou dado | Capacidade atual | Regra ICV documentada | Situacao para o MVP |
| --- | --- | --- | --- |
| Amonia | O motor soma fertilizantes, vinhaca e manure em `totalHa` e publica total por hectare e por tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/amonia/MotorAmoniaBr.java:31-40`, `Backend/src/main/java/com/agricycle/p03/emissoes/amonia/MotorAmoniaBr.java:52-61`, `Backend/src/main/java/com/agricycle/p03/emissoes/amonia/AmoniaResultado.java:6-13`). | `BR - LCI!D796 = 'BR - Calc'!E24 + 'BR - Calc'!D46 + 'BR - Calc'!I40` soma estruturalmente os mesmos tres componentes; `E796 = D796 / $D$14` normaliza por kg de produto. | **Regra de linha especificada; adaptador ausente**. Reconciliar `totalKgNh3Ha` com `D796` e converter/testar `porToneladaKgNh3 / 1000` contra `E796`, preservando produto de referencia; registrar compartimento/base e nao duplicar total e componentes. |
| Carbon uptake | Captura em `kg CO2/ha`, por Talhao e por tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/carbonouptake/CarbonUptakeResultado.java:8-23`). | `BR - LCI!D30 = E222`, com valor positivo e nome `CO2, in air` (`docs/pesquisa-planilha/Carbon Uptake/Carbon uptake.md:40-60`). | **Mapeamento direto com semantica especial**. Preservar o numero positivo e registrar direcao `REMOCAO_DO_AR`; nao inverter sinal silenciosamente. |
| CO2 fossil | Total, por hectare e por tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/co2fossil/Co2FossilResultado.java:6-19`). | `BR - LCI!D800 = E201`; a coluna por produto divide por `D14` (`docs/pesquisa-planilha/CO2/CO2 calcario e ureia.md:52-64`). | **Mapeamento direto**, sujeito a normalizacao explicita. |
| Biomassa queimada | CO2 biogenico, CO, CH4, N2O e NOx em kg (`Backend/src/main/java/com/agricycle/p03/emissoes/biomassaqueimada/BiomassaQueimadaResultado.java:6-19`). | CO2, CO e CH4 entram diretamente; N2O e NOx entram somados a outros motores (`docs/pesquisa-planilha/Emissão de Biomassa queimando/Biomassa queimada.md:38-56`, `docs/pesquisa-planilha/Emissão de Biomassa queimando/Biomassa queimada.md:248-257`). | **Parcialmente direto**. O agregador ICV deve impedir dupla contagem de N2O e NOx. |
| Fosforo para agua | `kg P/ha*ano`, por Talhao e por tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/fosforoagua/FosforoAguaResultado.java:6-26`). | `BR - LCI!D1147 = E177`, compartimento de agua superficial por erosao (`docs/pesquisa-planilha/Fosforo/Fosforo agua.md:43-64`). | **Mapeamento direto**, preservando compartimento e periodo anual. |
| LUC/BRLUC | `t CO2/ha*ano` informado e saidas em `kg CO2/ha*ano`, Talhao e tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/lucbrluc/LucBrlucResultado.java:6-17`). | `BR - LCI!D801 = D227*1000`, com fonte, periodo, produto e geografia obrigatorios para auditoria (`docs/pesquisa-planilha/LUC BRLUC/LUC BRLUC.md:62-91`, `docs/pesquisa-planilha/LUC BRLUC/LUC BRLUC.md:119-128`). | **Mapeamento direto**, mas o manifesto deve preservar fonte, periodo, produto e geografia. |
| Metais pesados para solo | Cd, Cu, Pb, Cr, Hg e As em mg e kg, por hectare, Talhao e tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MetaisPesadosResultado.java:20-36`). | Linhas `D1326:D1331`, compartimento solo agricola, com conversao de mg para kg (`docs/pesquisa-planilha/Metais Pesados/Metais pesados solo.md:65-95`). | **Mapeamento direto por metal e compartimento**. Nao consolidar metais em um unico total. |
| Metais pesados para agua | Os mesmos seis metais possuem saidas de erosao para agua (`Backend/src/main/java/com/agricycle/p03/emissoes/metaispesados/MetaisPesadosResultado.java:20-24`). | Linhas `D1148:D1153`, compartimento agua superficial por erosao (`docs/pesquisa-planilha/Metais Pesados/Metais pesados erosao agua superficial.md:64-91`). | **Mapeamento direto por metal e compartimento**. |
| N2O | Resultado contem direto, indireto e total em kg, kg/ha e kg/t (`Backend/src/main/java/com/agricycle/p03/emissoes/n2oar/N2OArResultado.java:6-30`). | A linha LCI soma N2O direto, N2O indireto e N2O da biomassa queimada (`docs/pesquisa-planilha/N2O Ar/N2O direto.md:45-55`, `docs/pesquisa-planilha/N2O Ar/N2O indireto.md:46-56`). | **Consolidacao entre motores**. Usar uma unica linha final e guardar as parcelas como rastreabilidade, sem duplicar a parcela de queima. |
| Nitrate leaching | Resultado diferencia nitrato direto, residuos/solo, total tecnico e valor LCI (`Backend/src/main/java/com/agricycle/p03/emissoes/nitrateleaching/NitrateLeachingResultado.java:6-33`). | A linha LCI usa apenas `F71`, nao o total tecnico `E61` (`docs/pesquisa-planilha/Nitrate Leaching/Nitrate Leaching.md:54-63`). | **Duas visoes obrigatorias**. PDF pode mostrar total tecnico e valor ICV, rotulados. `fluxos.csv` usa `nitratoLciKgNo3HaAno` para equivalencia com a planilha. |
| NO2/NOx | Resultado contem aplicacao de N, NH3 descontada e emissao NO2 em kg/ha, Talhao e tonelada (`Backend/src/main/java/com/agricycle/p03/emissoes/no2/No2Resultado.java:6-28`). | A linha LCI soma outro componente de queima; o motor depende de resultados de amonia para ser completo (`docs/pesquisa-planilha/NO2/NO2.md:378-398`). | **Consolidacao entre motores e dependencia**. Um resultado com alerta de amonia ausente nao e elegivel para ICV final. |
| Operacoes agricolas | Consumos de diesel/biodiesel e emissões por poluente estão integrados ao Ciclo, com unidade, Tier, fontes e compartimento explícitos. | `BR - LCI!D787` copia o volume de `Input Data!I926` para um destino rotulado em kg. A [ADR 0027](adr/0027-diesel-bx-projeta-massa-dos-componentes.md) projeta a massa dos componentes já alocados e conserva a reconstrução volumétrica como diagnóstico. | **BX e poluentes do motor mapeados na issue 31**. A projeção BX não duplica as contribuições canônicas. Biomethane, Ethanol, Gasoline, Methane e Others continuam fora do catálogo implementado e não recebem equivalência presumida. |
| Pesticidas PestLCI | Resultado contem aplicacoes, compartimentos, fator regional, total por hectare, Talhao e kg de produto (`Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/PesticidasPestLciResultado.java:6-18`). | O LCI prefere distribuicao inicial; na ausencia, usa emissoes secundarias e fator regional (`docs/pesquisa-planilha/Pesticidas/Pesticidas PestLCI.md:94-139`). | **Mapeamento com fallback**. Exportar cada substancia e compartimento, com origem do valor e fator regional. |
| Residuos solidos | O contrato atual persiste tipo livre, quantidade `kg/ha`, tratamento/destino e observacao (`Backend/src/main/java/com/agricycle/p03/emissoes/residuossolidos/EntradaResiduosSolidosRequest.java:10-15`); ainda faltam natureza e catalogo versionado. | `BR - LCI!C1332:E1336` recebe diretamente os nomes e quantidades de `BR - Calc!B313:C317`, normaliza por producao e posiciona as linhas sob emissoes ao solo agricola; nao existe motor ou fator (`docs/pesquisa-planilha/Residuos Solidos/Residuos solidos.md`). | **Fluxos declarativos diretos, sem calculo**. O contrato-alvo exige tipo catalogado e natureza explicita; somente `APLICADO_AO_SOLO` pode usar o compartimento legado. Agrupar pelo identificador e versao do catalogo, nunca pelo rotulo ou destino livre. `OUTRO` pode permanecer em Ciclo concluido, mas bloqueia a publicacao da Revisao. O dominio nao limita declaracoes; o maximo de cinco vale somente para a projecao compativel com o workbook. |

### Unidades e normalizacao

**Implementado:** os motores expoem unidades no nome dos campos, mas nao usam uma estrutura comum de `quantidade + unidade + base`. Alguns resultados normalizam por tonelada de produto, enquanto operacoes agricolas e PestLCI usam por quilograma de produto (`Backend/src/main/java/com/agricycle/p03/emissoes/ResultadoEmissaoResponse.java:32-67`, `Backend/src/main/java/com/agricycle/p03/emissoes/operacoesagricolas/OperacoesAgricolasResultado.java:9-15`, `Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/PesticidasPestLciResultado.java:11-16`).

**Especificado:** `BR - LCI!C795:K795` separa `For 1 ha` e `For 1 kg` e coloca, nas colunas seguintes, cinco dimensoes da Pedigree Matrix e comentarios para cada fluxo. PestLCI tambem documenta expressamente `D` em `kg/ha` e `E` em `kg/kg yield` (`docs/pesquisa-planilha/Pesticidas/Pesticidas PestLCI.md:119-122`, `docs/pesquisa-planilha/Pesticidas/Pesticidas PestLCI.md:243-253`).

**Recomendado:** cada linha ICV deve transportar sem ambiguidade:

- `quantidade_origem` e `unidade_origem`, exatamente como sairam do motor;
- `base_origem`: `CICLO`, `TALHAO`, `HECTARE_ANO`, `TONELADA_PRODUTO` ou `KG_PRODUTO`;
- `quantidade_por_ha` e `quantidade_por_kg_produto`, com unidade SI e relacao com o fluxo de referencia; vazio somente quando explicitamente nao aplicavel;
- `regra_normalizacao`: identificador da conversao, sem esconder multiplicacao ou divisao por 1.000;
- `substancia`, `regiao`, `compartimento`, `subcompartimento` e `direcao` separados;
- tipo e origem do dado, motivo de ausencia, incerteza, cinco notas da Pedigree Matrix e comentario por fluxo;
- numero decimal em notacao simples, sem separador de milhar e sem `double`.

Conversao de unidade para a base comum nao muda a formula ambiental. Ela deve ocorrer apenas no adaptador de exportacao e ser testada contra o valor original. Valores de substancias ou compartimentos diferentes nunca devem ser somados. O MVP nao deve publicar `CO2e` ou indicador de impacto: a migracao que introduziu os resultados tipados removeu as antigas colunas genericas de CO2e (`Backend/src/main/resources/db/migration/V2__amonia_br.sql:18-22`).

## Contrato recomendado para o MVP local

Tudo nesta secao e **recomendacao de produto e implementacao**, nao capacidade existente.

### Um snapshot, duas entregas

Uma `ExportacaoInventario` deve serializar uma vez e persistir os bytes imutaveis de `snapshot.json` para uma revisao exata do Inventario. O `snapshotSha256` e calculado sobre esses bytes e referenciado tanto pelo PDF/A quanto pelo manifesto do ICV. Os dois formatos sao renderizacoes desse mesmo snapshot, nunca consultas vivas independentes:

1. **PDF/A-2b**: `application/pdf`, A4, idioma `pt-BR`, destinado a leitura e entrega; o perfil recomendado e uma escolha deste contrato, ainda nao uma capacidade do produto. Deve validar contra ISO 19005-2 com um validador fixado, como veraPDF;
2. **Agricycle ICV v1**: `application/zip`, contendo arquivos UTF-8 destinados a integracao e auditoria.

Nome recomendado:

```text
agricycle-{fazenda}-{inventario}-r{revisao}-final-{exportacaoId}.pdf
agricycle-{fazenda}-{inventario}-r{revisao}-final-{exportacaoId}-icv.zip
```

Gerar de novo cria outra `exportacaoId`. Uma exportacao existente e imutavel e sempre baixa os mesmos bytes. Alterar dados depois cria nova Revisao e nao modifica resultado nem arquivo antigo, conforme a decisao local (`CONTEXT.md:130-131`, `docs/adr/0011-inventario-finalizado-e-revisado-por-versao.md:3-5`).

O hash do proprio PDF nao pode ser escrito dentro do PDF, e o manifesto nao pode listar o hash de si mesmo. Os hashes finais dos bytes PDF e ZIP ficam no registro externo da exportacao e na resposta da API. Dentro do ZIP, `checksums.sha256` lista `manifest.json`, `snapshot.json`, `fluxos.csv` e `declaracoes.csv`, mas nao lista a si mesmo nem o ZIP que o contem. Isso elimina referencias circulares.

### Conteudo minimo do PDF

1. **Identificacao da entrega**
   - `exportacaoId`, versao do contrato, estado `FINAL`, data/hora UTC e `snapshotSha256`;
   - Projeto, autor, responsavel tecnico, Fazenda, localizacao, Inventario, periodo e revisao;
   - modo territorial com ou sem Talhoes.
2. **Cobertura**
   - escopo escolhido: Fazenda, cultura, Talhao ou Ciclo, com identificador e modulos de conteudo selecionados;
   - Ciclos pertencentes ao recorte, cultura, Talhao quando houver, periodo, area, producao e revisao;
   - todos os Ciclos do Inventario ja estavam concluidos; o recorte escolhido nao relaxa o gate global de finalizacao;
   - contagem de motores calculados, nao aplicaveis, declarados sem calculo e bloqueados.
3. **Resultados**
   - uma tabela por substancia e compartimento, com valor original e base;
   - remocoes separadas de emissoes;
   - total tecnico e valor ICV separados quando divergirem, especialmente nitrato;
   - nenhuma soma entre unidades, poluentes ou compartimentos incompativeis.
4. **Dados declarados sem calculo**
   - residuos solidos e qualquer outra declaracao sem fator, distinguindo declaracoes mapeadas como fluxo ICV direto daquelas que permanecem fora dos totais por falta de identidade ambiental validada.
5. **Metodologia e rastreabilidade**
   - identificacao, idioma, fontes/citacoes, cobertura temporal, tecnologica e geografica, representatividade e validade do dataset;
   - abordagem, cutoff, agregacao, fronteira, conexoes de sistema, multifuncionalidade/alocacao, tratamento de LUC, validacao, metodo de qualidade, bens de capital e revisao critica quando aplicavel;
   - fluxo de referencia, unidade de referencia, produto e regra de alocacao;
   - tipo e versao de cada motor;
   - versao do catalogo de mapeamento ICV;
   - origens, valores padrao e alertas retornados pelos motores;
   - hashes e evidencia bruta imutavel dos snapshots de entrada e resultado;
   - versao da aplicacao que gerou o arquivo.

O PDF pode arredondar apenas para apresentacao, sempre mantendo unidade e regra de arredondamento no rodape. O ICV preserva o decimal persistido completo e e a referencia para integracao. Assinatura `%PDF-` valida apenas que os bytes parecem PDF; o teste de entrega tambem deve exigir conformidade PDF/A-2b pelo validador fixado.

### Conteudo minimo do pacote ICV

#### `manifest.json`

Schema recomendado: `agricycle.icv.manifest/v1`. O nome publico do formato e **Agricycle ICV v1**. O JSON segue RFC 8259 em UTF-8 e descreve a estrutura dos CSVs para validacao automatica; isso nao declara conformidade ILCD.

Campos obrigatorios:

```text
schemaVersion
formatName = "Agricycle ICV v1"
exportacaoId
estado = "FINAL"
snapshotSha256
geradoEmUtc
geradoPorUsuarioId
geradoPorNomeSnapshot
aplicacaoVersao
catalogoMapeamentoVersao
escopo { tipo: FAZENDA|CULTURA|TALHAO|CICLO, id }
modulosConteudo[]
inventario { id, revisao, nomeSnapshot, inicio, fim }
fazenda { id, nomeSnapshot, localizacaoSnapshot }
projeto { id, nomeSnapshot }
metadataDataset {
  identificacao, idioma, administracao, referencias[], primarioOuReferencia,
  coberturaTemporal, coberturaTecnologica, coberturaGeografica,
  representatividade, validade, aplicacaoPretendida,
  abordagemIcv, cutoff, agregacao, fronteiraSistema, conexoesIntermediarias,
  multifuncionalidadeAlocacao, tratamentoMudancaUsoTerra, validacao,
  metodoQualidadeDados, bensCapital, revisaoCritica
}
fluxoReferencia { codigo, nome, produto, quantidade, unidadeSi, regraAlocacao }
ciclosIncluidos[]
motores[] { tipo, versao, status, alertas }
tabelas[] { nome, colunas[] { nome, tipo, obrigatoria, valoresPermitidos } }
arquivos[] { nome, mediaType, sha256, bytes }
```

Cada Ciclo incluido registra `cicloId`, `revisao`, `status=CONCLUIDO`, cultura, Talhao opcional, area, producao, umidade quando aplicavel, periodo, `calculadoEmUtc`, hashes de entrada e resultado e ids dos resultados usados. `arquivos[]` lista apenas os payloads `snapshot.json`, `fluxos.csv` e `declaracoes.csv`; nao lista `manifest.json`, `checksums.sha256` nem o ZIP.

#### `snapshot.json` e `checksums.sha256`

`snapshot.json`, schema `agricycle.export.snapshot/v1`, contem o contexto congelado e, por Ciclo/motor, os JSONs brutos de entrada e resultado, versoes, alertas, ids e timestamps usados. Ele e serializado e persistido uma unica vez; `snapshotSha256` e o SHA-256 desses bytes exatos. Assim o destinatario consegue recalcular os hashes de entrada/resultado e rastrear toda linha sem depender do banco vivo.

`checksums.sha256` usa linhas `sha256  nome` e cobre `manifest.json`, `snapshot.json`, `fluxos.csv` e `declaracoes.csv`. Ele exclui a si mesmo. O hash do ZIP e do PDF/A pertence ao registro externo da exportacao e a resposta da API, nunca aos proprios bytes protegidos.

#### `fluxos.csv`

CSV no padrao RFC 4180, UTF-8, cabecalho obrigatorio, virgula como separador e ponto como separador decimal. Uma linha por fluxo de inventario, direcao e Ciclo. O contrato cobre `FLUXO_REFERENCIA`, `ENTRADA_TECNOSFERA`, `SAIDA_TECNOSFERA`, `RECURSO_NATURAL` e `EMISSAO_ELEMENTAR`; declaracoes sem calculo ficam no CSV separado.

Colunas minimas:

```text
schema_version
exportacao_id
snapshot_sha256
estado
inventario_id
inventario_revisao
ciclo_id
ciclo_revisao
fazenda_id
talhao_id
cultura_id
data_inicio
data_fim
tipo_motor
versao_motor
resultado_id
fluxo_tipo
fluxo_codigo
fluxo_nome
substancia
regiao
compartimento
subcompartimento
direcao
quantidade_origem
unidade_origem
base_origem
quantidade_por_ha
unidade_por_ha
quantidade_por_kg_produto
unidade_por_kg_produto
fluxo_referencia_codigo
fluxo_referencia_quantidade
fluxo_referencia_unidade_si
produto_referencia
regra_alocacao
regra_normalizacao
tipo_dado
origem_dado
status_valor
motivo_dado_ausente
incerteza_tipo
incerteza_parametros
pedigree_confiabilidade
pedigree_completude
pedigree_diferenca_temporal
pedigree_diferenca_geografica
pedigree_diferenca_tecnologica
comentario_qualidade
origem_agua
destino_agua
mapeamento_origem
mapeamento_status
entrada_sha256
resultado_sha256
alertas
```

Regras:

- `mapeamento_status` aceita `VALIDADO`, `PROVISORIO` ou `AUSENTE`;
- ICV `FINAL` aceita somente fluxos obrigatorios `VALIDADO`;
- o envelope tecnico `manifest.json`, `snapshot.json` e `checksums.sha256`, o fluxo de referencia e os campos obrigatorios de auditoria nunca sao removidos por selecao de modulo;
- zero numerico significa resultado calculado igual a zero, exige execucao aplicavel e completa e satisfaz a contribuicao numerica minima;
- dado ausente fica vazio, usa `status_valor=AUSENTE` e exige `motivo_dado_ausente`, nunca vira zero;
- `#DIV/0!`, `#N/A`, `[Select]`, `NaN`, infinito e qualquer erro/placeholder sao rejeitados pelo gate final;
- captura de carbono usa quantidade positiva com `direcao=REMOCAO_DO_AR`;
- N2O e NO2 consolidados aparecem uma vez, com parcelas registradas no manifesto;
- nitrato usa a saida comparavel ao LCI em `fluxos.csv`; o total tecnico fica no PDF e no manifesto;
- amonia reconcilia `totalKgNh3Ha` com `BR - LCI!D796` e `porToneladaKgNh3 / 1000` com `E796`, depois de validar a mesma producao de referencia; total e componentes nao viram linhas duplicadas;
- combustiveis de operacoes exigem uma regra explicita para `Diesel (BX)` e para o alinhamento do catalogo antes do status `VALIDADO`;
- a auditoria da issue 31 encontrou `' Input Data'!C923/I926` em litros ligado diretamente a `BR - LCI!C785/D787`, rotulado em kg. A [ADR 0027](adr/0027-diesel-bx-projeta-massa-dos-componentes.md) resolve a projeção pela soma das massas de diesel/biodiesel já alocadas, mantendo o volume legado como diagnóstico. O subtotal inclui resumo ou Tier 2; Tier 3 mantém suas contribuições individuais. A projeção BX nunca é somada novamente às duas contribuições canônicas de combustível. Snapshots antigos preservam seu bloqueio; uma nova execução válida gera o mapeamento corrigido. Ver [evidência e oráculos](pesquisa-planilha/Operacoes%20Agricolas/Mapeamento%20Diesel%20BX%20issue%2031.md);
- `mapeamento_origem` registra a celula ou regra primaria, como `BR - LCI!D800`, quando validada;
- residuos solidos sao agrupados somente pelo mesmo identificador e versao do catalogo, alem das demais dimensoes ambientais; rotulo, tratamento e destino livres nao definem identidade nem compartimento;
- uma declaracao de residuo `OUTRO` possui mapeamento `AUSENTE`, pode permanecer em Ciclo concluido e bloqueia a publicacao final ate ser substituida, removida ou reconhecida por nova versao do catalogo;
- um tipo catalogado `GERADO_PARA_DESTINO` sem fluxo ambiental aplicavel usa `status_projecao=SEM_PROJECAO_AMBIENTAL`; nao bloqueia por si so, permanece fora dos totais, nao representa zero e nao satisfaz a contribuicao numerica minima;
- uma nova versao do catalogo so e adotada por Atualizacao explicita do contexto em Revisao rascunho; nunca altera declaracoes ou resultados oficiais automaticamente;
- o perfil compativel com o workbook aceita no maximo cinco fluxos distintos de residuos mapeados depois da consolidacao do escopo exportado; a Previa emite `LIMITE_RESIDUOS_LEGADO_EXCEDIDO` e a exportacao revalida a regra, bloqueando apenas essa projecao e sem truncar dados.

#### `declaracoes.csv`

Armazena dados relevantes que nao possuem calculo ICV. Colunas minimas:

```text
schema_version
exportacao_id
snapshot_sha256
inventario_id
ciclo_id
tipo_declaracao
residuo_catalogo_id
residuo_catalogo_versao
natureza_residuo
descricao_outro
descricao
quantidade
unidade
destino_ou_tratamento
observacoes
status_calculo
motivo_sem_calculo
status_projecao
motivo_sem_projecao
mapeamento_origem
entrada_sha256
```

Residuos solidos entram aqui com `status_calculo=NAO_CALCULADO` e `motivo_sem_calculo=DADO_DECLARADO`. `residuo_catalogo_id` e `residuo_catalogo_versao` congelam a identidade usada; `natureza_residuo` aceita `APLICADO_AO_SOLO` ou `GERADO_PARA_DESTINO`; `descricao_outro` so e preenchida no rascunho para `OUTRO`. Uma declaracao `APLICADO_AO_SOLO` com mapeamento validado usa `status_projecao=PROJETADA` e pode originar uma linha em `fluxos.csv` com proveniencia declarada, sem motor ou fator. Um tipo catalogado `GERADO_PARA_DESTINO` sem fluxo aplicavel usa `SEM_PROJECAO_AMBIENTAL`, permanece somente em `declaracoes.csv`, nao bloqueia por si so e nunca e convertido em zero. `OUTRO` ou uma aplicacao ao solo sem mapeamento ficam `BLOQUEADA`. Nenhum texto livre e usado para inferir o desfecho. O perfil compativel com o workbook registra `mapeamento_origem=BR - LCI!C1332:E1336` e bloqueia a projecao quando o escopo consolidado excede cinco fluxos distintos.

### Previa parcial e gate da exportacao final

Enquanto existir qualquer Ciclo pendente, a interface pode mostrar uma **previa parcial**, informando quantos Ciclos concluidos estao incluidos e quantos faltam. Uma Declaracao ambiental completa, inclusive `OUTRO`, pode ser a unica contribuicao exigida para concluir um Ciclo; quando estiver `SEM_PROJECAO_AMBIENTAL`, aparece em secao separada, sem subtotal e sem valor zero. Se a Revisao inteira nao possuir contribuicao numerica atual e valida, a Previa informa `SEM_CONTRIBUICOES_NUMERICAS` como orientacao e direciona o usuario a primeira entrada agricola incompleta capaz de tornar um motor aplicavel, segundo a ordem do Ciclo e sem seletor de motor tecnico. O diagnostico nao bloqueia autosave nem Conclusao do ciclo; bloqueia somente a Finalizacao do inventario. Um zero legitimamente calculado conta como contribuicao numerica, enquanto campo ausente, `NAO_OCORREU`, `NAO_APLICAVEL` e declaracao sem projecao nao contam. A Previa tambem informa `LIMITE_RESIDUOS_LEGADO_EXCEDIDO`, com a quantidade e os tipos envolvidos, sem indisponibilizar o consolidado canonico. Essa previa nao cria `ExportacaoInventario`, PDF, ZIP, manifesto nem URL de download. Se um Ciclo calculado for editado, seu resultado fica desatualizado e deixa a previa numerica ate novo calculo, estendendo a invalidacao ja praticada pelo backend (`CONTEXT.md:109-115`, `docs/adr/0009-resultados-distinguem-previa-e-consolidado.md:3-5`, `Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoWorkflow.java:103-110`, `Backend/src/test/java/com/agricycle/p03/FluxoP03IntegrationTest.java:126-132`).

PDF/A e ICV sao sempre `FINAL`. So podem ser gerados quando:

- todos os Ciclos do Inventario estao concluidos, independentemente do escopo de exportacao escolhido;
- existe ao menos uma Contribuicao de resultado atual, valida e numerica em toda a Revisao, admitindo zero apenas quando legitimamente calculado;
- o Assistente tecnico responsavel finalizou o Inventario por acao explicita, sem exigir uma segunda aprovacao (`CONTEXT.md:118-119`, `docs/adr/0013-finalizacao-nao-exige-segunda-aprovacao.md:3-5`);
- a revisao esperada pelo cliente ainda e a revisao corrente;
- a ultima revisao de cada Ciclo possui resultados atuais validos;
- dependencias entre motores estao satisfeitas;
- nenhum resultado esta em erro ou desatualizado;
- todos os fluxos obrigatorios dos motores aplicaveis possuem mapeamento `VALIDADO`;
- nenhuma declaracao esta `BLOQUEADA`; `SEM_PROJECAO_AMBIENTAL` e um desfecho valido e nao bloqueia por si so;
- metadados obrigatorios do dataset e dos fluxos, inclusive Pedigree Matrix, estao completos;
- nao existe erro numerico nem placeholder em qualquer payload;
- dados declarados sem calculo estao identificados e nao entram nos totais;
- PDF/A e ICV apontam para o mesmo `snapshotSha256`.

Quando o perfil de projecao compativel com o workbook for solicitado, a exportacao tambem rejeita mais de cinco fluxos distintos de residuos depois da consolidacao do escopo. Esse gate nao impede a finalizacao da Revisao, a consulta do consolidado canonico nem exportacoes que nao dependam do layout legado.

O escopo e os modulos selecionados filtram apenas o conteudo da entrega; nao tornam exportavel um Inventario incompleto. `escopo=FAZENDA` e todos os modulos sao o padrao, mas o Centro de exportacoes permite Fazenda, cultura, Talhao ou Ciclo e uma combinacao menor de modulos (`CONTEXT.md:125-130`, `docs/adr/0010-exportacoes-combinam-escopo-e-conteudo.md:3-5`).

Editar Inventario, Ciclo, Talhao, producao ou entrada depois de uma exportacao final cria nova Revisao; nao altera a entrega antiga. Escopo e modulos pertencem a cada exportacao, portanto gerar outra composicao cria outra `exportacaoId` sem editar a anterior.

### API recomendada

Criacao sincrona e suficiente para o MVP local:

```http
POST /api/inventarios/{inventarioId}/exportacoes
Content-Type: application/json

{
  "revisaoEsperada": 7,
  "formatos": ["PDF", "ICV"],
  "escopo": { "tipo": "FAZENDA", "id": null },
  "modulosConteudo": [
    "IDENTIFICACAO_PERIODO", "PRODUCAO", "INSUMOS",
    "RESULTADOS_AMBIENTAIS", "METODOLOGIA", "RASTREABILIDADE"
  ]
}
```

`escopo.tipo` aceita `FAZENDA`, `CULTURA`, `TALHAO` ou `CICLO`; `id` e nulo apenas para Fazenda e e o UUID do recorte nos demais casos. Se `escopo` e `modulosConteudo` forem omitidos, o servidor aplica Fazenda consolidada e todos os modulos.

Resposta `201 Created`:

```text
id
inventarioId
inventarioRevisao
estado = FINAL
escopo
modulosConteudo[]
geradoEmUtc
snapshotSha256
arquivos[] { tipo, nome, mediaType, sha256, tamanhoBytes, downloadUrl }
```

Consultas:

```http
GET /api/inventarios/{inventarioId}/exportacoes
GET /api/exportacoes/{exportacaoId}
GET /api/exportacoes/{exportacaoId}/arquivos/{tipo}
```

O download retorna `Content-Disposition: attachment`, MIME correto, tamanho e `ETag` baseado no SHA-256. Aplicar o mesmo controle de acesso do Inventario. Respostas minimas:

- `403`: usuario sem acesso ao Inventario;
- `404`: Inventario, exportacao ou arquivo inexistente;
- `409`: `revisaoEsperada` diferente da revisao corrente;
- `422`: Inventario nao finalizado, Ciclo pendente, resultado/dependencia/mapeamento/metadado incompleto, erro ou placeholder no gate final.

## Lacunas de implementacao

### Bloqueadores para qualquer exportacao real

1. Criar os agregados persistentes Projeto, Inventario, Ciclo e revisoes.
2. Permitir varios motores e resultados por revisao de Ciclo. O modelo atual sobrescreve `tipoCalculo` e `entrada_json` do mesmo cadastro (`Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java:40-49`, `Backend/src/main/java/com/agricycle/p03/emissoes/CadastroEmissao.java:81-85`).
3. Expor timestamps, ids de resultado, snapshots e historico de revisoes necessarios para auditoria.
4. Persistir bytes imutaveis de `snapshot.json`, artefatos e metadados externos da exportacao, inclusive `snapshotSha256` e hashes dos bytes PDF/ZIP.
5. Implementar o gate global de Inventario finalizado, escopo/modulos, autorizacao e download idempotente sem reconsultar entidades mutaveis.

### Bloqueadores especificos do ICV

1. Criar um catalogo versionado de mapeamento de resultado para fluxo, substancia, compartimento, direcao e base.
2. Implementar e testar o adaptador da regra de amonia ja especificada em `BR - LCI!D796/E796`.
3. Usar o mapeamento de `Diesel (BX)` e poluentes validado na issue 31. Combustíveis adicionais exigem catálogo e evidência próprios antes de serem aceitos.
4. Catalogar a correspondencia das declaracoes de residuos em `BR - LCI!D1332:D1336`, sem converte-las em emissao.
5. Implementar e testar consolidadores de N2O e NO2 com as parcelas de biomassa queimada.
6. Preservar a diferenca entre nitrato LCI e total tecnico.
7. Preservar o fallback e a origem por compartimento de PestLCI.
8. Definir quais motores sao aplicaveis a cada Ciclo e diferenciar `NAO_APLICAVEL`, `AUSENTE`, `ERRO` e zero calculado.
9. Produzir e reconciliar as duas bases da planilha, por hectare e por kg de produto, sem arredondar o decimal persistido.
10. Capturar os metadados obrigatorios de `Metadata!A1:J62` e as cinco notas de Pedigree Matrix mais comentario por fluxo de `BR - LCI!F:K`.
11. Criar schemas/validadores para manifesto e CSVs, rejeitando erro, placeholder, campo obrigatorio ausente e hash divergente.
12. Impedir qualquer agregacao generica em CO2e sem um futuro contrato de caracterizacao, que esta fora deste MVP.

### Bloqueadores especificos do PDF

1. Adicionar renderer, fontes locais reproduziveis e versao fixada de um validador PDF/A.
2. Criar template A4 com quebras de pagina deterministicas, cabecalho, rodape, identificacao `FINAL` e tabelas acessiveis.
3. Gerar o PDF/A somente a partir de `snapshot.json`, nao de consultas vivas independentes.
4. Testar assinatura `%PDF-`, conformidade PDF/A-2b, MIME, `Content-Disposition`, numero minimo de paginas, texto essencial e referencia ao `snapshotSha256`.

## Criterios de aceitacao recomendados

1. PDF/A e ICV de uma mesma `exportacaoId` referenciam o mesmo `snapshotSha256`, Revisao e resultados.
2. Repetir o download de uma exportacao existente retorna bytes e SHA-256 identicos.
3. Uma edicao cria nova Revisao e nao modifica resultados nem exportacoes antigas.
4. Com ao menos um Ciclo pendente, a previa informa incluidos/pendentes, mas nao cria arquivo nem URL de download.
5. A exportacao falha com `422` se qualquer Ciclo do Inventario estiver pendente, ainda que o escopo solicitado seja Cultura, Talhao ou Ciclo.
6. A API aplica Fazenda/todos os modulos por padrao e preserva exatamente o escopo e os modulos solicitados no snapshot e na resposta.
7. Cada valor de `fluxos.csv` e reconciliado com o JSON persistido do motor e com a regra LCI catalogada, nas bases por hectare e por kg de produto.
8. Amonia corresponde a `BR - LCI!D796`; sua conversao de kg por tonelada para kg por kg corresponde a `E796`, sem duplicar total e componentes.
9. O catalogo define e testa a correspondencia de diesel/biodiesel com `Diesel (BX)` e das emissoes de operacoes por poluente.
10. Carbon uptake mantem quantidade positiva e direcao de remocao.
11. N2O e NO2 nao duplicam parcelas de queima.
12. Nitrato ICV usa a saida LCI, e o PDF identifica separadamente o total tecnico.
13. Residuos solidos permanecem em `declaracoes.csv`; somente tipo catalogado de natureza `APLICADO_AO_SOLO` e mapeamento validado aparece tambem em `fluxos.csv` com proveniencia declarada, sem emissao calculada. Um tipo catalogado `GERADO_PARA_DESTINO` sem fluxo aplicavel fica `SEM_PROJECAO_AMBIENTAL`, pode ser a unica contribuicao de um Ciclo concluido e nao representa zero, mas a Revisao exige ao menos uma contribuicao numerica para ser finalizada. `OUTRO` tambem permite concluir o Ciclo, mas bloqueia publicacao. A Previa diagnostica `SEM_CONTRIBUICOES_NUMERICAS` sem bloquear autosave ou conclusao, direciona a primeira entrada agricola incompleta e aceita zero somente quando legitimamente calculado. Tambem diagnostica quando a projecao compativel com `BR - LCI!C1332:E1336` falhara por exceder cinco fluxos distintos, sem truncamento e sem bloquear o consolidado canonico.
14. Campos gerais obrigatorios de `Metadata!A1:J62` e os cinco campos de Pedigree Matrix mais comentarios existem e sao validados.
15. Nenhum payload final contem `#DIV/0!`, `#N/A`, `[Select]`, `NaN`, infinito, erro ou placeholder.
16. `manifest.json` nao inclui o proprio hash; `checksums.sha256` nao inclui a si mesmo; PDF/A e ZIP nao contem o hash dos proprios bytes.
17. O PDF valida como PDF/A-2b; assinatura `%PDF-` isolada nao satisfaz o teste.
18. Nenhum total soma substancias, compartimentos ou unidades diferentes.
19. Nenhuma formula de motor muda e toda a suite atual de motores continua passando.
20. Usuario sem acesso nao consegue listar, gerar ou baixar exportacoes.

## Fontes oficiais do formato e do transporte

- [ISO 19005-2:2011](https://www.iso.org/standard/50655.html) define PDF/A-2 para preservacao da representacao visual estatica; o perfil PDF/A-2b e a recomendacao concreta deste contrato. O [projeto veraPDF](https://verapdf.org/software/) fornece validador de PDF/A em linha de comando e biblioteca. Nenhum deles esta instalado ou integrado hoje.
- [RFC 4180](https://www.rfc-editor.org/rfc/rfc4180.html) registra o formato comum e o media type `text/csv`; e um RFC informativo. [RFC 8259](https://www.rfc-editor.org/rfc/rfc8259.html) define JSON e `application/json`. O pacote usa esses formatos, ambos em UTF-8.
- [FIPS 180-4 do NIST](https://csrc.nist.gov/pubs/fips/180-4/upd1/final) especifica SHA-256. Os media types de entrega sao os registrados pela IANA para [`application/pdf`](https://www.iana.org/assignments/media-types/application/pdf) e [`application/zip`](https://www.iana.org/assignments/media-types/application/zip).
- [RFC 6266](https://www.rfc-editor.org/info/rfc6266/) define `Content-Disposition` para downloads HTTP; [RFC 9110](https://www.rfc-editor.org/rfc/rfc9110.html) define validadores `ETag`. Esses padroes sustentam o contrato de download, nao a semantica ambiental.
- A [pagina oficial de desenvolvimento do ILCD](https://eplca.jrc.ec.europa.eu/LCDN/developerILCDDataFormat.html) declara que o formato ILCD possui especificacoes para tipos de arquivo XML. A [documentacao oficial do Process data set 1.1](https://eplca.jrc.ec.europa.eu/LCDN/downloads/ILCD_Format_1.1_Documentation/ILCD_ProcessDataSet.html) exige schema versionado, UUID e versao de dataset, entre muitos outros campos. O ZIP CSV+JSON aqui definido nao satisfaz esse contrato e, por isso, deve ser rotulado somente **Agricycle ICV v1**.

## Evidencia reproduzivel da busca

Comandos usados a partir da raiz desta revisao:

```powershell
git ls-remote origin refs/heads/main
gh issue view 18 --repo moments342/AgriCycle-Calc --json number,title,state,url,body,labels,createdAt,updatedAt,comments
Get-FileHash -Algorithm SHA256 -LiteralPath 'Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx'
rg -n -i --glob '!target/**' --glob '!node_modules/**' --glob '!dist/**' "pdf|application/pdf|content-disposition|itext|openpdf|pdfbox|jasper|thymeleaf|flying.saucer|html2pdf" .
rg -n -i --glob '!target/**' --glob '!node_modules/**' --glob '!dist/**' "\bicv\b|invent[aá]rio de ciclo de vida|life cycle inventory|\blci\b" .
rg -n -i --glob '!target/**' --glob '!node_modules/**' --glob '!dist/**' "export|download|baixar|relat[oó]rio|report" Backend Frontend README.md docs
rg -n "public static final String VERSAO|static final String VERSAO" Backend/src/main/java/com/agricycle/p03/emissoes
```

Resultados principais:

- `pdf` so encontra nomes demonstrativos no prototipo e nao encontra gerador;
- `ICV/LCI` encontra regras da planilha e rotulos de tela, nao um arquivo exportavel;
- nao ha endpoint, MIME type, template, dependencia ou teste de exportacao;
- os 12 motores calculaveis possuem identificador de versao (`Backend/src/main/java/com/agricycle/p03/emissoes/TipoCalculoEmissao.java:5-18`), e residuos solidos e explicitamente nao calculavel.
- a inspecao somente leitura do workbook confirmou 30 abas, `Metadata!A1:J62`, `BR - LCI!A1:K1677`, as formulas `D796/E796`, os combustiveis `D786:D791`, os residuos `D1332:D1336`, a Pedigree Matrix `F:J` e os erros/placeholders cacheados; nenhuma formula ou celula foi alterada.

## Verificacao final da pesquisa

- fontes usadas: issue vivo, ponta remota, codigo, testes, migracoes, prototipos, `CONTEXT.md`, ADRs/spec locais, workbook local ignorado e documentacao oficial listada acima;
- geradores, endpoints, templates, schemas, exemplos e testes de PDF/ICV foram pesquisados;
- capacidades implementadas, especificadas, recomendadas e ausentes foram separadas;
- unidades, metadados, versionamento, rastreabilidade, escopo/modulos e tratamento da previa parcial foram definidos;
- divergencias entre resultado tecnico e LCI foram preservadas;
- formulas e constantes dos motores nao foram alteradas;
- o documento cria um contrato de exportacao, nao afirma que a capacidade ja existe.

### Limites desta validacao

- Nenhum PDF, ZIP, schema executavel ou endpoint existe para ser validado; PDF/A-2b e Agricycle ICV v1 sao contratos recomendados, nao entregas implementadas.
- A planilha foi inspecionada em leitura, inclusive formulas e valores cacheados, mas nao foi recalculada no Excel; os erros cacheados reforcam o gate, nao servem como fixture numerica aprovada.
- Nao se executou suite de testes nesta pesquisa documental. Os testes atuais nao cobrem exportacao porque a capacidade e ausente.
- Nao foi alegada nem testada compatibilidade ILCD/eILCD, openLCA ou EcoSpold.
- A ponta remota foi confirmada no instante indicado; novos commits posteriores exigem nova verificacao antes de transformar o contrato em tickets.
