package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;

class CulturasFcrIntegrationTest extends IntegrationTestSupport {

    @Test
    void listaAsVinteEUmaCulturasFcrComOsFatoresDaPlanilha() throws Exception {
        String token = tokenUsuario("catalogo-culturas-fcr@agricycle.local");

        JsonNode culturas = getOk("/api/culturas", token);
        JsonNode milho = culturaPorCodigo(culturas, "maize");
        JsonNode soja = culturaPorCodigo(culturas, "soybeans");
        JsonNode cana = culturaPorCodigo(culturas, "cana-de-acucar");

        long culturasComPerfilFcr = StreamSupport.stream(culturas.spliterator(), false)
                .filter(cultura -> !cultura.get("perfilFcr").isNull())
                .count();

        assertThat(culturasComPerfilFcr).isEqualTo(21);
        assertThat(culturas.size()).isEqualTo(22);
        assertThat(cana.get("perfilFcr").isNull()).isTrue();
        assertThat(milho.get("nome").asText()).isEqualTo("Maize");
        assertThat(milho.get("perfilFcr").get("codigo").asText()).isEqualTo("MAIZE");
        assertThat(milho.get("perfilFcr").get("nitrogenioAcimaSolo").decimalValue()).isEqualByComparingTo(new BigDecimal("0.006"));
        assertThat(milho.get("perfilFcr").get("nitrogenioAbaixoSolo").decimalValue()).isEqualByComparingTo(new BigDecimal("0.007"));
        assertThat(milho.get("perfilFcr").get("razaoResiduoAcimaSolo").decimalValue()).isEqualByComparingTo(new BigDecimal("1.0"));
        assertThat(milho.get("perfilFcr").get("razaoBiomassaAbaixoSolo").decimalValue()).isEqualByComparingTo(new BigDecimal("0.22"));
        assertThat(milho.get("perfilFcr").get("fracaoMateriaSeca").decimalValue()).isEqualByComparingTo(new BigDecimal("0.87"));
        assertThat(soja.get("perfilFcr").get("nitrogenioAcimaSolo").decimalValue()).isEqualByComparingTo(new BigDecimal("0.008"));
        assertThat(soja.get("perfilFcr").get("razaoResiduoAcimaSolo").decimalValue()).isEqualByComparingTo(new BigDecimal("2.1"));
        assertThat(soja.get("perfilFcr").get("fracaoMateriaSeca").decimalValue()).isEqualByComparingTo(new BigDecimal("0.91"));
    }

    @Test
    void usaAutomaticamenteACulturaDoTalhaoNoCarbonUptake() throws Exception {
        String token = tokenUsuario("carbon-cultura-talhao@agricycle.local");
        JsonNode milho = culturaPorCodigo(getOk("/api/culturas", token), "maize");
        JsonNode fazenda = criarFazenda(token, "Fazenda Carbono Milho", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Milho", new BigDecimal("10"), milho.get("id").asText());
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 14));

        JsonNode calculado = postOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-carbon-uptake",
                token,
                Map.of("rendimentoFrescoKgHa", new BigDecimal("10000"))
        );

        assertThat(calculado.get("entradaCarbonUptake").get("culturaFcr").asText()).isEqualTo("MAIZE");
        assertThat(calculado.get("resultado").get("co2CapturadoKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("15152.500000"));
        assertThat(calculado.get("resultado").get("carbonUptake").get("fracaoMateriaSecaOrigem").asText()).isEqualTo("FCR_DATA");
    }

    @Test
    void usaAutomaticamenteACulturaDoTalhaoNoN2OAr() throws Exception {
        String token = tokenUsuario("n2o-cultura-talhao@agricycle.local");
        JsonNode milho = culturaPorCodigo(getOk("/api/culturas", token), "maize");
        JsonNode fazenda = criarFazenda(token, "Fazenda N2O Milho", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Milho", new BigDecimal("10"), milho.get("id").asText());
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 14));

        JsonNode calculado = postOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-n2o-ar",
                token,
                Map.of("rendimentoFrescoKgHa", new BigDecimal("10000"))
        );

        assertThat(calculado.get("entradaN2OAr").get("culturaFcr").asText()).isEqualTo("MAIZE");
        assertThat(calculado.get("resultado").get("n2oAr").get("origemNitrogenioResiduosCultura").asText()).isEqualTo("FCR_DATA");
        assertThat(calculado.get("resultado").get("n2oAr").get("nitrogenioResiduosCulturaKgN").decimalValue()).isEqualByComparingTo(new BigDecimal("78.996000"));
    }

    @Test
    void usaAutomaticamenteACulturaDoTalhaoNoNitrateLeaching() throws Exception {
        String token = tokenUsuario("nitrate-cultura-talhao@agricycle.local");
        JsonNode milho = culturaPorCodigo(getOk("/api/culturas", token), "maize");
        JsonNode fazenda = criarFazenda(token, "Fazenda Nitrate Milho", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Milho", new BigDecimal("10"), milho.get("id").asText());
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 14));

        JsonNode calculado = postOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-nitrate-leaching",
                token,
                Map.of("rendimentoFrescoKgHa", new BigDecimal("10000"))
        );

        assertThat(calculado.get("entradaNitrateLeaching").get("culturaFcr").asText()).isEqualTo("MAIZE");
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("origemNitrogenioResiduosCultura").asText()).isEqualTo("FCR_DATA");
        assertThat(calculado.get("resultado").get("nitrateLeaching").get("nitrogenioResiduosCulturaKgNHa").decimalValue()).isEqualByComparingTo(new BigDecimal("78.996000"));
    }

    @Test
    void preservaCulturaFcrInformadaExplicitamenteComoSobrescrita() throws Exception {
        String token = tokenUsuario("override-cultura-talhao@agricycle.local");
        JsonNode milho = culturaPorCodigo(getOk("/api/culturas", token), "maize");
        JsonNode fazenda = criarFazenda(token, "Fazenda Override", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Milho", new BigDecimal("10"), milho.get("id").asText());
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 14));

        JsonNode calculado = postOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-carbon-uptake",
                token,
                Map.of(
                        "culturaFcr", "SOYBEANS",
                        "rendimentoFrescoKgHa", new BigDecimal("10000")
                )
        );

        assertThat(calculado.get("entradaCarbonUptake").get("culturaFcr").asText()).isEqualTo("SOYBEANS");
        assertThat(calculado.get("resultado").get("co2CapturadoKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("15849.166667"));
    }

    private JsonNode culturaPorCodigo(JsonNode culturas, String codigo) {
        return StreamSupport.stream(culturas.spliterator(), false)
                .filter(cultura -> codigo.equals(cultura.get("codigo").asText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cultura nao encontrada: " + codigo));
    }
}
