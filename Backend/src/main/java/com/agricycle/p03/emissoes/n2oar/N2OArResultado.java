package com.agricycle.p03.emissoes.n2oar;

import java.math.BigDecimal;
import java.util.List;

public record N2OArResultado(
        String versaoMotor,
        BigDecimal nitrogenioFertilizantesMineraisKgN,
        BigDecimal nitrogenioFontesOrganicasKgN,
        BigDecimal nitrogenioResiduosCulturaKgN,
        String origemNitrogenioResiduosCultura,
        BigDecimal nitrogenioMineralizadoSoloKgN,
        BigDecimal n2oNInsumosKg,
        BigDecimal n2oNSolosOrganicosKg,
        BigDecimal fatorEmissaoSoloOrganico,
        BigDecimal n2oNPastejoKg,
        BigDecimal n2oDiretoKg,
        BigDecimal fracGasf,
        BigDecimal fracGasm,
        BigDecimal nitrogenioPastejoIndiretoKgN,
        BigDecimal n2oNDeposicaoAtmosfericaKg,
        BigDecimal n2oNLixiviacaoEscoamentoKg,
        BigDecimal n2oIndiretoKg,
        BigDecimal n2oTotalKg,
        BigDecimal n2oTotalKgHa,
        BigDecimal n2oPorToneladaKg,
        BigDecimal hectaresTalhao,
        BigDecimal produtividadeTonHa,
        List<DetalheCalculoN2OAr> detalhes,
        List<String> alertas
) {
}
