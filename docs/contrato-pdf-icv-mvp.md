# Contrato de exportação PDF e Agricycle ICV v1

Contrato corrente das issues [#38](https://github.com/moments342/AgriCycle-Calc/issues/38) e [#39](https://github.com/moments342/AgriCycle-Calc/issues/39), atualizado em 12/12/2026. Substitui o inventário de lacunas do levantamento #18, anterior à implementação de Inventários, Revisões, Ciclos e contribuições canônicas. Evidências e limites ficam em [issues-38-39](implementacao/issues-38-39.md).

## Modelo e fonte dos dados

Uma Exportação pertence à Revisão finalizada de um Inventário de uma Fazenda. Gerar exige a Revisão oficial corrente exata e sua versão esperada. Correção em rascunho não substitui o oficial nem altera entregas emitidas. Downloads históricos permanecem autorizados após outra finalização.

A geração lê o registro imutável de `finalizacoes_revisao`, os documentos dos Ciclos dessa Revisão e os Snapshots já preservados nesse registro. Não executa motores nem recalcula emissões. Contexto cadastral e catálogos são os congelados na Revisão.

`ExportacoesService` monta uma vez os bytes de `snapshot.json`, persistidos em `exportacoes_inventario`. PDF e ICV são gerados a partir desses mesmos bytes; `snapshotSha256` permanece no registro técnico e no ICV, sem ser impresso no PDF. Seus bytes finais também são persistidos; download não os renderiza de novo. Nova geração cria outra identidade; repetir o mesmo comando idempotente retorna a original.

O campo histórico `exportacaoDisponivel` da finalização não é um indicador dinâmico de geração: registros anteriores não são reescritos. A tela utiliza preparação da exportação e listagem de artefatos.

## Prontidão e permissões

- Somente o Assistente responsável, ativo, sem senha temporária e com acesso de edição gera. Administrador consulta/baixa; outro responsável não lista nem baixa.
- Projeto, Fazenda ou Inventário bloqueados/arquivados não admitem nova geração; a consulta histórica mantém as permissões existentes.
- A Revisão deve estar finalizada, sem bloqueios globais, com pelo menos uma contribuição numérica válida. Zero calculado permanece válido; ausência não vira zero.
- A exportação dispensa preparação manual: os formulários de metadados e fluxo de referência foram retirados por decisão de produto em 08/11/2026. Campos antigos ausentes ou incompletos não bloqueiam novas exportações, inclusive de Revisões já finalizadas. A prontidão continua dependendo da Revisão oficial atual, dos resultados válidos e das permissões.
- As referências são obtidas dos Documentos agrícolas congelados dos Ciclos selecionados: identidade do Ciclo, código/nome da cultura e produção real em kg, somando apenas parcelas de produção distribuída do mesmo Ciclo. Culturas e Ciclos distintos permanecem separados, sem massa global fictícia ou rateio. Os campos manuais antigos são preservados nos registros, nas cópias/correções e no snapshot, mas não definem as referências das novas exportações. A API aceita esses campos conhecidos por compatibilidade; `campos` e `pendencias` da preparação ficam vazios.
- A avaliação de qualidade foi adiada para depois do MVP na [melhoria #67](https://github.com/moments342/AgriCycle-Calc/issues/67): notas Pedigree, comentários de avaliação, tipo de dado, incerteza e método de qualidade não são solicitados nem exigidos. Os registros históricos continuam preservados.
- Revisão/versão divergente: 409. Recorte inválido ou preparação incompleta: 422. Falha reverte a criação inteira, sem artefato parcial ou recibo de sucesso.

## Escopo e módulos

O Centro de exportações oferece Fazenda, cultura, Talhão e Ciclo. Fazenda/todos os módulos são o padrão. Cultura/Ciclo usam identidades presentes na Revisão autorizada.

Os resultados canônicos atuais são do Ciclo. Talhão pode ser exportado quando o Ciclo incluído pertence exclusivamente a ele. Ciclo com vários Talhões exige exportar o Ciclo completo: não há rateio pela área nem reconstrução dos motores por subexecuções. Recorte vazio ou externo à Revisão é rejeitado.

Módulos: `IDENTIFICACAO`, `PRODUCAO`, `INSUMOS`, `RESULTADOS`, `METODOLOGIA`, `RASTREABILIDADE`. INSUMOS, RESULTADOS, METODOLOGIA e RASTREABILIDADE controlam seções do PDF. INSUMOS e RESULTADOS também filtram linhas do CSV. METODOLOGIA corresponde a metodologia e referências, sem avaliação de qualidade no MVP. Identificação técnica, fluxo de referência, contexto, Snapshots, registros históricos de qualidade e evidência de auditoria permanecem no envelope técnico do ICV. Omitir módulo não é mecanismo de confidencialidade nem dispensa completude global dos campos ativos.

Perfil padrão `CANONICO`; a API admite `WORKBOOK`, revalidando cinco identidades distintas de resíduos no recorte, sem truncamento. Operações e Resíduos sólidos continuam congelados no percurso atual. A exportação não reativa resultados históricos nem promete reproduzir uma planilha Excel.

### Insumos por Talhão

Com o módulo INSUMOS, o PDF e o `fluxos.csv` apresentam uma linha por aplicação informada, mantendo a quantidade e a unidade declaradas. Aplicações do mesmo produto permanecem separadas. Registros marcados como “Não ocorreu” ficam fora da lista.

- Na etapa consolidada, as entradas pertencem ao Ciclo inteiro e aparecem uma única vez. Em Inventários com Talhões, o PDF identifica esse escopo como “Ciclo inteiro”. No CSV, a linha só recebe `talhao_id` quando o Ciclo pertence a um único Talhão.
- Na etapa distribuída, cada entrada vem do recorte do respectivo Talhão, inclusive em safras de um único Talhão. O PDF mostra o nome preservado na Revisão e o CSV registra o `talhao_id` do recorte. A identificação não implica rateio de resultados.

## Conteúdo mínimo do PDF

- PDF/A-2b, A4, idioma `pt-BR`, identificação FINAL, Fazenda, período, Revisão, escopo, organização territorial, autoria e data UTC.
- Produção de referência por Ciclo obtida dos dados agrícolas, com produto e massa real. Insumos declarados aparecem quando o módulo INSUMOS é selecionado. A descrição da normalização registra o uso da área e da produção do próprio Ciclo, sem criar uma regra metodológica a partir de texto livre.
- Resultados por substância, compartimento, subcompartimento e base temporal; remoções separadas das emissões. Sem total genérico de CO2e.
- Nitrato técnico separado da quantidade LCI; não são somados. NOx da queima não vira NO2 nem se fundem massas de períodos incompatíveis para reproduzir linhas antigas do workbook.
- “Metodologia aplicada” apresenta os modelos efetivamente registrados nos Ciclos, suas bases metodológicas e os números das referências bibliográficas selecionadas. METODOLOGIA controla bases, referências e informações complementares históricas válidas; RASTREABILIDADE controla a apresentação das versões. O capítulo “Referências e fontes” acompanha METODOLOGIA. Não há seção vazia nem novo preenchimento manual. O PDF do MVP não apresenta avaliação de qualidade, coluna/legenda Pedigree ou método de avaliação. A bibliografia usa as citações completas dos motores atuais do recorte e as fontes complementares anteriormente declaradas; a referência específica de qualidade está adiada. Referências a planilhas, abas, células e códigos internos de catálogo não aparecem no texto visível. A proveniência integral continua preservada no snapshot e no ICV.
- Responsável, data de emissão e número da Revisão em qualquer composição; versões dos motores no módulo RASTREABILIDADE. IDs técnicos da Exportação/Inventário/Revisão e SHA-256 não aparecem no texto do PDF, permanecendo no registro e nos arquivos técnicos do ICV.

Títulos e chamadas usam terminologia técnica e descritiva, sem analogias ou construções promocionais. A nota “Lixiviação de nitrato”, ligada ao respectivo Ciclo, distingue “Fluxo de nitrato do inventário” e “Total técnico de nitrato” e proíbe sua soma. “Como ler este relatório” reúne os critérios de apresentação, incluindo unidades, precisão, bases temporais, remoções, zero e ausência.

Renderer PDFBox **3.0.8**, fontes locais Noto Sans Regular/Bold incorporadas e perfil sRGB. Geração sem rede. **veraPDF 1.30.3**, perfil PDF/A-2b, valida antes da persistência; falha reverte o comando. Assinatura `%PDF-` isolada não certifica conformidade.

Tabelas repetem cabeçalho ao mudar de página; as de fluxos também identificam Ciclo e grupo ambiental na continuação. Linhas comuns permanecem inteiras; textos maiores que uma página continuam sem truncamento. Cabeçalhos e nomes extensos quebram linha. Substituições tipográficas de glifos ficam desativadas para que o texto continue copiável com caracteres literais, inclusive sequências `ff`. Caracteres sem glifo são identificados por código Unicode.

A apresentação segue o modelo visual aprovado como referência em 09/11/2026: abertura com nome do Inventário, Fazenda/Região, Revisão e data UTC, faixa de contexto e até seis destaques ambientais por Ciclo. Cada destaque conserva substância, unidade, ambiente, direção e base temporal; não representa um indicador agregado ou saldo de carbono. Com um único Ciclo, área e produção da abertura pertencem a ele. Com vários, a abertura informa a quantidade de Ciclos e a normalização por produto, sem somar culturas ou áreas potencialmente sobrepostas.

As seções seguintes apresentam escopo e dados declarados, produção de referência automática, insumos, inventário de fluxos, metodologia/rastreabilidade e referências. A numeração acompanha as seções realmente presentes. O número de páginas cresce com os Ciclos, tabelas e textos: cinco páginas no exemplo de um Ciclo não é um limite do relatório. Logo oficial, verde para emissões, azul para remoções e rótulos escritos, hierarquia de títulos, linhas alternadas e rodapés compõem a apresentação. Não há marca BR-CALC, código documental sequencial fictício ou atribuição automática de responsabilidade técnica; a autoria corresponde ao responsável pela emissão registrado.

As tabelas ambientais são separadas por Ciclo e por ambiente: remoções do ar como entradas ambientais, emissões ao ar, água com seu subcompartimento e solo agrícola/natural. Cada fluxo conserva unidade e base temporal, com total, quantidade por 1 ha e por 1 kg de produto. PDF e CSV compartilham `PacoteIcv.normalizar`: quantidade absoluta dividida pela área de atividade e pela produção real em kg, escala 12 HALF_UP. A normalização não anualiza o Ciclo, não altera fórmulas dos motores e não soma substâncias nem períodos. Os insumos conservam quantidade e unidade declaradas, sem conversão automática para massa total.

Resultados ambientais usam nomes legíveis, vírgula decimal e ponto de milhar. O PDF usa a mesma precisão nos destaques e nas tabelas. O arredondamento é `HALF_UP`.

- **Com talhões**, os números decimais têm duas casas. Para que fluxos positivos pequenos não apareçam como `0,00`, a notação científica começa abaixo de `0,01`. Por exemplo, `0,002868` aparece como `2,87 x 10^-3`.
- **Sem talhões**, a apresentação usa até três algarismos significativos e notação científica abaixo de `0,001`.

O teste dos limites considera o número arredondado a três algarismos significativos. Nos dois modos, valores a partir de `1.000.000` usam notação científica. Se a massa absoluta for positiva e a normalização de 12 casas resultar em zero, o PDF indica `< 1,00 x 10^-12`. Um zero calculado real aparece como `0,00` com talhões e `0` sem talhões. O CSV e o snapshot conservam suas regras de precisão e valores, sem arredondamento adicional. Produção e insumos mantêm as unidades declaradas, com duas casas nos inventários com talhões e até seis casas nos demais.

As tabelas ambientais apresentam fluxo, **Base**, unidade, **Total na base indicada**, Por 1 ha e Por 1 kg. Bases anual, de Ciclo e de evento permanecem explícitas em linhas e destaques; o cabeçalho não trata resultados anuais como “Total do ciclo”. Fórmulas químicas usam algarismos comuns compatíveis com as fontes incorporadas. Não há avaliação de qualidade ou soma automática de substâncias.

Abertura, cabeçalhos e rodapés usam o logo oficial do projeto no lugar do nome digitado. Os cabeçalhos têm fundo branco, contínuo ao fundo da imagem. O recurso local `exportacao/agricycle-logo.png` deriva do `agricycle-logo.svg` da raiz, rasterizado em seis vezes a resolução original e com fundo branco, preservando proporção e cores. A imagem é incorporada e reutilizada no PDF, sem carregamento de rede.

Metadados históricos válidos, quando presentes e selecionados, aparecem como informações complementares, sem método de qualidade e sem placeholders. O último capítulo é “Referências e fontes”, quando selecionado. O bloco “Controle do documento” encerra a entrega com autoria, emissão UTC, Revisão e formato; versões dos cálculos pertencem à metodologia/rastreabilidade. UUIDs e hashes ficam somente nos dados técnicos. A diagramação não altera as quantidades, bases temporais ou arquivos técnicos. No manifesto, `metadataDataset` conserva um objeto vazio quando não há metadados registrados, mantendo compatibilidade com Agricycle ICV v1.

Novas exportações congelam `fluxosReferencia` no snapshot e no manifesto: uma referência por Ciclo incluído, com `cicloId`, `codigo`, `nome`, `produto`, `quantidade`, `unidadeSi`, `regraAlocacao` descritiva e `origem=DOCUMENTO_AGRICOLA`. `quantidade` é a produção real em kg, não uma quantidade livre usada para modificar os cálculos. O campo singular `manifest.fluxoReferencia` espelha a referência quando há um único Ciclo; com vários, permanece um objeto vazio e a lista plural é a autoridade. Os schemas locais foram ampliados para essa representação; consumidores que liam só o campo singular devem usar a lista plural para múltiplos Ciclos. Entregas antigas conservam seus bytes e formatos originais.

`bibliografia-v1.json` contém as citações bibliográficas de origem, com edição/ano preservados e somente normalização de espaços e hífens para apresentação. A seleção inclui as fontes dos motores `ATUAL` com Snapshot; motores `NAO_APLICAVEL` e referências marcadas `adiadaNoMvp` não acrescentam citações. Cada nova exportação congela versão, citações selecionadas e proveniência em `snapshot.json.bibliografia`, sob o mesmo SHA-256 dos demais dados. A atualização futura do catálogo não modifica entregas já persistidas. A bibliografia descreve as bases metodológicas; não transforma as fontes metodológicas em evidência de medição dos insumos do cenário.

## Conteúdo mínimo do pacote ICV

Formato próprio **Agricycle ICV v1**, `application/zip`. Não declara ILCD, EcoSpold nem importação direta em openLCA.

| Arquivo | Conteúdo |
| --- | --- |
| `manifest.json` | Schema `agricycle.icv.manifest/v1`: identidade, autoria, contexto da Revisão, seleção, metadados, referência, Ciclos, motores, consolidação, descritores de tabelas/arquivos. |
| `snapshot.json` | Schema `agricycle.export.snapshot/v1`: contexto, documentos, contribuições, consolidação, qualidade, Snapshots, resultados brutos do escopo e bibliografia selecionada nas novas exportações. |
| `fluxos.csv` | Fluxos elementares quando RESULTADOS está selecionado; produção real como referência; entradas declaradas quando INSUMOS está selecionado. |
| `declaracoes.csv` | Declarações ativas sem projeção; no percurso atual contém só cabeçalho, pois resíduos estão congelados. |
| `checksums.sha256` | Hash dos quatro arquivos acima: `sha256  nome`, sem incluir a si mesmo. |

Os [schemas locais](../Backend/src/main/resources/exportacao/) são validados durante a geração por `ContratoExportacao`: tipos, campos obrigatórios, enumerações, mínimos numéricos, comprimento e tamanho mínimo de listas. O validador implementa somente os termos desses schemas locais, sem resolução de rede ou schemas do cliente. Validação ambiental/completude é adicional.

O manifesto lista hashes/tamanhos somente dos três payloads snapshot/CSVs. Hashes finais de PDF/ZIP ficam no registro externo e na API. Não há hash autorreferente.

### CSV e normalização

UTF-8, cabeçalho obrigatório, vírgula, decimal com ponto, CRLF; campos entre aspas e aspas internas duplicadas. Vírgulas/quebras internas são preservadas. Textos são dados literais; o contrato de integração não transforma texto em fórmula de planilha.

Colunas fixadas em `PacoteIcv.COLUNAS`, descritas no manifesto: identidades da Exportação/Revisão/Ciclo/Fazenda/Talhão/cultura, período, motor/versão/Snapshot, identidade dimensional, quantidade/unidade/base original, normalizações, referência/alocação, qualidade, proveniência e hashes.

As colunas históricas de qualidade permanecem no contrato CSV para compatibilidade: ficam vazias quando não existe avaliação e só preservam valores já registrados. O MVP não preenche notas, incerteza ou justificativas automaticamente. Registros legados e as APIs de persistência existentes são mantidos por compatibilidade; não há formulário ativo de avaliação nem bloqueio por sua ausência.

- `BigDecimal`, sem conversão para `double`, serialização em notação simples da quantidade persistida.
- Normalização divide massa absoluta por área de atividade ou produção real em kg do mesmo Ciclo: 12 casas, HALF_UP. Base ausente, incompatível ou não positiva impede a saída afetada.
- Referência representa a produção real do Ciclo, de t/kg para kg, incluindo produção distribuída explicitamente declarada.
- As colunas `fluxo_referencia_*`, `produto_referencia` e `regra_alocacao` vêm da referência automática do Ciclo da linha. Campos manuais históricos não substituem essa identificação. Entrada agrícola conserva quantidade/unidade declarada, inclusive kg/ha; sem inventar massa total, normalização ou emissão.
- Campos não aplicáveis ficam vazios; ausência não recebe zero, fator ou mapeamento fabricado.
- Apenas contribuições canônicas validadas. Erros, NaN, infinito e placeholders em campos publicados são rejeitados.
- CO2 capturado positivo com `REMOCAO_DO_AR`; nitrato usa a quantidade LCI. Não se duplicam totais e componentes.
- Detalhes técnicos e referências automáticas permanecem no snapshot, inclusive evidência bruta de execução.

`entrada_sha256` protege a serialização JSON compacta UTF-8 do Documento agrícola do Snapshot; `resultado_sha256` protege a do seu resultado bruto. Usam a ordem de campos preservada no snapshot, Unicode literal e decimais em notação simples. São hashes dessas representações documentais; contexto da Revisão e adaptações também ficam preservados no envelope.

## API

Namespace real `/api/trabalho`, com autenticação da aplicação:

```text
GET  /revisoes/{revisaoId}/exportacoes/preparacao
POST /inventarios/{inventarioId}/exportacoes
GET  /inventarios/{inventarioId}/exportacoes
GET  /exportacoes/{exportacaoId}
GET  /exportacoes/{exportacaoId}/arquivos/ICV
GET  /exportacoes/{exportacaoId}/arquivos/PDF
```

```json
{
  "revisaoId": "UUID da Revisão oficial",
  "versaoEsperada": 12,
  "chaveIdempotente": "UUID da tentativa",
  "escopo": "CULTURA",
  "selecao": "maize",
  "modulos": ["IDENTIFICACAO", "PRODUCAO", "RESULTADOS"],
  "perfil": "CANONICO"
}
```

POST síncrono/transacional devolve identidade, recorte, módulos, autor, data e hashes/tamanhos; gera auditoria `GERAR_EXPORTACAO`. Mesma chave com outro conteúdo: 409. O download confere integridade e devolve MIME, `Content-Disposition: attachment`, tamanho, ETag SHA-256, `Cache-Control: private, no-store`. Sem URL pública ou consulta a entidades mutáveis para reconstruir arquivo.

## Critérios de aceitação

1. PDF e ICV são gerados dos mesmos bytes de snapshot, cujo hash é preservado no registro técnico/ICV sem impressão no PDF.
2. Downloads repetidos preservam bytes/hashes; nova composição tem outra identidade.
3. Cadastro ou Revisão corretiva não alteram entregas antigas.
4. Rascunho, preparação incompleta, conflito, recorte inválido e falta de autorização não geram arquivos parciais.
5. CSV conserva precisão, texto multilinha e regras canônicas; hashes verificáveis sem banco vivo.
6. Módulos afetam PDF/CSV, mantendo envelope e referência obrigatórios.
7. Escopos respeitam propriedade/identidade, sem rateio inventado.
8. PDF valida como PDF/A-2b; exemplos curtos/extensos renderizados e inspecionados.
9. Interface exercita geração/download/histórico em 1440, 768 e 390 px.

## Fontes oficiais

- [Apache PDFBox](https://pdfbox.apache.org/3.0/dependencies.html): componentes de geração.
- [veraPDF Java](https://docs.verapdf.org/develop/): parser, validador e dependência Jakarta.
- [RFC 4180](https://www.rfc-editor.org/rfc/rfc4180.html) e [RFC 8259](https://www.rfc-editor.org/rfc/rfc8259.html): CSV/JSON.
- [Noto Fonts](https://github.com/notofonts/noto-fonts): bytes incorporados e licença OFL versionados em `Backend/src/main/resources/exportacao`.
