# AgriCycle — glossário de domínio

Vocabulário do AgriCycle para organizar o trabalho agrícola, registrar dados e interpretar resultados ambientais. As relações entre os contextos e as fontes das definições estão no [mapa do glossário](glossary-map.md).

## Organização e responsabilidade

**Assistente técnico (AT)**:
Operador responsável por seus Projetos e pelo preenchimento, cálculo e finalização dos Inventários das Fazendas desses Projetos. A responsabilidade pelo Projeto é individual e permanente.
_Evitar_: Revisor obrigatório, responsável apenas por parte das Fazendas do próprio Projeto.

**Administrador**:
Usuário que gerencia contas e consulta o trabalho agrícola para supervisão. Não assume Projetos nem edita, conclui ou arquiva o trabalho do Assistente técnico.
_Evitar_: Dono do Projeto, operador agrícola, aprovador obrigatório.

**Produtor**:
Identificação textual opcional associada à Fazenda, que pode identificar o destinatário de uma entrega. Não representa uma conta ou um participante do preenchimento e da autorização.
_Evitar_: Usuário produtor, cadastro obrigatório de pessoa.

**Projeto**:
Agrupamento organizacional de Fazendas sob a responsabilidade de um único Assistente técnico. Não define um inventário coletivo nem consolida dados entre Fazendas.
_Evitar_: Inventário, safra, Fazenda, Projeto transferível.

**Fazenda**:
Unidade agrícola autônoma pertencente a um Projeto, com nome, área total, área produtiva e Município. Seus Inventários permanecem independentes dos de outras Fazendas.
_Evitar_: Projeto, agrupamento de Inventários de várias Fazendas.

**Inventário**:
Identidade estável de uma avaliação de uma única Fazenda, organizada em Revisões. Pode reunir várias culturas em Ciclos distintos e coexistir com outros Inventários de períodos sobrepostos, sem combinação automática.
_Evitar_: Projeto, safra sem período definido, avaliação de várias Fazendas.

**Revisão do Inventário**:
Versão de trabalho ou finalizada do Inventário que reúne período, organização territorial, contexto, Ciclos e resultados correspondentes. Um Inventário pode manter no máximo um rascunho ativo, separado de sua Revisão oficial quando ela existir.
_Evitar_: Revisão de código, aprovação por outra pessoa, edição direta do resultado oficial.

**Arquivamento manual**:
Retirada reversível de Projeto, Fazenda ou Inventário do trabalho corrente pelo Assistente técnico responsável, com preservação de seus dados.
_Evitar_: Exclusão, descarte de Ciclo, arquivamento pelo Administrador.

**Arquivamento herdado**:
Restrição de edição causada pelo arquivamento de um ancestral, sem mudança dos estados próprios dos registros descendentes.
_Evitar_: Arquivamento em cascata, exclusão dos descendentes.

**Conta desativada**:
Conta impedida de operar, cujo trabalho e responsabilidade permanecem preservados. A desativação não transfere Projetos nem equivale ao arquivamento manual deles.
_Evitar_: Projeto sem responsável, transferência administrativa, apagamento do trabalho.

## Produção e território

**Ciclo produtivo**:
Unidade de produção de exatamente uma cultura, pertencente a uma Revisão, com período, área cultivada e produção próprios. Pode abranger vários Talhões; outra cultura exige outro Ciclo, mesmo que simultânea.
_Evitar_: Talhão, safra como identidade suficiente, Ciclo pertencente a um Talhão.

**Cultura**:
Identificação do cultivo realizado em um Ciclo produtivo. Não é uma característica permanente do Talhão nem uma restrição a uma única cultura por Inventário.
_Evitar_: Cultura da Fazenda como substituto da cultura do Ciclo.

**Talhão**:
Recorte territorial de uma Fazenda, identificado por nome e área, reutilizável na organização de diferentes Ciclos. A cultura e a produção pertencem aos Ciclos que o ocupam.
_Evitar_: Ciclo produtivo, unidade proprietária dos resultados, geometria obrigatória.

