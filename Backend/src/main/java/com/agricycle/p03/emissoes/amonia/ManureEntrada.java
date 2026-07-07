package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;

public record ManureEntrada(
        GrupoAnimal grupoAnimal,
        TipoManure tipo,
        BigDecimal quantidade,
        UnidadeAplicacao unidade,
        BigDecimal densidadeKgM3,
        BigDecimal fatorSazonalPercentual
) {
}
