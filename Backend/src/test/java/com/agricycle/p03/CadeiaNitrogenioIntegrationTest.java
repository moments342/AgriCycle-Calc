package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Oráculos: docs/implementacao/issue-27.md; N2O revisado na ADR 0030. Fronteira HTTP real. */
class CadeiaNitrogenioIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.jdbc.core.JdbcTemplate banco;

    @Test
    void versaoAnteriorDeN2oExigeRecalculoSemReescreverHistoricoOuDependencias() throws Exception {
        String token = tokenUsuario("n2o-versao-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String caminho = "/api/trabalho/ciclos/" + ciclo(token, inventario).path("id").asText();
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caminho + "/resultados", token);
        var lote = historico.get(0);
        String previa = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa";
        var antes = getOk(previa, token);
        // Fixture de avaliação persistida antes da atualização; asserções só por HTTP público.
        var avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "N2O_AR").deepCopy();
        ((ObjectNode) avaliacao.path("assinatura")).put("versaoMotor", "n2o-ar-ipcc-2019-adaptado");
        banco.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = 'N2O_AR'",
                avaliacao.toString(), UUID.fromString(lote.path("id").asText()));
        var desatualizada = getOk(previa, token);
        assertThat(resultadoDoMotor(desatualizada.path("motores"), "N2O_AR").path("situacao").asText()).isEqualTo("DESATUALIZADO");
        assertThat(desatualizada.path("contribuicoes")).noneSatisfy(c -> assertThat(c.path("motor").asText()).isEqualTo("N2O_AR"));
        postOk(caminho + "/recalculos", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var depois = getOk(previa, token);
        assertThat(resultadoDoMotor(depois.path("contribuicoes"), "N2O_AR").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("5.367597");
        for (String motor : List.of("AMONIA", "NITRATE_LEACHING", "NO2")) {
            assertThat(resultadoDoMotor(depois.path("motores"), motor).path("snapshotAtual"))
                    .isEqualTo(resultadoDoMotor(antes.path("motores"), motor).path("snapshotAtual"));
        }
        var recalculado = getOk(caminho + "/resultados", token);
        assertThat(recalculado).hasSize(2);
        assertThat(recalculado.get(0).path("snapshots")).isEqualTo(lote.path("snapshots"));
        var n2oNovo = resultadoDoMotor(recalculado.get(1).path("snapshots"), "N2O_AR");
        assertThat(n2oNovo.path("id")).isNotEqualTo(resultadoDoMotor(lote.path("snapshots"), "N2O_AR").path("id"));
        assertThat(n2oNovo.path("resultado").path("versaoMotor").asText()).isEqualTo("n2o-ar-ipcc-2019-adaptado-v4-sem-pastejo-solos-organicos");
    }

    private static final Set<String> MOTORES_NITROGENIO = Set.of("AMONIA", "NITRATE_LEACHING", "NO2", "N2O_AR");

    @Test
    void reconciliaAplicacoesFcrQueimaDependenciasEBasesSemRateioPelosDiasDoCiclo() throws Exception {
        String token = tokenUsuario("cadeia-completa-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var comando = Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var concluido = postOk(caminho + "/conclusao", token, comando);
        assertThat(postOk(caminho + "/conclusao", token, comando)).isEqualTo(concluido);
        var lote = getOk(caminho + "/resultados", token).get(0);
        var snapshots = lote.path("snapshots");
        assertThat(snapshots).filteredOn(this::motorNitrogenio).hasSize(4);
        var amonia = resultadoDoMotor(snapshots, "AMONIA");
        var no2 = resultadoDoMotor(snapshots, "NO2");
        var nitrate = resultadoDoMotor(snapshots, "NITRATE_LEACHING");
        var n2o = resultadoDoMotor(snapshots, "N2O_AR");
        assertThat(no2.path("resultado").path("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("5.487066");
        assertThat(nitrate.path("resultado").path("nitratoLciKgNo3HaAno").decimalValue()).isEqualByComparingTo("130.192422");
        assertThat(nitrate.path("resultado").path("nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo("304.103985");
        // 120 m³/ha × 0,38 kg N/m³ × 2 ha. A ICVCalc omite o padrão em E105 (IcvCalcVinhacaTest).
        assertThat(n2o.at("/resultado/nitrogenioFontesOrganicasKgN").decimalValue()).isEqualByComparingTo("91.2");
        assertThat(n2o.path("resultado").path("n2oDiretoKg").decimalValue()).isEqualByComparingTo("3.493814");
        assertThat(n2o.path("resultado").path("n2oIndiretoKg").decimalValue()).isEqualByComparingTo("1.873784");
        assertThat(n2o.path("resultado").path("n2oTotalKg").decimalValue()).isEqualByComparingTo("5.367597");
        assertThat(resultadoDoMotor(no2.path("dependencias"), "AMONIA").path("snapshotId")).isEqualTo(amonia.path("id"));
        assertThat(resultadoDoMotor(n2o.path("dependencias"), "AMONIA").path("snapshotId")).isEqualTo(amonia.path("id"));
        assertThat(resultadoDoMotor(n2o.path("dependencias"), "NITRATE_LEACHING").path("snapshotId")).isEqualTo(nitrate.path("id"));
        assertThat(n2o.path("dependencias")).noneSatisfy(d -> assertThat(d.path("motor").asText()).isEqualTo("NO2"));
        assertThat(lote.path("versaoGrafo").asText()).isNotBlank().isNotEqualTo("mvp-amonia-v1");
        var previa = getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token);
        assertThat(previa.path("contribuicoes")).filteredOn(this::motorNitrogenio).hasSize(4);
        var cNitrate = resultadoDoMotor(previa.path("contribuicoes"), "NITRATE_LEACHING");
        // LCI direto por área (E67/F71), não o total técnico E61, nem seis meses/12.
        assertThat(cNitrate.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("260.384844");
        assertThat(cNitrate.path("compartimento").asText()).isEqualTo("AGUA");
        assertThat(cNitrate.path("baseTemporal").asText()).isEqualTo("ANUAL");
        var cN2o = resultadoDoMotor(previa.path("contribuicoes"), "N2O_AR");
        assertThat(cN2o.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("5.367597");
        assertThat(cN2o.path("baseTemporal").asText()).isEqualTo("ANUAL");
        assertThat(previa.path("contribuicoes")).noneSatisfy(c -> assertThat(c.path("substancia").asText()).isEqualTo("NOx"));
    }

    @Test
    void climaOmitidoUsaQuenteEPermiteCalcularDependentes() throws Exception {
        String token = tokenUsuario("cadeia-sem-clima-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, false);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho + "/resultados", token).get(0);
        assertThat(lote.path("snapshots")).filteredOn(this::motorNitrogenio).hasSize(4);
        var nitrate = resultadoDoMotor(lote.path("snapshots"), "NITRATE_LEACHING");
        assertThat(nitrate.path("resultado").path("nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo("304.103985");
        for (String motor : List.of("NO2", "N2O_AR")) {
            var avaliacao = resultadoDoMotor(lote.path("avaliacoes"), motor);
            assertThat(avaliacao.path("decisao").asText()).isNotEqualTo("BLOQUEADO_POR_DEPENDENCIA");
            assertThat(avaliacao.hasNonNull("snapshotId")).isTrue();
        }
        var previa = getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token);
        assertThat(previa.path("contribuicoes")).filteredOn(this::motorNitrogenio).hasSize(4);
        assertThat(resultadoDoMotor(previa.path("motores"), "N2O_AR").hasNonNull("snapshotAtual")).isTrue();
    }

    @Test
    void resultadoNegativoDeNitratoNaoViraContribuicaoNemAlimentaN2o() throws Exception {
        String token = tokenUsuario("cadeia-negativa-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ((ObjectNode) documento.path("contextoAmbiental")).set("nitrogenioAbsorvidoCulturaKgNHa", medida("99999", "kg N/ha"));
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho + "/resultados", token).get(0);
        var nitrate = resultadoDoMotor(lote.path("snapshots"), "NITRATE_LEACHING");
        assertThat(nitrate.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(nitrate.hasNonNull("resultado")).isFalse();
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "N2O_AR").path("decisao").asText()).isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
        var previa = getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token);
        assertThat(previa.path("contribuicoes")).filteredOn(this::motorNitrogenio).hasSize(2);
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "NO2").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("5.487066");
    }

    @Test
    void agregaDoisTalhoesSemDuplicarSoloOuResiduosDeEtapaSemNitrogenio() throws Exception {
        String token = tokenUsuario("cadeia-territorial-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho + "/resultados", token).get(0);
        var snapshots = lote.path("snapshots");
        assertThat(snapshots).withFailMessage("Avaliações: %s", lote.path("avaliacoes")).filteredOn(this::motorNitrogenio).hasSize(4);
        var nitrate = resultadoDoMotor(snapshots, "NITRATE_LEACHING");
        assertThat(nitrate.path("subexecucoes")).hasSize(2);
        assertThat(nitrate.path("resultado").path("hectaresTalhao").decimalValue()).isEqualByComparingTo("2");
        assertThat(nitrate.path("resultado").path("nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo("310.761722");
        var n2o = resultadoDoMotor(snapshots, "N2O_AR");
        assertThat(n2o.path("resultado").path("nitrogenioResiduosCulturaKgN").decimalValue()).isEqualByComparingTo("47.397600");
        assertThat(n2o.path("resultado").path("n2oTotalKg").decimalValue()).isEqualByComparingTo("5.492018");
        var previa = getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token);
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "NITRATE_LEACHING").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("260.384844");
    }

    @Test
    void falhaDeUmRecorteNaoPublicaSubtotalDeNitratoNemSnapshotDeN2o() throws Exception {
        String token = tokenUsuario("cadeia-recorte-invalido-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ObjectNode parcela = (ObjectNode) documento.path("producaoTerritorial").path("parcelas").get(1);
        parcela.put("declaracao", "NAO_OCORREU").set("quantidade", medida("", "t"));
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho + "/resultados", token).get(0);
        var nitrate = resultadoDoMotor(lote.path("snapshots"), "NITRATE_LEACHING");
        assertThat(nitrate.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(nitrate.hasNonNull("resultado")).isFalse();
        assertThat(nitrate.path("subexecucoes")).hasSize(2);
        assertThat(nitrate.path("subexecucoes").get(0).path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(nitrate.path("subexecucoes").get(1).path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "N2O_AR").hasNonNull("snapshotId")).isFalse();
        var previa = getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token);
        assertThat(previa.path("contribuicoes")).filteredOn(this::motorNitrogenio).hasSize(2);
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "NO2").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("5.487066");
    }

    @ParameterizedTest
    @CsvSource({"1,t C", "1000,kg C", "0.5,t C/ha", "500,kg C/ha"})
    void normalizaPerdaCarbonoEmUnidadesEquivalentes(String valor, String unidade) throws Exception {
        String token = tokenUsuario("cadeia-carbono-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ((ObjectNode) documento.path("contextoAmbiental")).set("perdaCarbonoSoloTC", medida(valor, unidade));
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(caminho + "/resultados", token).get(0).path("snapshots");
        // 1000 kg C / 2 ha / C:N 15 = 33,333333 kg N/ha.
        assertThat(resultadoDoMotor(snapshots, "NITRATE_LEACHING").path("resultado").path("nitrogenioMineralizadoSoloKgNHa").decimalValue()).isEqualByComparingTo("33.333333");
        assertThat(resultadoDoMotor(snapshots, "N2O_AR").path("resultado").path("nitrogenioMineralizadoSoloKgN").decimalValue()).isEqualByComparingTo("66.666666");
    }

    @Test
    void registraTentativaRealDeNo2QuandoOutroRecorteNaoTemComposicao() throws Exception {
        String token = tokenUsuario("cadeia-no2-parcial-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ObjectNode entrada = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(1).path("entradas").get(1);
        entrada.put("tipo", "FERTILIZANTE_ORGANICO").put("produto", "Esterco bovino").remove("vinhaca");
        entrada.set("quantidade", medida("1", "t/ha"));
        entrada.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "STAPLE_MANURE").put("fatorSazonalPercentual", "100");
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho + "/resultados", token).get(0);
        var no2 = resultadoDoMotor(lote.path("snapshots"), "NO2");
        assertThat(no2.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(no2.hasNonNull("resultado")).isFalse();
        assertThat(no2.path("subexecucoes")).hasSize(2);
        assertThat(no2.path("subexecucoes").get(0).path("resultado").path("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("2.743533");
        assertThat(no2.path("subexecucoes").get(1).path("erro").asText()).contains("N total");
        var previa = getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token);
        assertThat(previa.path("contribuicoes")).filteredOn(this::motorNitrogenio).hasSize(1);
        assertThat(previa.path("contribuicoes").get(0).path("motor").asText()).isEqualTo("AMONIA");
    }

    @Test
    void no2SomaAplicacoesConsolidadasEDistribuidasSemDuplicarArea() throws Exception {
        String token = tokenUsuario("cadeia-no2-mista-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ObjectNode etapa = (ObjectNode) documento.path("etapas").get(1);
        etapa.put("tipo", "FERTILIZACAO_COBERTURA").put("nome", "Cobertura consolidada");
        ObjectNode entrada = (ObjectNode) etapa.path("entradas").get(0);
        entrada.put("tipo", "FERTILIZANTE_MINERAL").put("produto", "Urea");
        entrada.set("quantidade", medida("100", "kg/ha"));
        entrada.putObject("mineral").put("grupo", "UREA");
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho + "/resultados", token).get(0);
        var no2 = resultadoDoMotor(lote.path("snapshots"), "NO2");
        assertThat(no2.path("subexecucoes")).hasSize(3);
        assertThat(no2.path("resultado").path("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("8.457012");
        assertThat(no2.path("resultado").path("hectaresTalhao").decimalValue()).isEqualByComparingTo("2");
        assertThat(no2.path("resultado").path("emissaoNo2PorToneladaKg").decimalValue()).isEqualByComparingTo("1.409502");
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "NITRATE_LEACHING").path("motivo").asText()).contains("escopos incompatíveis");
    }

    @Test
    void usaAguaDeIrrigacaoSemRedigitarNemSomarOutrosInsumosOuChuva() throws Exception {
        String token = tokenUsuario("irrigacao-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ((ObjectNode) doc.path("contextoAmbiental")).remove("irrigacaoMmAno");
        var etapa = irrigacao(doc);
        var entradas = etapa.withArray("entradas");
        entradas.add(insumo("AGUA", "120", "m3/ha"));
        entradas.add(insumo("AGUA", "40000", "L")); // 40 m³ em 2 ha
        entradas.add(insumo("ENERGIA", "75", "kWh"));
        ((ObjectNode) doc.withArray("etapas").get(0)).withArray("entradas").add(insumo("AGUA", "100", "m3/ha"));
        salvarIrrigacao(caminho, token, doc, 2);
        var requisitos = resultadoDoMotor(getOk(caminho + "/requisitos-calculo", token).path("calculos"), "NITRATE_LEACHING").path("requisitos");
        assertThat(requisitos).filteredOn(r -> "irrigacaoMmAno".equals(r.path("codigo").asText())).singleElement().satisfies(r -> {
            assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("DERIVADA");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("14");
        });
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var nitrato = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "NITRATE_LEACHING");
        assertThat(nitrato.at("/resultado/irrigacaoMmAno").decimalValue()).isEqualByComparingTo("14");
        assertThat(nitrato.at("/resultado/aguaAnualMmAno").decimalValue()).isEqualByComparingTo("1014");
    }

    private ObjectNode irrigacao(ObjectNode doc) {
        var etapa = doc.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "IRRIGACAO")
                .put("nome", "Irrigação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        etapa.putArray("entradas");
        return etapa;
    }

    private ObjectNode insumo(String tipo, String valor, String unidade) {
        return objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("tipo", tipo)
                .put("produto", tipo).put("declaracao", "INFORMADO").set("quantidade", medida(valor, unidade));
    }

    @Test
    void usaIrrigacaoDeCadaTalhaoEPonderaPelaAreaEmVezDeRepetirValorManual() throws Exception {
        String token = tokenUsuario("irrigacao-talhao-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ((ObjectNode) doc.at("/areasTalhoes/0")).set("area", medida("0.5", "ha"));
        ((ObjectNode) doc.at("/areasTalhoes/1")).set("area", medida("1.5", "ha"));
        ((ObjectNode) doc.path("contextoAmbiental")).set("irrigacaoMmAno", medida("80", "mm/ano"));
        var etapa = irrigacao(doc);
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", doc.path("talhaoIds"));
        var recortes = etapa.putArray("recortes");
        recortes.addObject().put("talhaoId", doc.at("/talhaoIds/0").asText()).put("declaracao", "INFORMADO")
                .putArray("entradas").add(insumo("AGUA", "10", "mm"));
        recortes.addObject().put("talhaoId", doc.at("/talhaoIds/1").asText()).put("declaracao", "INFORMADO")
                .putArray("entradas").add(insumo("AGUA", "30000", "kg"));
        assertThat(salvarIrrigacao(caminho, token, doc, 2).at("/irrigacaoInsumos/valor").asText()).isEqualTo("4");
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var nitrato = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "NITRATE_LEACHING");
        assertThat(nitrato.at("/resultado/irrigacaoMmAno").decimalValue()).isEqualByComparingTo("4");
        assertThat(nitrato.path("subexecucoes")).extracting(s -> s.at("/resultado/irrigacaoMmAno").decimalValue().stripTrailingZeros().toPlainString())
                .containsExactlyInAnyOrder("10", "2");
    }

    @Test
    void energiaNaoInformaAguaEQuantidadeEmBrancoNaoViraZeroNemSubtotal() throws Exception {
        String token = tokenUsuario("irrigacao-zero-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ((ObjectNode) doc.path("contextoAmbiental")).remove("irrigacaoMmAno");
        var etapa = irrigacao(doc);
        var entradas = etapa.withArray("entradas");
        entradas.add(insumo("ENERGIA", "15", "kWh"));
        assertThat(salvarIrrigacao(caminho, token, doc, 2).hasNonNull("irrigacaoInsumos")).isFalse();
        entradas.add(insumo("AGUA", "80", "mm")).add(insumo("AGUA", "", "m3"));
        var incompleto = salvarIrrigacao(caminho, token, doc, 3);
        assertThat(incompleto.at("/irrigacaoInsumos/disponibilidade").asText()).isEqualTo("INVALIDO");
        assertThat(incompleto.at("/irrigacaoInsumos/valor").asText()).isEmpty();
        entradas.removeAll().add(insumo("AGUA", "0", "mm"));
        assertThat(salvarIrrigacao(caminho, token, doc, 4).at("/irrigacaoInsumos/valor").asText()).isEqualTo("0");
        entradas.removeAll();
        etapa.put("declaracao", "NAO_OCORREU");
        assertThat(salvarIrrigacao(caminho, token, doc, 5).at("/irrigacaoInsumos/valor").asText()).isEqualTo("0");
    }

    private JsonNode salvarIrrigacao(String caminho, String token, ObjectNode doc, int versao) throws Exception {
        return putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()));
    }

    private JsonNode ciclo(String token, JsonNode inventario) throws Exception {
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var culturas = inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados");
        String cultura = java.util.stream.StreamSupport.stream(culturas.spliterator(), false)
                .filter(c -> "MAIZE".equals(c.path("perfil_fcr").asText())).findFirst().orElseThrow().path("codigo").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Milho").put("culturaCodigo", cultura).put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        documento.set("area", medida("2", "ha")); documento.set("producao", medida("6", "t"));
        var ambiente = documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoResiduoQueimado", "MAIZE_RESIDUES").put("tipoSoloOrganico", "SELECT");
        var origens = ambiente.putObject("origens").put("baseProducao", "Pesagem da produção fresca").put("tipoResiduoQueimado", "Registro da operação de queima").put("tipoSoloOrganico", "Laudo: solo mineral");
        dado(ambiente, origens, "irrigacaoMmAno", "0", "mm/ano"); dado(ambiente, origens, "profundidadeRaizM", "1", "m");
        dado(ambiente, origens, "nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha");
        dado(ambiente, origens, "nitrogenioPastejoCppKgN", "0", "kg N"); dado(ambiente, origens, "nitrogenioPastejoSoKgN", "0", "kg N");
        dado(ambiente, origens, "fracaoResiduosRemovida", "0", "fracao"); dado(ambiente, origens, "areaQueimadaHa", "0.5", "ha");
        dado(ambiente, origens, "fracaoAreaRenovadaAnualmente", "1", "fracao"); dado(ambiente, origens, "perdaCarbonoSoloTC", "0", "t C");
        dado(ambiente, origens, "relacaoCnMateriaOrganicaSolo", "15", "C/N"); dado(ambiente, origens, "areaSoloOrganicoHa", "0", "ha");
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entradas = etapa.putArray("entradas");
        var mineral = entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        mineral.set("quantidade", medida("100", "kg/ha")); mineral.putObject("mineral").put("grupo", "UREA");
        var vinhaca = entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Vinhaça").put("tipo", "VINHACA").put("declaracao", "INFORMADO");
        vinhaca.set("quantidade", medida("120", "m3/ha")); vinhaca.putObject("vinhaca").put("origemTeorN", "PADRAO_BR");
        var talhoes = inventario.path("revisao").path("contexto").path("talhoes");
        if (!talhoes.isEmpty()) {
            var ids = documento.putArray("talhaoIds");
            var areas = documento.putArray("areasTalhoes");
            var parcelas = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
            documento.set("producao", medida("", "t"));
            ambiente.set("areaQueimadaHa", medida("0", "ha"));
            var recortes = etapa.putArray("recortes");
            for (var talhao : talhoes) {
                String id = talhao.path("id").asText();
                ids.add(id);
                areas.addObject().put("talhaoId", id).set("area", medida("1", "ha"));
                parcelas.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("quantidade", medida("3", "t"));
                var copia = entradas.deepCopy();
                copia.forEach(e -> ((ObjectNode) e).put("id", UUID.randomUUID().toString()));
                recortes.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("entradas", copia);
            }
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", ids.deepCopy());
            etapa.putArray("entradas");
            // Esta etapa não emite N e não pode duplicar o solo/FCR dos recortes.
            var plantio = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "PLANTIO").put("nome", "Sementes").put("declaracao", "INFORMADO");
            plantio.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
            plantio.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "SEMENTE").put("produto", "Milho").put("declaracao", "INFORMADO").set("quantidade", medida("20", "kg/ha"));
        }
        return putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token,
                Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    private boolean motorNitrogenio(JsonNode node) {
        return MOTORES_NITROGENIO.contains(node.path("motor").asText());
    }
    private JsonNode inventario(String token, boolean clima) throws Exception {
        return inventario(token, clima, false);
    }
    private JsonNode inventario(String token, boolean clima, boolean territorial) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Oráculos", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Oráculos", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "5")) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var comando = new HashMap<String, Object>(Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", fazenda.path("talhoes").findValuesAsText("id"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (clima) comando.put("condicaoClimatica", "WARM");
        comando.put("precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação da fazenda"));
        comando.put("solo", Map.of("ph", "6.5", "fonte", "Laudo de solo", "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Laudo de solo"),
                "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Laudo de solo 0–30 cm")));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, comando);
    }
    private JsonNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private void dado(ObjectNode ambiente, ObjectNode origens, String campo, String valor, String unidade) {
        ambiente.set(campo, medida(valor, unidade)); origens.put(campo, "Registro agrícola da safra");
    }
}