**Modo territorial**:
Escolha da Revisão entre organizar seus dados com Talhões ou sem Talhões. Sem Talhões, cada Ciclo continua sendo uma unidade independente de preenchimento.
_Evitar_: Método de cálculo, Talhão obrigatório, rateio entre culturas.

**Área cultivada do Ciclo**:
Área total de atividade do Ciclo, em hectares, explicada por suas parcelas territoriais quando há Talhões. Ciclos sucessivos podem reutilizar a mesma área física.
_Evitar_: Área total da Fazenda, soma indiscriminada de áreas de Ciclos.

**Parcela territorial do Ciclo**:
Parte da área cultivada situada em um Talhão participante. As parcelas explicam a área total do Ciclo sem constituir uma segunda área concorrente.
_Evitar_: Novo Talhão, novo Ciclo, rateio automático.

**Recorte de cálculo**:
Escopo territorial com área e contexto próprios usado para avaliar dados consolidados ou distribuídos de um Ciclo. A produção acompanha o recorte quando existe uma base territorial de produção compatível.
_Evitar_: Talhão como sinônimo em todos os modos, produção consolidada rateada por suposição.

**Origem territorial do dado**:
Escolha entre informar um dado consolidado no Ciclo ou distribuí-lo pelos Talhões participantes. Um mesmo dado tem uma única origem corrente, embora dados diferentes possam usar origens distintas.
_Evitar_: Total manual concorrente com parcelas, distribuição automática de quantidade consolidada.

**Consolidação territorial**:
Resumo dos dados distribuídos conforme sua natureza: quantidades, valores por área, composições e categorias preservam suas regras próprias. Não cria uma segunda fonte de preenchimento.
_Evitar_: Soma de doses por hectare, média de categorias, média simples de qualquer campo.

**Produção colhida**:
Quantidade total produzida no Ciclo, informada em massa, como quilogramas ou toneladas. Quando distribuída, resulta das parcelas de produção informadas nos Talhões.
_Evitar_: Produtividade, kg/ha como produção total, zero como substituto de produção ausente.

**Produtividade**:
Relação entre a produção e a área correspondente, expressa, por exemplo, em kg/ha ou t/ha. Não substitui a produção total solicitada no perfil do Ciclo.
_Evitar_: Produção colhida, quantidade total.

**Intervalo civil inclusivo**:
Período agrícola definido por data inicial e final, incluindo ambos os dias. O período do Ciclo deve estar inteiramente contido no período avaliado pela Revisão.
_Evitar_: Data final exclusiva, corte automático de parte do Ciclo.

**Ocupação simultânea da área**:
Relação entre Ciclos com datas sobrepostas, que identifica cultivo consorciado na mesma área ou cultivo em áreas separadas. A sobreposição de datas, por si só, não determina essa relação.
_Evitar_: Consórcio presumido, conflito automático de datas, soma de áreas sucessivas como simultâneas.

## Preenchimento agrícola

**Documento agrícola do Ciclo**:
Conjunto versionado dos dados produtivos, etapas, entradas e informações ambientais de um Ciclo, preservado mesmo durante preenchimento incompleto. É a origem dos dados agrícolas utilizados nos cálculos.
_Evitar_: Resultado, Snapshot de cálculo, formulário de um único motor.

**Rascunho do Ciclo**:
Estado editável que preserva dados incompletos ou inconsistentes e suas pendências durante o preenchimento. Seu salvamento não representa execução de cálculos.
_Evitar_: Ciclo inválido descartável, cálculo automático ao salvar.

**Confirmação do Rascunho do Ciclo**:
Condição em que o salvamento dos dados atualmente apresentados no Rascunho está confirmado, permitindo interpretar seus resumos, produção consolidada e pendências como correspondentes ao preenchimento corrente. Não comprova validade agrícola, Conclusão do Ciclo nem atualidade dos resultados ambientais.
_Evitar_: Igualdade com uma versão salva anterior, salvamento ainda sem confirmação, Conclusão do Ciclo.

