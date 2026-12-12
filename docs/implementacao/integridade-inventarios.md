# Integridade dos inventários ao longo das revisões

## O que muda para quem preenche

Salvar o rascunho registra a edição. Concluir ou recalcular o Ciclo executa os cálculos necessários. Se a avaliação de amônia ficar desatualizada, a prévia retira também NO₂ e N₂O dos totais. O último resultado válido continua disponível para consulta. A finalização fica bloqueada até a atualização dos cálculos.

Quando a confirmação de salvamento se perde, a tela reenvia o mesmo comando e confere a versão vigente no servidor. Se outra aba gravou depois, o usuário compara os dados antes de escolher qual versão manter. Se o Ciclo já foi concluído ou descartado, a tela preserva os campos locais para cópia até o usuário decidir descartá-los e consultar a versão do servidor.

**Limite de recuperação.** Mantenha a aba aberta enquanto houver alterações sem confirmação. Fechar a aba ou perder o processo do navegador pode eliminar campos que ainda estão só na memória. A conferência ocorre no reenvio e nas operações que validam versões. O sistema não sincroniza continuamente todas as abas abertas.

## Casos verificados

| Caso | Conferência |
| --- | --- |
| Mudança de dose no milho em 2 ha | Com ureia de 100 para 200 kg/ha, a emissão de amônia passa de 18,9 para 37,8 kg. Mudam também NO₂, N₂O, nitrato, CO₂ fóssil e metais. A captura de carbono se mantém. |
| Versão antiga do cálculo de amônia | O teste altera apenas a assinatura dessa avaliação no banco descartável. Confere os dependentes na prévia, nos requisitos e na tentativa de finalização. Após o recálculo, a lixiviação de nitrato conserva o resultado anterior. |
| Mudança de cadastro depois da finalização | Na soja, o talhão passa de 2 para 4 ha no cadastro. A revisão corretiva preserva os 2 ha do inventário. Ao alterar a dose de 30 para 60 kg/ha, a emissão de amônia passa de 5,346 para 10,692 kg. O teste compara o resultado original e os bytes dos arquivos PDF e ICV. |
| Revisão corretiva no navegador | O teste renomeia a fazenda pela API, edita a dose na tela e confere a revisão oficial durante a correção. Baixa os dois pares de arquivos e compara os hashes SHA-256 da primeira entrega antes e depois de finalizar a segunda. |
| Interrupção antes da gravação | O primeiro envio de 150 kg/ha é interrompido. A pessoa digita 175 kg/ha. A tentativa seguinte usa a mesma chave para recuperar a primeira edição, grava a segunda com outra chave e reabre o Ciclo com 175 kg/ha. |
| Resposta perdida depois da gravação | O servidor aceita 150 kg/ha, mas a resposta não chega à primeira aba. A segunda salva 200 kg/ha. O reenvio exige comparação, preserva a versão mais recente e não gera uma nova gravação. Após a conclusão na segunda aba, a primeira protege uma edição local de 250 kg/ha e oferece consulta. |

Os dados são sintéticos. Os testes de navegador preparam os cadastros e o documento inicial pela API local. As interrupções atingem requisições específicas do Playwright. As demais chamadas usam o backend e o banco reais. Os tamanhos de tablet e celular são simulações de largura no Chrome. A [validação dos valores contra a ICVCalc](../validacao-icvcalc/README.md) é um ensaio separado.

## Resultado de 12/12/2026

O Chrome concluiu os três percursos em cada uma das três larguras. Os nove testes passaram. Ao final, uma consulta direta ao PostgreSQL 17.5 confirmou 19 migrações, 9 inventários, 12 ciclos e 6 exportações. Uma segunda instância isolada executou os três testes novos de integração do backend e os 22 de compatibilidade de produção da tarefa #56, todos aprovados.

Na seleção de 18 classes com H2, 213 testes passaram. Oito casos de operações agrícolas e resíduos já estavam desativados por decisão de produto. Os testes da tarefa #56 verificam a preservação dos dados antigos e a ausência de influência desses campos nos cálculos ativos. Também passaram os 251 testes do frontend e os seis testes de revisão no Chrome desktop com H2.

## Como repetir

No Windows, use PowerShell com Java 21, Maven, Node.js, as dependências instaladas em `Frontend`, Chrome e os executáveis do PostgreSQL. Deixe livres as portas 15173 e 18081. A partir da raiz do projeto, execute

```powershell
./Frontend/scripts/test-integridade-postgres.ps1 -PgBin 'C:\Program Files\PostgreSQL\17\bin'
```

Omita `-PgBin` se `initdb` estiver no PATH. Para limitar a execução, acrescente `-Projeto desktop`, `-Projeto tablet` ou `-Projeto celular`. O script cria uma instância temporária em 127.0.0.1 com porta e senha próprias. Ao terminar, consulta as migrações e os registros dessa instância, encerra o banco e remove o diretório temporário. Os diagnósticos do Playwright ficam em `Frontend/test-results/integridade`.

Os testes de [correção de Ciclo](../../Backend/src/test/java/com/agricycle/p03/CorrecaoCicloIntegrationTest.java), [exportações](../../Backend/src/test/java/com/agricycle/p03/Issue38ExportacoesIntegrationTest.java), [salvamento](../../Frontend/src/useRascunhoCiclo.test.ts) e [navegador](../../Frontend/tests/revisoes-inventario.spec.ts) registram as verificações. Para executar os testes de serviço e do editor separadamente, use

```powershell
cd Backend
mvn "-Dtest=CorrecaoCicloIntegrationTest,CadeiaNitrogenioIntegrationTest,Issue35PreviaIntegrationTest,Issue37RevisoesIntegrationTest,Issue38ExportacoesIntegrationTest,Issue56ProducaoIntegrationTest" test
cd ../Frontend
npm test -- --run src/useRascunhoCiclo.test.ts
```
