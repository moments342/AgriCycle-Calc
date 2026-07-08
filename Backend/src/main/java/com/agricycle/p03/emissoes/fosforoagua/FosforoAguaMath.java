package com.agricycle.p03.emissoes.fosforoagua;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class FosforoAguaMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal MIL = new BigDecimal("1000");
    static final BigDecimal TEOR_FOSFORO_TOPSOIL_PADRAO = new BigDecimal("0.00055");
    static final BigDecimal FATOR_ENRIQUECIMENTO_FOSFORO_PADRAO = new BigDecimal("1.86");
    static final BigDecimal FRACAO_SOLO_ERODIDO_CHEGA_RIO_PADRAO = new BigDecimal("0.2");
    static final BigDecimal FATOR_PRATICA_CONSERVACIONISTA_PADRAO = new BigDecimal("0.5");

    private FosforoAguaMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException("Campo deve ser maior que zero para Fosforo agua: " + campo);
        }
        return valor;
    }

    static BigDecimal exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException("Campo nao pode ser negativo para Fosforo agua: " + campo);
        }
        return valor;
    }
}
