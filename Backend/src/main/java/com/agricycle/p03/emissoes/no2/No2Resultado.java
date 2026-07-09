package com.agricycle.p03.emissoes.no2;

import java.math.BigDecimal;
import java.util.List;

public record No2Resultado(
        String versaoMotor,
        BigDecimal nitrogenioMineralKgNHa,
        BigDecimal nitrogenioOrganicoKgNHa,
        BigDecimal nitrogenioVinhacaKgNHa,
        String origemNitrogenioVinhaca,
        BigDecimal nitrogenioAplicadoTotalKgNHa,
        BigDecimal amoniaMineralKgNh3Ha,
        BigDecimal amoniaManureKgNh3Ha,
        BigDecimal amoniaVinhacaKgNh3Ha,
        BigDecimal amoniaTotalKgNh3Ha,
        BigDecimal nitrogenioVolatilizadoComoNh3NKgNHa,
        BigDecimal nitrogenioBaseNo2KgNHa,
        BigDecimal fatorEmissaoNoxN,
        BigDecimal emissaoNoxNKgNHa,
        BigDecimal conversaoNoxNParaNo2,
        BigDecimal emissaoNo2KgHa,
        BigDecimal emissaoNo2KgTalhao,
        BigDecimal emissaoNo2PorToneladaKg,
        BigDecimal hectaresTalhao,
        BigDecimal produtividadeTonHa,
        List<DetalheCalculoNo2> detalhes,
        List<String> alertas
) {
}
