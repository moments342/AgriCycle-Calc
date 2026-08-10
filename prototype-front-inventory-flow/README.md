# Protótipo descartável - ambiente da Fazenda

Primeira fatia do novo fluxo de inventário do Agricycle. O Assistente técnico navega de Projetos para as Fazendas sob sua responsabilidade e entra no ambiente isolado de uma Fazenda.

## Executar

```powershell
cd C:\Users\User\Desktop\AGRICYCLE\SOFTWARE\prototype-front-inventory-flow
npm run dev
```

Abra `http://127.0.0.1:4182`.

O protótipo usa somente arquivos locais e dados simulados. Não chama backend, banco de dados, fontes ou serviços externos.

## Testar

```powershell
npm test
```

O teste de aceitação usa o Chrome local para percorrer a seam pública no navegador.
