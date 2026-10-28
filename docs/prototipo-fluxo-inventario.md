# Fluxo validado para o proximo prototipo de inventario

## Objetivo

O proximo mockup deve validar a navegacao e a compreensao do fluxo pelo assistente tecnico. Nao precisa implementar backend, calculos ou regras executaveis; os dados podem permanecer simulados.

## Estrutura principal

```text
Assistente tecnico
└── Projeto
    └── Fazenda
        ├── Visao geral
        ├── Inventarios
        ├── Talhoes
        └── Outras informacoes
```

Projeto e apenas uma pasta organizacional. Cada Fazenda possui ambiente, inventarios, dados e resultados isolados. O assistente tecnico pode editar todas as fazendas dos projetos dele; o produtor nao possui fluxo proprio neste prototipo.

## Entrada no inventario

Novo Inventario executa uma preparacao curta:

1. nome, data inicial e data final obrigatorias;
2. cada Ciclo define exatamente uma cultura, e o mesmo Inventario pode reunir varios Ciclos de culturas diferentes;
3. modo com talhoes ou sem talhoes;
4. selecao de talhoes persistentes da Fazenda, quando aplicavel;
5. conferencia do contexto ambiental regional e ajustes opcionais;
6. inicio do primeiro Ciclo produtivo.

O modo territorial pode ser alterado livremente antes do preenchimento. Depois disso, a troca exige confirmacao e reinicia os dados dependentes do recorte.

## Dois modos territoriais

```text
Com talhoes: Fazenda -> Inventario -> Ciclo produtivo -> dados consolidados ou distribuidos por Talhao
Sem talhoes: Fazenda -> Inventario -> Ciclo produtivo -> dados consolidados
```

Talhoes pertencem permanentemente a Fazenda e podem ser reutilizados em varios inventarios. Sem talhoes, cada ciclo e preenchido separadamente; o sistema nao rateia totais automaticamente entre culturas.

## Percurso progressivo

O usuario conclui um ciclo do inicio ao fim antes de seguir para outro:

1. cultura, epoca, area, data inicial e data final;
2. producao, produtividade e umidade do grao;
3. selecao das etapas agricolas ocorridas;
4. insumos das etapas selecionadas;
5. conclusao do ciclo.

As datas do ciclo devem ficar totalmente dentro do periodo do Inventario. Ciclos podem se sobrepor, mas o usuario deve indicar se compartilham a mesma area em consorcio ou ocupam areas separadas.

Ao concluir, o usuario pode seguir diretamente para outro Ciclo, revisar a distribuicao territorial quando aplicavel ou encerrar o cadastro de Ciclos. Talhao nao e unidade de conclusao. A visao geral e atualizada automaticamente e nao e uma passagem obrigatoria.

## Insumos e repeticao

Operacoes agricolas nao formam uma aba separada. Dentro do ciclo, o usuario seleciona somente as etapas aplicaveis, como correcao, plantio, fertilizacao, irrigacao, defensivos, colheita e transporte interno.

Uma etapa preenchida pode ser copiada para outros ciclos ou talhoes. Cada destino recebe uma copia independente e editavel.

## Contexto ambiental

Clima, precipitacao e demais fatores regionais aparecem uma vez em Escopo e contexto. No modo com talhoes, pH, argila, carbono organico e erodibilidade podem ser ajustados opcionalmente por Talhao e sao reutilizados pelos dados de Ciclo distribuidos naquele recorte. Irrigacao e umidade do grao permanecem no Ciclo.

## Estados e retomada

O preenchimento e salvo automaticamente. Ao reabrir o Inventario, o usuario retoma o ciclo e a subsecao exatos em que parou.

Os ciclos aparecem como nao iniciados, em preenchimento ou concluidos. Concluir ciclo exige campos obrigatorios completos e uma acao explicita; pendencias levam diretamente ao primeiro campo faltante, enquanto opcionais nao bloqueiam. Nao existe etapa separada de qualidade dos dados nem aprovacao obrigatoria por um segundo usuario.

## Resultados e exportacoes

Resultados podem ser abertos durante o preenchimento como previa parcial, sempre informando quantos ciclos estao incluidos. O resultado consolidado, o ICV final e o relatorio PDF sao liberados somente quando todos os ciclos estiverem concluidos.

A leitura parte do consolidado da Fazenda e permite detalhar por cultura, Ciclo produtivo e, quando aplicavel, Talhao. O Centro de exportacoes combina um escopo — Fazenda, cultura, Talhao ou ciclo — com modulos de conteudo e formato PDF ou ICV.

Inventarios finalizados sao imutaveis. Corrigir inventario cria uma nova revisao em rascunho e preserva os resultados e documentos das versoes anteriores.

## Navegacao proposta

```text
Projetos -> Projeto -> Fazenda -> Inventario

Inventario
├── Visao geral
├── Escopo e contexto
├── Ciclos produtivos
├── Resultados
└── Exportacoes

Ciclo produtivo
├── Cultura, datas e area
├── Producao
├── Etapas agricolas e insumos
└── Concluir ciclo
```

O proximo throwaway deve demonstrar os dois modos territoriais, a montagem progressiva, a retomada de rascunho, a previa parcial e a navegacao do consolidado ao detalhe.
