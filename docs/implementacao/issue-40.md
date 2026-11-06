# Issue #40 — Histórico e supervisão administrativa

Implementação e verificação locais em 06/11/2026, a partir de `808e43d50830f7816532e3e9fe19f78d73663418`. Contratos: [persistência e permissões #14](../specs/contrato-persistente-issue-14.md), [responsabilidade e supervisão](../adr/0014-assistente-tecnico-edita-todas-as-fazendas-do-projeto.md) e [documentos versionados](../adr/0017-nucleo-relacional-e-documentos-agricolas-versionados.md).

## Percurso

Em um Projeto, Fazenda ou Inventário, **Histórico do Projeto** abre os eventos persistidos de todo o Projeto. O Assistente consulta somente o trabalho sob sua responsabilidade; o Administrador consulta todos os Projetos. A busca localiza ação, ator, nome registrado ou identificador do alvo.

Cada evento apresenta ação, nome do ator, instante UTC, versões anterior/posterior e contexto expansível. O histórico usa os registros já existentes: não foi criado um registro paralelo nem uma migração que apague ou reconstrua eventos antigos. O identificador estável do ator permanece no contexto; o nome exibido corresponde ao cadastro atual da conta.

Autosaves consecutivos do mesmo Ciclo, ator e sessão aparecem agrupados, com primeiro e último valores, quantidade e intervalo. **Mostrar cada salvamento** consulta os eventos técnicos originais. Conclusões, recálculos, reaberturas, arquivamentos, atualizações de contexto e demais comandos continuam eventos individuais.

## API e autorização

`GET /api/trabalho/projetos/{id}/auditoria` mantém o agrupamento como padrão. `?agruparAutosaves=false` retorna cada evento original, com seu identificador, versões e dados preservados. A resposta acrescenta `atorNome` ao contrato existente.

O responsável mantém a edição agrícola. Outro Assistente recebe `404` para recursos e históricos alheios. O Administrador consulta dados, Revisões, resultados e entregas; comandos agrícolas continuam rejeitados. **Contas de acesso** permanece separado e não transfere responsabilidade. Não existe novo perfil ou login de Produtor.

Autorizações internas foram separadas de aberturas auditadas. Listagens de Projetos, Fazendas, Inventários, Revisões, Ciclos e exportações não criam eventos individuais. Consultas administrativas de detalhes registram o recurso aberto, incluindo resultados, preparação da entrega, prontidão e resultado finalizado. Consultas de diagnóstico preservam seu contrato preexistente de leitura sem efeitos.

Downloads administrativos registram `BAIXAR_EXPORTACAO`, ligado à Revisão, com identidade da exportação, formato e SHA-256 dos bytes entregues. Detalhes registram `CONSULTAR_EXPORTACAO`. A autorização e a integridade precedem o evento; arquivo inexistente ou acesso negado não gera registro de download bem-sucedido. Cada requisição administrativa de leitura atendida gera seu evento, inclusive repetições; leituras não recebem idempotência artificial.

## Verificação

- TDD pela fronteira HTTP com Spring Boot e H2 descartável: autosaves individuais, listagens sem eventos, autorização por responsável, supervisão sem mutação e downloads PDF/ICV com auditoria. Falhas esperadas observadas antes das respectivas implementações.
- Chrome com API real e H2 descartável: histórico agrupado/individual, busca, ausência de resultados, consulta administrativa, isolamento entre Assistentes, Revisões, resultados e downloads reais em 1440×1000, 768×1024 e 390×844. Capturas inspecionadas; sem rolagem horizontal nos percursos novos.
- Frontend: 31 arquivos e 172 testes aprovados. TypeScript e build Vite aprovados; permanece o aviso de tamanho do bundle principal.
- Backend completo (`mvn test`, Java 25.0.2): 79 suítes, 641 testes contabilizados, 610 aprovados, zero falhas/erros e 31 suspensos. As suspensões são as preexistentes de Operações/Resíduos congelados, descritas no README; não foram acrescentadas ou alteradas por este incremento. Migrações V1–V18 aplicadas sobre H2 descartável.
- Chrome: 18 percursos de auditoria/exportações aprovados nas três larguras; após o fechamento dos rótulos de retomada, os seis percursos de auditoria e os três de entregas administrativas foram reconfirmados. Capturas finais de entregas em `.runtime/issue40-entregas-confirmacao/` e de auditoria em `Frontend/test-results/`.
- Standards: um P2 de apresentação de códigos técnicos identificado, corrigido e reconferido; zero achados pendentes. Ação, estados, declarações, modos e seção de retomada usam rótulos naturais, preservando a API e os nomes livres.
- Spec: zero achados nas duas conferências independentes. O modelo legado do guia local está indisponível; os revisores utilizaram o modelo disponível na sessão.

Evidências temporárias em `.runtime/issue40-*.log` e `Frontend/test-results/`, fora do versionamento. O formulário de geração fica oculto para o acesso administrativo/bloqueado, com os downloads preservados. A geração pelo responsável da Revisão oficial finalizada foi reconfirmada nos percursos de exportação.

## Limites

Sem alteração de fórmulas, transferência de Projetos, perfil Produtor, push, PR, merge ou implantação. H2 não constitui homologação PostgreSQL ou operacional. O aceite integrado permanece em #41 e o mapa #13 não é encerrado por esta entrega. Alterações locais alheias foram preservadas fora do commit.
