package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FertilizantesIntegrationTest extends IntegrationTestSupport {

    @Test
    void listaCatalogoCompartilhadoComComposicoesDaPlanilha() throws Exception {
        String token = tokenUsuario("fertilizantes@agricycle.local");

        JsonNode catalogo = getOk("/api/fertilizantes", token);

        assertThat(catalogo).hasSize(18);
        JsonNode ureia = encontrar(catalogo, "Urea");
        assertThat(ureia.get("fracaoNitrogenio").decimalValue()).isEqualByComparingTo(new BigDecimal("0.45"));
        assertThat(ureia.get("fracaoP2o5").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(ureia.get("fracaoK2o").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(ureia.get("fonte").asText()).isEqualTo("MAPA");

        JsonNode dap = encontrar(catalogo, "Di-Ammonium Phosphate (DAP)");
        assertThat(dap.get("fracaoNitrogenio").decimalValue()).isEqualByComparingTo(new BigDecimal("0.17"));
        assertThat(dap.get("fracaoP2o5").decimalValue()).isEqualByComparingTo(new BigDecimal("0.45"));
    }

    private JsonNode encontrar(JsonNode catalogo, String nome) {
        for (JsonNode item : catalogo) {
            if (nome.equals(item.get("nome").asText())) {
                return item;
            }
        }
        throw new AssertionError("Fertilizante ausente no catalogo: " + nome);
    }
}
