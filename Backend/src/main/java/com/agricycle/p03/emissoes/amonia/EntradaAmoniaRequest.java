package com.agricycle.p03.emissoes.amonia;

import java.util.List;

public record EntradaAmoniaRequest(
        ContextoAmonia contexto,
        List<FertilizanteMineralEntrada> fertilizantesMinerais,
        List<ManureEntrada> manures,
        List<VinhacaEntrada> vinhacas
) {
}
