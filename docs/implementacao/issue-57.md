# Issue 57 — Aplicações, composições e CO₂ fóssil

13/10/2026 · Implementação local autorizada pela spec #53. Base `48334f1` (#54/#56/#58/#59), unida aos tips `ca62780` (#55) e `a23a5bc` (#62). Sem publicação externa.

## Comportamento

Citações de composição manual, teor de N da vinhaça/esterco e classificação de CO₂ fóssil foram retiradas do preenchimento e de seus consumidores. Fontes antigas permanecem armazenadas e em consulta secundária. O overview mantém teores e massas sem exigir citação. Catálogo congelado prevalece sobre backup manual, inclusive vazio ou inválido; não há override novo.

Vinhaça usa automaticamente `0.38 kg N/m³`. Seu controle de personalização separa modo, seleção e número guardado. Ajuste ativo vazio mantém pendência, zero manual continua zero, desativação/retorno ao automático conserva backup e origem antiga. Diagnóstico, preparação, overview e assinatura usam `FatoresAplicacoes`. NPK fora do catálogo, N total do esterco e densidade não recebem defaults fictícios; grupo/tipo, sazonalidade, quantidade/unidade e classificação continuam necessários. TAN não determina N total.

Migração explícita em Documento 11 e cópia preservam incompletos, fontes e estado; cliente antigo 11 não apaga controle persistido. Assinaturas excluem fontes e backups inativos. Ajuda acessível por clique/toque/teclado reutiliza `AjudaContextual`.

## Critérios do ticket

| AC #57 | Evidência própria / compartilhada |
| --- | --- |
| 1. Citações retiradas em todos os consumidores | `composicaoManualEClassificacaoSemCitacaoCalculamEOverviewConservaNutrientes`; payload omite fonte; Amônia, nitrogênio, CO₂ e hunk NPK/metais #59 |
| 2. Automático e substituições permitidas | `catalogoPrevaleceSobreBackupManualIncompletoOuInvalidoEmTodosConsumidores`; UI sem editor NPK catalogado; dados necessários fora do catálogo |
| 3. Padrão, zero e TAN/N total | `novaVinhacaSemBlocoUsaPadraoENaoExigeEscolhaOuRedigitacao`, `vinhacaAutomaticaIgnoraBackupEManualZeroNaoRetornaAoPadrao`, `tanNaoDeduzNitrogenioTotalEDadoManualSemCitacaoPreservaMassa` |
| 4. Dados agrícolas reais | `RequisitosCalculo/Nitrogenio`, classificação sem fonte fóssil explícita, oráculo líquido por densidade e ausência de N total sem inferência |
| 5. Resumo, preparação e resultado | Overview conserva N=45% e N manual zero; snapshots públicos preservam massa/N dos exemplos; assinatura usa a mesma decisão de vinhaça/classificação |
| 6. Modo, seleção, retenção e atualidade | `backupsInativosEFontesNaoInvalidamESelecaoEfetivaAfetaSomenteConsumidores`, `insumoClassificadoSemFonteFossilNaoInvalidaCo2AoMudarComposicaoOuDose`, `grafiaDecimalEquivalenteDeDoseComposicaoEDensidadeMantemResultadosAtuais` |
| 7. Identidade/territorialidade/unidades | `Issue28Co2FossilIntegrationTest`, `TerritorialidadeCicloIntegrationTest`, normalizador público e `FertilizantesIntegrationTest`; recorte falho não publica soma parcial |
| 8. Migração, cópia e ajuda | `migracaoIdempotenteCopiaECliente11PreservamAjusteIncompletoEFontesHistoricas`, `migracaoPreservaDeselecaoExplicitaSemMarcador`; cópia tem nova identidade, mesmo modo/backups/fontes e nenhum resultado; padrão AjudaContextual |
| 9. Percurso observável | Onze testes próprios HTTP/H2; 54 percursos únicos aprovados em Chrome, em três larguras, cobrindo aplicações, Amônia, CO₂, nitrogênio, composições territoriais, NPK/metais e correção guiada |

Oráculos independentes dos cenários existentes: Ureia catalogada/manual, 100 kg/ha em 2 ha → **146.666667 kg CO₂** e **8.910000 kg NH₃/ha** com pH regional/clima quente. Vinhaça 120 m³/ha → **16.611429 kg NH₃/ha**, **45.600000 kg N/ha** no padrão; teor manual zero → **zero**. Esterco de 1 t/ha com N total 5.2% → **52.000000 kg N/ha**; não vem do TAN. Calcário não dolomítico de 1000 kg → **440.000000 kg CO₂**. O caso de navegador soma duas aplicações de Ureia de 200 kg e esse calcário → **733.333333 kg CO₂**. Literais vêm dos motores/MDs e cenários anteriores, não do resolvedor para formar a expectativa.

