package com.agricycle.backend.brinput;

import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.catalog.TechnicalCatalogItem;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordItem;
import com.agricycle.backend.record.OperationalItemCategory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class BrCompiledInputCompiler {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal LITERS_PER_CUBIC_METER = new BigDecimal("1000");
    private static final int SCALE = 6;
    private final CatalogService catalogService;

    public BrCompiledInputCompiler(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    public BrCompiledInput compile(OperationalRecord record) {
        BigDecimal plotAreaHectares = record.getPlot().getAreaHectares();
        List<BrCompiledInput.BrCompiledItem> items = record.getItems().stream()
                .map(item -> compileItem(plotAreaHectares, item))
                .toList();

        List<BrCompiledInput.CategoryAggregate> categoryAggregates = aggregateByCategory(items);
        BrCompiledInput.Summary summary = new BrCompiledInput.Summary(
                items.size(),
                (int) items.stream().filter(item -> item.catalogCode() != null).count(),
                (int) items.stream().filter(item -> item.catalogCode() == null).count(),
                sum(items.stream().map(BrCompiledInput.BrCompiledItem::estimatedMassKg).toList()),
                sum(items.stream().map(BrCompiledInput.BrCompiledItem::estimatedVolumeM3).toList()),
                sum(items.stream().map(BrCompiledInput.BrCompiledItem::activeIngredientKg).toList()),
                sum(items.stream().map(BrCompiledInput.BrCompiledItem::nitrogenKg).toList()),
                sum(items.stream().map(BrCompiledInput.BrCompiledItem::phosphorusPentoxideKg).toList()),
                sum(items.stream().map(BrCompiledInput.BrCompiledItem::potassiumOxideKg).toList())
        );

        return new BrCompiledInput(
                record.getId(),
                record.getPlot().getId(),
                record.getPlot().getName(),
                plotAreaHectares,
                record.getCropPeriod().getId(),
                record.getCropPeriod().getCropName(),
                record.getApplicationDate(),
                items,
                categoryAggregates,
                summary
        );
    }

    private BrCompiledInput.BrCompiledItem compileItem(BigDecimal plotAreaHectares, OperationalRecordItem item) {
        CatalogMatch catalogMatch = findCatalogMatch(item);
        BigDecimal normalizedQuantity = normalizeQuantity(item.getQuantity(), item.getUnit(), plotAreaHectares);
        String normalizedUnit = normalizeUnit(item.getUnit());
        BigDecimal quantityPerHectare = deriveQuantityPerHectare(item.getQuantity(), item.getUnit(), plotAreaHectares);
        String quantityPerHectareUnit = deriveQuantityPerHectareUnit(item.getUnit());
        BigDecimal estimatedMassKg = deriveEstimatedMassKg(item, plotAreaHectares);
        BigDecimal estimatedVolumeM3 = deriveEstimatedVolumeM3(item, plotAreaHectares);

        return new BrCompiledInput.BrCompiledItem(
                item.getId(),
                item.getCategory(),
                buildInternalKey(item),
                item.getItemName(),
                catalogMatch.catalogCode(),
                catalogMatch.catalogDisplayName(),
                catalogMatch.catalogGroup(),
                catalogMatch.catalogSourceSheet(),
                item.getQuantity(),
                item.getUnit(),
                normalizedQuantity,
                normalizedUnit,
                quantityPerHectare,
                quantityPerHectareUnit,
                estimatedMassKg,
                estimatedVolumeM3,
                applyPercentage(estimatedMassKg, item.getActiveIngredientConcentration()),
                applyPercentage(estimatedMassKg, firstNonNull(item.getCompositionNPercent(), catalogMatch.defaultCompositionNPercent())),
                applyPercentage(estimatedMassKg, firstNonNull(item.getCompositionP2o5Percent(), catalogMatch.defaultCompositionP2o5Percent())),
                applyPercentage(estimatedMassKg, firstNonNull(item.getCompositionK2oPercent(), catalogMatch.defaultCompositionK2oPercent())),
                item.getReliabilityScore(),
                item.getCompletenessScore(),
                item.getTemporalDifferenceScore(),
                item.getGeographicalDifferenceScore(),
                item.getTechnologicalDifferenceScore(),
                item.getNotes()
        );
    }

    private CatalogMatch findCatalogMatch(OperationalRecordItem item) {
        if (item.getCatalogCode() != null && !item.getCatalogCode().isBlank()) {
            return catalogService.findCatalogReference(item.getCategory(), item.getCatalogCode())
                    .map(entry -> new CatalogMatch(
                            entry.code(),
                            entry.displayName(),
                            entry.group(),
                            entry.sourceSheet(),
                            entry.defaultCompositionNPercent(),
                            entry.defaultCompositionP2o5Percent(),
                            entry.defaultCompositionK2oPercent()
                    ))
                    .orElseGet(() -> CatalogMatch.empty());
        }

        List<TechnicalCatalogItem> catalog = switch (item.getCategory()) {
            case CORRECTIVE_AND_FERTILIZER -> catalogService.fertilizers();
            case PESTICIDE -> catalogService.pesticides();
            case AGRICULTURAL_OPERATION -> catalogService.operations();
            default -> List.of();
        };

        String itemSlug = slugify(item.getItemName());
        return catalog.stream()
                .filter(entry -> matchesCatalogEntry(itemSlug, entry.code()))
                .sorted((left, right) -> Integer.compare(right.code().length(), left.code().length()))
                .findFirst()
                .map(entry -> new CatalogMatch(
                        entry.code(),
                        entry.displayName(),
                        entry.group(),
                        entry.sourceSheet(),
                        entry.defaultCompositionNPercent(),
                        entry.defaultCompositionP2o5Percent(),
                        entry.defaultCompositionK2oPercent()
                ))
                .orElseGet(CatalogMatch::empty);
    }

    private boolean matchesCatalogEntry(String itemSlug, String catalogCode) {
        return itemSlug.equals(catalogCode)
                || itemSlug.startsWith(catalogCode + "-")
                || itemSlug.endsWith("-" + catalogCode);
    }

    private List<BrCompiledInput.CategoryAggregate> aggregateByCategory(List<BrCompiledInput.BrCompiledItem> items) {
        Map<String, BigDecimal> emptyMap = Map.of();
        Map<com.agricycle.backend.record.OperationalItemCategory, List<BrCompiledInput.BrCompiledItem>> grouped = items.stream()
                .collect(LinkedHashMap::new,
                        (map, item) -> map.computeIfAbsent(item.sourceCategory(), ignored -> new ArrayList<>()).add(item),
                        LinkedHashMap::putAll);

        return grouped.entrySet().stream()
                .map(entry -> {
                    List<BrCompiledInput.BrCompiledItem> groupedItems = entry.getValue();
                    Map<String, BigDecimal> unitTotals = new LinkedHashMap<>(emptyMap);
                    groupedItems.forEach(item -> unitTotals.merge(item.normalizedUnit(), item.normalizedQuantity(), BigDecimal::add));

                    List<BrCompiledInput.QuantityTotal> normalizedTotals = unitTotals.entrySet().stream()
                            .map(unitEntry -> new BrCompiledInput.QuantityTotal(unitEntry.getKey(), scale(unitEntry.getValue())))
                            .toList();

                    return new BrCompiledInput.CategoryAggregate(
                            entry.getKey(),
                            groupedItems.size(),
                            normalizedTotals,
                            sum(groupedItems.stream().map(BrCompiledInput.BrCompiledItem::estimatedMassKg).toList()),
                            sum(groupedItems.stream().map(BrCompiledInput.BrCompiledItem::estimatedVolumeM3).toList()),
                            sum(groupedItems.stream().map(BrCompiledInput.BrCompiledItem::activeIngredientKg).toList()),
                            sum(groupedItems.stream().map(BrCompiledInput.BrCompiledItem::nitrogenKg).toList()),
                            sum(groupedItems.stream().map(BrCompiledInput.BrCompiledItem::phosphorusPentoxideKg).toList()),
                            sum(groupedItems.stream().map(BrCompiledInput.BrCompiledItem::potassiumOxideKg).toList())
                    );
                })
                .toList();
    }

    private BigDecimal normalizeQuantity(BigDecimal quantity, String unit, BigDecimal plotAreaHectares) {
        return switch (normalizeToken(unit)) {
            case "kg/ha", "l/ha", "m3/ha" -> scale(quantity.multiply(plotAreaHectares));
            default -> scale(quantity);
        };
    }

    private String normalizeUnit(String unit) {
        return switch (normalizeToken(unit)) {
            case "kg/ha" -> "kg";
            case "l/ha" -> "L";
            case "m3/ha" -> "m3";
            default -> unit;
        };
    }

    private BigDecimal deriveQuantityPerHectare(BigDecimal quantity, String unit, BigDecimal plotAreaHectares) {
        if (plotAreaHectares == null || plotAreaHectares.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return switch (normalizeToken(unit)) {
            case "kg/ha", "l/ha", "m3/ha" -> scale(quantity);
            case "kg", "l", "m3" -> scale(quantity.divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP));
            default -> null;
        };
    }

    private String deriveQuantityPerHectareUnit(String unit) {
        return switch (normalizeToken(unit)) {
            case "kg", "kg/ha" -> "kg/ha";
            case "l", "l/ha" -> "L/ha";
            case "m3", "m3/ha" -> "m3/ha";
            default -> null;
        };
    }

    private BigDecimal deriveEstimatedMassKg(OperationalRecordItem item, BigDecimal plotAreaHectares) {
        return switch (normalizeToken(item.getUnit())) {
            case "kg" -> scale(item.getQuantity());
            case "kg/ha" -> scale(item.getQuantity().multiply(plotAreaHectares));
            case "m3" -> multiplyNullable(item.getQuantity(), item.getDensityKgPerM3());
            case "m3/ha" -> item.getDensityKgPerM3() == null
                    ? null
                    : scale(item.getQuantity().multiply(plotAreaHectares).multiply(item.getDensityKgPerM3()));
            case "l" -> item.getDensityKgPerM3() == null
                    ? null
                    : scale(item.getQuantity().divide(LITERS_PER_CUBIC_METER, SCALE, RoundingMode.HALF_UP)
                            .multiply(item.getDensityKgPerM3()));
            case "l/ha" -> item.getDensityKgPerM3() == null
                    ? null
                    : scale(item.getQuantity()
                            .multiply(plotAreaHectares)
                            .divide(LITERS_PER_CUBIC_METER, SCALE, RoundingMode.HALF_UP)
                            .multiply(item.getDensityKgPerM3()));
            default -> null;
        };
    }

    private BigDecimal deriveEstimatedVolumeM3(OperationalRecordItem item, BigDecimal plotAreaHectares) {
        return switch (normalizeToken(item.getUnit())) {
            case "m3" -> scale(item.getQuantity());
            case "m3/ha" -> scale(item.getQuantity().multiply(plotAreaHectares));
            case "l" -> scale(item.getQuantity().divide(LITERS_PER_CUBIC_METER, SCALE, RoundingMode.HALF_UP));
            case "l/ha" -> scale(item.getQuantity()
                    .multiply(plotAreaHectares)
                    .divide(LITERS_PER_CUBIC_METER, SCALE, RoundingMode.HALF_UP));
            default -> null;
        };
    }

    private BigDecimal applyPercentage(BigDecimal baseValue, BigDecimal percentage) {
        if (baseValue == null || percentage == null) {
            return null;
        }
        return scale(baseValue.multiply(percentage).divide(ONE_HUNDRED, SCALE, RoundingMode.HALF_UP));
    }

    private BigDecimal multiplyNullable(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return null;
        }
        return scale(left.multiply(right));
    }

    private BigDecimal firstNonNull(BigDecimal primary, BigDecimal fallback) {
        return primary != null ? primary : fallback;
    }

    private String buildInternalKey(OperationalRecordItem item) {
        String category = item.getCategory().name().toLowerCase(Locale.ROOT);
        return category + "." + slugify(item.getItemName());
    }

    private String normalizeToken(String token) {
        return token == null ? "" : token.trim().toLowerCase(Locale.ROOT);
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return normalized
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "")
                .replaceAll("-{2,}", "-");
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return scale(values.stream()
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private record CatalogMatch(
            String catalogCode,
            String catalogDisplayName,
            String catalogGroup,
            String catalogSourceSheet,
            BigDecimal defaultCompositionNPercent,
            BigDecimal defaultCompositionP2o5Percent,
            BigDecimal defaultCompositionK2oPercent
    ) {
        private static CatalogMatch empty() {
            return new CatalogMatch(null, null, null, null, null, null, null);
        }
    }
}
