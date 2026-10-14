# Resolução da revisão final da simplificação #54–#66

Correções locais em 14/10/2026, partindo de `1521263c54a948645e303cd25805ac34df084abc`, na branch `codex/simplificacao-revisao`. A revisão confrontou a integração com a base `07ca6fde1cd0cb76e6ab13754aec8a8e28f871fa`. Os relatos originais dos tickets e o relatório transversal continuam como evidências datadas anteriores; este documento registra a resolução dos cinco achados aceitos e do EOF.

## Achados e resolução

| Achado | Comportamento corrigido | Evidência pública |
| --- | --- | --- |
| Standards P2 — controles habilitados em consulta | Operações, alocação, queima e resíduos usam a guarda declarativa existente em inputs, seletores, textarea e ações de edição/remoção. Ajuda, seleção de Etapas e navegação de consulta continuam acionáveis. | `simplificacao-percurso`: red encontrou data de plantio habilitada; green conferiu todos os campos e as ações agrícolas dos três grupos, ajuda por teclado/toque, foco e invariância de Documento/versão/resultados. |
| Standards P2 — códigos novos de origem | A consulta apresenta rótulos naturais com o escopo preservado. Ajustes e dados necessários integram “Dados informados”; referências e derivados conservam seus grupos. Fallback de origem também é natural. | `simplificacao-percurso`: consulta real de matéria seca e N da vinhaça; red não encontrou o ajuste em “Dados informados”, onde a referência exibia o código; green mostra “Ajuste do Ciclo” e “Ajuste da aplicação” sem mutação. |
| Standards P3 — catálogo duplicado | As três conversões/construções iguais em `AtualidadeResultados` usam um único helper privado local, sem mudar busca, fatores, assinatura ou arquitetura. | Suítes públicas de aplicações, P/metais, territorialidade e atualidade; nenhum teste do helper privado. Este achado é de manutenção, não uma violação normativa. |
| Spec P2 / AC14 — Amônia usa pH de outra Etapa | O plano decide pela resolução efetiva do pH de Etapas com mineral. Dado necessário local participa da separação; primeira Etapa sem mineral não fornece pH às posteriores. Referência válida ignora backups necessários e conserva a execução consolidada. | HTTP/H2 em `Issue66Percurso`: duas Etapas, referência ausente e modo desligado; diagnóstico, Documento, entrada e resultados. Red: `18.9`; green: `18.36 kg NH₃/ha`, soma dos literais independentes `9.45 + 8.91`. Também primeiro bloco sem mineral e backups distintos com referência válida (`17.82`). |
| Spec P2 / AC09 — necessário sobrescreve erosão guardada | `dadosNecessarios` guarda separadamente as medidas regionais de K, LS, C1, C2 e R. Ajustes antigos, unidades, seleções e fontes ficam nos campos anteriores. Ajuste ativo incompleto continua pendente, mesmo com necessário válido. | Chrome red: K `0.02` virou `0.03` após recibo real do autosave. Green em três larguras preserva os dois registros após recarga, reativação e restauração da referência. HTTP/H2 observa persistência, diagnóstico, adaptação, P/metais, assinatura, cinco fatores por Talhão, migração idempotente, cópia corretiva e rejeição de clientes anteriores. |

A guarda já existente de servidor/onChange impedia persistência na consulta; não foi observada vulnerabilidade de autorização. A correção de controles alinha a interação oferecida com “Somente leitura”.

## Contratos e compatibilidade

Documento agrícola permanece em versão 11. `erosao.consolidada.dadosNecessarios` e `erosao.recortes[].dados.dadosNecessarios` são mapas de medidas dos cinco fatores regionais, com valor, unidade e escala. A medida necessária não recebe a bibliografia do ajuste antigo. Diagnóstico, preparação de erosão/P/metais, resumo e assinatura usam a mesma decisão efetiva. A assinatura exclui números guardados sem uso e citações: alterar backup inativo mantém os resultados; alterar necessário consumido invalida P e metais; restaurar a mesma decisão recupera a atualidade sem modificar o histórico.

