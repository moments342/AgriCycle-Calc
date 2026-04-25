package com.agricycle.backend.brcalc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.UUID;

@Configuration
public class BrCalcWorkbookModuleConfiguration {

    @Bean
    BrCalcModuleExecutor farmyardManureModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.FARMYARD_MANURE, formulaService);
    }

    @Bean
    BrCalcModuleExecutor vinasseModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.VINASSE, formulaService);
    }

    @Bean
    BrCalcModuleExecutor nitrateLeachingModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.NITRATE_LEACHING, formulaService);
    }

    @Bean
    BrCalcModuleExecutor n2oModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.N2O, formulaService);
    }

    @Bean
    BrCalcModuleExecutor phosphorusModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.PHOSPHORUS, formulaService);
    }

    @Bean
    BrCalcModuleExecutor fossilCo2ModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.FOSSIL_CO2, formulaService);
    }

    @Bean
    BrCalcModuleExecutor biomassBurningModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.BIOMASS_BURNING, formulaService);
    }

    @Bean
    BrCalcModuleExecutor carbonUptakeModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.CARBON_UPTAKE, formulaService);
    }

    @Bean
    BrCalcModuleExecutor heavyMetalsModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.HEAVY_METALS, formulaService);
    }

    @Bean
    BrCalcModuleExecutor pestLciModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.PEST_LCI, formulaService);
    }

    @Bean
    BrCalcModuleExecutor lucModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.LUC, formulaService);
    }

    @Bean
    BrCalcModuleExecutor solidWastesModuleExecutor(BrCalcWorkbookFormulaService formulaService) {
        return executor(BrCalcModuleCode.SOLID_WASTES, formulaService);
    }

    private BrCalcModuleExecutor executor(BrCalcModuleCode moduleCode, BrCalcWorkbookFormulaService formulaService) {
        return new BrCalcModuleExecutor() {
            @Override
            public BrCalcModuleCode moduleCode() {
                return moduleCode;
            }

            @Override
            public BrCalcModuleExecution execute(UUID ownerId, UUID operationalRecordId, ClimateCondition climateCondition, BigDecimal soilPh) {
                return formulaService.execute(ownerId, operationalRecordId, moduleCode);
            }
        };
    }
}
