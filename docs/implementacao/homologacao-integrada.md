# Homologação integrada do AgriCycle

**Execução local de 12/12/2026** · [Critérios da tarefa 41](https://github.com/moments342/AgriCycle-Calc/issues/41)

A fazenda de teste tem 10 ha, dos quais 7 ha são produtivos. O talhão Norte recebe soja e depois milho nos mesmos 2 ha. Os outros dois recebem soja. A produção de soja soma 23.375 kg em 7 ha e a de milho soma 13.000 kg em 2 ha. A sucessão preserva os 7 ha físicos. A amônia soma 49,005 kg, com denominadores próprios para cada produto.

## Do cadastro à entrega

- **Cadastro pela tela.** Depois do login, o assistente cria projeto, fazenda, talhões e inventário. Edita a área de um talhão e lança calcário dolomítico, ureia e Glyphosate do catálogo. Ao recarregar, o [teste de cadastro](../../Frontend/tests/homologacao-cadastro.spec.ts) confere cinco aplicações e as produções de 9,6, 19,5 e 18,25 t em três safras. Este conjunto fica em rascunho.
- **Fazenda de referência.** A [jornada com quatro ciclos](../../Frontend/tests/homologacao-fazenda.spec.ts) prepara os [perfis da ICVCalc](../validacao-icvcalc/inventarios.md) pela API. Na tela, o assistente completa a primeira dose, conclui o ciclo e encontra o período BRLUC pendente. A prévia bloqueia a publicação. Após reabrir, informar o período e concluir novamente, o cálculo fica atual. O assistente conclui os demais ciclos, finaliza e baixa os quatro pares de arquivos.
- **Sem talhões.** Os [três percursos de integridade](integridade-inventarios.md) exercitam a correção da dose, o reenvio após interrupção e o conflito entre duas abas. A alteração cadastral e a nova revisão preservaram os arquivos da primeira entrega, conforme os hashes SHA-256. As interrupções foram simuladas pelo Playwright antes ou depois de o servidor aceitar a edição.
- **Responsabilidade e histórico.** Os [percursos de supervisão](../../Frontend/tests/auditoria-supervisao.spec.ts) conferem os salvamentos agrupados e individuais, a separação entre assistentes e a consulta administrativa sem comandos de edição. A consulta manteve a versão do ciclo.

### Arquivos baixados pelo Chrome

| Escopo | Ciclos | Contribuições | Grupos consolidados | Normalizações | Linhas em `fluxos.csv` |
| --- | ---: | ---: | ---: | ---: | ---: |
| Fazenda | 4 | 80 | 36 | 40 | 88 |
| Cultura · Soja | 3 | 60 | 20 | 20 | 66 |
| Talhão · Norte | 2 | 40 | 36 | 40 | 44 |
| Ciclo · Milho de inverno | 1 | 20 | 20 | 20 | 22 |

As linhas do CSV incluem uma aplicação de ureia e uma saída de produção por ciclo, além dos fluxos ambientais. Os recortes repetem partes da fazenda. Somá-los duplicaria quantidades.

O [verificador dos downloads](../../Backend/src/test/java/com/agricycle/p03/EntregasNavegadorIT.java) lê a prévia salva e os próprios arquivos do Chrome após o encerramento do banco. Confere os IDs e a revisão de origem dos recortes, o manifesto e os quatro hashes internos de cada pacote. O veraPDF verifica PDF/A-2b. A [conferência de conteúdo](../../Backend/src/test/java/com/agricycle/p03/ConferenciaEntregasIcv.java) compara o CSV e o texto extraído do PDF com o inventário, incluindo aplicações, produção, compartimentos, unidades, massas e normalizações.

### Motores e referência de cálculo

O Excel reproduziu **182 leituras em 21 cenários por motor e 116 em quatro perfis agrícolas**. Essas contagens medem a reprodução dos valores de referência. O [quadro por motor](../validacao-icvcalc/README.md) distingue as concordâncias das diferenças metodológicas. A ICVCalc calcula por hectare. O ensaio confere separadamente a expansão por área e a consolidação do AgriCycle.

Nos quatro perfis, nove motores geram contribuições e queima e PestLCI não se aplicam. Em outro [ensaio via API](../../Backend/src/test/java/com/agricycle/p03/IcvCalcQueimaDefensivos.java), os **11 motores ativos** ficam atuais no mesmo ciclo de milho de 2 ha. O PDF e o ICV contêm os resultados de 29 contribuições. O CSV soma 32 linhas com as duas entradas e a produção. Dos 13 valores de queima e PestLCI confrontados com a planilha, seis são projeções diagnósticas. A distribuição efetiva de SC42 conserva 2 kg entre ar, solo agrícola, solo natural e água. A dose comercial de 2,5 kg/ha permanece separada do vetor informado de 1 kg/ha.

O 12º tipo calculável, operações agrícolas, mantém ensaio numérico próprio. A decisão de produto da tarefa 56 retirou operações e declarações de resíduos do preenchimento ativo. Os testes de compatibilidade conferem os registros antigos e a ausência de efeito sobre os cálculos atuais.

## Correções reproduzidas

1. Na segunda página do resumo, a continuação dos destaques de inverno aparecia sem o nome do ciclo. O PDF repete o título quando a fileira passa para uma nova página. O teste de paginação associa cada um dos 24 destaques ao ciclo correto.
2. O recorte de cultura exibia “Soybeans” ao lado da produção “Soja”. A tela e os novos recortes usam “Soja” e “Milho”. Os identificadores `soybeans` e `maize` são preservados.
3. Ao navegar com o teclado, só 63% do primeiro botão de etapas ficava visível no tablet e 26% do segundo no celular. No menu de áreas do inventário, o botão “Ciclos produtivos” também ficava parcialmente encoberto no celular. Os dois menus agora rolam ao receber foco sem mudar a seleção. O teste exige pelo menos 99% de visibilidade de cada botão ao percorrer os menus horizontais.

## Verificações

| Rodada | Aprovados | Falhas ou erros | Ignorados |
| --- | ---: | ---: | ---: |
| Backend com H2, regressão geral em 90 classes | 671 | 0 | 31 |
| H2 após os ajustes, quatro classes de PDF e exportação | 30 | 0 | 0 |
| PostgreSQL 17.5, seleção em 14 classes | 121 | 0 | 0 |
| PostgreSQL 17.5 após os ajustes, classe completa de exportação | 18 | 0 | 0 |
| Frontend, Vitest em 34 arquivos | 251 | 0 | 0 |
| Chrome com PostgreSQL, sete percursos em três larguras | 21 | 0 | 0 |
| Conferência independente dos pares PDF e ICV da fazenda | 12 | 0 | 0 |

As rodadas se sobrepõem. A regressão geral precedeu a inclusão dos casos de paginação e de queima com PestLCI. Os 31 ignorados já estavam desativados, 29 de operações e dois de resíduos. Os 22 testes de compatibilidade da tarefa 56 passaram no PostgreSQL. A falha de persistência injetada no teste de reversão é esperada. A geração do JAR, o build do frontend e a verificação TypeScript dos testes passaram. O Vite avisou que o JavaScript principal minificado supera 500 kB.

O Flyway aplicou 19 migrações em cada instância descartável do PostgreSQL 17.5. A primeira seleção Java gravou 106 inventários, 122 ciclos e cinco exportações. A suíte final de exportações gravou 19 inventários, 30 ciclos e 21 exportações. Na rodada do Chrome, a consulta direta confirmou 27 inventários, 45 ciclos e 18 exportações. Doze dessas exportações correspondem à fazenda de referência e seis às primeiras revisões e suas correções.

O Chrome usou 1440 × 1000, 768 × 1024 e 390 × 844. Os testes percorrem os menus pelo teclado, verificam foco e largura da página e exercitam a retomada do formulário. O axe-core 4.10.3 examinou contraste, rótulos e nomes acessíveis de controles em quatro telas por largura (fazenda, inventário, defensivos e safras). As 12 verificações terminaram sem violações nem resultados inconclusivos nas regras aplicáveis. Um botão do menu de áreas foi reavaliado após a rolagem no celular.

## Como repetir no Windows

Use Java 21, Maven, Node.js 20 ou posterior, Chrome e os binários do PostgreSQL. Veja a [instalação local](../../README.md#executar-localmente). Para os testes de navegador, deixe as portas 15173 e 18081 livres. O script inicia a interface e a API. O teste usa contas sintéticas e um banco temporário acessível apenas pela máquina local. A cada execução o script inicializa uma nova instância, verifica os totais gravados e encerra e remove o diretório que criou. Preserve qualquer banco de desenvolvimento existente.

Na raiz do projeto, ajuste o caminho dos binários do PostgreSQL. Para incluir a verificação automática de contraste e rótulos, defina `AGRICYCLE_AXE_PATH` com o caminho absoluto de `axe.min.js` do axe-core 4.10.3 antes de executar o script.

```powershell
Push-Location Frontend
npm ci
npm test -- --run
npm run build
Pop-Location
.\Frontend\scripts\test-integridade-postgres.ps1 -Homologacao -PgBin 'C:\Program Files\PostgreSQL\17\bin'
Push-Location Backend
mvn "-Dtest=EntregasNavegadorIT" test
mvn "-Dtest=Issue38ExportacoesIntegrationTest,IcvCalc*Test,Issue56ProducaoIntegrationTest" "-Dicv.evidencias=true" test
Pop-Location
```

Execute a conferência de arquivos antes de outra rodada do Playwright, que substitui a saída em `Frontend/test-results/homologacao`. Para uma largura só, combine por exemplo `-Projeto celular` no script com `"-Dicv.projeto=celular"` no Maven. As cópias dos ensaios HTTP ficam em `.scratch/icv-integrado`. Para repetir a regressão geral, use `mvn test` em uma cópia de `Backend` que contenha `pom.xml` e `src`. Alguns testes de layout recriam PDFs de exemplo fora do módulo.

Por padrão os testes Java usam H2. Para repetir a seleção em PostgreSQL, use uma base **vazia e descartável**, exclusiva dos testes, e defina `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` somente no processo de teste. O Flyway cria as tabelas. A seleção de 14 classes usada na primeira rodada foi executada em `Backend` com o comando abaixo.

```powershell
mvn "-Dtest=Issue38ExportacoesIntegrationTest#homologaQueimaEDefensivosAtePdfEIcv+reconciliaInventarioComIcvCalc,IcvCalc*Test,AuditoriaSupervisaoIntegrationTest,Issue33PestLciIntegrationTest,Issue37RevisoesIntegrationTest,Issue56ProducaoIntegrationTest,CorrecaoCicloIntegrationTest,CicloIntegrationTest,Issue35PreviaIntegrationTest" test
```

Para repetir o recálculo no Excel, execute na raiz os dois comandos abaixo. O [procedimento de compatibilidade](../validacao-icvcalc/README.md#como-a-referência-foi-verificada) reinterpreta `IFNA` em cópias temporárias e verifica a preservação do texto das fórmulas. O SHA-256 do arquivo de origem permaneceu `9A2373172FCB05CD200376A93E013AC790FB89EAD97D6DD8E8F96917EDE9F6EC`.

```powershell
powershell.exe -NoProfile -File .\docs\validacao-icvcalc\recalcular.ps1 -ReinterpretarIfna
powershell.exe -NoProfile -File .\docs\validacao-icvcalc\recalcular.ps1 -Integrado -ReinterpretarIfna
```

## Limites

Os dados são sintéticos e as larguras simulam telas no Chrome. A verificação local não atesta medições de campo, acessibilidade integral ou o ambiente de produção. A deposição de N₂O e os destinos de pesticidas seguem as [decisões metodológicas documentadas](../validacao-icvcalc/README.md). Permanece pendente a intenção da ICVCalc para [vinhaça sem teor informado](../validacao-icvcalc/nitrogenio.md#vinhaça-sem-teor-informado). No cenário de 120 m³/ha, a diferença de N₂O direto é de 0,716571 kg em 1 ha. Com o teor de 0,38 kg N/m³ explícito, essa diferença desaparece.
