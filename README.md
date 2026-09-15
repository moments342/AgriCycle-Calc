# Agricycle

Aplicação Java 21 / Spring Boot e React / TypeScript para inventários agrícolas. Os contratos do MVP estão em `docs/specs/`, `docs/adr/` e `docs/pesquisa-planilha/`.

## Percurso disponível

A entrada autenticada abre **Meu trabalho**. O Assistente cria e renomeia Projetos, cadastra Fazendas com Região do catálogo e Talhões por quantidade e reencontra esses dados em outra sessão. O Administrador consulta esses cadastros e gerencia contas. **Cálculos anteriores** preserva o acesso ao fluxo P0.3.

Dentro da Fazenda, o Assistente prepara Inventários com período, organização com ou sem Talhões e contexto ambiental. Cada Inventário nasce com sua primeira Revisão em rascunho, preserva seus dados e pode ser reaberto pela Fazenda ou por Meu trabalho. As cópias de cadastros, fatores e catálogos permanecem independentes de alterações posteriores. Evidências e limites: [cadastro #21](docs/implementacao/issue-21.md) e [preparação #22](docs/implementacao/issue-22.md).

Os Ciclos em rascunho possuem Documento agrícola versionado, autosave, retomada, etapas e entradas com identidade estável e cópia independente de etapas. O preenchimento aceita incompletude, preserva decimais e exige reconciliação explícita em conflitos entre abas. Evidências e limites: [Ciclos #23](docs/implementacao/issue-23.md).

Projetos, Fazendas e Inventários podem ser arquivados e restaurados, com resolução de nomes e bloqueio efetivo de edição. Fazendas mudam entre Projetos do mesmo responsável; Talhões podem ser editados e só são excluídos se nunca referenciados. Desativação de conta preserva os dados e bloqueia suas mutações. Evidências: [organização #24](docs/implementacao/issue-24.md).

Cálculos multimotor, conclusão, finalização e exportações desse percurso seguem os demais issues do [mapa #13](https://github.com/moments342/AgriCycle-Calc/issues/13). O preenchimento entregue não representa o MVP completo.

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

As migrações V9/V10 acrescentam o novo cadastro, V11 acrescenta Inventários/Revisões e V12 acrescenta Ciclos, histórico de Documentos e pontos de retomada, sem apagar ou reinterpretar dados P0.3. Não migrar automaticamente produtividade ou cultura legada para Fazenda/Talhão do novo domínio; os dados de produção pertencem aos Ciclos.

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
