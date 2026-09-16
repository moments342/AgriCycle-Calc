# Issue #25: Conclusão de Ciclos e Amônia

Implementação verificada, com os 14 critérios atendidos. Base: `a3c2433cb9ee090aa0cc5ca486033bbe9673637f`.

## Fronteiras de teste combinadas antes dos testes

O próprio issue autoriza HTTP público e percursos reais de navegador. A prova começa em `POST /api/trabalho/ciclos/{id}/conclusao` e observa `GET /api/trabalho/revisoes/{id}/previa`, o Documento e seu histórico de resultados. Chrome cobre login, cadastro, retomada, conclusão e prévia em desktop, tablet e 390 px. Os motores reais e H2 são usados na integração; a migração e os comandos também são executados em PostgreSQL persistente. Sem mocks de domínio.

Comando inicial: Maven `-Dtest=ConclusaoCicloIntegrationTest#concluiUreiaEConsultaTotalCanonicoSemDuplicarComponentes test`.

Falha de infraestrutura é injetada na borda do banco H2 real por um trigger de teste que rejeita a auditoria de conclusão uma vez. Todos os efeitos e a recuperação são observados por HTTP, sem consultar tabelas como oráculo nem mockar classes do domínio.

## Fontes e decisões de integração

- Contratos #14, #16 e #17: Documento, contexto congelado, execução síncrona, transação idempotente, Snapshot imutável, contribuição canônica separada dos diagnósticos.
- `docs/pesquisa-planilha/amonia/Fertilizantes Minerais.md`: ureia, clima WARM, pH > 7, fator 210 g NH3/kg N. Catálogo congelado MAPA: N = 45%. Exemplo independente: 100 kg produto/ha contém 45 kg N/ha e emite **9,450000 kg NH3/ha**. Em 2 ha e 6 t colhidas: **18,900000 kg NH3 por Ciclo**, **3,150000 kg NH3/t**. O total entra uma única vez; parcelas são diagnósticos.
- `docs/pesquisa-planilha/amonia/Manure.md`: TAN por tipo e grupo, densidade quando necessária e fator sazonal explícito, sem inferir a estação pelas datas.
- `docs/pesquisa-planilha/amonia/vinhaca.md`: default brasileiro 0,38 kg N/m3, origem registrada, sem inferência por proximidade na planilha.
- Fórmulas dos três calculadores permanecem intactas. A composição é resolvida no catálogo congelado e a normalização é executada uma vez no motor existente; a integração preserva seus detalhes como valores canônicos para os consumidores.
- Primeira integração sem Talhões. Distribuição territorial e demais capacidades permanecem explicitamente não integradas, sem receber `NAO_APLICAVEL` artificial.
- Schema 2 acrescenta detalhes de aplicação. Documentos antigos continuam legíveis; a adoção dos campos novos em rascunho é uma nova versão auditada, sem reescrever versões históricas.

## Incrementos e evidências

1. Mineral mínimo: RED HTTP 400 ao salvar schema 2; GREEN com 9,45 kg NH3/ha, 18,9 kg/Ciclo e 3,15 kg/t. Log local `Backend/.runtime/issue25-mineral-{red,green}.log`.
2. Erro determinístico: RED 500, GREEN com Snapshot `COM_ERRO`, Ciclo concluído e nenhuma contribuição. Mínimo calculável: RED 200 indevido, GREEN 422 sem Lote/Snapshot para entradas sem integração. Não confundir este mínimo com sucesso numérico, que bloqueia apenas Finalização. O teste do trigger rejeita a auditoria após os demais efeitos e observa rollback e repetição sem duplicação por HTTP. Outro responsável, Administrador, versões concorrentes e reuso divergente da chave são rejeitados.
3. Aplicações combinadas: RED 400, GREEN com cadastro/novo login/retomada, minerais de catálogo e manual, esterco e vinhaça. Nove regressões adicionais verificam litros/lâmina/teor manual de vinhaça, kg/volume de esterco sólido, litros/volume de suíno, aves e zero legitimamente calculado. As regressões HTTP estão preservadas após a revisão.
4. Interface: RED na ausência de pH, GREEN no percurso completo em desktop/tablet/390 px, com login, preparação, aplicações, logout/retomada, perda de resposta, repetição idempotente e prévia persistida. Um segundo RED mostrou que o alias Ureia era apresentado como manual; a interface passou a reutilizar o resolvedor de catálogo já existente. Screenshots de formulário e prévia foram inspecionados; a tipografia do total foi corrigida e as medidas técnicas receberam rótulos e unidades.
5. PostgreSQL 18.4 persistente: migração V13 → V14 e duas jornadas HTTP aprovadas, mineral e combinação. A consulta administrativa inicialmente falhou porque a auditoria tentava inserir em transação somente leitura; RED e GREEN registrados e a transação corrigida. Build TypeScript e 18 arquivos/81 testes do frontend aprovados. Suítes completas de backend/Chrome aprovadas; revisões Standards/Spec (Luna Max) aprovadas.

