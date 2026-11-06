# Implementação do protótipo A nos insumos agrícolas

Status: aprovado pelo usuário para implementação em um novo chat do projeto AGRICYCLE.
Data: 5 de novembro de 2026.

## Objetivo e referência aprovada

Aplicar à seção **Insumos agrícolas** do editor real de Ciclos a organização do **protótipo A — Lista compacta**, incluindo a separação visual entre aplicações aprovada nesta conversa. O usuário aprovou a proposta completa e, em seguida, o reforço da divisão entre os diferentes insumos.

Referência visual e de interação:

- `Frontend/src/prototype-insumos/index.html?variant=A`, servido pelo Vite em `http://localhost:5173/src/prototype-insumos/index.html?variant=A`.
- `VariantA` em `Frontend/src/prototype-insumos/prototype.js` e os estilos em `Frontend/src/prototype-insumos/prototype.css`.
- Captura aprovada após o ajuste: `.runtime/insumos-a-divisao/mobile.jpg`. O código local do protótipo é a referência principal; imagens antigas podem anteceder o ajuste.

As aplicações devem formar blocos independentes com contorno completo, intervalo de 16 px, cabeçalho suave, destaque verde no bloco aberto e seta que indique abertura e recolhimento. A separação precisa continuar perceptível com duas aplicações abertas, com todas recolhidas e no celular.

## Escopo e limites

Promover a organização visual do A para a aplicação React existente. Preservar a identidade do AgriCycle, a navegação do Ciclo, os componentes agrícolas e todos os dados e comportamentos reais. Não portar o estado em memória, o `innerHTML`, o catálogo reduzido, os dados fictícios, a barra comparadora A/B/C ou a navegação ilustrativa do protótipo.

O trabalho é de frontend. Não exige, por princípio, alteração de API, schema, banco, motores ou fórmulas. Se a execução revelar necessidade de mudar contrato de domínio ou cálculo, registrar a necessidade e resolvê-la separadamente antes de ampliar esse escopo.

Não publicar, fazer deploy, commit ou push. Preservar alterações locais existentes, especialmente o ajuste já aprovado de `prototype.css`; não restaurar, sobrescrever ou incorporar trabalho alheio. O protótipo continua disponível como referência.

## Código real a integrar

Inspeção inicial feita sobre a árvore local:

| Área | Arquivos e pontos existentes |
| --- | --- |
| Etapas e aplicações | `Frontend/src/Ciclos.tsx`: `EditorCiclo`, `EntradasDaEtapa`, `ListaEntradas`, `Entrada`, `ResumoEtapa` |
| Estilos reais | `Frontend/src/ciclos.css`; tokens e controles de `Frontend/src/meuTrabalho.css` |
| Produto e catálogo | `Frontend/src/ProdutoDaEntrada.tsx`, `Frontend/src/rotulosCatalogos.ts`, catálogo já integrado |
| Complementos | `Frontend/src/AplicacoesAgricolas.tsx`, `Frontend/src/MetaisCiclo.tsx`, `Frontend/src/PestLciCiclo.tsx` |
| Persistência e orientação | `Frontend/src/ciclosApi.ts`, `Frontend/src/usePercursoCiclo.ts`, controles agrícolas, `ConfirmarRemocao` e localização de pendências/requisitos |

Reconfirmar os nomes e contratos no início da execução. Extrair um componente de insumos somente se isso simplificar a integração; evitar refatoração transversal de `Ciclos.tsx`.

## Plano de execução

### 1. Registrar a linha de base

- Ler as instruções aplicáveis do repositório e a skill Impeccable. Tratar a tarefa como ajuste da interface existente, com preservação de identidade, conteúdo, funções e stack.
- Registrar `git status`, a referência visual aprovada e os componentes reais afetados. Não trocar de branch nem criar worktree sem solicitação.
- Mapear inclusão, alteração, ordenação, remoção, autosave, retomada, navegação para pendências e consulta antes de alterar o JSX.
- Escolher cenários representativos sem Talhões, com entradas consolidadas e com entradas distribuídas por Talhão; incluir rascunho antigo e consulta sem edição.

### 2. Aplicar a navegação e o cabeçalho de etapas do A

