package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class AuditoriaSupervisaoIntegrationTest extends IntegrationTestSupport {
    @Test
    void listagensNaoAuditamDetalhesEAdministradorConsultaSemAssumirTrabalho() throws Exception {
        String dono = tokenUsuario("responsavel-supervisao@agricycle.local");
        String outro = tokenUsuario("isolado-supervisao@agricycle.local");
        String admin = tokenAdmin();
        var projeto = postOk("/api/trabalho/projetos", dono, Map.of("nome", "Supervisão", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        String p = "/api/trabalho/projetos/" + projeto.path("id").asText();
        var fazenda = postOk(p + "/fazendas", dono, Map.of("nome", "Fazenda supervisionada", "areaTotal", "10", "areaProdutiva", "8",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String f = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        var inventario = postOk(f + "/inventarios", dono, Map.of("nome", "Inventário supervisionado", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String i = "/api/trabalho/inventarios/" + inventario.path("id").asText();
        String r = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText();
        var ciclo = postOk(r + "/ciclos", dono, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String c = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var antes = getOk(p + "/auditoria", dono);
        for (String path : List.of("/api/trabalho/projetos", p + "/fazendas", "/api/trabalho/inventarios", f + "/inventarios", i + "/revisoes", r + "/ciclos", i + "/exportacoes"))
            getOk(path, admin);
        assertThat(getOk(p + "/auditoria", dono)).isEqualTo(antes);

        for (String path : List.of(p, f, i, r, c, c + "/resultados", r + "/previa", r + "/preparacao-entrega", r + "/prontidao")) getOk(path, admin);
        var eventos = getOk(p + "/auditoria", dono);
        assertThat(eventos).extracting(e -> e.path("acao").asText()).contains("CONSULTAR_PROJETO", "CONSULTAR_FAZENDA", "CONSULTAR_INVENTARIO",
                "CONSULTAR_REVISAO", "CONSULTAR_CICLO", "CONSULTAR_RESULTADOS_CICLO", "CONSULTAR_PREVIA", "CONSULTAR_PREPARACAO_ENTREGA", "CONSULTAR_PRONTIDAO");
        assertThat(eventos).filteredOn(e -> e.path("acao").asText().startsWith("CONSULTAR_")).allSatisfy(e -> {
            assertThat(e.path("atorNome").asText()).isNotBlank();
            assertThat(e.path("instante").asText()).endsWith("Z");
            assertThat(e.path("versaoAnterior")).isEqualTo(e.path("versaoPosterior"));
        });
        for (String path : List.of(p, f, i, r, c, c + "/resultados", r + "/previa", p + "/auditoria?agruparAutosaves=false"))
            assertThat(getResponse(path, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getOk("/api/trabalho/projetos", outro)).isEmpty();
        assertThat(putResponse(p, admin, Map.of("nome", "Assumido", "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(403);
        assertThat(postResponse(c + "/conclusao", admin, Map.of("versaoEsperada", 1, "revisaoVersaoEsperada", 2, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(403);
        assertThat(getOk(p, dono).path("responsavelId")).isEqualTo(projeto.path("responsavelId"));
    }
}
