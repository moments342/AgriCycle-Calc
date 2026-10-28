# Adendo — verificação de fechamento de A1, A2, A3 e A4

5 de outubro de 2026 · Impeccable audit · verificação iniciada em 04/10 e concluída após a meia-noite, America/Cuiaba.

Complemento da [reauditoria de 04/10/2026](reauditoria-ciclos-2026-10-04.md). O relatório histórico permanece intacto. Esta avaliação considera o checkout atual, incluindo alterações locais ainda não versionadas, e não toma os relatos de implementação como prova de fechamento.

## Veredito

**Integridade aprovada no recorte: os quatro achados estão resolvidos no escopo verificado. Nenhuma regressão confirmada nesta rodada.** O código, os testes existentes e as novas execuções em navegador sustentam o fechamento abaixo. Não se afirma cobertura integral do produto, conformidade WCAG integral ou validação científica dos motores.

| Achado histórico | Classificação atual | Evidência decisiva | Limite |
| --- | --- | --- | --- |
| A1 · P1 · nomes acessíveis | **Resolvido no escopo verificado** | Três variantes com texto visível completo no nome; teclado, destinos e retorno do foco; axe com `label-content-name-mismatch` explicitamente selecionada: zero violações em 12 estados, 180 ações. | Chromium; sem leitor de tela ou comando de voz real. Seis resultados inconclusivos de axe no botão de ícone “Fechar”, fora dos atalhos. |
| A2 · P2 · priorização ambiental | **Resolvido no escopo verificado** | Sugestão com motivo da API/pendência/validação local; editor progressivo; quatro blocos de erosão e Talhão ativo; preservação de fontes e unidades; confirmação independente; persistência, conflito, consulta desatualizada e somente leitura exercitados. | Famílias sem orientação detalhada continuam assim, com limitação explícita. Não foi medido ganho de tempo com assistentes técnicos. |
| A3 · P3 · datas | **Resolvido no escopo verificado** | Resumos e comparações em `dd/mm/aaaa`; ausência, viradas e bissexto; igualdade do documento persistido e valores canônicos dos inputs. | Datas civis válidas e ausentes do contrato. Não é auditoria de todos os formatos de data/hora do produto. |
| A4 · P3 · tokens | **Resolvido no escopo verificado** | 12 substituições equivalentes no CSS compartilhado; 57 pares atuais com mesmos pixels e estilos calculados usando a folha anterior preservada. 38 pares históricos também reconferidos por hash. | Não é certificação de tematização integral. Não existe requisito de tema escuro autenticado em DESIGN.md. |

**Pendências de correção de A1–A4: nenhuma demonstrada nesta amostra.** A ampliação da orientação das outras famílias e a medição de usabilidade são trabalhos futuros, não falhas de fechamento destes critérios. Não reiniciar Shape para este adendo.

[Abrir galeria visual](evidencias-fechamento-a1-a4-ciclos-2026-10-04/galeria.html) · [Resultados estruturados](evidencias-fechamento-a1-a4-ciclos-2026-10-04/resumo-final.json).

## Método, ambiente e preservação

