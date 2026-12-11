package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

final class CatalogoInsumosIcv {
    private CatalogoInsumosIcv() { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Produto(String codigo, DocumentoAgricola.TipoEntrada tipo, String unidade) {
        Set<String> unidades() {
            if (tipo == DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL) return Set.of("kg/ha", "L/ha");
            return switch (unidade) {
                case "kg" -> Set.of("kg", "kg/ha", "t", "t/ha");
                case "m3" -> Set.of("m3", "m3/ha", "L", "L/ha");
                case "MJ" -> Set.of("MJ", "MJ/ha");
                case "kWh" -> Set.of("kWh", "kWh/ha");
                default -> throw new IllegalStateException("Unidade de catálogo inválida: " + unidade);
            };
        }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Catalogo(List<Produto> produtos) { }

    private static final Map<String, Produto> PRODUTOS = carregar();

    static Produto buscar(String codigo) {
        return codigo == null ? null : PRODUTOS.get(codigo);
    }

    private static Map<String, Produto> carregar() {
        try (var arquivo = CatalogoInsumosIcv.class.getResourceAsStream("/catalogo-insumos-icv-v1.json")) {
            if (arquivo == null) throw new IllegalStateException("Catálogo de insumos ICVCalc ausente.");
            var dados = new ObjectMapper().readValue(arquivo, Catalogo.class);
            return dados.produtos().stream().collect(Collectors.toUnmodifiableMap(Produto::codigo, Function.identity()));
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível carregar o catálogo de insumos ICVCalc.", e);
        }
    }
}
