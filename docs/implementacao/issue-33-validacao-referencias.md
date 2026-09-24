# Issue 33 — resultado dos testes de referências

**24/09/2026 — O erro de mapeamento foi reproduzido no Excel.** Nos casos testados, os índices **14/15/16** retornam os destinos corretos e reproduzem os resultados da fonte DTU.

## O que aconteceu

As fórmulas ficam em `BR - LCI!D1339`, `D1510` e `D1157`. Seus PROCV consultam a **outra aba, `BR - Calc`**, a partir da coluna B:

| Saída | Referência atual | Referência validada nos testes |
|---|---|---|
| Solo agrícola | 12 → M: pH | 14 → O: solo agropecuário |
| Solo natural | 13 → N: Corg | 15 → P: solo vegetação natural |
| Água superficial | 14 → O: solo agropecuário | 16 → Q: água |

O problema é a coluna consultada, não a inexistência de M/N/O na área de resultados de `BR - LCI`. A causa histórica desse desencontro permanece desconhecida.

## Exemplo reproduzido

Cenário genérico **SC42 da DTU**, aplicação de **1 kg de ingrediente ativo/ha**, sem retenção nas folhas. Entradas: ar `0,1`; solo do campo `0,888763865`; fora do campo `0,011236135`. Usaram-se os fatores de **Mato Grosso, linha 1098**, na repartição fora do campo.

| Resultado em kg/ha | Índices atuais 12/13/14 | Índices testados 14/15/16 |
|---|---:|---:|
| Ar | 0,100000000 | 0,100000000 |
| Solo agrícola | 0,949255810 | 0,892803191 |
| Solo natural | 0,501842143 | 0,007105353 |
| Água superficial | 0,004039326 | 0,000091456 |
| **Total** | **1,555137278** | **1,000000000** |

As referências atuais criam um excesso de **55,51%** nesse balanço controlado. A alternativa coincide com o cálculo independente e com a planilha DTU configurada com os mesmos fatores regionais. Isso valida a repartição, sem comprovar a exatidão dos dados regionais em si.

## Testes realizados

- **8 verificações no Excel 16.0:** resolução dos índices; recálculo do SC42 da DTU; reprodução do problema; comparação regional; comparação com os fatores padrão DTU; segundo exemplo SC65, incluindo retenção na cultura; uso dos dados secundários quando os iniciais estão vazios; preservação de zero inicial frente a dados secundários.
- **165/165 regiões:** os fatores O/P/Q estão entre 0 e 1 e somam 1, dentro da tolerância de `10⁻⁹`.
- **94/94 cenários DTU:** os resultados armazenados coincidem com uma conta independente em Python/Decimal. Esta conferência de valores armazenados é distinta dos recálculos efetivos no Excel acima.
- Comparações numéricas com o Excel: tolerância absoluta de `10⁻¹⁰`. No SC65, preservou-se a soma arredondada da fonte, `0,999999999`, incluindo a cultura.

**“Passou” significa que a auditoria confirmou o resultado esperado, inclusive a divergência das fórmulas atuais; não significa que as fórmulas atuais estejam corretas.**

## Alcance da conclusão

Há evidência estrutural, metodológica e numérica para usar **O/P/Q** nessa repartição. A DTU calcula solo agrícola como `solo do campo + fora do campo × fração agrícola`, e os outros destinos como `fora do campo × respectiva fração`. O exemplo SC65 também aparece, arredondado, na Tabela 3 de [Nemecek et al. (2022)](https://doi.org/10.1007/s11367-022-02048-7).

Não foi localizada uma errata oficial específica do ICVCalc. Os testes não certificam todo o modelo PestLCI, todas as fórmulas da planilha nem a integração do software após uma eventual correção.

**Nesta auditoria, nenhuma correção foi aplicada ao sistema ou às planilhas originais.** O Excel abriu cópias descartáveis, modificadas apenas em memória e fechadas sem salvar. Os hashes SHA-256 dos dois originais permaneceram idênticos. A integração posteriormente autorizada está registrada no [complemento da issue 33](issue-33.md) e na [ADR 0028](../adr/0028-pestlci-reparte-fora-do-campo-por-destino-regional.md).

## Evidências

- [Pesquisa das fontes primárias](../pesquisa-planilha/Pesticidas/Validacao%20independente%20dos%20destinos%20PestLCI%20-%20fontes.md), incluindo [XLSX oficial DTU](https://backend.orbit.dtu.dk/ws/portalfiles/portal/337037590/OLCA-Pest_DefaultEmissions_V1-0.xlsx).
- [Resultados do Excel](evidencias-pestlci/resultado-excel.json), com fórmulas, entradas, saídas e hashes; [script reproduzível](evidencias-pestlci/testar-excel.ps1).
- [Conferência estrutural e aritmética](evidencias-pestlci/resultado-estrutura.json); [script de conferência](evidencias-pestlci/conferir-estrutura.py). Para reproduzir, usar o ICVCalc original em `Planilhas/` e o XLSX oficial DTU em `.scratch/issue32/fontes/olca-default-emissions-v1-0.xlsx`, com os hashes registrados. O teste Excel requer Windows, Excel instalado e PowerShell; a conferência requer Python com openpyxl.

Implementação dos testes e execução: agente principal. Pesquisa independente das fontes: subagente GPT-5.6 Luna/Max. Os scripts não usam o motor de cálculo de produção como referência esperada.
