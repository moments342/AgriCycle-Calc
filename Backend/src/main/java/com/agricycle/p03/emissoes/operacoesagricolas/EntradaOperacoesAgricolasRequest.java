package com.agricycle.p03.emissoes.operacoesagricolas;

import com.agricycle.p03.alocacao.SistemaAlocacaoCulturasRequest;

import java.math.BigDecimal;
import java.util.List;

public record EntradaOperacoesAgricolasRequest(
        BigDecimal combustivelTotalLHa,
        BigDecimal fracaoBiodiesel,
        List<OperacaoAgricolaRequest> operacoes,
        SistemaAlocacaoCulturasRequest alocacao
) {
    /** Guarda da preparação pública; o motor e seus padrões históricos permanecem preservados. */
    public void exigirDadosExplicitos() {
        if (combustivelTotalLHa != null && fracaoBiodiesel == null)
            throw new IllegalArgumentException("Informe a fração de biodiesel; zero deve ser explícito.");
        if (operacoes != null) for (var operacao : operacoes) if (operacao != null) {
            if (operacao.fracaoBiodiesel() == null) throw new IllegalArgumentException("Informe a fração de biodiesel de cada operação; zero deve ser explícito.");
            if (alocacao == null && operacao.fatorAlocacao() == null)
                throw new IllegalArgumentException("Informe o fator de alocação ou escolha alocação simples com fator um.");
        }
    }
}