**Etapa agrícola**:
Categoria de manejo que organiza entradas de um Ciclo, como correção do solo, plantio, fertilização ou colheita. Não constitui um Ciclo separado nem uma etapa global de todos os Inventários.
_Evitar_: Motor ambiental, formulário obrigatório vazio.

**Entrada agrícola**:
Registro de um produto ou insumo utilizado em uma Etapa agrícola, com sua quantidade e demais informações pertinentes. Entradas semelhantes continuam sendo registros próprios de cada aplicação e escopo.
_Evitar_: Produto de catálogo como sinônimo da aplicação, resultado ambiental.

**Aplicação agrícola**:
Uso informado de um insumo no Ciclo ou em um recorte territorial, incluindo dose ou quantidade, unidade e composição quando exigida. Uma mesma aplicação pode fornecer dados para vários cálculos ambientais.
_Evitar_: Emissão, quantidade de nutriente sem base declarada.

**Medida agrícola**:
Valor associado à unidade e à base exigidas pelo dado, como massa total, dose por hectare ou taxa anual. Citação bibliográfica não é condição de suficiência da medida.
_Evitar_: Número sem unidade, unidade inferida pela magnitude, ausência transformada em zero.

**Fonte do dado**:
Citação ou referência textual associada a um valor, composição ou parâmetro. Fontes anteriores permanecem no histórico, sem solicitação de novas citações no preenchimento.
_Evitar_: Citação obrigatória, origem territorial como referência bibliográfica.

**Origem do dado**:
Proveniência que identifica uma informação manual, uma referência congelada ou um padrão metodológico, com seu escopo e autoria quando pertinentes. Não depende de uma citação bibliográfica digitada.
_Evitar_: Bibliografia inventada, origem territorial como única proveniência.

**Pendência de preenchimento**:
Dado ausente ou inconsistente que precisa de conferência no Documento agrícola. A ausência dessas pendências não comprova suficiência para todos os cálculos nem atualidade dos resultados.
_Evitar_: Erro de motor, resultado desatualizado, garantia de finalização.

**Não ocorreu**:
Declaração explícita de que uma atividade ou ocorrência não aconteceu no escopo informado. Não pode ser deduzida de um campo vazio.
_Evitar_: Não aplicável, informação ausente, zero digitado como declaração implícita.

**Contribuição ambiental do Ciclo**:
Conteúdo ambiental efetivo, calculável ou declarado, que acompanha os dados de identificação e produção na conclusão do Ciclo. Uma declaração válida pode satisfazer esse requisito sem gerar resultado numérico.
_Evitar_: Etapa vazia, produção isolada, Contribuição de resultado como sinônimo obrigatório.

## Contexto e referências

**Município**:
Localização da Fazenda escolhida por nome e UF, identificada pelo código IBGE. Sua mesorregião determina a referência dos fatores regionais.
_Evitar_: Nome livre, mesorregião como escolha do usuário, município deduzido de um cadastro regional antigo.

**Região fatorial**:
Referência técnica dos fatores ambientais, derivada da mesorregião do Município da Fazenda. Cadastros anteriores podem conservar referências de país, unidade federativa ou mesorregião.
_Evitar_: Localização livre, endereço, nome sem nível territorial.

**Contexto cadastral congelado**:
Retrato dos dados da Fazenda e dos Talhões selecionados mantido pela Revisão. Alterações posteriores nos cadastros não reescrevem esse retrato.
_Evitar_: Cadastro atual usado retroativamente, histórico mutável.

**Contexto ambiental da Revisão**:
Conjunto de referências regionais, fatores e ajustes ambientais que sustenta a avaliação daquele período. Ajustes selecionados em blocos ativos podem prevalecer conforme as regras de cada parâmetro e de seu escopo territorial.
_Evitar_: Parâmetros regionais redigitados em cada Ciclo, substituição silenciosa de fonte.

**Contexto de solo do Talhão**:
Informações específicas do solo associadas ao Talhão no contexto da Revisão, como pH, argila e carbono orgânico. Ajustes ativos são pertinentes aos dados distribuídos naquele Talhão; desativados, herdam o contexto acima e não impõem valores aos dados consolidados do Ciclo.
_Evitar_: Clima do Talhão, ajuste territorial aplicado a todo o Ciclo por suposição.

