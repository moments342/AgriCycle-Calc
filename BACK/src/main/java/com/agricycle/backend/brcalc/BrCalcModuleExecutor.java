package com.agricycle.backend.brcalc;

import java.math.BigDecimal;
import java.util.UUID;

public interface BrCalcModuleExecutor {

    BrCalcModuleCode moduleCode();

    BrCalcModuleExecution execute(
            UUID ownerId,
            UUID operationalRecordId,
            ClimateCondition climateCondition,
            BigDecimal soilPh
    );
}
