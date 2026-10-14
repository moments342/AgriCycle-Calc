# Issue #66 — atualização da documentação corrente

13/10/2026. Fatia documental local da [issue #66](https://github.com/moments342/AgriCycle-Calc/issues/66), conforme a [spec aprovada](../specs/simplificacao-preenchimento-fatores-personalizados.md). Base limpa: `f381edf7b9d938050db23c55a915548dc4a5664e`, com #54–#65 integrados. Esta entrega documenta o contrato corrente por leitura estática; os testes de comportamento, os 24 critérios e o percurso transversal pertencem à fatia de código/testes e à matriz comum.

## Mudanças documentais

| Grupo | Mudança e limite |
| --- | --- |
| [README](../../README.md), [PRODUCT](../../PRODUCT.md) e [DESIGN](../../DESIGN.md) | Preenchimento sem citação, ajuda explicativa em `?`, seleção/uso por bloco, valores guardados, dado necessário sem referência e erosão automática. LUC continua externa, com metadados exigidos para taxa positiva e dispensados por zero. Cobertura da orientação corrigida contra o serviço corrente; finalização e preparação continuam distintas da geração indisponível de PDF/ICV. |
| [Glossário](../../glossary.md) e [mapa](../../glossary-map.md) | Conceitos de fator automático/personalizado, seleção, valor guardado, fator efetivo, dado necessário e Voltar ao automático; origem do dado distinta da citação e da origem territorial. Definições de uma ou duas frases, sem campos, helpers ou schemas novos. O mapa aponta à spec/matriz e aos resolvedores atuais, conservando pesquisa e relatos históricos como evidências por versão. |
| [Contrato persistente #14](../specs/contrato-persistente-issue-14.md) | Nota de precedência por seleção ativa, sem consumir backup inativo ou Talhão em bloco consolidado. Distingue criação sem origem, com referências correntes, de cópia/correção que conserva o retrato e catálogos originais. |
| [Contrato de atualidade #17](../specs/contrato-previa-consolidacao-recalculo-issue-17.md) | Correspondência pela projeção efetivamente consumida e versões/dependências pertinentes. Ajuda, citações sem efeito e valores guardados inativos não invalidam; mudanças efetivas conservam consumidores/dependentes e recálculo mínimo. Rascunho atual não se torna elegível na prévia. |
| [Orientação de cálculos](../specs/orientacao-calculos/README.md) e sete páginas | Notas comuns e por família substituem exigências de citação sem reescrever critérios/checklists/exemplos antigos. Conservam clima explícito, N/TAN, massa fresca/base analítica, seis metais, condição anual, Tier, alocação, vetores PestLCI e identidade de resíduos. Não criam novos campos de horas/potência, overrides, catálogo analítico ou integração externa. |
| [Contrato futuro PDF/ICV](../contrato-pdf-icv-mvp.md) | Separa referências estruturais do workbook e manifesto técnico/histórico dos campos ativos de preparação/qualidade. Os três campos de citação históricos continuam aceitos/preservados, fora da interface e da completude. Exportação continua indisponível; nenhum formato ou hash foi certificado nesta fatia. |
| ADRs [0007](../adr/0007-contexto-ambiental-pertence-ao-inventario.md), [0016](../adr/0016-contrato-persistente-separa-rascunho-calculo-e-snapshot.md), [0017](../adr/0017-nucleo-relacional-e-documentos-agricolas-versionados.md), [0021](../adr/0021-catalogos-e-motores-nao-atualizam-revisoes-silenciosamente.md), [0022](../adr/0022-revisao-congela-o-contexto-cadastral-utilizado.md) e [0023](../adr/0023-resultados-derivam-de-contribuicoes-canonicas-versionadas.md) | Apenas notas de contextualização da seleção/uso, congelamento, migração e proveniência. Corpos originais preservados; resíduos seguem a decisão posterior 0029. Nenhum ADR novo ou alteração metodológica. |

## Coerência conferida

- Contrato de modo/seleção independente do número guardado em `PersonalizacaoFatores`, controles por família e relatos [#54](issue-54.md) a [#65](issue-65.md), associados na [matriz corrente](matriz-fatores-personalizados.md).
- Erosão automática e medição ativa prioritária em `FatoresErosao`, dados necessários separados do backup nas famílias de solo/produção/erosão e seus relatos #55/#56/#58.
- Taxa e assinatura de LUC em `DadosLucBrlucCiclo`, com a regra de metadados condicionais do [#60](issue-60.md). Classificação de CO₂ e origem territorial continuam distintas de citação.
- Resolução consumida e versões em `AtualidadeResultados`; cobertura de nitrogênio, carbono, queima, fósforo/metais, operações, PestLCI e seção declarativa de resíduos em `RequisitosCalculoService`.
- Contexto original copiado, sem busca silenciosa de catálogo, em `CopiaRevisao`; criação sem origem continua uma preparação explícita.
- Separação de campos aceitos/ativos e preservação de fontes omitidas em `ContratoPreparacaoEntrega`: 39 históricos aceitos e 36 ativos (21 metadados + seis de fluxo de referência + nove de qualidade), conforme [#65](issue-65.md). Ajuda por clique/toque/teclado/Escape e retorno de foco em `AjudaContextual`.

## Verificação documental e limites

Verificação desta fatia: `git diff --check` sem erros; 122 ocorrências de links locais adicionados com caminhos/âncoras válidos; 23 arquivos documentais dentro do ownership. Os 17 contratos/specs/ADRs contextualizados receberam somente acréscimos, sem remoção de linhas dos corpos originais. As notas foram comparadas com código, contratos e relatos atuais. Script e resultado reproduzível ficam no checkout principal em `.scratch/simplificacao-execucao/66-docs/`.

Os relatos antigos, suas contagens/testes, pesquisas, fórmulas, hashes, oráculos e ADRs metodológicas 0026–0030 permanecem inalterados. Nos contratos/specs/ADRs contextualizados, o corpo original é preservado; as notas não transformam verificações antigas com citação em testes da simplificação. `CONTEXT.md` continua legado ignorado e ausente deste worktree, sem adição ou edição.

Nenhum código, teste, matriz comum, relatório transversal ou `issue-66.md` foi alterado por esta fatia. Não foram executados Maven, build, navegador, serviço ou testes HTTP/H2; não há nova certificação de cálculo, PostgreSQL nativo, acessibilidade integral, dispositivos físicos ou exportação. A issue pai #53 permanece referência, sem edição/fechamento; esta entrega não publica código nem realiza deploy ou limpeza de worktrees.
