package com.agricycle.p03.emissoes.pesticidaspestlci;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class PesticidasPestLciMath {

    static final int SCALE = 12;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal MIL = new BigDecimal("1000");

    private PesticidasPestLciMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser maior que zero.");
        }
        return valor;
    }

    static void exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser maior ou igual a zero.");
        }
    }
}
