# Issue #56 — referências de matéria seca e carbono na produção

Implementação local de 13/10/2026, branch `codex/simplificacao-56`. Base `0707c99` da integração `codex/simplificacao-54-66`; fundação pH `39b3de0` preservada. Sem push, PR, fechamento de issue, Trello ou deploy.

## Comportamento entregue

A massa fresca continua sendo uma declaração explícita. Produção é o total colhido em kg/t; produtividade por hectare precisa da área para conversão. A ajuda do Perfil produtivo e de Produção e carbono usa o padrão `AjudaContextual`, por clique, toque e teclado, com Escape e retorno de foco.

O bloco Produção e carbono começa automático, utiliza catálogo congelado de matéria seca e carbono metodológico `0.475` e permite selecionar somente os ajustes desejados. Desativar preserva números, seleção, unidades e fontes antigas. Apagar um ajuste ativo conserva a pendência; Voltar ao automático deselecta somente aquele campo. Zero mantém o retorno ao catálogo/padrão previsto pelos motores existentes.

Culturas sem referência mostram matéria seca necessária mesmo com o modo desligado. Esse dado é persistido separadamente em `fracaoMateriaSecaNecessaria`; um backup inativo não satisfaz essa necessidade. Ao voltar a uma cultura com referência válida, o catálogo prevalece novamente e o dado necessário permanece guardado.

As citações da massa fresca, matéria seca e carbono foram retiradas dos inputs, diagnósticos e preparação dos três caminhos. Fontes históricas permanecem no Documento e em consulta secundária. `FatoresProducao` fornece a mesma decisão a Carbon Uptake, nitrogênio e metais; carbono continua exclusivo da remoção. A assinatura efetiva exclui backups e fontes descritivas, invalidando somente consumidores/dependentes relevantes.

Documento 11 admite migração explícita por campo, preservando pH já convertido, incompletos e modos desativados. Atualizar documento aparece para produção legada também nessa versão. O comando é idempotente e não calcula. Cópia corretiva preserva estados e catálogo congelado sem copiar resultados atuais. PUT de cliente 11 que omite um controle já persistido recebe conflito.

## Critérios e seams públicas

Seams previamente autorizadas: comandos/consultas HTTP reais com H2 descartável e percurso de navegador real. Nenhum teste mutável usa PostgreSQL de desenvolvimento.

| Critério do ticket | Evidência |
| --- | --- |
| Massa fresca explícita, produção total e produtividade | HTTP sem base permanece pendente; base sem citação mantém `9091.500000 kg CO₂`; rótulos/unidades visíveis e ajuda no Perfil |
| MS congelada/carbono metodológico e personalização seletiva | `modoAutomaticoIgnoraFracoesGuardadasSemApagarMetadados`; consulta/execução e resumo concordam |
| Cultura sem referência | `culturaSemReferenciaIgnoraBackupInativoEUsaSomenteDadoNecessarioExplicito`; `20%` necessário da cana produz `2090 kg CO₂` |
| Frações, %, zero, vazio, limites | Casos de zero da #28 e requisitos; selecionado vazio pendente em três consumidores; >100% continua bloqueado |
| Consumidores e atualidade | `fracaoCompartilhadaInvalidaSomenteConsumidoresERecalculaNumerosConhecidos`; MS afeta carbono/nitrato/N₂O/metais, preservando Amônia/NO₂/P/CO₂/LUC |
| Retirar citações sem apagar histórico | Inputs ausentes, GET preserva fontes; Carbon Uptake sem fonte; número válido não é descartado |
| Migração, cópia, consulta e idempotência | Migração 11, conversão incremental com modo desligado, conflito de cliente antigo, finalização/correção sem copiar resultados; histórico oficial intacto |
| Ajuda e acessibilidade | Desktop/tablet/celular, toque/Enter/Escape/retorno de foco; recarga preserva seleção/vazio/valor; nenhum pageerror/overflow na primeira rodada |
| Oráculos independentes | #28, #30 e motores existentes: `9091.5`, `5225`, `1500 kg MS/ha`, `150 mg Cd/ha`; detalhes na matriz comum |

## Validação e evidência preservada

Os ciclos red→green estão em `.scratch/simplificacao-execucao/56` do checkout principal: `red/green-producao`, `red/green-modo`, `red/green-compartilhados`, `red/green-migracao`, `red/green-assinatura`, `red/green-compatibilidade`, `red/green-dado-necessario` e `red-migracao-incremental` (arquivos `.log`). A primeira rodada de navegador passou 3/3 e suas seis capturas estão em `browser-primeiro-green/`.

Validação inicial: HTTP próprio 9/9; regressões corrigidas 33/33 após atualizar somente cinco expectativas do contrato antigo; frontend 141/141 em 28 arquivos, build TypeScript/Vite verde. A suíte final de backend/empacotamento e a rodada final de navegador estão em execução/verificação; o aceite final será registrado antes da entrega.

Junction de dependências: `Frontend/node_modules` aponta para o `Frontend/node_modules` do checkout principal. O registro de limpeza está em `junction.txt`; remover somente a junction após conferir seu alvo, sem apagar o diretório de dependências.

Limites concretos: H2 não certifica PostgreSQL nativo. O build mantém o aviso anterior de chunk >500 kB. Nitrogênio ainda precisa dos parâmetros de resíduos da cultura; matéria seca manual não fabrica um perfil de resíduos. Taxa externa LUC, classificação de CO₂ fóssil e teores analíticos de metais pertencem às suas fatias. Nenhuma consulta de ajuda, requisitos ou histórico recalcula resultado oficial.
