# Issue #45: Cálculos anteriores

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/45. Base local: `9b7cb43e812fdba4152a7059215407495d2415e1`.

## Percurso anterior e problemas reproduzidos

`App → MeuTrabalho → anteriores` renderizava `Shell`, a aplicação P0.3 inteira, fora de `mt-app`. `EmissoesView` inicializava `cadastros[0]`, mantendo `talhaoId` e `tipoCalculo` separados. A listagem de resultados não selecionava registros. O formulário misturava criar, editar, salvar e calcular. APIs: `GET /api/emissoes/cadastros`, criação por Talhão/data, `PUT entrada-*`, `POST calcular-*` e `/calcular`. `AcessoProduto` permitia apenas usuários do produto; o Administrador não podia consultar nesse percurso.

`CatalogoCalculosEmissao` usava área do Talhão e produtividade atual da Fazenda. A leitura de Carbon Uptake/N₂O preparava novamente o perfil cultural a partir do Talhão atual. `EmissaoWorkflow` retornava apenas o resultado ativo; snapshots anteriores continuavam no banco, sem uma consulta na tela. A edição substituía `entrada_json`. Nomes no cadastro vinham dos vínculos atuais, embora os resultados tivessem nomes congelados.

RED HTTP: rota dedicada ausente; depois, tentativa de enviar outro tipo era ignorada pelo desserializador. RED navegador: destino sem título/estrutura atual e sem consulta explícita. Na ampliação, mudar somente o hash para um ID inexistente mantinha a consulta anterior; a correção acompanha mudanças do endereço pelo mesmo guard de saída e mostra 404 sem substituição. Logs locais `.runtime/issue45-*`.

## Contrato implementado

- `GET /api/trabalho/calculos-anteriores`: listagem acessível ao responsável e ao Administrador, incluindo arquivados, com identificação congelada quando existente. Sem snapshot, informa que a identificação é atual e não histórica.
- `GET /api/trabalho/calculos-anteriores/{id}`: lê entradas e todos os resultados brutos, ativos e substituídos, sem normalizar, calcular ou preencher lacunas. Cada snapshot conserva seu tipo, contexto, entrada e resultado. Um ID inacessível retorna 404 sem escolher outro registro.
- `POST /api/trabalho/calculos-anteriores/{id}/execucoes`: comando atômico com versão, chave idempotente, motivo, contexto explícito e entrada do tipo fixo do registro. Nova linha imutável em `execucoes_calculos_anteriores` (Flyway V17), mantendo os cadastros e resultados P0.3 intactos. Inclui identificação de origem, autor e instante. Bloqueio de linha serializa comandos do mesmo cadastro; versão antiga e chave reutilizada com conteúdo diferente retornam 409.
- A nova execução é avulsa. Não cria Projeto, Fazenda, Inventário, Revisão, Ciclo, contribuição ou resultado oficial. Não entra nos dashboards P0.3 nem na prévia de Inventários.
- Tipo e Talhão não são seletores de edição. O registro é selecionado por uma ação explícita; o formulário nasce somente em Preparar nova execução. Navegar/consultar não calcula. Saída e troca de registro tratam rascunho pendente; erro mantém dados e permite repetir a tentativa. Recarga preserva o ID no endereço.
- O comando informa o tipo esperado; alteração concorrente pelo endpoint antigo é rejeitada. Amônia exige confirmação explícita de todas as aplicações e de ausência de uso nas listas vazias. O editor reutiliza somente entradas da última execução do mesmo tipo.
- Quantidades entram e saem como texto decimal, sem conversão para `Number` no formulário ou na leitura dos snapshots. A exibição usa vírgula decimal; o armazenamento mantém os valores. Instantes novos incluem fuso UTC, exibido no horário do navegador; instantes antigos sem fuso são identificados como tais.
- Execuções e consultas detalhadas administrativas geram auditoria. Administrador não executa; usuário de outro responsável recebe 404. Sessão de conta desativada é bloqueada pelo filtro de autenticação existente. Administrador conserva consulta dessa conta, sem alteração dos dados.

## Decisão de compatibilidade

| Tipo | Ação neste percurso | Motivo/contrato |
| --- | --- | --- |
| Amônia | Nova execução com entradas editáveis | Reutiliza o motor canônico e normalizador de fertilizantes; aplicações explícitas, clima/pH quando aplicáveis, área e produção próprias confirmadas. |
| CO₂ fóssil | Nova execução com entradas editáveis | Reutiliza o motor canônico com massas totais em kg de calcário não dolomítico, dolomítico, ureia, UAN e UAS. Não duplica a parcela dolomítica. Área/produção explícitas. |
| Carbon Uptake | Consulta e orientação para Ciclo | O legado obtém perfil FCR da cultura atual do Talhão; Ciclo confirma produção fresca e perfil cultural versionado. |
| Nitrato, NO₂ e N₂O | Consulta e orientação para Ciclo | Dependências, resíduo cultural e contexto congelado são contratos de Ciclos; snapshots avulsos não formam grafo atual de nitrogênio. |
| Queima | Consulta e orientação para Ciclo | Categoria/resíduo, área queimada e vínculo temporal/normalização anual exigem o contrato aprovado na #42. |
| Fósforo e metais | Consulta e orientação para Ciclo | Reconciliação de aplicações, cenário de erosão, composição e fontes seguem o documento agrícola atual. |
| LUC/BRLUC | Consulta e orientação para Ciclo | Fonte externa, período, produto e geografia precisam ser confirmados no contrato atual. |
| Operações agrícolas | Consulta e orientação para Ciclo | Alocação, contexto e decomposição de Diesel BX são contratos atuais, sem terceiro componente legado. |
| PestLCI | Consulta histórica e orientação para entrada manual no Ciclo | Não executa o motor antigo por este percurso. ADR 0028 exige vetores externos manuais, precedência inicial/secundária e fatores regionais de destinos. Dose não multiplica resultados. Histórico não recebe selo de certificação. |
| Resíduos | Consulta declarativa e orientação para Ciclo | Legado não distingue natureza. ADR 0029 exige nome livre, kg/ha, natureza explícita, destino e observação; não inferir aplicação ao solo do texto, nem converter declaração sem projeção em zero. |

