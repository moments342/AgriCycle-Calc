package com.agricycle.p03.emissoes.lucbrluc;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class LucBrlucMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal TONELADA_PARA_KG = new BigDecimal("1000");

    private LucBrlucMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException("Campo deve ser maior que zero para LUC BRLUC: " + campo);
        }
        return valor;
    }

    static BigDecimal exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException("Campo nao pode ser negativo para LUC BRLUC: " + campo);
        }
        return valor;
    }
}
