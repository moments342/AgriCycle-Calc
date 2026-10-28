# PestLCI: fontes, vínculo agrícola e condições de integração

Pesquisa da issue [#32](https://github.com/moments342/AgriCycle-Calc/issues/32). Consulta realizada em 18/09/2026.

## Decisão aprovada em 19/09/2026

O usuário decidiu manter o funcionamento da planilha: **digitação manual dos resultados PestLCI já obtidos externamente, por substância/aplicação e compartimento, nas unidades da planilha**. Não haverá importação de arquivos, integração com a plataforma externa, cálculo interno de distribuições, conversão automática de dose em distribuições ou preenchimento automático pelos 94 cenários pesquisados.

Esta decisão substitui as propostas de importação e de adoção de um novo perfil de cálculo apresentadas na pesquisa de 18/09. A #32 fica concluída como pesquisa e definição de escopo. A implementação e a verificação do cadastro manual e de sua projeção pertencem à #33, que permanece aberta. As divergências da seção 5 continuam registradas; o encerramento da pesquisa não certifica o motor nem autoriza alterar fórmulas científicas.

## Resultado da pesquisa

**Há fontes verificáveis e um caminho documentado para alimentar o AgriCycle.** O workbook original identifica o PestLCI externo como fornecedor das distribuições, mas seus campos de resultados estão vazios. A bibliografia indicada nele permitiu localizar um exemplo brasileiro completo em publicação da Embrapa e uma planilha pública da DTU com entradas e saídas de 94 cenários.

As principais respostas são:

- A dose pode participar de uma transformação documentada: **massa de ingrediente ativo aplicada × fração do compartimento**. Isso exige unidade e cenário compatíveis. A dose comercial isolada continua insuficiente.
- O caminho recomendado pelas fontes consultadas é a **distribuição inicial do PestLCI Consensus**. As saídas secundárias existem e têm limitações metodológicas. Essa recomendação bibliográfica não substitui a decisão de preservar as regras do workbook, incluindo a precedência de inicial/secundária nele expressa.
- Foram encontrados exemplos públicos e formatos de exportação documentados. Esses achados permanecem como pesquisa; a decisão final adotou somente digitação manual. O acesso ao simulador em funcionamento e a produção de um novo CSV autenticado não foram comprovados nem são requisitos dessa entrega manual.
- A auditoria encontrou divergências entre o motor atual, fórmulas do workbook e o mapeamento publicado pela DTU. Receber bons dados sem resolver essas divergências não basta para certificar o resultado final.

Esta entrega é pesquisa e contrato de escopo. A atualização de 19/09 registra a decisão para as issues; nenhuma fórmula ou planilha foi alterada.

## 1. Busca na planilha original

### 1.1 Arquivos e método

Foram lidos valores, fórmulas, resultados armazenados, comentários, abas ocultas e nomes definidos. As planilhas não foram recalculadas nem salvas. Os resultados armazenados serviram como evidência do arquivo, não como prova de nova execução no Excel.

| Arquivo | Evidência encontrada |
| --- | --- |
| `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx` | Workbook completo. Fonte principal desta auditoria. |
| `C:/Users/User/Desktop/AGRICYCLE/DOCUMENTOS/ICV AgriCycle - BR-Calc.xlsx` | Extração resumida. A aba `Pesticides - PestLCI` não contém dados. |
| `C:/Users/User/Desktop/AGRICYCLE/DOCUMENTOS/ICV AgriCycle - BR-LCI - Input datas.xlsx` | Contém estrutura de entradas de pesticidas, sem substituir o modelo externo de distribuição. |

SHA-256 do workbook completo: `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`. O nome do arquivo não foi usado para inferir a versão do PestLCI.

### 1.2 A planilha explica de onde devem vir os resultados

`Guidance!E845` instrui o usuário a calcular as distribuições na ferramenta da DTU e inseri-las no bloco PestLCI de `BR - Calc`. A mesma célula recomenda a distribuição inicial, citando Nemecek et al. (2022). O comentário de `BR - Calc!B319` repete essa orientação.

Essa célula também contém uma observação histórica sobre indisponibilidade do Consensus v1.0 em outubro de 2022. Ela **não comprova a disponibilidade ou indisponibilidade do serviço em 2026**.

As referências principais estão no próprio workbook:

| Célula em `Methodologies` | Referência | Papel na investigação |
| --- | --- | --- |
| `C64` | Barizon et al., Embrapa, 2021 | Parametrização brasileira, entradas, exemplos e saídas da ferramenta. |
| `C109` | Nemecek et al., 2022 | Escolha metodológica, frações iniciais, conversão e ligação entre inventário e avaliação de impactos. |
| `C75` | Dijkman et al., 2012 | Antecedente PestLCI 2.0. Não confundir com a versão Consensus. |
| `C67` | Birkved e Hauschild, 2006 | Antecedente do modelo. Não fornece, por si, um contrato de importação do Consensus. |

### 1.3 Os resultados ambientais estão vazios

O bloco contém 167 vínculos de nomes: 91 pesticidas inventariados, 46 não inventariados e 30 linhas para outros. Foram conferidas as duas abas `BR - Calc` e `BR - Calc (2)`.

| Bloco, em cada aba | Intervalos efetivos | Campos numéricos | Preenchidos |
| --- | --- | ---: | ---: |
| Distribuição inicial | `C324:F414`, `C416:F461`, `C463:F492` | 668 | 0 |
| Emissões secundárias | `C498:I588`, `C590:I635`, `C637:I666` | 1.169 | 0 |

Esses intervalos não incluem cabeçalhos ou linhas separadoras. Neles não há valores nem fórmulas geradoras das distribuições. Os cabeçalhos iniciais `C322:F322` usam `kg/ha`. Os secundários `C496:I496` também usam `kg/ha`.

Por exemplo, `BR - Calc!B325` e `B499` apontam para ` Input Data!C674`, que contém `2,4-D`. Isso comprova o vínculo por nome; os respectivos resultados ambientais permanecem vazios. Os zeros armazenados em saídas LCI não demonstram emissão realmente nula: existem entradas ausentes e a região está em `[Select]` (`BR - Calc!C5`).

### 1.4 Existe parte do vínculo produto → ingrediente ativo → dose

`DB_Pesticides!B4:G370` contém 367 registros de produto, CAS, princípio ativo, concentração e classe. A aba oculta `Base_total` alimenta os campos de concentração. Portanto, a planilha não está vazia de informação agrícola: o que falta são as distribuições ambientais e sua ligação verificável à aplicação.

Em `Primary Data`:

- `G7:I7` identifica ingrediente ativo, concentração e unidade.
- `H9` busca concentração por produto e ingrediente ativo.
- `I9` distingue `g/L` e `g/kg`.
- `J9` contém a transformação quantidade comercial × concentração / 1.000.
- `AE7:AI7` solicita número da aplicação, tipo de aplicação, mês, fase e tipo de pesticida.

`Guidance!E134`, passos 7 e 11, orienta separar ingredientes ativos de um mesmo produto e registrar os parâmetros da aplicação. `Guidance!E829` orienta considerar a concentração e agregar a massa do mesmo ingrediente ativo para o inventário de uma cultura/ano. Essa agregação do inventário não demonstra que aplicações com cenários diferentes possam compartilhar uma única fração ambiental.

**Limites do catálogo:** não foram encontrados comentários ou hyperlinks de proveniência por registro em `DB_Pesticides`. A concentração precisa ser validada contra sua fonte e a entidade química correta antes de uso operacional. A fórmula de `J9` também exige correspondência entre `L/ha` e `g/L`, ou entre `kg/ha` e `g/kg`; sua presença não valida qualquer combinação de unidades.

## 2. Fontes externas encontradas

| Fonte primária | Conteúdo verificável | Formato e acesso observado | Limite |
| --- | --- | --- | --- |
| [Embrapa, Documentos 132, 2021][embrapa] | Cenários brasileiros, entradas, demonstração de glifosato e resultados iniciais/secundários. | PDF público, baixado e inspecionado; pp. 19–28, especialmente figuras 11, 13–16. | Demonstração publicada e arredondada. Não é exportação gerada agora. |
| [Nemecek et al., 2022][nemecek] | Frações iniciais; métodos Tier 1A/1B; massa aplicada × fração; mapeamento de destinos; limites das secundárias. | Artigo e materiais suplementares. Seções 3.4, 4.2, 5.1 e 6.1; tabela 3. | Recomendações da versão estudada. Não demonstra execução atual do serviço. |
| [DTU, DefaultEmissions V1.0][defaults] | Entradas e resultados para 94 cenários, com e sem faixa de proteção. | XLSX público, efetivamente baixado e lido. | Cenários genéricos, não catálogo de produtos comerciais brasileiros. |
| [DTU, manual D5.1, V4, agosto de 2019][manual] | Dashboard e exportação CSV separada por vírgula, p. 9. | PDF público, baixado e lido. | Documenta exportação, não uma API pública estável. |
| [DTU, documentação D3.3, V10][equacoes] | Equações, balanço inicial e relação dose × área. | PDF público; pp. 7–8 e 24, equação 17. | Documentação de uma versão, não autorização para misturar saídas de versões distintas. |

A [página oficial do projeto OLCA-Pest][projeto] publica esses materiais. No XLSX há sete abas: `Info`, `ScenarioID`, `NoBufferIn`, `BufferIn`, `NoBufferRes`, `BufferRes` e `Params`. Cada aba de resultados possui 94 cenários.

SHA-256 do XLSX público consultado: `bd3425265fe242192e7e07db2ec4add828800809de6bd33b2af824dc1000a756`.

**Acesso e reutilização:** a consulta e o download públicos foram comprovados. O artigo Nemecek et al. informa licença CC BY 4.0. Não foi comprovada nesta pesquisa uma licença específica para redistribuir o software do simulador, todo seu banco de dados ou o catálogo comercial do workbook. Não se deve estender a licença do artigo a esses outros objetos por inferência.

**Serviço online:** `https://pestlciweb.man.dtu.dk/` não abriu pela ferramenta web e a tentativa HTTP fora do sandbox terminou em timeout de 20 segundos. Isso limita a verificação desta sessão; não prova que o serviço esteja encerrado. Nenhuma conta foi criada, nenhum login foi efetuado e nenhum novo cálculo remoto foi executado.

## 3. Quando a dose entra no cálculo

A seção 5.1 de Nemecek et al. fundamenta a multiplicação da massa de ingrediente ativo pelas frações iniciais. A Embrapa, p. 21, especifica dose em **kg de ingrediente ativo por hectare**.

Quando as unidades e o cenário estão validados:

```text
doseIA_kgHa = doseProduto_LHa × concentracaoIA_gL / 1000
ou
doseIA_kgHa = doseProduto_kgHa × concentracaoIA_gKg / 1000

distribuicaoCompartimento_kgHa = doseIA_kgHa × fracaoCompartimento
```

Essa é uma transformação documentada. Não equivale a escolher arbitrariamente uma fração pelo nome do produto. A fração precisa corresponder à classe da cultura, classe de uso e demais condições do cenário escolhido. O método específico considera, entre outros parâmetros, técnica de aplicação, estágio/interceptação, redução de deriva, largura do campo e faixa de proteção. Fontes: Nemecek et al., seções 4 e 5.1; Embrapa, pp. 20–26.

Se a fonte já fornecer **kg/ha**, o valor não deve ser multiplicado novamente pela dose. Se fornecer **massa total em kg**, será necessário conhecer a área de referência para obter kg/ha. O D3.3, p. 24, equação 17, distingue massa total aplicada e dose por hectare. A expressão acima conserva a base de hectare tratado: área tratada, área do campo, faixa de proteção e área do Ciclo não devem ser equiparadas silenciosamente. Quando as áreas diferirem, o contrato deve registrar a massa total e a área usada na normalização.

No [motor atual](../../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java), `quantidadeAplicada` é devolvida como metadado, enquanto o cálculo usa os campos técnicos `...KgHa`. No escopo aprovado, o usuário obtém e prepara os resultados externamente e digita os valores em kg/ha. A conversão descrita nesta seção explica a bibliografia, mas não será implementada no AgriCycle nesta etapa.

## 4. Exemplos verificáveis

### 4.1 Exemplo brasileiro publicado

A Embrapa apresenta `Soja_Norte_MT`, glifosato, CAS `1071-83-6`, dose de `1 kg IA/ha`. A figura 13, p. 25, documenta aplicação sobre solo descoberto com pulverizador de barra, redução de deriva de 50% e mês de outubro. A figura 14, p. 26, mostra campo de 100 × 100 m. A figura 16, p. 27, contém estas frações:

| Compartimento | Inicial | Secundária após 1 dia |
| --- | ---: | ---: |
| Ar | 0,05 | 0,05 |
| Solo do campo | 0,944 | 0,887 |
| Superfície das folhas | 0 | 0 |
| Fora do campo | 0,00562 | 0,00562 |
| Absorção foliar | Não integra esse vetor inicial | 0 |
| Água subterrânea | Não integra esse vetor inicial | 0,0000687 |
| Degradação no solo/cultura | Não integra esse vetor inicial | 0,0574 |

Os números foram transcritos da figura, com sua precisão publicada. As somas são `0,99962` e `1,0000887`, respectivamente, compatíveis com a apresentação arredondada. Não foram ajustadas artificialmente para 1.

A imagem distingue fração (`kg emitido/kg aplicado`) de massa emitida (`kg`). Como o exemplo usa 1 kg IA/ha e 1 ha, os valores numéricos de fração, kg totais e kg/ha coincidem neste caso. Essa coincidência não autoriza tratar toda exportação como kg/ha.

Esse exemplo comprova o vínculo **substância + aplicação + cenário + resultados**. A publicação não nomeia uma formulação comercial; um produto específico ainda exige identificação e concentração verificadas. As duas colunas representam estágios diferentes: não somar inicial e secundária.

### 4.2 Exemplo com dados estruturados da DTU

No XLSX público, `ScenarioID!A43:D43` identifica `SC42`, culturas oleaginosas, herbicida de pré-emergência. `NoBufferIn!B43:AD43` contém os parâmetros. `NoBufferRes!B43:E43` contém as frações iniciais brutas:

| Destino inicial | Fração |
| --- | ---: |
| Ar | 0,1 |
| Solo do campo | 0,888763865 |
| Cultura | 0 |
| Fora do campo | 0,011236135 |
| Soma, calculada nesta auditoria | 1 |

Para uma dose documentada de 1 kg IA/ha, esses valores se tornam, numericamente, as distribuições em kg/ha. `NoBufferIn!L43` contém taxa de aplicação 1. O número interno de pesticida não foi convertido em um nome de substância sem a tabela de chaves correspondente; este exemplo é de cenário genérico, não uma identificação adicional de glifosato.

O próprio XLSX separa os destinos fora do campo com `Params!A3:A5`: 0,4 para solo agrícola, 0,58 para solo natural e 0,02 para água. Esses são defaults ajustáveis, não fatores específicos do norte de Mato Grosso.

| Saída mapeada | Fórmula documentada no XLSX | Fração calculada nesta auditoria |
| --- | --- | ---: |
| Ar | `NoBufferRes!R43 = B43` | 0,1 |
| Solo agrícola | `S43 = C43 + E43 × AgriSoil` | 0,893258319 |
| Solo natural | `T43 = E43 × NatSoil` | 0,0065169583 |
| Água superficial | `U43 = E43 × Water` | 0,0002247227 |
| Cultura | `V43 = D43` | 0 |
| Soma | `W43 = SUM(R43:V43)` | 1 |

As colunas `B:E` são distribuições iniciais brutas, `F:L` são saídas secundárias e `R:V` são saídas iniciais já mapeadas. **Importar `R:V` como se fossem `B:E` aplicaria a repartição outra vez.** O exemplo estruturado permite criar um caso de verificação independente para a futura integração, sem inventar fatores.

## 5. Divergências que afetam a integração

### 5.1 Orientação científica versus fallback existente

O workbook recomenda apenas a distribuição inicial, mas várias fórmulas LCI possuem fallback para secundárias. O motor reproduz a ideia de escolher inicial quando não nula, senão secundária. Um zero inicial é preservado; isso é diferente de ausência.

Nemecek et al., seção 3.4, recomenda as frações iniciais para a integração padrão com os modelos de avaliação de impactos. A Embrapa também mostra um aviso de uso das secundárias para pesquisa por especialistas, figura 11, p. 23. O motivo não pode ser resumido a inexistência de dados secundários: eles existem, mas sua integração exige cautela metodológica e evita sobreposição de processos.

**Decisão de 19/09:** preservar a precedência inicial/secundária das fórmulas do workbook, inclusive zero inicial sem fallback. A recomendação bibliográfica permanece documentada como limite, sem introduzir automaticamente um novo perfil de cálculo. A #33 deve explicitar quais valores alimentam cada saída e registrar qualquer divergência que impeça comprovar fidelidade à planilha.

### 5.2 Ar e fatores de destino

| Ponto | Evidência | Consequência |
| --- | --- | --- |
| Ar recebe um fator regional no motor | `MotorPesticidasPestLci.java`, método `compartimento`, multiplica `valorBase` por `fatorRegional`; usado também para `AIR`. | Difere de `BR - LCI!D806`, que usa o ar diretamente, e de `NoBufferRes!R43 = B43` da DTU. |
| O mesmo fator agrícola é usado em vários compartimentos | Método `fatorRegional` retorna `AGRICULTURAL_SOIL_FACTOR`. | Não reproduz a repartição em solo agrícola, solo natural e água mostrada pela DTU. |
| Índices legados de busca são incoerentes com os destinos | No intervalo iniciado em B, índices 12/13/14 resolvem M/N/O. `BR - Calc!M949:Q949` identifica pH, Corg, solo agropecuário, solo natural e água. | `BR - LCI!D1339`, `D1510` e `D1157` usam respectivamente esses índices para solo agrícola, natural e água. Os índices literais não podem ser tratados como validação científica dos destinos. |
| Campo e fora do campo se sobrepõem no total do motor | O solo agrícola inclui `campoDireto + offField × fator`; o motor também mantém `OFF_FIELD_SURFACE` e soma compartimentos. | Antes de chamar essa soma de total físico conservado, é necessário separar o vetor bruto do vetor já repartido. |

O exemplo DTU mostra um mapeamento que conserva a massa, mantendo ar e cultura, e distribuindo fora do campo entre três destinos. Isso fornece evidência para revisar o contrato. **Nenhuma correção de fórmula foi feita nesta pesquisa.**

## 6. Contrato aprovado para a issue #33

1. **Entrada manual:** o Assistente digita resultados já calculados externamente, nas unidades e compartimentos do workbook. Sem upload, parser, API externa, simulador interno ou escolha automática de cenários.
2. **Vínculo agrícola:** associar cada registro à aplicação e à substância; manter a identificação do produto quando existente. Não exigir composição comercial para recalcular distribuições, pois essa transformação ficou fora do escopo.
3. **Campos e unidade:** distribuição inicial em ar, solo do campo, superfície foliar e fora do campo (`BR - Calc!C322:F322`); campos secundários conforme `C496:I496`. Todos os valores recebidos nesses campos são kg/ha. Frações e kg totais não são aceitos silenciosamente como kg/ha.
4. **Origem:** preservar a fonte declarada e a versão quando informadas, sem exigir acesso à plataforma ou arquivo comprobatório como caminho de preenchimento. A ausência de dado numérico necessário gera pendência; não produzir zero por falta de preenchimento.
5. **Dose e precedência:** dose permanece metadado; não gera ou escala distribuições. Preservar a escolha de distribuição inicial quando preenchida e o fallback para secundária apenas nas condições das fórmulas do workbook. Zero é valor válido, diferente de vazio; rejeitar negativos.
6. **Rascunho e retomada:** permitir salvar dados incompletos, exibir o campo que falta ou está incompatível e impedir o aceite do resultado afetado até que os valores necessários estejam disponíveis, considerando o fallback válido.
7. **Resultados:** manter snapshots e contribuições por aplicação/compartimento, com unidades e bases explícitas. Resolver na implementação as divergências da seção 5, com evidência de células e testes independentes, sem assumir que a pesquisa certificou o motor nem alterar silenciosamente fórmulas do workbook.

| Situação | Comportamento aprovado |
| --- | --- |
| Aplicação cadastrada, sem resultado PestLCI | Salvar rascunho e indicar quais resultados manuais necessários faltam. |
| Valor inicial zero | Aceitar zero; não acionar fallback por ser zero. |
| Inicial ausente e secundária disponível | Aplicar a precedência específica do workbook. |
| Ausência dos valores necessários após considerar a precedência | Manter pendência compreensível; não apresentar emissão zero como resultado válido. |
| Valor negativo ou unidade incompatível | Rejeitar o valor e orientar a correção. |
| Resultado já repartido por destino | Não tratá-lo silenciosamente como distribuição bruta; distinguir os campos esperados. |
| Arquivo, conta externa ou catálogo de cenários | Não fazem parte do fluxo de cadastro aprovado. |

## 7. O que a pesquisa resolve e o que permanece

| Pergunta da #32 | Resposta |
| --- | --- |
| Existe fonte verificável? | Sim: workbook aponta a DTU; conjunto público da DTU e documentação da Embrapa foram consultados diretamente. |
| Há exemplo de aplicação associado a inicial e secundária? | Sim: glifosato/Soja_Norte_MT, Embrapa, figura 16. Falta o vínculo a uma formulação comercial específica, que o exemplo não fornece. |
| A dose é sempre só metadado? | No motor atual, sim. Na cadeia documentada, a massa de ingrediente ativo participa da conversão de frações em kg/ha. |
| É possível começar sem executar o site? | Sim: o fluxo aprovado recebe digitação manual. O XLSX público fornece evidência para pesquisa/testes, sem preenchimento automático. |
| O motor atual já está certificado para esses dados? | Não. Foram identificadas divergências de mapeamento e sobreposição que exigem resolução e verificação próprias. |
| A pesquisa permite fechar a issue? | Sim, sob o recorte aprovado em 19/09: pesquisa e contrato de entrada manual concluídos. A #33 conserva a implementação, as divergências e a validação funcional pendentes. |

**Encaminhamento aprovado:** encerrar a pesquisa #32 e executar posteriormente a #33 como cadastro manual e consulta dos resultados externos, preservando o comportamento da planilha. Não ficam pendências de parser, exportação autenticada, API, execução do simulador ou catálogo automático para esse escopo. As lacunas de composição comercial não foram declaradas resolvidas: elas deixam de ser pré-requisito para converter doses porque o AgriCycle não fará essa conversão nesta etapa. As divergências de mapeamento permanecem pendências explícitas da implementação.

A distribuição inicial simplifica a situação: ela não diferencia propriedades do ingrediente ativo, clima e solo como faz a modelagem secundária. Essa limitação está explícita em Nemecek et al., seção 6.1. Um cenário inicial pode servir ao inventário sob essas premissas; não deve ser apresentado como previsão local detalhada de lixiviação ou destino posterior do pesticida.

## Referências e rastreabilidade

- **Workbook local:** `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`. Células e hash informados acima. Conferência de fórmula, valor, cache e comentário; sem recálculo.
- **Barizon et al. (2021):** *Modelo PestLCI: parametrização para os cenários brasileiros de produção agrícola*. Embrapa Meio Ambiente, Documentos 132. [Registro oficial][embrapa]. Páginas impressas 19–28; exemplos nas figuras 11 e 13–16. [PDF oficial][embrapa-pdf].
- **Nemecek et al. (2022):** *Operationalising emission and toxicity modelling of pesticides in LCA: the OLCA-Pest project contribution*. International Journal of Life Cycle Assessment 27, 527–542. [DOI][nemecek]. Na cópia DTU com capa de repositório: seção 3.4 na página 6 do PDF, seção 5.1/tabela 3 na página 10, continuação Tier 1B na página 11; as seções identificam o conteúdo independentemente da paginação do arquivo.
- **OLCA-Pest DefaultEmissions V1.0:** [XLSX oficial][defaults]. Abas e células documentadas acima. Aritmética independente do cenário SC42 conferida com decimais. As somas das frações iniciais dos 94 cenários sem buffer diferem de 1 em, no máximo, `1e-9`, na precisão armazenada. Essa conferência não certifica o motor do AgriCycle.
- **Melero, Nemecek e Fantke:** [D5.1, manual V4][manual], agosto de 2019, p. 9; [D3.3, documentação V10][equacoes], pp. 7–8 e 24.
- **Código local:** [MotorPesticidasPestLci](../../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/MotorPesticidasPestLci.java) e [PesticidaPestLciAplicacaoRequest](../../../Backend/src/main/java/com/agricycle/p03/emissoes/pesticidaspestlci/PesticidaPestLciAplicacaoRequest.java).

[embrapa]: https://www.infoteca.cnptia.embrapa.br/infoteca/handle/doc/1134598
[embrapa-pdf]: https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/1134598/1/Barizon-Modelo-PestLCI-2021.pdf
[nemecek]: https://doi.org/10.1007/s11367-022-02048-7
[defaults]: https://backend.orbit.dtu.dk/ws/portalfiles/portal/337037590/OLCA-Pest_DefaultEmissions_V1-0.xlsx
[manual]: https://backend.orbit.dtu.dk/ws/portalfiles/portal/337036788/OLCA-Pest_D5-1_Public.pdf
[equacoes]: https://backend.orbit.dtu.dk/ws/portalfiles/portal/337036784/OLCA-Pest_D3-3_Public.pdf
[projeto]: https://orbit.dtu.dk/en/projects/olca-pest/
