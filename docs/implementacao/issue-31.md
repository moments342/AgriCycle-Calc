# Issue 31: operações, combustíveis e alocação

Referência: [issue 31](https://github.com/moments342/AgriCycle-Calc/issues/31). Base inicial da implementação: `9d4d7c966803bdf329622a30cc859e6f906269a6`.

## Escopo e resolução metodológica

Integração local do motor existente ao Documento agrícola, conclusão do Ciclo e prévia da Revisão. Consumos e emissões permanecem independentes dos motores de carbono, nitrogênio e queima. Nenhuma fórmula desses motores foi alterada.

O [rastreamento Diesel BX](../pesquisa-planilha/Operacoes%20Agricolas/Mapeamento%20Diesel%20BX%20issue%2031.md) comprova os componentes diesel/biodiesel e as emissões. A divergência L/kg inicialmente bloqueou a projeção para `BR - LCI!D787`. Após consulta ao workbook original, à Circular Técnica 32 da Embrapa e às referências da ANP/DOE, a [ADR 0027](../adr/0027-diesel-bx-projeta-massa-dos-componentes.md) resolve o mapeamento em massa: diesel + biodiesel já alocados. O volume legado permanece como diagnóstico. Trata-se de correção dimensional documentada do AgriCycle, não de errata oficial da planilha.

## Documento e fluxo

O schema 8 acrescenta `operacoes` ao Documento do Ciclo, na mesma persistência JSON versionada. Cada resumo, operação detalhada e cultura da alocação possui UUID. Quantidades preservam valor decimal textual, unidade e escala; os demais números do rascunho também preservam texto decimal. Dados incompletos podem ser salvos e retomados; a conclusão valida a completude.

- `RESUMIDO`: consumo em L/ha, fração de biodiesel e fonte. Alocação simples, fator 1, consumo já referente ao Ciclo.
- `DETALHADO`: linhas com nome, Tier, consumo e unidade, rendimento quando horário, biodiesel, equipamento, fonte e dados de alocação. O resumo não coexiste como fonte ativa.
- `SIMPLES`: usa integralmente o consumo informado para este Ciclo.
- `MANUAL`: fator explícito por operação, aplicado uma vez.
- `AVANCADA`: usa a calculadora compartilhada, incluindo anos ou datas, fração da área, dias informados/padrão, Donate/Neutral/Receive e o ajuste anos do sistema/anos da operação.

A troca entre resumo e detalhe exige confirmação na interface e inicia a nova fonte vazia. Não converte nem reparte valores automaticamente. Também é possível remover explicitamente todo o registro opcional, após confirmação. O histórico mantém as versões já salvas. A seção de retomada é `OPERACOES`, dentro do percurso do Ciclo. Alocação de carga não altera área nem classificação territorial de ocupação.

L/ha converte os componentes pelas densidades 0,85 e 0,88; kg/ha já é massa e não recebe densidade novamente. L/h exige rendimento positivo em ha/h ou t/h; neste último caso utiliza a produtividade real do Ciclo. Todas as conversões e fatores são executados pelo motor existente.

## Resultados

Snapshots preservam o documento, o contexto da Revisão, as fontes, as identidades, a alocação e o resultado do motor. A interface apresenta consumos alocados por operação, poluentes para o ar por combustível e Tier, normalização por hectare e por kg de produto e contribuições absolutas do Ciclo.

O resumo existente do motor soma apenas Tier 2 no modo detalhado. Tier 3 mantém seus consumos e emissões próprios. A interface usa a lista completa de consumos, sem apresentar o subtotal Tier 2 como se incluísse todas as operações.

As contribuições registram `INTEGRAL`, `MANUAL` ou `AVANCADA` e a regra usada. A identidade acompanha a ordem de entrada preservada pelo motor, com UUIDs do Documento; rótulos livres não identificam as fontes. Cada consumo conserva a operação individual, enquanto as emissões agregadas de Tier 2 registram todas as origens participantes.

Uma falha de adaptação não conta como invocação real do motor. Resultados negativos produzidos pela fórmula existente de alocação ficam no Snapshot com diagnóstico e erro; não geram contribuições canônicas. A fórmula compartilhada não foi alterada. O grafo é versionado como `mvp-operacoes-v1`.

## Verificação

Em 18/09/2026:

- Backend, `mvn test`: **319 testes**, zero falhas, erros ou ignorados (`BUILD SUCCESS`). Inclui os nove testes HTTP da issue 31 e as regressões dos demais motores e comandos.
- Frontend, `npm run test -- --run`: **105 testes em 22 arquivos**, todos aprovados.
- Frontend, `npm run build`: TypeScript e empacotamento aprovados.
- Navegador, `npm run test:e2e -- --reporter=line --output=../.scratch/issue31/browser-final`: **129 percursos aprovados**, em 4,8 minutos, nos projetos desktop (1440 × 1000), tablet (768 × 1024) e celular (390 × 844). São cinco percursos próprios de operações repetidos nos três tamanhos, além das regressões existentes.

Os percursos de operações verificam resumo, persistência/retomada, edição com identidade estável, massa sem segunda aplicação de densidade, L/h com ha/h e t/h, separação de Tier 2/Tier 3, alocação avançada e ajuste temporal único, troca de modo, cancelamento/remoção do registro, precisão decimal e rascunhos incompletos recebidos pela API. Asserções impedem transbordamento horizontal da página; a tabela de emissões possui rolagem interna. Foram inspecionadas capturas finais do resumo em desktop, fatores no tablet e formulário detalhado no celular, com rótulos legíveis e campos preservados.

Evidências locais não versionadas: `.scratch/issue31/backend-full.log`, `.scratch/issue31/browser-full.log` e `.scratch/issue31/browser-final/`. Os cenários e as asserções reproduzíveis permanecem versionados em `Issue31OperacoesIntegrationTest.java` e `Frontend/tests/operacoes-ciclo.spec.ts`.

Os testes HTTP e de navegador usam Spring real e H2 em modo PostgreSQL. Não foi executada uma certificação adicional em PostgreSQL nativo nesta entrega. Os testes não mockam os motores. Os ciclos RED/GREEN reproduziram a ausência inicial do fluxo, a perda de escala decimal e a ausência da ação de remoção do registro antes das respectivas correções.

Fronteiras acordadas na issue: HTTP público e navegador real. Oráculos independentes e células de origem estão no documento de rastreamento. Protótipos, `.gitignore`, `.scratch` e outros arquivos locais preexistentes ficam fora da entrega.

## Revisão Standards

A passagem inicial apontou duas violações documentadas: a interface recriava medidas com escala 6 ao editar valores de outra escala; as emissões resumidas não carregavam a identidade e a fonte do resumo nas contribuições. A revisão também registrou como heurísticas a repetição de preparação nos testes HTTP, a repetição da resolução de origens, o nome antigo da versão do grafo e um parâmetro de fixture usado sempre com o mesmo valor. Heurísticas de manutenção não equivalem a falhas numéricas.

## Revisão Spec

A passagem inicial apontou cinco problemas: resolução de origem vulnerável a nomes repetidos, espaços ou rótulos reservados; fatores negativos da alocação avançada promovidos a contribuição canônica; regra de alocação manual/avançada rotulada como integral; grafia incorreta do compartimento tecnosfera; validação incompleta da escala declarada. Não foi identificado escopo indevido adicional nesta passagem.

Contagem inicial: Standards, duas violações documentadas e quatro heurísticas, com precisão e proveniência como principais falhas; Spec, cinco achados, com rastreabilidade e contribuição negativa como falhas mais graves.

Na rechecagem focal da primeira entrega, Standards confirmou as duas violações corrigidas e manteve apenas a duplicação de preparação dos testes como heurística de manutenção. Spec confirmou os cinco achados corrigidos, assim como o controle de invocação e a versão do grafo, sem residual concreto nesses pontos. A pendência metodológica que restava foi tratada separadamente na continuação descrita abaixo.

## Responsabilidades e entrega

O backend foi delegado a um agente GPT-5.6 Luna, esforço Max. As duas revisões independentes exigidas por `code-review` usaram agentes com o mesmo modelo e esforço. Interface, rastreamento do workbook, testes de navegador, documentação e verificação final integrada foram conduzidos pelo agente principal.

A entrega é local, na branch corrente, conforme o escopo da issue. Não inclui push, PR, deploy, fechamento da issue ou alteração do quadro.

## Continuação: resolução de Diesel BX

Base desta correção: `9ff740f`. A pesquisa bibliográfica foi delegada a Luna/Max; o agente principal rastreou o workbook, conferiu as fontes e implementou a correção. O XLSX foi consultado somente para leitura. Fontes, localização por página/tabela/célula e limites da evidência estão nos documentos vinculados acima.

Novos Snapshots válidos usam `ciclo-operacoes-agricolas-v2`, `operacoes-agricolas-canonico-v2` e `diesel-bx-massa-v1`. Registram massa por hectare, por produto e no Ciclo, escopo resumo/Tier 2, IDs das origens e reconstrução diagnóstica do volume. Tier 3 é excluído desse subtotal; casos exclusivamente Tier 3 são não aplicáveis e resultados inválidos não recebem mapeamento validado. As contribuições canônicas de diesel/biodiesel continuam únicas, sem terceira entrada BX. Snapshots antigos e seus bloqueios são preservados.

A API reproduziu primeiro o bloqueio anterior no teste RED e passou após o ajuste, com 85,6 kg/ha para 100 L/ha e fração 0,2. O navegador reproduziu a ausência da nova apresentação antes de sua implementação. A regressão HTTP focal passou com nove testes, incluindo massa manual de 50 kg/ha sem segunda densidade, separação de Tier 3, alocação avançada e exclusão de resultados negativos. A suíte completa do backend passou com 319 testes; frontend com 105 testes em 22 arquivos e build TypeScript/Vite aprovado. As fórmulas dos motores permanecem inalteradas.

A suíte completa de navegador passou com **129 percursos**, em **5,9 minutos**, nos três tamanhos de tela. Os 15 percursos focais de operações também passaram. Foram inspecionadas as capturas da projeção BX em desktop, tablet e celular de 390 px, além do formulário detalhado no celular; quantidades, unidades e textos permanecem legíveis, com quebra de linha e sem corte horizontal. O teste de resumo abre a conferência do volume e comprova 85,3 kg/ha, 170,6 kg no Ciclo e 100 L/ha; a prévia não contém mais o bloqueio BX para o novo resultado.

Evidências locais desta continuação: `.scratch/issue31/bx-resolution/`, incluindo `backend-full.log`, `frontend-full.log`, `browser-full.log`, `browser-full/` e os logs RED/GREEN. SHA-256 do workbook reconferido e inalterado: `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. A verificação usa HTTP real com H2 em modo PostgreSQL e navegador real; não constitui certificação adicional em PostgreSQL nativo nem publicação/exportação do MVP.

### Standards da correção

A revisão identificou uma violação de proveniência: o Snapshot citava um intervalo misturando massas por hectare e por produto. Corrigido com células exatas em campos separados, incluindo identificação BX, fração, cada massa, normalização, orientação de Tiers, unidade do volume e rótulo do destino. A rechecagem confirmou ausência de violação documentada residual. Permanecem duas heurísticas de manutenção: literais de densidade repetidos na reconstrução diagnóstica e preparação de fixtures HTTP repetida. Não representam falhas de cálculo e não motivaram alteração da API do motor ou dos oráculos.

### Spec da correção

A revisão identificou um achado de proveniência, resolvido pelos campos acima. Não identificou outra falta concreta nem escopo indevido. A rechecagem confirmou a correspondência dos campos com as células e fórmulas do workbook, incluindo a separação de Tier 3, o ramo em massa, o tratamento de erro e o histórico imutável.

Contagem desta passagem: Standards, uma violação corrigida e duas heurísticas; Spec, um achado corrigido. Nenhum achado funcional/documentado residual nos dois eixos. Após o ajuste final dos metadados de origem, os nove testes HTTP da issue foram executados novamente e passaram (`http-final.log`).
