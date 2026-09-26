# Aprofundamento da arquitetura de Ciclos

Especificação: [Lote e Percurso](../specs/aprofundamento-lote-percurso.md). Base: `8d05a3e4dd173e0773b57111928242fac1323243`.

## Lote de cálculo

`LoteCalculo` assume conclusão e recálculo, incluindo seleção por atualidade, dependências, execução, reutilização de snapshots e confirmação transacional. `ResultadosCicloService` permanece responsável pelas consultas existentes; a oportunidade 3 não foi implementada.

`MotorCiclo` concentra o registro dos doze motores, versões de motor/adaptação e dependências. `AtualidadeResultados` consome esse mesmo registro. Os metadados de novos lotes passam a preservar a cadeia completa de versões de adaptação, incluindo o mapeamento consumido. Histórico e fórmulas permanecem inalterados.

O estado de cada comando reúne snapshots, contribuições e exatamente uma avaliação por motor antes de persistir. A projeção decide a cardinalidade e o mapeamento de cada resultado. Ciclo, Revisão, recibo idempotente, Lote e auditoria continuam sob a mesma transação.

## Percurso do ciclo

`usePercursoCiclo` reúne autosave, navegação e confirmação do Ponto de retomada, cópia entre Ciclos, preparação/confirmação da conclusão e guarda de saída. A tela solicita ações e apresenta o estado; versões confirmadas, fila de retomada e comandos com recibo incerto ficam dentro desse módulo. `useRascunhoCiclo` permanece como mecanismo interno de serialização dos salvamentos e reconciliação explícita.

`ConclusaoCiclo` passa a apresentar o diálogo e as ações fornecidas pelo Percurso. Quando a resposta da conclusão se perde, o mesmo comando pode ser repetido, os campos ficam bloqueados e tanto a saída interna quanto a tentativa de recarregar/fechar o navegador são protegidas. A proteção nativa permite que a pessoa cancele a saída; ela não impede que a pessoa escolha sair no aviso do navegador.

## Evidência TDD registrada

- RED backend: `lotePreservaVersoesCompletasDaAdaptacaoUsadaNaAtualidade` falhou pela versão incompleta de NO2 (`ciclo-no2-v1`), antes da correção.
- GREEN backend: o teste passou após unificar a fonte da cadeia de adaptação.
- Regressão focada: 43 testes de `CorrecaoCicloIntegrationTest`, `ConclusaoCicloIntegrationTest` e `CadeiaNitrogenioIntegrationTest` passaram após a reestruturação inicial do Lote.
- RED navegador: a asserção de saída protegida falhou porque uma conclusão sem recibo não impedia recarregar o navegador. A saída interna da aplicação já era protegida.
- GREEN navegador: o cenário real de conclusão com resposta perdida passou após a proteção de saída; a repetição confirmou o mesmo comando e conservou a prévia numérica esperada. O teste cancela o aviso nativo de recarga e continua usando a página.
- Regressão focada após extrair o Percurso: 7 cenários desktop passaram, abrangendo conclusão, preenchimento com/sem Talhões, retomada e falha de confirmação da seção.
- RED da revisão: preparar a cópia em Plantio, selecionar Colheita e confirmar copiou Plantio. O teste observou o erro pelo Documento agrícola do destino.
- GREEN da revisão: a etapa exibida é capturada na primeira confirmação; depois do envio, o comando fica preservado para repetir quando a resposta se perde. O teste navega de volta a Plantio antes da repetição e confirma que o destino contém somente a cópia de Colheita.

## Revisão Standards

Revisão independente contra a base indicada: nenhuma violação documentada e nenhum smell acionável. A revisão do ajuste final de cópia manteve esse resultado. Foram examinados os contratos de CONTEXT.md, ADRs e `.agents/tdd-instructions.md`, além da baseline da skill code-review.

## Revisão Spec

Um achado P2 inicial: a etapa congelada na preparação da cópia podia diferir da etapa exibida ao confirmar. Corrigido e protegido pelo ciclo RED/GREEN acima; a revisão posterior não encontrou pendências. A oportunidade 3 continua fora do escopo.

## Validação final

Executada em 26/09/2026:

| Verificação | Comando | Resultado |
| --- | --- | --- |
| Backend e JAR executável | Maven 3.9.9: `mvn package` em `Backend` | 392 testes, zero falhas/erros/ignorados; BUILD SUCCESS |
| Frontend, regras e mapeamentos | `npm test -- --run` em `Frontend` | 22 arquivos, 105 testes aprovados |
| TypeScript e pacote de produção | `npm run build` em `Frontend` | `tsc -b` e Vite concluídos, 87 módulos |
| Navegador real | `npm run test:e2e` em `Frontend` | 189 cenários aprovados: 63 em cada viewport (desktop, tablet e celular) |

A suíte de integração usa H2 em modo PostgreSQL, inclusive no servidor dos testes de navegador. Isso não representa certificação em PostgreSQL nativo. Vitest, Vite e Playwright precisaram executar fora do sandbox do terminal porque ele bloqueou a criação de processos com `spawn EPERM`; todos os comandos de validação autorizados terminaram com código de saída zero.

As duas oportunidades estão implementadas, os três ciclos de TDD estão verdes e ambas as builds foram geradas. Revisão final: Standards sem achados; Spec com um achado corrigido e nenhuma pendência restante.

Publicação remota e alteração de trackers não fazem parte desta entrega.
