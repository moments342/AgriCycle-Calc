# Cálculo automático e finalização manual do inventário

O assistente edita diretamente os ciclos ativos enquanto a revisão está em rascunho. A única confirmação de encerramento é **Finalizar inventário**. A adoção de um contexto externo e o descarte de dados continuam exigindo confirmação.

## Salvamento e prévia

O salvamento preserva entradas incompletas. Se há pendências de preenchimento, o ciclo fica em `RASCUNHO` e seus resultados anteriores saem da prévia. Quando o preenchimento satisfaz as validações, o ciclo recebe o estado técnico `CONCLUIDO`, exibido como **Dados preenchidos**. Ele continua editável e pode ter cálculos pendentes ou com erro. Os requisitos continuam acessíveis para correção.

A mesma transação salva os dados, calcula as entradas efetivamente alteradas e os seus dependentes, grava o histórico e confirma uma única versão da edição. Uma falha de infraestrutura desfaz a operação inteira e o cliente pode reenviar a mesma chave. Um erro determinístico fica registrado e impede o fechamento. Repetir o salvamento sem mudar as entradas efetivas preserva a tentativa anterior, inclusive no caso de erro ou pendência.

A cópia de uma etapa, migração de documento, restauração, edição de contexto e adoção de referências seguem a mesma regra. O sistema confere também os ciclos afetados por mudanças na ocupação de áreas. Na abertura de um rascunho ativo, a sincronização cobre documentos válidos anteriores à mudança e novas versões de cálculo. Uma sincronização sem alterações preserva versões, lotes e snapshots.

## Publicação e correção

A finalização manual confere os dados, os cálculos aplicáveis, as versões e os demais critérios de prontidão. Ela preserva o resultado oficial sem executar motores. Uma correção cria outra revisão, preserva o contexto de origem, mantém os ciclos descartados fora dos totais e calcula os documentos ativos válidos com suas novas identidades. A revisão oficial anterior e suas exportações permanecem intactas.

## API de trabalho

- `PUT /ciclos/{id}/documento` devolve o ciclo já validado, com a versão que vale para a próxima edição.
- `POST /revisoes/{id}/sincronizar-calculos` aceita apenas a revisão editável do responsável. Retorna a versão da revisão e só grava mudanças efetivas.
- As rotas por ciclo `/conclusao`, `/reabertura` e `/recalculos` foram retiradas. O cliente deve usar a versão retornada pelo salvamento e consultar a prévia. O histórico ainda identifica comandos antigos.
- `POST /revisoes/{id}/finalizacao` continua sendo a única operação que oficializa resultados.

Esta decisão substitui os passos manuais descritos nas ADRs 0011 e 0016 e no contrato original da issue 17. As regras de cálculo, versionamento, autorização e preservação do histórico continuam aplicáveis.
