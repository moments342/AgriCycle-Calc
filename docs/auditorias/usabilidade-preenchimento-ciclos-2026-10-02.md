# Usabilidade do preenchimento de Ciclos

Análise realizada em 2 de outubro de 2026 sobre o código local e a interface do AgriCycle. O principal problema é a carga de decisões durante o preenchimento: o assistente técnico precisa distinguir sozinho dados básicos, ajustes metodológicos, fontes e requisitos de cálculo. Há também três comportamentos concretos que prejudicam a segurança da edição: unidade que volta ao padrão, fonte apagada junto da medida e confirmação implícita de fatores de erosão.

A proposta é manter o percurso de quatro partes e tornar cada uma mais orientada: campos essenciais primeiro, complementos conforme o caso, pendências acionáveis e revisão que antecipe os resultados ainda indisponíveis. A identidade verde, os títulos com serifa e a linguagem agrícola são uma boa base visual.

## Escopo e evidência

- Código local, incluindo alterações preexistentes, baseado no HEAD `12ad6ed41922e3f066fc0d39e6100614a130396b`. A análise não representa apenas o código desse commit.
- Inspeção de Ciclos, aplicações, rascunho, navegação, erosão, operações, queima, metais, consulta de requisitos e revisão dos resultados. Distribuição por Talhões foi lida no código; não foi percorrida nesta rodada no navegador.
- Interface executada com Vite e backend H2 em memória nas portas 15173 e 18081. Conta, Fazenda, Inventário e Ciclo fictícios; nenhum cadastro real foi usado.
- Percurso observado: criação do Ciclo, perfil produtivo, etapa de fertilização, entrada de ureia, parâmetros ambientais, revisão e conclusão. A conclusão foi executada após autorização explícita do usuário.
- No estado observado dos parâmetros: 65 elementos `input` e 13 `select` no formulário, incluindo fontes e confirmações. A página mediu 7.047 px de altura em 1280 × 720 e 11.733 px em 390 × 844. No estado móvel medido, a largura do documento foi 375 px; não houve transbordamento horizontal da página nesse estado.
- O detector Impeccable executado em `Frontend/src/Ciclos.tsx` retornou `[]`. Esse resultado estreito não valida a experiência inteira. Não houve erro no console na consulta final; não foram medidos desempenho, leitores de tela, todos os contrastes ou todos os módulos.
- Datas foram preenchidas pelo controle nativo após a automação por locator não produzir valor; essa limitação da automação não foi classificada como defeito do produto.

[Evidência resumida em JSON](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/docs/auditorias/evidencias-usabilidade-2026-10-02/evidencias.json), [parâmetros no computador](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/docs/auditorias/evidencias-usabilidade-2026-10-02/parametros-desktop.jpg), [parâmetros no celular](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/docs/auditorias/evidencias-usabilidade-2026-10-02/parametros-celular.jpg) e [prévia depois da conclusão](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/docs/auditorias/evidencias-usabilidade-2026-10-02/previa-concluida.jpg).

São 11 achados priorizados: 5 P1, de impacto alto, e 6 P2, de impacto moderado. Não foi identificado bloqueio total P0 no percurso examinado. As prioridades são julgamento de produto apoiado nas evidências, não resultado de pesquisa com usuários. Não se atribui nota global de acessibilidade ou desempenho com essa cobertura.

## Problemas de maior impacto

### P1 Unidade escolhida antes do número é descartada

**Reprodução:** em Parâmetros ambientais, com Profundidade efetiva de raiz vazia, selecionar `cm`. A seleção volta a `m`. A leitura do controle confirmou `value: m` depois da escolha de `cm`.

**Causa:** `CampoContextoMedida` passa a mudança de unidade pelo mesmo tratamento que remove uma medida vazia. Ao não persistir o campo, a renderização reaplica a unidade padrão.