Essa decisão conserva edição/cálculo onde a compatibilidade é demonstrada, sem adaptar artificialmente contratos incompatíveis. Os endpoints P0.3 existentes permanecem para compatibilidade; a navegação atual deixa de oferecer sua aplicação inteira. Esta entrega não certifica esses endpoints antigos nem todos os motores.

## Oráculos e fontes

Não há alteração de fórmula. `docs/pesquisa-planilha/CO2/CO2 calcario e ureia.md`: 1.000 kg de calcário não dolomítico correspondem a 440 kg CO₂. Com 10 ha/30 t no histórico: 44 kg/ha. Com 20 ha/40 t confirmados na nova execução: 22 kg/ha e 11 kg/t. Resultados literais, não derivados do código do teste.

Amônia segue os MDs de `docs/pesquisa-planilha/amonia/`, inclusive `vinhaca.md`: 120 m³/ha com teor padrão documentado de 0,38 kg N/m³ correspondem a 16,611429 kg NH₃/ha. Branco não vira zero: todas as massas de CO₂ devem ser informadas; aplicações de amônia mantêm campos opcionais nulos e exigem quantidade/unidade. Defaults metodológicos documentados continuam identificados na memória do cálculo.

## Visual e validação

A referência é a variante A aprovada e registrada em `issue-44.md`. A integração usa o mesmo cabeçalho, navegação, superfícies, paleta, tipografia, controles e foco de Meu trabalho/flow-a. A lista identifica Fazenda, Talhão, data, tipo e situação; o detalhe separa entrada cadastrada, histórico e execução deliberada.

Ensaios HTTP e navegador usam API Spring real e persistência H2 em modo PostgreSQL, com Flyway V17. O navegador persiste pela API, recarrega e confirma o histórico pela API novamente. O banco de teste é em memória e dura o processo; não constitui ensaio de recuperação após reinício nem de PostgreSQL nativo.

A revisão independente de Standards e Spec identificou e levou à correção de: resposta tardia ao sair durante POST; precisão decimal; rótulos técnicos; fuso de instantes novos; confirmação de aplicações; reaproveitamento de entrada de outro tipo; identificação histórica na primeira execução de rascunho sem resultado P0.3. As revisões estáticas de retorno não encontraram pendências nesses achados.

Resultados finais de 25/09/2026:

| Verificação | Resultado |
| --- | --- |
| Backend completo, `mvn test` | 391 testes, 0 falhas, 0 erros, 0 ignorados; BUILD SUCCESS |
| `CalculosAnterioresIntegrationTest` dentro da suíte | 5 cenários HTTP com persistência, autorizações, histórico, tipo concorrente, validação, idempotência e oráculos |
| Frontend completo, `npm test -- --run` | 22 arquivos, 105 testes aprovados |
| TypeScript + produção, `npm run build` | Aprovado |
| Chrome: `calculos-anteriores`, `meu-trabalho`, `preenchimento-flow-a` | 57 testes aprovados, 19 por viewport; 6 específicos da issue e 51 regressões |
| Revisão independente Standards e Spec | Achados corrigidos e revalidados por inspeção estática; sem pendência concreta reportada |
| `git diff --cached --check` | Sem erro de whitespace; inclusão seletiva dos arquivos da issue |

O navegador demonstra seleção entre CO₂ e amônia em Fazendas/Talhões diferentes, filtros/vazio, foco e teclado, edição explícita dos dois tipos, ausência confirmada de aplicações, erro de rede com repetição, bloqueio de saída durante POST, confirmação de saída por menu/endereço, recarga, link de acesso ao conteúdo sem perder o ID, 404 sem fallback e retorno a Meu trabalho. A leitura pela API confirma entrada de ureia `0.0000000000000001` preservada e o histórico de CO₂ de 44 kg/ha coexistindo com a nova execução de 22 kg/ha. Os arredondamentos dos resultados continuam sendo os do motor canônico.

[Capturas e análise visual](evidencias-issue45/README.md): 15 PNGs, cinco estados em cada viewport, com inspeção visual e razões de contraste registradas. A verificação não certifica motores antigos incompatíveis, todos os leitores de tela, PostgreSQL nativo ou recuperação após reinício do banco.

Logs locais finais: `.runtime/issue45-backend-final.log`, `.runtime/issue45-vitest-verified.log`, `.runtime/issue45-build-verified.log`, `.runtime/issue45-browser-verified.log`. A implementação e as evidências são locais; nenhuma publicação, fechamento de issue ou sincronização de tracker faz parte desta entrega.
