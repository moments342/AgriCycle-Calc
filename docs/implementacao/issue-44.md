# Issue #44: preenchimento real conforme flow-a

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/44.
Base local: `65bd8312721edebfb0b8133706e86061b48c7b59`.
Estado: implementação publicada em `main`; issue fechada como `completed`, com 13/13 critérios. Trello em Concluídos, cartão completo e checklist 13/13. Intermitência de sessão registrada em Resultados de validação.

## Referência confirmada

O responsável escolheu expressamente nesta execução: **A — Ficha unificada de sistema produtivo e produção**. A escolha preenche a ambiguidade do campo vazio em `prototype-front-flow-a/NOTES.md`; o valor padrão da URL não foi tratado como aprovação. B e C não são referências desta entrega.

Artefato local: `prototype-front-flow-a`, URL `http://127.0.0.1:4179/?variant=A&screen=productive`. A pasta não está versionada nesta base. Identificação SHA-256 da versão consultada:

| Arquivo | SHA-256 |
| --- | --- |
| app.js | d755fafbaa2b7c19ee7269fc1597457ed3f83089f63f5c7d2d948a17b92f4de9 |
| styles.css | 360e48a9b63c77cc439b995a3607036be3240990c840c93c5d3ddf816c2e180c |
| NOTES.md | db80ce649097926774fcfefdc4863d146d722a5c2e1920ddcc50d6d388bd0e7a |

`VariantAProductive` é a ficha detalhada: caracterização antes dos números de área e produção na mesma tela. `genericScreen` da variante A contém apenas listas ilustrativas para insumos, parâmetros e resultados. Essas listas orientam hierarquia e continuidade, mas não especificam formulários completos; os controles reais devem seguir os contratos agrícolas existentes.

## Adaptações exigidas pelos contratos vigentes

- A ficha pertence ao Ciclo, com uma cultura, período, área e produção. O Talhão não recebe cultura/produção cadastral; um Ciclo pode abranger vários Talhões (ADRs 0004, 0005 e 0020).
- A navegação do Inventário fica separada do percurso local do Ciclo (ADR 0015). Não recriar as dez etapas globais do protótipo.
- Contexto regional é compartilhado e congelado na Revisão; dados específicos de manejo permanecem no Ciclo. Parâmetros não voltam a ser obrigatórios e repetidos por Ciclo (ADR 0007).
- Insumos são organizados por etapas selecionadas. Operações, queima e resíduos continuam acessíveis dentro do manejo do Ciclo; não ganham identidade ou rateio inventados por etapa (ADR 0006 e documentos versionados).
- Os campos demonstrativos sem contrato agrícola, percentuais fictícios de progresso, contas simuladas e escolhas manuais de motor não são promovidos para produção.
- A largura mínima de 1120 px da referência exige adaptação responsiva para 768 e 390 px. A paleta verde, títulos Georgia, superfícies claras, ficha contínua e hierarquia de navegação permanecem como referências visuais.
- Finalização real já entregue na #37 é preservada; exportações #38–#39 não serão simuladas.

## Matriz de cobertura e evidência

| Referência | Tela real | Comportamento | Evidência |
| --- | --- | --- | --- |
| Entrada e cabeçalho | MeuTrabalho / InventarioDetalhe | Identidades reais de Projeto, Fazenda, Inventário e Revisão; preparação em sua própria área | preenchimento-flow-a, meu-trabalho; capturas escopo e perfil |
| Perfil A: caracterização + números | EditorCiclo / Producao / AreasTerritoriais | Cultura e datas antes de área e produção na mesma ficha; fontes sem duplicação e simultaneidade preservada | preenchimento-flow-a, territorialidade-ciclo; capturas perfil e perfil com Talhões |
| Navegação e continuidade | InventarioDetalhe / EditorCiclo | Seção corrente, avanço/volta, ponto da etapa recém-adicionada, visão geral derivada e foco de teclado | preenchimento-flow-a; capturas visão geral e perfil |
| Insumos por etapa | EntradasDaEtapa / AplicacaoAgricola / PestLciEntrada | Somente etapas selecionadas; inclusão, edição, ordem, remoção, cópias independentes e PestLCI manual | meu-trabalho, pestlci-ciclo, territorialidade-ciclo; capturas insumos |
| Operações e manejo | OperacoesCiclo / QueimaCiclo / ResiduosCiclo | Acesso junto aos insumos; dados, declarações, fonte, rateio explícito e cálculo preservados | operacoes-ciclo, queima-ciclo, residuos-ciclo |
| Parâmetros ambientais | Escopo e contexto / ContextoAmbientalCicloForm / ErosaoCiclo / MetaisCiclo | Contexto da Revisão somente no Inventário; ajustes próprios do Ciclo em Parâmetros; nitrogênio, carbono, fósforo e metais | nitrogenio-ciclo, carbono-ciclo, erosao-ciclo; capturas parâmetros e escopo |
| Conclusão | ConclusaoCiclo | Confirmação explícita; rascunho não calcula; pendências e passagem direta para outro Ciclo ou prévia | preenchimento-flow-a, amonia-ciclo; capturas conclusão |
| Resultados | PreviaCiclos / ResumoPrevia | Contribuições, procedência, filtros, resultados desatualizados, recálculo e revisão oficial | previa-entrega, correcao-ciclo, revisoes-inventario; capturas prévia |
| Superfícies, títulos e controles A | ciclos.css / meuTrabalho.css | Georgia nos títulos, paleta verde, ficha contínua, espaçamento, rótulos, foco e mensagens reais nos três tamanhos | Inspeção das capturas equivalentes; dimensões e contraste documentados no índice |

