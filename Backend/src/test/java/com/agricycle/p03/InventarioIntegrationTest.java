package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;

class InventarioIntegrationTest extends IntegrationTestSupport {
    @Autowired JdbcTemplate dadosDeTeste;

    @Test
    void isolamentoSomenteLeituraVersaoEAuditoriaProtegemTodosOsAcessos() throws Exception {
        String token = tokenUsuario("dono-inventario@agricycle.local");
        String outro = tokenUsuario("outro-inventario@agricycle.local");
        String admin = tokenAdmin();
        JsonNode fazenda = fazenda(token, "Protegida");
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        assertThat(postResponse(caminho + "/inventarios", outro, novoInventario("Inválido", 1)).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(caminho + "/inventarios", admin, novoInventario("Inválido", 1)).getStatusCode().value()).isEqualTo(403);
        assertThat(postResponse(caminho + "/inventarios", token, novoInventario("Inválido", 0)).getStatusCode().value()).isEqualTo(409);
        JsonNode inventario = postOk(caminho + "/inventarios", token, novoInventario("Restrito", 1));
        String detalhe = "/api/trabalho/inventarios/" + inventario.path("id").asText();
        assertThat(getResponse(detalhe, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse(caminho + "/contexto", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse(caminho + "/inventarios", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getOk("/api/trabalho/inventarios", outro)).isEmpty();
        assertThat(getOk("/api/trabalho/inventarios", token)).hasSize(1);
        assertThat(getOk(detalhe, admin)).isEqualTo(inventario);
        JsonNode auditoria = getOk("/api/trabalho/projetos/" + fazenda.path("projetoId").asText() + "/auditoria", token);
        assertThat(auditoria).anySatisfy(evento -> assertThat(evento.path("acao").asText()).isEqualTo("CRIAR_INVENTARIO"));
        assertThat(auditoria).anySatisfy(evento -> assertThat(evento.path("acao").asText()).isEqualTo("CONSULTAR_INVENTARIO"));
        dadosDeTeste.update("update fazendas_trabalho set arquivado = true where id = ?", UUID.fromString(fazenda.path("id").asText()));
        assertThat(postResponse(caminho + "/inventarios", token, novoInventario("Bloqueado", 2)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caminho + "/inventarios", token)).hasSize(1);
    }

    @Test
    void validaPreparacaoSemPersistenciaParcialEPermitePeriodosSobrepostosInclusivos() throws Exception {
        String token = tokenUsuario("validar-inventario@agricycle.local");
        JsonNode primeira = fazenda(token, "Primeira");
        JsonNode segunda = fazenda(token, "Segunda");
        String caminho = "/api/trabalho/fazendas/" + primeira.path("id").asText() + "/inventarios";
        String proprio = primeira.path("talhoes").get(0).path("id").asText();
        String alheio = segunda.path("talhoes").get(0).path("id").asText();
        List<Map<String, Object>> invalidos = List.of(Map.of("nome", " "), Map.of("dataFinal", "2025-12-31"),
                Map.of("dataInicial", "2026-02-30"), Map.of("modoTerritorial", "COM_TALHOES"),
                Map.of("talhaoIds", List.of(proprio)), Map.of("modoTerritorial", "COM_TALHOES", "talhaoIds", List.of(alheio)),
                Map.of("modoTerritorial", "COM_TALHOES", "talhaoIds", List.of(proprio, proprio)),
                Map.of("condicaoClimatica", "Tropical Moist"));
        for (var variacao : invalidos) {
            var comando = new HashMap<>(novoInventario("Inválido", 1)); comando.putAll(variacao);
            assertThat(postResponse(caminho, token, comando).getStatusCode().value()).as("%s", variacao).isEqualTo(400);
            assertThat(getOk(caminho, token)).isEmpty();
            assertThat(getOk("/api/trabalho/fazendas/" + primeira.path("id").asText(), token).path("versao").asLong()).isEqualTo(1);
        }
        postOk(caminho, token, novoInventario("Safra", 1));
        var duplicado = novoInventario(" SAFRA ", 2);
        assertThat(postResponse(caminho, token, duplicado).getStatusCode().value()).isEqualTo(409);
        var dia = new HashMap<>(novoInventario("Um dia", 2)); dia.put("dataFinal", "2026-01-01");
        postOk(caminho, token, dia);
        postOk(caminho, token, novoInventario("Sobreposto", 3));
        assertThat(getOk(caminho, token)).hasSize(3);
        postOk("/api/trabalho/fazendas/" + segunda.path("id").asText() + "/inventarios", token, novoInventario("Safra", 1));
    }

    @Test
    void congelaCadastroSelecaoFatoresECatalogosSemInferirClimaDaEcozona() throws Exception {
        String token = tokenUsuario("contexto@agricycle.local");
        JsonNode fazenda = fazenda(token, "Retrato original");
        String fazendaId = fazenda.path("id").asText();
        var comando = new HashMap<>(novoInventario("Contexto", 1));
        comando.put("modoTerritorial", "COM_TALHOES");
        comando.put("talhaoIds", List.of(fazenda.path("talhoes").get(0).path("id").asText()));
        comando.put("condicaoClimatica", "COOL");
        JsonNode conferido = getOk("/api/trabalho/fazendas/" + fazendaId + "/contexto", token);
        assertThat(conferido.path("fatoresRegionais").path("soilPh").asText()).isEqualTo("5.383696842944581");
        JsonNode inventario = postOk("/api/trabalho/fazendas/" + fazendaId + "/inventarios", token, comando);
        JsonNode contexto = inventario.path("revisao").path("contexto");
        assertThat(contexto.path("fazenda").path("nome").asText()).isEqualTo("Retrato original");
        assertThat(contexto.path("talhoes")).hasSize(1);
        assertThat(contexto.path("talhoes").get(0).path("nome").asText()).isEqualTo("Norte");
        assertThat(contexto.path("fatoresRegionais")).isEqualTo(conferido.path("fatoresRegionais"));
        assertThat(contexto.path("condicaoClimatica").asText()).isEqualTo("COOL");
        assertThat(contexto.path("origemClima").asText()).isEqualTo("CONFIRMADO_PELO_ASSISTENTE");
        assertThat(contexto.path("catalogos").path("culturas").path("dados")).isNotEmpty();
        assertThat(contexto.path("catalogos").path("fertilizantes").path("dados")).hasSize(18);
        // Mudança cadastral posterior preparada no banco real; a observação permanece na API pública.
        dadosDeTeste.update("update fazendas_trabalho set nome = 'Nome posterior', regiao_id = 'UNIDADE_FEDERATIVA:Paraná' where id = ?", UUID.fromString(fazendaId));
        dadosDeTeste.update("update talhoes_trabalho set nome = 'Talhão posterior' where fazenda_id = ?", UUID.fromString(fazendaId));
        dadosDeTeste.update("update culturas set nome = 'Catálogo posterior'");
        assertThat(getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token).path("revisao").path("contexto")).isEqualTo(contexto);
        var semClima = novoInventario("Clima pendente", 2);
        JsonNode segundo = postOk("/api/trabalho/fazendas/" + fazendaId + "/inventarios", token, semClima);
        assertThat(segundo.path("revisao").path("contexto").path("condicaoClimatica").isNull()).isTrue();
    }

    @Test
    void criaInventarioEPrimeiroRascunhoAtomicamenteEReabreSemOficial() throws Exception {
        String token = tokenUsuario("inventario@agricycle.local");
        JsonNode fazenda = fazenda(token, "Horizonte");
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios";
        var comando = novoInventario("Safra 2026", 1);
        JsonNode criado = postOk(caminho, token, comando);
        assertThat(criado.path("revisaoOficialId").isNull()).isTrue();
        assertThat(criado.path("rascunhoAtivoId").asText()).isEqualTo(criado.path("revisao").path("id").asText());
        assertThat(criado.path("revisao").path("numero").asInt()).isEqualTo(1);
        assertThat(criado.path("revisao").path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(criado.path("revisao").path("dataInicial").asText()).isEqualTo("2026-01-01");
        assertThat(postOk(caminho, token, comando)).isEqualTo(criado);
        assertThat(getOk(caminho, token)).hasSize(1);
        assertThat(postResponse("/api/autenticacao/sair", token, Map.of()).getStatusCode().value()).isEqualTo(200);
        String novaSessao = entrar("inventario@agricycle.local", "SenhaFinalP03!").path("token").asText();
        assertThat(getOk("/api/trabalho/inventarios/" + criado.path("id").asText(), novaSessao)).isEqualTo(criado);
    }

    private JsonNode fazenda(String token, String nome) throws Exception {
        String projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", nome, "versaoEsperada", 0,
                "chaveIdempotente", UUID.randomUUID())).path("id").asText();
        return postOk("/api/trabalho/projetos/" + projeto + "/fazendas", token, Map.of("nome", nome,
                "areaTotal", "120", "areaProdutiva", "100", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "60"), Map.of("nome", "Sul", "area", "40")),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    private Map<String, Object> novoInventario(String nome, long versao) {
        return Map.of("nome", nome, "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "versaoEsperada", versao,
                "chaveIdempotente", UUID.randomUUID());
    }
}
