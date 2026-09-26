package com.agricycle.p03.emissoes.no2;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class No2Math {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal FATOR_EMISSAO_NOX_N = new BigDecimal("0.012");
    static final BigDecimal N_PADRAO_VINHACA_KG_N_M3 = new BigDecimal("0.38");
    static final BigDecimal CONVERSAO_NH3_PARA_N = new BigDecimal("14")
            .divide(new BigDecimal("17"), 12, RoundingMode.HALF_UP);
    static final BigDecimal CONVERSAO_NOX_N_PARA_NO2 = new BigDecimal("46")
            .divide(new BigDecimal("14"), 12, RoundingMode.HALF_UP);

    private No2Math() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um valor maior que zero para calcular NO2.");
        }
        return valor;
    }

    static void exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe zero ou um valor positivo para calcular NO2.");
        }
    }
}
