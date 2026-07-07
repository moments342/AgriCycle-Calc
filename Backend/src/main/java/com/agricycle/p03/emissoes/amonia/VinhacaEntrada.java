package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;

public record VinhacaEntrada(
        BigDecimal volume,
        UnidadeAplicacao unidade,
        BigDecimal nitrogenioTotalKgNM3
) {
}
