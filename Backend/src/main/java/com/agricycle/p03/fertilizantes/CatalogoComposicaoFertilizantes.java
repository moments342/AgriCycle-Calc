package com.agricycle.p03.fertilizantes;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
public class CatalogoComposicaoFertilizantes {

    private static final String MAPA = "MAPA";
    private static final String WFLDB = "WFLDB";
    private static final List<ComposicaoFertilizante> COMPOSICOES = List.of(
            composicao("Ammonium nitrate (AN)", ".32", "0", "0", MAPA),
            composicao("Ammonium sulphate (AS)", ".20", "0", "0", MAPA),
            composicao("Calcium ammonium nitrate (CAN)", ".20", "0", "0", MAPA),
            composicao("Calcium Nitrate", ".14", "0", "0", MAPA),
            composicao("Di-Ammonium Phosphate (DAP)", ".17", ".45", "0", MAPA),
            composicao("Hyperphosphate", "0", ".26", "0", WFLDB),
            composicao("Magnesium ammonium nitrate", ".10", "0", "0", MAPA),
            composicao("Mono-ammonium phosphate (MAP)", ".09", ".48", "0", MAPA),
            composicao("Potassium chloride (KCl)", "0", "0", ".50", MAPA),
            composicao("Potassium nitrate", ".12", "0", ".44", MAPA),
            composicao("Potassium sulphate", "0", "0", ".48", MAPA),
            composicao("Raw potassium", "0", "0", ".26", WFLDB),
            composicao("Single Superphosphate (SSP)", "0", ".18", "0", MAPA),
            composicao("Thomas meal", "0", ".16", "0", WFLDB),
            composicao("Triple superphosphate (TSP)", "0", ".41", "0", MAPA),
            composicao("Urea", ".45", "0", "0", MAPA),
            composicao("Urea Ammonium Nitrate (UAN)", ".30", "0", "0", "Crop Nutrition"),
            composicao("Urea Ammonium Sulphate (UAS)", ".38", "0", "0", "Referência do catálogo de fertilizantes")
    );

    private final List<ComposicaoFertilizante> composicoes;
    private final Map<String, ComposicaoFertilizante> porNome;

    public CatalogoComposicaoFertilizantes() { this(COMPOSICOES); }

    /** Usa exclusivamente as composições da Revisão; não consulta o catálogo vigente. */
    public CatalogoComposicaoFertilizantes(List<ComposicaoFertilizante> composicoes) {
        this.composicoes = List.copyOf(composicoes);
        this.porNome = criarIndice(this.composicoes);
    }

    public List<ComposicaoFertilizante> listar() {
        return composicoes;
    }

    public Optional<ComposicaoFertilizante> buscar(String nome) {
        return Optional.ofNullable(porNome.get(chave(nome)));
    }

    public ComposicaoFertilizante exigir(String nome) {
        return buscar(nome).orElseThrow(() -> new IllegalArgumentException("Fertilizante nao encontrado no catalogo: " + nome));
    }

    private static Map<String, ComposicaoFertilizante> criarIndice(List<ComposicaoFertilizante> composicoes) {
        Map<String, ComposicaoFertilizante> indice = new LinkedHashMap<>();
        composicoes.forEach(item -> indice.put(chave(item.nome()), item));
        alias(indice, "AN", "Ammonium nitrate (AN)");
        alias(indice, "AMMONIUM_NITRATE_AN", "Ammonium nitrate (AN)");
        alias(indice, "AS", "Ammonium sulphate (AS)");
        alias(indice, "AMMONIUM_SULPHATE_AS", "Ammonium sulphate (AS)");
        alias(indice, "CAN", "Calcium ammonium nitrate (CAN)");
        alias(indice, "CALCIUM_AMMONIUM_NITRATE_CAN", "Calcium ammonium nitrate (CAN)");
        alias(indice, "DAP", "Di-Ammonium Phosphate (DAP)");
        alias(indice, "MAP", "Mono-ammonium phosphate (MAP)");
        alias(indice, "KCl", "Potassium chloride (KCl)");
        alias(indice, "POTASSIUM_NITRATE", "Potassium nitrate");
        alias(indice, "SSP", "Single Superphosphate (SSP)");
        alias(indice, "TSP", "Triple superphosphate (TSP)");
        alias(indice, "Ureia", "Urea");
        alias(indice, "UREA", "Urea");
        alias(indice, "UAN", "Urea Ammonium Nitrate (UAN)");
        alias(indice, "UAS", "Urea Ammonium Sulphate (UAS)");
        return Map.copyOf(indice);
    }

    private static void alias(Map<String, ComposicaoFertilizante> indice, String alias, String nomeCanonico) {
        var composicao = indice.get(chave(nomeCanonico));
        if (composicao != null) indice.put(chave(alias), composicao);
    }

    private static String chave(String valor) {
        if (valor == null) {
            return "";
        }
        String semAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcentos.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    private static ComposicaoFertilizante composicao(String nome, String n, String p2o5, String k2o, String fonte) {
        return new ComposicaoFertilizante(nome, new BigDecimal(n), new BigDecimal(p2o5), new BigDecimal(k2o), fonte);
    }
}
