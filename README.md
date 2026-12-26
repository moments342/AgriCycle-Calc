# Agricycle

Aplicação Java 21 / Spring Boot e React / TypeScript para inventários agrícolas. Os contratos do MVP estão em `docs/specs/`, `docs/adr/` e `docs/pesquisa-planilha/`.

## Percurso disponível

O Assistente entra em **Meus projetos**. Ele cria e renomeia Projetos, cadastra Fazendas com Município escolhido por UF e nome e Talhões por quantidade e reencontra esses dados em outra sessão. Os 5.571 registros da tabela fornecida identificam o Município pelo código IBGE. A mesorregião correspondente determina automaticamente os fatores regionais. A migração V19 preserva Fazendas anteriores sem inventar Município e mantém os contextos históricos. Consulte [Municípios nas Fazendas](docs/implementacao/municipios-fazendas.md) para detalhes sobre a fonte e a compatibilidade.

O Administrador entra na **Visão geral**. O resumo mostra os totais da equipe, independentemente da busca e dos filtros. Os totais excluem Projetos, Fazendas e Inventários arquivados. Um Inventário com correção em rascunho conta como em andamento, mesmo quando há uma Revisão oficial anterior. A lista permite filtrar por responsável e situação e abrir o Projeto ou seu histórico em modo de consulta.

Em **Contas de acesso**, o Administrador pode corrigir o nome e o e-mail de outra pessoa, mudar seu perfil ou situação e redefinir sua senha temporária. A redefinição encerra as sessões da pessoa e exige a troca de senha ao entrar novamente. Para ambos os perfis, **Projetos cadastrados** preserva o acesso aos cálculos avulsos do fluxo P0.3.

