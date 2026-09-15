# Issue #21: Projetos e Fazendas em Meu trabalho

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/21.

Estado: implementação, 11 critérios de aceite, verificações locais e revisão final concluídos em 15/09/2026. A publicação e o encerramento são conferidos no issue vinculado acima.
Base da revisão: `f1964887535b001f5037a7f266855b88020c331a`.

## Fronteiras e validação

O issue estabelece testes pela fronteira pública HTTP e percursos de navegador real. Os incrementos usam `MeuTrabalhoIntegrationTest` com servidor HTTP Spring e banco H2 real, sem mocks de domínio. A interface foi verificada no navegador em desktop, tablet e 390 px. Testes focalizados acompanharam os incrementos, com checagem TypeScript, compilação e suítes completas ao final. A revisão usa dois subagentes independentes (Standards e Spec), ambos GPT-5.6 Luna, effort Max, antes do commit de entrega.

## Critérios de aceite

- [x] Autenticação existente, senha temporária, expiração, saída e entrada em Meu trabalho.
- [x] Criar, listar e renomear Projeto, responsável imutável, nomes ativos únicos normalizados por Assistente.
- [x] Persistência entre sessões e isolamento entre Assistentes.
- [x] Administrador somente leitura, verificado no servidor.
- [x] Interface aprovada; vazio, carregamento, erro e conflito; percurso HTTP e navegador.
- [x] Fazenda com Produtor opcional, áreas e Região catalogada, sem cultura ou produtividade canônica.
- [x] Quantidade de Talhões gera grupos vazios e preserva campos mantidos ao alterar quantidade.
- [x] Áreas positivas, produtiva até total, nomes únicos e soma de Talhões até área produtiva.
- [x] Criação atômica e idempotente de Fazenda e Talhões, sem cadastro parcial em falhas.
- [x] Cadastros reabertos em nova sessão; Talhão sem cultura, produção ou arquivamento.
- [x] Migração explícita compatível com a base existente.

Todo comando deve verificar autorização, somente leitura, versão esperada e idempotência e registrar auditoria. A sequência de entrega é documentação e revisão, commit, push verificado e encerramento verificado do issue.

## Implementação

- `GET/POST /api/trabalho/projetos`; `GET/PUT /api/trabalho/projetos/{id}`: consulta, criação e renomeação. O servidor deriva o responsável da sessão; não há comando de transferência.
- `GET /api/trabalho/regioes`: catálogo fechado com País, Unidade Federativa e Mesorregião, nome canônico e versão rastreada ao SHA-256 do CSV de fatores existente. Preserva suas 165 linhas, inclusive Distrito Federal como UF e como mesorregião, identificados por nível e nome canônico. Não infere condição climática.
- `GET/POST /api/trabalho/projetos/{id}/fazendas`; `GET /api/trabalho/fazendas/{id}`: Fazenda com Produtor opcional, áreas e Talhões em um único comando. Áreas usam decimal exato com seis casas, inclusive na soma; a API retorna strings decimais para evitar perda de precisão no frontend.
- `GET /api/trabalho/projetos/{id}/auditoria`: evidência dos comandos e consultas administrativas de detalhes. Listagens gerais não registram eventos; acesso de outro Assistente é negado.
- Cada comando requer `versaoEsperada` e `chaveIdempotente` UUID. A criação de Projeto usa versão zero; a criação de Fazenda verifica e avança a versão do Projeto. Recibos persistidos devolvem a mesma resposta após repetição; outra operação ou conteúdo com a mesma chave gera 409.
- Comandos do mesmo responsável são serializados por bloqueio transacional da conta, revalidando perfil, atividade e senha temporária. Cadastro, Talhões, incremento de versão, recibo e auditoria confirmam juntos. Contas inativas não provocam arquivamento automático.
- V9/V10 criam `projetos`, `fazendas_trabalho`, `talhoes_trabalho`, `comandos_trabalho` e `auditoria_trabalho`. As tabelas P0.3 permanecem intactas. Não há valores fictícios nem migração implícita para preencher Região ou Projeto ausentes no legado.
- Interface preserva a hierarquia e linguagem visual aprovadas no #15: header, verde, superfícies claras, títulos Georgia, contexto de formulário e cadastro por quantidade. Os protótipos não foram promovidos nem alterados.

