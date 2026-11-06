package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class PacoteIcvTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test void csvPreservaPrecisaoAlemDeDoubleETextoMultilinha() {
        var snapshot = snapshot();
        ((ObjectNode) snapshot.path("contribuicoes").get(0)).put("quantidadeAbsoluta", new BigDecimal("0.12345678901234567890123456789"));
        var pacote = new PacoteIcv(json); var linhas = pacote.linhas(snapshot, "a".repeat(64));
        assertThat(linhas.get(0).get("quantidade_origem")).isEqualTo("0.12345678901234567890123456789");
        assertThat(new String(pacote.gerar(snapshot).snapshot(), StandardCharsets.UTF_8)).contains("0.12345678901234567890123456789");
        var csv = PacoteIcv.csv(List.of("descricao"), List.of(Map.of("descricao", "São João, \"Milho\"\nSafra 2026")));
        assertThat(new String(csv, StandardCharsets.UTF_8)).isEqualTo("descricao\r\n\"São João, \"\"Milho\"\"\nSafra 2026\"\r\n");
    }
    @Test void residuoHistoricoDeclaradoNaoSeTransformaEmEmissaoCalculada() {
        var snapshot = snapshot();
        var fluxo = (ObjectNode) snapshot.path("contribuicoes").get(0);
        fluxo.put("tipo", "RESIDUO_SOLIDO").put("natureza", "DECLARADA").put("codigoFluxo", "RESIDUO_DECLARADO:registro")
                .put("versaoMapeamento", "manual-v1");
        var linha = new PacoteIcv(json).linhas(snapshot, "a".repeat(64)).get(0);
        assertThat(linha.get("fluxo_tipo")).isEqualTo("SAIDA_TECNOSFERA");
        assertThat(linha.get("status_valor")).isEqualTo("DECLARADO");
        assertThat(linha.get("mapeamento_origem")).isEqualTo("manual-v1");
    }
    private ObjectNode snapshot() {
        var s = json.createObjectNode().put("schema", "agricycle.export.snapshot/v1").put("exportacaoId", UUID.randomUUID().toString())
                .put("estado", "FINAL").put("geradoEmUtc", "2026-11-06T04:00:00Z").put("autorId", UUID.randomUUID().toString())
                .put("autorNome", "Fixture sintética").put("escopo", "FAZENDA").put("perfil", "CANONICO");
        s.putArray("modulos").add("RESULTADOS");
        var revisao = s.putObject("revisao").put("id", UUID.randomUUID().toString()).put("inventarioId", UUID.randomUUID().toString())
                .put("numero", 1).put("versao", 1).put("estado", "FINALIZADA"); revisao.putObject("contexto");
        var preparacao = s.putObject("preparacaoEntrega"); preparacao.putArray("qualidades");
        var dados = preparacao.putObject("dados"); dados.putObject("metadados");
        dados.putObject("fluxoReferencia").put("codigo", "MILHO").put("nome", "Milho").put("produto", "Milho").put("unidadeSi", "kg").put("quantidade", "1").put("regraAlocacao", "Integral");
        var ciclo = s.putArray("ciclos").addObject().put("id", UUID.randomUUID().toString()).put("numero", 1).put("versao", 1).put("estado", "CONCLUIDO");
        ciclo.putObject("documento").putObject("producao").put("valor", "2").put("unidade", "t");
        s.putArray("contribuicoes").addObject().put("id", UUID.randomUUID().toString()).put("cicloId", ciclo.path("id").asText())
                .put("codigoFluxo", "NH3_AR").put("versaoSemantica", "1").put("tipo", "EMISSAO").put("substancia", "NH3").put("regiao", "MT")
                .put("compartimento", "AR").put("subcompartimento", "NAO_ESPECIFICADO").put("direcao", "SAIDA").put("quantidadeAbsoluta", 1)
                .put("unidade", "kg").put("baseTemporal", "CICLO").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31")
                .put("areaAtividadeHa", 1).put("producaoRealTon", 2).put("natureza", "CALCULADA").put("papel", "CANONICA").put("mapeamento", "VALIDADO");
        s.putArray("consolidado"); s.putArray("motores"); s.putArray("declaracoes");
        s.putObject("prontidaoGlobal").put("revisaoFinalizada", true).put("ciclosConcluidos", 1).put("preparacaoCompleta", true);
        return s;
    }
}
