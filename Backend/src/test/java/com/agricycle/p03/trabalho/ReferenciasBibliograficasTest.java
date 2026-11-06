package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ReferenciasBibliograficasTest {
    @Test void incluiBibliografiaAplicavelUmaVezSemPromoverMotorNaoAplicavel() {
        var json = new ObjectMapper();
        var motores = json.createArrayNode();
        motores.addObject().put("motor", "AMONIA").put("situacao", "ATUAL").putObject("snapshotAtual");
        motores.addObject().put("motor", "AMONIA").put("situacao", "ATUAL").putObject("snapshotAtual");
        motores.addObject().put("motor", "NO2").put("situacao", "ATUAL").putObject("snapshotAtual");
        motores.addObject().put("motor", "PESTICIDAS_PESTLCI").put("situacao", "NAO_APLICAVEL");
        var original = motores.deepCopy();
        var selecao = ReferenciasBibliograficas.selecionar(motores, json);
        var citacoes = selecao.path("referencias").findValuesAsText("citacao");
        assertThat(citacoes).anyMatch(c -> c.startsWith("AGRAMMON GROUP."))
                .noneMatch(c -> c.contains("PestLCI") || c.contains("OLCA-Pest") || c.contains("Guia Qualidata"));
        assertThat(citacoes.stream().filter(c -> c.contains("Version 3.0.") && c.contains("2015"))).hasSize(1);
        assertThat(motores).isEqualTo(original);
        selecao.put("versao", "modificação local");
        assertThat(ReferenciasBibliograficas.selecionar(motores, json).path("versao").asText()).isEqualTo("agricycle.bibliografia/v1");
    }
}
