# Issue 51 — orientação de operações e combustíveis

Implementação local sobre `62ba6302b12e7a885ccb40603241730c565cbf9e`, preservando as alterações de experiência existentes. Especificação: [06-operacoes](../specs/orientacao-calculos/06-operacoes.md). Publicação e encerramento do ticket não fazem parte desta entrega.

## Contrato e responsabilidades

`GET /api/trabalho/ciclos/{id}/requisitos-calculo` inclui Operações agrícolas no contrato comum, com versões do Documento, Ciclo, Revisão e avaliação. A ausência do bloco é indeterminada, com dados pendentes: não declara não ocorrência. Não há distribuição territorial de operações; mesmo no Inventário com Talhões o consumo pertence ao Ciclo consolidado.

`RequisitosOperacoesCiclo` é uma leitura pura, sem dependência de motor, adaptador, calculadora de alocação ou persistência. A preparação em `AdaptadorOperacoesCiclo` usa sua mesma avaliação antes de normalizar/executar. As pendências agrícolas de operações são lidas pelo accessor `DocumentoAgricola.pendenciasOperacoes`, que reutiliza as verificações anteriores. Nenhum requisito novo foi introduzido como bloqueio agrícola de conclusão. O caso de alocação com receptor e zero dias demonstra a distinção: os dados podem estar suficientes na consulta, e a guarda matemática falhar somente na conclusão.

`ModuloOperacoesCiclo` recebeu a coordenação antes interna ao Lote: planejar, executar, verificar resultados negativos e registrar a projeção de Diesel (BX) na adaptação. Retorna plano, resultado, erro e indicação de invocação. O Lote conserva transação, escolha de motores, idempotência, versões, snapshots, contribuições e recálculo. A avaliação HTTP não chama `AdaptadorOperacoesCiclo.planejar`, pois esse método calcula a alocação avançada.

Versões de motor, adaptador `ciclo-operacoes-agricolas-v2`, mapeamento `operacoes-agricolas-canonico-v2` e projeção `diesel-bx-massa-v1` permanecem iguais. O contrato comum de avaliação é atualizado separadamente na integração das issues 48–52. Não há migração de banco nem alteração de snapshots históricos.

## Matriz de requisitos

Todos os campos abaixo alimentam somente `OPERACOES_AGRICOLAS`, exceto área/produção, que continuam dados agrícolas compartilhados no Perfil produtivo. A base é o Ciclo consolidado. Fontes manuais vêm do Documento salvo; padrões são identificados como previstos pelo método. Destinos de operações usam seção `OPERACOES`, campo local e UUID estável do resumo, operação ou cultura da alocação; área e produção usam `CULTURA`.

