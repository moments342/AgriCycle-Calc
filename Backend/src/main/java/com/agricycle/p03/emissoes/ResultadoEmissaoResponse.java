package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.DetalheCalculoCarbonUptake;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoEmissaoResponse(
        String id,
        String tipoCalculo,
        String versaoMotor,
        AmoniaComponentes componentes,
        BigDecimal totalKgNh3Ha,
        BigDecimal totalKgNh3Talhao,
        BigDecimal porToneladaKgNh3,
        CarbonUptakeResultado carbonUptake,
        BigDecimal co2CapturadoKgHa,
        BigDecimal co2CapturadoKgTalhao,
        BigDecimal porToneladaKgCo2,
        String statusCalculo,
        List<DetalheCalculoAmonia> detalhes,
        List<DetalheCalculoCarbonUptake> detalhesCarbonUptake,
        List<String> alertas
) {
}