- Fontes primárias: código atual, [DESIGN.md](../../DESIGN.md), relatório histórico, testes e artefatos de implementação de A1/A2/A3/A4. O contexto Impeccable foi carregado uma vez. O alvo inicial informado ao launcher (`frontend/src/pages/Ciclos.tsx`) não existe; a inspeção efetiva usou `Frontend/src/Ciclos.tsx` e seus consumidores. Não houve reinício de Shape ou reparo do contexto.
- HEAD registrado em [head.txt](evidencias-fechamento-a1-a4-ciclos-2026-10-04/head.txt), junto do [estado local inicial](evidencias-fechamento-a1-a4-ciclos-2026-10-04/git-status-antes.txt). A avaliação não representa apenas o commit.
- Backend exclusivo da tarefa: `Frontend/scripts/start-e2e-backend.mjs`, H2 `jdbc:h2:mem:agricycle_e2e`, porta 18081. Build com `VITE_API_URL=http://127.0.0.1:18081`, preview em 15173. Log confirma H2 2.3.232 e saúde `UP`. PostgreSQL de desenvolvimento não foi utilizado.
- Chrome 154.0.8037.97; telas emuladas de 1440×1000, 390×844 e 320 px (720 ou 844 px de altura conforme roteiro). `isMobile`/`hasTouch` nas inspeções pequenas. Isso comprova layout emulado e interações sintetizadas, não uma jornada em aparelho físico.
- Contas e dados fictícios novos. Dados salvos, concluídos, reabertos e retomados somente nesse H2. Falhas HTTP e respostas incompatíveis explicitamente simuladas; conflitos de documento também gerados por edição concorrente real via API.
- SHA-256 de **457 arquivos preexistentes** em fontes, testes, scripts, arquivos de dependências/configuração selecionados, DESIGN.md, PRODUCT.md e relatório histórico: **nenhuma alteração**. [Comparação](evidencias-fechamento-a1-a4-ciclos-2026-10-04/preservacao-depois.json). Os roteiros novos ficam em `.scratch/fechamento-a1-a4-ciclos-20261004/`; não foram alterados testes ou configurações existentes. Build e logs são artefatos derivados.
- `git diff --check` retornou sucesso; os avisos de conversão futura LF/CRLF foram registrados separadamente de defeitos. Sem commit ou push. Encerramento dos processos próprios registrado em [encerramento.json](evidencias-fechamento-a1-a4-ciclos-2026-10-04/encerramento.json).

## A1 — nomes, teclado e foco

Em `Frontend/src/ResumoRequisitosCiclo.tsx:38`, o mesmo valor `acao` compõe o texto e o prefixo do `aria-label`:

| Variante | Nome verificado, por exemplo |
| --- | --- |
| Preencher dado | Preencher dado: Irrigação anual (mm/ano) para Lixiviação de nitrato |
| Corrigir dados de origem | Corrigir dados de origem: Resultado de Lixiviação de nitrato para N₂O no ar |
| Conferir cálculo de origem | Conferir cálculo de origem: Resultado de Amônia para N₂O no ar |

As três variantes vieram da API real, com aplicação de ureia ou declaração explícita de não ocorrência. As 12 combinações de revisão/diálogo × com/sem aplicação × três larguras passaram nas verificações de nome computado e snapshot acessível. A chamada foi explicitamente `axe.run(document, { runOnly: { type: 'rule', values: ['label-content-name-mismatch'] } })`, com axe-core 4.10.3. Não se inferiu aprovação dessa regra a partir do axe padrão.

Os testes originais `clarify-ciclos.spec.ts:63` percorrem Tab desde o expansor, Shift+Tab/Tab e Enter; medem contorno visível. “Preencher dado” chega à irrigação; “Corrigir dados de origem” chega à base de produção apontada pela API; “Salvar e voltar à revisão” foca o título do resumo. A consulta de origem abre “Cálculos deste Ciclo”, e fechar retorna ao seu acionador. Escape na conclusão retorna a “Concluir Ciclo”. Os testes verificam documento igual e ausência de resultados criados por navegação. Esse percurso completo foi repetido em desktop e 390 px; 320 px teve nomes, foco no atalho, Tab/Shift+Tab e Escape na inspeção.

Evidências: [inspeção A1 com axe e snapshots](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a1/inspecao.json), [diálogo em 390 px](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a1/390-com-aplicacao-dialogo.png), [revisão em 320 px](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a1/320-com-aplicacao-revisao.png).

## A2 — critérios de fechamento conferidos

