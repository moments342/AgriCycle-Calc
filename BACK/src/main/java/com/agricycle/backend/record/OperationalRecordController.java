package com.agricycle.backend.record;

import com.agricycle.backend.auth.AuthenticatedUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/operational-records")
@Tag(name = "Operational Records")
public class OperationalRecordController {

    private final OperationalRecordService operationalRecordService;

    public OperationalRecordController(OperationalRecordService operationalRecordService) {
        this.operationalRecordService = operationalRecordService;
    }

    @GetMapping
    public List<OperationalRecordResponse> findAll(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) UUID plotId,
            @RequestParam(required = false) UUID cropPeriodId
    ) {
        return operationalRecordService.findAll(authenticatedUser.id(), plotId, cropPeriodId).stream()
                .map(OperationalRecordResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public OperationalRecordResponse getById(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id
    ) {
        return OperationalRecordResponse.from(operationalRecordService.getByIdOwnedBy(authenticatedUser.id(), id));
    }

    @PostMapping
    public OperationalRecordResponse create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateOperationalRecordRequest request
    ) {
        List<OperationalRecordService.CreateOperationalRecordItemInput> items = request.items().stream()
                .map(OperationalRecordController::toInput)
                .toList();

        OperationalRecord record = operationalRecordService.create(
                authenticatedUser.id(),
                request.plotId(),
                request.cropPeriodId(),
                request.applicationDate(),
                request.notes(),
                items
        );

        return OperationalRecordResponse.from(record);
    }

    @PutMapping("/{id}")
    public OperationalRecordResponse update(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id,
            @Valid @RequestBody CreateOperationalRecordRequest request
    ) {
        List<OperationalRecordService.CreateOperationalRecordItemInput> items = request.items().stream()
                .map(OperationalRecordController::toInput)
                .toList();

        OperationalRecord record = operationalRecordService.update(
                authenticatedUser.id(),
                id,
                request.plotId(),
                request.cropPeriodId(),
                request.applicationDate(),
                request.notes(),
                items
        );

        return OperationalRecordResponse.from(record);
    }

    private static OperationalRecordService.CreateOperationalRecordItemInput toInput(CreateOperationalRecordItemRequest item) {
        return new OperationalRecordService.CreateOperationalRecordItemInput(
                item.category(),
                item.itemName(),
                item.catalogCode(),
                item.quantity(),
                item.unit(),
                item.densityKgPerM3(),
                item.benefitTimeYears(),
                item.activeIngredientName(),
                item.activeIngredientConcentration(),
                item.compositionNPercent(),
                item.compositionP2o5Percent(),
                item.compositionK2oPercent(),
                item.reliabilityScore(),
                item.completenessScore(),
                item.temporalDifferenceScore(),
                item.geographicalDifferenceScore(),
                item.technologicalDifferenceScore(),
                item.notes()
        );
    }

    public record CreateOperationalRecordRequest(
            @NotNull UUID plotId,
            @NotNull UUID cropPeriodId,
            @NotNull LocalDate applicationDate,
            String notes,
            @NotEmpty List<@Valid CreateOperationalRecordItemRequest> items
    ) {
    }

    public record CreateOperationalRecordItemRequest(
            @NotNull OperationalItemCategory category,
            String itemName,
            String catalogCode,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
            @NotBlank String unit,
            BigDecimal densityKgPerM3,
            BigDecimal benefitTimeYears,
            String activeIngredientName,
            BigDecimal activeIngredientConcentration,
            BigDecimal compositionNPercent,
            BigDecimal compositionP2o5Percent,
            BigDecimal compositionK2oPercent,
            Integer reliabilityScore,
            Integer completenessScore,
            Integer temporalDifferenceScore,
            Integer geographicalDifferenceScore,
            Integer technologicalDifferenceScore,
            String notes
    ) {
    }

    public record OperationalRecordResponse(
            UUID id,
            UUID plotId,
            UUID cropPeriodId,
            LocalDate applicationDate,
            String notes,
            List<OperationalRecordItemResponse> items
    ) {
        static OperationalRecordResponse from(OperationalRecord record) {
            return new OperationalRecordResponse(
                    record.getId(),
                    record.getPlot().getId(),
                    record.getCropPeriod().getId(),
                    record.getApplicationDate(),
                    record.getNotes(),
                    record.getItems().stream().map(OperationalRecordItemResponse::from).toList()
            );
        }
    }

    public record OperationalRecordItemResponse(
            UUID id,
            OperationalItemCategory category,
            String itemName,
            String catalogCode,
            BigDecimal quantity,
            String unit,
            BigDecimal densityKgPerM3,
            BigDecimal benefitTimeYears,
            String activeIngredientName,
            BigDecimal activeIngredientConcentration,
            BigDecimal compositionNPercent,
            BigDecimal compositionP2o5Percent,
            BigDecimal compositionK2oPercent,
            Integer reliabilityScore,
            Integer completenessScore,
            Integer temporalDifferenceScore,
            Integer geographicalDifferenceScore,
            Integer technologicalDifferenceScore,
            String notes
    ) {
        static OperationalRecordItemResponse from(OperationalRecordItem item) {
            return new OperationalRecordItemResponse(
                    item.getId(),
                    item.getCategory(),
                    item.getItemName(),
                    item.getCatalogCode(),
                    item.getQuantity(),
                    item.getUnit(),
                    item.getDensityKgPerM3(),
                    item.getBenefitTimeYears(),
                    item.getActiveIngredientName(),
                    item.getActiveIngredientConcentration(),
                    item.getCompositionNPercent(),
                    item.getCompositionP2o5Percent(),
                    item.getCompositionK2oPercent(),
                    item.getReliabilityScore(),
                    item.getCompletenessScore(),
                    item.getTemporalDifferenceScore(),
                    item.getGeographicalDifferenceScore(),
                    item.getTechnologicalDifferenceScore(),
                    item.getNotes()
            );
        }
    }
}
