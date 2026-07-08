package com.agricycle.p03.emissoes.fosforoagua;

import java.math.BigDecimal;
import java.util.List;

public record FosforoAguaResultado(
        String versaoMotor,
        BigDecimal soloErodidoKgHaAno,
        String origemSoloErodido,
        BigDecimal teorFosforoTopsoilKgPKgSolo,
        String origemTeorFosforoTopsoil,
        BigDecimal fatorEnriquecimentoFosforo,
        String origemFatorEnriquecimentoFosforo,
        BigDecimal fracaoSoloErodidoChegaRio,
        String origemFracaoSoloErodidoChegaRio,
        BigDecimal kErodibilidade,
        BigDecimal lsDeclividade,
        BigDecimal c1FatorCultura,
        BigDecimal c2FatorPreparoSolo,
        BigDecimal fatorPraticaConservacionista,
        BigDecimal rErosividade,
        BigDecimal fosforoAguaKgPHaAno,
        BigDecimal fosforoAguaKgPTalhaoAno,
        BigDecimal porToneladaKgP,
        List<DetalheCalculoFosforoAgua> detalhes,
        List<String> alertas
) {
}
