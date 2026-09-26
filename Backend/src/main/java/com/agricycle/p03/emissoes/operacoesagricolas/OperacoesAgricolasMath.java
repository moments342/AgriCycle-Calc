package com.agricycle.p03.emissoes.operacoesagricolas;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class OperacoesAgricolasMath {

    static final int SCALE = 12;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal UM = BigDecimal.ONE;
    static final BigDecimal MIL = new BigDecimal("1000");
    static final BigDecimal DENSIDADE_DIESEL = new BigDecimal("0.85");
    static final BigDecimal DENSIDADE_BIODIESEL = new BigDecimal("0.88");

    private OperacoesAgricolasMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser maior que zero.");
        }
        return valor;
    }

    static BigDecimal fracao(BigDecimal valor, String campo) {
        BigDecimal normalizada = valor == null ? ZERO : valor;
        if (normalizada.compareTo(ZERO) < 0 || normalizada.compareTo(UM) > 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve estar entre zero e um.");
        }
        return normalizada;
    }

    static BigDecimal naoNegativoOuUm(BigDecimal valor, String campo) {
        BigDecimal normalizado = valor == null ? UM : valor;
        if (normalizado.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser maior ou igual a zero.");
        }
        return normalizado;
    }
}
