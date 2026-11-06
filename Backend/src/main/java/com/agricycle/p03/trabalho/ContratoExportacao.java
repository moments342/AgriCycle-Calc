package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;

/** Validador do subconjunto JSON Schema usado pelos dois schemas locais, sem resolução de rede. */
final class ContratoExportacao {
    static void validar(JsonNode dados, String arquivo, ObjectMapper json) {
        try (var stream = ContratoExportacao.class.getResourceAsStream("/exportacao/" + arquivo + "-v1.schema.json")) {
            if (stream == null) throw new IllegalStateException("Schema de exportação ausente");
            conferir(dados, json.readTree(stream), "$");
        } catch (IOException e) { throw new IllegalStateException("Schema ilegível", e); }
    }
    private static void conferir(JsonNode valor, JsonNode schema, String path) {
        String tipo = schema.path("type").asText();
        boolean certo = switch (tipo) { case "object" -> valor.isObject(); case "array" -> valor.isArray(); case "string" -> valor.isTextual();
            case "integer" -> valor.isIntegralNumber(); case "number" -> valor.isNumber(); default -> tipo.isEmpty(); };
        if (!certo) falhar(path);
        if (schema.has("enum")) { boolean presente = false; for (var permitido : schema.path("enum")) if (permitido.equals(valor)) presente = true; if (!presente) falhar(path); }
        if (valor.isTextual() && valor.asText().length() < schema.path("minLength").asInt()) falhar(path);
        if (valor.isNumber() && schema.has("minimum") && valor.decimalValue().compareTo(new BigDecimal(schema.path("minimum").asText())) < 0) falhar(path);
        if (valor.isArray()) {
            if (valor.size() < schema.path("minItems").asInt()) falhar(path);
            if (schema.has("items")) for (int i = 0; i < valor.size(); i++) conferir(valor.get(i), schema.path("items"), path + "[" + i + "]");
        }
        if (valor.isObject()) {
            for (var campo : schema.path("required")) if (!valor.hasNonNull(campo.asText())) falhar(path + "." + campo.asText());
            var campos = schema.path("properties").fields();
            while (campos.hasNext()) { var campo = campos.next(); if (valor.has(campo.getKey())) conferir(valor.path(campo.getKey()), campo.getValue(), path + "." + campo.getKey()); }
        }
    }
    private static void falhar(String path) { throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Os dados não atendem ao contrato de exportação: " + path); }
}
