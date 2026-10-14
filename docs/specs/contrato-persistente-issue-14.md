# Contrato persistente de Projeto, Inventario, Ciclo e Revisao

Status: entendimento de dominio confirmado para o issue #14.

## Contextualização do preenchimento em 13/10/2026

O corpo abaixo preserva as decisões e os exemplos do #14. Para preenchimento e personalização correntes, a [spec de simplificação](simplificacao-preenchimento-fatores-personalizados.md) e a [matriz integrada #54–#65](../implementacao/matriz-fatores-personalizados.md) substituem as antigas exigências de citação e a precedência baseada apenas na existência de um ajuste.

Modo do bloco, seleção e valores/unidades guardados são distintos. Somente ajustes selecionados em blocos ativos participam da precedência suportada pelo campo; desativar um ajuste local herda o nível aplicável acima e preserva seu registro. Ajuste ativo vazio/inválido permanece pendente, e Voltar ao automático remove somente sua seleção. Dados necessários sem referência continuam acessíveis com o modo desligado, sem consumir backups inativos. A medição ativa de erosão, inclusive zero, prevalece; a estimativa usa referências válidas sem confirmação regional adicional. Zero conserva a regra particular de cada dado.

Fonte territorial, condição climática explícita, classificação de CO₂, modelo, unidade/base e período continuam escolhas de cálculo, distintas de citação textual. Fontes históricas permanecem preservadas, sem bibliografia nova exigida. Escopos e isolamento continuam válidos: bloco consolidado não utiliza ajustes de Talhão. Documento 11/contexto 2 convertem famílias explicitamente, inclusive famílias ainda não convertidas nessa mesma versão, sem migrar oficial ou concluído por consulta.

A expressão “Revisões novas usam os catálogos correntes”, no contrato original, aplica-se à criação sem origem. Cópia/correção conserva o retrato, os catálogos e os ajustes ativos/inativos da origem; a adoção posterior de contexto continua explícita e não copia resultados como atuais.

## Objetivo

Este documento define o contrato persistente necessario para derivar banco de dados, API, autorizacao, autosave, retomada, calculo, resultados e revisoes do novo fluxo de inventario. Ele separa o trabalho agricola progressivo dos contratos tecnicos dos motores e nao altera nenhuma formula.

As decisoes mais recentes deste contrato substituem a premissa antiga do issue de que o Administrador poderia reatribuir Projetos. No contrato confirmado, nao existe transferencia de responsabilidade: o Administrador gerencia contas e consulta dados, mas nao altera o dominio agricola.

## Mapa do dominio

```text
Assistente tecnico 1 ---- N Projeto
Projeto            1 ---- N Fazenda
Fazenda            1 ---- N Talhao
Fazenda            1 ---- N Inventario
Inventario         1 ---- N Revisao
Revisao            N ---- N Talhao, por retratos selecionados
Revisao            1 ---- N Ciclo produtivo
Ciclo              1 ---- 1 Documento agricola versionado
Ciclo              1 ---- N Snapshot de calculo
Ciclo + motor       1 ---- 0..1 Snapshot promovido mais recente
Assistente + Ciclo  1 ---- 0..1 Ponto de retomada
Agregado            1 ---- N Evento de auditoria
```

O Projeto e apenas uma pasta organizacional. A Fazenda e o limite de isolamento agricola. O Inventario e a identidade estavel de uma avaliacao; cada Revisao contem uma versao completa dessa avaliacao. O Ciclo e a unidade temporal de uma unica cultura. O Talhao pertence a Fazenda e pode participar de varios Ciclos sem ser dono de nenhum deles.

## Ownership e autorizacao

| Ator | Pode alterar | Pode consultar | Restricoes |
| --- | --- | --- | --- |
| Assistente tecnico responsavel | Seus Projetos e todos os dados agricolas descendentes | Seus dados, resultados, snapshots e auditorias | E o unico operador; nao divide responsabilidade com outro Assistente |
| Administrador | Contas de usuario | Todos os Projetos, dados agricolas e auditorias | Somente leitura no dominio agricola; nao transfere, arquiva, conclui, recalcula nem corrige |
| Produtor | Nada | Nada diretamente | E apenas um nome opcional da Fazenda, sem entidade, login ou aprovacao |
| Sistema | Efeitos automaticos de comandos autorizados | Dados necessarios ao comando | Deve aparecer como ator identificado na auditoria |

