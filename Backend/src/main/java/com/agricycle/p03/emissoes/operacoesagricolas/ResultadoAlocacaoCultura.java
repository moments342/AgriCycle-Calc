package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;

public record ResultadoAlocacaoCultura(
        String nomeCultura,
        BigDecimal cargaCultura,
        BigDecimal fatorAlocacao
) {
}
