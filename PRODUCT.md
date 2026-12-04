# Product

<!-- impeccable:product-schema 1 -->

AgriCycle — contexto de produto para decisões de interface. Regras de preenchimento reconferidas por leitura da documentação e do código integrado de #54–#65 em 13 de outubro de 2026; a verificação transversal pertence à entrega #66. O usuário confirmou o computador como ambiente principal de trabalho. Este registro orienta o Impeccable; regras detalhadas, fórmulas e evidências continuam nas fontes indicadas abaixo.

## Platform

web

## Users

O **Assistente técnico (AT)** é o operador principal. Usa o computador para organizar e revisar dados agrícolas coletados, manter as Fazendas sob sua responsabilidade e preparar seus Inventários. O preenchimento pode ocorrer em várias sessões, com dados ainda incompletos e necessidade de conferir unidades, referências disponíveis e pendências reais.

Cada Projeto tem um único Assistente técnico responsável, com acesso de edição a todas as Fazendas desse Projeto. Essa responsabilidade não é transferível no contrato atual. A desativação da conta preserva o trabalho e bloqueia a edição.

O **Administrador** gerencia contas e consulta Projetos, dados agrícolas, resultados e históricos para supervisão. Seu papel não inclui editar dados agrícolas, concluir Ciclos, recalcular ou assumir Projetos de outro responsável.

O **Produtor** é uma identificação textual opcional da Fazenda e pode ser destinatário de futuras entregas. Não constitui um perfil operacional: não possui login, preenchimento, aprovação ou permissões próprias.

## Product Purpose

Organizar dados de produção agrícola e transformá-los em resultados ambientais rastreáveis, a partir dos métodos e referências técnicas implementados no sistema.

O Assistente informa cultura, período, área, produção, aplicações e contexto agrícola em linguagem do seu trabalho. O sistema normaliza unidades, verifica os requisitos aplicáveis, executa os cálculos solicitados pelo fluxo e preserva a origem dos dados e dos resultados.

Sucesso significa conseguir retomar o preenchimento, compreender o que foi salvo e o que ainda falta, identificar quais resultados podem ser utilizados e consultar o histórico que sustenta uma avaliação. Uma tela preenchida ou um Ciclo concluído, isoladamente, não prova que todos os resultados estão válidos nem que o Inventário pode ser finalizado.

## Positioning

O mecanismo central é o **Documento agrícola do Ciclo**: entradas agrícolas compartilhadas alimentam os cálculos aplicáveis, com contexto territorial, unidades e proveniência explícitos. O operador trabalha com sua produção e seus insumos, sem precisar reproduzir a organização de abas e células da planilha técnica.

A rastreabilidade liga dados informados, conversões, referências, versões de cálculo e resultados preservados. Esse mecanismo descreve o produto implementado; não constitui alegação de exclusividade, certificação ou superioridade comercial.

## Operating Context

O uso principal confirmado é em **computador, para organizar e revisar dados coletados**. A interface web também possui adaptações para telas menores; isso não estabelece o celular em campo como experiência principal nem comprova funcionamento offline. Persistência e cálculo dependem da comunicação com o backend.

O percurso começa em **Meus projetos**, passa pelo Projeto e pela Fazenda e chega ao Inventário e à sua Revisão. O Assistente prepara período, modo territorial e contexto, cria Ciclos e preenche progressivamente os dados. Cada Ciclo reúne quatro partes: **Perfil produtivo**, **Insumos agrícolas**, **Parâmetros ambientais** e **Revisão e conclusão**.

O rascunho salva automaticamente os dados, inclusive incompletos ou inconsistentes, e preserva o ponto de retomada. O usuário precisa distinguir salvamento em andamento, confirmação do servidor, pendências e falhas de comunicação. Conflitos entre edições exigem reconciliação explícita.

**Concluir Ciclo** é uma ação explícita que valida o documento e tenta executar os cálculos aplicáveis. O operador consulta resultados e pendências na prévia da Revisão. **Finalizar Inventário** confere a prontidão da Revisão e preserva seu resultado oficial; uma correção posterior cria outra Revisão e conserva a anterior.

