package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** Seams aprovadas: HTTP real, H2 descartável e resultados públicos. */
class Issue57AplicacoesIntegrationTest extends IntegrationTestSupport {
    record Caso(String token, String revisao, String caminho, ObjectNode documento) { }

    @Test
    void grafiaDecimalEquivalenteDeDoseComposicaoEDensidadeMantemResultadosAtuais() throws Exception {
        var c = preparar(); var e = entrada(c, "Mistura original", "FERTILIZANTE_MINERAL", "100", "L/ha");
        var mineral = e.putObject("mineral").put("grupo", "UREA").put("densidadeKgM3", "1000");
        var npk = mineral.putObject("composicaoManual").put("percentualN", "45").put("percentualP2o5", "0").put("percentualK2o", "0");
        e.putObject("co2Fossil").put("tipo", "UREIA"); salvar(c); concluir(c);
        var salvo = getOk(c.caminho(), c.token()); postOk(c.caminho() + "/reabertura", c.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        ((ObjectNode) e.path("quantidade")).put("valor", "100.0"); mineral.put("densidadeKgM3", "1000.0"); npk.put("percentualN", "45.0").put("percentualP2o5", "0.0").put("percentualK2o", "0.0"); salvar(c);
        var req = getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos");
        for (var nome : List.of("AMONIA", "NO2", "CO2_FOSSIL")) assertThat(motor(req, nome).path("situacaoResultado").asText()).as(nome).isEqualTo("ATUAL");
    }

    @Test
    void migracaoPreservaDeselecaoExplicitaSemMarcador() throws Exception {
        var c = preparar(); var v = entrada(c, "Vinhaça", "VINHACA", "120", "m3/ha").putObject("vinhaca").put("origemTeorN", "MANUAL").put("nitrogenioTotalKgNM3", "").put("fonte", "Histórico");
        v.putObject("personalizacao").put("ativo", false).putArray("campos"); var salvo = salvar(c);
        var migrado = postOk(c.caminho() + "/migracao", c.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/etapas/0/entradas/0/vinhaca/personalizacao/campos")).isEmpty();
        assertThat(migrado.at("/documento/etapas/0/entradas/0/vinhaca/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/etapas/0/entradas/0/vinhaca/fonte").asText()).isEqualTo("Histórico");
    }

    @Test
    void insumoClassificadoSemFonteFossilNaoInvalidaCo2AoMudarComposicaoOuDose() throws Exception {
        var c = preparar();
        var e = entrada(c, "Mistura sem carbono fóssil", "FERTILIZANTE_MINERAL", "100", "kg/ha");
        var npk = e.putObject("mineral").put("grupo", "UREA").putObject("composicaoManual").put("percentualN", "45").put("percentualP2o5", "0").put("percentualK2o", "0");
        e.putObject("co2Fossil").put("tipo", "NAO_FONTE_CO2_FOSSIL");
        entrada(c, "Calcário", "CORRETIVO", "1000", "kg").putObject("co2Fossil").put("tipo", "CALCARIO_NAO_DOLOMITICO");
        salvar(c); concluir(c); var salvo = getOk(c.caminho(), c.token());
        postOk(c.caminho() + "/reabertura", c.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        npk.put("percentualN", "10"); ((ObjectNode) e.path("quantidade")).put("valor", "300"); salvar(c);
        var calculos = getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos");
        assertThat(motor(calculos, "CO2_FOSSIL").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(motor(calculos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
    }

    @Test
    void migracaoIdempotenteCopiaECliente11PreservamAjusteIncompletoEFontesHistoricas() throws Exception {
        var c = preparar(); var e = entrada(c, "Vinhaça", "VINHACA", "120", "m3/ha");
        var antigo = e.putObject("vinhaca").put("origemTeorN", "MANUAL").put("nitrogenioTotalKgNM3", "").put("fonte", "Registro antigo incompleto");
        var salvo = salvar(c); var comando = Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(c.caminho() + "/migracao", c.token(), comando);
        var v = migrado.at("/documento/etapas/0/entradas/0/vinhaca");
        assertThat(v.path("fonte")).isEqualTo(antigo.path("fonte"));
        assertThat(v.at("/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(v.at("/personalizacao/campos").toString()).isEqualTo("[\"nitrogenioTotalKgNM3\"]");
        assertThat(v.path("nitrogenioTotalKgNM3").asText()).isEmpty();
        assertThat(postOk(c.caminho() + "/migracao", c.token(), comando)).isEqualTo(migrado);
        assertThat(postOk(c.caminho() + "/migracao", c.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        ObjectNode clienteAntigo = migrado.path("documento").deepCopy();
        ((ObjectNode) clienteAntigo.at("/etapas/0/entradas/0/vinhaca")).remove("personalizacao");
        assertThat(putResponse(c.caminho() + "/documento", c.token(), Map.of("documento", clienteAntigo, "versaoEsperada", migrado.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        c.documento().set("etapas", migrado.at("/documento/etapas").deepCopy());
        ((ObjectNode) c.documento().at("/etapas/0/entradas/0/vinhaca/personalizacao")).put("ativo", false);
        salvo = salvar(c);
        var revisao = getOk("/api/trabalho/revisoes/" + c.revisao(), c.token());
        var destino = postOk("/api/trabalho/revisoes/" + c.revisao() + "/ciclos", c.token(), Map.of("versaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = postOk("/api/trabalho/ciclos/" + destino.path("id").asText() + "/copiar-etapa", c.token(), Map.of("origemCicloId", salvo.path("id").asText(), "origemVersaoEsperada", salvo.path("versao").asLong(), "etapaId", c.documento().at("/etapas/0/id").asText(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        assertThat(copiado.at("/documento/etapas/0/entradas/0/vinhaca")).isEqualTo(salvo.at("/documento/etapas/0/entradas/0/vinhaca"));
        assertThat(copiado.at("/documento/etapas/0/entradas/0/id")).isNotEqualTo(e.path("id"));
        assertThat(getOk(c.caminho() + "/resultados", c.token())).isEmpty();
        assertThat(getOk("/api/trabalho/ciclos/" + destino.path("id").asText() + "/resultados", c.token())).isEmpty();
    }

    @Test
    void tanNaoDeduzNitrogenioTotalEDadoManualSemCitacaoPreservaMassa() throws Exception {
        var c = preparar(); var e = entrada(c, "Esterco bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha");
        var esterco = e.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "STAPLE_MANURE").put("fatorSazonalPercentual", "100");
        salvar(c);
        var req = getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos");
        assertThat(motor(req, "AMONIA").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(motor(req, "NO2").path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("N_TOTAL_ESTERCO"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        esterco.put("percentualN", "5.2"); salvar(c);
        var lote = concluir(c);
        assertThat(motor(lote.path("snapshots"), "NO2").at("/resultado/nitrogenioAplicadoTotalKgNHa").decimalValue()).isEqualByComparingTo("52.000000");
    }

    @Test
    void novaVinhacaSemBlocoUsaPadraoENaoExigeEscolhaOuRedigitacao() throws Exception {
        var c = preparar(); entrada(c, "Vinhaça", "VINHACA", "120", "m3/ha"); salvar(c);
        var lote = concluir(c);
        assertThat(motor(lote.path("snapshots"), "AMONIA").at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("16.611429");
        assertThat(motor(lote.path("snapshots"), "NO2").at("/resultado/nitrogenioAplicadoTotalKgNHa").decimalValue()).isEqualByComparingTo("45.600000");
    }

    @Test
    void classificacaoNaoFonteMantemEscolhaAgricolaSemInventarEmissaoZero() throws Exception {
        var c = preparar();
        entrada(c, "Corretivo sem carbono", "CORRETIVO", "100", "kg").putObject("co2Fossil").put("tipo", "NAO_FONTE_CO2_FOSSIL");
        salvar(c);
        assertThat(motor(getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos"), "CO2_FOSSIL").path("aplicabilidade").asText()).isEqualTo("NAO_APLICAVEL");
        entrada(c, "Calcário", "CORRETIVO", "1000", "kg").putObject("co2Fossil").put("tipo", "CALCARIO_NAO_DOLOMITICO");
        salvar(c); var lote = concluir(c);
        var fossil = motor(lote.path("snapshots"), "CO2_FOSSIL");
        assertThat(fossil.at("/resultado/co2FossilKg").decimalValue()).isEqualByComparingTo("440.000000");
        assertThat(fossil.at("/adaptacao/origensAplicacoes")).hasSize(1);
    }

    @Test
    void backupsInativosEFontesNaoInvalidamESelecaoEfetivaAfetaSomenteConsumidores() throws Exception {
        var c = preparar(); var v = entrada(c, "Vinhaça", "VINHACA", "120", "m3/ha").putObject("vinhaca");
        v.put("nitrogenioTotalKgNM3", "0.6").put("fonte", "Registro histórico");
        var modo = v.putObject("personalizacao").put("ativo", false); modo.putArray("campos").add("nitrogenioTotalKgNM3"); modo.putArray("camposConvertidos").add("nitrogenioTotalKgNM3");
        entrada(c, "Calcário", "CORRETIVO", "1000", "kg").putObject("co2Fossil").put("tipo", "CALCARIO_NAO_DOLOMITICO");
        salvar(c); concluir(c); var historico = getOk(c.caminho() + "/resultados", c.token());
        var atual = getOk(c.caminho(), c.token());
        postOk(c.caminho() + "/reabertura", c.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        v.put("nitrogenioTotalKgNM3", "").put("fonte", "Texto alterado sem efeito"); salvar(c);
        var req = getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos");
        for (var nome : List.of("AMONIA", "NO2", "CO2_FOSSIL")) assertThat(motor(req, nome).path("situacaoResultado").asText()).as(nome).isEqualTo("ATUAL");
        modo.put("ativo", true).putArray("campos"); salvar(c);
        assertThat(motor(getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos"), "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        modo.putArray("campos").add("nitrogenioTotalKgNM3"); salvar(c);
        req = getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos");
        for (var nome : List.of("AMONIA", "NO2")) assertThat(motor(req, nome).path("situacaoResultado").asText()).as(nome).isEqualTo("DESATUALIZADO");
        assertThat(motor(req, "CO2_FOSSIL").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(c.caminho() + "/resultados", c.token())).isEqualTo(historico);
    }

    @Test
    void vinhacaAutomaticaIgnoraBackupEManualZeroNaoRetornaAoPadrao() throws Exception {
        var c = preparar(); var e = entrada(c, "Vinhaça", "VINHACA", "120", "m3/ha");
        var v = e.putObject("vinhaca").put("origemTeorN", "MANUAL").put("nitrogenioTotalKgNM3", "").put("fonte", "Laudo incompleto guardado");
        var modo = v.putObject("personalizacao").put("ativo", false);
        modo.putArray("campos").add("nitrogenioTotalKgNM3"); modo.putArray("camposConvertidos").add("nitrogenioTotalKgNM3");
        salvar(c);
        var req = motor(getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos"), "AMONIA");
        assertThat(req.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(req.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("N_VINHACA"); assertThat(r.at("/origem/valor").asText()).isEqualTo("0.38"); });
        var lote = concluir(c);
        assertThat(motor(lote.path("snapshots"), "AMONIA").at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("16.611429");
        var ciclo = getOk(c.caminho(), c.token());
        postOk(c.caminho() + "/reabertura", c.token(), Map.of("versaoEsperada", ciclo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        modo.put("ativo", true); salvar(c);
        req = motor(getOk(c.caminho() + "/requisitos-calculo", c.token()).path("calculos"), "AMONIA");
        assertThat(req.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("N_VINHACA"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        v.put("nitrogenioTotalKgNM3", "0"); salvar(c); lote = concluir(c);
        assertThat(motor(lote.path("snapshots"), "AMONIA").at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("0");
        assertThat(getOk(c.caminho(), c.token()).path("overviewEtapas").toString()).contains("\"valor\":\"0\"");
        assertThat(getOk(c.caminho(), c.token()).at("/documento/etapas/0/entradas/0/vinhaca/fonte").asText()).isEqualTo("Laudo incompleto guardado");
    }

    @Test
    void catalogoPrevaleceSobreBackupManualIncompletoOuInvalidoEmTodosConsumidores() throws Exception {
        var c = preparar();
        var e = entrada(c, "Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha");
        var backup = e.putObject("mineral").put("grupo", "UREA").putObject("composicaoManual")
                .put("percentualN", "inválido").put("percentualP2o5", "").put("percentualK2o", "").put("fonte", "Análise guardada");
        salvar(c);
        var requisitos = getOk(c.caminho() + "/requisitos-calculo", c.token());
        assertThat(motor(requisitos.path("calculos"), "CO2_FOSSIL").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        var lote = concluir(c);
        assertThat(motor(lote.path("snapshots"), "CO2_FOSSIL").at("/resultado/co2FossilKg").decimalValue()).isEqualByComparingTo("146.666667");
        assertThat(motor(lote.path("snapshots"), "AMONIA").at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("8.910000");
        assertThat(getOk(c.caminho(), c.token()).at("/documento/etapas/0/entradas/0/mineral/composicaoManual")).isEqualTo(backup);
    }

    @Test
    void composicaoManualEClassificacaoSemCitacaoCalculamEOverviewConservaNutrientes() throws Exception {
        var c = preparar();
        var e = entrada(c, "Mistura original", "FERTILIZANTE_MINERAL", "100", "kg/ha");
        e.putObject("mineral").put("grupo", "UREA").putObject("composicaoManual")
                .put("percentualN", "45").put("percentualP2o5", "0").put("percentualK2o", "0");
        e.putObject("co2Fossil").put("tipo", "UREIA").put("fonte", "");
        salvar(c);
        var requisitos = getOk(c.caminho() + "/requisitos-calculo", c.token());
        assertThat(motor(requisitos.path("calculos"), "AMONIA").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(motor(requisitos.path("calculos"), "CO2_FOSSIL").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(getOk(c.caminho() + "/resultados", c.token())).isEmpty();
        var overview = getOk(c.caminho(), c.token()).path("overviewEtapas");
        assertThat(overview.toString()).contains("N_MINERAL_PERCENTUAL").contains("\"valor\":\"45\"");
        var lote = concluir(c);
        assertThat(motor(lote.path("snapshots"), "AMONIA").at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("8.910000");
        assertThat(motor(lote.path("snapshots"), "CO2_FOSSIL").at("/resultado/co2FossilKg").decimalValue()).isEqualByComparingTo("146.666667");
    }

    private Caso preparar() throws Exception {
        String token = tokenUsuario("issue57-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Aplicações 57", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Aplicações 57", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inv = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Aplicações 57", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode d = ciclo.path("documento").deepCopy();
        d.put("schemaVersao", 11).put("nome", "Aplicações 57").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        d.set("area", objectMapper.valueToTree(medida("2", "ha"))); d.set("producao", objectMapper.valueToTree(medida("6", "t")));
        var etapa = d.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Aplicações").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds"); etapa.putArray("entradas");
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), d);
    }
    private ObjectNode entrada(Caso c, String produto, String tipo, String valor, String unidade) {
        var e = ((com.fasterxml.jackson.databind.node.ArrayNode) c.documento().at("/etapas/0/entradas")).addObject()
                .put("id", UUID.randomUUID().toString()).put("produto", produto).put("tipo", tipo).put("declaracao", "INFORMADO");
        e.set("quantidade", objectMapper.valueToTree(medida(valor, unidade))); return e;
    }
    private JsonNode salvar(Caso c) throws Exception {
        var atual = getOk(c.caminho(), c.token());
        return putOk(c.caminho() + "/documento", c.token(), Map.of("documento", c.documento(), "versaoEsperada", atual.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }
    private JsonNode concluir(Caso c) throws Exception {
        var ciclo = getOk(c.caminho(), c.token()); var revisao = getOk("/api/trabalho/revisoes/" + c.revisao(), c.token());
        postOk(c.caminho() + "/conclusao", c.token(), Map.of("versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lotes = getOk(c.caminho() + "/resultados", c.token()); return lotes.get(lotes.size() - 1);
    }
    private JsonNode motor(JsonNode lista, String nome) {
        for (var m : lista) if (nome.equals(m.path("motor").asText())) return m;
        throw new AssertionError("Motor ausente: " + nome + " em " + lista);
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
}
