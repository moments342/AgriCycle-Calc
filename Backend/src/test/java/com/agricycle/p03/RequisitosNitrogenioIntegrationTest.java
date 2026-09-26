package com.agricycle.p03;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** HTTP do Documento salvo, com oráculos independentes herdados da #27. */
class RequisitosNitrogenioIntegrationTest extends IntegrationTestSupport {
    private static final Set<String> MOTORES_NITROGENIO = Set.of("AMONIA", "NITRATE_LEACHING", "NO2", "N2O_AR");

    @Test
    void dadosCompletosAguardamExecucaoDosFornecedoresSemPedirNh3OuNo3() throws Exception {
        String token = tokenUsuario("req-nitro-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var antes = getOk(caminho, token);
        var revisaoAntes = getOk("/api/trabalho/revisoes/" + ciclo.path("revisaoId").asText(), token);
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        for (String motor : MOTORES_NITROGENIO) {
            var calculo = resultadoDoMotor(consulta.path("calculos"), motor);
            assertThat(calculo.path("cobertura").asText()).as(motor).isEqualTo("DISPONIVEL");
            assertThat(calculo.path("situacaoDados").asText()).as(calculo.toPrettyString()).isEqualTo("SUFICIENTES");
            assertThat(calculo.path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        }
        var n2o = resultadoDoMotor(consulta.path("calculos"), "N2O_AR");
        assertThat(n2o.path("dependencias")).extracting(JsonNode::asText).containsExactly("AMONIA", "NITRATE_LEACHING");
        assertThat(n2o.path("requisitos")).filteredOn(r -> "RESULTADO_DERIVADO".equals(r.path("codigo").asText()))
            .hasSize(2).allSatisfy(r -> {
                assertThat(r.path("situacao").asText()).isEqualTo("A_EXECUTAR");
                assertThat(r.path("origem").path("tipo").asText()).isEqualTo("DERIVADA");
            });
        assertThat(getOk(caminho, token)).isEqualTo(antes);
        assertThat(getOk("/api/trabalho/revisoes/" + ciclo.path("revisaoId").asText(), token)).isEqualTo(revisaoAntes);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(caminho + "/resultados", token).get(0).path("snapshots");
        assertThat(resultadoDoMotor(snapshots, "NO2").path("resultado").path("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("5.487066");
        assertThat(resultadoDoMotor(snapshots, "NITRATE_LEACHING").path("resultado").path("nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo("304.103985");
        assertThat(resultadoDoMotor(snapshots, "N2O_AR").path("resultado").path("n2oTotalKg").decimalValue()).isEqualByComparingTo("8.188783");
    }

    @Test
    void coletaAusenciasFontesECondicoesSemTransformarVazioEmZero() throws Exception {
        String token = tokenUsuario("req-condicoes-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ObjectNode ambiente = (ObjectNode) doc.path("contextoAmbiental");
        ambiente.remove(List.of("irrigacaoMmAno", "relacaoCnMateriaOrganicaSolo", "tipoSoloOrganico"));
        ambiente.set("perdaCarbonoSoloTC", medida("1", "t C/ha"));
        ambiente.set("areaSoloOrganicoHa", medida("1", "ha"));
        ((ObjectNode) ambiente.path("origens")).remove("profundidadeRaizM");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        var nitrato = resultadoDoMotor(consulta.path("calculos"), "NITRATE_LEACHING");
        for (String campo : List.of("irrigacaoMmAno", "relacaoCnMateriaOrganicaSolo"))
            assertThat(nitrato.path("requisitos")).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo(campo);
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
                assertThat(r.at("/destino/campo").asText()).isEqualTo(campo);
            });
        assertThat(nitrato.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("FONTE_profundidadeRaizM");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(r.at("/destino/campo").asText()).isEqualTo("origens.profundidadeRaizM");
        });
        var n2o = resultadoDoMotor(consulta.path("calculos"), "N2O_AR");
        assertThat(n2o.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("TIPO_SOLO_ORGANICO");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NO2").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
    }

    @Test
    void fornecedorComErroNaoApagaLixiviacaoESeuDiagnosticoNaoPedeNh3Manual() throws Exception {
        String token = tokenUsuario("req-fornecedor-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ObjectNode entrada = (ObjectNode) doc.at("/etapas/0/entradas/0");
        entrada.put("tipo", "FERTILIZANTE_ORGANICO").put("produto", "Esterco bovino").remove("mineral");
        entrada.set("quantidade", medida("1", "t/ha"));
        entrada.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "CATTLE_SLURRY").put("fatorSazonalPercentual", "100").put("percentualN", "2").put("fonte", "Laudo N total");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NITRATE_LEACHING").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caminho + "/resultados", token);
        assertThat(resultadoDoMotor(historico.get(0).path("snapshots"), "NITRATE_LEACHING").hasNonNull("resultado")).isTrue();
        assertThat(resultadoDoMotor(historico.get(0).path("snapshots"), "AMONIA").hasNonNull("resultado")).isFalse();
        postOk(caminho + "/reabertura", token, Map.of("versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        consulta = getOk(caminho + "/requisitos-calculo", token);
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NO2").path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("RESULTADO_DERIVADO");
            assertThat(r.path("situacao").asText()).isEqualTo("RESULTADO_INVALIDO");
            assertThat(r.at("/destino/secao").asText()).isEqualTo("CALCULOS:AMONIA");
        });
        assertThat(getOk(caminho + "/resultados", token)).isEqualTo(historico);
    }

    @Test
    void escoposMistosBloqueiamSomenteNitratoEN2oEApontamFonteTerritorial() throws Exception {
        String token = tokenUsuario("req-escopos-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ObjectNode etapa = (ObjectNode) doc.path("etapas").get(1);
        etapa.put("tipo", "FERTILIZACAO_COBERTURA");
        ObjectNode entrada = (ObjectNode) etapa.path("entradas").get(0);
        entrada.put("tipo", "FERTILIZANTE_MINERAL").put("produto", "Urea");
        entrada.putObject("mineral").put("grupo", "UREA");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NITRATE_LEACHING").path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("COMPATIBILIDADE_ESCOPO");
            assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
            assertThat(r.at("/destino/etapaId")).isEqualTo(etapa.path("id"));
            assertThat(r.at("/destino/campo").asText()).isEqualTo("fonte.modo");
        });
        assertThat(resultadoDoMotor(consulta.path("calculos"), "N2O_AR").path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NO2").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
    }

    @Test
    void zeroManualDeMateriaSecaMantemReferenciaDoModeloSemOcultarValorOriginal() throws Exception {
        String token = tokenUsuario("req-default-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ObjectNode ambiente = (ObjectNode) doc.path("contextoAmbiental");
        ambiente.remove("fracaoAreaRenovadaAnualmente");
        ambiente.set("fracaoMateriaSecaManual", medida("0", "fracao"));
        ((ObjectNode) ambiente.path("origens")).put("fracaoMateriaSecaManual", "Registro do valor original");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var requisitos = resultadoDoMotor(getOk(caminho + "/requisitos-calculo", token).path("calculos"), "NITRATE_LEACHING").path("requisitos");
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("MATERIA_SECA_EFETIVA");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("0.87");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("CATALOGO_CONGELADO");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("fracaoMateriaSecaManual");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("0");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("fracaoAreaRenovadaAnualmente");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("1");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("PADRAO_MODELO");
        });
    }

    @Test
    void distingueFornecedorSemAplicacaoENaoPrometeExecucaoComNh3Ausente() throws Exception {
        String token = tokenUsuario("req-sem-aplicacao-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ObjectNode recorte = (ObjectNode) doc.at("/etapas/0/recortes/1");
        recorte.put("declaracao", "NAO_OCORREU").putArray("entradas");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NITRATE_LEACHING").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(resultadoDoMotor(consulta.path("calculos"), "N2O_AR").path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("RESULTADO_DERIVADO");
            assertThat(r.path("situacao").asText()).isEqualTo("FORNECEDOR_SEM_ESCOPO");
            assertThat(r.at("/destino/talhaoId")).isEqualTo(recorte.path("talhaoId"));
        });
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
    }

    @Test
    void aceitaPrecisaoDaProducaoConvertidaEExplicaOrigemTerritorialDoSolo() throws Exception {
        String token = tokenUsuario("req-precisao-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.set("producao", medida("6000.123456", "kg"));
        ((ObjectNode) doc.at("/contextoAmbiental/profundidadeRaizM")).put("valor", "100").put("unidade", "cm");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var requisitos = resultadoDoMotor(getOk(caminho + "/requisitos-calculo", token).path("calculos"), "NITRATE_LEACHING").path("requisitos");
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PRODUCAO_ESCOPO");
            assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("6.000123456");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("profundidadeRaizM");
            assertThat(r.path("unidade").asText()).isEqualTo("cm");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("100");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("teorArgilaPercentual");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_REVISAO");
        });
    }

    @Test
    void areaDeQueimaPositivaGlobalNaoApareceComoSuficienteNosTalhoes() throws Exception {
        String token = tokenUsuario("req-queima-global-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ((ObjectNode) doc.at("/contextoAmbiental/areaQueimadaHa")).put("valor", "0.5");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        var nitrato = resultadoDoMotor(consulta.path("calculos"), "NITRATE_LEACHING");
        assertThat(nitrato.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(nitrato.path("requisitos")).filteredOn(r -> "QUEIMA_NO_ESCOPO".equals(r.path("codigo").asText()))
                .hasSize(2).allSatisfy(r -> assertThat(r.at("/destino/secao").asText()).isEqualTo("QUEIMA"));
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NO2").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
    }

    @Test
    void ausenciaDeclaradaDeAplicacoesNaoPrometeFornecedorAExecutar() throws Exception {
        String token = tokenUsuario("req-sem-fornecedor-" + UUID.randomUUID() + "@agricycle.local");
        var ciclo = ciclo(token, inventario(token, true));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        ((ObjectNode) doc.at("/etapas/0")).put("declaracao", "NAO_OCORREU").putArray("entradas");
        putOk(caminho + "/documento", token, Map.of("documento", doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var consulta = getOk(caminho + "/requisitos-calculo", token);
        for (String motor : List.of("NO2", "N2O_AR"))
            assertThat(resultadoDoMotor(consulta.path("calculos"), motor).path("requisitos"))
                    .filteredOn(r -> "DEPENDENCIA:AMONIA".equals(r.path("id").asText()))
                    .hasSize(1).allSatisfy(r -> assertThat(r.path("situacao").asText()).isEqualTo("FORNECEDOR_SEM_ESCOPO"));
        assertThat(resultadoDoMotor(consulta.path("calculos"), "NITRATE_LEACHING").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
    }

    @Test
    void destinoDaReferenciaSegueSoloEfetivamenteConsumido() throws Exception {
        String token = tokenUsuario("req-origem-solo-" + UUID.randomUUID() + "@agricycle.local");
        var inv = inventario(token, true, true, true);
        var ciclo = ciclo(token, inv);
        var requisitos = resultadoDoMotor(getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/requisitos-calculo", token).path("calculos"), "NITRATE_LEACHING").path("requisitos");
        for (String campo : List.of("teorArgilaPercentual", "carbonoOrganicoSolo")) {
            var referencias = new ArrayList<JsonNode>();
            requisitos.forEach(r -> { if (campo.equals(r.path("codigo").asText())) referencias.add(r); });
            assertThat(referencias).hasSize(2);
            assertThat(referencias.get(0).at("/origem/tipo").asText()).isEqualTo("AJUSTE_TALHAO");
            assertThat(referencias.get(0).at("/destino/talhaoId")).isEqualTo(inv.at("/revisao/contexto/talhoes/0/id"));
            assertThat(referencias.get(1).at("/origem/tipo").asText()).isEqualTo("AJUSTE_REVISAO");
            assertThat(referencias.get(1).at("/destino/talhaoId").isNull()).isTrue();
        }
    }

    private JsonNode ciclo(String token, JsonNode inventario) throws Exception {
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var culturas = inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados");
        String cultura = java.util.stream.StreamSupport.stream(culturas.spliterator(), false)
                .filter(c -> "MAIZE".equals(c.path("perfil_fcr").asText())).findFirst().orElseThrow().path("codigo").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Milho").put("culturaCodigo", cultura).put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        documento.set("area", medida("2", "ha")); documento.set("producao", medida("6", "t"));
        var ambiente = documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoResiduoQueimado", "MAIZE_RESIDUES").put("tipoSoloOrganico", "SELECT");
        var origens = ambiente.putObject("origens").put("baseProducao", "Pesagem da produção fresca").put("tipoResiduoQueimado", "Registro da operação de queima").put("tipoSoloOrganico", "Laudo: solo mineral");
        dado(ambiente, origens, "irrigacaoMmAno", "0", "mm/ano"); dado(ambiente, origens, "profundidadeRaizM", "1", "m");
        dado(ambiente, origens, "nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha");
        dado(ambiente, origens, "nitrogenioPastejoCppKgN", "0", "kg N"); dado(ambiente, origens, "nitrogenioPastejoSoKgN", "0", "kg N");
        dado(ambiente, origens, "fracaoResiduosRemovida", "0", "fracao"); dado(ambiente, origens, "areaQueimadaHa", "0.5", "ha");
        dado(ambiente, origens, "fracaoAreaRenovadaAnualmente", "1", "fracao"); dado(ambiente, origens, "perdaCarbonoSoloTC", "0", "t C");
        dado(ambiente, origens, "relacaoCnMateriaOrganicaSolo", "15", "C/N"); dado(ambiente, origens, "areaSoloOrganicoHa", "0", "ha");
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entradas = etapa.putArray("entradas");
        var mineral = entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        mineral.set("quantidade", medida("100", "kg/ha")); mineral.putObject("mineral").put("grupo", "UREA");
        var vinhaca = entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Vinhaça").put("tipo", "VINHACA").put("declaracao", "INFORMADO");
        vinhaca.set("quantidade", medida("120", "m3/ha")); vinhaca.putObject("vinhaca").put("origemTeorN", "PADRAO_BR");
        var talhoes = inventario.path("revisao").path("contexto").path("talhoes");
        if (!talhoes.isEmpty()) {
            var ids = documento.putArray("talhaoIds");
            var areas = documento.putArray("areasTalhoes");
            var parcelas = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
            documento.set("producao", medida("", "t"));
            ambiente.set("areaQueimadaHa", medida("0", "ha"));
            var recortes = etapa.putArray("recortes");
            for (var talhao : talhoes) {
                String id = talhao.path("id").asText();
                ids.add(id);
                areas.addObject().put("talhaoId", id).set("area", medida("1", "ha"));
                parcelas.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("quantidade", medida("3", "t"));
                var copia = entradas.deepCopy();
                copia.forEach(e -> ((ObjectNode) e).put("id", UUID.randomUUID().toString()));
                recortes.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("entradas", copia);
            }
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", ids.deepCopy());
            etapa.putArray("entradas");
            // Esta etapa não emite N e não pode duplicar o solo/FCR dos recortes.
            var plantio = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "PLANTIO").put("nome", "Sementes").put("declaracao", "INFORMADO");
            plantio.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
            plantio.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "SEMENTE").put("produto", "Milho").put("declaracao", "INFORMADO").set("quantidade", medida("20", "kg/ha"));
        }
        return putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token,
                Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    private boolean motorNitrogenio(JsonNode node) {
        return MOTORES_NITROGENIO.contains(node.path("motor").asText());
    }
    private JsonNode inventario(String token, boolean clima) throws Exception {
        return inventario(token, clima, false);
    }
    private JsonNode inventario(String token, boolean clima, boolean territorial) throws Exception {
        return inventario(token, clima, territorial, false);
    }
    private JsonNode inventario(String token, boolean clima, boolean territorial, boolean soloTalhao) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Oráculos", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Oráculos", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "5")) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var comando = new HashMap<String, Object>(Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", fazenda.path("talhoes").findValuesAsText("id"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (clima) comando.put("condicaoClimatica", "WARM");
        if (soloTalhao) comando.put("solosTalhoes", List.of(Map.of("talhaoId", fazenda.at("/talhoes/0/id").asText(), "solo", Map.of(
                "teorArgilaPercentual", Map.of("valor", "40", "unidade", "%", "fonte", "Laudo do Talhão"),
                "carbonoOrganicoSolo", Map.of("valor", "35", "unidade", "t C/ha", "fonte", "Laudo do Talhão")))));
        comando.put("precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação da fazenda"));
        comando.put("solo", Map.of("ph", "6.5", "fonte", "Laudo de solo", "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Laudo de solo"),
                "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Laudo de solo 0–30 cm")));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, comando);
    }
    private JsonNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private void dado(ObjectNode ambiente, ObjectNode origens, String campo, String valor, String unidade) {
        ambiente.set(campo, medida(valor, unidade)); origens.put(campo, "Registro agrícola da safra");
    }
}