**Fator automático**:
Valor regional, metodológico ou de catálogo da cultura adotado quando sua referência válida é aplicável e nenhum ajuste ativo prevalece. Conserva a referência congelada da avaliação e a regra própria de cada parâmetro.
_Evitar_: Default inventado, referência atualizada silenciosamente, zero por ausência.

**Fatores personalizados**:
Ajustes locais permitidos de um bloco ambiental, cujo uso depende da ativação do bloco e da seleção de cada parâmetro. Parâmetros não selecionados conservam as referências aplicáveis ou a necessidade de um dado sem referência.
_Evitar_: Modo global do Inventário, edição de qualquer constante metodológica.

**Seleção de ajustes**:
Escolha dos parâmetros personalizados de um bloco, preservada mesmo quando ele está desativado. Um parâmetro selecionado em bloco ativo permanece pendente se seu valor estiver vazio ou inválido.
_Evitar_: Seleção visual de seção, todos os fatores obrigatoriamente personalizados.

**Valor guardado**:
Medida e unidade de um ajuste preservadas para retomada, inclusive quando seu uso está desativado. Sua existência não autoriza consumo nem supre um dado necessário sem referência.
_Evitar_: Ajuste efetivo por mera existência, valor apagado ao desativar.

**Fator efetivo**:
Valor, unidade, origem e escopo que prevalecem para um cálculo conforme a referência, a seleção e a herança aplicáveis. Sua disponibilidade ou pendência é a mesma para orientação, resumo, execução e atualidade.
_Evitar_: Backup inativo consumido, valor escolhido apenas pela apresentação.

**Dado necessário sem referência**:
Informação agrícola exigida quando não existe referência válida que a resolva. Permanece acessível com a personalização desativada, sem ser substituída por valor guardado inativo ou zero presumido.
_Evitar_: Personalização obrigatória de padrão inexistente, lacuna escondida.

**Voltar ao automático**:
Escolha de remover a precedência de um ajuste específico, preservando sua medida guardada e os demais ajustes do bloco. A falta de referência válida continua sendo uma necessidade explícita de preenchimento.
_Evitar_: Apagar número ativo, desligar todos os fatores, garantia de referência disponível.

**Condição climática**:
Classificação climática confirmada para os cálculos que dependem dela. Não equivale à ecozona predominante nem pode ser deduzida dela sem uma regra metodológica definida.
_Evitar_: Ecozona como sinônimo, condição climática implícita.

**Catálogo técnico**:
Conjunto de referências reconhecidas, como culturas, fertilizantes, regiões ou fatores, com identidade e versão. Um nome livre informado pelo usuário não se torna automaticamente um item catalogado.
_Evitar_: Lista de rótulos sem referência, catálogo fictício de resíduos.

**Atualização explícita do contexto**:
Adoção deliberada de cadastros, referências ou fatores disponíveis em uma Revisão ainda editável. Preserva o histórico e pode tornar desatualizados os resultados que dependem dos dados alterados.
_Evitar_: Atualização automática do histórico, recálculo silencioso.

## Famílias ambientais

**Família de nitrogênio**:
Conjunto dos cálculos de Amônia, Lixiviação de nitrato, Dióxido de nitrogênio e Óxido nitroso associados aos dados agrícolas do Ciclo. Amônia fornece dados ao NO₂ e, junto do nitrato técnico, ao N₂O; a Lixiviação de nitrato independe de Amônia, e os fluxos da Queima de biomassa permanecem distintos.
_Evitar_: Cadeia linear Amônia → nitrato → NO₂ → N₂O, total único de nitrogênio, inclusão indistinta dos fluxos nitrogenados da queima.

**Amônia (NH₃)**:
Emissão de amônia associada às aplicações agrícolas abrangidas pelo modelo, incluindo fertilizantes minerais, esterco e vinhaça. A massa de NH₃ e a massa de nitrogênio contida nela são grandezas distintas.
_Evitar_: NH₃-N como massa de NH₃, total somado novamente aos próprios componentes.

