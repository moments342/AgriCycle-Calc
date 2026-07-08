package com.agricycle.p03.emissoes.biomassaqueimada;

import java.math.BigDecimal;
import java.util.List;

public record BiomassaQueimadaResultado(
        String versaoMotor,
        BigDecimal areaQueimadaHa,
        BigDecimal massaCombustivelKgHa,
        TipoResiduoBiomassa tipoResiduo,
        String nomeTipoResiduo,
        CategoriaFatorEmissaoBiomassa categoriaFatorEmissao,
        String nomeCategoriaFatorEmissao,
        BigDecimal fatorCombustao,
        BiomassaQueimadaFatoresEmissao fatoresEmissao,
        BigDecimal massaQueimadaKg,
        BiomassaQueimadaEmissoes emissoes,
        List<DetalheCalculoBiomassaQueimada> detalhes,
        List<String> alertas
) {
}
