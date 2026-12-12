package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Soma massas compatíveis; denominadores são contados uma vez por Ciclo e produto. */
final class ConsolidacaoPrevia {
    private static final List<String> DIMENSOES = List.of("codigoFluxo", "versaoSemantica", "tipo", "substancia", "regiao",
            "compartimento", "subcompartimento", "direcao", "unidade", "baseTemporal", "anoReferencia", "catalogoId", "catalogoVersao", "versaoReferencia");
    private static final List<String> OBRIGATORIAS = List.of("codigoFluxo", "tipo", "substancia", "regiao", "compartimento",
            "subcompartimento", "direcao", "unidade", "baseTemporal", "dataInicial", "dataFinal");
    private final ObjectMapper json;
    ConsolidacaoPrevia(ObjectMapper json) { this.json = json; }

    List<JsonNode> consolidar(List<JsonNode> contribuicoes) {
        Map<List<String>, List<JsonNode>> grupos = new LinkedHashMap<>();
        for (var c : contribuicoes) grupos.computeIfAbsent(chave(c), k -> new ArrayList<>()).add(c);
        return grupos.values().stream().map(this::total).toList();
    }
    static boolean validada(JsonNode c) {
        return "CANONICA".equals(c.path("papel").asText()) && "VALIDADO".equals(c.path("mapeamento").asText())
                && c.path("quantidadeAbsoluta").isNumber() && c.path("quantidadeAbsoluta").decimalValue().signum() >= 0
                && (c.path("quantidadeAbsoluta").decimalValue().signum() != 0 || "CALCULADA".equals(c.path("natureza").asText()))
                && OBRIGATORIAS.stream().allMatch(d -> textoPreenchido(c, d))
                && textoPreenchido(c, residuoManual(c) ? "versaoMapeamento" : "versaoSemantica")
                && (!c.hasNonNull("catalogoId") || (textoPreenchido(c, "catalogoId") && textoPreenchido(c, "catalogoVersao")))
                && Set.of("CICLO", "ANUAL", "EVENTO").contains(c.path("baseTemporal").asText());
    }
    private static boolean textoPreenchido(JsonNode c, String campo) { return c.path(campo).isTextual() && !c.path(campo).asText().isBlank(); }
    private static boolean residuoManual(JsonNode c) {
        return "DECLARADA".equals(c.path("natureza").asText()) && "RESIDUO_SOLIDO".equals(c.path("tipo").asText())
                && c.path("codigoFluxo").asText().startsWith("RESIDUO_DECLARADO:");
    }
    private List<String> chave(JsonNode c) {
        var chave = new ArrayList<>(DIMENSOES.stream().map(d -> c.path(d).asText()).toList());
        chave.add("DECLARADA".equals(c.path("natureza").asText()) ? c.path("versaoMapeamento").asText() : "");
        // Não presumir equivalência entre taxas anuais/eventos com períodos congelados distintos.
        if (!"CICLO".equals(c.path("baseTemporal").asText())) {
            chave.add(c.path("dataInicial").asText()); chave.add(c.path("dataFinal").asText());
        }
        return chave;
    }
    private JsonNode total(List<JsonNode> parcelas) {
        var total = json.createObjectNode();
        DIMENSOES.forEach(d -> { if (parcelas.get(0).has(d)) total.set(d, parcelas.get(0).path(d)); });
        if ("DECLARADA".equals(parcelas.get(0).path("natureza").asText())) {
            total.set("versaoReferencia", parcelas.get(0).path("versaoMapeamento"));
            total.set("versaoMapeamento", parcelas.get(0).path("versaoMapeamento"));
        }
        if (!"CICLO".equals(parcelas.get(0).path("baseTemporal").asText())) {
            total.set("dataInicial", parcelas.get(0).path("dataInicial")); total.set("dataFinal", parcelas.get(0).path("dataFinal"));
        }
        total.put("quantidadeAbsoluta", soma(parcelas, "quantidadeAbsoluta"));
        var ids = total.putArray("contribuicaoIds"); parcelas.forEach(p -> ids.add(p.path("id").asText()));
        Map<List<String>, List<JsonNode>> produtos = new LinkedHashMap<>();
        for (var p : parcelas) produtos.computeIfAbsent(List.of(p.path("produtoReferencia").asText(), p.path("alocacao").asText()), k -> new ArrayList<>()).add(p);
        var normalizacoes = total.putArray("normalizacoes");
        produtos.values().forEach(p -> normalizacoes.add(normalizar(p)));
        return total;
    }
    private ObjectNode normalizar(List<JsonNode> parcelas) {
        var n = json.createObjectNode().put("produtoReferencia", parcelas.get(0).path("produtoReferencia").asText())
                .put("alocacao", parcelas.get(0).path("alocacao").asText());
        Map<String, JsonNode> bases = new LinkedHashMap<>();
        boolean compativel = !n.path("produtoReferencia").asText().isBlank();
        for (var p : parcelas) {
            var anterior = bases.putIfAbsent(p.path("cicloId").asText(), p);
            if (anterior != null && (anterior.path("areaAtividadeHa").decimalValue().compareTo(p.path("areaAtividadeHa").decimalValue()) != 0
                    || anterior.path("producaoRealTon").decimalValue().compareTo(p.path("producaoRealTon").decimalValue()) != 0)) compativel = false;
        }
        var area = soma(bases.values(), "areaAtividadeHa"); var producao = soma(bases.values(), "producaoRealTon");
        if (!compativel || area.signum() <= 0 || producao.signum() <= 0) return n.put("pendencia", "BASES_NORMALIZACAO_INCOMPATIVEIS");
        var quantidade = soma(parcelas, "quantidadeAbsoluta");
        return n.put("quantidadeAbsoluta", quantidade).put("areaAtividadeHa", area).put("producaoRealTon", producao)
                .put("quantidadePorHa", quantidade.divide(area, 12, RoundingMode.HALF_UP))
                .put("quantidadePorKgProduto", quantidade.divide(producao.movePointRight(3), 12, RoundingMode.HALF_UP));
    }
    private BigDecimal soma(Collection<JsonNode> itens, String campo) {
        return itens.stream().map(c -> c.path(campo).decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
