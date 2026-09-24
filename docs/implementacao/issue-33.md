# Issue 33: cadastro manual PestLCI

Referência: [issue 33](https://github.com/moments342/AgriCycle-Calc/issues/33), contrato atualizado em 19/09/2026. Base local: `78a56d16683a8c2786243fdb09886d23ad44873d`.

## Complemento autorizado em 24/09/2026: destinos regionais v2

A [ADR 0028](../adr/0028-pestlci-reparte-fora-do-campo-por-destino-regional.md) resolve explicitamente a incompatibilidade descrita no registro histórico abaixo. Após a [auditoria no Excel e nas fontes DTU](issue-33-validacao-referencias.md), a execução `pestlci-manual-destinos-v2` usa os fatores congelados O/P/Q (14/15/16) e gera quatro contribuições: ar, solo agrícola, solo natural e água superficial. Os diagnósticos M/N/O permanecem separados e não causam bloqueio nas novas execuções. Nenhuma planilha original foi alterada.

São preservados zero, ausência, precedência inicial/secundária e seleção do par campo/fora completo. Os fatores canônicos devem ser presentes, numéricos, entre zero e um e somar um com tolerância `10^-9`; falhas não geram contribuições PestLCI parciais. pH/Corg ilegíveis impedem somente seu diagnóstico. Cada contribuição conserva aplicação/substância, recorte, origem, fator, referência e versão do mapeamento. O frontend consulta os destinos finais e continua mostrando o diagnóstico original separadamente.

Consultas não reescrevem lotes ou Snapshots: v1 mantém seu bloqueio histórico e apenas ar canônico; o formato anterior à integração continua sem avaliação PestLCI retroativa. A correção é específica ao fluxo de Ciclos, não certifica o cadastro legado nem o simulador PestLCI externo.

Verificação integrada do complemento: backend completo **343 testes aprovados**, incluindo **24 casos HTTP PestLCI**, sem falhas, erros ou testes ignorados; frontend **105 testes em 22 arquivos** e build TypeScript/Vite aprovados. Navegador completo: **135 cenários aprovados**, incluindo seis percursos PestLCI em desktop (1440 px), tablet (768 px) e celular (390 px). A consulta dos quatro destinos, a reabertura após recarregar, os diagnósticos separados, o zero inicial e os resultados secundários foram verificados. Capturas dos resultados nas três larguras foram inspecionadas, sem cortes ou transbordamento horizontal. Logs locais: `.scratch/issue33-validacao/backend-final.log`, `frontend-final.log`, `build.log` e `browser-final.log`; capturas em `Frontend/test-results/pestlci-ciclo-*/`. Base da revisão: `a849d623196ae79c565b158e27fffad372397574`. A entrega continua local, sem push, PR, merge, implantação ou alteração do ticket remoto.

Os casos HTTP verificam SC42 com fatores de Mato Grosso, SC65 com defaults DTU injetados apenas na fixture, contribuições e Snapshot persistidos, zero inicial, fallback secundário, ambas as formas de par inicial parcial, Talhões sem rateio de produção, fator ausente/ilegível/negativo/maior que um/soma inválida, isolamento de falhas e leitura dos formatos históricos v1 e anteriores à integração. Valores esperados são literais independentes do motor, com tolerância `10^-12`. O pH ilegível do caso SC65 também prova que diagnósticos não invalidam destinos com fatores corretos. A persistência foi exercitada em H2 no modo PostgreSQL; não se declara certificação em PostgreSQL nativo.

O ciclo RED/GREEN registrou a ausência inicial de destinos na API e na tela. A falha posterior do teste de recarregamento foi corrigida no próprio teste para percorrer Meu trabalho → inventário → prévia, sem modificar o comportamento de navegação da aplicação.

### Standards do complemento

Revisão independente GPT-5.6 Luna/Max: nenhuma violação documentada. O executor segue a ADR 0028 quanto a versão, fatores, validação e falha integral; as contribuições seguem a ADR 0023; os testes usam HTTP e oráculos independentes; a interface separa resultados e diagnósticos sem expor células. Foram consideradas duas heurísticas: identificadores de destinos distribuídos entre Java/TypeScript (duplicação/primitivos) e inclusão distribuída entre executor, projeção, tipos e tela. Essas fronteiras correspondem à arquitetura existente; uma abstração compartilhada maior não foi necessária para a correção.

### Spec do complemento

Revisão independente GPT-5.6 Luna/Max: aprovação funcional, sem requisito ausente ou implementação incorreta no escopo. Foram sinalizados a separação insuficiente das contagens históricas de testes e o texto temporário da revisão em andamento; a hierarquia abaixo foi explicitada como registro v1 e esta seção foi finalizada. O revisor também apontou `.gitignore`, mas esse arquivo já estava alterado antes deste complemento e ficou fora do commit. Não há achado funcional residual. O cadastro PestLCI legado permanece fora do escopo, conforme a ADR.

Resultado: Standards sem violações documentadas, com duas heurísticas avaliadas; Spec aprovada, com a apresentação histórica da documentação corrigida e a alteração alheia excluída. Implementação e verificação integrada conduzidas pelo agente principal; revisões independentes conduzidas por dois agentes Luna/Max. O aceite local da issue #33 está concluído para o fluxo de Ciclos, sem certificar todo o modelo PestLCI externo ou o aceite integrado #41.

## Registro histórico da implementação v1

As seções a seguir descrevem o estado anterior à correção v2. A pendência metodológica nelas registrada é resolvida pela ADR 0028 para novas execuções; continua aplicável aos Snapshots históricos v1.

### Fluxo entregue e limite de aceite da v1

O Documento agrícola schema 9 recebe resultados externos por aplicação de defensivo e por substância. Permite digitação, rascunho incompleto, retomada, correção, conclusão, consulta somente leitura e prévia. Produto e dose são metadados opcionais; fonte, versão e CAS declarados são preservados. Não há upload, integração externa, composição comercial nem conversão de dose em distribuição.

**Na v1, o aceite metodológico integral permanecia pendente:** as fórmulas de solo/água do workbook usam colunas incompatíveis com os destinos. Aquela versão preservava suas projeções literais como diagnóstico, com bloqueio `MAPEAMENTO_PESTLCI_PENDENTE`; somente o ar gerava contribuição válida. Isso seguia a exigência do ticket de não inventar um mapeamento para encerrar o aceite. A implementação não declarava corrigida a planilha nem certificado o motor legado.

### Conferência da fonte original na v1

Workbook lido sem alteração: `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`.

| Saída | Fórmula/célula | Regra efetivamente observada |
|---|---|---|
| Ar | `BR - LCI!D806` | `C325` inicial quando preenchido, senão `C499` secundário. Sem fator regional. |
| Solo agrícola | `BR - LCI!D1339` | Se `D325` **ou** `F325` está preenchido, usar o par inicial inteiro; senão `D499/H499`. Campo direto + fora do campo × índice 12 da busca iniciada em B. |
| Solo natural | `BR - LCI!D1510` | `F325` inicial quando preenchido, senão `H499`; índice 13. |
| Água superficial | `BR - LCI!D1157` | Mesma precedência fora do campo; índice 14. |

Os índices 12/13/14 resolvem **M/N/O**. Os cabeçalhos `BR - Calc!M949:Q949` são, respectivamente, Soil pH, Corg, solo agropecuário, solo de vegetação natural e água. Usar pH como fração de solo agrícola ou Corg como fração de solo natural não estabelece um destino ambiental válido. O resultado destinado à água usa o fator de solo agropecuário. As três saídas recebem `papel=DIAGNOSTICO` e `mapeamento=PENDENTE` no Snapshot.

A fonte da DTU confirma outro mapeamento: [OLCA-Pest DefaultEmissions V1.0](https://backend.orbit.dtu.dk/ws/portalfiles/portal/337037590/OLCA-Pest_DefaultEmissions_V1-0.xlsx), SHA-256 `bd3425265fe242192e7e07db2ec4add828800809de6bd33b2af824dc1000a756`, `NoBufferRes!R43:V43`: ar direto, campo + fora × AgriSoil, fora × NatSoil, fora × Water, folhas diretas. Isso demonstra a incompatibilidade; não é uma errata oficial do ICVCalc nem autoriza trocar silenciosamente seus índices. A decisão pendente é adotar uma correção explícita dos destinos ou obter confirmação/errata da metodologia. O fallback do workbook deve continuar preservado em qualquer decisão futura.

O motor antigo `MotorPesticidasPestLci` permanece no cadastro legado e não é usado na conclusão de Ciclos. A execução nova `pestlci-manual-workbook-v1` evita seu fator indevido no ar e seu total que sobrepõe campo/fora do campo. Snapshots antigos não são reescritos. O novo fluxo não apresenta um total de pesticidas nem soma inicial, secundária e projeções.

### Contrato do documento e resultados da v1

- `Entrada.pestLci[]` mantém UUID de cada registro e herda UUID, produto e dose da aplicação. A cópia de etapa gera novos IDs de aplicação e registro, preservando os valores declarados.
- Os quatro compartimentos iniciais e sete secundários são medidas textuais em `kg/ha`, com escala explícita até 12 casas. Mapas ausentes são vazios, nunca números zero. Fração, kg total, negativos e precisão incompatível são rejeitados pelo salvamento, sem alterar a versão persistida.
- Substância é obrigatória na conclusão. Fonte, versão e CAS são opcionais e não representam validação de identidade química externa.
- Para o ar, inicial zero prevalece sobre qualquer secundária. Para o solo, a seleção é do par campo/fora inteiro: um membro inicial impede usar o membro secundário do outro campo. O par selecionado incompleto fica pendente, sem converter o vazio em zero.
- Folhas, absorção, água subterrânea e degradação permanecem dados brutos consultáveis no Snapshot. As fórmulas LCI auditadas não fundamentam promovê-los automaticamente a contribuições adicionais.
- Cada recorte usa sua própria área. Produção consolidada não é rateada entre Talhões; sem produção própria, a normalização por kg de produto do recorte é nula.
- Snapshots congelam o documento, o contexto regional, valores, origens inicial/secundária, fatores e referências. As contribuições de ar conservam os IDs da aplicação/substância, área, base do Ciclo, fonte e versão. Resultados de solo/água são consultáveis separadamente e não entram como contribuições válidas.
- Os comandos existentes mantêm responsável, somente leitura, versão esperada, idempotência e auditoria. Não foi necessária migração SQL: o documento e os resultados usam a persistência JSON versionada existente.
- Uma rejeição HTTP 400 no autosave mantém a mensagem e os campos locais, mas permite enviar um novo comando após a correção. Recibos incertos por falha de rede continuam sendo reenviados com a mesma chave antes das alterações posteriores. A descrição de erro do campo não altera seu nome acessível, e várias substâncias da mesma aplicação conservam a mesma identificação na consulta.
- A retomada automática encontra a etapa com a primeira pendência PestLCI, inclusive nas entradas de recortes territoriais. Produto opcional vazio aparece como não informado, sem ser apresentado como produto cadastrado ou aplicação não ocorrida.
- Falha de interpretação de valores/fatores registra a tentativa PestLCI com erro, sem contribuição parcial, e preserva a conclusão e os motores independentes. A consulta de lotes anteriores respeita `versoesMotores` persistido: informa que PestLCI não foi avaliado naquela conclusão, sem criar avaliações retroativas ou alterar contribuições históricas.

### Oráculos independentes da v1

O caso brasileiro usa [Embrapa, Documentos 132, 2021](https://www.infoteca.cnptia.embrapa.br/infoteca/handle/doc/1134598), figura 16, p. 27: glifosato, CAS 1071-83-6, cenário Soja_Norte_MT. Para a dose e área do exemplo publicado, os valores preparados externamente são ar `0.05`, campo `0.944`, folhas `0`, fora `0.00562`, em kg/ha. Nenhuma formulação comercial foi inferida.

No teste sintético de 2 ha, o ar é **0.1 kg**, independentemente da dose cadastral. Os fatores congelados de Mato Grosso são pH `5.383696842944581`, Corg `44.66323544767919` e solo agropecuário `0.3594942470312924`. Os diagnósticos literais são `0.97425637625734854522`, `0.2510073832159570478` e `0.002020357668315863288` na unidade declarada pelo workbook. Esses números são oráculos aritméticos independentes, não emissões ambientalmente validadas. A tolerância HTTP dos diagnósticos é `1e-12`, devido à desserialização numérica JSON; os valores de entrada permanecem texto decimal exato.

### Verificação histórica da v1: 335 testes backend

- Backend completo final: **335 testes, zero falhas/erros ou testes ignorados**, Maven `test`; log `.scratch/issue33-backend-final.log`. Inclui **16 casos próprios** pela API HTTP, sem mocks internos, cobrindo rascunho, correção, unidades, precedência, permissões, versão, idempotência, recortes territoriais, retomada, lote histórico e isolamento de falhas. JDBC foi usado somente para preparar duas situações que a API atual não cria: catálogo corrompido e lote anterior à integração. Os 16 casos também passaram isoladamente em `.scratch/issue33-review-green.log`.
- Frontend: **105 testes em 22 arquivos**, Vitest, e **build TypeScript/Vite aprovado** após os ajustes de apresentação e autosave; logs `.scratch/issue33-frontend-full.log` e `.scratch/issue33-build-final.log`.
- Navegador completo: **135 cenários aprovados**, `.scratch/issue33-browser-final.log`. Após as correções da revisão, os **seis percursos PestLCI passaram novamente**, `.scratch/issue33-browser-review.log`, em desktop (1440 px), tablet (768 px) e celular (390 px). Os testes próprios estão em `Frontend/tests/pestlci-ciclo.spec.ts`; cobrem digitação, persistência, retomada, rejeição/correção, várias substâncias, conclusão e consulta. Capturas em `.scratch/issue33/browser-review/` foram inspecionadas visualmente; os percursos verificam ausência de transbordamento horizontal e de erros de página.
- O ciclo RED/GREEN registrou falhas reais antes das correções: cadastro inicialmente recusado, conclusão ainda indisponível, rótulo indevido de CO₂, acessibilidade/correção após valor negativo e cinco asserções dos achados da revisão (`.scratch/issue33-review-red.log`). Os resultados finais acima correspondem às verificações aprovadas; as tentativas anteriores foram preservadas como evidência local.
- Persistência exercitada em H2 no modo PostgreSQL. Esta entrega não inclui certificação em servidor PostgreSQL nativo nem implantação.

### Entrega da v1

Implementação conduzida pelo agente principal. Revisão Standards/Spec segue a skill `code-review` com agentes Luna/Max. Escopo local, com commit na branch atual. Push, PR, merge, deploy e fechamento do ticket não integram esta entrega.

### Standards da v1

A revisão independente identificou cinco pontos: isolamento de falha no executor PestLCI; preservação do grafo dos lotes anteriores; referências técnicas do workbook expostas na tela; retomada da etapa com pendência de substância; e resumo vazio de produto opcional. Todos foram corrigidos e reconferidos pelo revisor, sem achados residuais nesses pontos. Células, índices e colunas permanecem na documentação e no Snapshot, fora da interface agrícola.

As duas heurísticas adicionais foram inclusão distribuída do motor e duplicação dos nomes dos compartimentos entre Java e TypeScript. Foram mantidas as fronteiras existentes de persistência, API e tela; criar um registro genérico de motores ou geração de contratos não é necessário para este fluxo.

### Spec da v1

A revisão independente confirmou o bloqueio metodológico como cumprimento do contrato de não validar ambiguidades. Identificou a retomada da segunda etapa pendente como defeito funcional; foi corrigido, coberto nas duas variantes territoriais e encerrado pelo revisor. Registrou CAS como metadado opcional além do mínimo do aceite; foi mantido para rastreabilidade da substância, sem validação química, cálculo ou obrigatoriedade adicionais.

Resultado da revisão: Standards teve cinco defeitos corrigidos e duas heurísticas avaliadas; Spec teve um defeito corrigido e uma observação de escopo opcional. Nenhum defeito reportado permanece aberto em qualquer eixo. O aceite metodológico de solo/água permanece pendente conforme a seção inicial.
