# Aprofundamento do Lote de cálculo e do Percurso do ciclo

Escopo autorizado em 26/09/2026: implementar, nesta ordem, as oportunidades 1 e 2 do relatório de arquitetura baseado em `8d05a3e4dd173e0773b57111928242fac1323243`. A oportunidade 3 permanece fora deste trabalho.

## 1. Lote de cálculo

- Concentrar seleção de motores, dependências, reutilização, execução, desfechos e projeção no módulo do Lote. Conclusão e recálculo não precisam coordenar variantes de cada motor.
- Conservar os adapters e motores especializados, seus resultados numéricos, territorialização e proveniência.
- Centralizar o registro de motores, dependências e versões usado pela execução e pela atualidade. Novos lotes devem congelar todas as versões de adaptação/mapeamento efetivamente usadas na assinatura de atualidade; lotes históricos permanecem imutáveis.
- Manter execução local síncrona e transação única para Ciclo, Revisão, Lote, snapshots, avaliações, contribuições, recibo idempotente e auditoria.
- Preservar recálculo seletivo, resultados independentes atuais, distinção entre execução real e avaliação sem snapshot e exclusão de tentativas inválidas dos totais.

## 2. Percurso do ciclo

- Concentrar a coordenação de autosave, Ponto de retomada, cópia, preparação/confirmação da conclusão e saída no módulo do Percurso.
- A tela observa estado coerente e solicita ações; não administra filas, versões confirmadas ou recibos incertos entre módulos.
- Manter Documento agrícola e Ponto de retomada separados, controle otimista e reconciliação explícita.
- Repetir o mesmo comando quando a confirmação se perde; preservar edições feitas durante um salvamento; impedir perda de dados na navegação e edição/saída enquanto a conclusão estiver incerta.
- Preservar os formulários, as rotas, os rótulos e o comportamento agrícola existente.

## Verificação e entrega

Seams já combinadas no relatório: HTTP de conclusão/recálculo/histórico/prévia; percursos de navegador para autosave, retomada, cópia e conclusão. Testes observam essas interfaces, sem mocks de domínio ou acoplamento à organização interna.

Aplicar TDD em regressões observáveis, uma por vez. Para a reestruturação sem mudança de comportamento, usar os testes públicos existentes como caracterização; não fabricar falhas para justificar a refatoração. Oráculos numéricos existentes permanecem independentes das fórmulas de produção.

Gates: testes backend, Vitest, percursos Playwright, empacotamento Maven e build TypeScript/Vite verdes; revisão Standards e Spec; commit seletivo na branch atual, conforme a skill implement. Publicação remota e alterações em trackers não fazem parte deste escopo.

Contratos de referência: CONTEXT.md; ADRs 0015, 0016, 0017, 0021 e 0023; .agents/tdd-instructions.md.
