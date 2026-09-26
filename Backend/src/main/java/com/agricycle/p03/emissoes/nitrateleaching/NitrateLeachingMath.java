package com.agricycle.p03.emissoes.nitrateleaching;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class NitrateLeachingMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal UM = BigDecimal.ONE;
    static final BigDecimal CEM = new BigDecimal("100");
    static final BigDecimal TRES_MIL = new BigDecimal("3000");
    static final BigDecimal UM_SOBRE_UM_TRES = UM.divide(new BigDecimal("1.3"), 12, RoundingMode.HALF_UP);
    static final BigDecimal VOLUME_SOLO_M3_HA = new BigDecimal("5000");
    static final BigDecimal DENSIDADE_SOLO_KG_M3 = new BigDecimal("1300");
    static final BigDecimal RAZAO_CN_PADRAO = new BigDecimal("15");
    static final BigDecimal R_NORG = new BigDecimal("0.95");
    static final BigDecimal FRAC_LEACH = new BigDecimal("0.24");
    static final BigDecimal CONVERSAO_N_PARA_NO3 = new BigDecimal("62")
            .divide(new BigDecimal("14"), 12, RoundingMode.HALF_UP);

    private NitrateLeachingMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um valor maior que zero para calcular Nitrate Leaching.");
        }
        return valor;
    }

    static void exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe zero ou um valor positivo para calcular Nitrate Leaching.");
        }
    }

    static BigDecimal dividirOuZero(BigDecimal numerador, BigDecimal denominador) {
        if (denominador == null || denominador.compareTo(ZERO) == 0) {
            return ZERO;
        }
        return numerador.divide(denominador, 12, RoundingMode.HALF_UP);
    }
}