## Fronteiras de validação

TDD nas fronteiras HTTP pública e navegador real já especificadas no issue. Ensaios novos em `Frontend/tests/preenchimento-flow-a.spec.ts`; regressões agrícolas existentes preservadas. Viewports: 1440×1000, 768×1024 e 390×844. O runner E2E existente usa H2 em modo PostgreSQL e API Spring real, não PostgreSQL nativo. Registrar separadamente testes, build, revisão Standards/Spec e inspeção visual, sem inferir fidelidade a partir de testes funcionais.

## Cenário reproduzível e verificação funcional

Os testes novos criam um usuário, Projeto Cerrado, Fazenda Horizonte (100 ha totais, 80 produtivos) e Inventário Safra 2026 pela API. No cenário territorial há dois Talhões, Norte e Sul, com 40 ha cadastrais cada. A identidade não vem do protótipo.

Cada percurso preenche Milho verão (janeiro–junho) e Trigo inverno (julho–dezembro). Cada Ciclo ocupa 2 ha e colhe 6 t; no modo com Talhões são 1 ha e 3 t em cada recorte. As entradas consolidadas registram 100 kg/ha de ureia. O usuário sai do Inventário, reabre e retoma a entrada salva antes de concluir explicitamente. A prévia real retorna 18,900000 kg NH₃ por Ciclo, oráculo literal já estabelecido em amonia-ciclo.spec.ts para o contexto quente com pH 7,1. As regressões territorialidade-ciclo cobrem entradas distribuídas, soma de parcelas, fontes, simultaneidade e ausência de rateio.

Outros cenários novos verificam separação dos parâmetros, zero informado, foco com Enter/Tab, segunda etapa recém-adicionada, visão geral derivada e perda de confirmação da seção. Essa última falha mantém a tela e oferece Confirmar seção atual antes de sair. Os identificadores históricos CULTURA e PRODUCAO continuam aceitos; PRODUCAO abre a ficha unificada. PARAMETROS e CONCLUSAO são novos pontos de retomada, sem migrar documentos nem calcular ao navegar.

Ciclos RED observados: perfil unificado ausente; PARAMETROS rejeitado com HTTP 400; contexto repetido no editor; continuação para outro Ciclo ausente; segunda etapa retomava a primeira; falha de rede na retomada permitia sair com ponto desatualizado. Cada comportamento foi corrigido e reexecutado pela fronteira pública.

## Revisão independente

Skill code-review aplicada contra a base acima, em dois subagentes GPT-6 Luna, esforço Max, substituição expressamente autorizada pelo usuário nesta execução. Testes e inspeção visual são evidências separadas dessa leitura de código.

### Standards

Zero achados pendentes após releitura. Corrigida a repetição do contexto compartilhado, conforme ADR 0007; removida a duplicação do mapa climático. O predicado das duas guardas de saída foi unificado em retomadaPendente().

### Spec

Zero achados concretos. A variante A foi confirmada, o perfil é contínuo, os parâmetros foram separados e a retomada mantém a etapa selecionada com confirmação antes da saída.

Totais finais: Standards 0 pendentes; Spec 0 pendentes.

## Comparação visual

A referência A detalha o perfil, mas usa listas ilustrativas nas demais telas. A implementação mantém a ficha contínua com dois agrupamentos em ordem, navegação local à esquerda no desktop, títulos Georgia, corpo Segoe UI, superfícies claras, botões verdes e faixa de contexto verde escura. O contexto e os dados representam a Revisão e o Ciclo reais. O cadastro de Talhão não recebeu atributos de produção.

A barra de Inventário e a gestão de Revisões seguem os contratos reais e permanecem acima do percurso local. A seção corrente recebe foco ao navegar, trazendo o formulário à área visível. A navegação empilha em duas colunas nos tamanhos menores. Ajustes específicos de produção/manejo permanecem disponíveis em Parâmetros; os fatores regionais compartilhados ficam em Escopo e contexto. As mensagens de salvamento vêm da API, e visitar uma seção não a marca como concluída.

