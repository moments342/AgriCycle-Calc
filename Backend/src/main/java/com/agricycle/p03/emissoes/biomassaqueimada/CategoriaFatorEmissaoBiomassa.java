package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;

public enum CategoriaFatorEmissaoBiomassa {
    AGRICULTURAL_RESIDUES("Agricultural residues", "1515", "92", "2.7", "0.07", "2.5"),
    BIOFUEL_BURNING("Biofuel burning", "1550", "78", "6.1", "0.06", "1.1"),
    EXTRA_TROPICAL_FOREST("Extra tropical forest", "1569", "107", "4.7", "0.26", "3"),
    SAVANNA_AND_GRASSLAND("Savanna and grassland", "1613", "65", "2.3", "0.21", "3.9"),
    TROPICAL_FOREST("Tropical Forest", "1580", "104", "6.8", "0.2", "1.6");

    private final String rotulo;
    private final BigDecimal co2GKg;
    private final BigDecimal coGKg;
    private final BigDecimal ch4GKg;
    private final BigDecimal n2oGKg;
    private final BigDecimal noxGKg;

    CategoriaFatorEmissaoBiomassa(
            String rotulo,
            String co2GKg,
            String coGKg,
            String ch4GKg,
            String n2oGKg,
            String noxGKg
    ) {
        this.rotulo = rotulo;
        this.co2GKg = new BigDecimal(co2GKg);
        this.coGKg = new BigDecimal(coGKg);
        this.ch4GKg = new BigDecimal(ch4GKg);
        this.n2oGKg = new BigDecimal(n2oGKg);
        this.noxGKg = new BigDecimal(noxGKg);
    }

    public String rotulo() {
        return rotulo;
    }

    public BigDecimal co2GKg() {
        return co2GKg;
    }

    public BigDecimal coGKg() {
        return coGKg;
    }

    public BigDecimal ch4GKg() {
        return ch4GKg;
    }

    public BigDecimal n2oGKg() {
        return n2oGKg;
    }

    public BigDecimal noxGKg() {
        return noxGKg;
    }
}
