# Issues 48–52 — orientação dos cálculos e das declarações

Branch de integração: `codex/orientacao-48-52`. A base `62ba6302b12e7a885ccb40603241730c565cbf9e` preserva o trabalho local que já existia antes desta execução. O diff desta entrega começa **depois** dessa base; as alterações anteriores não são atribuídas às issues 48–52. O checkout original foi mantido separado.

## Entrega

| Issue | Orientação e contrato | Matriz e evidências |
| --- | --- | --- |
| [48](https://github.com/moments342/AgriCycle-Calc/issues/48) | Captura de carbono, CO₂ fóssil e LUC; referências e classificações compartilhadas | [Carbono](issue-48.md) |
| [49](https://github.com/moments342/AgriCycle-Calc/issues/49) | Ocorrência única de queima, cobertura territorial e normalização | [Queima](issue-49.md) |
| [50](https://github.com/moments342/AgriCycle-Calc/issues/50) | Fósforo, seis metais e erosão compartilhada com origens explícitas | [Fósforo e metais](issue-50.md) |
| [51](https://github.com/moments342/AgriCycle-Calc/issues/51) | Operações, combustível, níveis de cálculo e alocação | [Operações](issue-51.md) |
| [52](https://github.com/moments342/AgriCycle-Calc/issues/52) | Resultados externos PestLCI e resíduos em seção declarativa | [PestLCI e resíduos](issue-52.md) |

A consulta usa o Documento salvo, aguarda o autosave e confere as versões do Ciclo, Revisão, schema e avaliação. Os destinos usam as identidades persistidas de etapas, entradas, ocorrências, operações, registros e Talhões. A consulta não cria resultados nem altera documentos. Aplicabilidade, suficiência dos dados e situação dos resultados permanecem separadas.

O Lote mantém transação, permissões, idempotência e persistência dos resultados. Os módulos especializados preparam as famílias usando as mesmas avaliações expostas no diagnóstico. A extração preserva os executores e suas fórmulas. Resíduos são declarações; não recebem um motor fictício.

## Validação da integração

As cinco famílias foram integradas em `69ca6eb2844260b28cfed9c643df43537ae01896`. A validação desta integração registrou:

| Verificação | Resultado | Evidência em `.scratch/implement-48-52/` |
| --- | --- | --- |
| Backend completo em H2 descartável | 482 testes, 60 classes, zero falhas/erros/ignorados | `backend-completo.log`, `backend-completo-summary.json`, `evidence/backend-completo-69ca6eb/` |
| Frontend Vitest | 140 testes, 27 arquivos, aprovados | `frontend-vitest.log` |
| TypeScript e build Vite | Aprovados | `frontend-build.log` |
| PestLCI, resíduos, consulta comum e nitrogênio no navegador | 57 cenários aprovados | `e2e-pestlci-residuos-comum.log`, `evidence/e2e-pestlci-residuos-comum/` |
| Carbono, queima, fósforo/metais e operações no navegador, após integrar o contrato v3 | 63 cenários aprovados | `e2e-familias-final.log`, `evidence/e2e-familias-final/` |

São **120 cenários distintos de navegador**, nos projetos desktop 1440×1000, tablet 768×1024 e celular 390×844. Cobrem orientação, teclado/foco por identidade, edição, autosave, retomada, conclusão, prévia, referências e independência dos resultados. A consulta comum também cobre respostas atrasadas, conflito, autorização e histórico. Essa seleção não é a suíte completa de navegador do repositório.

Os 482 testes de backend, 140 de frontend, build e primeiro grupo de 57 jornadas foram executados em 10/10/2026; os logs/XMLs foram recuperados e conferidos em 12/10/2026, com o mesmo commit de código. As outras 63 jornadas foram executadas em 12/10/2026, com saída zero. As correções da revisão recebem uma rodada adicional, registrada abaixo.

Os testes de persistência usam H2 descartável em modo PostgreSQL. Eles não certificam PostgreSQL nativo. Esta entrega não certifica exportações PDF/ICV nem o MVP inteiro.

## Standards

Revisão independente do diff `62ba630...69ca6eb`, em 12/10/2026. Fontes: PRODUCT, DESIGN, GLOSSARY, ADRs 0016/0017/0021/0022/0029 e heurísticas da skill `code-review`. Resultado inicial: **uma violação documentada e um indício de manutenção**.

1. **Códigos internos na apresentação.** Os requisitos de ocorrência de CO₂ e a confirmação regional de erosão mostravam `NAO_OCORREU` e `true`. Contraria a ADR 0017: “Os códigos internos nunca são exibidos diretamente”. Correção solicitada: manter valores técnicos na API e mostrar rótulos naturais na consulta.
2. **Possível Primitive Obsession.** `RequisitosOperacoesCiclo.localizar` escolhia o campo pelo conteúdo da mensagem humana (`contains("fonte")`, `"Tier"` etc.). Uma revisão de texto poderia deslocar o foco. É um juízo de manutenção, não uma violação normativa. Correção solicitada: transportar o campo preciso na própria pendência agrícola.

## Spec

Revisão independente do mesmo diff e dos corpos das issues 48–52, contrato comum e especificações `03-carbono` a `07-pestlci-residuos`. Os corpos e comentários foram reconferidos no GitHub em 12/10/2026: os cinco textos continuam iguais aos snapshots usados na revisão, sem comentários adicionais. Resultado inicial: **uma divergência P2**, em operações.

1. **Limite de entrada reaplicado à soma territorial.** A spec `06-operacoes.md` exige preservar as regras de conclusão. Dois Talhões com produção válida de `900000000000000000 t` cada geram o total derivado `1800000000000000000 t`. O novo diagnóstico aplicava a esse total o limite de 18 dígitos de uma entrada, e o adaptador passava a bloquear uma execução antes aceita. Correção solicitada: validar cada parcela sem reaplicar o limite à soma derivada.

Não foram apontadas outras divergências com evidência suficiente. Os dois eixos são análises estáticas independentes; os testes e oráculos complementam a revisão.

### Correções e nova verificação

As três correções foram implementadas no commit `78c91f6d6af26528072a545075214be6cc755a91`, integrado por fast-forward. Um único implementador tratou todos os apontamentos:

- O componente público `CalculosDoCiclo` apresenta “Não ocorreu” e “Confirmado”, preservando os valores técnicos da API. O teste rejeita a exibição dos códigos anteriores.
- As mesmas regras agrícolas passam a emitir o caminho exato de cada pendência de operações. A orientação converte o caminho para o campo e UUID do formulário, sem ler a mensagem humana. O teste HTTP reproduziu a falta do caminho específico antes da correção.
- O total territorial derivado mantém a validação de cada parcela feita por `resolverProducao`, sem receber novamente o limite de digitação. O caso de duas parcelas de `900000000000000000 t` reproduziu `PENDENTES` antes da correção e passou com `SUFICIENTES`, soma preservada, conclusão `ATUAL` e Diesel (BX) de `170 kg`.

Validação do commit corrigido `78c91f6`, em 12/10/2026:

| Verificação | Resultado | Evidência em `.scratch/implement-48-52/` |
| --- | --- | --- |
| HTTP direcionado de operações | 15 testes aprovados, com as duas reproduções novas | `evidence/review-fixes/.scratch-review-operacoes-regression.log` e logs RED/GREEN |
| Backend completo | **484 testes em 60 classes**, zero falhas/erros/ignorados, saída zero | `backend-pos-revisao-summary.json`, `evidence/review-fixes/.scratch-review-backend-complete.log`, XMLs em `evidence/review-fixes/surefire/` |
| Frontend completo, repetido na integração após restaurar dependências | **141 testes em 28 arquivos**, aprovados | `frontend-pos-revisao-vitest.log` |
| TypeScript e build Vite | Aprovados | `frontend-pos-revisao-build.log` |
| Navegador afetado pelas correções | 65 cenários aprovados na rodada; o único cenário interrompido no login passou nas 3 repetições, sem alterar código ou teste | `e2e-pos-revisao.log`, `e2e-pos-revisao-login-repeticao.log`, `evidence/e2e-pos-revisao/`, `evidence/e2e-pos-revisao-repeticao/` |

O hash SHA-256 do log completo de backend foi conferido após copiá-lo: `e31ab2211c218e2925c731cf7c2db65a49a879cdcbe8000f78b281bbc9d28153`.

A rodada posterior cobriu 66 cenários de operações, consulta comum, carbono e fósforo/metais. Um caso de celular ficou na tela de login após a requisição `/api/autenticacao/entrar` terminar sem resposta HTTP (status `-1` no trace); o timeout ocorreu antes de abrir o Inventário. As três repetições do mesmo cenário passaram, com saída zero, sem mudanças de implementação ou teste. A ocorrência isolada e seu trace foram preservados; a causa da interrupção de conexão não foi determinada. Há evidência aprovada para todos os 66 cenários, em execuções separadas; a primeira rodada isoladamente terminou com 65 aprovados e um timeout.

Os mesmos revisores independentes conferiram o delta imutável `69ca6eb...78c91f6`: **Standards encerrou os dois apontamentos, sem nova violação documentada ou indício sustentado; Spec encerrou o P2, sem nova divergência**. A conferência de Standards também verificou a distinção entre entrada e total derivado; Spec verificou a preservação de regras, caminhos e identidades.

Resultado por eixo: **Standards — 2 apontamentos corrigidos, 0 pendentes. Spec — 1 apontamento corrigido, 0 pendentes.**

## Evidências locais e publicação

Os logs de TDD, regressões, capturas e relatórios de execução ficam em `.scratch/implement-48-52/` no worktree de integração. Falhas intermediárias são preservadas como evidência da reprodução, separadas dos resultados finais.

Em 12/10/2026, os 71 arquivos preexistentes preservados na base foram comparados novamente com o checkout original por hash Git, incluindo as exclusões: nenhuma divergência (`preservacao-base.json`). Os worktrees auxiliares são arquivados com recuperação após preservar suas evidências; a integração permanece disponível.

Durante a regressão posterior à revisão, a preparação do navegador falhou por dependências locais incompletas (`playwright` e `@babel/core`). As dependências estavam compartilhadas por junctions com os worktrees auxiliares; o problema apareceu após arquivá-los. O vínculo remanescente do auxiliar foi removido sem excluir o destino, e `npm ci --offline --ignore-scripts --no-audit --no-fund` restaurou os pacotes pelo lockfile, sem alterar versões ou arquivos versionados. As tentativas interrompidas ficam em `e2e-pos-revisao-ambiente.log` e `e2e-pos-revisao-dependencias.log`; a execução válida recebe log separado. O vínculo do último auxiliar foi removido antes de arquivá-lo; os hashes das dependências restauradas foram preservados para conferir o destino compartilhado.

Até o encerramento da validação local descrita acima, os commits ainda não haviam sido publicados e as issues continuavam abertas. A etapa de publicação foi autorizada pelo usuário em 12/10/2026 e concluída conforme o registro abaixo.

## Publicação na main

Em 12/10/2026, a `main` avançou por fast-forward de `12ad6ed41922e3f066fc0d39e6100614a130396b` para [85299f9f25e2102ea10977508984b34795479506](https://github.com/moments342/AgriCycle-Calc/commit/85299f9f25e2102ea10977508984b34795479506), exatamente a árvore da branch de integração validada. O push foi concluído e o mesmo hash foi confirmado em `refs/heads/main` no GitHub antes do encerramento das issues. A publicação não exigiu alteração do código testado.

As issues [48](https://github.com/moments342/AgriCycle-Calc/issues/48), [49](https://github.com/moments342/AgriCycle-Calc/issues/49), [50](https://github.com/moments342/AgriCycle-Calc/issues/50), [51](https://github.com/moments342/AgriCycle-Calc/issues/51) e [52](https://github.com/moments342/AgriCycle-Calc/issues/52) foram verificadas como `CLOSED` / `COMPLETED`, com 9 de 9 critérios marcados em cada uma e links para o commit e as evidências publicadas. Os encerramentos ocorreram entre 18:31:56 e 18:32:09 UTC. Os recibos de consulta ficam em `.scratch/implement-48-52/publicacao/` no worktree de integração.

A base de 71 arquivos preexistentes foi incorporada pelo seu commit original `62ba630`; um backup adicional de recuperação ficou no stash `a708ff3803ea120ce2322887c0154513f216a012`. Os 11.649 arquivos e diretórios locais fora dessa base foram conferidos e preservados durante a integração, incluindo a alteração local de `.gitignore`. O backup não representa trabalho pendente de reaplicação.
