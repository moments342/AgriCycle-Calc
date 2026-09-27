package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

/** Oráculos independentes: docs/validacao/n2o-casa-amarela-2026-09-26.md. */
class N2oCasaAmarelaIntegrationTest extends IntegrationTestSupport {
    @ParameterizedTest
    @CsvSource({"70,0,100,0,0", "0,0,1,0,0", "0,20,0,30,20", "0,20,0,1,10"})
    void rejeitaBalancoDeNitrogenioIncoerente(String mineral, String organico, String nh3Mineral, String nh3Organico, String baseOrganica) throws Exception {
        String token = tokenUsuario("balanco-" + java.util.UUID.randomUUID() + "@teste.local");
        String caminho = cadastro(token, "1", "1");
        var resposta = postResponse(caminho + "/calcular-n2o-ar", token, Map.of(
                "nitrogenioFertilizantesMineraisKgN", mineral, "nitrogenioFontesOrganicasKgN", organico,
                "emissaoNh3MineralKg", nh3Mineral, "emissaoNh3OrganicoVinhacaKg", nh3Organico,
                "nitrogenioOrganicoAplicadoParaVolatilizacaoKgN", baseOrganica));
        assertThat(resposta.getStatusCode().value()).isEqualTo(400);
        assertThat(body(resposta).path("message").asText()).contains("nitrogênio");
        assertThat(getOk(caminho, token).hasNonNull("resultado")).isFalse();
    }

    private String cadastro(String token, String area, String produtividade) throws Exception {
        var hectares = new BigDecimal(area);
        var fazenda = criarFazenda(token, "Verificação de N2O", hectares, hectares, new BigDecimal(produtividade));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Base de comparação", hectares, primeiraCultura(token).path("id").asText());
        return "/api/emissoes/cadastros/" + criarCadastro(token, talhao.path("id").asText(), LocalDate.of(2024, 6, 30)).path("id").asText();
    }
    @Test
    void fontesOrganicasEPastejoUsamSomenteNitrogenioVolatilizado() throws Exception {
        String token = tokenUsuario("organico-n2o@teste.local");
        var fazenda = criarFazenda(token, "Orgânicos", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "1 ha", BigDecimal.ONE, primeiraCultura(token).path("id").asText());
        String caminho = "/api/emissoes/cadastros/" + criarCadastro(token, talhao.path("id").asText(), LocalDate.of(2024, 6, 30)).path("id").asText();
        var resultado = postOk(caminho + "/calcular-n2o-ar", token, Map.of(
                "nitrogenioFontesOrganicasKgN", "200", "emissaoNh3OrganicoVinhacaKg", "17",
                "nitrogenioUrinaEstercoCppKgN", "100", "nitrogenioUrinaEstercoSoKgN", "50"
        )).path("resultado").path("n2oAr");
        // N volatilizado: orgânicos 16,232 kg N + pastejo 31,5 kg N (IPCC 2019, tabela 11.3).
        assertThat(resultado.path("n2oNDeposicaoAtmosfericaKg").decimalValue()).isEqualByComparingTo("0.477320");
        assertThat(resultado.path("fracGasm").decimalValue()).isEqualByComparingTo("0.081160");
        assertThat(resultado.path("n2oTotalKg").decimalValue()).isEqualByComparingTo("4.757217");
    }

    @ParameterizedTest
    @CsvSource({
            "SOYBEANS,3000,0,58.72776,0,222.5989457,1.986785,0,1.117931",
            "MAIZE,7000,70,55.2972,4.48,239.9953326,3.171259,0.044851,2.164023",
            "SOYBEANS,4000,0,78.30368,0,206.0795174,2.229928,0,1.425553",
            "MAIZE,7200,90,56.87712,6.78,275.9852484,3.684028,0.065965,2.503136"
    })
    void reconciliaCasaAmarelaComFcrInformadoEAutomatico(String cultura, String rendimento, String mineral,
            String fcr, String nh3, String nitrato, String total, String deposicaoN, String direto) throws Exception {
        String token = tokenUsuario("casa-amarela-" + java.util.UUID.randomUUID() + "@teste.local");
        String caminho = cadastro(token, "1", new BigDecimal(rendimento).movePointLeft(3).toPlainString());
        var entrada = new java.util.HashMap<String, Object>(Map.ofEntries(
                Map.entry("nitrogenioFertilizantesMineraisKgN", mineral),
                Map.entry("nitrogenioResiduosCulturaKgN", fcr),
                Map.entry("perdaCarbonoSoloTC", "0.1862"),
                Map.entry("relacaoCnMateriaOrganicaSolo", "15"),
                Map.entry("emissaoNh3MineralKg", nh3),
                Map.entry("nitratoLixiviadoTotalKgNo3", nitrato)
        ));
        var calculado = postOk(caminho + "/calcular-n2o-ar", token, entrada);
        var resultado = calculado.path("resultado").path("n2oAr");
        assertThat(resultado.path("versaoMotor").asText()).isEqualTo("n2o-ar-ipcc-2019-adaptado-v2");
        assertThat(resultado.path("n2oTotalKgHa").decimalValue()).isEqualByComparingTo(total);
        assertThat(resultado.path("n2oNDeposicaoAtmosfericaKg").decimalValue()).isEqualByComparingTo(deposicaoN);
        assertThat(resultado.path("n2oDiretoKg").decimalValue()).isEqualByComparingTo(direto);
        assertThat(getOk(caminho, token).path("resultado").path("n2oAr")).isEqualTo(resultado);
        entrada.remove("nitrogenioResiduosCulturaKgN");
        entrada.put("culturaFcr", cultura);
        entrada.put("rendimentoFrescoKgHa", rendimento);
        var automatico = postOk(caminho + "/calcular-n2o-ar", token, entrada).path("resultado").path("n2oAr");
        assertThat(automatico.path("nitrogenioResiduosCulturaKgN").decimalValue()).isEqualByComparingTo(fcr);
        assertThat(automatico.path("n2oTotalKgHa").decimalValue()).isEqualByComparingTo(total);
    }

    @Test
    void pastejoSemFertilizanteOrganicoNaoPerdeDeposicao() throws Exception {
        String token = tokenUsuario("pastejo-" + java.util.UUID.randomUUID() + "@teste.local");
        var resultado = postOk(cadastro(token, "1", "1") + "/calcular-n2o-ar", token,
                Map.of("nitrogenioUrinaEstercoCppKgN", "100")).path("resultado").path("n2oAr");
        assertThat(resultado.path("n2oNDeposicaoAtmosfericaKg").decimalValue()).isEqualByComparingTo("0.210000");
        assertThat(resultado.path("n2oTotalKg").decimalValue()).isEqualByComparingTo("0.958571");
    }

    @ParameterizedTest
    @CsvSource({"17", "17.000001"})
    void conversaoNoLimiteDoBalancoRespeitaPrecisaoDoSnapshot(String nh3) throws Exception {
        String token = tokenUsuario("precisao-" + java.util.UUID.randomUUID() + "@teste.local");
        var resultado = postOk(cadastro(token, "1", "1") + "/calcular-n2o-ar", token,
                Map.of("nitrogenioFertilizantesMineraisKgN", "14", "emissaoNh3MineralKg", nh3))
                .path("resultado").path("n2oAr");
        assertThat(resultado.path("fracGasf").decimalValue()).isEqualByComparingTo("1");
        assertThat(resultado.path("n2oTotalKg").decimalValue()).isEqualByComparingTo("0.440000");
    }
}
