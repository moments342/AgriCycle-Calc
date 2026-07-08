package com.agricycle.p03.emissoes.lucbrluc;

import java.math.BigDecimal;
import java.util.List;

public record LucBrlucResultado(
        String versaoMotor,
        BigDecimal emissaoLucTco2HaAno,
        String fonteLuc,
        String periodoBrluc,
        String produtoAgricola,
        String geografiaBrluc,
        BigDecimal co2LucKgHaAno,
        BigDecimal co2LucKgTalhaoAno,
        BigDecimal porToneladaKgCo2,
        List<DetalheCalculoLucBrluc> detalhes,
        List<String> alertas
) {
}
