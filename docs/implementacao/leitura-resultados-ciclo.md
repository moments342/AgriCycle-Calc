# Leitura de resultados do Ciclo

## Escopo confirmado

Oportunidade 01 da revisão de arquitetura de 02/10/2026, sobre a base `9986e83f4c1ff041aaa691bf9971d6530a7577e3`.

- Preservar o comportamento observável; eventuais correções de divergências ficam para uma mudança separada.
- Concentrar carregamento e interpretação dos registros em um módulo interno, `LeituraResultadosCiclo`.
- Carregar somente os registros necessários à finalidade da consulta.
- Manter autorização, transações, auditoria, execução e persistência nos pontos de entrada existentes.
- Preservar contratos HTTP/JSON, fórmulas, versões de motores, documentos, histórico e estrutura do banco.

## Interface e responsabilidades

| Operação | Registros carregados | Resultado para o chamador |
| --- | --- | --- |
| `paraOrientacao` | Avaliações do último Lote | Situações interpretadas e avaliações originais para explicar erros nas dependências |
| `paraPrevia` | Último Lote de Ciclo concluído, avaliações, snapshots referenciados, últimos sucessos e contribuições elegíveis | Situação por motor, snapshot elegível, sucesso histórico separado e contribuições |
| `paraReuso` | Avaliações do último Lote; snapshots referenciados somente quando solicitados | Motores afetados diretamente e registros anteriores para reúso |

`RequisitosCalculoService` continua decidindo aplicabilidade, suficiência de dados e cobertura da orientação. A leitura usa o documento persistido sem passar por `CiclosService.obter`, preservando consultas a rascunhos incompletos e a ausência de auditoria nessa consulta.

`ResultadosCicloService` continua responsável por histórico bruto, declarações ambientais, projeções compostas, filtros, bloqueios e consolidação. O carregador de documento passado à prévia só é chamado quando existe Lote elegível, preservando o acesso e a auditoria existentes.

`LoteCalculo` conserva o fechamento transitivo dos dependentes, execução, idempotência, auditoria e gravação atômica. A leitura de reúso segue o `snapshotId` registrado, mesmo quando aponta para um Lote anterior. Não existe cache compartilhado entre requisições.

`AtualidadeResultados` permanece como fonte das assinaturas e de seus campos/versionamentos. As diferenças entre as três leituras são explícitas; não foi criada uma política única que altere a semântica dos consumidores.

Essa seam concentra conhecimento que antes estava nos três chamadores. A interface entrega decisões de leitura por finalidade; o módulo não é um repositório genérico nem introduz um adapter intercambiável sem necessidade. O ganho de locality vem de reunir consultas e interpretação, e o de leverage vem de reutilizar essa implementação nos três fluxos públicos.

## Comportamentos preservados

| Situação | Orientação | Prévia | Conclusão/recálculo |
| --- | --- | --- | --- |
| Sem avaliação anterior | `NAO_CALCULADO` | `PENDENTE`, sem valor fabricado | Motor afetado |
| Assinatura atual e avaliação bem-sucedida | `ATUAL` em Ciclo concluído | Snapshot e contribuições elegíveis | Reúso se nenhum fornecedor afetar o motor |
| Avaliação antiga sem assinatura | `DESATUALIZADO` em Revisão rascunho | Compatibilidade por igualdade exata de documento e contexto do snapshot | Reexecuta pela ausência de assinatura |
| Ciclo reaberto | Avaliação existente aparece `DESATUALIZADO`; conserva o diagnóstico original | Sem contribuições atuais; último sucesso apenas como histórico | Nova conclusão pode reutilizar avaliações cuja assinatura permaneceu atual; recálculo exige Ciclo concluído |
| Erro recente depois de sucesso | `COM_ERRO` enquanto atual; erro original permanece disponível após reabertura | Snapshot de erro em `snapshotAtual`, sucesso antigo separado, sem substituir contribuições | Tenta novamente; não reutiliza sucesso histórico como resultado atual |
| `NAO_APLICAVEL` atual sem snapshot | Mantém a situação registrada | Sem criar snapshot ou contribuição zero | Pode reutilizar a avaliação |
| Revisão finalizada e versão atual de motor diferente | Histórico preservado | Não revalida o registro pela versão atual | Autorização existente impede alteração |
| Lote anterior à integração PestLCI | Mantém a cobertura existente | Sem avaliação retroativa; capacidade não integrada continua informada | Regras existentes de conclusão/recálculo |

