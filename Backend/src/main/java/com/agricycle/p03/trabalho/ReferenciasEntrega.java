package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Projeta as origens para os arquivos de entrega sem alterar a revisão oficial. */
final class ReferenciasEntrega {
    private ReferenciasEntrega() { }

    private record Regras(List<String> camposInternos, List<String> marcas, String aba, String coordenada, String campoOrigem) { }

    private static Regras carregar() {
        try (var arquivo = ReferenciasEntrega.class.getResourceAsStream("/referencias-tecnicas.json")) {
            return new ObjectMapper().readValue(arquivo, Regras.class);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível carregar as regras de apresentação das referências", e);
        }
    }

    private static final Regras REGRAS = carregar();
    private static final int IGNORAR_CAIXA = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern TECNICA = Pattern.compile(String.join("|", REGRAS.marcas()), IGNORAR_CAIXA);
    private static final Pattern ABA = Pattern.compile(REGRAS.aba(), IGNORAR_CAIXA);
    private static final Pattern COORDENADA = Pattern.compile(REGRAS.coordenada());
    private static final Pattern CAMPO_ORIGEM = Pattern.compile(REGRAS.campoOrigem(), IGNORAR_CAIXA);

    static boolean tecnica(String texto, boolean fonte) {
        // Fora das fontes, nomes como SC42 identificam substâncias, não endereços.
        return TECNICA.matcher(texto).find()
                || (fonte && (ABA.matcher(texto).find() || COORDENADA.matcher(texto).matches()));
    }

    static ObjectNode preparar(ObjectNode original) {
        ObjectNode entrega = original.deepCopy();
        if (entrega.at("/bibliografia/proveniencia") instanceof ObjectNode origem)
            origem.remove("arquivo");
        for (var referencia : entrega.at("/bibliografia/referencias")) {
            if (referencia instanceof ObjectNode item) {
                item.put("id", "ref-" + PacoteIcv.sha256(item.path("citacao").asText()
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)).substring(0, 16));
            }
        }
        apresentar(entrega, false);
        return entrega;
    }

    private static JsonNode apresentar(JsonNode valor, boolean fonte) {
        if (valor instanceof ObjectNode objeto) {
            objeto.remove(REGRAS.camposInternos());
            if (objeto.path("campoOrigem").asText().matches("[A-Z]\\d+(?:\\+[A-Z]\\d+)*"))
                objeto.remove("campoOrigem");
            if (objeto.has("D798")) objeto.set("oxidosNitrogenio", objeto.remove("D798"));
            if (objeto.has("D797")) objeto.set("oxidoNitroso", objeto.remove("D797"));
            objeto.fields().forEachRemaining(campo -> {
                boolean referencia = CAMPO_ORIGEM.matcher(campo.getKey()).find();
                campo.setValue(apresentar(campo.getValue(), referencia));
            });
        } else if (valor instanceof ArrayNode lista) {
            for (int i = 0; i < lista.size(); i++) lista.set(i, apresentar(lista.get(i), fonte));
        } else if (valor.isTextual() && tecnica(valor.asText(), fonte)) {
            return TextNode.valueOf(descricao(valor.asText()));
        }
        return valor;
    }

    private static String descricao(String origem) {
        var codigo = origem.toUpperCase(Locale.ROOT);
        if (codigo.contains("WFLDB-2019") || codigo.contains("WFLDB 2019")) return "WFLDB 2019";
        if (codigo.contains("AGRICULTURAL_SOIL_FACTOR")) return "Fator regional de solo agrícola";
        if (codigo.contains("N2O_AR_E133")) return "Renovação anual padrão";
        if ("WORKBOOK".equals(origem)) return "LEGADO";
        if ("workbook-residuos-manual-v1".equals(origem)) return "residuos-manual-v1";
        if (origem.contains("edição manual")) return "Valores de referência editados manualmente";
        if (origem.contains("torta de filtro nem chorume bovino"))
            return "O cálculo de amônia não inclui torta de filtro nem chorume bovino.";
        if (origem.contains("G212")) return "CO₂ biogênico zerado para resíduos agrícolas.";
        if (origem.contains("média fixa SP")) return "Média fixa de SP (35%) e MG (65%), sem regionalização";
        if (origem.contains("fatores-regionais-br.csv")) return "Referência regional";
        if (origem.startsWith("WFLDB")) return "WFLDB";
        if (origem.startsWith("DTU OLCA-Pest")) return "DTU OLCA-Pest DefaultEmissions V1.0";
        if (origem.contains("D227 * 1000")) return "Conversão de toneladas para quilogramas (× 1000)";
        return "Referência do método";
    }
}
