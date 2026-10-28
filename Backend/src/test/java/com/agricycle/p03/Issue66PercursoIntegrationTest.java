package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Percurso integrado pela seam pública HTTP, com H2 descartável. */
class Issue66PercursoIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;
    @Test
    void etapasConsolidadasUsamMesmoPhNecessarioDaRevisao() throws Exception {
        String token = tokenUsuario("ph-multietapa-revisao-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = prepararInventario(token); var ciclo = prepararCiclo(token, inventario.path("revisao"));
        String path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode contexto = inventario.at("/revisao/contexto").deepCopy();
        ((ObjectNode) contexto.path("fatoresRegionais")).remove("soilPh");
        contexto.withObject("/solo").put("phNecessario", "7.1");
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(inventario.at("/revisao/id").asText()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ObjectNode primeira = (ObjectNode) doc.path("etapas").get(0);
        primeira.withObject("/solo").put("phNecessario", "7.1");
        ObjectNode segunda = primeira.deepCopy(); segunda.put("id", UUID.randomUUID().toString()).put("nome", "Cobertura");
        ((ObjectNode) segunda.path("entradas").get(0)).put("id", UUID.randomUUID().toString());
        segunda.withObject("/solo").put("phNecessario", "5.383696");
        ((com.fasterxml.jackson.databind.node.ArrayNode) doc.path("etapas")).add(segunda);
        ciclo = putOk(path + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var amonia = resultadoDoMotor(getOk(path + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(amonia.path("requisitos")).filteredOn(r -> "PH".equals(r.path("codigo").asText())).hasSize(2)
                .allSatisfy(r -> assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO_REVISAO"));
        assertThat(getOk(path, token).path("documento")).isEqualTo(doc);
        postOk(path + "/conclusao", token, Map.of("versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(path + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        // Duas aplicações de ureia de 100 kg/ha, ambas com pH 7.1 herdado: 2 × 9.45 kg NH3/ha.
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("18.900000");
        assertThat(snapshot.at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo("7.1");
        assertThat(snapshot.path("subexecucoes")).hasSize(1);
        assertThat(snapshot.path("aplicacoesNormalizadas")).hasSize(2);
    }
    @Test
    void referenciaPhAusenteNaoPromoveBackupEDadoNecessarioNaoAtivaPersonalizacao() throws Exception {
        String token = tokenUsuario("ph-necessario66-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = prepararInventario(token);
        String revisao = inventario.at("/revisao/id").asText(), path = "/api/trabalho/revisoes/" + revisao;
        var ciclo = prepararCiclo(token, inventario.path("revisao")); String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode contexto = inventario.at("/revisao/contexto").deepCopy();
        ((ObjectNode) contexto.path("fatoresRegionais")).remove("soilPh");
        contexto.set("solo", objectMapper.valueToTree(Map.of("ph", "6.7", "fonte", "Laudo anterior", "personalizacao", controle(false))));
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(revisao));
        var requisitos = getOk(cicloPath + "/requisitos-calculo", token);
        assertThat(resultadoDoMotor(requisitos.path("calculos"), "AMONIA").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); assertThat(r.at("/origem/valor").asText()).isEmpty(); });
        var comando = Map.of("schemaVersao", 2, "solo", Map.of("phNecessario", "7.1"), "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var salva = putOk(path + "/personalizacao", token, comando);
        assertThat(salva.at("/contexto/solo/ph").asText()).isEqualTo("6.7"); assertThat(salva.at("/contexto/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(salva.at("/contexto/solo/fonte").asText()).isEqualTo("Laudo anterior");
        assertThat(putOk(path + "/personalizacao", token, comando)).isEqualTo(salva);
        var ph = resultadoDoMotor(getOk(cicloPath + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("requisitos");
        assertThat(ph).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO_REVISAO"); assertThat(r.at("/origem/valor").asText()).isEqualTo("7.1"); });
        assertThat(getOk(cicloPath + "/resultados", token)).isEmpty();
        postOk(cicloPath + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(cicloPath + "/resultados", token);
        assertThat(resultadoDoMotor(historico.get(0).path("snapshots"), "AMONIA").at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.450000");
        ObjectNode restaurado = salva.path("contexto").deepCopy(); ((ObjectNode) restaurado.path("fatoresRegionais")).put("soilPh", "5.383696842944581");
        banco.update("update revisoes set contexto = ? where id = ?", restaurado.toString(), UUID.fromString(revisao));
        postOk(cicloPath + "/reabertura", token, Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(resultadoDoMotor(getOk(cicloPath + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); });
        assertThat(getOk(path, token).at("/contexto/solo/phNecessario").asText()).isEqualTo("7.1"); assertThat(getOk(cicloPath + "/resultados", token)).isEqualTo(historico);
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
    void etapaSemMineralNaoFornecePhEReferenciaValidaIgnoraNecessariosGuardados(boolean semReferencia) throws Exception {
        String token = tokenUsuario("ph-primeira-revisao-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = prepararInventario(token); var ciclo = prepararCiclo(token, inventario.path("revisao"));
        String path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        if (semReferencia) {
            ObjectNode contexto = inventario.at("/revisao/contexto").deepCopy(); ((ObjectNode) contexto.path("fatoresRegionais")).remove("soilPh");
            banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(inventario.at("/revisao/id").asText()));
        }
        ObjectNode doc = ciclo.path("documento").deepCopy(), mineral = ((ObjectNode) doc.at("/etapas/0")).deepCopy();
        mineral.withObject("/solo").put("phNecessario", "7.1");
        var etapas = doc.putArray("etapas"); var primeira = etapas.addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Sem adubação inicial").put("declaracao", "NAO_OCORREU");
        primeira.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds"); primeira.putArray("entradas"); etapas.add(mineral);
        if (!semReferencia) {
            var outra = mineral.deepCopy().put("id", UUID.randomUUID().toString()).put("nome", "Cobertura");
            ((ObjectNode) outra.at("/entradas/0")).put("id", UUID.randomUUID().toString()); outra.withObject("/solo").put("phNecessario", "9"); etapas.add(outra);
        }
        putOk(path + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var diagnostico = resultadoDoMotor(getOk(path + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(diagnostico.path("situacaoDados").asText()).isEqualTo(semReferencia ? "PENDENTES" : "SUFICIENTES");
        if (semReferencia) {
            assertThat(diagnostico.path("requisitos")).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo("PH");
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
                assertThat(r.at("/destino/secao").asText()).isEqualTo("CONTEXTO");
            });
            assertThat(getOk(path + "/resultados", token)).isEmpty();
            return;
        }
        postOk(path + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(path + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo(semReferencia ? "9.450000" : "17.820000");
        assertThat(snapshot.path("subexecucoes")).hasSize(1);
        assertThat(snapshot.at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo(semReferencia ? "7.1" : "5.383696842944581");
    }

    @Test
    void pendenciaPhDistribuidoEncaminhaAoAjusteQueProduzAPendenciaSemCalcular() throws Exception {
        String token = tokenUsuario("percurso66-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Percurso", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                        "talhoes", List.of(Map.of("nome", "Norte", "area", "10")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String talhao = fazenda.at("/talhoes/0/id").asText();
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "COM_TALHOES",
                        "talhaoIds", List.of(talhao), "condicaoClimatica", "WARM", "solo", Map.of("ph", "", "personalizacao", controle(true)),
                        "solosTalhoes", List.of(Map.of("talhaoId", talhao, "solo", Map.of("ph", "8", "personalizacao", controle(false)))),
                        "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("nome", "Milho").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        doc.set("area", objectMapper.valueToTree(medida("2", "ha"))); doc.set("producao", objectMapper.valueToTree(medida("6", "t")));
        doc.putArray("talhaoIds").add(talhao); doc.putArray("areasTalhoes").add(objectMapper.valueToTree(Map.of("talhaoId", talhao, "area", medida("2", "ha"))));
        String etapaId = UUID.randomUUID().toString();
        var etapa = doc.putArray("etapas").addObject().put("id", etapaId).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "talhaoIds", List.of(talhao)))); etapa.putArray("entradas");
        etapa.putArray("recortes").addObject().put("talhaoId", talhao).put("declaracao", "INFORMADO").putArray("entradas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "produto", "Urea", "tipo", "FERTILIZANTE_MINERAL", "declaracao", "INFORMADO", "quantidade", medida("100", "kg/ha"), "mineral", Map.of("grupo", "UREA"))));
        var salvo = putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        assertDestinoPh(caminho, token, "AJUSTE_REVISAO", null, null);
        putOk("/api/trabalho/revisoes/" + revisao + "/personalizacao", token, Map.of("schemaVersao", 2, "solosTalhoes", List.of(Map.of("talhaoId", talhao, "solo", Map.of("ph", "", "personalizacao", controle(true)))), "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertDestinoPh(caminho, token, "AJUSTE_TALHAO", talhao, null);
        etapa.set("solo", objectMapper.valueToTree(Map.of("ph", "", "personalizacao", controle(true))));
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertDestinoPh(caminho, token, "AJUSTE_TALHAO", talhao, null);
        ObjectNode contextoSemRegional = getOk("/api/trabalho/revisoes/" + revisao, token).path("contexto").deepCopy();
        ((ObjectNode) contextoSemRegional.path("fatoresRegionais")).remove("soilPh");
        contextoSemRegional.withObject("/solo").set("personalizacao", objectMapper.valueToTree(controle(false)));
        contextoSemRegional.withObject("/solo").put("phNecessario", "7.1");
        var soloTalhao = ((ObjectNode) contextoSemRegional.path("talhoes").get(0)).withObject("/solo");
        soloTalhao.set("personalizacao", objectMapper.valueToTree(controle(false))); soloTalhao.put("phNecessario", "8");
        banco.update("update revisoes set contexto = ? where id = ?", contextoSemRegional.toString(), UUID.fromString(revisao));
        etapa.withObject("/solo").set("personalizacao", objectMapper.valueToTree(controle(false)));
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(resultadoDoMotor(getOk(caminho + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO_TALHAO"); assertThat(r.at("/origem/valor").asText()).isEqualTo("8"); assertThat(r.at("/destino/talhaoId").asText()).isEqualTo(talhao); });
        etapa.withObject("/solo").put("phNecessario", "9");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        assertThat(resultadoDoMotor(getOk(caminho + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO_TALHAO"); assertThat(r.at("/origem/valor").asText()).isEqualTo("8"); assertThat(r.at("/destino/etapaId").isNull()).isTrue(); });
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(doc);
        assertThat(salvo.path("estado").asText()).isEqualTo("RASCUNHO");
    }
    private void assertDestinoPh(String caminho, String token, String origem, String talhao, String etapa) throws Exception {
        var amonia = resultadoDoMotor(getOk(caminho + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo(origem);
            assertThat(r.at("/destino/talhaoId").isNull() ? null : r.at("/destino/talhaoId").asText()).isEqualTo(talhao);
            assertThat(r.at("/destino/etapaId").isNull() ? null : r.at("/destino/etapaId").asText()).isEqualTo(etapa);
            assertThat(r.at("/destino/secao").asText()).isEqualTo(etapa == null ? "CONTEXTO" : "ETAPA:" + etapa);
        });
    }
    private Map<String, Object> controle(boolean ativo) { return Map.of("ativo", ativo, "campos", List.of("ph"), "camposConvertidos", List.of("ph")); }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private JsonNode prepararInventario(String token) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Percurso", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }
    private JsonNode prepararCiclo(String token, JsonNode revisao) throws Exception {
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao.path("id").asText() + "/ciclos", token, Map.of("versaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        try (var stream = getClass().getResourceAsStream("/percurso-simplificado-66.json")) { doc.setAll((ObjectNode) objectMapper.readTree(stream)); }
        return putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    @Test
    void phNecessarioLegadoDaEtapaNaoSubstituiReferenciaAusenteNoContexto() throws Exception {
        String token = tokenUsuario("ph-etapa66-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = prepararInventario(token); var ciclo = prepararCiclo(token, inventario.path("revisao"));
        String path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode contexto = inventario.at("/revisao/contexto").deepCopy(); ((ObjectNode) contexto.path("fatoresRegionais")).remove("soilPh");
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(inventario.at("/revisao/id").asText()));
        ObjectNode doc = ciclo.path("documento").deepCopy(); var solo = ((ObjectNode) doc.path("etapas").get(0)).withObject("/solo");
        solo.put("ph", "6.7").put("phNecessario", "8"); ciclo = putOk(path + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertThat(resultadoDoMotor(getOk(path + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        ObjectNode clienteAnterior = doc.deepCopy(); ((ObjectNode) clienteAnterior.at("/etapas/0/solo")).remove("phNecessario");
        assertThat(putResponse(path + "/documento", token, Map.of("documento", clienteAnterior, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(path, token)).isEqualTo(ciclo);
        var migracao = Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(path + "/migracao", token, migracao); assertThat(postOk(path + "/migracao", token, migracao)).isEqualTo(migrado);
        assertThat(migrado.at("/documento/etapas/0/solo/phNecessario").asText()).isEqualTo("8"); assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(migrado.path("versao").asLong()).isEqualTo(3);
        solo.put("ph", ""); solo.set("personalizacao", objectMapper.valueToTree(controle(true)));
        putOk(path + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(resultadoDoMotor(getOk(path + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); });
        assertThat(getOk(path + "/resultados", token)).isEmpty();
    }

    @Test
    void execucaoAvulsaMantemPreviaCiclosEOficialJaExistenteIntegralmente() throws Exception {
        String token = tokenUsuario("oficial-avulso66-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = prepararInventario(token); var ciclo = prepararCiclo(token, inventario.path("revisao"));
        String revisao = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), atual = "/api/trabalho/inventarios/" + inventario.path("id").asText();
        postOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(getOk(revisao + "/prontidao", token).path("pronta").asBoolean()).isTrue();
        postOk(revisao + "/finalizacao", token, Map.of("versaoEsperada", 4, "versoesCiclos", Map.of(ciclo.path("id").asText(), 3), "chaveIdempotente", UUID.randomUUID()));
        var oficial = getOk(atual + "/resultado-oficial", token); var previa = getOk(revisao + "/previa", token);
        var ciclos = getOk(revisao + "/ciclos", token); var antes = getOk(atual, token);
        var cultura = primeiraCultura(token); var fazenda = criarFazenda(token, "Legado", new java.math.BigDecimal("20"), new java.math.BigDecimal("20"), new java.math.BigDecimal("2"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Legado", new java.math.BigDecimal("20"), cultura.path("id").asText());
        var cadastro = criarCadastro(token, talhao.path("id").asText(), java.time.LocalDate.of(2026, 1, 1));
        var massas = Map.of("calcarioNaoDolomiticoKg", "1000", "calcarioDolomiticoKg", "0", "ureiaKg", "0", "uanKg", "0", "uasKg", "0");
        postOk("/api/emissoes/cadastros/" + cadastro.path("id").asText() + "/calcular-co2-fossil", token, massas);
        String avulso = "/api/trabalho/calculos-anteriores/" + cadastro.path("id").asText();
        var comando = Map.of("tipoEsperado", "CO2_FOSSIL", "aplicacoesConferidas", true, "entrada", massas, "contexto", Map.of("cultura", "Milho", "areaHa", "20", "producaoTon", "40", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31"), "motivo", "Nova execução explícita", "versaoEsperada", 0, "chaveIdempotente", "avulso66");
        var resultado = postOk(avulso + "/execucoes", token, comando); assertThat(postOk(avulso + "/execucoes", token, comando)).isEqualTo(resultado);
        assertThat(getOk(atual + "/resultado-oficial", token)).isEqualTo(oficial); assertThat(getOk(revisao + "/previa", token)).isEqualTo(previa);
        assertThat(getOk(revisao + "/ciclos", token)).isEqualTo(ciclos); assertThat(getOk(atual, token)).isEqualTo(antes);
    }
}
