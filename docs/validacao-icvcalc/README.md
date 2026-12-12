# Validação dos motores contra a ICVCalc

A [validação de três inventários completos](inventarios.md) acompanha as entradas do talhão até a prévia, o inventário oficial, o PDF e o pacote ICV. Ela acrescenta 116 leituras da planilha aos ensaios por motor apresentados a seguir.

Em 12/12/2026, os testes cobriram **12 motores, 21 cenários e 182 leituras de fórmulas** da ICVCalc de junho de 2025, versão 1.1. O [registro do Ciclo](../../Backend/src/main/java/com/agricycle/p03/trabalho/MotorCiclo.java) tem 11 motores ativos. Operações agrícolas foi testado separadamente.

**Principal pendência metodológica.** Para 120 m³ de vinhaça em 1 ha, a ICVCalc usa o teor padrão de 0,38 kg N/m³ no NO₂ e deixa de aplicá-lo ao N₂O direto quando o campo está vazio. O AgriCycle considera o mesmo teor nas duas contas. A diferença de **0,716571 kg de N₂O direto** desaparece ao informar 0,38 na planilha. Falta confirmar a intenção dessa assimetria. O [ensaio com e sem teor](nitrogenio.md#vinhaça-sem-teor-informado) isola a questão da mudança já aprovada na deposição atmosférica.

## Resultado por motor

A tabela conta referências por par de cenário e célula. Uma mesma quantidade pode passar por várias fórmulas antes de chegar ao inventário. A coluna de concordâncias considera grandezas equivalentes, na mesma unidade, dentro da precisão dos motores. Os valores do Excel incluem a reinterpretação de `IFNA` descrita abaixo.

| Motor | Casos | Concordâncias / leituras | Resultado nos casos ensaiados |
| --- | ---: | ---: | --- |
| [Amônia](nitrogenio.md#amônia) | 2 | 6/7 | Ureia, esterco e vinhaça somam 26,745315 kg NH₃/ha. Para KNO₃, a planilha soma dois grupos e o sistema aplica um por vez. |
| [Lixiviação de nitrato](nitrogenio.md#nitrato) | 1 | 7/7 | 174,162675 kg NO₃/ha/ano no inventário e 386,734103 no total técnico que alimenta N₂O. |
| [NO₂](nitrogenio.md#no₂) | 1 | 4/4 | 6,236672 kg/ha sem queima. Com queima a composição exige conversão de base. |
| [N₂O no ar](nitrogenio.md#n₂o) | 3 | 10/18 | Deposição revisada em cinco leituras. A vinhaça sem teor afeta outras três. Emissão direta com teor informado e parcela de lixiviação concordam. |
| [Queima de biomassa](carbono.md#queima-de-biomassa) | 1 | 9/9 | Cinco gases conferidos por ocorrência. O Ciclo mantém as massas absolutas para conciliar a área e o período. |
| [Captura de carbono](carbono.md#captura-pela-produção) | 3 | 10/13 | Milho e soja concordam. Com frações medidas e sem perfil FCR, o sistema calcula 1.320 kg CO₂/ha e o Excel retorna zero. |
| [CO₂ fóssil](carbono.md#co₂-fóssil) | 1 | 8/8 | 773,322664 kg de CO₂ em 1 ha com cinco fontes. |
| [Mudança de uso da terra](carbono.md#mudança-de-uso-da-terra) | 1 | 2/2 | A taxa externa de 1,25 t CO₂/ha/ano gera 1.250 kg CO₂/ha/ano. O cálculo de origem do BRLUC fica fora do teste. |
| [Fósforo na água](erosao.md#fósforo-na-água) | 2 | 8/8 | 0,204600 kg P/ha/ano com erosão medida e 0,037960 no caso regional de MT. |
| [Metais pesados](erosao.md#metais-na-água-superficial-e-no-solo) | 3 | 46/46 | Seis espécies. O saldo técnico de −300 mg Cd/ha/ano é preservado e impede a publicação das contribuições de metais. |
| [Operações agrícolas](operacoes-e-pesticidas.md#operações-agrícolas) | 2 | 50/52 | Componentes e emissões concordam. Duas leituras em litros são apenas diagnósticas. 100 L/ha com 20% de biodiesel correspondem a 85,6 kg/ha. |
| [Pesticidas PestLCI](operacoes-e-pesticidas.md#pesticidas-pestlci) | 1 | 2/8 | Ar concorda. O sistema reproduz seis resultados legados para diagnóstico e aplica as frações regionais na repartição. No SC42, conserva 1 kg/ha. |
| **Total** | **21** | **162/182** | **15 leituras com diferenças numéricas intencionais, duas comparações de unidade e três afetadas pela pendência da vinhaça.** |

### Decisões que explicam as diferenças

- **Contagem de N.** O [tratamento de KNO₃](../pesquisa-planilha/amonia/amonia.md#pontos-de-atencao) evita repetir uma aplicação em dois grupos. Para 12 kg N/ha, a ICVCalc soma 1,512 e 0,240 kg NH₃/ha. O AgriCycle usa a parcela do grupo escolhido.
- **Deposição de N₂O.** A [ADR 0030](../adr/0030-n2o-deposicao-usa-nitrogenio-volatilizado.md) usa o N volatilizado como NOx no termo que a planilha preenche com N aplicado. O total cai de 5,836286 para 3,503469 kg de N₂O no cenário sem queima.
- **Medição direta de matéria seca.** A [regra de captura](../implementacao/issue-28.md) permite usar uma medição mesmo quando falta o perfil de resíduos da cultura. Sem dados suficientes, a aplicação mantém a pendência.
- **Destinos de pesticidas.** A [ADR 0028](../adr/0028-pestlci-reparte-fora-do-campo-por-destino-regional.md) usa as frações de solo agrícola, solo natural e água. A planilha busca pH, carbono orgânico e fração agrícola. A soma das quatro linhas no caso SC42 chega a 1,555137278 kg/ha no arquivo original.
- **Unidade de combustível.** A [ADR 0027](../adr/0027-diesel-bx-projeta-massa-dos-componentes.md) usa as massas dos componentes do BX. A linha 787 do inventário transporta litros sob um cabeçalho de massa.

A concordância do cálculo técnico pode coexistir com regras diferentes de uso no inventário. Os capítulos registram as condições de [composição dos gases](carbono.md#queima-de-biomassa), de [período, saldos e teores de metais](erosao.md#diferenças-de-aplicação-das-regras) e o [escopo de pastejo e solos orgânicos](nitrogenio.md#limites-de-aplicação). As decisões citadas são do AgriCycle. Uma errata oficial da ICVCalc exigiria confirmação dos autores.

## Como a referência foi verificada

Arquivo local `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx`, SHA-256 `9A2373172FCB05CD200376A93E013AC790FB89EAD97D6DD8E8F96917EDE9F6EC`. Excel 16.0, compilação 20625. Os [cenários em JSON](../../Backend/src/test/resources/icvcalc) identificam o motor, as entradas e os resultados de referência por aba e endereço. O nome da aba ` Input Data` começa com um espaço.

| Recálculo do Excel | Valores confirmados contra os JSONs | Resultado |
| --- | ---: | --- |
| Fórmulas como estão no arquivo | 133/182 | 48 erros `#NOME?` e um zero por `IFERROR` em `BR - Calc!E159` no caso `n2o-deposicao`, onde a referência é 1,14 |
| Mesmo texto de 40 fórmulas com `IFNA` reinterpretado pelo Excel | 182/182 | Todas as referências reproduzidas em cópias descartáveis |

As 49 diferenças de leitura do arquivo original atingiram captura de carbono (12), erosão regional de fósforo e metais (18), amônia (5) e N₂O (14). O [script](recalcular.ps1) permite reproduzir os dois resultados. Na segunda execução, o Excel recebe de volta o próprio texto de `Formula2` em 12 células de `BR - Calc` e 28 de ` Input Data`. O script exige texto idêntico após a reinterpretação. O arquivo de origem fica intacto. Os 182 resultados confirmam a referência numérica usada nos testes Java. A concordância entre os métodos é a da tabela por motor.

### Limites dos ensaios

O Excel reabre a cópia a cada caso, com macros, eventos e atualização de vínculos desativados. Ele executa `CalculateFullRebuild`. Nenhuma saída comparada é preenchida pelo teste. Em 17 cenários, todas as entradas são células sem fórmula. Nos quatro restantes, o roteiro substitui os seguintes resultados intermediários para isolar o cálculo seguinte.

| Cenário | Resultados fixados na cópia | Alcance |
| --- | --- | --- |
| `metais-medido` | `BR - Calc!C287:D292` | Retirada pela colheita e saldo com aportes normalizados |
| `no2-vinhaca` | ` Input Data!I149,I477,I488,I656,I668` e `BR - Calc!E24,I40,D46` | NO₂ a partir de N aplicado e parcelas de amônia |
| `no3-sqcb` | ` Input Data!I149,I477,I499,I656,I668` | Suprimento, lixiviação direta e total técnico |
| `n2o-deposicao` | ` Input Data!I149,I477` e `BR - Calc!E24,I40,E61` | Emissão direta, deposição e lixiviação a partir dos aportes declarados |

O recálculo exige fórmula e valor numérico com diferença máxima de `max(10⁻¹², |referência| × 10⁻¹²)`. O [comparador Java](../../Backend/src/test/java/com/agricycle/p03/emissoes/IcvCalc.java) usa tolerância absoluta de 0,000001 na unidade da grandeza, com limites menores onde a escala exige. Em diferenças conhecidas, o teste verifica em separado a referência da planilha e o resultado adotado pelo sistema. A matriz cobre os cenários identificados. Não permite inferir equivalência de todos os catálogos, culturas, territórios, históricos e combinações de entradas.

## Reproduzir

### Conferir o software

A execução de 12/12/2026 passou nos **209 testes de 26 classes**, sem falhas, erros ou testes ignorados. A seleção inclui os cenários da ICVCalc e testes existentes dos motores e da integração com o Ciclo. O [teste de cobertura](../../Backend/src/test/java/com/agricycle/p03/trabalho/IcvCalcCoberturaTest.java) compara a lista de motores dos cenários ao registro do Ciclo.

Na pasta `Backend`, com Java 21 e Maven, o comando abaixo executa essa seleção com os JSONs e dispensa o Excel.

```powershell
mvn "-Dtest=IcvCalc*Test,Issue33PestLciIntegrationTest,AmoniaBrMotorTest,Motor*Test,CatalogoFatoresEmissaoOperacaoTest,CadeiaNitrogenioIntegrationTest,Issue30ErosaoIntegrationTest,Issue28*IntegrationTest,RequisitosFosforoMetaisIntegrationTest" test
```

### Conferir as referências no Excel

Na raiz do projeto, com PowerShell no Windows e Excel instalado, rode as duas verificações separadamente. A primeira termina com erro se a instalação reproduzir a incompatibilidade de leitura. A segunda exige uma versão do Excel com `Formula2`.

```powershell
powershell.exe -NoProfile -File .\docs\validacao-icvcalc\recalcular.ps1
powershell.exe -NoProfile -File .\docs\validacao-icvcalc\recalcular.ps1 -ReinterpretarIfna
```

Use `-Detalhes` para ver cada fórmula, valor lido e valor de referência. Para isolar o caso da vinhaça, acrescente `-Cenario 'n2o-vinhaca*'`. A opção `-Planilha` aceita outro caminho para o mesmo arquivo. O script confere o hash antes e depois do teste e rejeita outra versão. Uma nova versão requer revisar fórmulas, unidades e decisões antes de atualizar os valores esperados.
