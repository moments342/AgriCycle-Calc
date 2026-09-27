# ADR 0030 — Deposição de N₂O usa N volatilizado

Data: 2026-09-26. Estado: aceito na correção solicitada após a auditoria Casa Amarela.

## Problema e fontes

O motor anterior somava todo FSN/FON ao N da amônia para formar FracGASF/FracGASM. Isso reproduzia a expressão legada BR, mas confundia N aplicado com N emitido como NOx. A auditoria da planilha recebida e a reprodução HTTP estão em [N₂O Casa Amarela](../validacao/n2o-casa-amarela-2026-09-26.md).

Fontes primárias conferidas:

- [WFLDB 3.5, seção 3.9.4, p. 38](https://simapro.com/wp-content/uploads/2020/11/WFLDB_MethodologicalGuidelines_v3.5.pdf#page=38): NOx-N = 0,012 × N aplicado remanescente após a volatilização de NH₃-N, para fertilizantes minerais e orgânicos.
- [IPCC 2019, vol. 4, cap. 11, eq. 11.9, p. 11.22](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=22): deposição sobre N volatilizado como NH₃-N + NOx-N, não sobre todo o N aplicado.
- [IPCC 2019, tabela 11.3, p. 11.26](https://www.ipcc-nggip.iges.or.jp/public/2019rf/pdf/4_Volume4/19R_V4_Ch11_Soils_N2O_CO2.pdf#page=26): EF4 agregado = 0,010, EF5 agregado = 0,011 e fração agregada de volatilização de N orgânico/pastejo = 0,21.

## Decisão

O motor `n2o-ar-ipcc-2019-adaptado-v2` usa, separadamente para N mineral e orgânico aplicado:

```text
NH3_N = NH3_kg × 14 / 17
NOx_N = (N_aplicado - NH3_N) × 0,012
N_volatilizado = NH3_N + NOx_N
FracGAS = N_volatilizado / N_aplicado (zero quando ambos são zero)
```

Para pastejo, sem NH₃ específico no contrato, `N_volatilizado_pastejo = FPRP × 0,21`. FPRP conserva a entrada indireta explícita ou, quando ausente, a soma CPP + SO. Não usa a razão das aplicações orgânicas, que poderia zerar indevidamente a deposição de um pastejo sem fertilizante orgânico.

```text
N2O_N_deposicao = (N_volatilizado_mineral + N_volatilizado_organico + N_volatilizado_pastejo) × 0,01
N2O_N_lixiviacao = NO3_total_tecnico × 14 / 62 × 0,011
N2O_indireto = (N2O_N_deposicao + N2O_N_lixiviacao) × 44 / 28
```

Trata-se da adaptação explícita WFLDB + fatores IPCC 2019 agregados; não é a aplicação integral de uma única edição de ambos os métodos. Não adota EF5 0,0075 da equação histórica WFLDB, nem 0,010 da planilha recebida. O N₂O direto permanece como estava. Não muda o motor NO₂, a base anual, o cálculo de nitrato ou a queima.

NH₃ é convertido uma única vez. O campo legado opcional `nitrogenioOrganicoAplicadoParaVolatilizacaoKgN` é mantido para compatibilidade estrutural, mas, em novas execuções, precisa ser igual a FON; vazio usa FON. Não representa emissão nem um segundo estoque independente. Entradas antigas continuam legíveis; entradas incoerentes precisam de correção antes de nova execução.

Rejeitar NH₃-N maior que o N aplicado, inclusive NH₃ positivo sem N aplicado. Tolerar somente excesso de até 0,000001 kg N, devido à resolução de seis casas dos componentes de snapshots, limitando NH₃-N ao N aplicado nesse limite. A tolerância não se aplica quando o N aplicado é zero. Os cálculos intermediários preservam 12 casas e os resultados públicos seis.

## Integração e histórico

N₂O continua dependendo dos snapshots atuais de Amônia e Nitrate Leaching. O NOx-N necessário é derivado das mesmas massas e do coeficiente WFLDB, sem criar dependência de um snapshot NO₂, nem novo campo agrícola. A adaptação existente converte componentes de NH₃ por hectare em massa do escopo antes do motor; a correção não reaplica a área.

A versão do motor participa da assinatura de atualidade. Avaliações com a versão antiga deixam de alimentar a prévia até recálculo explícito. O recálculo gera outro snapshot e preserva os anteriores e os fornecedores atuais. Inventários finalizados continuam congelados; uma correção oficial segue a revisão corretiva existente. Não há migração destrutiva nem atualização retroativa de resultados.

O detalhamento publica as massas de N volatilizado mineral, orgânico e do pastejo e os fatores 0,012, 0,21 e 0,011, com rótulos e unidades na interface. O uso do fator padrão de pastejo gera aviso de proveniência.

## Oráculos de regressão independentes

Valores literais obtidos com aritmética decimal a partir das fontes e entradas; não copiados das saídas do motor. Resultados em kg N₂O, salvo indicação.

| Cenário | Direto | Deposição (kg N₂O-N) | Indireto | Total |
| --- | ---: | ---: | ---: | ---: |
| Casa Amarela, soja 2023/24, 1 ha | 1,117931 | 0 | 0,868854 | 1,986785 |
| Casa Amarela, milho 2023/24, 1 ha | 2,164023 | 0,044851 | 1,007237 | 3,171259 |
| Casa Amarela, soja 2024/25, 1 ha | 1,425553 | 0 | 0,804375 | 2,229928 |
| Casa Amarela, milho 2024/25, 1 ha | 2,503136 | 0,065965 | 1,180892 | 3,684028 |
| Fixture histórica: FSN 1000, FON 200, FCR 50, FSOM 150, solos orgânicos 10 kg N₂O-N, CPP 100, SO 50, NH₃ mineral 34, orgânico 17, NO₃ 620 | 38,578571 | 0,873960 | 3,793366 | 42,371937 |
| Ciclo consolidado da issue 27, 2 ha | 3,493814 | 0,437053 | 1,873784 | 5,367597 |

Na fixture histórica: N volatilizado mineral 39,664 kg N; orgânico 16,232; pastejo 31,5. FracGASF 0,039664 e FracGASM 0,081160. Para 10 ha e produtividade 72 t/ha: 4,237194 kg/ha e 0,058850 kg/t.

No ciclo da issue 27: FSN 90 kg N, FON 91,2, FCR 41,1336, NH₃ mineral 17,82 kg, orgânico 33,222858 kg e NO₃ técnico 304,103985 kg. Demais parcelas zero. O total é arredondado depois da soma das parcelas internas, por isso difere em 0,000001 da soma de direto e indireto já arredondados. Dois recortes equivalentes à issue 29 produzem 2 × 2,683799 = 5,367598 kg; com duas queimas de 0,014 kg a composição é 5,395598 kg. No cenário territorial com FCR 23,6988 e NO₃ 155,380861 por recorte, cada recorte produz 2,746009 kg, total 5,492018 kg. Essas diferenças de arredondamento não autorizam alterar o motor de agregação.

As tabelas históricas da issue 27 continuam como registro da versão anterior; estes valores as substituem para novas execuções de N₂O. A planilha recebida foi preservada, inclusive seus erros identificados. O ensaio Casa Amarela usa NH₃ fornecido pela planilha; não confirma pH nem reconstrói um inventário oficial da fazenda.
