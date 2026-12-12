# Issue 35: prévia e preparação das entregas

Base da implementação: `faa86b31c0834f2efda22817908c9031d7715253`, branch `main`.
Escopo: implementação e verificação local da issue 35. Finalização, geração PDF/ICV e publicação remota pertencem a outras entregas.

## Contratos

- `GET /api/trabalho/revisoes/{id}/previa`: mantém as contribuições, declarações e detalhes existentes; acrescenta identidade da Revisão, contagens, subtotal validado, estimativas provisórias, exclusões, últimos sucessos desatualizados e orientação numérica. Filtros opcionais: `cicloId`, `motor`, `produto`; `motor=DECLARACOES` seleciona declarações. Bloqueios de publicação permanecem globais mesmo com filtro.
- Consolidação usa código e versão semântica, substância, tipo, região, compartimentos, direção, unidade e base temporal. Somente contribuições canônicas, atuais e validadas entram. Projeções legadas e diagnósticos não são somados. O contrato de resíduos da ADR 0029 preserva identidades próprias, mesmo com nomes iguais.
- Dimensões obrigatórias ausentes são excluídas do subtotal. Resíduos manuais mantêm sua versão de referência própria, conforme a ADR 0029, sem fabricar catálogo ou versão semântica de substância. Zero satisfaz a orientação numérica apenas quando calculado.
- Indicadores são recalculados dos absolutos, por produto e alocação. Uma mesma base do Ciclo é contada uma vez por grupo; bases divergentes no mesmo Ciclo ficam sem normalização. Não há conversão automática entre bases anuais, eventos e Ciclos, nem rateio de contribuição consolidada para Talhões. Os recortes reais permanecem nos detalhes do cálculo.
- Para bases anuais e de evento, períodos congelados diferentes ficam em totais separados. Nos metais, a consolidação compara também o ano agrícola (`anoReferencia`) quando declarado, mesmo que as datas dos Ciclos coincidam. No ano civil, as datas seguem identificando o período também para registros históricos. A consolidação não aplica rateio por dias.
- Quando dois ou mais Ciclos têm cálculos atuais de metais no mesmo Talhão e na mesma referência anual, a prévia identifica os Ciclos e orienta a conferir aplicações, colheita e erosão. O aviso não altera as quantidades. O PDF identifica o ano agrícola junto às datas de cada Ciclo e o pacote ICV preserva a referência nas contribuições e nos totais de `snapshot.json`.
- `GET/PUT /api/trabalho/revisoes/{id}/preparacao-entrega`: metadados gerais e fluxo de referência. Campos do manifesto no contrato PDF/ICV, incluindo fonte, coberturas, representatividade, referências, metodologia e produto/unidade. Textos incompletos são preservados e a completude é derivada separadamente.
- `PUT /api/trabalho/revisoes/{id}/qualidade/{contribuicaoId}`: cinco notas Pedigree, comentário, fonte, tipo e incerteza por contribuição. A avaliação preserva a contribuição e o contexto exatos; não é transferida para resultado recalculado.
- Migração V15: registros de preparação versionados e imutáveis em `preparacao_entrega`. Os comandos incrementam a versão compartilhada da Revisão e usam autorização, somente leitura, idempotência e auditoria existentes. Dados de preparação não alteram as entradas nem invalidam cálculos.
- `preparacaoCompleta` representa somente completude de metadados e avaliações presentes, não prontidão global, finalização ou autorização para exportar. Uma revisão sem contribuição continua com `SEM_CONTRIBUICOES_NUMERICAS` na prévia.

## Fontes e decisões

Contratos das issues 14, 17 e 18, ADRs 0023 e 0029, além dos adaptadores canônicos já implementados. Fórmulas dos motores permanecem intactas.

