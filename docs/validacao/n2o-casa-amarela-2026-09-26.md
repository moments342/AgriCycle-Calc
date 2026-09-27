# Verificação de N₂O: Casa Amarela

Data: 26/09/2026. Código examinado: `012aedf4069fa0d18974a42ae17d47de6f428d30`.

**Atualização após a auditoria:** o usuário solicitou a implementação da correção. A regra adotada para o motor v2, as fontes e os oráculos corrigidos estão na [ADR 0030](../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md). As seções abaixo registram a fase diagnóstica sobre a versão anterior. Os valores da coluna Sistema não descrevem a versão corrigida.

## Conclusão

A divergência foi reproduzida nos quatro cenários da Casa Amarela por chamadas HTTP ao backend real. O N₂O direto, o FCR automático e o nitrato técnico calculado coincidem com a planilha, dentro do arredondamento de seis casas. As diferenças deste ensaio estão na deposição atmosférica e no EF5 da lixiviação. A planilha enviada também contém uma dupla conversão NH₃ → N.

Isso não demonstra que todo resultado do sistema esteja errado. Demonstra uma divergência determinada no cálculo indireto, reproduzível sem depender da interface. Nenhuma fórmula de produção foi alterada na fase diagnóstica.

## Comparação em base de 1 hectare

Todos os números abaixo são kg N₂O/ha. O total da planilha foi calculado como `LCI!N + O + P`, ou `AP + BG` na aba de N₂O. Não foi usado o total físico da fazenda como divisor, nem houve proporcionalização por dias da safra.

| Cenário | Planilha | Sistema | Diferença | Diferença relativa |
| --- | ---: | ---: | ---: | ---: |
| Soja — Chuvas_23_24 | 1,907799 | 1,986785 | 0,078986 | 4,140180% |
| Milho — Seca_23_24 | 3,075869 | 4,258755 | 1,182886 | 38,456987% |
| Soja — Chuvas_24_25 | 2,156803 | 2,229928 | 0,073125 | 3,390436% |
| Milho — Seca_24_25 | 3,570614 | 5,082395 | 1,511781 | 42,339518% |

As parcelas abaixo estão no formato **planilha / sistema**. Valores do sistema para deposição e lixiviação foram convertidos de N₂O-N para N₂O uma vez para permitir a comparação.

| Cenário | Direto | Deposição atmosférica | Lixiviação |
| --- | ---: | ---: | ---: |
| Soja — Chuvas_23_24 | 1,117931 / 1,117931 | 0,000000 / 0,000000 | 0,789867 / 0,868854 |
| Milho — Seca_23_24 | 2,164023 / 2,164023 | 0,060250 / 1,157976 | 0,851596 / 0,936756 |
| Soja — Chuvas_24_25 | 1,425553 / 1,425553 | 0,000000 / 0,000000 | 0,731250 / 0,804375 |
| Milho — Seca_24_25 | 2,503136 / 2,503136 | 0,088176 / 1,502027 | 0,979302 / 1,077233 |

## Campos preenchidos e verificados

Foram criados cadastros de teste isolados, com área de 1 ha, mesma base de `banco_de_dados!AF2:AF5`. As entradas e os resultados de N₂O foram relidos por GET após a gravação. Também foram executadas variantes com FCR automático, com FCR informado e com cálculo de nitrato a partir dos parâmetros ambientais.

| Cenário | Rendimento fresco kg/ha | N mineral kg N/ha | FCR kg N/ha | NH₃ mineral kg/ha | N absorvido kg N/ha | NO₃ técnico kg/ha/ano |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Soja — Chuvas_23_24 | 3000,000000 | 0,000000 | 58,727760 | 0,000000 | 58,968000 | 222,598946 |
| Milho — Seca_23_24 | 7000,000000 | 70,000000 | 55,297200 | 4,480000 | 121,800000 | 239,995333 |
| Soja — Chuvas_24_25 | 4000,000000 | 0,000000 | 78,303680 | 0,000000 | 78,624000 | 206,079517 |
| Milho — Seca_24_25 | 7200,000000 | 90,000000 | 56,877120 | 6,780000 | 125,280000 | 275,985248 |

