package com.agricycle.p03.culturas;

import java.math.BigDecimal;

public enum PerfilFcrCultura {
    ALFAFA("alfafa", "Alfafa", "0.027", "0.019", "1.0", "0.4", "0.9"),
    BARLEY("barley", "Barley", "0.007", "0.014", "1.2", "0.22", "0.89"),
    BEANS_AND_PULSES("beans-and-pulses", "Beans and Pulses", "0.008", "0.008", "2.1", "0.19", "0.91"),
    GENERIC_GRAINS("generic-grains", "Generic grains", "0.006", "0.009", "1.3", "0.22", "0.88"),
    GENERIC_VALUE("generic-value", "Generic value", "0.008", "0.009", "1.0", "0.22", "0.85"),
    GRASS_CLOVER_MIXTURES("grass-clover-mixtures", "Grass-Clover Mixtures", "0.025", "0.016", "0.3", "0.8", "0.9"),
    MAIZE("maize", "Maize", "0.006", "0.007", "1.0", "0.22", "0.87"),
    MILLET("millet", "Millet", "0.007", "0.009", "1.4", "0.22", "0.9"),
    N_FIXING_FORAGES("n-fixing-forages", "N-fixing forages", "0.027", "0.022", "0.3", "0.4", "0.9"),
    NON_LEGUME_HAY("non-legume-hay", "Non-legume hay", "0.015", "0.012", "1.0", "0.54", "0.9"),
    NON_N_FIXING_GORAGES("non-n-fixing-gorages", "Non-N-fixing gorages", "0.015", "0.012", "0.3", "0.54", "0.9"),
    OATS("oats", "Oats", "0.007", "0.008", "1.3", "0.25", "0.89"),
    PEANUTS("peanuts", "Peanuts", "0.016", "0.009", "1.0", "0.22", "0.94"),
    PERENNIAL_GRASSES("perennial-grasses", "Perennial grasses", "0.015", "0.012", "0.3", "0.8", "0.9"),
    POTATOES_AND_TUBERS("potatoes-and-tubers", "Potatoes and Tubers", "0.019", "0.014", "0.4", "0.2", "0.22"),
    RICE("rice", "Rice", "0.007", "0.009", "1.4", "0.16", "0.89"),
    RYE("rye", "Rye", "0.005", "0.011", "1.6", "0.22", "0.88"),
    SORGHUM("sorghum", "Sorghum", "0.007", "0.006", "1.4", "0.22", "0.89"),
    SOYBEANS("soybeans", "Soybeans", "0.008", "0.008", "2.1", "0.19", "0.91"),
    SPRING_WHEAT("spring-wheat", "Spring wheat", "0.006", "0.009", "1.3", "0.28", "0.89"),
    WINTER_WHEAT("winter-wheat", "Winter wheat", "0.006", "0.009", "1.3", "0.23", "0.89");

    private final String codigoCultura;
    private final String nomePlanilha;
    private final BigDecimal nitrogenioAcimaSolo;
    private final BigDecimal nitrogenioAbaixoSolo;
    private final BigDecimal razaoResiduoAcimaSolo;
    private final BigDecimal razaoBiomassaAbaixoSolo;
    private final BigDecimal fracaoMateriaSeca;

    PerfilFcrCultura(
            String codigoCultura,
            String nomePlanilha,
            String nitrogenioAcimaSolo,
            String nitrogenioAbaixoSolo,
            String razaoResiduoAcimaSolo,
            String razaoBiomassaAbaixoSolo,
            String fracaoMateriaSeca
    ) {
        this.codigoCultura = codigoCultura;
        this.nomePlanilha = nomePlanilha;
        this.nitrogenioAcimaSolo = new BigDecimal(nitrogenioAcimaSolo);
        this.nitrogenioAbaixoSolo = new BigDecimal(nitrogenioAbaixoSolo);
        this.razaoResiduoAcimaSolo = new BigDecimal(razaoResiduoAcimaSolo);
        this.razaoBiomassaAbaixoSolo = new BigDecimal(razaoBiomassaAbaixoSolo);
        this.fracaoMateriaSeca = new BigDecimal(fracaoMateriaSeca);
    }

    public String getCodigoCultura() {
        return codigoCultura;
    }

    public String getNomePlanilha() {
        return nomePlanilha;
    }

    public BigDecimal getNitrogenioAcimaSolo() {
        return nitrogenioAcimaSolo;
    }

    public BigDecimal getNitrogenioAbaixoSolo() {
        return nitrogenioAbaixoSolo;
    }

    public BigDecimal getRazaoResiduoAcimaSolo() {
        return razaoResiduoAcimaSolo;
    }

    public BigDecimal getRazaoBiomassaAbaixoSolo() {
        return razaoBiomassaAbaixoSolo;
    }

    public BigDecimal getFracaoMateriaSeca() {
        return fracaoMateriaSeca;
    }
}
