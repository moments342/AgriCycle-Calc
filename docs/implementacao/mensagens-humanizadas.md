# Revisão de erros e avisos — 26/09/2026

## Escopo e resultado

Pedido: após publicar a melhoria de arquitetura `03c7eb0`, tornar claros e humanos os erros e avisos do produto. A revisão abrange `Backend/src/main` e `Frontend/src`, incluindo autenticação, administração, Projetos, Fazendas, Talhões, Inventários, Revisões, Ciclos, cálculos anteriores, preparação da entrega e os cálculos ambientais disponíveis.

As mensagens identificam o problema e a ação possível, preservando os limites reais. Nomes de campos, enums, índices começando em zero, exceções Java, JSON e HTML deixam de ser usados como orientação ao usuário nas fronteiras corrigidas. Termos agrícolas, unidades e nomes dos cálculos continuam presentes quando ajudam a localizar o problema.

Não foram alterados fórmulas, decisões do lote, status HTTP, critérios de validação, códigos de domínio, contratos de comando ou regras de idempotência. Os erros da segurança passam a ter corpo JSON legível, mantendo o HTTP 403 existente.

## Cobertura

| Área | Revisão realizada |
|---|---|
| Acesso | Login recusado, senha temporária, sessão inativa e acesso sem permissão |
| Comunicação | Falha de rede, erro HTTP sem mensagem útil, HTML de indisponibilidade e JSON incompleto |
| Formulários | Campo obrigatório, tamanho, e-mail, limites numéricos, precisão e formatos |
| Cadastros | Registro inexistente, nome repetido, arquivamento, restauração, movimentação e exclusão impedida pelo histórico |
| Inventário e Revisão | Período, organização com/sem Talhões, contexto salvo, comparação concorrente e publicação |
| Ciclo | Distribuição de áreas/produção/entradas, declarações de ausência, duplicações, retomada e confirmação incerta |
| Cálculos | Dados faltantes, unidades, dependências, referências regionais, limites de metodologia e resultados excluídos dos totais |
| Entrega | Dados de preparação, avaliações de qualidade, prévia e pendências |

Foi feita busca de mensagens em exceções, validações, pendências, alertas dos motores, estados de erro e textos JSX, com alterações em 111 arquivos de produção. Mensagens que já eram claras foram mantidas. Rótulos de campos são compartilhados pelo backend em `RotulosCampos`; a explicação das restrições vem dos atributos reais de Bean Validation. `MensagemCalculo` traduz falhas técnicas de leitura e aritmética sem substituir a orientação de domínio já disponível.

No frontend, os dois clientes HTTP usam o mesmo tratamento. Uma falha de transporte não afirma que a gravação falhou: orienta manter a tela e conferir a tentativa. A rotina continua distinguindo uma rejeição HTTP confirmada de uma resposta perdida. O texto do servidor é extraído de `message`, corrigindo o caso em que o JSON inteiro do login era exibido.

## Exemplos

| Antes | Depois |
|---|---|
| `Campo invalido: senhaTemporaria` | `Senha temporária: use pelo menos 8 caracteres.` |
| `Failed to fetch` | Orientação para conferir a conexão, manter a tela aberta e confirmar a mesma tentativa quando houver salvamento |
| `Resultado PestLCI sem identidade.` | Explica que o registro não pôde ser identificado e pede adicioná-lo novamente, conferindo os valores antes de salvar |
| `Declare a fonte de baseProducao=MASSA_FRESCA.` | `Informe a fonte que confirma a produção em massa fresca.` |
| JSON do leitor de cálculos anteriores, com nome de classe | Orientação para conferir campos, números e opções selecionadas |

## Rastreabilidade e limites

- Os resultados históricos persistidos não foram regravados. Eles conservam os avisos registrados na execução original; novas execuções passam a usar os textos revisados.
- Protótipos e mensagens exclusivamente internas de diagnóstico não fazem parte da interface revisada.
- Quantidade ausente permanece diferente de zero. O comportamento legado de BRLUC que trata taxa ausente como zero não foi alterado; o aviso explica sua limitação. No Ciclo, taxa zero explicitamente informada continua sendo apresentada como tal.
- A referência técnica `BR - Calc!C811`, aplicada em `F68` para o coeficiente 0,6 de torta de filtro/vinhaça, permanece registrada junto ao aviso no código de `MotorNitrateLeaching`. O comportamento legado de `BR - Calc!D227` está documentado em `MotorLucBrluc`. Células da planilha não aparecem como instruções na interface agrícola, conforme `CONTEXT.md`.
- A revisão estática não representa execução individual de todas as combinações de erro. A validação combina testes públicos de falhas representativas com a regressão existente.
- A integração local usa H2 em modo PostgreSQL; não é uma certificação em PostgreSQL nativo.

## Validação

Os problemas de apresentação foram reproduzidos antes das correções nos clientes de API e no HTTP real: JSON bruto no login, falha nativa de rede, HTML de indisponibilidade, resposta incompleta, identificação de campo com limite real, sessão sem orientação e erro Jackson nos cálculos anteriores.

- Vitest: 109 testes aprovados.
- Testes unitários Java: 88 aprovados.
- Testes HTTP novos: campo/limite, sessão inativa e formato incompatível aprovados nos ciclos direcionados.
- Build do frontend: aprovado.
- Maven `package`: 395 testes aprovados, sem falhas, erros ou testes ignorados; JAR gerado com sucesso.
- Playwright: 195 testes aprovados em uma execução completa (65 em desktop, 65 em tablet e 65 em celular), em 8,4 minutos.

Comandos de verificação: `mvn package` em `Backend`; `npm test -- --run`, `npm run build` e `npm run test:e2e` em `Frontend`. As execuções finais terminaram com código zero. O diff também passou por `git diff --check`.

As expectativas textuais dos testes existentes foram atualizadas junto com a redação. As asserções de números, estados, isolamento entre usuários, preservação do histórico e repetição de comandos permanecem.

## Standards

Nenhum achado pendente na revisão estática final. Foram corrigidos os enums expostos e a duplicação da interpretação de nomes de campos. A revisão confirmou que os novos tratamentos de erro preservam as condições de validação e os status definidos pelos chamadores.

## Spec

Nenhum achado pendente na revisão estática final. Foram corrigidas orientações que ofereciam matéria seca onde apenas massa fresca é aceita, tratavam opções alternativas de erosão como simultâneas ou prometiam resolver uma referência incompleta apenas com preenchimento manual. A rastreabilidade técnica foi mantida fora da redação agrícola da interface.

Total final: Standards 0 achados; Spec 0 achados. A execução dos testes é registrada separadamente acima.

## Publicação

O push solicitado de `03c7eb0ba04ee336444844364a9e7cddbe978bf1` foi concluído em `origin/main` antes desta revisão e reconfirmado após a retomada. Este revamp fica registrado em um commit local separado; não foi enviado naquele push.
