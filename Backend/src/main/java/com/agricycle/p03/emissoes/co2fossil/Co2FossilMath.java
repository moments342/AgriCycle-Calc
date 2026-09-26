package com.agricycle.p03.emissoes.co2fossil;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Co2FossilMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal FATOR_CONVERSAO_C_PARA_CO2 = new BigDecimal("44").divide(new BigDecimal("12"), 12, RoundingMode.HALF_UP);

    private Co2FossilMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal quantidade(BigDecimal valor, String campo) {
        if (valor == null) {
            return ZERO;
        }
        if (valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe zero ou um valor positivo para calcular CO2 fóssil.");
        }
        return valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um valor maior que zero para calcular CO2 fóssil.");
        }
        return valor;
    }
}
