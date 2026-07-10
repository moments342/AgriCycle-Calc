package com.agricycle.p03.emissoes.fosforoagua;

import java.math.BigDecimal;

public record EntradaFosforoAguaRequest(
        BigDecimal soloErodidoMedidoKgHaAno,
        BigDecimal teorFosforoTopsoilKgPKgSolo,
        BigDecimal fatorEnriquecimentoFosforo,
        BigDecimal fracaoSoloErodidoChegaRio,
        BigDecimal kErodibilidade,
        BigDecimal lsDeclividade,
        BigDecimal c1FatorCultura,
        BigDecimal c2FatorPreparoSolo,
        BigDecimal fatorPraticaConservacionista,
        BigDecimal rErosividade,
        String unidadeTerritorialRegional
) {
    public EntradaFosforoAguaRequest(
            BigDecimal soloErodidoMedidoKgHaAno,
            BigDecimal teorFosforoTopsoilKgPKgSolo,
            BigDecimal fatorEnriquecimentoFosforo,
            BigDecimal fracaoSoloErodidoChegaRio,
            BigDecimal kErodibilidade,
            BigDecimal lsDeclividade,
            BigDecimal c1FatorCultura,
            BigDecimal c2FatorPreparoSolo,
            BigDecimal fatorPraticaConservacionista,
            BigDecimal rErosividade
    ) {
        this(
                soloErodidoMedidoKgHaAno,
                teorFosforoTopsoilKgPKgSolo,
                fatorEnriquecimentoFosforo,
                fracaoSoloErodidoChegaRio,
                kErodibilidade,
                lsDeclividade,
                c1FatorCultura,
                c2FatorPreparoSolo,
                fatorPraticaConservacionista,
                rErosividade,
                null
        );
    }
}