Informações técnicas podem vir de catálogos congelados, referências metodológicas ou entradas manuais sem citação bibliográfica. Referências automáticas e fontes textuais antigas permanecem consultáveis em detalhe secundário; a origem manual, o escopo e a autoria seguem os registros existentes. Origem territorial, classificação de CO₂ fóssil, modelo, unidade, base e período continuam escolhas reais quando exigidos. Células e fórmulas da planilha pertencem à pesquisa e à rastreabilidade técnica; não devem se tornar instruções comuns de preenchimento para o usuário final.

Referências válidas são automáticas, inclusive as de erosão, sem confirmação regional adicional. **Usar fatores personalizados** controla cada bloco e escopo; ativar sem selecionar ajustes mantém as referências. Desligar guarda números, unidades e seleção; reativar recupera esse estado. Ajuste ativo vazio permanece pendente até o preenchimento ou **Voltar ao valor default** no campo. Dados necessários sem referência ficam acessíveis mesmo com o bloco desligado e não são supridos por backups inativos. Zero mantém a regra específica de cada campo.

A condição climática é fixa como **Quente** em novos cadastros e cálculos, sem opção de escolha, conforme decisão do usuário em 01/12/2026. Resultados históricos emitidos permanecem preservados. A criação e a abertura do Inventário mostram primeiro a Visão geral e seus Talhões; a retomada de um Ciclo conserva sua posição de preenchimento.

## Capabilities and Constraints

### Termos e limites do domínio

| Termo | Significado a preservar |
| --- | --- |
| Projeto | Pasta organizacional de Fazendas de um Assistente técnico. Não consolida dados agrícolas entre Fazendas. |
| Fazenda | Unidade agrícola autônoma, com áreas e Município escolhido por UF e nome. A mesorregião correspondente fornece os fatores ambientais. Seus Inventários permanecem isolados dos de outras Fazendas. |
| Inventário | Identidade estável de uma avaliação de uma única Fazenda. Avaliações com períodos sobrepostos podem coexistir independentemente. |
| Revisão | Versão do Inventário que conserva o contexto cadastral, os catálogos e as referências utilizados. O rascunho ativo e o resultado oficial são distintos. |
| Ciclo produtivo | Unidade de produção de uma cultura em um período contido no Inventário. Pertence à Revisão e pode ocupar vários Talhões. Outra cultura exige outro Ciclo. |
| Talhão | Recorte territorial da Fazenda. Não é o dono do Ciclo nem armazena sua cultura e produção. O cadastro atual não possui geometria. |
| Etapa e entrada agrícola | Organização do manejo e registro dos produtos, operações e quantidades do Ciclo. Preservam identidade e podem estar incompletos no rascunho. |
| Snapshot | Registro preservado de uma execução e de seu contexto. Um resultado histórico não é automaticamente um resultado atual. |

### Funcionalidades presentes

- Cadastro, organização, arquivamento e restauração de Projetos, Fazendas e Inventários, conforme as permissões do responsável; cadastro de Talhões e preparação de Inventários.
- Preenchimento com ou sem Talhões. No modo territorial, a área do Ciclo é explicada por parcelas; produção e aplicações podem ter origem consolidada ou distribuída, sem duas fontes concorrentes para o mesmo dado.
- Cultura, período, área e produção na mesma ficha do Perfil produtivo; inclusão progressiva de etapas, entradas, queima e parâmetros. O fluxo implementado segue a alternativa Flow A aprovada; protótipos são referências, não evidência de persistência ou cálculo.
- Conclusão, consulta, reabertura e recálculo de Ciclos conforme seu estado e o da Revisão; prévias, resultados oficiais, Revisões corretivas e histórico preservado.
- Cálculos de Amônia, lixiviação de nitrato, NO₂, N₂O, queima de biomassa, remoção de carbono pela produção, CO₂ fóssil, mudança de uso da terra, fósforo na água e metais pesados, conforme aplicabilidade, dados e limites de cada motor.
- PestLCI com resultados externos informados manualmente e sua proveniência.
- Operações e combustíveis e Resíduos sólidos estão congelados por decisão de produto. Seus campos, requisitos, execuções e contribuições ficam fora do percurso e da prévia atuais, inclusive quando existem dados antigos. Os documentos, lotes e resultados históricos são preservados para consulta.
- Consulta opcional **Cálculos deste Ciclo**, baseada no documento salvo, com orientação das famílias de nitrogênio, carbono, queima, fósforo/metais e PestLCI. Documento legado e histórico preservado continuam identificados conforme sua cobertura. Consultar requisitos não executa motores.
- **Projetos cadastrados**, rótulo solicitado para a navegação de Cálculos anteriores, preserva o percurso P0.3 e seus resultados. Novas execuções avulsas admitidas nesse percurso não criam Ciclos, não entram na prévia do Inventário e não geram resultado oficial.

