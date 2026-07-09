package com.agricycle.p03.emissoes.n2oar;

import java.math.BigDecimal;

public enum TipoResiduoCombustaoN2OAr {
    WHEAT_RESIDUES("Wheat residues", "0.9"),
    MAIZE_RESIDUES("Maize residues", "0.8"),
    RICE_RESIDUES("Rice residues", "0.8"),
    SUGARCANE("Sugarcane", "0.8"),
    OTHER_CROPS("Other Crops", "0.85");

    private final String descricao;
    private final BigDecimal fatorCombustao;

    TipoResiduoCombustaoN2OAr(String descricao, String fatorCombustao) {
        this.descricao = descricao;
        this.fatorCombustao = new BigDecimal(fatorCombustao);
    }

    public String descricao() {
        return descricao;
    }

    BigDecimal fatorCombustao() {
        return fatorCombustao;
    }
}
