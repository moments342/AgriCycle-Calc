# Issue 31: operações, combustíveis e alocação

Referência: [issue 31](https://github.com/moments342/AgriCycle-Calc/issues/31). Base inicial da implementação: `9d4d7c966803bdf329622a30cc859e6f906269a6`.

## Escopo e limite metodológico

Integração local do motor existente ao Documento agrícola, conclusão do Ciclo e prévia da Revisão. Consumos e emissões permanecem independentes dos motores de carbono, nitrogênio e queima. Nenhuma fórmula desses motores foi alterada.

O [rastreamento Diesel BX](../pesquisa-planilha/Operacoes%20Agricolas/Mapeamento%20Diesel%20BX%20issue%2031.md) comprova os componentes diesel/biodiesel e as emissões. A projeção para `BR - LCI!D787` continua bloqueada: o precedente usa litros e o destino está rotulado em kg. Esse bloqueio impede declarar aceite integral do mapeamento; não se presume correção da planilha nem equivalência numérica entre litros e kg.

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

Na rechecagem focal, Standards confirmou as duas violações corrigidas e manteve apenas a duplicação de preparação dos testes como heurística de manutenção. Spec confirmou os cinco achados corrigidos, assim como o controle de invocação e a versão do grafo, sem residual concreto nesses pontos. O bloqueio metodológico de Diesel BX descrito acima permanece aberto e não é substituído pela aprovação do código.

## Responsabilidades e entrega

O backend foi delegado a um agente GPT-5.6 Luna, esforço Max. As duas revisões independentes exigidas por `code-review` usaram agentes com o mesmo modelo e esforço. Interface, rastreamento do workbook, testes de navegador, documentação e verificação final integrada foram conduzidos pelo agente principal.

A entrega é local, na branch corrente, conforme o escopo da issue. Não inclui push, PR, deploy, fechamento da issue ou alteração do quadro. O mapeamento legado pendente impede declarar o aceite integral da issue 31.