Os 14 critérios abaixo e as verificações finais foram concluídos antes do commit e da publicação autorizados.

## Contratos implementados

- `POST /api/trabalho/ciclos/{id}/conclusao`: versão esperada do Ciclo e da Revisão, chave idempotente, responsável ativo, ancestral editável e auditoria na mesma transação.
- `GET /api/trabalho/ciclos/{id}/resultados`: Lotes, avaliações e Snapshots históricos. `GET /api/trabalho/revisoes/{id}/previa`: resultados correntes e contribuições canônicas. A autorização e a auditoria de consulta administrativa são herdadas dos agregados.
- V14 separa `ciclos.documento_versao` da versão de estado do Ciclo. Concluir avança Ciclo/Revisão sem copiar ou reescrever o Documento. Snapshots e contribuições só são inseridos, nunca alterados pelos endpoints.
- Catálogo congelado usa o mesmo resolvedor de aliases do catálogo existente, com instância restrita às composições da Revisão. Não há consulta ao catálogo vigente durante o cálculo.
- Schema 2 acrescenta detalhes de mineral/esterco/vinhaça. Schema 1 continua legível e pode ser salvo; a adoção de schema 2 gera nova versão e auditoria, sem retrocesso. A cópia de etapa preserva os detalhes e cria novas identidades.
- Quantidades originais são strings decimais. Conversões e nutrientes são os detalhes produzidos pelo motor, vinculados às identidades das aplicações; consumidores podem consultar `aplicacoesNormalizadas` e `resultado.componentes` do Snapshot atual.
- O fluxo interno `NH3_AR`, semântica 1, usa `kg`, emissão/saída para ar, subcompartimento não especificado, Região e período do Ciclo, área e produção reais. Mapeamento `amonia-nh3-ar-v1` validado pelas regressões. Não presume um identificador de catálogo externo de ICV.
- O total de NH₃ é a única contribuição canônica de Amônia. Parcelas mineral/esterco/vinhaça e aplicações são diagnósticos em kg NH₃/ha, sem nova soma no total.
- A integração deste issue é somente sem Talhões e com Amônia. Demais capacidades, distribuição territorial, reabertura/recalculo, finalização e exportação continuam nos tickets próprios. Nenhuma capacidade não integrada recebe `NAO_APLICAVEL` artificial.

## Rastreabilidade dos 14 critérios

| Critério do issue | Evidência |
| --- | --- |
| 1. Mineral mínimo e contexto congelado | `concluiUreiaEConsultaTotalCanonicoSemDuplicarComponentes`, Snapshot com Documento e contexto completos |
| 2. Adaptar sem alterar fórmula | `AdaptadorAmoniaCiclo`; calculadores de Amônia intactos; motor existente executado com catálogo congelado |
| 3. Conclusão explícita e rascunho sem motor | Teste mineral consulta histórico vazio antes de concluir; botão de confirmação e autosave separado |
| 4. Lote, avaliação, Snapshot, contribuição e auditoria atômicos | V14, `ResultadosCicloService`, teste de rollback e repetição |
| 5. Prévia atual e mapeamento independente | Literais de 9,45/18,9/3,15, um fluxo canônico, origem visível |
| 6. Erro determinístico, infraestrutura, ausência de Snapshot falso | Testes de Cattle slurry, trigger de banco e entrada sem contribuição calculável |
| 7. Capacidades ainda não integradas | Lista explícita no Lote e na prévia; bloqueio de completude |
| 8. Login até prévia, HTTP, banco persistente | Chrome 3 tamanhos, H2 HTTP, PostgreSQL 18.4/V14 |
| 9. Múltiplas aplicações e unidades | Combinação de cinco aplicações e nove regressões por unidade/origem |
| 10. Catálogo/manual e normalização única | Ureia/AN de catálogo, NPK manual, massa e N de AN no Snapshot |
| 11. Origem e unidade do N/default | Fonte MAPA/manual/AGRAMMON/BR, unidades e teor nos detalhes normalizados |
| 12. Parcelas atuais aos consumidores | `snapshotAtual.resultado.componentes`, bases explícitas nos nomes e medidas |
| 13. Diagnóstico sem dupla contagem | Testes afirmam uma contribuição mesmo com cinco aplicações; UI identifica parcelas |
| 14. Cadastro, retomada, regressões de todas as origens | Novo login por HTTP e browser, três origens e unidades reais, fórmulas preservadas |

### Oráculo numérico das aplicações combinadas

Fontes: tabelas dos três MDs de Amônia e catálogo NPK. Ureia 100 kg/ha = 9,45; AN 150 L/ha a 1200 kg/m3, N 32%, fator 41 = 2,361600; produto manual NPK 100 kg/ha, N 10%, fator 117 = 1,170000. Parcela mineral = **12,981600 kg NH3/ha**. Esterco bovino sólido 1 t/ha, sazonal 100%, TAN 0,8 kg N/t, er 0,8, cx 0,88 = **0,683886**. Vinhaça 120 m3/ha, default 0,38, TAN 0,5, EF 0,6, conversão 17/14 = **16,611429**. Soma das parcelas na escala contratada de seis casas: **30,276915 kg NH3/ha**, em 2 ha **60,553830 kg/Ciclo**. O teste usa esses literais e não recalcula a fórmula.

