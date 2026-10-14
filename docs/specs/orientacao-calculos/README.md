# Orientação de preenchimento e modularização dos cálculos

Planejamento de implementação solicitado em 26/09/2026. Base examinada: `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`. Este documento especifica trabalho futuro; não declara funcionalidades implementadas nem testes executados nesta entrega.

## Contrato corrente de preenchimento — 13/10/2026

O planejamento, os critérios e o estado de tracker abaixo são registros de 26/09/2026. A [spec de simplificação](../simplificacao-preenchimento-fatores-personalizados.md) e a [matriz #54–#65](../../implementacao/matriz-fatores-personalizados.md) substituem suas cláusulas de citação exigida e confirmação regional de erosão. As sete páginas recebem notas por família; seus checklists, exemplos e evidências originais não são reescritos como verificações da simplificação.

A orientação corrente não oferece citação como input, pendência, contador ou tarefa. Referências técnicas e fontes textuais antigas ficam em consulta secundária. Unidade/base, condição de obrigatoriedade, origem territorial, classificação, modelo, período, consumidores e destino de preenchimento continuam explícitos. Os fatores usados são os efetivos: referências válidas automáticas ou ajustes selecionados em blocos ativos, conforme a precedência por campo. Desativar preserva valores/seleção e herda o nível aplicável; ajuste ativo vazio fica pendente. Dados necessários sem referência permanecem acessíveis, sem backup inativo consumido ou zero inventado.

Ajuda explicativa usa `?` por clique/toque/teclado, com nome contextual, Escape e retorno de foco, inclusive em consulta somente leitura. Rótulos, unidades, erros, avisos de ação e salvamento permanecem visíveis. Diagnóstico, resumo, preparação e assinatura usam a mesma resolução; ajuda, citação descritiva e backups inativos não alteram atualidade. Consultar/navegar continua sem executar motores nem adotar catálogos novos. Fórmulas, métodos, congelamento, recortes, falhas independentes, contribuição mínima, permissões e limites científicos permanecem.

## Objetivo

O Assistente técnico deve entender quais dados alimentam cada cálculo, quais já existem, quais faltam, por que são necessários e onde preenchê-los. O sistema continua recebendo dados agrícolas compartilhados, calculando somente nos comandos existentes e preservando as fórmulas, o contexto congelado e o histórico.

A implementação será dividida em sete entregas verticais. Cada uma inclui diagnóstico no backend, leitura HTTP autorizada, orientação na interface real, integração com conclusão/recálculo, documentação e testes públicos. Não há ticket isolado de banco, API, tela ou testes.

## Situação observada

Base examinada em 26/09/2026: commit local `b019e1e6048e0197aad440cd6c21d3f0eb17ff2e`, que inclui a humanização de mensagens sobre a refatoração de Lote/Percurso `03c7eb0ba04ee336444844364a9e7cddbe978bf1`. A consulta à main remota nesta data retornou `03c7eb0`; não pressupor que o commit local já esteja publicado. Antes de implementar em outro checkout, conferir a base e preservar as mudanças existentes, sem repetir a refatoração já entregue.

- Os doze tipos calculáveis já têm implementações especializadas. `MotorCiclo` concentra versões e dependências, consumidas pelo Lote e pela atualidade dos resultados.
- `LoteCalculo` já é o módulo externo de conclusão/recálculo. A melhoria proposta aprofunda sua organização interna; não desfaz a extração registrada em [Aprofundamento do Lote e Percurso](../aprofundamento-lote-percurso.md).
- `usePercursoCiclo` já coordena autosave, retomada, cópia e confirmação. A nova orientação deve usar suas ações, sem criar uma segunda coordenação de salvamentos.
- O Documento agrícola produz pendências de validade do Ciclo. Há requisitos específicos avaliados depois, na adaptação e na execução de cada cálculo. Esses dois conjuntos não são equivalentes.
- O editor reúne parâmetros ambientais sem uma relação completa entre campo, consumidor, obrigatoriedade condicional e situação do preenchimento. A prévia já apresenta situações, motivos e dependências após as tentativas.
- O fluxo manual de Ciclos usa `ExecucaoPestLciCiclo` e o mapeamento regional aprovado. Ele não pode ser substituído pelo contrato legado de PestLCI apenas para uniformizar classes.

Pontos de entrada conferidos, que deverão ser revalidados na implementação:

| Responsabilidade | Código atual |
| --- | --- |
| Edição e parâmetros do Ciclo | [Ciclos.tsx](../../../Frontend/src/Ciclos.tsx) |
| Coordenação do preenchimento | [usePercursoCiclo.ts](../../../Frontend/src/usePercursoCiclo.ts) |
| Documento e pendências agrícolas | [DocumentoAgricola.java](../../../Backend/src/main/java/com/agricycle/p03/trabalho/DocumentoAgricola.java) |
| Registro de motores e dependências | [MotorCiclo.java](../../../Backend/src/main/java/com/agricycle/p03/trabalho/MotorCiclo.java) |
| Conclusão e recálculo | [LoteCalculo.java](../../../Backend/src/main/java/com/agricycle/p03/trabalho/LoteCalculo.java) |
| Contexto compartilhado de nitrogênio | [AdaptadorNitrogenioCiclo.java](../../../Backend/src/main/java/com/agricycle/p03/trabalho/AdaptadorNitrogenioCiclo.java) |
| Apresentação dos resultados | [ResultadosCiclo.tsx](../../../Frontend/src/ResultadosCiclo.tsx) |

## Experiência proposta

Preservar o percurso aprovado: Perfil produtivo, Manejo, Parâmetros ambientais e Revisão/conclusão. Acrescentar uma consulta local “Cálculos deste Ciclo”, acessível durante o preenchimento e na revisão final, sem criar uma nova etapa obrigatória.

Para cada cálculo coberto, apresentar nome agrícola, finalidade breve, situação dos dados, dados disponíveis, pendências, origem das referências e dependências. Uma mesma informação aparece como compartilhada entre consumidores, mas continua tendo um único local de edição. O detalhamento pode ser aberto progressivamente; evitar exibir todos os campos técnicos de todos os motores ao mesmo tempo.

Cada pendência deve oferecer “Preencher” ou “Conferir referência”, levando à seção, etapa, aplicação, Talhão ou contexto correto. O destino foca o campo ou o grupo acessível e oferece retorno à consulta. A navegação preserva autosave e o ponto de retomada. Se o destino exigir alteração de contexto congelado, apresentar o fluxo explícito já existente; o diagnóstico não altera a Revisão automaticamente.

Exemplo de apresentação, dependente dos dados efetivamente presentes: “Lixiviação de nitrato: falta informar profundidade de raiz e confirmar a base da produção. Chuva disponível na referência da Revisão. Dados de fertilizante compartilhados com Amônia, NO₂ e N₂O.” Não anunciar que esses são os únicos requisitos do modelo.

Campos devem explicar unidade, base territorial/temporal, fonte exigida, consumidores e condição de obrigatoriedade. Um campo resolvido por referência válida não deve exigir redigitação. Um valor manual que prevalece sobre referência deve mostrar essa precedência. Campos condicionais não podem desaparecer apagando dados já informados.

## Contrato da avaliação de requisitos

### Interface HTTP proposta

Adicionar uma leitura autorizada `GET /api/trabalho/ciclos/{id}/requisitos-calculo`. Ela avalia o Documento agrícola salvo e o contexto congelado correspondente. A leitura não executa motores, não calcula emissões, não altera versões, não cria lotes/snapshots e não muda a prontidão oficial da Revisão.

A resposta deve identificar Ciclo, Revisão, suas versões, schema do Documento e versão da avaliação. Deve transportar uma coleção por cálculo, com cobertura do diagnóstico detalhado, requisitos, dependências e navegação estruturada. Os nomes finais dos tipos internos podem seguir as convenções da implementação; a semântica abaixo é obrigatória.

| Informação | Semântica |
| --- | --- |
| Identificador do cálculo | Mesmo registro utilizado pelo Lote; resíduos recebem identidade declarativa própria |
| Cobertura detalhada | Disponível ou ainda não implementada nesta entrega incremental; ausência de cobertura nunca equivale a não aplicabilidade |
| Aplicabilidade | Aplicável, não aplicável com regra/fatos explícitos, ou indeterminada |
| Situação dos dados | Pendentes ou suficientes para preparar as entradas, sem prometer sucesso numérico |
| Requisito | Código estável, rótulo, finalidade, unidade, base temporal e territorial, condição, situação e motivo |
| Localização | Ciclo/Revisão/Talhão/etapa/aplicação, com IDs estáveis e chave do campo; não depender apenas de posição no array |
| Origem | Manual, contexto congelado da Revisão/Talhão, catálogo congelado, padrão já previsto pelo modelo ou derivado |
| Dependência | Cálculo fornecedor, motivo e escopo; distinguir dados do fornecedor incompletos, execução ainda não realizada e resultado existente inválido/desatualizado |
| Versões | Versões efetivamente avaliadas, permitindo rejeitar apresentação obsoleta no cliente |

Separar três eixos: aplicabilidade, suficiência dos dados e situação dos resultados. “Dados suficientes; será calculado ao concluir” não significa “Atual” ou “Calculado”. Um consumidor pode ter suas entradas manuais completas e aguardar uma execução normal do fornecedor; isso não deve pedir digitação de NH₃/NO₃ nem criar um bloqueio circular no rascunho.

O diagnóstico deve coletar todas as pendências determináveis de uma vez. Se um requisito depende de uma escolha ainda ausente, mostrar a escolha pendente e a condição; não inventar requisitos derivados. Documento incompleto, decimal inválido ou schema antigo legível deve produzir diagnóstico controlado, sem erro 500 e sem migração implícita.

A avaliação usa as mesmas regras de preparação e obrigatoriedade consumidas na execução. A UI não mantém uma cópia dessas regras. Os motores conservam suas próprias guardas matemáticas, pois dados suficientes não garantem que a tentativa terá sucesso.

### Consistência durante o preenchimento

- Consultar após confirmação do autosave, utilizando as versões confirmadas. Respostas atrasadas de outra versão ou Ciclo não podem substituir o estado corrente.
- Enquanto houver edição não confirmada, salvamento em andamento, conflito ou falha de consulta, indicar avaliação pendente/desatualizada. Não pintar um resultado antigo de “completo”.
- A consulta deve ler Documento e contexto coerentes. Reavaliação após adoção explícita de contexto utiliza as novas versões, sem reescrever histórico.
- Conclusão e recálculo continuam validando seus próprios comandos e versões. Nunca confiar no diagnóstico mostrado anteriormente pelo navegador.
- Consultas de histórico e Revisões oficiais preservam o estado congelado; não reinterpretar sucesso histórico com regras atuais de preenchimento. A nova orientação é prioritariamente do rascunho editável; consultas somente leitura devem ser identificadas como tais e não oferecer mutação.

## Modularização interna

O Lote continua sendo a única interface externa de coordenação e a autoridade transacional. Cada família concentra seus requisitos, preparação, conversões e execução em módulos especializados; contratos pequenos retornam dados de avaliação ou tentativas, deixando persistência, idempotência e composição do lote sob o coordenador.

Dentro de cada entrega, primeiro caracterizar o comportamento público existente e extrair somente o necessário; depois adicionar o diagnóstico e a orientação. Não abrir uma refatoração global antes da primeira entrega utilizável. Reutilizar os adaptadores, executores e o registro de motores existentes. Um módulo familiar pode compartilhar preparação sem forçar fórmulas diferentes a uma implementação genérica.

Regras de organização:

- Uma fonte para versões, dependências e identificação; não criar um catálogo concorrente no frontend.
- Uma fonte para requisitos de preenchimento/preparação; guardas matemáticas dos motores permanecem.
- Uma fonte persistida para cada dado agrícola, mesmo quando há vários consumidores.
- Nenhum módulo especializado confirma transação ou grava snapshots por conta própria.
- Preservar assinaturas de atualidade e versões de motor/adaptação numa refatoração semanticamente equivalente. Versionar o contrato novo de avaliação separadamente; eventual mudança real de mapeamento requer decisão e testes próprios.
- Amônia → NO₂ e Amônia → N₂O; Lixiviação → N₂O. Lixiviação não depende do sucesso de Amônia. A queima e a erosão continuam sendo entradas/contextos compartilhados conforme os contratos existentes, sem novas dependências matemáticas inventadas.

## Invariantes de produto e cálculo

1. Fórmulas, fatores, arredondamentos, DTOs efetivamente calculados, normalização de unidades e projeções devem manter equivalência para as mesmas entradas.
2. Ausente não vira zero, “não ocorreu” ou “não aplicável”. Defaults só podem ser os já previstos e devem ter origem visível. Não inferir clima a partir da ecozona.
3. Preservar com/sem Talhões, consolidação e escopos. Não ratear automaticamente, duplicar área, somar médias nem publicar subtotal de motor com recorte obrigatório inválido.
4. Autosave aceita rascunho incompleto. Pendência de motor não se torna automaticamente impedimento agrícola de concluir o Ciclo. A regra atual de contribuição calculável/declarada e a prontidão da Revisão permanecem separadas.
5. Falha de um motor não apaga sucesso independente. Manter fechamento mínimo do recálculo, execução síncrona local e transação única do comando.
6. Preservar permissões, somente leitura, concorrência, idempotência, auditoria e imutabilidade de históricos, snapshots e Revisões oficiais.
7. A entrada de PestLCI continua sendo resultado externo digitado manualmente; a taxa BRLUC continua externa. Resíduos continuam declarativos. Não acrescentar um motor de resíduos.
8. A orientação não substitui as regras de finalização, exportação e auditoria nem certifica o MVP inteiro. Issues existentes #13 e #38–#41 não serão modificados por este planejamento.

## Entregas e dependências

| Ordem sugerida | Entrega vertical | Bloqueio real | Demonstração principal |
| --- | --- | --- | --- |
| 1 | [Amônia e estrutura comum](01-amonia.md) | Nenhum | Corrigir pendências por campo e concluir com o mesmo resultado de Amônia |
| 2 | [Lixiviação, NO₂ e N₂O](02-nitrogenio.md) | Entrega 1 | Reusar aplicações e explicar dependências sem redigitar resultados |
| 3 | [Carbono da produção, dos insumos e do uso da terra](03-carbono.md) | Entrega 1 | Distinguir dados derivados, referências e taxa LUC externa |
| 4 | [Queima de biomassa](04-queima.md) | Entrega 1 | Orientar ocorrência e cobertura territorial sem duplicar consumidores |
| 5 | [Fósforo e metais](05-fosforo-metais.md) | Entrega 1 | Resolver erosão compartilhada e teores com unidades/fontes explícitas |
| 6 | [Operações e combustíveis](06-operacoes.md) | Entrega 1 | Guiar Tier/modo e alocação, preservando Diesel (BX) |
| 7 | [PestLCI e declarações de resíduos](07-pestlci-residuos.md) | Entrega 1 | Explicar resultados externos e declarações sem tratá-los como novas fórmulas |

As entregas 2–7 usam o contrato comum da primeira e não bloqueiam artificialmente umas às outras. A ordem numérica é uma recomendação operacional para diminuir conflitos nas áreas compartilhadas. A dependência matemática entre motores já existentes é preservada mesmo antes da migração do diagnóstico de outra família.

Cada issue é autocontido e inclui o contrato comum relevante. Os arquivos desta pasta preservam os corpos publicados. A seção de rastreabilidade será preenchida com os IDs reais após a criação.

## Matriz de cobertura a completar na implementação

Para cada campo efetivamente consumido, documentar requisito, condição, unidade, base, origem/precedência, consumidores, destino de navegação e casos vazio/zero/inválido. A tabela abaixo delimita a responsabilidade e não substitui esse inventário completo.

| Família | Dados/regras que exigem atenção |
| --- | --- |
| Amônia | Aplicações minerais, esterco e vinhaça; composição, dose, densidade quando necessária, grupo/tipo, clima explícito e precedência de pH |
| Nitrogênio | N total distinto de TAN; massa fresca e fonte; água, solo, raiz, N absorvido, resíduos/pastejo/solo orgânico; dados herdados; NH₃ e NO₃ derivados no mesmo escopo |
| Carbono | Produção e matéria seca; referência da cultura ou entrada manual com fonte; fração de carbono; aplicações emissoras de CO₂; taxa, período, produto e geografia BRLUC |
| Queima | Ocorrência explícita; área, massa seca, combustão e resíduo; cobertura por Talhão; distinção NOx/NO₂ e base temporal das composições |
| Fósforo/metais | Erosão calculada ou manual conforme contrato; fontes e unidades; seis metais nas aplicações/colheita; matéria seca/base analítica e limitações do cenário bibliográfico |
| Operações | Modo resumido/detalhado, Tier aplicável, combustível, consumo, horas/potência quando exigidos, fração de biodiesel, alocação manual/avançada e produtividade |
| PestLCI/resíduos | Substância, fonte e vetores externos, precedência inicial/secundária, fatores regionais; nome livre, kg/ha, natureza e destino da declaração, observação opcional |

## Verificação exigida em cada issue

- HTTP real: diagnóstico completo/incompleto/condicional, autorização, versões, consulta sem efeitos de cálculo e equivalência com conclusão/recálculo.
- Navegador real: editar → autosave confirmado → diagnóstico → navegação ao campo → correção → conclusão → prévia; retomada, conflito/resposta atrasada e somente leitura nos caminhos afetados.
- Preservação numérica: fixtures e memórias independentes já documentadas, com expectativas literais. Comparação antes/depois complementa esses oráculos, não os substitui.
- Cobertura territorial: sem Talhões, consolidado com Talhões e distribuído quando permitido pelo módulo; falha de um recorte não produz subtotal publicado.
- Interface: desktop 1440×1000, tablet 768×1024 e tarefas essenciais em 390×844; teclado, foco, rótulos e ausência de cortes.
- Executar testes relevantes e builds backend/frontend. Rodar a regressão de integração compartilhada quando a extração afetar o Lote. Registrar aprovados, falhos e ignorados; não declarar PostgreSQL nativo com base em H2.
- Atualizar matriz de requisitos e evidências da entrega. Revisão Standards/Spec e validação dos critérios precedem qualquer declaração de conclusão. Esta criação de tickets não autoriza implementar, publicar código ou encerrar issues.

## Referências de domínio

- [CONTEXT.md](../../../CONTEXT.md).
- [ADR 0015: navegação](../../adr/0015-navegacao-separa-inventario-e-percurso-do-ciclo.md).
- [ADR 0016: rascunho, cálculo e snapshot](../../adr/0016-contrato-persistente-separa-rascunho-calculo-e-snapshot.md).
- [ADR 0021: atualização explícita](../../adr/0021-catalogos-e-motores-nao-atualizam-revisoes-silenciosamente.md).
- [ADR 0026: composições legadas](../../adr/0026-composicoes-legadas-exigem-bases-explicitas.md).
- ADRs 0027, 0028 e 0029: Diesel (BX), destinos PestLCI e resíduos livres. Em resíduos, a decisão 0029 prevalece sobre a exigência anterior de catálogo/OUTRO.
- [Implementação da cadeia de nitrogênio](../../implementacao/issue-27.md), [carbono](../../implementacao/issue-28.md), [queima](../../implementacao/issue-29.md), [fósforo/metais](../../implementacao/issue-30.md), [operações](../../implementacao/issue-31.md), [PestLCI](../../implementacao/issue-33.md) e [resíduos](../../implementacao/issue-34.md).
- [Flow A](../../implementacao/issue-44.md) e [Cálculos anteriores](../../implementacao/issue-45.md): preservar experiência, histórico e escopos existentes. A nova orientação é do Ciclo; não redesenha o editor de execuções históricas.

## Rastreabilidade da publicação

Publicação em 26/09/2026: sete issues abertos, classificados com `enhancement` e `ready-for-agent`, e sete cartões no [AgriCycle - Sistema ICV](https://trello.com/b/O6iD5LsE/agricycle-sistema-icv). A etiqueta indica especificação pronta para agente; os bloqueadores nativos continuam determinando quando o trabalho pode começar.

| Issue | Corpo local | Trello | Situação inicial | Critérios |
| --- | --- | --- | --- | --- |
| [#46](https://github.com/moments342/AgriCycle-Calc/issues/46) | [Orientar o preenchimento de Amônia e estabelecer o diagnóstico por cálculo](01-amonia.md) | [Cartão](https://trello.com/c/27BxfE3Y/48-46-orientar-o-preenchimento-de-am%C3%B4nia-e-estabelecer-o-diagn%C3%B3stico-por-c%C3%A1lculo) | A Fazer; sem bloqueador | 0/10 |
| [#47](https://github.com/moments342/AgriCycle-Calc/issues/47) | [Orientar lixiviação, NO₂ e N₂O com dados compartilhados e dependências explícitas](02-nitrogenio.md) | [Cartão](https://trello.com/c/9yx70cMT/49-47-orientar-lixivia%C3%A7%C3%A3o-no%E2%82%82-e-n%E2%82%82o-com-dados-compartilhados-e-depend%C3%AAncias-expl%C3%ADcitas) | Bloqueado por #46 | 0/9 |
| [#48](https://github.com/moments342/AgriCycle-Calc/issues/48) | [Orientar os cálculos de carbono com produção, insumos e taxa LUC rastreáveis](03-carbono.md) | [Cartão](https://trello.com/c/JDV01Zas/50-48-orientar-os-c%C3%A1lculos-de-carbono-com-produ%C3%A7%C3%A3o-insumos-e-taxa-luc-rastre%C3%A1veis) | Bloqueado por #46 | 0/9 |
| [#49](https://github.com/moments342/AgriCycle-Calc/issues/49) | [Orientar queima de biomassa e reutilizar sua ocorrência nos cálculos consumidores](04-queima.md) | [Cartão](https://trello.com/c/B70GAGOJ/51-49-orientar-queima-de-biomassa-e-reutilizar-sua-ocorr%C3%AAncia-nos-c%C3%A1lculos-consumidores) | Bloqueado por #46 | 0/9 |
| [#50](https://github.com/moments342/AgriCycle-Calc/issues/50) | [Orientar fósforo e metais com erosão compartilhada, unidades e fontes explícitas](05-fosforo-metais.md) | [Cartão](https://trello.com/c/lCiyqwym/52-50-orientar-f%C3%B3sforo-e-metais-com-eros%C3%A3o-compartilhada-unidades-e-fontes-expl%C3%ADcitas) | Bloqueado por #46 | 0/9 |
| [#51](https://github.com/moments342/AgriCycle-Calc/issues/51) | [Orientar operações e combustíveis por modo, Tier e alocação](06-operacoes.md) | [Cartão](https://trello.com/c/uz2SRDGb/53-51-orientar-opera%C3%A7%C3%B5es-e-combust%C3%ADveis-por-modo-tier-e-aloca%C3%A7%C3%A3o) | Bloqueado por #46 | 0/9 |
| [#52](https://github.com/moments342/AgriCycle-Calc/issues/52) | [Orientar resultados externos PestLCI e declarações de resíduos no Ciclo](07-pestlci-residuos.md) | [Cartão](https://trello.com/c/LPe9zZdi/54-52-orientar-resultados-externos-pestlci-e-declara%C3%A7%C3%B5es-de-res%C3%ADduos-no-ciclo) | Bloqueado por #46 | 0/9 |

Os seis vínculos nativos de bloqueio apontam para #46 e foram relidos após criação. Os 64 critérios foram copiados integralmente para os checklists e conferidos após cada escrita; todos permanecem desmarcados. Os corpos do GitHub também vinculam os cartões correspondentes. GitHub é a fonte integral dos contratos e critérios; Trello acompanha execução e dependências.

Esta publicação não modifica os issues anteriores, não inicia implementação e não representa validação numérica ou funcional nova. Os oito documentos desta pasta foram salvos localmente; sua publicação em commit/push não faz parte desta entrega.
