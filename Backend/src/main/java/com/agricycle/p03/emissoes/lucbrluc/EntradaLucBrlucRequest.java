package com.agricycle.p03.emissoes.lucbrluc;

import java.math.BigDecimal;

public record EntradaLucBrlucRequest(
        BigDecimal emissaoLucTco2HaAno,
        String fonteLuc,
        String periodoBrluc,
        String produtoAgricola,
        String geografiaBrluc
) {
}