Vinhaça 120.000 L/ha ou 12 mm mantém 16,611429; com 100 m3/ha e teor manual 0,5 resulta 18,214286. Esterco bovino sólido 1.000 kg/ha ou 1 m3/ha a 1.000 kg/m3 mantém 0,683886. Esterco suíno líquido 2 m3/ha ou 2.000 L/ha, densidade 1.000, TAN 4,2 kg N/m3, er 0,35, c_app -0,029 e cx 0,9312 resulta 3,048935. Cama de frango 1 t/ha, TAN 10 kg N/t, er 0,65 e cx 0,82 resulta 6,472143. Quantidade zero de ureia executada resulta zero legítimo. As referências e taxas vêm dos MDs citados acima, com arredondamento contratual a seis casas.

## Correções da revisão antes da publicação

- Standards/Spec são executados por GPT-5.6 Luna em Max. A revisão detectou pH no nível errado; o ajuste agora pertence ao contexto congelado da Revisão, definido uma vez na preparação, conforme ADR 0007. Ausência de ajuste usa o pH regional sem reduzir sua precisão. Oráculo regional de Mato Grosso: pH 5,383696842944581, ureia 100 kg/ha, clima WARM, N 45%, fator documentado 198: **8,910000 kg NH3/ha**.
- O HTTP mineral falhou ao remover o solo do Documento e passou ao reutilizar o contexto da Revisão. O novo teste regional reproduziu a restrição indevida de seis casas e passou preservando a precisão da fonte. O formulário de preparação teve RED no navegador antes de receber os campos de ajuste.
- `CatalogoCalculosEmissao` executa entrada canônica com área, produtividade e catálogo congelado explícitos. `ResultadoEmissaoProjector` compartilha a projeção tipada pura com o fluxo legado; `ResultadosCicloProjector` produz o envelope e contribuição específicos do Ciclo. A transação V14 permanece própria, como exigem os contratos #14/#17 para não substituir novos agregados por cadastros legados. As fórmulas não foram alteradas.
- Proveniência de aplicação usa record tipado. A prévia mostra Ciclos em rascunho e Amônia pendente com orientação, sem Snapshot falso. A troca de vinhaça manual para padrão remove valores ocultos incompatíveis. Conclusão com resposta incerta conserva o comando e bloqueia edição/saída até confirmar a repetição idempotente.
- O limite da conclusão com Talhões aparece antes de preencher e o botão de conclusão não é oferecido nesse modo. Cadastro e retomada de rascunhos permanecem disponíveis.
- Lote agora registra `versoesCatalogos` para fatores regionais, culturas e fertilizantes. O teste HTTP reproduziu ausência do hash e passou após a gravação a partir do contexto congelado. Dezessete testes HTTP específicos aprovados; dois casos de pH manual/regional também aprovados no PostgreSQL persistente após essas correções. Chrome aprovou as três jornadas de Amônia, e TypeScript/build e os 81 testes frontend passaram.

## Verificação final

- Backend: **36 classes, 169 testes aprovados; zero falhas, erros ou ignorados**, incluindo 17 testes HTTP deste issue e as regressões dos motores e do fluxo legado. Log `Backend/.runtime/issue25-backend-final.log` e relatórios Surefire; comando terminou com exit 0.
- Frontend: **18 arquivos, 81 testes aprovados**, TypeScript e build aprovados. Logs `issue25-frontend-final.log` e `issue25-build-review-final.log`.
- Chrome instalado: **36 percursos aprovados** (12 cenários em desktop, tablet e 390 px), em 1,6 min, exit 0. Log `issue25-browser-review-final.log`. Jornada nova inclui troca de senha, pH na preparação, aplicações, nova sessão, prévia de rascunho, perda de resposta de conclusão, bloqueio de edição/saída e repetição idempotente.
- PostgreSQL 18.4 isolado/persistente: V14 aplicada; casos combinados e consultas administrativas aprovados durante a implementação. Após a revisão, dois casos adicionais (pH manual e regional) aprovados, sem falhas ou ignorados. Log `issue25-postgres-revisao-green.log`.
- Formulários e prévia inspecionados visualmente nos três tamanhos. Verificação de ausência de rolagem horizontal no percurso essencial. As fórmulas em `emissoes/amonia` não têm alterações no diff.
- Revisão Standards independente (GPT-5.6 Luna, Max): **PASS**, sem achados acionáveis após conferir os 24 arquivos staged contra a base. Correções de solo, catálogo/projector, proveniência tipada e estilo aceitas; diff sem erros de whitespace.
- Revisão Spec independente (GPT-5.6 Luna, Max): **PASS**, sem requisito ausente/parcial ou novo achado. Os quatro apontamentos anteriores foram corrigidos e conferidos no staged. A revisão aprovou contexto, execução catalogada, erros, capacidades pendentes e separação de diagnóstico/canônico.
