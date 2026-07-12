package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.util.List;

public record OperacoesAgricolasResultado(
        String versaoMotor,
        ModoEntradaOperacoesAgricolas modoEntrada,
        BigDecimal dieselKgHa,
        BigDecimal biodieselKgHa,
        BigDecimal dieselKgPorKgProduto,
        BigDecimal biodieselKgPorKgProduto,
        BigDecimal produtividadeKgHa,
        List<ConsumoCombustivelOperacao> consumos,
        List<EmissaoOperacaoAgricola> emissoes,
        List<DetalheCalculoOperacoesAgricolas> detalhes,
        List<String> alertas
) {
}