## Verificação e limites

Evidências em `.scratch/simplificacao-execucao/57/` do checkout principal. HTTP/H2 descartável, sem PostgreSQL de desenvolvimento; isso não certifica PostgreSQL nativo.

- Ciclos red/green públicos: citações, backup catalogado inválido, padrão/manual zero, assinatura inativa, fonte omitida no payload, classificação agrícola, consumidor sem fonte fóssil e canonicidade/deseleção. Logs `red-*.log` e respectivos `green-*`, `backend-focal.log`/`package-final.log` registram as falhas corretas e confirmações.
- Primeira rodada focal: **56 testes**, 55 passaram; um antigo esperava escolha de origem da vinhaça. A confirmação do único teste ajustado passou (`green-compatibilidade.log`), mantendo a pendência sazonal.
- União com o tip `ca62780` (#55): `uniao-backend.log`, **120 testes**, zero falhas/erros/skips. O comando não incluiu a classe própria #55, conferida separadamente no package seguinte. Conflitos de migração/listagem foram unidos mantendo os dois contratos; não foi descartado o controle #55.
- `package-final.log`: **29 testes** (12 CO₂ histórico/recortes, 8 próprios #55, 9 próprios #57), empacotamento verde. Após os dois red adicionais de números equivalentes/deseleção, `green-canonicidade-migracao-package.log`: **11 próprios #57**, zero falhas/erros/skips e empacotamento verde.
- União com `a23a5bc` (#62), em `0f85e75`: `uniao-62-package.log`, **17 testes** (11 próprios #57 e 6 próprios #62), zero falhas/erros/skips e empacotamento verde. Controles e assinaturas de solo/nitrogênio, produção, erosão, metais e operações foram preservados.
- `uniao-vitest.log`: **141 testes/28 arquivos** verdes. `frontend-resultados.log`: **24 testes/4 arquivos** pertinentes verdes após retirar a cobrança visual no resultado. Builds TypeScript/Vite verdes; permanece o aviso do bundle maior que 500 kB. Detectores dos alvos da aplicação e do resultado retornaram `[]`.
- Após o ajuste do contrato nullable e do helper de origem: `batch-vitest.log`, **14 testes/3 arquivos** pertinentes verdes; `batch-build.log`, TypeScript/Vite verde.
- Maven test/package e starter de E2E são sequenciais no target deste worktree.

Chrome real em **1440×1000, 768×1024 e 390×844**: **54 percursos únicos aprovados**, com 24 verdes preservados e 30 confirmações finais. A primeira rodada completou 40 casos (24 verdes/16 falhos), teve um interrompido e 13 não iniciados. Foi interrompida ao confirmar a falha comum, sem repetir os casos já verdes. `browser-diagnostico.json`, `playwright-primeira.log` e `browser-primeira/` conservam essa evidência.

O trace de `browser-primeira/carbono-ciclo-calcula-pela-fdb8d-mite-LUC-zero-sem-metadados-desktop/trace.zip` registra o pageError real `Cannot read properties of null (reading 'startsWith')` em `nomeOrigemAmbiental`. A prévia HTTP retornava 200 com origem `LUC_BRLUC`, taxa zero e `fonte: null`. O helper compartilhado agora admite null, conserva a origem efetiva e continua lendo referências históricas em consulta secundária; o tipo cliente também admite null. Não foi criada bibliografia substituta. O batch incluiu ainda abertura dos detalhes das entradas nos testes novos e retirada de uma expectativa obsoleta de fonte inventada no teste de N total.

Somente falhos/interrompido/não iniciados foram confirmados: `playwright-focal-14.log` e `browser-focal-14/`, **14/14 desktop/tablet**; `playwright-focal-16-celular.log` e `browser-focal-16-celular/`, **16/16 celular**. Os casos próprios conferem ausência de inputs de citação, catálogo sem override, padrão/seleção vazia/manual zero, backup/reabertura, migração, ajuda por toque/teclado/Escape e sem mutação, foco da orientação, conclusão e prévia. A confirmação da prévia sem citação inclui o caso que recebeu fonte null. Capturas de formulário, ajuda e resultado foram inspecionadas nas três larguras: identidade visual preservada, campos empilhados no celular e sem overflow horizontal no percurso próprio. Resultado CO₂ **733.333333 kg**, origem histórica consultável e nenhum pageError nos casos próprios.

Starter encerrado e lease liberada: `portas-final.txt` registra **0 listeners** em 18081/15173, consultados com `Get-NetTCPConnection -ErrorAction Stop`. `browser-final.json` consolida contagens e caminhos. `Frontend/node_modules` é junction para o checkout principal; na limpeza remover somente o vínculo. O relatório transversal da coordenação foi preservado. Validação focal das famílias integradas não substitui a rodada transversal #66.
