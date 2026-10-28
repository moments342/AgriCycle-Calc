# Polimento das superfícies de Ciclos

4 de outubro de 2026 · Impeccable polish · alterações locais, sem commit ou push.

## Alterações

- `Ciclos.tsx`: o contêiner do percurso passou de `aside` para `div`. O `nav` mantém o nome acessível **Preenchimento do Ciclo** e a indicação do passo atual.
- `ResultadosCiclo.tsx`: dependências usam um contêiner neutro, conservando título e lista dentro do artigo que identifica cálculo, Ciclo e situação. Não adicionam regiões repetidas à navegação por landmarks.
- `ciclos.css`: o percurso permite uma coluna quando a largura útil ou o tamanho do texto exige; os círculos acompanham a fonte. O título da seção tem foco visível. No diálogo do editor, o cabeçalho pode acomodar título e botão em linhas diferentes sem fragmentar o título em texto ampliado.
- `calculosDoCiclo.css`: espaço entre a ação de consulta e a explicação seguinte no resumo de requisitos.

Paleta, famílias tipográficas, conteúdo, estados e comportamento de domínio foram preservados. O checkout já continha alterações extensas das etapas anteriores; os números do diff contra HEAD não representam somente este polimento.

## Inspeção e confirmação

Uma rodada agrupada, um lote de correções visuais e uma rodada de confirmação. Foram examinados perfil, insumos, grupo ambiental de produção, revisão, requisitos expandidos, diálogo de conclusão, prévia vazia e prévia com dependências. Não foi uma nova auditoria integral de todos os formulários ambientais e motores.

- Chrome 154.0.8037.97, axe-core 4.10.3, build de produção.
- 1440×1000, 1280×720, 768×1024, 390×844 e 320×720; 320×720 também com fontes calculadas ampliadas a 200% por estilos. Essa simulação não equivale a zoom nativo nem a teste em dispositivo físico.
- Spring/H2 temporário em 18081 e Vite preview em 15173. Saúde `UP` e HTTP 200. Cadastros e dados fictícios; nenhum acesso de teste ao PostgreSQL de desenvolvimento.
- **52 estados na confirmação**, sem violações do axe, overflow horizontal ou controles inspecionados fora da largura; sem erros JavaScript. Os botões e expansores medidos atingiram 44 px de largura e altura. Isso não certifica acessibilidade integral.
- Teclado: percurso, expansores, destino de requisito e retorno ao título do resumo; Escape devolve o foco ao acionador da conclusão. Todos os pontos medidos na confirmação apresentaram contorno e nenhum ficou inteiramente sob a barra de salvamento. Toque sintetizado na navegação ambiental de tablet/celular.
- Não houve alerta de ordem de títulos nem repetição dos avisos `landmark-complementary-is-top-level` e `landmark-unique` nos estados examinados.
- Build TypeScript/Vite aprovado e `git diff --check` aprovado nos quatro arquivos alterados. Não foram adicionados testes permanentes para estas alterações de marcação/CSS.

## Alertas interpretados no contexto

A inspeção inicial confirmou fragmentação excessiva do percurso e círculos apertados em 320 px com texto a 200%. A confirmação mostrou rótulos em uma coluna, números acomodados e ausência dos quatro resultados inconclusivos de contraste associados aos números.

O axe manteve `color-contrast` inconclusivo em seis estados de diálogo com pendências abertas: conteúdo acima da área rolada, identificado como parcialmente recortado pelo próprio diálogo, e o caractere curto do botão Fechar. Esses resultados não foram contados como violações. As capturas mostram foco azul visível e leitura preservada; os pares calculados dos textos do resumo têm contraste mínimo de **5,33:1**. No diálogo, texto secundário sobre branco tem **5,77:1** e texto principal **13,72:1**. Número ativo branco sobre verde: **6,40:1**.

O `outline: none` observado na primeira medição de controles foi produzido pelo foco programático após interação por mouse. A confirmação usou Tab/Shift+Tab e verificou `focus-visible`; não houve correção indiscriminada dessa heurística. O título de seção, que recebe foco ao navegar, recebeu indicação explícita.

As bordas laterais de estados, já justificadas na reauditoria anterior, continuam acompanhadas de texto e coerentes com a identidade. Não houve novo detector manual, pois os hooks do Impeccable estão configurados; não se afirma execução ou resultado de hook sem saída observável.

## Limite da prévia

A revisão automática bloqueou a tentativa de concluir dois Ciclos fictícios, exigindo autorização explícita mesmo no H2. A alternativa aprovada usou uma resposta de prévia interceptada apenas no navegador: quatro blocos de dependências, dois cálculos e dois Ciclos, conferidos nas larguras 1440, 768, 390 e 320 px. Nenhum Ciclo foi concluído e nenhum resultado foi gravado por essa inspeção. A evidência comprova apresentação e semântica da prévia; não comprova execução dos cálculos nem conclusão com resultados reais.

## Evidências

- [Resumo das medições](evidencias-polish-ciclos-2026-10-04/summary.json)
- [Inspeção inicial](evidencias-polish-ciclos-2026-10-04/inspection/inspection.json)
- [Confirmação](evidencias-polish-ciclos-2026-10-04/confirmation/inspection.json)
- [Prévia com resposta visual fictícia](evidencias-polish-ciclos-2026-10-04/confirmation/preview.json)
- [Revisão em computador](evidencias-polish-ciclos-2026-10-04/confirmation/1440-revisao.png)
- [Percurso em 320 px com texto a 200%](evidencias-polish-ciclos-2026-10-04/confirmation/320-text200-perfil.png)
- [Foco do expansor no diálogo em celular](evidencias-polish-ciclos-2026-10-04/confirmation/390-foco-dialogo.png)

Serviços temporários encerrados ao final; ver [registro](evidencias-polish-ciclos-2026-10-04/encerramento.json).
