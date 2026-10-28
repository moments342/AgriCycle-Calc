package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Exercita Carbon Uptake no mesmo percurso HTTP usado pela conclusão de Ciclos. */
class Issue28CarbonoIntegrationTest extends IntegrationTestSupport {

    @Test
    void publicaRemocaoPositivaComFcrDoContextoCongelado() throws Exception {
        Caso caso = preparar(false);
        JsonNode lote = concluir(caso);

        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE");
        assertThat(snapshot.path("resultado").path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("9091.500000");
        assertThat(snapshot.path("resultado").path("fracaoMateriaSecaOrigem").asText()).isEqualTo("FCR_DATA");
        assertThat(snapshot.path("adaptacao").path("origensAmbientais"))
                .anySatisfy(origem -> assertThat(origem.path("campo").asText()).isEqualTo("fracaoMateriaSecaFcr"));

        JsonNode previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        JsonNode contribuicao = resultadoDoMotor(previa.path("contribuicoes"), "CARBON_UPTAKE");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue())
                .isEqualByComparingTo("9091.500000");
        assertThat(contribuicao.path("tipo").asText()).isEqualTo("REMOCAO");
        assertThat(contribuicao.path("direcao").asText()).isEqualTo("REMOCAO_DO_AR");
    }

    @Test
    void respeitaMateriaSecaManualComFonteDeclarada() throws Exception {
        Caso caso = preparar(true);
        JsonNode lote = concluir(caso);

        JsonNode resultado = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE").path("resultado");
        assertThat(resultado.path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("5225.000000");
        assertThat(resultado.path("fracaoMateriaSecaOrigem").asText()).isEqualTo("MANUAL");
    }

    @Test
    void canaSemFcrUsaMateriaSecaECarbonoManuais() throws Exception {
        Caso caso = prepararCarbono("cana-de-acucar", "0.3", "Laudo de materia seca da cana",
                "0.4", "Analise de carbono da cana", true, true);
        JsonNode lote = concluir(caso);

        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE");
        assertThat(snapshot.path("resultado").path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("2640.000000");
        assertThat(snapshot.path("resultado").path("fracaoMateriaSecaOrigem").asText()).isEqualTo("MANUAL");
        assertThat(snapshot.path("resultado").path("fracaoCarbonoOrigem").asText()).isEqualTo("MANUAL");
        assertThat(snapshot.path("adaptacao").path("origensAmbientais"))
                .anySatisfy(origem -> assertThat(origem.path("campo").asText()).isEqualTo("fracaoMateriaSecaManual"));
        assertThat(snapshot.path("adaptacao").path("origensAmbientais"))
                .anySatisfy(origem -> assertThat(origem.path("campo").asText()).isEqualTo("fracaoCarbonoMateriaSeca"));
    }

    @Test
    void semMateriaSecaEPerfilFcrBloqueiaSemContribuicao() throws Exception {
        Caso caso = prepararCarbono("cana-de-acucar", null, null, null, null, true, true);
        assertCarbonoBloqueado(caso);
    }

    @Test
    void materiaSecaZeroCaiNoFcrCongelado() throws Exception {
        Caso caso = prepararCarbono("maize", "0", null, null, null, true, true);
        JsonNode lote = concluir(caso);

        JsonNode resultado = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE").path("resultado");
        assertThat(resultado.path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("9091.500000");
        assertThat(resultado.path("fracaoMateriaSecaOrigem").asText()).isEqualTo("FCR_DATA");
    }

    @Test
    void carbonoZeroCaiNoPadraoWfldb() throws Exception {
        Caso caso = prepararCarbono("maize", null, null, "0", null, true, true);
        JsonNode lote = concluir(caso);

        JsonNode resultado = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE").path("resultado");
        assertThat(resultado.path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("9091.500000");
        assertThat(resultado.path("fracaoCarbonoOrigem").asText()).isEqualTo("PADRAO_WFLDB_2019");
    }

    @Test
    void baseDaProducaoSemCitacaoPublicaMesmaRemocao() throws Exception {
        Caso caso = prepararCarbono("maize", null, null, null, null, true, false);
        assertThat(resultadoDoMotor(concluir(caso).path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
    }

    @Test
    void baseDaProducaoAusenteUsaMassaFrescaAutomaticamente() throws Exception {
        Caso caso = prepararCarbono("maize", null, null, null, null, false, false);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "CARBON_UPTAKE");
        assertThat(snapshot.at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
        assertThat(snapshot.at("/adaptacao/baseProducao").asText()).isEqualTo("MASSA_FRESCA");
    }

    @Test
    void semContextoAmbientalUsaMassaFrescaEReferenciaDaCultura() throws Exception {
        Caso caso = prepararCarbono("maize", null, null, null, null, false, false);
        var ciclo = getOk(caso.caminho(), caso.token());
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.remove("contextoAmbiental");
        salvar(documento, ciclo, caso.token());
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "CARBON_UPTAKE");
        assertThat(snapshot.at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
    }

    @Test
    void territorialCalculaAreaEProducaoDeCadaRecorte() throws Exception {
        Caso caso = prepararTerritorial(false);
        JsonNode lote = concluir(caso);

        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE");
        assertThat(snapshot.path("resultado").path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("9091.500000");
        assertThat(snapshot.path("adaptacao").path("escopo").asText()).isEqualTo("CICLO_AGREGADO");
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        assertThat(snapshot.path("subexecucoes").get(0).path("adaptacao").path("areaHa").decimalValue())
                .isEqualByComparingTo("3");
        assertThat(snapshot.path("subexecucoes").get(0).path("adaptacao").path("producaoTon").decimalValue())
                .isEqualByComparingTo("4");
        assertThat(snapshot.path("subexecucoes").get(0).path("resultado").path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("6061.000000");
        assertThat(snapshot.path("subexecucoes").get(1).path("adaptacao").path("areaHa").decimalValue())
                .isEqualByComparingTo("5");
        assertThat(snapshot.path("subexecucoes").get(1).path("adaptacao").path("producaoTon").decimalValue())
                .isEqualByComparingTo("2");
        assertThat(snapshot.path("subexecucoes").get(1).path("resultado").path("co2CapturadoKgTalhao").decimalValue())
                .isEqualByComparingTo("3030.500000");
    }

    @Test
    void territorialSemColheitaDeclaradaMantemProducaoRealDoCicloSemInventarZeroLocal() throws Exception {
        Caso caso = prepararTerritorial(true);
        JsonNode lote = concluir(caso);

        var snapshot = resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE");
        assertThat(snapshot.path("resultado").path("co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("6061.000000");
        assertThat(snapshot.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("8");
        assertThat(snapshot.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("4");
        var semColheita = snapshot.path("subexecucoes").get(1);
        assertThat(semColheita.path("situacao").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(semColheita.path("adaptacao").path("producaoTon").isNull()).isTrue();
        assertThat(semColheita.hasNonNull("resultado")).isFalse();
        JsonNode previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "CARBON_UPTAKE").path("quantidadeAbsoluta").decimalValue())
                .isEqualByComparingTo("6061.000000");
    }

    private void assertCarbonoBloqueado(Caso caso) throws Exception {
        JsonNode lote = concluir(caso);
        JsonNode avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "CARBON_UPTAKE");
        assertThat(avaliacao.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(lote.path("snapshots")).noneMatch(item -> "CARBON_UPTAKE".equals(item.path("motor").asText()));

        JsonNode previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previa.path("contribuicoes")).noneMatch(item -> "CARBON_UPTAKE".equals(item.path("motor").asText()));
    }

    private JsonNode concluir(Caso caso) throws Exception {
        var ciclo = getOk(caso.caminho(), caso.token());
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of(
                "versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        return getOk(caso.caminho() + "/resultados", caso.token()).get(0);
    }

    private Caso preparar(boolean manual) throws Exception {
        return prepararCarbono("maize", manual ? "0.5" : null,
                manual ? "Laudo de materia seca da safra" : null,
                null, null, true, true);
    }

    private Caso prepararCarbono(String culturaCodigo, String fracaoMateriaSeca, String fonteMateriaSeca,
                                 String fracaoCarbono, String fonteCarbono, boolean incluirBase,
                                 boolean incluirFonteBase) throws Exception {
        String token = tokenUsuario("carbono28-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token,
                Map.of("nome", "Carbono", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda carbono", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(),
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        JsonNode inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", "Safra carbono", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM",
                "solo", Map.of("ph", "6.5", "fonte", "Laudo de teste"), "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Ciclo carbono").put("culturaCodigo", culturaCodigo)
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));

        ObjectNode ambiente = documento.putObject("contextoAmbiental");
        if (incluirBase) ambiente.put("baseProducao", "MASSA_FRESCA");
        ObjectNode origens = ambiente.putObject("origens");
        if (incluirFonteBase) origens.put("baseProducao", "Declaracao de producao fresca do Ciclo");
        if (fracaoMateriaSeca != null) {
            ambiente.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida(fracaoMateriaSeca, "fracao")));
            if (fonteMateriaSeca != null) origens.put("fracaoMateriaSecaManual", fonteMateriaSeca);
        }
        if (fracaoCarbono != null) {
            ObjectNode contextoCarbono = documento.putObject("contextoCarbono");
            contextoCarbono.set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida(fracaoCarbono, "fracao")));
            if (fonteCarbono != null) contextoCarbono.put("fonteFracaoCarbono", fonteCarbono);
        }
        adicionarUreia(documento);
        salvar(documento, ciclo, token);
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText());
    }

    private Caso prepararTerritorial(boolean recorteSemProducao) throws Exception {
        String token = tokenUsuario("carbono28-territorial-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token,
                Map.of("nome", "Carbono territorial", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda territorial", "areaTotal", "10", "areaProdutiva", "10",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "5")),
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        List<String> talhaoIds = fazenda.path("talhoes").findValuesAsText("id");
        JsonNode inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", "Safra territorial", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "COM_TALHOES", "talhaoIds", talhaoIds, "condicaoClimatica", "WARM",
                "solo", Map.of("ph", "6.5", "fonte", "Laudo de teste"), "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Ciclo territorial").put("culturaCodigo", "maize")
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("8", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("", "t")));
        ArrayNode ids = documento.putArray("talhaoIds");
        talhaoIds.forEach(ids::add);
        ArrayNode areas = documento.putArray("areasTalhoes");
        ObjectNode norteArea = areas.addObject().put("talhaoId", talhaoIds.get(0));
        norteArea.set("area", objectMapper.valueToTree(medida("3", "ha")));
        ObjectNode sulArea = areas.addObject().put("talhaoId", talhaoIds.get(1));
        sulArea.set("area", objectMapper.valueToTree(medida("5", "ha")));
        ArrayNode parcelas = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
        ObjectNode norteProducao = parcelas.addObject().put("talhaoId", talhaoIds.get(0)).put("declaracao", "INFORMADO");
        norteProducao.set("quantidade", objectMapper.valueToTree(medida("4", "t")));
        ObjectNode sulProducao = parcelas.addObject().put("talhaoId", talhaoIds.get(1))
                .put("declaracao", recorteSemProducao ? "NAO_OCORREU" : "INFORMADO");
        sulProducao.set("quantidade", objectMapper.valueToTree(medida(recorteSemProducao ? "" : "2", "t")));
        ObjectNode ambiente = documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.putObject("origens").put("baseProducao", "Declaracao territorial de producao fresca");
        adicionarUreia(documento);
        salvar(documento, ciclo, token);
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText());
    }

    private void adicionarUreia(ObjectNode documento) {
        ObjectNode etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        ObjectNode entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString())
                .put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha")));
        entrada.putObject("mineral").put("grupo", "UREA");
    }

    private void salvar(ObjectNode documento, JsonNode ciclo, String token) throws Exception {
        putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, Map.of(
                "documento", documento, "versaoEsperada", ciclo.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(),
                "chaveIdempotente", UUID.randomUUID()));
    }

    private Map<String, Object> medida(String valor, String unidade) {
        return Map.of("valor", valor, "unidade", unidade, "escala", 6);
    }

    private record Caso(String token, String revisaoId, String caminho) { }
}