**Impacto:** o usuário precisa descobrir uma ordem de preenchimento artificial. Há risco de digitar um número acreditando que a unidade escolhida continua ativa; não foi demonstrado um resultado incorreto decorrente disso nesta rodada.

**Solução:** preservar a unidade como parte do rascunho mesmo com o valor vazio. Tratar valor, unidade e fonte como partes independentes durante a edição. Manter a pendência enquanto faltar o número.

**Aceitação:** escolher cm antes de digitar; digitar, salvar e retomar; apagar apenas o número. A unidade continua cm em todos os passos, sem converter ausência em zero.

Base: [Ciclos.tsx, CampoContextoMedida](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/Ciclos.tsx:243).

### P1 Corrigir um número pode apagar sua fonte

**Reprodução:** informar profundidade e fonte, depois limpar a profundidade para substituí-la. A fonte também desaparece, sem ação específica sobre ela. O mesmo padrão de remoção de origem aparece no formulário de erosão.

**Impacto:** perda de texto e retrabalho ao corrigir valores. O autosave pode persistir essa remoção. Uma limpeza transitória de campo não comunica a intenção de excluir sua proveniência.

**Solução:** conservar a fonte e a unidade durante a edição, inclusive em rascunhos incompletos. Uma ação explícita de remover o dado pode limpar o conjunto; deve deixar claro o que será removido e permitir recuperação quando viável.

**Aceitação:** selecionar todo o número, apagar e redigitar sem perder a fonte; salvar e retomar um rascunho com fonte e valor ainda ausente; remover o conjunto somente por ação própria.

Base: [Ciclos.tsx](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/Ciclos.tsx:248) e [ErosaoCiclo.tsx](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/ErosaoCiclo.tsx:128).

### P1 Apagar a erosão confirma uma referência sem escolha explícita

**Reprodução:** a seção inicialmente informa fatores regionais ainda não confirmados. Digitar um valor em Solo erodido medido e depois apagá-lo deixa a seção com fatores regionais confirmados, sem acionar Usar fatores regionais. O documento salvo conservou `erosao.consolidada: {}`. Na conclusão autorizada, Fósforo para água superficial gerou resultado atual com fatores de erosão.

**Causa:** o objeto vazio também é a representação usada pela ação explícita de confirmar os fatores regionais. Limpar a última medida produz essa mesma representação. O adaptador rejeita dados nulos, mas resolve fatores regionais quando recebe o objeto vazio.

**Outro risco confirmado no código:** Usar fatores regionais substitui o bloco por `{}`; Limpar contexto de erosão remove o bloco. Esses botões não usam a confirmação presente nas remoções de entradas. Não foi executada a remoção de um bloco populado por esses botões nesta rodada.

**Solução:** representar separadamente ausência, edição manual incompleta e uso confirmado da referência. Mostrar quais valores e fontes serão adotados; confirmar a substituição de ajustes já preenchidos. Nunca transformar o simples apagamento de um número em consentimento metodológico.

**Aceitação:** digitar e apagar não confirma a referência; cancelar uma substituição preserva todos os ajustes; adotar fatores regionais exige a ação correspondente e preserva sua origem.

Base: [ErosaoCiclo.tsx](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/ErosaoCiclo.tsx:94), [estado visual da fonte](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/ErosaoCiclo.tsx:151) e [AdaptadorErosaoCiclo.java](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Backend/src/main/java/com/agricycle/p03/trabalho/AdaptadorErosaoCiclo.java:78).

### P1 Parâmetros ambientais expõem uma ficha extensa sem priorização

**Observado:** 65 entradas e 13 seletores no estado examinado. Pastejo, matéria seca, solo orgânico, carbono, BRLUC, fatores de erosão e metais aparecem na mesma página. Vários campos apresentam simultaneamente valor, seletor de uma única unidade, fonte e a mesma instrução sobre casas decimais.

**Impacto:** o assistente precisa interpretar o que é obrigatório, opcional, herdado ou necessário somente para determinado resultado. No celular, a extensão aumenta; no computador, a rolagem afasta os controles de navegação e o estado de salvamento.

