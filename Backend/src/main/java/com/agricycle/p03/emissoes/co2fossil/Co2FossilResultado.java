package com.agricycle.p03.emissoes.co2fossil;

import java.math.BigDecimal;
import java.util.List;

public record Co2FossilResultado(
        String versaoMotor,
        BigDecimal calcarioNaoDolomiticoKg,
        BigDecimal calcarioDolomiticoKg,
        BigDecimal ureiaKg,
        BigDecimal uanKg,
        BigDecimal uasKg,
        Co2FossilComponentes componentes,
        BigDecimal carbonoEmitidoKgC,
        BigDecimal co2FossilKg,
        BigDecimal co2FossilKgHa,
        BigDecimal porToneladaKgCo2,
        List<DetalheCalculoCo2Fossil> detalhes,
        List<String> alertas
) {
}
