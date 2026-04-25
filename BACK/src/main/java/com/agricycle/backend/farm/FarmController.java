package com.agricycle.backend.farm;

import com.agricycle.backend.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/farms")
@Tag(name = "Farms")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @GetMapping
    public List<FarmResponse> findAll(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return farmService.findAll(authenticatedUser.id()).stream().map(FarmResponse::from).toList();
    }

    @PostMapping
    public FarmResponse create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreateFarmRequest request
    ) {
        Farm farm = farmService.create(
                authenticatedUser.id(),
                request.name(),
                request.location(),
                request.totalAreaHectares(),
                request.productiveAreaHectares()
        );
        return FarmResponse.from(farm);
    }

    @PutMapping("/{id}")
    public FarmResponse update(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id,
            @Valid @RequestBody CreateFarmRequest request
    ) {
        Farm farm = farmService.update(
                authenticatedUser.id(),
                id,
                request.name(),
                request.location(),
                request.totalAreaHectares(),
                request.productiveAreaHectares()
        );
        return FarmResponse.from(farm);
    }

    public record CreateFarmRequest(
            @NotBlank String name,
            String location,
            @NotNull @DecimalMin(value = "0.01") BigDecimal totalAreaHectares,
            @NotNull @DecimalMin(value = "0.00") BigDecimal productiveAreaHectares
    ) {
    }

    public record FarmResponse(
            UUID id,
            UUID ownerId,
            String name,
            String location,
            BigDecimal totalAreaHectares,
            BigDecimal productiveAreaHectares
    ) {
        static FarmResponse from(Farm farm) {
            return new FarmResponse(
                    farm.getId(),
                    farm.getOwner().getId(),
                    farm.getName(),
                    farm.getLocation(),
                    farm.getTotalAreaHectares(),
                    farm.getProductiveAreaHectares()
            );
        }
    }
}
