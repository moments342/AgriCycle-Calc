package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;

public record PestLciCompartimentoResultado(
        CompartimentoPestLci compartimento,
        BigDecimal valorBaseKgHa,
        String origemValorBase,
        BigDecimal fatorRegional,
        BigDecimal emissaoKgHa,
        BigDecimal emissaoKgTalhao,
        BigDecimal emissaoKgPorKgProduto
) {
}