Regras obrigatorias:

- o Assistente tecnico cria o Projeto e permanece seu responsavel;
- a responsabilidade de um Projeto nunca e transferida ou reatribuida;
- uma Fazenda pode mudar de Projeto somente quando origem e destino pertencem ao mesmo Assistente tecnico;
- desativar a conta do responsavel nao altera estados nem ownership: apenas torna seus agregados efetivamente somente leitura ate a reativacao;
- abrir detalhes ou baixar dados agricolas pela area administrativa gera auditoria; listagens gerais nao geram evento;
- toda autorizacao e verificada no backend, independentemente dos controles exibidos na interface.

## Modelo persistente minimo

O mapeamento fisico pode variar, mas estas identidades e responsabilidades nao podem ser colapsadas.

### Projeto

- UUID;
- Assistente tecnico responsavel imutavel;
- nome e chave normalizada do nome;
- indicador ou instante de arquivamento manual;
- versao otimista e timestamps.

Projetos ativos do mesmo Assistente tecnico nao repetem nome depois de remover espacos das extremidades e ignorar maiusculas e minusculas. Projeto arquivado nao reserva nome.

### Fazenda

- UUID e Projeto atual;
- nome e chave normalizada;
- nome opcional do Produtor;
- area total positiva;
- area produtiva positiva e menor ou igual a area total;
- chave da Regiao fatorial escolhida em catalogo fechado;
- indicador ou instante de arquivamento manual;
- versao otimista e timestamps.

Fazendas ativas do mesmo Projeto nao repetem nome. Inventarios, resultados e historico permanecem ligados a Fazenda quando ela muda entre Projetos do mesmo responsavel.

### Talhao

- UUID e Fazenda;
- nome e chave normalizada;
- area positiva;
- contexto de solo opcional;
- versao otimista e timestamps.

Talhao nao possui geometria, cultura, producao ou estado de arquivamento. A soma das areas dos Talhoes cadastrados nao pode superar a area produtiva atual da Fazenda. Um Talhao pode ser excluido fisicamente somente se nunca tiver sido selecionado ou referenciado por Revisao, Ciclo, bloco ou resultado; depois da primeira referencia, permanece historico.

### Inventario

- UUID e Fazenda imutavel;
- nome corrente para organizacao e reserva de unicidade entre Inventarios ativos da Fazenda; o nome registrado em cada Revisao permanece historico;
- referencia opcional para a Revisao oficial;
- referencia opcional para a unica Revisao rascunho ativa;
- indicador ou instante de arquivamento manual;
- versao otimista e timestamps.

O Inventario nunca atravessa Fazendas, nunca se mistura automaticamente com outro Inventario e pode coexistir com Inventarios de periodo total ou parcialmente sobreposto.

### Revisao

- UUID, Inventario e numero sequencial imutavel;
- Revisao de origem, quando houver;
- estado `RASCUNHO`, `FINALIZADA` ou `DESCARTADA`;
- nome do Inventario naquela versao;
- data inicial e final civis e inclusivas;
- modo territorial com Talhoes ou sem Talhoes;
- schema e versoes de catalogos usados;
- contexto cadastral e ambiental congelado;
- condicao climatica confirmada quando aplicavel;
- versao otimista, autoria e timestamps.

O contexto congelado inclui nome da Fazenda, Produtor, areas total e produtiva, Regiao fatorial, versao e proveniencia dos fatores e, no modo territorial, UUID, nome, area e solo de cada Talhao selecionado. Leituras historicas, calculos e exportacoes usam esse retrato, nunca o cadastro corrente.

### Ciclo produtivo

