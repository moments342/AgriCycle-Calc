package com.agricycle.backend.lci;

import com.agricycle.backend.auth.AuthenticatedUser;
import com.agricycle.backend.brcalc.AmmoniaCalculationService;
import com.agricycle.backend.brcalc.AmmoniaModuleExecutor;
import com.agricycle.backend.brcalc.BrCalcController;
import com.agricycle.backend.brcalc.BrCalcAuditService;
import com.agricycle.backend.brcalc.BrCalcModuleResult;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunRepository;
import com.agricycle.backend.brcalc.BrCalcRunService;
import com.agricycle.backend.brcalc.BrCalcRunStatus;
import com.agricycle.backend.brcalc.ClimateCondition;
import com.agricycle.backend.brcalc.No2CalculationService;
import com.agricycle.backend.brcalc.No2ModuleExecutor;
import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputCompiler;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.dashboard.CalculatedFlowProjectionService;
import com.agricycle.backend.dashboard.CalculatedFlowRepository;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import com.agricycle.backend.plot.PlotStatus;
import com.agricycle.backend.record.OperationalItemCategory;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordRepository;
import com.agricycle.backend.record.OperationalRecordService;
import com.agricycle.backend.user.AppUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LciProjectionPipelineTest {

    @Mock
    private OperationalRecordRepository operationalRecordRepository;

    @Mock
    private PlotService plotService;

    @Mock
    private CropPeriodService cropPeriodService;

    @Mock
    private BrCalcRunRepository brCalcRunRepository;

    @Mock
    private CalculatedFlowRepository calculatedFlowRepository;

    @Mock
    private CalculatedFlowProjectionService calculatedFlowProjectionService;

    @Mock
    private BrCalcAuditService brCalcAuditService;

    @Test
    void pipelineShouldProduceStableLciContractFromCatalogBackedRecord() {
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        UUID fertilizerItemId = UUID.randomUUID();
        UUID operationItemId = UUID.randomUUID();

        CatalogService catalogService = new CatalogService();
        ObjectMapper objectMapper = new ObjectMapper();

        AppUser owner = new AppUser("Ana", "ana@example.com", "{bcrypt}secret");
        ReflectionTestUtils.setField(owner, "id", ownerId);
        Farm farm = new Farm(owner, "Farm 1", "MT", new BigDecimal("100"), new BigDecimal("80"));
        ReflectionTestUtils.setField(farm, "id", UUID.randomUUID());
        Plot plot = new Plot(farm, "Plot A", new BigDecimal("10"), PlotStatus.ACTIVE);
        ReflectionTestUtils.setField(plot, "id", plotId);
        CropPeriod cropPeriod = new CropPeriod(plot, "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);
        ReflectionTestUtils.setField(cropPeriod, "id", cropPeriodId);

        String ureaCode = catalogService.fertilizers().stream()
                .filter(item -> item.displayName().equals("Urea"))
                .findFirst()
                .orElseThrow()
                .code();
        String broadcasterCode = catalogService.operations().stream()
                .filter(item -> item.displayName().equals("Fertilizing, by broadcaster, ha"))
                .findFirst()
                .orElseThrow()
                .code();

        OperationalRecordService operationalRecordService = new OperationalRecordService(
                operationalRecordRepository,
                plotService,
                cropPeriodService,
                catalogService,
                brCalcRunRepository,
                calculatedFlowRepository
        );
        BrCompiledInputService brCompiledInputService = new BrCompiledInputService(
                operationalRecordService,
                new BrCompiledInputCompiler(catalogService)
        );
        AmmoniaCalculationService ammoniaCalculationService = new AmmoniaCalculationService(brCompiledInputService);
        No2CalculationService no2CalculationService = new No2CalculationService(brCompiledInputService, ammoniaCalculationService);
        BrCalcRunService brCalcRunService = new BrCalcRunService(
                brCalcRunRepository,
                operationalRecordService,
                calculatedFlowProjectionService,
                brCalcAuditService,
                List.of(
                        new AmmoniaModuleExecutor(ammoniaCalculationService),
                        new No2ModuleExecutor(no2CalculationService)
                ),
                objectMapper
        );
        LciProjectionService lciProjectionService = new LciProjectionService(
                brCalcRunService,
                brCompiledInputService,
                new LciProjectionCatalog(objectMapper),
                objectMapper
        );
        BrCalcController brCalcController = new BrCalcController(
                ammoniaCalculationService,
                no2CalculationService,
                brCalcRunService,
                lciProjectionService,
                objectMapper
        );

        AtomicReference<OperationalRecord> savedRecordRef = new AtomicReference<>();
        AtomicReference<BrCalcRun> savedRunRef = new AtomicReference<>();

        when(plotService.getByIdOwnedBy(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId)).thenReturn(cropPeriod);
        when(operationalRecordRepository.save(any(OperationalRecord.class))).thenAnswer(invocation -> {
            OperationalRecord record = invocation.getArgument(0);
            ReflectionTestUtils.setField(record, "id", recordId);
            ReflectionTestUtils.setField(record.getItems().get(0), "id", fertilizerItemId);
            ReflectionTestUtils.setField(record.getItems().get(1), "id", operationItemId);
            savedRecordRef.set(record);
            return record;
        });
        when(operationalRecordRepository.findByIdAndPlotFarmOwnerId(recordId, ownerId))
                .thenAnswer(invocation -> Optional.ofNullable(savedRecordRef.get()));
        when(brCalcRunRepository.save(any(BrCalcRun.class))).thenAnswer(invocation -> {
            BrCalcRun run = invocation.getArgument(0);
            ReflectionTestUtils.setField(run, "id", runId);
            int index = 0;
            for (BrCalcModuleResult moduleResult : run.getModuleResults()) {
                ReflectionTestUtils.setField(moduleResult, "id", UUID.randomUUID());
                ReflectionTestUtils.setField(moduleResult, "createdAt", java.time.OffsetDateTime.now().plusSeconds(index++));
            }
            savedRunRef.set(run);
            return run;
        });
        when(brCalcRunRepository.findByIdAndOperationalRecordPlotFarmOwnerId(runId, ownerId))
                .thenAnswer(invocation -> Optional.ofNullable(savedRunRef.get()));

        OperationalRecord record = operationalRecordService.create(
                ownerId,
                plotId,
                cropPeriodId,
                LocalDate.of(2026, 2, 10),
                "canonical pipeline test",
                List.of(
                        new OperationalRecordService.CreateOperationalRecordItemInput(
                                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                                "Urea",
                                ureaCode,
                                new BigDecimal("50"),
                                "kg/ha",
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                1,
                                2,
                                3,
                                4,
                                5,
                                "fertilizer input"
                        ),
                        new OperationalRecordService.CreateOperationalRecordItemInput(
                                OperationalItemCategory.AGRICULTURAL_OPERATION,
                                "Fertilizing, by broadcaster, ha",
                                broadcasterCode,
                                new BigDecimal("5"),
                                "ha",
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
                                "operation input"
                        )
                )
        );

        BrCompiledInput compiledInput = brCompiledInputService.getByOperationalRecord(ownerId, recordId);
        BrCalcRun run = brCalcRunService.createRun(
                ownerId,
                recordId,
                ClimateCondition.WARM,
                new BigDecimal("6.5"),
                List.of(
                        com.agricycle.backend.brcalc.BrCalcModuleCode.AMMONIA,
                        com.agricycle.backend.brcalc.BrCalcModuleCode.NO2,
                        com.agricycle.backend.brcalc.BrCalcModuleCode.N2O
                )
        );
        LciFlowResult lci = brCalcController.getRunLci(new AuthenticatedUser(ownerId, owner.getEmail()), runId);

        assertThat(record.getItems()).hasSize(2);
        assertThat(compiledInput.items()).hasSize(2);
        assertThat(compiledInput.items()).anySatisfy(item -> {
            assertThat(item.catalogCode()).isEqualTo(ureaCode);
            assertThat(item.catalogDisplayName()).isEqualTo("Urea");
            assertThat(item.quantityPerHectare()).isEqualByComparingTo("50.000000");
            assertThat(item.nitrogenKg()).isEqualByComparingTo("230.000000");
        });
        assertThat(run.getStatus()).isEqualTo(BrCalcRunStatus.PARTIAL);
        assertThat(run.getModuleResults()).hasSize(3);

        assertThat(lci.contractVersion()).isEqualTo("2026-04-23");
        assertThat(lci.summary().totalSourceItems()).isEqualTo(2);
        assertThat(lci.summary().projectedTechnosphereFlows()).isEqualTo(2);
        assertThat(lci.summary().projectedBiosphereFlows()).isEqualTo(2);
        assertThat(lci.summary().completedModules()).isEqualTo(2);
        assertThat(lci.summary().pendingModules()).isEqualTo(1);

        LciFlowResult.TechnosphereCategoryResult fertilizerCategory = lci.technosphereCategories().stream()
                .filter(category -> category.code().equals(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER.name()))
                .findFirst()
                .orElseThrow();
        assertThat(fertilizerCategory.workbookName()).isEqualTo("ICV AgriCycle - BR-LCI - Input datas.xlsx");
        assertThat(fertilizerCategory.workbookSheetName()).isEqualTo("Corrective and Fertilizers, kg");
        assertThat(fertilizerCategory.projectionStatus()).isEqualTo(LciProjectionStatus.PROJECTED);
        assertThat(fertilizerCategory.flows()).singleElement().satisfies(flow -> {
            assertThat(flow.flowName()).isEqualTo("Urea");
            assertThat(flow.quantityPerHectare()).isEqualByComparingTo("50.000000");
            assertThat(flow.unit()).isEqualTo("kg");
            assertThat(flow.sourceWorkbook()).isEqualTo("ICV AgriCycle - BR-LCI - Input datas.xlsx");
            assertThat(flow.sourceSheet()).isEqualTo("Corrective and Fertilizers, kg");
        });

        LciFlowResult.TechnosphereCategoryResult operationCategory = lci.technosphereCategories().stream()
                .filter(category -> category.code().equals(OperationalItemCategory.AGRICULTURAL_OPERATION.name()))
                .findFirst()
                .orElseThrow();
        assertThat(operationCategory.flows()).singleElement().satisfies(flow -> {
            assertThat(flow.flowName()).isEqualTo("Fertilizing, by broadcaster, ha");
            assertThat(flow.quantityPerHectare()).isEqualByComparingTo("0.500000");
            assertThat(flow.unit()).isEqualTo("ha");
        });
        assertThat(lci.biosphereModules()).hasSize(14);
        assertThat(lci.biosphereModules()).anySatisfy(module -> {
            assertThat(module.moduleCode().name()).isEqualTo("AMMONIA");
            assertThat(module.projectionStatus()).isEqualTo(LciProjectionStatus.PROJECTED);
            assertThat(module.workbookSheetName()).isEqualTo("Emissions of Ammonia to the Air");
            assertThat(module.flows()).singleElement().satisfies(flow -> {
                assertThat(flow.flowName()).isEqualTo("Ammonia, air");
                assertThat(flow.unit()).isEqualTo("kg NH3");
                assertThat(flow.quantityPerHectare()).isGreaterThan(BigDecimal.ZERO);
            });
        });
        assertThat(lci.biosphereModules()).anySatisfy(module -> {
            assertThat(module.moduleCode().name()).isEqualTo("NO2");
            assertThat(module.projectionStatus()).isEqualTo(LciProjectionStatus.PROJECTED);
            assertThat(module.flows()).singleElement().satisfies(flow -> {
                assertThat(flow.flowName()).isEqualTo("Nitrogen dioxide, air");
                assertThat(flow.unit()).isEqualTo("kg NO2");
                assertThat(flow.quantityPerHectare()).isGreaterThan(BigDecimal.ZERO);
            });
        });
        assertThat(lci.biosphereModules()).anySatisfy(module -> {
            assertThat(module.moduleCode().name()).isEqualTo("N2O");
            assertThat(module.projectionStatus()).isEqualTo(LciProjectionStatus.PLACEHOLDER);
            assertThat(module.flows()).isEmpty();
        });
    }
}
