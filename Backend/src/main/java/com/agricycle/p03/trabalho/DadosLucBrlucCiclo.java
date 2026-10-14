package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.Set;

/** Taxa externa necessária: mesma decisão para diagnóstico, preparação e atualidade. */
final class DadosLucBrlucCiclo {
    private DadosLucBrlucCiclo() { }
    record Taxa(BigDecimal valor, String disponibilidade, String motivo) {
        boolean positiva() { return valor != null && valor.signum() > 0; }
    }
    static Taxa taxa(DocumentoAgricola.Medida medida) {
        if (medida == null || medida.valor() == null || medida.valor().isBlank())
            return new Taxa(null, "AUSENTE", "Informe a taxa externa anual. Ausência não equivale a zero.");
        if (!Set.of("tCO2/ha/ano", "t CO2/ha/ano").contains(medida.unidade()))
            return new Taxa(null, "INVALIDO", "A taxa BRLUC deve estar em tCO2/ha/ano.");
        try {
            var valor = AdaptadorCarbonoComum.decimal(medida.valor(), "Taxa anual BRLUC");
            if (valor.scale() > medida.escala()) return new Taxa(null, "INVALIDO", "Confira as casas decimais da taxa; respeite a escala declarada.");
            return new Taxa(valor, "DISPONIVEL", "Taxa externa anual integral; sem rateio pelos dias do Ciclo.");
        } catch (ApiException erro) { return new Taxa(null, "INVALIDO", erro.getMessage()); }
    }
    static Taxa taxa(JsonNode luc) {
        var medida = luc.path("taxa");
        return taxa(medida.isObject() ? new DocumentoAgricola.Medida(medida.path("valor").asText(""), medida.path("unidade").asText(""), medida.path("escala").asInt(6)) : null);
    }
    static ObjectNode assinatura(JsonNode luc, ObjectMapper json) {
        var taxa = taxa(luc);
        var efetiva = json.createObjectNode().put("disponibilidade", taxa.disponibilidade()).put("origem", "MANUAL").put("baseTemporal", "ANUAL");
        if (taxa.valor() == null) efetiva.set("taxaInvalida", luc.path("taxa"));
        else efetiva.put("taxa", taxa.valor().stripTrailingZeros().toPlainString()).put("unidade", "tCO2/ha/ano");
        if (taxa.positiva()) for (String campo : Set.of("periodoBrluc", "produtoAgricola", "geografiaBrluc")) efetiva.put(campo, luc.path(campo).asText("").trim());
        return efetiva;
    }
    static void normalizarMedidas(JsonNode valor) {
        if (valor.isObject() && valor.has("valor") && valor.has("unidade")) {
            try { ((ObjectNode) valor).put("valor", new BigDecimal(valor.path("valor").asText()).stripTrailingZeros().toPlainString()); }
            catch (NumberFormatException ignorado) { /* Dado inválido permanece distinguível. */ }
        }
        valor.forEach(DadosLucBrlucCiclo::normalizarMedidas);
    }
}
