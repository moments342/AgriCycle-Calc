# Evidências visuais da issue #46

Capturas reais do Chrome nos testes HTTP/navegador de 26/09/2026. Os arquivos mostram a região “Cálculos deste Ciclo” inteira, capturada diretamente pelo Playwright; por isso suas dimensões podem diferir da janela. Não há montagem ou geração de imagem.

`pendencias-*` mostra a dose ausente; `diagnostico-*` mostra os dados suficientes após corrigir e salvar. Os mesmos testes verificam foco por teclado, retomada, conclusão com 9,45 kg NH₃/ha e consulta histórica sem mudança nos resultados.

| Tela | Modo | Pendências | Dados suficientes |
|---|---|---|---|
| desktop (1440×1000) | Com Talhões, aplicação consolidada | [1216×916](pendencias-desktop-1.png) | [1216×555](diagnostico-desktop-1.png) |
| desktop (1440×1000) | Com Talhões, aplicações distribuídas | [1216×1262](pendencias-desktop-2.png) | [1216×555](diagnostico-desktop-2.png) |
| desktop (1440×1000) | Sem Talhões | [1216×916](pendencias-desktop-3.png) | [1216×555](diagnostico-desktop-3.png) |
| tablet (768×1024) | Com Talhões, aplicação consolidada | [704×941](pendencias-tablet-1.png) | [704×555](diagnostico-tablet-1.png) |
| tablet (768×1024) | Com Talhões, aplicações distribuídas | [704×1312](pendencias-tablet-2.png) | [704×555](diagnostico-tablet-2.png) |
| tablet (768×1024) | Sem Talhões | [704×941](pendencias-tablet-3.png) | [704×555](diagnostico-tablet-3.png) |
| celular (390×844) | Com Talhões, aplicação consolidada | [350×1229](pendencias-celular-1.png) | [350×714](diagnostico-celular-1.png) |
| celular (390×844) | Com Talhões, aplicações distribuídas | [350×1728](pendencias-celular-2.png) | [350×714](diagnostico-celular-2.png) |
| celular (390×844) | Sem Talhões | [350×1229](pendencias-celular-3.png) | [350×714](diagnostico-celular-3.png) |

Inspeção visual: desktop, tablet e celular mostram textos e controles legíveis, com quebra de linha e organização vertical no celular. A ausência de rolagem horizontal também é verificada no teste. Essas capturas não comprovam PostgreSQL nativo, que não foi utilizado; os servidores de teste usam H2 em modo PostgreSQL.

Contrato, matriz, resultados e limites: [issue-46.md](../issue-46.md).
