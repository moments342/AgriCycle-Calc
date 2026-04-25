package com.agricycle.backend.crop;

import com.agricycle.backend.auth.AuthenticatedUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/crop-periods")
@Tag(name = "Crop Periods")
public class CropPeriodController {

    private final CropPeriodService cropPeriodService;

    public CropPeriodController(CropPeriodService cropPeriodService) {
        this.cropPeriodService = cropPeriodService;
    }

    @GetMapping
    public List<CropPeriodResponse> findAll(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) UUID plotId
    ) {
        return cropPeriodService.findAll(authenticatedUser.id(), plotId).stream().map(CropPeriodResponse::from).toList();
    }

    @PostMapping
    public CropPeriodResponse create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateCropPeriodRequest request
    ) {
        CropPeriod cropPeriod = cropPeriodService.create(
                authenticatedUser.id(),
                request.plotId(),
                request.cropName(),
                request.startDate(),
                request.endDate(),
                request.notes()
        );
        return CropPeriodResponse.from(cropPeriod);
    }

    @PutMapping("/{id}")
    public CropPeriodResponse update(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCropPeriodRequest request
    ) {
        CropPeriod cropPeriod = cropPeriodService.update(
                authenticatedUser.id(),
                id,
                request.cropName(),
                request.startDate(),
                request.endDate(),
                request.notes()
        );
        return CropPeriodResponse.from(cropPeriod);
    }

    public record CreateCropPeriodRequest(
            @NotNull UUID plotId,
            @NotBlank String cropName,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            String notes
    ) {
    }

    public record UpdateCropPeriodRequest(
            @NotBlank String cropName,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            String notes
    ) {
    }

    public record CropPeriodResponse(
            UUID id,
            UUID plotId,
            String cropName,
            LocalDate startDate,
            LocalDate endDate,
            String notes
    ) {
        static CropPeriodResponse from(CropPeriod cropPeriod) {
            return new CropPeriodResponse(
                    cropPeriod.getId(),
                    cropPeriod.getPlot().getId(),
                    cropPeriod.getCropName(),
                    cropPeriod.getStartDate(),
                    cropPeriod.getEndDate(),
                    cropPeriod.getNotes()
            );
        }
    }
}