As capturas da referência em tablet/celular registram a largura mínima original, com transbordamento. A implementação adapta essa composição e verifica ausência de rolagem horizontal em cada captura. Nenhuma fidelidade literal foi inferida dos testes funcionais: as diferenças de campo, contexto, quantidade de etapas e responsividade decorrem das adaptações de domínio listadas acima.

Consulte [capturas e comparação por tela](evidencias-issue44/README.md). As capturas completas preservam o conteúdo inteiro; arquivos com sufixo viewport mostram o recorte da tela no tamanho solicitado.

## Resultados de validação

- Backend: Maven 3.9.9, Java 25.0.2, 386 testes, zero falhas/erros/ignorados. H2 2.3.232; migrações até V16.
- Frontend: Vitest, 105 testes em 22 arquivos, todos aprovados.
- Build: TypeScript e Vite aprovados após os ajustes de revisão, 81 módulos.
- Navegador: 180 cenários exercitados (60 em cada resolução); 179 aprovados na execução completa, 1 timeout na entrada da sessão em celular. O cenário afetado passou em 3 reexecuções consecutivas, sem alterar o código nem o teste entre execuções. Os 18 cenários novos da issue passaram integralmente.
- PostgreSQL nativo não foi executado nesta issue; H2 em compatibilidade PostgreSQL não equivale a essa certificação. Nenhuma fórmula nem migração de banco foi alterada.

Comandos: `mvn test` em Backend; `npm test -- --run`, `npm run build` e `npm run test:e2e -- --timeout=60000` em Frontend. Para reproduzir somente os novos percursos: `npm run test:e2e -- tests/preenchimento-flow-a.spec.ts`. A configuração executa os três projetos e inicia API Spring/H2 e Vite em portas exclusivas de teste.

A validação inicial desktop revelou três testes com seletores que ainda presumiam a composição anterior; foram adaptados para navegar a Perfil produtivo, Parâmetros ou Escopo e contexto antes de ler os mesmos dados. Nenhum oráculo agrícola foi removido ou afrouxado.

A falha isolada ocorreu em territorialidade-ciclo, antes de abrir o Inventário: POST /api/autenticacao/entrar retornou 200; GET /api/autenticacao/sessao ficou sem resposta HTTP no trace (status -1), e a tela voltou ao login. As consultas de organização retornaram 200. A causa da interrupção não foi determinada; o tratamento de sessão em App.tsx é preexistente e não foi alterado. A repetição direcionada usou `--project=celular tests/territorialidade-ciclo.spec.ts --grep "prepara ajustes de solo distintos" --repeat-each=3` e terminou com 3 aprovações. Isso não é apresentado como uma execução única de 180/180 sem intermitências.

As 63 capturas finais foram conferidas; os 24 recortes viewport têm as dimensões solicitadas, e os links locais da matriz foram verificados. A inspeção confirmou a ordem da ficha, hierarquia, contexto, navegação e controles responsivos descritos no índice. Não há desvio funcional/visual identificado pendente dentro deste escopo; a intermitência de sessão e a ausência de certificação PostgreSQL nativa ficam explícitas.

## Publicação e rastreamento

Publicação, merge se necessário, encerramento e atualização do Trello foram expressamente autorizados pelo responsável. A implementação foi publicada em [1d9cbca4309a91881140c3d45da960872f096527](https://github.com/moments342/AgriCycle-Calc/commit/1d9cbca4309a91881140c3d45da960872f096527), com `HEAD`, `origin/main` e `main` remota conferidos nesse commit após o push. A atualização foi direta; não houve necessidade de merge. Este registro de rastreamento é uma atualização documental posterior à implementação.

A [issue #44](https://github.com/moments342/AgriCycle-Calc/issues/44) foi relida e confirmada como `closed`/`completed`, com os 13 critérios marcados. O [cartão da #44](https://trello.com/c/CRc3jfMD) foi relido após cada alteração: descrição com fontes e limites, checklist 13/13, lista Concluídos e cartão completo. As [evidências foram publicadas na #41](https://github.com/moments342/AgriCycle-Calc/issues/41#issuecomment-5842432827); seu aceite integrado permanece aberto, assim como o mapa #13.

Também foi corrigido o [cartão histórico da #43](https://trello.com/c/t6Z3oDhb), ainda listado como A Fazer. O GitHub confirmou que essa issue foi excluída (HTTP 410). Seu escopo foi absorvido pela [#30](https://github.com/moments342/AgriCycle-Calc/issues/30), cuja conclusão `completed`, dez critérios e evidências publicadas em `75cab3f` foram conferidos. O cartão duplicado foi identificado como absorvido e arquivado, preservando o checklist original como histórico. A entrega canônica continua no [cartão da #30](https://trello.com/c/UEtcsTbl), em Concluídos.
