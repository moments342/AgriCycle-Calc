package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;

public record FatorEmissaoOperacao(
        PoluenteOperacaoAgricola poluente,
        TipoCombustivelOperacao tipoCombustivel,
        BigDecimal gramasPorKgCombustivel
) {
}
