---
status: superseded by ADR-0020
---

# Inventario tem periodo obrigatorio e cultura opcional

Todo Inventario identifica uma linhagem estavel de avaliacao de exatamente uma Fazenda. Cada Revisao do Inventario possui um periodo obrigatorio; a cultura nao substitui o periodo e funciona como recorte opcional para avaliar todas as culturas existentes no intervalo ou somente uma cultura escolhida.

O periodo da Revisao e definido por data inicial e data final obrigatorias. Um nome como Safra 2025/26 pode ser exibido como identificacao amigavel, mas nao substitui o intervalo exato daquela versao.

Uma Fazenda pode possuir varios Inventarios independentes com periodos total ou parcialmente sobrepostos, inclusive para diferenciar uma avaliacao completa de outra limitada a uma cultura ou finalidade. A interface distingue nome, abrangencia cultural, estado e versao, e nao mescla nem consolida automaticamente esses inventarios.
