# Protótipo descartável - fluxo de Inventário

Protótipo throwaway do novo fluxo de inventário do Agricycle. O Assistente técnico navega de Projetos para as Fazendas sob sua responsabilidade, entra no ambiente isolado de uma Fazenda, prepara um novo Inventário e conclui Ciclos produtivos nos modos com e sem Talhões.

Esta fatia usa somente dados simulados e demonstra:

- nome, intervalo obrigatório e abrangência cultural do Inventário;
- modos com Talhões e sem Talhões;
- seleção e cadastro inline de Talhões permanentes da Fazenda;
- contexto ambiental regional apresentado uma única vez, com ajuste opcional;
- pH, argila, carbono orgânico e erodibilidade ajustáveis por Talhão ou no Inventário sem Talhões;
- reutilização visível do contexto de solo no percurso de cada Ciclo;
- troca tardia de modo com confirmação e reinício do conteúdo dependente;
- chegada direta à criação do primeiro Ciclo produtivo;
- escolha explícita de um Talhão participante para o Ciclo;
- percurso local de identificação, produção, insumos e conclusão;
- orientação localizada para datas fora do período do Inventário;
- conclusão bloqueada somente por campos obrigatórios;
- próximos passos para outro ciclo, conclusão do Talhão ou encerramento do cadastro.
- percurso sem Talhões ligado diretamente à Fazenda, sem seletor ou ação territorial;
- um único Ciclo representando toda a área produtiva considerada;
- culturas do mesmo período preenchidas em Ciclos separados;
- área, produção, umidade e insumos preservados de forma independente por Ciclo;
- ausência de rateio automático ou preenchimento herdado entre culturas;
- intervalos sobrepostos aceitos com escolha obrigatória entre consórcio na mesma área e áreas separadas;
- ocupação simultânea preservada na URL e nos resumos dos Ciclos envolvidos;
- sete Etapas agrícolas selecionáveis dentro do Ciclo, com vários insumos simulados por etapa;
- cópia explícita de uma Etapa para outros Ciclos ou Talhões compatíveis, mantendo cada destino independente;
- salvamento automático local com indicação discreta e retomada exata do Ciclo e da subseção;
- Visão geral opcional com estados não iniciado, em preenchimento e concluído, além do atalho para a primeira pendência obrigatória;
- conclusão com escolhas diretas para outro Ciclo no mesmo Talhão, próximo Talhão participante ou encerramento;
- próximos passos sem Talhões para adicionar outro Ciclo ou encerrar o cadastro.
- Resultados parciais acessíveis durante o preenchimento, com contagem explícita de Ciclos incluídos e pendências;
- leitura consolidada da Fazenda por cultura, Talhão quando aplicável e Ciclo produtivo;
- métricas mock claramente identificadas como demonstrativas, sem cálculo real de ICV;
- relatório final e prévia de ICV bloqueados até todos os recortes aplicáveis estarem concluídos;
- Centro de Exportação único para PDF e ICV simulados, com escopo e módulos configuráveis;
- Inventário finalizado somente leitura e correção por nova Revisão, preservando o histórico anterior.

## Executar

```powershell
cd C:\Users\User\Desktop\AGRICYCLE\SOFTWARE\prototype-front-inventory-flow
npm run dev
```

Abra `http://127.0.0.1:4182`.

O protótipo usa somente arquivos locais e dados simulados. Não chama backend, banco de dados, fontes ou serviços externos.

## Estados revisáveis por URL

Exemplos de deep links:

```text
http://127.0.0.1:4182/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=identity
http://127.0.0.1:4182/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=scope&inventory=Inventario+demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02
http://127.0.0.1:4182/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=context&inventory=Soja+2026&start=2026-01-01&end=2026-12-31&scope=specific&crop=Soja&mode=without-plots
http://127.0.0.1:4182/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Soja+2026&start=2026-01-01&end=2026-12-31&scope=specific&crop=Soja&mode=without-plots
http://127.0.0.1:4182/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario+demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao+2026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180&cycleProduction=612&cycleStep=conclusion
```

Nome, período, abrangência, cultura, modo, Talhões selecionados, ajustes ambientais, o rascunho atual e os Ciclos concluídos também são preservados na URL. Durante o preenchimento, a URL completa é salva no `localStorage` do navegador para permitir a reabertura do mesmo ponto; não há persistência remota. Um deep link incompleto não permite contornar os campos obrigatórios.

## Testar

```powershell
npm test
```

O teste de aceitação usa o Chrome local para percorrer a seam pública no navegador. A suíte inclui dois tracer bullets completos, um com Talhões e outro sem Talhões, partindo de Projetos e chegando a Resultados, Exportações e Revisão. Também cobre todos os controles visíveis, retomada, sobreposição, cópia de Etapas, movimento reduzido, foco, contraste e os viewports de trabalho de 1440 × 1000 e 760 × 900.

## Registrar as capturas da issue #11

```powershell
npm run capture:issue-11
```

O comando inicia uma instância temporária em `127.0.0.1:4186`, usa somente o Chrome e os arquivos locais e grava 12 PNGs em `evidence/issue-11/`. Para cada modo territorial, as capturas registram:

1. preparação;
2. Ciclo produtivo;
3. insumos;
4. prévia parcial;
5. resultado consolidado;
6. Centro de Exportação.

Os nomes começam com `com-talhoes-` ou `sem-talhoes-`, permitindo revisar lado a lado a presença ou a ausência correta da camada territorial.
