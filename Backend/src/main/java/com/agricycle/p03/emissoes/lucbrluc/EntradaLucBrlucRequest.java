package com.agricycle.p03.emissoes.lucbrluc;

import java.math.BigDecimal;

/** fonteLuc é metadado histórico opcional; taxa positiva exige somente os dados de interpretação. */
public record EntradaLucBrlucRequest(
        BigDecimal emissaoLucTco2HaAno,
        String fonteLuc,
        String periodoBrluc,
        String produtoAgricola,
        String geografiaBrluc
) {
}
