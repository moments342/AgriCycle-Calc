# Protótipo descartável - fluxo de Inventário

Protótipo throwaway do novo fluxo de inventário do Agricycle. O Assistente técnico navega de Projetos para as Fazendas sob sua responsabilidade, entra no ambiente isolado de uma Fazenda, prepara um novo Inventário e conclui um Ciclo produtivo no modo com Talhões.

Esta fatia usa somente dados simulados e demonstra:

- nome, intervalo obrigatório e abrangência cultural do Inventário;
- modos com Talhões e sem Talhões;
- seleção e cadastro inline de Talhões permanentes da Fazenda;
- contexto ambiental regional apresentado uma única vez, com ajuste opcional;
- troca tardia de modo com confirmação e reinício do conteúdo dependente;
- chegada direta à criação do primeiro Ciclo produtivo;
- escolha explícita de um Talhão participante para o Ciclo;
- percurso local de identificação, produção, insumos e conclusão;
- orientação localizada para datas fora do período do Inventário;
- conclusão bloqueada somente por campos obrigatórios;
- próximos passos para outro ciclo, conclusão do Talhão ou encerramento do cadastro.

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

Nome, período, abrangência, cultura, modo, Talhões selecionados, ajustes ambientais e o rascunho do Ciclo também são preservados na URL. Um deep link incompleto não permite contornar os campos obrigatórios.

## Testar

```powershell
npm test
```

O teste de aceitação usa o Chrome local para percorrer a seam pública no navegador.
