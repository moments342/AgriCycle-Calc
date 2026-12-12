package com.agricycle.p03.emissoes;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Resultados de fórmulas da ICVCalc, reproduzíveis com docs/validacao-icvcalc/recalcular.ps1. */
public final class IcvCalc {
    private IcvCalc() {}

    private static final Map<String, JsonNode> CASOS = carregar();

    private static Map<String, JsonNode> carregar() {
        var json = new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
        var casos = new HashMap<String, JsonNode>();
        try {
            var arquivos = new PathMatchingResourcePatternResolver().getResources("classpath:/icvcalc/*.json");
            for (var arquivo : arquivos) {
                var grupo = json.readTree(arquivo.getURL());
                if (!grupo.isArray() || grupo.isEmpty()) throw new IllegalStateException("Grupo inválido em " + arquivo);
                for (var caso : grupo) {
                    String id = caso.required("id").asText();
                    if (id.isBlank() || casos.putIfAbsent(id, caso) != null)
                        throw new IllegalStateException("Cenário sem identificação única em " + arquivo + " " + id);
                    var saidas = caso.required("saidas");
                    if (!saidas.isObject() || saidas.isEmpty()) throw new IllegalStateException("Cenário sem saídas " + id);
                    saidas.properties().forEach(par -> {
                        if (!par.getValue().isNumber() || caso.required("entradas").has(par.getKey()))
                            throw new IllegalStateException("Saída inválida ou fixada como entrada " + id + " " + par.getKey());
                    });
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(casos);
    }

    public static Set<String> motores() {
        return CASOS.values().stream().map(c -> c.required("motor").asText()).collect(Collectors.toSet());
    }

    private static BigDecimal numero(String id, String grupo, String celula) {
        var caso = CASOS.get(id);
        if (caso == null) throw new IllegalArgumentException("Cenário desconhecido " + id);
        var valor = caso.required(grupo).required(celula);
        assertThat(valor.isNumber()).as("%s %s %s deve ser numérico", id, grupo, celula).isTrue();
        return valor.decimalValue();
    }

    public static BigDecimal entrada(String id, String celula) {
        return numero(id, "entradas", celula);
    }

    public static BigDecimal referencia(String id, String celula) {
        return numero(id, "saidas", celula);
    }

    public static void conferir(String id, String celula, BigDecimal obtido) {
        conferir(id, celula, obtido, "0.000001");
    }

    public static void conferir(String id, String celula, BigDecimal obtido, String toleranciaAbsoluta) {
        assertThat(obtido).as("%s | %s", id, celula)
                .isCloseTo(referencia(id, celula), within(new BigDecimal(toleranciaAbsoluta)));
    }
}
