package com.agricycle.p03.emissoes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

record ResultadoGerado(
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
    static ResultadoGerado snapshot(
            CadastroEmissao cadastro,
            TipoCalculoEmissao tipo,
            String versaoMotor,
            String resultadoJson,
            List<String> alertas,
            Consumer<Metricas> preencherMetricas
    ) {
        var fazenda = cadastro.getFazenda();
        var talhao = cadastro.getTalhao();
        var cultura = talhao.getCultura();
        Metricas metricas = new Metricas();
        preencherMetricas.accept(metricas);
        return new ResultadoGerado(
                tipo,
                versaoMotor,
                cadastro.getDataReferencia(),
                fazenda.getId(),
                fazenda.getNome(),
                talhao.getId(),
                talhao.getNome(),
                cultura.getId(),
                cultura.getNome(),
                talhao.getHectares(),
                fazenda.getProdutividadeTonHa(),
                cadastro.getEntradaJson(),
                resultadoJson,
                metricas.fertilizantesMineraisKgNh3Ha,
                metricas.vinhacaKgNh3Ha,
                metricas.manureKgNh3Ha,
                metricas.totalKgNh3Ha,
                metricas.totalKgNh3Talhao,
                metricas.porToneladaKgNh3,
                metricas.co2CapturadoKgHa,
                metricas.co2CapturadoKgTalhao,
                metricas.porToneladaKgCo2,
                metricas.co2FossilKg,
                metricas.co2FossilKgHa,
                metricas.co2FossilPorToneladaKg,
                metricas.biomassaQueimadaCo2BiogenicoKg,
                metricas.biomassaQueimadaCoKg,
                metricas.biomassaQueimadaCh4Kg,
                metricas.biomassaQueimadaN2oKg,
                metricas.biomassaQueimadaNoxKg,
                metricas.fosforoAguaKgPHaAno,
                metricas.fosforoAguaKgPTalhaoAno,
                metricas.fosforoAguaPorToneladaKgP,
                metricas.lucBrlucCo2KgHaAno,
                metricas.lucBrlucCo2KgTalhaoAno,
                metricas.lucBrlucCo2PorToneladaKg,
                "CALCULADO",
                String.join(", ", alertas == null ? List.of() : alertas)
        );
    }

    static final class Metricas {
        BigDecimal fertilizantesMineraisKgNh3Ha = BigDecimal.ZERO;
        BigDecimal vinhacaKgNh3Ha = BigDecimal.ZERO;
        BigDecimal manureKgNh3Ha = BigDecimal.ZERO;
        BigDecimal totalKgNh3Ha = BigDecimal.ZERO;
        BigDecimal totalKgNh3Talhao = BigDecimal.ZERO;
        BigDecimal porToneladaKgNh3 = BigDecimal.ZERO;
        BigDecimal co2CapturadoKgHa = BigDecimal.ZERO;
        BigDecimal co2CapturadoKgTalhao = BigDecimal.ZERO;
        BigDecimal porToneladaKgCo2 = BigDecimal.ZERO;
        BigDecimal co2FossilKg = BigDecimal.ZERO;
        BigDecimal co2FossilKgHa = BigDecimal.ZERO;
        BigDecimal co2FossilPorToneladaKg = BigDecimal.ZERO;
        BigDecimal biomassaQueimadaCo2BiogenicoKg = BigDecimal.ZERO;
        BigDecimal biomassaQueimadaCoKg = BigDecimal.ZERO;
        BigDecimal biomassaQueimadaCh4Kg = BigDecimal.ZERO;
        BigDecimal biomassaQueimadaN2oKg = BigDecimal.ZERO;
        BigDecimal biomassaQueimadaNoxKg = BigDecimal.ZERO;
        BigDecimal fosforoAguaKgPHaAno = BigDecimal.ZERO;
        BigDecimal fosforoAguaKgPTalhaoAno = BigDecimal.ZERO;
        BigDecimal fosforoAguaPorToneladaKgP = BigDecimal.ZERO;
        BigDecimal lucBrlucCo2KgHaAno = BigDecimal.ZERO;
        BigDecimal lucBrlucCo2KgTalhaoAno = BigDecimal.ZERO;
        BigDecimal lucBrlucCo2PorToneladaKg = BigDecimal.ZERO;
    }
}
