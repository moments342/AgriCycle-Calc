package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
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
class FluxoP03IntegrationTest {

    @Autowired
    TestRestTemplate rest;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void fluxoCompletoP03() throws Exception {
        String tokenAdmin = entrar("admin@agricycle.local", "AdminP03!").get("token").asText();

        ResponseEntity<String> acessoAgricolaAdmin = rest.exchange("/api/fazendas", HttpMethod.GET, entity(tokenAdmin), String.class);
        assertThat(acessoAgricolaAdmin.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        JsonNode usuarioCriado = post("/api/admin/usuarios", tokenAdmin, Map.of(
                "nome", "Usuario P03",
                "email", "usuario.p03@agricycle.local",
                "senhaTemporaria", "TempP03!!",
                "papel", "USUARIO"
        ));
        assertThat(usuarioCriado.get("senhaTemporaria").asBoolean()).isTrue();

        JsonNode entradaTemporaria = entrar("usuario.p03@agricycle.local", "TempP03!!");
        String tokenUsuario = entradaTemporaria.get("token").asText();
        assertThat(entradaTemporaria.get("exigeTrocaSenha").asBoolean()).isTrue();

        ResponseEntity<String> bloqueioTemporario = rest.exchange("/api/fazendas", HttpMethod.GET, entity(tokenUsuario), String.class);
        assertThat(bloqueioTemporario.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        post("/api/autenticacao/trocar-senha-temporaria", tokenUsuario, Map.of(
                "senhaAtual", "TempP03!!",
                "novaSenha", "SenhaFinalP03!"
        ));
        tokenUsuario = entrar("usuario.p03@agricycle.local", "SenhaFinalP03!").get("token").asText();

        ResponseEntity<String> fazendaInvalida = rest.postForEntity("/api/fazendas", entity(tokenUsuario, Map.of(
                "nome", "Area invalida",
                "hectaresTotais", 10,
                "hectaresProdutivos", 11,
                "produtividadeTonHa", 80,
                "localizacao", "Teste"
        )), String.class);
        assertThat(fazendaInvalida.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        JsonNode fazenda = post("/api/fazendas", tokenUsuario, Map.of(
                "nome", "Fazenda P03",
                "hectaresTotais", 120,
                "hectaresProdutivos", 90,
                "produtividadeTonHa", 72,
                "localizacao", "Linha rural"
        ));
        assertThat(fazenda.get("produtividadeTonHa").decimalValue()).isEqualByComparingTo(new BigDecimal("72"));

        JsonNode culturas = get("/api/culturas", tokenUsuario);
        String culturaId = culturas.get(0).get("id").asText();

        JsonNode talhao = post("/api/fazendas/" + fazenda.get("id").asText() + "/talhoes", tokenUsuario, Map.of(
                "nome", "Talhao A",
                "hectares", 30,
                "culturaId", culturaId
        ));

        ResponseEntity<String> talhaoExcedente = rest.postForEntity("/api/fazendas/" + fazenda.get("id").asText() + "/talhoes", entity(tokenUsuario, Map.of(
                "nome", "Talhao grande",
                "hectares", 70,
                "culturaId", culturaId
        )), String.class);
        assertThat(talhaoExcedente.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        JsonNode cadastro = post("/api/emissoes/cadastros", tokenUsuario, Map.of(
                "talhaoId", talhao.get("id").asText(),
                "dataReferencia", LocalDate.of(2026, 5, 10).toString()
        ));
        assertThat(cadastro.get("estado").asText()).isEqualTo("RASCUNHO");

        JsonNode comEntradaAmonia = put("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", tokenUsuario, entradaAmoniaCompleta());
        assertThat(comEntradaAmonia.get("estado").asText()).isEqualTo("PRONTO_PARA_CALCULO");
        assertThat(comEntradaAmonia.get("entradaAmonia").get("fertilizantesMinerais")).hasSize(1);

        JsonNode calculado = post("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular", tokenUsuario, Map.of());
        assertThat(calculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(calculado.get("resultado").get("versaoMotor").asText()).isEqualTo("amonia-br-v1");
        assertThat(calculado.get("resultado").get("componentes").get("fertilizantesMineraisKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("9.450000"));
        assertThat(calculado.get("resultado").get("componentes").get("vinhacaKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("16.611429"));
        assertThat(calculado.get("resultado").get("componentes").get("manureKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("0.683886"));
        assertThat(calculado.get("resultado").get("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(new BigDecimal("26.745315"));
        assertThat(calculado.get("resultado").get("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo(new BigDecimal("802.359450"));
        assertThat(calculado.get("resultado").get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(new BigDecimal("0.371463"));
        BigDecimal porToneladaOriginal = calculado.get("resultado").get("porToneladaKgNh3").decimalValue();

        put("/api/fazendas/" + fazenda.get("id").asText(), tokenUsuario, Map.of(
                "nome", "Fazenda P03 Editada",
                "hectaresTotais", 120,
                "hectaresProdutivos", 90,
                "produtividadeTonHa", 90,
                "localizacao", "Linha rural"
        ));
        JsonNode historico = get("/api/emissoes/cadastros/" + cadastro.get("id").asText(), tokenUsuario);
        assertThat(historico.get("resultado").get("porToneladaKgNh3").decimalValue()).isEqualByComparingTo(porToneladaOriginal);

        JsonNode novaEntrada = put("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/entrada-amonia", tokenUsuario, entradaAmoniaSomenteVinhaca());
        assertThat(novaEntrada.get("estado").asText()).isEqualTo("PRONTO_PARA_CALCULO");
        assertThat(novaEntrada.get("resultado").isNull()).isTrue();

        JsonNode recalculado = post("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/calcular", tokenUsuario, Map.of());
        assertThat(recalculado.get("estado").asText()).isEqualTo("CALCULADO");
        assertThat(recalculado.get("resultado").get("alertas").get(0).asText()).contains("0.38");

        JsonNode semestral = get("/api/dashboards/semestral", tokenUsuario);
        JsonNode anual = get("/api/dashboards/anual", tokenUsuario);
        assertThat(semestral).hasSize(1);
        assertThat(anual).hasSize(1);

        post("/api/emissoes/cadastros/" + cadastro.get("id").asText() + "/arquivar", tokenUsuario, Map.of());
        assertThat(get("/api/emissoes/cadastros", tokenUsuario)).hasSize(0);
    }

    private Map<String, Object> entradaAmoniaCompleta() {
        return Map.of(
                "contexto", Map.of(
                        "condicaoClimatica", "WARM",
                        "phSolo", 7.2
                ),
                "fertilizantesMinerais", List.of(Map.of(
                        "fertilizante", "UREA",
                        "grupoCalculo", "UREA",
                        "quantidade", 100,
                        "unidade", "KG_HA",
                        "percentualN", 46
                )),
                "manures", List.of(Map.of(
                        "grupoAnimal", "CATTLE",
                        "tipo", "STAPLE_MANURE",
                        "quantidade", 1,
                        "unidade", "TON_HA",
                        "fatorSazonalPercentual", 100
                )),
                "vinhacas", List.of(Map.of(
                        "volume", 120,
                        "unidade", "M3_HA"
                ))
        );
    }

    private Map<String, Object> entradaAmoniaSomenteVinhaca() {
        return Map.of(
                "fertilizantesMinerais", List.of(),
                "manures", List.of(),
                "vinhacas", List.of(Map.of(
                        "volume", 50,
                        "unidade", "M3_HA"
                ))
        );
    }

    private JsonNode entrar(String email, String senha) throws Exception {
        return postSemToken("/api/autenticacao/entrar", Map.of("email", email, "senha", senha));
    }

    private JsonNode get(String path, String token) throws Exception {
        ResponseEntity<String> response = rest.exchange(path, HttpMethod.GET, entity(token), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private JsonNode post(String path, String token, Object body) throws Exception {
        ResponseEntity<String> response = rest.postForEntity(path, entity(token, body), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private JsonNode put(String path, String token, Object body) throws Exception {
        ResponseEntity<String> response = rest.exchange(path, HttpMethod.PUT, entity(token, body), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private JsonNode postSemToken(String path, Object body) throws Exception {
        ResponseEntity<String> response = rest.postForEntity(path, entity(null, body), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private HttpEntity<Void> entity(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    private HttpEntity<Object> entity(String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return new HttpEntity<>(body, headers);
    }
}
