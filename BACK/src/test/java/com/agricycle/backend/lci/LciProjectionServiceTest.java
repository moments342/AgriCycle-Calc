package com.agricycle.backend.lci;

import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.brcalc.BrCalcModuleResult;
import com.agricycle.backend.brcalc.BrCalcModuleStatus;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunService;
import com.agricycle.backend.brcalc.BrCalcRunStatus;
import com.agricycle.backend.brcalc.ClimateCondition;
import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotStatus;
import com.agricycle.backend.record.OperationalItemCategory;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.user.AppUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LciProjectionServiceTest {

    @Mock
    private BrCalcRunService brCalcRunService;

    @Mock
    private BrCompiledInputService brCompiledInputService;

    @Test
    void getByRunShouldProjectTechnosphereAndCompletedBiosphereModules() {
        ObjectMapper objectMapper = new ObjectMapper();
        LciProjectionService service = new LciProjectionService(
                brCalcRunService,
                brCompiledInputService,
                new LciProjectionCatalog(objectMapper),
                objectMapper
        );
        UUID ownerId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();
        UUID sourceRecordId = UUID.randomUUID();
        UUID fertilizerItemId = UUID.randomUUID();
        UUID operationItemId = UUID.randomUUID();

        OperationalRecord operationalRecord = buildOperationalRecord();
        BrCalcRun run = new BrCalcRun(
                operationalRecord,
                ClimateCondition.WARM,
                new BigDecimal("6.500"),
                "NORMAL",
                BrCalcRunStatus.PARTIAL
        );
        run.addModuleResult(new BrCalcModuleResult(
                BrCalcModuleCode.AMMONIA,
                "Emissions of Ammonia to the Air",
                BrCalcModuleStatus.COMPLETED,
                "ammonia done",
                "{\"summary\":{\"totalEmissionsKgNh3\":1.250000}}"
        ));
        run.addModuleResult(new BrCalcModuleResult(
                BrCalcModuleCode.NO2,
                "Emissions of NO2 to the Air",
                BrCalcModuleStatus.COMPLETED,
                "no2 done",
                "{\"summary\":{\"emissionsKgNo2\":0.375000}}"
        ));
        run.addModuleResult(new BrCalcModuleResult(
                BrCalcModuleCode.N2O,
                "Emissions of N2O to the air",
                BrCalcModuleStatus.PENDING,
                "pending",
                null
        ));

        BrCompiledInput compiledInput = new BrCompiledInput(
                sourceRecordId,
                UUID.randomUUID(),
                "Plot A",
                new BigDecimal("10.000000"),
                UUID.randomUUID(),
                "Soy",
                LocalDate.of(2026, 2, 10),
                List.of(
                        new BrCompiledInput.BrCompiledItem(
                                fertilizerItemId,
                                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                                "corrective-and-fertilizer.ammonium-nitrate-an",
                                "Ammonium nitrate (AN)",
                                "ammonium-nitrate-an",
                                "Ammonium nitrate (AN)",
                                "CORRECTIVE_AND_FERTILIZER",
                                "Corrective and Fertilizers, kg",
                                new BigDecimal("100.000000"),
                                "kg",
                                new BigDecimal("100.000000"),
                                "kg",
                                new BigDecimal("10.000000"),
                                "kg/ha",
                                new BigDecimal("100.000000"),
                                null,
                                null,
                                new BigDecimal("33.000000"),
                                null,
                                null,
                                1,
                                2,
                                3,
                                4,
                                5,
                                null
                        ),
                        new BrCompiledInput.BrCompiledItem(
                                operationItemId,
                                OperationalItemCategory.AGRICULTURAL_OPERATION,
                                "agricultural-operation.fertilizing-by-broadcaster",
                                "Fertilizing, by broadcaster, ha",
                                "fertilizing-by-broadcaster-ha",
                                "Fertilizing, by broadcaster, ha",
                                "OPERATION",
                                "Agricultural Operations",
                                new BigDecimal("5.000000"),
                                "ha",
                                new BigDecimal("5.000000"),
                                "ha",
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                2,
                                2,
                                2,
                                2,
                                2,
                                null
                        )
                ),
                List.of(),
                new BrCompiledInput.Summary(
                        2,
                        2,
                        0,
                        new BigDecimal("100.000000"),
                        BigDecimal.ZERO.setScale(6),
                        BigDecimal.ZERO.setScale(6),
                        new BigDecimal("33.000000"),
                        BigDecimal.ZERO.setScale(6),
                        BigDecimal.ZERO.setScale(6)
                )
        );

        when(brCalcRunService.getByIdOwnedBy(ownerId, runId)).thenReturn(run);
        when(brCompiledInputService.getByOperationalRecord(ownerId, operationalRecord.getId())).thenReturn(compiledInput);

        LciFlowResult result = service.getByRun(ownerId, runId);

        assertThat(result.contractVersion()).isEqualTo("2026-04-23");
        assertThat(result.summary().totalSourceItems()).isEqualTo(2);
        assertThat(result.summary().completedModules()).isEqualTo(2);
        assertThat(result.summary().pendingModules()).isEqualTo(1);
        assertThat(result.summary().projectedBiosphereFlows()).isEqualTo(2);

        LciFlowResult.TechnosphereCategoryResult fertilizerCategory = result.technosphereCategories().stream()
                .filter(category -> category.code().equals(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER.name()))
                .findFirst()
                .orElseThrow();
        assertThat(fertilizerCategory.projectionStatus()).isEqualTo(LciProjectionStatus.PROJECTED);
        assertThat(fertilizerCategory.workbookName()).isEqualTo("ICV AgriCycle - BR-LCI - Input datas.xlsx");
        assertThat(fertilizerCategory.flows()).singleElement().satisfies(flow -> {
            assertThat(flow.flowName()).isEqualTo("Ammonium nitrate (AN)");
            assertThat(flow.quantityPerHectare()).isEqualByComparingTo("10.000000");
            assertThat(flow.unit()).isEqualTo("kg");
            assertThat(flow.sourceWorkbook()).isEqualTo("ICV AgriCycle - BR-LCI - Input datas.xlsx");
            assertThat(flow.pedigree().reliability()).isEqualTo(1);
            assertThat(flow.sourceItemIds()).containsExactly(fertilizerItemId);
        });

        LciFlowResult.TechnosphereCategoryResult operationCategory = result.technosphereCategories().stream()
                .filter(category -> category.code().equals(OperationalItemCategory.AGRICULTURAL_OPERATION.name()))
                .findFirst()
                .orElseThrow();
        assertThat(operationCategory.flows()).singleElement().satisfies(flow -> {
            assertThat(flow.flowName()).isEqualTo("Fertilizing, by broadcaster, ha");
            assertThat(flow.quantityPerHectare()).isEqualByComparingTo("0.500000");
            assertThat(flow.unit()).isEqualTo("ha");
        });

        assertThat(result.biosphereModules()).hasSize(14);
        assertThat(result.biosphereModules()).allSatisfy(module -> {
            assertThat(module.workbookName()).isEqualTo("ICV AgriCycle - BR-Calc.xlsx");
        });
        assertThat(result.biosphereModules()).anySatisfy(module -> {
            assertThat(module.moduleCode()).isEqualTo(BrCalcModuleCode.AMMONIA);
            assertThat(module.projectionStatus()).isEqualTo(LciProjectionStatus.PROJECTED);
            assertThat(module.workbookSheetName()).isEqualTo("Emissions of Ammonia to the Air");
            assertThat(module.flows()).singleElement().satisfies(flow -> {
                assertThat(flow.flowName()).isEqualTo("Ammonia, air");
                assertThat(flow.quantityPerHectare()).isEqualByComparingTo("0.125000");
                assertThat(flow.unit()).isEqualTo("kg NH3");
            });
        });
        assertThat(result.biosphereModules()).anySatisfy(module -> {
            assertThat(module.moduleCode()).isEqualTo(BrCalcModuleCode.NO2);
            assertThat(module.projectionStatus()).isEqualTo(LciProjectionStatus.PROJECTED);
            assertThat(module.flows()).singleElement().satisfies(flow -> {
                assertThat(flow.flowName()).isEqualTo("Nitrogen dioxide, air");
                assertThat(flow.quantityPerHectare()).isEqualByComparingTo("0.037500");
                assertThat(flow.unit()).isEqualTo("kg NO2");
            });
        });
        assertThat(result.biosphereModules().stream()
                .filter(module -> module.moduleCode() == BrCalcModuleCode.N2O)
                .findFirst()
                .orElseThrow()).satisfies(module -> {
            assertThat(module.projectionStatus()).isEqualTo(LciProjectionStatus.PLACEHOLDER);
            assertThat(module.flows()).isEmpty();
        });
        assertThat(result.biosphereModules()).anySatisfy(module -> {
            assertThat(module.moduleCode()).isEqualTo(BrCalcModuleCode.HEAVY_METALS);
            assertThat(module.workbookSheetName()).isEqualTo("Emissions of Heavy Metals to Ag");
        });
    }

    private OperationalRecord buildOperationalRecord() {
        AppUser owner = new AppUser("Ana", "ana@example.com", "{bcrypt}secret");
        Farm farm = new Farm(owner, "Farm 1", "MT", new BigDecimal("100"), new BigDecimal("80"));
        Plot plot = new Plot(farm, "Plot A", new BigDecimal("10"), PlotStatus.ACTIVE);
        CropPeriod cropPeriod = new CropPeriod(plot, "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);
        return new OperationalRecord(plot, cropPeriod, LocalDate.of(2026, 2, 10), "compiled input");
    }
}
