# Taxa externa LUC sem citação obrigatória — #60

Implementação local de [#60](https://github.com/moments342/AgriCycle-Calc/issues/60), conforme a [spec aprovada](../specs/simplificacao-preenchimento-fatores-personalizados.md). A taxa continua sendo uma entrada externa necessária, sem catálogo/default ou controle fictício de personalização.

## Contrato entregue

`fonteLuc` deixa de ser editor, pendência e requisito de preparação/motor. O contrato aceita sua ausência e conserva o campo somente como metadado histórico, inclusive nos documentos, adaptações e resultados antigos. A interface oferece consulta secundária quando existe referência anterior. Novas entradas registram origem `MANUAL`; não recebem bibliografia substituta.

`DadosLucBrlucCiclo` concentra a decisão da taxa para requisitos, adaptação e assinatura. Zero explícito dispensa período, produto e geografia. Taxa positiva exige esses três dados; taxa ausente, negativa, precisão incompatível e unidade inválida continuam insuficientes ou rejeitadas conforme a fronteira anterior. Permanecem o limite de 18 dígitos inteiros, até seis casas e a escala declarada. A unidade é t CO₂/ha/ano; área e produção pertencem ao mesmo Ciclo. A base é anual integral e não recebe rateio pela duração do Ciclo.

Novas execuções usam `ciclo-luc-brluc-v2`; fórmula e motor `luc-brluc-v1` são preservados. O contrato legado do motor compartilhado conserva sua semântica anterior de taxa nula, sem transportar essa exceção ao Ciclo: o adaptador exige taxa explícita. A compatibilização do intake compartilhado não habilita LUC avulso em Cálculos anteriores, que mantém somente as novas execuções já autorizadas de Amônia/CO₂.

A assinatura contém taxa normalizada, unidade/base, origem e os metadados realmente exigidos. Exclui citação descritiva e grafias equivalentes de taxa/área/produção. Normaliza uma cópia da projeção, preservando o documento consultado. Metadados dispensados para zero não são entradas efetivas. Mudar taxa efetiva invalida LUC sem reescrever Snapshots; mudar apenas fonte mantém atualidade. Não foi criado schema, marcador ou controle novo: Documento 11/contexto 2, migração explícita e cópia continuam preservando as famílias já entregues.

O formulário mantém taxa/unidade e base anual visíveis. Período/produto/geografia mostram a ação necessária para taxa positiva e recebem foco ao navegar da pendência. A ajuda `?` responde a clique, toque, Enter/Espaço e Escape, retorna foco e permanece disponível em somente leitura, fora do fieldset dos dados editáveis.

## Critérios e evidências

| Critério do ticket | Evidência pública |
| --- | --- |
| 1. Remover citação em todos os consumidores | `Issue60LucIntegrationTest.taxaPositivaSemCitacao…`; requisitos sem `FONTE_LUC`; motor compartilhado sem citação; frontend sem editor |
| 2. Taxa externa necessária sem default | Mesmo teste e ausência preservada em `Issue28LucBrlucIntegrationTest`; formulário sempre visível |
| 3. Zero, metadados, unidade/base e limites | Suíte #28 conserva zero, três metadados reais, unidades e valores inválidos; somente a citação saiu da parametrização |
| 4. Fontes históricas/origem/atualidade | Teste de grafia/citação equivalente e invalidade efetiva; migração e cópia preservam referência antiga |
| 5. Resumo, diagnóstico e ajuda/foco | `luc-simplificado`, `requisitos-carbono`, `carbono-ciclo`; resumo sem “Fonte pendente” |
| 6. Documentos e Snapshots anteriores | Migração repetida no schema 11, cópia corretiva, oficial/histórico imutáveis e cópia sem resultados; API Administrador somente leitura |
| 7. HTTP/navegador/oráculos/permissões | Cenários sem citação, zero, metadados reais faltantes, precisão/unidade inválidas; nova execução LUC recusada em Cálculos anteriores |

Oráculos literais independentes: taxa `1.25`, área `2 ha`, produção `6 t`, Ciclo de seis meses → `2500 kg CO₂/ano`, `416.666667 kg CO₂/t`; taxa `1.25`, área `3 ha`, produção `0.000001 t` → `3750 kg CO₂/ano`, `3750000000 kg CO₂/t`. Zero não substitui dado ausente. Não houve alteração de fórmulas nem arredondamento prévio da produtividade.

## Validação executada

- Red HTTP: taxa válida sem citação retornou requisitos pendentes; green corrigiu os três bloqueios. Segundo red: citação/grafia equivalente desatualizava LUC; green preservou atualidade.
- Red do componente público existente: ainda aparecia o editor de fonte; green removeu o input e disponibilizou ajuda.
- Frontend: **141 testes em 28 arquivos verdes**; `npm run build` verde. Detector Impeccable executado sobre as três superfícies editadas: lista vazia de alertas. O build mantém o aviso existente de chunk acima de 500 kB.
- Backend: **41 testes verdes**, sem falhas/erros/skips, em `Issue60LucIntegrationTest` (6), `Issue28LucBrlucIntegrationTest` (13), `RequisitosCarbonoIntegrationTest` (12), `MotorLucBrlucTest` (4) e `CalculosAnterioresIntegrationTest` (6). `mvn … package` verde na mesma rodada, em H2 descartável.
- União com #57 (`9d6a9e3`, depois incremento documental `0c63ea3`): **29 testes HTTP/H2 verdes** — #60 (6), #57 (11), requisitos de carbono (12) — e package verde. Frontend pós-união: **141/141 e build verdes**. O tratamento compartilhado de fonte histórica `null` da prévia veio da #57 e foi preservado.
- Chrome real: **24/24 percursos verdes** em 1440×1000, 768×1024 e 390×844: `luc-simplificado` (6), `carbono-ciclo` (9) e `requisitos-carbono` (9). Cobrem vazio/negativo/precisão inválida salváveis, dados reais faltantes com foco, taxa válida sem citação até 2500 kg/ano, zero, clique/toque/teclado/Escape/foco, recarga e consulta Administrador sem mutação. Todos os cenários pertinentes verificam ausência de rolagem horizontal global. Capturas existentes de formulário nas três larguras, ajuda readonly mobile e resultado desktop foram inspecionadas em uma rodada; nenhum ajuste adicional foi necessário.
- Starter encerrado ao final do Playwright; verificação escalada de listeners com `ErrorAction Stop` confirmou **0** nas portas 18081/15173 ao liberar a lease.

Logs e capturas: `.scratch/simplificacao-execucao/60/` no checkout principal. Maven e starter E2E são sequenciais no mesmo target. Dependências frontend usam junction para o `node_modules` principal; a limpeza futura deve remover somente o vínculo.

## Limites

HTTP usa H2 descartável; não certifica PostgreSQL nativo. A fatia entrega o grupo LUC e compatibiliza contratos compartilhados, sem afirmar cobertura das demais famílias da spec, exportação ou publicação. O histórico legado preserva sua interpretação e não é reescrito por consulta, migração ou ajuda.
