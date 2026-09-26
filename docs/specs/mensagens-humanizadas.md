# Mensagens de erro e avisos

Escopo solicitado em 26/09/2026, após publicar `03c7eb0`: revisar as mensagens apresentadas pelo produto em `Frontend/src` e `Backend/src/main`, incluindo autenticação, administração, cadastros, cálculos anteriores, inventários, Ciclos, validações, pendências, cálculos e confirmações. Protótipos e textos internos de diagnóstico não fazem parte da interface do produto.

Cada mensagem deve explicar o problema em português claro, identificar o dado ou a ação envolvida e orientar o próximo passo quando houver uma ação possível. Preservar limites, unidades, distinção entre vazio e zero, estados de cálculo e informações de proveniência. Evitar termos de implementação, culpabilização, promessas de salvamento sem recibo e orientação para recarregar quando isso puder apagar alterações locais.

Preservar códigos, status HTTP, payloads, fórmulas, bloqueios e repetição idempotente. Respostas JSON/HTML e erros nativos de rede não podem aparecer como texto técnico na tela. A falha de comunicação durante uma escrita deve comunicar incerteza, sem afirmar que nada foi salvo.

Verificação: testes das fronteiras HTTP/cliente de API e navegador para os problemas de apresentação; regressões existentes e builds. Revisão de textos não exige um teste espelhando cada frase. Documentar cobertura e limites reais, sem alegar revisão de textos históricos persistidos como se tivessem sido regravados.
