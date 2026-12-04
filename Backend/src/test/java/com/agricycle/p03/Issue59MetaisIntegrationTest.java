package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** HTTP/H2; expectativas literais da ficha CONTASOL/IPE556, calculadas independentemente. */
class Issue59MetaisIntegrationTest extends IntegrationTestSupport {
    @Test
    void referenciaAutomaticaParticipaDasPendenciasEManualPrevaleceNoCalculo() throws Exception {
        var caso = preparar();
        var entradas = (com.fasterxml.jackson.databind.node.ArrayNode) caso.documento().at("/etapas/0/entradas");
        entradas.remove(1);
        var entrada = (ObjectNode) entradas.get(0);
        entrada.put("tipo", "CORRETIVO").put("produto", "Gesso agrícola"); entrada.remove("metais");
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) caso.documento().withObject("metais").withObject("teoresColheita").withObject("valores").put(metal, "0");
        salvar(caso);
        var requisitos = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos")).path("requisitos");
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.at("/destino/entradaId").asText()).isEqualTo(entrada.path("id").asText());
            assertThat(r.path("codigo").asText()).isEqualTo("TEOR_CD");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("REFERENCIA_MODELO");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("0.8");
            assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.at("/destino/entradaId").asText()).isEqualTo(entrada.path("id").asText());
            assertThat(r.path("codigo").asText()).isEqualTo("TEOR_HG");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        var manual = entrada.putObject("metais").put("usarReferencia", false).putObject("teores").put("unidade", "mg/kg produto").putObject("valores");
        manual.put("cd", "2").put("cu", "10").put("pb", "9.9").put("cr", "9.9").put("hg", "0").put("as", "10.7");
        salvar(caso);
        var snapshot = metais(concluir(caso).path("snapshots"));
        assertThat(snapshot.at("/resultado/entradaMineralMgHaAno/cd").decimalValue()).isEqualByComparingTo("600");
        assertThat(snapshot.at("/adaptacao/origensAplicacoes/0/origemTeores").asText()).isEqualTo("MANUAL");
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        entrada.withObject("metais").put("usarReferencia", true); salvar(caso);
        var calculo = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"));
        assertThat(calculo.path("situacaoDados").asText()).isNotEqualTo("SUFICIENTES");
        assertThat(calculo.path("situacaoResultado").asText()).isNotEqualTo("ATUAL");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/etapas/0/entradas/0/metais/teores/valores/cd").asText()).isEqualTo("2");
    }

    @Test
    void analisesGuardadasEmEntradaSemOcorrenciaNaoSaoConsumidasNemInvalidam() throws Exception {
        var caso = preparar();
        var etapa = (ObjectNode) caso.documento().at("/etapas/0");
        etapa.path("entradas").forEach(e -> { ((ObjectNode) e).put("declaracao", "NAO_OCORREU"); ((ObjectNode) e.path("quantidade")).put("valor", ""); });
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) caso.documento().withObject("metais").withObject("teoresColheita").withObject("valores").put(metal, "0");
        salvar(caso); concluir(caso);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var atual = getOk(caso.caminho(), caso.token()); postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var entrada = (ObjectNode) etapa.path("entradas").get(0);
        entrada.withObject("metais").withObject("teores").withObject("valores").put("cd", "abc");
        entrada.withObject("quantidade").put("valor", ""); salvar(caso);
        var calculo = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"));
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(calculo.path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"mg/kg produto,2,m3,2000", "mg/L,2,t,2000", "mg/L,2,m3,2000", "mg/kg MS,2,t,1000"})
    void conversoesAnaliticasSemCitacaoReutilizamDoseEMedidasSomenteQuandoNecessarias(String base, String dose, String unidadeDose, String esperado) throws Exception {
        var caso = preparar();
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/entradas/0"); entrada.set("quantidade", medida(dose, unidadeDose));
        var analise = entrada.withObject("metais"); analise.withObject("teores").put("unidade", base);
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) analise.withObject("teores").withObject("valores").put(metal, "2");
        if ("mg/L".equals(base) != "m3".equals(unidadeDose)) analise.set("densidadeKgM3", medida("1000", "kg/m3"));
        if ("mg/kg MS".equals(base)) analise.set("fracaoMateriaSeca", medida("50", "%"));
        salvar(caso);
        var calculo = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"));
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        var snapshot = metais(concluir(caso).path("snapshots"));
        assertThat(snapshot.at("/resultado/entradaMineralMgHaAno/cd").decimalValue()).isEqualByComparingTo(esperado);
        assertThat(snapshot.at("/adaptacao/origensAplicacoes/0/quantidadeOriginal")).isEqualTo(entrada.path("quantidade"));
    }

    @Test
    void migracaoRepetidaPreservaAnalisesIncompletasEFontesAntigasSemExecutar() throws Exception {
        var caso = preparar(); caso.documento().put("schemaVersao", 10);
        ((ObjectNode) caso.documento().path("contextoAmbiental")).remove("personalizacaoProducao");
        ((ObjectNode) caso.documento().at("/erosao/consolidada")).remove("personalizacao");
        caso.documento().withObject("metais").put("fontePeriodo", "Registro anual histórico");
        caso.documento().withObject("metais").withObject("teoresColheita").put("fonte", "Laudo histórico incompleto").withObject("valores").putNull("hg");
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/entradas/1/metais");
        entrada.put("fonteMateriaSeca", "Análise histórica MS").put("fonteDensidade", "Backup histórico");
        entrada.set("densidadeKgM3", medida("", "kg/m3"));
        salvar(caso);
        concluir(caso);
        var anterior = getOk(caso.caminho() + "/resultados", caso.token());
        var concluido = getOk(caso.caminho(), caso.token());
        var reaberto = postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", concluido.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", reaberto.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/schemaVersao").asInt()).isEqualTo(11);
        assertThat(migrado.at("/documento/metais")).isEqualTo(caso.documento().path("metais"));
        assertThat(migrado.at("/documento/etapas/0/entradas/1/metais")).isEqualTo(entrada);
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isTrue();
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(anterior);
        var calculo = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"));
        assertThat(calculo.path("requisitos")).anySatisfy(r -> { assertThat(r.at("/destino/campo").asText()).isEqualTo("metais.teoresColheita.valores.hg"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(anterior);
    }

    @Test
    void copiaCorretivaPreservaAnalisesFontesEBackupsSemCopiarResultadosNemAlterarOficial() throws Exception {
        var caso = preparar();
        caso.documento().put("dataFinal", "2026-12-31");
        var ambiente = caso.documento().withObject("contextoAmbiental");
        ambiente.put("tipoSoloOrganico", "SELECT"); var origens = ambiente.putObject("origens").put("tipoSoloOrganico", "Fixture agrícola");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"}, new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"}, new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"}, new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"}, new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) {
            ambiente.set(dado[0], medida(dado[1], dado[2])); origens.put(dado[0], "Fixture independente de Issue37");
        }
        var queima = caso.documento().putObject("queima").put("modo", "CONSOLIDADA"); queima.putArray("recortes"); queima.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Fixture agrícola");
        caso.documento().putObject("contextoCarbono").putObject("lucBrluc").set("taxa", medida("0", "tCO2/ha/ano"));
        var mineral = (ObjectNode) caso.documento().at("/etapas/0/entradas/0"); mineral.put("produto", "Urea"); mineral.withObject("mineral").put("grupo", "UREA");
        ((com.fasterxml.jackson.databind.node.ArrayNode) caso.documento().at("/etapas/0/entradas")).remove(1);
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) {
            mineral.withObject("metais").withObject("teores").withObject("valores").put(metal, "1");
            caso.documento().withObject("metais").withObject("teoresColheita").withObject("valores").put(metal, "0.1");
        }
        var analise = mineral.withObject("metais"); analise.set("fracaoMateriaSeca", medida("", "%")); analise.put("fonteMateriaSeca", "Backup histórico sem uso nesta base");
        caso.documento().withObject("metais").put("fontePeriodo", "Ano histórico preservado");
        salvar(caso); concluir(caso);
        String revisaoPath = "/api/trabalho/revisoes/" + caso.revisaoId();
        var pronta = getOk(revisaoPath + "/prontidao", caso.token());
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(revisaoPath + "/finalizacao", caso.token(), Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var revisao = getOk(revisaoPath, caso.token());
        String inventarioPath = "/api/trabalho/inventarios/" + revisao.path("inventarioId").asText();
        var inventario = getOk(inventarioPath, caso.token());
        var copia = postOk(inventarioPath + "/revisoes", caso.token(), Map.of("origemRevisaoId", caso.revisaoId(), "versaoEsperada", inventario.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", caso.token()).path("ciclos").get(0);
        assertThat(copiado.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(copiado.at("/documento/metais")).isEqualTo(caso.documento().path("metais"));
        assertThat(copiado.at("/documento/etapas/0/entradas/0/metais")).isEqualTo(analise);
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(getOk(revisaoPath + "/resultado-finalizado", caso.token())).isEqualTo(oficial);
        assertThat(getOk(revisaoPath, caso.token()).path("contexto")).isEqualTo(revisao.path("contexto"));
        String copiaPath = "/api/trabalho/revisoes/" + copia.at("/revisao/id").asText();
        String fazendaPath = "/api/trabalho/fazendas/" + copia.at("/revisao/contexto/fazenda/id").asText();
        var fazenda = getOk(fazendaPath, caso.token());
        putOk(fazendaPath, caso.token(), Map.of("nome", fazenda.path("nome").asText() + " atualizada",
                "areaTotal", fazenda.path("areaTotal").asText(), "areaProdutiva", fazenda.path("areaProdutiva").asText(),
                "versaoEsperada", fazenda.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var comparacao = getOk(copiaPath + "/atualizacoes-contexto?condicaoClimatica=COOL", caso.token());
        var adotada = postOk(copiaPath + "/atualizacoes-contexto", caso.token(), Map.of("comparacao", comparacao.path("comparacao").asText(),
                "versaoEsperada", comparacao.path("versaoEsperada").asLong(), "condicaoClimatica", "COOL", "chaveIdempotente", UUID.randomUUID()));
        assertThat(adotada.at("/contexto/catalogos")).isEqualTo(comparacao.at("/proposto/catalogos"));
        assertThat(adotada.at("/contexto/condicaoClimatica").asText()).isEqualTo("WARM");
        var aposContexto = getOk("/api/trabalho/ciclos/" + copiado.path("id").asText(), caso.token());
        assertThat(aposContexto.path("documento")).isEqualTo(copiado.path("documento"));
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(revisaoPath + "/resultado-finalizado", caso.token())).isEqualTo(oficial);
    }

    @Test
    void basePorNutrienteUsaCatalogoSemCitacaoENaoConsomeBackupNpk() throws Exception {
        var caso = preparar();
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/entradas/0");
        entrada.put("produto", "Urea"); entrada.withObject("mineral").put("grupo", "UREA");
        entrada.withObject("metais").withObject("teores").put("unidade", "mg/kg N");
        salvar(caso); concluir(caso);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(metais(historico.get(0).path("snapshots")).at("/resultado/entradaMineralMgHaAno/cd").decimalValue()).isEqualByComparingTo("24.84");
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        entrada.withObject("mineral").withObject("composicaoManual").put("percentualN", "abc").put("percentualP2o5", "").put("fonte", "");
        salvar(caso);
        var calculo = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"));
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(calculo.path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @Test
    void citacoesEMedidasForaDaBaseNaoInvalidamMasTeorAtivoInvalidaSomenteMetais() throws Exception {
        var caso = preparar(); salvar(caso); concluir(caso);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var dados = caso.documento().withObject("metais");
        dados.put("fontePeriodo", "Texto histórico do período");
        dados.withObject("teoresColheita").put("fonte", "Laudo histórico de colheita");
        var entrada = (ObjectNode) caso.documento().at("/etapas/0/entradas/0");
        var analise = entrada.withObject("metais");
        analise.withObject("teores").put("fonte", "Laudo histórico do insumo");
        analise.set("fracaoMateriaSeca", medida("abc", "%")); analise.put("fonteMateriaSeca", "Backup sem uso em base fresca");
        analise.set("densidadeKgM3", medida("", "kg/m3")); analise.put("fonteDensidade", "Backup sem conversão massa/volume");
        entrada.withObject("mineral").withObject("composicaoManual").put("fonte", "Outra descrição NPK").put("percentualN", "");
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(metais(calculos).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(metais(calculos).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        analise.withObject("teores").withObject("valores").put("cd", "0.185"); salvar(caso);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(metais(calculos).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(resultadoDoMotor(calculos, "FOSFORO_AGUA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @Test
    void seisMetaisSemCitacaoPreservamBasesEOraculoBibliografico() throws Exception {
        var caso = preparar();
        salvar(caso);
        var salvo = getOk(caso.caminho(), caso.token());
        assertThat(salvo.path("documento")).isEqualTo(caso.documento());
        var diagnostico = metais(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"));
        assertThat(diagnostico.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(diagnostico.path("requisitos")).noneMatch(r -> r.path("codigo").asText().startsWith("FONTE_"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(salvo);
        var snapshot = metais(concluir(caso).path("snapshots"));
        assertThat(snapshot.at("/resultado/rendimentoMateriaSecaKgHaAno").decimalValue()).isEqualByComparingTo("2550");
        var ficha = ficha();
        for (String campo : List.of("entradaMineralMgHaAno", "entradaManureMgHaAno", "retiradaColheitaMgHaAno",
                "soloAgricolaMgHaAno", "erosaoAguaSuperficialMgHaAno", "soloAgricolaKgTalhaoAno", "erosaoAguaSuperficialKgTalhaoAno"))
            for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as"))
                assertThat(snapshot.path("resultado").path(campo).path(metal).decimalValue()).as(campo + "/" + metal)
                        .isEqualByComparingTo(ficha.path("esperado").path(campo).path(metal).asText());
        assertThat(snapshot.path("documento")).isEqualTo(caso.documento());
        assertThat(snapshot.at("/adaptacao/baseTemporal").asText()).isEqualTo("ANUAL");
        var previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "METAIS_PESADOS".equals(c.path("motor").asText())).hasSize(12);
    }

    private JsonNode ficha() throws Exception {
        try (var arquivo = getClass().getResourceAsStream("/metais-cenario-bibliografico.json")) { return objectMapper.readTree(arquivo); }
    }
    private Caso preparar() throws Exception {
        String token = tokenUsuario("metais59-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Análises", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(),
                        "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Anual", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES",
                        "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("nome", "CONTASOL/IPE556 sem citações").put("culturaCodigo", "spring-wheat")
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        var ambiente = doc.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.set("fracaoMateriaSecaManual", medida("85", "%"));
        var controle = ambiente.putObject("personalizacaoProducao").put("ativo", true);
        controle.putArray("campos").add("fracaoMateriaSecaManual");
        controle.putArray("camposConvertidos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        var erosao = doc.putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes");
        var dados = erosao.putObject("consolidada"); dados.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        var personalizacao = dados.putObject("personalizacao").put("ativo", true);
        personalizacao.putArray("campos").add("soloErodidoMedidoKgHaAno");
        // Um bloco convertido pode conter só o marcador do campo aplicado; demais campos mantêm a regra legada.
        personalizacao.putArray("camposConvertidos").add("soloErodidoMedidoKgHaAno");
        var entradas = ficha().path("entradas");
        doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true)
                .set("teoresColheita", teores("mg/kg MS", entradas.path("colheita")));
        var etapa = doc.putArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var mineral = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString())
                .put("produto", "Nitrato CONTASOL 27% N").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        mineral.set("quantidade", medida("300", "kg/ha"));
        mineral.putObject("mineral").put("grupo", "AMMONIUM_NITRATE_AN").putObject("composicaoManual")
                .put("percentualN", "27").put("percentualP2o5", "0").put("percentualK2o", "0").put("fonte", "NPK legado preservado");
        mineral.putObject("metais").set("teores", teores("mg/kg produto", entradas.path("mineral")));
        var organico = etapa.withArray("entradas").addObject().put("id", UUID.randomUUID().toString())
                .put("produto", "Esterco CONTASOL").put("tipo", "FERTILIZANTE_ORGANICO").put("declaracao", "INFORMADO");
        organico.set("quantidade", medida("25", "t/ha"));
        organico.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "STAPLE_MANURE");
        var analise = organico.putObject("metais"); analise.set("fracaoMateriaSeca", medida("20", "%"));
        analise.set("teores", teores("mg/kg MS", entradas.path("organico")));
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private ObjectNode teores(String unidade, JsonNode valores) { var n = objectMapper.createObjectNode().put("unidade", unidade).putNull("fonte"); n.set("valores", valores.deepCopy()); return n; }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private JsonNode metais(JsonNode lista) { return resultadoDoMotor(lista, "METAIS_PESADOS"); }
    private void salvar(Caso caso) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(), "versaoEsperada", atual.path("versao").asLong(),
                "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }
    private JsonNode concluir(Caso caso) throws Exception {
        var atual = getOk(caso.caminho(), caso.token()); var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(),
                "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        return getOk(caso.caminho() + "/resultados", caso.token()).get(0);
    }
    private record Caso(String token, String revisaoId, String caminho, ObjectNode documento) { }
}