**Lixiviação de nitrato (NO₃⁻)**:
Estimativa de nitrato lixiviado segundo as entradas e a base temporal do modelo. O resultado distingue a contribuição destinada ao ICV e o total técnico consumido por outros cálculos.
_Evitar_: Um único total de nitrato para qualquer finalidade.

**Nitrato técnico**:
Total de nitrato utilizado como dependência do cálculo de N₂O, incluindo as parcelas previstas pelo modelo. Não substitui a contribuição direta de nitrato do ICV.
_Evitar_: Nitrato LCI, fluxo direto somado ao total técnico.

**Dióxido de nitrogênio (NO₂)**:
Espécie de emissão atmosférica calculada a partir das aplicações de nitrogênio e dos componentes atuais de Amônia. Não é um nome alternativo para todo fluxo de óxidos de nitrogênio da queima.
_Evitar_: NOx de biomassa renomeado como NO₂.

**Óxido nitroso (N₂O)**:
Emissão que reúne parcelas diretas e indiretas de nitrogênio conforme a adaptação metodológica adotada pelo AgriCycle. A parcela indireta utiliza Amônia e nitrato técnico; nitrogênio aplicado e nitrogênio volatilizado permanecem distintos.
_Evitar_: NO₂, NOx, aplicação integral de um único método sem as adaptações documentadas.

**Queima de biomassa**:
Ocorrência agrícola caracterizada pela biomassa e pela área queimada, da qual derivam emissões por espécie. Seus fluxos mantêm identidade própria, inclusive NOx de biomassa e N₂O da queima.
_Evitar_: Combustível de operação agrícola, NOx indistintamente tratado como NO₂.

**Remoção de carbono pela produção**:
Estimativa associada à produção e às suas frações de matéria seca e carbono. É expressa como quantidade positiva com direção de remoção do ar.
_Evitar_: Emissão negativa, crédito de carbono, saldo líquido de carbono.

**CO₂ fóssil de insumos**:
Emissão atribuída aos corretivos e fertilizantes abrangidos pelo cálculo, a partir das quantidades agrícolas informadas. É distinta das emissões de combustíveis das Operações agrícolas.
_Evitar_: Todo CO₂ do Inventário, soma automática com Operações agrícolas.

**Mudança de uso da terra (LUC/BRLUC)**:
Resultado associado a uma taxa externa anual de mudança de uso da terra, sem referência automática ou citação obrigatória. O Ciclo pede apenas a taxa em t CO₂/ha/ano. Zero é válido e o campo vazio mantém o cálculo pendente.
_Evitar_: Taxa inventada pelo sistema, rateio automático pelos dias do Ciclo.

**Erosão**:
Perda de solo considerada nos cálculos ambientais, resolvida por medição ativa, inclusive zero, ou estimativa pelos fatores efetivos. Referências regionais e metodológicas válidas são automáticas, sem confirmação adicional, e ausência de referência não equivale a perda zero.
_Evitar_: Erosão zero por falta de informação, medição inventada, confirmação regional obrigatória.

**Fósforo para água superficial**:
Estimativa anual do fósforo transportado pelo solo erodido até a água superficial, considerando teor de fósforo do solo, enriquecimento e fração que chega ao rio.
_Evitar_: Dose de fertilizante como emissão direta, perda para qualquer compartimento aquático.

**Metais pesados**:
Resultados por elemento e compartimento derivados das entradas e saídas contempladas pelo modelo de metais. Preservam a base anual e a origem de suas concentrações e demais parâmetros.
_Evitar_: Metal único genérico, soma entre elementos diferentes.

**PestLCI**:
Referência de avaliação do destino ambiental de pesticidas utilizada com resultados externos declarados e sua proveniência. Distingue ingrediente ativo, distribuição inicial e emissões secundárias por compartimento.
_Evitar_: Dose de produto comercial como massa de ingrediente ativo, execução externa automática presumida.