| Critério | Evidência atual |
| --- | --- |
| Próxima ação e liberdade de escolha | `EditorParametros.tsx:48` prioriza edição local incompleta; `orientacaoAmbiental.ts:8` usa pendências confirmadas e depois requisitos com cobertura disponível/versão atual. O motivo de irrigação foi comparado diretamente à resposta da API em 320 px. Outros parâmetros, blocos e grupos continuam selecionáveis. |
| Edição progressiva e consulta dos demais | Um editor ativo em `EditorParametros`; valores, unidades e fontes na lista de parâmetros. No celular o seletor é expansível. Erosão tem também consulta agregada dos 12 parâmetros. Um editor pode reunir número, unidade e metadados do mesmo parâmetro; “um editor” não significa um único input. |
| Quatro blocos e um Talhão | `ErosaoCiclo.tsx:27`: Solo erodido; Fatores de erosão; Fósforo para água superficial; Fatores compartilhados com metais pesados. O DOM contém apenas o Talhão ativo, com Norte/Sul e suas situações na navegação. |
| Confirmação e ajuste incompleto | Em Norte, K apagado mantém unidade e fonte e exibe “fatores regionais confirmados · ajuste manual incompleto”. Sul conserva sua situação independente. Substituição de dados manuais vem desmarcada; Escape/cancelamento preservam os dados. |
| Navegação sem efeitos agrícolas | Teste A2 compara o documento inteiro antes/depois de abrir os quatro blocos, referências e diálogo cancelado: igualdade. Consultar não cria medidas, não confirma fatores nem executa cálculos. |
| Apagar preserva metadados | Raiz em cm e fonte persistem com número vazio; irrigação zero permanece zero. Outros cenários existentes cobrem carbono, erosão, metais e PestLCI; unidade, fonte e precisão sobrevivem à edição e retomada. |
| Ausência, zero e declarações | Testes de preenchimento/erosão/requisitos preservam ausência, zero explícito, `NAO_OCORREU`, não aplicabilidade e resultado pendente como estados distintos. Não há inferência de suficiência nas famílias sem orientação. |
| Precedência de medição e manual | `AdaptadorErosaoCiclo.java:80`: medição, inclusive zero, dispensa fatores de erosão não usados. `:100` e `:120`: ajuste manual é resolvido antes de referência; ajuste presente incompleto não vira fallback. Integração cobre zero, fonte congelada, ajuste manual, recortes e ausência sem consentimento. |
| Salvamento e retomada no grupo | `priorizacao-ambiental.spec.ts:62` salva e retoma `PARAMETROS:AGUA`. Confirmação complementar em 320 px voltou ao mesmo grupo após conflito, adoção explícita dos dados remotos e reload, com documento igual ao servidor. |
| Destinos conhecidos | Requisitos/calculadoras levam a campo, fonte, aplicação, contexto ou Talhão conhecidos; retorno preserva foco. Testes abrangem origens e dependências de nitrogênio, dados consolidados/distribuídos e contexto do Inventário. |
| Conflito, consulta antiga e erro | Conflito real de documento em 320 px suspendeu sugestões da API e preservou orientação local de fonte faltante; adotar servidor preservou 12 cm e sua fonte. Resposta com versão incompatível mostrou orientação indisponível e não reutilizou requisito antigo. Testes existentes cobrem 503, retry, resposta atrasada e mudança de Revisão/contexto. |
| Somente leitura | Ciclo concluído permite trocar Talhão/parâmetro e consultar referências, com inputs desabilitados, sem confirmação regional ou alteração do documento. A4 também percorreu consulta administrativa. |
| Limite de cobertura | `ResumoRequisitosCiclo.tsx:51` informa as oito famílias sem orientação e diz expressamente que ausência de orientação não confirma suficiência nem sucesso. A priorização usa somente diagnósticos disponíveis; não foram introduzidos requisitos científicos pelo editor. |

Evidências: [18 estados ambientais](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a2/inspecao.json), [conflito/consulta/retomada em 320 px](evidencias-fechamento-a1-a4-ciclos-2026-10-04/ambiental-confirmacao/confirmacao.json), [erosão desktop](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a2/1440-erosao-talhao.png), [erosão 320 px](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a2/320-erosao-talhao.png).

