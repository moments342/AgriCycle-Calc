package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Decisão efetiva do único teor de aplicação com substituição de padrão admitida. */
final class FatoresAplicacoes {
    static final String N_VINHACA = "nitrogenioTotalKgNM3";
    record Decisao(String valor, String origem, String disponibilidade, String fonte) {
        boolean manual() { return "AJUSTE_APLICACAO".equals(origem); }
        BigDecimal numero() { return "DISPONIVEL".equals(disponibilidade) ? new BigDecimal(valor) : null; }
        String canonico() { return numero() == null ? valor : numero().stripTrailingZeros().toPlainString(); }
    }
    static Decisao vinhaca(DocumentoAgricola.Vinhaca v) {
        boolean manual = v != null && (v.personalizacao() == null ? "MANUAL".equals(v.origemTeorN())
                : v.personalizacao().ativo() && v.personalizacao().campos().contains(N_VINHACA));
        return decidir(v == null ? null : v.origemTeorN(), v == null ? null : v.nitrogenioTotalKgNM3(),
                v == null ? null : v.fonte(), manual, v != null && v.personalizacao() != null);
    }
    static Decisao vinhaca(JsonNode v) {
        var modo = v.path("personalizacao");
        boolean manual = modo.isObject() ? modo.path("ativo").asBoolean() && contem(modo.path("campos"), N_VINHACA) : "MANUAL".equals(v.path("origemTeorN").asText());
        return decidir(v.path("origemTeorN").asText(null), v.path(N_VINHACA).asText(null), v.path("fonte").asText(null), manual, modo.isObject());
    }
    private static Decisao decidir(String origem, String valor, String fonte, boolean manual, boolean convertido) {
        if (!convertido && origem != null && !origem.isBlank() && !List.of("PADRAO_BR", "MANUAL").contains(origem))
            return new Decisao(valor, "AJUSTE_APLICACAO", "INVALIDO", Objects.toString(fonte, ""));
        if (!manual) return new Decisao("0.38", "PADRAO_MODELO", "DISPONIVEL", "amonia/vinhaca.md; padrão brasileiro 0.38 kg N/m3");
        String raw = Objects.toString(valor, ""); String situacao = raw.isBlank() ? "AUSENTE" : "INVALIDO";
        if (raw.matches("\\d+(\\.\\d+)?")) {
            var n = new BigDecimal(raw); if (n.scale() <= 6 && n.precision() - n.scale() <= 18) situacao = "DISPONIVEL";
        }
        return new Decisao(raw, "AJUSTE_APLICACAO", situacao, Objects.toString(fonte, ""));
    }
    static void migrar(ObjectNode documento) {
        for (var etapa : documento.path("etapas")) {
            migrarEntradas(etapa.path("entradas"));
            for (var recorte : etapa.path("recortes")) migrarEntradas(recorte.path("entradas"));
        }
    }
    private static void migrarEntradas(JsonNode entradas) {
        for (var entrada : entradas) if ("VINHACA".equals(entrada.path("tipo").asText())) {
            var v = ((ObjectNode) entrada).withObject("/vinhaca");
            boolean modoAnterior = v.path("personalizacao").isObject();
            var modo = v.withObject("/personalizacao");
            if (contem(modo.path("camposConvertidos"), N_VINHACA)) continue;
            boolean iniciado = !"PADRAO_BR".equals(v.path("origemTeorN").asText()) && (v.has("origemTeorN") || v.has(N_VINHACA));
            if (!modo.has("ativo")) modo.put("ativo", iniciado);
            var campos = modo.withArray("campos"); if (!modoAnterior && iniciado && !contem(campos, N_VINHACA)) campos.add(N_VINHACA);
            modo.withArray("camposConvertidos").add(N_VINHACA);
        }
    }
    static boolean perdeControle(DocumentoAgricola anterior, DocumentoAgricola novo) {
        var novas = novo.etapas().stream().flatMap(e -> java.util.stream.Stream.concat(e.entradas().stream(), e.recortes() == null ? java.util.stream.Stream.empty() : e.recortes().stream().flatMap(r -> r.entradas().stream()))).toList();
        return anterior.etapas().stream().flatMap(e -> java.util.stream.Stream.concat(e.entradas().stream(), e.recortes() == null ? java.util.stream.Stream.empty() : e.recortes().stream().flatMap(r -> r.entradas().stream())))
                .filter(e -> e.vinhaca() != null && e.vinhaca().personalizacao() != null).anyMatch(e -> novas.stream().anyMatch(n -> n.id().equals(e.id()) && n.tipo() == DocumentoAgricola.TipoEntrada.VINHACA && (n.vinhaca() == null || n.vinhaca().personalizacao() == null)));
    }
    private static boolean contem(JsonNode valores, String campo) { for (var v : valores) if (campo.equals(v.asText())) return true; return false; }
}
