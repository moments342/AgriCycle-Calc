package com.agricycle.backend.brcalc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record No2CalculationResult(
        UUID sourceRecordId,
        ClimateCondition climateCondition,
        BigDecimal soilPh,
        String phClass,
        List<No2CalculationItem> items,
        Summary summary
) {

    public record No2CalculationItem(
            UUID sourceItemId,
            String catalogCode,
            String itemName,
            String catalogGroup,
            BigDecimal nitrogenAppliedKg,
            String nitrogenOrigin
    ) {
    }

    public record Summary(
            int totalItems,
            BigDecimal mineralNitrogenKg,
            BigDecimal organicNitrogenKg,
            BigDecimal ammoniaLossKgNh3,
            BigDecimal ammoniaLossKgN,
            BigDecimal availableNitrogenKg,
            BigDecimal emissionFactorKgNoxNPerKgN,
            BigDecimal emissionsKgNo2
    ) {
    }
}
