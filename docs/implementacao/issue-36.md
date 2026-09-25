# Issue 36: correção e atualização explícita

Escopo: [issue #36](https://github.com/moments342/AgriCycle-Calc/issues/36), implementação e validação locais na aplicação real. Base anterior: `6f89f0b63807eb45759db5f4a4be26898a6175c7`. Não inclui publicação, fechamento da issue ou atualização de quadro.

## Comandos públicos

Todos os caminhos abaixo têm o prefixo `/api/trabalho`. Comandos exigem responsável ativo, agregado editável, versão esperada e chave idempotente; resposta, auditoria e alterações usam a mesma transação.

| Operação | Comportamento |
| --- | --- |
| `POST /ciclos/{id}/reabertura` | Concluído volta a rascunho; contribuições deixam imediatamente a prévia; histórico permanece. |
| `POST /ciclos/{id}/descarte` | Aceita apenas rascunho; não apaga documentos ou resultados. |
| `POST /ciclos/{id}/restauracao` | Descartado volta a rascunho para conferência e nova conclusão. |
| `POST /ciclos/{id}/recalculos` | Preserva o estado concluído; exige também a versão da Revisão; executa consumidores não atuais e dependentes transitivos. |
| `GET /revisoes/{id}/atualizacoes-contexto` | Compara retrato congelado e cadastros, fatores e catálogos disponíveis; informa Ciclos que precisarão reabrir. |
| `POST /revisoes/{id}/atualizacoes-contexto` | Exige versão e identificador da comparação; rejeita alterações posteriores na Revisão ou no contexto disponível. |
| `POST /ciclos/{id}/migracao` | Atualiza explicitamente documento antigo em rascunho para schema 10, criando nova versão e preservando as anteriores. |

## Atualidade e execução

O grafo `consumidores-ciclo-v1` registra as arestas Amônia → NO₂ e Amônia/Nitrate Leaching → N₂O. A avaliação persistida guarda entradas, contexto, catálogos e versões consumidas, incluindo as assinaturas transitivas. O ponto único para registrar consumidores é `AtualidadeResultados`; novos motores devem declarar sua assinatura e arestas e testar invalidação por HTTP.

Um lote novo contém avaliações novas e referências às avaliações/snapshots independentes ainda atuais. Nenhum Snapshot anterior é atualizado. Cada invocação real de motor produz outro Snapshot; reutilização e bloqueio por dependência não produzem tentativas fictícias. Erros determinísticos não apagam sucessos independentes. Erro de infraestrutura reverte o lote, suas avaliações, contribuições, estado e recibo idempotente.

Reabertura exclui resultados dos totais durante o rascunho. Na nova conclusão, dados consumidos inalterados permitem reutilizar o resultado; entradas alteradas exigem nova tentativa. A prévia deriva atualidade por consumidor e mostra o último sucesso excluído separadamente. Revisões oficiais usam suas avaliações históricas e rejeitam edição, adoção ou recálculo.

## Contexto, resíduos e migração

A comparação inclui Fazenda, Talhões selecionados, Região, fatores e catálogos. Ajustes ambientais confirmados na Revisão são preservados. A adoção pode reabrir Ciclos quando área, seleção territorial ou outro invariante deixa de ser atendido. Resultados de consumidores afetados saem da prévia até recálculo explícito.

A [ADR 0029](../adr/0029-residuos-mantem-declaracao-livre-da-planilha.md) substituiu o catálogo de tipos de resíduos previsto originalmente na issue: resíduos continuam declarações livres, com referência versionada do workbook. Não foi inventado um catálogo. A referência continua congelada; projeções declarativas de lotes anteriores não são reescritas nem reconstruídas silenciosamente.

Novos documentos usam schema 10. Documento anterior permanece legível, mas exige migração explícita antes de edição. A queima legada é transferida ao bloco canônico: área, fonte e tipo reconhecido são preservados; massa, categoria e tipo sem correspondência segura ficam pendentes. Zero explícito com fonte conserva a declaração de não ocorrência. Rascunhos incompletos continuam editáveis e o texto original permanece no documento histórico. As fixtures anteriores passaram a criar documentos no schema corrente; oráculos numéricos permanecem os mesmos.

As projeções compostas D797/D798 têm dependências próprias registradas no lote e usam as parcelas atuais, inclusive snapshots reutilizados. A prévia exclui parcelas desatualizadas dessas projeções. O diagnóstico congelado no snapshot original permanece histórico.

## Verificação

Fronteiras: HTTP real com persistência e navegação Playwright em desktop, tablet e 390 px. Os cenários incluem reabertura, descarte/restauração, correção de dose com oráculo literal, preservação de Operações independentes, recálculo idempotente, rollback, ownership, concorrência, catálogo congelado até adoção, rompimento de área, imutabilidade oficial e migração explícita.

- Backend: 372 testes aprovados no conjunto verificado. A execução completa rodou 371 testes e apontou duas expectativas antigas (migração implícita e identificador do grafo). Após atualizá-las ao contrato vigente e acrescentar a cobertura de rascunho incompleto, os 27 testes das três classes afetadas passaram. Consulta administrativa de comparação também foi revalidada separadamente.
- Vitest: 22 arquivos e 105 testes aprovados.
- Build TypeScript/Vite: aprovado.
- Persistência: H2 em modo PostgreSQL. Não foi executado PostgreSQL nativo nesta rodada.
- Playwright: 153 percursos aprovados, em desktop, tablet e celular de 390 px (7,9 minutos). Os seis percursos novos da issue passaram; capturas da comparação e do resultado recuperado foram conferidas visualmente nos três tamanhos.

## Standards

Revisão independente encerrada sem achados pendentes no escopo revisado. Foram corrigidas a seleção de consumidores, as versões de adaptadores e mapeamentos, a guarda de recálculo sem elegíveis e a duplicação do grafo.

## Spec

Revisão independente encerrada sem achados pendentes nos pontos revisados. Foram corrigidas a migração de campos legados incompletos e a atualidade das projeções compostas de Biomassa; os casos têm cobertura HTTP.

Achados finais: Standards 0; Spec 0.
