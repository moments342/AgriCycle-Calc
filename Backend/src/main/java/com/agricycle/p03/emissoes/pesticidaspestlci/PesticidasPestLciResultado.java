package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;
import java.util.List;

public record PesticidasPestLciResultado(
        String versaoMotor,
        String unidadeTerritorialRegional,
        BigDecimal fatorRegional,
        String origemFatorRegional,
        BigDecimal totalKgHa,
        BigDecimal totalKgTalhao,
        BigDecimal totalKgPorKgProduto,
        BigDecimal hectaresTalhao,
        BigDecimal produtividadeKgHa,
        List<PesticidaPestLciResultado> aplicacoes,
        List<DetalheCalculoPesticidasPestLci> detalhes,
        List<String> alertas
) {
}
