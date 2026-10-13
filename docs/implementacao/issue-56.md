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
| Ajuda e acessibilidade | Desktop/tablet/celular, toque/Enter/Escape/retorno de foco; recarga preserva seleção/vazio/valor; foco vindo da pendência, ajuda sem mutação, nenhum pageerror/overflow nos percursos instrumentados |
| Oráculos independentes | #28, #30 e motores existentes: `9091.5`, `5225`, `1500 kg MS/ha`, `150 mg Cd/ha`; detalhes na matriz comum |

## Validação e evidência preservada

Os ciclos red→green estão em `.scratch/simplificacao-execucao/56` do checkout principal: `red/green-producao`, `red/green-modo`, `red/green-compartilhados`, `red/green-migracao`, `red/green-assinatura`, `red/green-compatibilidade`, `red/green-dado-necessario` , `red-migracao-incremental` e `red/green-zero-necessario-destino` (arquivos `.log`). A primeira rodada de navegador passou 3/3 e suas seis capturas estão em `browser-primeiro-green/`.

Validação final:

- Backend: **122/122 em 12 suítes**, zero falhas/erros/skips; `backend-final-package.log` e `backend-counts.json`, com oráculos de Carbon Uptake, nitrato e metais. Após a correção pontual do destino do zero sem referência, a rodada focal concluída confirmou **50/50 em 5 suítes**; inclui os **10/10 casos HTTP próprios** e as consultas dos consumidores afetados, em `green-zero-necessario-destino.log`.
- Frontend: **141/141 em 28 arquivos**, build TypeScript/Vite verde; `frontend-unit.log` e `build-frontend.log`.
- Navegador real: **27/27**, nove cenários em cada classe desktop (1440 px), tablet (768 px) e celular (390 px), em `browser-final-corrigido.log`. Abrange culturas com/sem referência, zero/vazio/inválido, seleção/alternância/reload, dado necessário distinto do backup, foco vindo da pendência, ajuda por toque e teclado, migração explícita de Documento 11 e cálculos com/sem Talhões/distribuídos. Capturas preservadas em `browser-final-capturas/`; os traces da rodada interrompida estão separados em `browser-interrompido/`.
- Inspeção visual em duas rodadas limitadas confirmou campos/unidades/erros visíveis e preservação da identidade existente. O detector (`impeccable-detect.json`) registrou somente duas bordas de faixas anteriores à mudança, confirmadas na base `0707c99`; não foram tratadas como defeito novo deste ticket.
- `git diff --check` verde. Integração `b9b2b0d` incluída pelo merge `ea5b5bd`, que acrescentou somente documentação. Portas 18081/15173 liberadas e ausência de listeners confirmada ao fim do navegador.

A rodada inicial de regressões encontrou cinco expectativas antigas de citação/diagnóstico/texto; elas foram atualizadas para o contrato aprovado, preservando os cenários e seus oráculos. A primeira rodada final de navegador foi interrompida após duas esperas de seletores; os traces mostraram uma seleção que precisava do nome acessível do combobox e uma consulta aberta antes de aguardar a migração. A rodada corrigida completa passou 27/27. Nenhum teste foi removido.

Junction de dependências: `Frontend/node_modules` aponta para o `Frontend/node_modules` do checkout principal. O registro de limpeza está em `junction.txt`; remover somente a junction após conferir seu alvo, sem apagar o diretório de dependências.

Limites concretos: H2 não certifica PostgreSQL nativo. O build mantém o aviso anterior de chunk >500 kB. Nitrogênio ainda precisa dos parâmetros de resíduos da cultura; matéria seca manual não fabrica um perfil de resíduos. Taxa externa LUC, classificação de CO₂ fóssil e teores analíticos de metais pertencem às suas fatias. Nenhuma consulta de ajuda, requisitos ou histórico recalcula resultado oficial.
