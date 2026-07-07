# Metodologia de rastreamento da planilha

Este documento registra regras obrigatorias para evitar erros ao transformar os calculos da planilha em documentacao tecnica e, depois, em motor de dominio.

## Erro encontrado em Nitrate Leaching

No calculo `Nitrate Leaching - SQCB-NO3`, os coeficientes usados em `S` foram inicialmente documentados com valores da coluna/linha de comparacao chamada `conta original fernando`.

Isso foi errado porque a formula ativa nao usa esses valores hard-coded.
Ela usa as celulas referenciadas diretamente na formula:

```text
E786, E788, E789, E790, E791, E792, E793, E794, E795 e C811
```

Exemplo:

```text
Formula ativa:
I477 * E786

Valor correto:
E786 = 2.3

Valor errado que foi copiado:
2.8, vindo da formula/comparacao paralela
```

## Regra principal

Nunca copiar um valor por proximidade visual.
Sempre copiar o valor da celula exata referenciada pela formula ativa.

Se a formula diz:

```text
I477 * E786
```

o valor usado deve sair de `E786`, mesmo que exista uma coluna vizinha com outro numero, comentario ou formula antiga.

## Passo obrigatorio para cada calculo

1. Identificar a saida do bloco.
2. Identificar a saida usada no LCI, quando existir.
3. Ler a formula ativa da celula de saida.
4. Expandir todas as referencias diretas da formula.
5. Para cada referencia, registrar:
   - celula exata;
   - valor ou formula;
   - unidade;
   - se e input, constante, valor regional ou calculo intermediario;
   - cabecalho real da linha/coluna.
6. Quando a referencia estiver no `Input Data`, usar:
   - coluna `I` como valor consolidado;
   - coluna `C` como nome real do item.
7. Se houver coluna de comparacao, comentario, formula antiga ou valor alternativo, registrar como contexto, mas nao usar como valor ativo.
8. Antes de finalizar o MD, fazer uma checagem programatica imprimindo as celulas usadas pela formula ativa e seus valores.

## Checklist de verificacao final

Antes de considerar um MD pronto:

- a formula principal foi copiada da celula ativa;
- todos os precedentes usados pela formula foram conferidos pela celula exata;
- valores de colunas paralelas nao foram confundidos com valores ativos;
- inputs diretos foram separados de constantes e calculos intermediarios;
- a saida do bloco foi comparada com a saida do LCI;
- os nomes vindos do `Input Data` foram lidos na coluna `C`;
- o valor consolidado vindo do `Input Data` foi lido na coluna `I`;
- lacunas e decisoes de produto foram separadas dos fatos da planilha.

## Regra para tabelas com multiplas colunas de valores

Quando uma tabela tiver mais de uma coluna numerica, como valor tecnico, valor antigo, valor de Fernando, valor Nemecek ou comparacao:

```text
usar somente a coluna/celula apontada pela formula ativa
```

As outras colunas devem ser tratadas como historico ou material de validacao, nunca como fonte principal.

## Regra para evitar repeticao do erro

Todo MD novo deve ter uma pequena secao de verificacao com este formato:

```text
Verificacao programatica:
- formula ativa conferida em: <celula>
- precedentes criticos conferidos: <lista>
- saida LCI conferida em: <celula ou nao aplicavel>
- divergencias entre bloco e LCI: <sim/nao>
```

Essa verificacao precisa acontecer depois do primeiro esboco e antes de entregar o documento.
