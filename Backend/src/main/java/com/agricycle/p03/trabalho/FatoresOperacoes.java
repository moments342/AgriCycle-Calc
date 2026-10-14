package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Seleção dos dois ajustes de dias já admitidos; não modifica a calculadora de alocação. */
final class FatoresOperacoes {
    static final List<String> CAMPOS = List.of("diasInformados", "diasPadrao");
    record Dias(String campo, String valor) { boolean manual() { return campo != null; } }
    static Dias dias(LinhaAlocacaoOperacao linha) {
        var modo = linha.personalizacao();
        for (var campo : CAMPOS) {
            String valor = "diasInformados".equals(campo) ? linha.diasInformados() : linha.diasPadrao();
            if (modo == null ? valor != null && !valor.isBlank() : modo.ativo() && modo.campos().contains(campo)) return new Dias(campo, valor);
        }
        return new Dias(null, null);
    }
    static Dias dias(JsonNode linha) {
        var modo = linha.path("personalizacao");
        for (var campo : CAMPOS) {
            var valor = linha.path(campo);
            boolean usa = modo.isObject() ? modo.path("ativo").asBoolean() && java.util.stream.StreamSupport.stream(modo.path("campos").spliterator(), false).anyMatch(c -> campo.equals(c.asText())) : valor.isTextual() && !valor.asText().isBlank();
            if (usa) return new Dias(campo, valor.asText(""));
        }
        return new Dias(null, null);
    }
    static void migrar(JsonNode bloco) {
        for (var linha : bloco.path("alocacao").path("culturas")) if (linha.isObject()) {
            var l = (ObjectNode) linha;
            boolean existente = l.path("personalizacao").isObject();
            var modo = l.withObject("personalizacao");
            var convertidos = new LinkedHashSet<String>(); modo.path("camposConvertidos").forEach(c -> convertidos.add(c.asText()));
            var selecionados = new LinkedHashSet<String>(); modo.path("campos").forEach(c -> selecionados.add(c.asText()));
            for (var campo : CAMPOS) if (!convertidos.contains(campo)) {
                if ((!existente || modo.has("camposConvertidos")) && l.has(campo)) selecionados.add(campo);
                convertidos.add(campo);
            }
            if (!existente) modo.put("ativo", !selecionados.isEmpty());
            modo.putArray("campos").addAll(selecionados.stream().map(modo::textNode).toList());
            modo.putArray("camposConvertidos").addAll(convertidos.stream().map(modo::textNode).toList());
        }
    }
    static boolean perdeControle(OperacoesCiclo antes, OperacoesCiclo depois) {
        if (antes == null || antes.alocacao() == null || depois == null || depois.alocacao() == null) return false; // remoção/troca explícita do bloco
        for (var l : antes.alocacao().culturas()) if (l.personalizacao() != null)
            for (var nova : depois.alocacao().culturas()) if (l.id().equals(nova.id()) && nova.personalizacao() == null) return true;
        return false;
    }
    static ObjectNode assinatura(JsonNode bloco) {
        var efetivo = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        if (!bloco.isObject()) return efetivo;
        copiar(bloco, efetivo, "modo", "modoAlocacao");
        if ("RESUMIDO".equals(bloco.path("modo").asText())) copiar(bloco.path("resumo"), efetivo.putObject("resumo"), "id", "consumo", "fracaoBiodiesel");
        else {
            var ops = efetivo.putArray("operacoes");
            for (var op : bloco.path("operacoes")) {
                var o = ops.addObject(); copiar(op, o, "id", "nomeOperacao", "tier", "consumo", "fracaoBiodiesel", "equipamento");
                if ("L/h".equals(op.at("/consumo/unidade").asText())) copiar(op, o, "rendimento");
                switch (bloco.path("modoAlocacao").asText()) { case "MANUAL" -> copiar(op, o, "fatorAlocacao"); case "AVANCADA" -> copiar(op, o, "alvoAlocacao", "anosOperacao"); }
            }
            if ("AVANCADA".equals(bloco.path("modoAlocacao").asText())) {
                var a = efetivo.putObject("alocacao"); var sistema = bloco.path("alocacao");
                var anos = sistema.path("anosSistema").asText("");
                if (!anos.isBlank() && !anos.matches("0+(\\.0+)?")) copiar(sistema, a, "anosSistema");
                else copiar(sistema, a, "anosSistema", "dataPlantioPrimeiraCultura", "dataColheitaUltimaCultura");
                var culturas = a.putArray("culturas");
                for (var linha : sistema.path("culturas")) { var l = culturas.addObject(); copiar(linha, l, "id", "nomeCultura", "fracaoArea", "tratamento"); var d = dias(linha); if (d.manual()) l.put("diasPersonalizados", numero(d.valor())); }
            }
        }
        return efetivo;
    }
    private static final Set<String> NUMEROS = Set.of("fracaoBiodiesel", "fatorAlocacao", "anosOperacao", "anosSistema", "fracaoArea");
    private static String numero(String valor) {
        if (valor == null) return "";
        try { return new java.math.BigDecimal(valor).stripTrailingZeros().toPlainString(); }
        catch (NumberFormatException erro) { return valor; }
    }
    private static void copiar(JsonNode de, ObjectNode para, String... campos) {
        for (var c : campos) if (de.hasNonNull(c)) {
            if (NUMEROS.contains(c)) para.put(c, numero(de.get(c).asText()));
            else if (Set.of("consumo", "rendimento").contains(c) && de.get(c).isObject()) {
                var medida = para.putObject(c); medida.put("valor", numero(de.get(c).path("valor").asText(""))); medida.set("unidade", de.get(c).path("unidade"));
            } else para.set(c, de.get(c));
        }
    }
}
