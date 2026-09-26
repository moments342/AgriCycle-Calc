package com.agricycle.p03.emissoes.n2oar;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class N2OArMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal UM = BigDecimal.ONE;
    static final BigDecimal CONVERSAO_N2O_N_PARA_N2O = new BigDecimal("44")
            .divide(new BigDecimal("28"), 12, RoundingMode.HALF_UP);
    static final BigDecimal CONVERSAO_NH3_PARA_N = new BigDecimal("14")
            .divide(new BigDecimal("17"), 12, RoundingMode.HALF_UP);
    static final BigDecimal CONVERSAO_NO3_PARA_N = new BigDecimal("14")
            .divide(new BigDecimal("62"), 12, RoundingMode.HALF_UP);
    static final BigDecimal EF1_INSUMOS_N = new BigDecimal("0.01");
    static final BigDecimal EF3_CPP = new BigDecimal("0.004");
    static final BigDecimal EF3_SO = new BigDecimal("0.003");
    static final BigDecimal EF4_DEPOSICAO = new BigDecimal("0.01");
    static final BigDecimal EF5_LIXIVIACAO = new BigDecimal("0.011");

    private N2OArMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um valor maior que zero para calcular N2O Ar.");
        }
        return valor;
    }

    static void exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe zero ou um valor positivo para calcular N2O Ar.");
        }
    }

    static BigDecimal dividirOuZero(BigDecimal numerador, BigDecimal denominador) {
        if (denominador == null || denominador.compareTo(ZERO) == 0) {
            return ZERO;
        }
        return numerador.divide(denominador, 12, RoundingMode.HALF_UP);
    }
}
