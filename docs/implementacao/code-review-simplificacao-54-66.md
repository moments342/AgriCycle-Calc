# Revisão independente da simplificação #54–#66

Base: `07ca6fde1cd0cb76e6ab13754aec8a8e28f871fa`. Primeira revisão do conjunto em `1521263c54a948645e303cd25805ac34df084abc`, por dois revisores independentes, nos eixos Standards e Spec. Um único implementador corrigiu os cinco achados em `6b80209eb2dc163ca00b462c9335d58718794fa9`; os mesmos revisores reconferiram esse patch. A integração final das correções é `e85867ec93d809bb0f52bac6e1df55247c199c58`.

## Standards

1. **P2, violação documentada — controles agrícolas habilitados na consulta.** O fieldset liberado para ajuda também liberava inputs e ações de Operações, Queima e Resíduos, contrariando DESIGN.md. A guarda do percurso impedia persistência; não foi alegada quebra de autorização. **Resolvido:** esses campos e ações usam a guarda declarativa, incluindo textarea, e a ajuda/navegação permanecem disponíveis. Prova pública de consulta e invariância HTTP nas três larguras.
2. **P2, violação documentada — códigos de origem expostos.** A consulta exibia novos enums diretamente, contrariando ADR 0017 e PRODUCT.md. **Resolvido:** rótulos naturais conservam o escopo, com fallback “Origem registrada”; ajustes e necessários pertencem a “Dados informados”. Prova pela consulta real nas três larguras.
3. **P3, heurística Duplicated Code — catálogo de fertilizantes repetido.** Três consumidores de AtualidadeResultados repetiam leitura/conversão/construção. **Resolvido:** helper local único, sem alterar busca, domínio ou arquitetura. A heurística foi tratada como julgamento de manutenção, não violação normativa.

Reconferência: três resolvidos, nenhum novo desvio ou smell acionável no patch das correções.

## Spec

1. **P2, AC14 — Amônia usava o pH da primeira Etapa.** “Diagnóstico, resumo e cálculo concordam quanto a valor, unidade/base, origem, escopo e pendência efetivos.” Etapas consolidadas com necessários distintos eram agrupadas. **Resolvido:** planejamento por origem efetiva, incluindo necessário da Etapa; seleciona a primeira Etapa realmente mineral. Red HTTP `18.9` versus soma independente `18.36`, seguido de green. Adaptador v4 exige recálculo explícito dos rascunhos afetados e preserva históricos/oficiais.
2. **P2, AC09/contrato de personalização — erosão necessária sobrescrevia backup.** “Desativar o bloco ignora seus ajustes locais, preservando valores, unidades, seleção e referências antigas. Reativar recupera esse estado.” **Resolvido:** mapa necessário separado, ajuste ativo prioritário inclusive quando pendente, guarda contra omissão, migração/cópia e assinatura efetiva. Red/green HTTP/browser recupera K guardado `0.02` depois de informar necessário `0.03`. O contrato não inventa um backup que já tenha sido perdido anteriormente.

Reconferência: dois resolvidos, nenhum novo problema acionável no recorte. Nenhum aumento de escopo comprovado.

## Validação e alcance

Os revisores fizeram leitura estática; não executaram as suítes nem certificaram PostgreSQL, dispositivos físicos, WCAG integral ou equivalência científica universal. A [resolução e validação](revisao-simplificacao-54-66.md) registra HTTP/H2, 141 testes frontend/build, nove casos novos e 15 regressões Chrome. O run completo do backend teve 601 testes, com duas expectativas históricas de cópia corrigidas e dois focais finais verdes; pacote gerado sem repetir testes. O relatório distingue esse run do full pré-revisão de 589 testes e da tentativa interrompida.

Resumo por eixo: Standards teve três achados, máximo P2; Spec teve dois, máximo P2. Após correção/reconferência, zero pendências em cada eixo.