## Validação

Os testes observam os endpoints públicos de requisitos, prévia, histórico, conclusão, reabertura e recálculo. Nenhum teste depende da nova classe interna.

Dois testes de caracterização foram acrescentados em `CorrecaoCicloIntegrationTest` e passaram individualmente **antes** da extração:

- `avaliacaoSemAssinaturaPreservaCompatibilidadeDaPreviaMasExigeRecalculo`: conserva a compatibilidade da prévia, exige atualização nos requisitos/recálculo e verifica que as leituras não reescrevem o histórico.
- `erroRecenteNaoRecuperaSucessoAntigoNosTotaisENemNoReuso`: conserva o erro atual, separa o sucesso anterior, repete a tentativa no recálculo e mantém a explicação do erro depois de reabrir o Ciclo.

Como se trata de preservação de comportamento, esses testes caracterizam a implementação anterior; não há ciclo RED de funcionalidade nova a alegar.

Validação de 02/10/2026; comandos diretos do backend com Maven 3.9.9:

| Verificação | Comando | Resultado |
| --- | --- | --- |
| Regressão focada nos consumidores | `mvn -Dtest=CorrecaoCicloIntegrationTest,RequisitosCalculoIntegrationTest,RequisitosNitrogenioIntegrationTest,CadeiaNitrogenioIntegrationTest,ConclusaoCicloIntegrationTest,Issue35PreviaIntegrationTest,Issue37RevisoesIntegrationTest test` | 87 testes aprovados |
| Backend completo e JAR executável | `mvn package` | 430 testes, zero falhas/erros/ignorados; `BUILD SUCCESS` |
| Navegador Chrome, viewport desktop | `npm run test:e2e -- tests/requisitos-calculo.spec.ts tests/requisitos-nitrogenio.spec.ts tests/correcao-ciclo.spec.ts --project=desktop` | 15 cenários aprovados |

Os testes de integração usam HTTP real com H2 em modo PostgreSQL, inclusive no servidor dos testes de navegador. Essa evidência não representa certificação em PostgreSQL nativo. Os logs locais estão em `.runtime/leitura-resultados-*-baseline.log`, `.runtime/leitura-resultados-focados.log`, `.runtime/leitura-resultados-backend.log` e `.runtime/leitura-resultados-browser.log`.

O primeiro comando Playwright foi bloqueado pelo sandbox com `spawn EPERM`; a execução autorizada fora dele terminou com código zero. Os cenários de navegador cobrem orientação nos três modos territoriais, diagnóstico atrasado, conflito de versões, consulta administrativa, reabertura, correção, dependências e preservação do histórico. Tablet e celular não foram reexecutados nesta refatoração do backend.

## Revisão Standards

Revisão independente da mudança delimitada contra a base acima: nenhum descumprimento das regras documentadas e nenhum smell de Fowler com correção justificável neste escopo. Foram considerados `CONTEXT.md`, as ADRs de persistência, contexto e contribuições e `.agents/tdd-instructions.md`.

## Revisão Spec

Revisão independente: nenhum requisito faltante/parcial, comportamento fora do escopo ou regressão concreta. Foram comparados os três chamadores e a nova leitura, incluindo autorização, acesso ao documento, compatibilidade sem assinatura, separação entre erro e sucesso, reúso por `snapshotId` e persistência.

Standards: zero achados. Spec: zero achados. As revisões não substituem os testes de execução registrados acima.
