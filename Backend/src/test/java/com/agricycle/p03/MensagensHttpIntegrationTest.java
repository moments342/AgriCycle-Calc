package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

class MensagensHttpIntegrationTest extends IntegrationTestSupport {
    @Test
    void orientaNovoLoginQuandoASessaoNaoEstaAtivaSemMudarOStatusDeAcesso() throws Exception {
        var resposta = getResponse("/api/autenticacao/sessao", "sessao-invalida");
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(body(resposta).path("message").asText()).contains("sessão", "Entre novamente");
    }

    @Test
    void identificaOSignificadoDoCampoEOQueCorrigirSemExporONomeTecnico() throws Exception {
        var resposta = postResponse("/api/admin/usuarios", tokenAdmin(), Map.of(
                "nome", "Pessoa", "email", "mensagem@agricycle.local", "senhaTemporaria", "curta", "papel", "USUARIO"));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(resposta).path("message").asText())
                .contains("Senha temporária", "8 caracteres").doesNotContain("senhaTemporaria");
    }
}
