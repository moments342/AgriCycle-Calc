package com.agricycle.p03.emissoes.lucbrluc;

import java.math.BigDecimal;

/** A taxa basta para o cálculo. Os textos são preservados para leitura de registros anteriores. */
public record EntradaLucBrlucRequest(
        BigDecimal emissaoLucTco2HaAno,
        String fonteLuc,
        String periodoBrluc,
        String produtoAgricola,
        String geografiaBrluc
) {
}
