# Evidências da issue #45

Capturas do Chrome com dados criados pela API pública e persistidos pelo Spring, em 25/09/2026. Os usuários e registros são fixtures locais. Banco: H2 2.3.232 em modo PostgreSQL, com migrações Flyway. Não foi executada validação em PostgreSQL nativo.

## Capturas

Os arquivos `lista-{tela}.png`, `consulta-{tela}.png`, `edicao-{tela}.png`, `execucao-{tela}.png` e `amonia-edicao-{tela}.png` correspondem a:

| Tela | Viewport do teste |
| --- | --- |
| desktop | 1440 × 1000 |
| tablet | 768 × 1024 |
| celular | 390 × 844 |

As capturas são de página inteira: a largura é a do viewport, e a altura pode excedê-lo. O teste verifica que a página não tem transbordamento horizontal na consulta, nas edições e após salvar.

## Comparação visual e acessibilidade

Referência: [variante A aprovada](../evidencias-issue44/referencia-productive-desktop.png) e shell atual de Meu trabalho. Foram mantidos cabeçalho, navegação ativa, fundo verde claro, superfícies brancas, títulos com Georgia, controles e botão verde. O acervo usa lista e detalhe próprios; não reproduz as dez etapas do cadastro de um novo Inventário.

Desktop apresenta registros em linhas e formulário em duas colunas; tablet mantém duas colunas de campos e reorganiza lista/contexto; celular apresenta uma coluna e quebra textos de identificação. A memória extensa do cálculo fica sob expansão explícita, preservando o acesso aos dados.

Teclado: consulta por Enter, foco no registro selecionado, no título do editor e na busca ao voltar; o link “Ir para o conteúdo” foca o título e conserva o ID no endereço. Campos têm rótulos associados e unidades. Listas vazias de amônia exigem confirmação explícita de ausência. Testado no Chrome; não é certificação de todos os leitores de tela.

Contrastes calculados pela luminância relativa sRGB das cores utilizadas:

| Par | Razão |
| --- | ---: |
| Texto principal `#17322d` / branco | 13,72:1 |
| Texto secundário `#526b63` / branco | 5,77:1 |
| Texto secundário / fundo `#f3f7f4` | 5,33:1 |
| Texto branco / botão `#1d6b54` | 6,40:1 |
| Texto principal / orientação `#e8f0e8` | 11,80:1 |
| Borda `#789087` / campo `#fbfcfa` | 3,32:1 |
| Foco `#165dbe` / branco | 6,28:1 |
| Erro `#9d302b` / fundo `#ffebe7` | 6,33:1 |

## Reprodução

No diretório `Backend`: `mvn test` (neste ambiente, Maven 3.9.9 do cache local).

No diretório `Frontend`:

```text
npm test -- --run
npm run build
npm run test:e2e -- tests/calculos-anteriores.spec.ts tests/meu-trabalho.spec.ts tests/preenchimento-flow-a.spec.ts
```

O Playwright inicia Spring em `127.0.0.1:18081` e Vite em `127.0.0.1:15173`. As respostas bem-sucedidas vêm da API real. A falha recuperável aborta uma requisição na borda HTTP; o teste também retém temporariamente o POST seguinte para verificar proteção durante o salvamento.

O documento [issue-45.md](../issue-45.md) registra contratos, fontes numéricas, limites e resultado final das verificações.
