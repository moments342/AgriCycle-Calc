package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;

public record EmissaoOperacaoAgricola(
        String operacaoOuCombustivel,
        PoluenteOperacaoAgricola poluente,
        BigDecimal emissaoKgHa,
        BigDecimal emissaoKgPorKgProduto,
        OrigemOperacaoAgricola tierOrigem,
        TipoCombustivelOperacao tipoCombustivel
) {
}
