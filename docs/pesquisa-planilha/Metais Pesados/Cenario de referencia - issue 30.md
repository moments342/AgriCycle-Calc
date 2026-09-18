# Cenário bibliográfico e validação integrada — issue 30

Pesquisa e execução em 18/09/2026. Este cenário verifica o caminho completo de entrada manual, conversão, cálculo e proveniência. As concentrações são estatísticas publicadas de materiais agrícolas; as atividades são simuladas. Não representa uma lavoura medida, recomendação de adubação, catálogo universal ou balanço de metais totais com equivalência analítica demonstrada.

## Evidências e decisões

- [Matriz de cobertura da planilha](Matriz%20de%20cobertura%20-%20issue%2030.md): nenhum dos 41 registros tem os seis campos numéricos.
- [Insumos](Fontes%20de%20insumos%20-%20issue%2030.md): CONTASOL 2012, nitrato de amônio, tabela 49/p.117, e esterco bovino de corte/pastagem, tabela 101/p.142. Ambos reportam extração **pseudototal**; são utilizados como estatísticas publicadas, sem preencher observações abaixo do limite.
- [Colheita](Fontes%20de%20colheita%20-%20issue%2030.md): IPE 1994, material 556, grãos de trigo, p.19. Usamos o vetor integral de medianas; Cu em mg/kg e os demais cinco convertidos de µg/kg para mg/kg. Não foi montado um vetor juntando As de uma amostra aos outros metais de outra.
- [Metodologia e proveniência](Metodologia%20e%20proveniencia%20-%20issue%2030.md): diferenças entre bases, SALCA original, referências do solo e limites da adaptação brasileira.
- [Revisão independente](Revisao%20do%20cenario%20-%20issue%2030.md): fontes, aritmética e alcance conferidos separadamente da integração.

A [ficha literal usada nos testes](../../../Backend/src/test/resources/metais-cenario-bibliografico.json) preserva os valores, fontes e resultados esperados. Nenhum valor foi adicionado ao catálogo de produção. As fontes longas são registradas nos campos existentes e congeladas no snapshot.

## Atividades e conversões

| Entrada | Valor | Natureza |
| --- | --- | --- |
| Área | 2 ha | Hipótese |
| Referência anual | 2026; ciclo de 01/01 a 30/06, totais anuais confirmados | Hipótese; não ratear pelo número de dias |
| Nitrato de amônio sem MgO | 300 kg produto/ha; total 600 kg | Dose hipotética; CONTASOL tabela 46/p.109 fornece NPK 27/0/0 |
| Esterco bovino | 25 t frescas/ha; total 50 t | Dose hipotética |
| MS do esterco | 20%; 5.000 kg MS/ha | Hipótese dentro da classe 15–25% EOM4SOIL; não é MS medida do material CONTASOL |
| Colheita | 6 t frescas no Ciclo; 3 t/ha | Hipótese |
| MS dos grãos | 85%; 2.550 kg MS/ha | Parâmetro transferido do SALCA 2006, tabela 6/p.30; não é umidade medida no IPE556 |
| Solo erodido | 1.000 kg solo/ha/ano | Hipótese no campo manual; não é medição |
| Acumulação; entrega à água | 1,86; 0,2 | Parâmetros herdados |

A dose mineral está em massa de produto e seu teor também: **não multiplicar os metais por 27% N**. A dose orgânica é convertida para matéria seca antes de multiplicar pelos teores. Nenhuma dose está em volume; densidade é dispensada. O N total do esterco não foi inventado para desbloquear motores de nitrogênio independentes.

## Memória de cálculo

O script [conferir_cenario.py](scripts/conferir_cenario.py) usa apenas a biblioteca decimal do Python e a ficha de referência. Não importa o motor nem consulta respostas da aplicação; não reescreve os esperados. Cada resultado é confrontado com literais previamente fixados. Reprodução a partir da raiz:

```text
python "docs/pesquisa-planilha/Metais Pesados/scripts/conferir_cenario.py"
```

Para cada metal, em mg/ha/ano: mineral = 300 × teor por produto; orgânico = 5.000 × teor por MS; retirada = 2.550 × teor da colheita; saldo = mineral + orgânico − retirada; água = teor fixo do solo × 1.000 × 1,86 × 0,2. A conversão para kg do Ciclo multiplica por 2 ha e divide por 1.000.000. O saldo técnico e a água são saídas distintas da fórmula herdada; não se subtrai água novamente do saldo.

| Metal | Mineral mg/ha/ano | Orgânico mg/ha/ano | Retirada mg/ha/ano | Saldo kg/Ciclo/ano | Água kg/Ciclo/ano |
| --- | ---: | ---: | ---: | ---: | ---: |
| Cd | 55,2 | 1.100 | 752,25 | 0,000806 | 0,000324 |
| Cu | 53,7 | 173.150 | 12.750 | 0,320907 | 0,032810 |
| Pb | 89,7 | 600 | 510 | 0,000359 | 0,013857 |
| Cr | 157,2 | 41.200 | 765 | 0,081184 | 0,046686 |
| Hg | 4,2 | 300 | 15,3 | 0,000578 | 0,000037 |
| As | 29,7 | 1.700 | 933,3 | 0,001593 | 0,004780 |

Resultados em kg apresentados a seis casas, `HALF_UP`, sem significar precisão analítica equivalente. A revisão independente contém os totais exatos e o efeito do arredondamento intermediário na projeção por tonelada, especialmente As. As incertezas das fontes não são propagadas pelo motor atual; esta validação é determinística.

## Limites que permanecem explícitos

Os insumos têm extração pseudototal por água régia. O IPE combina resultados interlaboratoriais com métodos próprios; a equivalência de recuperação entre matrizes não foi demonstrada. Faltam os anexos CONTASOL com limites individuais e tratamento completo de resultados censurados; o IPE não fornece LOD/LOQ individual. Usamos as estatísticas numéricas publicadas, sem afirmar que todas as observações eram quantificáveis.

O solo fixo é Cd 0,435; Cu 44,1; Pb 18,625; Cr 62,75; Hg 0,05; As 6,425 mg/kg, herdado de SP35%/MG65%. As fontes normativas CETESB/COPAM trazem Cd como `<0,5`/`<0,4`, enquanto o legado aplica os limites como números. A justificativa externa da ponderação 35/65 não foi encontrada. Esses parâmetros são registrados como herança do modelo, não como medição ou regionalização da fazenda. A validação não altera nem certifica essa escolha metodológica.

## Execução e alcance do aceite

Resultados de execução e comandos finais são registrados em [docs/implementacao/issue-30.md](../../implementacao/issue-30.md). O novo teste HTTP usa a aplicação real, salva/relê o documento, conclui com idempotência, consulta snapshots e compara todas as parcelas dos seis metais e as doze contribuições da prévia. O percurso de navegador preenche, salva, retoma e confere números e fontes nas três larguras exigidas.

Com esses percursos aprovados, o cenário satisfaz o aceite de referência bibliográfica reproduzível definido no plano da #30. Isso não encerra a certificação geral do MVP/#41 nem substitui validação de campo ou revisão científica integral do modelo. Após autorização, o conjunto foi publicado na `main` em `75cab3f` e a #30 foi fechada como `completed`, com 10/10 critérios; GitHub e Trello foram atualizados e conferidos em 18/09/2026. O registro de publicação está na documentação de implementação vinculada acima.
