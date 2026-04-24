package com.agricycle.backend.brcalc;

import com.agricycle.backend.auth.AuthenticatedUser;
import com.agricycle.backend.lci.LciFlowResult;
import com.agricycle.backend.lci.LciProjectionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/br-calc")
@Tag(name = "BR Calc")
public class BrCalcController {

    private final AmmoniaCalculationService ammoniaCalculationService;
    private final No2CalculationService no2CalculationService;
    private final BrCalcRunService brCalcRunService;
    private final LciProjectionService lciProjectionService;
    private final ObjectMapper objectMapper;

    public BrCalcController(
            AmmoniaCalculationService ammoniaCalculationService,
            No2CalculationService no2CalculationService,
            BrCalcRunService brCalcRunService,
            LciProjectionService lciProjectionService,
            ObjectMapper objectMapper
    ) {
        this.ammoniaCalculationService = ammoniaCalculationService;
        this.no2CalculationService = no2CalculationService;
        this.brCalcRunService = brCalcRunService;
        this.lciProjectionService = lciProjectionService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/ammonia/{recordId}")
    public AmmoniaCalculationResult calculateAmmonia(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID recordId,
            @Valid @RequestBody CalculateAmmoniaRequest request
    ) {
        return ammoniaCalculationService.calculate(
                authenticatedUser.id(),
                recordId,
                request.climateCondition(),
                request.soilPh()
        );
    }

    @PostMapping("/no2/{recordId}")
    public No2CalculationResult calculateNo2(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID recordId,
            @Valid @RequestBody CalculateAmmoniaRequest request
    ) {
        return no2CalculationService.calculate(
                authenticatedUser.id(),
                recordId,
                request.climateCondition(),
                request.soilPh()
        );
    }

    @PostMapping("/runs")
    public BrCalcRunResponse createRun(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateBrCalcRunRequest request
    ) {
        return BrCalcRunResponse.from(brCalcRunService.createRun(
                authenticatedUser.id(),
                request.operationalRecordId(),
                request.climateCondition(),
                request.soilPh(),
                request.modules()
        ), objectMapper);
    }

    @GetMapping("/runs")
    public List<BrCalcRunResponse> findAllRuns(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) UUID operationalRecordId
    ) {
        return brCalcRunService.findAll(authenticatedUser.id(), operationalRecordId).stream()
                .map(run -> BrCalcRunResponse.from(run, objectMapper))
                .toList();
    }

    @GetMapping("/runs/{id}")
    public BrCalcRunResponse getRunById(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        return BrCalcRunResponse.from(brCalcRunService.getByIdOwnedBy(authenticatedUser.id(), id), objectMapper);
    }

    @GetMapping("/runs/{id}/modules")
    public List<BrCalcModuleResultResponse> getRunModules(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        return brCalcRunService.getByIdOwnedBy(authenticatedUser.id(), id).getModuleResults().stream()
                .sorted(Comparator.comparing(BrCalcModuleResult::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(moduleResult -> BrCalcModuleResultResponse.from(moduleResult, objectMapper))
                .toList();
    }

    @GetMapping("/runs/{id}/lci")
    public LciFlowResult getRunLci(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        return lciProjectionService.getByRun(authenticatedUser.id(), id);
    }

    public record CalculateAmmoniaRequest(
            @NotNull ClimateCondition climateCondition,
            @NotNull @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal soilPh
    ) {
    }

    public record CreateBrCalcRunRequest(
            @NotNull UUID operationalRecordId,
            @NotNull ClimateCondition climateCondition,
            @NotNull @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal soilPh,
            List<BrCalcModuleCode> modules
    ) {
    }

    public record BrCalcRunResponse(
            UUID id,
            UUID operationalRecordId,
            UUID plotId,
            UUID cropPeriodId,
            ClimateCondition climateCondition,
            BigDecimal soilPh,
            String phClass,
            BrCalcRunStatus status,
            int totalModules,
            int completedModules,
            int pendingModules,
            int failedModules,
            java.time.OffsetDateTime createdAt,
            List<BrCalcModuleResultResponse> modules
    ) {
        static BrCalcRunResponse from(BrCalcRun run, ObjectMapper objectMapper) {
            List<BrCalcModuleResultResponse> modules = run.getModuleResults().stream()
                    .sorted(Comparator.comparing(BrCalcModuleResult::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(moduleResult -> BrCalcModuleResultResponse.from(moduleResult, objectMapper))
                    .toList();
            return new BrCalcRunResponse(
                    run.getId(),
                    run.getOperationalRecord().getId(),
                    run.getOperationalRecord().getPlot().getId(),
                    run.getOperationalRecord().getCropPeriod().getId(),
                    run.getClimateCondition(),
                    run.getSoilPh(),
                    run.getPhClass(),
                    run.getStatus(),
                    modules.size(),
                    (int) modules.stream().filter(module -> module.status() == BrCalcModuleStatus.COMPLETED).count(),
                    (int) modules.stream().filter(module -> module.status() == BrCalcModuleStatus.PENDING).count(),
                    (int) modules.stream().filter(module -> module.status() == BrCalcModuleStatus.FAILED).count(),
                    run.getCreatedAt(),
                    modules
            );
        }
    }

    public record BrCalcModuleResultResponse(
            UUID id,
            BrCalcModuleCode moduleCode,
            String moduleDisplayName,
            BrCalcModuleStatus status,
            String note,
            JsonNode resultPayload,
            java.time.OffsetDateTime createdAt
    ) {
        static BrCalcModuleResultResponse from(BrCalcModuleResult moduleResult, ObjectMapper objectMapper) {
            return new BrCalcModuleResultResponse(
                    moduleResult.getId(),
                    moduleResult.getModuleCode(),
                    moduleResult.getModuleDisplayName(),
                    moduleResult.getStatus(),
                    moduleResult.getNote(),
                    toJsonNode(moduleResult.getResultPayloadJson(), objectMapper),
                    moduleResult.getCreatedAt()
            );
        }

        private static JsonNode toJsonNode(String payload, ObjectMapper objectMapper) {
            if (payload == null || payload.isBlank()) {
                return null;
            }
            try {
                return objectMapper.readTree(payload);
            } catch (Exception exception) {
                throw new IllegalStateException("Failed to deserialize BR calc module payload", exception);
            }
        }
    }
}
