package com.agricycle.p03.emissoes.metaispesados;

import java.math.BigDecimal;

public record EntradaMetaisPesadosRequest(
        BigDecimal soloErodidoMedidoKgHaAno,
        BigDecimal kErodibilidade,
        BigDecimal lsDeclividade,
        BigDecimal c1FatorCultura,
        BigDecimal c2FatorPreparoSolo,
        BigDecimal fatorPraticaConservacionista,
        BigDecimal rErosividade,
        BigDecimal fatorAcumulacao,
        BigDecimal fatorErosaoAteAgua,
        MetaisPesadosValores entradaMineralMgHaAno,
        MetaisPesadosValores entradaManureMgHaAno,
        BigDecimal rendimentoMateriaSecaKgHaAno,
        MetaisPesadosValores teorCropMgKgMateriaSeca,
        String origemTeorCrop,
        String unidadeTerritorialRegional
) {
    public EntradaMetaisPesadosRequest(
            BigDecimal soloErodidoMedidoKgHaAno,
            BigDecimal kErodibilidade,
            BigDecimal lsDeclividade,
            BigDecimal c1FatorCultura,
            BigDecimal c2FatorPreparoSolo,
            BigDecimal fatorPraticaConservacionista,
            BigDecimal rErosividade,
            BigDecimal fatorAcumulacao,
            BigDecimal fatorErosaoAteAgua,
            MetaisPesadosValores entradaMineralMgHaAno,
            MetaisPesadosValores entradaManureMgHaAno,
            BigDecimal rendimentoMateriaSecaKgHaAno,
            MetaisPesadosValores teorCropMgKgMateriaSeca,
            String origemTeorCrop
    ) {
        this(
                soloErodidoMedidoKgHaAno,
                kErodibilidade,
                lsDeclividade,
                c1FatorCultura,
                c2FatorPreparoSolo,
                fatorPraticaConservacionista,
                rErosividade,
                fatorAcumulacao,
                fatorErosaoAteAgua,
                entradaMineralMgHaAno,
                entradaManureMgHaAno,
                rendimentoMateriaSecaKgHaAno,
                teorCropMgKgMateriaSeca,
                origemTeorCrop,
                null
        );
    }
}
