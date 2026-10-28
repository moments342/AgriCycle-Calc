package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EmissoesDashboardIntegrationTest extends IntegrationTestSupport {

    @Test
    void calcularAmoniaComEntradaExecutaWorkflowEmUmaChamada() throws Exception {
        String token = tokenUsuario("workflow@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Workflow", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao A", new BigDecimal("30"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-amonia", token, entradaAmoniaCompleta());

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("entradaAmonia").get("vinhacas").get(0).get("volume").decimalValue()).isEqualByComparingTo(new BigDecimal("120"));
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("amonia-br-v1");
        assertThat(calculado.get("resultado").get("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("26.745315"));
        assertThat(calculado.get("resultado").get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("802.359450"));
        assertThat(calculado.get("resultado").get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(new BigDecimal("0.371463"));
    }

    @Test
    void calcularCarbonUptakeComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("carbon-uptake@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Carbon Uptake", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Carbono", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-carbon-uptake", token, Map.of(
                "culturaFcr", "MAIZE",
                "rendimentoFrescoKgHa", new BigDecimal("10000")
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("CARBON_UPTAKE");
        assertThat(calculado.get("entradaAmonia").isNull()).isTrue();
        assertThat(calculado.get("entradaCarbonUptake").get("culturaFcr").asText()).isEqualTo("MAIZE");
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("CARBON_UPTAKE");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("carbon-uptake-wfldb-2019");
        assertThat(calculado.get("resultado").get("co2CapturadoKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("15152.500000"));
        assertThat(calculado.get("resultado").get("co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo(new BigDecimal("151525.000000"));
        assertThat(calculado.get("resultado").get("porToneladaKgCo2").decimalValue()).isEqualByComparingTo(new BigDecimal("210.451389"));
        assertThat(calculado.get("resultado").get("carbonUptake").get("fracaoMateriaSecaOrigem").asText()).isEqualTo("FCR_DATA");
        assertThat(calculado.get("resultado").get("carbonUptake").get("fracaoCarbonoOrigem").asText()).isEqualTo("PADRAO_WFLDB_2019");

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularCo2FossilComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("co2-fossil@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda CO2 Fossil", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao CO2", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-co2-fossil", token, Map.of(
                "calcarioNaoDolomiticoKg", new BigDecimal("1000"),
                "calcarioDolomiticoKg", new BigDecimal("100"),
                "ureiaKg", new BigDecimal("50"),
                "uanKg", new BigDecimal("138.08"),
                "uasKg", new BigDecimal("192.2")
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("CO2_FOSSIL");
        assertThat(calculado.get("entradaCo2Fossil").get("ureiaKg").decimalValue()).isEqualByComparingTo(new BigDecimal("50"));
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("CO2_FOSSIL");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("co2-fossil-ipcc-2006");
        assertThat(calculado.get("resultado").get("co2FossilKg").decimalValue()).isEqualByComparingTo(new BigDecimal("612.333333"));
        assertThat(calculado.get("resultado").get("co2FossilKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("61.233333"));
        assertThat(calculado.get("resultado").get("co2FossilPorToneladaKg").decimalValue()).isEqualByComparingTo(new BigDecimal("0.850463"));
        assertThat(calculado.get("resultado").get("co2Fossil").get("componentes").get("uanKgCo2").decimalValue()).isEqualByComparingTo(new BigDecimal("44.000000"));

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularBiomassaQueimadaComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("biomassa-queimada@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Biomassa", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Biomassa", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-biomassa-queimada", token, Map.of(
                "areaQueimadaHa", new BigDecimal("10"),
                "massaCombustivelKgHa", new BigDecimal("1000"),
                "tipoResiduo", "SUGARCANE",
                "categoriaFatorEmissao", "AGRICULTURAL_RESIDUES"
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("BIOMASSA_QUEIMADA");
        assertThat(calculado.get("entradaBiomassaQueimada").get("tipoResiduo").asText()).isEqualTo("SUGARCANE");
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("BIOMASSA_QUEIMADA");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("biomassa-queimada-ipcc-2006-2019");
        assertThat(calculado.get("resultado").get("biomassaQueimada").get("massaQueimadaKg").decimalValue()).isEqualByComparingTo(new BigDecimal("8000.000000"));
        assertThat(calculado.get("resultado").get("biomassaQueimada").get("emissoes").get("co2BiogenicoKg").decimalValue()).isEqualByComparingTo(new BigDecimal("0.000000"));
        assertThat(calculado.get("resultado").get("biomassaQueimada").get("emissoes").get("coKg").decimalValue()).isEqualByComparingTo(new BigDecimal("736.000000"));
        assertThat(calculado.get("resultado").get("biomassaQueimada").get("emissoes").get("ch4Kg").decimalValue()).isEqualByComparingTo(new BigDecimal("21.600000"));
        assertThat(calculado.get("resultado").get("biomassaQueimada").get("emissoes").get("n2oKg").decimalValue()).isEqualByComparingTo(new BigDecimal("0.560000"));
        assertThat(calculado.get("resultado").get("biomassaQueimada").get("emissoes").get("noxKg").decimalValue()).isEqualByComparingTo(new BigDecimal("20.000000"));
        assertThat(calculado.get("resultado").get("biomassaQueimadaCoKg").decimalValue()).isEqualByComparingTo(new BigDecimal("736.000000"));

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularFosforoAguaComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("fosforo-agua@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Fosforo", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Fosforo", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-fosforo-agua", token, Map.of(
                "soloErodidoMedidoKgHaAno", new BigDecimal("1000")
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("FOSFORO_AGUA");
        assertThat(calculado.get("entradaFosforoAgua").get("soloErodidoMedidoKgHaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("1000"));
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("FOSFORO_AGUA");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("fosforo-agua-wfldb-br");
        assertThat(calculado.get("resultado").get("fosforoAgua").get("origemSoloErodido").asText()).isEqualTo("MEDIDO");
        assertThat(calculado.get("resultado").get("fosforoAgua").get("fosforoAguaKgPHaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("0.204600"));
        assertThat(calculado.get("resultado").get("fosforoAguaKgPHaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("0.204600"));
        assertThat(calculado.get("resultado").get("fosforoAguaKgPTalhaoAno").decimalValue()).isEqualByComparingTo(new BigDecimal("2.046000"));
        assertThat(calculado.get("resultado").get("fosforoAguaPorToneladaKgP").decimalValue()).isEqualByComparingTo(new BigDecimal("0.002842"));

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularLucBrlucComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("luc-brluc@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda LUC", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao LUC", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-luc-brluc", token, Map.of(
                "emissaoLucTco2HaAno", new BigDecimal("1.23"),
                "fonteLuc", "BRLUC",
                "periodoBrluc", "2020-2040",
                "produtoAgricola", "Cana-de-acucar",
                "geografiaBrluc", "Ribeirao Preto/SP"
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("LUC_BRLUC");
        assertThat(calculado.get("entradaLucBrluc").get("fonteLuc").asText()).isEqualTo("BRLUC");
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("LUC_BRLUC");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("luc-brluc-v1");
        assertThat(calculado.get("resultado").get("lucBrluc").get("emissaoLucTco2HaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("1.230000"));
        assertThat(calculado.get("resultado").get("lucBrlucCo2KgHaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("1230.000000"));
        assertThat(calculado.get("resultado").get("lucBrlucCo2KgTalhaoAno").decimalValue()).isEqualByComparingTo(new BigDecimal("12300.000000"));
        assertThat(calculado.get("resultado").get("lucBrlucCo2PorToneladaKg").decimalValue()).isEqualByComparingTo(new BigDecimal("17.083333"));

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularMetaisPesadosComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("metais-pesados@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Metais", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Metais", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-metais-pesados", token, Map.ofEntries(
                Map.entry("soloErodidoMedidoKgHaAno", new BigDecimal("1000")),
                Map.entry("entradaMineralMgHaAno", Map.of(
                        "cd", new BigDecimal("10"),
                        "cu", new BigDecimal("20"),
                        "pb", new BigDecimal("30"),
                        "cr", new BigDecimal("40"),
                        "hg", new BigDecimal("5"),
                        "as", new BigDecimal("8")
                )),
                Map.entry("entradaManureMgHaAno", Map.of(
                        "cd", new BigDecimal("5"),
                        "cu", new BigDecimal("7"),
                        "pb", new BigDecimal("3"),
                        "cr", new BigDecimal("2"),
                        "hg", BigDecimal.ONE,
                        "as", BigDecimal.ZERO
                )),
                Map.entry("rendimentoMateriaSecaKgHaAno", new BigDecimal("100")),
                Map.entry("teorCropMgKgMateriaSeca", Map.of(
                        "cd", new BigDecimal("0.10"),
                        "cu", new BigDecimal("1.50"),
                        "pb", new BigDecimal("0.20"),
                        "cr", new BigDecimal("0.05"),
                        "hg", new BigDecimal("0.01"),
                        "as", BigDecimal.ZERO
                )),
                Map.entry("origemTeorCrop", "Analise de tecido vegetal")
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("METAIS_PESADOS");
        assertThat(calculado.get("entradaMetaisPesados").get("entradaMineralMgHaAno").get("cd").decimalValue()).isEqualByComparingTo(new BigDecimal("10"));
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("METAIS_PESADOS");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("metais-pesados-salca-wfldb-br");
        assertThat(calculado.get("resultado").get("metaisPesados").get("origemSoloErodido").asText()).isEqualTo("MEDIDO");
        assertThat(calculado.get("resultado").get("metaisPesados").get("erosaoAguaSuperficialKgHaAno").get("cu").decimalValue()).isEqualByComparingTo(new BigDecimal("0.016405"));
        assertThat(calculado.get("resultado").get("metaisPesados").get("erosaoAguaSuperficialKgTalhaoAno").get("cu").decimalValue()).isEqualByComparingTo(new BigDecimal("0.164052"));
        assertThat(calculado.get("resultado").get("metaisPesados").get("soloAgricolaKgHaAno").get("cu").decimalValue()).isEqualByComparingTo(new BigDecimal("-0.000123"));
        assertThat(calculado.get("resultado").get("detalhesMetaisPesados")).hasSize(2);

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularN2OArComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("n2o-ar@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda N2O", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao N2O", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-n2o-ar", token, Map.ofEntries(
                Map.entry("nitrogenioFertilizantesMineraisKgN", new BigDecimal("1000")),
                Map.entry("nitrogenioFontesOrganicasKgN", new BigDecimal("200")),
                Map.entry("nitrogenioResiduosCulturaKgN", new BigDecimal("50")),
                Map.entry("perdaCarbonoSoloTC", new BigDecimal("1.5")),
                Map.entry("relacaoCnMateriaOrganicaSolo", new BigDecimal("10")),
                Map.entry("areaSoloOrganicoHa", new BigDecimal("2")),
                Map.entry("tipoSoloOrganico", "GRASSLAND"),
                Map.entry("nitrogenioUrinaEstercoCppKgN", new BigDecimal("100")),
                Map.entry("nitrogenioUrinaEstercoSoKgN", new BigDecimal("50")),
                Map.entry("emissaoNh3MineralKg", new BigDecimal("34")),
                Map.entry("emissaoNh3OrganicoVinhacaKg", new BigDecimal("17")),
                Map.entry("nitrogenioOrganicoAplicadoParaVolatilizacaoKgN", new BigDecimal("200")),
                Map.entry("nitratoLixiviadoTotalKgNo3", new BigDecimal("620"))
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("N2O_AR");
        assertThat(calculado.get("entradaN2OAr").get("tipoSoloOrganico").asText()).isEqualTo("GRASSLAND");
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("N2O_AR");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("n2o-ar-ipcc-2019-adaptado-v4-sem-pastejo-solos-organicos");
        assertThat(calculado.get("resultado").get("n2oAr").get("origemNitrogenioResiduosCultura").asText()).isEqualTo("INFORMADO");
        assertThat(calculado.get("resultado").get("n2oAr").get("n2oDiretoKg").decimalValue()).isEqualByComparingTo(new BigDecimal("22.000000"));
        assertThat(calculado.get("resultado").get("n2oAr").get("n2oIndiretoKg").decimalValue()).isEqualByComparingTo(new BigDecimal("3.298366"));
        assertThat(calculado.get("resultado").get("n2oAr").get("n2oTotalKg").decimalValue()).isEqualByComparingTo(new BigDecimal("25.298366"));
        assertThat(calculado.get("resultado").get("n2oAr").get("n2oTotalKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("2.529837"));
        assertThat(calculado.get("resultado").get("n2oAr").get("n2oPorToneladaKg").decimalValue()).isEqualByComparingTo(new BigDecimal("0.035137"));
        assertThat(calculado.get("resultado").get("detalhesN2OAr")).hasSize(3);

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularNitrateLeachingComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("nitrate-leaching@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Nitrate", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Nitrate", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-nitrate-leaching", token, Map.ofEntries(
                Map.entry("irrigacaoMmAno", new BigDecimal("100")),
                Map.entry("precipitacaoMmAno", new BigDecimal("900")),
                Map.entry("teorArgilaPercentual", new BigDecimal("20")),
                Map.entry("profundidadeRaizM", new BigDecimal("1.5")),
                Map.entry("carbonoOrganicoSolo", new BigDecimal("39")),
                Map.entry("nitrogenioAbsorvidoCulturaKgNHa", new BigDecimal("80")),
                Map.entry("nitrogenioMineralKgNHa", new BigDecimal("100")),
                Map.entry("cattleLiquidManureKgNHa", new BigDecimal("10")),
                Map.entry("cattleStapleManureKgNHa", new BigDecimal("5")),
                Map.entry("filterCakeKgNHa", new BigDecimal("20")),
                Map.entry("vinhacaKgNHa", new BigDecimal("30")),
                Map.entry("nitrogenioPastejoKgNHa", new BigDecimal("100")),
                Map.entry("nitrogenioResiduosCulturaKgNHa", new BigDecimal("50")),
                Map.entry("perdaCarbonoSoloTC", new BigDecimal("1.5")),
                Map.entry("relacaoCnMateriaOrganicaSolo", new BigDecimal("10"))
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("NITRATE_LEACHING");
        assertThat(calculado.get("entradaNitrateLeaching").get("teorArgilaPercentual").decimalValue()).isEqualByComparingTo(new BigDecimal("20"));
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("NITRATE_LEACHING");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("nitrate-leaching-sqcb-no3-wfldb-br-v2-sem-pastejo");
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("origemSuprimentoNitrogenio").asText()).isEqualTo("INSUMOS_PONDERADOS");
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitratoLixiviadoDiretoKgNo3HaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("174.162675"));
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitratoResiduosSoloKgNo3HaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("212.571429"));
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitratoTotalTecnicoKgNo3HaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("386.734103"));
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitratoLciKgNo3HaAno").decimalValue()).isEqualByComparingTo(new BigDecimal("174.162675"));
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo(new BigDecimal("3867.341032"));
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitratoTotalTecnicoPorToneladaKgNo3").decimalValue()).isEqualByComparingTo(new BigDecimal("5.371307"));
        assertThat(calculado.get("resultado").get("detalhesNitrateLeaching")).hasSize(3);

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularNo2ComEntradaExecutaWorkflowSemPoluirDashboardNh3() throws Exception {
        String token = tokenUsuario("no2@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda NO2", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao NO2", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-no2", token, Map.ofEntries(
                Map.entry("nitrogenioMineralKgNHa", new BigDecimal("100")),
                Map.entry("cattleLiquidManureKgNHa", new BigDecimal("10")),
                Map.entry("cattleSlurryKgNHa", new BigDecimal("5")),
                Map.entry("filterCakeKgNHa", new BigDecimal("20")),
                Map.entry("volumeVinhacaM3Ha", new BigDecimal("100")),
                Map.entry("amoniaMineralKgNh3Ha", new BigDecimal("10")),
                Map.entry("amoniaManureKgNh3Ha", new BigDecimal("5")),
                Map.entry("amoniaVinhacaKgNh3Ha", new BigDecimal("3"))
        ));

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("NO2");
        assertThat(calculado.get("entradaNo2").get("volumeVinhacaM3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("100"));
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("NO2");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("no2-wfldb-2019-br");
        assertThat(calculado.get("resultado").get("no2").get("origemNitrogenioVinhaca").asText()).isEqualTo("VOLUME_TEORE_PADRAO");
        assertThat(calculado.get("resultado").get("no2").get("nitrogenioAplicadoTotalKgNHa").decimalValue()).isEqualByComparingTo(new BigDecimal("173.000000"));
        assertThat(calculado.get("resultado").get("no2").get("nitrogenioVolatilizadoComoNh3NKgNHa").decimalValue()).isEqualByComparingTo(new BigDecimal("14.823529"));
        assertThat(calculado.get("resultado").get("no2").get("emissaoNo2KgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("6.236672"));
        assertThat(calculado.get("resultado").get("no2").get("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo(new BigDecimal("62.366723"));
        assertThat(calculado.get("resultado").get("no2").get("emissaoNo2PorToneladaKg").decimalValue()).isEqualByComparingTo(new BigDecimal("0.086620"));
        assertThat(calculado.get("resultado").get("detalhesNo2")).hasSize(3);

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void calcularPorCatalogoGenericoUsaTipoDoPath() throws Exception {
        String token = tokenUsuario("catalogo-no2@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Catalogo NO2", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Catalogo NO2", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));
        Map<String, BigDecimal> entradaNo2 = Map.ofEntries(
                Map.entry("nitrogenioMineralKgNHa", new BigDecimal("100")),
                Map.entry("cattleLiquidManureKgNHa", new BigDecimal("10")),
                Map.entry("cattleSlurryKgNHa", new BigDecimal("5")),
                Map.entry("filterCakeKgNHa", new BigDecimal("20")),
                Map.entry("volumeVinhacaM3Ha", new BigDecimal("100")),
                Map.entry("amoniaMineralKgNh3Ha", new BigDecimal("10")),
                Map.entry("amoniaManureKgNh3Ha", new BigDecimal("5")),
                Map.entry("amoniaVinhacaKgNh3Ha", new BigDecimal("3"))
        );

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calculos/NO2", token, entradaNo2);

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("NO2");
        assertThat(calculado.get("entradaNo2").get("volumeVinhacaM3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("100"));
        assertThat(calculado.get("resultado").get("tipoCalculo").asText()).isEqualTo("NO2");
        assertThat(calculado.get("resultado").get("no2").get("emissaoNo2KgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("6.236672"));

        JsonNode cadastroComEntrada = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 11));
        JsonNode salvo = putOk("/api/emissoes/cadastros/" + cadastroComEntrada.get("id").asText() + "/entradas/NO2", token, entradaNo2);
        assertThat(salvo.get("estado").asText()).isEqualTo("PRONTO_PARA_CALCULO");
        assertThat(salvo.get("tipoCalculo").asText()).isEqualTo("NO2");
        assertThat(salvo.get("entradaNo2").get("volumeVinhacaM3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("100"));

        JsonNode calculadoDaEntradaSalva = postOk("/api/emissoes/cadastros/" + cadastroComEntrada.get("id").asText() + "/calcular", token, null);
        assertThat(calculadoDaEntradaSalva.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculadoDaEntradaSalva.get("resultado").get("no2").get("emissaoNo2KgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("6.236672"));

        assertThat(getOk("/api/dashboards/anual", token)).hasSize(0);
    }

    @Test
    void catalogoGenericoRetornaBadRequestParaTipoOuEntradaInvalidos() throws Exception {
        String token = tokenUsuario("catalogo-invalido@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Catalogo Invalido", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Catalogo Invalido", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 12));

        ResponseEntity<String> tipoInvalido = postResponse("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calculos/FOO", token, Map.of());
        assertThat(tipoInvalido.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(tipoInvalido).get("message").asText())
                .contains("escolha uma das opções disponíveis")
                .doesNotContain("tipoCalculo");

        ResponseEntity<String> entradaAusente = postResponse("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calculos/NO2", token, null);
        assertThat(entradaAusente.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(entradaAusente).get("message").asText()).contains("ler os dados enviados");

        ResponseEntity<String> entradaInvalida = putResponse("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entradas/NO2", token, Map.of(
                "nitrogenioMineralKgNHa", new BigDecimal("-1")
        ));
        assertThat(entradaInvalida.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(entradaInvalida).get("message").asText()).contains("Nitrogênio mineral", "zero");
    }

    @Test
    void entradaAmoniaInvalidaRetornaBadRequest() throws Exception {
        String token = tokenUsuario("entrada-invalida@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Entrada Invalida", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao A", new BigDecimal("30"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        ResponseEntity<String> response = putResponse("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", token, Map.of(
                "contexto", Map.of("condicaoClimatica", "WARM", "phSolo", new BigDecimal("7.2")),
                "fertilizantesMinerais", List.of(Map.of(
                        "fertilizante", "NPK customizado",
                        "grupoCalculo", "NPK_FERTILIZER",
                        "quantidade", new BigDecimal("100"),
                        "unidade", "KG_HA"
                )),
                "manures", List.of(),
                "vinhacas", List.of()
        ));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(response).get("message").asText()).contains("composição de N, P2O5 e K2O manualmente");
    }

    @Test
    void calculoDeAmoniaUsaEntradaEstruturadaEPreservaSnapshotDoResultado() throws Exception {
        String token = tokenUsuario("emissoes@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Emissoes", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao A", new BigDecimal("30"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode comEntrada = putOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", token, entradaAmoniaCompleta());
        assertThat(comEntrada.get("estado").asText()).isEqualTo("PRONTO_PARA_CALCULO");
        assertThat(comEntrada.get("entradaAmonia").get("vinhacas").get(0).get("volume").decimalValue()).isEqualByComparingTo(new BigDecimal("120"));

        JsonNode calculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular", token, null);
        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("amonia-br-v1");
        assertThat(calculado.get("resultado").get("componentes").get("fertilizantesMineraisKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("9.450000"));
        assertThat(calculado.get("resultado").get("componentes").get("vinhacaKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(calculado.get("resultado").get("componentes").get("manureKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("0.683886"));
        assertThat(calculado.get("resultado").get("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("26.745315"));
        assertThat(calculado.get("resultado").get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("802.359450"));
        assertThat(calculado.get("resultado").get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(new BigDecimal("0.371463"));

        putOk("/api/fazendas/" + fazenda.get("id").asText(), token, Map.of(
                "nome", "Fazenda Emissoes Editada",
                "hectaresTotais", new BigDecimal("120"),
                "hectaresProdutivos", new BigDecimal("90"),
                "produtividadeTonHa", new BigDecimal("90"),
                "localizacao", "Linha rural"
        ));

        JsonNode historico = getOk("/api/emissoes/cadastros/" + cadastro.get("id").asText(), token);
        assertThat(historico.get("resultado").get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(new BigDecimal("0.371463"));
    }

    @Test
    void dashboardsAgregamResultadosAtivosPorPeriodoEAplicamFiltros() throws Exception {
        String token = tokenUsuario("dashboard@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Dashboard", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhaoA = criarTalhao(token, fazenda.get("id").asText(), "Talhao A", new BigDecimal("10"), culturaId);
        JsonNode talhaoB = criarTalhao(token, fazenda.get("id").asText(), "Talhao B", new BigDecimal("20"), culturaId);

        calcularVinhaca(token, talhaoA.get("id").asText(), LocalDate.of(2026, 2, 10), new BigDecimal("120"));
        calcularVinhaca(token, talhaoB.get("id").asText(), LocalDate.of(2026, 8, 10), new BigDecimal("120"));

        JsonNode semestral = getOk("/api/dashboards/semestral", token);
        assertThat(semestral).hasSize(2);
        assertThat(semestral.get(0).get("rotulo").asText()).isEqualTo("2026 - 1 semestre");
        assertThat(semestral.get(0).get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("166.114290"));
        assertThat(semestral.get(0).get("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(semestral.get(0).get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(new BigDecimal("0.230714"));
        assertThat(semestral.get(0).get("cadastros").asInt()).isEqualTo(1);
        assertThat(semestral.get(1).get("rotulo").asText()).isEqualTo("2026 - 2 semestre");
        assertThat(semestral.get(1).get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("332.228580"));

        JsonNode anual = getOk("/api/dashboards/anual", token);
        assertThat(anual).hasSize(1);
        assertThat(anual.get(0).get("rotulo").asText()).isEqualTo("2026");
        assertThat(anual.get(0).get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("498.342870"));
        assertThat(anual.get(0).get("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(anual.get(0).get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(new BigDecimal("0.230714"));
        assertThat(anual.get(0).get("cadastros").asInt()).isEqualTo(2);

        JsonNode filtradoPorTalhao = getOk("/api/dashboards/anual?talhaoId=" + talhaoA.get("id").asText(), token);
        assertThat(filtradoPorTalhao).hasSize(1);
        assertThat(filtradoPorTalhao.get(0).get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("166.114290"));
        assertThat(filtradoPorTalhao.get(0).get("cadastros").asInt()).isEqualTo(1);
    }

    @Test
    void recalcularCadastroSubstituiResultadoAtivoNoDashboard() throws Exception {
        String token = tokenUsuario("recalculo@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Recalculo", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao A", new BigDecimal("10"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 3, 10));

        putOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", token, entradaAmoniaSomenteVinhaca(new BigDecimal("120")));
        postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular", token, null);

        putOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", token, entradaAmoniaSomenteVinhaca(new BigDecimal("50")));
        JsonNode recalculado = postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular", token, null);
        assertThat(recalculado.get("resultado").get("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("6.921429"));

        JsonNode anual = getOk("/api/dashboards/anual", token);
        assertThat(anual).hasSize(1);
        assertThat(anual.get(0).get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("69.214290"));
        assertThat(anual.get(0).get("cadastros").asInt()).isEqualTo(1);
    }

    private void calcularVinhaca(String token, String talhaoId, LocalDate dataReferencia, BigDecimal volumeM3Ha) throws Exception {
        JsonNode cadastro = criarCadastro(token, talhaoId, dataReferencia);
        putOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", token, entradaAmoniaSomenteVinhaca(volumeM3Ha));
        postOk("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular", token, null);
    }
}