## Evidências em 15/09/2026

| Verificação | Resultado |
| --- | --- |
| Backend completo, `mvn -q test` | 32 suítes, 134 testes, 0 falhas, 0 erros, 0 ignorados |
| Frontend completo, `npm test -- --run` | 18 arquivos, 81 testes aprovados |
| TypeScript e build, `npm run build` | Aprovado |
| Chrome real, `npm run test:e2e` | 6 percursos aprovados; 1440×1000, 768×1024 e 390×844 |
| PostgreSQL 18.4 isolado | V1–V10 aplicadas e conferidas em `flyway_schema_history`; teste HTTP de criação e reabertura de Fazenda/Talhões aprovado |
| Integridade visual | Screenshots de formulário, cadastro reaberto, estado vazio e conflito; sem overflow horizontal nos percursos verificados |

O teste de navegador cobre autenticação e troca de senha temporária reais, formulário inicialmente vazio, redução de três para dois Talhões e retorno para três com campos preservados, navegação e retomada do cadastro, rejeição de soma de áreas inválida sem perder campos, criação, saída e reentrada. Outro percurso atrasa a resposta para observar carregamento, perde a resposta **depois** de o servidor criar o Projeto, repete o comando sem duplicação, provoca conflito de versão por HTTP em outra sessão e confirma a preservação do nome. Revogar a sessão devolve a interface ao login; a expiração temporal também possui teste HTTP próprio.

Testes HTTP verificam áreas inválidas, precisão excedente, nomes duplicados normalizados, Região não catalogada, rollback sem cadastro/versão parcial, ausência de versão, isolamento entre Assistentes, perfil administrativo somente leitura, desativação de conta e disputa concorrente da versão. Auditoria é verificada pela sua interface HTTP, sem mocks de domínio.

O ambiente Windows exigiu executar Vitest/Chrome e iniciar o PostgreSQL de teste fora do sandbox após erros `spawn EPERM` e de token restrito. Os resultados acima são das execuções concluídas, não dessas tentativas bloqueadas.

## Limites desta entrega

O rascunho de cadastro de Fazenda mantém campos na sessão da interface; somente o comando de criação grava o cadastro no servidor. Autosave persistente de Ciclos pertence ao #23. Nenhuma fórmula foi alterada. A nova Fazenda ainda não cria Inventário; essa continuação pertence ao #22. As verificações visuais não equivalem a auditoria completa de acessibilidade ou testes em dispositivos físicos.

## Revisão exigida por implement

Base fixa: `f1964887535b001f5037a7f266855b88020c331a`. Como a autorização pede revisão antes de commit, os revisores inspecionam o diff preparado para commit contra essa base (`git diff --cached <base>`), incluindo arquivos novos e excluindo o trabalho anterior do usuário.

### Standards

Revisão independente concluída por subagente GPT-5.6 Luna, effort Max, sobre o diff staged contra a base fixa. **Nenhum achado.** Backend respeita ownership, versão, idempotência, auditoria e catálogo. Frontend preserva a linguagem visual aprovada; testes usam fronteiras públicas HTTP/browser. Nenhum smell Fowler material identificado.

### Spec

Revisão independente concluída por subagente GPT-5.6 Luna, effort Max. **Nenhum achado concreto.** Não foram identificados critérios ausentes ou parciais, desvio material de escopo ou implementação incorreta no cadastro inicial. Foram conferidos autorização, isolamento, idempotência, versão, auditoria, atomicidade, catálogo por nível e nome, áreas decimais, preservação dos campos e estados de interface. Os resultados de testes sustentam os cenários executados; não representam prova de todos os comportamentos possíveis.

Resumo da revisão: Standards 0 achados; Spec 0 achados. Nenhum bloqueio identificado em qualquer eixo.
