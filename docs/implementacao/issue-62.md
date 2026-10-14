# Issue 62 — Operações e combustível sem citações

Entrega local da [issue 62](https://github.com/moments342/AgriCycle-Calc/issues/62), na família de simplificação 54–66. Base de implementação: `ca62780e85606860f9aa817954dba456a9969328`.

## Contrato entregue

Consumo resumido e operações detalhadas deixam de exigir citação nos inputs, requisitos de cálculo e pendências agrícolas. As fontes anteriores continuam persistidas, disponíveis em consulta secundária e congeladas nos Snapshots. Origem territorial, combustível, Tier, unidades, rendimento horário e alocação permanecem escolhas e dados agrícolas reais.

O catálogo metodológico de emissão e as densidades de compatibilidade `0.85`/`0.88 kg/L` continuam automáticos e inalterados. Não há override de densidade/emissão, potência ou horas separadas. A fração de biodiesel continua explícita, sem presumir Bxx legal ou zero. Consumo positivo é necessário; fração e fator de alocação zero conservam suas regras existentes.

Somente `diasInformados` e `diasPadrao`, substituições que a alocação avançada já admitia, entram no controle `personalizacao: { ativo, campos, camposConvertidos }` por cultura do sistema. Dias informados selecionados prevalecem sobre dias padrão selecionados. Desligar ou deselecionar guarda os números; reativar recupera a seleção. Número apagado no ajuste efetivo permanece pendente. Voltar ao automático remove a seleção daquele campo e conserva seu backup. Sem ajuste, o motor existente conserva `125` para culturas ou `240 × anos do sistema` para pastagem/pousio.

`FatoresOperacoes` concentra a seleção dos dias consumidos por pendências, diagnóstico, adaptador e assinatura. O documento permanece na versão 11. Migração explícita e cópia corretiva conferem a família mesmo nesse schema, preservam ajustes incompletos, modos desativados e fontes antigas. O cliente 11 que omite um controle persistido para a mesma cultura recebe conflito. Remover uma cultura ou confirmar troca de modo/alocação segue o contrato anterior de remoção explícita.

A assinatura projeta somente o caminho de consumo e alocação efetivos: exclui citação, controles sem efeito, dias inativos, fator manual fora do modo manual e datas substituídas por anos não zero. Valores numéricos das operações são normalizados; `100` e `100.0` não invalidam o mesmo consumo. Os anos/dias/unidades/Tiers/identidades efetivos continuam presentes. O adaptador de novas execuções é `ciclo-operacoes-agricolas-v3`; motores, mapeamento canônico e regra Diesel BX conservam suas fórmulas/versões existentes. Snapshots anteriores não são reescritos.

A consulta em resumo oferece as mesmas referências de combustível e dias do formulário por ajuda acessível fora do fieldset de edição, inclusive para documentos legados/Administrador. A consulta não permite alterar valores e não executa motor.

O intake compartilhado do percurso P0.3 conserva ausência da mistura e do fator manual em vez de preencher zero/um. A preparação pública do cálculo avulso exige mistura explícita e fator explícito quando não há alocação avançada; o modo simples envia seu fator 1 legítimo. Essa guarda fica fora do motor. Não habilita operações em **Cálculos anteriores**, cujo conjunto de novas execuções continua limitado pelos contratos de produto existentes (Amônia/CO₂ fóssil).

## Critérios e evidência

| AC do ticket | Evidência |
| --- | --- |
| 1. Sem inputs/bloqueios de citação | `Issue62OperacoesIntegrationTest`, `RequisitosOperacoesIntegrationTest`; formulário sem fonte e diagnóstico por fração necessária |
| 2. Referências e ajustes permitidos | Catálogo/motor sem mudança; seleção dos dois dias; ajuda de conversões e padrões |
| 3. Dados necessários visíveis | Resumo e detalhe em L/ha, kg/ha e L/h; rendimento ha/h e t/h; mistura e fator manual explícitos |
| 4. Exclusividade e trocas | `Issue31OperacoesIntegrationTest`; trocas de modo, alocação e unidade confirmadas no navegador |
| 5. Retenção, migração, cópia e assinatura | HTTP em Documento 11, rejeição do cliente antigo, cópia/oficial imutável, resultado atual após fonte/backup/formato e desatualizado após mudança ativa |
| 6. Massa BX/componentes/alocação | Oráculos literais ADR 0027: `85.3`, `170.6`, `0.028433333333`; `85.6`, `856`, `0.0428`; detalhe `50`, `500`, `0.025` e volume diagnóstico `58.622994652406` |
| 7. Ajuda acessível e larguras | `AjudaContextual`: clique/toque, Enter, Escape e retorno do foco; tabela com rolagem local; desktop/tablet/celular |
| 8. Salvar, retomar, diagnosticar e calcular | HTTP/H2 e navegador reais; modos, Tiers, zeros, faltas, origem duplicada, histórico e recarga |

## Validação executada

- Backend: rodada de união com **102 testes**, 100 aprovados e duas expectativas legadas corrigidas. O focal final executou **26 testes, 26 aprovados, zero falhas/erros/ignorados**, nas classes Issue62 (6), RequisitosOperacoes (6) e Issue37Revisoes (14). Demais 76 da união haviam passado; não foram repetidos sem mudança correspondente. Package sequencial: sucesso.
- Frontend: **28 arquivos / 141 testes Vitest aprovados**. TypeScript/Vite: sucesso, repetido após a correção da ajuda consultável.
- Navegador: **24 percursos aprovados** em Chrome, 8 por largura (1440/768/390). Primeira rodada: 21 aprovados e três falhas no mesmo teste legado que tentava editar antes da atualização explícita do Documento 11. Focal final: **3/3 aprovados**, incluindo barreira de edição, ajuda consultável por Enter/Escape/foco, migração e medida com escala preservada. Há **30 PNGs** (27 da rodada inicial e 3 do focal), além dos traces das falhas conservados.
- Inspeção visual em lote conferiu resumo nas três larguras, controles de dias e legado migrado no celular; verificações de navegador confirmaram ausência de overflow global, foco e salvamento. Detector mecânico Impeccable dos targets iniciais: `[]`; a correção posterior da consulta reutiliza o componente compartilhado e foi validada no focal/build.
- Portas 18081/15173: **zero listeners**, verificado com consulta escalada e `ErrorAction Stop` após encerramento do Playwright/starter. Nenhum Maven concorreu com o starter no mesmo target.

Logs e capturas: `.scratch/simplificacao-execucao/62/` no checkout principal. Red/green observados por HTTP: citação; dias inativos/ajuste vazio; ausência de mistura no avulso; e equivalência numérica `100`/`100.0`. HTTP retornou conflito ao cliente 11 que omite o controle já guardado.

A união pertinente também alcançou a asserção legada de cópia em `Issue37RevisoesIntegrationTest`: agora verifica explicitamente a migração da seleção de renovação anual entregue no #55 antes de normalizar esse controle novo para comparar integralmente todos os dados anteriores. Não altera produto nem retira a verificação do histórico.

## Limites

Testes mutáveis usam H2 descartável; não certificam PostgreSQL nativo nem executam contra o banco de desenvolvimento. O navegador usa Chrome com larguras 1440, 768 e 390 px, incluindo emulação de toque. O aviso de chunk frontend acima de 500 kB permanece como diagnóstico de empacotamento. Não houve deploy, publicação ou fechamento do ticket nesta fatia.
