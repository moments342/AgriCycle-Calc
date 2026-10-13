# Issue 55 — Solo, clima e contexto de nitrogênio

13/10/2026 · Implementação local autorizada pela spec 53. Base `cc65a8d`; união com #58 (`9134a8d`) incorporada antes da validação. O tip de #59 (`48334f1`) também foi incorporado antes da entrega, preservando seus consumidores NPK, teores, assinaturas e relatório. Sem publicação externa.

## Comportamento entregue

A Revisão usa precipitação congelada, e solo usa Talhão aplicável → Revisão → regional. A chuva não recebe controle de Talhão/Ciclo. Argila usa `clayContent` em %, carbono orgânico usa `corg` em t C/ha na camada 0–30 cm; não usa `carbonContentUpper30cm`. O pH permanece com seu controle e backup próprios. Ativar solo não ativa pH; desativar Talhão herda o nível acima e o consolidado exclui o Talhão.

Os controles `solo.personalizacaoNitrogenio`, `personalizacaoPrecipitacao` da Revisão e `contextoAmbiental.personalizacaoNitrogenio` (renovação anual) guardam modo, seleção e conversão separadamente dos números. Campos selecionados vazios ou inválidos são rascunhos salváveis e permanecem diagnosticados. Voltar ao automático deseleciona somente o campo e guarda medida/metadados. Zero é válido nestes campos. Renovação anual usa o padrão existente 1 fração; os demais manejos não recebem zeros presumidos.

`solo.dadosNecessarios` e `precipitacaoNecessaria` aparecem quando falta referência válida e são distintos dos backups. Informá-los não ativa o controle nem promove valor guardado; recuperar a referência restabelece o automático. Irrigação, raiz, N absorvido/CPP/SO, fração de resíduos removida, perda de C, C/N e área/tipo de solo orgânico continuam acessíveis quando exigidos. C/N positivo é exigido com perda positiva; unidades extensivas positivas e solo orgânico global positivo não são replicados entre Talhões. Condição climática permanece declaração explícita, nunca derivada da ecozona.

Citações destes grupos foram retiradas dos formulários, requisitos e preparação de nitrato/N₂O, sem apagar fontes antigas. Campos manuais conservam sua identidade e a autoria pelas versões/auditoria existentes. Resumos mostram valor/unidade/origem efetivos; ajuda `?` é acionável por clique/toque/teclado, usa Escape e retorno de foco, e não modifica o documento.

`FatoresSoloNitrogenio` é a resolução comum de solo/chuva/renovação no diagnóstico, preparação e assinatura; `DadosNitrogenioCiclo` lê o manejo sem exigir fonte. N₂O continua consumindo Amônia e nitrato técnico, sem criar dependência de NO₂ ou mudar deposição/ADR 0030. `soloNitrogenioEfetivo`/`renovacaoEfetiva` não incluem modo sem efeito, citações ou backups inativos. Mudança efetiva invalida nitrato e N₂O; edição inativa não muda atualidade.

Migração explícita e cópia convertidas por família funcionam em contexto 2/Documento 11, mantendo controles/seleções/unidades/fontes de pH, produção e erosão. Um modo existente sem marcador conserva sua seleção explícita, inclusive vazia. A migração não retorna cedo só pela versão numérica nem reativa modo desligado. Cliente anterior de contexto recebe mesclagem preservando controles omitidos; cliente Documento 11 que omite controle de nitrogênio já persistido recebe 409. Cópia não copia resultados atuais nem modifica a Revisão oficial.

## Critérios e evidências

| Critério #55 / AC da spec | Evidência executável |
| --- | --- |
| Referências/escopos automáticos; AC05–08/10/13/14 | `soloEChuvaAutomaticosIgnoramBackupsEPersonalizamSoCampoSelecionado`, `talhaoDesligadoHerdaRevisaoEConsolidadoIgnoraTalhao`; componentes `SoloNitrogenioFatores`/`PrecipitacaoFatores` |
| Manejo sem zero/default inventado; AC02/03/06/12/13 | `manejoSemCitacaoPreservaOraculosNitratoEN2o`, `RequisitosNitrogenioIntegrationTest`, `CadeiaNitrogenioIntegrationTest`, `semReferenciasDadosNecessariosNaoPromovemBackupEReferenciaInvalidaNaoPublicaParcial` |
| Retirar citações/preservar históricos; AC01–04 | Contratos de criação/edição sem fonte obrigatória; diagnóstico sem `FONTE_*` destes campos; snapshots com os mesmos números; fixtures antigas conservam fontes |
| Consistência/atualidade/grafo; AC14–16/24 | `backupInativoNaoInvalidaMasAjusteEfetivoDesatualizaNitratoEDependente`, cadeia completa e versão ADR 0030; consultas sem resultados novos |
| Migração/cópia/herança/incompletos; AC09–13/17/18/23 | `migracaoIncrementalPreservaPhDesligadoEIncompletosNoContexto2EProtegeClienteAntigo`, `migracaoDocumento11PreservaProducaoERejeitaClienteAnteriorMesmoSchema`, `copiaRevisaoHistoricaPreservaTodasFamiliasEFontesSemResultados`; cópia corretiva real #56 |
| Ajuda/recarga/navegação; AC09/20/21 | `solo-nitrogenio-personalizado`, `nitrogenio-ciclo`, `requisitos-nitrogenio`, #54/#56/#58 no Chrome desktop/tablet/celular |
| Percurso/cálculos/prévia/finalização; AC22–24 | Suítes públicas de cadeia, requisitos e #56; navegador de conclusão e correção guiada. Finalização/cópia #56 usa prontidão/finalização HTTP reais |

