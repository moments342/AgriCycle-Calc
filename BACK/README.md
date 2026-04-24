# AgriCycle Backend MVP

Backend inicial do MVP em Spring Boot para:

- usuarios
- fazendas
- talhoes
- periodos de cultura
- registros operacionais com itens categorizados
- catalogos basicos para o front

## Rodando

Configure:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

Depois execute com Maven:

```powershell
.\mvnw spring-boot:run
```

## Swagger / OpenAPI

Com o backend rodando, acesse:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Para testar endpoints protegidos no Swagger UI, faça login em `/api/auth/login`, copie o `accessToken`, clique em `Authorize` e informe o token no esquema `bearerAuth`.

## Requisito de runtime

O backend passa a seguir o plano oficial do projeto e agora requer `Java 25`.

Se a maquina ainda estiver com um JDK anterior no `PATH`, o build pode falhar ate que o ambiente seja atualizado para `Java 25`.
