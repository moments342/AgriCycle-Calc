package com.agricycle.backend.brcalc;

import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
public class BrCalcRunService {

    private static final int SOIL_PH_SCALE = 3;

    private final BrCalcRunRepository brCalcRunRepository;
    private final OperationalRecordService operationalRecordService;
    private final AmmoniaCalculationService ammoniaCalculationService;
    private final No2CalculationService no2CalculationService;
    private final ObjectMapper objectMapper;

    public BrCalcRunService(
            BrCalcRunRepository brCalcRunRepository,
            OperationalRecordService operationalRecordService,
            AmmoniaCalculationService ammoniaCalculationService,
            No2CalculationService no2CalculationService,
            ObjectMapper objectMapper
    ) {
        this.brCalcRunRepository = brCalcRunRepository;
        this.operationalRecordService = operationalRecordService;
        this.ammoniaCalculationService = ammoniaCalculationService;
        this.no2CalculationService = no2CalculationService;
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
        return brCalcRunRepository.save(run);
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

    private List<BrCalcModuleCode> resolveRequestedModules(List<BrCalcModuleCode> requestedModules) {
        if (requestedModules == null || requestedModules.isEmpty()) {
            return List.of(BrCalcModuleCode.AMMONIA);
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
        if (moduleCode == BrCalcModuleCode.AMMONIA) {
            AmmoniaCalculationResult result = ammoniaCalculationService.calculate(ownerId, operationalRecordId, climateCondition, soilPh);
            return new BrCalcModuleResult(
                    moduleCode,
                    moduleCode.getDisplayName(),
                    BrCalcModuleStatus.COMPLETED,
                    buildAmmoniaNote(result),
                    serialize(result)
            );
        }
        if (moduleCode == BrCalcModuleCode.NO2) {
            No2CalculationResult result = no2CalculationService.calculate(ownerId, operationalRecordId, climateCondition, soilPh);
            return new BrCalcModuleResult(
                    moduleCode,
                    moduleCode.getDisplayName(),
                    BrCalcModuleStatus.COMPLETED,
                    "Calculated from applied nitrogen minus NH3 losses and workbook NOx factor",
                    serialize(result)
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

    private String buildAmmoniaNote(AmmoniaCalculationResult result) {
        return result.summary().supportedItems() + " supported items, "
                + result.summary().unsupportedItems() + " unsupported items";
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
