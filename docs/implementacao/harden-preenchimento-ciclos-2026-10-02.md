# Preenchimento de Ciclos: preservação e validação

Correção dos três comportamentos de edição descritos na auditoria de usabilidade de 2 de outubro de 2026. O trabalho parte do checkout local, que já continha outras alterações de interface. Não inclui publicação nem mudanças em cadastros reais.

## Comportamento implementado

- Escolher uma unidade antes do número conserva a medida com `valor: ""`. Apagar o número conserva unidade, escala e fonte nos parâmetros ambientais, carbono, erosão e medidas de metais. Nenhuma dessas edições transforma ausência em zero.
- O resumo apresenta medidas iniciadas sem número, inclusive suas unidades e fontes. O rascunho continua permitindo o preenchimento gradual.
- A erosão persiste `fatoresRegionaisConfirmados: true` somente depois da ação de confirmação. A confirmação pertence ao bloco consolidado ou a cada Talhão. Ela permite completar fatores ausentes com a referência congelada da Revisão.
- O diálogo mostra valores manuais, valores regionais, padrões metodológicos e suas origens. Conserva ajustes manuais por padrão. Substituí-los exige marcar a opção correspondente e confirmar. Limpar o contexto de erosão também exige confirmação; cancelar conserva o documento.
- O backend exige o indicador antes de resolver um fator regional. Uma medida manual iniciada e apagada permanece pendente, mesmo com a confirmação regional registrada. Medição explícita de zero e fatores inteiramente manuais continuam seguindo suas regras existentes.
- Os campos decimais compartilham mensagens, associação de ajuda/erro por `aria-describedby`, `aria-invalid`, formato sem separadores de milhares, limite de 18 dígitos inteiros, escala do campo e limites aplicáveis. Aceitam vírgula ou ponto decimal sem arredondar o texto. PestLCI conserva até 12 casas. Valores nulos retornados pela API aparecem vazios.

## Compatibilidade dos dados

O indicador opcional é uma extensão aditiva do bloco de erosão. Ausência do indicador, `null`, `false` e o objeto legado `{}` não comprovam uma confirmação explícita. Novos cálculos que precisem da referência regional exigem a confirmação; não se inventa consentimento para dados antigos. Os documentos e snapshots históricos não são reescritos. A versão do adaptador passa de `ciclo-erosao-v1` para `ciclo-erosao-v2`.

As fórmulas e os padrões científicos dos motores continuam existentes. A mudança de backend restringe a seleção implícita da referência regional e o uso de medidas de erosão iniciadas sem número. A persistência segue o documento agrícola e o fluxo de autosave existente.

## Verificação

Testes de navegador usam Chrome, viewports de computador e celular, Vite em 15173 e backend H2 em memória em 18081. As contas, Fazendas, Inventários e Ciclos são fictícios. A conferência de persistência usa novas consultas HTTP ao documento salvo e retomada após recarregar a página.

Os cenários novos cobrem unidade antes do valor; edição, apagamento e redigitação; conservação de fontes; texto inválido persistido e identificado no campo; valores nulos; casas decimais e limites; cancelamento e confirmação de substituição/limpeza; confirmação independente por Talhão; e precisão de PestLCI.

O teste HTTP `Issue30ErosaoIntegrationTest` cobre também a recusa da conclusão de documentos com bloco legado vazio, indicador falso, medida apagada ou texto inválido, conferindo que os dados permanecem salvos e que não foram gerados resultados. Os cenários numéricos existentes de fósforo e metais continuam como oráculos independentes.

O detector estático Impeccable não apontou achados nos componentes TSX examinados. Indicou duas bordas laterais preexistentes em `ciclos.css`, fora desta correção. Esta verificação não certifica WCAG integral, leitores de tela, dispositivos físicos ou PostgreSQL nativo.

Resultados finais:

- `npm run build`: aprovado.
- `npm test -- --run`: 123 testes aprovados, em 24 arquivos.
- Maven, `-Dtest=Issue30ErosaoIntegrationTest test`: 32 testes HTTP aprovados, sem falhas ou testes ignorados.
- Playwright: 50 cenários distintos aprovados em computador e celular, abrangendo preenchimento numérico, erosão/metais, carbono, operações, PestLCI, queima e resíduos. As expectativas antigas do teste de PestLCI foram atualizadas para o erro associado ao controle; o teste novo de metais passou a localizar o seletor pelo nome acessível e aguardar a criação das entradas pelo autosave. Os cenários afetados foram repetidos após as correções.
- Conferida também a validação de uma medida persistida com escala 2: três casas são sinalizadas, duas casas são aceitas e a escala original permanece salva.
- `git diff --check` nos arquivos rastreados envolvidos: sem erros de whitespace.

Capturas inspecionadas: [validação no computador](../auditorias/evidencias-harden-2026-10-02/validacao-desktop.png), [validação no celular](../auditorias/evidencias-harden-2026-10-02/validacao-celular.png), [confirmação no computador](../auditorias/evidencias-harden-2026-10-02/confirmacao-desktop.png) e [confirmação no celular](../auditorias/evidencias-harden-2026-10-02/confirmacao-celular.png).
