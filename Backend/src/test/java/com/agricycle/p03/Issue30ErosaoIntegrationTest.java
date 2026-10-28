package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** Fronteira HTTP. Oráculos do exemplo registrado em docs/implementacao/issue-30.md. */
class Issue30ErosaoIntegrationTest extends IntegrationTestSupport {
    @Test
    void cenarioBibliograficoPreservaFontesEConfereSeisMetaisNaApiENaPrevia() throws Exception {
        JsonNode ficha;
        try (var arquivo = getClass().getResourceAsStream("/metais-cenario-bibliografico.json")) {
            ficha = objectMapper.readTree(arquivo);
        }
        var fontes = ficha.path("fontes"); var entradas = ficha.path("entradas");
        var caso = preparar();
        var mineral = configurarMetais(caso);
        caso.documento().put("nome", "Cenário bibliográfico CONTASOL/IPE556").put("culturaCodigo", "spring-wheat");
        caso.documento().withObject("erosao").withObject("consolidada").withObject("origens")
                .put("soloErodidoMedidoKgHaAno", fontes.path("erosao").asText());
        var ambiente = caso.documento().withObject("contextoAmbiental");
        ambiente.set("fracaoMateriaSecaManual", medida("85", "%"));
        ambiente.withObject("origens").put("baseProducao", fontes.path("atividade").asText())
                .put("fracaoMateriaSecaManual", fontes.path("msColheita").asText());
        var metais = caso.documento().withObject("metais").put("fontePeriodo", fontes.path("atividade").asText());
        metais.set("teoresColheita", teoresBibliograficos("mg/kg MS", fontes.path("colheita").asText(), entradas.path("colheita")));
        mineral.put("produto", "Nitrato CONTASOL 27% N");
        mineral.set("quantidade", medida("300", "kg/ha"));
        mineral.withObject("mineral").put("grupo", "AMMONIUM_NITRATE_AN").putObject("composicaoManual")
                .put("percentualN", "27").put("percentualP2o5", "0").put("percentualK2o", "0").put("fonte", fontes.path("npk").asText());
        mineral.withObject("metais").set("teores", teoresBibliograficos("mg/kg produto", fontes.path("mineral").asText(), entradas.path("mineral")));
        var etapa = (ObjectNode) caso.documento().path("etapas").get(0);
        var organico = etapa.withArray("entradas").addObject().put("id", UUID.randomUUID().toString())
                .put("produto", "Esterco bovino CONTASOL").put("tipo", "FERTILIZANTE_ORGANICO").put("declaracao", "INFORMADO");
        organico.set("quantidade", medida("25", "t/ha"));
        organico.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "STAPLE_MANURE");
        var analiseOrganica = organico.putObject("metais").put("fonteMateriaSeca", fontes.path("msOrganico").asText());
        analiseOrganica.set("fracaoMateriaSeca", medida("20", "%"));
        analiseOrganica.set("teores", teoresBibliograficos("mg/kg MS", fontes.path("organico").asText(), entradas.path("organico")));
        salvar(caso);
        assertThat(getOk(caso.caminho(), caso.token()).path("documento")).isEqualTo(caso.documento());
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(snapshot.path("documento")).isEqualTo(caso.documento());
        var resultado = snapshot.path("resultado");
        assertThat(resultado.path("rendimentoMateriaSecaKgHaAno").decimalValue()).isEqualByComparingTo("2550");
        for (String campo : List.of("entradaMineralMgHaAno", "entradaManureMgHaAno", "retiradaColheitaMgHaAno",
                "soloAgricolaMgHaAno", "erosaoAguaSuperficialMgHaAno", "soloAgricolaKgTalhaoAno", "erosaoAguaSuperficialKgTalhaoAno")) {
            for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as"))
                assertThat(resultado.path(campo).path(metal).decimalValue()).as(campo + "/" + metal)
                        .isEqualByComparingTo(ficha.path("esperado").path(campo).path(metal).asText());
        }
        var adaptacao = snapshot.path("adaptacao");
        assertThat(adaptacao.path("fontePeriodo").asText()).isEqualTo(fontes.path("atividade").asText());
        assertThat(adaptacao.path("fonteTeorColheita").asText()).isEqualTo(fontes.path("colheita").asText());
        assertThat(adaptacao.path("origensAplicacoes")).hasSize(2);
        assertThat(adaptacao.toString()).contains(fontes.path("mineral").asText(), fontes.path("organico").asText(), fontes.path("msOrganico").asText());
        var previa = previa(caso);
        assertThat(resultadoDoMotor(previa.path("motores"), "METAIS_PESADOS").path("snapshotAtual").path("id")).isEqualTo(snapshot.path("id"));
        var contribuicoes = new java.util.ArrayList<JsonNode>();
        previa.path("contribuicoes").forEach(c -> { if ("METAIS_PESADOS".equals(c.path("motor").asText())) contribuicoes.add(c); });
        assertThat(contribuicoes).hasSize(12);
        for (var contribuicao : contribuicoes) {
            String compartimento = contribuicao.path("compartimento").asText();
            assertThat(compartimento).isIn("AGUA", "SOLO");
            assertThat(contribuicao.path("subcompartimento").asText()).isEqualTo("AGUA".equals(compartimento) ? "SUPERFICIAL" : "AGRICOLA");
            assertThat(contribuicao.path("baseTemporal").asText()).isEqualTo("ANUAL");
            assertThat(contribuicao.path("unidade").asText()).isEqualTo("kg");
            String campo = "AGUA".equals(compartimento) ? "erosaoAguaSuperficialKgTalhaoAno" : "soloAgricolaKgTalhaoAno";
            assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo(
                    ficha.path("esperado").path(campo).path(contribuicao.path("substancia").asText().toLowerCase()).asText());
        }
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "FOSFORO_AGUA").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("0.409200");
    }

    private ObjectNode teoresBibliograficos(String unidade, String fonte, JsonNode valores) {
        var teores = objectMapper.createObjectNode().put("unidade", unidade).put("fonte", fonte);
        teores.set("valores", valores.deepCopy());
        return teores;
    }

    @Test
    void medicaoSemCitacaoProduzFosforoSemExigirFonte() throws Exception {
        var caso = preparar();
        var bloco = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); bloco.putArray("recortes");
        bloco.putObject("consolidada").set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        salvar(caso);
        assertThat(resultadoDoMotor(concluir(caso).path("snapshots"), "FOSFORO_AGUA").at("/resultado/fosforoAguaKgPHaAno").decimalValue()).isEqualByComparingTo("0.204600");
    }
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void metaisPorTalhaoNaoCompensamRecorteNegativoComSaldoPositivoDeOutro(boolean negativo) throws Exception {
        var caso = preparar(true); var original = configurarMetais(caso);
        var erosao = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes");
        var producao = caso.documento().putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
        caso.documento().set("producao", medida("", "t"));
        var etapa = (ObjectNode) caso.documento().path("etapas").get(0);
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", caso.documento().path("talhaoIds"));
        etapa.putArray("entradas"); var aplicacoes = etapa.putArray("recortes");
        for (int i = 0; i < 2; i++) {
            String id = caso.documento().path("talhaoIds").get(i).asText();
            var dados = erosao.addObject().put("talhaoId", id).putObject("dados");
            dados.set("soloErodidoMedidoKgHaAno", medida(i == 0 ? "1000" : "2000", "kg solo/ha/ano"));
            dados.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética por recorte");
            producao.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("quantidade", medida(i == 0 ? "2" : "4", "t"));
            var entrada = original.deepCopy().put("id", UUID.randomUUID().toString());
            entrada.set("quantidade", medida(i == 0 ? negativo ? "0.05" : "1" : "2", "t"));
            aplicacoes.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").putArray("entradas").add(entrada);
        }
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        assertThat(snapshot.path("resultado").path("soloAgricolaKgTalhaoAno").path("cd").decimalValue())
                .isEqualByComparingTo(negativo ? "0.001750" : "0.002700");
        assertThat(snapshot.path("resultado").path("erosaoAguaSuperficialKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo("0.000486");
        assertThat(snapshot.path("situacao").asText()).isEqualTo(negativo ? "COM_ERRO" : "ATUAL");
        if (negativo) assertThat(previa(caso).path("contribuicoes")).noneMatch(c -> "METAIS_PESADOS".equals(c.path("motor").asText()));
        else assertThat(snapshot.path("resultado").path("soloAgricolaPorToneladaKg").path("cd").decimalValue()).isEqualByComparingTo("0.000450");
    }

    @Test
    void recorteDeErosaoIncompletoNaoGeraContribuicaoParcial() throws Exception {
        var caso = preparar(true); configurarMetais(caso);
        var recortes = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes");
        recortes.addObject().put("talhaoId", caso.documento().path("talhaoIds").get(0).asText()).putObject("dados");
        salvar(caso);
        var lote = concluir(caso);
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "FOSFORO_AGUA").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "METAIS_PESADOS").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(previa(caso).path("contribuicoes")).noneMatch(c -> List.of("FOSFORO_AGUA", "METAIS_PESADOS").contains(c.path("motor").asText()));
    }

    @ParameterizedTest
    @CsvSource({"mg/kg N,200,0.000100", "mg/kg P2O5,400,0.000500", "mg/kg K2O,600,0.000900"})
    void baseDoTeorExplicitaReutilizaComposicaoNpkOriginal(String unidade, String entradaEsperada, String saldoEsperado) throws Exception {
        var caso = preparar(); var entrada = configurarMetais(caso);
        entrada.put("produto", "Produto sintético 10-20-30");
        entrada.withObject("mineral").putObject("composicaoManual").put("percentualN", "10").put("percentualP2o5", "20")
                .put("percentualK2o", "30").put("fonte", "Laudo sintético NPK original");
        entrada.withObject("metais").set("teores", teores(unidade, "2", "2", "2", "2", "2", "2"));
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("resultado").path("entradaMineralMgHaAno").path("cd").decimalValue()).isEqualByComparingTo(entradaEsperada);
        assertThat(snapshot.path("resultado").path("soloAgricolaKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo(saldoEsperado);
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes").get(0).path("fonteComposicaoNpk").asText()).isEqualTo("Laudo sintético NPK original");
    }

    @Test
    void medicaoZeroDispensaFontesDeFatoresNaoUtilizados() throws Exception {
        var caso = preparar(); configurarMetais(caso);
        var dados = (ObjectNode) caso.documento().path("erosao").path("consolidada");
        dados.set("soloErodidoMedidoKgHaAno", medida("0", "kg solo/ha/ano"));
        dados.set("kErodibilidade", medida("0.02", "t h/MJ/mm"));
        salvar(caso);
        var lote = concluir(caso);
        assertThat(resultadoDoMotor(lote.path("snapshots"), "FOSFORO_AGUA").path("resultado").path("soloErodidoKgHaAno").decimalValue()).isZero();
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "METAIS_PESADOS").path("situacao").asText()).isEqualTo("ATUAL");
    }

    @Test
    void ajusteDeFosforoSemCitacaoMantemAmbosOsConsumidoresSuficientes() throws Exception {
        var caso = preparar(); configurarMetais(caso);
        ((ObjectNode) caso.documento().path("erosao").path("consolidada")).set("teorFosforoTopsoilKgPKgSolo", medida("0.001", "kg P/kg solo"));
        salvar(caso);
        var lote = concluir(caso);
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "FOSFORO_AGUA").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "METAIS_PESADOS").path("situacao").asText()).isEqualTo("ATUAL");
    }

    @Test
    void saldoNegativoPermaneceDiagnosticoENaoPublicaNemAguaNemSolo() throws Exception {
        var caso = preparar(); configurarMetais(caso);
        ((ObjectNode) caso.documento().path("metais").path("teoresColheita").path("valores")).put("cd", "1");
        salvar(caso);
        var lote = concluir(caso);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(snapshot.path("resultado").path("soloAgricolaKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo("-0.001000");
        assertThat(snapshot.path("resultado").path("retiradaColheitaMgHaAno").path("cd").decimalValue()).isEqualByComparingTo("1500");
        var previa = previa(caso);
        assertThat(previa.path("contribuicoes")).noneMatch(c -> "METAIS_PESADOS".equals(c.path("motor").asText()));
        assertThat(resultadoDoMotor(previa.path("motores"), "METAIS_PESADOS").path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "FOSFORO_AGUA").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("0.4092");
    }

    @Test
    void teorDeAplicacaoSemFontePermiteCalcularMetais() throws Exception {
        verificarSemCitacao((caso, entrada) -> entrada.withObject("metais").withObject("teores").put("fonte", ""));
    }

    @Test
    void teorDeColheitaSemFontePermiteCalcularMetais() throws Exception {
        verificarSemCitacao((caso, entrada) -> caso.documento().withObject("metais").withObject("teoresColheita").put("fonte", ""));
    }

    @Test
    void arsenioAusenteNaoViraConcentracaoZero() throws Exception {
        verificarPendenciaMetais((caso, entrada) -> entrada.withObject("metais").withObject("teores").withObject("valores").put("as", ""), "Teor de As");
    }

    @Test
    void mercurioAusenteNaoViraConcentracaoZero() throws Exception {
        verificarPendenciaMetais((caso, entrada) -> entrada.withObject("metais").withObject("teores").withObject("valores").put("hg", ""), "Teor de Hg");
    }

    @Test
    void massaNaoViraVolumeSemDensidade() throws Exception {
        verificarPendenciaMetais((caso, entrada) -> entrada.withObject("metais").withObject("teores").put("unidade", "mg/L"), "densidade");
    }

    @Test
    void totaisNaoConfirmadosComoAnuaisNaoSaoExtrapolados() throws Exception {
        verificarPendenciaMetais((caso, entrada) -> caso.documento().withObject("metais").put("baseAnualConfirmada", false), "Confirme");
    }

    @Test
    void materiaSecaAcimaDeCemPorCentoMantemMetaisPendentes() throws Exception {
        verificarPendenciaMetais((caso, entrada) -> caso.documento().withObject("contextoAmbiental").withObject("fracaoMateriaSecaManual").put("valor", "101"), "Matéria seca colhida");
    }

    @Test
    void baseAnualConfirmadaSemFontePermiteCalcularMetais() throws Exception {
        verificarSemCitacao((caso, entrada) -> caso.documento().withObject("metais").put("fontePeriodo", ""));
    }

    private void verificarSemCitacao(java.util.function.BiConsumer<Caso, ObjectNode> alterar) throws Exception {
        var caso = preparar(); var entrada = configurarMetais(caso); alterar.accept(caso, entrada); salvar(caso);
        var calculo = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "METAIS_PESADOS");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(resultadoDoMotor(concluir(caso).path("snapshots"), "METAIS_PESADOS").at("/resultado/soloAgricolaKgTalhaoAno/cd").decimalValue()).isEqualByComparingTo("0.001700");
    }

    private void verificarPendenciaMetais(java.util.function.BiConsumer<Caso, ObjectNode> alterar, String motivo) throws Exception {
        var caso = preparar(); var entrada = configurarMetais(caso);
        alterar.accept(caso, entrada);
        salvar(caso);
        var lote = concluir(caso);
        var avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "METAIS_PESADOS");
        assertThat(avaliacao.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(avaliacao.path("motivo").asText()).containsIgnoringCase(motivo);
        assertThat(lote.path("snapshots")).noneMatch(snapshot -> "METAIS_PESADOS".equals(snapshot.path("motor").asText()));
        assertThat(previa(caso).path("contribuicoes")).noneMatch(contribuicao -> "METAIS_PESADOS".equals(contribuicao.path("motor").asText()));
    }

    @ParameterizedTest
    @CsvSource({"mg/kg MS,2,t,50,1000", "mg/kg produto,2,m3,50,2000", "mg/L,2,m3,50,2000"})
    void usaUnidadeOriginalETeorDoEstercoSemRedigitarDose(String unidade, String quantidade, String unidadeQuantidade, String ms, String esperadoMg) throws Exception {
        var caso = preparar(); var entrada = configurarMetais(caso);
        entrada.put("tipo", "FERTILIZANTE_ORGANICO").put("produto", "Esterco de teste"); entrada.remove("mineral");
        entrada.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "STAPLE_MANURE").put("densidadeKgM3", "1000");
        entrada.set("quantidade", medida(quantidade, unidadeQuantidade));
        var composicao = (ObjectNode) entrada.path("metais");
        composicao.set("teores", teores(unidade, "2", "2", "2", "2", "2", "2"));
        if ("mg/kg MS".equals(unidade)) { composicao.set("fracaoMateriaSeca", medida(ms, "%")); composicao.put("fonteMateriaSeca", "Laudo sintético MS do esterco"); }
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("resultado").path("entradaManureMgHaAno").path("cd").decimalValue()).isEqualByComparingTo(esperadoMg);
        assertThat(snapshot.path("resultado").path("entradaMineralMgHaAno").path("cd").decimalValue()).isZero();
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes").get(0).path("quantidadeOriginal")).isEqualTo(entrada.path("quantidade"));
    }

    @Test
    void fallbackRegionalUsaAFonteCongeladaEAjusteManualTemPrecedencia() throws Exception {
        var caso = preparar(false, "MESORREGIAO:AGRESTE ALAGOANO");
        var bloco = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); bloco.putArray("recortes"); bloco.putObject("consolidada").put("fatoresRegionaisConfirmados", true);
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.path("resultado").path("soloErodidoKgHaAno").decimalValue()).isEqualByComparingTo("246.886241");
        assertThat(snapshot.path("resultado").path("fosforoAguaKgPTalhaoAno").decimalValue()).isEqualByComparingTo("0.101026");
        assertThat(snapshot.path("origensAmbientais")).anySatisfy(o -> assertThat(o.path("fonte").asText()).contains("REGIONAL:", "fatores-regionais-br.csv"));
    }

    @Test
    void fatoresManuaisPreservamFonteEZeroExplicito() throws Exception {
        var caso = preparar();
        var bloco = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); bloco.putArray("recortes"); var dados = bloco.putObject("consolidada");
        var fontes = dados.putObject("origens");
        Map.of("kErodibilidade", "0.02", "lsDeclividade", "1.5", "c1FatorCultura", "0.3", "c2FatorPreparoSolo", "0.4", "rErosividade", "500")
                .forEach((campo, valor) -> {
                    dados.set(campo, medida(valor, campo.equals("kErodibilidade") ? "t h/MJ/mm" : campo.equals("rErosividade") ? "MJ mm/ha/h/ano" : "fracao"));
                    fontes.put(campo, "Fator sintético independente de " + campo);
                });
        // Zero explícito sobrepõe o padrão de fração até o rio; não vira 0,2.
        dados.set("fracaoSoloErodidoChegaRio", medida("0", "fracao")); fontes.put("fracaoSoloErodidoChegaRio", "Medição sintética de zero");
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.path("resultado").path("soloErodidoKgHaAno").decimalValue()).isEqualByComparingTo("900");
        assertThat(resultadoDoMotor(previa(caso).path("contribuicoes"), "FOSFORO_AGUA").path("quantidadeAbsoluta").decimalValue()).isZero();
    }

    @Test
    void reutilizaMassaAplicadaEMateriaSecaComSeisTeoresRastreaveis() throws Exception {
        var caso = preparar();
        var entrada = configurarMetais(caso);
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("resultado").path("rendimentoMateriaSecaKgHaAno").decimalValue()).isEqualByComparingTo("1500");
        assertThat(snapshot.path("resultado").path("entradaMineralMgHaAno").path("cd").decimalValue()).isEqualByComparingTo("1000");
        assertThat(snapshot.path("resultado").path("retiradaColheitaMgHaAno").path("cd").decimalValue()).isEqualByComparingTo("150");
        assertThat(snapshot.path("resultado").path("soloAgricolaKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo("0.001700");
        assertThat(snapshot.path("resultado").path("erosaoAguaSuperficialKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo("0.000324");
        var previa = previa(caso);
        var contribuicoes = new java.util.ArrayList<JsonNode>();
        previa.path("contribuicoes").forEach(c -> { if ("METAIS_PESADOS".equals(c.path("motor").asText())) contribuicoes.add(c); });
        assertThat(contribuicoes).hasSize(12).allSatisfy(c -> assertThat(c.path("baseTemporal").asText()).isEqualTo("ANUAL"));
        assertThat(contribuicoes.stream().map(c -> c.path("substancia").asText()).distinct()).containsExactlyInAnyOrder("Cd", "Cu", "Pb", "Cr", "Hg", "As");
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes").get(0).path("quantidadeOriginal")).isEqualTo(entrada.path("quantidade"));
    }

    private ObjectNode configurarMetais(Caso caso) {
        var bloco = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); bloco.putArray("recortes");
        var erosao = bloco.putObject("consolidada");
        erosao.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        erosao.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética anual");
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.set("fracaoMateriaSecaManual", medida("50", "%"));
        ambiente.putObject("origens").put("baseProducao", "Balança sintética").put("fracaoMateriaSecaManual", "Análise sintética MS");
        var metais = caso.documento().putObject("metais").put("anoReferencia", "2026")
                .put("baseAnualConfirmada", true).put("fontePeriodo", "Totais anuais sintéticos de 2026");
        metais.set("teoresColheita", teores("mg/kg MS", "0.1", "0.1", "0.1", "0.1", "0.1", "0.1"));
        var etapa = caso.documento().withArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString())
                .put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("2", "t")); entrada.putObject("mineral").put("grupo", "UREA");
        entrada.putObject("metais").set("teores", teores("mg/kg produto", "1", "2", "3", "4", "5", "6"));
        return entrada;
    }

    private ObjectNode teores(String unidade, String cd, String cu, String pb, String cr, String hg, String as) {
        var teores = objectMapper.createObjectNode().put("unidade", unidade).put("fonte", "Análise sintética de regressão, não é catálogo de produção");
        teores.putObject("valores").put("cd", cd).put("cu", cu).put("pb", pb).put("cr", cr).put("hg", hg).put("as", as);
        return teores;
    }

    @ParameterizedTest
    @ValueSource(strings = {"apagado", "invalido", "apagadoConfirmado"})
    void rascunhoPreservaDadosSemTransformarAusenciaOuErroEmConsentimento(String estado) throws Exception {
        var caso = preparar(false, "MESORREGIAO:AGRESTE ALAGOANO");
        caso.documento().put("culturaCodigo", "cana-de-acucar"); // Sem remoção automática por FCR para isolar a pendência de erosão.
        var bloco = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); bloco.putArray("recortes");
        var dados = bloco.putObject("consolidada");
        if (!estado.equals("legado")) dados.put("fatoresRegionaisConfirmados", estado.equals("apagadoConfirmado"));
        if (estado.startsWith("apagado") || estado.equals("invalido")) {
            dados.set("soloErodidoMedidoKgHaAno", medida(estado.equals("invalido") ? "abc" : "", "kg solo/ha/ano"));
            dados.putObject("origens").put("soloErodidoMedidoKgHaAno", "Laudo preservado");
        }
        var ambiente = caso.documento().putObject("contextoAmbiental");
        ambiente.set("profundidadeRaizM", medida("", "cm"));
        ambiente.putObject("origens").put("profundidadeRaizM", "Perfil de solo preservado");
        salvar(caso);
        assertThat(getOk(caso.caminho(), caso.token()).path("documento")).isEqualTo(caso.documento());
        var resposta = postResponse(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2,
                "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(resposta.getStatusCode().value()).as(resposta.getBody()).isEqualTo(422);
        assertThat(resposta.getBody()).contains("solo erodido medido");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.caminho(), caso.token()).path("documento")).isEqualTo(caso.documento());
    }

    @Test
    void calculaCadaRecorteSemExigirRateioDaProducaoConsolidada() throws Exception {
        var caso = preparar(true);
        var bloco = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA");
        var recortes = bloco.putArray("recortes");
        for (int i = 0; i < 2; i++) {
            var dados = recortes.addObject().put("talhaoId", caso.documento().path("talhaoIds").get(i).asText()).putObject("dados");
            dados.set("soloErodidoMedidoKgHaAno", medida(i == 0 ? "1000" : "2000", "kg solo/ha/ano"));
            dados.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética por recorte");
        }
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        assertThat(snapshot.path("resultado").path("fosforoAguaKgPTalhaoAno").decimalValue()).isEqualByComparingTo("0.613800");
        assertThat(snapshot.path("resultado").path("porToneladaKgP").decimalValue()).isEqualByComparingTo("0.102300");
        assertThat(snapshot.path("subexecucoes").get(0).path("resultado").path("porToneladaKgP").isNull()).isTrue();
    }

    @Test
    void retomaMedicaoEProduzFosforoAnualSemRatearPelosSeisMesesDoCiclo() throws Exception {
        var caso = preparar();
        var dados = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA");
        dados.putArray("recortes");
        var erosao = dados.putObject("consolidada");
        erosao.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        erosao.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética de regressão, 2026");
        salvar(caso);
        assertThat(getOk(caso.caminho(), caso.token()).path("documento").path("erosao")).isEqualTo(dados);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        var lote = concluir(caso);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.path("resultado").path("fosforoAguaKgPTalhaoAno").decimalValue()).isEqualByComparingTo("0.409200");
        var previa = previa(caso);
        var contribuicao = resultadoDoMotor(previa.path("contribuicoes"), "FOSFORO_AGUA");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("0.409200");
        assertThat(contribuicao.path("baseTemporal").asText()).isEqualTo("ANUAL");
        assertThat(contribuicao.path("compartimento").asText()).isEqualTo("AGUA");
        assertThat(contribuicao.path("subcompartimento").asText()).isEqualTo("SUPERFICIAL");
        assertThat(snapshot.path("adaptacao").path("origensAmbientais").toString()).contains("Medição sintética");
    }

    private Caso preparar() throws Exception { return preparar(false); }
    private Caso preparar(boolean territorial) throws Exception { return preparar(territorial, "UNIDADE_FEDERATIVA:Mato Grosso"); }
    private Caso preparar(boolean territorial, String regiao) throws Exception {
        String token = tokenUsuario("erosao30-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Erosão", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "1"), Map.of("nome", "Sul", "area", "1")) : List.of(),
                        "regiaoId", regiao, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ids = new java.util.ArrayList<String>();
        fazenda.path("talhoes").forEach(t -> ids.add(t.path("id").asText()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Anual", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES",
                        "talhaoIds", ids, "condicaoClimatica", "WARM", "solo", Map.of("ph", "6.5", "fonte", "Laudo sintético"),
                        "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("schemaVersao", 10).put("nome", "Seis meses").put("culturaCodigo", "maize")
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        if (territorial) {
            doc.set("talhaoIds", objectMapper.valueToTree(ids));
            var areas = doc.putArray("areasTalhoes");
            ids.forEach(id -> areas.addObject().put("talhaoId", id).set("area", medida("1", "ha")));
        }
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private void salvar(Caso caso) throws Exception {
        putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(), "versaoEsperada", 1,
                "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }
    private JsonNode concluir(Caso caso) throws Exception {
        var comando = Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var resposta = postResponse(caso.caminho() + "/conclusao", caso.token(), comando);
        assertThat(resposta.getStatusCode().value()).as(resposta.getBody()).isEqualTo(200);
        var primeira = body(resposta);
        assertThat(postOk(caso.caminho() + "/conclusao", caso.token(), comando)).isEqualTo(primeira);
        return getOk(caso.caminho() + "/resultados", caso.token()).get(0);
    }
    private JsonNode previa(Caso caso) throws Exception { return getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token()); }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private record Caso(String token, String revisaoId, String caminho, ObjectNode documento) { }
}
