# Issue #23: Ciclos em rascunho

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/23.
Base: `523db20e83f876bf3f87e95666d51aff08a9759d`.
Estado: implementação, 12 critérios de aceite, verificações locais e revisões finais concluídos em 15/09/2026. Publicação e encerramento são conferidos no issue vinculado acima.

## Fronteiras e verificação

O issue autoriza testes pela API HTTP e navegador real. Implementação incremental com teste falhando antes do comportamento, sem mocks do domínio. Revisão independente de Standards e Spec por GPT-5.6 Luna, effort Max, antes de commit, push e encerramento.

## Critérios

- [x] Ciclo sequencial e Documento agrícola versionado, com identidades estáveis.
- [x] Autosave aceita incompletude e inconsistência sem calcular.
- [x] Ponto de retomada separado por Assistente e Ciclo; documento confirmado, pendências e versões.
- [x] Concorrência e idempotência sem sobrescrita silenciosa.
- [x] Valores decimais exatos, escalas e declarações distintas.
- [x] Nova sessão, falha de rede e reconciliação explícita na API e navegador.
- [x] Etapas progressivas da organização aprovada.
- [x] Adicionar, editar, reordenar e remover por identidade.
- [x] Cópias editáveis com novas identidades, sem resultados.
- [x] Valores, unidades e fontes preservados; incompatibilidades pendentes.
- [x] Etapas e cópias autorizadas, versionadas e idempotentes no servidor.
- [x] Percurso agrícola em desktop, tablet e 390 px.

## Decisões

Documento próprio de rascunho, sem DTOs de motores. Quantidades guardam texto decimal original e unidade fechada; escala declarada de zero a seis casas, preservada por medida. Valores incompletos, negativos ou com precisão excessiva permanecem salvos e geram pendências, sem arredondamento. Números JSON não são convertidos implicitamente em texto. A validação de conclusão e a ligação dos campos aos motores pertencem aos próximos issues.

Ausência, valor informado (inclusive zero onde permitido) e Não ocorreu pertencem ao preenchimento. Não aplicável é derivado pelo servidor: a distribuição por Talhão não se aplica a uma Revisão preparada sem Talhões. O Assistente não pode enviar Não aplicável como declaração de etapa/entrada. A aplicabilidade de motores será derivada quando eles forem integrados, sem escolha manual.

Etapas e entradas usam UUIDs; sua ordem é a ordem da lista, nunca sua identidade. O servidor cria novas identidades nas cópias e verifica a versão de origem e destino. Referências territoriais incompatíveis continuam visíveis como pendências, sem remapeamento implícito.

O ponto de retomada tem versão própria e não altera a versão do documento. Cada autosave mantém sua versão histórica e sessão. Na leitura pública da auditoria, autosaves consecutivos do mesmo Assistente, Ciclo e sessão aparecem agrupados com primeiro/último valor, versões, quantidade e intervalo; outros comandos interrompem o grupo e continuam individuais. Conflitos exigem comparação com o documento do servidor e escolha explícita do Assistente.

## Implementação

- V12 adiciona Ciclos sequenciais por Revisão, versões históricas do Documento e preferências de retomada por Assistente/Ciclo. Número não é derivado da quantidade atual nem reutilizado após descarte.
- `POST /api/trabalho/revisoes/{id}/ciclos` usa a versão da Revisão. Listagem devolve sua versão corrente e os Ciclos. Leitura do Ciclo devolve versão, documento confirmado, pendências e ponto de retomada (ou primeira pendência).
- `PUT /api/trabalho/ciclos/{id}/documento` usa a versão do Ciclo; cada salvamento acrescenta histórico, avança a Revisão e registra auditoria. Unidades e estrutura ilegíveis são rejeitadas; inconsistências agrícolas permanecem pendentes.
- `PUT /api/trabalho/ciclos/{id}/retomada` usa versão própria. `POST /api/trabalho/ciclos/{id}/copiar-etapa` verifica origem, destino e ambas as versões, cria novos UUIDs e copia somente dados agrícolas.
- O editor envia um comando por vez. Resposta perdida conserva a chave para reenvio; edições posteriores aguardam essa confirmação. Navegação e saída da sessão aguardam o salvamento, e fechamento da página avisa quando há alteração sem confirmação.
- A comparação apresenta os campos locais e confirmados, incluindo etapas, entradas, declarações e referências territoriais. A substituição exige escolha explícita; uma terceira alteração concorrente volta a gerar conflito.
- As etapas seguem os rótulos agrícolas do fluxo aprovado. Reordenação muda a ordem, preservando identidades. Cópias na interface selecionam outro Ciclo editável da mesma Revisão; a API também suporta outros rascunhos correntes acessíveis (em Inventários independentes) e explicita incompatibilidades. Consulta e cópia de Revisões históricas/oficiais coexistentes dependem das entregas de ciclo de vida posteriores, ainda não criadas neste incremento.

