# Catalogos e motores nao atualizam Revisoes silenciosamente

Uma Revisao rascunho continua vinculada as versoes de catalogo congeladas quando foi criada. Se regioes, culturas, fertilizantes, residuos ou fatores mudarem, o assistente tecnico pode comparar as versoes e confirmar uma Atualizacao explicita do contexto; somente os resultados e projecoes afetados sao invalidados, e Ciclos sao reabertos apenas quando a mudanca romper seus invariantes. Uma declaracao `SEM_PROJECAO_AMBIENTAL` nao adota automaticamente um fluxo reconhecido por catalogo posterior. Novas Revisoes adotam os catalogos atuais por padrao, enquanto Revisoes finalizadas permanecem imutaveis.

Quando uma nova versao de motor for declarada obrigatoria, resultados produzidos por versao anterior em Revisao rascunho tornam-se desatualizados e devem ser recalculados antes da finalizacao. A obrigatoriedade nao reabre nem recalcula Revisoes finalizadas: seus Snapshots continuam reproduziveis com a versao historica registrada.
