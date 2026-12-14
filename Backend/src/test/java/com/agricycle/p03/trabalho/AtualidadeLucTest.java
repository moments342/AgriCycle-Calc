package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AtualidadeLucTest {
    @Test
    void reconheceAssinaturaAnteriorSemReescreverHistorico() {
        var json = new ObjectMapper();
        var atualidade = new AtualidadeResultados(json, null);
        var documento = json.createObjectNode();
        var taxa = documento.withObject("/contextoCarbono/lucBrluc/taxa")
                .put("valor", "1.25").put("unidade", "tCO2/ha/ano").put("escala", 6);
        var contexto = json.createObjectNode();
        var assinatura = atualidade.assinatura("LUC_BRLUC", documento, contexto);
        assinatura.withObject("/entrada/lucBrluc").put("periodoBrluc", "2000-2019")
                .put("produtoAgricola", "Soja").put("geografiaBrluc", "Sorriso");
        var avaliacao = json.createObjectNode();
        avaliacao.set("assinatura", assinatura);
        var original = avaliacao.deepCopy();

        assertThat(atualidade.corresponde(avaliacao, "LUC_BRLUC", documento, contexto)).isTrue();
        taxa.put("valor", "2");
        assertThat(atualidade.corresponde(avaliacao, "LUC_BRLUC", documento, contexto)).isFalse();
        assertThat(avaliacao).isEqualTo(original);
    }
}
