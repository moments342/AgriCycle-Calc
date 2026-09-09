# Arquivamento nao altera estados descendentes

Arquivar Projeto, Fazenda ou Inventario nao propaga mudancas de estado aos seus descendentes nem apaga dados; o ancestral apenas lhes impoe uma condicao efetiva de somente leitura. Desarquivar restaura o acesso que cada descendente ja possuia, preservando rascunhos, conclusoes, finalizacoes, descartes e snapshots. Essa regra evita cascatas irreversiveis e permite que o historico continue explicavel pelo estado proprio de cada agregado.

Somente o assistente tecnico responsavel arquiva ou desarquiva esses agregados. O Administrador permanece em somente leitura sobre dados agricolas; ao desativar a conta de um assistente tecnico, apenas torna seus agregados efetivamente somente leitura, sem arquiva-los, transferi-los ou assumir sua operacao.
