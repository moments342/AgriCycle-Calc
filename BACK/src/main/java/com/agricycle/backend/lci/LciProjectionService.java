package com.agricycle.backend.lci;

import com.agricycle.backend.brcalc.BrCalcModuleStatus;
import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.brcalc.BrCalcModuleResult;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunService;
import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.record.OperationalItemCategory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class LciProjectionService {

    private static final String CONTRACT_VERSION = "2026-04-23";
    private static final int SCALE = 6;

    private final BrCalcRunService brCalcRunService;
    private final BrCompiledInputService brCompiledInputService;
    private final LciProjectionCatalog projectionCatalog;
    private final ObjectMapper objectMapper;

    public LciProjectionService(
            BrCalcRunService brCalcRunService,
            BrCompiledInputService brCompiledInputService,
            LciProjectionCatalog projectionCatalog,
            ObjectMapper objectMapper
    ) {
        this.brCalcRunService = brCalcRunService;
        this.brCompiledInputService = brCompiledInputService;
        this.projectionCatalog = projectionCatalog;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public LciFlowResult getByRun(UUID ownerId, UUID runId) {
        BrCalcRun run = brCalcRunService.getByIdOwnedBy(ownerId, runId);
        BrCompiledInput compiledInput = brCompiledInputService.getByOperationalRecord(
                ownerId,
                run.getOperationalRecord().getId()
        );

        List<LciFlowResult.TechnosphereCategoryResult> technosphereCategories = projectTechnosphere(compiledInput);
        List<LciFlowResult.BiosphereModuleResult> biosphereModules = projectBiosphere(run, compiledInput);
        int completedModules = (int) run.getModuleResults().stream()
                .filter(moduleResult -> moduleResult.getStatus() == BrCalcModuleStatus.COMPLETED)
                .count();
        int pendingModules = (int) run.getModuleResults().stream()
                .filter(moduleResult -> moduleResult.getStatus() == BrCalcModuleStatus.PENDING)
                .count();

        return new LciFlowResult(
                CONTRACT_VERSION,
                run.getId(),
                compiledInput.sourceRecordId(),
                compiledInput.plotId(),
                compiledInput.plotName(),
                compiledInput.cropPeriodId(),
                compiledInput.cropName(),
                compiledInput.applicationDate(),
                compiledInput.plotAreaHectares(),
                run.getStatus(),
                new LciFlowResult.Summary(
                        compiledInput.items().size(),
                        technosphereCategories.stream().mapToInt(category -> category.flows().size()).sum(),
                        biosphereModules.stream().mapToInt(module -> module.flows().size()).sum(),
                        completedModules,
                        pendingModules
                ),
                technosphereCategories,
                biosphereModules
        );
    }

    private List<LciFlowResult.TechnosphereCategoryResult> projectTechnosphere(BrCompiledInput compiledInput) {
        Map<OperationalItemCategory, Map<FlowKey, FlowAccumulator>> accumulators = new EnumMap<>(OperationalItemCategory.class);

        for (BrCompiledInput.BrCompiledItem item : compiledInput.items()) {
            LciProjectionCatalog.TechnosphereCategoryDefinition categoryDefinition =
                    projectionCatalog.findTechnosphereCategory(item.sourceCategory());
            if (categoryDefinition == null) {
                continue;
            }

            ProjectionValue projectionValue = resolveProjectionValue(compiledInput.plotAreaHectares(), item);
            if (projectionValue == null || projectionValue.quantity() == null || projectionValue.unit() == null) {
                continue;
            }

            String flowName = firstNonBlank(item.catalogDisplayName(), item.itemName());
            if (flowName == null) {
                continue;
            }

            String sourceSheet = firstNonBlank(item.catalogSourceSheet(), categoryDefinition.workbookSheetName());
            FlowKey flowKey = new FlowKey(flowName, projectionValue.unit(), sourceSheet);
            accumulators
                    .computeIfAbsent(item.sourceCategory(), ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(flowKey, ignored -> new FlowAccumulator(
                            flowName,
                            projectionValue.unit(),
                            categoryDefinition.workbookName(),
                            sourceSheet
                    ))
                    .add(item, projectionValue.quantity());
        }

        return projectionCatalog.technosphereCategories().stream()
                .map(definition -> {
                    List<LciFlowResult.TechnosphereFlowResult> flows = accumulators
                            .getOrDefault(definition.categoryCode(), Map.of())
                            .values()
                            .stream()
                            .map(FlowAccumulator::toResult)
                            .sorted(Comparator.comparing(LciFlowResult.TechnosphereFlowResult::flowName, String.CASE_INSENSITIVE_ORDER))
                            .toList();
                    return new LciFlowResult.TechnosphereCategoryResult(
                            definition.categoryCode().name(),
                            definition.displayName(),
                            definition.workbookName(),
                            definition.workbookSheetName(),
                            definition.projectionStatus(),
                            flows
                    );
                })
                .toList();
    }

    private List<LciFlowResult.BiosphereModuleResult> projectBiosphere(BrCalcRun run, BrCompiledInput compiledInput) {
        return projectionCatalog.biosphereModules().stream()
                .map(definition -> projectBiosphereModule(definition, run, compiledInput.plotAreaHectares()))
                .toList();
    }

    private LciFlowResult.BiosphereModuleResult projectBiosphereModule(
            LciProjectionCatalog.BiosphereModuleDefinition definition,
            BrCalcRun run,
            BigDecimal plotAreaHectares
    ) {
        BrCalcModuleResult moduleResult = run.getModuleResults().stream()
                .filter(result -> result.getModuleCode() == definition.moduleCode())
                .filter(result -> result.getStatus() == BrCalcModuleStatus.COMPLETED)
                .findFirst()
                .orElse(null);

        if (moduleResult == null) {
            return biospherePlaceholder(definition);
        }

        List<LciFlowResult.BiosphereFlowResult> genericFlows = genericFlowsFromPayload(moduleResult, plotAreaHectares);
        if (!genericFlows.isEmpty()) {
            return new LciFlowResult.BiosphereModuleResult(
                    definition.moduleCode(),
                    definition.moduleDisplayName(),
                    definition.workbookName(),
                    definition.workbookSheetName(),
                    LciProjectionStatus.PROJECTED,
                    "Projected from normalized BR module flows.",
                    genericFlows
            );
        }

        List<LciFlowResult.BiosphereFlowResult> flows = switch (definition.moduleCode()) {
            case AMMONIA -> flowFromPayload(
                    moduleResult,
                    plotAreaHectares,
                    "summary",
                    "totalEmissionsKgNh3",
                    "Ammonia, air",
                    "kg NH3"
            );
            case NO2 -> flowFromPayload(
                    moduleResult,
                    plotAreaHectares,
                    "summary",
                    "emissionsKgNo2",
                    "Nitrogen dioxide, air",
                    "kg NO2"
            );
            default -> List.of();
        };

        if (flows.isEmpty()) {
            return biospherePlaceholder(definition);
        }

        return new LciFlowResult.BiosphereModuleResult(
                definition.moduleCode(),
                definition.moduleDisplayName(),
                definition.workbookName(),
                definition.workbookSheetName(),
                LciProjectionStatus.PROJECTED,
                "Projected from completed BR module result payload per 1 ha.",
                flows
        );
    }

    private List<LciFlowResult.BiosphereFlowResult> genericFlowsFromPayload(
            BrCalcModuleResult moduleResult,
            BigDecimal plotAreaHectares
    ) {
        String payload = moduleResult.getResultPayloadJson();
        if (payload == null || payload.isBlank() || plotAreaHectares == null || plotAreaHectares.compareTo(BigDecimal.ZERO) <= 0) {
            return List.of();
        }
        try {
            JsonNode flowsNode = objectMapper.readTree(payload).path("flows");
            if (!flowsNode.isArray()) {
                return List.of();
            }
            List<LciFlowResult.BiosphereFlowResult> flows = new ArrayList<>();
            for (JsonNode flowNode : flowsNode) {
                JsonNode quantityNode = flowNode.path("quantity");
                String flowName = flowNode.path("flowName").asText(null);
                String unit = flowNode.path("unit").asText(null);
                if (!quantityNode.isNumber() || flowName == null || unit == null) {
                    continue;
                }
                flows.add(new LciFlowResult.BiosphereFlowResult(
                        flowName,
                        scale(quantityNode.decimalValue().divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP)),
                        unit
                ));
            }
            return flows;
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read normalized BR LCI flows for " + moduleResult.getModuleCode(), exception);
        }
    }

    private LciFlowResult.BiosphereModuleResult biospherePlaceholder(
            LciProjectionCatalog.BiosphereModuleDefinition definition
    ) {
        return new LciFlowResult.BiosphereModuleResult(
                definition.moduleCode(),
                definition.moduleDisplayName(),
                definition.workbookName(),
                definition.workbookSheetName(),
                definition.projectionStatus(),
                definition.note(),
                List.of()
        );
    }

    private List<LciFlowResult.BiosphereFlowResult> flowFromPayload(
            BrCalcModuleResult moduleResult,
            BigDecimal plotAreaHectares,
            String parentField,
            String valueField,
            String flowName,
            String unit
    ) {
        BigDecimal totalQuantity = readPayloadDecimal(moduleResult, parentField, valueField);
        if (totalQuantity == null || plotAreaHectares == null || plotAreaHectares.compareTo(BigDecimal.ZERO) <= 0) {
            return List.of();
        }

        return List.of(new LciFlowResult.BiosphereFlowResult(
                flowName,
                scale(totalQuantity.divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP)),
                unit
        ));
    }

    private BigDecimal readPayloadDecimal(BrCalcModuleResult moduleResult, String parentField, String valueField) {
        String payload = moduleResult.getResultPayloadJson();
        if (payload == null || payload.isBlank()) {
            return null;
        }

        try {
            JsonNode value = objectMapper.readTree(payload).path(parentField).path(valueField);
            return value.isMissingNode() || value.isNull() ? null : value.decimalValue();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read BR calc module payload for " + moduleResult.getModuleCode(), exception);
        }
    }

    private ProjectionValue resolveProjectionValue(
            BigDecimal plotAreaHectares,
            BrCompiledInput.BrCompiledItem item
    ) {
        if (item.quantityPerHectare() != null && item.quantityPerHectareUnit() != null) {
            return new ProjectionValue(scale(item.quantityPerHectare()), stripPerHectare(item.quantityPerHectareUnit()));
        }

        if (item.originalQuantity() != null
                && item.originalUnit() != null
                && plotAreaHectares != null
                && plotAreaHectares.compareTo(BigDecimal.ZERO) > 0) {
            return new ProjectionValue(
                    scale(item.originalQuantity().divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP)),
                    stripPerHectare(item.originalUnit())
            );
        }

        if (item.estimatedMassKg() != null
                && plotAreaHectares != null
                && plotAreaHectares.compareTo(BigDecimal.ZERO) > 0) {
            return new ProjectionValue(
                    scale(item.estimatedMassKg().divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP)),
                    "kg"
            );
        }

        if (item.estimatedVolumeM3() != null
                && plotAreaHectares != null
                && plotAreaHectares.compareTo(BigDecimal.ZERO) > 0) {
            return new ProjectionValue(
                    scale(item.estimatedVolumeM3().divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP)),
                    "m3"
            );
        }

        return null;
    }

    private String stripPerHectare(String unit) {
        if (unit == null) {
            return null;
        }
        String normalized = unit.trim();
        if (normalized.toLowerCase(Locale.ROOT).endsWith("/ha")) {
            return normalized.substring(0, normalized.length() - 3);
        }
        return normalized;
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private record FlowKey(
            String flowName,
            String unit,
            String sourceSheet
    ) {
    }

    private record ProjectionValue(
            BigDecimal quantity,
            String unit
    ) {
    }

    private static final class FlowAccumulator {
        private final String flowName;
        private final String unit;
        private final String sourceWorkbook;
        private final String sourceSheet;
        private BigDecimal quantityPerHectare = BigDecimal.ZERO;
        private int reliabilityTotal;
        private int reliabilityCount;
        private int completenessTotal;
        private int completenessCount;
        private int temporalDifferenceTotal;
        private int temporalDifferenceCount;
        private int geographicalDifferenceTotal;
        private int geographicalDifferenceCount;
        private int technologicalDifferenceTotal;
        private int technologicalDifferenceCount;
        private final List<UUID> sourceItemIds = new ArrayList<>();

        private FlowAccumulator(
                String flowName,
                String unit,
                String sourceWorkbook,
                String sourceSheet
        ) {
            this.flowName = flowName;
            this.unit = unit;
            this.sourceWorkbook = sourceWorkbook;
            this.sourceSheet = sourceSheet;
        }

        private void add(BrCompiledInput.BrCompiledItem item, BigDecimal projectedQuantityPerHectare) {
            quantityPerHectare = quantityPerHectare.add(projectedQuantityPerHectare);
            addScore(item.reliabilityScore(), ScoreType.RELIABILITY);
            addScore(item.completenessScore(), ScoreType.COMPLETENESS);
            addScore(item.temporalDifferenceScore(), ScoreType.TEMPORAL);
            addScore(item.geographicalDifferenceScore(), ScoreType.GEOGRAPHICAL);
            addScore(item.technologicalDifferenceScore(), ScoreType.TECHNOLOGICAL);
            if (item.sourceItemId() != null) {
                sourceItemIds.add(item.sourceItemId());
            }
        }

        private void addScore(Integer score, ScoreType scoreType) {
            if (score == null) {
                return;
            }
            switch (scoreType) {
                case RELIABILITY -> {
                    reliabilityTotal += score;
                    reliabilityCount++;
                }
                case COMPLETENESS -> {
                    completenessTotal += score;
                    completenessCount++;
                }
                case TEMPORAL -> {
                    temporalDifferenceTotal += score;
                    temporalDifferenceCount++;
                }
                case GEOGRAPHICAL -> {
                    geographicalDifferenceTotal += score;
                    geographicalDifferenceCount++;
                }
                case TECHNOLOGICAL -> {
                    technologicalDifferenceTotal += score;
                    technologicalDifferenceCount++;
                }
            }
        }

        private LciFlowResult.TechnosphereFlowResult toResult() {
            return new LciFlowResult.TechnosphereFlowResult(
                    flowName,
                    quantityPerHectare.setScale(SCALE, RoundingMode.HALF_UP),
                    unit,
                    sourceWorkbook,
                    sourceSheet,
                    new PedigreeAssessment(
                            average(reliabilityTotal, reliabilityCount),
                            average(completenessTotal, completenessCount),
                            average(temporalDifferenceTotal, temporalDifferenceCount),
                            average(geographicalDifferenceTotal, geographicalDifferenceCount),
                            average(technologicalDifferenceTotal, technologicalDifferenceCount)
                    ),
                    List.copyOf(sourceItemIds)
            );
        }

        private Integer average(int total, int count) {
            if (count == 0) {
                return null;
            }
            return Math.round((float) total / count);
        }
    }

    private enum ScoreType {
        RELIABILITY,
        COMPLETENESS,
        TEMPORAL,
        GEOGRAPHICAL,
        TECHNOLOGICAL
    }
}
