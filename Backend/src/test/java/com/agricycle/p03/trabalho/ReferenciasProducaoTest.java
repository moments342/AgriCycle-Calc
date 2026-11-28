package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ReferenciasProducaoTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test void conservaAsProducoesDeCulturasDiferentesSemSomaOuRateio() throws Exception {
        var milho = json.readTree("""
                {"id":"milho","documento":{"culturaCodigo":"maize","nome":"Milho da safra","producao":{"valor":"6","unidade":"t"}}}
                """);
        var soja = json.readTree("""
                {"id":"soja","documento":{"culturaCodigo":"soybean","nome":"Soja da safra","producao":{"valor":"999","unidade":"t"},
                  "producaoTerritorial":{"modo":"DISTRIBUIDA","parcelas":[
                    {"declaracao":"INFORMADO","quantidade":{"valor":"1.5","unidade":"t"}},
                    {"declaracao":"INFORMADO","quantidade":{"valor":"500","unidade":"kg"}},
                    {"declaracao":"NAO_INFORMADO","quantidade":{"valor":"999","unidade":"t"}}
                  ]}}}
                """);
        var contexto = json.readTree("""
                {"catalogos":{"culturas":{"dados":[{"codigo":"maize","nome":"Maize"},{"codigo":"soybean","nome":"Soybean"}]}}}
                """);
        var referencias = ReferenciasProducao.gerar(List.of(milho, soja), contexto, json);
        assertThat(referencias).hasSize(2);
        assertThat(referencias.get(0).path("cicloId").asText()).isEqualTo("milho");
        assertThat(referencias.get(0).path("produto").asText()).isEqualTo("Milho");
        assertThat(referencias.get(0).path("quantidade").asText()).isEqualTo("6000");
        assertThat(referencias.get(1).path("cicloId").asText()).isEqualTo("soja");
        assertThat(referencias.get(1).path("produto").asText()).isEqualTo("Soja");
        assertThat(referencias.get(1).path("quantidade").asText()).isEqualTo("2000");
        assertThat(referencias).allMatch(r -> "kg".equals(r.path("unidadeSi").asText()));
    }

    @Test void rejeitaProducaoAusenteOuSemConversaoParaMassa() throws Exception {
        var ciclo = json.readTree("""
                {"id":"milho","documento":{"culturaCodigo":"maize","producao":{"valor":"6","unidade":"litro"}}}
                """);
        assertThatThrownBy(() -> ReferenciasProducao.gerar(List.of(ciclo), json.createObjectNode(), json))
                .isInstanceOf(ApiException.class).hasMessageContaining("produção em massa");
    }
}
