# Referências para Diesel BX

**Pesquisa:** 18/09/2026

**Escopo:** resolver a pendência dimensional de `Diesel (BX)` da issue 31, sem alterar a planilha original e sem tratar uma interpretação de software como errata publicada.

## Conclusão executiva

`BX` é uma mistura definida pelo teor de biodiesel **em volume**. A ANP define `Óleo Diesel BX` como mistura de óleo diesel A e biodiesel com o teor indicado em volume; a convenção independente do DOE/NREL usa a mesma regra para `Bxx`. Portanto, se `V` é o total de BX em litros e `f` é a fração volumétrica de biodiesel, a conversão para massa é:

```text
m_diesel_A = V × (1 − f) × ρ_diesel_A
m_biodiesel = V × f × ρ_biodiesel
m_BX = m_diesel_A + m_biodiesel
```

Para manter a compatibilidade com o workbook, a forma equivalente pode usar as constantes legadas `ρ_diesel_A = 0,85 kg/L` e `ρ_biodiesel = 0,88 kg/L`: `m_BX = V × ((1 − f) × 0,85 + f × 0,88)`. Esses números são constantes do workbook, não valores normativos universais; a ANP não foi usada para validá-los como densidades aplicáveis a toda temperatura, especificação ou origem. A Nota 9 da especificação da ANP apresenta a densidade do Diesel B como soma ponderada das densidades dos componentes por `t_diesel A` e `t_biodiesel`; a tabela imediatamente abaixo identifica esses teores em `% em volume`. Assim, a densidade deve ser aplicada uma vez: ou se conservam as duas massas de componente, ou se conserva o total de massa já convertido. Não se deve copiar litros para um fluxo `kg`, nem converter novamente uma massa que já saiu de `B2/B4` ou do resumo de emissões.

Essa conclusão resolve a regra física e dimensional, mas não prova que o cabeçalho ou o vínculo `BR - LCI!D787` do workbook seja uma errata oficial. Não foi localizada uma errata pública específica de `ICVCalc_jun2025_v1.1`. A recomendação para o software é, portanto, um contrato de integração fundamentado nas fontes: conservar o valor literal de `I926` como diagnóstico com unidade `L` e projetar para `kg` usando as massas canônicas diesel A + biodiesel já calculadas, sem incluir novamente o Tier3.

## Fontes primárias consultadas

