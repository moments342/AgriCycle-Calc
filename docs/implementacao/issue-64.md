# Issue #64 — Cálculos anteriores sem citação

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/64. Base limpa confirmada: `8fc0de18f4f16dbaca3b2a5ca7e8ddd0e0d50b2e`; branch `codex/simplificacao-64`. Integração `200587585da10252026d441f0d7d210e337a79a5` incorporada antes do navegador e tip final `5193b546237a47c1e66277e9d76cb420902044ff` (#65) incorporado sem conflito antes da entrega, preservando #54–#65 e o relatório transversal. Seams autorizadas: HTTP público com H2 descartável e Chrome real nas três larguras da spec.

## Comportamento entregue

`CalculosAnterioresService.Contexto.fonte` continua aceito como metadado opcional, sem `@NotBlank`. O editor e a orientação não solicitam a citação nem um texto substituto. Área e produção positivas, cultura, período, motivo, tipos, autoria, confirmação das aplicações de Amônia, versão esperada e chave idempotente mantêm seus contratos. Fontes antigas permanecem no histórico original, consultáveis em detalhe secundário.

Ajuda `?` reutiliza `AjudaContextual`, com nomes contextuais, Enter, Escape, retorno de foco e toque. Contexto avulso, massas de CO₂, composição/aplicações e padrão da vinhaça ficam em ajuda recolhida. Unidades, ausência confirmada, confirmação de listas, dados necessários e erros permanecem visíveis. A consulta administrativa oferece a mesma ajuda sem oferecer execução agrícola.

Somente o teor N da vinhaça tem substituição de referência neste percurso. `entrada.versaoPersonalizacao: 1` transporta `vinhacas[].personalizacao: { ativo, campos, camposConvertidos }`, com `nitrogenioTotalKgNM3` guardado separadamente. Sem modo/seleção ativos, o motor usa o padrão existente `0.38 kg N/m³`. Desativar guarda o número e a seleção; reativar recupera ambos. Apagar um ajuste selecionado mantém pendência; **Voltar ao automático** deseleciona sem apagar o backup. Zero selecionado usa zero.

Clima e pH não têm referência regional avulsa e continuam acessíveis; fertilizantes minerais os exigem. Composição não catalogada, densidade nas unidades aplicáveis e fator sazonal dos dejetos continuam dados agrícolas necessários. Não há controle fictício para desligá-los. CO₂ mantém as cinco massas totais e suas classificações; nenhuma constante interna passa a ser editável.

## Compatibilidade, cópia e assinatura

A leitura não migra nem reescreve registros. **Preparar nova execução** retoma entradas somente do mesmo registro/tipo e deixa o novo contexto territorial/temporal vazio para confirmação. O comando explícito cria uma nova linha histórica; a conversão de um ajuste legado ocorre apenas nessa nova execução. Teor legado preenchido, inclusive zero, conserva seleção ativa; um campo sem ajuste não cria seleção. Registros e resultados anteriores conservam seu conteúdo integral na resposta pública.

A nova entrada guarda modo/seleção/backup, e `entradaEfetiva` registra a preparação realmente enviada ao motor. `assinaturaEfetiva` (`avulso-vinhaca-v1`, com versão do motor) projeta o teor consumido por aplicação, unidade e origem. Usa o valor registrado na memória do motor, sem duplicar fórmula/default. Exclui citação, modo sem efeito e backup inativo. Não cria grafo, atualidade de Inventário nem recálculo automático; execuções avulsas continuam imutáveis e separadas. A idempotência mantém a comparação do comando inteiro: reutilizar uma chave com outro conteúdo continua conflito mesmo que o teor efetivo seja igual.

Após controle persistido, omitir a versão ou o controle de uma aplicação existente recebe `409`, inclusive com a versão atual no restante do comando. A cópia da entrada devolvida pela própria API preserva escolhas e aceita o marcador `1` numérico ou textual, pois os números internos do histórico são devolvidos como texto. Repetir o comando idêntico não duplica a execução. Fontes opcionais recebidas por clientes anteriores seguem preservadas, sem bibliografia fabricada.

## Critérios do ticket e evidência própria

| Critério | HTTP/H2 público | Navegador real |
| --- | --- | --- |
| 1. Retirar fonte e manter dados reais | `executaCo2SemCitacaoMantendoOriginalAutoriaEIdempotencia`; `dadosSemReferenciaContinuamObrigatoriosSemInferirContextoDeFazenda` | CO₂ e Amônia sem input de fonte; área/produção/cultura/datas/motivo; massa vazia bloqueada |
| 2. Orientação sem citação; histórico preservado | Orientação sem fonte; cópia explícita conserva `Caderno histórico preservado` e o original | Fonte antiga somente em **Referência histórica**, consultável e reaberta pelo Administrador |
| 3. Ajuda/catalogação disponível sem contexto inferido | Consulta repetida mantém detalhe; clima/pH ausentes são rejeitados no mineral | Ajuda de contexto/aplicações/vinhaça, recolhida por padrão; contexto novo vazio |
| 4. Personalização limitada às substituições suportadas | Vinhaça desligada usa padrão com backup; ajuste vazio/zero e assinatura efetiva; dados sem referência continuam exigidos | Um controle por aplicação de vinhaça; seleção/backup sobrevivem à recarga; pH visível; retorno ao automático |
| 5. Tipos, fórmulas, zero e confirmação | Amônia `8.910000`, vinhaça `16.611429`/zero e CO₂ `440`/`22`/`11`; LUC/Operações/PestLCI recusados para execução | Confirmação de Amônia; zero efetivo; consulta LUC/PestLCI sem ação de execução |
| 6. Histórico avulso/autoria/versão/idempotência | Autor da sessão, original `44 kg/ha` intacto; prévia/Ciclos/Revisão de Inventário invariantes e ausência de oficial mantida | Resultado avulso explicitamente separado; resultado anterior conservado; recarga e repetição sem duplicata |
| 7. Executar sem fonte, preservar anterior e rejeitar obrigatório | Novos CO₂/Amônia sem fonte, dados insuficientes `400`, repetição idêntica sem duplicata | Execuções reais; massa vazia/ajuste ativo vazio bloqueados; resultado histórico original intacto |
| 8. Readonly, isolamento, conflitos e ajuda | Admin lê/recebe `403` ao executar; outro AT recebe `404`; versão/chave/tipo conflitantes `409` sem efeito parcial | Consulta admin sem editor, outro AT `404`, conflito explícito com formulário preservado, Enter/Escape/foco e toque real no celular |

## Validação executada

- Red/green 01: sem fonte, `400 → 200`, com oráculo de calcário e original preservado.
- Red/green 02: controle de vinhaça, contrato desconhecido `400 → 200` usando referência com backup guardado.
- Red/green 03: Chrome desktop detecta o input de fonte antigo; após a implementação, **5/5 desktop verdes**.
- Red/green 04: assinatura efetiva ausente → presente; lote final **15/15** (9 próprios e 6 Cálculos anteriores), sem falhas/erros/pulados.
- Red/green 05: copiar a entrada convertida lida da API, `400 → 200`; **1/1** focal e `package` verdes. Esta borda amplia o mesmo teste de cópia/legado; não é um décimo teste. A assinatura é o nono caso próprio.
- **31 testes backend pertinentes distintos verdes**, em rodadas: 9 próprios HTTP/H2, 6 Cálculos anteriores, 12 motor Amônia, 3 motor CO₂ e 1 integração de fertilizantes. A primeira rodada focal de 27 teve um fixture de Operações com campos incorretos; o fixture público foi corrigido e a única falha rerodada verde junto aos 3 oráculos CO₂. Nenhum teste foi removido. Os counts não somam reruns como cobertura nova.
- `mvn package` final executou o teste focal de cópia (1/1) e empacotou; o `package -DskipTests` anterior também empacotou, e não foi contado como teste.
- Vitest da união #63/#64: **141/141**, 28 arquivos; frontend build final verde. Vite mantém aviso de chunk acima de 500 kB.
- Chrome real: **15/15 percursos únicos**, 5 desktop (1440 × 1000) e 10 tablet/celular (768 × 1024, 390 × 844), sem falhas. A rodada desktop verde foi preservada; a rodada seguinte executou somente as larguras restantes. Inclui teclado, Escape/foco, toque real no contexto celular da consulta administrativa, recarga, seleção, estado incompleto, falha de rede, conflito, admin e isolamento.
- Detector Impeccable: `[]`; capturas de edição, pendência e consulta histórica inspecionadas em desktop/tablet/celular, sem rolagem horizontal global nos percursos executados.
- União final com #65: **1/1 HTTP** de isolamento do Inventário (já contado nos nove próprios), `package` backend, **141/141 Vitest** e build frontend verdes. O merge alterou preparação/consulta da entrega, sem tocar o serviço/editor avulso; não houve conflito ou repetição dos 15 browsers verdes.

Evidências próprias no checkout principal: `.scratch/simplificacao-execucao/64/`, com logs red/green, Maven, Vitest, builds, detector, traces red e capturas. `Frontend/node_modules` é uma junction para as dependências do checkout principal; foi criada sem alterar essas dependências e permanece registrada para a coordenação.

O `Acesso negado` inicial do Maven foi resolvido interrompendo somente sua sessão e repetindo o comando exato com execução escalada autorizada. Durante starter/navegador não houve Maven concorrente no target64. A lease foi devolvida temporariamente após desktop e liberada ao final de tablet/celular, com zero listeners 18081/15173 confirmado por `Get-NetTCPConnection -State Listen -ErrorAction Stop` em execução escalada. Evidência final: `64/lease-liberada-final.txt`.

## Limites

H2 descartável não certifica PostgreSQL nativo. O isolamento do Inventário foi verificado com prévia e Revisão existentes sem resultado oficial, comprovando que a execução avulsa não cria oficial ou Ciclo; os resultados históricos originais do legado foram comparados integralmente. Este recorte não certifica o motor PestLCI legado nem oferece novas execuções LUC/Operações/PestLCI. Não altera fórmulas, catálogos, exportação PDF/ICV, infraestrutura, histórico oficial ou permissões. Sem push, PR, fechamento, deploy ou limpeza de worktree.