Não houve overflow horizontal ou controle medido fora da largura nos 18 estados; botões e summaries visíveis medidos tiveram pelo menos 44×44 px. Axe padrão retornou zero violações nesse recorte ambiental. A rolagem continua extensa: página de erosão distribuída com ajuste incompleto mediu 2.740 px em 1440, 3.886 px em 390 e 4.565 px em 320. Esses números descrevem o cenário atual; não constituem comparação controlada de produtividade ou altura com o cenário histórico.

## A3 — datas civis

`formatacaoTrabalho.ts:5` reorganiza os segmentos de `YYYY-MM-DD`, sem construir `Date`. `Ciclos.tsx:635` usa o formatador no perfil resumido; `:669`, nas duas versões da comparação. Ausência aparece como “Início pendente”/“Fim pendente”. `Inventarios.tsx:41` e `:109` compartilham o mesmo formatador.

Os dez casos unitários e os cinco cenários de navegador cobrem datas comuns, 31/01→01/02, 31/12→01/01, 28/02→29/02→01/03 em 2024, início/fim ausente e ambos ausentes. Navegador executado em America/Cuiaba, Pacific/Kiritimati (UTC+14) e America/Los_Angeles, incluindo 390/320 px. Cada cenário compara revisão, “Nesta tela”, “No servidor”, adoção da versão remota e retomada. Os testes também verificam os valores ISO dos inputs e a igualdade do documento persistido. Não foi observado deslocamento de dia.

Evidências: [resultados E2E de datas](evidencias-fechamento-a1-a4-ciclos-2026-10-04/e2e-datas.json) e capturas em [e2e-datas](evidencias-fechamento-a1-a4-ciclos-2026-10-04/e2e-datas/).

## A4 — equivalência dos tokens

O diff contra a cópia anterior preservada tem exatamente 12 linhas/substituições, sem alteração de seletores, ordem, medidas ou definições de tokens:

| Substituição | Quantidade | Função preservada |
| --- | ---: | --- |
| `#e8f5ed` → `--mt-selection` | 2 | Hover comum e navegação selecionada |
| `#fbfcfa` → `--mt-field` | 1 | Fundo de input/select |
| Branco → `--mt-surface` | 8 | Controles secundários, cabeçalho, salto ao conteúdo e superfícies compartilhadas |
| Branco → `--mt-on-emphasis` | 1 | Texto sobre ação principal |

São as funções e cores descritas em DESIGN.md. Os tons próprios de contexto, retomada e somente leitura foram preservados. Foco, erro e seletores de estado não foram substituídos por tokens de função diferente.

Percurso atual: início, hover de Projeto e ação principal, foco de campo e salto ao conteúdo, diálogo normal/erro 503, vazio, Fazendas, cadastros, Talhões, Inventário, Ciclo normal/erro/ambiental/revisão, Cálculos anteriores, administração e somente leitura. **19 estados × três larguras = 57 comparações**, com zero overflow e zero `pageerror`.

Método: capturar o build atual; substituir temporariamente apenas a folha no navegador pela folha anterior preservada, na mesma posição da cascata, mantendo DOM, dados, viewport e foco; capturar novamente; restaurar a folha atual. **57/57 pares de PNG byte a byte iguais e 57/57 conjuntos de estilos/dimensões/estados iguais.** Trata-se de comparação controlada com CSS anterior preservado, não de fotografias novas de uma aplicação passada. Os 38 pares de capturas históricas disponíveis foram independentemente comparados por SHA-256 e também são iguais; não foi suposta equivalência apenas a partir de `resumo.json` antigo.

Evidências: [diff das 12 linhas](evidencias-fechamento-a1-a4-ciclos-2026-10-04/conferencia-fonte-a4.json), [hashes dos pares históricos](evidencias-fechamento-a1-a4-ciclos-2026-10-04/conferencia-capturas-historicas-a4.json), [57 estados atuais e comparação](evidencias-fechamento-a1-a4-ciclos-2026-10-04/a4-confirmacao/depois.json). Cópias das folhas usadas estão junto ao adendo.

## Testes e reprodução

