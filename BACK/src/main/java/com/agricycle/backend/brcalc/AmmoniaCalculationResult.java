package com.agricycle.backend.brcalc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AmmoniaCalculationResult(
        UUID sourceRecordId,
        ClimateCondition climateCondition,
        BigDecimal soilPh,
        String phClass,
        List<AmmoniaCalculationItem> items,
        Summary summary
) {

    public record AmmoniaCalculationItem(
            UUID sourceItemId,
            String catalogCode,
            String itemName,
            String ammoniaFactorGroup,
            BigDecimal nitrogenAppliedKg,
            BigDecimal emissionFactorGramsNh3PerKgN,
            BigDecimal emissionsKgNh3,
            String status,
            String note
    ) {
    }

    public record Summary(
            int totalItems,
            int supportedItems,
            int unsupportedItems,
            BigDecimal totalNitrogenAppliedKg,
            BigDecimal totalEmissionsKgNh3
    ) {
    }
}
