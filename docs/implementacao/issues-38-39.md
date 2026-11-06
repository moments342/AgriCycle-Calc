# Issues 38 e 39 — Exportações ICV e PDF

Implementação local em 06/11/2026. Contrato corrente: [PDF e ICV](../contrato-pdf-icv-mvp.md). Preservadas as alterações de Ciclos e estilos já presentes no workspace; nenhuma fórmula de motor foi alterada.

**Escopo atual do MVP:** a avaliação de qualidade dos dados foi adiada para a [melhoria #67](https://github.com/moments342/AgriCycle-Calc/issues/67), com etiqueta `enhancement`. Não há formulário ativo de avaliação, campo de método de qualidade, notas/coluna Pedigree ou seção de qualidade no PDF. Esses dados não bloqueiam finalização ou exportação. Metadados e fluxo de referência somam 26 campos ativos. Registros legados e APIs de persistência permanecem compatíveis, sem apagar histórico, preencher notas automaticamente ou modificar entregas já emitidas. Os relatos de qualidade/contagens de páginas abaixo documentam etapas anteriores; o contrato e esta decisão posterior prevalecem.

## Comportamento entregue

- #38: Exportação da Revisão oficial exata, com versão esperada, autorização, comando idempotente e auditoria. A migração V18 persiste snapshot, ZIP, PDF e registro externo. ICV inclui manifesto, snapshot, CSVs e checksums; downloads conferem integridade sem regenerar bytes.
- #39: PDF/A-2b do mesmo snapshot, com fontes locais e validação obrigatória pelo veraPDF 1.30.3 antes de persistir. Composição por Fazenda, cultura, Ciclo ou Talhão exclusivo, com módulos de conteúdo. Recorte que exigiria ratear um consolidado de vários Talhões é rejeitado.
- Centro de exportações integrado à navegação real do Inventário: geração, estados de carregamento/erro, pendências, histórico e download autenticado dos dois formatos. Preparação continua editável no rascunho e congelada após finalizar.
- Citações e avaliações históricas permanecem opcionais. Exportar exige completar os campos ativos de metadados e fluxo de referência; finalizar continua usando seus próprios gates. Preparação incompleta no oficial requer correção, sem editar o registro antigo.
- Operações e Resíduos sólidos continuam fora do percurso ativo. O envelope conserva a evidência existente sem reativar motores ou fazer novas projeções.

## Estrutura

`ExportacoesService` coordena autorização, elegibilidade global, seleção e persistência transacional. `PacoteIcv` serializa o formato e preserva decimais; `ContratoExportacao` valida os schemas locais; `RelatorioPdf` configura fontes, metadados e PDF/A; `ApresentacaoRelatorioPdf` organiza e pagina a leitura; `ValidacaoPdfA` verifica o PDF inteiro. O controller só expõe comandos e downloads. `Exportacoes.tsx` integra a API e reaproveita a preparação existente.

O snapshot inclui somente Ciclos/contribuições/motores do escopo e eventuais avaliações legadas de qualidade. Metadados e contexto técnico congelado são compartilhados pela Revisão e permanecem no envelope. Omissão de módulos filtra apresentações e tipos de linha, sem tornar incompleto um Inventário exportável nem funcionar como mecanismo de confidencialidade.

## Verificação

| Verificação | Resultado |
| --- | --- |
| HTTP/H2 da exportação | **8/8**: ZIP, hashes e MIME; autorização/listagem/download; idempotência e conflitos; bloqueio de rascunho/preparação; composição; Talhão exclusivo e rejeição de rateio; isolamento de Ciclos/qualidade; rollback; Revisão histórica com downloads preservados e geração indisponível. |
| Serialização independente dos motores | **2/2**: precisão além de `double`, CSV com aspas/vírgula/quebra/Unicode e resíduo histórico declarado sem promoção a emissão calculada. |
| Texto literal do PDF | **1/1**: identificadores com sequências `ff` não viram ligaduras Unicode, o mapa ToUnicode não publica glifos de ligadura e o PDF continua conforme PDF/A-2b. |
| Backend e empacotamento finais | `mvn -Dtest=Issue38ExportacoesIntegrationTest,PacoteIcvTest,RelatorioPdfTest verify`: aprovado, com onze testes, sem falha/erro/skip, e JAR atualizado. |
| Regressões amplas do backend | Rodada de 634 testes: 602 aprovados, 31 skips preexistentes e uma falha na nova fixture de dois Ciclos sem classificação da ocupação simultânea. A fixture passou a declarar áreas separadas; foi reconferida na rodada final acima, sem alterar a regra do produto. Os 77 relatórios finais combinados registram 638 testes, 607 aprovados, 31 skips e zero falhas/erros; essa soma combina a rodada ampla com a focal, não representa outra execução integral. |
| Frontend | **172/172** testes em 31 arquivos e build aprovados. Permanece o aviso de chunk acima de 500 kB. |
| Chrome real + backend H2 | **24/24** E2E: exportação, preparação e Revisões, em desktop 1440×1000, tablet 768×1024 e celular 390×844. Downloads reais PDF/ZIP, recarga/histórico, cultura/módulos, rascunho bloqueado, metadados e finalização/correção. Inclui geração desabilitada na Revisão histórica após nova oficial, com downloads preservados. Após desativar ligaduras do PDF, os **9/9** percursos de exportação foram repetidos e aprovados. Sem overflow horizontal; checkboxes medidos a 20×20 px com região clicável de 44 px. |
| Conferência externa dos arquivos | Python `csv`, `Decimal`, `jsonschema` 4.25.1 e `pypdf`: os três pares baixados validam schemas, estrutura de colunas, hashes/tamanhos, normalizações, A4 e o mesmo hash no PDF. Cada fixture gerou CSV com 22 linhas e PDF de 13 páginas. |
| PDF/A e apresentação | veraPDF 1.30.3 valida cada PDF antes de persistir. Exemplos curto (uma página) e extenso (13 páginas) renderizados com Poppler; conferidos paginação, texto, quebras, tabelas e separação de emissões/remoções. |
| Detector e revisão visual | Impeccable: `[]`. Revisão independente conferiu seis capturas nas três larguras; aprovou o acabamento e apontou um P2 de geração em Revisão histórica. Corrigido no backend e frontend, foi reconferido por código, três novas capturas, HTTP e os 24 E2E: **PASS — achado P2 histórico resolvido**, no alcance desse achado. |

Logs locais em `.scratch/exportacoes-*`; screenshots em `.impeccable/review/exportacoes-*` e downloads nos resultados do Playwright. Os exemplos sintéticos `relatorio-curto.pdf` e `relatorio-extenso.pdf` ficam em `.scratch/exportacoes-evidencias/` e não são dados agrícolas reais. O validador Python auxiliar e suas dependências ficam somente em `.scratch`, sem dependência nova de produção.

## Revisão da apresentação do PDF

Em 06/11/2026, após a avaliação do exemplo, a apresentação passou a usar abertura verde, resumo da avaliação, tabelas com linhas alternadas, números em português e nomes completos das substâncias. Metadados e notas de qualidade ficaram compactos; comentários idênticos são agrupados sem médias e a identificação técnica fica no final. Foram retiradas da leitura visível as referências a planilhas, abas e células, preservando o snapshot e a proveniência do pacote ICV.

O exemplo é gerado pela própria API com dados sintéticos identificados na Fazenda e nos metadados. A rodada focal `mvn -Dtest=Issue38ExportacoesIntegrationTest,PacoteIcvTest,RelatorioPdfTest verify` cobre também a ocultação de citações da planilha, a preservação de bibliografia científica, dos bytes do snapshot e do hash. Os resultados e as contagens de páginas da tabela anterior registram a apresentação inicial; a revisão atual é verificada separadamente.

Rodada final da revisão visual: **12/12 testes aprovados**, sem falhas/erros/skips, com JAR atualizado. O novo exemplo completo tem **6 páginas** (anterior: 13); todas foram renderizadas com Poppler e inspecionadas quanto a alinhamento, caracteres, tabelas e quebras. PDF/A-2b continua validado antes da persistência. Arquivo de demonstração: `output/pdf/agricycle-exemplo-inventario.pdf`.

A identificação visual utiliza o logo oficial do projeto na capa, nos cabeçalhos e no rodapé, preservando proporção e cores. Os cabeçalhos usam fundo branco para integrar o fundo do logo, mantendo a faixa verde do título na abertura. O recurso PNG local é derivado do SVG original e incorporado ao PDF; a geração continua sem rede.

O ajuste do fundo foi reconferido com **3/3 testes direcionados** (exportação completa e texto/PDF/A), empacotamento atualizado e inspeção das seis páginas renderizadas; o exemplo permanece com seis páginas.

## Bibliografia da exportação

O capítulo “Referências e fontes” usa citações completas extraídas da bibliografia da planilha original, preservando os anos e edições. O catálogo local contém 23 referências, com seleção pelos motores atuais do recorte e referência geral de qualidade. Não acrescenta fontes de motores não aplicáveis. O catálogo não altera fórmulas nem supre evidência de medição do cenário.

`ReferenciasBibliograficas` congela a lista selecionada, a versão e a proveniência em `snapshot.json.bibliografia`. O PDF usa essa lista e as referências complementares declaradas, mantendo nomes de arquivo, abas e células somente no envelope técnico. Downloads antigos preservam seus bytes. Citações bibliográficas continuam sem ser um novo campo obrigatório de preenchimento. A origem e o mapeamento estão no [README dos recursos](../../Backend/src/main/resources/exportacao/README.md).

Verificação da bibliografia: **13/13 testes aprovados**, sem falhas/erros/skips (`Issue38ExportacoesIntegrationTest`, `PacoteIcvTest`, `RelatorioPdfTest`, `ReferenciasBibliograficasTest`), com `verify` e JAR atualizado. A cobertura inclui seleção por motor atual, exclusão de motor não aplicável, ausência de duplicação entre Ciclos, bibliografia congelada no ICV e visível no PDF, integridade e downloads imutáveis. O exemplo atualizado tem **8 páginas**, das quais duas contêm **17 referências**; todas foram renderizadas e inspecionadas. O hash do XLSX original permaneceu igual ao registrado na extração.

## Modelo de inventário inspirado na aba LCI

A apresentação atual foi reorganizada, em 06/11/2026, a partir da estrutura da aba `BR - LCI` (“LIFE CYCLE INVENTORY”) do arquivo original. A ficha abre com visão da Fazenda, fluxo de referência e entradas/saídas da tecnosfera; as tabelas ambientais agrupam Ciclo e compartimento, com total, por hectare, por kg de produto e notas Pedigree quando Metodologia está selecionado. Foram mantidos o logo sobre fundo branco, a bibliografia, a separação de bases temporais e o snapshot imutável. A referência visual foi inspecionada por XML e prévias renderizadas, sem usar fórmulas ou caches do XLSX como dados do relatório e sem alterar o original.

PDF e CSV passam a chamar a mesma normalização já adotada pelo contrato (12 casas, HALF_UP); os valores esperados `17,82 kg`, `8,91 kg/ha` e `0,00297 kg/kg de produto` de amônia são conferidos pelo fluxo HTTP real. As quebras de tabela repetem o contexto do Ciclo/ambiente. A composição só com RESULTADOS foi reconferida sem Pedigree/Metodologia/bibliografia, mantendo as quantidades normalizadas.

Verificação final deste modelo: **13/13 testes aprovados**, sem falhas/erros/skips, com `verify` e JAR atualizado. O exemplo completo permanece com **8 páginas**, todas renderizadas e inspecionadas. A validação PDF/A continua no caminho transacional de geração.

## Identificação sem códigos técnicos

Na apresentação atual, os IDs técnicos de Exportação, Inventário e Revisão e o SHA-256 foram retirados do texto visível de todas as composições do PDF. Autoria, emissão, número da Revisão e versões dos cálculos continuam na identificação da entrega. Os dados de auditoria permanecem no registro persistido, no snapshot, no manifesto e nos checksums; as verificações históricas de hash/ID impresso acima descrevem versões anteriores da apresentação.

Verificação desta alteração: **13/13 testes aprovados**, sem falhas/erros/skips, com `verify` e JAR atualizado. Conferidos o PDF completo e a composição menor sem IDs/SHA no texto, a extração literal do texto e o PDF/A, além dos hashes/checksums e downloads estáveis do pacote técnico. O exemplo de oito páginas foi renderizado e inspecionado, com conferência adicional por extração de texto para ausência de UUIDs e SHA-256.

## Ordem das seções

A ordem atual termina com “Referências e fontes”, depois da identificação da entrega e das versões dos cálculos. Quando Metodologia não está selecionado, a bibliografia continua omitida, sem criar páginas vazias.

Verificação da reordenação: **3/3 testes direcionados aprovados**, com `verify`, geração real pela API e PDF/A validado. As três páginas finais foram renderizadas e inspecionadas; a extração de texto confirma que as referências encerram o documento e que IDs/SHA continuam fora do texto visível.

## Terminologia do relatório

Títulos e chamadas foram revisados para linguagem técnica: “Lixiviação de nitrato”, “Critérios de apresentação dos resultados” e “Observações sobre a qualidade e a incerteza”. A tabela de nitrato usa “Resultado”, “Fluxo de nitrato do inventário” e “Total técnico de nitrato”, preservando a distinção entre as quantidades. A revisão textual passou em **3/3 testes direcionados**, com `verify`, PDF/A validado e inspeção das páginas afetadas; as oito páginas e a bibliografia final foram preservadas.

## Avaliação de qualidade adiada para depois do MVP

A [issue #67](https://github.com/moments342/AgriCycle-Calc/issues/67), criada com a etiqueta `enhancement`, registra a retomada futura. Os 26 campos ativos de metadados/fluxo de referência são suficientes para preparar a entrega; campos de avaliação, método de qualidade e notas Pedigree não são solicitados nem geram pendências. O formulário de avaliação foi retirado do componente ativo, os textos de Exportações/Resultados/Revisões foram alinhados e o módulo passou a se chamar “Metodologia e referências”.

O PDF novo tem **7 páginas**, sem seção, legenda ou coluna de qualidade, com **16 referências** aplicáveis no final. O registro C119 (Guia Qualidata) continua no catálogo como `adiadaNoMvp`, sem seleção para novas exportações. IDs/SHA continuam fora do texto visível. Persistência/API de registros legados, dados técnicos do ICV e downloads existentes permanecem compatíveis. No cenário novo sem avaliação, os campos históricos de qualidade do CSV ficam vazios, sem nota fabricada.

Verificação: **25 testes backend aprovados** em preparação, prévia, exportação, serialização, bibliografia e PDF/A, com `verify` e JAR atualizado; **15 testes de Revisões** aprovados em rodada separada; **172 testes frontend** e build aprovados; **24/24 E2E** em Chrome com backend H2 descartável, nas larguras 1440, 768 e 390 px. A primeira rodada E2E teve 21 aprovações e três falhas no mesmo teste por esperar 25 pendências após o preenchimento de dois campos; a expectativa passou a 24, conforme os 26 campos ativos, e a rodada integral seguinte passou. A preservação de método de qualidade histórico oculto foi verificada durante salvamento e recarga.

As sete páginas do PDF foram renderizadas e inspecionadas; a extração de texto confirmou ausência de qualidade/Pedigree e permanência das referências como último capítulo. Python `csv`, `json` e SHA-256 conferiram os três ZIPs baixados pelo navegador: 22 linhas de CSV por pacote, campos de qualidade vazios, snapshot sem avaliações e hashes/checksums íntegros. As capturas de Exportações nas três larguras mantiveram identidade, alinhamento, ações e ausência de overflow horizontal.

## Limites atuais

HTTP usa H2 em modo PostgreSQL: não certifica PostgreSQL nativo. Chrome nas três larguras não certifica dispositivos físicos ou acessibilidade integral. PDF/A-2b não significa PDF/UA; o relatório não promete estrutura marcada. O formato próprio CSV/JSON não certifica importação ILCD/openLCA. O perfil WORKBOOK verifica compatibilidade de escopo/limite, sem recriar um arquivo XLSX. Não há CSV avulso; os CSVs integram o ZIP.

Em 06/11/2026, o responsável aprovou o relatório e autorizou o commit e o fechamento das issues #38 e #39. A melhoria #67 permanece aberta para depois do MVP. Sem push, PR, merge, deploy ou limpeza das alterações alheias. Esta entrega não certifica o MVP inteiro.
