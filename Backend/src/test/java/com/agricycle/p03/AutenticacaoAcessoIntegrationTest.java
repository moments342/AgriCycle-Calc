package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AutenticacaoAcessoIntegrationTest extends IntegrationTestSupport {

    @Test
    void usuarioComSenhaTemporariaSoAcessaRotasDeSessaoAteTrocarSenha() throws Exception {
        String tokenAdmin = tokenAdmin();
        postOk("/api/admin/usuarios", tokenAdmin, Map.of(
                "nome", "Usuario Temporario",
                "email", "temporario@agricycle.local",
                "senhaTemporaria", "TempP03!!",
                "papel", "USUARIO"
        ));

        JsonNode entradaTemporaria = entrar("temporario@agricycle.local", "TempP03!!");
        assertThat(entradaTemporaria.get("exigeTrocaSenha").asBoolean()).isTrue();
        String tokenTemporario = entradaTemporaria.get("token").asText();

        ResponseEntity<String> bloqueio = getResponse("/api/fazendas", tokenTemporario);
        assertThat(bloqueio.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(body(bloqueio).get("message").asText()).contains("Troque a senha temporária");

        JsonNode sessao = getOk("/api/autenticacao/sessao", tokenTemporario);
        assertThat(sessao.get("senhaTemporaria").asBoolean()).isTrue();

        postOk("/api/autenticacao/trocar-senha-temporaria", tokenTemporario, Map.of(
                "senhaAtual", "TempP03!!",
                "novaSenha", "SenhaFinalP03!"
        ));

        String tokenFinal = entrar("temporario@agricycle.local", "SenhaFinalP03!").get("token").asText();
        assertThat(getResponse("/api/fazendas", tokenFinal).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void perfilAdminEUsuarioFicamRestritosAsRotasCorretas() throws Exception {
        String tokenAdmin = tokenAdmin();
        String tokenUsuario = tokenUsuario("produto@agricycle.local");

        ResponseEntity<String> adminNoProduto = getResponse("/api/fazendas", tokenAdmin);
        assertThat(adminNoProduto.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(body(adminNoProduto).get("message").asText()).contains("Assistente");

        ResponseEntity<String> usuarioNoAdmin = getResponse("/api/admin/usuarios", tokenUsuario);
        assertThat(usuarioNoAdmin.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(body(usuarioNoAdmin).path("message").asText()).contains("permissão", "administrador");
    }

    @Test
    void sairRevogaTokenDaSessaoAtual() throws Exception {
        String token = tokenUsuario("sair@agricycle.local");

        assertThat(getResponse("/api/autenticacao/sessao", token).getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<String> saida = postEmptyResponse("/api/autenticacao/sair", token);
        assertThat(saida.getStatusCode()).isEqualTo(HttpStatus.OK);

        assertThat(getResponse("/api/autenticacao/sessao", token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
