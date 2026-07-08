package com.agricycle.p03.emissoes.carbonouptake;

import java.math.BigDecimal;

public enum CulturaFcrCarbonUptake {
    ALFAFA("Alfafa", "0.9"),
    BARLEY("Barley", "0.89"),
    BEANS_AND_PULSES("Beans and Pulses", "0.91"),
    GENERIC_GRAINS("Generic grains", "0.88"),
    GENERIC_VALUE("Generic value", "0.85"),
    GRASS_CLOVER_MIXTURES("Grass-Clover Mixtures", "0.9"),
    MAIZE("Maize", "0.87"),
    MILLET("Millet", "0.9"),
    N_FIXING_FORAGES("N-fixing forages", "0.9"),
    NON_LEGUME_HAY("Non-legume hay", "0.9"),
    NON_N_FIXING_GORAGES("Non-N-fixing gorages", "0.9"),
    OATS("Oats", "0.89"),
    PEANUTS("Peanuts", "0.94"),
    PERENNIAL_GRASSES("Perennial grasses", "0.9"),
    POTATOES_AND_TUBERS("Potatoes and Tubers", "0.22"),
    RICE("Rice", "0.89"),
    RYE("Rye", "0.88"),
    SORGHUM("Sorghum", "0.89"),
    SOYBEANS("Soybeans", "0.91"),
    SPRING_WHEAT("Spring wheat", "0.89"),
    WINTER_WHEAT("Winter wheat", "0.89");

    private final String nomePlanilha;
    private final BigDecimal fracaoMateriaSeca;

    CulturaFcrCarbonUptake(String nomePlanilha, String fracaoMateriaSeca) {
        this.nomePlanilha = nomePlanilha;
        this.fracaoMateriaSeca = new BigDecimal(fracaoMateriaSeca);
    }

    public String getNomePlanilha() {
        return nomePlanilha;
    }

    public BigDecimal getFracaoMateriaSeca() {
        return fracaoMateriaSeca;
    }
}
