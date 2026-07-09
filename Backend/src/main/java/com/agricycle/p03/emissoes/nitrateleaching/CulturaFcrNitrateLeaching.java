package com.agricycle.p03.emissoes.nitrateleaching;

import java.math.BigDecimal;

public enum CulturaFcrNitrateLeaching {
    ALFAFA("Alfafa", "0.027", "0.019", "1.0", "0.4", "0.9"),
    BARLEY("Barley", "0.007", "0.014", "1.2", "0.22", "0.89"),
    BEANS_AND_PULSES("Beans and Pulses", "0.008", "0.008", "2.1", "0.19", "0.91"),
    GENERIC_GRAINS("Generic grains", "0.006", "0.009", "1.3", "0.22", "0.88"),
    GENERIC_VALUE("Generic value", "0.008", "0.009", "1.0", "0.22", "0.85"),
    GRASS_CLOVER_MIXTURES("Grass-Clover Mixtures", "0.025", "0.016", "0.3", "0.8", "0.9"),
    MAIZE("Maize", "0.006", "0.007", "1.0", "0.22", "0.87"),
    MILLET("Millet", "0.007", "0.009", "1.4", "0.22", "0.9"),
    N_FIXING_FORAGES("N-fixing forages", "0.027", "0.022", "0.3", "0.4", "0.9"),
    NON_LEGUME_HAY("Non-legume hay", "0.015", "0.012", "1.0", "0.54", "0.9"),
    NON_N_FIXING_GORAGES("Non-N-fixing gorages", "0.015", "0.012", "0.3", "0.54", "0.9"),
    OATS("Oats", "0.007", "0.008", "1.3", "0.25", "0.89"),
    PEANUTS("Peanuts", "0.016", "0.009", "1.0", "0.22", "0.94"),
    PERENNIAL_GRASSES("Perennial grasses", "0.015", "0.012", "0.3", "0.8", "0.9"),
    POTATOES_AND_TUBERS("Potatoes and Tubers", "0.019", "0.014", "0.4", "0.2", "0.22"),
    RICE("Rice", "0.007", "0.009", "1.4", "0.16", "0.89"),
    RYE("Rye", "0.005", "0.011", "1.6", "0.22", "0.88"),
    SORGHUM("Sorghum", "0.007", "0.006", "1.4", "0.22", "0.89"),
    SOYBEANS("Soybeans", "0.008", "0.008", "2.1", "0.19", "0.91"),
    SPRING_WHEAT("Spring wheat", "0.006", "0.009", "1.3", "0.28", "0.89"),
    WINTER_WHEAT("Winter wheat", "0.006", "0.009", "1.3", "0.23", "0.89");

    private final String descricao;
    private final BigDecimal nitrogenioAcimaSolo;
    private final BigDecimal nitrogenioAbaixoSolo;
    private final BigDecimal razaoResiduoAcimaSolo;
    private final BigDecimal razaoBiomassaAbaixoSolo;
    private final BigDecimal fracaoMateriaSeca;

    CulturaFcrNitrateLeaching(
            String descricao,
            String nitrogenioAcimaSolo,
            String nitrogenioAbaixoSolo,
            String razaoResiduoAcimaSolo,
            String razaoBiomassaAbaixoSolo,
            String fracaoMateriaSeca
    ) {
        this.descricao = descricao;
        this.nitrogenioAcimaSolo = new BigDecimal(nitrogenioAcimaSolo);
        this.nitrogenioAbaixoSolo = new BigDecimal(nitrogenioAbaixoSolo);
        this.razaoResiduoAcimaSolo = new BigDecimal(razaoResiduoAcimaSolo);
        this.razaoBiomassaAbaixoSolo = new BigDecimal(razaoBiomassaAbaixoSolo);
        this.fracaoMateriaSeca = new BigDecimal(fracaoMateriaSeca);
    }

    public String descricao() {
        return descricao;
    }

    BigDecimal nitrogenioAcimaSolo() {
        return nitrogenioAcimaSolo;
    }

    BigDecimal nitrogenioAbaixoSolo() {
        return nitrogenioAbaixoSolo;
    }

    BigDecimal razaoResiduoAcimaSolo() {
        return razaoResiduoAcimaSolo;
    }

    BigDecimal razaoBiomassaAbaixoSolo() {
        return razaoBiomassaAbaixoSolo;
    }

    BigDecimal fracaoMateriaSeca() {
        return fracaoMateriaSeca;
    }
}
