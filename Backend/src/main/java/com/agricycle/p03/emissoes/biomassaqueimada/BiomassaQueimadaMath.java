package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class BiomassaQueimadaMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal GRAMAS_PARA_KG = new BigDecimal("0.001");

    private BiomassaQueimadaMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException("Campo deve ser maior que zero para biomassa queimada: " + campo);
        }
        return valor;
    }
}