- UUID, Revisao e numero sequencial imutavel;
- UUID opcional do Ciclo de origem;
- nome opcional;
- exatamente uma cultura, com chave e versao de catalogo;
- datas inicial e final civis e inclusivas;
- area cultivada positiva;
- producao total positiva, informada ou derivada conforme a fonte territorial;
- estado `RASCUNHO`, `CONCLUIDO` ou `DESCARTADO`;
- Documento agricola e versao de schema;
- versao otimista, autoria e timestamps.

O numero nao e reutilizado depois de descarte. Sem nome, a apresentacao deriva um rotulo da cultura e do periodo. Outra cultura, ainda que sucessiva ou simultanea, exige outro Ciclo.

### Recorte territorial da Revisao e do Ciclo

A selecao de Talhoes de uma Revisao referencia o UUID cadastral e preserva seu retrato congelado. No modo com Talhoes, cada Ciclo registra os recortes participantes e `areaDoCicloNoTalhao` positiva. Cada parcela e menor ou igual a area congelada do Talhao, e a soma das parcelas coincide exatamente com a area canonica do Ciclo.

Cada bloco do Documento agricola declara uma unica fonte:

- `CONSOLIDADA`: o valor pertence diretamente ao Ciclo;
- `DISTRIBUIDA`: os valores pertencem aos recortes territoriais participantes.

Um bloco distribuido cobre todos os Talhoes ocupados pelo Ciclo. Cada recorte fica internamente `INFORMADO` ou `NAO_OCORREU`; ausencia continua pendente. O overview e sempre derivado da fonte corrente, nunca uma segunda entrada concorrente.

### Documento agricola

Documento JSON versionado que guarda etapas, insumos, fontes territoriais, valores, unidades e declaracoes do Ciclo. Ele aceita incompletude em rascunho e nao e um DTO de motor.

Cada medida define unidade fixa ou lista fechada de unidades permitidas. Quando houver alternativas, o documento guarda o valor e a unidade escolhida; a adaptacao produz o valor canonico. Unidade livre e proibida.

Rascunhos em schema antigo sao migrados explicitamente antes da proxima edicao. Transformacoes deterministicamente seguras sao aplicadas e auditadas; campos que exigem julgamento humano ficam pendentes. Documento concluido, Revisao finalizada e Snapshot nunca sao reescritos.

### Snapshot de calculo e referencia de resultado

Cada tentativa de um motor cria Snapshot imutavel contendo:

- Revisao e Ciclo;
- motor e versao;
- contexto cadastral e territorial efetivamente usado;
- entrada agricola validada;
- valor e unidade de origem, normalizacao canonica e versao da conversao;
- catalogos, fatores e proveniencias;
- resultado ou erro deterministico;
- autoria e instante UTC.

Cada par Ciclo e motor pode apontar para o Snapshot bem-sucedido promovido mais recente. A existencia do ponteiro nao implica que o resultado continue `ATUAL`: essa situacao depende de o Snapshot ainda corresponder ao Documento, contexto, catalogos e versao obrigatoria correntes. Uma invalidacao preserva o ponteiro como ultimo valor conhecido, mas o classifica como `DESATUALIZADO`; substituir o ponteiro depois de novo sucesso nunca altera nem apaga Snapshots anteriores.

### Ponto de retomada, idempotencia e auditoria

O Ponto de retomada e uma preferencia separada por Assistente tecnico e Ciclo. Guarda a ultima subsecao visitada, sem participar da validade, do Documento agricola ou do Snapshot.

Toda mutacao recebe `versaoEsperada` e `chaveIdempotente`. A chave identifica um unico comando e conteudo; repeti-la devolve o efeito ja registrado, e reutiliza-la com outro conteudo e conflito. Divergencia de versao rejeita o comando inteiro sem efeitos parciais.

Eventos de auditoria registram agregado, acao, ator, instante UTC, versoes anterior e posterior e dados necessarios para explicar a mudanca. Autosaves consecutivos da mesma sessao preservam todas as versoes tecnicas, mas aparecem agrupados com primeiro valor, ultimo valor, ator e intervalo. Conclusao, reabertura, descarte, restauracao, calculo, atualizacao de contexto, arquivamento e finalizacao permanecem eventos individuais.

