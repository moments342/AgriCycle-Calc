package com.agricycle.backend.plot;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/plots")
@Tag(name = "Plots")
public class PlotController {

    private final PlotService plotService;

    public PlotController(PlotService plotService) {
        this.plotService = plotService;
    }

    @GetMapping
    public List<PlotResponse> findAll(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) UUID farmId
    ) {
        return plotService.findAll(authenticatedUser.id(), farmId).stream().map(PlotResponse::from).toList();
    }

    @PostMapping
    public PlotResponse create(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody CreatePlotRequest request
    ) {
        Plot plot = plotService.create(
                authenticatedUser.id(),
                request.farmId(),
                request.name(),
                request.areaHectares(),
                request.status()
        );
        return PlotResponse.from(plot);
    }

    @PutMapping("/{id}")
    public PlotResponse update(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePlotRequest request
    ) {
        Plot plot = plotService.update(
                authenticatedUser.id(),
                id,
                request.name(),
                request.areaHectares(),
                request.status()
        );
        return PlotResponse.from(plot);
    }

    public record CreatePlotRequest(
            @NotNull UUID farmId,
            @NotBlank String name,
            @NotNull @DecimalMin(value = "0.01") BigDecimal areaHectares,
            @NotNull PlotStatus status
    ) {
    }

    public record UpdatePlotRequest(
            @NotBlank String name,
            @NotNull @DecimalMin(value = "0.01") BigDecimal areaHectares,
            @NotNull PlotStatus status
    ) {
    }

    public record PlotResponse(
            UUID id,
            UUID farmId,
            String name,
            BigDecimal areaHectares,
            PlotStatus status
    ) {
        static PlotResponse from(Plot plot) {
            return new PlotResponse(
                    plot.getId(),
                    plot.getFarm().getId(),
                    plot.getName(),
                    plot.getAreaHectares(),
                    plot.getStatus()
            );
        }
    }
}
