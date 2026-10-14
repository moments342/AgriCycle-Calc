# Issue 57 — Aplicações, composições e CO₂ fóssil

13/10/2026 · Implementação local autorizada pela spec #53. Base `48334f1` (#54/#56/#58/#59). Sem publicação externa.

## Comportamento

Citações de composição manual, teor de N da vinhaça/esterco e classificação de CO₂ fóssil foram retiradas do preenchimento e de seus consumidores. Fontes antigas permanecem armazenadas e em consulta secundária. O overview mantém teores e massas sem exigir citação. Catálogo congelado prevalece sobre backup manual, inclusive vazio ou inválido; não há override novo.

Vinhaça usa automaticamente `0.38 kg N/m³`. Seu controle de personalização separa modo, seleção e número guardado. Ajuste ativo vazio mantém pendência, zero manual continua zero, desativação/retorno ao automático conserva backup e origem antiga. Diagnóstico, preparação, overview e assinatura usam `FatoresAplicacoes`. NPK fora do catálogo, N total do esterco e densidade não recebem defaults fictícios; grupo/tipo, sazonalidade, quantidade/unidade e classificação continuam necessários. TAN não determina N total.

Migração explícita em Documento 11 e cópia preservam incompletos, fontes e estado; cliente antigo 11 não apaga controle persistido. Assinaturas excluem fontes e backups inativos. Ajuda acessível por clique/toque/teclado reutiliza `AjudaContextual`.

## Verificação em curso

HTTP/H2 descartável: oito testes próprios passaram na primeira rodada focal. A rodada executou 56 testes; um antigo esperava escolha obrigatória de origem de N da vinhaça e foi ajustado para o padrão automático, mantendo a pendência sazonal. A confirmação e união final estão em andamento. Frontend: 141 testes em 28 arquivos e primeiro build TypeScript/Vite verdes. Evidências em `.scratch/simplificacao-execucao/57/` do checkout principal.

Os ciclos red/green públicos cobrem citações, catálogo com backup inválido, vinhaça automática/manual zero, assinatura efetiva e fonte ausente no payload. Nenhuma chamada usa PostgreSQL de desenvolvimento. Evidência H2 não certifica PostgreSQL nativo.

Navegador real nas três larguras e empacotamento final serão registrados antes da entrega. `Frontend/node_modules` é junction para o checkout principal; na limpeza remover somente o vínculo.
