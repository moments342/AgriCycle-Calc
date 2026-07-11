# Residuos solidos

Este documento registra a lacuna encontrada para o bloco `Solid wastes`, localizado em `BR - Calc!B310:C312`.

O bloco aparece na planilha como um ponto de entrada, mas nao foi encontrada formula ativa nem saida LCI associada no rastreamento atual.

## Evidencia encontrada

Celulas rastreadas:

| Celula | Valor |
| --- | --- |
| `BR - Calc!B310` | `Solid wastes` |
| `BR - Calc!B312` | `Solide Waste` |
| `BR - Calc!C312` | `Quantity [kg/ha]` |

Busca por referencias:

```text
Solid wastes / Solide Waste
```

Resultado:

```text
aparece somente em BR - Calc e BR - Calc (2), sem formula de saida identificada.
```

## Status do calculo

Nao ha calculo ambiental suficiente para implementar uma emissao.

O que existe:

```text
input de quantidade de residuo solido em kg/ha
```

O que nao foi encontrado:

```text
tipo de residuo
destino ou tratamento
fator de emissao
compartimento ambiental
linha no BR - LCI
formula ativa conectada ao inventario
```

## Implementacao recomendada

Criar somente um placeholder de dados, se o produto precisar cadastrar esse input:

```text
SolidWasteInput
- wasteType
- quantityKgHa
- treatmentOrDestination
- notes
```

Mas nao criar um motor de emissao ainda.

Regra recomendada:

```text
se o usuario informar residuo solido:
  salvar como dado declarado
  marcar como "sem calculo LCI implementado"
  nao somar em resultados de emissao
```

## Decisoes tecnicas pendentes

Antes de virar calculo, e necessario definir:

- quais tipos de residuos solidos serao aceitos;
- se o residuo e gerado no processo agricola ou aplicado ao solo;
- destino: aterro, compostagem, queima, reciclagem, aplicacao agricola, outro;
- fator de emissao por destino;
- unidade final de saida;
- compartimento LCI;
- se deve entrar por hectare, por ciclo ou por kg de produto.

## Fluxo de produto sugerido

Enquanto nao houver fator aprovado:

```text
Residuos solidos
- Houve geracao ou aplicacao de residuo solido?
- Tipo de residuo
- Quantidade em kg/ha
- Destino/tratamento
- Observacao tecnica
```

Exibir aviso tecnico:

```text
Este dado esta registrado para inventario, mas ainda nao gera emissao calculada.
```

## Pontos de atencao

- Nao inferir fator de emissao a partir de outros blocos.
- Nao reutilizar formulas de queima de biomassa; queima de biomassa agricola e outro calculo.
- Nao tratar `Quantity [kg/ha]` como saida ambiental.
- O nome `Solide Waste` parece erro de grafia da planilha; preservar como evidencia, mas usar `Solid Waste` no dominio do produto.

## Verificacao programatica

- formula ativa conferida em: nao ha formula ativa no bloco rastreado.
- precedentes criticos conferidos: `BR - Calc!B310:C312`.
- saida LCI conferida em: nenhuma referencia encontrada no `BR - LCI`.
- divergencias entre bloco e LCI: sim; ha input visual, mas nao ha saida LCI associada.
