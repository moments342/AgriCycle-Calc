package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
abstract class IntegrationTestSupport {

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ObjectMapper objectMapper;

    String tokenAdmin() throws Exception {
        return entrar("admin@agricycle.local", "AdminP03!").get("token").asText();
    }

    String tokenUsuario(String email) throws Exception {
        return tokenUsuario(email, "TempP03!!", "SenhaFinalP03!");
    }

    String tokenUsuario(String email, String senhaTemporaria, String senhaFinal) throws Exception {
        return tokenUsuario(email, senhaTemporaria, senhaFinal, "Usuario " + email);
    }

    String tokenUsuario(String email, String senhaTemporaria, String senhaFinal, String nome) throws Exception {
        String tokenAdmin = tokenAdmin();
        postOk("/api/admin/usuarios", tokenAdmin, Map.of(
                "nome", nome,
                "email", email,
                "senhaTemporaria", senhaTemporaria,
                "papel", "USUARIO"
        ));

        JsonNode entradaTemporaria = entrar(email, senhaTemporaria);
        assertThat(entradaTemporaria.get("exigeTrocaSenha").asBoolean()).isTrue();
        String tokenTemporario = entradaTemporaria.get("token").asText();

        postOk("/api/autenticacao/trocar-senha-temporaria", tokenTemporario, Map.of(
                "senhaAtual", senhaTemporaria,
                "novaSenha", senhaFinal
        ));
        return entrar(email, senhaFinal).get("token").asText();
    }

    JsonNode entrar(String email, String senha) throws Exception {
        return postSemTokenOk("/api/autenticacao/entrar", Map.of("email", email, "senha", senha));
    }

    JsonNode primeiraCultura(String token) throws Exception {
        JsonNode culturas = getOk("/api/culturas", token);
        assertThat(culturas).isNotEmpty();
        return culturas.get(0);
    }

    JsonNode resultadoDoMotor(JsonNode itens, String motor) {
        var encontrados = new java.util.ArrayList<JsonNode>();
        itens.forEach(item -> { if (motor.equals(item.path("motor").asText())) encontrados.add(item); });
        assertThat(encontrados).as("Uma entrada atual para %s", motor).hasSize(1);
        return encontrados.get(0);
    }

    JsonNode criarFazenda(String token, String nome, BigDecimal hectaresTotais, BigDecimal hectaresProdutivos, BigDecimal produtividadeTonHa) throws Exception {
        return postOk("/api/fazendas", token, Map.of(
                "nome", nome,
                "hectaresTotais", hectaresTotais,
                "hectaresProdutivos", hectaresProdutivos,
                "produtividadeTonHa", produtividadeTonHa,
                "localizacao", "Linha rural"
        ));
    }

    JsonNode criarTalhao(String token, String fazendaId, String nome, BigDecimal hectares, String culturaId) throws Exception {
        return postOk("/api/fazendas/" + fazendaId + "/talhoes", token, Map.of(
                "nome", nome,
                "hectares", hectares,
                "culturaId", culturaId
        ));
    }

    JsonNode criarCadastro(String token, String talhaoId, LocalDate dataReferencia) throws Exception {
        return postOk("/api/emissoes/cadastros", token, Map.of(
                "talhaoId", talhaoId,
                "dataReferencia", dataReferencia.toString()
        ));
    }

    Map<String, Object> entradaAmoniaCompleta() {
        return Map.of(
                "contexto", Map.of(
                        "condicaoClimatica", "WARM",
                        "phSolo", new BigDecimal("7.2")
                ),
                "fertilizantesMinerais", List.of(Map.of(
                        "fertilizante", "UREA",
                        "grupoCalculo", "UREA",
                        "quantidade", new BigDecimal("100"),
                        "unidade", "KG_HA",
                        "percentualN", new BigDecimal("46")
                )),
                "manures", List.of(Map.of(
                        "grupoAnimal", "CATTLE",
                        "tipo", "STAPLE_MANURE",
                        "quantidade", BigDecimal.ONE,
                        "unidade", "TON_HA",
                        "fatorSazonalPercentual", new BigDecimal("100")
                )),
                "vinhacas", List.of(Map.of(
                        "volume", new BigDecimal("120"),
                        "unidade", "M3_HA"
                ))
        );
    }

    Map<String, Object> entradaAmoniaSomenteVinhaca(BigDecimal volumeM3Ha) {
        return Map.of(
                "fertilizantesMinerais", List.of(),
                "manures", List.of(),
                "vinhacas", List.of(Map.of(
                        "volume", volumeM3Ha,
                        "unidade", "M3_HA"
                ))
        );
    }

    JsonNode getOk(String path, String token) throws Exception {
        ResponseEntity<String> response = getResponse(path, token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return body(response);
    }

    JsonNode postOk(String path, String token, Object body) throws Exception {
        ResponseEntity<String> response = postResponse(path, token, body);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return body(response);
    }

    JsonNode putOk(String path, String token, Object body) throws Exception {
        ResponseEntity<String> response = putResponse(path, token, body);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return body(response);
    }

    JsonNode postSemTokenOk(String path, Object body) throws Exception {
        ResponseEntity<String> response = rest.postForEntity(path, entity(null, body), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return body(response);
    }

    ResponseEntity<String> getResponse(String path, String token) {
        return rest.exchange(path, HttpMethod.GET, entity(token), String.class);
    }

    ResponseEntity<String> postResponse(String path, String token, Object body) {
        return rest.postForEntity(path, entity(token, body), String.class);
    }

    ResponseEntity<String> putResponse(String path, String token, Object body) {
        return rest.exchange(path, HttpMethod.PUT, entity(token, body), String.class);
    }

    ResponseEntity<String> postEmptyResponse(String path, String token) {
        return rest.postForEntity(path, entity(token, null), String.class);
    }

    JsonNode body(ResponseEntity<String> response) throws Exception {
        return objectMapper.readTree(response.getBody());
    }

    HttpEntity<Void> entity(String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return new HttpEntity<>(headers);
    }

    HttpEntity<Object> entity(String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return new HttpEntity<>(body, headers);
    }
}
