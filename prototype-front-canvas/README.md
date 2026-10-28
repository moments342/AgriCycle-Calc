# Protótipo descartável — novo fluxo Agricycle

Pergunta do protótipo: **como o possível novo fluxo do `Front-End.canvas` pode se comportar visualmente quando talhões passam a organizar a coleta e os resultados?**

Três variações estruturais vivem na mesma página e podem ser alternadas por `?variant=`:

- `A` — Jornada guiada: wizard linear, com contexto e resumo lateral.
- `B` — Central de talhões: mapa/lista e operação orientada pelo território.
- `C` — Mesa de inventário: matriz densa para comparar cobertura e pendências.

## Executar

```powershell
cd C:\Users\User\Desktop\AGRICYCLE\SOFTWARE\prototype-front-canvas
npm run dev
```

Abra `http://127.0.0.1:4178`.

Use as setas do seletor inferior ou as teclas `←` e `→` para trocar de variação. A URL mantém a variação e a tela atual.

Todo o conteúdo é simulado e vive apenas em memória. Este diretório não importa nem altera arquivos de `Frontend/` ou `Backend/`.
