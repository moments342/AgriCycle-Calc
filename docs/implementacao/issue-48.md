# Issue #48 — orientação dos cálculos de carbono

Implementação local sobre `62ba6302b12e7a885ccb40603241730c565cbf9e` da [issue #48](https://github.com/moments342/AgriCycle-Calc/issues/48). A consulta opcional **Cálculos deste Ciclo** passa a orientar Captura de carbono, CO₂ fóssil e Mudança de uso da terra. O Documento salvo continua sendo a única fonte de edição e o Lote continua executando/persistindo as tentativas na conclusão ou no recálculo.

## Contrato e organização

`RequisitosCarbonoCiclo` reúne a leitura das condições e os requisitos acionáveis. Os três adaptadores exigem a mesma avaliação antes da preparação; a consulta não chama preparação, motores ou normalizadores. A leitura do catálogo e a classificação de fontes fósseis foram extraídas mecanicamente para `DadosCo2FossilCiclo`, reutilizado pelo adaptador e pela orientação. As regras comuns de frações/perfil FCR e os requisitos do perfil produtivo são reutilizados das fronteiras existentes.

`ModuloCarbonoCiclo` recebeu as três tentativas independentes anteriormente coordenadas dentro do Lote. Seleção de recálculo, permissões, transação, idempotência, persistência de avaliações/snapshots/contribuições e atualidade permanecem no Lote. Não houve alteração de fórmula, fator, versão numérica, assinatura de atualidade, schema persistido ou projeção. A versão do contrato de diagnóstico é integrada com as demais famílias separadamente.

Aplicabilidade, suficiência e resultado são independentes. LUC sem taxa tem aplicabilidade indeterminada e dado ausente; zero explícito é aplicável. CO₂ fóssil distingue não ocorrência e registros conhecidos sem fontes aplicáveis de ausência de declaração. Referências/defaults são apresentados junto dos valores manuais originais, inclusive zero. As guardas matemáticas permanecem nos motores. A suficiência não promete sucesso nem resultado atual.

O GET permanece autorizado, repetível e somente leitura. Histórico e documentos anteriores continuam sendo tratados pelo serviço comum, sem interpretação nova ou migração. Pendência de carbono não amplia as regras agrícolas de conclusão; falha de um dos três resultados não elimina os demais.

## Matriz dos dados consumidos

C = Captura de carbono; F = CO₂ fóssil; L = LUC/BRLUC. Os IDs dos requisitos especializados combinam motor/código e UUIDs de etapa, aplicação e Talhão. Os requisitos comuns conservam seus IDs existentes. Campos abaixo pertencem ao formulário já existente.

| Dado / códigos | Condição, unidade e base | Origem e precedência | Consumidores / destino | Evidência |
|---|---|---|---|---|
| Área / `AREA`, `LIMITE_AREA` | ha positivos e limites da área produtiva | Documento e Revisão congelada | C/F/L; Perfil produtivo | #28 três fluxos, diagnóstico nos três modos |
| Produção / `PRODUCAO`, `PRODUCAO_TALHAO`, `DECLARACAO_PRODUCAO` | t ou kg positivos; soma territorial sem limitar a soma a uma entrada | Consolidada ou derivada de parcelas reais; sem rateio | C/F/L; quantidade/declaração da parcela por UUID | HTTP manual nos três modos; #28 recorte sem colheita |
| Cultura, período, Talhões e distribuição de área | Validade agrícola existente; parcelas fecham a área do Ciclo | Identidades e contexto congelados | C/F/L; Perfil produtivo | Regressões #28 e serviço comum |
| Base fresca / `BASE_PRODUCAO` | Escolha explícita `MASSA_FRESCA` | Contexto ambiental do próprio Ciclo, como no adaptador; não inferida pela cultura | C e consumidores compartilhados; `baseProducao` | HTTP fonte/base; navegador correção guiada |
| Fonte da base / `FONTE_BASE_PRODUCAO` | Fonte obrigatória da confirmação | `contextoAmbiental.origens.baseProducao` | C e cadeia N; mesmo editor | HTTP múltiplas fontes e navegador |
| Matéria seca manual / `MATERIA_SECA_MANUAL` | fração 0–1 ou percentual 0–100; positiva prevalece | Campo salvo, sem transformar ausência em zero | C, nitrato/N₂O; `fracaoMateriaSecaManual` | HTTP 50%; #28 manual 0,5 e zero |
| Fonte da matéria seca / `FONTE_MATERIA_SECA` | Obrigatória somente para manual positiva | Fonte do Ciclo | C e cadeia N; `origens.fracaoMateriaSecaManual` | HTTP múltiplas fontes |
| Matéria seca efetiva / `MATERIA_SECA_EFETIVA` | Referência usada quando manual ausente/zero | Perfil FCR reconhecido e parâmetros compatíveis no catálogo congelado; cultura sem perfil exige manual | C e cadeia N; mesma fração manual, sem novo cadastro | HTTP milho 0,87, cana sem perfil, #28 cana manual |
| Carbono manual / `CARBONO_MANUAL` | fração 0–1 ou percentual 0–100; positiva prevalece | Contexto de carbono do Ciclo | C; `fracaoCarbonoMateriaSeca` | HTTP fontes/zero; #28 cana 0,4 |
| Fonte do carbono / `FONTE_CARBONO` | Obrigatória para manual positiva | `fonteFracaoCarbono` | C; editor de carbono | HTTP coleta e destino |
| Carbono padrão / `CARBONO_EFETIVO` | 0,475 quando manual ausente/zero | Padrão já previsto WFLDB 2019; zero manual permanece visível | C; referência no mesmo editor | HTTP zero + padrão e #28 número independente |
| Declaração de etapa, recorte e aplicação / `ETAPA_CO2`, `RECORTE_CO2`, `APLICACAO_CO2`, `ENTRADAS_CO2`, `APLICACOES_CO2` | Ausência permanece pendente; não ocorrência é explícita | Documento salvo, exclusividade territorial existente | F; etapa/entrada/Talhão por UUID | HTTP ausência/não ocorrência e rascunho incompleto |
| Produto / `PRODUTO_CO2` | Identifica a mesma aplicação | Registro agrícola compartilhado | F e consumidores agrícolas; produto da entrada | Catálogo Urea, mistura manual |
| Quantidade/unidade / `QUANTIDADE_CO2`, `UNIDADE_CO2` | Não negativa, respeitando a escala declarada; kg/ha, t/ha, kg, t, L/ha, L, m³/ha ou m³ conforme contrato da entrada | Quantidade original; conversão para massa pelo adaptador | F; quantidade/unidade da mesma aplicação | #28 cinco fontes, conversões e zero; HTTP vários campos ausentes e precisão inválida consolidada/distribuída |
| Densidade / `DENSIDADE_CO2` | kg/m³ positiva se unidade volumétrica | Dado da própria entrada | F; `mineral.densidadeKgM3` | HTTP L/ha pendente; #28 conversão |
| Classificação / `CLASSIFICACAO_CO2` | Ureia/UAN/UAS do catálogo ou escolha manual; corretivo exige classificação; mineral desconhecido não comprova ausência | Catálogo congelado; manual conflitante exige correção | F; `co2Fossil.tipo` da aplicação | #28 conflito, ausência conhecida e fontes desconhecidas |
| Fonte da classificação / `FONTE_CLASSIFICACAO_CO2` | Obrigatória quando classificação manual existe | Separada da fonte da composição | F; `co2Fossil.fonte` | HTTP coleta; recorte sem fonte não publica subtotal; navegador |
| Composição / `COMPOSICAO_CO2` | kg nutriente/kg produto; N/P₂O₅/K₂O do normalizador compartilhado | Catálogo congelado prevalece | F e normalização compartilhada; produto da aplicação | #28 catálogo e mapeamento original preservado |
| Composição manual / `N_CO2`, `P_CO2`, `K_CO2`, `FONTE_COMPOSICAO_CO2` | 0–100%, incluindo zero explícito; fonte obrigatória para fertilizante classificado sem composição conhecida | Teores originais da aplicação, sem importar composição pelo tipo CO₂ declarado | F; campos de composição da aplicação | HTTP coleta de todas as ausências; #28 manual |
| Composição manual preservada / `*_MANUAL_PRESERVADO_CO2` | Quando catalogada mas ainda salva, valores informados devem continuar legíveis, conforme leitura original do adaptador | Catálogo permanece efetivo; nenhum valor é apagado | F; composição manual agora acessível mesmo junto ao catálogo | RED/GREEN HTTP valor ilegível |
| Taxa / `TAXA_LUC`, `UNIDADE_LUC`, `PRECISAO_LUC` | Decimal não negativo, até seis casas e escala declarada; tCO₂/ha/ano | Entrada externa explícita; sem estimativa por região ou duração do Ciclo | L; `lucBrluc.taxa` | #28 taxa/unidade/precisão/zero; HTTP ausência/zero e oráculo 2.500 kg/ano |
| Fonte, período, produto e geografia / `FONTE_LUC`, `PERIODO_LUC`, `PRODUTO_LUC`, `GEOGRAFIA_LUC` | Todos obrigatórios se taxa positiva | Metadados da referência externa, sem inferência | L; respectivos campos de `lucBrluc` | HTTP coleta simultânea e navegador |
| Metadados condicionais / `METADADOS_LUC` | Dispensados para taxa zero; condicionais quando taxa ainda ausente/inválida | Campos já preenchidos são preservados | L; editor da referência externa | HTTP zero sem fontes e #28 zero |

Base temporal: Captura e fóssil usam a atividade do Ciclo; LUC é anual. Nenhuma fração é repartida pelos dias. Carbon Uptake conserva remoção positiva, F mantém as cinco fontes independentes e L conserva sua taxa externa, sem saldo CO₂e agregado. Talhão sem colheita explícita mantém área e ausência de produção local; não recebe zero inventado. Um recorte obrigatório inválido impede o resultado do fluxo afetado, nunca publica subtotal.

## Verificação

- Caracterização anterior à extração: 36 testes públicos #28 aprovados (10 Captura, 12 CO₂ fóssil, 14 LUC), H2 em modo PostgreSQL.
- Primeiro RED: teste HTTP encontrou `NAO_DISPONIVEL` onde exigia orientação disponível. GREEN: consulta dos três fluxos sem efeitos e conclusão com oráculos literais 9.091,5 kg removidos, 146,666667 kg fósseis e 2.500 kg/ano LUC.
- Segundo RED: composição manual ilegível salva junto ao catálogo aparecia como suficiente. GREEN: campo diagnosticado como inválido e acessível; catálogo mantém precedência. Rodada conjunta: 41 aprovados (36 regressões + cinco testes novos).
- Expansão HTTP: três modos territoriais, referência/manual, idempotência e recálculo mínimo, histórico preservado, recorte sem fonte sem subtotal, cultura sem perfil, ausência versus zero/não ocorrência. Rodada final direcionada: 10 testes de orientação aprovados, sem falhas, erros ou ignorados. Com os 36 casos da regressão anterior, há evidência de 46 casos distintos aprovados, em execuções separadas.
- Revisão de limites: dois RED HTTP confirmaram quantidade fóssil com precisão maior que a escala declarada anunciada como suficiente. GREEN: o próprio requisito da quantidade aponta o erro/destino da aplicação; 12 testes de orientação aprovados. Com as 36 regressões anteriores, são 48 casos distintos aprovados em execuções separadas.
- Build TypeScript/Vite aprovado. `playwright --list` reconheceu nove cenários novos: três modos territoriais em desktop 1440×1000, tablet 768×1024 e celular 390×844.
- Navegador real na integração: nove cenários de carbono aprovados (sem Talhões, consolidado com Talhões e distribuído × três tamanhos), na execução conjunta #48/#49 com 18/18 aprovados. Log e capturas preservados em `.scratch/implement-48-52/evidence/e2e-carbono-queima/`. A validação posterior à integração das cinco famílias e a revisão independente Standards/Spec estão no [relatório conjunto](issues-48-52.md), incluindo a correção dos rótulos das declarações de carbono. A entrega não certifica PostgreSQL nativo, PDF/ICV ou o MVP.

Comandos na raiz da worktree:

```text
mvn -f Backend/pom.xml -Dtest=Issue28CarbonoIntegrationTest,Issue28Co2FossilIntegrationTest,Issue28LucBrlucIntegrationTest test
mvn -f Backend/pom.xml -Dtest=RequisitosCarbonoIntegrationTest,Issue28CarbonoIntegrationTest,Issue28Co2FossilIntegrationTest,Issue28LucBrlucIntegrationTest test
npm --prefix Frontend run build
```

No diretório Frontend, a integração executou `npm run test:e2e -- tests/requisitos-carbono.spec.ts tests/requisitos-queima.spec.ts` (log `e2e-carbono-queima.log`). Os testes novos verificam foco por teclado, correção e retorno, salvamento/retomada, ausência de cálculo durante consulta, ausência de rolagem horizontal e os mesmos oráculos finais. Logs locais `Backend/issue48-*.log` e `Frontend/issue48-build.log` não são evidência PostgreSQL nativo.

Fontes: [implementação #28 e memória numérica independente](issue-28.md), [Carbon Uptake](../pesquisa-planilha/Carbon%20Uptake/Carbon%20uptake.md), [CO₂ fóssil](../pesquisa-planilha/CO2/CO2%20calcario%20e%20ureia.md) e [LUC BRLUC](../pesquisa-planilha/LUC%20BRLUC/LUC%20BRLUC.md).
