package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;

/** Decisão comum usada no diagnóstico, adaptação e assinatura; não executa motores. */
final class FatoresEfetivos {
    record Efetivo(String valor, String unidade, String tipo, String escopo, String fonte, boolean manual) {
        String disponibilidade() {
            if (valor == null || valor.isBlank()) return "AUSENTE";
            try {
                var numero = new BigDecimal(valor);
                if (!valor.matches("\\d+(\\.\\d+)?") || numero.signum() < 0 || numero.compareTo(new BigDecimal("14")) > 0
                        || numero.scale() > (manual ? 6 : 18)) return "INVALIDO";
                return "DISPONIVEL";
            } catch (NumberFormatException e) { return "INVALIDO"; }
        }
        String valorCanonico() {
            return "DISPONIVEL".equals(disponibilidade()) ? new BigDecimal(valor).stripTrailingZeros().toPlainString() : valor;
        }
    }
    static Efetivo ph(JsonNode soloEtapa, JsonNode soloTalhao, JsonNode contexto) {
        if (PersonalizacaoFatores.usa(soloEtapa, "ph", phEtapaIniciado(soloEtapa))) return ajuste(soloEtapa, "AJUSTE_BLOCO", "ETAPA");
        if (PersonalizacaoFatores.usa(soloTalhao, "ph", false)) return ajuste(soloTalhao, "AJUSTE_TALHAO", "TALHAO");
        if (PersonalizacaoFatores.usa(contexto.path("solo"), "ph", false)) return ajuste(contexto.path("solo"), "AJUSTE_REVISAO", "REVISAO");
        var regional = new Efetivo(contexto.path("fatoresRegionais").path("soilPh").asText(""), "pH", "REGIONAL_CONGELADO", "REVISAO",
                contexto.path("origemFatores").asText(""), false);
        if ("DISPONIVEL".equals(regional.disponibilidade())) return regional;
        for (var candidato : new JsonNode[]{soloEtapa, soloTalhao, contexto.path("solo")}) {
            if (candidato != null && candidato.has("phNecessario")) {
                String escopo = candidato == soloEtapa ? "BLOCO" : candidato == soloTalhao ? "TALHAO" : "REVISAO";
                return new Efetivo(candidato.path("phNecessario").asText(""), "pH", "DADO_NECESSARIO_" + escopo,
                        "BLOCO".equals(escopo) ? "ETAPA" : escopo, "", true);
            }
        }
        return regional;
    }
    static boolean phEtapaIniciado(JsonNode solo) {
        return solo != null && solo.isObject() && (solo.has("ph") || !solo.has("fonte") && !solo.has("phNecessario"));
    }
    private static Efetivo ajuste(JsonNode solo, String tipo, String escopo) {
        return new Efetivo(solo.path("ph").asText(""), "pH", tipo, escopo, solo.path("fonte").asText(""), true);
    }
}
