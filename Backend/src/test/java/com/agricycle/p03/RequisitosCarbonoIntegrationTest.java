package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Diagnóstico e execução pela fronteira HTTP; oráculos literais da #28. */
class RequisitosCarbonoIntegrationTest extends IntegrationTestSupport {
    @Test
    void consultaTresCalculosSemEfeitosEConcluiComOsMesmosNumeros() throws Exception {
        var caso = preparar();
        caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA")
                .putObject("origens").put("baseProducao", "Pesagem fresca");
        var luc = caso.documento().putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("1.25", "tCO2/ha/ano")));
        luc.put("fonteLuc", "Cenário de regressão").put("periodoBrluc", "2000-2020")
                .put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso");
        salvar(caso);
        var antes = getOk(caso.caminho(), caso.token());
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        for (String motor : List.of("CARBON_UPTAKE", "CO2_FOSSIL", "LUC_BRLUC")) {
            var calculo = resultadoDoMotor(consulta.path("calculos"), motor);
            assertThat(calculo.path("cobertura").asText()).as(motor).isEqualTo("DISPONIVEL");
            assertThat(calculo.path("situacaoDados").asText()).as(calculo.toPrettyString()).isEqualTo("SUFICIENTES");
            assertThat(calculo.path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        }
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(antes);
        assertThat(getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token())).isEqualTo(revisao);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots");
        assertThat(resultadoDoMotor(snapshots, "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
        assertThat(resultadoDoMotor(snapshots, "CO2_FOSSIL").at("/resultado/co2FossilKg").decimalValue()).isEqualByComparingTo("146.666667");
        assertThat(resultadoDoMotor(snapshots, "LUC_BRLUC").at("/resultado/co2LucKgTalhaoAno").decimalValue()).isEqualByComparingTo("2500.000000");
    }
    @Test
    void capturaSemCitacaoNaoMisturaPendenciasDaTaxaExternaLuc() throws Exception {
        var caso = preparar();
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("50", "%")));
        var carbono = caso.documento().putObject("contextoCarbono");
        carbono.set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        carbono.putObject("lucBrluc").set("taxa", objectMapper.valueToTree(medida("1.25", "tCO2/ha/ano")));
        salvar(caso);
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        var captura = resultadoDoMotor(consulta.path("calculos"), "CARBON_UPTAKE");
        assertThat(captura.path("requisitos")).noneMatch(r -> r.path("codigo").asText().startsWith("FONTE_"));
        assertThat(captura.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        var luc = resultadoDoMotor(consulta.path("calculos"), "LUC_BRLUC");
        for (var codigo : List.of("FONTE_LUC", "PERIODO_LUC", "PRODUTO_LUC", "GEOGRAFIA_LUC"))
            assertThat(requisito(luc, codigo).path("situacao").asText()).isEqualTo("AUSENTE");
        assertThat(resultadoDoMotor(consulta.path("calculos"), "CO2_FOSSIL").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots");
        assertThat(snapshots).noneMatch(n -> "LUC_BRLUC".equals(n.path("motor").asText()));
        assertThat(resultadoDoMotor(snapshots, "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("4400.000000");
        assertThat(resultadoDoMotor(snapshots, "CO2_FOSSIL").at("/resultado/co2FossilKg").decimalValue()).isEqualByComparingTo("146.666667");
    }

    @Test
    void zeroPreservaValorManualEExplicaReferenciasSemPedirMetadadosLuc() throws Exception {
        var caso = preparar();
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.putObject("origens").put("baseProducao", "Pesagem");
        ambiente.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("0", "fracao")));
        var carbono = caso.documento().putObject("contextoCarbono");
        carbono.set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0", "fracao")));
        carbono.putObject("lucBrluc").set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        salvar(caso);
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        var captura = resultadoDoMotor(consulta.path("calculos"), "CARBON_UPTAKE");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEqualTo("0");
        assertThat(requisito(captura, "MATERIA_SECA_EFETIVA").at("/origem/valor").asText()).isEqualTo("0.87");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/contextoCarbono/fracaoCarbonoMateriaSeca/valor").asText()).isEqualTo("0");
        assertThat(requisito(captura, "CARBONO_EFETIVO").at("/origem/valor").asText()).isEqualTo("0.475");
        assertThat(captura.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        var luc = resultadoDoMotor(consulta.path("calculos"), "LUC_BRLUC");
        assertThat(luc.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(luc.path("requisitos")).noneMatch(n -> "FONTE_LUC".equals(n.path("codigo").asText()));
    }

    @Test
    void classificacaoManualColetaQuantidadeDensidadeComposicaoEFontesDaMesmaEntrada() throws Exception {
        var caso = preparar();
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/entradas/0");
        entrada.put("produto", "Mistura não catalogada");
        entrada.set("quantidade", objectMapper.valueToTree(medida("", "L/ha")));
        entrada.putObject("co2Fossil").put("tipo", "UREIA").put("fonte", "");
        salvar(caso);
        var co2 = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CO2_FOSSIL");
        for (var codigo : List.of("QUANTIDADE_CO2", "DENSIDADE_CO2", "FONTE_CLASSIFICACAO_CO2", "N_CO2", "P_CO2", "K_CO2", "FONTE_COMPOSICAO_CO2")) {
            var requisito = requisito(co2, codigo);
            assertThat(requisito.path("situacao").asText()).as(codigo).isEqualTo("AUSENTE");
            assertThat(requisito.at("/destino/entradaId")).isEqualTo(entrada.path("id"));
        }
        assertThat(co2.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void composicaoManualIlegivelPreservadaJuntoDoCatalogoNaoAnunciaDadosSuficientes() throws Exception {
        var caso = preparar();
        ((ObjectNode) caso.documento().at("/etapas/0/entradas/0/mineral")).putObject("composicaoManual")
                .put("percentualN", "ilegível").put("percentualP2o5", "0").put("percentualK2o", "0").put("fonte", "Registro anterior");
        salvar(caso);
        var co2 = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CO2_FOSSIL");
        assertThat(co2.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(requisito(co2, "N_MANUAL_PRESERVADO_CO2").at("/destino/campo").asText()).isEqualTo("mineral.composicaoManual.percentualN");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void referenciaManualNosTresModosPreservaEscoposEHistorico(int modo) throws Exception {
        var caso = preparar(modo);
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("50", "%")));
        ambiente.putObject("origens").put("baseProducao", "Pesagem").put("fracaoMateriaSecaManual", "Laudo de matéria seca");
        salvar(caso);
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(resultadoDoMotor(consulta.path("calculos"), "CARBON_UPTAKE").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(resultadoDoMotor(consulta.path("calculos"), "CO2_FOSSIL").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        if (modo == 2) assertThat(resultadoDoMotor(consulta.path("calculos"), "CO2_FOSSIL").path("requisitos"))
                .filteredOn(r -> "QUANTIDADE_CO2".equals(r.path("codigo").asText())).hasSize(2)
                .allSatisfy(r -> assertThat(r.at("/destino/talhaoId").asText()).isNotBlank());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(resultadoDoMotor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("5225.000000");
        assertThat(resultadoDoMotor(lote.path("snapshots"), "CO2_FOSSIL").at("/resultado/co2FossilKg").decimalValue()).isEqualByComparingTo("146.666667");
        var historico = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(historico.path("calculos")).allSatisfy(c -> assertThat(c.path("cobertura").asText()).isEqualTo("HISTORICO_PRESERVADO"));
        var comando = Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID());
        var recalculado = postOk(caso.caminho() + "/recalculos", caso.token(), comando);
        assertThat(postOk(caso.caminho() + "/recalculos", caso.token(), comando)).isEqualTo(recalculado);
        var depois = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(depois.get(0)).isEqualTo(lote);
        assertThat(depois.get(1).path("snapshots")).noneMatch(n -> Set.of("CARBON_UPTAKE", "CO2_FOSSIL").contains(n.path("motor").asText()));
    }

    @Test
    void recorteFossilSemFonteNaoPublicaSubtotalNemOcultaOutraPendencia() throws Exception {
        var caso = preparar(2);
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.putObject("origens").put("baseProducao", "Pesagem");
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/recortes/1/entradas/0");
        entrada.putObject("co2Fossil").put("tipo", "UREIA").put("fonte", "");
        salvar(caso);
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        var co2 = resultadoDoMotor(consulta.path("calculos"), "CO2_FOSSIL");
        assertThat(requisito(co2, "FONTE_CLASSIFICACAO_CO2").at("/destino/talhaoId")).isEqualTo(caso.documento().at("/etapas/0/recortes/1/talhaoId"));
        assertThat(co2.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots");
        assertThat(snapshots).noneMatch(n -> "CO2_FOSSIL".equals(n.path("motor").asText()));
        assertThat(resultadoDoMotor(snapshots, "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
    }

    @Test
    void culturaSemPerfilEAplicacaoNaoOcorridaNaoViraramZeroOuReferenciaInventada() throws Exception {
        var caso = preparar();
        caso.documento().put("culturaCodigo", "cana-de-acucar");
        caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").putObject("origens").put("baseProducao", "Pesagem");
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/entradas/0");
        entrada.put("declaracao", "NAO_OCORREU");
        entrada.set("quantidade", objectMapper.valueToTree(medida("", "kg/ha")));
        salvar(caso);
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(requisito(resultadoDoMotor(consulta.path("calculos"), "CARBON_UPTAKE"), "MATERIA_SECA_EFETIVA").path("situacao").asText()).isEqualTo("AUSENTE");
        assertThat(resultadoDoMotor(consulta.path("calculos"), "CO2_FOSSIL").path("aplicabilidade").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(resultadoDoMotor(consulta.path("calculos"), "LUC_BRLUC").path("aplicabilidade").asText()).isEqualTo("INDETERMINADA");
        assertThat(requisito(resultadoDoMotor(consulta.path("calculos"), "LUC_BRLUC"), "TAXA_LUC").at("/origem/valor").asText()).isEmpty();
    }
    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void quantidadeFossilComPrecisaoExcedidaPermanecePendenteNoMesmoCampo(int modo) throws Exception {
        var caso = preparar(modo);
        var entrada = (ObjectNode) caso.documento().at(modo == 0 ? "/etapas/0/entradas/0" : "/etapas/0/recortes/0/entradas/0");
        entrada.set("quantidade", objectMapper.valueToTree(Map.of("valor", "100.123", "unidade", "kg/ha", "escala", 2)));
        salvar(caso);
        var co2 = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CO2_FOSSIL");
        assertThat(co2.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(co2.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
            assertThat(r.at("/destino/campo").asText()).isEqualTo("quantidade.valor");
            assertThat(r.at("/destino/entradaId")).isEqualTo(entrada.path("id"));
        });
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }
    private JsonNode requisito(JsonNode calculo, String codigo) {
        for (var item : calculo.path("requisitos")) if (codigo.equals(item.path("codigo").asText())) return item;
        throw new AssertionError("Requisito ausente: " + codigo + " em " + calculo.toPrettyString());
    }
    private Caso preparar() throws Exception { return preparar(0); }
    private Caso preparar(int modo) throws Exception {
        String token = tokenUsuario("luc28-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "LUC", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda LUC", "areaTotal", "10", "areaProdutiva", "10", "talhoes", modo == 0 ? List.of() : List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "5")),
                        "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "LUC anual", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                        "modoTerritorial", modo == 0 ? "SEM_TALHOES" : "COM_TALHOES", "talhaoIds", modo == 0 ? List.of() : fazenda.path("talhoes").findValuesAsText("id"), "condicaoClimatica", "WARM",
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
        if (modo > 0) {
            var ids = fazenda.path("talhoes").findValuesAsText("id");
            doc.set("talhaoIds", objectMapper.valueToTree(ids));
            var areas = doc.putArray("areasTalhoes");
            ids.forEach(id -> areas.addObject().put("talhaoId", id).set("area", objectMapper.valueToTree(medida("1", "ha"))));
            if (modo == 2) {
                doc.set("producao", objectMapper.valueToTree(medida("", "t")));
                var parcelas = doc.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
                ids.forEach(id -> parcelas.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("3", "t"))));
                etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", objectMapper.valueToTree(ids));
                etapa.putArray("entradas");
                var recortes = etapa.putArray("recortes");
                ids.forEach(id -> recortes.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").putArray("entradas").add(entrada.deepCopy().put("id", UUID.randomUUID().toString())));
            }
        }
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private void salvar(Caso caso) throws Exception {
        putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(),
                "versaoEsperada", 1, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private record Caso(String token, String revisaoId, String caminho, ObjectNode documento) { }
}
