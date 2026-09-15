# Issue #22: Inventário e primeira Revisão

Fonte: https://github.com/moments342/AgriCycle-Calc/issues/22.
Base da implementação e revisão: `9be257a3fc3796f506e52a7b0c8250c405abfdff`.
Estado: implementação, seis critérios de aceite, verificações locais e revisão final concluídos em 15/09/2026. Publicação e encerramento são conferidos no issue vinculado acima.

## Fronteiras e critérios

O issue confirma as fronteiras HTTP e navegador real. Usar TDD com servidor e banco reais; observar respostas públicas, sem mocks do domínio. Preservar fórmulas e dados anteriores. Cada comando exige responsável, somente leitura, versão, idempotência e auditoria. Revisar por dois subagentes GPT-5.6 Luna, effort Max, antes da entrega.

- [x] Inventário estável e Revisão 1 rascunho atômicos; um rascunho ativo e nenhuma oficial inicial.
- [x] Independência entre Inventários, nomes no escopo e datas civis inclusivas.
- [x] Seleção de Talhões próprios e retratos congelados de cadastro, Região, fatores e catálogos.
- [x] Conferência do contexto e confirmação explícita do clima quando necessário.
- [x] Navegação real por Meu trabalho e Fazenda com as mesmas identidades persistidas.
- [x] Nova sessão e preservação do retrato após alteração cadastral.

## Decisões de implementação

- O nome ativo é único normalizado dentro da Fazenda, seguindo os escopos cadastrais; datas iguais são válidas e períodos sobrepostos não mesclam avaliações.
- A preparação não executa motores. O clima pode permanecer pendente; a interface oferece confirmação explícita das três condições do contrato, sem conversão da ecozona. A validação do motor aplicável exigirá a confirmação nos issues de cálculo.
- Valores regionais preservam a representação decimal da fonte. O retrato armazena dados, versões por conteúdo e proveniência, sem consultar o cadastro corrente durante a leitura histórica.
- Edição cadastral completa pertence ao #24. O teste de isolamento histórico pode preparar a alteração posterior diretamente no banco real, mas verifica o resultado exclusivamente pela API pública.

## Verificação incremental

- Criação atômica, repetição idempotente e nova sessão: HTTP aprovado.
- Contexto congelado após alterações cadastrais e de catálogo: HTTP aprovado.
- Datas civis, seleção territorial, nomes e períodos sobrepostos: HTTP aprovado.
- Isolamento, somente leitura, versão e auditoria: HTTP aprovado.
- Interface e percursos de navegador: aprovados em 1440×1000, 768×1024 e 390×844, com inspeção das imagens de preparação e reabertura.


## Implementação e evidências

- V11 acrescenta Inventário, Revisão e referências dos Talhões selecionados. Chaves estrangeiras mantêm cada ponteiro dentro de seu Inventário; chave única impede dois rascunhos ativos. Criação, retratos, referências, versão da Fazenda, recibo e auditoria confirmam na mesma transação.
- A API expõe criação/listagem por Fazenda, listagem acessível em Meu trabalho, detalhe de Inventário e conferência do contexto da Fazenda. O servidor verifica ownership; Administrador consulta sem mutações agrícolas e registra auditoria ao abrir detalhes.
- A Revisão guarda os dados cadastrais, fatores regionais sem arredondar, proveniência da planilha e hashes dos catálogos regional, culturas (incluindo parâmetros FCR) e fertilizantes. Ausência de ajuste de solo e de clima continua ausência.
- HTTP verificou nome normalizado por Fazenda, datas civis (inclusive um único dia), períodos sobrepostos independentes, seleção territorial, rollback de preparação inválida, sessão nova e contexto preservado após mudanças cadastrais e de catálogo.
- Chrome verificou cadastro com e sem Talhões, seleção obrigatória, conferência dos fatores, clima confirmado, perda de resposta após commit no servidor com reenvio sem duplicação e abertura pela Fazenda e por Meu trabalho após novo login, mantendo o UUID da Revisão.

| Verificação | Resultado em 15/09/2026 |
| --- | --- |
| Backend completo | 33 suítes, 138 testes, 0 falhas, 0 erros, 0 ignorados |
| Frontend completo | 18 arquivos, 81 testes aprovados |
| TypeScript e build | Aprovados |
| Chrome real completo | 9 percursos aprovados nos três tamanhos de tela |
| PostgreSQL 18.4 | Atualização da base de teste V10 para V11 e teste HTTP de criação/reabertura aprovados |

## Limites

A preparação não executa cálculos nem cria Ciclos. O preenchimento pertence ao #23; contexto cadastral atualizado explicitamente e recálculo pertencem ao #36. Não há oficial, finalização ou exportação neste incremento. O teste histórico prepara alterações posteriores no banco isolado porque a edição cadastral ainda pertence ao #24; nenhuma alteração desse teste alcança dados de desenvolvimento do usuário. As verificações de navegador usam Chrome com viewports, não dispositivos físicos.

## Revisão exigida pela skill implement

Revisão anterior ao commit, como autorizado pelo usuário: `git diff --cached 9be257a3fc3796f506e52a7b0c8250c405abfdff`. Ambos os revisores usam GPT-5.6 Luna, effort Max.

### Standards

O revisor confirmou a linguagem visual aprovada e a remoção de duplicação. Identificou um aviso de seleção de Talhão que permanecia visível depois da correção do controle. O teste de navegador reproduziu a falha; a apresentação do aviso agora deriva da seleção atual. O revisor conferiu a correção e as imagens atualizadas: achado resolvido, sem bloqueios restantes no eixo Standards. Os critérios foram marcados após a conclusão de ambos os eixos.

### Spec

Nenhum requisito funcional ausente, parcial ou incorreto confirmado. O revisor conferiu os seis critérios e os invariantes compartilhados. A observação processual sobre 14 versus 16 arquivos descrevia a contagem inicial do índice, não uma restrição do usuário: os dois arquivos adicionais compartilham idempotência e formatação entre os formulários do #21/#22, eliminando duplicação na etapa de revisão. A ampliação foi informada aos revisores e validada por Standards, TypeScript e os percursos de navegador.

Após o esclarecimento, o revisor Spec retirou a observação processual e confirmou nenhum achado funcional ou de escopo.

Resumo: Standards, um achado visual corrigido e nenhum pendente; Spec, nenhum achado funcional ou de escopo. Nenhum bloqueio restante.
