package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** Seam HTTP do Documento salvo; os oráculos numéricos permanecem em Issue30ErosaoIntegrationTest. */
class RequisitosFosforoMetaisIntegrationTest extends IntegrationTestSupport {
    @ParameterizedTest
    @CsvSource({"2024-10-01, 2025-01-25", "2024-02-29, 2025-02-28", "2024-07-01, 2025-06-30"})
    void safraQueAtravessaDezembroUsaUmUnicoBalancoAnualSemRateioPorDias(String inicio, String fim) throws Exception {
        var caso = preparar(false, inicio, fim);
        configurarMetais(caso);
        caso.documento().put("dataInicial", inicio).put("dataFinal", fim);
        caso.documento().withObject("metais").put("anoReferencia", "2024/2025").put("fontePeriodo", "Safra de verão");
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        var metais = resultadoDoMotor(calculos, "METAIS_PESADOS");
        assertThat(metais.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(metais.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("ANO_METAIS");
            assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("2024/2025");
        });
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.at("/adaptacao/anoReferencia").asText()).isEqualTo("2024/2025");
        assertThat(snapshot.at("/adaptacao/baseTemporal").asText()).isEqualTo("ANUAL");
        assertThat(snapshot.at("/resultado/soloAgricolaKgTalhaoAno/cd").decimalValue()).isEqualByComparingTo("0.001700");
        assertThat(snapshot.at("/resultado/erosaoAguaSuperficialKgTalhaoAno/cd").decimalValue()).isEqualByComparingTo("0.000324");
    }

    @ParameterizedTest
    @CsvSource({
            "2024-10-01, 2025-01-25, 2024,      2024/2025",
            "2024-10-01, 2025-01-25, 2024/2026, consecutivos",
            "2024-10-01, 2025-01-25, 2024/20,   AAAA/AAAA",
            "2024-10-01, 2024-12-25, 2022/2023, 2024",
            "2024-10-01, 2025-10-01, 2024/2025, ultrapassa um ano"
    })
    void periodoIncompativelFicaPendenteNosRequisitosENoCalculo(String inicio, String fim, String ano, String orientacao) throws Exception {
        var caso = preparar(false, inicio, fim);
        configurarMetais(caso);
        caso.documento().put("dataInicial", inicio).put("dataFinal", fim);
        caso.documento().withObject("metais").put("anoReferencia", ano);
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        var metais = resultadoDoMotor(calculos, "METAIS_PESADOS");
        assertThat(metais.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(metais.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("ANO_METAIS");
            assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
            assertThat(r.path("motivo").asText()).contains(orientacao);
        });
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        var avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "METAIS_PESADOS");
        assertThat(avaliacao.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(avaliacao.path("motivo").asText()).contains(orientacao);
        assertThat(lote.path("snapshots")).noneMatch(s -> "METAIS_PESADOS".equals(s.path("motor").asText()));
    }

    @Test
    void orientaErosaoAutomaticaESeisTeoresSemExecutarCalculos() throws Exception {
        var caso = preparar(false);
        salvar(caso);
        var antes = getOk(caso.caminho(), caso.token());
        var diagnostico = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        var fosforo = resultadoDoMotor(diagnostico.path("calculos"), "FOSFORO_AGUA");
        assertThat(fosforo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(fosforo.path("aplicabilidade").asText()).isEqualTo("APLICAVEL");
        assertThat(fosforo.path("requisitos")).noneMatch(r -> "CONFIRMACAO_REGIONAL".equals(r.path("codigo").asText()) || "EROSAO_CONTEXTO".equals(r.path("codigo").asText()));
        var metais = resultadoDoMotor(diagnostico.path("calculos"), "METAIS_PESADOS");
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as"))
            assertThat(metais.path("requisitos")).anySatisfy(r -> {
                assertThat(r.path("destino").path("campo").asText()).isEqualTo("metais.teoresColheita.valores." + metal);
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
                assertThat(r.path("unidade").asText()).isEqualTo("mg/kg MS");
            });
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(antes);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.caminho() + "/requisitos-calculo", caso.token())).isEqualTo(diagnostico);
    }

    @Test
    void medicaoZeroPrevaleceSobreFatoresNaoUsadosESemCalcularResultado() throws Exception {
        var caso = preparar(false);
        var dados = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); dados.putArray("recortes");
        var bloco = dados.putObject("consolidada");
        bloco.set("soloErodidoMedidoKgHaAno", medida("0", "kg solo/ha/ano"));
        bloco.set("kErodibilidade", medida("abc", "t h/MJ/mm"));
        bloco.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética explícita de zero");
        salvar(caso);
        var calculo = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(calculo.path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        assertThat(calculo.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("erosao.soloErodidoMedidoKgHaAno");
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("0");
            assertThat(r.path("origem").path("fonte").asText()).contains("explícita de zero");
        });
        assertThat(calculo.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("erosao.teorFosforoTopsoilKgPKgSolo");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("PADRAO_MODELO");
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("0.00055");
        });
        assertThat(calculo.path("requisitos")).noneMatch(r -> "erosao.kErodibilidade".equals(r.path("destino").path("campo").asText()));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void coletaTodasAsPendenciasDosMetaisSemConfundirZeroComAusente() throws Exception {
        var caso = preparar(false); var entrada = configurarMetais(caso);
        caso.documento().withObject("metais").put("baseAnualConfirmada", false).put("fontePeriodo", "");
        caso.documento().withObject("metais").withObject("teoresColheita").withObject("valores").put("cd", "0").put("hg", "na").remove("as");
        entrada.withObject("quantidade").put("unidade", "m3");
        entrada.withObject("metais").withObject("teores").put("unidade", "mg/kg MS").put("fonte", "");
        salvar(caso);
        var calculo = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "METAIS_PESADOS");
        assertThat(calculo.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        for (String campo : List.of("metais.baseAnualConfirmada", "metais.densidadeKgM3", "metais.fracaoMateriaSeca", "metais.teoresColheita.valores.as"))
            assertThat(calculo.path("requisitos")).anySatisfy(r -> {
                assertThat(r.path("destino").path("campo").asText()).isEqualTo(campo);
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            });
        assertThat(calculo.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("metais.teoresColheita.valores.cd");
            assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("0");
        });
        assertThat(calculo.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("metais.teoresColheita.valores.hg");
            assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
        });
        assertThat(calculo.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("metais.densidadeKgM3");
            assertThat(r.path("destino").path("entradaId")).isEqualTo(entrada.path("id"));
            assertThat(r.path("unidade").asText()).isEqualTo("kg/m3");
        });
    }

    @Test
    void metaisSuficientesIndependemDoFosforoEPreservamOraculoAnual() throws Exception {
        var caso = preparar(false); configurarMetais(caso);
        var erosao = caso.documento().withObject("erosao").withObject("consolidada");
        erosao.set("teorFosforoTopsoilKgPKgSolo", medida("2", "kg P/kg solo"));
        erosao.withObject("origens").put("teorFosforoTopsoilKgPKgSolo", "Valor propositalmente inválido para fósforo");
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(resultadoDoMotor(calculos, "FOSFORO_AGUA").path("situacaoDados").asText()).isEqualTo("PENDENTES");
        var metais = resultadoDoMotor(calculos, "METAIS_PESADOS");
        assertThat(metais.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(metais.path("dependencias")).isEmpty();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "METAIS_PESADOS");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(snapshot.path("resultado").path("soloAgricolaKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo("0.001700");
        assertThat(snapshot.path("resultado").path("erosaoAguaSuperficialKgTalhaoAno").path("cd").decimalValue()).isEqualByComparingTo("0.000324");
        assertThat(lote.path("snapshots")).noneMatch(s -> "FOSFORO_AGUA".equals(s.path("motor").asText()));
        var historico = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(historico.path("somenteLeitura").asBoolean()).isTrue();
        assertThat(resultadoDoMotor(historico.path("calculos"), "METAIS_PESADOS").path("cobertura").asText()).isEqualTo("HISTORICO_PRESERVADO");
    }

    @Test
    void fatoresRegionaisConfirmadosPreservamFonteEAjusteManualZero() throws Exception {
        var caso = preparar(false);
        var erosao = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes");
        var dados = erosao.putObject("consolidada").put("fatoresRegionaisConfirmados", true);
        dados.set("kErodibilidade", medida("0", "t h/MJ/mm")); dados.putObject("origens").put("kErodibilidade", "K manual zero, análise sintética");
        salvar(caso);
        var p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(p.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("erosao.kErodibilidade");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("MANUAL");
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("0");
        });
        assertThat(p.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("erosao.rErosividade");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("REGIONAL_CONGELADO");
            assertThat(r.path("origem").path("fonte").asText()).contains("fatores-regionais-br.csv");
        });
    }

    @Test
    void recorteAusenteOrientaOTalhaoEExigeProducaoEAplicacoesDistribuidasSemRateio() throws Exception {
        var caso = preparar(true); configurarMetais(caso);
        var dados = caso.documento().path("erosao").path("consolidada").deepCopy();
        var recortes = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes");
        recortes.addObject().put("talhaoId", caso.documento().path("talhaoIds").get(0).asText()).set("dados", dados);
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String motor : List.of("FOSFORO_AGUA", "METAIS_PESADOS")) {
            var calculo = resultadoDoMotor(calculos, motor);
            assertThat(calculo.path("situacaoDados").asText()).isEqualTo("PENDENTES");
            assertThat(calculo.path("requisitos")).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo("COBERTURA_EROSAO");
                assertThat(r.path("destino").path("talhaoId")).isEqualTo(caso.documento().path("talhaoIds").get(1));
            });
        }
        var metais = resultadoDoMotor(calculos, "METAIS_PESADOS");
        for (JsonNode talhao : caso.documento().path("talhaoIds")) assertThat(metais.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PRODUCAO_TALHAO_METAIS");
            assertThat(r.path("destino").path("talhaoId")).isEqualTo(talhao);
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        assertThat(metais.path("requisitos")).anySatisfy(r -> assertThat(r.path("codigo").asText()).isEqualTo("TERRITORIO_APLICACOES_METAIS"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void basePorNutrienteExplicaPrecedenciaDoCatalogoSemInventarTeoresDeMetal() throws Exception {
        var caso = preparar(false); var entrada = configurarMetais(caso);
        entrada.withObject("metais").withObject("teores").put("unidade", "mg/kg N");
        entrada.withObject("mineral").putObject("composicaoManual").put("percentualN", "abc").put("percentualP2o5", "").put("percentualK2o", "").put("fonte", "Manual não usado");
        salvar(caso);
        var metais = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "METAIS_PESADOS");
        assertThat(metais.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(metais.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("NPK_METAIS");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("CATALOGO_CONGELADO");
            assertThat(r.path("motivo").asText()).contains("não fornece os teores de metais");
        });
        assertThat(metais.path("requisitos")).filteredOn(r -> r.path("codigo").asText().startsWith("TEOR_") && entrada.path("id").equals(r.path("destino").path("entradaId"))).hasSize(6);
    }

    @Test
    void rascunhoDistribuidoSemAreasPermaneceLegivelEApontaCadaTalhao() throws Exception {
        var caso = preparar(true);
        caso.documento().remove("areasTalhoes");
        var recortes = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes");
        for (var id : caso.documento().path("talhaoIds")) recortes.addObject().put("talhaoId", id.asText()).putObject("dados");
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String motor : List.of("FOSFORO_AGUA", "METAIS_PESADOS")) {
            var requisitos = resultadoDoMotor(calculos, motor).path("requisitos");
            for (var id : caso.documento().path("talhaoIds")) assertThat(requisitos).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo("AREA_TALHAO_EROSAO");
                assertThat(r.path("destino").path("talhaoId")).isEqualTo(id);
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            });
            var ids = new java.util.ArrayList<String>(); requisitos.forEach(r -> ids.add(r.path("id").asText()));
            assertThat(ids).doesNotHaveDuplicates();
        }
    }

    private ObjectNode configurarMetais(Caso caso) {
        var bloco = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); bloco.putArray("recortes");
        var erosao = bloco.putObject("consolidada"); erosao.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        erosao.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética anual");
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.set("fracaoMateriaSecaManual", medida("50", "%")); ambiente.putObject("origens").put("baseProducao", "Balança sintética").put("fracaoMateriaSecaManual", "Análise sintética MS");
        caso.documento().putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).put("fontePeriodo", "Totais anuais sintéticos de 2026").set("teoresColheita", teores("mg/kg MS", "0.1"));
        var etapa = caso.documento().withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("2", "t")); entrada.putObject("mineral").put("grupo", "UREA");
        entrada.putObject("metais").set("teores", teores("mg/kg produto", "1"));
        return entrada;
    }
    private ObjectNode teores(String unidade, String valor) {
        var teores = objectMapper.createObjectNode().put("unidade", unidade).put("fonte", "Análise sintética de regressão; não é catálogo de produção");
        var valores = teores.putObject("valores"); List.of("cd", "cu", "pb", "cr", "hg", "as").forEach(m -> valores.put(m, valor)); return teores;
    }

    private Caso preparar(boolean territorial) throws Exception {
        return preparar(territorial, "2026-01-01", "2026-12-31");
    }
    private Caso preparar(boolean territorial, String inicio, String fim) throws Exception {
        String token = tokenUsuario("requisitos50-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Orientação P e metais", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "1"), Map.of("nome", "Sul", "area", "1")) : List.of(),
                        "regiaoId", "MESORREGIAO:AGRESTE ALAGOANO", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ids = new java.util.ArrayList<String>(); fazenda.path("talhoes").forEach(t -> ids.add(t.path("id").asText()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Anual", "dataInicial", inicio, "dataFinal", fim, "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES",
                        "talhaoIds", ids, "condicaoClimatica", "WARM", "solo", Map.of("ph", "6.5", "fonte", "Laudo sintético"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("schemaVersao", 10).put("nome", "Seis meses").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        if (territorial) { doc.set("talhaoIds", objectMapper.valueToTree(ids)); var areas = doc.putArray("areasTalhoes"); ids.forEach(id -> areas.addObject().put("talhaoId", id).set("area", medida("1", "ha"))); }
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private void salvar(Caso caso) throws Exception { putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(), "versaoEsperada", 1, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID())); }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private record Caso(String token, String revisaoId, String caminho, ObjectNode documento) { }
}
