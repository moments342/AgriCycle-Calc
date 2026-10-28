# Veredito — etapa produtiva unificada

## Pergunta

Qual estrutura torna mais claro preencher Sistema produtivo + Produção e área por talhão?

## Escolha

- Variação preferida:
- Por que ela reduz ambiguidade:
- O que deve ser combinado com outra variação:
- Campos que ainda parecem estar no lugar errado:
- Como deve funcionar para propriedade total:
- Como deve funcionar para múltiplos talhões:

## Fluxo candidato

`Projeto → Propriedade → Talhões → Perfil produtivo → Insumos → Operações → Parâmetros → Qualidade → Resultados → Exportação`

## Experimento na variação C

`Projeto → Propriedade → Talhões → Perfil produtivo → Insumos → Parâmetros → Resultados → Exportação`

Nesta hipótese, a etapa `Operações agrícolas` não aparece. As variações A e B permanecem como controle, ainda com a etapa de operações.

Na tela `Projeto` da variação C, o campo `Unidade funcional` também foi retirado. `Safra / ano-base` ocupa toda a largura da última linha do formulário.

Na tela `Exportação` da variação C, `Relatório PDF` e `ICV consolidado` viraram módulos independentes, cada um com conteúdo, metadados e configuração próprios. `Dados por talhão` permanece como entrega complementar. O cartão lateral `Talhão em foco` foi removido somente desta tela.

Na etapa `Perfil produtivo` da variação C, cada ciclo com produto colhido possui seu próprio campo `Umidade do grão`. Ciclos sem colheita mostram `Não se aplica`.

Na tela `Resultados` da variação C, a lista provisória foi substituída por uma apresentação em três níveis: resumo executivo, análise visual da composição e tabela técnica dos principais fluxos do ICV. Os valores continuam demonstrativos e sem lógica de cálculo.

A etapa `Qualidade dos dados` foi retirada da variação C. `Parâmetros ambientais` agora leva diretamente a `Resultados`, totalizando 8 etapas. O painel de revisão de qualidade nos resultados foi substituído por `Produção por cultura`, e os fluxos passaram a exibir apenas sua rastreabilidade.

Na tela `Insumos agrícolas` da variação C, a lista provisória foi substituída por um cadastro profissional dividido em resumo do ciclo, navegação por etapa agrícola e tabela detalhada de produto, tipo, dose, unidade e situação. A troca de etapa funciona apenas em memória.

Na tela `Parâmetros ambientais` da variação C, a lista provisória e a linguagem de revisão foram substituídas por uma estrutura profissional de escopo, clima, solo e fontes metodológicas. Os valores e fontes são demonstrativos.