| Fonte | Edição/data e localização | Evidência aplicável |
|---|---|---|
| [ICVCalc: ferramenta para construção de inventários agrícolas para estudos de Avaliação de Ciclo de Vida (Embrapa, Circular Técnica 32)](https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/1148618/1/Matsuura-ICVCalc-ferramenta-2022.pdf) | Folegatti-Matsuura et al., Embrapa Meio Ambiente, nov. 2022. Páginas impressas 25 e 31–33; índices do PDF contados a partir de zero: 24 e 30–32. | A seção de combustíveis na p. 25 pede informar o teor de biodiesel quando a operação pronta não for usada. Tier 2 está nas pp. 31–32; Tier 3, nas pp. 32–33. A saída de combustível em kg/ha aparece na p. 32. A p. 33 explica a aplicação dos fatores de alocação às saídas. O texto não publica uma correção para o vínculo `D787`. |
| [Glossário da ANP, verbete “Óleo Diesel B”](https://www.gov.br/anp/pt-br/acesso-a-informacao/glossario/o) | ANP, consulta em 18/09/2026; verbete baseado na Resolução ANP 909/2022. | Define `Óleo Diesel BX a B30` como mistura de diesel A e biodiesel com teor menor ou igual a 30% **em volume**. Isso estabelece a base volumétrica de `f`; não autoriza tratar o número de litros como quilogramas. |
| [ANP — Óleo Diesel, especificação vigente](https://www.gov.br/anp/pt-br/assuntos/producao-de-derivados-de-petroleo-e-processamento-de-gas-natural/producao-de-derivados-de-petroleo-e-processamento-de-gas-natural/oleo-diesel) | ANP, Nota 9 e tabela subsequente da Resolução ANP 968/2024, página consultada em 18/09/2026. | A Nota 9 calcula a densidade mínima/máxima do Diesel B como `densidade do biodiesel × t_biodiesel + densidade do diesel A × t_diesel A`. A tabela logo abaixo identifica `t_biodiesel` e `t_diesel A` em `% em volume`. É a justificativa primária para a média ponderada usada na fórmula acima. As faixas e percentuais legais atuais não devem substituir o `f` informado no workbook de 2025. |
| [Biodiesel Handling and Use Guide, Sixth Edition (DOE/NREL, cópia oficial AFDC)](https://afdc.energy.gov/files/u/publication/biodiesel_handling_use_guide.pdf) — [registro DOE/OSTI](https://doi.org/10.2172/2001221) | Robert McCormick e Kristi Moriarty, NREL/TP-4A00-86939, set. 2023. Introdução, p. 1 impressa (sexta página do arquivo, índice zero-based 5). | Explica que `Bxx` indica o percentual de biodiesel por volume; por exemplo, B20 tem 20% de biodiesel por volume e o restante de diesel de petróleo. Confirma a convenção volumétrica, sem fornecer a densidade brasileira específica necessária para substituir `0,85/0,88`. |

## Referência de linhagem não usada como regra

A Circular Técnica 32 cita [Nemecek & Kägi, ecoinvent report No. 15a, Agriculture](https://db.ecoinvent.org/reports/15_Agriculture.pdf), edição de dados 2.0 (2007), na bibliografia impressa p. 45 (índice PDF 44, contado a partir de zero) e na descrição do Tier 3, p. 32 impressa (índice PDF 31). O relatório integral não foi usado para extrair uma regra nesta pesquisa; a evidência textual sobre níveis, unidades e saídas vem da Circular Técnica 32.

## Aplicação ao workbook e ao AgriCycle

Use as variáveis do workbook com suas unidades explícitas:

```text
V = I926                 # Diesel (BX), L
f = D926                 # fração volumétrica; se estiver em %, dividir por 100
m_diesel_A = V × (1 − f) × ρ_diesel_A   # kg
m_biodiesel = V × f × ρ_biodiesel        # kg
m_BX = m_diesel_A + m_biodiesel  # kg
```

Para reproduzir a compatibilidade atual, `ρ_diesel_A = 0,85 kg/L` e `ρ_biodiesel = 0,88 kg/L`; a procedência e a validade desses valores devem permanecer explícitas como propriedades do workbook.

1. O fluxo canônico de `Vehicle fuels, kg` deve receber `m_BX` (ou os dois componentes, se o modelo os mantém separados). A massa já calculada nas células de emissões/resumo é a fonte preferível para a projeção; não reaplicar `0,85` ou `0,88` sobre essa massa.
2. A regra volumétrica de `I926`/`D787` deve permanecer identificada como diagnóstico em L/ha. Para dados novos do Ciclo, o software reconstrói esse valor a partir do consumo resumido ou das massas Tier 2 divididas por suas densidades; não se trata de um cache recalculado do XLSX. O rótulo em kg não transforma a unidade nem constitui, sozinho, prova de errata publicada.
3. A conversão acima trata o combustível Tier 2. O Tier 3 (`Agri_Op_Emissions`) é uma operação de maquinaria separada conforme o desenho documentado pelo ICVCalc e não deve ser somado novamente ao vínculo de `D787`.
4. Se a integração exigir um único número, use `m_BX` uma única vez. Se exigir rastreabilidade, mantenha simultaneamente `sourceQuantity = V`, `sourceUnit = L`, `dieselMass`, `biodieselMass`, `normalizedMass = m_BX` e a procedência das densidades.
5. O ramo do motor atual que recebe uma entrada em `kg/ha` reparte uma massa por fração (`M × (1 − f)` e `M × f`). Essa é uma convenção de repartição sobre massa e não a definição volumétrica comercial de BX; esta correção apenas soma/projeta as massas existentes e não altera esse contrato.

## Limites da evidência

- As fontes primárias provam a base volumétrica de BX/Bxx, a conversão física por densidade ponderada e a convenção do ICVCalc de trabalhar com consumo de combustível como entrada e resultados de inventário em massa.
- As fontes não provam que `BR - LCI!D787 = I926` seja um erro reconhecido pela Embrapa, nem que `0,85` e `0,88` sejam densidades oficiais válidas para toda temperatura, especificação ou origem do combustível. Se mantidos, eles são constantes de compatibilidade do workbook até que exista uma procedência específica para substituí-los.
- Não foi localizado um arquivo público da versão exata `ICVCalc_jun2025_v1.1` nem uma nota de errata para o cabeçalho `Vehicle fuels, kg`. A mudança no AgriCycle deve ser registrada como decisão de mapeamento dimensional baseada nas fontes acima, preservando o literal do workbook como diagnóstico.
