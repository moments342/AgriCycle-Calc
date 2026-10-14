# Issue 63 — resultados externos PestLCI e resíduos sem citações

Entrega local da [issue 63](https://github.com/moments342/AgriCycle-Calc/issues/63), sobre `6083b3ac31c5e402c78970097fc0b2ebae47045a`. Seams autorizadas: HTTP com persistência H2 descartável e Chrome real. Contratos: spec de simplificação 54–66, orientação `07-pestlci-residuos` e ADRs 0028/0029.

## Contrato entregue

O formulário de resultados externos remove a citação opcional. `PEST_FONTE` sai do diagnóstico e de suas contagens; substância, CAS e versão continuam disponíveis. Fontes históricas permanecem armazenadas e consultáveis por ajuda, sem texto bibliográfico substituto. Não foi criado controle de personalização, marcador de conversão, migração SQL ou nova versão numérica do Documento: retirar uma citação não cria um fator editável.

`PreparacaoPestLciCiclo` continua a decisão comum do diagnóstico, da validação, do executor e, agora, da assinatura. Ar inicial informado, inclusive zero, prevalece. Qualquer membro do par inicial campo/fora escolhe esse par inteiro; os membros precisam estar completos, sem preencher pelo secundário. Os vetores não são somados nem multiplicados pela dose. As projeções usam a área e a produção próprias do recorte, sem rateio territorial novo.

As frações O/P/Q congeladas continuam entre zero e um, com soma um dentro de `1e-9`. Ausência/invalidade mantém a pendência acessível, não publica projeção parcial e preserva motores independentes. A ajuda recolhe fatores e interpretação; não cria override. pH/Corg manuais de outras famílias não alimentam PestLCI; os fatores regionais M/N/O históricos continuam apenas como diagnóstico.

A assinatura PestLCI guarda identidade da aplicação/substância, CAS, versão, valores e origem efetivamente selecionados. Citação, produto/dose como metadados e valores externos não selecionados não invalidam resultados. A leitura compatibiliza a forma anterior da assinatura em memória, sem reescrever avaliação, lote ou Snapshot; CAS e valores efetivos continuam invalidando. Versões de motor/mapeamento e referências congeladas permanecem presentes.

Resíduos mantêm nomes livres, IDs distintos, quantidade positiva em kg/ha, natureza explícita, destino e observação. `versaoReferencia` é identidade lógica da declaração, não uma citação bibliográfica: sua validação permanece. Aplicados ao solo mantêm a projeção direta `DECLARADA`; gerados para outro destino ficam sem projeção ambiental. Não se cria motor, Snapshot, contribuição nova ou zero ambiental. Limites do perfil legado conservam somente suas cinco posições.

A ajuda de formulários, referências, interpretação, orientação e consulta passa a `AjudaContextual` (? por clique/toque/Enter; Escape fecha e devolve foco). Valores, unidades, dados necessários, pendências e atalhos para a aplicação/declaração correta continuam visíveis. A consulta dos dois percursos tem ajuda fora do fieldset desabilitado, inclusive no Ciclo concluído/Administrador, sem liberar edição.

Migração pública em schema 10 e 11 é idempotente e preserva vetores, fontes, IDs e referências. Cópia corretiva mantém essas identidades e contexto congelado, inicia rascunho sem resultados e deixa o oficial/histórico intactos. Cliente 11 continua sujeito às guardas de valor negativo, unidade e ID duplicado. A remoção de citação não introduz um estado novo que exija uma guarda de controle omitido.

## Critérios e evidência

| AC do ticket | Evidência executada |
| --- | --- |
| 1. Retirar citações opcionais/contagem | Red/green HTTP `orientaParInicialInteiroSemExigirFonteNemCalcularNaConsulta`; browser sem input de fonte; fontes antigas preservadas |
| 2. Destinos congelados recolhidos | Frações/destinos em ajuda; HTTP O/P/Q, casos ausente/ilegível/negativo/>1 e borda da tolerância |
| 3. Precedência, par, zero, área e dose | HTTP e browser inicial zero/secundário; par incompleto com secundário preenchido; literal ar `0.05 kg/ha × 2 ha → 0.1 kg` |
| 4. Pendência sem parcial/motor independente | `diagnosticaFatoresSemPublicarParcialNemImpedirMotorIndependente`: seis casos; operações independentes permanecem atuais |
| 5. Declaração livre/identidade | Nomes iguais com IDs próprios, Outro livre, natureza explícita, destino/observação preservados; validação de quantidade |
| 6. Projeção declarada/sem projeção | Literal `12.5 kg/ha`, `2 ha`, `6 t → 25 kg` e `0.004166666667 kg/kg`; contribuição sem motor/Snapshot; natureza gerada fora dos totais |
| 7. Ajuda e orientação/revisão | Chrome: ?, Enter/Escape/foco, consulta readonly, correção guiada da segunda substância/declaração e três larguras |
| 8. Fontes/versões/identidades/atualidade | Nove próprios HTTP: assinatura atual/anterior, não ocorrência legada sem vetores, migração 10/11, cópia corretiva e três guardas; fontes e referências congeladas intactas |
| 9. HTTP/browser salvar/retomar/diagnosticar/projetar | União focal 109 HTTP/H2, guardas próprias adicionais, percursos especializados em Chrome e build/Vitest |

## Oráculos independentes e limites

Os literais dos destinos conservam a validação aprovada na ADR 0028. O [XLSX primário DTU](https://backend.orbit.dtu.dk/ws/portalfiles/portal/337037590/OLCA-Pest_DefaultEmissions_V1-0.xlsx), `NoBufferRes!S:U`/`Params!A3:A5`, e [Nemecek et al. (2022)](https://doi.org/10.1007/s11367-022-02048-7), Tabela 3, são a evidência pública independente do mapeamento; o caso SC65 produz `0.6713153794`, `0.00610594188`, `0.00021054972`. Estes padrões DTU não substituem silenciosamente as referências brasileiras congeladas. `Issue33PestLciIntegrationTest` continua verificando o caso e a independência dos diagnósticos ilegíveis. Rastreamento local: `docs/pesquisa-planilha/Pesticidas/Validacao independente dos destinos PestLCI - fontes.md` e `docs/implementacao/issue-33-validacao-referencias.md`.

O oráculo dos resíduos deriva das células `BR - Calc!B313:C317` e `BR - LCI!1332:1336`, registradas na ADR 0029. Destino escrito como “Aplicação ao solo” não converte uma natureza gerada em aplicada. A quantidade direta não depende de fator de emissão.

O workspace legado `emissionsWorkspace` não tem navegação no `App` ativo; não foi redesenhado. A entrega cobre Ciclos, orientação, revisão e prévia atuais. H2 não certifica PostgreSQL nativo. Não certifica motor legado de cadastro isolado, PDF/ICV, integração externa PestLCI ou MVP inteiro. Sem deploy, push, PR, fechamento ou limpeza de worktree.

## Validação e artefatos

- União focal backend: 109 testes, 0 falhas/erros/pulados, classes `Issue63PestLciResiduosIntegrationTest`, `RequisitosPestLciResiduosIntegrationTest`, `Issue33PestLciIntegrationTest`, `Issue34ResiduosIntegrationTest`, `RequisitosCalculoIntegrationTest`, `TerritorialidadeCicloIntegrationTest`, `Issue37RevisoesIntegrationTest`.
- Rodadas adicionais: três guardas HTTP do cliente 11 e não ocorrência legada sem vetor, todos verdes; 113 cenários backend únicos antes da união final. A borda legada falhou como `DESATUALIZADO` antes da normalização de ausência e ficou `NAO_APLICAVEL`, sem criar Snapshot/zero.
- Chrome: 18 cenários únicos verdes em desktop 1440×1000, tablet 768×1024 e celular 390×844. Dois desktops verdes foram preservados; os quatro restantes deram três sucessos e uma expectativa antiga incompatível com o Fósforo automático. Só esse caso foi corrigido/reexecutado, limitando a asserção às contribuições/motores de resíduos. Os doze tablet/celular passaram juntos. Ajuda, foco, readonly, autosave, retomada, erro numérico, par incompleto, nomes repetidos, duas naturezas e projeções literais cobertos.
- Vitest: 28 arquivos, 141 testes verdes. Build TypeScript/Vite verde, com o aviso existente de chunk acima de 500 kB.
- Integração incorporada: `8fc0de18f4f16dbaca3b2a5ca7e8ddd0e0d50b2e`, merge de código `305b91e5849f9d76190bbe4b02e46208dbe9b20d`. O conflito em `CalculosDoCiclo` conserva a ajuda e a retirada da citação das duas famílias. `AtualidadeResultados` conserva as projeções LUC, queima/nitrogênio e PestLCI. União final: 11 HTTP/H2 verdes (nove próprios, assinatura queima e atualidade LUC), build verde; duas orientações desktop reconfirmadas separadamente dos 18 cenários únicos.
- Detector mecânico Impeccable: `[]`; verificação visual das capturas da família em desktop/tablet/celular.
- Evidências: checkout principal `.scratch/simplificacao-execucao/63/`, logs red/green, backend focal, guardas, frontend, build e capturas. Junction de `Frontend/node_modules` aponta às dependências do checkout principal e permanece registrada para a coordenação.

A primeira tentativa de Maven no sandbox retornou `Acesso negado`; somente aquela sessão foi interrompida e o comando exato repetido com revisão escalada autorizada. As falhas red foram esperadas. O seletor antigo de `details` foi atualizado para o botão ?, sem enfraquecer a conferência das projeções diagnósticas. Portas 18081/15173 confirmadas livres por `Get-NetTCPConnection -ErrorAction Stop` após a rodada.
