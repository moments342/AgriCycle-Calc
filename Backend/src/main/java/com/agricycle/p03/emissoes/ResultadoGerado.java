package com.agricycle.p03.emissoes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ResultadoGerado(
        TipoCalculoEmissao tipoCalculo,
        String versaoMotor,
        LocalDate dataReferencia,
        UUID fazendaIdSnapshot,
        String fazendaNomeSnapshot,
        UUID talhaoIdSnapshot,
        String talhaoNomeSnapshot,
        UUID culturaIdSnapshot,
        String culturaNomeSnapshot,
        BigDecimal hectaresTalhaoSnapshot,
        BigDecimal produtividadeTonHaSnapshot,
        String entradaSnapshot,
        String resultadoJson,
        BigDecimal fertilizantesMineraisKgNh3Ha,
        BigDecimal vinhacaKgNh3Ha,
        BigDecimal manureKgNh3Ha,
        BigDecimal totalKgNh3Ha,
        BigDecimal totalKgNh3Talhao,
        BigDecimal porToneladaKgNh3,
        BigDecimal co2CapturadoKgHa,
        BigDecimal co2CapturadoKgTalhao,
        BigDecimal porToneladaKgCo2,
        BigDecimal co2FossilKg,
        BigDecimal co2FossilKgHa,
        BigDecimal co2FossilPorToneladaKg,
        BigDecimal biomassaQueimadaCo2BiogenicoKg,
        BigDecimal biomassaQueimadaCoKg,
        BigDecimal biomassaQueimadaCh4Kg,
        BigDecimal biomassaQueimadaN2oKg,
        BigDecimal biomassaQueimadaNoxKg,
        BigDecimal fosforoAguaKgPHaAno,
        BigDecimal fosforoAguaKgPTalhaoAno,
        BigDecimal fosforoAguaPorToneladaKgP,
        BigDecimal lucBrlucCo2KgHaAno,
        BigDecimal lucBrlucCo2KgTalhaoAno,
        BigDecimal lucBrlucCo2PorToneladaKg,
        String statusCalculo,
        String alertas
) {
}
