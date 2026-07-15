package com.agricycle.p03.emissoes.carbonouptake;

import com.agricycle.p03.culturas.PerfilFcrCultura;

import java.math.BigDecimal;

public record EntradaCarbonUptakeRequest(
        PerfilFcrCultura culturaFcr,
        BigDecimal rendimentoFrescoKgHa,
        BigDecimal fracaoMateriaSecaManual,
        BigDecimal fracaoCarbonoMateriaSeca
) {
    public EntradaCarbonUptakeRequest comCulturaDoTalhao(PerfilFcrCultura perfilFcrTalhao) {
        if (culturaFcr != null || perfilFcrTalhao == null) {
            return this;
        }
        return new EntradaCarbonUptakeRequest(
                perfilFcrTalhao,
                rendimentoFrescoKgHa,
                fracaoMateriaSecaManual,
                fracaoCarbonoMateriaSeca
        );
    }
}
