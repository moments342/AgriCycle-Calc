# PestLCI reparte fora do campo pelos fatores regionais de destino

Decisão autorizada em 24/09/2026, no complemento da issue #33, após a [validação independente](../implementacao/issue-33-validacao-referencias.md).

O fluxo manual de Ciclos adota `pestlci-manual-destinos-v2`, com mapeamento `pestlci-destinos-regionais-v2`. Ar é recebido diretamente. Solo agrícola recebe solo do campo mais fora do campo multiplicado pela fração agrícola; solo natural e água superficial recebem fora do campo multiplicado pela respectiva fração regional.

Os fatores vêm do contexto congelado da Revisão: `agriculturalSoilFactor`, `naturalVegetationFactor` e `waterFactor`. Correspondem a `BR - Calc!O/P/Q`, índices 14/15/16 da busca iniciada em B. Devem estar presentes, entre zero e um, e somar um dentro da tolerância absoluta de `10^-9`. Falha nessa validação invalida a tentativa PestLCI inteira, sem contribuição parcial; motores independentes continuam conforme o contrato existente.

Esta é uma correção explícita do AgriCycle, não uma errata oficial do ICVCalc. As fórmulas originais `BR - LCI!D1339/D1510/D1157` usam 12/13/14, correspondentes a pH/Corg/fração agrícola, e continuam documentadas e identificadas como diagnóstico. A repartição adotada foi comparada no Excel com a planilha oficial DTU, com os casos SC42 e SC65 e com cálculo independente. As evidências e fontes estão no relatório vinculado. Os originais XLSX permanecem intactos.

A mudança não altera a precedência: ar inicial preenchido, inclusive zero, prevalece; caso contrário usa secundário. Para solo agrícola, qualquer membro inicial do par campo/fora seleciona o par inicial inteiro, que deve estar completo para concluir. Solo natural e água usam fora inicial quando presente, caso contrário secundário. Nunca completar um par inicial com o outro membro secundário, converter ausência em zero ou escalar resultados pela dose cadastral.

Cada aplicação/substância gera quatro contribuições canônicas, nos destinos ar, solo agrícola, solo natural e água superficial. Os valores em kg/ha são multiplicados pela área do próprio recorte; a normalização por produto depende da produção própria disponível. Os vetores brutos, folhas, absorção, água subterrânea, degradação e projeções legadas permanecem evidência e não criam contribuições adicionais. Não há soma automática dos vetores inicial/secundário nem total geral de pesticidas.

O Snapshot registra versão, decisão, origem inicial/secundária, fatores e referências utilizadas. Contribuições identificam aplicação, substância, compartimento e versão do mapeamento. Consultas não recalculam Snapshots antigos: a versão v1 mantém seus diagnósticos e bloqueio original; lotes anteriores à integração continuam sem avaliação retroativa. O motor de cadastro legado, fora do fluxo de Ciclos, não é certificado por esta decisão.