**Operação agrícola**:
Atividade mecanizada ou consumo de combustível registrado para o Ciclo, com a base necessária para estimar suas emissões. Não é sinônimo de Etapa agrícola nem de aplicação de fertilizante.
_Evitar_: Toda atividade de manejo como consumo de combustível.

**Resíduo sólido declarado**:
Registro de resíduo com nome livre, quantidade, natureza e destino explícitos. Declarações com nomes iguais mantêm identidades próprias e não comprovam equivalência entre os resíduos.
_Evitar_: Tipo técnico catalogado, motor de resíduos, nome livre como identidade de agrupamento.

**Natureza do resíduo sólido**:
Classificação entre resíduo aplicado ao solo e resíduo gerado para destino. Essa distinção determina a possibilidade de projeção ambiental no contrato vigente, sem ser inferida do texto do destino.
_Evitar_: Reciclagem interpretada como emissão ao solo, natureza deduzida da observação.

## Cálculo e histórico

**Motor de cálculo**:
Modelo ambiental identificado e versionado que transforma entradas agrícolas e referências em resultados e detalhamento técnico. Sua existência não significa que seja aplicável a todo Ciclo.
_Evitar_: Etapa agrícola, declaração ambiental, tela de preenchimento.

**Aplicabilidade do cálculo**:
Relação entre um modelo e as atividades ou condições presentes no Ciclo. Dado faltante não comprova que o cálculo seja não aplicável.
_Evitar_: Suficiência dos dados, sucesso do cálculo.

**Suficiência dos dados**:
Condição das entradas necessárias para um cálculo aplicável, avaliada separadamente do estado de seu resultado. Dados suficientes permitem a tentativa, sem garantir sucesso matemático.
_Evitar_: Resultado atual, formulário sem pendências como prova universal.

**Cálculos deste Ciclo**:
Orientação sobre requisitos, dependências e situação dos resultados a partir dos dados agrícolas salvos. A consulta não executa motores e informa quando a orientação detalhada não está disponível.
_Evitar_: Recálculo, prévia de valores calculados automaticamente.

**Conclusão do Ciclo**:
Encerramento explícito do preenchimento após a conferência dos requisitos agrícolas, territoriais e de contribuição ambiental. Inclui a avaliação dos cálculos aplicáveis, sem equivaler à finalização do Inventário ou ao sucesso de todos os motores.
_Evitar_: Autosave, aprovação administrativa, resultado oficial.

**Lote de cálculo**:
Registro de uma conclusão ou de um recálculo, reunindo as avaliações dos cálculos e as referências aos resultados utilizados. Pode reunir novas tentativas e resultados anteriores ainda compatíveis.
_Evitar_: Safra, Talhão, lote físico de produção.

**Avaliação de aplicabilidade**:
Registro da decisão sobre um motor no escopo de um Lote, com a situação de aplicabilidade, execução ou bloqueio e seu motivo. Pode existir sem uma tentativa de cálculo.
_Evitar_: Snapshot obrigatório, resultado numérico obrigatório.

**Tentativa de motor**:
Execução efetiva de um cálculo, com sucesso ou erro registrado. Reutilização de resultado e bloqueio por dependência não constituem novas tentativas.
_Evitar_: Nova execução presumida em toda consulta ou em todo Lote.

**Snapshot de cálculo**:
Registro imutável de uma tentativa, com entradas, contexto, referências, versão do cálculo e resultado ou erro. Sustenta a rastreabilidade sem se tornar automaticamente um resultado atual.
_Evitar_: Documento agrícola editável, apenas o último sucesso, declaração ambiental.

**Resultado atual do motor**:
Resultado bem-sucedido compatível com os dados efetivamente consumidos, referências, versões e dependências exigidos para o Ciclo no contexto avaliado. Citações descritivas e valores guardados inativos não alteram essa compatibilidade.
_Evitar_: Último sucesso conhecido, dado suficiente, resultado antigo selecionado por conveniência.

**Último sucesso conhecido**:
Resultado bem-sucedido mais recente preservado no histórico, mesmo que uma tentativa posterior tenha falhado ou os dados tenham mudado. Pode ser consultado sem participar dos totais atuais.
_Evitar_: Resultado atual garantido, substituto de uma falha recente.

