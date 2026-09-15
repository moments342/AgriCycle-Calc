# Issue #24: organização, arquivamento e permissões

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/24.
Base: `107d3a3d496ea899a88b2a245fb791d9884e5105`.
Estado: implementado, seis critérios verificados e revisões aprovadas; publicação registrada no issue.

## Fronteiras e critérios

O issue autoriza HTTP e navegador real. Usar TDD nessas fronteiras, banco real de teste, TypeScript regularmente, suítes completas ao final e revisores independentes GPT-5.6 Luna, effort Max, antes de commit/push/encerramento. Preservar alterações locais alheias.

- [x] Arquivar/desarquivar Projeto, Fazenda e Inventário sem mudar estados descendentes; somente leitura efetiva na API e UI.
- [x] Colisões de nome resolvidas atomicamente ao desarquivar.
- [x] Mover Fazenda apenas entre Projetos do mesmo responsável, mantendo Inventários e histórico.
- [x] Alterar Talhão e excluir somente o nunca referenciado, sem arquivamento de Talhão.
- [x] Desativação/reativação de conta bloqueia/restaura acesso, sem transferência ou arquivamento implícito.
- [x] Administrador e outro Assistente rejeitados em mutações agrícolas, inclusive sobre arquivados.

## Decisões de domínio

- Arquivamento muda somente o agregado escolhido e sua reserva de nome. Descendentes mantêm seus estados e versões; o bloqueio de edição é calculado pela ancestralidade e conta responsável.
- Desarquivamento de um descendente exige ancestrais ativos. A operação recebe o nome disponível quando necessário e faz validação, alteração, versão, recibo e auditoria na mesma transação.
- Movimentação verifica Fazenda, Projeto de origem e destino e suas versões. A responsabilidade permanece imutável.
- Referências históricas de Talhões incluem retratos de Revisão e todas as versões dos Documentos agrícolas, mesmo depois de remover uma referência do rascunho corrente.
- O rótulo corrente do Inventário precisa ser independente do nome guardado em cada Revisão: resolver uma colisão na organização não pode renomear uma Revisão histórica/oficial. O nome vigente é inicializado com o da preparação.

## Implementação

- V13 acrescenta o nome corrente ao Inventário e preenche os existentes a partir da Revisão corrente, sem alterar nenhum retrato. O contrato #14 explicita esse rótulo operacional.
- `POST /api/trabalho/{projetos|fazendas|inventarios}/{id}/arquivamento` recebe estado desejado, novo nome opcional na restauração, versão e chave idempotente. Libera/reserva o nome no escopo correto; conflitos não deixam alteração parcial.
- `POST /api/trabalho/fazendas/{id}/movimentacao` recebe destino e as versões da Fazenda e dos dois Projetos. Valida proprietário e disponibilidade, avança os três agregados e registra saída, entrada e movimentação. IDs e versões dos Inventários/Revisões permanecem intactos; auditoria agrícola acompanha a Fazenda.
- `PUT /api/trabalho/fazendas/{fazendaId}/talhoes/{id}` altera nome e área; `POST` nesse caminho com `/exclusao` exclui somente o nunca referenciado. Ambos verificam versões do Talhão e da Fazenda. Área positiva, precisão e soma produtiva continuam obrigatórias.
- A proteção de exclusão consulta os vínculos de Revisão e todas as versões dos Documentos agrícolas. UUIDs só contam nos campos territoriais do Ciclo e das fontes de etapas, sem confundir texto livre com referência. Esses documentos são imutáveis e continuam presentes mesmo depois da remoção de uma seleção no rascunho.
- API retorna `bloqueadoParaEdicao`, derivado do arquivamento próprio/ancestral e da conta responsável. É estado operacional, excluído do contexto congelado. O Administrador continua com consulta e gestão de contas, sem comandos agrícolas.
- A UI usa diálogos com foco contido, confirmação, erros acionáveis e reenvio idempotente. Conflitos exigem recarga explícita antes de confirmar novamente; campos são preservados. Arquivamento aguarda o autosave pendente do Ciclo.

## Verificações em 15/09/2026

HTTP real com H2 comprovou os seis critérios e versões/idempotência/auditoria. PostgreSQL 18.4 aprovou V12 → V13, preenchimento dos três Inventários preexistentes, arquivamento/restauração e movimentação com colisão no destino. Após a migração, nenhum Inventário ficou sem nome.

A jornada de organização passou em 1440×1000, 768×1024 e 390×844, inclusive resposta de arquivamento perdida depois da gravação e reenvio, colisão de nome na restauração, conflito de Talhão alterado por outra aba e recarga explícita preservando campos. A jornada de desativação/reativação passou em desktop após corrigir uma corrida do próprio ensaio: esperar o carregamento do Projeto antes da desativação remota.

