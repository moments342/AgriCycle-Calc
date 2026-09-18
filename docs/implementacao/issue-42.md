# Issue #42: bases explícitas para composições de nitrogênio

Especificação: [#42](https://github.com/moments342/AgriCycle-Calc/issues/42). Complementa a #29 e resolve a dependência metodológica correspondente do [aceite integrado #41](https://github.com/moments342/AgriCycle-Calc/issues/41), sem substituir os demais critérios do MVP. Base de revisão: `83be55fdd1b1c4dec577f10d8e133ce615510fa4`, branch `main`.

## Conclusão e fontes

- **D54 está por hectare.** WFLDB v3.5, seção 3.9.4, p. 38, fornece a equação/fator; seção 3.9.5.1, p. 39, explicita kg NO2/ha. O workbook confirma a normalização nas entradas da coluna I, inclusive conversão da coluna H por produtividade, e em `Data processing!G4`. A divergência de D798 é a falta de normalização entre parcelas; alterar o rótulo de D54 não a resolveria.
- **NOx da queima está expresso como NO.** Andreae e Merlet (2001), Tabela 1, p. 959 (PDF p. 5), fonte dos fatores reproduzidos pelo IPCC 2006/2019, declara essa base. A conversão para base NO2 é `46/30`; não redefine a espécie como NO2 puro.
- **N2O do solo é anual; a queima é massa por ocorrência.** IPCC 2019, cap. 11, pp. 11.5–11.7 e 11.22–11.24, e cap. 2, eq. 2.27, p. 2.50. Os eventos precisam pertencer ao mesmo território/período; não há rateio por duração nem repetição da parcela anual por evento.

Documentos, tabelas, páginas, links e cadeia de células estão na [pesquisa de NOx](../pesquisa-planilha/Emissão%20de%20Biomassa%20queimando/Convencao%20de%20massa%20NOx%20-%20issue%2042.md) e na [pesquisa de unidades/período](../pesquisa-planilha/NO2/Unidades%20e%20periodo%20das%20composicoes%20-%20issue%2042.md). Workbook somente lido, sem recálculo, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`.

O [ADR 0026](../adr/0026-composicoes-legadas-exigem-bases-explicitas.md) distingue essas evidências da convenção adotada pelo software: N2O só recebe composição para um Ciclo cobrindo exatamente um ano civil. O IPCC não define o objeto Ciclo nem impõe esse calendário. É uma restrição conservadora de suporte, incluindo anos bissextos, sem inferir cobertura anual de qualquer intervalo de 365 dias. Não restou dúvida de fonte necessária à entrega que exigisse consultar o responsável metodológico.

## Comportamento entregue

Novos Snapshots de biomassa recebem `composicoes-legadas-v2`, com a soma literal e componentes originais intactos, além de uma `reconciliacao` versionada. O grafo passa a `mvp-composicoes-v2`. Os motores e suas contribuições canônicas não foram alterados; não há migração ou atualização retroativa de Snapshots.

| Composição | Quando recebe quantidade na base comum | Caso de 2 ha |
| --- | --- | --- |
| D798 | NO2 absoluto e NOx da queima válidos no mesmo Ciclo/lote e área, usando a massa absoluta do motor uma vez e `46/30` na queima | `5.487066 + 1 × 46/30` → **7.020399 kg de NOx como NO2**; literal continua **3.743533** |
| D797 | N2O anual e queimas do mesmo escopo, Ciclo de 01/01 a 31/12 do mesmo ano | **8.188784 + 0.028 = 8.216784 kg N2O**; duas queimas de 0.014 kg não repetem a parcela anual |
| D797 em semestre, intervalo cruzando anos ou multianual | `PERIODO_ANUAL_INCOMPATIVEL`, sem `quantidadeComposta` | Massas originais e soma literal preservadas, sem anualização |
| Parcela ausente/inválida | `PENDENTE_COMPONENTE_OBRIGATORIO`, sem quantidade parcial | Ausência não vira zero |

Cada reconciliação registra área, datas declaradas, Talhões, cobertura da queima, identidades das ocorrências, Snapshots das parcelas e razão de conversão. Recorte explicitamente sem queima integra a cobertura, mas não cria ocorrência. O cadastro vigente rejeita IDs duplicados e dois registros no mesmo Talhão. A ocorrência pertence ao período declarado do Ciclo: não foi inventada uma data independente de evento.

A UI apresenta base de massa, intervalo, área, número de ocorrências, conversão das parcelas e indisponibilidade com motivo. Células e códigos de implementação ficam fora da linguagem da tela. A soma literal permanece diagnóstico; nem ela nem a reconciliação entram novamente na Prévia. Snapshots v1 mantêm a leitura anterior, sem reconciliação calculada pelo frontend.

## Verificação reproduzível

- HTTP real: `cd Backend; mvn -q -Dtest=Issue29QueimaAcceptanceIntegrationTest test`. As regressões desta entrega estão junto à fixture territorial da #29 e usam oráculos literais independentes, incluindo 2 ha, duas ocorrências, um recorte sem queima, anos 2026/2024, três períodos incompatíveis, origem dos Snapshots, ausência de componente, escopos incompatíveis, idempotência e rejeição de duplicidade.
- Navegador real: `cd Frontend; npm run test:e2e -- tests/composicoes-ciclo.spec.ts`. **9/9 passaram**: anual, curto e incompleto em 1440×1000, 768×1024 e 390×844, API real e H2 de teste. Capturas em `Frontend/test-results/composicoes-ciclo-*`; verificadas legibilidade, abertura dos detalhes, valores, avisos e ausência de overflow. Não é uma certificação PostgreSQL.
- Frontend completo: `npm test -- --run`: **95/95 passaram**, incluindo leitura do Snapshot v1 em `ResultadosCiclo.test.ts`.
- Build: `npm run build`: **passou** com TypeScript e Vite. A primeira tentativa sofreu `spawn EPERM` do sandbox; a repetição autorizada fora dessa restrição passou.
- Backend completo: `mvn -q test`: **283 testes em 43 classes, zero falhas, erros ou ignorados**; a classe HTTP da queima/composições passou seus **29 casos**.
- Navegador completo: `npm run test:e2e`: **99/99 passaram**, zero falhos ou ignorados, nas três resoluções contra API real/H2.
- Revisões independentes `code-review`, GPT-5.6 Luna/Max: **Standards: 0 violações documentadas e 0 smells acionáveis; Spec: 0 requisitos faltantes, desvios de escopo ou defeitos confirmados**. Código revisado contra a base acima; trabalho alheio excluído do índice.
- Conferência final da interface contra as diretrizes locais: preservação da linguagem visual, legibilidade, alinhamento, conteúdo sem cortes e detalhes funcionais. Após incluir também a abertura dos detalhes de N2O, os nove percursos focais foram repetidos: **9/9 passaram**.

## Aceite e limites

| Critério da #42 | Evidência |
| --- | --- |
| Rastrear D54/E54/entradas com área diferente de 1 ha | Pesquisa de unidades, fórmulas compartilhadas expandidas, oráculo HTTP de 2 ha |
| Identidade e fatores de NO2/NOx | Andreae/Merlet Tabela 1, WFLDB, ADR 0026 e parcelas com razão 46/30 |
| Ano/eventos/escopos sem duplicação | Regra anual explícita, IDs de ocorrência, cobertura territorial e regressões de calendário/idempotência |
| Decisão e fontes, separadas de escolhas do produto | ADR 0026 e duas notas de pesquisa |
| API/UI, fluxos e histórico preservados | Projeção v2 separada; motores intactos; teste de leitura v1; Snapshot imutável e Prévia sem contribuição extra |
| Regressões HTTP independentes | `Issue29QueimaAcceptanceIntegrationTest`, métodos `issue42*` e regressões preexistentes ampliadas |
| Desktop/tablet/390 px | `composicoes-ciclo.spec.ts`, 9 percursos reais |
| Documentação e #41 | Este registro, contrato de resultados, ADRs e vínculo preservado no tracker |

A resolução libera somente a compatibilidade suportada e testada destas projeções. Não permite somar N2O anual entre Ciclos sem prova de cobertura, não implementa vários eventos datados no mesmo Talhão, nem aprova o restante da #41. Esses limites são explícitos; não são supridos por divisão por dias ou por hipóteses ocultas.
