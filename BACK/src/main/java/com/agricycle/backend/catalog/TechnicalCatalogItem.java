package com.agricycle.backend.catalog;

import java.math.BigDecimal;
import java.util.List;

public record TechnicalCatalogItem(
        String code,
        String displayName,
        String group,
        String inventoryUnit,
        List<String> allowedUnits,
        BigDecimal defaultCompositionNPercent,
        BigDecimal defaultCompositionP2o5Percent,
        BigDecimal defaultCompositionK2oPercent,
        String sourceWorkbook,
        String sourceSheet
) {
}
