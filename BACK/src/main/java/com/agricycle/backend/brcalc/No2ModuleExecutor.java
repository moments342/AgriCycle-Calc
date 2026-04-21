package com.agricycle.backend.brcalc;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class No2ModuleExecutor implements BrCalcModuleExecutor {

    private final No2CalculationService no2CalculationService;

    public No2ModuleExecutor(No2CalculationService no2CalculationService) {
        this.no2CalculationService = no2CalculationService;
    }

    @Override
    public BrCalcModuleCode moduleCode() {
        return BrCalcModuleCode.NO2;
    }

    @Override
    public BrCalcModuleExecution execute(
            UUID ownerId,
            UUID operationalRecordId,
            ClimateCondition climateCondition,
            BigDecimal soilPh
    ) {
        No2CalculationResult result = no2CalculationService.calculate(ownerId, operationalRecordId, climateCondition, soilPh);
        return new BrCalcModuleExecution(
                "Calculated from applied nitrogen minus NH3 losses and workbook NOx factor",
                result
        );
    }
}
