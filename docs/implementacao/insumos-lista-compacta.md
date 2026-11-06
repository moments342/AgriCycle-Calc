# Insumos agrícolas — lista compacta na aplicação real

Entrega local de 5 de novembro de 2026, conforme [plano aprovado](../specs/implementacao-prototipo-a-insumos.md). Referência visual: VariantA e o ajuste local aprovado do protótipo, que foi preservado.

## Implementação

- Etapas em faixa horizontal com ordem, nome, contagem pela fonte territorial ativa e seleção acessível. A faixa mantém a etapa selecionada visível ao mudar sua largura, sem alargar a página.
- Inclusão progressiva de etapa com escolha de tipo; nome, declaração e ordenação reunidos em detalhe expansível. Remoção e troca de fonte continuam exigindo confirmação real.
- Aplicações independentes, com contorno completo de 1 px, raio de 10 px e intervalo de 16 px. Cabeçalho aberto usa os tokens de seleção do produto e seta do sistema de ícones.
- Produto, tipo, quantidade, unidade e declaração acompanham o estado React atual. Zero, ausência e número inválido permanecem distintos. “Dose informada” descreve somente a quantidade.
- Composição, metais e PestLCI usam os componentes agrícolas existentes em complementos expansíveis. Catálogo completo, busca, entrada manual, referências, classificações e dados antigos permanecem disponíveis.
- Expansão fica em estado de interface, indexada pela identidade existente. Troca de etapa, edição, autosave e reordenação preservam o estado; abrir detalhes não escreve no documento. A orientação abre os ancestrais do campo de destino.
- Produto e tipo ficam lado a lado quando há espaço; os grupos empilham nas menores larguras. Controles mantêm a altura compartilhada e foco visível.

Os arquivos de produto alterados são `Frontend/src/Ciclos.tsx`, `ProdutoDaEntrada.tsx`, `IconeInventario.tsx`, `ciclos.css` e `useRascunhoCiclo.ts`. O último corrige o aviso de espera quando uma edição é desfeita antes do envio e o documento volta exatamente à versão confirmada; tentativas em andamento, recibos incertos e conflitos continuam protegidos. O caso foi reproduzido antes da correção e tem cobertura E2E sem escrita nem mudança de versão.

Não houve alteração de API, schema, fórmula, motor ou backend. pH herdado, massa fresca colhida e os congelamentos de pastejo, solos orgânicos, Operações e combustíveis e Resíduos sólidos foram conservados.

## Verificação visual

Geometria medida em **320, 390, 768 e 1440 px**, nos estados com duas aplicações abertas, recolhidas e uma aberta. Conferidos contorno, raio, intervalo de 16 px, controles de pelo menos 44 px e ausência de rolagem horizontal na página. Nomes extensos foram exercitados. Houve uma inspeção conjunta e uma confirmação após os ajustes; não se seguiu um ciclo aberto de polimento.

Capturas da tela React com dados de ensaio persistidos pela API real:

- [Desktop, duas aplicações abertas](../../.runtime/insumos-a-real/desktop.png).
- [Celular, uma aplicação aberta e outra recolhida](../../.runtime/insumos-a-real/celular.png).
- Demais estados e larguras: `.runtime/insumos-a-real/geometria-final/`.

O detector de layout do Impeccable retornou `[]` para os componentes e estilos alterados. As capturas usam os produtos do catálogo da Revisão; não são capturas do protótipo.

## Validação funcional

- Testes unitários do frontend: **172 passaram, em 31 arquivos**.
- Build TypeScript/Vite: passou; permanece o aviso de chunk maior que 500 kB.
- E2E funcionais: **150 passaram** — 147 na rodada consolidada com dois workers e mais três cenários de recibo incerto, em desktop (1440 px), tablet (768 px) e celular (390 px).
- Geometria: **um E2E passou**, com as quatro larguras e três estados de expansão; total de **151 E2E aprovados**.
- `git diff --check`: passou.

Os cenários exercitam inclusão de dois insumos, resumo imediato, unidade, quantidade zero/vazia/inválida, expansão, teclado e foco, identidade ao ordenar, remoção cancelada/confirmada, troca de produto, retomada, recarga após **Salvo no servidor**, fontes consolidadas e distribuídas, confirmação de troca de fonte, comparação entre abas, consulta de Administrador sem mutação e navegação até campos internos de composição/metais. Incluem mineral catalogado/manual, corretivo, orgânico, vinhaça e resultados externos de defensivo. Conclusão e resultados de Amônia, fósforo e metais conservam as verificações numéricas dos testes existentes; há também finalização e cópia de Inventário.

Comandos reproduzíveis a partir da raiz do projeto, com os servidores E2E descartáveis gerenciados pela configuração padrão:

```powershell
npm.cmd --prefix Frontend run test -- --run
npm.cmd --prefix Frontend run build
npm.cmd --prefix Frontend run test:e2e -- insumos-lista-compacta.spec.ts requisitos-fosforo-metais.spec.ts territorialidade-ciclo.spec.ts preenchimento-flow-a.spec.ts simplificacao-percurso.spec.ts produtos-por-etapa.spec.ts metais-simplificados.spec.ts ph-personalizado.spec.ts --workers=2
npm.cmd --prefix Frontend run test:e2e -- insumos-geometria.spec.ts --project=desktop
git diff --check
```

