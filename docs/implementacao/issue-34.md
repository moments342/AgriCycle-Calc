# Issue 34 — resíduos sólidos no Ciclo

Implementação local conforme a orientação do usuário de manter o preenchimento livre da planilha. A [ADR 0029](../adr/0029-residuos-mantem-declaracao-livre-da-planilha.md) registra a substituição dos requisitos originais de catálogo e `OUTRO`; os demais limites declarativos permanecem.

## Comportamento

- Seção Resíduos sólidos no Ciclo: adicionar/remover declarações, informar nome livre, natureza, kg/ha, destino e observação; autosave, retomada, resumo e consulta somente leitura.
- Documento schema 10, identidades próprias, decimais exatos e referência versionada. Documento incompleto pode ser salvo; conclusão exige nome, natureza, quantidade positiva com precisão válida, destino e referência compatível.
- Resíduo aplicado ao solo gera contribuição `DECLARADA`, diretamente em kg/ha, kg no Ciclo e kg/kg de produto, sem motor, fator ou Snapshot de cálculo.
- Resíduo gerado para destino fica em seção separada, sem subtotal ou zero ambiental; pode concluir sozinho o Ciclo, mas a prévia conserva `SEM_CONTRIBUICOES_NUMERICAS`.
- Nenhum limite de declarações no domínio. Acima de cinco fluxos projetados, `projecaoLegadaResiduos` informa `LIMITE_RESIDUOS_LEGADO_EXCEDIDO` e todos os nomes, sem inserir esse limite nos bloqueios gerais de publicação.
- Salvamento e conclusão usam as fronteiras existentes com responsável, estado, versão esperada, idempotência e auditoria. Cópia de etapa preserva as declarações já existentes no destino.

Não é necessária migração SQL: Documento e lote existentes persistem o contrato JSON versionado. O histórico congela a projeção realizada; a prévia consulta apenas lotes atuais de Ciclos concluídos. O cadastro antigo independente de emissões permanece compatível.

## Verificação

Oráculo independente: 12,5 kg/ha em 2 ha com 6 t produzidas corresponde a 25 kg e 0,004166666667 kg/kg de produto. Testes HTTP conferem esse valor, declaração isolada sem Snapshot, ausência de inferência pelo destino, seis nomes iguais sem fusão, consulta estável, rascunhos inválidos, conflitos e permissões.

- Backend completo: **350 testes**, zero falhas/erros/ignorados (`.scratch/issue34-backend-full.log`).
- Frontend: **105 testes em 22 arquivos**, todos aprovados (`.scratch/issue34-frontend-full.log`); TypeScript/Vite aprovados após ajustes finais (`.scratch/issue34-build-final.log`).
- Chrome completo: **141 percursos**, todos aprovados (`.scratch/issue34-browser-full.log`), incluindo seis novos cenários de resíduos em 1440 px, 768 px e 390 px. Capturas de cadastro e prévia em `.scratch/issue34-*-cadastro.png` e `.scratch/issue34-*-previa.png`, inspecionadas visualmente. Os testes verificam retomada, correção de quantidade, remoção, leitura após conclusão, valores independentes e ausência de transbordamento.
- Revisão Standards encontrou observação opcional omitida causando 400. Corrigida por normalização de null; regressão RED confirmada em `.scratch/issue34-review-red.log` e **7 testes HTTP aprovados após a correção** em `.scratch/issue34-review-green.log`. Revisor confirmou encerramento do achado.
- Os **seis percursos de resíduos passaram novamente** após os ajustes finais de observação e apresentação (`.scratch/issue34-browser-final.log`).
- Persistência exercitada em H2 em modo PostgreSQL. Não foi feita certificação desta entrega em PostgreSQL nativo.

## Revisão

Implementação e integração pelo agente principal. Revisões Standards e Spec delegadas a GPT-5.6 Luna/Max conforme a skill `code-review`, usando o estado anterior `cbcf58e620f9b16af28c6e0810350e5209722dbf` como base. Standards: um achado corrigido, nenhum residual. Spec: identificou o mesmo caso de observação opcional, confirmou a correção e o cumprimento da decisão vigente; nenhum achado residual.

## Limites da entrega

O escopo é implementação e verificação local, com commit conforme a skill `implement`. Não inclui push, fechamento da issue, PR, merge ou implantação. Finalização e arquivos exportados não são implementados por este ticket; a prévia publica o diagnóstico necessário ao futuro perfil legado.
