package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;

public record OperacaoAgricolaRequest(
        String nomeOperacao,
        TierOperacaoAgricola tier,
        BigDecimal consumoCombustivel,
        UnidadeConsumoCombustivel unidadeConsumo,
        BigDecimal rendimentoOperacional,
        UnidadeRendimentoOperacional unidadeRendimento,
        BigDecimal fracaoBiodiesel,
        BigDecimal fatorAlocacao,
        String alvoAlocacao,
        BigDecimal anosOperacao,
        String equipamento
) {
}
