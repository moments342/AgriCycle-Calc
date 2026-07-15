package com.agricycle.p03.emissoes.n2oar;

import com.agricycle.p03.culturas.PerfilFcrCultura;

import java.math.BigDecimal;

public record EntradaN2OArRequest(
        BigDecimal nitrogenioFertilizantesMineraisKgN,
        BigDecimal nitrogenioFontesOrganicasKgN,
        BigDecimal nitrogenioResiduosCulturaKgN,
        PerfilFcrCultura culturaFcr,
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
    public EntradaN2OArRequest comCulturaDoTalhao(PerfilFcrCultura perfilFcrTalhao) {
        if (culturaFcr != null || perfilFcrTalhao == null) {
            return this;
        }
        return new EntradaN2OArRequest(
                nitrogenioFertilizantesMineraisKgN,
                nitrogenioFontesOrganicasKgN,
                nitrogenioResiduosCulturaKgN,
                perfilFcrTalhao,
                rendimentoFrescoKgHa,
                fracaoMateriaSecaManual,
                fracaoResiduosRemovida,
                areaQueimadaHa,
                hectaresProdutivos,
                tipoResiduoQueimado,
                fracaoAreaRenovadaAnualmente,
                perdaCarbonoSoloTC,
                relacaoCnMateriaOrganicaSolo,
                areaSoloOrganicoHa,
                tipoSoloOrganico,
                nitrogenioUrinaEstercoCppKgN,
                nitrogenioUrinaEstercoSoKgN,
                emissaoNh3MineralKg,
                emissaoNh3OrganicoVinhacaKg,
                nitrogenioOrganicoAplicadoParaVolatilizacaoKgN,
                nitrogenioPastejoIndiretoKgN,
                nitratoLixiviadoTotalKgNo3
        );
    }
}