## Invariantes agricolas e territoriais

1. Todo Ciclo concluido possui exatamente uma cultura, datas validas, area maior que zero, producao maior que zero e ao menos uma contribuicao ambiental calculavel ou Declaracao ambiental completa; uma declaracao `OUTRO` ou sem projecao permite a conclusao, mas nao garante a prontidao da Revisao.
2. Producao numerica zero nunca e valida, mesmo com justificativa. Em distribuicao, cada Talhao possui producao positiva ou a declaracao explicita “Nao ocorreu”; o total positivo e derivado pela soma das parcelas informadas.
3. Cada Ciclo fica completamente contido no intervalo da Revisao e sua area nunca supera a area produtiva congelada da Fazenda.
4. No modo com Talhoes, a soma exata das areas do Ciclo nos Talhoes e igual a area canonica do Ciclo.
5. Ciclos nao sobrepostos podem reutilizar os mesmos hectares.
6. Ciclos sobrepostos sao permitidos, mas sua relacao territorial e classificada como consorcio na mesma area ou cultivo em areas separadas.
7. No consorcio, os mesmos hectares podem ser compartilhados. Em areas separadas, a soma das ocupacoes simultaneas nao supera a capacidade congelada da Fazenda ou do Talhao correspondente.
8. Quantidades totais distribuidas sao somadas; valores por hectare usam media ponderada pela area; percentuais e concentracoes seguem a regra declarada do campo; categorias divergentes sao exibidas como “Varia por Talhao”.
9. Quando fatores ambientais diferem por Talhao, cada parcela e calculada separadamente e somente resultados semanticamente compativeis sao consolidados.
10. Valores usam decimal exato e escala declarada por campo. Arredondamento de apresentacao nunca modifica o valor persistido ou enviado ao motor.

Ausencia, zero, nao ocorrencia e nao aplicabilidade sao distintos:

| Situacao | Origem | Significado |
| --- | --- | --- |
| Ausente | Campo nao respondido | Pendencia de rascunho |
| Zero | Usuario ou calculo | Valor aceito somente quando o contrato do campo permitir; quando legitimamente calculado por execucao aplicavel e completa, satisfaz a contribuicao numerica minima |
| `NAO_OCORREU` | Declaracao do usuario | A atividade nao ocorreu naquele recorte |
| `NAO_APLICAVEL` | Derivacao do sistema | O campo ou motor nao se aplica ao contexto |

Codigos internos nunca aparecem diretamente. A interface usa rotulos naturais como “Nao ocorreu”, “Nao aplicavel” e “Varia por Talhao”.

## Contexto ambiental e catalogos

A Regiao fatorial da Fazenda vem de catalogo fechado e e identificada por nivel territorial e nome canonico. Municipio, coordenadas e geometria nao sao obrigatorios.

A planilha fornece ecozona predominante, mas nao possui mapeamento executavel de ecozona para `COOL`, `TEMPERATE` ou `WARM`. Quando um motor depender de condicao climatica, o Assistente tecnico confirma uma dessas opcoes e a Revisao a congela; o sistema nao inventa a conversao.

A precedencia de um campo ambiental substituivel e:

1. entrada explicita no bloco;
2. ajuste do Talhao, se o bloco estiver distribuido;
3. ajuste geral da Revisao;
4. valor do catalogo regional.

Bloco consolidado nao consome ajuste de Talhao. O Snapshot registra valor e proveniencia resolvidos.

Mudancas em Regiao, Fazenda, Talhao, cultura, fertilizante, fator ou catalogo nao atualizam Revisoes silenciosamente. Uma Revisao rascunho pode comparar e adotar explicitamente o cadastro ou catalogo atual, invalidando apenas resultados afetados e exigindo reabertura quando um invariante for rompido. Revisoes novas usam os catalogos correntes; Revisoes finalizadas permanecem historicas.

Quando uma versao de motor se torna obrigatoria, resultados anteriores da Revisao rascunho ficam desatualizados e precisam ser recalculados. Revisoes finalizadas nunca sao recalculadas por essa mudanca.

