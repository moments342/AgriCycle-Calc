package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Contratos de captura agrícola pela API pública; sem chamar os motores. */
class ContextoNitrogenioIntegrationTest extends IntegrationTestSupport {
    @Test
    void rejeitaFonteAusenteUnidadeIncorretaELimiteDeArgilaSemCriarInventario() throws Exception {
        String token = tokenUsuario("ambiente-invalido-" + UUID.randomUUID() + "@agricycle.local");
        var fazenda = fazenda(token);
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios";
        for (var valor : List.of(dado("1000", "mm", "Estação"), dado("1000", "mm/ano", ""), dado("-1", "mm/ano", "Estação"))) {
            var comando = preparacao(); comando.put("precipitacao", valor);
            assertThat(postResponse(caminho, token, comando).getStatusCode().value()).isEqualTo(400);
        }
        var comando = preparacao(); comando.put("solo", Map.of("teorArgilaPercentual", dado("101", "%", "Laudo")));
        assertThat(postResponse(caminho, token, comando).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(caminho, token)).isEmpty();
    }

    @Test
    void soloComCarbonoMantemPhRegionalParaAmonia() throws Exception {
        String token = tokenUsuario("solo-parcial-" + UUID.randomUUID() + "@agricycle.local");
        var fazenda = fazenda(token);
        var preparacao = preparacao();
        preparacao.put("solo", Map.of("carbonoOrganicoSolo", dado("30", "t C/ha", "Laudo de carbono 0–30 cm")));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, preparacao);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("nome", "Safra").put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        documento.put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(Map.of("valor", "2", "unidade", "ha", "escala", 6)));
        documento.set("producao", objectMapper.valueToTree(Map.of("valor", "6", "unidade", "t", "escala", 6)));
        documento.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE", "nome", "Adubação",
                "declaracao", "INFORMADO", "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()), "entradas", List.of(Map.of("id", UUID.randomUUID(),
                        "produto", "Urea", "tipo", "FERTILIZANTE_MINERAL", "declaracao", "INFORMADO", "quantidade", Map.of("valor", "100", "unidade", "kg/ha", "escala", 6), "mineral", Map.of("grupo", "UREA"))))));
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(caminho + "/resultados", token).get(0).path("snapshots");
        assertThat(snapshots).anySatisfy(snapshot -> {
            assertThat(snapshot.path("motor").asText()).isEqualTo("AMONIA");
            assertThat(snapshot.path("adaptacao").path("phOrigem").asText()).startsWith("REGIONAL:");
            assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("8.910000");
        });
        // O motor NO2 usa aplicações e NH3, sem exigir contexto de lixiviação no Ciclo.
        // (45 - 8,91 * 14/17) * 0,012 * 46/14 * 2 ha = 2,969946 kg.
        assertThat(snapshots).anySatisfy(snapshot -> {
            assertThat(snapshot.path("motor").asText()).isEqualTo("NO2");
            assertThat(snapshot.path("resultado").path("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("2.969946");
        });
    }

    @Test
    void salvaContextoDoDocumentoCorrenteSemAceitarCamposLivres() throws Exception {
        String token = tokenUsuario("contexto-ciclo-" + UUID.randomUUID() + "@agricycle.local");
        var fazenda = fazenda(token);
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, preparacao());
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10);
        documento.putObject("contextoAmbiental").set("irrigacaoMmAno", objectMapper.valueToTree(Map.of("valor", "0", "unidade", "mm/ano", "escala", 6)));
        documento.withObject("/contextoAmbiental").putObject("origens").put("irrigacaoMmAno", "Sem irrigação nesta safra");
        var comando = Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        var salvo = putOk(caminho + "/documento", token, comando);
        assertThat(putOk(caminho + "/documento", token, comando)).isEqualTo(salvo);
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(documento);
        documento.withObject("/contextoAmbiental/origens").put("campoInventado", "Não é fonte de um dado reconhecido");
        assertThat(putResponse(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(400);
        var eventos = getOk("/api/trabalho/projetos/" + inventario.path("projetoId").asText() + "/auditoria", token);
        assertThat(eventos).anySatisfy(e -> assertThat(e.path("acao").asText()).isEqualTo("SALVAR_CICLO"));
    }

    @Test
    void congelaAmbienteManualComUnidadesFontesEIdempotencia() throws Exception {
        String token = tokenUsuario("ambiente-" + UUID.randomUUID() + "@agricycle.local");
        var fazenda = fazenda(token);
        var comando = preparacao();
        comando.put("precipitacao", dado("1000", "mm/ano", "Estação da fazenda, média anual"));
        comando.put("solo", Map.of("teorArgilaPercentual", dado("30", "%", "Laudo 12"),
                "carbonoOrganicoSolo", dado("30", "t C/ha", "Laudo 12, camada 0–30 cm")));
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios";
        var inventario = postOk(caminho, token, comando);
        assertThat(postOk(caminho, token, comando)).isEqualTo(inventario);
        var contexto = getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token).path("revisao").path("contexto");
        assertThat(contexto.path("precipitacao")).isEqualTo(objectMapper.valueToTree(comando.get("precipitacao")));
        assertThat(contexto.path("solo").path("teorArgilaPercentual").path("valor").asText()).isEqualTo("30");
        assertThat(contexto.path("solo").path("carbonoOrganicoSolo").path("unidade").asText()).isEqualTo("t C/ha");
        assertThat(contexto.path("solo").path("carbonoOrganicoSolo").path("fonte").asText()).contains("0–30 cm");
        assertThat(contexto.path("solo").hasNonNull("ph")).isFalse();
    }

    private JsonNode fazenda(String token) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Ambiente", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                        "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, Object> preparacao() {
        return new HashMap<>(Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, String> dado(String valor, String unidade, String fonte) { return Map.of("valor", valor, "unidade", unidade, "fonte", fonte); }
}
