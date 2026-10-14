# Issue #66 — percurso integrado da simplificação

Entrega local de [#66](https://github.com/moments342/AgriCycle-Calc/issues/66), sobre a base limpa `f381edf7b9d938050db23c55a915548dc4a5664e`, branch `codex/simplificacao-66`. A [spec pai #53](../specs/simplificacao-preenchimento-fatores-personalizados.md) permanece como referência. Seams autorizadas: HTTP público com H2 descartável e Chrome real; nenhum teste mutável usa PostgreSQL de desenvolvimento.

## Comportamento integrado

Preparação, perfil/áreas/produção, percurso, revisão, requisitos, prévia e consulta usam ajuda `?` adjacente. As unidades, erros, salvamento, contagens e consequências das ações continuam visíveis. A cópia corretiva informa que conserva o contexto/catálogos originais; adotar dados atuais segue uma ação explícita. O resumo das operações pede conferir consumo/mistura, sem cobrar citação.

Controles agrícolas recebem `disabled` declarativamente por contexto React. Ajuda e navegação de consulta continuam disponíveis, inclusive K, ano/Hg da colheita e análises das entradas. Admin, documento legado, Ciclo concluído e oficial não recebem edição funcional. Não há mutação imperativa de DOM nem novo mecanismo de autorização.

O destino do requisito pH identifica o ajuste efetivo: uma aplicação distribuída que herda pH pendente da Revisão abre a Revisão; ajuste de Talhão/Etapa conserva o seu destino. A identidade do requisito e o recorte consumidor continuam preservados.

`phNecessario` é distinto do backup `ph`, em pH adimensional e até seis casas. Ajustes ativos vencem na precedência existente; um ajuste ativo incompleto não é contornado. Sem ajuste ativo, referência regional válida vence. Apenas quando ela é ausente/inválida são usados necessários explícitos de Etapa → Talhão aplicável → Revisão. Informar o necessário não ativa a personalização nem apaga o backup/fonte antiga; restaurar a referência volta à herança e conserva o necessário guardado. Diagnóstico, preparação Amônia e assinatura usam a mesma decisão. Contexto 2 mescla a omissão; Documento 11 recusa perda do campo da mesma Etapa por cliente anterior. Migração/cópia preservam esse estado.

Não houve mudança de fórmula, catálogo, arredondamento, grafo, regra de recorte, contribuição mínima ou finalização. Preparação/qualidade continuam separadas dos sete gates; finalizar não gera PDF/ICV. Cálculos anteriores continuam com as execuções admitidas de Amônia/CO₂, separados de Ciclos, prévia e oficial.

## Os onze critérios do ticket

| Critério | Evidência |
| --- | --- |
| 1 — ajuda transversal e conteúdo essencial | `simplificacao-percurso`: preparação, perfil/produção/áreas, percurso, insumos/parâmetros, revisão/requisitos, prévia/prontidão/cópia; Enter, toque, Escape e foco. K/Hg/período/MS em readonly. |
| 2 — superfícies sem cobrança de fonte | Auditoria da navegação ativa App → MeuTrabalho → Inventários/Ciclos/Resultados/Entrega e Cálculos anteriores; famílias #54–#65, matriz AC01–04 e payload completo sem citações. Classificação CO₂ e origem territorial permanecem. |
| 3 — novo com/sem Talhões e migrado até oficial | Dois novos Inventários criados pelo navegador, perfil salvo/retomado, fixture agrícola completa por HTTP, conclusão/prévia/finalização/cópia reais. Migrado schema10 pela ação explícita até finalização. |
| 4 — ciclo misto e adoção explícita | Migrado com pH da Etapa iniciado/fonte histórica e renovação vazia; apagar, desativar/recarga/reativar, pendência e retorno por campo. Cópia conserva contextos; clima muda somente por comparação/confirmação. Herança Revisão/Talhão/Etapa por HTTP66/#54/#55. |
| 5 — atualidade/assinaturas/consumidores | Suítes especializadas #54–#63 e full; backups inativos/fontes fora da assinatura. Help/consulta não calcula; necessário/restauração conserva Snapshot. Versões obrigatórias/grafo seguem as suítes de correção/cadeia. |
| 6 — resolução, pendência e destino corretos | HTTP66 reproduziu destino incorreto da Revisão; corrigido e distingue três ajustes e necessários de Talhão/Etapa. Browser foca pH da Revisão sem ativar Talhão; erosão necessária readonly permanece vazia/bloqueada com erro e ajuda. |
| 7 — histórico/oficial/acesso/rascunho/conflito | `Issue66PercursoIntegrationTest`, suites de acesso/Revisões/correção e guardas #54–#65; Admin readonly, chave repetida, cliente11 recusado atomicamente, histórico/Snapshot/oficial iguais após consulta/cópia/adoção. |
| 8 — oráculos/independência/recortes/mínimo | Novos: Amônia **8.91 kg/ha**, Carbon Uptake **9091.5 kg CO₂**; necessário pH7.1: **9.45 kg NH₃/ha**. Literais anteriores, sem chamar o resolvedor para expectativa. Full inclui recortes obrigatórios, motores independentes, cadeia e zero calculado/contribuição mínima das suítes anteriores. |
| 9 — três larguras, regressões e limites | Rodadas Chrome1440×1000, 768×1024, 390×844 com toque; logs/capturas/traces, Vitest/build e Maven clean package. Contagens finais abaixo, sem certificar PostgreSQL nativo/exportação. |
| 10 — documentação/matriz | Fatia documental integrada separadamente em `1ac0311`, incremento transversal `70b790b3`; matriz comum registra cada AC01–AC24 por campo/consumidor/ticket/teste, reutilizando os predecessores no seu alcance. |
| 11 — pai e publicação | #53 foi apenas referência. Sem editar/fechar pai, push, PR, deploy ou limpeza de worktree nesta fatia. A coordenação mantém a entrega externa. |

## Provas novas e rastreabilidade

`Issue66PercursoIntegrationTest` tem quatro intenções HTTP: destino do pH distribuído, necessário sem promoção do backup/restauração da referência, necessário da Etapa versus ajuste pendente/cliente anterior/migração, e execução avulsa com oficial **já existente**. A última compara integralmente Inventário, Ciclos, prévia e oficial antes/depois e repete o comando sem duplicar execução. Complementa o #64, cujo cenário tinha Revisão sem oficial.

Os testes não consultam banco para observar comportamento. JDBC prepara apenas a fixture de referência regional ausente/restaurada; as observações e comandos são HTTP reais. As fixtures browser sem referência interceptam GET de apresentação; saves e estado persistido continuam reais. Elas não demonstram que o catálogo real do servidor browser perdeu o fator: isso é provado no HTTP/H2.

Os novos Inventários usam preparação/perfil reais na UI e uma fixture pública explícita para os demais dados agrícolas (`percurso-simplificado-66.json`), sem fontes bibliográficas. Não são dados de campo nem uma nova biblioteca de referências. A prova não afirma que cada dado dessa fixture foi digitado manualmente no navegador. O cenário migrado preserva o laudo antigo e os backups vazios; o necessário de pH é distinto da personalização ativa.

Os 24 critérios estão individualmente na [matriz](matriz-fatores-personalizados.md#rastreabilidade-dos-24-critérios), com campo, consumidor, ticket e teste. Não se ampliou a cobertura histórica declarada em #54–#65 nem se repetiu um produto cartesiano.

## Validação e limitações

Evidências ficam no checkout principal em `.scratch/simplificacao-execucao/66/`, fora de `target`. O único `mvn clean package` após estabilizar o backend passou **589 testes em 72 suítes**, com **zero falhas, erros e ignorados**. A contagem vem dos XMLs frescos, copiados para `backend-clean-xml/`; detalhes em `backend-clean-counts.json` e comando/log em `backend-clean-package.log`. Não é soma das rodadas focais. Depois desse full houve somente ajuste de composição frontend e fixtures de navegador; o backend não foi alterado nem o full repetido.

Vitest (`npm test -- --run`): **141 testes em 28 arquivos**, verde em `frontend-tests-final.log`. `npm run build`: verde em `frontend-build-final.log`, depois do ajuste de apresentação do pH necessário de Talhão. Ambos foram executados sobre o código frontend final; as alterações posteriores foram em testes/documentação.

Chrome: **156 casos distintos verdes**, **52 por largura**, sem somar rerodadas. São nove intenções próprias #66 por largura (**27**), três regressões pH #54 (**9**) e quarenta regressões transversais (**120**). `browser-cases.json` contém cada intenção/projeto/arquivo e seu log verde. Desktop transversal fechou em três partes:7 em `browser-regressoes-desktop.log`,4 em `browser-regressoes-desktop-restantes.log` e29 em `browser-regressoes-desktop-restantes5.log`; os anteriores verdes foram preservados. `browser-regressoes-small.log` fechou **80/80**, tablet/celular. `browser-small.log` fechou **24/24** próprios/pH nas larguras menores; os próprios desktop foram fechados pelos focais registrados no índice de evidências. Nenhuma falha funcional ficou pendente ao terminar.

A inspeção visual batelada comparou consulta agrícola, necessário de pH por Talhão/Revisão e cópia corretiva nas três larguras. Não apareceu recorte horizontal, sobreposição ou perda de controles nessas capturas. As provas funcionais de teclado/toque, erros/unidades e ausência de mutação são as asserções HTTP/browser, não uma inferência visual. O formulário preserva a densidade e identidade anteriores.

Falhas red confirmadas: destino pH com Talhão consumidor incorreto; ajuda K desabilitada no Admin; necessário de pH ignorado pelo servidor e backup6.7 exibido como necessário; perda do necessário pelo cliente anterior; necessário próprio do Talhão escondido quando havia necessário válido da Revisão. O último foi corrigido na composição do editor, preservando a resolução e a herança.

Falhas de teste foram preservadas: fixture com erosão parcialmente convertida; consulta de requisitos após conclusão (histórico corretamente não recebe novos requisitos); rótulo de migração; comparação do input com a serialização nullable; nomes de Inventário repetidos na consulta Admin; espera insuficiente pelo recibo de cópia/adoção. As regressões numéricas ainda tentavam preencher citações e navegar pelo antigo seletor de produção. Agora semeiam registros históricos por HTTP e provam conservação após editar unidade/número, autosave e recarga; usam modo/seleção explícitos e base analítica real. Não foram removidos cenários nem afrouxadas regras agrícolas. Uma tentativa foi interrompida por erro de caminho no comando antes de validação; fica registrada separadamente e não conta como verde.

H2 não certifica PostgreSQL nativo. Chrome com larguras/toque emulados não certifica dispositivos físicos, leitores de tela ou WCAG integral. O build conserva o aviso preexistente de chunk acima de500kB. Detector Impeccable: `[]`. Nenhuma exportação, referência, controle fictício, fórmula ou execução avulsa adicional foi criada. `Frontend/node_modules` é junction para as dependências do checkout principal; remover somente o vínculo em futura limpeza autorizada.

Sessões próprias de Maven/starter foram encerradas sequencialmente. A consulta escalada `Get-NetTCPConnection -State Listen -ErrorAction Stop` confirmou **zero listeners** nas portas18081/15173 em `ports-final.json`; a lease foi devolvida à coordenação. Os onze critérios e24AC têm rastreabilidade; publicação e revisão externa continuam com a coordenação.
