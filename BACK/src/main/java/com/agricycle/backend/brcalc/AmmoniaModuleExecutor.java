package com.agricycle.backend.brcalc;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class AmmoniaModuleExecutor implements BrCalcModuleExecutor {

    private final AmmoniaCalculationService ammoniaCalculationService;

    public AmmoniaModuleExecutor(AmmoniaCalculationService ammoniaCalculationService) {
        this.ammoniaCalculationService = ammoniaCalculationService;
    }

    @Override
    public BrCalcModuleCode moduleCode() {
        return BrCalcModuleCode.AMMONIA;
    }

    @Override
    public BrCalcModuleExecution execute(
            UUID ownerId,
            UUID operationalRecordId,
            ClimateCondition climateCondition,
            BigDecimal soilPh
    ) {
        AmmoniaCalculationResult result = ammoniaCalculationService.calculate(ownerId, operationalRecordId, climateCondition, soilPh);
        return new BrCalcModuleExecution(
                result.summary().supportedItems() + " supported items, "
                        + result.summary().unsupportedItems() + " unsupported items",
                result
        );
    }
}
