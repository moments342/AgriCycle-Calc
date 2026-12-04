# Municípios nas Fazendas

O cadastro passa a solicitar Estado (UF) e Município, com busca opcional por nome sem distinguir acentos. O código IBGE identifica o Município; a mesorregião da tabela determina a Região fatorial, sem escolha adicional do usuário. Os fatores continuam sendo os do catálogo regional existente, sem interpolação ou novos valores municipais.

## Fonte e correspondência

`Backend/src/main/resources/municipios-br-ibge.csv` transcreve os 5.571 registros e as dez colunas de `Municipios_Brasil_Mesorregioes_Microrregioes_IBGE.md`, fornecido pelo usuário em 01/12/2026. A tabela informa como fonte a API de Localidades do IBGE e registra o complemento SUDECO/FCO 2025 para Boa Esperança do Norte (5101837). Essa observação permanece no catálogo. Não há consulta externa durante o cadastro.

As 137 mesorregiões correspondem ao catálogo regional atual. A correspondência usa os nomes canônicos normalizados apenas quanto a acentos, caixa e pontuação; ela exige nível MESORREGIAO, inclusive para Distrito Federal, e falha ao iniciar se faltar referência ou houver código duplicado. O conteúdo municipal é versionado por SHA-256.

## Persistência e compatibilidade

- `GET /api/trabalho/municipios` fornece os Municípios com UF, hierarquia, códigos IBGE, observação, Região derivada e versão do catálogo.
- O formulário envia `municipioId` na criação da Fazenda. A API resolve a Região no servidor e rejeita Município inválido ou Região conflitante. `regiaoId` e `/regioes` permanecem disponíveis para compatibilidade com clientes anteriores; o formulário atual não usa essa escolha.
- V19 acrescenta `municipio_id`, sem atribuir Municípios a Fazendas anteriores nem reescrever contextos, resultados ou entregas históricas.
- Novas Revisões congelam o retrato municipal completo junto da Região e dos fatores. O contexto continua aplicando as mesmas regras de pH, solo e clima; a escolha do Município não confirma condição climática.
- Resumos da Fazenda, contexto do Inventário e novos PDFs exibem Município/UF. Cadastros anteriores são identificados como localização regional anterior, sem inventar Município.

As dimensões regionais dos resultados ambientais e a consolidação continuam identificando a referência efetiva dos cálculos.

## Verificação local

- Paridade integral dos 5.571 registros e das dez colunas entre o Markdown fornecido e o CSV incorporado.
- 33 testes de backend aprovados: catálogo municipal, cadastro municipal, Meu trabalho, Inventários, pH e PDF. A migração V19 foi aplicada no H2 de testes.
- 194 testes de frontend aprovados e compilação de produção concluída.
- Cadastro e reabertura aprovados no Chrome em 1440 × 1000, 768 × 1024 e 390 × 844. O percurso verifica busca sem acentos, ausência de resultados, troca de UF, retomada do rascunho e Município persistido após nova sessão, com capturas e verificação de largura da página.
- Capturas de desktop e celular inspecionadas. As verificações usam contas descartáveis e H2, sem alteração da base PostgreSQL de desenvolvimento.