## Estados e transicoes

### Revisao

| Origem | Comando | Destino | Condicoes e efeitos |
| --- | --- | --- | --- |
| inexistente | Criar Inventario | `RASCUNHO` | Cria Revisao numero 1 e a define como rascunho ativo; ainda nao existe oficial |
| `RASCUNHO` | Finalizar | `FINALIZADA` | Exige prontidao; congela a Revisao e troca atomicamente o ponteiro oficial |
| `RASCUNHO` | Descartar | `DESCARTADA` | Retira do trabalho corrente sem apagar conteudo e libera o ponteiro de rascunho ativo |
| `DESCARTADA` | Restaurar | `RASCUNHO` | Permitido somente quando nao existe outro rascunho ativo; preserva numero e conteudo |
| Inventario sem rascunho ativo | Iniciar nova Revisao | nova `RASCUNHO` | Usa a oficial mais recente como base; se ainda nao existir oficial, cria novo rascunho vazio com o proximo numero |

Revisao finalizada e imutavel e nao pode ser descartada. O Inventario guarda separadamente a oficial e o rascunho ativo. Antes da primeira finalizacao, nao existe oficial. Resultados e exportacoes finais usam exclusivamente a oficial; o rascunho produz apenas previas identificadas. Descartar o primeiro rascunho nao transforma uma Revisao descartada em base: o proximo rascunho nasce vazio e recebe o numero sequencial seguinte.

Ao criar uma Revisao corretiva:

- cada Ciclo recebe novo UUID, referencia sua origem, preserva o numero de exibicao quando possivel e inicia em `RASCUNHO`;
- documentos, areas, distribuicoes e referencias sao copiados e migrados para o schema corrente;
- resultados, ponteiros atuais e Snapshots nao sao copiados;
- o contexto cadastral e os catalogos correntes sao congelados na nova Revisao;
- somente a Revisao oficial mais recente pode ser base; nao existem ramos.

### Ciclo produtivo

| Origem | Comando | Destino | Condicoes e efeitos |
| --- | --- | --- | --- |
| inexistente | Iniciar Ciclo | `RASCUNHO` | Pode nascer vazio e recebe numero sequencial |
| `RASCUNHO` | Autosave | `RASCUNHO` | Preserva dados incompletos ou inconsistentes; nao executa motores |
| `RASCUNHO` | Concluir | `CONCLUIDO` | Valida obrigatorios e executa sincronamente os motores aplicaveis |
| `CONCLUIDO` | Reabrir | `RASCUNHO` | Somente em Revisao editavel; resultados atuais ficam desatualizados |
| `RASCUNHO` | Descartar | `DESCARTADO` | Logico e recuperavel; nao participa da prontidao nem dispara calculos |
| `DESCARTADO` | Restaurar | `RASCUNHO` | Somente enquanto a Revisao permanecer editavel |

Ciclo concluido nao e editado diretamente nem descartado diretamente: primeiro deve ser reaberto. Restauracao e reabertura preservam Documento, identidade, auditoria e Snapshots.

### Situacao de cada motor

A situacao nao e estado do Ciclo. Ela e derivada por motor:

- `PENDENTE`: aplicavel, mas ainda sem tentativa valida; pode trazer motivo de dependencia ausente;
- `ATUAL`: o Snapshot atual corresponde ao Documento, contexto, catalogos e versao obrigatoria correntes;
- `DESATUALIZADO`: existe resultado anterior, mas alguma entrada ou versao relevante mudou;
- `COM_ERRO`: a tentativa mais recente terminou com erro deterministico e nao produziu resultado atual;
- `NAO_APLICAVEL`: o sistema derivou que o motor nao se aplica e registrou o motivo.

O Assistente tecnico nao escolhe motores nem marca manualmente um motor como nao aplicavel.

## Autosave, retomada e conflito

O autosave persiste o Documento agricola mesmo incompleto ou semanticamente inconsistente. Ele ainda rejeita falta de autorizacao, estrutura ilegivel, chave idempotente invalida ou conflito de versao. Validacao de conclusao nao e usada como validacao de salvamento.