### Restrições que futuras interfaces devem respeitar

- Ausência de informação, zero numérico, “Não ocorreu”, “Não aplicável”, pendência e erro são estados diferentes. Não preencher lacunas com zero nem presumir a não ocorrência de uma operação.
- O autosave preserva o rascunho e não calcula. Aplicabilidade, suficiência dos dados e situação do resultado também são independentes; dados suficientes não garantem sucesso matemático.
- Cada medida conserva unidade, precisão, base territorial e base temporal. Produção total do Ciclo não é sinônimo de produtividade por hectare. Conversões e normalizações devem seguir o contrato do campo.
- Dados consolidados não são rateados automaticamente entre culturas, Ciclos ou Talhões. Sobreposição de datas exige tratar a ocupação simultânea da área conforme o domínio, sem presumir consórcio.
- Falhas de um cálculo não apagam sucessos independentes. Resultados pendentes, desatualizados, provisórios ou diagnósticos precisam permanecer distinguíveis dos valores canônicos atuais que entram nos totais.
- Documentos concluídos, resultados oficiais e snapshots históricos não são reescritos por novas referências ou por edições cadastrais. Cópia/correção conserva referências e catálogos do retrato original e os ajustes ativos/inativos, sem resultados copiados como atuais; adotar contexto novo continua uma ação explícita.
- Diagnóstico, resumo, cálculo e atualidade consideram a mesma resolução efetiva. Citações descritivas, ajuda e ajustes guardados inativos não invalidam resultados; mudanças efetivamente consumidas alcançam os consumidores e dependentes correspondentes, preservando versões obrigatórias e recálculo mínimo.
- O Centro de exportações gera PDF/A-2b e pacote Agricycle ICV v1 com CSVs dos mesmos dados congelados da Revisão oficial atual, com referências de produção obtidas automaticamente dos Ciclos e autorização. Os formulários de metadados e fluxo de referência foram retirados por decisão de produto em 08/11/2026: não há preparação manual exigida para exportar; dados históricos permanecem preservados e culturas distintas conservam referências separadas. A avaliação de qualidade/Pedigree foi adiada para depois do MVP (#67): não aparece no PDF nem é exigida para finalizar ou exportar; registros históricos são preservados. Entregas históricas conservam seus downloads estáveis. Oferece cultura/Ciclo e módulos; Talhão exige Ciclo exclusivo daquele Talhão, sem rateio. Operações e Resíduos sólidos permanecem congelados.
- O sistema não oferece um saldo universal de carbono ou um total genérico de CO₂e pela soma de seus resultados. Compatibilidade de fluxo, unidade, direção, escopo e tempo precisa ser respeitada.
- Não há neste registro confirmação de lançamento comercial, preços, clientes, integração automática com instrumentos de coleta, operação offline ou aplicativos nativos. Esses pontos permanecem abertos e não devem ser convertidos em promessas de interface.

## Brand Commitments

Preservar o nome **AgriCycle/Agricycle**, a marca existente em `agricycle-logo.svg` e a linguagem agrícola em português. Usar os nomes de domínio visíveis, como Assistente técnico, Fazenda, Talhão, Inventário, Revisão e Ciclo produtivo, com consistência.

A comunicação deve ser clara, sóbria e acolhedora: explicar o que aconteceu, o que foi preservado e qual ação é possível. Evitar enums, siglas internas, células de planilha e detalhes de implementação nas instruções cotidianas. Fontes, unidades e limitações devem estar disponíveis quando ajudam a interpretar os resultados.

O compromisso visual existente está documentado em [DESIGN.md](DESIGN.md). Paleta, tipografia, componentes e composição não são redefinidos neste arquivo.

## Evidence on Hand

- [Contrato persistente](docs/specs/contrato-persistente-issue-14.md) e [responsabilidade do Assistente técnico](docs/adr/0014-assistente-tecnico-edita-todas-as-fazendas-do-projeto.md): atores, entidades, estados e isolamento.
- [Contrato de prévia, consolidação e recálculo](docs/specs/contrato-previa-consolidacao-recalculo-issue-17.md): atualidade, dependências e resultados utilizáveis.
- [Flow A implementado](docs/implementacao/issue-44.md), [finalização e Revisões corretivas](docs/implementacao/issue-37.md) e [Cálculos anteriores](docs/implementacao/issue-45.md): comportamento entregue e seus limites.
- [Orientação de cálculos](docs/specs/orientacao-calculos/README.md) e seus relatos #46–#52: contratos e evidências datadas da assistência ao preenchimento.
- [Spec de simplificação](docs/specs/simplificacao-preenchimento-fatores-personalizados.md), [matriz corrente de fatores](docs/implementacao/matriz-fatores-personalizados.md) e [documentação #66](docs/implementacao/issue-66-documentacao.md): referências automáticas, seleção, uso efetivo e atualização documental. A matriz liga cada família a seus relatos #54–#65 e testes executados.
- [Pesquisa da planilha](docs/pesquisa-planilha/) e [metodologia de rastreamento](docs/pesquisa-planilha/metodologia-rastreamento.md): fontes científicas, células ativas, conversões e divergências. São as referências para investigar regras de cálculo.
- [Interface de trabalho](Frontend/src/MeuTrabalho.tsx), [editor de Ciclos](Frontend/src/Ciclos.tsx), [resultados](Frontend/src/ResultadosCiclo.tsx), [registro de motores](Backend/src/main/java/com/agricycle/p03/trabalho/MotorCiclo.java) e [serviço de Revisões](Backend/src/main/java/com/agricycle/p03/trabalho/RevisoesService.java): implementação corrente a conferir antes de ampliar funcionalidades.
- [Auditoria de Ciclos e correções](docs/auditorias/ciclos-2026-10-01.md), [testes de navegador](Frontend/tests/) e [testes do backend](Backend/src/test/): evidências com escopo e ambiente próprios.

Documentos de implementação são registros datados, e testes com dados sintéticos não são estudos de campo. Distinguir implementação, teste, reprodução de uma planilha e validade metodológica. Não inferir equivalência de todos os cálculos a partir de cenários parciais; não inventar depoimentos, certificações ou resultados ambientais demonstrados.

## Product Principles

1. **Partir do trabalho agrícola:** pedir dados da produção e das aplicações em linguagem compreensível, reutilizando informações já registradas.
2. **Preservar o progresso:** permitir preenchimento gradual, comunicar a confirmação do salvamento e manter continuidade ao retomar, corrigir ou cancelar uma ação.
3. **Mostrar o estado real:** separar preenchimento, cálculo, atualidade e finalização; revelar lacunas e limitações sem prometer resultados ausentes.
4. **Manter responsabilidade e histórico:** respeitar o isolamento por Fazenda, as permissões dos atores e a imutabilidade dos registros oficiais.
5. **Conservar a rastreabilidade:** manter unidade, escopo, método e proveniência legíveis, com referências técnicas e fontes históricas acessíveis para conferência, sem solicitar citações novas.

## Accessibility & Inclusion

Ajuda explicativa fica recolhida em **?** próximo ao campo, grupo ou ação, com nome acessível contextual, clique, toque, teclado, Escape e retorno de foco. Rótulos, unidades, erros, avisos de ação, dados necessários e estado de salvamento permanecem visíveis. Consultar ajuda ou referências não muda a personalização nem executa cálculos; a consulta em somente leitura conserva acesso à ajuda.

O computador é a experiência principal confirmada. Preservar navegação por teclado, foco visível e previsível, nomes acessíveis coerentes com o texto visível, hierarquia de títulos e associação de rótulos, unidades, ajuda e erros aos campos.

Formulários extensos devem oferecer orientação para corrigir o campo ou grupo afetado e proteger remoções de dados. Estado e significado não podem depender somente da cor. As adaptações para telas menores devem conservar ações e leitura; expansores de Ciclos seguem o alvo de conforto de 44 px adotado na correção da auditoria.

A auditoria disponível inclui navegador automatizado, verificações de interação e axe em estados selecionados. Não comprova conformidade WCAG integral, testes com leitores de tela reais ou validação em dispositivos físicos. Necessidades específicas de tecnologias assistivas ainda não foram confirmadas com usuários.
