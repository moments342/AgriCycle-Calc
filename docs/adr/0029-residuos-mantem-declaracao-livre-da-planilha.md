# Resíduos mantêm declaração livre da planilha

Em 24/09/2026, durante a implementação da issue 34, o usuário determinou "use do mesmo jeito que está na planilha" em resposta à ausência de catálogo técnico aprovado. Esta decisão substitui a exigência de taxonomia, tipo catalogado e bloqueio especial de `OUTRO` da ADR 0025 e dos contratos 16/17/18 para este fluxo. Não foram inventados tipos técnicos.

A referência auditada é `ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. `BR - Calc!B313:C317` recebe nome livre e kg/ha; `BR - LCI!1332:1336` transporta a quantidade diretamente para solo agrícola e divide pela produtividade em kg/ha para obter kg/kg de produto. Não há fator nem motor.

Cada declaração mantém identidade própria, nome livre, quantidade positiva em kg/ha, natureza explícita, destino e observação opcional. A natureza separa `APLICADO_AO_SOLO`, com projeção direta declarada em solo agrícola, de `GERADO_PARA_DESTINO`, sem projeção ambiental. Destino e observação nunca determinam natureza ou compartimento. O texto "Outro" é um nome livre como qualquer outro, sem categoria especial.

A versão da referência é `workbook-residuos-manual-v1`, congelada nas novas Revisões e em cada declaração. Revisões anteriores podem receber a primeira declaração pela adoção explícita dessa versão no documento enviado, sem alterar seu contexto histórico. Versões desconhecidas ou incompatíveis com a referência congelada geram pendência e impedem a conclusão. A leitura de conclusões nunca reconstrói projeções usando código ou referência novos.

Nome livre não comprova equivalência química. Declarações com o mesmo nome permanecem distintas, inclusive entre Ciclos; seu fluxo é identificado pelo par Ciclo/declaração. Esta decisão evita somar resíduos diferentes só porque seus rótulos coincidem. Por isso seis declarações projetadas ocupam seis posições do perfil legado, mesmo quando os nomes coincidem. A prévia informa os fluxos e o bloqueio somente desse perfil, sem truncar ou bloquear o consolidado canônico por essa razão.

O Documento agrícola schema 10 armazena as declarações na persistência versionada já existente. A conclusão congela registros declarativos e contribuições no lote, com proveniência `DECLARADA` e sem `snapshotId`, motor ou fator. Declarações sem projeção podem concluir o Ciclo, mas não satisfazem a contribuição numérica mínima da Revisão. A exportação e a finalização permanecem capacidades dos tickets seguintes; nenhum endpoint fictício de exportação foi criado.
