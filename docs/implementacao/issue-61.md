# Issue 61 — Ocorrência de queima sem citação

O percurso registra a ocorrência agrícola uma única vez, sem campo ou exigência de citação. A área efetivamente queimada, a massa seca em kg/ha, o tipo de resíduo e a categoria continuam explícitos. A categoria e o tipo selecionam somente as referências já existentes; não foi criado controle para editar fatores de queima.

`DocumentoAgricola` e `RequisitosQueimaCiclo` deixam de bloquear por fonte ausente. Fontes anteriores continuam no documento, na adaptação congelada e em consulta secundária. A leitura compartilhada de área em `DadosNitrogenioCiclo` conserva a declaração explícita de Não ocorreu e rejeita área zero de uma ocorrência Informada também no diagnóstico de nitrato. N₂O conserva o fornecedor nitrato e o grafo existente, sem acrescentar dependências entre motores.

`AtualidadeResultados` projeta a mesma ocorrência, com identidades e recortes, retirando apenas a citação. Massa seca e categoria pertencem à assinatura de biomassa; área e tipo pertencem também às assinaturas de nitrato e N₂O. Alterar fonte mantém esses resultados atuais; alterar massa/categoria não invalida os motores de nitrogênio; alterar área invalida os consumidores existentes. Amônia e NO₂ independentes continuam atuais quando só a ocorrência muda.

Ajuda de registro, área, massa, referências, consulta e bases do diagnóstico usa o componente `AjudaContextual` existente. Unidades, erros, situações e alertas de cobertura continuam visíveis. Fontes históricas são consulta, sem editor. A consulta de Documento concluído oferece ajuda fora dos controles agrícolas desabilitados.

## Critérios e evidência

| Critério do ticket | Evidência observável |
| --- | --- |
| 1. Retirar citação da cadeia inteira | HTTP aceita e conclui ocorrência sem fonte; diagnóstico não tem `FONTE_QUEIMA`; UI sem input de citação. |
| 2. Referências automáticas da categoria | Mesmos oráculos de massa/gases; tipo e categoria permanecem dados necessários; nenhuma constante editável nova. |
| 3. Ocorrência e identidade | Adaptações de biomassa/nitrato/N₂O conservam os IDs e Talhões do registro salvo; ausência não vira Não ocorreu. |
| 4. Dados sem referência e zeros | Área/massa zero continuam inválidas; vazio/inválido/precisão/limites continuam diagnosticados; CO₂ biogênico zero permanece resultado do método. |
| 5. Consumidores/atualidade coerentes | HTTP testa citação, massa, categoria e área separadamente, conservando histórico e consumidores independentes. |
| 6. Histórico, bases e soma completa | Migração antiga zero qualificado, cópia corretiva, IDs/recortes, NOx/NO₂ e N₂O anual mantidos; recorte inválido impede conclusão e não cria lote/subtotal. |
| 7. Ajuda acessível | Chrome em três larguras: clique, toque, Enter, Escape e retorno de foco; unidades/erros/avisos fora da ajuda. |
| 8. HTTP e navegador | Consolidado sem Talhões, consolidado com Talhões, distribuído e Não ocorreu; salvar, retomar, diagnosticar, corrigir, concluir e consultar resultado. |

## Compatibilidade

A remoção textual não exige controle de personalização nem marcador novo: Documento 11 e contexto 2 permanecem. A migração e a cópia continuam utilizando o comando existente; a ocorrência canônica conserva seus campos/fontes/identidades sem transformação numérica. O teste de migração em Documento 11 conserva os controles de pH, produção e nitrogênio desligados e incompletos; a cópia conserva todo o Documento migrado e contexto congelado, sem copiar resultados.

A conversão histórica de área zero para Não ocorreu continua qualificada por fonte antiga registrada, exclusivamente na migração do schema anterior. Zero legado sem essa qualificação continua Informado e pendente. Isso não cria uma inferência para novos documentos. Consulta da Revisão oficial histórica não migra nem reinterpreta seu Documento; comando de migração no oficial recebe conflito.

## Oráculos independentes preservados

Os literais reutilizam `Issue29QueimaAcceptanceIntegrationTest`, os testes do motor e ADRs 0024/0026/0030: 400 kg queimados produzem CO 36.8 kg, CH₄ 1.08 kg, N₂O 0.028 kg, NOx 1 kg e CO₂ biogênico 0 kg. O cenário distribuído de dois recortes conserva nitrato técnico 304.103986 kg/ano e N₂O 5.367598 kg; esses valores incluem o arredondamento por recorte já estabelecido. A reconciliação mantém NOx expresso como NO₂ em 7.020399 kg e N₂O anual composto em 5.395598 kg. Expectativas não são produzidas pelo resolvedor.

## Validação executada

- Maven amplo: 557 testes executados, 556 verdes e uma falha no literal legado de versão de operações (`v2` esperado versus `v3` integrado pelo #62); zero erros/skips. Foi corrigida somente essa expectativa de proveniência. O full não foi repetido nem declarado integralmente verde.
- Maven focal final: **41/41 verdes**, zero falhas/erros/skips (`Issue29QueimaAcceptanceIntegrationTest` 35, `RequisitosQueimaIntegrationTest` 5, caso de proveniência de `CorrecaoCicloIntegrationTest` 1). Inclui zero numérico em área e massa, fontes opcionais, atualidade, consumidores, compatibilidade e oráculos independentes.
- Package com `-DskipTests`: verde, executado depois dos testes, sem sobrepor starter/backend ao target.
- Frontend: **141/141 testes**, em 28 arquivos; TypeScript/Vite verde. A advertência existente de chunk maior que 500 kB continua registrada.
- Impeccable: detector dos dois componentes alterados retornou `[]`.
- Chrome: rodada dos seis percursos nos três tamanhos preparada e aguardando lease; resultado será registrado ao terminar.

Logs e capturas ficam em `.scratch/simplificacao-execucao/61/` do checkout principal. Integrações mutáveis usam H2 descartável em modo PostgreSQL; isso não certifica PostgreSQL nativo. Não houve alteração de fórmulas, referências, motores, permissões, grafo ou critérios de publicação. Sem push, fechamento ou deploy nesta entrega local.
