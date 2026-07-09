package com.agricycle.p03.emissoes.n2oar;

import java.math.BigDecimal;

public record EntradaN2OArRequest(
        BigDecimal nitrogenioFertilizantesMineraisKgN,
        BigDecimal nitrogenioFontesOrganicasKgN,
        BigDecimal nitrogenioResiduosCulturaKgN,
        CulturaFcrN2OAr culturaFcr,
        BigDecimal rendimentoFrescoKgHa,
        BigDecimal fracaoMateriaSecaManual,
        BigDecimal fracaoResiduosRemovida,
        BigDecimal areaQueimadaHa,
        BigDecimal hectaresProdutivos,
        TipoResiduoCombustaoN2OAr tipoResiduoQueimado,
        BigDecimal fracaoAreaRenovadaAnualmente,
        BigDecimal perdaCarbonoSoloTC,
        BigDecimal relacaoCnMateriaOrganicaSolo,
        BigDecimal areaSoloOrganicoHa,
        TipoSoloOrganicoN2OAr tipoSoloOrganico,
        BigDecimal nitrogenioUrinaEstercoCppKgN,
        BigDecimal nitrogenioUrinaEstercoSoKgN,
        BigDecimal emissaoNh3MineralKg,
        BigDecimal emissaoNh3OrganicoVinhacaKg,
        BigDecimal nitrogenioOrganicoAplicadoParaVolatilizacaoKgN,
        BigDecimal nitrogenioPastejoIndiretoKgN,
        BigDecimal nitratoLixiviadoTotalKgNo3
) {
}
