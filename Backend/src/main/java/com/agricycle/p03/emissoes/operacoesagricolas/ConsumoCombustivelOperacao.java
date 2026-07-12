package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;

public record ConsumoCombustivelOperacao(
        String operacao,
        String equipamento,
        OrigemOperacaoAgricola tierOrigem,
        BigDecimal volumeNormalizadoLHa,
        BigDecimal massaTotalNormalizadaKgHa,
        BigDecimal dieselKgHa,
        BigDecimal biodieselKgHa,
        BigDecimal fracaoBiodiesel,
        BigDecimal fatorAlocacao
) {
}
