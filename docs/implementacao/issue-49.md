# Issue 49 — Orientação da ocorrência de queima

Implementação local da [issue #49](https://github.com/moments342/AgriCycle-Calc/issues/49), sobre a base preservada `62ba630`. A consulta comum agora mostra a ocorrência de queima com pendências por campo e Talhão. A edição continua no cadastro único existente. Não foram alterados os fatores, fórmulas, versões dos motores/adaptador ou reconciliações.

## Organização e contrato

`ModuloQueimaCiclo` recebeu a preparação/tentativa antes presente no Lote. `RequisitosQueimaCiclo` é uma leitura pura da declaração, do mesmo plano territorial usado pelo executor e das guardas agrícolas existentes. O módulo reutiliza essa avaliação na preparação; o motor mantém as guardas matemáticas. O Lote conserva transação, persistência, idempotência, atualidade, recálculo mínimo e independência dos resultados.

O diagnóstico usa o endpoint e os identificadores de versão comuns. Não produz emissão, composição, snapshot, contribuição ou auditoria de cálculo. Documento incompleto permanece salvável. Não ocorrência requer declaração explícita em toda a área; zero numérico não substitui essa declaração. Um recorte inválido não autoriza subtotal dos recortes válidos.

Os atalhos identificam ocorrência e Talhão por UUID. Foi corrigido um caso de retomada detectado no navegador: a primeira navegação para a própria seção sugerida não persistia um ponto de versão zero; depois de corrigir a pendência, a sugestão mudava. A navegação agora registra o primeiro ponto, usando o coordenador de autosave existente.

## Matriz integral

| Dado / condição | Unidade e origem | Consumidores / destino | Verificação |
| --- | --- | --- | --- |
| Ocorrência ausente ou não declarada | Sem inferência de zero; Documento salvo | Biomassa, lixiviação e N₂O; situação da queima | HTTP ausente; guia no navegador |
| Registro anterior de queima | Área/tipo anteriores preservados; migração explícita | Mesmos consumidores; botão de atualização existente | Regressões da #29; consulta não migra |
| Modo e cobertura territorial | Consolidado ou todos os Talhões ocupados, sem rateio | Cadastro único por recorte | HTTP recorte omitido, não ocorrência completa e contradição; navegador nos três modos |
| Área ocupada / limite | ha, Documento ou contexto territorial segundo o adaptador existente | Limite e normalização; Perfil produtivo/Talhão | Oráculos #29, limite de área e recorte inválido |
| Produção compartilhada | kg ou t; total consolidado ou derivado das parcelas | Normalização por produto; Perfil produtivo | Regressões #29; sem nova digitação de derivados |
| Área efetivamente queimada quando informada | ha > 0, limitada à área do recorte; manual | Biomassa, lixiviação e N₂O; ocorrência por UUID | HTTP zero inválido; oráculo 0,5 ha |
| Massa seca disponível quando informada | kg/ha > 0 antes da combustão; manual | Biomassa; campo de massa da ocorrência | HTTP ausente/inválido; foco e correção pelo teclado |
| Tipo de resíduo quando informado | Escolha explícita; nenhuma seleção padrão nova | Biomassa, lixiviação e N₂O | HTTP pendência; campo existente |
| Fator de combustão | Fração da referência IPCC 2006/2019 do tipo escolhido | Biomassa; conferir tipo, sem campo novo | Milho 0,8; referência disponível no diagnóstico |
| Categoria de fatores de emissão | Escolha explícita da referência atual | Biomassa; seletor da ocorrência | HTTP ausente; #29 números das categorias |
| Fonte quando há queima | Texto de origem da área, massa e classificação | Mesmos consumidores; fonte da ocorrência | HTTP ausente; navegador foca e salva fonte |
| Não ocorrência com dados contraditórios | Não apaga os dados; solicita correção explícita | Cadastro único; situação da ocorrência | HTTP preserva campos e marca pendência |
| NOx / NO₂ | Queima canônica em base NO; conversão somente na composição aprovada | Reconciliação existente; explicação da consulta/formulário | Regressões #29, sem nova contribuição |
| N₂O por ocorrência / anual | Sem rateio por dias; composição exige 1/jan–31/dez do mesmo ano e território | Reconciliação existente | Histórico e testes #29; explicação explícita |

## Evidências

- Antes da extração: 29 testes HTTP de `Issue29QueimaAcceptanceIntegrationTest`, todos aprovados em H2.
- TDD: consulta ausente falhou por cobertura indisponível e passou; requisitos da ocorrência falharam pela ausência de campo e passaram. Oráculos literais independentes da #29: 400 kg de massa queimada, 1 kg NOx e 0,028 kg N₂O.
- Após extração e orientação: 32 testes HTTP aprovados (29 regressões e 3 novos), incluindo consulta sem efeitos, histórico, cobertura territorial, zero inválido, não ocorrência e campos contraditórios. Uma ampliação detectou por TDD o conjunto vazio de Talhões participantes: a consulta passou a indicar essa pendência, e os 4 testes da orientação passaram (33 casos HTTP distintos no total).
- A primeira execução de navegador encontrou três falhas de retomada; a correção está descrita acima. A repetição aprovou 9/9 jornadas: sem Talhões, com Talhões consolidado e distribuído, em 1440×1000, 768×1024 e 390×844. Inclui teclado, foco, fonte, autosave, retomada e conclusão com os três oráculos.
- Vitest: 138 testes aprovados. Build TypeScript/Vite aprovado. A revisão conjunta e as regressões entre famílias são registradas no relatório de integração das issues 48–52.
- Revisão de bordas: um teste HTTP reproduziu IDs repetidos da produção compartilhada em dois Talhões. A orientação passou a coletar essa produção uma vez e a reutilizar as pendências agrícolas de normalização, incluindo precisão inválida em produção e área. A execução final dessa ampliação aprovou 34/34 testes HTTP (29 anteriores e 5 novos).

Comandos: `mvn -Dtest=RequisitosQueimaIntegrationTest,Issue29QueimaAcceptanceIntegrationTest test`; `npm run test:e2e -- tests/requisitos-queima.spec.ts`; `npm test -- --run`; `npm run build`.

A persistência dos testes usa H2 em modo PostgreSQL, sem certificar PostgreSQL nativo. Esta entrega não certifica exportações PDF/ICV ou o MVP. Publicação/fechamento externo não faz parte das evidências locais acima.
