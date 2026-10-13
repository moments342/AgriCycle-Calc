# Issue #58 — erosão e fósforo automáticos e personalizados

Implementação local de 13/10/2026 da [issue #58](https://github.com/moments342/AgriCycle-Calc/issues/58), no recorte da [spec aprovada](../specs/simplificacao-preenchimento-fatores-personalizados.md). A fatia resolve também os fatores de erosão consumidos por metais; não modifica os teores analíticos de #59.

## Contrato entregue

Erosão sem bloco usa K, LS, C1, C2 e R congelados na Revisão e conservação `0.5`. Fósforo usa os padrões `0.00055`, `1.86` e `0.2`; transporte/acumulação dos metais conserva `1.86` e `0.2`. A medição ativa tem prioridade, inclusive zero; fatores de estimativa não consumidos não produzem pendências. Não há confirmação regional nova nem medição inventada.

Em `erosao.consolidada` ou `erosao.recortes[].dados`, o controle `personalizacao: {ativo, campos, camposConvertidos}` guarda o modo/seleção separadamente das medidas. Todos os doze campos são convertidos na família de erosão. Ativar sem seleção conserva referências; desativar conserva seleção, números, unidades e origens. Apagar número ativo mantém pendência, e Voltar ao automático deseleciona só aquele campo. Ajustes inativos não bloqueiam nem entram na execução/assinatura.

`camposNecessarios` distingue entrada explicitamente informada sem referência de um backup inativo. O marcador não liga a personalização nem altera sua seleção. O resolvedor só o consome quando a referência regional está ausente/inválida, com origem `DADO_NECESSARIO`. Sem marcador, um número guardado/desligado continua fora do uso. Recuperada uma referência válida, a resolução automática a utiliza novamente e conserva o registro necessário. A medição não é inventada como dado necessário.

`FatoresErosao` decide por campo e é consumido pelo diagnóstico, pela preparação de ambos os motores e pela assinatura efetiva. As assinaturas incluem somente campos consumidos: medição/estimativa afetam ambos; teor/enriquecimento/fração de fósforo afetam só fósforo; acumulação/erosão de metais afetam só metais. Fonte histórica e backups ficam fora delas. Não há dependência de motor Fósforo → Metais.

A orientação geral de resultados passou a seguir a assinatura também em Ciclo reaberto, conforme o contrato 17 e AC15. `ATUAL` significa que os dados usados continuam atuais; não torna rascunho elegível na prévia. A prévia continua excluindo rascunhos, a cópia não recebe resultados atuais, e oficiais permanecem congelados. A mudança comum foi alinhada com #56.

## Compatibilidade, histórico e interface

O comando público de migração compara o Documento migrado e o atual, sem retornar cedo por schema 11. A conversão de erosão é explícita, incremental por `camposConvertidos` e idempotente; não toca o pH já convertido. Medidas válidas/vazias e campos nulos iniciados ficam selecionados; objeto vazio iniciado vira medição selecionada pendente. Fonte histórica sozinha não cria ajuste. A cópia corretiva migra o rascunho conservando o original oficial e os catálogos. O adaptador passou a `ciclo-erosao-v3`, sem alterar fórmulas, fatores, bases ou arredondamentos.

Um PUT de cliente anterior, mesmo schema 11, que omite controles já persistidos recebe conflito antes de alterar o Documento. Permissões, versões esperadas, autoria, recibos idempotentes e registros anteriores permanecem nos comandos existentes. A ação Atualizar documento fica disponível para famílias ainda não convertidas no schema 11; consultar a lista/ajuda não migra.

Os inputs de citação de medição/fatores foram retirados. Registros históricos e confirmação anterior ficam em consulta secundária. O controle e a seleção são persistentes; a seleção do parâmetro em edição continua sendo somente apresentação. Ajuda `?` usa clique/toque/teclado, Escape e retorno de foco. Campos sem referência, unidades, erros e avisos de ação continuam visíveis, com destino territorial próprio.

## Evidência de aceite do recorte

| Critérios | Evidências pertinentes |
| --- | --- |
| AC01–05: sem citação, origem preservada, referências automáticas | HTTP `Issue58ErosaoIntegrationTest`, `Issue30ErosaoIntegrationTest`; browser `erosao-personalizada`, `erosao-ciclo`; literais regionais `246.886241 kg solo/ha/ano`, `0.050513 kg P/ha/ano` |
| AC06–12: dado necessário, controle parcial, backups e retomada | HTTP ausência/`abc`/negativo regional, backup desligado, modos/seleção; browser dado necessário, medição zero, apagar/retornar/desativar/recarga; `preenchimento-numerico` |
| AC13–16: zero, mesma decisão, atualidade e leitura pura | Medição zero sem citação dispensa K vazio; diagnóstico/adaptação/resumo comuns; HTTP assinatura dos dois consumidores e campos exclusivos; consultas sem Lote/Snapshot |
| AC17–19: migração, cópia e histórico | Migração explícita no schema 11; reexecução idempotente; pH inativo e fonte preservados; `Issue37RevisoesIntegrationTest`, `CorrecaoCicloIntegrationTest` e browser da ação Atualizar documento |
| AC20–22: ajuda, orientação, território e resultados | Browser em 1440×1000, 768×1024 e 390×844, `hasTouch`, tap/Enter/Escape/foco; `requisitos-fosforo-metais`; oráculos de fósforo e seis metais bibliográficos nas suítes existentes |
| AC24: falhas independentes e ausência de subtotal | Ajuste exclusivo de fósforo inválido mantém metais suficiente; recorte inválido não publica subtotal; saldo negativo de metais não é compensado por outro recorte; contribuição independente preservada |

As regras de acesso/conflito também são verificadas no HTTP, embora AC23 não seja listado como critério próprio desta issue. A cobertura global, outras famílias e superfícies pertencem à integração #66.

A primeira regressão completa revelou nove expectativas anteriores que pressupunham a inexistência de fósforo sem bloco manual. Conclusão, nitrogênio, operações, resíduos e prévia foram ajustados para observar seus próprios consumidores e preservar a contribuição independente de fósforo automático. Os erros/dependências dos outros motores continuam pendentes/errados e não recebem Snapshot/contribuição fictícia. A prova de ausência de contribuição usa medição ativa incompleta, e os exemplos de zero calculado conservam contribuição numérica real; ausência não é tratada como zero. A repetição completa e as contagens finais ficam no índice de evidências.

A união com #56 preserva os controles e dados necessários distintos das duas famílias. O comando de migração no Documento 11 converte produção e erosão na mesma gravação, preservando pH, fontes e valores; a repetição não cria outra versão. As duas expectativas de cópia foram ampliadas para verificar os novos marcadores explicitamente e comparar todos os demais dados com o original; o oficial permanece idêntico e a cópia continua sem resultados atuais. A validação HTTP pertinente cobriu cinco suítes e 56 casos distintos, além de 141 casos de frontend e build. A rodada browser da união e seus resultados constam no índice local.

As contagens finais, comandos e caminhos dos logs/capturas estão no índice local `.scratch/simplificacao-execucao/58/README.md`, fora do worktree. H2 não certifica PostgreSQL nativo. A fixture browser de referência ausente intercepta apenas GET de apresentação; comandos e observação de persistência usam HTTP real, e ausência/invalidez autoritativas são exercitadas por fixtures H2 observadas via HTTP. Não houve push, PR, fechamento de issue, Trello ou deploy.