**Solução:** organizar por blocos agrícolas, com resumo fechado e estado explícito: água e solo, produção e matéria seca, pastejo, resíduos, erosão, metais e mudança de uso da terra. Destacar primeiro os requisitos aplicáveis e pendentes. Referências herdadas devem mostrar o valor efetivo e sua origem, com ação de ajustar. Unidade única vira sufixo, não um seletor de uma opção. Ajuda contextual explica por que o dado é solicitado e onde obtê-lo.

O recolhimento visual não pode declarar automaticamente Não ocorreu ou Não aplicável. Dados desconhecidos continuam pendentes. A orientação detalhada atual cobre apenas quatro famílias de cálculo; expandir a orientação precisa respeitar o contrato do backend, sem duplicar regras científicas no frontend.

**Aceitação:** o usuário consegue identificar a próxima informação necessária sem percorrer toda a ficha; abrir um bloco preserva os demais; navegar para uma pendência expande e focaliza o campo correspondente.

Base: [ContextoAmbientalCicloForm](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/Ciclos.tsx:276), [ErosaoCiclo.tsx](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/ErosaoCiclo.tsx:151) e [cobertura da orientação](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/CalculosDoCiclo.tsx:115).

### P1 Zero pendências de preenchimento não antecipa os cálculos pendentes

**Observado:** antes de concluir, o Ciclo fictício exibia 0 pendências do último salvamento. Depois da conclusão, a prévia mostrou 4 cálculos incluídos nos totais, 6 pendentes e 2 não aplicáveis. O Ciclo ficou concluído e os resultados permaneciam parciais. Isso é permitido pelo domínio; a dificuldade está em antecipar e explicar as duas condições.

**Impacto:** o operador pode interpretar 0 pendências e Ciclo concluído como conclusão de todo o trabalho ambiental. Para buscar os dados faltantes, precisará entender como retornar à edição. O diálogo traz uma explicação genérica das dependências, mas não resume as pendências concretas daquele documento antes da tentativa.

**Solução:** mostrar separadamente Dados mínimos do Ciclo, Requisitos dos cálculos e Prontidão do Inventário. Antes da conclusão, apresentar os requisitos conhecidos que continuam pendentes e suas ações de preenchimento, explicitando os cálculos ainda sem orientação detalhada. Não prometer sucesso matemático com base apenas na suficiência dos dados. Após concluir, destacar os resultados pendentes e o caminho de correção.

As pendências do rascunho, hoje recolhidas no rodapé e sem links, devem abrir diretamente a seção ou o campo. Os atalhos já existentes no erro de conclusão e em Cálculos deste Ciclo são uma base para padronizar isso.

**Aceitação:** nenhum indicador de 0 pendências fica sem explicar seu escopo; problemas conhecidos são visíveis antes do diálogo; campos incompletos continuam podendo ser salvos.

Base: [pendências no editor](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/Ciclos.tsx:195), [ConclusaoCiclo](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/ResultadosCiclo.tsx:91) e [CalculosDoCiclo](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/Frontend/src/CalculosDoCiclo.tsx:99).

![Ciclo fictício concluído com quatro cálculos incluídos e seis pendentes](C:/Users/User/Desktop/AGRICYCLE/SOFTWARE/docs/auditorias/evidencias-usabilidade-2026-10-02/previa-concluida.jpg)

## Melhorias de clareza e eficiência

