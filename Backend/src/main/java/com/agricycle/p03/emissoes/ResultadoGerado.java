package com.agricycle.p03.emissoes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ResultadoGerado(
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
        String respostasSnapshot,
        BigDecimal emissaoTotalKgCo2e,
        BigDecimal emissaoPorHectareKgCo2e,
        BigDecimal emissaoPorToneladaKgCo2e,
        String statusCalculo,
        String alertas,
        String valoresPadrao
) {
}
