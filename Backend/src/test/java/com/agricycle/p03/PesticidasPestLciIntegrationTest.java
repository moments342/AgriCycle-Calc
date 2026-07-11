package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PesticidasPestLciIntegrationTest extends IntegrationTestSupport {

    @Test
    void calcularPesticidasPestLciComMultiplasAplicacoesGeraSnapshotDinamico() throws Exception {
        String token = tokenUsuario("pesticidas-pestlci@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda PestLCI", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("10"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao PestLCI", new BigDecimal("3"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 5, 10));

        JsonNode calculado = postOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-pesticidas-pestlci",
                token,
                entradaPesticidasPestLciComDuasAplicacoes()
        );

        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("tipoCalculo").asText()).isEqualTo("PESTICIDAS_PESTLCI");
        assertThat(calculado.get("entradaPesticidasPestLci").get("aplicacoes")).hasSize(2);
        assertThat(calculado.get("entradaPesticidasPestLci").get("aplicacoes").get(1).get("substancia").asText()).isEqualTo("Glyphosate");

        JsonNode resultado = calculado.get("resultado");
        assertThat(resultado.get("tipoCalculo").asText()).isEqualTo("PESTICIDAS_PESTLCI");
        assertThat(resultado.get("versaoMotor").asText()).isEqualTo("pesticidas-pestlci-br");
        assertThat(resultado.get("pesticidasPestLci").get("aplicacoes")).hasSize(2);
        assertThat(resultado.get("pesticidasPestLci").get("totalKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("2.501396439465"));
        assertThat(resultado.get("pesticidasPestLci").get("totalKgTalhao").decimalValue()).isEqualByComparingTo(new BigDecimal("7.504189318395"));
        assertThat(resultado.get("pesticidasPestLci").get("totalKgPorKgProduto").decimalValue()).isEqualByComparingTo(new BigDecimal("0.000250139644"));

        JsonNode detalhes = resultado.get("detalhesPesticidasPestLci");
        assertThat(detalhes).hasSize(2);
        assertThat(detalhes.get(0).get("item").asText()).isEqualTo("Atrazine:AIR");
        assertThat(detalhes.get(0).get("resultadoKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("0.833798813155"));
        assertThat(detalhes.get(0).get("valores").get("valorBaseKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("1"));
        assertThat(detalhes.get(1).get("item").asText()).isEqualTo("Glyphosate:AIR");
        assertThat(detalhes.get(1).get("resultadoKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("1.667597626310"));
        assertThat(detalhes.get(1).get("valores").get("valorBaseKgHa").decimalValue()).isEqualByComparingTo(new BigDecimal("2"));
    }

    private Map<String, Object> entradaPesticidasPestLciComDuasAplicacoes() {
        return Map.of(
                "unidadeTerritorialRegional", "AGRESTE ALAGOANO",
                "aplicacoes", List.of(
                        Map.of(
                                "produto", "Herbicida A",
                                "substancia", "Atrazine",
                                "tipoCatalogo", "INVENTORIED",
                                "quantidadeAplicada", new BigDecimal("1"),
                                "unidadeQuantidade", "kg/ha",
                                "fonteValoresPestLci", "Teste automatizado",
                                "distribuicaoInicial", Map.of("airKgHa", new BigDecimal("1")),
                                "emissoesSecundarias", Map.of()
                        ),
                        Map.of(
                                "produto", "Herbicida B",
                                "substancia", "Glyphosate",
                                "tipoCatalogo", "NON_INVENTORIED",
                                "quantidadeAplicada", new BigDecimal("2"),
                                "unidadeQuantidade", "kg/ha",
                                "fonteValoresPestLci", "Teste automatizado",
                                "distribuicaoInicial", Map.of(),
                                "emissoesSecundarias", Map.of("airKgHa", new BigDecimal("2"))
                        )
                )
        );
    }
}
