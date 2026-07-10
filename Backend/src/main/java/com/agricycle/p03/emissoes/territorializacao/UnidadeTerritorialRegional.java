package com.agricycle.p03.emissoes.territorializacao;

import java.math.BigDecimal;

public record UnidadeTerritorialRegional(
        String nome,
        String ecozonaPredominante,
        BigDecimal areaHa,
        BigDecimal carbonContentUpper30cm,
        BigDecimal cropFactor,
        BigDecimal tillageFactor,
        BigDecimal erodibilityFactor,
        BigDecimal precipitationFactor,
        BigDecimal erosivityFactor,
        BigDecimal slopeFactor,
        BigDecimal clayContent,
        BigDecimal soilPh,
        BigDecimal corg,
        BigDecimal agriculturalSoilFactor,
        BigDecimal naturalVegetationFactor,
        BigDecimal waterFactor
) {
    public BigDecimal fator(FatorRegional fator) {
        return switch (fator) {
            case CARBON_CONTENT_UPPER_30CM -> carbonContentUpper30cm;
            case CROP_FACTOR -> cropFactor;
            case TILLAGE_FACTOR -> tillageFactor;
            case ERODIBILITY_FACTOR -> erodibilityFactor;
            case PRECIPITATION_FACTOR -> precipitationFactor;
            case EROSIVITY_FACTOR -> erosivityFactor;
            case SLOPE_FACTOR -> slopeFactor;
            case CLAY_CONTENT -> clayContent;
            case SOIL_PH -> soilPh;
            case CORG -> corg;
            case AGRICULTURAL_SOIL_FACTOR -> agriculturalSoilFactor;
            case NATURAL_VEGETATION_FACTOR -> naturalVegetationFactor;
            case WATER_FACTOR -> waterFactor;
        };
    }
}
