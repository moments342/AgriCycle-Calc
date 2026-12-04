package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MunicipiosIntegrationTest extends IntegrationTestSupport {
    @Test
    void cadastraPorMunicipioDerivaFatoresECongelaHierarquiaSemAlterarClima() throws Exception {
        String token = tokenUsuario("municipio@agricycle.local");
        var municipios = getOk("/api/trabalho/municipios", token);
        assertThat(municipios).hasSize(5571);
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Municípios", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        String caminho = "/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas";
        var entrada = Map.<String, Object>of("nome", "Dourados", "areaTotal", "100", "areaProdutiva", "80", "municipioId", "5003702",
                "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        var fazenda = postOk(caminho, token, entrada);
        assertThat(postOk(caminho, token, entrada)).isEqualTo(fazenda);
        assertThat(fazenda.at("/municipio/id").asText()).isEqualTo("5003702");
        assertThat(fazenda.at("/municipio/uf").asText()).isEqualTo("MS");
        assertThat(fazenda.at("/regiao/id").asText()).isEqualTo("MESORREGIAO:SUDOESTE DE MATO GROSSO DO SUL");
        String detalhe = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        assertThat(getOk(detalhe, token)).isEqualTo(fazenda);
        var contexto = getOk(detalhe + "/contexto", token);
        assertThat(contexto.at("/fazenda/municipio")).isEqualTo(fazenda.path("municipio"));
        assertThat(contexto.path("fatoresRegionais")).isNotEmpty();
        assertThat(contexto.path("condicaoClimatica").asText()).isEqualTo("WARM");
        var inventario = postOk(detalhe + "/inventarios", token, Map.of("nome", "Avaliação municipal", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        assertThat(inventario.at("/revisao/contexto/fazenda/municipio")).isEqualTo(fazenda.path("municipio"));
        assertThat(inventario.at("/revisao/contexto/fatoresRegionais")).isEqualTo(contexto.path("fatoresRegionais"));
    }

    @Test
    void rejeitaMunicipioInvalidoOuRegiaoConflitanteSemPersistenciaParcial() throws Exception {
        String token = tokenUsuario("municipio-invalido@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Validação", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        String caminho = "/api/trabalho/projetos/" + projeto.path("id").asText();
        var entrada = Map.<String, Object>of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "municipioId", "5003702",
                "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        for (var invalido : List.of("0000000", "Dourados", "", "50037020")) {
            var comando = new HashMap<>(entrada); comando.put("municipioId", invalido);
            assertThat(postResponse(caminho + "/fazendas", token, comando).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        var conflito = new HashMap<>(entrada); conflito.put("regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso");
        assertThat(postResponse(caminho + "/fazendas", token, conflito).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var ausente = new HashMap<>(entrada); ausente.remove("municipioId");
        assertThat(postResponse(caminho + "/fazendas", token, ausente).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getOk(caminho + "/fazendas", token)).isEmpty();
        assertThat(getOk(caminho, token).path("versao").asInt()).isEqualTo(1);
    }
}