| Validação atual | Resultado |
| --- | --- |
| Build TypeScript + Vite | Aprovado. JS 487,76 kB / 141,41 kB gzip; CSS 61,91 kB / 12,24 kB gzip. |
| Vitest | 138/138, 26 arquivos. |
| Maven: `Issue30ErosaoIntegrationTest,CicloIntegrationTest` | 38/38, zero falhas, erros ou ignorados. |
| Playwright de Ciclos | **122/122**, 61 cenários × duas telas; 367,5 s; zero falhos, ignorados ou flaky. |
| Playwright de datas | **15/15**, cinco cenários × três fusos/larguras; 36,2 s; zero falhos, ignorados ou flaky. |
| Inspeções atuais completas | A1: 12 estados/180 ações; A2: 18 estados; A4: 57 estados; complemento ambiental: quatro estados. |

Logs: [build](evidencias-fechamento-a1-a4-ciclos-2026-10-04/build-autorizado.log), [unitários](evidencias-fechamento-a1-a4-ciclos-2026-10-04/unit-autorizado.log), [integração](evidencias-fechamento-a1-a4-ciclos-2026-10-04/backend-tests.log), [E2E Ciclos](evidencias-fechamento-a1-a4-ciclos-2026-10-04/e2e-ciclos.log), [E2E datas](evidencias-fechamento-a1-a4-ciclos-2026-10-04/e2e-datas.log).

As configurações preexistentes `.scratch/a2-ciclos-20261004/playwright.config.cjs` e `.scratch/clarify-a3-ciclos-20261004/playwright.config.cjs` foram usadas sem edição, com `--reporter=list,json`, `PLAYWRIGHT_JSON_OUTPUT_NAME` e `--output` direcionados à pasta nova. A primeira seleciona 13 arquivos de testes de Ciclos em desktop/celular; a segunda, os cinco cenários de datas nos três fusos/larguras.

Ocorrências de execução: build e Vitest falharam inicialmente com `spawn EPERM` no sandbox e passaram fora dele, sem alteração do produto. A primeira inspeção A4 parou no seletor administrativo, que encontrou nove Inventários fictícios homônimos criados por cenários independentes. A confirmação usou nomes exclusivos e completou os 57 estados. Essa ambiguidade do roteiro não foi classificada como regressão. A tentativa parcial e seu log foram preservados; não entram nos 57 estados finais.

## Defeitos, heurísticas e limites

**Defeitos novos confirmados:** nenhum; 0 P0, 0 P1, 0 P2, 0 P3 no recorte de fechamento. Não há reprodução/localização de regressão a registrar sem inventar um defeito.

**Alertas heurísticos:** o [detector Impeccable](evidencias-fechamento-a1-a4-ciclos-2026-10-04/detector.json) apontou três `side-tab` (`meuTrabalho.css:88`, `ciclos.css:92` e `:188`). São as bordas de somente leitura, conclusão e pendência documentadas em DESIGN.md, com tokens e mensagens de estado; não são defeitos confirmados. Os seis inconclusivos de axe no ícone Fechar permanecem explicitamente separados das zero violações dos atalhos.

**Saúde técnica da amostra: 16/20 — Boa.** Acessibilidade 3/4; desempenho 3/4; responsividade 3/4; tematização 3/4; integridade 4/4. A nota é contextual: a amostra não incluiu perfil de CPU/rede, outros navegadores, dispositivos físicos, leitor de tela, voz ou zoom nativo. Ela não é diretamente comparável à nota histórica, que avaliava outro estado da implementação.

**Verificações não realizadas:** todos os E2E do repositório; todas as combinações de campos/recortes; Safari/Firefox; tecnologia assistiva real; rede física lenta/offline; medição de tempo de tarefa; auditoria científica de todos os cálculos. Nenhuma dessas ausências foi convertida em aprovação global.

Para ampliar a confiança além deste fechamento, a próxima rodada útil é uma tarefa representativa com assistentes técnicos e tecnologia assistiva real. Se houver nova alteração nesses fluxos, repetir `$impeccable audit` no recorte afetado. Este adendo não autoriza nem executa melhorias adicionais.
