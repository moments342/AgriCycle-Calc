package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrato público HTTP, persistência H2 e oráculos literais da taxa externa anual. */
class Issue60LucIntegrationTest extends IntegrationTestSupport {
    record Caso(String token, String revisao, String caminho, ObjectNode documento) { }

    @Test
    void taxaPositivaSemCitacaoSalvaDiagnosticaECalculaSemRateioSemestral() throws Exception {
        var caso = preparar();
        var salvo = salvar(caso);
        var consulta = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "LUC_BRLUC");
        assertThat(consulta.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(consulta.path("requisitos")).noneMatch(r -> r.path("codigo").asText().equals("FONTE_LUC"));
        assertThat(salvo.at("/documento/contextoCarbono/lucBrluc/fonteLuc").isMissingNode()).isTrue();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        concluir(caso);
        var snapshot = resultadoDoMotor(getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots"), "LUC_BRLUC");
        assertThat(snapshot.at("/resultado/co2LucKgTalhaoAno").decimalValue()).isEqualByComparingTo("2500");
        assertThat(snapshot.at("/resultado/porToneladaKgCo2").decimalValue()).isEqualByComparingTo("416.666667");
        assertThat(snapshot.at("/resultado/fonteLuc").isNull()).isTrue();
        assertThat(snapshot.at("/adaptacao/rateioTemporal").asBoolean()).isFalse();
    }

    @Test
    void citacaoDescritivaEGrafiaNumericaEquivalenteMantemAtualidadeMasTaxaEfetivaInvalida() throws Exception {
        var caso = preparar();
        caso.documento().withObject("/contextoCarbono/lucBrluc").put("fonteLuc", "Fonte histórica");
        salvar(caso); concluir(caso);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var luc = caso.documento().withObject("/contextoCarbono/lucBrluc");
        luc.put("fonteLuc", "Descrição revisada").withObject("taxa").put("valor", "1.250000");
        caso.documento().withObject("area").put("valor", "2.000000");
        caso.documento().withObject("producao").put("valor", "6.000000");
        salvar(caso);
        assertThat(consultaLuc(caso).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/area/valor").asText()).isEqualTo("2.000000");
        luc.withObject("taxa").put("valor", "2"); salvar(caso);
        assertThat(consultaLuc(caso).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }
    @Test
    void producaoMinimaRealNaoArredondaProdutividadeAntesDaNormalizacaoSemCitacao() throws Exception {
        var caso = preparar();
        caso.documento().set("area", objectMapper.valueToTree(medida("3", "ha")));
        caso.documento().set("producao", objectMapper.valueToTree(medida("0.000001", "t")));
        salvar(caso); concluir(caso);
        var snapshot = resultadoDoMotor(getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots"), "LUC_BRLUC");
        assertThat(snapshot.at("/resultado/co2LucKgTalhaoAno").decimalValue()).isEqualByComparingTo("3750");
        assertThat(snapshot.at("/resultado/porToneladaKgCo2").decimalValue()).isEqualByComparingTo("3750000000");
    }

    @Test
    void migracaoNoSchemaAtualPreservaTaxaIncompletaFontesEControlesSemExecutar() throws Exception {
        var caso = preparar();
        var luc = caso.documento().withObject("/contextoCarbono/lucBrluc");
        luc.put("fonteLuc", "Referência histórica incompleta").withObject("taxa").put("valor", "");
        var a = caso.documento().putObject("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        var controle = a.putObject("personalizacaoProducao").put("ativo", false);
        controle.putArray("campos").add("fracaoMateriaSecaManual");
        controle.putArray("camposConvertidos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        var salvo = salvar(caso);
        var comando = Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        assertThat(migrado.at("/documento/contextoCarbono/lucBrluc")).isEqualTo(luc);
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao")).isEqualTo(controle);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(consultaLuc(caso).path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void copiaCorretivaPreservaTaxaEFontesSemReescreverOficialNemCopiarResultados() throws Exception {
        var caso = preparar(); completarParaFinalizacao(caso.documento());
        caso.documento().withObject("/contextoCarbono/lucBrluc").put("fonteLuc", "Registro histórico LUC");
        salvar(caso); concluir(caso);
        String revisaoPath = "/api/trabalho/revisoes/" + caso.revisao();
        var pronta = getOk(revisaoPath + "/prontidao", caso.token());
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(revisaoPath + "/finalizacao", caso.token(), Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var revisao = getOk(revisaoPath, caso.token());
        String inventarioPath = "/api/trabalho/inventarios/" + revisao.path("inventarioId").asText();
        var inventario = getOk(inventarioPath, caso.token());
        var copia = postOk(inventarioPath + "/revisoes", caso.token(), Map.of("origemRevisaoId", caso.revisao(), "versaoEsperada", inventario.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", caso.token()).path("ciclos").get(0);
        assertThat(copiado.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(copiado.at("/documento/contextoCarbono/lucBrluc")).isEqualTo(caso.documento().at("/contextoCarbono/lucBrluc"));
        assertThat(copiado.at("/documento/contextoAmbiental/personalizacaoProducao")).isEqualTo(caso.documento().at("/contextoAmbiental/personalizacaoProducao"));
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(getOk(revisaoPath + "/resultado-finalizado", caso.token())).isEqualTo(oficial);
        assertThat(getOk(caso.caminho(), tokenAdmin()).path("documento")).isEqualTo(getOk(caso.caminho(), caso.token()).path("documento"));
        assertThat(postResponse(caso.caminho() + "/migracao", tokenAdmin(), Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(403);
    }

    private void completarParaFinalizacao(ObjectNode doc) {
        var a = doc.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        a.putObject("origens").put("tipoSoloOrganico", "Fixture agrícola");
        var controle = a.putObject("personalizacaoProducao").put("ativo", false);
        controle.putArray("campos").add("fracaoMateriaSecaManual"); controle.putArray("camposConvertidos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"}, new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"}, new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"}, new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) a.set(dado[0], objectMapper.valueToTree(medida(dado[1], dado[2])));
        var queima = doc.putObject("queima").put("modo", "CONSOLIDADA"); queima.putArray("recortes"); queima.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Fixture agrícola");
        var etapa = doc.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZANTE_MINERAL").put("produto", "Urea").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha"))); entrada.putObject("mineral").put("grupo", "UREA");
        var analise = entrada.putObject("metais").putObject("teores").put("unidade", "mg/kg produto").putObject("valores");
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) analise.put(metal, "1");
        var metais = doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true);
        var teores = metais.putObject("teoresColheita").put("unidade", "mg/kg MS").putObject("valores");
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) teores.put(metal, "0");
    }

    @Test
    void motorCompartilhadoSemCitacaoNaoLiberaLucAvulsoEmCalculosAnteriores() throws Exception {
        String token = tokenUsuario("luc-anterior60@agricycle.local");
        var fazenda = criarFazenda(token, "Legado", new java.math.BigDecimal("10"), new java.math.BigDecimal("10"), new java.math.BigDecimal("3"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Área", new java.math.BigDecimal("2"), primeiraCultura(token).path("id").asText());
        String id = criarCadastro(token, talhao.path("id").asText(), java.time.LocalDate.of(2026, 1, 1)).path("id").asText();
        postOk("/api/emissoes/cadastros/" + id + "/calcular-luc-brluc", token, Map.of("emissaoLucTco2HaAno", "1.25", "periodoBrluc", "2000-2020", "produtoAgricola", "Milho", "geografiaBrluc", "Mato Grosso"));
        String caminho = "/api/trabalho/calculos-anteriores/" + id;
        var antes = getOk(caminho, token);
        assertThat(antes.at("/registro/podeExecutar").asBoolean()).isFalse();
        var comando = Map.of("tipoEsperado", "LUC_BRLUC", "aplicacoesConferidas", true, "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID(), "motivo", "Conferência", "entrada", Map.of("emissaoLucTco2HaAno", 1.25), "contexto", Map.of("areaHa", 2, "producaoTon", 6, "cultura", "Milho", "dataInicial", "2026-01-01", "dataFinal", "2026-06-30", "fonte", "Contexto histórico"));
        assertThat(postResponse(caminho + "/execucoes", token, comando).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caminho, token)).isEqualTo(antes);
    }

    private JsonNode consultaLuc(Caso caso) throws Exception {
        return resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "LUC_BRLUC");
    }

    private Caso preparar() throws Exception {
        String token = tokenUsuario("luc60-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "LUC sem citação", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda LUC", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(),
                        "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "LUC anual", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES",
                        "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("nome", "Seis meses").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", objectMapper.valueToTree(medida("2", "ha")));
        doc.set("producao", objectMapper.valueToTree(medida("6", "t")));
        var luc = doc.putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("1.25", "tCO2/ha/ano")));
        luc.put("periodoBrluc", "2000-2020").put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso");
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private JsonNode salvar(Caso caso) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        var resposta = putResponse(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(), "versaoEsperada", atual.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(resposta.getStatusCode().value()).as(resposta.getBody()).isEqualTo(200);
        return body(resposta);
    }
    private JsonNode concluir(Caso caso) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisao(), caso.token());
        return postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
}
