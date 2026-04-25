package com.agricycle.backend.brinputvalue;

import com.agricycle.backend.auth.AuthenticatedUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/br-input-values")
@Tag(name = "BR Input Values")
public class BrInputValueController {

    private final BrInputValueService service;

    public BrInputValueController(BrInputValueService service) {
        this.service = service;
    }

    @GetMapping
    public List<BrInputValueResponse> findValues(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam UUID farmId,
            @RequestParam UUID plotId,
            @RequestParam UUID cropPeriodId
    ) {
        return service.findValues(authenticatedUser.id(), farmId, plotId, cropPeriodId).stream()
                .map(BrInputValueResponse::from)
                .toList();
    }

    @PutMapping
    public List<BrInputValueResponse> upsertValues(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody UpsertBrInputValuesRequest request
    ) {
        return service.upsertValues(
                        authenticatedUser.id(),
                        request.farmId(),
                        request.plotId(),
                        request.cropPeriodId(),
                        request.values().stream()
                                .map(value -> new BrInputValueService.UpsertInput(value.fieldKey(), value.value(), value.unit(), value.comment()))
                                .toList()
                ).stream()
                .map(BrInputValueResponse::from)
                .toList();
    }

    public record UpsertBrInputValuesRequest(
            @NotNull UUID farmId,
            @NotNull UUID plotId,
            @NotNull UUID cropPeriodId,
            @NotEmpty List<UpsertBrInputValue> values
    ) {
    }

    public record UpsertBrInputValue(
            @NotNull String fieldKey,
            String value,
            String unit,
            String comment
    ) {
    }

    public record BrInputValueResponse(
            UUID id,
            UUID farmId,
            UUID plotId,
            UUID cropPeriodId,
            String fieldKey,
            String value,
            String unit,
            String comment
    ) {
        static BrInputValueResponse from(BrInputValue value) {
            return new BrInputValueResponse(
                    value.getId(),
                    value.getFarm().getId(),
                    value.getPlot().getId(),
                    value.getCropPeriod().getId(),
                    value.getFieldKey(),
                    value.getValue(),
                    value.getUnit(),
                    value.getComment()
            );
        }
    }
}