Oráculos independentes reutilizados da #27 e ADR 0030, com as mesmas aplicações/contexto e 2 ha: NO₃ técnico **304.103985 kg/ano**, N₂O direto **3.493814 kg**, indireto **1.873784 kg**, total **5.367597 kg**. Não são expectativas recalculadas por este resolvedor. Ausência de clima conserva nitrato e bloqueia os dependentes que precisam de Amônia. Referência inválida em um recorte não gera soma parcial publicável nem N₂O fictício.

## Verificação e limites

Evidências em `.scratch/simplificacao-execucao/55/` do checkout principal. Executado em H2 descartável, sem PostgreSQL de desenvolvimento. Isso não certifica PostgreSQL nativo.

- Red/green vertical HTTP: `red-manejo.log` → `green-manejo.log` (1); `red-solo.log` → `green-solo.log` (2); `red-assinatura.log` → `green-assinatura.log` (3). Quatro critérios adicionais depois destes ciclos passaram no ensaio próprio; a união adicionou a cópia histórica.
- União #54/#55/#56/#58: `uniao-backend.log`, **68 testes, zero falhas/erros/skips**, nas sete classes pertinentes. A primeira regressão apontou a expectativa antiga de Documento completo na cópia #56; sua fixture foi atualizada para a família nova, preservando a comparação integral dos demais campos.
- Red de deseleção explícita na cópia: `red-selecao-copia.log` falha com campo anual selecionado indevidamente; `green-copia-guard.log`, **9 testes, zero falhas/erros/skips**, incluindo os 8 próprios #55 e a cópia corretiva #56 após correção e guard schema11.
- `package-final.log`: empacotamento verde. Maven e starter de E2E foram sequenciais no mesmo `Backend/target`.
- `uniao-vitest.log`: **141 testes/28 arquivos** verdes. `uniao-build.log`: TypeScript/Vite verdes; permanece o aviso do bundle maior que 500 kB. `impeccable.json`: detector mecânico retornou `[]`.
- Primeira rodada de Chrome: `playwright.log`, **60 executados: 49 passaram / 11 falharam**. Nove falhas eram asserções antigas de foco que encontravam o resumo e o editor; duas detectaram transbordamento de 9 px da lista de Talhões no celular. As capturas desktop/tablet/celular foram inspecionadas; o batch corrigiu seleção do input e quebra do texto dos Talhões.
- A inspeção encontrou “Fonte pendente” no detalhe ambiental de snapshot. `red-origem-publica.log` reproduziu a origem efetiva não publicada; `green-origem-publica.log` passou nos **8 próprios #55** após publicar origem técnica separada da fonte histórica. `vitest-origem.log`: **12 testes/2 arquivos** verdes; `build-origem.log` e `package-origem.log` verdes. A confirmação de navegador se limita aos casos afetados, sem repetir a rodada integral.
- Confirmação focal: `playwright-focal-12.log`, **12/12 verdes** nas três larguras (conclusão/detalhe do resultado e três modos de correção guiada); `playwright-focal-celular-3.log`, **3/3 verdes**. Corrigiu as 11 falhas da primeira rodada e reconfirmou os quatro casos diretamente afetados pelo batch. Não houve repetição dos 60 cenários completos.
- Capturas/traces preservados em `browser-primeira-rodada/`, `browser-focal-12/` e `browser-focal-celular-3/`. Capturas finais de celular inspecionadas: largura390px, sem rolagem horizontal global; valor/unidade, seleções, ajuda e área do Talhão legíveis. Desktop1440px/tablet768px foram conferidos na primeira rodada e nos focais de navegação.
- `portas-final.txt`: **zero listeners** em18081/15173 após encerramento dos starters. Lease liberada à coordenação.

A fixture HTTP de cópia histórica prepara uma Revisão oficial anterior em H2; observa a cópia, controles e imutabilidade pelos endpoints. A validação real de prontidão/finalização/cópia ocorre na suíte #56. O caso visual de referência ausente usa resposta pública de contexto sem fator como fixture de apresentação; ausência/invalidade reais do servidor são comprovadas no teste HTTP/H2, não inferidas dessa captura.

`Frontend/node_modules` é uma junction para as dependências do checkout principal. A limpeza deve remover somente o vínculo. Os SHAs e o status limpo são entregues junto ao candidato; a coordenação mantém a publicação externa.

## União final com #59

O conflito no detalhe ambiental foi resolvido mantendo a linha já validada em #55: origem efetiva humanizada e referência histórica em consulta secundária. Isso também conserva a retirada de “Fonte pendente” exigida em #59. Os demais hunks de análises/ano/período/matéria seca de #59 foram preservados. A matriz reúne os dois contratos e seus relatórios; o relatório transversal da coordenação permanece como no tip integrado.

A união final passou em `uniao-59-http.log`: **18 testes HTTP/H2** (8 próprios #55 + 10 #59), sem falhas/erros/skips. `uniao-59-frontend.log`: **24 testes/4 arquivos** compartilhados verdes; `uniao-59-build.log` e `uniao-59-package.log` verdes. A linha ambiental de #55 ficou idêntica à confirmação focal e os demais hunks de interface são os validados por #59; não se repetiu navegador após essa junção. O warning do bundle maior que 500 kB continua sendo o limite de build já registrado.

Commits próprios de código: `b69e389` (mecanismo) e `3aa882b` (desseleção/origem/responsividade); união final com o tip `48334f1` em `2dcfb64`. O último commit apenas registra estas evidências. Worktree da entrega: `.worktrees/simplificacao-55`; a coordenação recebe o HEAD e a árvore limpa para merge local.
