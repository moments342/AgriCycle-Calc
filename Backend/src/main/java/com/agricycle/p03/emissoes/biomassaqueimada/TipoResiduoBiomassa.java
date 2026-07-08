package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;

public enum TipoResiduoBiomassa {
    WHEAT_RESIDUES("Wheat residues", new BigDecimal("0.9")),
    MAIZE_RESIDUES("Maize residues", new BigDecimal("0.8")),
    RICE_RESIDUES("Rice residues", new BigDecimal("0.8")),
    SUGARCANE("Sugarcane", new BigDecimal("0.8")),
    OTHER_CROPS("Other Crops", new BigDecimal("0.85"));

    private final String rotulo;
    private final BigDecimal fatorCombustao;

    TipoResiduoBiomassa(String rotulo, BigDecimal fatorCombustao) {
        this.rotulo = rotulo;
        this.fatorCombustao = fatorCombustao;
    }

    public String rotulo() {
        return rotulo;
    }

    public BigDecimal fatorCombustao() {
        return fatorCombustao;
    }
}