## Limites

Este incremento não executa motores, conclui Ciclos, cria resultados ou oferece finalização/exportação. A distribuição detalhada de áreas e entradas por Talhão pertence ao #26. A fonte territorial já é preservada e validada contra o contexto de destino; nenhuma incompatibilidade é corrigida por suposição. Os ensaios de navegador usam Chrome com viewports, não dispositivos físicos.

## Verificações em 15/09/2026

| Fronteira | Evidência |
| --- | --- |
| Backend completo | 34 suítes, 143 testes, nenhuma falha, erro ou teste ignorado |
| Frontend completo | 18 arquivos, 81 testes aprovados |
| TypeScript e build | Aprovados |
| Chrome real | 15 percursos em 1440×1000, 768×1024 e 390×844; 52,5 segundos; regressão final de origem concorrente aprovada nos três tamanhos em 20,9 segundos |
| PostgreSQL 18.4 | V11 → V12, criação, histórico de versões, idempotência, nova sessão e agrupamento de auditoria aprovados |

O navegador comprovou criação vazia, autosave incompleto, decimal com seis casas, perda da resposta após gravação no servidor e reenvio sem nova versão duplicada, saída/login/retomada, duas abas concorrentes, comparação explícita, cópia independente, reordenação e remoção por identidade. As imagens de etapas e conflito foram inspecionadas; não houve rolagem horizontal em 390 px.

O HTTP comprovou unidade fechada, rejeição de campos estranhos ao Documento (incluindo snapshot), valores inconsistentes preservados com pendência, ausência, zero, Não ocorreu e Não aplicável derivado, autorização e consulta administrativa auditada. A primeira pendência de entrada abre sua etapa; seção visitada continua uma preferência separada da versão agrícola.

A regressão final de cópia altera a origem por outra aba após a seleção do destino. A interface envia a versão efetivamente confirmada e exibida, recebe conflito e mantém o destino sem uma cópia extra. Reabrir o Ciclo permite conferir a alteração antes de copiar novamente. A versão mais recente não é adotada silenciosamente.

## Revisão exigida pela skill implement

Revisões independentes anteriores ao commit, com `git diff --cached 523db20e83f876bf3f87e95666d51aff08a9759d`. Ambos os agentes usam GPT-5.6 Luna, effort Max.

### Standards

O achado obrigatório de rótulos foi corrigido com um mapa único de estados naturais, usado na lista e no cabeçalho. O tipo de entrada ficou fechado por enum Java e união TypeScript; o nome da verificação de arquivamento foi esclarecido. `origem_id` permanece por exigência explícita do contrato #14; a leitura do retrato JSON fica na validação que conhece esse documento. O revisor conferiu as correções e a proteção da cópia concorrente: nenhum achado obrigatório ou heurístico acionável restante.

### Spec

A revisão inicial identificou Não aplicável manual, restrição desnecessária da escala, ausência de agrupamento público dos autosaves e promessa documental ampla de cópia histórica. As três correções funcionais foram reproduzidas/verificadas por HTTP; Não aplicável ficou derivado, a escala é preservada e a auditoria agrupa a apresentação mantendo as versões técnicas. A documentação limita a cópia a rascunhos correntes acessíveis; a consulta histórica depende do ciclo de vida dos próximos issues. O mesmo revisor conferiu todas as correções e a proteção da cópia concorrente: nenhuma pendência concreta, comportamento fora de escopo ou implementação incorreta remanescente.
