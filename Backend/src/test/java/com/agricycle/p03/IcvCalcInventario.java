package com.agricycle.p03;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static java.math.BigDecimal.ZERO;
import static java.math.RoundingMode.HALF_UP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Cada linha da referência representa uma execução da ICVCalc em 1 ha, antes da expansão para o talhão. */
record IcvCalcInventario(String id, String talhao, BigDecimal areaHa, String estacao, String inicio, String fim,
                         ObjectNode entradas, Map<String, BigDecimal> saidas) {
    static List<IcvCalcInventario> cenarios(String nome) throws IOException {
        var ids = switch (nome) {
            case "soja" -> List.of("soja-verao");
            case "sucessao" -> List.of("soja-verao", "milho-inverno");
            case "talhoes" -> List.of("soja-leste", "soja-oeste");
            case "fazenda" -> List.of("soja-verao", "milho-inverno", "soja-leste", "soja-oeste");
            default -> throw new IllegalArgumentException(nome);
        };
        var json = new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        try (var dados = IcvCalcInventario.class.getResourceAsStream("/icvcalc-integrado/ciclos.json")) {
            var casos = Arrays.stream(json.readValue(dados, IcvCalcInventario[].class))
                    .collect(Collectors.toMap(IcvCalcInventario::id, c -> c));
            return ids.stream().map(casos::get).toList();
        }
    }

    private String dado(String celula) {
        return entradas.required("BR - Calc!" + celula).asText();
    }

    private BigDecimal insumo(String celula) {
        return entradas.required(" Input Data!" + celula).decimalValue();
    }

    private String cultura() {
        return dado("E116").toLowerCase(Locale.ROOT);
    }

    private String produto() {
        return switch (cultura()) {
            case "soybeans" -> "Soja";
            case "maize" -> "Milho";
            default -> throw new IllegalArgumentException(cultura());
        };
    }

    void preencher(ObjectNode doc) {
        doc.put("culturaCodigo", cultura()).put("dataInicial", inicio).put("dataFinal", fim);
        doc.withObject("/safra/produtividade").put("valor", insumo("G14").toPlainString());
        var ambiente = doc.withObject("/contextoAmbiental");
        ambiente.withObject("/irrigacaoMmAno").put("valor", dado("D65"));
        ambiente.withObject("/profundidadeRaizM").put("valor", dado("F67"));
        ambiente.withObject("/nitrogenioAbsorvidoCulturaKgNHa").put("valor", dado("F70"));
        ambiente.withObject("/fracaoResiduosRemovida").put("valor", dado("E119"));
        ambiente.withObject("/fracaoAreaRenovadaAnualmente").put("valor", dado("E133"));
        ambiente.withObject("/perdaCarbonoSoloTC").put("valor", dado("E111"));
        ambiente.withObject("/relacaoCnMateriaOrganicaSolo").put("valor", dado("E112"));
        var luc = doc.withObject("/contextoCarbono/lucBrluc");
        luc.put("produtoAgricola", produto()).put("periodoBrluc", "2024").put("geografiaBrluc", dado("C5"));
        luc.withObject("/taxa").put("valor", dado("D227"));
        doc.withObject("/erosao/consolidada/soloErodidoMedidoKgHaAno").put("valor", dado("D173"));
        doc.withObject("/metais").put("anoReferencia", "2023/2024").put("fontePeriodo", "Registro sintético " + id);
        var entrada = doc.withObject("/etapas/0/recortes/0/entradas/0");
        entrada.withObject("/quantidade").put("valor", insumo("G415").toPlainString());
        // C898, D898, F898 e H898 são constantes do catálogo da ICVCalc. Hg e As são medições sintéticas.
        entrada.withObject("/metais/teores/valores").put("cd", "0.03").put("cu", "3.94")
                .put("pb", "0.72").put("cr", "1.31").put("hg", dado("I898")).put("as", dado("J898"));
        var elementos = List.of("cd", "cu", "pb", "cr", "hg", "as");
        for (int i = 0; i < elementos.size(); i++)
            doc.withObject("/metais/teoresColheita/valores").put(elementos.get(i), dado("C" + (236 + i)));
    }

    private BigDecimal lci(int linha) {
        return saidas.get("BR - LCI!D" + linha);
    }

    private BigDecimal calc(String celula) {
        return saidas.get("BR - Calc!" + celula);
    }

    private BigDecimal producaoKg() {
        return areaHa.multiply(lci(14));
    }

    // ADR 0030. Com ureia como fonte única, apenas a parcela de deposição muda.
    private BigDecimal deposicaoRevista() {
        var nh3N = lci(796).multiply(BigDecimal.valueOf(14)).divide(BigDecimal.valueOf(17), 18, HALF_UP);
        var noxN = lci(798).multiply(BigDecimal.valueOf(14)).divide(BigDecimal.valueOf(46), 18, HALF_UP);
        return nh3N.add(noxN).movePointLeft(2);
    }

    private BigDecimal n2oPorHa() {
        var diferenca = calc("E162").subtract(deposicaoRevista()).multiply(BigDecimal.valueOf(44))
                .divide(BigDecimal.valueOf(28), 18, HALF_UP);
        assertThat(diferenca).isPositive();
        return lci(797).subtract(diferenca);
    }

    private record Fluxo(String motor, String codigo, String base) {}

    private Map<Fluxo, BigDecimal> massasEsperadas() {
        var kg = new HashMap<Fluxo, BigDecimal>();
        kg.put(new Fluxo("AMONIA", "NH3_AR", "CICLO"), lci(796));
        kg.put(new Fluxo("NO2", "NO2_AR", "CICLO"), lci(798));
        kg.put(new Fluxo("N2O_AR", "N2O_AR", "ANUAL"), n2oPorHa());
        kg.put(new Fluxo("CARBON_UPTAKE", "CO2_REMOCAO_AR", "CICLO"), lci(30));
        kg.put(new Fluxo("CO2_FOSSIL", "CO2_AR", "CICLO"), lci(800));
        kg.put(new Fluxo("LUC_BRLUC", "CO2_AR", "ANUAL"), lci(801));
        kg.put(new Fluxo("FOSFORO_AGUA", "P_AGUA_SUPERFICIAL", "ANUAL"), lci(1147));
        var metais = List.of("CD", "CU", "PB", "CR", "HG", "AS");
        for (int i = 0; i < metais.size(); i++) {
            kg.put(new Fluxo("METAIS_PESADOS", metais.get(i) + "_AGUA_SUPERFICIAL", "ANUAL"), lci(1148 + i).setScale(12, HALF_UP));
            kg.put(new Fluxo("METAIS_PESADOS", metais.get(i) + "_SOLO_AGRICOLA", "ANUAL"), lci(1326 + i).setScale(12, HALF_UP));
        }
        kg.replaceAll((fluxo, valor) -> valor.multiply(areaHa).setScale(6, HALF_UP));
        // O nitrato chega do motor com seis casas por hectare antes da conversão para o talhão.
        kg.put(new Fluxo("NITRATE_LEACHING", "NO3_AGUA", "ANUAL"), lci(975).setScale(6, HALF_UP).multiply(areaHa));
        return kg;
    }

    private void conferirCadastro(JsonNode snapshot, String cicloId) {
        var doc = snapshot.required("ciclos").valueStream().filter(c -> cicloId.equals(c.required("id").asText()))
                .findFirst().orElseThrow().required("documento");
        var destino = snapshot.requiredAt("/revisao/contexto/talhoes").valueStream()
                .filter(t -> talhao.equals(t.required("nome").asText())).findFirst().orElseThrow();
        assertThat(doc.requiredAt("/areasTalhoes/0/talhaoId")).isEqualTo(destino.required("id"));
        assertThat(new BigDecimal(destino.required("area").asText())).isEqualByComparingTo(areaHa);
        assertThat(doc.requiredAt("/safra/estacao").asText()).isEqualTo(estacao);
        assertThat(doc.required("culturaCodigo").asText()).isEqualTo(cultura());
        var aplicacao = doc.requiredAt("/etapas/0/recortes/0/entradas/0");
        assertThat(aplicacao.required("produto").asText()).isEqualTo("Urea");
        assertThat(new BigDecimal(aplicacao.requiredAt("/quantidade/valor").asText())).isEqualByComparingTo(insumo("G415"));
    }

    private void conferirMotores(JsonNode snapshot, String cicloId) {
        var motores = snapshot.required("motores").valueStream()
                .filter(m -> cicloId.equals(m.required("cicloId").asText()))
                .collect(Collectors.toMap(m -> m.required("motor").asText(), m -> m));
        for (String motor : List.of("BIOMASSA_QUEIMADA", "PESTICIDAS_PESTLCI"))
            assertThat(motores.remove(motor).required("situacao").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(motores).hasSize(9);
        motores.forEach((motor, m) -> assertThat(m.required("situacao").asText()).as("%s %s", id, motor).isEqualTo("ATUAL"));
        var ph = motores.get("AMONIA").requiredAt("/snapshotAtual/subexecucoes/0/adaptacao/entrada/contexto/phSolo");
        assertThat(ph.decimalValue()).isCloseTo(calc("E10"), within(new BigDecimal("1e-12")));
        var nitrato = motores.get("NITRATE_LEACHING").requiredAt("/snapshotAtual/resultado");
        comparar(nitrato, "suprimentoNitrogenioKgNHa", calc("E104"));
        comparar(nitrato, "nitrogenioResiduosCulturaKgNHa", calc("E124"));
        comparar(nitrato, "nitratoTotalTecnicoKgNo3HaAno", calc("E61"));
        var n2o = motores.get("N2O_AR").requiredAt("/snapshotAtual/resultado");
        comparar(n2o, "n2oDiretoKg", calc("E96").multiply(areaHa));
        comparar(n2o, "n2oNLixiviacaoEscoamentoKg", calc("E167").multiply(areaHa));
        comparar(n2o, "n2oNDeposicaoAtmosfericaKg", deposicaoRevista().multiply(areaHa));
        var captura = motores.get("CARBON_UPTAKE").requiredAt("/snapshotAtual/resultado");
        comparar(captura, "rendimentoMateriaSecaKgHa", calc("E129"));
        assertThat(calc("E129")).isEqualByComparingTo(dado("C233"));
        assertThat(lci(14)).isEqualByComparingTo(insumo("G14"));
        assertThat(calc("E104")).isEqualByComparingTo(insumo("G416"));
    }

    private void comparar(JsonNode resultado, String campo, BigDecimal esperado) {
        assertThat(resultado.required(campo).decimalValue()).as("%s %s", id, campo)
                .isCloseTo(esperado, within(new BigDecimal("0.000001")));
    }

    private record Grupo(String codigo, String base, String inicio, String fim) {
        static Grupo de(JsonNode fluxo) {
            return new Grupo(fluxo.required("codigoFluxo").asText(), fluxo.required("baseTemporal").asText(),
                    fluxo.path("dataInicial").asText(), fluxo.path("dataFinal").asText());
        }
    }

    private record Parcela(String id, IcvCalcInventario caso, BigDecimal kg) {}

    // A API pode representar 2 ha como 2.000000 e o ZIP como 2. Compare números sem perder precisão.
    static void mesmoConteudo(String nome, JsonNode previa, JsonNode oficial) {
        boolean iguais = previa.equals((a, b) -> {
            if (a.isNumber() && b.isNumber()) return a.decimalValue().compareTo(b.decimalValue());
            return a.equals(b) ? 0 : 1;
        }, oficial);
        assertThat(iguais).as("%s da prévia divergem do inventário oficial", nome).isTrue();
    }

    // Na entrega muda apenas a apresentação da versão do motor de remoção de carbono.
    static JsonNode versoesParaEntrega(JsonNode contribuicoes) {
        JsonNode esperadas = contribuicoes.deepCopy();
        for (var c : esperadas) {
            if ("carbon-uptake-wfldb-2019".equals(c.path("versaoMotor").asText())) {
                ((com.fasterxml.jackson.databind.node.ObjectNode) c).put("versaoMotor", "WFLDB 2019");
            }
        }
        return esperadas;
    }

    static void conferir(Map<String, IcvCalcInventario> ciclos, JsonNode previa, JsonNode snapshot) {
        assertThat(previa.required("bloqueiosPublicacao")).isEmpty();
        mesmoConteudo("Contribuições", versoesParaEntrega(previa.required("contribuicoes")), snapshot.required("contribuicoes"));
        mesmoConteudo("Totais", previa.required("subtotalValidado"), snapshot.required("consolidado"));
        conferirRecorte(ciclos, snapshot);
    }

    static void conferirRecorte(Map<String, IcvCalcInventario> ciclos, JsonNode snapshot) {
        assertThat(snapshot.requiredAt("/revisao/estado").asText()).isEqualTo("FINALIZADA");
        assertThat(snapshot.required("ciclos")).hasSize(ciclos.size());
        var parcelas = new HashMap<Grupo, List<Parcela>>();
        for (var item : ciclos.entrySet()) {
            String ciclo = item.getKey();
            var caso = item.getValue();
            caso.conferirCadastro(snapshot, ciclo);
            caso.conferirMotores(snapshot, ciclo);
            var referencia = snapshot.required("fluxosReferencia").valueStream()
                    .filter(r -> ciclo.equals(r.required("cicloId").asText())).findFirst().orElseThrow();
            assertThat(referencia.required("produto").asText()).isEqualTo(caso.produto());
            assertThat(new BigDecimal(referencia.required("quantidade").asText())).isEqualByComparingTo(caso.producaoKg());
            var esperadas = caso.massasEsperadas();
            for (var c : snapshot.required("contribuicoes")) {
                if (!ciclo.equals(c.required("cicloId").asText())) continue;
                var fluxo = new Fluxo(c.required("motor").asText(), c.required("codigoFluxo").asText(), c.required("baseTemporal").asText());
                var massa = esperadas.remove(fluxo);
                assertThat(massa).as("Fluxo previsto uma única vez em %s %s", caso.id, fluxo).isNotNull();
                assertThat(c.required("quantidadeAbsoluta").decimalValue()).as("%s %s", caso.id, fluxo).isEqualByComparingTo(massa);
                assertThat(c.required("produtoReferencia").asText()).isEqualTo(caso.cultura());
                assertThat(c.required("unidade").asText()).isEqualTo("kg");
                assertThat(c.required("dataInicial").asText()).isEqualTo(caso.inicio);
                assertThat(c.required("dataFinal").asText()).isEqualTo(caso.fim);
                if (fluxo.motor.equals("METAIS_PESADOS")) assertThat(c.required("anoReferencia").asText()).isEqualTo("2023/2024");
                boolean anual = fluxo.base.equals("ANUAL");
                var grupo = new Grupo(fluxo.codigo, fluxo.base, anual ? caso.inicio : "", anual ? caso.fim : "");
                parcelas.computeIfAbsent(grupo, k -> new java.util.ArrayList<>()).add(new Parcela(c.required("id").asText(), caso, massa));
            }
            assertThat(esperadas).as("Fluxos ausentes em %s", caso.id).isEmpty();
        }
        assertThat(snapshot.required("contribuicoes")).hasSize(20 * ciclos.size());
        for (var total : snapshot.required("consolidado")) {
            var grupo = Grupo.de(total);
            var partes = parcelas.remove(grupo);
            assertThat(partes).as("Grupo único %s", grupo).isNotEmpty();
            assertThat(total.required("contribuicaoIds").valueStream().map(JsonNode::asText).toList())
                    .containsExactlyInAnyOrderElementsOf(partes.stream().map(Parcela::id).toList());
            assertThat(total.required("quantidadeAbsoluta").decimalValue())
                    .isEqualByComparingTo(partes.stream().map(Parcela::kg).reduce(ZERO, BigDecimal::add));
            var porCultura = partes.stream().collect(Collectors.groupingBy(p -> p.caso.cultura()));
            for (var n : total.required("normalizacoes")) {
                var produto = porCultura.remove(n.required("produtoReferencia").asText());
                assertThat(produto).as("Produto do grupo %s", grupo).isNotEmpty();
                var area = produto.stream().map(p -> p.caso.areaHa).reduce(ZERO, BigDecimal::add);
                var kg = produto.stream().map(p -> p.caso.producaoKg()).reduce(ZERO, BigDecimal::add);
                var massa = produto.stream().map(Parcela::kg).reduce(ZERO, BigDecimal::add);
                assertThat(n.required("areaAtividadeHa").decimalValue()).isEqualByComparingTo(area);
                assertThat(n.required("producaoRealTon").decimalValue().movePointRight(3)).isEqualByComparingTo(kg);
                assertThat(n.required("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo(massa);
                assertThat(n.required("quantidadePorHa").decimalValue()).isEqualByComparingTo(massa.divide(area, 12, HALF_UP));
                assertThat(n.required("quantidadePorKgProduto").decimalValue()).isEqualByComparingTo(massa.divide(kg, 12, HALF_UP));
            }
            assertThat(porCultura).isEmpty();
        }
        assertThat(parcelas).as("Grupos ausentes do consolidado").isEmpty();
    }
}
