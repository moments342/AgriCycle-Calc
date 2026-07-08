package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoEmissaoResponse(
        String id,
        String versaoMotor,
        AmoniaComponentes componentes,
        BigDecimal totalKgNh3Ha,
        BigDecimal totalKgNh3Talhao,
        BigDecimal porToneladaKgNh3,
        String statusCalculo,
        List<DetalheCalculoAmonia> detalhes,
        List<String> alertas
) {
}
