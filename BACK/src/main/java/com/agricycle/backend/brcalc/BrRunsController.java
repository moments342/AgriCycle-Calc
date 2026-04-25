package com.agricycle.backend.brcalc;

import com.agricycle.backend.auth.AuthenticatedUser;
import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.dashboard.CalculatedFlow;
import com.agricycle.backend.dashboard.CalculatedFlowRepository;
import com.agricycle.backend.dashboard.CalculatedFlowType;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/br-runs")
@Tag(name = "BR Runs")
public class BrRunsController {

    private final BrCalcRunService brCalcRunService;
    private final BrCalcAuditService auditService;
    private final OperationalRecordService operationalRecordService;
    private final CalculatedFlowRepository calculatedFlowRepository;
    private final ObjectMapper objectMapper;

    public BrRunsController(
            BrCalcRunService brCalcRunService,
            BrCalcAuditService auditService,
            OperationalRecordService operationalRecordService,
            CalculatedFlowRepository calculatedFlowRepository,
            ObjectMapper objectMapper
    ) {
        this.brCalcRunService = brCalcRunService;
        this.auditService = auditService;
        this.operationalRecordService = operationalRecordService;
        this.calculatedFlowRepository = calculatedFlowRepository;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public BrCalcController.BrCalcRunResponse createRun(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateBrRunRequest request
    ) {
        OperationalRecord record = resolveOperationalRecord(authenticatedUser.id(), request);
        BrCalcRun run = brCalcRunService.createRun(
                authenticatedUser.id(),
                record.getId(),
                request.climateCondition(),
                request.soilPh(),
                request.modules()
        );
        return BrCalcController.BrCalcRunResponse.from(run, objectMapper);
    }

    @GetMapping("/{id}")
    public BrCalcController.BrCalcRunResponse getRun(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        return BrCalcController.BrCalcRunResponse.from(brCalcRunService.getByIdOwnedBy(authenticatedUser.id(), id), objectMapper);
    }

    @GetMapping("/{id}/inputs")
    public BrRunInputSnapshotResponse getInputs(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        brCalcRunService.getByIdOwnedBy(authenticatedUser.id(), id);
        BrCalcInputSnapshot snapshot = auditService.getSnapshot(id);
        try {
            return new BrRunInputSnapshotResponse(snapshot.getSourceVersion(), objectMapper.readTree(snapshot.getSnapshotJson()));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to read BR run input snapshot", exception);
        }
    }

    @GetMapping("/{id}/intermediates")
    public List<BrRunIntermediateResponse> getIntermediates(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        brCalcRunService.getByIdOwnedBy(authenticatedUser.id(), id);
        return auditService.getIntermediates(id).stream()
                .map(BrRunIntermediateResponse::from)
                .toList();
    }

    @GetMapping("/{id}/flows")
    public List<BrRunFlowResponse> getFlows(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        brCalcRunService.getByIdOwnedBy(authenticatedUser.id(), id);
        return calculatedFlowRepository.findByBrCalcRunIdOrderByFlowTypeAscModuleCodeAscFlowNameAsc(id).stream()
                .map(BrRunFlowResponse::from)
                .toList();
    }

    private OperationalRecord resolveOperationalRecord(UUID ownerId, CreateBrRunRequest request) {
        if (request.periodEnd() != null && request.periodEnd().isBefore(request.periodStart())) {
            throw new BadRequestException("periodEnd must be after or equal to periodStart");
        }
        return operationalRecordService.findAll(ownerId, request.plotId(), request.cropPeriodId()).stream()
                .filter(record -> record.getPlot().getFarm().getId().equals(request.farmId()))
                .filter(record -> !record.getApplicationDate().isBefore(request.periodStart()))
                .filter(record -> request.periodEnd() == null || !record.getApplicationDate().isAfter(request.periodEnd()))
                .max(Comparator.comparing(OperationalRecord::getApplicationDate))
                .orElseThrow(() -> new NotFoundException("No operational record found for the informed BR run period"));
    }

    public record CreateBrRunRequest(
            @NotNull UUID farmId,
            @NotNull UUID plotId,
            @NotNull UUID cropPeriodId,
            @NotNull LocalDate periodStart,
            LocalDate periodEnd,
            @NotNull ClimateCondition climateCondition,
            @NotNull @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal soilPh,
            List<BrCalcModuleCode> modules
    ) {
    }

    public record BrRunInputSnapshotResponse(String sourceVersion, JsonNode snapshot) {
    }

    public record BrRunIntermediateResponse(
            BrCalcModuleCode moduleCode,
            String sourceSheet,
            String sourceCell,
            String label,
            String unit,
            BigDecimal value,
            String sourceFormula
    ) {
        static BrRunIntermediateResponse from(BrCalcIntermediate intermediate) {
            return new BrRunIntermediateResponse(
                    intermediate.getModuleCode(),
                    intermediate.getSourceSheet(),
                    intermediate.getSourceCell(),
                    intermediate.getLabel(),
                    intermediate.getUnit(),
                    intermediate.getValue(),
                    intermediate.getSourceFormula()
            );
        }
    }

    public record BrRunFlowResponse(
            UUID id,
            CalculatedFlowType flowType,
            String moduleCode,
            String categoryCode,
            String lciCategory,
            String compartment,
            String flowName,
            BigDecimal quantity,
            String unit,
            BigDecimal quantityPerHectare,
            BigDecimal quantityPerKg,
            String sourceSheet,
            String sourceCell
    ) {
        static BrRunFlowResponse from(CalculatedFlow flow) {
            return new BrRunFlowResponse(
                    flow.getId(),
                    flow.getFlowType(),
                    flow.getModuleCode(),
                    flow.getCategoryCode(),
                    flow.getLciCategory(),
                    flow.getCompartment(),
                    flow.getFlowName(),
                    flow.getQuantity(),
                    flow.getUnit(),
                    flow.getQuantityPerHectare(),
                    flow.getQuantityPerKg(),
                    flow.getSourceSheet(),
                    flow.getSourceCell()
            );
        }
    }
}
