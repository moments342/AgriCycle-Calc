package com.agricycle.p03;

import com.agricycle.p03.emissoes.IcvCalc;
import com.agricycle.p03.emissoes.TipoCalculoEmissao;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Milho em 2 ha de Mato Grosso. Relaciona as referências de queima e de PestLCI aos fluxos finais. */
final class IcvCalcQueimaDefensivos {
    private static final String QUEIMA = "queima-residuos-milho";
    private static final String PEST = "pest-sc42-mt";
    private static final BigDecimal TOLERANCIA = new BigDecimal("1e-12");

    private IcvCalcQueimaDefensivos() {}

    static void preencher(ObjectNode doc, String talhao) {
        doc.withObject("/contextoCarbono/lucBrluc/taxa").put("valor", "0.25");
        var evento = doc.putObject("queima").put("modo", "DISTRIBUIDA").putArray("recortes").addObject()
                .put("id", UUID.randomUUID().toString()).put("talhaoId", talhao).put("declaracao", "INFORMADO")
                .put("tipoResiduo", "MAIZE_RESIDUES").put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES")
                .put("fonte", "Ocorrência sintética de resíduos de milho");
        medida(evento, "areaQueimadaHa", IcvCalc.entrada(QUEIMA, "BR - Calc!G206"), "ha", 6);
        medida(evento, "massaCombustivelKgHa", IcvCalc.entrada(QUEIMA, "BR - Calc!G207"), "kg/ha", 6);

        var etapa = doc.withArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "DEFENSIVOS").put("nome", "Defensivos").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA").putArray("talhaoIds").add(talhao);
        etapa.putArray("entradas");
        var entrada = etapa.putArray("recortes").addObject().put("talhaoId", talhao).put("declaracao", "INFORMADO")
                .putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "DEFENSIVO")
                .put("produto", "Produto sintético").put("declaracao", "INFORMADO");
        // A dose comercial não deve multiplicar o vetor externo de 1 kg/ha.
        medida(entrada, "quantidade", new BigDecimal("2.5"), "kg/ha", 6);
        var registro = entrada.putArray("pestLci").addObject().put("id", UUID.randomUUID().toString())
                .put("substancia", "SC42").put("cas", "").put("versao", "Consensus 1.0")
                .put("fonte", "DTU OLCA-Pest DefaultEmissions V1.0, NoBufferRes!43");
        registro.putObject("secundaria");
        var inicial = registro.putObject("inicial");
        var colunas = List.of("AIR", "FIELD_SOIL_SURFACE", "LEAF_SURFACE", "OFF_FIELD_SURFACE");
        for (int i = 0; i < colunas.size(); i++)
            medida(inicial, colunas.get(i), IcvCalc.entrada(PEST, "BR - Calc!" + "CDEF".charAt(i) + "325"), "kg/ha", 12);
    }

    private static void medida(ObjectNode no, String chave, BigDecimal valor, String unidade, int escala) {
        no.putObject(chave).put("valor", valor.toPlainString()).put("unidade", unidade).put("escala", escala);
    }

    static void conferir(JsonNode snapshot) {
        var motores = snapshot.required("motores").valueStream().collect(Collectors.toMap(m -> m.required("motor").asText(), m -> m));
        var catalogo = TipoCalculoEmissao.tiposCalculaveis();
        assertThat(catalogo).hasSize(12);
        assertThat(IcvCalc.motores()).containsExactlyInAnyOrderElementsOf(catalogo.stream()
                .map(IcvCalcQueimaDefensivos::codigoMotor).toList());
        assertThat(motores.keySet()).hasSize(11).containsExactlyInAnyOrderElementsOf(catalogo.stream()
                .filter(TipoCalculoEmissao::ativo).map(IcvCalcQueimaDefensivos::codigoMotor).toList());
        motores.forEach((nome, m) -> assertThat(m.required("situacao").asText()).as(nome).isEqualTo("ATUAL"));
        var fluxos = snapshot.required("contribuicoes");
        assertThat(fluxos).hasSize(29);
        assertThat(fluxos.valueStream().map(c -> c.required("motor").asText()).collect(Collectors.toSet())).isEqualTo(motores.keySet());
        var doc = snapshot.requiredAt("/ciclos/0/documento");
        var talhao = doc.requiredAt("/talhaoIds/0");
        var queima = motores.get("BIOMASSA_QUEIMADA").required("snapshotAtual");
        assertThat(queima.requiredAt("/adaptacao/origensQueima/0/id")).isEqualTo(doc.requiredAt("/queima/recortes/0/id"));
        assertThat(queima.requiredAt("/adaptacao/origensQueima/0/talhaoId")).isEqualTo(talhao);
        assertThat(queima.requiredAt("/resultado/massaQueimadaKg").decimalValue()).isEqualByComparingTo("400");
        var gases = Map.of("CO2", 212, "CO", 213, "CH4", 214, "N2O", 215, "NOx", 216);
        var emissoes = fluxos.valueStream().filter(c -> "BIOMASSA_QUEIMADA".equals(c.path("motor").asText()))
                .collect(Collectors.toMap(c -> c.required("substancia").asText(), c -> c));
        assertThat(emissoes.keySet()).isEqualTo(gases.keySet());
        gases.forEach((gas, linha) -> {
            var c = emissoes.get(gas);
            assertThat(c.required("snapshotId")).isEqualTo(queima.required("id"));
            assertThat(c.required("baseTemporal").asText()).isEqualTo("EVENTO");
            IcvCalc.conferir(QUEIMA, "BR - Calc!G" + linha, c.required("quantidadeAbsoluta").decimalValue());
        });

        var pest = motores.get("PESTICIDAS_PESTLCI").required("snapshotAtual");
        var aplicacao = pest.requiredAt("/resultado/aplicacoes/0");
        var entrada = doc.requiredAt("/etapas/1/recortes/0/entradas/0");
        assertThat(new BigDecimal(entrada.requiredAt("/quantidade/valor").asText())).isEqualByComparingTo("2.5");
        // ADR 0028 mantém os destinos originais da planilha apenas como diagnóstico.
        var linhas = List.of(806, 1339, 1510, 1157);
        for (int i = 0; i < linhas.size(); i++) {
            var valor = i == 0 ? aplicacao.required("ar") : aplicacao.required("projecoesLegadas").required(i - 1);
            IcvCalc.conferir(PEST, "BR - LCI!D" + linhas.get(i), valor.required("quantidadeKgHa").decimalValue(), "1e-12");
            IcvCalc.conferir(PEST, "BR - LCI!E" + linhas.get(i), valor.required("quantidadeKgPorKgProduto").decimalValue(), "1e-12");
        }
        // Frações regionais O1098:Q1098 da validação independente do SC42, aplicadas a 2 ha.
        var porHa = Map.of("AR/NAO_ESPECIFICADO", "0.1", "SOLO/AGRICOLA", "0.892803190891367",
                "SOLO/NATURAL", "0.007105353462402956", "AGUA/SUPERFICIAL", "0.00009145564623009314");
        var parcelas = fluxos.valueStream().filter(c -> "PESTICIDAS_PESTLCI".equals(c.path("motor").asText()))
                .collect(Collectors.toMap(c -> c.required("compartimento").asText() + "/" + c.required("subcompartimento").asText(), c -> c));
        assertThat(parcelas.keySet()).isEqualTo(porHa.keySet());
        parcelas.forEach((destino, c) -> {
            assertThat(c.required("snapshotId")).isEqualTo(pest.required("id"));
            assertThat(c.required("talhaoId")).isEqualTo(talhao);
            assertThat(c.required("aplicacaoId")).isEqualTo(entrada.required("id"));
            assertThat(c.required("registroId")).isEqualTo(entrada.requiredAt("/pestLci/0/id"));
            assertThat(c.required("baseTemporal").asText()).isEqualTo("CICLO");
            assertThat(c.required("quantidadeAbsoluta").decimalValue()).as(destino)
                    .isCloseTo(new BigDecimal(porHa.get(destino)).multiply(BigDecimal.TWO), within(TOLERANCIA));
        });
        assertThat(parcelas.values().stream().map(c -> c.required("quantidadeAbsoluta").decimalValue())
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isCloseTo(BigDecimal.TWO, within(TOLERANCIA));
    }

    private static String codigoMotor(TipoCalculoEmissao tipo) {
        return tipo == TipoCalculoEmissao.AMONIA_BR ? "AMONIA" : tipo.name();
    }
}
