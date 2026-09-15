package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class MeuTrabalhoIntegrationTest extends IntegrationTestSupport {

    @Test
    void catalogoPreservaIdentidadeTerritorialQuandoMesorregiaoEEstadoTemMesmoNome() throws Exception {
        String token = tokenUsuario("regioes@agricycle.local");
        JsonNode regioes = getOk("/api/trabalho/regioes", token);
        assertThat(regioes).hasSize(165);
        assertThat(regioes).anySatisfy(regiao -> assertThat(regiao.path("id").asText()).isEqualTo("MESORREGIAO:DISTRITO FEDERAL"));
        assertThat(regioes).anySatisfy(regiao -> assertThat(regiao.path("id").asText()).isEqualTo("UNIDADE_FEDERATIVA:Distrito Federal"));
    }

    @Test
    void fazendaRespeitaResponsavelPerfilEVersaoEContaInativaPreservaDados() throws Exception {
        String token = tokenUsuario("protecao-fazenda@agricycle.local");
        String outro = tokenUsuario("protecao-outro@agricycle.local");
        String admin = tokenAdmin();
        JsonNode projeto = postOk("/api/trabalho/projetos", token, nomeProjeto("Protegido", 0));
        String caminho = "/api/trabalho/projetos/" + projeto.path("id").asText();
        var entrada = Map.<String, Object>of("nome", "Protegida", "areaTotal", "10", "areaProdutiva", "8",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID().toString());
        assertThat(postResponse(caminho + "/fazendas", outro, entrada).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(postResponse(caminho + "/fazendas", admin, entrada).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        var semVersao = new HashMap<>(entrada);
        semVersao.remove("versaoEsperada");
        assertThat(postResponse(caminho + "/fazendas", token, semVersao).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode fazenda = postOk(caminho + "/fazendas", token, entrada);
        String detalhe = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        assertThat(getResponse(detalhe, outro).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getResponse(caminho + "/fazendas", outro).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getOk(detalhe, admin)).isEqualTo(fazenda);
        putOk("/api/admin/usuarios/" + projeto.path("responsavelId").asText(), admin, Map.of("papel", "USUARIO", "status", "INATIVO"));
        assertThat(putResponse(caminho, token, nomeProjeto("Bloqueado", 2)).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getOk(caminho, admin).path("arquivado").asBoolean()).isFalse();
        var somenteLeitura = (com.fasterxml.jackson.databind.node.ObjectNode) fazenda.deepCopy();
        somenteLeitura.put("bloqueadoParaEdicao", true);
        assertThat(getOk(detalhe, admin)).isEqualTo(somenteLeitura);
    }

    @Test
    void cadastrosConcorrentesDisputamAVersaoDoProjetoSemPersistenciaParcial() throws Exception {
        String token = tokenUsuario("concorrencia@agricycle.local");
        String id = postOk("/api/trabalho/projetos", token, nomeProjeto("Concorrente", 0)).path("id").asText();
        String caminho = "/api/trabalho/projetos/" + id + "/fazendas";
        var entrada = Map.<String, Object>of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "8",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(Map.of("nome", "Norte", "area", "8")),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID().toString());
        var segunda = new HashMap<>(entrada);
        segunda.put("nome", "Fazenda de outra aba");
        segunda.put("chaveIdempotente", UUID.randomUUID().toString());
        try (var executor = Executors.newFixedThreadPool(2)) {
            var respostas = executor.invokeAll(List.<Callable<ResponseEntity<String>>>of(
                    () -> postResponse(caminho, token, entrada), () -> postResponse(caminho, token, segunda)));
            assertThat(List.of(respostas.get(0).get().getStatusCode(), respostas.get(1).get().getStatusCode()))
                    .containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
        }
        assertThat(getOk(caminho, token)).hasSize(1);
        assertThat(getOk("/api/trabalho/projetos/" + id, token).path("versao").asLong()).isEqualTo(2);
        assertThat(getOk(caminho, token).get(0).path("talhoes")).hasSize(1);
        assertThat(getOk("/api/trabalho/projetos/" + id + "/auditoria", token)).hasSize(3);
    }

    @Test
    void auditoriaRegistraVersoesSemDuplicarRepeticoesEProtegeConsulta() throws Exception {
        String token = tokenUsuario("auditoria@agricycle.local");
        String outro = tokenUsuario("auditoria-outro@agricycle.local");
        Map<String, Object> criar = nomeProjeto("Auditado", 0);
        JsonNode projeto = postOk("/api/trabalho/projetos", token, criar);
        postOk("/api/trabalho/projetos", token, criar);
        String caminho = "/api/trabalho/projetos/" + projeto.path("id").asText();
        putOk(caminho, token, nomeProjeto("Nome novo", 1));
        JsonNode eventos = getOk(caminho + "/auditoria", token);
        assertThat(eventos).hasSize(2);
        assertThat(eventos.get(0).path("acao").asText()).isEqualTo("CRIAR_PROJETO");
        assertThat(eventos.get(1).path("versaoAnterior").asLong()).isEqualTo(1);
        assertThat(eventos.get(1).path("versaoPosterior").asLong()).isEqualTo(2);
        assertThat(eventos.get(1).path("dados").path("antes").path("nome").asText()).isEqualTo("Auditado");
        assertThat(eventos.get(1).path("instante").asText()).endsWith("Z");
        assertThat(getResponse(caminho + "/auditoria", outro).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        getOk(caminho, tokenAdmin());
        assertThat(getOk(caminho + "/auditoria", token)).hasSize(3);
    }

    @Test
    void fazendaInvalidaNaoDeixaTalhoesCadastroOuVersaoParcial() throws Exception {
        String token = tokenUsuario("atomico@agricycle.local");
        String id = postOk("/api/trabalho/projetos", token, nomeProjeto("Atômico", 0)).path("id").asText();
        String caminho = "/api/trabalho/projetos/" + id + "/fazendas";
        Map<String, Object> valido = Map.of("nome", "Válida", "areaTotal", "10", "areaProdutiva", "8",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID().toString());
        List<Map<String, Object>> variacoes = List.of(
                Map.of("areaProdutiva", "11"), Map.of("areaTotal", "0"), Map.of("areaProdutiva", "-1"),
                Map.of("areaTotal", "10.0000001"), Map.of("regiaoId", "Texto livre"),
                Map.of("talhoes", List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "3.000001"))),
                Map.of("talhoes", List.of(Map.of("nome", "Norte", "area", "4"), Map.of("nome", " NORTE ", "area", "4"))),
                Map.of("talhoes", List.of(Map.of("nome", "Norte", "area", "0"))),
                Map.of("talhoes", List.of(Map.of("nome", " ", "area", "2"))));
        for (Map<String, Object> variacao : variacoes) {
            var comando = new HashMap<>(valido);
            comando.putAll(variacao);
            assertThat(postResponse(caminho, token, comando).getStatusCode()).as("Entrada inválida: %s", variacao)
                    .isIn(HttpStatus.BAD_REQUEST, HttpStatus.CONFLICT);
            assertThat(getOk(caminho, token)).isEmpty();
            assertThat(getOk("/api/trabalho/projetos/" + id, token).path("versao").asLong()).isEqualTo(1);
        }
        JsonNode criada = postOk(caminho, token, valido);
        assertThat(criada.path("talhoes")).isEmpty();
        assertThat(criada.path("produtor").isNull()).isTrue();
        var repetida = new HashMap<>(valido);
        repetida.put("nome", "  VÁLIDA ");
        repetida.put("versaoEsperada", 2);
        repetida.put("chaveIdempotente", UUID.randomUUID().toString());
        assertThat(postResponse(caminho, token, repetida).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(getOk(caminho, token)).hasSize(1);
    }

    @Test
    void cadastraFazendaETalhoesJuntosSemCulturaNemProdutividadeEReabreEmNovaSessao() throws Exception {
        String token = tokenUsuario("fazenda@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token, nomeProjeto("Território", 0));
        String projetoId = projeto.path("id").asText();
        Map<String, Object> comando = Map.of("nome", "Fazenda Horizonte", "produtor", "Maria",
                "areaTotal", "120.000001", "areaProdutiva", "100.000001", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "60"), Map.of("nome", "Sul", "area", "40.000001")),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID().toString());
        String caminho = "/api/trabalho/projetos/" + projetoId + "/fazendas";
        JsonNode fazenda = postOk(caminho, token, comando);
        assertThat(postOk(caminho, token, comando)).isEqualTo(fazenda);
        assertThat(fazenda.path("talhoes")).hasSize(2);
        assertThat(fazenda.path("produtor").asText()).isEqualTo("Maria");
        assertThat(fazenda.has("produtividadeTonHa")).isFalse();
        assertThat(fazenda.path("talhoes").get(0).has("cultura")).isFalse();
        assertThat(fazenda.path("talhoes").get(0).has("arquivado")).isFalse();
        assertThat(postResponse("/api/autenticacao/sair", token, Map.of()).getStatusCode()).isEqualTo(HttpStatus.OK);
        String novaSessao = entrar("fazenda@agricycle.local", "SenhaFinalP03!").path("token").asText();
        JsonNode reaberta = getOk("/api/trabalho/fazendas/" + fazenda.path("id").asText(), novaSessao);
        assertThat(reaberta).isEqualTo(fazenda);
        assertThat(getOk(caminho, novaSessao)).hasSize(1);
        assertThat(getOk("/api/trabalho/projetos/" + projetoId, novaSessao).path("versao").asLong()).isEqualTo(2);
        assertThat(getOk("/api/trabalho/regioes", novaSessao)).anySatisfy(regiao -> {
            assertThat(regiao.path("id").asText()).isEqualTo("UNIDADE_FEDERATIVA:Mato Grosso");
            assertThat(regiao.path("versaoCatalogo").asText()).isNotBlank();
        });
    }

    @Test
    void outroAssistenteNaoAcessaProjetoEAdministradorSoConsulta() throws Exception {
        String token = tokenUsuario("dono@agricycle.local");
        String outro = tokenUsuario("outro@agricycle.local");
        String admin = tokenAdmin();
        JsonNode projeto = postOk("/api/trabalho/projetos", token, nomeProjeto("Meu projeto", 0));
        String caminho = "/api/trabalho/projetos/" + projeto.path("id").asText();
        assertThat(getOk("/api/trabalho/projetos", outro)).isEmpty();
        assertThat(getResponse(caminho, outro).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(putResponse(caminho, outro, nomeProjeto("Invadido", 1)).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getOk(caminho, admin).path("nome").asText()).isEqualTo("Meu projeto");
        assertThat(postResponse("/api/trabalho/projetos", admin, nomeProjeto("Admin", 0)).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(putResponse(caminho, admin, nomeProjeto("Admin", 1)).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postOk("/api/trabalho/projetos", outro, nomeProjeto("Meu projeto", 0)).path("responsavelId"))
                .isNotEqualTo(projeto.path("responsavelId"));
    }

    @Test
    void renomearProjetoPreservaResponsavelERejeitaVersaoAntigaENomeDuplicado() throws Exception {
        String token = tokenUsuario("renomear@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token, nomeProjeto("Cerrado", 0));
        postOk("/api/trabalho/projetos", token, nomeProjeto("Pantanal", 0));
        String caminho = "/api/trabalho/projetos/" + projeto.path("id").asText();
        JsonNode renomeado = putOk(caminho, token, nomeProjeto("Cerrado vivo", 1));
        assertThat(renomeado.path("versao").asLong()).isEqualTo(2);
        assertThat(renomeado.path("responsavelId")).isEqualTo(projeto.path("responsavelId"));
        assertThat(getOk(caminho, token).path("nome").asText()).isEqualTo("Cerrado vivo");
        assertThat(putResponse(caminho, token, nomeProjeto("Outra aba", 1)).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(putResponse(caminho, token, nomeProjeto("  PANTANAL  ", 2)).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(postResponse("/api/trabalho/projetos", token, nomeProjeto("  CERRADO VIVO ", 0)).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(getOk(caminho, token).path("nome").asText()).isEqualTo("Cerrado vivo");
    }

    private Map<String, Object> nomeProjeto(String nome, long versao) {
        return Map.of("nome", nome, "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID().toString());
    }

    @Test
    void repeticaoDoComandoDeCriacaoNaoDuplicaProjetoENaoAceitaOutroConteudo() throws Exception {
        String token = tokenUsuario("idempotencia@agricycle.local");
        String chave = UUID.randomUUID().toString();
        Map<String, Object> comando = Map.of("nome", "Projeto único", "versaoEsperada", 0, "chaveIdempotente", chave);
        JsonNode criado = postOk("/api/trabalho/projetos", token, comando);
        assertThat(postOk("/api/trabalho/projetos", token, comando)).isEqualTo(criado);
        assertThat(getOk("/api/trabalho/projetos", token)).hasSize(1);
        assertThat(postResponse("/api/trabalho/projetos", token, Map.of(
                "nome", "Outro conteúdo", "versaoEsperada", 0, "chaveIdempotente", chave)).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void assistenteCriaProjetoEReencontraDepoisDeNovaSessao() throws Exception {
        String token = tokenUsuario("projeto@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", "  Cerrado vivo  ", "versaoEsperada", 0,
                "chaveIdempotente", UUID.randomUUID().toString()));
        assertThat(projeto.path("nome").asText()).isEqualTo("Cerrado vivo");
        assertThat(projeto.path("versao").asLong()).isEqualTo(1);

        assertThat(postResponse("/api/autenticacao/sair", token, Map.of()).getStatusCode()).isEqualTo(HttpStatus.OK);
        String novaSessao = entrar("projeto@agricycle.local", "SenhaFinalP03!").path("token").asText();
        JsonNode projetos = getOk("/api/trabalho/projetos", novaSessao);
        assertThat(projetos).hasSize(1);
        assertThat(projetos.get(0).path("id")).isEqualTo(projeto.path("id"));
        assertThat(projetos.get(0).path("responsavelId")).isEqualTo(projeto.path("responsavelId"));
    }
}