**Situação do cálculo**:
Condição que distingue cálculo pendente, atual, desatualizado, com erro ou não aplicável. É independente do estado de preenchimento do Ciclo.
_Evitar_: Estado do Ciclo, prontidão de publicação.

**Recálculo do Ciclo**:
Nova avaliação dos cálculos afetados e de seus dependentes em um Ciclo concluído de Revisão editável. Preserva as tentativas anteriores e pode reutilizar resultados independentes ainda atuais.
_Evitar_: Reabertura, reescrita de Snapshot, recálculo de Revisão oficial.

**Reabertura do Ciclo**:
Retorno explícito de um Ciclo concluído ao rascunho para correção. Seus resultados deixam de compor os totais correntes enquanto o histórico permanece preservado.
_Evitar_: Edição silenciosa, apagamento dos cálculos anteriores.

**Descarte do Ciclo**:
Retirada recuperável de um Ciclo em rascunho do trabalho corrente e da finalização. Preserva seu conteúdo e histórico.
_Evitar_: Exclusão física, arquivamento do Inventário, descarte direto de Ciclo concluído.

## Resultados e consolidação

**Declaração ambiental**:
Dado ambiental informado diretamente, com identidade e proveniência próprias, sem execução de motor. Pode originar contribuição numérica ou permanecer como declaração sem projeção ambiental.
_Evitar_: Cálculo fictício, Snapshot de motor, emissão presumida.

**Declaração sem projeção ambiental**:
Declaração válida que não corresponde a um fluxo ambiental numérico no contrato vigente, como resíduo gerado para destino. Permanece visível e pode sustentar a conclusão do Ciclo, mas não equivale a zero nem satisfaz a contribuição numérica mínima da Revisão.
_Evitar_: Dado ausente, erro de cálculo, declaração automaticamente bloqueante.

**Contribuição de resultado**:
Representação de um fluxo calculado ou declarado, com identidade ambiental, quantidade, unidade, base temporal, direção e proveniência. É a unidade de interpretação e consolidação dos resultados ambientais.
_Evitar_: Qualquer número do detalhamento técnico, soma direta de saídas heterogêneas.

**Contribuição canônica**:
Contribuição identificada como representativa do fluxo ambiental nos totais do escopo correspondente. Seus componentes de diagnóstico não são acrescentados novamente ao total.
_Evitar_: Total mais suas parcelas, qualquer saída numérica como fluxo adicional.

**Diagnóstico de cálculo**:
Parcela, composição ou informação que explica um resultado e permite conferi-lo. Não constitui, por esse motivo, uma contribuição adicional aos totais.
_Evitar_: Fluxo independente, emissão adicional, resultado oficial autônomo.

**Mapeamento da contribuição**:
Classificação que relaciona um resultado à sua identidade ambiental e indica se essa interpretação está validada, provisória ou ausente. Valores provisórios ou sem mapeamento não se confundem com totais validados.
_Evitar_: Validação apenas porque existe um número, ausência convertida em zero.

**Compartimento ambiental**:
Meio associado ao fluxo, como ar, água ou solo, com o subcompartimento quando pertinente. Não é deduzido livremente de um nome de produto ou de um destino de resíduo.
_Evitar_: Destino comercial ou de tratamento como compartimento automático.

**Base temporal da contribuição**:
Período efetivamente representado pelo resultado, como evento, Ciclo ou ano. Uma quantidade anual não passa a representar apenas os dias do Ciclo por rateio implícito.
_Evitar_: Soma entre períodos incompatíveis, taxa anual sem indicação de período.

**Referência de normalização**:
Área de atividade, produção real e produto de referência que permitem expressar um resultado absoluto por hectare ou por unidade de produto. Indicadores consolidados dependem de numeradores e denominadores compatíveis.
_Evitar_: Média simples das razões, área física única para todos os Ciclos sucessivos.

