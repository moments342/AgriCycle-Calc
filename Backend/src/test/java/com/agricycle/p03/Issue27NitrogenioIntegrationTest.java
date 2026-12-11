package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Primeiro incremento público da integração Amônia -> NO2. */
class Issue27NitrogenioIntegrationTest extends IntegrationTestSupport {

    @Test
    void concluiNo2ComAsAplicacoesCompartilhadasEExponeHistoricoEPrevia() throws Exception {
        String token = tokenUsuario("issue27-no2-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "NO2 compartilhado")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        documento.remove("contextoAmbiental");
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Aplicações nitrogenadas").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        var entradas = etapa.putArray("entradas");
        entradas.add(entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        entradas.add(entrada("Vinhaça", "VINHACA", "120", "m3/ha", "vinhaca", Map.of("origemTeorN", "PADRAO_BR")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));

        JsonNode historico = getOk(caminho + "/resultados", token);
        JsonNode no2 = null;
        JsonNode snapshot = null;
        for (JsonNode candidate : historico.get(0).path("snapshots")) {
            if ("NO2".equals(candidate.path("motor").asText())) {
                no2 = candidate.path("motor");
                snapshot = candidate;
                break;
            }
        }
        assertThat(snapshot).isNotNull();
        assertThat(no2.asText()).isEqualTo("NO2");
        assertThat(snapshot.path("resultado").path("nitrogenioAplicadoTotalKgNHa").decimalValue())
                .isEqualByComparingTo("90.600000");
        assertThat(snapshot.path("resultado").path("emissaoNo2KgHa").decimalValue())
                .isEqualByComparingTo("2.743533");
        assertThat(snapshot.path("dependencias")).anySatisfy(dependencia -> assertThat(dependencia.path("motor").asText()).isEqualTo("AMONIA"));
        assertThat(snapshot.path("dependencias").get(0).path("unidade").asText())
                .isEqualTo("kg NH3/ha");
        assertThat(snapshot.path("contextoRevisao").path("precipitacao").path("unidade").asText())
                .isEqualTo("mm/ano");

        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("motores")).anySatisfy(motor -> {
            assertThat(motor.path("motor").asText()).isEqualTo("NO2");
            assertThat(motor.path("snapshotAtual").path("resultado").path("emissaoNo2KgHa").decimalValue())
                    .isEqualByComparingTo("2.743533");
        });
        assertThat(previa.path("contribuicoes")).anySatisfy(contribuicao ->
                assertThat(contribuicao.path("motor").asText()).isEqualTo("NO2"));
    }

    @Test
    void calculaNitrogenioDaTortaDoChorumeEDaCamaDeFrangas() throws Exception {
        String token = tokenUsuario("subitens-cana-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token);
        String revisao = inventario.at("/revisao/id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("nome", "Subitens da cana")
                .put("culturaCodigo", inventario.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entradas = etapa.putArray("entradas");
        entradas.add(entrada("Torta de filtro", "TORTA_FILTRO", "2", "t/ha", "composicaoResiduo",
                Map.of("percentualN", "1.5", "percentualP2o5", "2", "percentualK2o", "0.5")));
        entradas.add(entrada("Chorume bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco",
                Map.of("grupoAnimal", "CATTLE", "tipo", "CATTLE_SLURRY", "percentualN", "2")));
        entradas.add(entrada("Cama de frangas", "FERTILIZANTE_ORGANICO", "200", "kg/ha", "esterco",
                Map.of("grupoAnimal", "POULTRY", "tipo", "PULLET_LITTER", "percentualN", "4", "fatorSazonalPercentual", "100")));
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.at("/documento/etapas/0/entradas/0/composicaoResiduo/percentualP2o5").asText()).isEqualTo("2");
        postOk(caminho + "/conclusao", token, conclusao(2, 3));

        JsonNode snapshots = getOk(caminho + "/resultados", token).get(0).path("snapshots");
        assertThat(snapshots).anySatisfy(snapshot -> {
            assertThat(snapshot.path("motor").asText()).isEqualTo("AMONIA");
            // BR - Calc!I32:I40: 200/1000 × 10 × 0,65 × 0,82 × 17/14.
            assertThat(snapshot.at("/resultado/componentes/manureKgNh3Ha").decimalValue()).isEqualByComparingTo("1.294429");
        });
        assertThat(snapshots).anySatisfy(snapshot -> {
            assertThat(snapshot.path("motor").asText()).isEqualTo("NO2");
            // 2.000 × 1,5% + 1.000 × 2% + 200 × 4%.
            assertThat(snapshot.at("/resultado/nitrogenioAplicadoTotalKgNHa").decimalValue()).isEqualByComparingTo("58");
        });
    }

    @Test
    void bloqueiaNo2QuandoAmmoniaFalhaSemCriarSnapshotOuContribuicaoFicticia() throws Exception {
        String token = tokenUsuario("issue27-no2-bloqueado-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "NO2 bloqueado por Amônia")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        documento.put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Aplicação incompatível").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        etapa.putArray("entradas").add(entrada("Esterco incompatível", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco",
                Map.of("grupoAnimal", "PIGS", "tipo", "CATTLE_SLURRY", "fatorSazonalPercentual", "100")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));

        JsonNode lote = getOk(caminho + "/resultados", token).get(0);
        assertThat(lote.path("snapshots")).filteredOn(s -> "AMONIA".equals(s.path("motor").asText())).hasSize(1);
        assertThat(lote.path("snapshots").get(0).path("motor").asText()).isEqualTo("AMONIA");
        assertThat(lote.path("snapshots")).noneSatisfy(snapshot -> assertThat(snapshot.path("motor").asText()).isEqualTo("NO2"));
        assertThat(lote.path("avaliacoes")).anySatisfy(avaliacao -> {
            assertThat(avaliacao.path("motor").asText()).isEqualTo("NO2");
            assertThat(avaliacao.path("decisao").asText()).isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
            assertThat(avaliacao.path("situacao").asText()).isEqualTo("PENDENTE");
            assertThat(avaliacao.path("motivo").asText()).contains("Amônia");
        });
        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("motores")).anySatisfy(motor -> {
            assertThat(motor.path("motor").asText()).isEqualTo("NO2");
            assertThat(motor.path("situacao").asText()).isEqualTo("PENDENTE");
            assertThat(motor.hasNonNull("snapshotAtual")).isFalse();
        });
        assertThat(previa.path("contribuicoes")).noneMatch(c -> List.of("AMONIA", "NO2").contains(c.path("motor").asText()));
        assertThat(resultadoDoMotor(previa.path("motores"), "FOSFORO_AGUA").path("situacao").asText()).isEqualTo("ATUAL");
    }

    @Test
    void bloqueiaNo2SemNTotalDeEstercoMasPreservaSnapshotDeAmonia() throws Exception {
        String token = tokenUsuario("issue27-no2-esterco-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "NO2 sem N total de esterco")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Esterco sem composição").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        etapa.putArray("entradas").add(entrada("Esterco bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco",
                Map.of("grupoAnimal", "CATTLE", "tipo", "STAPLE_MANURE", "fatorSazonalPercentual", "100")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));

        JsonNode lote = getOk(caminho + "/resultados", token).get(0);
        assertThat(lote.path("snapshots")).filteredOn(s -> "AMONIA".equals(s.path("motor").asText())).hasSize(1);
        assertThat(lote.path("snapshots").get(0).path("motor").asText()).isEqualTo("AMONIA");
        assertThat(lote.path("avaliacoes")).anySatisfy(avaliacao -> {
            assertThat(avaliacao.path("motor").asText()).isEqualTo("NO2");
            assertThat(avaliacao.path("decisao").asText()).isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
            assertThat(avaliacao.path("motivo").asText()).contains("N total");
        });
        assertThat(getOk("/api/trabalho/revisoes/" + revisao + "/previa", token).path("contribuicoes"))
                .noneSatisfy(contribuicao -> assertThat(contribuicao.path("motor").asText()).isEqualTo("NO2"));
    }

    @Test
    void calculaNo2ComNTotalDeEstercoEConservaSuaFonte() throws Exception {
        String token = tokenUsuario("issue27-esterco-fonte-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "NO2 com N total de esterco")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Esterco com composição") .put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        etapa.putArray("entradas").add(entrada("Esterco bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco",
                Map.of("grupoAnimal", "CATTLE", "tipo", "STAPLE_MANURE", "fatorSazonalPercentual", "100",
                        "percentualN", "2", "fonte", "Laudo de composição E477")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));

        JsonNode snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "NO2");
        assertThat(snapshot.path("resultado").path("nitrogenioOrganicoKgNHa").decimalValue())
                .isEqualByComparingTo("20.000000");
        assertThat(snapshot.path("resultado").path("emissaoNo2KgHa").decimalValue())
                .isEqualByComparingTo("0.766365");
        assertThat(snapshot.path("resultado").path("emissaoNo2KgTalhao").decimalValue())
                .isEqualByComparingTo("1.532730");
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).anySatisfy(origem -> {
            assertThat(origem.path("tipo").asText()).isEqualTo("ESTERCO");
            assertThat(origem.path("fonte").asText()).isEqualTo("Laudo de composição E477");
            assertThat(origem.path("fonteComposicao").asText()).isEqualTo("COMPOSICAO_PERCENTUAL_DOCUMENTO");
            assertThat(origem.path("valores").path("nitrogenioTotalKgNHa").decimalValue())
                    .isEqualByComparingTo("20.000000");
            assertThat(origem.has("tanKgNHa")).isFalse();
            assertThat(origem.has("origemComposicao")).isFalse();
        });
    }

