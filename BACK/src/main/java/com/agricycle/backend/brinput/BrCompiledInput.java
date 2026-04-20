package com.agricycle.backend.brinput;

import com.agricycle.backend.record.OperationalItemCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BrCompiledInput(
        UUID sourceRecordId,
        UUID plotId,
        String plotName,
        BigDecimal plotAreaHectares,
        UUID cropPeriodId,
        String cropName,
        LocalDate applicationDate,
        List<BrCompiledItem> items,
        List<CategoryAggregate> categoryAggregates,
        Summary summary
) {

    public record BrCompiledItem(
            UUID sourceItemId,
            OperationalItemCategory sourceCategory,
            String internalKey,
            String itemName,
            String catalogCode,
            String catalogDisplayName,
            String catalogGroup,
            String catalogSourceSheet,
            BigDecimal originalQuantity,
            String originalUnit,
            BigDecimal normalizedQuantity,
            String normalizedUnit,
            BigDecimal quantityPerHectare,
            String quantityPerHectareUnit,
            BigDecimal estimatedMassKg,
            BigDecimal estimatedVolumeM3,
            BigDecimal activeIngredientKg,
            BigDecimal nitrogenKg,
            BigDecimal phosphorusPentoxideKg,
            BigDecimal potassiumOxideKg,
            Integer reliabilityScore,
            Integer completenessScore,
            Integer temporalDifferenceScore,
            Integer geographicalDifferenceScore,
            Integer technologicalDifferenceScore,
            String notes
    ) {
    }

    public record CategoryAggregate(
            OperationalItemCategory category,
            int itemCount,
            List<QuantityTotal> normalizedTotals,
            BigDecimal estimatedMassKg,
            BigDecimal estimatedVolumeM3,
            BigDecimal activeIngredientKg,
            BigDecimal nitrogenKg,
            BigDecimal phosphorusPentoxideKg,
            BigDecimal potassiumOxideKg
    ) {
    }

    public record QuantityTotal(
            String unit,
            BigDecimal quantity
    ) {
    }

    public record Summary(
            int totalItems,
            int matchedItems,
            int unmatchedItems,
            BigDecimal estimatedMassKg,
            BigDecimal estimatedVolumeM3,
            BigDecimal activeIngredientKg,
            BigDecimal nitrogenKg,
            BigDecimal phosphorusPentoxideKg,
            BigDecimal potassiumOxideKg
    ) {
    }
}