**Zero ambiental calculado**:
Resultado numérico válido de magnitude zero, obtido em uma execução aplicável e completa. Conta como contribuição numérica quando atual e elegível.
_Evitar_: Campo vazio, não ocorreu, não aplicável, declaração sem projeção.

**Prévia dos resultados**:
Visão parcial da Revisão em trabalho que apresenta contribuições elegíveis, declarações e pendências, distinguindo valores atuais, históricos e provisórios. Não representa o resultado oficial do Inventário.
_Evitar_: Relatório final, soma de qualquer sucesso histórico.

**Resultado consolidado**:
Agregação de contribuições compatíveis quanto à identidade do fluxo, substância, território, compartimento, direção, unidade e base temporal. Não é uma soma universal de todas as emissões ou um saldo genérico de carbono.
_Evitar_: Total de CO₂e sem caracterização, emissão menos remoção por simples soma.

**Contribuição numérica mínima**:
Existência de pelo menos uma contribuição numérica canônica, atual e validada na Revisão para sua finalização. Um zero legitimamente calculado pode atender ao requisito; apenas declarações sem projeção não o atendem.
_Evitar_: Qualquer declaração como número, quantidade necessariamente maior que zero.

## Finalização, entrega e legado

**Prontidão da Revisão**:
Condição derivada dos Ciclos, cálculos, contribuições e bloqueios que determina se a Revisão pode ser finalizada. Pendências de preparação de entrega são apresentadas separadamente.
_Evitar_: Formulário preenchido, todos os Ciclos concluídos como condição única.

**Finalização do Inventário**:
Oficialização de uma Revisão pronta, preservando seus resultados e contexto. Não executa novamente os motores nem significa que arquivos de entrega tenham sido gerados.
_Evitar_: Conclusão de Ciclo, download, aprovação de um segundo usuário.

**Revisão oficial**:
Revisão finalizada mais recente que representa oficialmente o Inventário. Continua distinta de um novo rascunho de correção até que esse rascunho seja finalizado.
_Evitar_: Rascunho apresentado como oficial, resultado provisório.

**Revisão corretiva**:
Novo rascunho derivado da Revisão oficial mais recente, com os dados agrícolas para conferência e novos Ciclos de origem rastreável. Não herda os resultados anteriores como resultados atuais nem altera a Revisão de origem.
_Evitar_: Edição retroativa, ramificação de qualquer versão histórica, cópia de resultado como cálculo novo.

**Resultado oficial**:
Registro preservado dos resultados da Revisão oficial no momento de sua finalização. Uma correção posterior não reconstrói nem sobrescreve a finalização anterior.
_Evitar_: Prévia, resultado refeito com referências atuais ao consultar o histórico.

**Preparação de entrega**:
Registro dos metadados do conjunto de dados e do fluxo de referência para uma entrega. Sua completude é distinta da prontidão dos resultados e da geração de arquivos. A avaliação de qualidade das contribuições está adiada para depois do MVP (#67); seus registros históricos são preservados.
_Evitar_: Exportação concluída, certificação automática de qualidade.

**Inventário de ciclo de vida (ICV / LCI)**:
Conjunto de dados de entradas e saídas ambientais associado a um escopo de avaliação; LCI é a sigla em inglês. No AgriCycle, o conteúdo de ICV não se confunde com a identidade organizacional denominada Inventário nem com uma avaliação de impactos em CO₂ equivalente.
_Evitar_: Inventário cadastral como sinônimo completo, total de impactos, formato de arquivo universal.

**Cálculos anteriores**:
Percurso de consulta e cálculo avulso herdado do P0.3, separado do trabalho organizado em Revisões e Ciclos. Suas execuções não criam Ciclos nem compõem automaticamente a prévia ou o resultado oficial de um Inventário.
_Evitar_: Histórico de Ciclos como sinônimo, nova execução avulsa incorporada ao Inventário.

**Cadastro de emissão**:
Registro de entradas e resultados de um cálculo individual do percurso avulso. Não representa o Documento agrícola compartilhado nem a conclusão de um Ciclo produtivo.
_Evitar_: Ciclo, Inventário, Lote de cálculo do novo percurso.
