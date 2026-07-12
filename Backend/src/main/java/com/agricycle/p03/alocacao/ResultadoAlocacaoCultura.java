package com.agricycle.p03.alocacao;

import java.math.BigDecimal;

public record ResultadoAlocacaoCultura(
        String nomeCultura,
        BigDecimal cargaCultura,
        BigDecimal fatorAlocacao
) {
}
