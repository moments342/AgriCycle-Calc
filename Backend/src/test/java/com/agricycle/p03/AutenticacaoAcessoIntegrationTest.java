package com.agricycle.p03;

import com.agricycle.p03.admin.AdminSeed;
import com.agricycle.p03.usuarios.PapelUsuario;
import com.agricycle.p03.usuarios.StatusUsuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AutenticacaoAcessoIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private AdminSeed adminSeed;

    @Autowired
    private UsuarioRepository usuarios;

    @Test
    void corrigeCadastroSemMudarIdentidadeEValidaDuplicidadeAntesDeAlterarPermissoes() throws Exception {
        String admin = tokenAdmin();
        String token = tokenUsuario("anterior@agricycle.local");
        String id = getOk("/api/autenticacao/sessao", token).path("id").asText();
        String caminho = "/api/admin/usuarios/" + id;
        var duplicado = putResponse(caminho, admin, Map.of("nome", "Outro nome", "email", "ADMIN@agricycle.local",
                "papel", "ADMINISTRADOR", "status", "INATIVO"));
        assertThat(duplicado.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(body(duplicado).path("message").asText()).contains("Já existe uma conta");
        assertThat(getOk("/api/autenticacao/sessao", token).path("papel").asText()).isEqualTo("USUARIO");
        for (var campos : new String[][] {{"nome", "   "}, {"email", ""}, {"email", "invalido"},
                {"nome", "a".repeat(161)}, {"email", "a".repeat(60) + "@" + "b".repeat(60) + "." + "c".repeat(60)}}) {
            assertThat(putResponse(caminho, admin, Map.of(campos[0], campos[1], "papel", "USUARIO", "status", "ATIVO"))
                    .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        var corrigido = putOk(caminho, admin, Map.of("nome", "  Júlia Ramos  ", "email", "  JULIA@AgriCycle.local ",
                "papel", "USUARIO", "status", "ATIVO"));
        assertThat(corrigido.path("nome").asText()).isEqualTo("Júlia Ramos");
        assertThat(corrigido.path("email").asText()).isEqualTo("julia@agricycle.local");
        assertThat(corrigido.path("id").asText()).isEqualTo(id);
        var soPermissoes = putOk(caminho, admin, Map.of("papel", "USUARIO", "status", "ATIVO"));
        assertThat(soPermissoes).isEqualTo(corrigido);
        assertThat(entrar("julia@agricycle.local", "SenhaFinalP03!").path("usuario")).isEqualTo(corrigido);
        assertThat(postResponse("/api/autenticacao/entrar", null, Map.of("email", "anterior@agricycle.local",
                "senha", "SenhaFinalP03!")).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void administradorNaoPodeAlterarSeuProprioCadastroNemRedefinirASenhaPelasRotasAdministrativas() throws Exception {
        String admin = tokenAdmin();
        var original = getOk("/api/autenticacao/sessao", admin);
        String caminho = "/api/admin/usuarios/" + original.path("id").asText();
        assertThat(putResponse(caminho, admin, Map.of("nome", "Outro", "email", "outro@agricycle.local",
                "papel", "ADMINISTRADOR", "status", "ATIVO")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putResponse(caminho, admin, Map.of("papel", "USUARIO", "status", "INATIVO"))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postResponse(caminho + "/senha-temporaria", admin, Map.of("senhaTemporaria", "OutraTemp123!"))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getOk("/api/autenticacao/sessao", admin)).isEqualTo(original);
    }

    @Test
    void redefinirSenhaEncerraSessoesAnterioresEExigeTrocaNoProximoAcesso() throws Exception {
        String admin = tokenAdmin();
        String email = "recuperar@agricycle.local";
        String original = tokenUsuario(email);
        String segundaSessao = entrar(email, "SenhaFinalP03!").path("token").asText();
        String id = getOk("/api/autenticacao/sessao", original).path("id").asText();
        String caminho = "/api/admin/usuarios/" + id + "/senha-temporaria";
        assertThat(postResponse(caminho, admin, Map.of("senhaTemporaria", "curta")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getOk("/api/autenticacao/sessao", original).path("senhaTemporaria").asBoolean()).isFalse();
        var retorno = postOk(caminho, admin, Map.of("senhaTemporaria", "OutraTemp123!"));
        assertThat(retorno.path("senhaTemporaria").asBoolean()).isTrue();
        assertThat(retorno.toString()).doesNotContain("OutraTemp123!", "senhaHash");
        assertThat(postResponse("/api/autenticacao/entrar", null, Map.of("email", email, "senha", "SenhaFinalP03!"))
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        var entrada = entrar(email, "OutraTemp123!");
        assertThat(entrada.path("exigeTrocaSenha").asBoolean()).isTrue();
        String temporario = entrada.path("token").asText();
        assertThat(getResponse("/api/fazendas", temporario).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        postOk("/api/autenticacao/trocar-senha-temporaria", temporario, Map.of("senhaAtual", "OutraTemp123!", "novaSenha", "Pessoal456!"));
        assertThat(getResponse("/api/autenticacao/sessao", original).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getResponse("/api/autenticacao/sessao", segundaSessao).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(entrar(email, "Pessoal456!").path("exigeTrocaSenha").asBoolean()).isFalse();
        assertThat(getOk("/api/autenticacao/sessao", admin).path("papel").asText()).isEqualTo("ADMINISTRADOR");
    }

    @Test
    void inicializaAdministradorSomenteSeNaoExistirOutroENaoRecriaEnderecoCorrigido() throws Exception {
        String admin = tokenAdmin();
        String auxiliar = tokenUsuario("auxiliar@agricycle.local");
        String id = getOk("/api/autenticacao/sessao", auxiliar).path("id").asText();
        putOk("/api/admin/usuarios/" + id, admin, Map.of("papel", "ADMINISTRADOR", "status", "ATIVO"));
        String inicial = getOk("/api/autenticacao/sessao", admin).path("id").asText();
        putOk("/api/admin/usuarios/" + inicial, auxiliar, Map.of("email", "novo-admin@agricycle.local",
                "papel", "ADMINISTRADOR", "status", "ATIVO"));
        adminSeed.run(null);
        assertThat(usuarios.existsByEmail("admin@agricycle.local")).isFalse();
        assertThat(usuarios.count()).isEqualTo(2);

        // Simula uma base preexistente com usuários e sem administrador.
        var existentes = usuarios.findAll();
        existentes.forEach(conta -> conta.atualizarPerfil(PapelUsuario.USUARIO, StatusUsuario.ATIVO));
        usuarios.saveAllAndFlush(existentes);
        adminSeed.run(null);
        assertThat(usuarios.count()).isEqualTo(3);
        assertThat(usuarios.findByEmail("admin@agricycle.local").orElseThrow().getPapel()).isEqualTo(PapelUsuario.ADMINISTRADOR);
    }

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
