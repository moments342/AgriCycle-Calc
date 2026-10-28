# Harden do A1 — nomes acessíveis dos requisitos de Ciclos

4 de outubro de 2026 · Impeccable harden · checkout local com alterações preexistentes.

**A1 corrigido no recorte validado.** As três ações de `ResumoRequisitosCiclo` agora usam o texto visível completo no início do nome acessível, seguido pelo campo e pelo cálculo. A correção abrange a revisão e o diálogo de conclusão. Referência: [A1 da reauditoria de 04/10](../auditorias/reauditoria-ciclos-2026-10-04.md).

## Alteração

O componente calcula a ação uma única vez e reutiliza esse valor no conteúdo do botão e no `aria-label`. Exemplos conferidos:

| Texto visível | Nome acessível |
| --- | --- |
| Preencher dado | Preencher dado: Irrigação anual (mm/ano) para Lixiviação de nitrato |
| Corrigir dados de origem | Corrigir dados de origem: Resultado de Lixiviação de nitrato para N₂O no ar |
| Conferir cálculo de origem | Conferir cálculo de origem: Resultado de Amônia para N₂O no ar |

Foram preservados os callbacks, os destinos, a gestão de foco, os estados de consulta e as condições de edição. Também permanecem as distinções entre suficiência dos dados, situação do resultado e prontidão do Inventário. Não houve mudança de texto visível, CSS, cálculo ou backend.

Arquivos de código alterados nesta tarefa:

- [ResumoRequisitosCiclo.tsx](../../Frontend/src/ResumoRequisitosCiclo.tsx): formação consistente do nome acessível.
- [clarify-ciclos.spec.ts](../../Frontend/tests/clarify-ciclos.spec.ts): atualização dos dois seletores antigos e quatro novos cenários, executados nas duas telas. Os testes derivam o nome esperado do texto visível, campo e título do cálculo e verificam o nome acessível computado pelo navegador.

## Ambiente e resultados

Build de produção com `VITE_API_URL=http://127.0.0.1:18081`, servido por Vite preview em `127.0.0.1:15173`. Backend iniciado pelo `Frontend/scripts/start-e2e-backend.mjs`; o log de inicialização confirmou `jdbc:h2:mem:agricycle_e2e`, H2 2.3.232. Saúde `UP` e frontend HTTP 200. Nenhum dado foi enviado ao PostgreSQL de desenvolvimento.

Chrome 154.0.8037.97, automatizado em modo headless: desktop 1440×1000 e celular emulado 390×844 com `isMobile` e `hasTouch`. Contas e dados fictícios: Milho, 2 ha, produção de 6 t, ureia de 100 kg/ha e pH 6 com fonte fictícia. O cenário sem aplicação usa a declaração explícita `NAO_OCORREU`; a API real devolve `FORNECEDOR_SEM_ESCOPO`. As três variantes foram obtidas da API, sem interceptar requisitos para fabricá-las.

| Verificação | Resultado |
| --- | --- |
| `npm run build` | Aprovado; TypeScript e Vite. |
| `npm test -- --run` | **123/123**, em 24 arquivos. |
| Playwright: `clarify-ciclos.spec.ts` e `ciclos-acessibilidade.spec.ts` | **30/30**, 52,2 s, sem testes ignorados ou instáveis. 22 execuções de clarify e 8 de acessibilidade. |
| Matriz nova do A1 | **8/8**: revisão/diálogo × com/sem aplicação × desktop/celular. As três variantes foram acionadas em cada superfície e tela, totalizando 12 navegações. |
| Inspeção complementar | **120 ações em 8 estados**, todas com nome acessível iniciado pelo texto visível; snapshots acessíveis registrados. São repetições das mesmas variantes, não 120 funcionalidades. |
| axe-core 4.10.3, regra explícita `label-content-name-mismatch` | **0 violações**. Nos quatro estados de diálogo, um resultado inconclusivo por estado, restrito ao botão `Fechar`, fora das ações de requisitos. |
| Responsividade e erros JavaScript | Nenhum overflow horizontal nos estados inspecionados e nenhum `pageerror` na inspeção e nos novos testes A1. Capturas desktop/celular examinadas. |
| Preservação local | Comparação SHA-256 de 480 arquivos: somente os dois arquivos acima mudaram. O diff dos arquivos já rastreados permaneceu idêntico ao inicial. `git diff --check` retornou 0. |