Entradas comuns: perda de carbono 0,1862 t C na base de 1 ha; relação C/N 15; fração renovada 1; fração removida 0; fração queimada 0. Matéria seca: soja 0,91; milho 0,87. Fatores de resíduos: soja RAG 2,1, RS 0,19, NAG/NBG 0,008; milho RAG 1, RS 0,22, NAG 0,006 e NBG 0,007.

Para nitrato: precipitação + irrigação de 1965,283437 mm/ano, argila 33,86%, carbono orgânico 49,37901416 t C/ha e raiz de 0,49 m para soja / 0,46 m para milho. No ensaio, o total hídrico da fórmula foi fornecido como precipitação e irrigação zero para conservar exatamente a soma utilizada; isso não comprova ausência real de irrigação.

Rastreabilidade: aba N₂O, G/H (produção e matéria seca), AC (FCR), AG/AH (carbono e C/N), AK (N mineral); aba Amônia P (kg NH₃, e não Q em kg N); aba nitrato F/G/H/Q/V/AF. Na base agrícola, NPK 20-00-20 de 350 kg na linha 3 e linha 5; na linha 5 há ainda 100 kg de sulfato de amônio, usando 20% N na fórmula L. Os cálculos ativos usam esses números na base de 1 ha, mesmo quando o título do insumo diz apenas kg.

Zeros para fontes orgânicas, pastejo e solos orgânicos representam exclusivamente a ausência dessas parcelas nas fórmulas do cenário fornecido. Não são declarações verificadas de não ocorrência na fazenda; células vazias da base original não foram preenchidas nem convertidas permanentemente em zero.

## Causas verificadas

### 1. N aplicado tratado como N volatilizado no sistema

`MotorN2OAr.java`, cálculo de `fracGasf`, usa:

```text
FracGASF = (NH3 × 14/17 + FSN) / FSN
N2O-N da deposição mineral = FSN × FracGASF × 0,01
```

Com FSN positivo, isso usa todo o N aplicado como parte da volatilização, além do N da amônia. No milho de 2023/24, FracGASF fica em aproximadamente 1,052706. A planilha enviada usa NO₂ × 14/46 nesse termo, em lugar de FSN.

Reprodução mínima pela API: FSN = 70 kg N, NH₃ = 0, nitrato = 0, FCR = 0, sem outras parcelas. O sistema ainda retorna **0,700000 kg N₂O-N de deposição**, equivalentes a **1,100000 kg N₂O**. Isso confirma que a parcela vem de FSN, não de uma emissão NOx recebida pelo motor. O contrato atual de entrada de N₂O sequer possui um campo para NO₂/NOx emitido.

A implementação segue a referência legada `BR - Calc!E158`, que soma D51 (N aplicado); o documento `N2O indireto.md` já registra essa inconsistência e condiciona a reprodução à confirmação técnica. A confirmação numérica de legado não comprova correção do significado físico. O ramo orgânico tem padrão semelhante em `fracGasm`, mas este ensaio não valida cenários orgânicos.

### 2. Fatores EF5 diferentes

A planilha fornecida usa **0,010** em `AY2:AY5`. O sistema usa **0,011** em `N2OArMath.EF5_LIXIVIACAO`. Mantendo o mesmo nitrato, isso aumenta apenas a parcela de lixiviação em 10%.

O valor **0,011** é o padrão agregado do IPCC 2019, Tabela 11.3, p. 11.26. Portanto, a diferença não justifica trocar o fator do sistema para 0,010 apenas para igualar a planilha. [Fonte primária IPCC](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=26).

### 3. Dupla conversão na planilha recebida

