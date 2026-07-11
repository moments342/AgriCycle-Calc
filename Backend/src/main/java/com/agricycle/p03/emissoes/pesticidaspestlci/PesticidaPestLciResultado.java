package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;
import java.util.List;

public record PesticidaPestLciResultado(
        String produto,
        String substancia,
        TipoCatalogoPesticidaPestLci tipoCatalogo,
        BigDecimal quantidadeAplicada,
        String unidadeQuantidade,
        String fonteValoresPestLci,
        List<PestLciCompartimentoResultado> compartimentos,
        BigDecimal totalKgHa,
        BigDecimal totalKgTalhao,
        BigDecimal totalKgPorKgProduto
) {
}
