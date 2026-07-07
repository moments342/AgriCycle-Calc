package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;

public record AmoniaComponentes(
        BigDecimal fertilizantesMineraisKgNh3Ha,
        BigDecimal vinhacaKgNh3Ha,
        BigDecimal manureKgNh3Ha
) {
}
