package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Seams HTTP autorizadas, H2 descartável e oráculos literais das ADRs 0028/0029. */
class Issue63PestLciResiduosIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate fixtureJdbc;
    record Caso(String token, String revisao, String caminho, ObjectNode documento) { }

    @Test
    void citacaoDoseEVetorNaoSelecionadoNaoInvalidamMasValorSelecionadoInvalida() throws Exception {
        var c = preparar(); salvar(c); concluir(c);
        var historico = getOk(c.caminho + "/resultados", c.token);
        var snapshot = resultadoDoMotor(historico.get(0).path("snapshots"), "PESTICIDAS_PESTLCI");
        assertThat(snapshot.at("/resultado/aplicacoes/0/ar/quantidadeKg").decimalValue()).isEqualByComparingTo("0.1");
        var atual = getOk(c.caminho, c.token);
        postOk(c.caminho + "/reabertura", c.token, Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var entrada = c.documento.withObject("/etapas/0/entradas/0");
        var registro = entrada.withObject("/pestLci/0");
        registro.put("fonte", "Citação revisada");
        entrada.withObject("quantidade").put("valor", "999");
        registro.withObject("secundaria").set("AIR", medida("9", "kg/ha"));
        registro.withObject("inicial").set("LEAF_SURFACE", medida("0.3", "kg/ha"));
        salvar(c);
        assertThat(consulta(c).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(c.caminho + "/resultados", c.token)).isEqualTo(historico);
        registro.withObject("/inicial/AIR").put("valor", "0.1"); salvar(c);
        assertThat(consulta(c).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(getOk(c.caminho + "/resultados", c.token)).isEqualTo(historico);
    }

    @Test
    void assinaturaAnteriorPreservaHistoricoEContinuaAtualComCitacaoEDoseAlteradas() throws Exception {
        var c = preparar(); salvar(c); var conclusao = concluir(c);
        var historico = getOk(c.caminho + "/resultados", c.token);
        ObjectNode avaliacao = resultadoDoMotor(historico.get(0).path("avaliacoes"), "PESTICIDAS_PESTLCI").deepCopy();
        // Fixture do formato anterior, não mais produzido pela API. Todas as asserções usam HTTP.
        var entradaAntiga = avaliacao.withObject("/assinatura/entrada/etapas/0/entradas/0");
        var entrada = c.documento.at("/etapas/0/entradas/0");
        for (String campo : List.of("produto", "quantidade", "pestLci")) entradaAntiga.set(campo, entrada.path(campo).deepCopy());
        fixtureJdbc.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = ?", avaliacao.toString(), UUID.fromString(conclusao.at("/lote/id").asText()), "PESTICIDAS_PESTLCI");
        var legado = getOk(c.caminho + "/resultados", c.token);
        var atual = getOk(c.caminho, c.token);
        postOk(c.caminho + "/reabertura", c.token, Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        c.documento.withObject("/etapas/0/entradas/0/pestLci/0").put("fonte", "Texto descritivo revisado");
        c.documento.withObject("/etapas/0/entradas/0/quantidade").put("valor", "100"); salvar(c);
        assertThat(consulta(c).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(c.caminho + "/resultados", c.token)).isEqualTo(legado);
        c.documento.withObject("/etapas/0/entradas/0/pestLci/0").put("cas", "Identidade alterada"); salvar(c);
        assertThat(consulta(c).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
    }

    private JsonNode consulta(Caso c) throws Exception { return resultadoDoMotor(getOk(c.caminho + "/requisitos-calculo", c.token).path("calculos"), "PESTICIDAS_PESTLCI"); }
    @Test
    void assinaturaAnteriorSemVetoresPreservaNaoOcorrenciaSemInventarZero() throws Exception {
        var c = preparar();
        var entrada = c.documento.withObject("/etapas/0/entradas/0"); entrada.put("declaracao", "NAO_OCORREU").remove("pestLci");
        salvar(c); var conclusao = concluir(c);
        var historico = getOk(c.caminho + "/resultados", c.token);
        ObjectNode avaliacao = resultadoDoMotor(historico.get(0).path("avaliacoes"), "PESTICIDAS_PESTLCI").deepCopy();
        avaliacao.withObject("/assinatura/entrada/etapas/0/entradas/0").remove("pestLci");
        fixtureJdbc.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = ?", avaliacao.toString(), UUID.fromString(conclusao.at("/lote/id").asText()), "PESTICIDAS_PESTLCI");
        var legado = getOk(c.caminho + "/resultados", c.token);
        assertThat(consulta(c).path("situacaoResultado").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(legado.get(0).path("snapshots")).noneMatch(s -> s.path("motor").asText().equals("PESTICIDAS_PESTLCI"));
        assertThat(getOk(c.caminho + "/resultados", c.token)).isEqualTo(legado);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"negativo", "unidade", "identidade"})
    void clienteSchema11ContinuaSujeitoAsGuardasDeValorUnidadeEIdentidade(String caso) throws Exception {
        var c = preparar(); salvar(c);
        var antes = getOk(c.caminho, c.token);
        var registro = c.documento.withObject("/etapas/0/entradas/0/pestLci/0");
        if (caso.equals("negativo")) registro.withObject("/inicial/AIR").put("valor", "-1");
        if (caso.equals("unidade")) registro.withObject("/inicial/AIR").put("unidade", "kg");
        if (caso.equals("identidade")) ((com.fasterxml.jackson.databind.node.ArrayNode) c.documento.at("/etapas/0/entradas/0/pestLci")).add(registro.deepCopy());
        assertThat(putResponse(c.caminho + "/documento", c.token, Map.of("documento", c.documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", antes.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(c.caminho, c.token)).isEqualTo(antes);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {10, 11})
    void migracaoPreservaIdentidadesFontesVetoresEReferenciasSemNovoControle(int schema) throws Exception {
        var c = preparar(); c.documento.put("schemaVersao", schema);
        var residuos = c.documento.putArray("residuosSolidos");
        for (String natureza : List.of("APLICADO_AO_SOLO", "GERADO_PARA_DESTINO")) {
            var r = residuos.addObject().put("id", UUID.randomUUID().toString()).put("tipoResiduo", "Outro")
                    .put("natureza", natureza).put("versaoReferencia", "workbook-residuos-manual-v1").put("destino", "Solo").put("observacao", "Texto preservado");
            r.set("quantidade", medida("12.5", "kg/ha"));
        }
        var pest = c.documento.at("/etapas/0/entradas/0/pestLci").deepCopy();
        var salvo = salvar(c);
        var comando = Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(c.caminho + "/migracao", c.token, comando);
        assertThat(migrado.at("/documento/schemaVersao").asInt()).isEqualTo(11);
        assertThat(migrado.at("/documento/etapas/0/entradas/0/pestLci")).isEqualTo(pest);
        assertThat(migrado.at("/documento/residuosSolidos")).isEqualTo(residuos);
        assertThat(migrado.at("/documento/etapas/0/entradas/0/personalizacaoPestLci").isMissingNode()).isTrue();
        assertThat(postOk(c.caminho + "/migracao", c.token, comando)).isEqualTo(migrado);
        assertThat(postOk(c.caminho + "/migracao", c.token, Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(consulta(c).path("requisitos")).noneMatch(r -> r.path("codigo").asText().equals("PEST_FONTE"));
        assertThat(getOk(c.caminho + "/resultados", c.token)).isEmpty();
        assertThat(postResponse(c.caminho + "/migracao", tokenAdmin(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(403);
    }

    private JsonNode salvar(Caso c) throws Exception {
        return putOk(c.caminho + "/documento", c.token, Map.of("documento", c.documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", getOk(c.caminho, c.token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
    }
    @Test
    void copiaCorretivaPreservaVetoresFontesEIdentidadesSemReescreverOficial() throws Exception {
        var c = preparar(); completar(c.documento);
        var residuos = c.documento.putArray("residuosSolidos");
        for (String natureza : List.of("APLICADO_AO_SOLO", "GERADO_PARA_DESTINO")) {
            var r = residuos.addObject().put("id", UUID.randomUUID().toString()).put("tipoResiduo", "Nome repetido").put("natureza", natureza)
                    .put("versaoReferencia", "workbook-residuos-manual-v1").put("destino", "Solo").put("observacao", "Registro de campo");
            r.set("quantidade", medida("12.5", "kg/ha"));
        }
        salvar(c); concluir(c);
        String revisaoPath = "/api/trabalho/revisoes/" + c.revisao;
        var pronta = getOk(revisaoPath + "/prontidao", c.token);
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(revisaoPath + "/finalizacao", c.token, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(c.caminho + "/resultados", c.token);
        var revisao = getOk(revisaoPath, c.token);
        String invPath = "/api/trabalho/inventarios/" + revisao.path("inventarioId").asText();
        var inv = getOk(invPath, c.token);
        var copia = postOk(invPath + "/revisoes", c.token, Map.of("origemRevisaoId", c.revisao, "versaoEsperada", inv.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", c.token).path("ciclos").get(0);
        assertThat(copiado.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(copiado.at("/documento/etapas/0/entradas/0/pestLci")).isEqualTo(c.documento.at("/etapas/0/entradas/0/pestLci"));
        assertThat(copiado.at("/documento/residuosSolidos")).isEqualTo(residuos);
        assertThat(copia.at("/revisao/contexto/referenciaResiduos")).isEqualTo(revisao.at("/contexto/referenciaResiduos"));
        assertThat(copia.at("/revisao/contexto/fatoresRegionais")).isEqualTo(revisao.at("/contexto/fatoresRegionais"));
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", c.token)).isEmpty();
        assertThat(getOk(c.caminho + "/resultados", c.token)).isEqualTo(historico);
        assertThat(getOk(revisaoPath + "/resultado-finalizado", c.token)).isEqualTo(oficial);
    }
    private void completar(ObjectNode doc) {
        doc.put("culturaCodigo", "maize").put("dataFinal", "2026-12-31");
        var a = doc.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        for (String[] v : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"}, new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"}, new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"}, new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) a.set(v[0], medida(v[1], v[2]));
        var q = doc.putObject("queima").put("modo", "CONSOLIDADA"); q.putArray("recortes"); q.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU");
        var luc = doc.putObject("contextoCarbono").putObject("lucBrluc").put("periodoBrluc", "2026").put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso"); luc.set("taxa", medida("0", "tCO2/ha/ano"));
        var er = doc.putObject("erosao").put("modo", "CONSOLIDADA"); er.putArray("recortes"); er.putObject("consolidada").set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        var metais = doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).putObject("teoresColheita").put("unidade", "mg/kg MS").putObject("valores");
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) metais.put(metal, "0");
        var e = ((com.fasterxml.jackson.databind.node.ArrayNode) doc.path("etapas")).addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        e.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = e.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO"); entrada.set("quantidade", medida("100", "kg/ha")); entrada.putObject("mineral").put("grupo", "UREA");
        var teores = entrada.putObject("metais").putObject("teores").put("unidade", "mg/kg produto").putObject("valores"); for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) teores.put(metal, "1");
    }
    private JsonNode concluir(Caso c) throws Exception {
        var ciclo = getOk(c.caminho, c.token);
        var revisao = getOk("/api/trabalho/revisoes/" + c.revisao, c.token);
        return postOk(c.caminho + "/conclusao", c.token, Map.of("versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
    }
    private Caso preparar() throws Exception {
        String token = tokenUsuario("pest63-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Pest63", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Pest63", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inv = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of("nome", "Pest63", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("schemaVersao", 11).put("nome", "Pest63").put("culturaCodigo", inv.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText()).put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        var etapa = doc.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "DEFENSIVOS").put("nome", "Aplicação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "DEFENSIVO").put("produto", "").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("", "kg/ha"));
        var r = entrada.putArray("pestLci").addObject().put("id", UUID.randomUUID().toString()).put("substancia", "Glifosato").put("cas", "1071-83-6").put("fonte", "Fonte histórica").put("versao", "Consensus 1.0");
        var inicial = r.putObject("inicial");
        inicial.set("AIR", medida("0.05", "kg/ha")); inicial.set("FIELD_SOIL_SURFACE", medida("0.944", "kg/ha")); inicial.set("OFF_FIELD_SURFACE", medida("0.00562", "kg/ha")); r.putObject("secundaria");
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
}
