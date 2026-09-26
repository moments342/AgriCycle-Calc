# Issue 37: finalização e Revisões corretivas

Escopo: [issue #37](https://github.com/moments342/AgriCycle-Calc/issues/37), inicialmente implementação e verificação locais. Base anterior: `9f24fec434bf53595ce1221bb283371d9bd86f41`. Após a validação, o usuário autorizou push, merge, fechamento da issue e atualização do Trello. Não houve implantação.

## Comandos públicos

Todos os caminhos usam o prefixo `/api/trabalho`. Comandos exigem Assistente responsável ativo, agregado editável, versões esperadas e chave idempotente. Efeito, recibo e auditoria pertencem à mesma transação; a serialização por responsável já usada nos demais comandos também cobre finalização, correção, arquivamento e reabertura concorrentes.

| Operação | Comportamento |
| --- | --- |
| `GET /revisoes/{id}/prontidao` | Checklist derivado, versões da Revisão e de todos os Ciclos, bloqueios de publicação e pendências de entrega. |
| `POST /revisoes/{id}/finalizacao` | Confere novamente prontidão e versões; preserva resultado e metadados, troca o ponteiro oficial e libera o rascunho. Não executa motores. |
| `GET /inventarios/{id}/resultado-oficial` | Consulta exclusivamente a oficial mais recente. Antes da primeira finalização retorna 404. |
| `GET /revisoes/{id}/resultado-finalizado` | Consulta o registro imutável daquela finalização, mesmo após outra Revisão tornar-se oficial. |
| `GET /inventarios/{id}/revisoes` e `GET /revisoes/{id}` | Histórico autorizado, com estado, número e referência de origem. |
| `POST /inventarios/{id}/revisoes` | Exige ausência de rascunho ativo e origem igual à oficial mais recente. Sem oficial, exige preparação explícita e cria Revisão vazia. |
| `POST /revisoes/{id}/descarte` | Descarta somente o rascunho ativo, preservando conteúdo e histórico. |
| `POST /revisoes/{id}/restauracao` | Restaura somente Revisão descartada, sem outro rascunho ativo, preservando número e conteúdo. |

## Prontidão e preservação

A prontidão exige Ciclos ativos, todos concluídos e sem pendências agrícolas/territoriais; motores aplicáveis atuais ou ausência de aplicabilidade derivada; contribuição numérica canônica validada; mapeamentos, quantidades e bases temporais válidos; ausência de capacidade necessária ainda não integrada. Zero calculado é válido. Quantidades negativas, temporalidade indeterminada, mapeamentos provisórios/ausentes, resultados desatualizados e demais bloqueios existentes impedem a finalização.

A [ADR 0029](../adr/0029-residuos-mantem-declaracao-livre-da-planilha.md) substituiu a taxonomia e o bloqueio especial de `OUTRO` para resíduos: o nome declarado livremente não é tratado como um tipo técnico catalogado. Permanecem os bloqueios de contribuição, quantidade, unidade, período e proveniência do contrato vigente. Nenhum catálogo ou fator foi inventado para satisfazer o ticket.

A migração V16 acrescenta `finalizacoes_revisao`, com registro JSON da Revisão, consolidação, contribuições, avaliações e Snapshots referenciados, metadados/qualidade, versões dos Ciclos, autor e instante. É um registro de finalização, não uma execução de motor nem uma exportação. A consulta oficial usa esse registro; a correção não o reconstrói. Documentos e resultados originais continuam preservados nas tabelas históricas.

Metadados ou qualidade incompletos não impedem finalizar, conforme contrato de entrega. A confirmação avisa que também serão congelados. A geração dos arquivos pertence aos próximos tickets: a exportação permanece explicitamente indisponível, inclusive após finalizar.

## Correção, descarte e restauração

A nova Revisão recebe o próximo número da identidade do Inventário, contando também as descartadas. Copia entradas da oficial mais recente; cada Ciclo recebe UUID novo, `origemId`, número preservado e estado `RASCUNHO`. Relações entre Ciclos são redirecionadas às novas identidades. Documentos antigos são migrados ao schema 10 usando a mesma transformação explícita do fluxo de correção; a origem não é modificada.

O contexto cadastral e os catálogos são obtidos novamente; ajustes ambientais confirmados na Revisão são preservados. Nenhum lote, avaliação, contribuição, ponteiro de resultado ou Snapshot é copiado. Metadados do dataset mantêm proveniência da origem; avaliações de qualidade vinculadas a contribuições antigas não qualificam resultados novos.

Descarte e restauração de Ciclos reutilizam os comandos entregues na issue 36 e suas guardas de estado. Revisões finalizadas recusam alterações nos Ciclos, contexto e metadados. Uma descartada é consultável; sua restauração exige ausência de rascunho. Sem oficial, a alternativa à restauração exige novo período/organização territorial e começa sem Ciclos, sem usar implicitamente a descartada.

## Interface

A linguagem visual e a navegação por Ciclos, Resultados e Exportações foram preservadas. O Inventário mostra estado real, ação de conferência, acesso explícito ao Resultado oficial, retomada do rascunho e histórico. A prévia corretiva permanece separada dos resultados finalizados, inclusive ao alternar Revisões históricas. Confirmações preservam o comando idempotente quando a resposta é incerta; conflitos exigem nova conferência. Respostas antigas de leitura de metadados são ignoradas para não apagar edições recentes antes da finalização.

## Verificação

As fronteiras verificadas são os endpoints HTTP públicos e os percursos da aplicação real em Chrome. Os testes usam dados sintéticos, sem apresentar esses dados como evidência científica.

| Critério do ticket | Evidência de comportamento |
| --- | --- |
| Prontidão derivada e contribuição numérica | Inventário vazio recebe `422`; Ciclos, motores e contribuições são conferidos novamente na finalização. O percurso completo admite a contribuição LUC/BRLUC calculada em zero. |
| Quantidades, temporalidade, mapeamentos e capacidades | Casos históricos com quantidade negativa, período indeterminado, mapeamento provisório ou capacidade não avaliada recebem `422`. Resíduos seguem a ADR 0029 descrita acima. |
| Atomicidade, versões, idempotência e auditoria | Versões antigas recebem `409`; falha de persistência provoca rollback integral; repetição da mesma chave preserva a resposta e um único evento de finalização. |
| Concorrência e imutabilidade | Finalização disputando com reabertura produz um sucesso e um conflito; oficial recusa reabertura, descarte e edição de metadados. O histórico de cálculos permanece idêntico. |
| Oficial e rascunho separados | Consultas oficial e histórica preservam o mesmo registro após criar, editar, descartar e restaurar uma correção. A prévia da nova Revisão começa sem resultados. |
| Origem, número e único rascunho | Correção exige a última oficial e ausência de rascunho; próxima numeração inclui Revisões descartadas. |
| Cópia e contexto | Ciclos recebem novos IDs e origem; relações são redirecionadas; schema 9 migra para 10 na cópia; cadastro atual é recapturado, mantendo a fonte histórica intacta. |
| Descarte e restauração | Revisões e Ciclos preservam conteúdo e identidade; restauração com outro rascunho ativo recebe `409`; transições de Ciclo também são cobertas pela regressão da issue 36. |
| Sem oficial | Descartar a primeira Revisão permite criar a próxima com preparação explícita e nenhum Ciclo, mantendo a descartada consultável. |
| Interface e entregas | Checklist, Resultado oficial, correção, histórico, restauração e novo rascunho são exercitados em 1440 px, 768 px e 390 px; metadados finalizados ficam desabilitados e a exportação permanece indisponível. |

Resultados confirmados em 25/09/2026:

- Backend: `mvn test`, **385 testes**, sem falhas, erros ou ignorados, em H2 no modo PostgreSQL.
- Frontend: `npm test -- --run`, **105 testes** em 22 arquivos; `npm run build` aprovado (TypeScript e Vite).
- PostgreSQL **18.4 nativo**, instância isolada na porta 15437: `Issue37RevisoesIntegrationTest` e `CorrecaoCicloIntegrationTest`, **27 testes**, sem falhas, erros ou ignorados; Flyway V1–V16 aplicadas. Essa é evidência empírica nessa versão: o aviso do Flyway informa suporte testado até PostgreSQL 17.
- Regressão dos percursos de Revisões, metadados e abertura do Inventário após as correções de interface: **18 percursos aprovados**, distribuídos pelos três tamanhos de tela.
- Suíte completa de navegador após essas correções: `npx playwright test`, **162 percursos aprovados** em Chrome, nos três tamanhos de tela, em 6,5 minutos. Log: `.scratch/issue37-browser-resume.log`. A execução inclui os percursos que haviam falhado antes da correção do rótulo duplicado e do carregamento antigo de metadados.

Os logs locais ficam em `.scratch/issue37-*.log`, fora do commit. A instância PostgreSQL temporária foi encerrada após conferir as 16 migrações e a ausência de restrições de teste remanescentes; os arquivos do banco foram preservados. As alterações locais alheias ao ticket permanecem fora da entrega.

## Revisão final

Revisão pela skill `code-review`, com base fixa `9f24fec434bf53595ce1221bb283371d9bd86f41` e os arquivos novos deste ticket incluídos explicitamente. Os dois eixos foram examinados por revisores separados; a revisão Spec foi retomada após a interrupção da sessão anterior.

### Standards

Nenhuma violação documentada. Foram corrigidos o nome ambíguo da preparação da nova Revisão e uma consulta de autorização redundante; o revisor conferiu os ajustes. Permanecem duas sugestões não bloqueantes de manutenção: centralizar o pequeno helper de mensagem de erro e reduzir as ramificações por ação no diálogo de Revisões. São oportunidades de refatoração, sem falha funcional demonstrada.

### Spec

Nenhum achado confirmado de requisito ausente, implementação incorreta ou ampliação indevida do escopo. A revisão conferiu versões esperadas, idempotência após resposta incerta, transação e auditoria, ausência de recálculo na finalização, separação da oficial e da prévia, permissões, concorrência, descarte/restauração e cópia de contexto/schema/identidades sem resultados.

Resultado: Standards com **0 violações e 2 sugestões não bloqueantes**; Spec com **0 achados confirmados**. Verificações concluídas para o escopo local da issue 37; geração de PDF/ICV permanece nos tickets próprios.

## Publicação e rastreamento

Em 25/09/2026, após autorização explícita do usuário, o commit de implementação `30a8b024940e1942c5d2b67e04f43c8e1d45173b` foi publicado em `codex/issue-37`, integrado por fast-forward à `main` e publicado nessa branch. A igualdade dos commits local e remoto foi conferida após o push.

A issue #37 foi fechada como concluída, com os 12 critérios marcados. O critério de resíduos foi alinhado à ADR 0029 vigente. O [cartão no Trello](https://trello.com/c/xICQ6X82) foi movido para `Concluídos`, marcado como completo e conferido com checklist **12/12**, descrição de entrega e evidências atualizadas. As alterações locais alheias ao ticket foram preservadas.
