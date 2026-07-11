package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.util.List;

public record EntradaPesticidasPestLciRequest(
        String unidadeTerritorialRegional,
        List<PesticidaPestLciAplicacaoRequest> aplicacoes
) {
}
