package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;

public record PestLciDistribuicaoInicialRequest(
        BigDecimal airKgHa,
        BigDecimal fieldSoilSurfaceKgHa,
        BigDecimal leafSurfaceKgHa,
        BigDecimal offFieldSurfaceKgHa
) {
}