Ao retomar o trabalho, a API devolve:

- Inventario e Revisao rascunho ativa;
- Ciclos e seus estados derivados para apresentacao;
- ultimo Documento agricola confirmado;
- pendencias conhecidas;
- Ponto de retomada do Assistente ou, se ausente, a primeira pendencia;
- versoes necessarias aos proximos comandos.

Se duas abas alterarem o mesmo agregado, a primeira gravacao confirmada avanca a versao. A segunda recebe conflito e deve recarregar ou reconciliar explicitamente; nunca existe “ultima escrita vence” silenciosa.

## Conclusao e calculo sincrono

Concluir um Ciclo executa uma unica requisicao transacional:

1. verifica ownership, versao esperada e idempotencia;
2. valida cultura, datas, area, producao, cobertura territorial, contribuicao ambiental e demais obrigatorios;
3. deriva motores aplicaveis e suas dependencias;
4. adapta o Documento agricola aos contratos tecnicos, com unidades canonicas e contexto congelado;
5. executa local e sincronamente todos os motores independentes possiveis;
6. registra um Snapshot para cada sucesso ou erro e deixa dependentes sem entrada atual como pendentes com motivo;
7. atualiza os ponteiros de resultados bem-sucedidos;
8. persiste juntos o Ciclo concluido, o conjunto completo de situacoes, Snapshots, ponteiros e auditoria.

A falha deterministica de um motor nao desfaz a conclusao, nao apaga sucessos independentes e impede apenas dependentes e a prontidao da Revisao. Depois de corrigir a causa, o usuario solicita recalculo explicitamente, criando novos Snapshots.

Falha de infraestrutura que impeça o commit provoca rollback do comando inteiro. O cliente pode repetir o comando com a mesma chave idempotente. Nao existem fila, job duravel, estado persistente “Em execucao”, retomada de motor, cancelamento ou repeticao automatica. Esse desenho so deve ser revisto se surgir motor externo ou se medicao de producao demonstrar latencia inadequada para requisicao interativa.

Comandos concorrentes disputam a mesma versao. Se o calculo confirmar primeiro, seu resultado permanece e um arquivamento posterior apenas torna o agregado somente leitura. Se o arquivamento ou outro bloqueio confirmar primeiro, o calculo conflitante nao deixa persistencia parcial.

## Resultados e finalizacao

Durante o rascunho, a Previa parcial soma apenas resultados `ATUAL` de Ciclos `CONCLUIDO`. Resultados pendentes, com erro ou desatualizados ficam fora do total. Declaracoes sem projecao aparecem separadas e nunca como zero. Quando nao existir contribuicao numerica atual e valida, a Previa orienta o preenchimento com `SEM_CONTRIBUICOES_NUMERICAS`, sem bloquear autosave ou Conclusao do ciclo. O ultimo valor conhecido pode aparecer separadamente como historico, acompanhado do motivo da exclusao. A interface informa quantos Ciclos e motores foram incluidos ou ficaram ausentes.

A consolidacao combina somente fluxos com mesma substancia, compartimento, direcao e unidade. Primeiro soma valores absolutos; depois recalcula indicadores por hectare ou tonelada a partir dos totais correspondentes. Nao calcula media de indicadores. A leitura parte da Fazenda e permite detalhar por cultura, Ciclo e, quando aplicavel, Talhao.

Finalizar a Revisao exige:

- ao menos um Ciclo ativo;
- todos os Ciclos ativos em `CONCLUIDO`;
- ao menos uma contribuicao numerica atual e valida, incluindo zero legitimamente calculado;
- todas as contribuicoes obrigatorias validas;
- todo motor aplicavel com resultado `ATUAL`;
- nenhum resultado pendente, com erro ou desatualizado;
- nenhum mapeamento obrigatorio ausente e nenhuma Declaracao ambiental bloqueante.

A finalizacao e atomica, idempotente, nao recalcula motores, torna a Revisao imutavel e troca o ponteiro oficial sem apagar a oficial anterior. Nao existe segunda aprovacao ou revisor obrigatorio.

