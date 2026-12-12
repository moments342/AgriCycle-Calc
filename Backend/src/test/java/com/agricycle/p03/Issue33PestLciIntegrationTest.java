package com.agricycle.p03;

import com.agricycle.p03.emissoes.IcvCalc;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class Issue33PestLciIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired
    org.springframework.jdbc.core.JdbcTemplate fixtureJdbc;

    @Test
    void projetaDestinosValidadosDoSc42ComFatoresCongeladosDeMatoGrosso() throws Exception {
        var f = preparar();
        var registro = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        registro.put("substancia", "Cenário genérico SC42").put("cas", "")
                .put("fonte", "DTU OLCA-Pest DefaultEmissions V1.0, NoBufferRes!43; fatores MT O1098:Q1098");
        var inicial = (ObjectNode) registro.path("inicial");
        inicial.set("AIR", medidaSc42("C325"));
        inicial.set("FIELD_SOIL_SURFACE", medidaSc42("D325").put("escala", 12));
        inicial.set("LEAF_SURFACE", medidaSc42("E325"));
        inicial.set("OFF_FIELD_SURFACE", medidaSc42("F325").put("escala", 12));
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var snapshot = resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").path("snapshotAtual");
        var aplicacao = snapshot.at("/resultado/aplicacoes/0");
        // A linha de ar é idêntica. As outras fórmulas da ICVCalc são diagnósticos na ADR 0028.
        conferirLinhaIcvCalc(aplicacao.path("ar"), 806);
        var legado = aplicacao.path("projecoesLegadas");
        conferirLinhaIcvCalc(legado.required(0), 1339);
        conferirLinhaIcvCalc(legado.required(1), 1510);
        conferirLinhaIcvCalc(legado.required(2), 1157);
        var destinos = snapshot.at("/resultado/aplicacoes/0/destinos");
        assertThat(destinos).hasSize(3);
        // Oráculos do recálculo Excel e Python/Decimal independentes, registrados na auditoria da issue 33.
        assertThat(destinos.get(0).path("quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.892803190891367"), within(new BigDecimal("1e-12")));
        assertThat(destinos.get(1).path("quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.007105353462402956"), within(new BigDecimal("1e-12")));
        assertThat(destinos.get(2).path("quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.00009145564623009314"), within(new BigDecimal("1e-12")));
        assertThat(snapshot.path("versaoMotor").asText()).isEqualTo("pestlci-manual-destinos-v2");
        assertThat(previa.path("bloqueiosPublicacao")).noneMatch(b -> b.asText().equals("MAPEAMENTO_PESTLCI_PENDENTE"));
        var contribuicoes = java.util.stream.StreamSupport.stream(previa.path("contribuicoes").spliterator(), false)
                .filter(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI")).toList();
        assertThat(contribuicoes).hasSize(4).allSatisfy(c -> {
            assertThat(c.path("mapeamento").asText()).isEqualTo("VALIDADO");
            assertThat(c.path("registroId").asText()).isEqualTo(registro.path("id").asText());
            assertThat(c.path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2");
            assertThat(c.path("versaoMotor").asText()).isEqualTo("pestlci-manual-destinos-v2");
        });
        assertThat(contribuicoes).extracting(c -> c.path("compartimento").asText() + "/" + c.path("subcompartimento").asText())
                .containsExactlyInAnyOrder("AR/NAO_ESPECIFICADO", "SOLO/AGRICOLA", "SOLO/NATURAL", "AGUA/SUPERFICIAL");
        assertThat(contribuicoes.stream().map(c -> c.path("quantidadeAbsoluta").decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isCloseTo(new BigDecimal("2"), within(new BigDecimal("1e-12")));
        assertThat(getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token).path("contribuicoes")).isEqualTo(previa.path("contribuicoes"));
        assertThat(getOk(f.path + "/resultados", f.token).toString()).contains(snapshot.path("id").asText());
    }

    @Test
    void concluiComDestinosValidadosSemPromoverDiagnosticosNemSomarVetores() throws Exception {
        var f = preparar();
        var registro = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        var inicial = (ObjectNode) registro.path("inicial");
        inicial.set("AIR", medida("0.05", "kg/ha"));
        inicial.set("FIELD_SOIL_SURFACE", medida("0.944", "kg/ha"));
        inicial.set("OFF_FIELD_SURFACE", medida("0.00562", "kg/ha"));
        inicial.set("LEAF_SURFACE", medida("0", "kg/ha"));
        var salvo = putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        assertThat(salvo.at("/overviewEtapas/0/produtos/situacao").asText()).isEqualTo("NAO_INFORMADO");
        assertThat(salvo.at("/overviewEtapas/0/produtos/valores")).isEmpty();
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var snapshot = resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").path("snapshotAtual");
        var resultado = snapshot.at("/resultado/aplicacoes/0");
        assertThat(resultado.at("/ar/quantidadeKgHa").decimalValue()).isEqualByComparingTo("0.05");
        assertThat(resultado.at("/ar/quantidadeKg").decimalValue()).isEqualByComparingTo("0.1");
        assertThat(resultado.path("projecoesLegadas")).hasSize(3);
        assertThat(resultado.at("/projecoesLegadas/0/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.97425637625734854522"), within(new BigDecimal("0.000000000001")));
        assertThat(resultado.at("/projecoesLegadas/1/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.2510073832159570478"), within(new BigDecimal("0.000000000001")));
        assertThat(resultado.at("/projecoesLegadas/2/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.002020357668315863288"), within(new BigDecimal("0.000000000001")));
        assertThat(resultado.has("totalKgHa")).isFalse();
        assertThat(previa.path("bloqueiosPublicacao")).noneMatch(b -> b.asText().equals("MAPEAMENTO_PESTLCI_PENDENTE"));
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "PESTICIDAS_PESTLCI".equals(c.path("motor").asText())).hasSize(4);
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "PESTICIDAS_PESTLCI".equals(c.path("motor").asText()) && "AR".equals(c.path("compartimento").asText())).singleElement().satisfies(c -> {
            assertThat(c.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("0.1");
            assertThat(c.path("registroId").asText()).isEqualTo(registro.path("id").asText());
            assertThat(c.path("compartimento").asText()).isEqualTo("AR");
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void preservaZeroInicialEUsaSecundariaSomenteSeInicialAusente(boolean usarInicial) throws Exception {
        var f = preparar();
        var registro = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        var inicial = (ObjectNode) registro.path("inicial");
        var secundaria = (ObjectNode) registro.path("secundaria");
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE")) {
            secundaria.set(campo, medida("2", "kg/ha"));
            if (usarInicial) inicial.set(campo, medida("0", "kg/ha"));
        }
        // Dose metadata deliberately unrelated to the supplied distributions.
        ((ObjectNode) f.documento.at("/etapas/0/entradas/0/quantidade")).put("valor", "999");
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        var comando = Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var concluido = postOk(f.path + "/conclusao", f.token, comando);
        assertThat(postOk(f.path + "/conclusao", f.token, comando)).isEqualTo(concluido);
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var resultado = resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").at("/snapshotAtual/resultado/aplicacoes/0");
        assertThat(resultado.at("/ar/quantidadeKgHa").decimalValue()).isEqualByComparingTo(usarInicial ? "0" : "2");
        assertThat(resultado.at("/ar/origemValor").asText()).isEqualTo(usarInicial ? "INICIAL" : "SECUNDARIA");
        assertThat(resultado.at("/projecoesLegadas/0/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal(usarInicial ? "0" : "12.767393685889162"), within(new BigDecimal("0.000000000001")));
        assertThat(resultado.at("/destinos/0/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal(usarInicial ? "0" : "2.7189884940625848"), within(new BigDecimal("1e-12")));
        assertThat(resultado.at("/destinos/1/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal(usarInicial ? "0" : "1.2647326616141504"), within(new BigDecimal("1e-12")));
        assertThat(resultado.at("/destinos/2/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal(usarInicial ? "0" : "0.016278844323264742"), within(new BigDecimal("1e-12")));
        assertThat(putResponse(f.path + "/documento", f.token, salvar(f.documento, 3)).getStatusCode().value()).isEqualTo(409);
    }

    @ParameterizedTest
    @ValueSource(strings = {"FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE"})
    void parInicialParcialNaoCompletaComSecundariaEPermiteCorrigirRascunho(String campoInicial) throws Exception {
        var f = preparar();
        var registro = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        ((ObjectNode) registro.path("inicial")).set(campoInicial, medida("0", "kg/ha"));
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE"))
            ((ObjectNode) registro.path("secundaria")).set(campo, medida("2", "kg/ha"));
        var salvo = putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        assertThat(salvo.path("pendencias")).anyMatch(p -> p.path("mensagem").asText().contains("informe o valor inicial"));
        assertThat(postResponse(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);
        ((ObjectNode) registro.path("inicial")).set("OFF_FIELD_SURFACE", medida("0", "kg/ha"));
        ((ObjectNode) registro.path("inicial")).set("FIELD_SOIL_SURFACE", medida("0", "kg/ha"));
        assertThat(putOk(f.path + "/documento", f.token, salvar(f.documento, 2)).path("pendencias")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"negativo", "fracao", "kg", "escala", "idDuplicado"})
    void rejeitaValorOuUnidadeIncompativelSemAlterarRascunho(String caso) throws Exception {
        var f = preparar();
        var registro = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        var medida = medida("1", "kg/ha");
        if (caso.equals("negativo")) medida.put("valor", "-1");
        if (caso.equals("fracao") || caso.equals("kg")) medida.put("unidade", caso);
        if (caso.equals("escala")) medida.put("valor", "0.0000001");
        if (caso.equals("idDuplicado")) registro.put("id", f.documento.at("/etapas/0/entradas/0/id").asText());
        ((ObjectNode) registro.path("inicial")).set("AIR", medida);
        assertThat(putResponse(f.path + "/documento", f.token, salvar(f.documento, 1)).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(f.path, f.token).path("versao").asLong()).isEqualTo(1);
    }
    @Test
    void salvaERetomaResultadoManualIncompletoSemConverterAusenciaEmZero() throws Exception {
        var f = preparar();
        var resposta = putResponse(f.path + "/documento", f.token, salvar(f.documento, 1));
        assertThat(resposta.getStatusCode().value()).as(resposta.getBody()).isEqualTo(200);
        var salvo = body(resposta);
        var retomado = getOk(f.path, f.token);
        assertThat(retomado.path("documento")).isEqualTo(salvo.path("documento"));
        assertThat(retomado.path("pendencias")).anyMatch(p -> p.path("mensagem").asText().contains("Ar"));
        assertThat(retomado.path("documento").at("/etapas/0/entradas/0/pestLci/0/inicial").size()).isZero();
    }

    private Map<String, Object> salvar(ObjectNode documento, long versao) {
        return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
    @Test
    void protegeAutoriaConcorrenciaEIdempotenciaDoCadastroManual() throws Exception {
        var f = preparar();
        String outro = tokenUsuario("pest-outro@agricycle.local"), admin = tokenAdmin();
        var comando = salvar(f.documento, 1);
        assertThat(putResponse(f.path + "/documento", outro, comando).getStatusCode().value()).isEqualTo(404);
        assertThat(putResponse(f.path + "/documento", admin, comando).getStatusCode().value()).isEqualTo(403);
        var salvo = putOk(f.path + "/documento", f.token, comando);
        assertThat(putOk(f.path + "/documento", f.token, comando)).isEqualTo(salvo);
        assertThat(putResponse(f.path + "/documento", f.token, salvar(f.documento, 1)).getStatusCode().value()).isEqualTo(409);
        assertThat(getResponse(f.path, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getOk(f.path, admin).path("documento")).isEqualTo(salvo.path("documento"));
        assertThat(getOk("/api/trabalho/projetos/" + f.projeto + "/auditoria", f.token)).anyMatch(e -> e.path("acao").asText().equals("SALVAR_CICLO"));
    }

    @Test
    void distribuiAplicacoesPorTalhaoSemRatearProducaoConsolidada() throws Exception {
        var f = preparar(true);
        var documento = f.documento;
        var etapa = (ObjectNode) documento.at("/etapas/0");
        var entrada = (ObjectNode) etapa.at("/entradas/0");
        var pest = (ObjectNode) entrada.at("/pestLci/0");
        var inicial = (ObjectNode) pest.path("inicial");
        inicial.set("AIR", medida("0.05", "kg/ha"));
        inicial.set("FIELD_SOIL_SURFACE", medida("0.944", "kg/ha"));
        inicial.set("OFF_FIELD_SURFACE", medida("0.00562", "kg/ha"));
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", documento.path("talhaoIds").deepCopy());
        var recortes = etapa.putArray("recortes");
        int n = 0;
        for (var id : documento.path("talhaoIds")) {
            var copia = entrada.deepCopy().put("id", UUID.randomUUID().toString());
            ((ObjectNode) copia.at("/pestLci/0")).put("id", UUID.randomUUID().toString());
            if (n++ == 1) ((ObjectNode) copia.at("/pestLci/0/inicial/AIR")).put("valor", "0.1");
            recortes.addObject().put("talhaoId", id.asText()).put("declaracao", "INFORMADO").putArray("entradas").add(copia);
        }
        etapa.putArray("entradas");
        putOk(f.path + "/documento", f.token, salvar(documento, 1));
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var aplicacoes = resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").at("/snapshotAtual/resultado/aplicacoes");
        assertThat(aplicacoes).hasSize(2);
        assertThat(aplicacoes.get(0).at("/ar/quantidadeKg").decimalValue()).isEqualByComparingTo("0.05");
        assertThat(aplicacoes.get(1).at("/ar/quantidadeKg").decimalValue()).isEqualByComparingTo("0.1");
        assertThat(aplicacoes).allMatch(a -> a.at("/ar/quantidadeKgPorKgProduto").isNull());
        assertThat(aplicacoes).allSatisfy(a -> {
            assertThat(a.path("destinos")).hasSize(3).allMatch(d -> d.path("quantidadeKgPorKgProduto").isNull());
            assertThat(a.at("/destinos/0/quantidadeKg").decimalValue()).isCloseTo(new BigDecimal("0.9460203576683159"), within(new BigDecimal("1e-12")));
        });
        assertThat(previa.path("contribuicoes")).filteredOn(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI")).hasSize(8);
    }

    private ObjectNode medidaSc42(String celula) {
        return medida(IcvCalc.entrada("pest-sc42-mt", "BR - Calc!" + celula).toPlainString(), "kg/ha");
    }

    private void conferirLinhaIcvCalc(JsonNode destino, int linha) {
        IcvCalc.conferir("pest-sc42-mt", "BR - LCI!D" + linha, destino.required("quantidadeKgHa").decimalValue(), "1e-12");
        IcvCalc.conferir("pest-sc42-mt", "BR - LCI!E" + linha, destino.required("quantidadeKgPorKgProduto").decimalValue(), "1e-12");
    }

    private Fixture preparar() throws Exception {
        return preparar(false);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void retomaNaSegundaEtapaComSubstanciaPendenteInclusiveNoRecorte(boolean distribuida) throws Exception {
        var f = preparar(distribuida);
        var etapa = (ObjectNode) f.documento.at("/etapas/0");
        var anterior = etapa.deepCopy().put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU");
        anterior.putArray("entradas");
        if (distribuida) {
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", f.documento.path("talhaoIds"));
            var recortes = etapa.putArray("recortes");
            for (var id : f.documento.path("talhaoIds")) {
                var entrada = etapa.at("/entradas/0").deepCopy();
                ((ObjectNode) entrada).put("id", UUID.randomUUID().toString());
                ((ObjectNode) entrada.at("/pestLci/0")).put("id", UUID.randomUUID().toString());
                recortes.addObject().put("talhaoId", id.asText()).put("declaracao", "INFORMADO").putArray("entradas").add(entrada);
            }
            etapa.putArray("entradas");
        }
        f.documento.putArray("etapas").add(anterior).add(etapa);
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        assertThat(getOk(f.path, f.token).at("/pontoRetomada/subsecao").asText()).isEqualTo("ETAPA:" + etapa.path("id").asText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ilegivel", "ausente", "negativo", "maiorQueUm", "somaInvalida"})
    void falhaDeFatorPersistidoNaoDesfazConclusaoNemMotorIndependente(String caso) throws Exception {
        var f = preparar();
        var inicial = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0/inicial");
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE")) inicial.set(campo, medida("0.1", "kg/ha"));
        adicionarOperacoes(f.documento);
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        // Fixture de dado histórico ilegível; não existe comando público para corromper catálogo congelado.
        var contexto = (ObjectNode) objectMapper.readTree(fixtureJdbc.queryForObject("select contexto from revisoes where id = ?", String.class, UUID.fromString(f.revisao)));
        var fatores = (ObjectNode) contexto.path("fatoresRegionais");
        if (caso.equals("ausente")) fatores.remove("waterFactor");
        else fatores.put("waterFactor", switch (caso) {
            case "negativo" -> "-0.1";
            case "maiorQueUm" -> "1.1";
            case "somaInvalida" -> "0.5";
            default -> "ilegivel";
        });
        fixtureJdbc.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(f.revisao));
        var conclusao = postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(conclusao.at("/ciclo/estado").asText()).isEqualTo("CONCLUIDO");
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        assertThat(resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(resultadoDoMotor(previa.path("motores"), "CARBON_UPTAKE").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(previa.path("contribuicoes")).noneMatch(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI"));
        assertThat(previa.path("contribuicoes")).anyMatch(c -> c.path("motor").asText().equals("CARBON_UPTAKE"));
    }

    @Test
    void consultaLoteAnteriorSemAcrescentarAvaliacaoRetroativaPestLci() throws Exception {
        var f = preparar();
        f.documento.put("schemaVersao", 10).putArray("etapas");
        adicionarOperacoes(f.documento);
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        var conclusao = postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var antes = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var lote = (ObjectNode) conclusao.path("lote").deepCopy();
        lote.put("versaoGrafo", "mvp-operacoes-v1");
        for (String campo : List.of("versoesMotores", "versoesAdaptadores", "dependencias")) ((ObjectNode) lote.path(campo)).remove("PESTICIDAS_PESTLCI");
        UUID loteId = UUID.fromString(lote.path("id").asText());
        // Fixture do formato histórico, que a API atual não pode criar. A verificação é somente por HTTP.
        fixtureJdbc.update("update lotes_calculo set dados = ? where id = ?", lote.toString(), loteId);
        fixtureJdbc.update("delete from avaliacoes_aplicabilidade where lote_id = ? and motor = ?", loteId, "PESTICIDAS_PESTLCI");
        var depois = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        assertThat(depois.path("motores")).noneMatch(m -> m.path("motor").asText().equals("PESTICIDAS_PESTLCI"));
        assertThat(depois.path("contribuicoes")).isEqualTo(antes.path("contribuicoes"));
        assertThat(depois.path("capacidadesNaoIntegradas")).anyMatch(c -> c.asText().contains("PestLCI não avaliado"));
        var historico = getOk(f.path + "/resultados", f.token);
        assertThat(historico.get(0).path("versaoGrafo").asText()).isEqualTo("mvp-operacoes-v1");
        assertThat(historico.get(0).path("avaliacoes")).noneMatch(a -> a.path("motor").asText().equals("PESTICIDAS_PESTLCI"));
    }

    @Test
    void confereSc65PublicadoSemContarFolhasOuForaDoCampoDuasVezes() throws Exception {
        var f = preparar();
        var registro = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0");
        registro.put("substancia", "SC65 Pooideae Hrb-post").put("cas", "").put("fonte", "Nemecek 2022, tabela 3; DTU NoBufferRes!66");
        var inicial = (ObjectNode) registro.path("inicial");
        inicial.set("AIR", medida("0.1", "kg/ha"));
        inicial.set("FIELD_SOIL_SURFACE", medida("0.667104385", "kg/ha").put("escala", 12));
        inicial.set("OFF_FIELD_SURFACE", medida("0.010527486", "kg/ha").put("escala", 12));
        inicial.set("LEAF_SURFACE", medida("0.222368128", "kg/ha").put("escala", 12));
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        // Fixture controlada: a API não permite substituir o catálogo por defaults DTU.
        var contexto = (ObjectNode) objectMapper.readTree(fixtureJdbc.queryForObject("select contexto from revisoes where id = ?", String.class, UUID.fromString(f.revisao)));
        ((ObjectNode) contexto.path("fatoresRegionais")).put("agriculturalSoilFactor", "0.4").put("naturalVegetationFactor", "0.58").put("waterFactor", "0.02").put("soilPh", "ilegivel");
        fixtureJdbc.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(f.revisao));
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var aplicacao = resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").at("/snapshotAtual/resultado/aplicacoes/0");
        assertThat(aplicacao.at("/destinos/0/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.6713153794"), within(new BigDecimal("1e-12")));
        assertThat(aplicacao.at("/destinos/1/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.00610594188"), within(new BigDecimal("1e-12")));
        assertThat(aplicacao.at("/destinos/2/quantidadeKgHa").decimalValue()).isCloseTo(new BigDecimal("0.00021054972"), within(new BigDecimal("1e-12")));
        assertThat(aplicacao.at("/projecoesLegadas/0").has("quantidadeKgHa")).isFalse();
        assertThat(aplicacao.at("/inicial/LEAF_SURFACE/valor").asText()).isEqualTo("0.222368128");
        var contribuicoes = java.util.stream.StreamSupport.stream(previa.path("contribuicoes").spliterator(), false)
                .filter(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI")).toList();
        assertThat(contribuicoes).hasSize(4);
        assertThat(contribuicoes.stream().map(c -> c.path("quantidadeAbsoluta").decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isCloseTo(new BigDecimal("1.555263742"), within(new BigDecimal("1e-12")));
    }

    @Test
    void consultaSnapshotV1SemRecalcularDestinosOuRemoverBloqueioHistorico() throws Exception {
        var f = preparar();
        var inicial = (ObjectNode) f.documento.at("/etapas/0/entradas/0/pestLci/0/inicial");
        for (String campo : List.of("AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE")) inicial.set(campo, medida("0.1", "kg/ha"));
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        var conclusao = postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var antigo = (ObjectNode) resultadoDoMotor(previa.path("motores"), "PESTICIDAS_PESTLCI").path("snapshotAtual").deepCopy();
        String v1 = "pestlci-manual-workbook-v1";
        antigo.put("versaoMotor", v1);
        antigo.putObject("adaptacao").put("versaoAdaptador", v1).put("codigoBloqueio", "MAPEAMENTO_PESTLCI_PENDENTE");
        ((ObjectNode) antigo.at("/resultado/aplicacoes/0")).remove("destinos");
        ((ObjectNode) antigo.path("resultado")).put("aviso", "Destinos pendentes na versão original.");
        var lote = (ObjectNode) conclusao.path("lote").deepCopy();
        for (String campo : List.of("versoesMotores", "versoesAdaptadores")) ((ObjectNode) lote.path(campo)).put("PESTICIDAS_PESTLCI", v1);
        // Fixture de formato v1, não mais produzido pela API. Consulta e asserções pela fronteira HTTP.
        UUID snapshotId = UUID.fromString(antigo.path("id").asText());
        fixtureJdbc.update("update snapshots_motor set dados = ? where id = ?", antigo.toString(), snapshotId);
        fixtureJdbc.update("update lotes_calculo set dados = ? where id = ?", lote.toString(), UUID.fromString(lote.path("id").asText()));
        fixtureJdbc.update("delete from contribuicoes_resultado where snapshot_id = ?", snapshotId);
        var ar = (ObjectNode) java.util.stream.StreamSupport.stream(previa.path("contribuicoes").spliterator(), false)
                .filter(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI") && c.path("compartimento").asText().equals("AR")).findFirst().orElseThrow().deepCopy();
        ar.put("versaoMotor", v1).put("versaoAdaptador", v1).put("versaoMapeamento", "pestlci-ar-direto-v1");
        fixtureJdbc.update("insert into contribuicoes_resultado (id, snapshot_id, dados) values (?, ?, ?)", UUID.fromString(ar.path("id").asText()), snapshotId, ar.toString());
        var depois = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        var snapshot = resultadoDoMotor(depois.path("motores"), "PESTICIDAS_PESTLCI").path("snapshotAtual");
        assertThat(snapshot.path("versaoMotor").asText()).isEqualTo(v1);
        assertThat(snapshot.path("resultado")).isEqualTo(antigo.path("resultado"));
        assertThat(depois.path("bloqueiosPublicacao")).anyMatch(b -> b.asText().equals("MAPEAMENTO_PESTLCI_PENDENTE"));
        assertThat(depois.path("contribuicoes")).filteredOn(c -> c.path("motor").asText().equals("PESTICIDAS_PESTLCI")).singleElement()
                .satisfies(c -> assertThat(c.path("versaoMapeamento").asText()).isEqualTo("pestlci-ar-direto-v1"));
    }

    private void adicionarOperacoes(ObjectNode documento) {
        documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "RESUMIDO", "modoAlocacao", "SIMPLES",
                "resumo", Map.of("id", UUID.randomUUID(), "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0.20", "fonte", "Fixture de motor independente"), "operacoes", List.of())));
    }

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
