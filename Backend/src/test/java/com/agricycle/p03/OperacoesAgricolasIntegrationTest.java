package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OperacoesAgricolasIntegrationTest extends IntegrationTestSupport {

    @Test
    void calculaOperacoesAgricolasEPreservaEntradaEResultadoAoReabrirCadastro() throws Exception {
        String token = tokenUsuario("operacoes-agricolas@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(
                token,
                "Fazenda Operacoes",
                new BigDecimal("120"),
                new BigDecimal("90"),
                new BigDecimal("10")
        );
        JsonNode talhao = criarTalhao(
                token,
                fazenda.get("id").asText(),
                "Talhao Operacoes",
                new BigDecimal("3"),
                culturaId
        );
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 12));
        String cadastroId = cadastro.get("id").asText();

        JsonNode calculado = postOk(
                "/api/emissoes/cadastros/" + cadastroId + "/calcular-operacoes-agricolas",
                token,
                Map.of(
                        "combustivelTotalLHa", new BigDecimal("100"),
                        "fracaoBiodiesel", new BigDecimal("0.20")
                )
        );

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("OPERACOES_AGRICOLAS");
        assertThat(calculado.get("entradaOperacoesAgricolas").get("combustivelTotalLHa").decimalValue())
                .isEqualByComparingTo("100");

        JsonNode resultado = calculado.get("resultado");
        assertThat(resultado.get("versaoMotor").asText()).isEqualTo("operacoes-agricolas-br-v1");
        assertThat(resultado.get("operacoesAgricolas").get("dieselKgHa").decimalValue())
                .isEqualByComparingTo("68.000000000000");
        assertThat(resultado.get("operacoesAgricolas").get("biodieselKgHa").decimalValue())
                .isEqualByComparingTo("17.600000000000");
        assertThat(resultado.get("detalhesOperacoesAgricolas")).hasSize(21);
        assertThat(resultado.get("detalhesOperacoesAgricolas").get(0).get("item").asText())
                .isEqualTo("Combustivel total informado:CARBON_DIOXIDE_FOSSIL");
        assertThat(resultado.get("detalhesOperacoesAgricolas").get(0).get("resultadoKgHa").decimalValue())
                .isEqualByComparingTo("212.160000000000");

        JsonNode reaberto = getOk("/api/emissoes/cadastros/" + cadastroId, token);
        assertThat(reaberto.get("entradaOperacoesAgricolas").get("fracaoBiodiesel").decimalValue())
                .isEqualByComparingTo("0.20");
        assertThat(reaberto.get("resultado").get("operacoesAgricolas").get("emissoes")).hasSize(21);
        assertThat(reaberto.get("resultado").get("detalhesOperacoesAgricolas")).hasSize(21);
    }
}
