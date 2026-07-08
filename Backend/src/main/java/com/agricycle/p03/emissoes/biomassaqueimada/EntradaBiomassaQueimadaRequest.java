package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;

public record EntradaBiomassaQueimadaRequest(
        BigDecimal areaQueimadaHa,
        BigDecimal massaCombustivelKgHa,
        TipoResiduoBiomassa tipoResiduo,
        CategoriaFatorEmissaoBiomassa categoriaFatorEmissao
) {
}