| Prioridade | Problema observado ou risco | Solução proposta | Base |
| --- | --- | --- | --- |
| P2 | Culturas e produtos aparecem como Maize, Soybeans e Urea. A revisão mostra o código UREA e datas em formato técnico. | Rótulos em português, pesquisa por sinônimos e nomes originais como informação secundária. Preservar códigos e versões dos catálogos. Humanizar resumos e datas. | `Ciclos.tsx:147`, `Ciclos.tsx:531`, `AplicacoesAgricolas.tsx:67`. Confirmado na interface. |
| P2 | Uma aplicação pede Produto ou operação, Tipo, Produto do catálogo e Grupo do fertilizante. Escolher Urea preenche o nome e a composição, mas deixa o grupo em Selecione. A classificação adicional de CO₂ continua exposta. | Começar pelo tipo e pela seleção do produto. Mostrar composição e classificação reconhecidas num resumo. Sugerir grupo apenas quando houver correspondência validada; pedir escolha nos casos ambíguos. Reservar classificação adicional para as situações que a exigem. | `Ciclos.tsx:472`, `AplicacoesAgricolas.tsx:61`. Confirmado na interface; não implica alterar automaticamente a classificação científica. |
| P2 | A validação visual varia entre componentes. Em Solo erodido medido, `abc` ficou salvo e apareceu no resumo sem erro junto ao campo; o controle não tinha `aria-invalid` nem associação com mensagem. | Padronizar campos decimais, limites, unidades e mensagens. Validar ao sair do campo ou continuar, sem impedir salvar o rascunho. Associar ajuda e erro ao controle; mostrar aviso legível sobre o formato aceito. | `AplicacoesAgricolas.tsx:12`, `ErosaoCiclo.tsx:160`, `Ciclos.tsx:208`. Não foi testada a conclusão com `abc`; não se afirma que o motor aceita esse valor. |
| P2 | Cabeçalho do Inventário, gestão de Revisões, navegação global, faixa do Ciclo, consulta de cálculos e percurso se acumulam antes dos campos. No celular, o primeiro viewport capturado contém contexto e ações gerais. Insumos acrescenta uma segunda coluna de etapas ao percurso. | Durante a edição, usar contexto compacto com acesso aos detalhes. Priorizar título do Ciclo, salvamento, seção atual e próxima ação. Recolher a administração da Revisão. Evitar duas barras laterais largas simultâneas; testar a alternativa em notebook. | `Inventarios.tsx:100`, `Ciclos.tsx:123`, `ciclos.css:2`, `ciclos.css:70`. Confirmado visualmente. |
| P2 | Produção colhida aceita t ou kg, mas a ajuda local não enfatiza total do Ciclo versus produtividade por hectare. O erro de interpretação é um risco de conteúdo, não um erro numérico demonstrado neste teste. | Rotular Produção total colhida no Ciclo. Mostrar área e produtividade derivada como conferência. Se houver entrada assistida por produtividade, exigir escolha explícita e confirmar a conversão, mantendo uma única fonte canônica. Exemplo: 20 ha × 6.000 kg/ha = 120.000 kg = 120 t. | `Ciclos.tsx:345`. Proposta baseada no contrato do campo. Não dividir totais silenciosamente entre Talhões. |
| P2 | Entradas são exibidas abertas em sequência, com títulos Entrada 1, Entrada 2. Há cópia da etapa para outro Ciclo, mas a revisão é um resumo sem ações de editar por bloco. A dificuldade com muitos lançamentos é inferida da estrutura; não foi medido um cenário com dezenas de entradas. | Resumir cada aplicação por produto, dose, unidade e situação, com expansão para edição. Oferecer duplicação explícita no mesmo Ciclo e atalhos Editar por bloco na revisão. Manter identidades novas e fontes visíveis nas cópias. | `Ciclos.tsx:447`, `Ciclos.tsx:472`, `Ciclos.tsx:506`. Oportunidade de eficiência. |

## Organização visual proposta

Manter o verde como identidade, o fundo claro e a serifa nos títulos de orientação. Concentrar o contraste forte na ação principal e no estado atual. Usar divisórias e espaços consistentes entre grupos; reservar painéis de alerta para informação que exige atenção. A repetição de texto técnico abaixo de cada número pode dar lugar a ajuda curta e específica.

