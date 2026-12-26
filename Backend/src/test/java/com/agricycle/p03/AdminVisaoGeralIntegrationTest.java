package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdminVisaoGeralIntegrationTest extends IntegrationTestSupport {
    private static final String PAINEL = "/api/admin/visao-geral";
    private static final String PROJETOS = "/api/trabalho/projetos";
    private static final String FAZENDAS = "/api/trabalho/fazendas/";
    private static final String INVENTARIOS = "/api/trabalho/inventarios/";
    private static final String REVISOES = "/api/trabalho/revisoes/";

    @Autowired JdbcTemplate jdbc;

    @Test
    void somenteAdministradorPodeVerProjetosHomonimosEIdentificarSeusResponsaveis() throws Exception {
        String admin = tokenAdmin();
        var vazio = getOk(PAINEL, admin);
        assertThat(vazio.required("projetos")).isEmpty();
        assertThat(vazio.required("assistentesAtivos").asInt()).isZero();

        String primeiro = tokenUsuario("primeiro@teste.local", "Primeira1!", "Definitiva1!", "Ana");
        String segundo = tokenUsuario("segundo@teste.local", "Primeira2!", "Definitiva2!", "Ana");
        assertThat(getResponse(PAINEL, null).getStatusCode().value()).isEqualTo(403);
        assertThat(getResponse(PAINEL, primeiro).getStatusCode().value()).isEqualTo(403);
        var a = criarProjeto(primeiro);
        var b = criarProjeto(segundo);
        assertThat(getOk(PAINEL, admin).required("assistentesAtivos").asInt()).isEqualTo(2);

        postOk(PROJETOS + "/" + a.path("id").asText() + "/arquivamento", primeiro, arquivar(1));
        putOk("/api/admin/usuarios/" + b.path("responsavelId").asText(), admin,
                Map.of("papel", "USUARIO", "status", "INATIVO"));

        var painel = getOk(PAINEL, admin);
        assertThat(painel.required("assistentesAtivos").asInt()).isOne();
        assertThat(painel.required("projetos")).extracting(p -> p.required("id"))
                .containsExactlyInAnyOrder(a.required("id"), b.required("id"));
        for (var item : painel.path("projetos")) {
            boolean arquivado = item.required("id").equals(a.path("id"));
            JsonNode esperado = arquivado ? a : b;
            assertThat(item.required("id")).isEqualTo(esperado.path("id"));
            assertThat(item.required("nome").asText()).isEqualTo("Safra 2026");
            assertThat(item.required("responsavelId")).isEqualTo(esperado.path("responsavelId"));
            assertThat(item.required("responsavelNome").asText()).isEqualTo("Ana");
            assertThat(item.required("responsavelEmail").asText()).isEqualTo(arquivado ? "primeiro@teste.local" : "segundo@teste.local");
            assertThat(item.required("arquivado").asBoolean()).isEqualTo(arquivado);
            assertThat(item.required("bloqueadoParaEdicao").asBoolean()).isTrue();
            conferirTotais(item, 0, 0, 0, 0, 0);
        }
    }

    @Test
    void contaUmaVezCadaInventarioNaoArquivadoEDistingueRascunhoDeCorrecao() throws Exception {
        String admin = tokenAdmin(), token = tokenUsuario("estados@teste.local");
        String projeto = PROJETOS + "/" + criarProjeto(token).path("id").asText();
        String fazenda = criarFazenda(token, projeto, 1);
        String outra = criarFazenda(token, projeto, 2);
        criarInventario(token, outra, 1);
        var arquivado = criarInventario(token, fazenda, 1);
        var semRevisao = criarInventario(token, fazenda, 2);
        var oficial = criarInventario(token, fazenda, 3);
        criarInventario(token, fazenda, 4);
        conferirTotais(resumo(admin), 2, 5, 0, 0, 5);

        postOk(outra + "/arquivamento", token, arquivar(2));
        postOk(INVENTARIOS + arquivado.path("id").asText() + "/arquivamento", token, arquivar(1));
        postOk(REVISOES + semRevisao.at("/revisao/id").asText() + "/descarte", token,
                Map.of("versaoEsperada", 1, "inventarioVersaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));

        // Prepara uma revisão oficial sem executar motores ambientais neste teste da listagem.
        var origem = UUID.fromString(oficial.at("/revisao/id").asText());
        jdbc.update("update revisoes set estado = 'FINALIZADA', rascunho_do_inventario = null where id = ?", origem);
        jdbc.update("update inventarios set revisao_oficial_id = ?, rascunho_ativo_id = null where rascunho_ativo_id = ?", origem, origem);
        conferirTotais(resumo(admin), 1, 1, 1, 1, 1);

        postOk(INVENTARIOS + oficial.path("id").asText() + "/revisoes", token,
                Map.of("origemRevisaoId", origem, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        conferirTotais(resumo(admin), 1, 2, 0, 1, 2);
    }

    @Test
    void atividadeAcompanhaEdicaoDoCicloMasIgnoraConsultasAdministrativas() throws Exception {
        String admin = tokenAdmin(), token = tokenUsuario("atividade@teste.local");
        String projeto = PROJETOS + "/" + criarProjeto(token).path("id").asText();
        var inventario = criarInventario(token, criarFazenda(token, projeto, 1), 1);
        var ciclo = postOk(REVISOES + inventario.at("/revisao/id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var antes = resumo(admin);
        conferirTotais(antes, 1, 1, 0, 0, 0);
        assertThat(antes.required("bloqueadoParaEdicao").asBoolean()).isFalse();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("nome", "Milho");
        var salvo = putOk(caminho + "/documento", token, Map.of("versaoEsperada", 1, "documento", documento,
                "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(projeto + "/auditoria", token);
        var depois = resumo(admin);
        assertThat(Instant.parse(depois.required("atualizadoEm").asText()))
                .isAfter(Instant.parse(antes.required("atualizadoEm").asText()));
        assertThat(getOk(projeto + "/auditoria", token)).isEqualTo(historico);

        getOk(caminho, admin);
        getOk(projeto + "/auditoria", admin);
        assertThat(resumo(admin)).isEqualTo(depois);
        postOk(caminho + "/descarte", token, Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        conferirTotais(resumo(admin), 1, 1, 0, 0, 1);
    }

    private JsonNode resumo(String admin) throws Exception {
        return getOk(PAINEL, admin).required("projetos").required(0);
    }

    private void conferirTotais(JsonNode item, int fazendas, int emAndamento, int finalizados, int semRevisao, int semCiclos) {
        assertThat(item.required("fazendas").asInt()).isEqualTo(fazendas);
        assertThat(item.required("emAndamento").asInt()).isEqualTo(emAndamento);
        assertThat(item.required("finalizados").asInt()).isEqualTo(finalizados);
        assertThat(item.required("semRevisao").asInt()).isEqualTo(semRevisao);
        assertThat(item.required("semCiclosAtivos").asInt()).isEqualTo(semCiclos);
    }

    private String criarFazenda(String token, String projeto, int versao) throws Exception {
        var fazenda = postOk(projeto + "/fazendas", token, Map.of("nome", "Fazenda " + versao,
                "areaTotal", "10", "areaProdutiva", "8", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()));
        return FAZENDAS + fazenda.path("id").asText();
    }

    private JsonNode criarInventario(String token, String fazenda, int versao) throws Exception {
        return postOk(fazenda + "/inventarios", token, Map.of("nome", "Inventário " + versao, "dataInicial", "2026-01-01",
                "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(),
                "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()));
    }

    private JsonNode criarProjeto(String token) throws Exception {
        return postOk(PROJETOS, token, Map.of("nome", "Safra 2026", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
    }

    private Map<String, Object> arquivar(long versao) {
        return Map.of("arquivado", true, "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
}
