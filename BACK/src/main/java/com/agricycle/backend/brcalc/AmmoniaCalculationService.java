package com.agricycle.backend.brcalc;

import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AmmoniaCalculationService {

    private static final int SCALE = 6;

    private final BrCompiledInputService brCompiledInputService;
    private final Map<String, FactorRow> factorRows;

    public AmmoniaCalculationService(BrCompiledInputService brCompiledInputService) {
        this.brCompiledInputService = brCompiledInputService;
        this.factorRows = loadFactorRows("brcalc/ammonia-factors.csv");
    }

    public AmmoniaCalculationResult calculate(UUID ownerId, UUID recordId, ClimateCondition climateCondition, BigDecimal soilPh) {
        BrCompiledInput compiledInput = brCompiledInputService.getByOperationalRecord(ownerId, recordId);
        String phClass = soilPh.compareTo(new BigDecimal("7")) > 0 ? "HIGH" : "NORMAL";

        List<AmmoniaCalculationResult.AmmoniaCalculationItem> items = compiledInput.items().stream()
                .map(item -> calculateItem(item, climateCondition, phClass))
                .toList();

        BigDecimal totalNitrogen = scale(items.stream()
                .map(AmmoniaCalculationResult.AmmoniaCalculationItem::nitrogenAppliedKg)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal totalEmissions = scale(items.stream()
                .map(AmmoniaCalculationResult.AmmoniaCalculationItem::emissionsKgNh3)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        return new AmmoniaCalculationResult(
                compiledInput.sourceRecordId(),
                climateCondition,
                soilPh.setScale(SCALE, RoundingMode.HALF_UP),
                phClass,
                items,
                new AmmoniaCalculationResult.Summary(
                        items.size(),
                        (int) items.stream().filter(item -> "SUPPORTED".equals(item.status())).count(),
                        (int) items.stream().filter(item -> !"SUPPORTED".equals(item.status())).count(),
                        totalNitrogen,
                        totalEmissions
                )
        );
    }

    private AmmoniaCalculationResult.AmmoniaCalculationItem calculateItem(
            BrCompiledInput.BrCompiledItem item,
            ClimateCondition climateCondition,
            String phClass
    ) {
        String factorGroup = factorGroupForCatalogCode(item.catalogCode());
        if (factorGroup == null) {
            return unsupported(item, null, "Catalog item is not mapped to the ammonia workbook groups");
        }
        if (item.nitrogenKg() == null || item.nitrogenKg().compareTo(BigDecimal.ZERO) <= 0) {
            return unsupported(item, factorGroup, "Item does not provide a positive nitrogen amount");
        }

        FactorRow factorRow = factorRows.get(factorGroup);
        if (factorRow == null) {
            return unsupported(item, factorGroup, "No emission factor row was loaded for the mapped ammonia group");
        }

        BigDecimal factor = factorRow.factorFor(climateCondition, phClass);
        BigDecimal emissions = scale(item.nitrogenKg()
                .multiply(factor)
                .divide(new BigDecimal("1000"), SCALE, RoundingMode.HALF_UP));

        return new AmmoniaCalculationResult.AmmoniaCalculationItem(
                item.sourceItemId(),
                item.catalogCode(),
                item.itemName(),
                factorGroup,
                item.nitrogenKg(),
                factor,
                emissions,
                "SUPPORTED",
                "Calculated from the ammonia workbook factor table"
        );
    }

    private AmmoniaCalculationResult.AmmoniaCalculationItem unsupported(
            BrCompiledInput.BrCompiledItem item,
            String factorGroup,
            String note
    ) {
        return new AmmoniaCalculationResult.AmmoniaCalculationItem(
                item.sourceItemId(),
                item.catalogCode(),
                item.itemName(),
                factorGroup,
                item.nitrogenKg(),
                null,
                null,
                "UNSUPPORTED",
                note
        );
    }

    private String factorGroupForCatalogCode(String catalogCode) {
        if (catalogCode == null) {
            return null;
        }
        return switch (catalogCode) {
            case "anhydrous-ammonia", "aqua-ammonia" -> "ANHYDROUS_AMMONIA";
            case "ammonium-nitrate-an", "magnesium-ammonium-nitrate" -> "AMMONIUM_NITRATE_AN";
            case "ammonium-phosphate-ap", "di-ammonium-phosphate-dap", "mono-ammonium-phosphate-map" -> "AMMONIUM_PHOSPHATE_AP";
            case "ammonium-sulphate-as" -> "AMMONIUM_SULPHATE_AS";
            case "calcium-ammonium-nitrate-can" -> "CALCIUM_AMMONIUM_NITRATE_CAN";
            case "nk-fertilizer", "potassium-nitrate" -> "NK_FERTILIZER";
            case "np-fertilizer" -> "NP_FERTILIZER";
            case "npk-fertilizer" -> "NPK_FERTILIZER";
            case "n-solutions", "calcium-nitrate", "nitric-acid", "sodium-nitrate" -> "N_SOLUTIONS";
            case "other-straight-n-compounds" -> "OTHER_STRAIGHT_COMPOUNDS";
            case "urea", "urea-ammonium-nitrate-uan", "urea-ammonium-sulphate-uas" -> "UREA";
            default -> null;
        };
    }

    private Map<String, FactorRow> loadFactorRows(String resourcePath) {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .skip(1)
                    .map(line -> line.split(","))
                    .collect(Collectors.toMap(
                            parts -> parts[0],
                            parts -> new FactorRow(
                                    new BigDecimal(parts[1]),
                                    new BigDecimal(parts[2]),
                                    new BigDecimal(parts[3]),
                                    new BigDecimal(parts[4]),
                                    new BigDecimal(parts[5]),
                                    new BigDecimal(parts[6])
                            )
                    ));
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load ammonia factors resource", exception);
        }
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private record FactorRow(
            BigDecimal coolNormal,
            BigDecimal coolHigh,
            BigDecimal temperateNormal,
            BigDecimal temperateHigh,
            BigDecimal warmNormal,
            BigDecimal warmHigh
    ) {
        private BigDecimal factorFor(ClimateCondition climateCondition, String phClass) {
            return switch (climateCondition) {
                case COOL -> "HIGH".equals(phClass) ? coolHigh : coolNormal;
                case TEMPERATE -> "HIGH".equals(phClass) ? temperateHigh : temperateNormal;
                case WARM -> "HIGH".equals(phClass) ? warmHigh : warmNormal;
            };
        }
    }
}
