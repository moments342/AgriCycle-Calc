# Revisão independente do cenário bibliográfico — issue 30

Revisão: 18/09/2026. Escopo: conferência documental e aritmética do cenário proposto; não executa nem atesta os percursos HTTP/interface. A avaliação confrontou o corpo atual da [issue 30](https://github.com/moments342/AgriCycle-Calc/issues/30), consultado nesta data, as notas de fontes e os contratos existentes de água/solo.

## Parecer

O cenário tem concentrações publicadas e rastreáveis para os seis metais nas duas aplicações efetivamente usadas e na colheita. As bases e conversões abaixo são reproduzíveis. **É elegível como referência bibliográfica de cálculo e rastreabilidade da issue 30**, cujo plano permite hipóteses explicitamente identificadas. Esse parecer não equivale a validar um balanço ambiental total observado, uma composição universal de trigo/esterco ou a equivalência analítica entre os materiais.

O aceite final ainda depende da reprodução pública pela API/interface, preservação da proveniência, regressões e publicação das evidências previstas na issue. Não se deve marcar o critério concluído com esta revisão isolada.

## Entradas e identidade das evidências

| Dado | Valor do cenário | Classificação e referência |
| --- | ---: | --- |
| Área e ano | 2 ha; 2026 | Hipótese de simulação; ano da atividade, não ano das análises |
| Nitrato de amônio | 300 kg produto/ha | Dose hipotética; composição CONTASOL, tabela 49, p. 117, mg/kg de matéria bruta |
| NPK mineral | 27/0/0, em N/P2O5/K2O | CONTASOL, tabela 46, p. 109; não multiplicar os metais por 27% pois os teores escolhidos já são por produto |
| Esterco bovino | 25 t frescas/ha; 20% MS | Dose e percentual exato hipotéticos; 20% está na classe 15–25% do recorte EOM4SOIL; composição CONTASOL, tabela 101, p. 142, terceiro grupo, mg/kg MS |
| Colheita de grãos de trigo | 3 t frescas/ha; 85% MS | Produção hipotética; fração de MS referencial SALCA, tabela 6, p. 30 / PDF 34, aplicável a grãos de trigo; não é medição do material IPE |
| Teores da colheita | Medianas do material IPE nº 556 | IPE 1994, p. 19 / PDF 20; mg/kg MS após conversão explícita de µg/kg para cinco metais |
| Solo erodido | 1.000 kg/ha/ano | Hipótese informada manualmente; não é medição de campo |
| Enriquecimento e entrega à água | 1,86 e 0,2 | Parâmetros do modelo existente |
| Teores do solo | Cd 0,435; Cu 44,1; Pb 18,625; Cr 62,75; Hg 0,05; As 6,425 mg/kg | Constantes herdadas do motor/planilha, média fixa SP 35% / MG 65%; não representam solo medido nessa simulação |

Fontes e limites: [CONTASOL/insumos](Fontes%20de%20insumos%20-%20issue%2030.md), [IPE/colheita](Fontes%20de%20colheita%20-%20issue%2030.md), [SALCA original, tabela 6](https://ira.agroscope.ch/de-CH/Page/Einzelpublikation/Download?einzelpublikationId=46261), [rastreio da erosão](Metais%20pesados%20erosao%20agua%20superficial.md).

As doses são fixadas como hipóteses deste cenário antes da comparação com o programa. O sinal do resultado não é critério para alterar uma dose. A regressão de saldo negativo deve continuar sendo exercitada separadamente.

## Cálculo independente

O cálculo desta revisão utilizou aritmética decimal com os números literais das fontes, sem importar classes do programa ou resultados obtidos na API.

```text
Massa mineral = 300 kg/ha.
Massa seca do esterco = 25 × 1.000 × 0,20 = 5.000 kg MS/ha.
Massa seca colhida = 3 × 1.000 × 0,85 = 2.550 kg MS/ha.
Produção total = 3 × 2 = 6 t frescas.

Entrada mineral_i = 300 × teor mineral_i.
Entrada orgânica_i = 5.000 × teor orgânico_i.
Retirada_i = 2.550 × teor colheita_i.
Saldo_i = entrada mineral_i + entrada orgânica_i − retirada_i.
Água_i = teor solo_i × 1.000 × 1,86 × 0,2 = teor solo_i × 372.

Todos os resultados acima estão em mg/ha/ano.
kg/ha/ano = mg/ha/ano ÷ 1.000.000.
kg/2 ha/ano = kg/ha/ano × 2.
kg/t fresca = kg/2 ha/ano ÷ 6.
```

O saldo técnico do solo e o transporte à água são saídas separadas do contrato existente. Não foi subtraída a erosão novamente do saldo. A confirmação anual cobre o ano de 2026; não foi aplicado fator de duração em dias.

| Metal | Mineral, mg/ha/ano | Orgânico, mg/ha/ano | Retirada, mg/ha/ano | Saldo, mg/ha/ano | Água, mg/ha/ano |
| --- | ---: | ---: | ---: | ---: | ---: |
| Cd | 55,2 | 1.100 | 752,25 | 402,95 | 161,82 |
| Cu | 53,7 | 173.150 | 12.750 | 160.453,7 | 16.405,2 |
| Pb | 89,7 | 600 | 510 | 179,7 | 6.928,5 |
| Cr | 157,2 | 41.200 | 765 | 40.592,2 | 23.343 |
| Hg | 4,2 | 300 | 15,3 | 288,9 | 18,6 |
| As | 29,7 | 1.700 | 933,3 | 796,4 | 2.390,1 |

Resultados exatos em kg para as duas hectares, antes de arredondamento:

| Metal | Saldo, kg/2 ha/ano | Água, kg/2 ha/ano |
| --- | ---: | ---: |
| Cd | 0,0008059 | 0,00032364 |
| Cu | 0,3209074 | 0,0328104 |
| Pb | 0,0003594 | 0,013857 |
| Cr | 0,0811844 | 0,046686 |
| Hg | 0,0005778 | 0,0000372 |
| As | 0,0015928 | 0,0047802 |

## Precisão e comparação com a interface pública

O contrato atual serializa valores em kg com seis casas decimais, arredondamento `HALF_UP`. A projeção do Ciclo divide o total em kg já arredondado pelas seis toneladas. Logo, os números por tonelada a comparar com a API de Ciclos são:

| Metal | Saldo, kg/t fresca | Água, kg/t fresca |
| --- | ---: | ---: |
| Cd | 0,000134 | 0,000054 |
| Cu | 0,053485 | 0,005468 |
| Pb | 0,000060 | 0,002310 |
| Cr | 0,013531 | 0,007781 |
| Hg | 0,000096 | 0,000006 |
| As | 0,000266 | 0,000797 |

Em As/solo, a divisão do total exato produz `0,0015928 ÷ 6 = 0,0002654666…`, que arredondaria diretamente para `0,000265`. A projeção existente usa `0,001593 ÷ 6 = 0,0002655`, resultando em `0,000266`. Essa diferença de `0,000001 kg/t` decorre do arredondamento intermediário. A memória preserva ambos os caminhos, sem alterar o oráculo exato para ocultar a diferença. A comparação deve distinguir a aritmética antes do arredondamento da representação pública contratada.

Código consultado apenas para identificar o contrato de precisão: `MetaisPesadosMath.escala`, `MotorMetaisPesados.calcular` e `ExecucaoMetaisCiclo.normalizar`. A tabela em mg e os totais exatos foram calculados separadamente.

## Condições metodológicas do parecer

1. CONTASOL fornece concentrações por extração pseudototal; IPE agrega medições elementares com procedimentos próprios de vários laboratórios. A nota e a fonte congelada devem conservar essas identidades. Não rebatizar os insumos como concentrações totais certificadas.
2. Não foi demonstrada equivalência de recuperação analítica entre matrizes/procedimentos, nem especificação de As inorgânico/As total ou espécies de Hg no IPE. O resultado é saldo computacional dos teores reportados, não prova de conservação da massa elementar total numa lavoura real.
3. Nenhum `ND`, vazio ou limite legal foi convertido em zero pelo cenário. Usam-se as estatísticas numéricas publicadas. Os limites individuais, a censura analítica e os anexos ausentes continuam limitações documentais; não afirmar que todas as observações laboratoriais eram quantificáveis.
4. Área, período, dose, rendimento e erosão são hipóteses, e MS do esterco é uma escolha dentro de uma classe. São permitidos no cenário bibliográfico pelo plano atual da issue, desde que explicitados e sem alegação de validação agronômica observacional.
5. A documentação e as fontes visíveis na aplicação precisam tornar esse alcance inequívoco. Se o aceite pretendido exigir balanço de metais **totais** com métodos equivalentes ou uma observação completa de campo, este conjunto não o satisfaz; seriam necessárias novas análises/fontes compatíveis.

A evidência disponível sustenta avançar aos testes de integração previstos, preservando esse alcance. O fechamento da issue depende da conclusão e documentação das etapas remanescentes, não da mera existência de números para os seis campos.
