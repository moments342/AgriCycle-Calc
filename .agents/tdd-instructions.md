# Instrucoes de TDD para este projeto

Use este arquivo como guia operacional sempre que eu trabalhar no Agricycle com TDD.

## Principio central

Trabalhar em ciclos pequenos: escolher um comportamento observavel, escrever um teste que falha, implementar o minimo para passar e so entao revisar a qualidade do codigo. O teste deve descrever o contrato do produto, nao a estrutura interna usada para entregar esse contrato.

## Antes de escrever qualquer teste

- Identificar o ponto publico que sera testado: endpoint HTTP, metodo de service usado como contrato, componente de UI, fluxo de usuario ou motor de calculo exposto.
- Confirmar com o usuario quais pontos publicos devem receber testes quando houver mais de uma opcao razoavel.
- Localizar a fonte de verdade do comportamento esperado: MD em `docs/pesquisa-planilha`, regra de negocio ja validada, exemplo numerico conhecido, contrato de API ou bug report.
- Definir o comando de teste mais estreito possivel para o ciclo atual.
- Evitar escrever uma bateria grande de testes antes de ter o primeiro ciclo funcionando.

## Ciclo red, green, review

1. Red: criar um unico teste para um comportamento especifico e rodar esse teste para ver a falha correta.
2. Green: implementar apenas o necessario para esse teste passar.
3. Review: com os testes verdes, melhorar nomes, duplicacao e desenho interno sem alterar comportamento. Rodar novamente os testes relevantes.

## Como um bom teste deve parecer

- Testa comportamento observavel por uma interface publica.
- Tem nome de especificacao, por exemplo: `calcula amonia de ureia em clima quente alto`.
- Usa entradas pequenas, claras e representativas.
- Usa valores esperados independentes da implementacao. Para calculos, preferir literais vindos dos MDs, exemplos validados ou contas registradas previamente.
- Evita snapshots amplos quando uma assercao direta comunica melhor a regra.
- Mantem uma intencao principal por teste. Pode ter mais de uma assercao quando elas verificam o mesmo resultado comportamental.

## O que evitar

- Testar metodos privados, detalhes de persistencia ou chamadas internas como se fossem contrato.
- Mockar classes e modulos internos do proprio projeto.
- Recalcular o valor esperado com a mesma formula do codigo testado.
- Criar testes horizontais demais, cobrindo toda uma arquitetura imaginada antes do primeiro comportamento real passar.
- Adicionar implementacao especulativa para testes que ainda nao existem.
- Excluir testes que não passarem.

## Mocks e dependencias externas

Mockar somente bordas do sistema quando necessario:

- APIs externas.
- Tempo, aleatoriedade e filesystem.
- Banco de dados apenas quando o custo de um banco de teste for alto. Para o backend Spring, preferir H2 ou infraestrutura de teste real quando viavel.

Nao mockar dominio proprio, services internos, calculators ou repositories apenas para observar chamadas. Se o comportamento importa, verificar pela interface publica que o usuario ou o chamador real usaria.

## Preferencias neste repositorio

- Backend Java/Spring Boot: priorizar testes JUnit via Maven em `Backend/src/test`, usando H2 quando o fluxo envolver persistencia.
- Motores de calculo: testar com exemplos numericos pequenos e literais, vindos dos MDs ou de evidencias ja validadas.
- APIs: preferir testes de fluxo por endpoint quando a regra atravessar controller, service, persistencia e serializacao.
- Frontend Vite/React: hoje o projeto nao tem runner de teste configurado. Antes de adicionar um, propor o menor setup coerente com o stack e com o fluxo que precisa ser protegido.

## Comandos conhecidos

- Backend: rodar Maven a partir de `Backend` com `mvn test` ou o wrapper/local Maven disponivel no ambiente.
- Frontend: `npm run build` valida TypeScript e build, mas nao substitui testes de comportamento.

## Regra de parada

Um ciclo so termina quando:

- O teste novo falhou pelo motivo esperado.
- A implementacao minima fez o teste passar.
- Os testes relevantes continuam verdes.
- A mudanca ficou explicavel em termos do comportamento protegido.
