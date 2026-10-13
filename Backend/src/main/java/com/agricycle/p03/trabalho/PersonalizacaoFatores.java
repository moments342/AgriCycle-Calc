package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import java.util.*;

/** Modo e seleção são independentes dos valores guardados no bloco. */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record PersonalizacaoFatores(boolean ativo, List<String> campos, List<String> camposConvertidos) {
    public PersonalizacaoFatores(boolean ativo, List<String> campos) { this(ativo, campos, List.of("ph")); }
    public void validar(Set<String> permitidos) {
        if (campos == null || campos.contains(null) || campos.size() > 100 || new HashSet<>(campos).size() != campos.size() || !permitidos.containsAll(campos))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecione somente fatores disponíveis neste bloco, sem repetir campos.");
        if (camposConvertidos != null && (camposConvertidos.contains(null) || camposConvertidos.size() > 100 || !permitidos.containsAll(camposConvertidos)
                || new HashSet<>(camposConvertidos).size() != camposConvertidos.size()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Confira os fatores já convertidos deste bloco.");
    }
    static boolean usa(JsonNode bloco, String campo, boolean iniciado) {
        if (bloco == null || !bloco.isObject()) return false;
        if (!bloco.hasNonNull("personalizacao")) return iniciado || bloco.has(campo);
        var modo = bloco.path("personalizacao");
        return modo.path("ativo").asBoolean() && java.util.stream.StreamSupport.stream(modo.path("campos").spliterator(), false).anyMatch(c -> campo.equals(c.asText()));
    }
    static void migrar(ObjectNode bloco, String campo, boolean iniciado) {
        if (bloco.hasNonNull("personalizacao")) {
            var modo = (ObjectNode) bloco.path("personalizacao");
            if (!modo.hasNonNull("camposConvertidos")) modo.putArray("camposConvertidos").add(campo);
            return;
        }
        boolean selecionado = iniciado || bloco.has(campo);
        var modo = bloco.putObject("personalizacao").put("ativo", selecionado);
        var campos = modo.putArray("campos");
        if (selecionado) campos.add(campo);
        modo.putArray("camposConvertidos").add(campo);
    }
}
