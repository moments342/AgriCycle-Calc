# Issue 65 — Preparação de entrega e qualidade sem citações

Escopo: [ticket #65](https://github.com/moments342/AgriCycle-Calc/issues/65), da [spec de simplificação](../specs/simplificacao-preenchimento-fatores-personalizados.md). Base `200587585da10252026d441f0d7d210e337a79a5`, com #54–#63 integrados. Implementação e evidências locais; sem publicação remota ou exportação nova.

## Contrato implementado

O contrato HTTP conserva os 39 campos historicamente aceitos na validação, mas expõe e verifica somente 36 campos ativos: 21 metadados, seis campos do fluxo de referência e nove campos de qualidade por contribuição. `metadados.fonte`, `metadados.referencias` e `qualidade.fonte` não aparecem no formulário nem nas pendências. Produto, quantidade positiva de referência, coberturas, notas inteiras de 1–5, comentário, tipo e incerteza conservam sua completude anterior. Nenhum valor padrão ou citação substituta é fabricado.

`PUT /revisoes/{id}/preparacao-entrega` e `PUT /revisoes/{id}/qualidade/{contribuicaoId}` continuam aceitando citações de clientes anteriores. Ao receber somente os campos ativos, o salvamento mescla exclusivamente as citações históricas omitidas com o último registro da mesma chave. Os outros campos conservam a semântica de substituição. A mesclagem ocorre após autorização, conferência de versão e validação, dentro do comando idempotente existente. Registros anteriores continuam imutáveis.

Preparação não participa da assinatura dos motores nem cria um gate de finalização. Os sete gates existentes permanecem: Ciclo ativo, Ciclos concluídos, dados agrícolas conferidos, motores atuais, contribuição numérica válida, publicação válida e capacidades disponíveis. Zero legitimamente calculado continua contribuindo. A cópia corretiva conserva todos os metadados, inclusive fontes antigas, e mantém a política existente de não copiar qualidade ou resultados como atuais. A oficial continua congelada.

A interface envia somente campos ativos, inclusive quando o servidor devolve citações históricas guardadas. O filtro de exibição/completude também cobre contratos de preparação congelados anteriores à simplificação: não os reescreve nem reexpõe seus editores de citação. O resumo oficial considera somente pendências ativas. Explicações de preparação, qualidade, notas e finalização usam `AjudaContextual` com botão ?, fora dos fieldsets desabilitados. Contadores, links para cada campo pendente, estado de salvamento, avisos de ação e indisponibilidade de exportação permanecem visíveis.

## Critérios e evidências

| Critério do ticket | Evidência própria |
| --- | --- |
| 1. Retirar os três editores de citação | HTTP `preparaMetadadosSemCitarEConservaOsCamposReaisDeCompletude`: 36 campos, nenhum fonte/referências. Navegador: ausência dos três editores em preparação, qualidade e consulta oficial. |
| 2. Separar contrato ativo da compatibilidade | HTTP `payloadAtivoPreservaCitacoesAntigasMesmoSemReenviaLas`: payload antigo aceito e save novo sem citações preserva ambas. Qualidade tem prova equivalente. |
| 3. Contadores e completude reais | HTTP: 27 pendências iniciais; cobertura, produto e quantidade vazios/zero produzem exatamente três. Qualidade completa sem fonte; incerteza ausente produz sua própria pendência. |
| 4. Conservar prontidão e contribuição mínima | HTTP `finalizaComPreparacaoIncompletaECopiaMetadadosAntigosSemCopiarQualidadeOuResultados`: checklist exato de sete gates, prontidão com preparação incompleta e LUC zero. Suíte #35 conserva contribuição zero como único subtotal numérico. |
| 5. Save, retomada, autorização, conflito e cópia | HTTP: GET após save, recibo idempotente, conflito 409, administrador 403, outro responsável 404, campo desconhecido 422; cópia com metadados históricos iguais à oficial. |
| 6. Ajuda ? e alertas visíveis | Navegador: Enter, Space, clique, toque, Escape e retorno de foco; consulta oficial com campos desabilitados mantém ajuda; pendências/campos/alvos e status de save visíveis. |
| 7. Payload antigo/novo, reabrir, qualidade, consulta e finalizar | Quatro testes HTTP próprios e suítes #35/#37 verdes; navegador salva payload sem fonte, recarrega, retoma, copia/corrige, salva notas, consulta e finaliza com gates reais satisfeitos. |
| 8. Oficial/Snapshots preservados e exportação indisponível | HTTP: resultados antes/depois da preparação e finalização iguais; oficial igual após cópia/consulta; `exportacaoDisponivel=false`, sem `downloadUrl`. |

## Verificação executada

- Red de contrato: um teste falhou por 39 campos em vez de 36. Green: um teste passou.
- Red de preservação: um teste falhou porque o save novo apagava a fonte antiga. Green: dois testes passaram.
- União HTTP/H2 descartável: **26 testes**, zero falhas/erros/skips — `Issue35PreviaIntegrationTest` 8, `Issue37RevisoesIntegrationTest` 14 e `Issue65PreparacaoEntregaIntegrationTest` 4.
- Backend `mvn -DskipTests package`: verde. Não executado simultaneamente com o starter E2E.
- Red UI: um teste desktop falhou pela ausência do botão acessível de ajuda de preparação. A implementação conservou os avisos de ação fora da ajuda.
- Chrome real com backend/H2 descartável: **15 testes**, zero falhas/skips — cinco desktop 1440×1000, cinco tablet 768×1024 e cinco celular 390×844, das suítes `previa-entrega` e `revisoes-inventario`.
- Frontend: **141 testes em 28 arquivos**, todos verdes; `npm run build` verde. O aviso de chunk acima de 500 kB permanece como limitação conhecida do build.
- Inspeção visual das capturas de preparação, qualidade e prontidão nas três larguras: rótulos legíveis, ajuda acessível, foco visível, campos/avisos preservados e nenhum defeito observado no escopo. Asserções de navegador confirmam ausência de overflow horizontal.
- A leitura estrita escalada de `Get-NetTCPConnection -State Listen -ErrorAction Stop` encontrou **zero listeners** em 18081/15173 às `2026-10-13T22:10:23-04:00`. Lease liberada à raiz.

Os logs ficam no checkout principal em `.scratch/simplificacao-execucao/65/`: `red-contrato.log`, `green-contrato.log`, `red-preservacao.log`, `green-preservacao.log`, `backend-focal.log`, `backend-package.log`, `red-ui.log`, `browser-desktop.log`, `browser-small.log`, `frontend-tests.log`, `frontend-build.log` e `listeners-liberdade.json`. Capturas e trace do red ficam em `red-ui/`, `browser-desktop/` e `browser-small/`. A junction `Frontend/node_modules` aponta para as dependências do checkout principal; é somente um vínculo.

O Maven no sandbox produziu o `Acesso negado` conhecido; somente a sessão do #65 foi interrompida e o mesmo teste foi repetido com autorização escalada. Um comando de suíte inicialmente usou o cwd do worktree, sem POM; foi corrigido para `Backend`, sem alterar o produto.

Limites: H2 não certifica PostgreSQL nativo. Não foram criados endpoints ou arquivos PDF/ICV; preparar e finalizar continuam distintos de gerar exportação. A cobertura transversal/full do conjunto pertence ao #66.
