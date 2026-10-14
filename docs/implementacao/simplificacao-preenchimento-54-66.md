# Implementação da simplificação do preenchimento — #54 a #66

Data de início: 13/10/2026. Spec: [#53](https://github.com/moments342/AgriCycle-Calc/issues/53), registrada em [simplificacao-preenchimento-fatores-personalizados.md](../specs/simplificacao-preenchimento-fatores-personalizados.md).

## Escopo e execução

O usuário autorizou a execução via `implement-spec`, começando pelo #54 e mantendo no máximo dois implementadores simultâneos. Cada ticket usou uma branch e um worktree isolados; as treze entregas verificadas foram reunidas em `codex/simplificacao-54-66`. O checkout principal e suas alterações locais preexistentes foram preservados na branch `main`.

A base local e `origin/main` foram conferidas em `07ca6fde1cd0cb76e6ab13754aec8a8e28f871fa`. Os corpos e estados dos tickets foram lidos no GitHub, e suas 21 dependências nativas foram conferidas por GraphQL. Todos estavam abertos e sem comentários nessa leitura inicial.

As fronteiras públicas HTTP e navegador real já estavam aprovadas na spec. A execução usa TDD em fatias verticais e integrações mutáveis em H2 descartável, sem utilizar PostgreSQL de desenvolvimento. As larguras de validação são desktop 1440 × 1000, tablet 768 × 1024 e celular 390 × 844.

## Estado das entregas

Esta tabela registra os merges locais. Em 14/10/2026, os treze tickets foram também fechados como `completed` no GitHub após publicação e conferência do commit remoto; corpos, títulos e labels foram preservados.

| Ticket | Dependências diretas | Estado local | Evidência integrada |
| --- | --- | --- | --- |
| #54 — pH e mecanismo comum | — | Integrado em `2901bcd` | [12 critérios e validações](issue-54.md); backend 61 suítes/496 testes; frontend 141 testes, build e rodadas browser 84/9/33 |
| #55 — solo, clima e nitrogênio | #54 | Integrado em `6e7349f` | [Critérios e validações](issue-55.md); união inicial 68 HTTP; união final com #59 18 HTTP/24 frontend/build/package; browser 49/60 seguido de 15/15, com as 11 falhas corrigidas |
| #56 — produção e frações | #54 | Integrado em `f800bec` | [9 critérios e validações](issue-56.md); backend pertinente 122 testes, correção final 50; frontend 141/build; browser 27 |
| #57 — aplicações e CO₂ fóssil | #54 | Integrado em `9d6a9e3` | [9 critérios e validações](issue-57.md); união 120 HTTP, final 17 casos #57/#62 e package; frontend 141/focal 14/build; browser 54 cenários distintos, incluindo prévia com fonte nula |
| #58 — erosão e fósforo | #54 | Integrado em `5289e1e` | [Critérios e validações](issue-58.md); full backend 62/507; união 5 suítes/56 casos, frontend 141/build/package, browser 24; regressões anteriores 39 |
| #59 — análises de metais | #56, #58 | Integrado em `15a1de6` | [9 critérios e validações](issue-59.md); backend 80 casos distintos com focais finais verdes, frontend 141/build/package; browser 30 cenários distintos nas três larguras |
| #60 — taxa externa LUC | #54 | Integrado em `ff71d36` | [7 critérios e validações](issue-60.md); 41 HTTP/H2, união final 29 e package; frontend 141/build; browser 24/24 nas três larguras |
| #61 — queima | #54 | Integrado em `7e3fb01` | [8 critérios e validações](issue-61.md); full 556/557, literal legado corrigido/focal 41/41, união 9/9 e package; frontend 141/build; browser 18/18 |
| #62 — operações e combustíveis | #54 | Integrado em `fc651cd` | [8 critérios e validações](issue-62.md); união 102 HTTP, duas expectativas corrigidas e focal 26/26; frontend 141/build/package; browser 24 cenários distintos nas três larguras |
| #63 — PestLCI e resíduos | #54 | Integrado em `59dd40d` | [9 critérios e validações](issue-63.md); 113 HTTP focais distintos, união 11/11; frontend 141/build; browser 18 únicos e duas reconfirmações pós-conflito |
| #64 — Cálculos anteriores | #54 | Integrado em `607cfd1` | [8 critérios e validações](issue-64.md); 31 backend distintos/união focal e package; frontend 141/build; browser 15/15, original e idempotência preservados |
| #65 — preparação da entrega | #54 | Integrado em `fde8418` | [8 critérios e validações](issue-65.md); 26 HTTP/H2, frontend 141/build/package; browser 15/15, preservação de citações históricas após save sem reenvio |
| #66 — percurso integrado | #55, #57, #59, #60, #61, #62, #63, #64, #65 | Integrado em `6332d6a`; documentação em `1ac0311` | [11 critérios e validações](issue-66.md), [matriz dos 24 AC](matriz-fatores-personalizados.md#rastreabilidade-dos-24-critérios): backend 72/589, frontend 141/build, Chrome 156 distintos. [Fatia documental](issue-66-documentacao.md): 23 documentos, 122 links locais, 17 corpos históricos preservados |

## Baseline executado

Antes de integrar alterações de comportamento, foram executadas as suítes sobre a base confirmada:

| Check | Resultado |
| --- | --- |
| Backend, Maven `test` | Exit 0; 60 suítes, 484 testes, zero falhas, erros ou testes ignorados |
| Frontend, `npm test -- --run` | Exit 0; 28 arquivos, 141 testes |
| Frontend, `npm run build` | Exit 0 |

Os logs locais de baseline ficam em `.scratch/simplificacao-execucao/` no checkout principal. O primeiro lançamento de Maven recebeu `Acesso negado` no ambiente restrito; a repetição autorizada fora do sandbox concluiu os testes em H2.

## Validação do conjunto integrado

O #66 concluiu a união dos predecessores. As contagens abaixo são do run completo ou do conjunto de cenários distintos, sem somar rodadas focais ou repetir os casos já verdes. [O relatório](issue-66.md) registra as falhas red, as fixtures corrigidas, os comandos e os limites das provas.

| Check final | Resultado |
| --- | --- |
| Backend pré-revisão, Maven `clean package` | 72 suítes, 589 testes; zero falhas, erros ou ignorados; evidência da versão anterior às correções |
| Backend após correções | 72 suítes, 601 testes: 599 aprovados e duas expectativas históricas de cópia corrigidas; focais finais 2/2 verdes, zero erros/ignorados; `package -DskipTests` gerou o JAR |
| Frontend, `npm test -- --run` | 28 arquivos, 141 testes aprovados |
| Frontend, `npm run build` | TypeScript e Vite concluídos; aviso preexistente de chunk acima de 500 kB |
| Chrome real | 156 cenários distintos: 27 próprios #66, nove pH #54 e 120 regressões; 52 em cada largura |
| Chrome após correções | Nove cenários novos e 15 regressões pertinentes aprovados nas três larguras, sem repetir os novos já verdes |
| Documentação corrente | 23 documentos, 122 links locais válidos, 17 corpos históricos preservados; oito conceitos novos no glossário |
| Serviços descartáveis | Sessões encerradas e zero listeners nas portas 18081/15173, reconferido pela coordenação |

O primeiro run completo pertence à entrega #66 antes da revisão. As correções posteriores de runtime foram validadas no novo run de 601 casos; depois dele mudaram apenas as duas expectativas de cópia e a documentação, com os dois focais aprovados. Não se apresenta o run de 601 como um full verde nem se somam focais como casos únicos. Os 24 critérios globais têm rastreabilidade individual na matriz. Novos percursos com e sem Talhões, rascunho migrado, cópia, contexto, somente leitura e resultado oficial já existente foram exercitados no alcance descrito nos relatórios.

## Contratos e limites

Maven e o inicializador backend do Playwright não podem compilar/testar simultaneamente no mesmo worktree: ambos usam `Backend/target`. Cada rodada é sequencial dentro do worktree; as portas E2E 18081 e 15173 ficam reservadas a um implementador por vez. As contagens efetivas de suítes e testes são conferidas além do exit code.

O #54 reservou Documento agrícola 11 e contexto da Revisão 2. A fundação separa modo, seleção e valores guardados; as famílias foram convertidas incrementalmente, com resolução efetiva e ajuda contextual comuns. Dados necessários sem referência ficam separados dos backups, incluindo o pH acrescentado no #66. As exceções de zero e as referências congeladas permanecem nos contratos das respectivas famílias.

As treze entregas e os 24 critérios globais estão integrados e verificados no alcance declarado. A [revisão independente](code-review-simplificacao-54-66.md) encontrou três achados Standards e dois Spec, corrigidos por um único implementador e reconferidos sem pendências. As correções foram integradas em `e85867e`; detalhes do mapa necessário de erosão, guardas, compatibilidade e adaptador Amônia v4 estão na [resolução](revisao-simplificacao-54-66.md). H2 não certifica PostgreSQL nativo; exportação PDF/ICV continua indisponível.

## Publicação e encerramento

Em 14/10/2026, `codex/simplificacao-54-66` foi publicada por push normal, e o remoto confirmou `c2de9e3f735f5f4202d1ba9e138a31d73867120c`, commit da entrega validada e revisada. Os comentários dos treze filhos apontam para relatórios imutáveis nesse SHA. #54–#66 foram fechados como `completed`, com um comentário de evidências cada; nova leitura confirmou estados, textos, títulos e labels preservados. Naquela etapa, #53 foi mantido aberto, sem comentário nem alteração de corpo, título ou labels.

Os 15 worktrees próprios dos implementadores foram removidos após validar caminhos, branches, ancestralidade e status limpo. XMLs, logs e traces necessários foram copiados e conferidos por SHA256 em `.scratch/simplificacao-execucao/limpeza-20261014-124113/`; as provas originais permanecem em `.scratch/simplificacao-execucao/`. As branches e a integração foram mantidas. O checkout principal continua em `main`/`07ca6fde`, com sua modificação preexistente de `.gitignore` e seus arquivos locais preservados; os worktrees anteriores à execução também permanecem.

Essa atualização inicial de encerramento modificou somente documentação. A entrega inicial não incluiu merge em main, PR ou deploy.

## Integração na main e fechamento do pai

Em 14/10/2026, o usuário autorizou integrar `codex/simplificacao-54-66` na `main` e fechar #53 caso todos os critérios estivessem atendidos. Foram reconferidos o corpo corrente do pai, os 24 critérios contra a matriz, a revisão resolvida, as evidências executadas e os 13 filhos concluídos. As duas branches remotas permaneciam na base/tip esperados, e o runtime era o mesmo já revisado e validado.

A `main` foi avançada por fast-forward de `07ca6fde` para `562cb210b5de4e07dc9a8d5f62935e023d14386d`. O push normal foi confirmado por `ls-remote`, com `main` e a branch de integração no mesmo SHA. Não houve conflito nem alteração de código durante a integração. A modificação local de `.gitignore` foi preservada com conferência SHA256. A cópia local não rastreada da spec, que ocupava o caminho do novo documento versionado, foi copiada e preservada em `.scratch/simplificacao-execucao/integracao-main/backup-local/`, também com SHA256 verificado.

#53 recebeu o comentário de aceite e foi fechado como `completed`; nova consulta confirmou estado, motivo, comentário e preservação de corpo, título e labels. O comentário aponta para os relatórios imutáveis no commit integrado. A checagem do diff passou; uma primeira chamada teve erro de citação do argumento PowerShell e foi corrigida antes do push, sem alteração do produto. A integração reutilizou as evidências do código idêntico, sem apresentar testes antigos como uma nova execução.

Este registro final altera somente documentação na `main`. Os limites de H2/Chrome e a ausência de exportação PDF/ICV continuam os descritos acima.