`camposNecessarios` anterior é preservado e aceito na leitura: marcava o uso explícito, mas o número era compartilhado com o ajuste. A migração copia o número regional marcado para o novo mapa e conserva a medida original, controle, seleção e fonte. Não existe informação para recuperar um backup que já tenha sido sobrescrito antes da correção; nenhum número é inventado. Uma consulta não migra documentos históricos. Clientes de schema 11 que omitem um mapa já salvo ou suas chaves recebem conflito, inclusive quando não há controle opcional de personalização. O novo estado não é admitido em schemas anteriores a 11.

O adaptador de Amônia passa de `documento-amonia-v3` para `documento-amonia-v4`: a assinatura anterior já descrevia os pHs por Etapa, embora a execução pudesse usar outro pH. A versão obrigatória impede considerar o resultado anterior potencialmente incorreto como atual. A mudança pode exigir recálculo de Amônia e seus dependentes pelo contrato vigente; Snapshots e oficiais não são reescritos. Fórmulas e catálogos permanecem iguais.

Inventário de origens dos resolvedores: `AJUSTE_BLOCO`, `AJUSTE_TALHAO`, `AJUSTE_REVISAO`, `AJUSTE_CICLO`, `AJUSTE_APLICACAO`, `DADO_NECESSARIO_BLOCO`, `DADO_NECESSARIO_TALHAO`, `DADO_NECESSARIO_REVISAO`, `DADO_NECESSARIO`, `DADO_TALHAO`, `DADO_REVISAO`, `MANUAL`, `REGIONAL_CONGELADO`, `PADRAO_MODELO`, `CATALOGO_CONGELADO` e `NAO_SELECIONADO`. Os rótulos conservam etapa/Talhão/Revisão/Ciclo/aplicação, e a localização/base do requisito continua exposta. O teste de navegador cobre origens reais de ajustes; as demais decisões permanecem cobertas pelos testes HTTP e pela inspeção dos emissores, sem testar o mapa privado.

A limpeza de EOF retirou exclusivamente a última linha em branco adicional da spec. Seu corpo aprovado está intacto. A matriz teve apenas o corpo pertinente atualizado; header e relatório transversal da raiz não foram alterados.

## Validação executada e limites

Evidências preservadas no checkout principal em `.scratch/simplificacao-execucao/revisao/`:

- Red/green HTTP de Amônia e erosão, e red/green da guarda de dado necessário sem controle opcional.
- Focal backend inicial: **98 testes**, zero falhas/erros/ignorados. Focal da versão estabilizada e novas regressões de assinatura/cópia: **26 testes**, zero falhas/erros/ignorados.
- Família erosão após a última guarda: **21 testes**, zero falhas/erros/ignorados; red da omissão sem controle recebeu `200` e green passou a exigir conflito `409` sem alterar o estado salvo.
- Frontend Vitest: **141 testes / 28 arquivos**, todos verdes. Build TypeScript/Vite verde; aviso conhecido de chunk JS acima de 500 kB permanece.
- Novos cenários de Chrome: **9 greens** (readonly, origens e preservação de erosão, cada um em 1440×1000, 768×1024 e 390×844), com capturas e verificação de ausência de overflow. Reds e traces ficam em pastas próprias. Capturas foram inspecionadas conjuntamente; não houve redesenho.

O full **589** anterior é evidência pré-revisão, não uma execução da versão corrigida. Uma primeira execução ampla desta revisão foi interrompida ao identificar a guarda faltante do mapa sem controle opcional; seu log separado `backend-full-interrompido-guarda.log` não constitui validação completa. O full final será registrado após estabilização e conclusão, com XMLs e contagem fresca preservados fora de `target`.

Testes mutáveis usam H2 descartável. A ausência/restauração de referência nos testes HTTP é fixture de preparação, via banco; observações são por endpoints reais, sem consultas ao banco para validar resultados. No navegador de erosão, somente referências de GET de apresentação são interceptadas; saves e leituras de estado são HTTP reais. Portanto esse browser prova interação/persistência; o uso da referência realmente ausente pelo backend é demonstrado separadamente no teste HTTP/H2. Não há certificação de PostgreSQL nativo, dispositivos físicos, acessibilidade integral ou validade científica além dos oráculos registrados. Não houve publicação, deploy ou alteração do tracker/main.
