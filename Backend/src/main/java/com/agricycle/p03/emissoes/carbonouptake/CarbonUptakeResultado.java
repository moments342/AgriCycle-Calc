package com.agricycle.p03.emissoes.carbonouptake;

import java.math.BigDecimal;
import java.util.List;

public record CarbonUptakeResultado(
        String versaoMotor,
        CulturaFcrCarbonUptake culturaFcr,
        String nomeCulturaFcr,
        BigDecimal rendimentoFrescoKgHa,
        BigDecimal fracaoMateriaSeca,
        String fracaoMateriaSecaOrigem,
        BigDecimal rendimentoMateriaSecaKgHa,
        BigDecimal fracaoCarbonoMateriaSeca,
        String fracaoCarbonoOrigem,
        BigDecimal carbonoMateriaSecaKgHa,
        BigDecimal co2CapturadoKgHa,
        BigDecimal co2CapturadoKgTalhao,
        BigDecimal porToneladaKgCo2,
        List<DetalheCalculoCarbonUptake> detalhes,
        List<String> alertas
) {
}
