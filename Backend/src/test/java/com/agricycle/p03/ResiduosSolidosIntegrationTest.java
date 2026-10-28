package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@org.junit.jupiter.api.Disabled("Família congelada por decisão de produto; contrato ativo coberto em Issue56ProducaoIntegrationTest.")
class ResiduosSolidosIntegrationTest extends IntegrationTestSupport {

    @Test
    void registraResiduoSolidoComoDadoDeclaradoSemGerarResultadoDeEmissao() throws Exception {
        String token = tokenUsuario("residuos-solidos@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Residuos", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("10"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Residuos", new BigDecimal("3"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 11));
        JsonNode calculadoAntes = postOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular-amonia",
                token,
                entradaAmoniaSomenteVinhaca(new BigDecimal("120"))
        );
        assertThat(calculadoAntes.get("resultado").isNull()).isFalse();

        JsonNode registrado = putOk(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-residuos-solidos",
                token,
                Map.of(
                        "tipoResiduo", "Embalagens contaminadas",
                        "quantidadeKgHa", new BigDecimal("12.5"),
                        "tratamentoOuDestino", "Logistica reversa",
                        "observacoes", "Armazenado em local coberto"
                )
        );

        assertThat(registrado.get("tipoCalculo").asText()).isEqualTo("RESIDUOS_SOLIDOS");
        assertThat(registrado.get("estado").asText()).isEqualTo("DADO_DECLARADO");
        assertThat(registrado.get("entradaResiduosSolidos").get("quantidadeKgHa").decimalValue())
                .isEqualByComparingTo(new BigDecimal("12.5"));
        assertThat(registrado.get("entradaResiduosSolidos").get("tratamentoOuDestino").asText())
                .isEqualTo("Logistica reversa");
        assertThat(registrado.get("resultado").isNull()).isTrue();

        ResponseEntity<String> calculo = postResponse(
                "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular",
                token,
                Map.of()
        );
        assertThat(calculo.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(body(calculo).get("message").asText())
                .isEqualTo("Este dado está registrado no inventário, mas não gera uma emissão calculada nesta versão. Ele não deve ser interpretado como emissão zero.");

        JsonNode persistido = getOk("/api/emissoes/cadastros/" + cadastro.get("id").asText(), token);
        assertThat(persistido.get("estado").asText()).isEqualTo("DADO_DECLARADO");
        assertThat(persistido.get("entradaResiduosSolidos").get("tipoResiduo").asText())
                .isEqualTo("Embalagens contaminadas");
        assertThat(persistido.get("resultado").isNull()).isTrue();
    }

    @Test
    void rejeitaDadoDeclaradoSemCamposObrigatorios() throws Exception {
        String token = tokenUsuario("residuos-invalidos@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();
        JsonNode fazenda = criarFazenda(token, "Fazenda Residuos Invalidos", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("10"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao Residuos Invalidos", new BigDecimal("3"), culturaId);
        JsonNode cadastro = criarCadastro(token, talhao.get("id").asText(), LocalDate.of(2026, 7, 11));
        String path = "/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-residuos-solidos";

        assertCampoInvalido(path, token, Map.of(
                "tipoResiduo", "",
                "quantidadeKgHa", new BigDecimal("12.5"),
                "tratamentoOuDestino", "Logistica reversa"
        ), "Tipo de resíduo: preencha este campo para continuar.");
        assertCampoInvalido(path, token, Map.of(
                "tipoResiduo", "Embalagens",
                "quantidadeKgHa", BigDecimal.ZERO,
                "tratamentoOuDestino", "Logistica reversa"
        ), "Quantidade (kg/ha): informe um valor maior que zero.");
        assertCampoInvalido(path, token, Map.of(
                "tipoResiduo", "Embalagens",
                "quantidadeKgHa", new BigDecimal("12.5"),
                "tratamentoOuDestino", ""
        ), "Tratamento ou destino: preencha este campo para continuar.");
    }

    private void assertCampoInvalido(String path, String token, Map<String, Object> entrada, String campo) throws Exception {
        ResponseEntity<String> response = putResponse(path, token, entrada);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(response).get("message").asText()).isEqualTo(campo);
    }
}
