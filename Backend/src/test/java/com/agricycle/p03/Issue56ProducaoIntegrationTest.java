package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Seams aprovadas: HTTP real, persistência H2 descartável e resultados observáveis. */
class Issue56ProducaoIntegrationTest extends IntegrationTestSupport {
    record Caso(String token, JsonNode ciclo, String revisaoId) { String caminho() { return "/api/trabalho/ciclos/" + ciclo.path("id").asText(); } }

    @Test
    void modoAutomaticoIgnoraFracoesGuardadasSemApagarMetadados() throws Exception {
        var caso = preparar("maize");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("50", "%")));
        a.putObject("origens").put("fracaoMateriaSecaManual", "Laudo histórico");
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        var salvo = salvar(caso, documento);
        var consulta = motor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CARBON_UPTAKE");
        assertThat(consulta.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("MATERIA_SECA_EFETIVA"); assertThat(r.at("/origem/valor").asText()).isEqualTo("0.87"); });
        assertThat(salvo.at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEqualTo("50");
        assertThat(salvo.at("/documento/contextoAmbiental/origens/fracaoMateriaSecaManual").asText()).isEqualTo("Laudo histórico");
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
    }
    private JsonNode salvar(Caso caso, ObjectNode documento) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        return putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", documento, "versaoEsperada", atual.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }

    @Test
    void ajusteSelecionadoVazioPermanecePendenteNosTresConsumidores() throws Exception {
        var caso = preparar("maize");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.withObject("/personalizacaoProducao").put("ativo", true).putArray("campos").add("fracaoMateriaSecaManual");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) {
            assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
                assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaManual");
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
                assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_CICLO");
            });
        }
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void migracaoExplicitaMesmoNoSchema11PreservaIncompletosPhEIdempotencia() throws Exception {
        var caso = preparar("maize", false);
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.putObject("origens").put("fracaoMateriaSecaManual", "Laudo anterior incompleto");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0", "fracao")));
        var solo = ((ObjectNode) documento.path("etapas").get(0)).putObject("solo").put("ph", "7.1");
        solo.putObject("personalizacao").put("ativo", false).putArray("campos").add("ph");
        var salvo = salvar(caso, documento);
        var comando = Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isTrue();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/campos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\",\"fracaoCarbonoMateriaSeca\"]");
        assertThat(migrado.at("/documento/contextoAmbiental/fracaoMateriaSecaManual")).isEqualTo(a.path("fracaoMateriaSecaManual"));
        assertThat(migrado.at("/documento/contextoAmbiental/origens/fracaoMateriaSecaManual").asText()).isEqualTo("Laudo anterior incompleto");
        assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void backupInativoNaoDesatualizaECarbonoAtivoAfetaSomenteRemocao() throws Exception {
        var caso = preparar("maize");
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(motor(calculos, "CARBON_UPTAKE").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(motor(calculos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        a.withObject("/personalizacaoProducao").put("ativo", true).putArray("campos").add("fracaoCarbonoMateriaSeca");
        salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(motor(calculos, "CARBON_UPTAKE").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(motor(calculos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token()).path("contribuicoes")).noneMatch(c -> "CARBON_UPTAKE".equals(c.path("motor").asText()));
    }

    @Test
    void clienteSchema11AnteriorNaoApagaControlePersistido() throws Exception {
        var caso = preparar("maize");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        ((ObjectNode) documento.path("contextoAmbiental")).remove("personalizacaoProducao");
        var comando = Map.of("documento", documento, "versaoEsperada", 2, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID());
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), comando).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(caso.ciclo());
    }

    @Test
    void migracaoDeCampoRestantePreservaModoExplicitamenteDesativado() throws Exception {
        var caso = preparar("maize"); ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        var modo = a.withObject("/personalizacaoProducao"); modo.putArray("campos").add("fracaoMateriaSecaManual"); modo.putArray("camposConvertidos").add("fracaoMateriaSecaManual");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        var salvo = salvar(caso, documento);
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/camposConvertidos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\",\"fracaoCarbonoMateriaSeca\"]");
        assertThat(migrado.at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEmpty();
        assertThat(motor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CARBON_UPTAKE").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
    }

    @Test
    void culturaSemReferenciaIgnoraBackupInativoEUsaSomenteDadoNecessarioExplicito() throws Exception {
        var caso = preparar("cana-de-acucar");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("0.3", "fracao")));
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
            assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaNecessaria");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        a.set("fracaoMateriaSecaNecessaria", objectMapper.valueToTree(medida("0", "fracao")));
        salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
            assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaNecessaria");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        a.set("fracaoMateriaSecaNecessaria", objectMapper.valueToTree(medida("20", "%")));
        var salvo = salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
            assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaNecessaria");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("0.20");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO");
        });
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("2090.000000");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEqualTo("0.3");
    }

    @Test
    void producaoFrescaSemCitacaoUsaCatalogoCongeladoSemExecutarNaConsulta() throws Exception {
        var caso = preparar("maize");
        var requisitos = motor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CARBON_UPTAKE");
        assertThat(requisitos.path("requisitos")).noneMatch(r -> r.path("codigo").asText().startsWith("FONTE_"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        var concluido = postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", caso.ciclo().path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
        assertThat(concluido.at("/ciclo/estado").asText()).isEqualTo("CONCLUIDO");
    }
    @Test
    void fracaoCompartilhadaInvalidaSomenteConsumidoresERecalculaNumerosConhecidos() throws Exception {
        var caso = preparar("maize"); var documento = completo(caso);
        var salvo = salvar(caso, documento); concluir(caso, salvo);
        var original = getOk(caso.caminho() + "/resultados", caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong() + 1, "chaveIdempotente", UUID.randomUUID()));
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("50", "%")));
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("ATUAL");
        a.withObject("/personalizacaoProducao").put("ativo", true);
        salvo = salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("DESATUALIZADO");
        for (String codigo : List.of("AMONIA", "NO2", "FOSFORO_AGUA", "CO2_FOSSIL", "LUC_BRLUC")) assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(original);
        concluir(caso, salvo);
        var lotes = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(lotes).hasSize(2);
        var ultimo = lotes.get(1).path("snapshots");
        assertThat(motor(ultimo, "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("5225.000000");
        assertThat(motor(ultimo, "NITRATE_LEACHING").at("/adaptacao/entrada/fracaoMateriaSecaManual").decimalValue()).isEqualByComparingTo("0.5");
        assertThat(motor(ultimo, "METAIS_PESADOS").at("/resultado/rendimentoMateriaSecaKgHaAno").decimalValue()).isEqualByComparingTo("1500");
        assertThat(motor(ultimo, "METAIS_PESADOS").at("/resultado/retiradaColheitaMgHaAno/cd").decimalValue()).isEqualByComparingTo("150");
    }
    @Test
    void copiaCorretivaPreservaModosBackupsCatalogoEOficialSemCopiarResultados() throws Exception {
        var caso = preparar("maize"); var documento = completo(caso);
        var a = (ObjectNode) documento.path("contextoAmbiental");
        var nitrogenio = a.putObject("personalizacaoNitrogenio").put("ativo", false); nitrogenio.putArray("campos"); nitrogenio.putArray("camposConvertidos").add("fracaoAreaRenovadaAnualmente");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.withObject("/origens").put("fracaoMateriaSecaManual", "Laudo incompleto preservado");
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual");
        a.withObject("/personalizacaoProducao").putArray("camposConvertidos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        var salvo = salvar(caso, documento); concluir(caso, salvo);
        String revisaoPath = "/api/trabalho/revisoes/" + caso.revisaoId();
        var pronta = getOk(revisaoPath + "/prontidao", caso.token());
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(revisaoPath + "/finalizacao", caso.token(), Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var revisao = getOk(revisaoPath, caso.token());
        String inventarioPath = "/api/trabalho/inventarios/" + revisao.path("inventarioId").asText();
        var inventario = getOk(inventarioPath, caso.token());
        var copia = postOk(inventarioPath + "/revisoes", caso.token(), Map.of("origemRevisaoId", caso.revisaoId(), "versaoEsperada", inventario.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", caso.token()).path("ciclos").get(0);
        var documentoCopiado = (ObjectNode) copiado.path("documento").deepCopy();
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/campos").toString()).isEqualTo("[\"soloErodidoMedidoKgHaAno\"]");
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/camposConvertidos")).extracting(JsonNode::asText)
                .containsExactly("soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "fatorPraticaConservacionista", "rErosividade", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais");
        ((ObjectNode) documentoCopiado.at("/erosao/consolidada")).remove("personalizacao");
        assertThat(documentoCopiado.at("/erosao/consolidada/dadosNecessarios").isObject()).isTrue();
        assertThat(documentoCopiado.at("/erosao/consolidada/dadosNecessarios")).isEmpty();
        ((ObjectNode) documentoCopiado.at("/erosao/consolidada")).remove("dadosNecessarios");
        assertThat(documentoCopiado).isEqualTo(salvo.path("documento"));
        assertThat(copiado.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(copia.at("/revisao/contexto/catalogos")).isEqualTo(revisao.at("/contexto/catalogos"));
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(revisaoPath + "/resultado-finalizado", caso.token())).isEqualTo(oficial);
        assertThat(postResponse(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong() + 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }
    private void concluir(Caso caso, JsonNode ciclo) throws Exception {
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
    }
    /** Fixture agrícola já exercitada por Issue37, com citação preservada somente nas outras famílias. */
    private ObjectNode completo(Caso caso) {
        ObjectNode doc = caso.ciclo().path("documento").deepCopy(); var a = (ObjectNode) doc.path("contextoAmbiental");
        a.put("tipoSoloOrganico", "SELECT"); var origens = a.putObject("origens").put("tipoSoloOrganico", "Fixture agrícola");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"}, new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"}, new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"}, new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"}, new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) {
            a.set(dado[0], objectMapper.valueToTree(medida(dado[1], dado[2]))); origens.put(dado[0], "Fixture agrícola independente Issue37");
        }
        var queima = doc.putObject("queima").put("modo", "CONSOLIDADA"); queima.putArray("recortes"); queima.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Fixture agrícola");
        doc.putObject("contextoCarbono").putObject("lucBrluc").set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        var erosao = doc.putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes"); var e = erosao.putObject("consolidada"); e.set("soloErodidoMedidoKgHaAno", objectMapper.valueToTree(medida("1000", "kg solo/ha/ano"))); e.putObject("origens").put("soloErodidoMedidoKgHaAno", "Fixture anual independente Issue37");
        var metais = doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).put("fontePeriodo", "Fixture anual independente Issue37"); metais.set("teoresColheita", teores("mg/kg MS", "0.1"));
        ((ObjectNode) doc.at("/etapas/0/entradas/0")).set("quantidade", objectMapper.valueToTree(medida("1000", "kg/ha")));
        ((ObjectNode) doc.at("/etapas/0/entradas/0")).putObject("metais").set("teores", teores("mg/kg produto", "1"));
        return doc;
    }
    private JsonNode teores(String unidade, String valor) { return objectMapper.valueToTree(Map.of("unidade", unidade, "fonte", "Fixture independente Issue30", "valores", Map.of("cd", valor, "cu", valor, "pb", valor, "cr", valor, "hg", valor, "as", valor))); }
    private JsonNode motor(JsonNode itens, String codigo) { for (var item : itens) if (codigo.equals(item.path("motor").asText())) return item; throw new AssertionError(codigo + " ausente: " + itens); }
    private Caso preparar(String cultura) throws Exception { return preparar(cultura, true); }
    private Caso preparar(String cultura, boolean controle) throws Exception {
        String token = tokenUsuario("producao56-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Produção", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Produção", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(), "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of("nome", "Safra produção", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 11).put("nome", "Ciclo produção").put("culturaCodigo", cultura).put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha"))); documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").putObject("personalizacaoProducao").put("ativo", false).putArray("campos");
        if (!controle) ((ObjectNode) documento.path("contextoAmbiental")).remove("personalizacaoProducao");
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha"))); entrada.putObject("mineral").put("grupo", "UREA");
        ciclo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, Map.of("documento", documento, "versaoEsperada", 1, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
        return new Caso(token, ciclo, revisao);
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
}