A escala inteira de 1 a 5 da Pedigree Matrix foi conferida na tabela 10.4 do [Data quality guideline for the ecoinvent database version 3](https://support.ecoinvent.org/hubfs/Knowledge%20Base/Database/Fundamentals/dataqualityguideline_ecoinvent_3_20130506.pdf). Os cinco eixos e o comentário vêm do contrato local, que rastreia `BR - LCI!F:K`. Nenhuma nota padrão é aplicada. O cadastro de incerteza é declarativo; não infere uma distribuição ou parâmetros estatísticos das notas.

## Verificação

Fronteiras: HTTP público e Chrome real em desktop, tablet e 390 px.

- TDD: teste de consolidação falhou por subtotal inexistente; implementação passou com 94,5 kg NH3, 6 ha e 26 t, razão 15,75 kg/ha e 0,003634615385 kg/kg. Valores literais independentes, sem média de indicadores.
- TDD: salvamento de metadados falhou por endpoint ausente e passou após persistência e API. Filtro falhou por incluir os dois Ciclos e passou incluindo somente o zero legitimamente calculado do Ciclo selecionado.
- HTTP verifica retomada, autoria, conflito, idempotência, isolamento de responsável, administrador somente leitura, arquivamento, notas inválidas e vínculo de contribuição de outra revisão.
- Estados históricos não produzidos por comandos públicos atuais usam fixtures na fronteira de banco, com asserções exclusivamente HTTP. Não foram adicionados comandos de reabertura/recalculo da issue seguinte.
- Navegador verifica metadados incompletos, pendências navegáveis, salvamento ao mudar de área, filtros, rastreabilidade, cinco notas e retomada. Capturas locais em `.scratch/issue35-*`.

- Suítes completas: backend 357 testes, Vitest 105 testes e Playwright 147 percursos, todos aprovados. Build TypeScript/Vite aprovado. Persistência exercitada em H2 no modo PostgreSQL; PostgreSQL nativo não foi executado nesta rodada.
- Revisão Standards: controles alinhados ao sistema visual existente e rótulos de produto/autoria exibidos por nome. As heurísticas de coesão de serviços foram registradas, sem expansão para refatoração geral.
- Revisão Spec: corrigidos zero declarado, versão da referência manual, chave incompleta, situação após reabertura e separação de períodos anuais/eventuais. Regressões HTTP reproduziram chave incompleta e situação incorreta antes da correção. Um teste adicional também reproduziu overflow de nota inteira, agora rejeitado com HTTP 422.
- Os revisores independentes confirmaram a resolução dos achados Standards e dos cinco comportamentos Spec. A ressalva de nomenclatura foi atendida preservando `versaoMapeamento` e `versaoReferencia` no total manual e na tipagem pública.

Após as correções, passaram novamente o build, os 34 testes HTTP de prévia/conclusão/resíduos (incluindo os 8 da issue 35) e os 12 percursos Chrome de preparação/resíduos nos três tamanhos. Os percursos novos conferem também os literais 17,82 kg NH3, 8,91 kg/ha e 0,00297 kg/kg. Capturas finais de desktop e celular foram inspecionadas, com controles legíveis e sem transbordamento horizontal nos percursos verificados.

## Validação nativa no PostgreSQL e autorização de publicação

Em 24/09/2026, após o commit de implementação `e573ad1`, o usuário autorizou validar PostgreSQL, fazer push, fechar a issue e atualizar o Trello.

- PostgreSQL local **18.4**, em banco exclusivo e inicialmente vazio: as **15 migrações Flyway**, incluindo V15, foram aplicadas com sucesso. A leitura direta após encerrar a aplicação confirmou os registros versionados de metadados/qualidade e as respectivas ações de auditoria.
- **34 testes HTTP aprovados**, sem falhas, erros ou ignorados: 8 de `Issue35PreviaIntegrationTest`, 7 de `Issue34ResiduosIntegrationTest`, 2 de `ResiduosSolidosIntegrationTest` e 17 de `ConclusaoCicloIntegrationTest`. Evidência local: `.scratch/issue35-postgres-final.log` e `.scratch/issue35-postgres-evidence.txt`.
- A primeira execução encontrou uma limitação da fixture de rollback: o gatilho Java era exclusivo do H2. A simulação foi substituída por uma restrição SQL temporária, restrita ao Ciclo do teste e removida em `finally`. As mesmas asserções HTTP comprovam rollback integral e repetição idempotente; os 17 testes de conclusão passaram também no H2 após a mudança. Nenhum código de produção precisou mudar para o PostgreSQL.
- O Flyway empacotado avisa que sua faixa testada vai até PostgreSQL 17. A execução em 18.4 acima é evidência empírica desta entrega; não altera a declaração de suporte da biblioteca.
- A senha foi fornecida somente ao ambiente dos processos de validação, sem inclusão em arquivos ou commits. Os bancos temporários de validação são removidos ao terminar; os bancos existentes são preservados.
