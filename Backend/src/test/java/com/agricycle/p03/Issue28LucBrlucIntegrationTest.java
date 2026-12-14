package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class Issue28LucBrlucIntegrationTest extends IntegrationTestSupport {
    @Test
    void respeitaAEscalaDeclaradaDaTaxaMesmoComMenosDeSeisCasas() throws Exception {
        var caso = preparar();
        var luc = caso.documento().putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(Map.of("valor", "1.25", "unidade", "tCO2/ha/ano", "escala", 1)));
        luc.put("fonteLuc", "Cenário sintético BRLUC").put("periodoBrluc", "2000-2020")
                .put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso");
        salvar(caso);
        verificarLucPendente(caso, concluir(caso));
    }

    @Test
    void normalizaPelaProducaoRealSemArredondarAntesAProdutividade() throws Exception {
        var caso = preparar();
        caso.documento().set("area", objectMapper.valueToTree(medida("3", "ha")));
        caso.documento().set("producao", objectMapper.valueToTree(medida("0.000001", "t")));
        var luc = caso.documento().putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("1.25", "tCO2/ha/ano")));
        luc.put("fonteLuc", "Cenário sintético BRLUC").put("periodoBrluc", "2000-2020")
                .put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso");
        salvar(caso);
        var snapshots = concluir(caso).path("snapshots");
        var resultadoLuc = resultadoDoMotor(snapshots, "LUC_BRLUC").path("resultado");
        assertThat(resultadoLuc.path("co2LucKgTalhaoAno").decimalValue()).isEqualByComparingTo("3750.000000");
        assertThat(resultadoLuc.path("porToneladaKgCo2").decimalValue()).isEqualByComparingTo("3750000000.000000");
        var resultadoFossil = resultadoDoMotor(snapshots, "CO2_FOSSIL").path("resultado");
        assertThat(resultadoFossil.path("co2FossilKg").decimalValue()).isEqualByComparingTo("220.000000");
        assertThat(resultadoFossil.path("porToneladaKgCo2").decimalValue()).isEqualByComparingTo("220000000.000000");
    }

    @Test
    void taxaZeroExplicitaDispensaMetadadosESegueIndependenteDosMotoresDeNitrogenio() throws Exception {
        var caso = preparar();
        caso.documento().putArray("etapas");
        caso.documento().putObject("contextoCarbono").putObject("lucBrluc")
                .set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        salvar(caso);
        var lote = concluir(caso);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "LUC_BRLUC");
        assertThat(snapshot.path("resultado").path("co2LucKgTalhaoAno").decimalValue()).isZero();
        var previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        var contribuicao = resultadoDoMotor(previa.path("contribuicoes"), "LUC_BRLUC");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isZero();
        assertThat(contribuicao.path("baseTemporal").asText()).isEqualTo("ANUAL");
    }

    @Test
    void ausenciaDeTaxaPermanecePendenteSemContribuicaoZero() throws Exception {
        var caso = preparar();
        salvar(caso);
        verificarLucPendente(caso, concluir(caso));
    }

    @Test
    void taxaPositivaSozinhaProduzResultadoESubtotalAnual() throws Exception {
        var caso = preparar();
        var luc = caso.documento().putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("1.25", "tCO2/ha/ano")));
        salvar(caso);
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "LUC_BRLUC");
        assertThat(snapshot.at("/resultado/co2LucKgTalhaoAno").decimalValue()).isEqualByComparingTo("2500");
        var previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        var contribuicao = resultadoDoMotor(previa.path("contribuicoes"), "LUC_BRLUC");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("2500");
    }

    @ParameterizedTest
    @ValueSource(strings = {"kgCO2/ha/ano", "tCO2/ha/ciclo"})
    void rejeitaUnidadeIncompativelSemConverterTaxaSilenciosamente(String unidade) throws Exception {
        var caso = preparar();
        caso.documento().putObject("contextoCarbono").putObject("lucBrluc")
                .set("taxa", objectMapper.valueToTree(medida("1.25", unidade)));
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(),
                "versaoEsperada", 1, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "1.0000001", ""})
    void taxaInvalidaOuIncompletaFicaSalvaSemVirarZeroCalculado(String valor) throws Exception {
        var caso = preparar();
        caso.documento().putObject("contextoCarbono").putObject("lucBrluc")
                .set("taxa", objectMapper.valueToTree(medida(valor, "tCO2/ha/ano")));
        salvar(caso);
        verificarLucPendente(caso, concluir(caso));
    }

    private JsonNode concluir(Caso caso) throws Exception {
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2,
                "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        return getOk(caso.caminho() + "/resultados", caso.token()).get(0);
    }

    private void verificarLucPendente(Caso caso, JsonNode lote) throws Exception {
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "LUC_BRLUC").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(lote.path("snapshots")).noneMatch(item -> "LUC_BRLUC".equals(item.path("motor").asText()));
        var previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previa.path("contribuicoes")).noneMatch(item -> "LUC_BRLUC".equals(item.path("motor").asText()));
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "CO2_FOSSIL")
                .path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("146.666667");
    }

    @Test
    void retomaTaxaExternaEConcluiSemRatearOValorAnualPelosSeisMesesDoCiclo() throws Exception {
        var caso = preparar();
        var luc = caso.documento().putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("1.25", "tCO2/ha/ano")));
        luc.put("fonteLuc", "Taxa sintética de regressão do contrato BRLUC")
                .put("periodoBrluc", "2000-2020").put("produtoAgricola", "Milho")
                .put("geografiaBrluc", "Mato Grosso, cenário de teste");
        salvar(caso);
        var retomado = getOk(caso.caminho(), caso.token());
        assertThat(retomado.path("documento").path("contextoCarbono").path("lucBrluc")).isEqualTo(luc);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        var comando = Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var primeira = postOk(caso.caminho() + "/conclusao", caso.token(), comando);
        assertThat(postOk(caso.caminho() + "/conclusao", caso.token(), comando)).isEqualTo(primeira);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(historico).hasSize(1);
        var snapshot = resultadoDoMotor(historico.get(0).path("snapshots"), "LUC_BRLUC");
        assertThat(snapshot.path("documento").path("contextoCarbono").path("lucBrluc")).isEqualTo(luc);
        assertThat(snapshot.path("resultado").path("co2LucKgTalhaoAno").decimalValue()).isEqualByComparingTo("2500.000000");
        assertThat(snapshot.path("resultado").path("porToneladaKgCo2").decimalValue()).isEqualByComparingTo("416.666667");
        assertThat(snapshot.path("resultado").path("fonteLuc").asText()).isEqualTo(luc.path("fonteLuc").asText());
        var previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        var contribuicao = resultadoDoMotor(previa.path("contribuicoes"), "LUC_BRLUC");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("2500.000000");
        assertThat(contribuicao.path("baseTemporal").asText()).isEqualTo("ANUAL");
        assertThat(contribuicao.path("direcao").asText()).isEqualTo("SAIDA");
        assertThat(contribuicao.path("snapshotId").asText()).isEqualTo(snapshot.path("id").asText());
    }

    private Caso preparar() throws Exception {
        String token = tokenUsuario("luc28-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "LUC", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda LUC", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(),
                        "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "LUC anual", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                        "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM",
                        "solo", Map.of("ph", "6.5", "fonte", "Laudo de teste"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("schemaVersao", 10).put("nome", "Seis meses").put("culturaCodigo", "maize")
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", objectMapper.valueToTree(medida("2", "ha")));
        doc.set("producao", objectMapper.valueToTree(medida("6", "t")));
        var etapa = doc.putArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString())
                .put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha")));
        entrada.putObject("mineral").put("grupo", "UREA");
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private void salvar(Caso caso) throws Exception {
        putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(),
                "versaoEsperada", 1, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private record Caso(String token, String revisaoId, String caminho, ObjectNode documento) { }
}