- Substituir a navegação lateral local de etapas pela faixa horizontal do A, mantendo o percurso geral do Ciclo.
- Cada etapa mostra ordem, nome e contagem de aplicações. O destaque da etapa selecionada deve usar estado acessível e não depender apenas de cor.
- Contar aplicações consolidadas ou distribuídas a partir do documento real. Não somar doses de unidades ou bases diferentes para produzir um resumo artificial.
- Manter **Adicionar etapa** no topo, com seleção explícita do tipo e abertura progressiva do formulário.
- No detalhe da etapa, mostrar nome, tipo, declaração e origem territorial. Reunir nome, situação e ordenação em um disclosure equivalente a **Ajustar nome, situação e ordem da etapa**.
- Preservar confirmação e retorno de foco na remoção de etapa, inclusive o aviso de que seus recortes por Talhão também serão removidos. Não substituir a confirmação persistente por um Desfazer fictício.
- Manter a origem consolidada/distribuída acessível, os avisos por Talhão e a confirmação existente ao trocar fonte. Não ratear entradas automaticamente.

### 3. Transformar cada entrada no bloco expansível aprovado

- Reutilizar a identidade e os callbacks de `ListaEntradas` e `Entrada`.
- Cabeçalho com número de ordem, nome real do produto, tipo, quantidade com unidade, situação e indicador de expansão. Produtos ausentes têm texto de orientação.
- Derivar o resumo do estado React atual: alterar produto, quantidade, unidade, declaração ou posição atualiza o cabeçalho imediatamente, sem exigir fechar e abrir.
- Usar **Quantidade a informar** ou equivalente para ausência. Zero, campo vazio e valor inválido seguem regras distintas do domínio; não usar coerção booleana ou números fictícios para decidir completude.
- Um indicador como **Dose informada** descreve apenas a quantidade, sem sugerir validade de todos os complementos, salvamento confirmado ou prontidão dos cálculos.
- Abrir a aplicação nova e levar o foco ao campo adequado. Permitir várias aplicações abertas e manter a expansão durante edição, autosave e reordenação.
- Abrir os disclosures necessários quando uma pendência ou orientação leva a um campo interno; não esconder o destino do foco.
- Preservar os identificadores `data-entrada-id`, `data-etapa-id`, `data-talhao-id`, `data-requisito-campo`, as chaves React estáveis e a retomada `ETAPA:<id>`.
- Manter ordenação, limites de primeira/última posição, remoção confirmada e retorno de foco. Não recriar IDs ao mover uma aplicação.

### 4. Organizar os campos sem perder capacidades reais

- Manter tipo e produto no primeiro grupo; quantidade e unidade no grupo seguinte, conforme o A.
- Reutilizar `ProdutoDaEntrada`, `CampoMedida`/`CampoDecimal` e os componentes de composição, metais e PestLCI. Não substituí-los pelos seletores simplificados do protótipo.
- Preservar catálogo apenas onde atualmente permitido, busca, entrada manual, troca de produto com confirmação e tipo inicial conforme a etapa.
- Apresentar composição e metais como complementos expansíveis com resumo útil, mantendo os campos próprios de fertilizante mineral, orgânico, vinhaça, corretivo e demais tipos existentes.
- Preservar classificação de CO₂ fóssil, densidades, frações, unidades, fatores, valores manuais, referências, ajuda contextual e resultados externos de PestLCI aplicáveis.
- Aplicar a mesma estrutura de aplicações nos recortes por Talhão. Declarações e avisos territoriais continuam no escopo correto.
- Na consulta, permitir abrir detalhes e ajudas, mantendo a proteção de escrita e os dados legíveis. Abrir um disclosure não deve salvar nem alterar um documento.
- Manter o resumo derivado da etapa e sua distinção entre dados atuais não confirmados e dados salvos no servidor.

### 5. Aplicar os estilos aprovados e a adaptação responsiva

- Usar classes e tokens do produto real, com escopo na seção de insumos. Evitar importar `prototype.css` ou mudar globalmente todos os `details` do aplicativo.
- Referência inicial do A aprovado: contorno de 1 px; raio de 10 px; 16 px entre aplicações; cabeçalho `--mt-soft`; cabeçalho aberto `--mt-selection`; contorno aberto `--mt-green`; fundo do corpo `--mt-surface`.
- Corpo com espaçamento interno suficiente para conter todos os campos e as ações, sem confundi-los com a aplicação seguinte. Adaptar os espaçamentos menores sem estreitar indevidamente os controles.
- Manter controles com a altura compartilhada de 46 px, foco visível, contraste e alvos de toque existentes. Usar o sistema de ícones do projeto.
- No desktop, preservar a densidade da lista compacta. Em telas estreitas, empilhar grupos e ações quando necessário; a rolagem horizontal das etapas deve ser local, sem alargar a página.
- Nomes longos, várias etapas e muitas aplicações não podem encobrir botões, cortar títulos essenciais ou sobrepor campos e ações.

