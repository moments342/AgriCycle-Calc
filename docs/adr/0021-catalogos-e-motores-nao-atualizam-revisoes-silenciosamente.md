# Catalogos e motores nao atualizam Revisoes silenciosamente

Uma Revisao rascunho continua vinculada as versoes de catalogo congeladas quando foi criada. Se regioes, culturas, fertilizantes ou fatores mudarem, o assistente tecnico pode comparar as versoes e confirmar uma Atualizacao explicita do contexto; somente os resultados afetados sao invalidados, e Ciclos sao reabertos apenas quando a mudanca romper seus invariantes. Novas Revisoes adotam os catalogos atuais por padrao, enquanto Revisoes finalizadas permanecem imutaveis.

Quando uma nova versao de motor for declarada obrigatoria, resultados produzidos por versao anterior em Revisao rascunho tornam-se desatualizados e devem ser recalculados antes da finalizacao. A obrigatoriedade nao reabre nem recalcula Revisoes finalizadas: seus Snapshots continuam reproduziveis com a versao historica registrada.