| Fronteira | Evidência |
| --- | --- |
| Backend completo após revisão | 35 suítes, 152 testes, nenhuma falha, erro ou teste ignorado |
| Frontend completo | 18 arquivos, 81 testes aprovados |
| TypeScript e build | Aprovados; esbuild exigiu execução fora do sandbox por `spawn EPERM` |
| PostgreSQL 18.4 | V12 → V13 e dois fluxos HTTP de organização aprovados |
| Chrome completo após revisão | 33 percursos aprovados: onze jornadas em três viewports; 1,2 minuto |

As imagens de movimentação, consulta administrativa e Inventário somente leitura foram inspecionadas em desktop e 390 px. A interface conserva tipografia, cores e controles do percurso aprovado; não introduz outra linguagem visual. Os diálogos cabem no viewport, os controles têm área de toque e a consulta mantém conteúdo disponível. Os testes usam Chrome com viewports, não dispositivos físicos.

Os estados de somente leitura são verificados depois da resposta e do carregamento dos Ciclos, para que a ausência de um botão durante a espera não seja confundida com bloqueio de edição. As contas administrativas conseguem consultar; o teste confirma que não recebem controles de restauração agrícola.

### Rastreabilidade do aceite

| Critério | Evidência pela fronteira pública |
| --- | --- |
| Arquivar/restaurar sem mudar descendentes | `arquivaProjetoSemAlterarDescendentesEResolveNomeNaRestauracaoAtomica`, `arquivaFazendaEInventarioComNomesDisponiveisSemRenomearOContextoHistorico` e jornada Chrome de organização |
| Colisão na restauração atômica | Os dois testes anteriores cobrem os três tipos; Chrome cobre o novo nome e resposta perdida |
| Movimentar sem transferir responsável | `moveFazendaComVersoesDosDoisProjetosPreservandoInventarioEAuditoria`: nome em conflito, versões, outro responsável, destino arquivado, idempotência e histórico; Chrome confirma navegação pelo destino |
| Editar/excluir Talhão | `editaCadastroDeTalhaoComAreaValidaEVersaoEsperada`, `excluiTalhaoNuncaReferenciadoComReenvioIdempotente`, `preservaRetratoDoTalhaoReferenciadoAposEdicaoERecusaExclusao` e `preservaTalhaoReferenciadoApenasEmVersaoAntigaDoDocumento`; Chrome separa edição concorrente de exclusão recusada/permitida |
| Gestão de contas | `desativaEReativaContaPreservandoDadosEResponsavel` e jornada Chrome de desativação, novo login e reativação |
| Administrador/outro Assistente | `rejeitaAdministradorEOutroAssistenteNosComandosAtivosEArquivados` tenta cada novo comando com ambos os atores em recursos ativos e arquivados; jornada Chrome própria confirma consulta administrativa sem restauração |

## Revisão implement

Revisores independentes de Standards e Spec, GPT-5.6 Luna com effort Max, examinam `git diff --cached 107d3a3d496ea899a88b2a245fb791d9884e5105` antes de commit.

### Standards

A revisão inicial pediu separar testes que reuniam intenções independentes. Foram separados autorização entre atores, gestão de conta, edição, exclusão e preservação do retrato no HTTP; no navegador, arquivamento, movimentação, edição concorrente, exclusão, conta e consulta administrativa têm jornadas próprias. As fronteiras HTTP/navegador estavam declaradas nesta documentação desde antes do primeiro teste e são autorizadas pelo issue.

O mapa de operações foi renomeado para `operacoesArquivamento`. O conhecimento das referências territoriais passou para `DocumentoAgricola.referenciaTalhao`; o serviço de manutenção só consulta essa operação. A semelhança entre transações de arquivamento permanece explícita: escopo de nome, autorização por ancestral e auditoria pertencem aos respectivos agregados. O revisor aprovou as correções, retirou o apontamento de seams (a declaração já existia) e aceitou as invariantes da movimentação como uma única intenção. Nenhuma pendência concreta de Standards; a similaridade das transações permanece observação heurística sem bloqueio.

### Spec

A revisão pediu bloquear nova confirmação após conflito até a recarga explícita. Os três novos formulários passaram a desabilitar confirmação após HTTP 409; a mesma proteção foi aplicada aos botões e handlers dos cadastros existentes. Testes verificam o botão desabilitado, a recarga e a confirmação preservando campos. A falha foi reproduzida no Chrome antes da correção. O mesmo revisor conferiu a solução e aprovou: nenhum requisito ausente/parcial, desvio de escopo ou implementação incorreta restante.
