package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.util.List;

public record EntradaOperacoesAgricolasRequest(
        BigDecimal combustivelTotalLHa,
        BigDecimal fracaoBiodiesel,
        List<OperacaoAgricolaRequest> operacoes,
        SistemaAlocacaoCulturasRequest alocacao
) {
}