Na aba Amônia, `Q3 = P3 × 14/17`: Q já representa kg N. Entretanto, `N₂O!AT3` volta a multiplicar Q3 por 14/17:

```text
AT3 = ((NO2!G3 × 14/46) + (Amônia!Q3 × 14/17)) / AS3
```

O mesmo ocorre na linha 5. Para usar a amônia em kg NH₃, a referência deveria ser P antes da conversão. Para usar Q, a conversão não deve ser repetida. Em 2023/24, a parcela de deposição da planilha é 0,060250 kg N₂O/ha; com uma única conversão, mantendo os demais elementos desse modelo, seria 0,070481.

O IPCC define a fração volatilizada em NH₃-N + NOx-N, e o EF4 sobre essa massa de N. Isso fundamenta a distinção entre N aplicado e N volatilizado; não homologa automaticamente todas as adaptações desta planilha. [Equação 11.9 e definições](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=22).

## Cenário diagnóstico com unidades corrigidas

A tabela seguinte usa o NO₂ calculado da própria planilha convertido em N, a amônia convertida uma única vez e EF5 = 0,011. Serve para quantificar o efeito dos pontos identificados. Não é uma mudança aplicada no aplicativo nem uma certificação metodológica completa.

| Cenário | Deposição kg N₂O/ha | Total diagnóstico kg N₂O/ha |
| --- | ---: | ---: |
| Soja — Chuvas_23_24 | 0,000000 | 1,986785 |
| Milho — Seca_23_24 | 0,070481 | 3,171259 |
| Soja — Chuvas_24_25 | 0,000000 | 2,229928 |
| Milho — Seca_24_25 | 0,103660 | 3,684028 |

## Evidência e limites

- Fonte: `C:\Users\User\Downloads\teste app casa amarela.xlsm`. SHA-256: `b82e7cdc1dc46427fe99731e39136c4befe3b987fdba48f4ab85333fd44328bc`. O hash foi conferido novamente após a análise. O XLSM não foi salvo, modificado nem teve macros executadas.
- Fórmulas compartilhadas das linhas 2–5 foram expandidas com leitura OpenXML/openpyxl; valores armazenados foram conferidos com cálculo independente em Decimal. Isso não equivale a executar Excel ou VBA.
- Backend recompilado e executado localmente pelo iniciador de E2E do projeto; banco H2 em modo PostgreSQL, porta 18081. Não houve uso do banco de produção nem certificação em PostgreSQL nativo.
- Foram preenchidos contratos HTTP dos cálculos individuais. Não houve preenchimento visual no navegador nem conclusão dos inventários no fluxo progressivo. Para a cadeia completa desde os fertilizantes, falta confirmar o pH do solo, ausente na planilha. NH₃ foi fornecido diretamente a N₂O a partir de P2:P5, sem afirmar que o motor de amônia foi validado.
- Áreas reais em `banco_de_dados!AG2:AG5` diferem da área de cálculo AF=1; não se pode copiar simultaneamente dose por hectare como massa total. Há ainda áreas cultivadas maiores que a área consolidada J (por exemplo, AG2=8000 e J2=6703,8306). A importação integral precisa esclarecer a base territorial.
- A safra possui datas de plantio/colheita; os fatores de solo/nitrato são anuais. Este ensaio compara a mesma base numérica por hectare e não soma safras sobrepostas como total anual da fazenda.
- Scripts e respostas completas estão em `.scratch/n2o-casa-amarela/`. `verify-http.py` termina deliberadamente com falha de asserção enquanto o sistema divergir dos valores da planilha; `report.py` confere a reconciliação das causas, com tolerância de 0,000002 nas grandezas comparadas.
- Mudanças deste trabalho: scripts de auditoria e este relatório. Nenhum ajuste nas fórmulas do aplicativo, commit, push ou atualização de tracker foi realizado.

Próxima correção deve distinguir fidelidade ao legado e regra ambiental adotada, tratar NOx/NH₃ nas unidades corretas, manter decisão explícita para EF5, testar a cadeia pública completa e versionar os novos resultados sem reescrever snapshots históricos.

