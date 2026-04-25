package com.agricycle.backend.brcalc;

import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.brinputvalue.BrInputValue;
import com.agricycle.backend.brinputvalue.BrInputValueService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class BrCalcAuditService {

    public static final String SOURCE_VERSION = "ICVCalc_jun2025_v1.1";

    private final BrCalcInputSnapshotRepository snapshotRepository;
    private final BrCalcIntermediateRepository intermediateRepository;
    private final BrCompiledInputService brCompiledInputService;
    private final BrInputValueService brInputValueService;
    private final ObjectMapper objectMapper;

    public BrCalcAuditService(
            BrCalcInputSnapshotRepository snapshotRepository,
            BrCalcIntermediateRepository intermediateRepository,
            BrCompiledInputService brCompiledInputService,
            BrInputValueService brInputValueService,
            ObjectMapper objectMapper
    ) {
        this.snapshotRepository = snapshotRepository;
        this.intermediateRepository = intermediateRepository;
        this.brCompiledInputService = brCompiledInputService;
        this.brInputValueService = brInputValueService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void replaceAudit(UUID ownerId, BrCalcRun run) {
        snapshotRepository.deleteByBrCalcRunId(run.getId());
        intermediateRepository.deleteByBrCalcRunId(run.getId());
        snapshotRepository.save(new BrCalcInputSnapshot(run, SOURCE_VERSION, buildSnapshot(ownerId, run)));
        intermediateRepository.saveAll(buildIntermediates(run));
    }

    @Transactional(readOnly = true)
    public BrCalcInputSnapshot getSnapshot(UUID runId) {
        return snapshotRepository.findByBrCalcRunId(runId)
                .orElseThrow(() -> new IllegalStateException("Input snapshot not found for run: " + runId));
    }

    @Transactional(readOnly = true)
    public List<BrCalcIntermediate> getIntermediates(UUID runId) {
        return intermediateRepository.findByBrCalcRunIdOrderByModuleCodeAscSourceCellAsc(runId);
    }

    private String buildSnapshot(UUID ownerId, BrCalcRun run) {
        BrCompiledInput compiledInput = brCompiledInputService.getByOperationalRecord(ownerId, run.getOperationalRecord().getId());
        List<BrInputValue> workbookValues = brInputValueService.findValues(
                ownerId,
                run.getOperationalRecord().getPlot().getFarm().getId(),
                run.getOperationalRecord().getPlot().getId(),
                run.getOperationalRecord().getCropPeriod().getId()
        );
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("sourceVersion", SOURCE_VERSION);
        snapshot.put("runId", run.getId());
        snapshot.put("operationalRecordId", run.getOperationalRecord().getId());
        snapshot.put("farmId", run.getOperationalRecord().getPlot().getFarm().getId());
        snapshot.put("plotId", compiledInput.plotId());
        snapshot.put("cropPeriodId", compiledInput.cropPeriodId());
        snapshot.put("applicationDate", compiledInput.applicationDate());
        snapshot.put("climateCondition", run.getClimateCondition());
        snapshot.put("soilPh", run.getSoilPh());
        snapshot.put("compiledInput", compiledInput);
        snapshot.put("workbookValues", workbookValues.stream()
                .map(value -> Map.of(
                        "fieldKey", value.getFieldKey(),
                        "value", value.getValue() == null ? "" : value.getValue(),
                        "unit", value.getUnit() == null ? "" : value.getUnit(),
                        "comment", value.getComment() == null ? "" : value.getComment()
                ))
                .toList());
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to serialize BR input snapshot", exception);
        }
    }

    private List<BrCalcIntermediate> buildIntermediates(BrCalcRun run) {
        List<BrCalcIntermediate> intermediates = new ArrayList<>();
        for (BrCalcModuleResult moduleResult : run.getModuleResults()) {
            if (moduleResult.getResultPayloadJson() == null || moduleResult.getResultPayloadJson().isBlank()) {
                continue;
            }
            try {
                JsonNode nodes = objectMapper.readTree(moduleResult.getResultPayloadJson()).path("intermediates");
                if (!nodes.isArray()) {
                    continue;
                }
                for (JsonNode node : nodes) {
                    intermediates.add(new BrCalcIntermediate(
                            run,
                            moduleResult.getModuleCode(),
                            text(node, "sourceSheet", "BR - Calc"),
                            text(node, "sourceCell", null),
                            text(node, "label", moduleResult.getModuleDisplayName()),
                            text(node, "unit", null),
                            decimal(node, "value"),
                            text(node, "sourceFormula", null)
                    ));
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Failed to extract BR calc intermediates for " + moduleResult.getModuleCode(), exception);
            }
        }
        return intermediates;
    }

    private String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? fallback : value.asText();
    }

    private BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || !value.isNumber() ? null : value.decimalValue();
    }
}
