package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GestaoAgricolaIntegrationTest extends IntegrationTestSupport {

    @Test
    void usuarioGerenciaFazendaETalhoesSemUltrapassarAreaProdutiva() throws Exception {
        String token = tokenUsuario("gestao@agricycle.local");
        String culturaId = primeiraCultura(token).get("id").asText();

        ResponseEntity<String> fazendaInvalida = postResponse("/api/fazendas", token, Map.of(
                "nome", "Area invalida",
                "hectaresTotais", new BigDecimal("10"),
                "hectaresProdutivos", new BigDecimal("11"),
                "produtividadeTonHa", new BigDecimal("72"),
                "localizacao", "Linha rural"
        ));
        assertThat(fazendaInvalida.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(fazendaInvalida).get("message").asText()).contains("área produtiva não pode ser maior");

        JsonNode fazenda = criarFazenda(token, "Fazenda Integracao", new BigDecimal("120"), new BigDecimal("90"), new BigDecimal("72"));
        JsonNode talhao = criarTalhao(token, fazenda.get("id").asText(), "Talhao A", new BigDecimal("60"), culturaId);
        assertThat(talhao.get("status").asText()).isEqualTo("ATIVO");

        ResponseEntity<String> talhaoExcedente = postResponse("/api/fazendas/" + fazenda.get("id").asText() + "/talhoes", token, Map.of(
                "nome", "Talhao excedente",
                "hectares", new BigDecimal("31"),
                "culturaId", culturaId
        ));
        assertThat(talhaoExcedente.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(talhaoExcedente).get("message").asText()).contains("soma das áreas dos Talhões ativos");

        ResponseEntity<String> reduzirArea = putResponse("/api/fazendas/" + fazenda.get("id").asText(), token, Map.of(
                "nome", "Fazenda Integracao",
                "hectaresTotais", new BigDecimal("120"),
                "hectaresProdutivos", new BigDecimal("50"),
                "produtividadeTonHa", new BigDecimal("72"),
                "localizacao", "Linha rural"
        ));
        assertThat(reduzirArea.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(reduzirArea).get("message").asText()).contains("área produtiva informada é menor que a soma dos Talhões ativos");

        postOk("/api/talhoes/" + talhao.get("id").asText() + "/arquivar", token, Map.of());
        assertThat(getOk("/api/fazendas/" + fazenda.get("id").asText() + "/talhoes", token)).isEmpty();

        postOk("/api/fazendas/" + fazenda.get("id").asText() + "/arquivar", token, Map.of());
        assertThat(getOk("/api/fazendas", token)).isEmpty();
    }

    @Test
    void usuariosNaoEnxergamNemUsamFazendasETalhoesDeOutroUsuario() throws Exception {
        String tokenA = tokenUsuario("usuario.a@agricycle.local");
        String tokenB = tokenUsuario("usuario.b@agricycle.local");
        String culturaId = primeiraCultura(tokenA).get("id").asText();

        JsonNode fazendaA = criarFazenda(tokenA, "Fazenda A", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("72"));
        JsonNode talhaoA = criarTalhao(tokenA, fazendaA.get("id").asText(), "Talhao A", new BigDecimal("20"), culturaId);

        assertThat(getOk("/api/fazendas", tokenB)).isEmpty();

        ResponseEntity<String> talhoesDeOutroUsuario = getResponse("/api/fazendas/" + fazendaA.get("id").asText() + "/talhoes", tokenB);
        assertThat(talhoesDeOutroUsuario.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        ResponseEntity<String> cadastroComTalhaoDeOutroUsuario = postResponse("/api/emissoes/cadastros", tokenB, Map.of(
                "talhaoId", talhaoA.get("id").asText(),
                "dataReferencia", "2026-05-10"
        ));
        assertThat(cadastroComTalhaoDeOutroUsuario.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
