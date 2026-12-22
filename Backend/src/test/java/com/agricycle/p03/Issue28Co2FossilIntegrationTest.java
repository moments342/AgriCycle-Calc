package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Oraculos independentes do CO2 fossil pela fronteira HTTP real. */
class Issue28Co2FossilIntegrationTest extends IntegrationTestSupport {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void ausenciaConhecidaNaoOcultaMineralInformadoSemMapeamento(boolean distribuido) throws Exception {
        var cenario = cenario("Ausência e mapeamento desconhecido", distribuido);
        cenario.documento().putObject("contextoCarbono").putObject("lucBrluc")
                .set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        var etapa = etapaConsolidada(cenario.documento(), "Aplicações mistas");
        var desconhecida = entradaSemCo2ComComposicao("Mistura sem mapeamento", "100", "kg/ha",
                "NPK_FERTILIZER", "12", "10", "8", "Laudo da composição original");
        var ausente = entradaSemCo2("Urea", "FERTILIZANTE_MINERAL", "", "kg/ha", "UREA");
        ausente.put("declaracao", "NAO_OCORREU");
        if (distribuido) {
            etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "talhaoIds", cenario.talhoes())));
            etapa.putArray("entradas");
            var recortes = etapa.putArray("recortes");
            recortes.addObject().put("talhaoId", cenario.talhoes().get(0)).put("declaracao", "INFORMADO")
                    .putArray("entradas").add(desconhecida);
            recortes.addObject().put("talhaoId", cenario.talhoes().get(1)).put("declaracao", "INFORMADO")
                    .putArray("entradas").add(ausente);
        } else etapa.putArray("entradas").add(desconhecida).add(ausente);
        var lote = concluir(cenario);
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "CO2_FOSSIL").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(lote.path("snapshots")).noneMatch(s -> "CO2_FOSSIL".equals(s.path("motor").asText()));
        assertThat(getOk("/api/trabalho/revisoes/" + cenario.revisao() + "/previa", cenario.token()).path("contribuicoes"))
                .noneMatch(c -> "CO2_FOSSIL".equals(c.path("motor").asText()));
    }

    @Test
    void classificacaoManualConflitanteComCatalogoFicaPendente() throws Exception {
        var cenario = cenario("Conflito de classificação", false);
        etapaConsolidada(cenario.documento(), "Ureia com classificação conflitante")
                .putArray("entradas").add(entradaCo2("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha",
                        "UAS", "Declaração conflitante da regressão", "UREA"));
        var lote = concluir(cenario);
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "CO2_FOSSIL").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(lote.path("snapshots")).noneMatch(s -> "CO2_FOSSIL".equals(s.path("motor").asText()));
        assertThat(getOk("/api/trabalho/revisoes/" + cenario.revisao() + "/previa", cenario.token()).path("contribuicoes"))
                .noneMatch(c -> "CO2_FOSSIL".equals(c.path("motor").asText()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void emiteNosRecortesSemRatearProducaoConsolidadaNemInventarColheita(boolean producaoDistribuida) throws Exception {
        Cenario cenario = cenario("CO2 sem rateio", true);
        if (producaoDistribuida) {
            cenario.documento().set("producao", objectMapper.valueToTree(medida("", "t")));
            var parcelas = cenario.documento().putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
            parcelas.addObject().put("talhaoId", cenario.talhoes().get(0)).put("declaracao", "INFORMADO")
                    .set("quantidade", objectMapper.valueToTree(medida("6", "t")));
            parcelas.addObject().put("talhaoId", cenario.talhoes().get(1)).put("declaracao", "NAO_OCORREU")
                    .set("quantidade", objectMapper.valueToTree(medida("", "t")));
        }
        var etapa = etapaConsolidada(cenario.documento(), "Aplicações territoriais");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "talhaoIds", cenario.talhoes())));
        etapa.putArray("entradas");
        var recortes = etapa.putArray("recortes");
        recortes.addObject().put("talhaoId", cenario.talhoes().get(0)).put("declaracao", "INFORMADO")
                .putArray("entradas").add(entradaSemCo2("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "UREA"));
        recortes.addObject().put("talhaoId", cenario.talhoes().get(1)).put("declaracao", "INFORMADO")
                .putArray("entradas").add(entradaCo2("Calcário", "CORRETIVO", "100", "kg",
                        "CALCARIO_NAO_DOLOMITICO", "Ficha técnica do corretivo", null));
        var snapshot = resultadoDoMotor(concluir(cenario).path("snapshots"), "CO2_FOSSIL");
        assertThat(snapshot.path("resultado").path("co2FossilKg").decimalValue()).isEqualByComparingTo("117.333333");
        assertThat(snapshot.path("resultado").path("porToneladaKgCo2").decimalValue()).isEqualByComparingTo("19.555556");
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        var sul = snapshot.path("subexecucoes").get(1);
        assertThat(sul.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("1");
        assertThat(sul.path("adaptacao").path("producaoTon").isNull()).isTrue();
        assertThat(sul.path("resultado").isNull()).isTrue();
        assertThat(sul.path("adaptacao").path("origensAplicacoes").get(0).path("quantidadeKg").decimalValue())
                .isEqualByComparingTo("100");
    }

    @Test
    void converteAplicacaoLiquidaPorDensidadeSemPerderUnidadeOriginal() throws Exception {
        Cenario cenario = cenario("issue28-co2-densidade", false);
        ObjectNode etapa = etapaConsolidada(cenario.documento(), "Ureia liquida por densidade");
        etapa.putArray("entradas").add(entradaCo2ComDensidade("Urea", "FERTILIZANTE_MINERAL", "100", "L/ha",
                "UREIA", "Laudo de densidade E28", "UREA", "1000"));

        JsonNode lote = concluir(cenario);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CO2_FOSSIL");
        JsonNode resultado = snapshot.path("resultado");
        assertThat(resultado.path("ureiaKg").decimalValue()).isEqualByComparingTo("200.000000");
        assertThat(resultado.path("co2FossilKg").decimalValue()).isEqualByComparingTo("146.666667");
        JsonNode origem = snapshot.path("adaptacao").path("origensAplicacoes").get(0);
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).hasSize(1);
        assertThat(origem.path("quantidadeOriginal").path("valor").asText()).isEqualTo("100");
        assertThat(origem.path("quantidadeOriginal").path("unidade").asText()).isEqualTo("L/ha");
        assertThat(origem.path("doseKgHa").decimalValue()).isEqualByComparingTo("100.000000");
        assertThat(origem.path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2.000000");
        assertThat(origem.path("fonteClassificacao").asText()).isEqualTo("Laudo de densidade E28");
        assertThat(origem.path("origemClassificacao").asText()).isEqualTo("DECLARADA");
        assertThat(origem.path("fonteComposicao").asText()).isNotBlank().isNotEqualTo("Laudo de densidade E28");
    }

    @Test
    void aceitaZeroCalculadoMasNaoTransformaAusenciaEmOrigem() throws Exception {
        Cenario cenario = cenario("issue28-co2-zero-ausencia", false);
        ObjectNode etapa = etapaConsolidada(cenario.documento(), "Corretivo zero e ausência");
        var entradas = etapa.putArray("entradas");
        entradas.add(entradaCo2("Calcario zerado", "CORRETIVO", "0", "kg",
                "CALCARIO_NAO_DOLOMITICO", "Declaração de aplicação zero", null));
        ObjectNode ausente = entradaSemCo2("Calcario sem ocorrência", "CORRETIVO", "", "kg", null);
        ausente.put("declaracao", "NAO_OCORREU");
        entradas.add(ausente);

        JsonNode lote = concluir(cenario);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CO2_FOSSIL");
        assertThat(snapshot.path("resultado").path("co2FossilKg").decimalValue()).isEqualByComparingTo("0.000000");
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).hasSize(1);
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes").get(0).path("produto").asText())
                .isEqualTo("Calcario zerado");
        JsonNode contribuicao = resultadoDoMotor(getOk("/api/trabalho/revisoes/" + cenario.revisao() + "/previa", cenario.token())
                .path("contribuicoes"), "CO2_FOSSIL");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("0.000000");
    }

    @Test
    void usaClassificacaoManualSemInventarCatalogoParaComposicaoDesconhecida() throws Exception {
        Cenario cenario = cenario("issue28-co2-manual-desconhecido", false);
        ObjectNode etapa = etapaConsolidada(cenario.documento(), "Classificação manual");
        var entradas = etapa.putArray("entradas");
        entradas.add(entradaCo2("Corretivo experimental", "CORRETIVO", "100", "kg",
                "CALCARIO_NAO_DOLOMITICO", "Laudo manual do corretivo E28", null));
        entradas.add(entradaCo2Manual("Urea experimental", "100", "kg/ha", "UREIA",
                "Laudo manual de CO2 E28", "UREA", "45", "0", "0", "Laudo de composição Urea E28"));

        JsonNode lote = concluir(cenario);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CO2_FOSSIL");
        assertThat(snapshot.path("resultado").path("ureiaKg").decimalValue()).isEqualByComparingTo("200.000000");
        assertThat(snapshot.path("resultado").path("co2FossilKg").decimalValue()).isEqualByComparingTo("190.666667");
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).hasSize(2);
        JsonNode origemManual = snapshot.path("adaptacao").path("origensAplicacoes").get(1);
        assertThat(origemManual.path("produto").asText()).isEqualTo("Urea experimental");
        assertThat(origemManual.path("classificacao").asText()).isEqualTo("UREIA");
        assertThat(origemManual.path("origemClassificacao").asText()).isEqualTo("DECLARADA");
        assertThat(origemManual.path("origemComposicao").asText()).isEqualTo("COMPOSICAO_MANUAL");
        assertThat(origemManual.path("fonteComposicao").asText()).isEqualTo("Laudo de composição Urea E28");
    }

    @Test
    void mantemEntradaInformadaSemClassificacaoPendenteSemFabricarZero() throws Exception {
        Cenario cenario = cenario("issue28-co2-ambigua", false);
        ObjectNode etapa = etapaConsolidada(cenario.documento(), "Entrada sem classificação");
        var entradas = etapa.putArray("entradas");
        entradas.add(entradaSemCo2("Corretivo informado sem classificação", "CORRETIVO", "100", "kg", null));
        entradas.add(entradaSemCo2ComComposicao("Mistura independente", "100", "kg/ha", "NPK_FERTILIZER",
                "12", "10", "8", "Laudo de composição independente E28"));

        JsonNode lote = concluir(cenario);
        assertThat(lote.path("snapshots")).noneSatisfy(item ->
                assertThat(item.path("motor").asText()).isEqualTo("CO2_FOSSIL"));
        JsonNode avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "CO2_FOSSIL");
        assertThat(avaliacao.path("decisao").asText()).isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
        assertThat(avaliacao.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(getOk("/api/trabalho/revisoes/" + cenario.revisao() + "/previa", cenario.token()).path("contribuicoes"))
                .noneSatisfy(item -> assertThat(item.path("motor").asText()).isEqualTo("CO2_FOSSIL"));
    }

    @Test
    void excluiOperacaoSemSomarSuaQuantidadeEConservaContextoCongelado(@Autowired JdbcTemplate banco) throws Exception {
        Cenario cenario = cenario("issue28-co2-operacao", false);
        ObjectNode etapa = etapaConsolidada(cenario.documento(), "Aplicação e operação");
        var entradas = etapa.putArray("entradas");
        entradas.add(entradaCo2("Calcario aplicado", "CORRETIVO", "100", "kg",
                "CALCARIO_NAO_DOLOMITICO", "Laudo corretivo E28", null));
        entradas.add(entradaCo2("Operação de distribuição", "OPERACAO", "100", "kg",
                "CALCARIO_NAO_DOLOMITICO", "Registro operacional E28", null));

        entradas.add(entradaCo2("Energia antiga", "ENERGIA", "100", "MJ/ha",
                "CALCARIO_NAO_DOLOMITICO", "Registro energético", null));
        var resposta = putResponse(cenario.caminho() + "/documento", cenario.token(), salvar(cenario.documento(), 1));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).contains("operações como insumos");
        // Simula um documento anterior à retirada do tipo, que deve continuar legível e editável.
        var id = UUID.fromString(cenario.caminho().substring(cenario.caminho().lastIndexOf('/') + 1));
        banco.update("update documentos_ciclo set documento = ?, schema_versao = 10 where ciclo_id = ? and versao = 1",
                cenario.documento().toString(), id);
        JsonNode lote = concluir(cenario);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CO2_FOSSIL");
        assertThat(snapshot.path("resultado").path("co2FossilKg").decimalValue()).isEqualByComparingTo("44.000000");
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).hasSize(1);
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).noneSatisfy(item ->
                assertThat(item.path("tipoEntrada").asText()).isEqualTo("OPERACAO"));
        JsonNode adaptacao = snapshot.path("adaptacao");
        String versaoContexto = snapshot.path("contextoRevisao").path("catalogos").path("fertilizantes").path("versao").asText();
        assertThat(versaoContexto).isNotBlank();
        assertThat(adaptacao.path("catalogoFertilizantes").path("versao").asText()).isEqualTo(versaoContexto);
        assertThat(adaptacao.path("aplicacoesNormalizadas")).hasSize(1);
        assertThat(adaptacao.path("aplicacoesNormalizadas").get(0).path("entradaId").asText())
                .isEqualTo(adaptacao.path("origensAplicacoes").get(0).path("entradaId").asText());
    }

    @Test
    void falhaDeUmRecorteNaoPublicaSubtotalCo2Fossil() throws Exception {
        Cenario cenario = cenario("issue28-co2-recorte-falho", true);
        ObjectNode etapa = cenario.documento().putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "CO2 distribuído com classificação inválida").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "talhaoIds", cenario.talhoes())));
        etapa.putArray("entradas");
        var recortes = etapa.putArray("recortes");
        recortes.addObject().put("talhaoId", cenario.talhoes().get(0)).put("declaracao", "INFORMADO")
                .putArray("entradas").add(entradaCo2("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha",
                        "UREIA", "Catálogo congelado E28", "UREA"));
        recortes.addObject().put("talhaoId", cenario.talhoes().get(1)).put("declaracao", "INFORMADO")
                .putArray("entradas").add(entradaCo2("Corretivo sem classificação", "CORRETIVO", "100", "kg",
                        "", "", null));

        JsonNode lote = concluir(cenario);
        assertThat(lote.path("snapshots")).noneSatisfy(item ->
                assertThat(item.path("motor").asText()).isEqualTo("CO2_FOSSIL"));
        JsonNode avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "CO2_FOSSIL");
        assertThat(avaliacao.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(getOk("/api/trabalho/revisoes/" + cenario.revisao() + "/previa", cenario.token()).path("contribuicoes"))
                .noneSatisfy(item -> assertThat(item.path("motor").asText()).isEqualTo("CO2_FOSSIL"));
    }

    @Test
    void calculaCincoFontesCo2FossilNoCicloConsolidado() throws Exception {
        String token = tokenUsuario("issue28-co2-consolidado-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();

        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "CO2 fossil consolidado")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));

        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Cinco fontes de CO2 fossil").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        var entradas = etapa.putArray("entradas");
        entradas.add(entradaCo2("Calcario calcitico", "CORRETIVO", "100", "kg",
                "CALCARIO_NAO_DOLOMITICO", "Laudo corretivo calcitico", null));
        entradas.add(entradaCo2("Calcario dolomitico", "CORRETIVO", "100", "kg",
                "CALCARIO_DOLOMITICO", "Laudo corretivo dolomitico", null));
        entradas.add(entradaCo2("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha",
                "UREIA", "Catalogo fertilizante congelado", "UREA"));
        entradas.add(entradaCo2("Urea Ammonium Nitrate (UAN)", "FERTILIZANTE_MINERAL", "50", "kg/ha",
                "UAN", "Catalogo fertilizante congelado", "UREA"));
        entradas.add(entradaCo2("Urea Ammonium Sulphate (UAS)", "FERTILIZANTE_MINERAL", "50", "kg/ha",
                "UAS", "Catalogo fertilizante congelado", "UREA"));

        putOk(caminho + "/documento", token, salvar(documento, 1));
        var respostaConclusao = postResponse(caminho + "/conclusao", token, conclusao(2, 3));
        assertThat(respostaConclusao.getStatusCode()).withFailMessage("Conclusão retornou %s: %s",
                respostaConclusao.getStatusCode(), respostaConclusao.getBody()).isEqualTo(HttpStatus.OK);

        JsonNode lote = getOk(caminho + "/resultados", token).get(0);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "CO2_FOSSIL");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(snapshot.path("adaptacao").path("motor").asText()).isEqualTo("CO2_FOSSIL");
        assertThat(snapshot.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("2");
        assertThat(snapshot.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("6");
        assertThat(snapshot.path("adaptacao").path("origensAplicacoes")).hasSize(5);

        JsonNode resultado = snapshot.path("resultado");
        assertThat(resultado.path("versaoMotor").asText()).isEqualTo("co2-fossil-ipcc-2006");
        assertThat(resultado.path("calcarioNaoDolomiticoKg").decimalValue()).isEqualByComparingTo("100.000000");
        assertThat(resultado.path("calcarioDolomiticoKg").decimalValue()).isEqualByComparingTo("100.000000");
        assertThat(resultado.path("ureiaKg").decimalValue()).isEqualByComparingTo("200.000000");
        assertThat(resultado.path("uanKg").decimalValue()).isEqualByComparingTo("100.000000");
        assertThat(resultado.path("uasKg").decimalValue()).isEqualByComparingTo("100.000000");
        assertThat(resultado.path("componentes").path("calcarioNaoDolomiticoKgCo2").decimalValue())
                .isEqualByComparingTo("44.000000");
        assertThat(resultado.path("componentes").path("calcarioDolomiticoKgCo2").decimalValue())
                .isEqualByComparingTo("47.666667");
        assertThat(resultado.path("componentes").path("ureiaKgCo2").decimalValue())
                .isEqualByComparingTo("146.666667");
        assertThat(resultado.path("componentes").path("uanKgCo2").decimalValue())
                .isEqualByComparingTo("31.865585");
        assertThat(resultado.path("componentes").path("uasKgCo2").decimalValue())
                .isEqualByComparingTo("22.892820");
        // Oraculo independente: soma em escala alta, arredondando apenas a saida.
        assertThat(resultado.path("co2FossilKg").decimalValue()).isEqualByComparingTo("293.091738");
        assertThat(resultado.path("co2FossilKgHa").decimalValue()).isEqualByComparingTo("146.545869");
        assertThat(resultado.path("porToneladaKgCo2").decimalValue()).isEqualByComparingTo("48.848623");

        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        JsonNode contribuicao = resultadoDoMotor(previa.path("contribuicoes"), "CO2_FOSSIL");
        assertThat(contribuicao.path("tipo").asText()).isEqualTo("EMISSAO");
        assertThat(contribuicao.path("direcao").asText()).isEqualTo("SAIDA");
        assertThat(contribuicao.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("293.091738");
        assertThat(contribuicao.path("unidade").asText()).isEqualTo("kg");
    }

    private record Cenario(String token, String revisao, String caminho, ObjectNode documento, List<String> talhoes) { }

    private Cenario cenario(String prefixo, boolean distribuido) throws Exception {
        String token = tokenUsuario("co2-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = distribuido ? inventarioDistribuido(token) : inventario(token);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", prefixo)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida(distribuido ? "2" : "2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        List<String> talhoes = inventario.path("revisao").path("contexto").path("talhoes").findValuesAsText("id");
        if (distribuido) {
            documento.set("talhaoIds", objectMapper.valueToTree(talhoes));
            documento.set("areasTalhoes", objectMapper.valueToTree(List.of(
                    Map.of("talhaoId", talhoes.get(0), "area", medida("1", "ha")),
                    Map.of("talhaoId", talhoes.get(1), "area", medida("1", "ha")))));
        }
        return new Cenario(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), documento, talhoes);
    }

    private ObjectNode etapaConsolidada(ObjectNode documento, String nome) {
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", nome).put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        return etapa;
    }

    private JsonNode concluir(Cenario cenario) throws Exception {
        putOk(cenario.caminho() + "/documento", cenario.token(), salvar(cenario.documento(), 1));
        postOk(cenario.caminho() + "/conclusao", cenario.token(), conclusao(2, 3));
        return getOk(cenario.caminho() + "/resultados", cenario.token()).get(0);
    }

    private JsonNode inventario(String token) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", "Issue28 CO2", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Issue28 CO2", "areaTotal", "10", "areaProdutiva", "10",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", "Issue28 CO2", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM",
                "solo", Map.of("ph", "6.5", "fonte", "Analise de solo",
                        "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Analise de solo"),
                        "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Analise de solo")),
                "precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estacao meteorologica"),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    private JsonNode inventarioDistribuido(String token) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", "Issue28 CO2 territorial", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Issue28 CO2 territorial", "areaTotal", "10", "areaProdutiva", "10",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "3"), Map.of("nome", "Sul", "area", "3")),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        List<String> talhoes = fazenda.path("talhoes").findValuesAsText("id");
        var dados = new java.util.HashMap<String, Object>(Map.of(
                "nome", "Issue28 CO2 territorial", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "COM_TALHOES", "talhaoIds", talhoes, "condicaoClimatica", "WARM",
                "solo", Map.of("ph", "6.5", "fonte", "Laudo comum"),
                "solosTalhoes", List.of(
                        Map.of("talhaoId", talhoes.get(0), "solo", Map.of("ph", "6.5", "fonte", "Laudo comum")),
                        Map.of("talhaoId", talhoes.get(1), "solo", Map.of("ph", "6.5", "fonte", "Laudo comum"))),
                "precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação da fazenda")));
        dados.put("versaoEsperada", 1);
        dados.put("chaveIdempotente", UUID.randomUUID());
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, dados);
    }

    private ObjectNode entradaCo2(String produto, String tipoEntrada, String quantidade, String unidade,
                                  String tipoCo2, String fonte, String grupoMineral) {
        ObjectNode entrada = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString())
                .put("produto", produto).put("tipo", tipoEntrada).put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida(quantidade, unidade)));
        entrada.putObject("co2Fossil").put("tipo", tipoCo2).put("fonte", fonte);
        if (grupoMineral != null) entrada.putObject("mineral").put("grupo", grupoMineral);
        return entrada;
    }

    private ObjectNode entradaCo2ComDensidade(String produto, String tipoEntrada, String quantidade, String unidade,
                                               String tipoCo2, String fonte, String grupoMineral, String densidade) {
        ObjectNode entrada = entradaCo2(produto, tipoEntrada, quantidade, unidade, tipoCo2, fonte, grupoMineral);
        entrada.with("mineral").put("densidadeKgM3", densidade);
        return entrada;
    }

    private ObjectNode entradaCo2Manual(String produto, String quantidade, String unidade, String tipoCo2,
                                        String fonteCo2, String grupo, String percentualN, String percentualP2o5,
                                        String percentualK2o, String fonteComposicao) {
        ObjectNode entrada = entradaCo2(produto, "FERTILIZANTE_MINERAL", quantidade, unidade, tipoCo2, fonteCo2, grupo);
        entrada.with("mineral").putObject("composicaoManual")
                .put("percentualN", percentualN).put("percentualP2o5", percentualP2o5)
                .put("percentualK2o", percentualK2o).put("fonte", fonteComposicao);
        return entrada;
    }

    private ObjectNode entradaSemCo2(String produto, String tipoEntrada, String quantidade, String unidade,
                                     String grupoMineral) {
        ObjectNode entrada = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString())
                .put("produto", produto).put("tipo", tipoEntrada).put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida(quantidade, unidade)));
        if (grupoMineral != null) entrada.putObject("mineral").put("grupo", grupoMineral);
        return entrada;
    }

    private ObjectNode entradaSemCo2ComComposicao(String produto, String quantidade, String unidade, String grupo,
                                                   String percentualN, String percentualP2o5, String percentualK2o,
                                                   String fonte) {
        ObjectNode entrada = entradaSemCo2(produto, "FERTILIZANTE_MINERAL", quantidade, unidade, grupo);
        entrada.with("mineral").putObject("composicaoManual")
                .put("percentualN", percentualN).put("percentualP2o5", percentualP2o5)
                .put("percentualK2o", percentualK2o).put("fonte", fonte);
        return entrada;
    }

    private Map<String, Object> medida(String valor, String unidade) {
        return Map.of("valor", valor, "unidade", unidade, "escala", 6);
    }

    private Map<String, Object> comando(long versao) {
        return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }

    private Map<String, Object> conclusao(long ciclo, long revisao) {
        return Map.of("versaoEsperada", ciclo, "revisaoVersaoEsperada", revisao,
                "chaveIdempotente", UUID.randomUUID());
    }

    private Map<String, Object> salvar(JsonNode documento, long versao) {
        return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
}