ICV consolidado e relatorio PDF final usam apenas a Revisao oficial. O Centro de exportacoes permite escolher separadamente escopo — Fazenda, cultura, Talhao ou Ciclo — e modulos de conteudo. Antes da primeira finalizacao, exportacoes finais permanecem indisponiveis.

## Arquivamento, descarte e exclusao

- somente o Assistente tecnico responsavel arquiva ou desarquiva Projeto, Fazenda e Inventario;
- arquivamento e logico e reversivel, nao altera estados descendentes e apenas impoe somente leitura efetiva;
- desarquivar restaura o acesso correspondente aos estados que os descendentes ja possuiam;
- elementos arquivados nao reservam nomes; se o nome tiver sido reutilizado, o comando de desarquivamento deve informar atomicamente outro nome disponivel;
- o Administrador nao arquiva nem desarquiva dados agricolas;
- Revisao e Ciclo usam descarte e restauracao, nao arquivamento;
- Talhao nao possui arquivamento;
- Revisao finalizada, Documento concluido, Resultado e Snapshot nunca sao apagados ou reescritos;
- depois do primeiro salvamento, Ciclos e Revisoes sao preservados logicamente para manter auditoria e referencias.

## Contrato dos comandos e consultas

Toda mutacao de dominio segue o envelope conceitual:

```text
Comando {
  atorAutenticado
  agregadoId
  versaoEsperada
  chaveIdempotente
  dados
}
```

O resultado informa a nova versao e o estado corrente do agregado. Erros de dominio distinguem, pelo menos:

- acesso negado;
- agregado inexistente;
- conflito de versao ou idempotencia;
- obrigatorio pendente;
- invariante agricola ou territorial violado;
- agregado somente leitura;
- calculo deterministico com erro;
- falha de infraestrutura sem commit.

O transporte pode mapear esses erros para HTTP, mas nao deve expor enums, stack traces ou detalhes internos como texto de interface.

Comandos necessarios ao fluxo:

- criar, renomear, mover dentro do mesmo ownership, arquivar e desarquivar Projeto ou Fazenda conforme aplicavel;
- cadastrar, alterar e excluir Talhao nunca referenciado;
- criar Inventario e sua primeira Revisao;
- alterar preparacao, selecao territorial e contexto de Revisao rascunho;
- iniciar Ciclo, salvar rascunho e atualizar Ponto de retomada;
- trocar explicitamente a fonte territorial de um bloco;
- concluir, reabrir, recalcular, descartar e restaurar Ciclo;
- comparar e adotar explicitamente contexto cadastral ou catalogos atuais;
- finalizar, descartar e restaurar Revisao;
- criar Revisao corretiva a partir da oficial mais recente;
- arquivar e desarquivar Inventario.

Consultas do Assistente tecnico sao sempre limitadas ao proprio ownership. Consultas administrativas podem atravessar todos os Projetos, mas sao somente leitura e auditadas quando abrem detalhes ou downloads.

## Limites com apresentacao e motores

- estados persistidos nunca sao inferidos apenas pela tela;
- “Nao iniciado”, “Em preenchimento”, prontidao, pendencias e progresso sao apresentacoes derivadas;
- rotulos naturais pertencem a camada de apresentacao; codigos internos pertencem ao contrato tecnico;
- o Documento agricola e a fonte editavel; o adaptador e responsavel por validar e converter; o motor recebe apenas entrada canonica;
- Snapshot e historico de execucao, nao formulario editavel;
- Resultado consolidado e projecao derivada, nao segunda fonte dos dados do Ciclo;
- Talhao organiza territorio, nao ownership de Ciclo;
- Projeto organiza Fazendas, nao consolida dados agricolas.

## Compatibilidade com a implementacao atual

O backend atual executa os motores local e sincronamente e persiste o resultado antes de responder, o que sustenta o contrato de calculo interativo. Entretanto, `CadastroEmissao` e `ResultadoEmissao` representam apenas o cadastro isolado de um motor e seu resultado corrente; nao substituem Projeto, Inventario, Revisao, Ciclo, Documento agricola, ponteiros oficiais ou Snapshots historicos definidos aqui.