| Campo / destino | Condição e unidade/base | Origem e precedência | Vazio, zero e inválido / evidência |
| --- | --- | --- | --- |
| `modo` | Resumo ou detalhe; uma fonte corrente | Escolha explícita | Ausência do bloco gera pendência, nunca não aplicável; HTTP ausência |
| `area` | ha, positiva | Perfil do Ciclo | Ausente/zero inválidos; total/normalização; HTTP resumo e #31 |
| `producao` | t ou kg, positiva | Produção total; consolidação territorial existente | Ausente/zero inválidos; #31 e HTTP com Talhão |
| Combustíveis | Diesel e biodiesel | Referência do método; sem seletor novo | Sem requisito de potência/horas separado; HTTP detalhe |
| Resumo `consumo.valor` / `consumo.unidade` | Resumo: L/ha positivo | Manual, consumo já destinado ao Ciclo | Ausente/zero/inválido pendentes; respeita escala sem arredondar; HTTP resumo e escala |
| Operação `nomeOperacao` | Detalhe | Manual, UUID preserva identidade | Ausente pendente; nomes iguais de operações continuam permitidos, #31 |
| `tier` | Tier 2 ou Tier 3 | Escolha da operação | Tier 2 integra subtotal BX; Tier 3 individual; #31 e HTTP detalhe |
| Detalhe `consumo.valor` / `consumo.unidade` | L/ha, kg/ha ou L/h, positivo | Manual | Sem densidade adicional para kg/ha; escala/positivo existentes; #31 massa/horário |
| `rendimento.valor` / `rendimento.unidade` | Somente L/h; ha/h ou t/h, positivo | Manual; t/h usa produtividade do perfil | Ausente/zero inválidos; não exigido nos outros caminhos; HTTP detalhe |
| `fracaoBiodiesel` | Obrigatório em ambos os modos, entre 0 e 1 | Manual; volume nos litros, massa em kg/ha | Zero e um válidos, ausência não vira zero; 1,1 inválido; HTTP resumo/detalhe/limites |
| `fonte` | Obrigatória por resumo/operação | Manual; fonte do consumo, rendimento e composição | Vazio pendente; HTTP resumo e detalhe; navegador foco/correção |
| `modoAlocacao` | Resumo somente simples; detalhe simples/manual/avançada | Escolha explícita | Alternativas incompatíveis ficam pendentes, nunca descartadas pelo GET; HTTP incompatibilidades |
| Simples | Fator 1 | Padrão decorrente do modo escolhido | Não infere outro modo pela ausência de dados; #31 simples |
| `fatorAlocacao` | Manual, não negativo | Manual, aplicado uma vez | Zero explícito válido; falta pendente; #31 massa 0,5 e HTTP zero |
| `alvoAlocacao` | Avançada | Nome deve existir no sistema, sem distinguir caixa | Falta/fora do sistema pendentes; HTTP avançada |
| `anosOperacao` | Avançada, anos positivos | Manual; ajuste temporal já existente | Zero/ausência inválidos; HTTP avançada e #31 oráculo |
| `anosSistema` | Avançada, anos não negativos | Anos não zero precedem datas | Zero usa datas quando presentes; sem datas mantém duração zero; HTTP avançada e guardas existentes |
| `dataPlantioPrimeiraCultura`, `dataColheitaUltimaCultura` | Avançada, datas do sistema | Usadas sem anos ou com anos zero; datas fornecidas continuam validadas | Ambas obrigatórias se uma existir; ordem e calendário válidos; guardas compartilhadas |
| `culturas` | Avançada | Sistema manual, não derivado dos Talhões | Pelo menos uma cultura; falta pendente |
| `nomeCultura` | Cultura da alocação | Manual | Obrigatório/único sem distinguir caixa; duplicidade detectada sem executar fórmula e mensagem pública preservada; #31 |
| `fracaoArea` | Cultura da alocação, 0 a 1 | Manual | Ausente pendente, zero válido; HTTP avançada |
| `diasInformados` | Opcional, dias não negativos | Tem prioridade sobre dias padrão | Zero preservado; HTTP fórmula singular |
| `diasPadrao` | Opcional, dias não negativos | Usado sem dias informados | Sem ambos: 125 dias; pastagem/pousio 240 × duração em anos, explicado sem executar fórmula no GET |
| `tratamento` | Avançada: doar/manter/receber carga | Escolha explícita | Obrigatório; padrões não inferidos; #31 Donate/Neutral/Receive |
| `equipamento` | Identificação opcional | Manual | Ausência dispensada; não altera fatores nem cria exigência de potência |
| Compatibilidade de alternativas | Resumo versus detalhe; alocações; rendimento só com L/h; combustível genérico versus bloco | Guardas agrícolas anteriores compartilhadas | Rascunho permanece salvável; GET não apaga campos, conclusão mantém critérios anteriores |

## Interface e preservação

O formulário explica mistura, base massa/volume, Tier, produtividade, fontes, fator simples, fator manual, período e precedência da alocação avançada. Não acrescenta método de consumo ou fator. Cada controle possui destino acessível e as linhas possuem UUID para foco sem depender da posição.

Trocar resumido/detalhado mantém o diálogo já previsto e explicita que a nova fonte começa vazia. Trocar alocação quando há dados exclusivos preenchidos exige confirmação, descrevendo quais dados serão retirados e preservando nomes, consumos, rendimentos, frações, fontes e equipamentos. Trocar de L/h para outra unidade quando há rendimento preenchido também exige confirmação. Cancelar conserva integralmente os campos. Alterar a unidade não converte o valor silenciosamente. Dados incompatíveis recebidos por HTTP continuam persistidos e identificados no diagnóstico, sem limpeza pelo carregamento do formulário.