Dentro da Fazenda, o Assistente prepara Inventários com período, organização com ou sem Talhões e contexto ambiental. Cada Inventário nasce com sua primeira Revisão em rascunho, preserva seus dados e pode ser reaberto pela Fazenda ou por Meu trabalho. As cópias de cadastros, fatores e catálogos permanecem independentes de alterações posteriores. Evidências e limites: [cadastro #21](docs/implementacao/issue-21.md) e [preparação #22](docs/implementacao/issue-22.md).

Os Ciclos em rascunho possuem Documento agrícola versionado, autosave, retomada, etapas e entradas com identidade estável e cópia independente de etapas. O preenchimento aceita incompletude, preserva decimais e exige reconciliação explícita em conflitos entre abas. Evidências e limites: [Ciclos #23](docs/implementacao/issue-23.md).

A localização do trabalho fica no endereço da página: atualizar ou reabrir o endereço preserva Inventário, Revisão, área, Ciclo, seção, etapa e grupo ambiental selecionados. Voltar e Avançar percorrem essa navegação e respeitam a confirmação do salvamento; uma falha mantém os campos na tela e restaura a posição no histórico. Endereços históricos preservam a Revisão consultada e continuam sujeitos às permissões e ao estado dos dados. Isso não substitui o autosave nem recupera alterações que ainda não chegaram ao servidor após fechar a página.

O preenchimento usa referências regionais, metodológicas e da cultura quando disponíveis, sem solicitar citações bibliográficas. **Usar fatores personalizados** controla o uso dos ajustes por bloco e escopo: somente campos selecionados no bloco ativo substituem referências; desligar preserva números, unidades e seleção. Ajuste ativo vazio continua pendente, e **Voltar ao automático** remove somente sua seleção. Dados necessários sem referência permanecem acessíveis, sem aproveitar backups inativos nem inventar zero. A erosão adota referências válidas sem confirmação regional adicional. Contrato e entregas #54–#65: [spec de simplificação](docs/specs/simplificacao-preenchimento-fatores-personalizados.md) e [matriz de fatores](docs/implementacao/matriz-fatores-personalizados.md); a verificação transversal pertence ao #66.

Projetos, Fazendas e Inventários podem ser arquivados e restaurados, com resolução de nomes e bloqueio efetivo de edição. Fazendas mudam entre Projetos do mesmo responsável; Talhões podem ser editados e só são excluídos se nunca referenciados. Desativação de conta preserva os dados e bloqueia suas mutações. Evidências: [organização #24](docs/implementacao/issue-24.md).

Os ciclos ativos podem ser editados durante toda a revisão em rascunho. O salvamento automático valida o preenchimento e atualiza os cálculos afetados. A única finalização manual é a do inventário. O [fluxo de cálculo automático](docs/adr/0031-calculo-automatico-em-revisao-editavel.md) preserva histórico, autoria, origem dos dados e independência entre cálculos.

Com Talhões, o Assistente informa parcelas de área, escolhe produção e aplicações consolidadas ou distribuídas e declara consórcio ou áreas separadas entre Ciclos simultâneos. O resumo deriva quantidades e composição das entradas. A Amônia usa o contexto próprio de cada recorte, guarda todas as subexecuções e só contribui para a prévia quando a tentativa inteira é válida. A produção consolidada permanece no Ciclo, sem rateio artificial. Evidências: [territorialidade #26](docs/implementacao/issue-26.md).

A conclusão também integra lixiviação de nitrato, NO₂ e N₂O com as mesmas aplicações. NO₂ consome os componentes atuais de Amônia; N₂O consome Amônia e o nitrato técnico. A prévia separa a contribuição LCI do nitrato e os diagnósticos, preserva resultados independentes e informa dependências bloqueadas. Nitrato e N₂O conservam a base anual do modelo, sem rateio pelos dias do Ciclo. Fontes, unidades, oráculos e evidências: [nitrogênio #27](docs/implementacao/issue-27.md).

A integração de carbono acrescenta três resultados separados à conclusão e à prévia: remoção pela produção fresca, CO₂ fóssil de calcários e ureia/UAN/UAS e CO₂ da mudança de uso da terra. A remoção usa matéria seca FCR ou manual e permanece positiva, com direção própria. Os insumos reutilizam as quantidades agrícolas registradas. Para LUC, informe apenas a taxa externa anual em t CO₂/ha/ano. O Ciclo aplica a taxa integral, aceita zero e mantém o cálculo pendente se o valor estiver em branco. Não há saldo de carbono, total de CO₂e ou soma automática de Operações agrícolas. Oráculos e evidências originais: [carbono #28](docs/implementacao/issue-28.md); regra atual da [taxa de LUC](docs/implementacao/matriz-fatores-personalizados.md#taxa-externa-luc).

Os demais motores, o recálculo e a finalização integram o percurso conforme seus contratos e limites: [produto corrente](PRODUCT.md), [prévia e consolidação](docs/specs/contrato-previa-consolidacao-recalculo-issue-17.md) e [finalização #37](docs/implementacao/issue-37.md). O Centro de exportações gera PDF/A-2b e pacote ICV com CSVs da Revisão oficial atual com referências de produção obtidas automaticamente dos Ciclos; os formulários de metadados e fluxo de referência foram retirados e não há preenchimento adicional exigido para exportar. Dados registrados anteriormente são preservados; entregas históricas mantêm seus downloads, conforme o [contrato](docs/contrato-pdf-icv-mvp.md) e as [evidências #38/#39](docs/implementacao/issues-38-39.md). A avaliação de qualidade/Pedigree está fora do MVP e será retomada na [melhoria #67](https://github.com/moments342/AgriCycle-Calc/issues/67). O percurso entregue não representa o MVP completo do [mapa #13](https://github.com/moments342/AgriCycle-Calc/issues/13).

O pastejo está congelado nas novas execuções: CPP, SO e N de pastejo não são solicitados nem consumidos por nitrato ou N₂O, inclusive em Cálculos anteriores. Solos orgânicos também estão congelados: área e tipo não são solicitados, validados ou consumidos; a parcela de N₂O e seu fator ficam em zero. Dados legados permanecem guardados; nos Ciclos, alterar somente pastejo ou solos orgânicos não cria pendências nem invalida resultados. Carbono orgânico do solo, perda de carbono e relação C/N continuam ativos em suas parcelas próprias. As versões `nitrate-leaching-sqcb-no3-wfldb-br-v2-sem-pastejo` e `n2o-ar-ipcc-2019-adaptado-v4-sem-pastejo-solos-organicos` impedem reutilizar resultados de versões anteriores como atuais nos Ciclos; recálculos usam a regra sem pastejo e sem solos orgânicos e preservam o histórico.

Operações e combustíveis e Resíduos sólidos também estão congelados. Não aparecem no preenchimento, na orientação ou na prévia ativa; não geram execuções, contribuições, totais ou pendências. Dados e lotes históricos são preservados, mas suas parcelas dessas famílias ficam fora da prévia atual. Os endpoints avulsos rejeitam novas entradas e cálculos dessas famílias. Os testes de aceitação dos fluxos antigos estão explicitamente suspensos enquanto as famílias estiverem desativadas; os contratos internos dos motores continuam cobertos, e os testes ativos verificam o congelamento e a preservação do histórico.

O pH dos insumos agrícolas é herdado automaticamente do contexto: ajuste do Talhão nas aplicações distribuídas, ajuste da Revisão e referência regional, nessa ordem. Não há personalização de pH na etapa. Ajustes antigos da etapa permanecem guardados, mas não são consumidos nem criam pendências ou desatualização de resultados. Se faltar um pH válido no contexto, a orientação encaminha para Revisão ou Talhão. A adaptação de Amônia usa a versão `documento-amonia-v5-ph-herdado`; novos cálculos e recálculos aplicam a regra atual sem alterar resultados históricos.

O **Histórico do Projeto** permite ao Assistente consultar seu trabalho e ao Administrador supervisionar dados e entregas em somente leitura. A consulta apresenta ator, ação, horários UTC, versões e contexto; autosaves podem ser agrupados ou consultados individualmente. Detalhes e downloads administrativos ficam registrados, enquanto listagens gerais permanecem sem eventos individuais. Evidências e limites: [supervisão #40](docs/implementacao/issue-40.md).

## Executar localmente

Requisitos: Java 21 ou superior, Maven 3.8.7 ou superior, Node.js 20 ou superior e PostgreSQL. Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_ADMIN_EMAIL`, `APP_ADMIN_SENHA` e `APP_CORS_ORIGENS` no ambiente local; não publique credenciais.

```powershell
cd Backend
mvn spring-boot:run
```

Em outro terminal:

```powershell
cd Frontend
npm ci
npm run dev
```

Frontend: `http://localhost:5173`. Backend: `http://localhost:8080`. Para outra origem do backend, defina `VITE_API_URL` antes de iniciar o frontend. O Flyway aplica migrações automaticamente; `ddl-auto=validate` verifica o schema.

As migrações V9/V10 acrescentam o novo cadastro, V11 acrescenta Inventários/Revisões, V12 acrescenta Ciclos, Documentos e retomada, V13 separa o nome operacional do Inventário e V14 acrescenta Lotes, avaliações, Snapshots e contribuições. A versão do Documento fica separada da versão do Ciclo. Nenhuma apaga ou reinterpreta dados P0.3. Não migrar automaticamente produtividade ou cultura legada para Fazenda/Talhão do novo domínio; os dados de produção pertencem aos Ciclos.

As descrições dos schemas 3–5 abaixo registram sua evolução histórica, inclusive as antigas exigências de fonte. O contrato corrente é Documento agrícola **11** e contexto da Revisão **2**, com conversão explícita por família, modo/seleção separados dos valores guardados e fontes antigas preservadas. Leitura não migra documentos concluídos nem oficiais; cópia/correção conserva o retrato e os catálogos originais, sem copiar resultados como atuais. A [matriz corrente](docs/implementacao/matriz-fatores-personalizados.md) define compatibilidade e consumidores; as citações históricas não voltam a ser requisitos de preenchimento.

O Documento agrícola schema 3 acrescentou parcelas territoriais, recortes por etapa, contexto explícito e relações de ocupação. Sua adoção continua explícita e auditada; versões anteriores não são reescritas. O contrato `RecortesCiclo` resolve área, produção opcional e solo de cada recorte para resumos e adaptadores, sem duplicar fórmulas.

O schema 4 acrescenta composição de N total do esterco com fonte e contexto agrícola do Ciclo para nitrogênio. A produção fresca e as aplicações são reutilizadas; FCR e pastejo total são derivados. Chuva anual e ajustes de argila/carbono ficam no contexto congelado da Revisão ou do Talhão. Informações necessárias ausentes bloqueiam o cálculo afetado; massas consolidadas não são distribuídas automaticamente.

O schema 5 acrescenta `contextoCarbono` para fração de carbono com fonte e taxa BRLUC com metadados. A matéria seca e a base de produção continuam compartilhadas em `contextoAmbiental`. A classificação `co2Fossil` de uma entrada usa sua quantidade original e permite identificar corretivos ou produtos manuais com fonte. Documentos anteriores permanecem legíveis.

## Verificar

A [homologação integrada](docs/implementacao/homologacao-integrada.md) percorre o cadastro, os cálculos e as exportações com Chrome e PostgreSQL temporário. Inclui o confronto dos arquivos baixados com a prévia e os perfis da ICVCalc. Para repetir a jornada completa, use `-Homologacao` no script de integridade e execute `EntregasNavegadorIT` em seguida.

A [validação dos motores contra a ICVCalc](docs/validacao-icvcalc/README.md) reúne os resultados por motor, as diferenças metodológicas e as instruções para repetir os testes em Java e o recálculo no Excel.

A [verificação de integridade dos inventários](docs/implementacao/integridade-inventarios.md) cobre a correção de doses, a preservação da revisão oficial e dos arquivos históricos e a recuperação do salvamento entre duas abas. Para executar esses percursos no Chrome com um PostgreSQL temporário no Windows, rode `./scripts/test-integridade-postgres.ps1` em `Frontend`.

```powershell
cd Backend
mvn test
```

```powershell
cd Frontend
npm test -- --run
npm run build
npm run test:e2e
```

Por padrão, `npm run test:e2e` usa Chrome instalado, inicia Vite na porta 15173 e backend na porta 18081, com H2 em memória e contas descartáveis. Não usa a base PostgreSQL de desenvolvimento. `AGRICYCLE_MAVEN` permite indicar o executável Maven e o iniciador também procura distribuições no cache de Maven Wrapper. As portas devem estar livres. Screenshots e traces de falha ficam em `Frontend/test-results/` e não são versionados.