### 6. Preservar as decisões atuais de cálculo

Essas regras já pertencem ao produto e devem continuar valendo após a mudança visual:

- A produção informada é tratada como massa fresca colhida; não reintroduzir a pergunta de confirmação.
- Pastejo e solos orgânicos permanecem congelados e sem influência ativa nos cálculos.
- Operações e combustíveis e Resíduos sólidos continuam fora do percurso e das contribuições ativas; não reativar módulos a partir de controles ilustrativos do protótipo. Preservar os tipos e dados legados conforme o contrato atual, sem redefini-los por dedução.
- O pH dos insumos continua herdado do Talhão aplicável, da Revisão ou da referência regional. Não criar escolha de personalização de pH na etapa nem consumir ajustes legados de `etapa.solo`.
- Ausência, zero, Não ocorreu, pendência, erro e resultado desatualizado continuam distintos.
- Autosave continua salvando rascunhos incompletos sem calcular; conclusão e finalização continuam explícitas. Nenhum bloco de interface cria novas fórmulas ou fontes concorrentes.

### 7. Validar e entregar

- Rodar os testes unitários do frontend e o build: `npm.cmd --prefix Frontend run test -- --run` e `npm.cmd --prefix Frontend run build`.
- Adaptar testes existentes apenas quando a estrutura ou os rótulos mudarem; preservar suas verificações de negócio. Priorizar `produtos-por-etapa.spec.ts`, `territorialidade-ciclo.spec.ts`, `metais-simplificados.spec.ts`, `ph-personalizado.spec.ts`, `simplificacao-percurso.spec.ts` e os cenários de retomada de `preenchimento-flow-a.spec.ts`.
- Acrescentar cobertura de integração útil para a nova navegação e expansão: inclusão e edição de dois insumos, troca de etapa, reordenação com identidade preservada, remoção cancelada/confirmada, recarga após salvamento e navegação direta para pendência interna.
- Verificar entrada mineral catalogada e manual, corretivo, orgânico/vinhaça e defensivo/PestLCI conforme aplicabilidade. Não reduzir a validação ao exemplo UAN/TSP.
- Exercitar ao menos um cenário consolidado e um distribuído, consulta sem mutação e um percurso que conclui o Ciclo e consulta os resultados reais na infraestrutura E2E descartável. A mesma entrada agrícola deve continuar produzindo os mesmos dados normalizados e resultados esperados.
- Esperar **Salvo no servidor** antes de consultar a API ou recarregar para conferir persistência. Não usar o protótipo, screenshots ou mocks como evidência de integração com o backend.
- Verificar geometria nas larguras 320, 390, 768 e 1440 px. Inspecionar screenshots focadas de desktop e celular, incluindo a fronteira entre dois insumos; fazer uma rodada conjunta e, se houver correções, no máximo uma confirmação adicional.
- Conferir navegação por teclado, foco ao incluir/mover/remover, leitura dos resumos, expansão de complementos e ausência de rolagem horizontal na página.
- Executar `git diff --check`, revisar o diff e registrar arquivos alterados, verificações que passaram e limites encontrados. Se não houver alteração no backend, não executar sua suíte inteira sem necessidade; usar os cenários integrados pertinentes.
- Entregar a tela real funcionando, o endereço para acesso, evidência visual comparável ao A e o resumo das validações. Não encerrar apenas com outra proposta ou com alterações no protótipo.

## Critérios de aceite

- A tela real de Insumos agrícolas reproduz a organização do A: etapas no topo e aplicações compactas expansíveis com separação inequívoca.
- É possível identificar onde começa e termina cada insumo aberto ou fechado, no desktop e no celular.
- Campos, complementos, ajuda, unidades, declarações, dados territoriais, confirmações e permissões continuam disponíveis e corretos.
- Edição, autosave, retomada, ordenação, remoção e orientação para pendências funcionam com dados reais e IDs preservados.
- O resumo visual acompanha o valor digitado e não confunde quantidade preenchida com cálculo válido ou dado já salvo.
- Os cálculos, contratos, históricos e decisões atuais permanecem preservados.
- Não há barra de comparação, dados fictícios ou callbacks de demonstração na tela real.
- A validação informa o que foi executado e o que não pôde ser confirmado; não há commit, push ou publicação nesta entrega.