Autosave, respostas atrasadas, conflito, retomada e somente leitura continuam coordenados pelos módulos comuns existentes. O formulário não introduz outro coordenador. A nova orientação usa a consulta comum e não reinterpreta Ciclos concluídos, Revisões oficiais ou Documentos legados.

## Oráculos independentes e verificação

As expectativas são literais da [ADR 0027](../adr/0027-diesel-bx-projeta-massa-dos-componentes.md) e da [issue 31](issue-31.md), não calculadas pelo próprio teste:

- Resumo 100 L/ha, fração 0,1, 2 ha, 6 t: BX 85,3 kg/ha; 170,6 kg/Ciclo; 0,028433333333 kg/kg; diesel 76,5 e biodiesel 8,8 kg/ha.
- Resumo 100 L/ha, fração 0,2: BX 85,6 kg/ha; 856 kg/Ciclo; 0,0428 kg/kg.
- Tier 2 em massa, fração 0,1, fator 0,5: diesel 45 e biodiesel 5 kg/ha; BX 50 kg/ha, 500 kg/Ciclo, 0,025 kg/kg; volume diagnóstico 58,622994652406 L/ha. Tier 3 separado.
- Avançada: fator efetivo 0,363013698630; diesel 30,856164383550 kg/ha; volume diagnóstico 36,301369863000 L/ha. Resultado negativo continua no snapshot de erro, sem contribuição validada.

Seams acordadas: HTTP público real em H2 descartável e navegador real. A caracterização `Issue31OperacoesIntegrationTest` passou 9 testes antes da extração. Três ciclos red/green foram registrados: resumo inicialmente sem cobertura; detalhe inicialmente sem rendimento/fator; avançada inicialmente sem sistema/alvo/período. A regressão detectou a mensagem de cultura duplicada que foi restaurada, e a lista antiga de famílias cobertas no teste comum foi ampliada.

Comando de regressão HTTP: `mvn -q -Dtest=RequisitosOperacoesIntegrationTest,Issue31OperacoesIntegrationTest,RequisitosCalculoIntegrationTest,RequisitosNitrogenioIntegrationTest test`. Inclui leitura sem alteração do Documento/resultados, versões, ausência, campos condicionais, escala, incompatibilidades preservadas, autorização 403/404, administrador somente leitura, conflito 409, histórico e os oráculos existentes. O caso Receive com zero dias confirma que o diagnóstico não executa sequer a alocação: GET 200 suficiente e posterior conclusão 422 pela guarda matemática.

Resultado local: 33 testes HTTP aprovados (9 da issue 31, 10 do contrato comum, 10 de nitrogênio e 4 novos de operações), zero falhos/ignorados. Após o ajuste final de origem/precisão, os 4 testes de operações passaram novamente. Vitest: 26 arquivos e 138 testes aprovados. Build TypeScript/Vite aprovado. `orientacao-operacoes.spec.ts` acrescenta duas jornadas nos projetos 1440×1000, 768×1024 e 390×844: diagnóstico → foco por teclado → correção → retomada → conclusão/BX; e cancelar/confirmar trocas com preservação. Na integração, passaram 21/21 cenários de navegador: seis destas jornadas e 15 regressões de `operacoes-ciclo.spec.ts`, nos três tamanhos. Log e capturas preservados em `.scratch/implement-48-52/evidence/e2e-operacoes/` (log `e2e-operacoes.log`).

Revisão local de Standards/Spec verificou invariantes do Lote, ausência de fórmulas no avaliador, reutilização de guardas, IDs, limites numéricos, compatibilidade com #31 e escopo da ADR. A revisão independente e o resultado agregado dos testes/navegador são registrados na entrega integrada. Evidências locais não versionadas: `Backend/issue51-*.log`, `Frontend/issue51-build.log` e relatórios Surefire. H2 não certifica PostgreSQL nativo. Não houve publicação, push, migração ou alteração de tracker.
