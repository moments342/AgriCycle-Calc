package com.agricycle.backend.dashboard;

import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.brcalc.BrCalcModuleResult;
import com.agricycle.backend.brcalc.BrCalcModuleStatus;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.record.OperationalRecord;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CalculatedFlowProjectionService {

    private static final int SCALE = 6;

    private final CalculatedFlowRepository calculatedFlowRepository;
    private final BrCompiledInputService brCompiledInputService;
    private final ObjectMapper objectMapper;

    public CalculatedFlowProjectionService(
            CalculatedFlowRepository calculatedFlowRepository,
            BrCompiledInputService brCompiledInputService,
            ObjectMapper objectMapper
    ) {
        this.calculatedFlowRepository = calculatedFlowRepository;
        this.brCompiledInputService = brCompiledInputService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void replaceFlows(UUID ownerId, BrCalcRun run) {
        if (run.getId() != null) {
            calculatedFlowRepository.deleteByBrCalcRunId(run.getId());
        }
        calculatedFlowRepository.saveAll(buildFlows(ownerId, run));
    }

    @Transactional
    public void deleteByOperationalRecord(UUID operationalRecordId) {
        calculatedFlowRepository.deleteByOperationalRecordId(operationalRecordId);
    }

    private List<CalculatedFlow> buildFlows(UUID ownerId, BrCalcRun run) {
        OperationalRecord record = run.getOperationalRecord();
        BrCompiledInput compiledInput = brCompiledInputService.getByOperationalRecord(ownerId, record.getId());
        List<CalculatedFlow> flows = new ArrayList<>();

        for (BrCompiledInput.BrCompiledItem item : compiledInput.items()) {
            ProjectionValue projection = resolveTechnosphereValue(compiledInput.plotAreaHectares(), item);
            if (projection == null || projection.quantityPerHectare() == null || projection.unit() == null) {
                continue;
            }
            String flowName = firstNonBlank(item.catalogDisplayName(), item.itemName());
            if (flowName == null) {
                continue;
            }
            BigDecimal totalQuantity = scale(projection.quantityPerHectare().multiply(compiledInput.plotAreaHectares()));
            flows.add(new CalculatedFlow(
                    record.getPlot().getFarm().getOwner(),
                    record.getPlot().getFarm(),
                    record.getPlot(),
                    record.getCropPeriod(),
                    record,
                    run,
                    CalculatedFlowType.TECHNOSPHERE,
                    null,
                    item.sourceCategory().name(),
                    flowName,
                    totalQuantity,
                    projection.unit(),
                    scale(projection.quantityPerHectare())
            ));
        }

        for (BrCalcModuleResult moduleResult : run.getModuleResults()) {
            biosphereFlows(record, run, compiledInput.plotAreaHectares(), moduleResult)
                    .forEach(flows::add);
        }

        return flows;
    }

    private List<CalculatedFlow> biosphereFlows(
            OperationalRecord record,
            BrCalcRun run,
            BigDecimal plotAreaHectares,
            BrCalcModuleResult moduleResult
    ) {
        if (moduleResult.getStatus() != BrCalcModuleStatus.COMPLETED || plotAreaHectares.compareTo(BigDecimal.ZERO) <= 0) {
            return List.of();
        }

        List<CalculatedFlow> genericFlows = genericBiosphereFlows(record, run, plotAreaHectares, moduleResult);
        if (!genericFlows.isEmpty()) {
            return genericFlows;
        }

        BiosphereSpec spec = switch (moduleResult.getModuleCode()) {
            case AMMONIA -> new BiosphereSpec("summary", "totalEmissionsKgNh3", "Ammonia, air", "kg NH3");
            case NO2 -> new BiosphereSpec("summary", "emissionsKgNo2", "Nitrogen dioxide, air", "kg NO2");
            default -> null;
        };
        if (spec == null) {
            return List.of();
        }

        BigDecimal quantity = readPayloadDecimal(moduleResult, spec.parentField(), spec.valueField());
        if (quantity == null) {
            return List.of();
        }

        return List.of(new CalculatedFlow(
                record.getPlot().getFarm().getOwner(),
                record.getPlot().getFarm(),
                record.getPlot(),
                record.getCropPeriod(),
                record,
                run,
                CalculatedFlowType.BIOSPHERE,
                moduleResult.getModuleCode().name(),
                null,
                spec.flowName(),
                scale(quantity),
                spec.unit(),
                scale(quantity.divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP))
        ));
    }

    private List<CalculatedFlow> genericBiosphereFlows(
            OperationalRecord record,
            BrCalcRun run,
            BigDecimal plotAreaHectares,
            BrCalcModuleResult moduleResult
    ) {
        String payload = moduleResult.getResultPayloadJson();
        if (payload == null || payload.isBlank()) {
            return List.of();
        }
        try {
            JsonNode flowsNode = objectMapper.readTree(payload).path("flows");
            if (!flowsNode.isArray()) {
                return List.of();
            }
            List<CalculatedFlow> flows = new ArrayList<>();
            for (JsonNode flowNode : flowsNode) {
                BigDecimal quantity = decimal(flowNode, "quantity");
                String unit = text(flowNode, "unit");
                String flowName = text(flowNode, "flowName");
                if (quantity == null || unit == null || flowName == null) {
                    continue;
                }
                flows.add(new CalculatedFlow(
                        record.getPlot().getFarm().getOwner(),
                        record.getPlot().getFarm(),
                        record.getPlot(),
                        record.getCropPeriod(),
                        record,
                        run,
                        CalculatedFlowType.BIOSPHERE,
                        moduleResult.getModuleCode().name(),
                        text(flowNode, "categoryCode"),
                        "BR - LCI",
                        text(flowNode, "compartment"),
                        flowName,
                        scale(quantity),
                        unit,
                        scale(quantity.divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP)),
                        null,
                        text(flowNode, "sourceSheet"),
                        text(flowNode, "sourceCell")
                ));
            }
            return flows;
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read generic dashboard flows for " + moduleResult.getModuleCode(), exception);
        }
    }

    private ProjectionValue resolveTechnosphereValue(
            BigDecimal plotAreaHectares,
            BrCompiledInput.BrCompiledItem item
    ) {
        if (item.quantityPerHectare() != null && item.quantityPerHectareUnit() != null) {
            return new ProjectionValue(item.quantityPerHectare(), stripPerHectare(item.quantityPerHectareUnit()));
        }
        if (item.estimatedMassKg() != null && plotAreaHectares.compareTo(BigDecimal.ZERO) > 0) {
            return new ProjectionValue(item.estimatedMassKg().divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP), "kg");
        }
        if (item.estimatedVolumeM3() != null && plotAreaHectares.compareTo(BigDecimal.ZERO) > 0) {
            return new ProjectionValue(item.estimatedVolumeM3().divide(plotAreaHectares, SCALE, RoundingMode.HALF_UP), "m3");
        }
        return null;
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
            throw new IllegalStateException("Failed to read dashboard payload for " + moduleResult.getModuleCode(), exception);
        }
    }

    private BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || !value.isNumber() ? null : value.decimalValue();
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asText().isBlank() ? null : value.asText();
    }

    private String stripPerHectare(String unit) {
        if (unit == null) {
            return null;
        }
        String normalized = unit.trim();
        return normalized.toLowerCase(java.util.Locale.ROOT).endsWith("/ha")
                ? normalized.substring(0, normalized.length() - 3)
                : normalized;
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second != null && !second.isBlank() ? second : null;
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private record ProjectionValue(BigDecimal quantityPerHectare, String unit) {
    }

    private record BiosphereSpec(String parentField, String valueField, String flowName, String unit) {
    }
}
