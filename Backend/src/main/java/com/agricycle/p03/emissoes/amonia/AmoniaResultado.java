package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;
import java.util.List;

public record AmoniaResultado(
        String versaoMotor,
        AmoniaComponentes componentes,
        BigDecimal totalKgNh3Ha,
        BigDecimal totalKgNh3Talhao,
        BigDecimal porToneladaKgNh3,
        List<DetalheCalculoAmonia> detalhes,
        List<String> alertas
) {
}
