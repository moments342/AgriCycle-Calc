package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import java.math.BigDecimal;

class RequisitosPestLciResiduosIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate fixtureJdbc;

    @Test
    void orientaParInicialInteiroSemExigirFonteNemCalcularNaConsulta() throws Exception {
        var f = preparar(false);
        var r = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        r.put("fonte", "").put("versao", "").put("substancia", "");
        ((ObjectNode) r.path("inicial")).set("FIELD_SOIL_SURFACE", medida("0", "kg/ha"));
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE"))
            ((ObjectNode) r.path("secundaria")).set(campo, medida("2", "kg/ha"));
        ((ObjectNode) f.documento.at("/etapas/0/entradas/0/quantidade")).put("valor", "999");
        salvar(f, 1);
        var antes = getOk(f.path, f.token);
        var leitura = consultar(f);
        var calculo = resultadoDoMotor(leitura.path("calculos"), "PESTICIDAS_PESTLCI");
        assertThat(calculo.path("cobertura").asText()).isEqualTo("DISPONIVEL");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(calculo.path("requisitos")).anySatisfy(item -> {
            assertThat(item.path("codigo").asText()).isEqualTo("PEST_INICIAL_OFF_FIELD_SURFACE");
            assertThat(item.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(item.at("/destino/campo").asText()).isEqualTo("pestLci:" + r.path("id").asText() + ".inicial.OFF_FIELD_SURFACE");
        });
        assertThat(calculo.path("requisitos")).anySatisfy(item -> {
            assertThat(item.path("codigo").asText()).isEqualTo("PEST_FONTE");
            assertThat(item.path("situacao").asText()).isEqualTo("DISPENSADO");
        });
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        r.put("substancia", "Resultado externo");
        ((ObjectNode) r.path("inicial")).set("AIR", medida("0", "kg/ha"));
        ((ObjectNode) r.path("inicial")).set("OFF_FIELD_SURFACE", medida("0", "kg/ha"));
        salvar(f, 2);
        assertThat(resultadoDoMotor(consultar(f).path("calculos"), "PESTICIDAS_PESTLCI").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(f.path + "/resultados", f.token).get(0).path("snapshots"), "PESTICIDAS_PESTLCI");
        assertThat(snapshot.path("versaoMotor").asText()).isEqualTo("pestlci-manual-destinos-v2");
        assertThat(snapshot.at("/resultado/aplicacoes/0/ar/quantidadeKgHa").decimalValue()).isEqualByComparingTo("0");
        assertThat(snapshot.at("/resultado/aplicacoes/0/destinos")).allSatisfy(d -> assertThat(d.path("quantidadeKgHa").decimalValue()).isEqualByComparingTo("0"));
        assertThat(snapshot.at("/resultado/aplicacoes/0/doseDeclarada/valor").asText()).isEqualTo("999");
        assertThat(resultadoDoMotor(consultar(f).path("calculos"), "PESTICIDAS_PESTLCI").path("cobertura").asText()).isEqualTo("HISTORICO_PRESERVADO");
    }

    @Test
    void residuosTemSecaoDeclarativaCamposIndividuaisEProjecaoDiretaSemMotor() throws Exception {
        var f = preparar(false);
        f.documento.putArray("etapas");
        var residuos = f.documento.putArray("residuosSolidos");
        var r = residuos.addObject().put("id", UUID.randomUUID().toString()).put("tipoResiduo", "")
                .put("versaoReferencia", "workbook-residuos-manual-v1").put("destino", "").put("observacao", "");
        r.set("quantidade", medida("0", "kg/ha"));
        salvar(f, 1);
        var antes = getOk(f.path, f.token);
        var d = consultar(f);
        assertThat(d.path("avaliacaoVersao").asText()).isEqualTo("requisitos-calculo-v3");
        assertThat(d.path("declaracoes")).hasSize(1);
        assertThat(d.at("/declaracoes/0/tipo").asText()).isEqualTo("RESIDUOS_SOLIDOS");
        assertThat(d.path("calculos")).hasSize(12).noneSatisfy(c -> assertThat(c.path("motor").asText()).contains("RESIDUO"));
        for (String codigo : List.of("RESIDUO_NOME", "RESIDUO_NATUREZA", "RESIDUO_QUANTIDADE", "RESIDUO_DESTINO"))
            assertThat(d.at("/declaracoes/0/requisitos")).anySatisfy(item -> {
                assertThat(item.path("codigo").asText()).isEqualTo(codigo);
                assertThat(item.path("situacao").asText()).isIn("AUSENTE", "INVALIDO");
                assertThat(item.at("/destino/entradaId").asText()).isEqualTo(r.path("id").asText());
            });
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        r.put("tipoResiduo", "Nome livre repetido").put("natureza", "APLICADO_AO_SOLO").put("destino", "Talhão");
        r.set("quantidade", medida("12.5", "kg/ha"));
        var outro = r.deepCopy().put("id", UUID.randomUUID().toString()).put("natureza", "GERADO_PARA_DESTINO").put("destino", "Aplicação ao solo");
        residuos.add(outro);
        salvar(f, 2);
        assertThat(consultar(f).at("/declaracoes/0/situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        assertThat(previa.path("contribuicoes")).filteredOn(c -> c.path("tipo").asText().equals("RESIDUO_SOLIDO")).singleElement().satisfies(c -> {
            assertThat(c.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("25");
            assertThat(c.path("quantidadePorHa").decimalValue()).isEqualByComparingTo("12.5");
            assertThat(c.path("quantidadePorKgProduto").decimalValue()).isEqualByComparingTo("0.004166666667");
            assertThat(c.path("proveniencia").asText()).isEqualTo("DECLARADA");
            assertThat(c.has("snapshotId")).isFalse(); assertThat(c.has("motor")).isFalse();
        });
        assertThat(previa.path("declaracoesSemProjecao")).hasSize(1);
        assertThat(consultar(f).at("/declaracoes/0/cobertura").asText()).isEqualTo("HISTORICO_PRESERVADO");
        assertThat(consultar(f).at("/declaracoes/0/requisitos")).isEmpty();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"SEM_TALHOES", "CONSOLIDADA", "DISTRIBUIDA"})
    void referenciaCongeladaEOraculosLiteraisPreservamOsRecortes(String modo) throws Exception {
        var f = preparar(!modo.equals("SEM_TALHOES"));
        var etapa = (ObjectNode) f.documento.at("/etapas/0");
        var entrada = (ObjectNode) etapa.at("/entradas/0");
        var r = (ObjectNode) entrada.at("/pestLci/0");
        r.put("fonte", "");
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE"))
            ((ObjectNode) r.path("secundaria")).set(campo, medida(campo.equals("AIR") ? "0.1" : campo.equals("FIELD_SOIL_SURFACE") ? "0.8" : "0.2", "kg/ha"));
        if (modo.equals("DISTRIBUIDA")) {
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", f.documento.path("talhaoIds"));
            var recortes = etapa.putArray("recortes");
            recortes.addObject().put("talhaoId", f.documento.at("/talhaoIds/0").asText()).put("declaracao", "INFORMADO").putArray("entradas").add(entrada);
            recortes.addObject().put("talhaoId", f.documento.at("/talhaoIds/1").asText()).put("declaracao", "NAO_OCORREU").putArray("entradas");
            etapa.putArray("entradas");
        }
        salvar(f, 1);
        var antes = getOk(f.path, f.token);
        var auditoria = getOk("/api/trabalho/projetos/" + f.projeto + "/auditoria", f.token);
        var calculo = resultadoDoMotor(consultar(f).path("calculos"), "PESTICIDAS_PESTLCI");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(calculo.path("requisitos")).anySatisfy(item -> {
            assertThat(item.path("codigo").asText()).isEqualTo("PEST_FATOR_waterFactor");
            assertThat(item.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO");
            assertThat(item.at("/origem/fonte").asText()).contains("14/15/16");
        });
        if (modo.equals("DISTRIBUIDA")) assertThat(calculo.path("requisitos")).anySatisfy(item -> {
            assertThat(item.path("codigo").asText()).isEqualTo("PEST_PRODUCAO");
            assertThat(item.path("situacao").asText()).isEqualTo("DISPENSADO");
            assertThat(item.at("/destino/talhaoId")).isEqualTo(f.documento.at("/talhaoIds/0"));
        });
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
        assertThat(getOk("/api/trabalho/projetos/" + f.projeto + "/auditoria", f.token)).isEqualTo(auditoria);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var app = resultadoDoMotor(getOk(f.path + "/resultados", f.token).get(0).path("snapshots"), "PESTICIDAS_PESTLCI").at("/resultado/aplicacoes/0");
        assertThat(app.at("/destinos/0/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.87189884940625848"), within(new BigDecimal("1e-12")));
        assertThat(app.at("/destinos/1/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.12647326616141504"), within(new BigDecimal("1e-12")));
        assertThat(app.at("/destinos/2/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.0016278844323264742"), within(new BigDecimal("1e-12")));
        assertThat(app.at("/ar/quantidadeKg").decimalValue()).isEqualByComparingTo(modo.equals("DISTRIBUIDA") ? "0.1" : "0.2");
        assertThat(app.at("/ar/quantidadeKgPorKgProduto").isNull()).isEqualTo(modo.equals("DISTRIBUIDA"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"ausente", "ilegivel", "negativo", "maiorQueUm", "foraTolerancia", "dentroTolerancia"})
    void diagnosticaFatoresSemPublicarParcialNemImpedirMotorIndependente(String caso) throws Exception {
        var f = preparar(false);
        var inicial = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0/inicial");
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE")) inicial.set(campo, medida("0.1", "kg/ha"));
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "RESUMIDO", "modoAlocacao", "SIMPLES", "operacoes", List.of(),
                "resumo", Map.of("id", UUID.randomUUID(), "consumo", medida("100", "L/ha"), "fracaoBiodiesel", "0.1", "fonte", "Registro independente"))));
        salvar(f, 1);
        // Fixture congelada inválida: não há comando público para corromper os fatores de uma Revisão.
        var contexto = (ObjectNode) objectMapper.readTree(fixtureJdbc.queryForObject("select contexto from revisoes where id = ?", String.class, UUID.fromString(f.revisao)));
        var fatores = contexto.putObject("fatoresRegionais");
        fatores.put("agriculturalSoilFactor", "0.4").put("naturalVegetationFactor", "0.58");
        if (!caso.equals("ausente")) fatores.put("waterFactor", switch (caso) {
            case "negativo" -> "-0.1"; case "maiorQueUm" -> "1.1"; case "foraTolerancia" -> "0.020000002";
            case "dentroTolerancia" -> "0.020000001"; default -> "ilegivel";
        });
        fixtureJdbc.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(f.revisao));
        var antes = getOk(f.path, f.token);
        var calculo = resultadoDoMotor(consultar(f).path("calculos"), "PESTICIDAS_PESTLCI");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo(caso.equals("dentroTolerancia") ? "SUFICIENTES" : "PENDENTES");
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        assertThat(resultadoDoMotor(previa.path("motores"), "OPERACOES_AGRICOLAS").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").path("situacao").asText()).isEqualTo(caso.equals("dentroTolerancia") ? "ATUAL" : "COM_ERRO");
        if (!caso.equals("dentroTolerancia")) assertThat(previa.path("contribuicoes")).noneMatch(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI"));
    }

    @Test
    void leituraPreservaPermissoesConcorrenciaEReferenciaDeclarativaInvalida() throws Exception {
        var f = preparar(false);
        f.documento.putArray("etapas");
        f.documento.putArray("residuosSolidos").addObject().put("id", UUID.randomUUID().toString()).put("tipoResiduo", "Livre")
            .put("natureza", "GERADO_PARA_DESTINO").put("versaoReferencia", "anterior").put("destino", "Coleta").put("observacao", "").set("quantidade", medida("1", "kg/ha"));
        salvar(f, 1);
        var diagnostico = consultar(f);
        assertThat(resultadoDoMotor(diagnostico.path("calculos"), "PESTICIDAS_PESTLCI").path("aplicabilidade").asText()).isEqualTo("INDETERMINADA");
        assertThat(diagnostico.at("/declaracoes/0/requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("RESIDUO_REFERENCIA"); assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
        });
        assertThat(getResponse(f.path + "/requisitos-calculo", null).getStatusCode().value()).isEqualTo(403);
        assertThat(getResponse(f.path + "/requisitos-calculo", tokenUsuario("externo-" + UUID.randomUUID() + "@agricycle.local")).getStatusCode().value()).isEqualTo(404);
        assertThat(getOk(f.path + "/requisitos-calculo", tokenAdmin()).path("somenteLeitura").asBoolean()).isTrue();
        assertThat(putResponse(f.path + "/documento", f.token, Map.of("documento", f.documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void declaracaoDiretaOrientaAreaEProducaoCompartilhadasSemProjetar() throws Exception {
        var f = preparar(false);
        f.documento.putArray("etapas");
        f.documento.putArray("residuosSolidos").addObject().put("id", UUID.randomUUID().toString()).put("tipoResiduo", "Livre")
            .put("natureza", "APLICADO_AO_SOLO").put("versaoReferencia", "workbook-residuos-manual-v1").put("destino", "Solo").put("observacao", "").set("quantidade", medida("1", "kg/ha"));
        ((ObjectNode) f.documento.path("area")).put("valor", "");
        ((ObjectNode) f.documento.path("producao")).put("valor", "");
        salvar(f, 1);
        var declaracao = consultar(f).at("/declaracoes/0");
        for (String codigo : List.of("RESIDUO_AREA", "RESIDUO_PRODUCAO")) assertThat(declaracao.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo(codigo); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        assertThat(declaracao.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"entradaNaoOcorreu", "doseInvalida", "areaIncompativel", "naoOcorrenciaDistribuida", "naoOcorrenciaEntrada"})
    void coerenciaSalvaNaoViraSuficienciaNemAplicabilidadeInventada(String caso) throws Exception {
        var f = preparar(true);
        var etapa = (ObjectNode) f.documento.at("/etapas/0");
        var entrada = (ObjectNode) etapa.at("/entradas/0");
        var inicial = (ObjectNode) entrada.at("/pestLci/0/inicial");
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE")) inicial.set(campo, medida("0.1", "kg/ha"));
        if (caso.equals("entradaNaoOcorreu")) entrada.put("declaracao", "NAO_OCORREU");
        if (caso.equals("naoOcorrenciaEntrada")) { entrada.put("declaracao", "NAO_OCORREU"); entrada.putArray("pestLci"); }
        if (caso.equals("doseInvalida")) ((ObjectNode) entrada.path("quantidade")).put("valor", "-1");
        if (caso.equals("areaIncompativel")) ((ObjectNode) f.documento.at("/areasTalhoes/1/area")).put("valor", "2");
        if (caso.equals("naoOcorrenciaDistribuida")) {
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", f.documento.path("talhaoIds"));
            etapa.putArray("entradas");
            var recortes = etapa.putArray("recortes");
            for (var id : f.documento.path("talhaoIds")) recortes.addObject().put("talhaoId", id.asText()).put("declaracao", "NAO_OCORREU").putArray("entradas");
        }
        salvar(f, 1);
        var antes = getOk(f.path, f.token);
        var calculo = resultadoDoMotor(consultar(f).path("calculos"), "PESTICIDAS_PESTLCI");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo(caso.startsWith("naoOcorrencia") ? "SUFICIENTES" : "PENDENTES");
        if (caso.startsWith("naoOcorrencia")) assertThat(calculo.path("aplicabilidade").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
    }

    private JsonNode consultar(Fixture f) throws Exception { return getOk(f.path + "/requisitos-calculo", f.token); }
    private void salvar(Fixture f, long v) throws Exception { putOk(f.path + "/documento", f.token, Map.of("documento", f.documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", v, "chaveIdempotente", UUID.randomUUID())); }
    private Fixture preparar(boolean comTalhoes) throws Exception {
        String token = tokenUsuario("pest-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "PestLCI", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "PestLCI", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(Map.of("nome", "Norte", "area", "1"), Map.of("nome", "Sul", "area", "1")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var talhaoIds = comTalhoes ? List.of(fazenda.at("/talhoes/0/id").asText(), fazenda.at("/talhoes/1/id").asText()) : List.of();
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "PestLCI", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", comTalhoes ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", talhaoIds, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Soja Norte MT").put("culturaCodigo", "soybean").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        documento.put("culturaCodigo", inventario.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText());
        documento.set("area", medida("2", "ha")); documento.set("producao", medida("6", "t"));
        if (comTalhoes) {
            documento.set("talhaoIds", objectMapper.valueToTree(talhaoIds));
            var parcelas = documento.putArray("areasTalhoes");
            for (Object id : talhaoIds) parcelas.addObject().put("talhaoId", id.toString()).set("area", medida("1", "ha"));
        }
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "DEFENSIVOS").put("nome", "Aplicação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "DEFENSIVO").put("produto", "").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("", "kg/ha"));
        var pest = entrada.putArray("pestLci").addObject().put("id", UUID.randomUUID().toString()).put("substancia", "Glifosato").put("cas", "1071-83-6").put("fonte", "Embrapa Documentos 132, fig. 16, p. 27").put("versao", "Consensus 1.0");
        pest.putObject("inicial"); pest.putObject("secundaria");
        return new Fixture(token, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), revisao, documento, projeto.path("id").asText());
    }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
    private record Fixture(String token, String path, String revisao, ObjectNode documento, String projeto) { }
}
