package com.agricycle.p03.emissoes.nitrateleaching;

import java.math.BigDecimal;

public record EntradaNitrateLeachingRequest(
        BigDecimal irrigacaoMmAno,
        BigDecimal precipitacaoMmAno,
        BigDecimal teorArgilaPercentual,
        BigDecimal profundidadeRaizM,
        BigDecimal carbonoOrganicoSolo,
        BigDecimal nitrogenioAbsorvidoCulturaKgNHa,
        BigDecimal suprimentoNitrogenioManualKgNHa,
        BigDecimal nitrogenioMineralKgNHa,
        BigDecimal cattleLiquidManureKgNHa,
        BigDecimal cattleSlurryKgNHa,
        BigDecimal cattleStapleManureKgNHa,
        BigDecimal cattleLooseHousingManureKgNHa,
        BigDecimal layingHenLitterKgNHa,
        BigDecimal broilerLitterKgNHa,
        BigDecimal layingHenManureKgNHa,
        BigDecimal pigLiquidManureKgNHa,
        BigDecimal pigSolidManureKgNHa,
        BigDecimal pulletLitterKgNHa,
        BigDecimal filterCakeKgNHa,
        BigDecimal vinhacaKgNHa,
        BigDecimal nitrogenioPastejoKgNHa,
        BigDecimal nitrogenioResiduosCulturaKgNHa,
        CulturaFcrNitrateLeaching culturaFcr,
        BigDecimal rendimentoFrescoKgHa,
        BigDecimal fracaoMateriaSecaManual,
        BigDecimal fracaoResiduosRemovida,
        BigDecimal areaQueimadaHa,
        BigDecimal hectaresProdutivos,
        TipoResiduoCombustaoNitrateLeaching tipoResiduoQueimado,
        BigDecimal fracaoAreaRenovadaAnualmente,
        BigDecimal perdaCarbonoSoloTC,
        BigDecimal relacaoCnMateriaOrganicaSolo
) {
}
