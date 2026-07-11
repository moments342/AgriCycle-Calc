package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;

public record PestLciEmissoesSecundariasRequest(
        BigDecimal airKgHa,
        BigDecimal fieldSoilKgHa,
        BigDecimal fieldCropLeafSurfacesKgHa,
        BigDecimal leafUptakeKgHa,
        BigDecimal groundwaterKgHa,
        BigDecimal offFieldSurfacesKgHa,
        BigDecimal fieldSoilAndCropDegradationKgHa
) {
}