A implementacao deve introduzir o novo nucleo por migracoes explicitas e adaptar os motores existentes, sem incorporar seus DTOs ao modelo editavel. Os dados atuais de desenvolvimento podem ser descartados, mas o schema novo deve preservar as invariantes e a imutabilidade desde a primeira migracao.

## Cenarios minimos de aceitacao

1. O Assistente tecnico salva um Ciclo vazio, fecha a sessao e retoma no mesmo ponto sem executar motor.
2. Duas abas salvam a mesma versao; uma confirma e a outra recebe conflito sem sobrescrever dados.
3. Repetir o mesmo comando de conclusao nao cria outro Snapshot nem outro evento.
4. Um Ciclo com producao zero nao conclui, com ou sem justificativa.
5. Um Inventario possui Ciclos de culturas diferentes sem misturar dados entre eles.
6. Um Ciclo com Talhoes distribui area e blocos entre varios recortes e ainda oferece overview derivado.
7. Um bloco distribuido com Talhao omitido permanece pendente; “Nao ocorreu” precisa ser declarado explicitamente.
8. Areas simultaneas separadas acima da capacidade sao rejeitadas; consorcio explicitamente classificado pode compartilhar hectares.
9. Falha de um motor preserva sucessos independentes e bloqueia finalizacao ate recalculo bem-sucedido.
10. Reabrir um Ciclo torna resultados anteriores desatualizados e preserva seus Snapshots.
11. Atualizar Fazenda, Talhao ou catalogo nao modifica Revisao existente sem acao explicita.
12. Finalizar troca atomicamente a Revisao oficial; exportacoes continuam apontando para a oficial anterior ate o commit.
13. Corrigir Inventario cria nova Revisao a partir da oficial mais recente, com novos Ciclos rascunho e sem resultados copiados.
14. Administrador enxerga todos os dados e auditorias, mas qualquer mutacao agricola e negada.
15. Desativar o Assistente tecnico torna seus dados somente leitura sem transferir ownership ou alterar estados.
16. Arquivar um ancestral nao muda estados descendentes; desarquivar restaura o acesso anterior.
17. Uma Revisao finalizada continua reproduzivel depois de mudancas cadastrais, catalogos ou motores.

## Fora do escopo

- alterar formulas ou fatores dos motores;
- geometria de Talhao;
- transferencia de Projeto ou responsabilidade;
- entidade, login ou aprovacao de Produtor;
- aprovacao por segundo usuario;
- ramificacao de Revisoes;
- escolha manual de motores ou de nao aplicabilidade;
- unidade textual livre;
- job assincrono para os motores atuais;
- exclusao fisica de historico referenciado.

## Ambiguidades restantes

Nao existe ambiguidade de dominio bloqueante para derivar API, persistencia, autorizacao e retomada do fluxo. Escalas exatas por campo, limites de tamanho de listas e detalhes fisicos de indices devem ser definidos junto ao schema de cada Documento agricola e aos contratos ja documentados dos motores, sem mudar as decisoes deste contrato.

## Rastreabilidade

- ADR-0001, ADR-0014 e ADR-0018: ownership, isolamento, administracao e arquivamento;
- ADR-0003, ADR-0004 e ADR-0008: territorio, Talhoes, area e tempo;
- ADR-0005, ADR-0006, ADR-0007, ADR-0012 e ADR-0015: montagem progressiva, etapas, contexto e navegacao;
- ADR-0009 e ADR-0010: previa, consolidacao e exportacoes;
- ADR-0011 e ADR-0013: Revisoes, finalizacao e ausencia de segunda aprovacao;
- ADR-0016 e ADR-0017: rascunho, calculo, Snapshot, concorrencia e Documento agricola;
- ADR-0019, ADR-0021 e ADR-0022: Regiao, catalogos, motores e contexto congelado;
- ADR-0020 substitui ADR-0002 quanto a culturas: o Inventario aceita varias culturas, uma por Ciclo.