## Implementação após a auditoria

A solicitação posterior via `implement` autoriza corrigir o aplicativo. A [ADR 0030](../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md) registra a regra adotada, a diferença em relação ao legado e os oráculos independentes. O motor v2 corrige a deposição mineral/orgânica, separa pastejo com fator padrão 0,21, mantém EF5 = 0,011 e rejeita balanços incompatíveis de amônia e N aplicado. O XLSM original permanece inalterado; o hash acima foi reconferido após a implementação.

`N2oCasaAmarelaIntegrationTest` confere os quatro cenários por HTTP, com FCR manual e automático, e também pastejo sem adubo orgânico, balanço inválido e precisão no limite. `CadeiaNitrogenioIntegrationTest` confere conclusão, prévia, recálculo seletivo pela versão e preservação do histórico. Os testes das composições com biomassa preservam a separação de N₂O do solo e da queima, as unidades e o limite anual.

O teste de atualização usa como fixture uma avaliação persistida com assinatura da versão antiga; todas as verificações de desatualização, nova execução e histórico são por HTTP. Não migra resultados antigos para a nova fórmula. O teste preexistente de projeção de resultados mantém o valor antigo 63,037857 para verificar a leitura do formato histórico.

Validação executada:

- Backend completo: `mvn test` — 428 testes, nenhuma falha/erro/ignorado. Log `.scratch/n2o-casa-amarela/backend-full.log`.
- Frontend: `npm test -- --run` — 109 testes em 23 arquivos aprovados; `npm run build` aprovado. Logs `frontend-full.log` e `frontend-build-final.log` no mesmo diretório.
- Percursos direcionados de navegador: preenchimento, orientação, conclusão e detalhamento de N₂O; fatores 0,012 e 0,011 e unidades conferidos em tela. O teste do detalhamento usa seis casas conforme a exibição da aplicação.
- Navegador completo: 234 percursos distintos verificados em desktop, tablet e celular. A execução geral aprovou 228 e encontrou seis expectativas antigas de N₂O em composições com queima. Após a atualização dos literais independentes da ADR 0030, os nove percursos desse arquivo passaram, cobrindo todas as seis falhas. Logs `browser-full.log` e `browser-compositions-final.log`; nenhum caso ignorado.
- Evidências visuais de N₂O em `.scratch/n2o-casa-amarela/n2o-volatilizacao-{desktop,tablet,celular}.png`. O XLSM manteve o SHA-256 original.

As execuções HTTP e navegador desta correção usam H2 em modo PostgreSQL; não são certificação de PostgreSQL nativo. Os cenários progressivos são fixtures de teste com pH declarado, não um inventário oficial preenchido para Casa Amarela. Para esse preenchimento integral continuam valendo as pendências de pH e área descritas na fase diagnóstica.

## Revisão Standards

Revisão independente por GPT-5.6 Luna Max sobre o diff desde `012aedf4069fa0d18974a42ae17d47de6f428d30`: zero apontamentos acionáveis. Confirmou as fronteiras públicas de teste, os oráculos literais e a fixture de avaliação legada sem asserções por detalhes de persistência. Não identificou violações obrigatórias nem problemas de organização que exigissem ação.

## Revisão Spec

Revisão independente por GPT-5.6 Luna Max: nenhuma divergência de implementação ou escopo extra; um apontamento documental P2. O registro da issue 27 ainda continha a regra e os oráculos anteriores sem aviso local de superação, enquanto o teste da cadeia o citava como fonte. Corrigido com nota explícita de registro histórico e referências à ADR 0030 tanto no documento quanto no teste. Os valores originais foram preservados como histórico.

Resultado: Standards, zero apontamentos; Spec, um apontamento documental corrigido; nenhuma pendência remanescente. Essas revisões foram estáticas; as evidências de execução estão listadas acima.
