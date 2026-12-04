package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class AlteracoesClientesIntegrationTest extends IntegrationTestSupport {
    private JsonNode fazenda(String token) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Pedidos do cliente", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Original", "areaTotal", "100", "areaProdutiva", "80", "municipioId", "5003702",
                        "talhoes", List.of(Map.of("nome", "Norte", "area", "30")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    @Test
    void editaCadastroEAdicionaTalhaoSemReescreverInventario() throws Exception {
        String token = tokenUsuario("edicao-cliente@agricycle.local");
        var fazenda = fazenda(token);
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        var inventario = postOk(caminho + "/inventarios", token, Map.of("nome", "Antes da edição", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "COM_TALHOES", "talhaoIds", List.of(fazenda.at("/talhoes/0/id").asText()), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        long versao = getOk(caminho, token).path("versao").asLong();
        var comando = Map.of("nome", "Atualizada", "produtor", "Maria", "areaTotal", "120", "areaProdutiva", "90", "municipioId", "5103403", "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
        var editada = putOk(caminho, token, comando);
        assertThat(putOk(caminho, token, comando)).isEqualTo(editada);
        assertThat(editada.path("nome").asText()).isEqualTo("Atualizada");
        assertThat(editada.at("/municipio/uf").asText()).isEqualTo("MT");
        var novo = Map.of("nome", "Sul", "area", "20.000001", "versaoEsperada", editada.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var comTalhao = postOk(caminho + "/talhoes", token, novo);
        assertThat(postOk(caminho + "/talhoes", token, novo)).isEqualTo(comTalhao);
        assertThat(comTalhao.path("talhoes")).hasSize(2);
        assertThat(getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token).path("revisao")).isEqualTo(inventario.path("revisao"));
        var obsoleto = new HashMap<String, Object>(comando); obsoleto.put("chaveIdempotente", UUID.randomUUID());
        assertThat(putResponse(caminho, token, obsoleto).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        var invalido = new HashMap<String, Object>(comando); invalido.put("versaoEsperada", comTalhao.path("versao").asLong()); invalido.put("areaProdutiva", "10"); invalido.put("chaveIdempotente", UUID.randomUUID());
        assertThat(putResponse(caminho, token, invalido).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getOk(caminho, token)).isEqualTo(comTalhao);
    }

    @Test
    void administradorEOutroResponsavelNaoEditamNemAdicionamTalhoes() throws Exception {
        String token = tokenUsuario("dono-cadastro@agricycle.local");
        var fazenda = fazenda(token);
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        String outro = tokenUsuario("outro-cadastro@agricycle.local");
        for (String proibido : List.of(tokenAdmin(), outro)) {
            assertThat(putResponse(caminho, proibido, Map.of("nome", "Indevida", "areaTotal", "100", "areaProdutiva", "80", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().is4xxClientError()).isTrue();
            assertThat(postResponse(caminho + "/talhoes", proibido, Map.of("nome", "Indevido", "area", "1", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().is4xxClientError()).isTrue();
        }
        assertThat(getOk(caminho, token)).isEqualTo(fazenda);
    }

    @Test
    void climaSempreQuenteMesmoQuandoClienteEnviaOutraOpcaoOuOmite() throws Exception {
        String token = tokenUsuario("clima-fixo@agricycle.local");
        var fazenda = fazenda(token);
        String caminho = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        for (String clima : List.of("COOL", "TEMPERATE", "WARM", "")) {
            var comando = new HashMap<String, Object>(Map.of("nome", "Clima " + clima, "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                    "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "versaoEsperada", getOk(caminho, token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
            if (!clima.isEmpty()) comando.put("condicaoClimatica", clima);
            var inv = postOk(caminho + "/inventarios", token, comando);
            assertThat(inv.at("/revisao/contexto/condicaoClimatica").asText()).isEqualTo("WARM");
            assertThat(inv.at("/revisao/contexto/origemClima").asText()).isEqualTo("PADRAO_QUENTE");
            var comparacao = getOk("/api/trabalho/revisoes/" + inv.at("/revisao/id").asText() + "/atualizacoes-contexto?condicaoClimatica=COOL", token);
            assertThat(comparacao.at("/proposto/condicaoClimatica").asText()).isEqualTo("WARM");
        }
    }

    @Test
    void execucoesAvulsasTambemFixamQuenteEPreservamOriginal() throws Exception {
        String token = tokenUsuario("clima-avulso@agricycle.local");
        var f = criarFazenda(token, "Avulsa", new java.math.BigDecimal("10"), new java.math.BigDecimal("10"), new java.math.BigDecimal("3"));
        var t = criarTalhao(token, f.path("id").asText(), "Área", new java.math.BigDecimal("10"), primeiraCultura(token).path("id").asText());
        String id = criarCadastro(token, t.path("id").asText(), java.time.LocalDate.of(2026, 1, 1)).path("id").asText();
        var entrada = Map.of("contexto", Map.of("condicaoClimatica", "COOL", "phSolo", "7.1"),
                "fertilizantesMinerais", List.of(Map.of("fertilizante", "Urea", "grupoCalculo", "UREA", "quantidade", "100", "unidade", "KG_HA")),
                "manures", List.of(), "vinhacas", List.of());
        var calculo = postOk("/api/emissoes/cadastros/" + id + "/calcular-amonia", token, entrada);
        assertThat(calculo.at("/entradaAmonia/contexto/condicaoClimatica").asText()).isEqualTo("WARM");
        String path = "/api/trabalho/calculos-anteriores/" + id;
        var antes = getOk(path, token);
        var depois = postOk(path + "/execucoes", token, Map.of("tipoEsperado", "AMONIA_BR", "versaoEsperada", 0, "chaveIdempotente", "clima-fixo",
                "aplicacoesConferidas", true, "motivo", "Conferência", "entrada", entrada,
                "contexto", Map.of("areaHa", 10, "producaoTon", 30, "cultura", "Milho", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31")));
        assertThat(depois.at("/historico/0")).isEqualTo(antes.at("/historico/0"));
        assertThat(depois.at("/historico/1/entrada/contexto/condicaoClimatica").asText()).isEqualTo("WARM");
        assertThat(depois.at("/historico/1/resultado/totalKgNh3Ha")).isEqualTo(antes.at("/historico/0/resultado/totalKgNh3Ha"));
    }
}
