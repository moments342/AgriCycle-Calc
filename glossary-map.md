# AgriCycle — mapa do glossário

O [glossário](glossary.md) reúne as definições de domínio. Este mapa indica onde cada grupo de conceitos se aplica, como os grupos se relacionam e quais documentos e trechos da aplicação sustentam sua interpretação.

Levantamento inicial em **10/10/2026**, com regras de preenchimento atualizadas por leitura do código e dos relatos #54–#65 integrados em **13/10/2026**, base `f381edf7b9d938050db23c55a915548dc4a5664e`. A verificação transversal pertence ao #66; este mapa não representa nova validação dos cálculos nem comprovação de implantação.

## Organização do vocabulário

As divisões abaixo são contextos de leitura do domínio, não uma proposta de novos serviços ou módulos. Suas definições ficam em seções do mesmo `glossary.md`; não há glossários separados por pasta.

| Contexto | Conceitos principais | Fontes e pontos de entrada atuais |
| --- | --- | --- |
| [Organização e responsabilidade](glossary.md#organização-e-responsabilidade) | AT, Administrador, Produtor, Projeto, Fazenda, Inventário, Revisão e arquivamento | [Contrato persistente](docs/specs/contrato-persistente-issue-14.md), [responsabilidade do AT](docs/adr/0014-assistente-tecnico-edita-todas-as-fazendas-do-projeto.md), [TrabalhoService](Backend/src/main/java/com/agricycle/p03/trabalho/TrabalhoService.java), [ComandosTrabalho](Backend/src/main/java/com/agricycle/p03/trabalho/ComandosTrabalho.java) |
| [Produção e território](glossary.md#produção-e-território) | Ciclo, cultura, Talhão, área, produção, produtividade, recortes e ocupação simultânea | [Territorialidade](docs/implementacao/issue-26.md), [cultura por Ciclo](docs/adr/0020-inventario-aceita-culturas-distintas-em-ciclos-separados.md), [RecortesCiclo](Backend/src/main/java/com/agricycle/p03/trabalho/RecortesCiclo.java), [OcupacaoCiclos](Backend/src/main/java/com/agricycle/p03/trabalho/OcupacaoCiclos.java) |
| [Preenchimento agrícola](glossary.md#preenchimento-agrícola) | Documento, rascunho, etapas, entradas, aplicações, medidas, fontes históricas, origem e pendências | [Simplificação corrente](docs/specs/simplificacao-preenchimento-fatores-personalizados.md), [Documento e autosave](docs/implementacao/issue-23.md), [DocumentoAgricola](Backend/src/main/java/com/agricycle/p03/trabalho/DocumentoAgricola.java), [CiclosService](Backend/src/main/java/com/agricycle/p03/trabalho/CiclosService.java), [Ciclos](Frontend/src/Ciclos.tsx) |
| [Contexto e referências](glossary.md#contexto-e-referências) | Região fatorial, contexto congelado, fatores automáticos/personalizados, seleção, valor guardado, fator efetivo, solo e clima | [Matriz corrente por família](docs/implementacao/matriz-fatores-personalizados.md), [contexto congelado](docs/adr/0022-revisao-congela-o-contexto-cadastral-utilizado.md), [atualização explícita](docs/adr/0021-catalogos-e-motores-nao-atualizam-revisoes-silenciosamente.md), [ContextosInventario](Backend/src/main/java/com/agricycle/p03/trabalho/ContextosInventario.java), [AtualizacoesContextoService](Backend/src/main/java/com/agricycle/p03/trabalho/AtualizacoesContextoService.java) |
| [Famílias ambientais](glossary.md#famílias-ambientais) | Nitrogênio, carbono, queima, erosão, fósforo, metais, pesticidas, operações e resíduos | [Pesquisa da planilha](docs/pesquisa-planilha/), [metodologia de rastreamento](docs/pesquisa-planilha/metodologia-rastreamento.md), [motores](Backend/src/main/java/com/agricycle/p03/emissoes/), [registro de motores do Ciclo](Backend/src/main/java/com/agricycle/p03/trabalho/MotorCiclo.java) |
| [Cálculo e histórico](glossary.md#cálculo-e-histórico) | Aplicabilidade, suficiência, conclusão, Lote, avaliação, tentativa, Snapshot, atualidade e recálculo | [Contrato de resultados](docs/specs/contrato-previa-consolidacao-recalculo-issue-17.md), [LoteCalculo](Backend/src/main/java/com/agricycle/p03/trabalho/LoteCalculo.java), [AtualidadeResultados](Backend/src/main/java/com/agricycle/p03/trabalho/AtualidadeResultados.java), [LeituraResultadosCiclo](Backend/src/main/java/com/agricycle/p03/trabalho/LeituraResultadosCiclo.java) |
| [Resultados e consolidação](glossary.md#resultados-e-consolidação) | Declarações, contribuições, diagnóstico, mapeamento, compartimento, temporalidade, normalização e prévia | [Contribuições canônicas](docs/adr/0023-resultados-derivam-de-contribuicoes-canonicas-versionadas.md), [prévia implementada](docs/implementacao/issue-35.md), [ResultadosCicloProjector](Backend/src/main/java/com/agricycle/p03/trabalho/ResultadosCicloProjector.java), [ConsolidacaoPrevia](Backend/src/main/java/com/agricycle/p03/trabalho/ConsolidacaoPrevia.java) |
| [Finalização, entrega e legado](glossary.md#finalização-entrega-e-legado) | Prontidão, Revisão oficial, correção, resultado oficial, preparação de entrega, ICV e cálculos avulsos | [Finalização e correção](docs/implementacao/issue-37.md), [contrato PDF/ICV](docs/contrato-pdf-icv-mvp.md), [RevisoesService](Backend/src/main/java/com/agricycle/p03/trabalho/RevisoesService.java), [PreparacaoEntregaService](Backend/src/main/java/com/agricycle/p03/trabalho/PreparacaoEntregaService.java), [CalculosAnterioresService](Backend/src/main/java/com/agricycle/p03/anteriores/CalculosAnterioresService.java) |

## Relações estruturais

```mermaid
flowchart TD
    AT[Assistente técnico] -->|responsável por| P[Projeto]
    P -->|agrupa| F[Fazenda]
    F -->|possui| T[Talhão]
    F -->|possui avaliações independentes| I[Inventário]
    I -->|organiza seu histórico em| R[Revisão]
    R -->|contém| C[Ciclo produtivo]
    R -.->|seleciona e congela referências| T
    C -.->|ocupa parcelas quando há Talhões| T
    C -->|reúne dados de uma cultura| D[Documento agrícola]
```

- O **Projeto** estabelece organização e responsabilidade; o isolamento da avaliação agrícola é por **Fazenda** e **Inventário**.
- A **Revisão** conserva o período, o contexto e os Ciclos da avaliação. O cadastro atual da Fazenda não é consultado como substituto silencioso do contexto histórico.
- O **Talhão** pertence à Fazenda. Um Ciclo pode ocupar vários Talhões e vários Ciclos podem utilizar um Talhão, respeitando período, capacidade e ocupação declarada.
- Cultura e produção pertencem ao **Ciclo**. Ter Talhões não exige um Ciclo por Talhão e não autoriza repartir automaticamente quantidades consolidadas.

## Relações entre preenchimento, cálculo e entrega

1. **Preenchimento → Documento agrícola:** rascunhos preservam os dados e suas pendências; salvar não executa motores.
2. **Documento + contexto → fatores efetivos e orientação:** referências válidas e ajustes selecionados nos blocos ativos resolvem os dados conforme seu escopo; os requisitos distinguem aplicabilidade, suficiência e situação do resultado. A consulta lê o documento salvo, usando a mesma decisão do resumo, da preparação dos motores e da atualidade.
3. **Conclusão ou recálculo → Lote:** as avaliações decidem o que pode executar, o que permanece bloqueado e o que pode ser reutilizado. Somente uma tentativa efetiva cria um Snapshot de motor.
4. **Aplicações → dependências de nitrogênio:** Amônia fornece componentes ao NO₂; Amônia e nitrato técnico fornecem dados ao N₂O. N₂O não depende de um Snapshot de NO₂; ver [registro das dependências](Backend/src/main/java/com/agricycle/p03/trabalho/MotorCiclo.java) e [ADR 0030](docs/adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md).
5. **Resultados e declarações → contribuições:** o mapeamento determina a identidade ambiental e separa fluxos canônicos de diagnósticos. Declarações não criam motores ou Snapshots fictícios.
6. **Contribuições → prévia e consolidação:** apenas contribuições elegíveis e compatíveis alimentam os totais correspondentes. Histórico, estimativas provisórias e declarações sem projeção permanecem identificados separadamente.
7. **Prontidão → finalização:** a finalização preserva o resultado daquela Revisão e a torna oficial, sem executar motores. Uma Revisão corretiva conserva a origem e começa com novos Ciclos em rascunho, sem copiar resultados como atuais.
8. **Preparação de entrega → metadados e fluxo de referência:** a preparação acompanha a Revisão. Sua completude é verificada separadamente da prontidão de finalização; gerar PDF/ICV também exige a Revisão oficial atual e autorização. Avaliação de qualidade/Pedigree está adiada para depois do MVP (#67), com registros históricos preservados.

## Distinções que orientam a leitura

| Termos próximos | Distinção a preservar |
| --- | --- |
| Inventário / ICV / LCI | Inventário é a avaliação organizada em Revisões; ICV é o conteúdo de inventário de ciclo de vida; LCI é a sigla inglesa encontrada nas fontes. A aba de uma planilha e um formato de exportação não definem, sozinhos, esses conceitos. |
| Produção / produtividade | Produção é massa total; produtividade é massa por área. O campo de produção do Ciclo não recebe uma dose em kg/ha. |
| Parcela territorial / alocação de operações | A parcela descreve onde está a área do Ciclo; a alocação atribui cargas de operações às culturas. Declarar consórcio não define automaticamente essa atribuição. |
| Fonte do dado / origem territorial | A fonte é citação textual preservada, sem entrada nova obrigatória; a origem territorial identifica se o dado foi informado no Ciclo ou por Talhão. |
| Citação / origem do dado / classificação | Citação é referência textual histórica; origem do dado registra proveniência manual, referência ou padrão; classificação de CO₂ fóssil determina um caminho de cálculo. Retirar citações não elimina origem territorial, identidade, modelo, unidade, base ou período. |
| Personalização / seleção / valor guardado / fator efetivo | O modo autoriza ajustes do bloco, a seleção escolhe cada parâmetro, o registro guardado permite retomar e o fator efetivo é o que prevalece. Desativar preserva os registros e herda o nível aplicável acima, sem forçar catálogo ou consumir Talhão em bloco consolidado. |
| Dado necessário / ajuste sem número / referência ausente | Dado sem referência fica acessível mesmo com o bloco desligado; ajuste ativo vazio permanece pendente. Voltar ao automático remove sua seleção, mas não fabrica referência nem supre uma lacuna com backup inativo. |
| Ausente / zero / não ocorreu / não aplicável | Ausente não informa um valor; zero é numérico; não ocorreu é declaração da atividade; não aplicável é decisão sobre o cálculo. Nenhum substitui silenciosamente os demais. |
| Pendência / suficiência / atualidade | Um formulário sem pendências não garante todos os dados de todos os modelos; dados suficientes não garantem execução; sucesso histórico não garante resultado atual. |
| Ciclo concluído / Revisão finalizada | Conclusão encerra o preenchimento do Ciclo e registra desfechos dos cálculos; finalização oficializa uma Revisão pronta. |
| Lote / avaliação / Snapshot | O Lote reúne uma operação de cálculo; a avaliação registra a decisão por motor; o Snapshot preserva uma tentativa efetiva. |
| Contribuição ambiental / Contribuição de resultado | A primeira é conteúdo ambiental suficiente para concluir um Ciclo; a segunda representa um fluxo ambiental. Uma declaração sem projeção pode satisfazer a primeira sem produzir a segunda. |
| Canônico / diagnóstico | Um total canônico não é somado novamente às parcelas que o explicam. Composições legadas ou reconciliadas não são fluxos extras. |
| Nitrato direto LCI / nitrato técnico | A contribuição direta de nitrato e a dependência utilizada pelo N₂O têm finalidades diferentes; não são nomes intercambiáveis para um único total. |
| NO₂ / NOx de biomassa | Mantêm espécies e bases de massa identificadas. Uma reconciliação de bases não renomeia a contribuição original. |
| Remoção / emissão / saldo | Remoções mantêm magnitude positiva e direção própria; resultados separados não formam automaticamente um saldo ou um total de CO₂e. |
| Arquivamento / descarte / desativação | Arquivamento retira entidades organizacionais do trabalho; descarte retira rascunhos de Ciclo ou Revisão; desativação bloqueia uma conta sem transferir sua responsabilidade. |
| Prontidão / preparação de entrega / exportação | Finalizar resultados, completar metadados e gerar arquivos são capacidades diferentes. |

## Decisões posteriores e limites atuais

Os documentos registram momentos distintos do projeto. As definições do glossário consideram as substituições explícitas abaixo; contratos e relatos históricos não são, isoladamente, inventários atualizados de funcionalidades.

| Assunto | Interpretação adotada e evidência |
| --- | --- |
| Cultura no Inventário | A [ADR 0020](docs/adr/0020-inventario-aceita-culturas-distintas-em-ciclos-separados.md) substitui a restrição antiga da ADR 0002: culturas distintas pertencem a Ciclos distintos do mesmo Inventário. |
| Preenchimento simplificado | A [spec #53](docs/specs/simplificacao-preenchimento-fatores-personalizados.md) substitui exigências de citação e de confirmação regional de erosão. A [matriz #54–#65](docs/implementacao/matriz-fatores-personalizados.md) registra escopo, precedência, unidade/base, dados necessários, consumidores e evidências de cada família; a [atualização documental #66](docs/implementacao/issue-66-documentacao.md) contextualiza os contratos anteriores sem reescrever testes históricos. |
| Resolução e atualidade | [FatoresEfetivos](Backend/src/main/java/com/agricycle/p03/trabalho/FatoresEfetivos.java), [FatoresSoloNitrogenio](Backend/src/main/java/com/agricycle/p03/trabalho/FatoresSoloNitrogenio.java), [FatoresProducao](Backend/src/main/java/com/agricycle/p03/trabalho/FatoresProducao.java), [FatoresErosao](Backend/src/main/java/com/agricycle/p03/trabalho/FatoresErosao.java) e os resolvedores das demais famílias sustentam a [assinatura consumida](Backend/src/main/java/com/agricycle/p03/trabalho/AtualidadeResultados.java). Backups inativos, ajuda e citações sem efeito ficam fora da atualidade; versões e dependências relevantes continuam presentes. |
| Erosão e taxa LUC | [Erosão #58](docs/implementacao/issue-58.md) adota referências válidas automaticamente e dá prioridade à medição ativa, inclusive zero. [LUC #60](docs/implementacao/issue-60.md) continua sem taxa automática: positivo exige período/produto/geografia e zero dispensa esses metadados, sem ratear a base anual. |
| Responsabilidade pelo Projeto | O [contrato de autorização](docs/specs/contrato-persistente-issue-14.md#ownership-e-autorizacao) e a [ADR 0014](docs/adr/0014-assistente-tecnico-edita-todas-as-fazendas-do-projeto.md) atribuem responsabilidade permanente ao AT. Formulações antigas sobre transferência ou sobre Produtor como operador não definem o fluxo atual. |
| Resíduos livres | A [ADR 0029](docs/adr/0029-residuos-mantem-declaracao-livre-da-planilha.md) substitui a taxonomia catalogada e o bloqueio especial de “Outro” previstos anteriormente. [ResiduoSolido](Backend/src/main/java/com/agricycle/p03/trabalho/ResiduoSolido.java) e [ProjecaoResiduos](Backend/src/main/java/com/agricycle/p03/trabalho/ProjecaoResiduos.java) preservam nome livre, natureza e identidade por declaração; nomes iguais não autorizam agrupamento. |
| Projeção legada dos resíduos | O limite de cinco posições pertence ao perfil compatível com a planilha, não à quantidade de declarações do domínio. O excedente é diagnosticado sem truncar o consolidado; ver [ADR 0029](docs/adr/0029-residuos-mantem-declaracao-livre-da-planilha.md). |
| NO₂ e NOx | As [ADRs 0024](docs/adr/0024-nox-de-biomassa-permanece-distinto-de-no2.md) e [0026](docs/adr/0026-composicoes-legadas-exigem-bases-explicitas.md) preservam a identidade das espécies e exigem bases explícitas para composições e reconciliações. |
| Método de N₂O | A [ADR 0030](docs/adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md) registra a adaptação do AgriCycle com WFLDB e fatores IPCC 2019, distinguindo N aplicado de N volatilizado. Não é uma correção oficial atribuída ao ICVCalc nem uma reescrita dos resultados históricos. |
| PestLCI e Diesel BX | A repartição regional do PestLCI segue a [ADR 0028](docs/adr/0028-pestlci-reparte-fora-do-campo-por-destino-regional.md); as massas dos componentes do Diesel BX seguem a [ADR 0027](docs/adr/0027-diesel-bx-projeta-massa-dos-componentes.md). Vetores, bases e diagnósticos não podem ser tratados como valores somáveis indistintamente. |
| Orientação detalhada | [RequisitosCalculoService](Backend/src/main/java/com/agricycle/p03/trabalho/RequisitosCalculoService.java) cobre as famílias de nitrogênio, carbono, queima, fósforo/metais, operações e PestLCI e distingue a seção declarativa de resíduos. Documento legado e histórico preservado continuam identificados, sem requisitos novos por consulta nem motores fictícios. |
| Solo do Talhão | O contrato prevê contexto específico de solo, mas o cadastro principal atual expõe nome e área. Os ajustes por Talhão são recebidos no contexto da Revisão; ver [FazendasTrabalhoService](Backend/src/main/java/com/agricycle/p03/trabalho/FazendasTrabalhoService.java), [ContextosInventario](Backend/src/main/java/com/agricycle/p03/trabalho/ContextosInventario.java) e [InventariosService](Backend/src/main/java/com/agricycle/p03/trabalho/InventariosService.java). |
| Nova Revisão sem oficial | A Revisão corretiva deriva da oficial mais recente, conservando seu retrato, catálogos e ajustes ativos/inativos; adotar contexto novo permanece explícito. Um Inventário ainda sem oficial pode receber novo rascunho vazio mediante preparação explícita, com referências correntes, sem copiar silenciosamente uma Revisão descartada; ver [RevisoesService](Backend/src/main/java/com/agricycle/p03/trabalho/RevisoesService.java) e [CopiaRevisao](Backend/src/main/java/com/agricycle/p03/trabalho/CopiaRevisao.java). |
| Finalização e exportação | A finalização e a consulta oficial estão em [RevisoesService](Backend/src/main/java/com/agricycle/p03/trabalho/RevisoesService.java). O [Centro de exportações](Frontend/src/Exportacoes.tsx) gera PDF/ICV com [ExportacoesService](Backend/src/main/java/com/agricycle/p03/trabalho/ExportacoesService.java), conforme o [contrato corrente](docs/contrato-pdf-icv-mvp.md). Preparação completa e autorização são verificadas separadamente da finalização; arquivos gerados permanecem imutáveis. |
| Fluxo avulso P0.3 | [CalculosAnterioresService](Backend/src/main/java/com/agricycle/p03/anteriores/CalculosAnterioresService.java) e [EmissaoService](Backend/src/main/java/com/agricycle/p03/emissoes/EmissaoService.java) mantêm o percurso avulso separado. Seus registros não equivalem a Ciclos nem são incorporados automaticamente ao resultado oficial. |

## Como consultar as fontes

- Para **significados**, consultar o [glossário](glossary.md); para relações, usar este mapa.
- Para **regras e decisões**, consultar os [contratos](docs/specs/) e as [ADRs](docs/adr/), observando substituições explícitas. As regras de domínio não devem ser deduzidas apenas de rótulos da interface.
- Para **preenchimento e personalização correntes**, começar pela [spec de simplificação](docs/specs/simplificacao-preenchimento-fatores-personalizados.md) e pela [matriz de fatores](docs/implementacao/matriz-fatores-personalizados.md). Cláusulas antigas sobre citação ou existência de ajuste são registros do contrato anterior, conforme as notas de contextualização.
- Para **fórmulas, unidades e proveniência científica**, consultar a [pesquisa da planilha](docs/pesquisa-planilha/) e a [metodologia de rastreamento](docs/pesquisa-planilha/metodologia-rastreamento.md). Preservar a diferença entre reprodução da fonte, lacuna identificada e adaptação do AgriCycle.
- Para **capacidade implementada**, conferir [Backend](Backend/src/main/java/com/agricycle/p03/), [Frontend](Frontend/src/) e os relatos de [implementação](docs/implementacao/). Relatos datados não substituem uma execução atual quando a pergunta exigir comprovação de comportamento.
- `CONTEXT.md` contém orientação local e vocabulário anterior, inclusive definições superadas indicadas acima. É ignorado pelo Git neste workspace e não é requisito para navegar pelas fontes versionadas deste mapa.