Nos atalhos, o roteiro posiciona o foco no expansor e percorre a ordem nativa com Tab; Shift+Tab/Tab preservam a ação e Enter a aciona. O contorno de foco permaneceu visível. “Preencher dado” chegou à Irrigação; “Corrigir dados de origem” chegou à confirmação da base em massa fresca apontada pela API. Ambos retornaram ao título do resumo. “Conferir cálculo de origem” abriu a consulta e focou seu título; fechar devolveu o foco a “Cálculos deste Ciclo”. Escape no diálogo voltou a “Concluir Ciclo”. A navegação não alterou o documento nem criou resultados.

Os testes existentes também confirmaram carregamento, falha 503 com recuperação, descarte de resposta atrasada, alterações sem confirmação, versões incompatíveis e mudança da Revisão. A conclusão continuou possível com resultados pendentes, mantendo bloqueios na prévia do Inventário. O histórico em somente leitura permaneceu preservado. Esses ensaios de falha usam interceptação HTTP deliberada; não representam rede física lenta ou offline.

## Evidências e reprodução

- [Relatório Playwright com nomes e medições de foco anexados](evidencias-harden-a1-ciclos-2026-10-04/tests.json) e [log da execução final](evidencias-harden-a1-ciclos-2026-10-04/e2e.log).
- [Inspeção, snapshots acessíveis e axe](evidencias-harden-a1-ciclos-2026-10-04/inspecao.json).
- [Build](evidencias-harden-a1-ciclos-2026-10-04/build.log), [testes unitários](evidencias-harden-a1-ciclos-2026-10-04/unit.log) e [capturas dos testes](evidencias-harden-a1-ciclos-2026-10-04/testes/).
- [Revisão desktop](evidencias-harden-a1-ciclos-2026-10-04/1440-com-aplicacao-revisao.png), [correção no diálogo celular](evidencias-harden-a1-ciclos-2026-10-04/390-com-aplicacao-dialogo.png) e [consulta de origem no diálogo celular](evidencias-harden-a1-ciclos-2026-10-04/390-sem-aplicacao-dialogo.png).
- [Hashes comparados](evidencias-harden-a1-ciclos-2026-10-04/preservacao.json), [diff preexistente preservado](evidencias-harden-a1-ciclos-2026-10-04/diff-preservado.json) e [encerramento](evidencias-harden-a1-ciclos-2026-10-04/encerramento.json).

Configuração e roteiro locais: `.scratch/harden-a1-20261004/playwright.config.cjs` e `inspecionar.mjs`. Com H2 e preview iniciados, executar no diretório `Frontend`: `node node_modules/@playwright/test/cli.js test --config ../.scratch/harden-a1-20261004/playwright.config.cjs`.

## Ocorrências e limites

Build e Vitest inicialmente falharam por `spawn EPERM` no sandbox; passaram após execução autorizada fora dele. A primeira rodada E2E foi interrompida depois de dois timeouts nos novos testes: o seletor enumerava apenas expansores fechados e seus índices mudavam ao abri-los. O mesmo problema afetou a primeira inspeção. O roteiro foi corrigido para usar uma lista estável, e a execução final completa passou. Logs da tentativa interrompida permanecem em `.scratch/harden-a1-20261004/`. Não houve nova correção da UI após a inspeção.

Não foram usados leitor de tela, software de comando de voz, aparelho físico, Safari/Firefox ou zoom nativo. A evidência de teclado é sintetizada pelo Playwright; não é uma jornada manual integral. Não foram repetidos todos os E2E do repositório nem os testes de motores do backend. A amostra não certifica conformidade integral de acessibilidade, prontidão de produção ou validade científica dos cálculos. Os demais achados da reauditoria não foram tratados.

**Serviços temporários encerrados:** árvores de processos H2/Vite encerradas e nenhum listener restante em 18081/15173. **Sem commit ou push.**
