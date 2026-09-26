# Evidências visuais — issue #44

Referência expressamente escolhida: **flow-a, variante A**. Versão e adaptações constam em [issue-44.md](../issue-44.md). Capturas geradas no Chrome, durante a validação local de 25/09/2026, com API Spring e H2 2.3.232 em compatibilidade PostgreSQL.

## Comparação por tela

As imagens completas preservam todo o conteúdo. As imagens `viewport` mantêm exatamente o tamanho de tela indicado; no editor, mostram o cabeçalho da seção visível após navegação. São cenários equivalentes por função, com valores reais do teste e contratos atuais, sem copiar os dados ilustrativos do protótipo.

| Tela | Desktop 1440×1000 | Tablet 768×1024 | Celular 390×844 |
| --- | --- | --- | --- |
| Perfil produtivo | [Referência](referencia-productive-desktop.png) · [Real](real-perfil-desktop.png) · [Viewport](real-perfil-desktop-viewport.png) | [Referência](referencia-productive-tablet.png) · [Real](real-perfil-tablet.png) · [Viewport](real-perfil-tablet-viewport.png) | [Referência](referencia-productive-celular.png) · [Real](real-perfil-celular.png) · [Viewport](real-perfil-celular-viewport.png) |
| Etapas e insumos | [Referência](referencia-inputs-desktop.png) · [Real](real-insumos-desktop.png) · [Viewport](real-insumos-desktop-viewport.png) | [Referência](referencia-inputs-tablet.png) · [Real](real-insumos-tablet.png) · [Viewport](real-insumos-tablet-viewport.png) | [Referência](referencia-inputs-celular.png) · [Real](real-insumos-celular.png) · [Viewport](real-insumos-celular-viewport.png) |
| Parâmetros ambientais | [Referência](referencia-parameters-desktop.png) · [Real](real-parametros-desktop.png) · [Viewport](real-parametros-desktop-viewport.png) | [Referência](referencia-parameters-tablet.png) · [Real](real-parametros-tablet.png) · [Viewport](real-parametros-tablet-viewport.png) | [Referência](referencia-parameters-celular.png) · [Real](real-parametros-celular.png) · [Viewport](real-parametros-celular-viewport.png) |
| Revisão e conclusão | [Referência](referencia-quality-desktop.png) · [Real](real-conclusao-desktop.png) · [Viewport](real-conclusao-desktop-viewport.png) | [Referência](referencia-quality-tablet.png) · [Real](real-conclusao-tablet.png) · [Viewport](real-conclusao-tablet-viewport.png) | [Referência](referencia-quality-celular.png) · [Real](real-conclusao-celular.png) · [Viewport](real-conclusao-celular-viewport.png) |
| Consulta da prévia | [Referência](referencia-results-desktop.png) · [Real](real-previa-desktop.png) · [Viewport](real-previa-desktop-viewport.png) | [Referência](referencia-results-tablet.png) · [Real](real-previa-tablet.png) · [Viewport](real-previa-tablet-viewport.png) | [Referência](referencia-results-celular.png) · [Real](real-previa-celular.png) · [Viewport](real-previa-celular-viewport.png) |

## Contexto e modos territoriais

| Tela real | Desktop | Tablet | Celular |
| --- | --- | --- | --- |
| Perfil com Talhões | [Completa](real-perfil-talhoes-desktop.png) · [Viewport](real-perfil-talhoes-desktop-viewport.png) | [Completa](real-perfil-talhoes-tablet.png) · [Viewport](real-perfil-talhoes-tablet-viewport.png) | [Completa](real-perfil-talhoes-celular.png) · [Viewport](real-perfil-talhoes-celular-viewport.png) |
| Escopo e contexto do Inventário | [Completa](real-escopo-desktop.png) · [Viewport](real-escopo-desktop-viewport.png) | [Completa](real-escopo-tablet.png) · [Viewport](real-escopo-tablet-viewport.png) | [Completa](real-escopo-celular.png) · [Viewport](real-escopo-celular-viewport.png) |
| Visão geral derivada | [Completa](real-visao-geral-desktop.png) · [Viewport](real-visao-geral-desktop-viewport.png) | [Completa](real-visao-geral-tablet.png) · [Viewport](real-visao-geral-tablet-viewport.png) | [Completa](real-visao-geral-celular.png) · [Viewport](real-visao-geral-celular-viewport.png) |

## Critérios da inspeção

| Aspecto | Comparação e ajuste aplicado |
| --- | --- |
| Hierarquia | A ficha A apresenta caracterização antes de área/produção. O editor mantém essa ordem numa mesma tela; não inclui as culturas demonstrativas do Talhão como dados cadastrais. |
| Navegação | Percurso local numerado à esquerda no desktop e grade em duas colunas nos tamanhos menores. A navegação do Inventário permanece separada, conforme ADR 0015. O número da seção não representa percentual de conclusão. |
| Contexto | A faixa verde escura identifica o Ciclo real e seu salvamento. A área lateral identifica Fazenda, Inventário, Revisão e recorte. Fatores regionais são apresentados uma única vez em Escopo e contexto (ADR 0007). |
| Tipografia e espaços | Títulos do percurso em Georgia; corpo Segoe UI. Conteúdo principal e navegação separados por 32 px; seções internas por 28–36 px. Bordas claras, superfícies brancas, seleção verde e mensagens de pendência mantêm a linguagem da referência. |
| Controles e mensagens | Campos têm rótulos visíveis e unidades; situação de salvamento vem da API. Etapas mostram somente os blocos escolhidos, com ações de edição, ordem, remoção e cópia. Confirmação de conclusão continua explícita. |
| Responsividade | O protótipo tem largura mínima de 1120 px em tablet/celular ([medições](referencia-dimensoes.json)). O editor real quebra as colunas e os controles; cada captura de teste verifica ausência de rolagem horizontal. O agrupamento do contexto lateral foi corrigido após a inspeção no celular. |
| Teclado e foco | O teste acessa Insumos pelo teclado, ativa com Enter, verifica foco no título e avança por Tab ao primeiro controle do manejo. A marca de foco dos controles é azul, com contorno de 3 px. |

Contrastes conferidos nos pares usados: texto branco sobre botão verde `#1d6b54`, **6,40:1**; texto claro `#d7ece3` sobre faixa `#103b31`, **10,05:1**; texto secundário `#526b63` sobre branco, **5,77:1**, e sobre fundo `#f3f7f4`, **5,33:1**. Conferência pontual das cores e capturas, sem declaração de auditoria integral de acessibilidade.

## Reprodução

Em Frontend, execute `npm run test:e2e -- tests/preenchimento-flow-a.spec.ts`. Os três projetos estão em playwright.config.ts. Cada teste prepara registros independentes pela API e deixa imagens completas/viewport em test-results, nos diretórios com prefixo preenchimento-flow-a. O cenário com Talhões e o sem Talhões preenchem e concluem dois Ciclos, saem/reabrem o Inventário e consultam a prévia persistida.

A referência foi capturada no servidor local de prototype-front-flow-a (npm run dev, porta 4179), com `?variant=A&screen=productive`, `inputs`, `parameters`, `quality` e `results`, nos mesmos tamanhos. Essa pasta preexistente continua fora do commit; as capturas e hashes preservam a versão comparada.

As diferenças de campos, quantidade de passos, escopo territorial e conclusão são as adaptações explícitas aos contratos vigentes, descritas na matriz principal. Este pacote registra a validação local da #44, com [evidências publicadas para a #41](https://github.com/moments342/AgriCycle-Calc/issues/41#issuecomment-5842432827). O aceite integrado do MVP permanece aberto.
