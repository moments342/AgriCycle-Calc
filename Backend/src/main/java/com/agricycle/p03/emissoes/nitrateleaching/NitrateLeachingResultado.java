package com.agricycle.p03.emissoes.nitrateleaching;

import java.math.BigDecimal;
import java.util.List;

public record NitrateLeachingResultado(
        String versaoMotor,
        BigDecimal irrigacaoMmAno,
        BigDecimal precipitacaoMmAno,
        BigDecimal aguaAnualMmAno,
        BigDecimal teorArgilaPercentual,
        BigDecimal profundidadeRaizM,
        BigDecimal suprimentoNitrogenioKgNHa,
        String origemSuprimentoNitrogenio,
        BigDecimal carbonoOrganicoSolo,
        BigDecimal carbonoOrganicoPercentual,
        BigDecimal nitrogenioOrganicoSoloKgNHa,
        BigDecimal nitrogenioAbsorvidoCulturaKgNHa,
        BigDecimal nitratoLixiviadoDiretoKgNo3HaAno,
        BigDecimal nitrogenioPastejoKgNHa,
        BigDecimal nitrogenioResiduosCulturaKgNHa,
        String origemNitrogenioResiduosCultura,
        BigDecimal nitrogenioMineralizadoSoloKgNHa,
        BigDecimal fracLeach,
        BigDecimal nitratoResiduosSoloKgNo3HaAno,
        BigDecimal nitratoTotalTecnicoKgNo3HaAno,
        BigDecimal nitratoLciKgNo3HaAno,
        BigDecimal nitratoTotalTecnicoKgNo3TalhaoAno,
        BigDecimal nitratoTotalTecnicoPorToneladaKgNo3,
        BigDecimal hectaresTalhao,
        BigDecimal produtividadeTonHa,
        List<DetalheCalculoNitrateLeaching> detalhes,
        List<String> alertas
) {
}
