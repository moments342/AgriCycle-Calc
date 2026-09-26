package com.agricycle.p03.emissoes.amonia;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;

final class AmoniaMath {

    static final int SCALE = 6;
    static final BigDecimal CEM = new BigDecimal("100");
    static final BigDecimal MIL = new BigDecimal("1000");
    static final BigDecimal DEZ = new BigDecimal("10");
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal CONVERSAO_NH3_N_PARA_NH3 = new BigDecimal("17").divide(new BigDecimal("14"), 12, RoundingMode.HALF_UP);

    private AmoniaMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal exigirNaoNulo(BigDecimal valor, String campo) {
        if (valor == null) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe este valor para calcular Amônia.");
        }
        return valor;
    }

    static BigDecimal exigirNaoNegativo(BigDecimal valor, String campo) {
        BigDecimal validado = exigirNaoNulo(valor, campo);
        if (validado.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe zero ou um valor positivo para calcular Amônia.");
        }
        return validado;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        BigDecimal validado = exigirNaoNulo(valor, campo);
        if (validado.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um valor maior que zero para calcular Amônia.");
        }
        return validado;
    }

    static void exigirPercentual(BigDecimal valor, String campo) {
        BigDecimal validado = exigirNaoNegativo(valor, campo);
        if (validado.compareTo(CEM) > 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um percentual entre 0 e 100 para calcular Amônia.");
        }
    }

    static <T> List<T> lista(Collection<T> valores) {
        return valores == null ? List.of() : List.copyOf(valores);
    }
}
