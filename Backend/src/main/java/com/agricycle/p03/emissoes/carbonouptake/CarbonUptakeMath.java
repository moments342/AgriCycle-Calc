package com.agricycle.p03.emissoes.carbonouptake;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class CarbonUptakeMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal UM = BigDecimal.ONE;
    static final BigDecimal FATOR_CARBONO_PADRAO = new BigDecimal("0.475");

    private CarbonUptakeMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal exigirNaoNulo(BigDecimal valor, String campo) {
        if (valor == null) {
            throw new IllegalArgumentException("Campo obrigatorio para Carbon Uptake: " + campo);
        }
        return valor;
    }

    static BigDecimal exigirNaoNegativo(BigDecimal valor, String campo) {
        BigDecimal validado = exigirNaoNulo(valor, campo);
        if (validado.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException("Campo nao pode ser negativo para Carbon Uptake: " + campo);
        }
        return validado;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        BigDecimal validado = exigirNaoNulo(valor, campo);
        if (validado.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException("Campo deve ser maior que zero para Carbon Uptake: " + campo);
        }
        return validado;
    }

    static BigDecimal exigirFracaoAteUm(BigDecimal valor, String campo) {
        BigDecimal validado = exigirNaoNegativo(valor, campo);
        if (validado.compareTo(UM) > 0) {
            throw new IllegalArgumentException("Campo fracionario deve ficar entre 0 e 1 para Carbon Uptake: " + campo);
        }
        return validado;
    }
}
