package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;

public record FertilizanteMineralEntrada(
        String fertilizante,
        GrupoFertilizante grupoCalculo,
        BigDecimal quantidade,
        UnidadeAplicacao unidade,
        BigDecimal densidadeKgM3,
        BigDecimal percentualN,
        BigDecimal percentualP2o5,
        BigDecimal percentualK2o
) {
}
