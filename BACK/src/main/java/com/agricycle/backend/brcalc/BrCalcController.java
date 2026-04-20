package com.agricycle.backend.brcalc;

import com.agricycle.backend.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/br-calc")
public class BrCalcController {

    private final AmmoniaCalculationService ammoniaCalculationService;

    public BrCalcController(AmmoniaCalculationService ammoniaCalculationService) {
        this.ammoniaCalculationService = ammoniaCalculationService;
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

    public record CalculateAmmoniaRequest(
            @NotNull ClimateCondition climateCondition,
            @NotNull @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal soilPh
    ) {
    }
}
