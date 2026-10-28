# Protótipo descartável — etapa produtiva unificada

Pergunta do protótipo:

> Qual estrutura torna mais claro preencher **Sistema produtivo + Produção e área** como uma única etapa no fluxo guiado por talhão?

Todas as variações preservam a linguagem visual escolhida da antiga variação A.

- `A — Ficha unificada`: formulário contínuo, com sistema antes dos números de produção.
- `B — Dupla confirmação`: sistema e produção aparecem lado a lado e possuem estados próprios.
- `C — Ciclos produtivos`: verão, inverno e cobertura reúnem contexto produtivo e produção.

Na variação C, `Operações agrícolas` foi removida da jornada. O fluxo passa diretamente de `Insumos agrícolas` para `Parâmetros ambientais`, totalizando 9 etapas. As variações A e B preservam as 10 etapas originais para comparação.

## Executar

```powershell
cd C:\Users\User\Desktop\AGRICYCLE\SOFTWARE\prototype-front-flow-a
npm run dev
```

Abra `http://127.0.0.1:4179/?variant=A&screen=productive`.

Use o seletor inferior ou as teclas `←` e `→` para alternar as hipóteses.

Este código não possui backend, não persiste dados e deve ser apagado depois que a estrutura vencedora for registrada em `NOTES.md`.
