package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.HashSet;
import java.util.Objects;

/** Seleciona a bibliografia local e congela suas citações junto aos dados da exportação. */
final class ReferenciasBibliograficas {
    private ReferenciasBibliograficas() { }

    static ObjectNode selecionar(JsonNode motores, ObjectMapper json) {
        try (var input = Objects.requireNonNull(ReferenciasBibliograficas.class.getResourceAsStream("/exportacao/bibliografia-v1.json"))) {
            ObjectNode catalogo = (ObjectNode) json.readTree(input);
            var ativos = new HashSet<String>();
            for (var motor : motores) if ("ATUAL".equals(motor.path("situacao").asText()) && motor.hasNonNull("snapshotAtual"))
                ativos.add(motor.path("motor").asText());
            ObjectNode selecionadas = catalogo.deepCopy();
            var referencias = selecionadas.putArray("referencias");
            for (var referencia : catalogo.path("referencias")) {
                if (referencia.path("adiadaNoMvp").asBoolean()) continue;
                boolean incluir = referencia.path("motores").isEmpty();
                for (var motor : referencia.path("motores")) incluir |= ativos.contains(motor.asText());
                if (incluir) referencias.add(referencia);
            }
            return selecionadas;
        } catch (IOException e) { throw new IllegalStateException("Não foi possível carregar as referências bibliográficas da exportação", e); }
    }
}