Nesta execução, uma configuração temporária reutilizou apenas as instâncias descartáveis iniciadas para a tarefa; ela foi removida ao final. Registros: [unitários](../../.runtime/insumos-a-unitarios-final.log), [build](../../.runtime/insumos-a-build-final.log), [147 E2E](../../.runtime/insumos-a-integracao-final.log), [três casos de recibo incerto](../../.runtime/insumos-a-recibo-incerto.log) e [geometria](../../.runtime/insumos-a-geometria-final.log).

Testes antigos foram adaptados à abertura progressiva dos campos. Expectativas desatualizadas de pH da etapa, texto de massa fresca e módulos congelados passaram a verificar as regras atuais; as verificações de dados e resultados foram mantidas. A fixture antiga de requisitos usa a atualização explícita do documento antes de editar.

## Ambiente e acesso

O endereço principal existente, **http://localhost:5173**, já serve o componente real atualizado; seu backend na porta 8080 foi preservado. A integração usou uma instância separada do frontend na porta 15173 e backend Spring Boot descartável na porta 18081, com H2 em memória no modo PostgreSQL. Nenhum dado de ensaio foi escrito no backend principal.

Essa validação comprova os cenários executados em Chrome e no backend descartável. Não representa homologação em PostgreSQL real, outros navegadores, dispositivos físicos ou produção. Não houve commit, push, deploy ou publicação.

## Revisão final das alterações

Revisão adicional solicitada pelo usuário, sobre o diff local em relação ao HEAD `a34bec0ab736df1f67499fe76d714e60264db49c`, incluindo os testes novos da entrega. O ajuste aprovado do protótipo foi preservado. As revisões independentes de padrões e aderência ao plano foram somente de leitura; as correções ficaram no frontend.

### Padrões

Nenhuma violação documentada ou smell material que exigisse refatoração foi confirmado. Mantidos os componentes agrícolas reais, a identidade dos registros, a separação entre documento e retomada e o bloqueio de escrita em consulta. Não foi necessária mudança adicional no protocolo de autosave.

### Aderência ao plano e correções

Os três problemas foram reproduzidos em E2E antes das respectivas correções:

- **Regressão da expansão: teor ausente em referência parcial de metais.** O backend aponta um teor individual, mas seu input só existe no modo manual. A navegação caía em “Tipo de entrada” e mantinha o novo complemento fechado. Agora, na ausência do input exato, ela revela e foca o grupo de metais já existente. A escolha de informar manualmente continua explícita: navegar não grava teores nem altera o modo de referência. Quando o input manual existe, ele mantém a prioridade do foco.
- **Problema preexistente: pendência genérica por Talhão.** O destino tem campo vazio e não encontrava o recorte, levando o foco ao título da seção. A busca agora respeita a etapa de destino e aceita o campo genérico para encontrar a declaração do Talhão correto.
- **Problema preexistente: resumo com recibo incerto.** Ao enviar dose 200, perder o recibo e voltar localmente a 100, a igualdade com a última versão conhecida reexibia o resumo antigo de 100, embora o servidor tivesse 200. O resumo agora usa a mesma confirmação exigida pelo painel de cálculos; fica suspenso até recuperar o recibo e salvar a edição posterior.

Essas correções atendem à abertura dos destinos internos e à distinção entre valores locais e confirmação do servidor exigidas no plano. Não permaneceu achado material conhecido após as correções e as verificações abaixo. Padrões: zero violações confirmadas; aderência ao plano: três achados de prioridade P2 corrigidos.

### Verificações desta revisão

- **172 testes unitários** e build aprovados novamente.
- **156 E2E integrados aprovados**, incluindo os dois primeiros casos novos e os fluxos de produtos, referências, autosave, consulta, fontes territoriais, pendências, conclusão e resultados, em desktop, tablet e celular.
- Após o último fallback de metais: **39 E2E focais aprovados** nos três tamanhos, cobrindo todos os casos novos, insumos/autosave e orientação de fósforo/metais. Essa contagem inclui cenários reexecutados da rodada integrada.
- `git diff --check` aprovado; HEAD e CSS preexistente do protótipo permaneceram inalterados nesta revisão.
- Cobertura nova em `Frontend/tests/insumos-revisao-final.spec.ts`; nenhuma mudança de API, schema, fórmula ou backend.

Registros: [reprodução inicial](../../.runtime/insumos-revisao-red.log), [dose com recibo perdido](../../.runtime/insumos-revisao-resumo-red.log), [regressão de metais](../../.runtime/insumos-revisao-metais-red.log), [156 E2E](../../.runtime/insumos-revisao-green.log), [rodada focal](../../.runtime/insumos-revisao-focal-final.log), [unitários](../../.runtime/insumos-revisao-unitarios.log) e [build](../../.runtime/insumos-revisao-build.log).
