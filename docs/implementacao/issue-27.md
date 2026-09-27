# Issue 27: nitrogênio com entradas compartilhadas

Registro de implementação da [issue 27](https://github.com/moments342/AgriCycle-Calc/issues/27).

> Registro histórico da versão anterior de N₂O. Desde 26/09/2026, a [ADR 0030](../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md) substitui, para novas execuções, a soma de FSN/FON nas frações de volatilização por NH₃-N + NOx-N. Os oráculos históricos abaixo (N₂O indireto 4,694970 e total 8,188783 kg no cenário consolidado) foram substituídos por 1,873784 e 5,367597 kg, respectivamente. A fórmula legada e esses números permanecem aqui somente como evidência da entrega original; não são o contrato vigente do motor v2. As demais regras de integração continuam válidas.

## Escopo e referências

A entrega integra Nitrate Leaching, NO₂ e N₂O ao Documento agrícola, à conclusão do Ciclo e à prévia da Revisão. As fórmulas existentes permanecem preservadas. A issue exige implementação e verificação local; push, PR, merge, implantação e encerramento remoto não fazem parte desta execução.

Base da implementação: `23240185061fb18fcbdcd1d395800ec19b4104ac`, branch `main`. A dependência #25 estava encerrada na consulta ao GitHub. As alterações locais anteriores em `.gitignore`, diretórios de trabalho e protótipos estão fora deste escopo.

Fontes do contrato:

- `docs/pesquisa-planilha/Mapa de entradas compartilhadas do MVP.md` e pesquisas específicas de Nitrate Leaching, NO₂ e N₂O.
- `docs/specs/contrato-persistente-issue-14.md` e `docs/specs/contrato-previa-consolidacao-recalculo-issue-17.md`.
- ADR 0007: contexto ambiental da Revisão, ajustes de solo e precedência territorial.
- ADR 0023: contribuição canônica, bases temporais e normalização pela produção real.
- ADR 0024: NO₂ de fertilização e NOx de biomassa preservam identidades distintas.

## Fronteiras de verificação

A própria issue aprova HTTP público e percursos reais de navegador. O TDD verifica salvamento, conclusão, histórico e prévia sem mocks do domínio. Os valores esperados devem ser literais derivados das fontes técnicas, independentemente do motor implementado. A interface é verificada em desktop, tablet e 390 px.

As revisões Standards e Spec usam a base acima e o diff desta entrega, com GPT-5.6 Luna e esforço Max. A skill `implement` exige commit na branch atual após a validação e a revisão.

## Conferência da fonte e unidades

Planilha conferida somente em leitura: `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. Fórmulas compartilhadas foram expandidas para evitar tratar uma célula com fórmula compartilhada como constante. Os valores de cache não foram usados como resultados de cenários novos.

### Esterco: N total e TAN são dados diferentes

Em ` Input Data!C476`, o material é `Cattle liquid manure`. `E477` usa o percentual manual de `D477` ou a composição associada ao material em `Data processing`; `G477` multiplica a quantidade de `G476` por essa fração. `I477` consolida essa massa de N. As outras linhas de esterco seguem a mesma estrutura. Assim, a composição de N total do material é uma entrada agrícola legítima e sua massa é derivável da aplicação. O TAN calculado pelo motor de Amônia não substitui essa composição.

Em `BR - Calc!F68`, a fórmula ativa pondera massas de N já derivadas: `I477` e `I488` usam `E786`; `I499` usa `E788`; `I510`, `E789`; `I521`, `E794`; `I532`, `E792`; `I543`, `E793`; `I554`, `E790`; `I565`, `E791`; `I576`, `E795`. Vinhaça e torta de filtro usam `C811`. Esses coeficientes não autorizam usar TAN no lugar de N total.

### NH₃ nos consumidores

NO₂ subtrai NH₃ convertido em N por `14/17` de massas de N na mesma base por hectare. Para N₂O, `BR - Calc!E158` soma o N derivado de NH₃ ao N mineral e divide por FSN; `E159` faz o correspondente para as fontes orgânicas. O quociente exige que numerador e denominador usem a mesma base territorial. Os campos técnicos de N₂O em massa total precisam receber os componentes de NH₃ multiplicados pela área efetiva do escopo, com a origem do snapshot preservada. O nome sem `/ha` não é a justificativa dessa conversão: a justificativa é o cancelamento dimensional da razão.

As expressões particulares da fonte BR, inclusive a soma de FSN no numerador de FracGASF, permanecem preservadas. A integração não substitui a fórmula BR pela equação genérica do IPCC.

### Carbono orgânico do solo

`BR - Calc!F82` identifica o dado de entrada como `t/ha in upper 30cm = t/3000 m3`. `E82` resolve o valor manual de `D82` ou o valor regional da coluna Corg. A conversão para porcentagem ocorre depois, em `E83 = E82/3000*100*(1/1.3)`. Portanto, o formulário e a proveniência devem identificar o dado como **t C/ha nos 30 cm superiores**, e não como porcentagem.

O cálculo seguinte usa `E74 = E83`, volume de 5.000 m³/ha em `E75`, densidade de 1.300 kg/m³ em `E76`, razão C/N de 15 em `E77` e fração 0,95 em `E78`. O rótulo de `B74` menciona 0–50 cm. Essa particularidade já pertence à fórmula da fonte e não é corrigida silenciosamente pela integração.

### Base anual

`BR - Calc!F59:F61` identifica a unidade de nitrato como `kg NO3/ha*year`. `E61` soma a lixiviação direta e o complemento de resíduos/solo; o LCI conserva a saída direta `F71`. N₂O consome `E61` em `E167`, convertido por `14/62`, sem aplicar novamente FracLEACH.

O IPCC define FSN, FON, FCR e as emissões diretas e indiretas de N₂O em base anual, nas páginas 11.7, 11.22 e 11.24. Essa fonte suplementa a identificação temporal; não altera os fatores ou fórmulas BR. [IPCC 2019, volume 4, capítulo 11](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf).

A adaptação deve preservar a estimativa anual do modelo e explicitar essa base nas contribuições e na prévia. A duração civil do Ciclo não autoriza multiplicar por dias/365 nem transformar o resultado anual em massa do período.

## Matriz de aceite

### Captura e compatibilidade

O schema 4 acrescenta o contexto específico do Ciclo e a composição de N total do esterco. A adoção ocorre em salvamento explícito, com auditoria `MIGRAR_DOCUMENTO`; documentos e snapshots anteriores não são reescritos. Copiar uma etapa conserva a composição e sua fonte. As estruturas territoriais do schema 3 continuam válidas.

Chuva anual pertence à Revisão. Argila e carbono orgânico podem ser informados no solo da Revisão ou de um Talhão, cada qual com valor, unidade e fonte; o ajuste de um atributo não suprime os demais atributos regionais. Irrigação anual, raiz, dados de resíduos, queima e pastejo pertencem ao Ciclo. Valores ausentes permanecem ausentes. A declaração de que a produção colhida está em massa fresca habilita seu reaproveitamento no FCR; o Assistente não redigita uma massa agregada de N nos resíduos.

### Oráculos independentes

As expectativas abaixo foram derivadas das fórmulas da fonte, antes da execução pela aplicação. As massas de NH₃ consumidas são os componentes publicados pelo snapshot multiplicados pela área do escopo. Por isso, a multiplicação de componentes já arredondados pode diferir em uma unidade na sexta casa do total histórico de Amônia.

Caso completo: 2 ha, 6 t frescas de milho, ureia 100 kg/ha a 45% de N, vinhaça 120 m³/ha a 0,38 kg N/m³, clima Warm, pH 6,5. Chuva 1.000 mm/ano, irrigação zero declarada, argila 30%, raiz 1 m, Corg 30 t C/ha, absorção de N 60 kg N/ha. Perfil congelado Maize: matéria seca 0,87; razão de resíduos aéreos 1; razão de biomassa subterrânea 0,22; N aéreo 0,006; N subterrâneo 0,007. Área queimada 0,5 ha, fator de combustão 0,8, renovação anual 1 e remoção de resíduos zero. Demais fontes de N são declaradas zero.

| Parcela | Valor esperado |
| --- | ---: |
| NH₃ mineral | 8,910000 kg/ha |
| NH₃ vinhaça | 16,611429 kg/ha |
| N volatilizado como NH₃-N | 21,017647 kg N/ha |
| NO₂ | 2,743533 kg/ha; 5,487066 kg no escopo |
| FCR | 20,566800 kg N/ha; 41,133600 kg N no escopo |
| Nitrato LCI direto | 130,192422 kg NO₃/ha/ano |
| Nitrato adicional de resíduos | 21,859570 kg NO₃/ha/ano |
| Nitrato total técnico | 152,051993 kg NO₃/ha/ano; 304,103985 kg NO₃/ano no escopo |
| N₂O direto | 3,493814 kg/ano |
| N₂O indireto | 4,694970 kg/ano |
| N₂O total | 8,188783 kg/ano |

As parcelas de N₂O e NOx da combustão de biomassa não são adicionadas às contribuições deste ticket. O fator de combustão participa da disponibilidade de resíduos no FCR. A emissão da biomassa é uma capacidade separada.

Caso territorial: dois Talhões de 1 ha, cada um com 3 t frescas e as mesmas doses do caso anterior, sem queima. Cada Talhão tem FCR de `3000 × 0,87 × 0,006 + 3000 × 0,87 × 2 × 0,22 × 0,007 = 23,698800 kg N`. O nitrato técnico publicado por recorte é 155,380861 kg/ano; sua soma é 310,761722 kg/ano, enquanto o LCI direto permanece 260,384844 kg/ano. O N₂O por recorte é 4,156602 kg/ano (direto 1,796124; indireto calculado a partir de NH₃ e nitrato), totalizando 8,313204 kg/ano. Uma etapa adicional de sementes não adiciona solo, área ou FCR ao cálculo.

### Critérios

| Critério | Comportamento a verificar | Evidência |
| --- | --- | --- |
| 1.1 | Aplicações canônicas, produção/FCR e queima reutilizadas em lixiviação | CadeiaNitrogenioIntegrationTest: aplicações, FCR, queima e dois Talhões; normalização de esterco compartilhada com NO₂. |
| 1.2 | Chuva, irrigação, argila, raiz e carbono com origem e unidade | ContextoNitrogenioIntegrationTest: congelamento e validação; CadeiaNitrogenioIntegrationTest: equivalência dimensional nas quatro unidades de perda de carbono. |
| 1.3 | Nitrato LCI distinto do total técnico, base anual preservada | CadeiaNitrogenioIntegrationTest: LCI 260,384844 kg versus técnico 304,103985 kg; Ciclo de seis meses mantém base anual. |
| 1.4 | Parcelas de lixiviação consumíveis por N₂O sem NO₂ | Snapshot de N₂O referencia o snapshot de nitrato técnico pelo ID e não contém dependência de NO₂. |
| 1.5 | Contribuição, detalhe, estado e territorialidade na prévia | HTTP de dois Talhões, falha de recorte sem subtotal e percurso nitrogenio-ciclo.spec.ts nos três tamanhos. |
| 1.6 | HTTP e snapshots reconciliados com literais documentados | Oráculos acima reconciliados via conclusão, histórico e prévia em CadeiaNitrogenioIntegrationTest. |
| 2.1 | Componentes atuais de Amônia e aplicações alimentam NO₂ | Issue27NitrogenioIntegrationTest: ureia, vinhaça e esterco com N total e fonte próprios; TAN não substitui composição. |
| 2.2 | Grafo versionado e origem exata da dependência | Lote mvp-nitrogenio-v1, versões de motores/adaptadores e ID exato de Amônia conferidos por HTTP. |
| 2.3 | Amônia indisponível bloqueia NO₂ sem snapshot fictício | Issue27NitrogenioIntegrationTest: Amônia inválida bloqueia NO₂ sem snapshot; tentativa real parcial gera somente snapshot de erro. |
| 2.4 | NO₂ aparece na conclusão e prévia | Issue27NitrogenioIntegrationTest e percurso de navegador: NO₂ na conclusão e na prévia. |
| 2.5 | NO₂ permanece distinto de NOx de biomassa | CadeiaNitrogenioIntegrationTest: fluxo NO₂ próprio, sem contribuição NOx de biomassa. |
| 2.6 | Regressão numérica independente e HTTP completo de NO₂ | Literais de ureia/vinhaça, esterco e agregação mista conferidos por HTTP; contribuição mista 8,457012 kg, área 2 ha. |
| 3.1 | N₂O depende de Amônia e lixiviação, sem depender de NO₂ | IDs atuais de Amônia e Nitrate Leaching conferidos no snapshot N₂O; nenhuma dependência de NO₂. |
| 3.2 | Base dimensional de NH₃ demonstrada antes da adaptação | Conferência dimensional documentada e caso 2 ha/6 t: componentes NH₃ por hectare convertidos para massa do escopo. |
| 3.3 | N₂O reutiliza produção/FCR, aplicações e queima | CadeiaNitrogenioIntegrationTest: FCR com queima e sem queima, aplicações e produção fresca congelada. |
| 3.4 | Diagnósticos distintos da contribuição, sem duplicar biomassa | Direto 3,493814 kg e indireto 4,694970 kg preservados; contribuição única N₂O 8,188783 kg/ano, sem biomassa. |
| 3.5 | Falha de dependência bloqueia N₂O e preserva sucessos independentes | HTTP: clima ausente preserva nitrato; nitrato negativo e recorte inválido bloqueiam N₂O e preservam motores independentes. |
| 3.6 | Conclusão e prévia demonstram o grafo com literais rastreados | Conclusão idempotente, histórico, grafo e prévia conferidos com os literais documentados e pelo navegador. |

## Estado da verificação

Verificação local em 16/09/2026:

| Verificação | Resultado | Evidência local |
| --- | --- | --- |
| Backend, suíte completa (`mvn test`) | 218 testes, zero falhas/erros/ignorados | `.scratch/issue27-backend-full-final.log` |
| HTTP de nitrogênio em PostgreSQL 18.4 | 20 testes, zero falhas/erros/ignorados; migrações Flyway e validação do schema reais | `.scratch/issue27-postgres-final.log` |
| Frontend, suíte completa (`npm test -- --run`) | 87 testes em 21 arquivos, todos aprovados | `.scratch/issue27-frontend-full.log` |
| TypeScript e produção (`npm run build`) | Aprovado | `.scratch/issue27-build-final-verified.log` |
| Navegador em 1440, 768 e 390 px | 72 percursos distintos aprovados na suíte geral e nas repetições direcionadas | `.scratch/issue27-browser-full.log`, `.scratch/issue27-browser-affected-final.log`, `.scratch/issue27-browser-remaining-final.log` |
| Formulário ambiental após ajuste visual | 3 percursos aprovados, um por tamanho, sem transbordamento horizontal | `.scratch/issue27-browser-visual-final.log`; capturas em `.scratch/issue27-visual-final/` |

A suíte geral de navegador aprovou 66 de 72 percursos. Os seis casos restantes tinham seletores de detalhes de Amônia incompatíveis com a presença dos novos motores. Após delimitar o painel, 33 de 36 percursos afetados passaram; os três restantes esperavam a antiga formatação textual do pH. A asserção foi atualizada preservando o valor, a fonte e a condição climática; os nove percursos finais (três casos em cada tamanho) passaram. Assim, todos os 72 percursos distintos têm resultado aprovado, sem teste ignorado. O formulário ambiental recebeu ainda inspeção visual e ampliação dos campos de fonte.

Os testes PostgreSQL executaram as classes `ContextoNitrogenioIntegrationTest`, `Issue27NitrogenioIntegrationTest` e `CadeiaNitrogenioIntegrationTest` no banco local isolado `issue27_test`; a instância temporária foi encerrada após a verificação.

## Bloqueios de dados e bases territoriais

Valores ausentes não são tratados como zero. A base de produção fresca precisa ser declarada para derivar FCR. N total de esterco exige composição e fonte próprias; TAN da Amônia não é usado como substituto.

Aplicações de nitrogênio todas distribuídas reutilizam área e produção reais por Talhão e ajustes de solo com precedência por campo. Para Nitrate Leaching e N₂O, falta de produção positiva de um recorte bloqueia a tentativa completa: não se distribui a produção consolidada nem se publica subtotal. NO₂ admite recorte sem produção, mantendo a massa e deixando a razão por tonelada do recorte indisponível.

Combinar aplicações consolidadas e distribuídas é calculável em NO₂, somando massas e normalizando pela área/produção do Ciclo. Nitrate Leaching bloqueia essa mistura porque solo e FCR não podem ser somados em áreas sobrepostas nem rateados sem informação. Quantidades extensivas positivas globais de pastejo, perda de carbono, solo orgânico e queima não são replicadas por Talhão. Pastejo e perda de carbono podem usar unidades por hectare; ausência explicitamente declarada como zero é válida. Esses bloqueios aparecem na prévia com motivo, preservando os cálculos independentes.

## Standards

Revisão independente com GPT-5.6 Luna/Max. Corrigidos: distinção dos cinco estados contratuais na tela; duplicação do mapeamento de esterco; projeção de contribuições deslocada do serviço para o projector; construção compartilhada de subexecuções e adaptação agregada. Confirmação limitada dos ajustes: PASS. Permanece uma observação heurística não bloqueante sobre agregação semelhante de NH₃ nos dois consumidores. A regra do catálogo legado de EmissaoWorkflow foi reavaliada e não se aplica ao grafo territorial de Ciclos.

## Spec

Revisão independente com GPT-5.6 Luna/Max encontrou a conversão de perda de carbono total em kg C sem divisão pela área. Corrigida com RED/GREEN HTTP para quatro unidades equivalentes: 1 t C, 1.000 kg C, 0,5 t C/ha e 500 kg C/ha, em 2 ha, produzem 33,333333 kg N/ha de FSOM e 66,666666 kg N publicados no escopo N₂O. Confirmação limitada: PASS; nenhum outro achado confirmado na revisão. A correção final da produção territorial derivada também recebeu rechecagem limitada PASS.

Resumo da revisão: Standards sem violação remanescente, com uma observação heurística de baixa prioridade; Spec sem achado remanescente.

## Regressões verificadas durante a implementação

- Contexto schema 4 e N total de esterco preservados em salvamento, histórico e cópia; pH regional continua disponível quando o ajuste manual informa somente carbono.
- Nitrato negativo não entra na prévia nem alimenta N₂O. Falha de um recorte obrigatório não publica resultados parciais.
- Uma etapa sem nitrogênio não duplica solo/FCR em aplicações distribuídas.
- A soma validada da produção dos Talhões pode ultrapassar a precisão máxima de uma entrada individual; os novos adaptadores preservam esse total sem impedir a conclusão.
- O autosave adota a representação confirmada pelo servidor quando não houve edição durante a chamada. A diferença de ordem dos campos JSON do novo contexto não dispara salvamentos repetidos; edições feitas durante a chamada continuam na fila.
- Navegação, somente leitura, conflitos, repetição idempotente, perdas de resposta e retomada permanecem cobertos pelos percursos existentes. Seletores de Amônia foram delimitados ao seu painel, pois os demais motores agora têm seções homônimas.
- O coeficiente 0,6 de vinhaça/torta de filtro foi conferido em BR - Calc!C811/F68. O aviso do motor passou a citar essas células, mantendo a fórmula intacta.
