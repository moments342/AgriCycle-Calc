package com.agricycle.backend.brcalc;

import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.dashboard.CalculatedFlowProjectionService;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BrCalcRunService {

    private static final int SOIL_PH_SCALE = 3;

    private final BrCalcRunRepository brCalcRunRepository;
    private final OperationalRecordService operationalRecordService;
    private final CalculatedFlowProjectionService calculatedFlowProjectionService;
    private final BrCalcAuditService brCalcAuditService;
    private final Map<BrCalcModuleCode, BrCalcModuleExecutor> moduleExecutors;
    private final ObjectMapper objectMapper;

    public BrCalcRunService(
            BrCalcRunRepository brCalcRunRepository,
            OperationalRecordService operationalRecordService,
            CalculatedFlowProjectionService calculatedFlowProjectionService,
            BrCalcAuditService brCalcAuditService,
            List<BrCalcModuleExecutor> moduleExecutors,
            ObjectMapper objectMapper
    ) {
        this.brCalcRunRepository = brCalcRunRepository;
        this.operationalRecordService = operationalRecordService;
        this.calculatedFlowProjectionService = calculatedFlowProjectionService;
        this.brCalcAuditService = brCalcAuditService;
        this.moduleExecutors = moduleExecutors.stream()
                .collect(Collectors.toMap(BrCalcModuleExecutor::moduleCode, Function.identity()));
        this.objectMapper = objectMapper;
    }

    @Transactional
    public BrCalcRun createRun(
            UUID ownerId,
            UUID operationalRecordId,
            ClimateCondition climateCondition,
            BigDecimal soilPh,
            List<BrCalcModuleCode> requestedModules
    ) {
        OperationalRecord operationalRecord = operationalRecordService.getByIdOwnedBy(ownerId, operationalRecordId);
        BigDecimal scaledSoilPh = soilPh.setScale(SOIL_PH_SCALE, RoundingMode.HALF_UP);
        String phClass = scaledSoilPh.compareTo(new BigDecimal("7")) > 0 ? "HIGH" : "NORMAL";

        BrCalcRun run = new BrCalcRun(
                operationalRecord,
                climateCondition,
                scaledSoilPh,
                phClass,
                BrCalcRunStatus.COMPLETED
        );

        resolveRequestedModules(requestedModules).forEach(moduleCode -> run.addModuleResult(executeModule(
                ownerId,
                operationalRecordId,
                climateCondition,
                scaledSoilPh,
                moduleCode
        )));

        run.setStatus(deriveRunStatus(run.getModuleResults()));
        BrCalcRun savedRun = brCalcRunRepository.save(run);
        brCalcAuditService.replaceAudit(ownerId, savedRun);
        calculatedFlowProjectionService.replaceFlows(ownerId, savedRun);
        return savedRun;
    }

    @Transactional(readOnly = true)
    public List<BrCalcRun> findAll(UUID ownerId, UUID operationalRecordId) {
        if (operationalRecordId != null) {
            return brCalcRunRepository.findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerIdOrderByCreatedAtDesc(
                    operationalRecordId,
                    ownerId
            );
        }
        return brCalcRunRepository.findByOperationalRecordPlotFarmOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    @Transactional(readOnly = true)
    public BrCalcRun getByIdOwnedBy(UUID ownerId, UUID runId) {
        return brCalcRunRepository.findByIdAndOperationalRecordPlotFarmOwnerId(runId, ownerId)
                .orElseThrow(() -> new NotFoundException("BR calc run not found: " + runId));
    }

    @Transactional
    public void markRunsStaleForOperationalRecord(UUID ownerId, UUID operationalRecordId) {
        List<BrCalcRun> runs = brCalcRunRepository.findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerId(
                operationalRecordId,
                ownerId
        );
        runs.forEach(BrCalcRun::markStale);
        calculatedFlowProjectionService.deleteByOperationalRecord(operationalRecordId);
    }

    private List<BrCalcModuleCode> resolveRequestedModules(List<BrCalcModuleCode> requestedModules) {
        if (requestedModules == null || requestedModules.isEmpty()) {
            return Arrays.stream(BrCalcModuleCode.values()).toList();
        }
        return List.copyOf(new LinkedHashSet<>(requestedModules));
    }

    private BrCalcModuleResult executeModule(
            UUID ownerId,
            UUID operationalRecordId,
            ClimateCondition climateCondition,
            BigDecimal soilPh,
            BrCalcModuleCode moduleCode
    ) {
        BrCalcModuleExecutor executor = moduleExecutors.get(moduleCode);
        if (executor != null) {
            BrCalcModuleExecution execution = executor.execute(ownerId, operationalRecordId, climateCondition, soilPh);
            return new BrCalcModuleResult(
                    moduleCode,
                    moduleCode.getDisplayName(),
                    BrCalcModuleStatus.COMPLETED,
                    execution.note(),
                    serialize(execution.payload())
            );
        }

        return new BrCalcModuleResult(
                moduleCode,
                moduleCode.getDisplayName(),
                BrCalcModuleStatus.PENDING,
                "Module is planned but not implemented yet",
                null
        );
    }

    private BrCalcRunStatus deriveRunStatus(List<BrCalcModuleResult> moduleResults) {
        boolean hasFailed = moduleResults.stream().anyMatch(result -> result.getStatus() == BrCalcModuleStatus.FAILED);
        if (hasFailed) {
            return BrCalcRunStatus.FAILED;
        }
        boolean hasPending = moduleResults.stream().anyMatch(result -> result.getStatus() == BrCalcModuleStatus.PENDING);
        return hasPending ? BrCalcRunStatus.PARTIAL : BrCalcRunStatus.COMPLETED;
    }

    private String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize BR calc module payload", exception);
        }
    }
}
