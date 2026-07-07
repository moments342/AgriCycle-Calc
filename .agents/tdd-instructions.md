# Instrucoes de TDD para este projeto

Use este arquivo como guia operacional sempre que eu trabalhar no Agricycle com TDD.

## Principio central

Trabalhar em ciclos pequenos: escolher um comportamento observavel, escrever um teste que falha, implementar o minimo para passar e so entao revisar a qualidade do codigo. O teste deve descrever o contrato do produto, nao a estrutura interna usada para entregar esse contrato.

## Antes de escrever qualquer teste

- Ler `CONTEXT.md`, ADRs e documentos locais da area tocada, se existirem, para usar a linguagem do dominio e respeitar decisoes ja tomadas.
- Identificar a seam publica que sera testada: endpoint HTTP, metodo de service usado como contrato, componente de UI, fluxo de usuario, mapper exposto, SDK de API ou motor de calculo exposto.
- Escrever explicitamente quais seams estao sob teste antes de criar o teste.
- Confirmar com o usuario as seams quando houver mais de uma opcao razoavel ou quando a fronteira publica ainda nao estiver combinada. Nao escrever teste em seam nao confirmada.
- Localizar a fonte de verdade do comportamento esperado: MD em `docs/pesquisa-planilha`, regra de negocio ja validada, exemplo numerico conhecido, contrato de API ou bug report.
- Definir o comando de teste mais estreito possivel para o ciclo atual.
- Evitar escrever uma bateria grande de testes antes de ter o primeiro ciclo funcionando.

## Ciclo red, green

1. Red: criar um unico teste para um comportamento especifico e rodar esse teste para ver a falha correta.
2. Green: implementar apenas o necessario para esse teste passar.

Depois do green, pode haver uma etapa curta de revisao: melhorar nomes, remover duplicacao obvia e checar clareza sem alterar comportamento. Refatoracao maior nao faz parte do loop red/green; ela deve virar uma etapa separada, com testes ja verdes e escopo proprio.

## Como um bom teste deve parecer

- Testa comportamento observavel por uma interface publica.
- Tem nome de especificacao, por exemplo: `calcula amonia de ureia em clima quente alto`.
- Usa entradas pequenas, claras e representativas.
- Usa valores esperados independentes da implementacao. Para calculos, preferir literais vindos dos MDs, exemplos validados ou contas registradas previamente.
- Evita snapshots amplos quando uma assercao direta comunica melhor a regra.
- Mantem uma intencao principal por teste. Pode ter mais de uma assercao quando elas verificam o mesmo resultado comportamental.
- Sobrevive a refatoracoes internas porque observa resultado pela seam publica, nao pela estrutura interna.

## O que evitar

- Testar metodos privados, detalhes de persistencia ou chamadas internas como se fossem contrato.
- Mockar classes e modulos internos do proprio projeto.
- Recalcular o valor esperado com a mesma formula do codigo testado.
- Criar testes horizontais demais, cobrindo toda uma arquitetura imaginada antes do primeiro comportamento real passar.
- Adicionar implementacao especulativa para testes que ainda nao existem.
- Excluir testes que não passarem.
- Verificar detalhes por caminhos laterais quando a propria seam publica poderia provar o comportamento.

## Mocks e dependencias externas

Mockar somente bordas do sistema quando necessario:

- APIs externas.
- Tempo, aleatoriedade e filesystem.
- Banco de dados apenas quando o custo de um banco de teste for alto. Para o backend Spring, preferir H2 ou infraestrutura de teste real quando viavel.
- `fetch` ou clientes HTTP no frontend quando o contrato testado for o SDK de API.

Nao mockar dominio proprio, services internos, calculators ou repositories apenas para observar chamadas. Se o comportamento importa, verificar pela interface publica que o usuario ou o chamador real usaria.

Ao criar clientes de borda, preferir funcoes especificas por operacao (`salvarEntradaAmonia`, `calcular`, `listarCadastros`) em vez de um fetch generico exposto para toda a aplicacao. Isso deixa os testes da borda mais simples e evita mocks com logica condicional.

## Preferencias neste repositorio

- Backend Java/Spring Boot: priorizar testes JUnit via Maven em `Backend/src/test`, usando H2 quando o fluxo envolver persistencia.
- Motores de calculo: testar com exemplos numericos pequenos e literais, vindos dos MDs ou de evidencias ja validadas.
- APIs: preferir testes de fluxo por endpoint quando a regra atravessar controller, service, persistencia e serializacao.
- Frontend Vite/React: usar Vitest para testes de comportamento em TypeScript puro quando a seam for mapper, SDK de API ou regra de estado isolada. Para UI, adicionar teste de componente apenas quando o comportamento visual/interativo justificar esse custo.
- Build do frontend valida TypeScript e integracao de empacotamento, mas nao substitui teste comportamental.

## Comandos conhecidos

- Backend: rodar Maven a partir de `Backend` com `mvn test` ou o wrapper/local Maven disponivel no ambiente.
- Frontend: rodar `npm test -- --run` a partir de `Frontend` para Vitest.
- Frontend build: rodar `npm run build` a partir de `Frontend` para validar TypeScript e empacotamento.

## Regra de parada

Um ciclo so termina quando:

- O teste novo falhou pelo motivo esperado.
- A implementacao minima fez o teste passar.
- Os testes relevantes continuam verdes.
- A mudanca ficou explicavel em termos do comportamento protegido.