    @Test
    void calculaNo2NosRecortesSemProducaoEDeixaPorToneladaDoRecorteNulo() throws Exception {
        String token = tokenUsuario("issue27-recortes-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventarioDistribuido(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "NO2 recortes sem produção")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("5", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("10", "t")));
        List<String> talhoes = inventario.path("revisao").path("contexto").path("talhoes").findValuesAsText("id");
        documento.set("talhaoIds", objectMapper.valueToTree(talhoes));
        documento.set("areasTalhoes", objectMapper.valueToTree(List.of(
                Map.of("talhaoId", talhoes.get(0), "area", medida("2", "ha")),
                Map.of("talhaoId", talhoes.get(1), "area", medida("3", "ha")))));
        documento.remove("producaoTerritorial");
        documento.remove("contextoAmbiental");
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Aplicações distribuídas") .put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "talhaoIds", talhoes)));
        etapa.putObject("solo").put("ph", "6.5").put("fonte", "Laudo comum");
        etapa.putArray("entradas");
        var recortes = etapa.putArray("recortes");
        for (String talhao : talhoes) {
            ObjectNode recorte = recortes.addObject().put("talhaoId", talhao).put("declaracao", "INFORMADO");
            recorte.putArray("entradas").add(entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral",
                    Map.of("grupo", "UREA")));
        }
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));

        JsonNode snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "NO2");
        assertThat(snapshot.path("resultado").path("emissaoNo2KgTalhao").decimalValue())
                .isEqualByComparingTo("7.424864");
        assertThat(snapshot.path("resultado").path("emissaoNo2PorToneladaKg").decimalValue())
                .isEqualByComparingTo("0.742486");
        assertThat(snapshot.path("adaptacao").path("escopo").asText()).isEqualTo("CICLO_AGREGADO");
        assertThat(snapshot.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("5");
        assertThat(snapshot.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("10");
        assertThat(snapshot.path("adaptacao").has("entrada")).isFalse();
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).hasSize(2);
        assertThat(snapshot.path("subexecucoes")).hasSize(2).allSatisfy(subexecucao -> {
            assertThat(subexecucao.path("adaptacao").path("producaoTon").isNull()).isTrue();
            assertThat(subexecucao.path("resultado").path("emissaoNo2PorToneladaKg").isNull()).isTrue();
        });
    }

    private JsonNode inventario(String token) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Issue27", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Issue27", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", "Issue27", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES",
                "talhaoIds", List.of(), "condicaoClimatica", "WARM", "solo", Map.of("ph", "6.5", "fonte", "Análise de solo",
                        "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Análise de solo"),
                        "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Análise de solo")),
                "precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação meteorológica"),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    private JsonNode inventarioDistribuido(String token) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Issue27 territorial", "versaoEsperada", 0,
                "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Issue27 territorial", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "3"), Map.of("nome", "Sul", "area", "7")),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        List<String> talhoes = fazenda.path("talhoes").findValuesAsText("id");
        var dados = new java.util.HashMap<String, Object>(Map.of(
                "nome", "Issue27 territorial", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "COM_TALHOES", "talhaoIds", talhoes, "condicaoClimatica", "WARM",
                "solo", Map.of("ph", "6.5", "fonte", "Laudo comum"),
                "solosTalhoes", List.of(Map.of("talhaoId", talhoes.get(0), "solo", Map.of("ph", "6.5", "fonte", "Laudo comum")),
                        Map.of("talhaoId", talhoes.get(1), "solo", Map.of("ph", "6.5", "fonte", "Laudo comum"))),
                "precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação meteorológica")));
        dados.put("versaoEsperada", 1);
        dados.put("chaveIdempotente", UUID.randomUUID());
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, dados);
    }

    private ObjectNode entrada(String produto, String tipo, String quantidade, String unidade, String detalhe, Object dados) {
        ObjectNode entrada = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("produto", produto)
                .put("tipo", tipo).put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida(quantidade, unidade)));
        entrada.set(detalhe, objectMapper.valueToTree(dados));
        return entrada;
    }

    private Map<String, Object> medida(String valor, String unidade) {
        return Map.of("valor", valor, "unidade", unidade, "escala", 6);
    }

    private Map<String, Object> comando(long versao) {
        return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }

    private Map<String, Object> conclusao(long ciclo, long revisao) {
        return Map.of("versaoEsperada", ciclo, "revisaoVersaoEsperada", revisao, "chaveIdempotente", UUID.randomUUID());
    }

    private Map<String, Object> salvar(JsonNode documento, long versao) {
        return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
}