| Parte do percurso | Conteúdo principal | Apoio e estado |
| --- | --- | --- |
| Perfil produtivo | Cultura, período, área e produção total; parcelas quando houver Talhões. | Exemplo de unidade, comparação com a área disponível e conferência de produtividade. |
| Insumos agrícolas | Etapas e lista compacta de aplicações identificadas pelo produto. | Pendências por aplicação; composição reconhecida; edição de detalhes sob demanda. |
| Parâmetros ambientais | Grupos de dados com próximos requisitos conhecidos em destaque. | Valor efetivo, origem, uso da referência e ajustes manuais claramente separados. |
| Revisão e conclusão | Resumo por bloco com Editar e separação entre dados mínimos e requisitos de resultado. | Avisos concretos antes de concluir e caminho claro para corrigir resultados pendentes. |

No computador, uma barra compacta de salvamento e navegação pode permanecer acessível durante a rolagem, sem cobrir campos nem o foco. No celular, o percurso pode recolher para Seção 3 de 4, com abertura das demais seções. O progresso deve usar os dados confirmados e estados de cada grupo, nunca porcentagem baseada apenas nas telas visitadas.

Essas escolhas seguem orientações de pedir apenas dados necessários e explicar seu propósito, oferecer erros próximos dos campos e permitir revisão com retorno direto à edição. Referências: [GOV.UK sobre páginas de perguntas](https://design-system.service.gov.uk/patterns/question-pages/), [W3C sobre feedback em formulários](https://www.w3.org/WAI/tutorials/forms/notifications/) e [GOV.UK sobre revisão de respostas](https://design-system.service.gov.uk/patterns/check-answers/). As soluções específicas acima são propostas para o AgriCycle, não requisitos literais dessas fontes.

## Ordem recomendada

1. **Preservar os dados e a intenção da edição:** corrigir unidades vazias, retenção de fontes e confirmação explícita da erosão. Verificar a persistência, não apenas a aparência. Workflow sugerido: `impeccable harden`.
2. **Explicar o preenchimento:** uniformizar rótulos, validação local, produção total, catálogos em português e pendências acionáveis. Workflow sugerido: `impeccable clarify`.
3. **Reorganizar os formulários:** blocos ambientais progressivos, seleção de produtos orientada e revisão editável. Validar com um assistente técnico iniciante e outro experiente, com dados coletados de um caso representativo. Workflow sugerido: `impeccable shape`.
4. **Consolidar a apresentação:** reduzir cabeçalhos repetidos, ajustar o espaço de trabalho no notebook e o percurso no celular; finalizar com `impeccable adapt` e `impeccable polish`.

Critérios de avaliação da proposta: tempo e correções para registrar um Ciclo representativo; capacidade de explicar o que foi salvo e o que falta; preservação de fontes e unidades; navegação até o campo pendente; entendimento de produção total; recuperação após erro. Não foram estabelecidas metas percentuais sem uma medição inicial com usuários.

## Pontos a preservar e limites

O código atual já contém confirmações para remover etapas e entradas, salvamento automático com confirmação do servidor, tratamento de conflitos, rascunhos incompletos, retorno ao ponto de preenchimento, unidades explícitas e distinção entre prévia e resultado oficial. A paleta e a tipografia formam uma identidade coerente. Essas bases devem ser mantidas.

Não se reapresentam como atuais todos os problemas da auditoria anterior: as confirmações de remoção, nomes acessíveis e estilos já receberam alterações locais. O arquivo anterior continua sendo um registro de outra versão.

Esta entrega contém análise, evidências e propostas. Não foram implementadas mudanças no aplicativo, criadas issues, feitos commits ou alterados dados reais. Não houve certificação WCAG, benchmark de desempenho, validação científica dos resultados nem cobertura integral de todos os percursos. A revisão automática bloqueou inicialmente o teste de conclusão; após a autorização explícita, o teste do Ciclo fictício foi concluído e confirmado na interface e na API.

Os processos temporários foram encerrados ao término da auditoria. As portas 15173 e 18081 foram verificadas como indisponíveis após o encerramento.
