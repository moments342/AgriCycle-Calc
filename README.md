# Agricycle

Aplicação Java 21 / Spring Boot e React / TypeScript para inventários agrícolas. Os contratos do MVP estão em `docs/specs/`, `docs/adr/` e `docs/pesquisa-planilha/`.

## Percurso disponível

A entrada autenticada abre **Meu trabalho**. O Assistente cria e renomeia Projetos, cadastra Fazendas com Região do catálogo e Talhões por quantidade e reencontra esses dados em outra sessão. O Administrador consulta esses cadastros e gerencia contas. **Cálculos anteriores** preserva o acesso ao fluxo P0.3.

O novo percurso de Inventários, Revisões, Ciclos e exportações está sendo implementado pelos demais issues do [mapa #13](https://github.com/moments342/AgriCycle-Calc/issues/13). Esta entrega cadastral não representa o MVP completo. Evidências e limites do cadastro: [issue #21](docs/implementacao/issue-21.md).

## Executar localmente

Requisitos: Java 21 ou superior, Maven 3.8.7 ou superior, Node.js 20 ou superior e PostgreSQL. Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_ADMIN_EMAIL`, `APP_ADMIN_SENHA` e `APP_CORS_ORIGENS` no ambiente local; não publique credenciais.

```powershell
cd Backend
mvn spring-boot:run
```

Em outro terminal:

```powershell
cd Frontend
npm ci
npm run dev
```

Frontend: `http://localhost:5173`. Backend: `http://localhost:8080`. Para outra origem do backend, defina `VITE_API_URL` antes de iniciar o frontend. O Flyway aplica migrações automaticamente; `ddl-auto=validate` verifica o schema.

As migrações V9/V10 acrescentam o novo cadastro sem apagar ou reinterpretar dados P0.3. Não migrar automaticamente produtividade ou cultura legada para Fazenda/Talhão do novo domínio; os dados de produção pertencem aos futuros Ciclos.

## Verificar

```powershell
cd Backend
mvn test
```

```powershell
cd Frontend
npm test -- --run
npm run build
npm run test:e2e
```

O E2E usa Chrome instalado, inicia Vite na porta 15173 e backend na porta 18081, com H2 em memória e contas descartáveis. Não usa a base PostgreSQL de desenvolvimento. `AGRICYCLE_MAVEN` permite indicar o executável Maven; o iniciador também procura distribuições no cache de Maven Wrapper. As portas devem estar livres. Screenshots e traces de falha ficam em `Frontend/test-results/` e não são versionados.
