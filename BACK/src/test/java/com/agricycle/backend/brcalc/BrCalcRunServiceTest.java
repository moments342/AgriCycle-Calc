package com.agricycle.backend.brcalc;

import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.dashboard.CalculatedFlowProjectionService;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotStatus;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import com.agricycle.backend.user.AppUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrCalcRunServiceTest {

    @Mock
    private BrCalcRunRepository brCalcRunRepository;

    @Mock
    private OperationalRecordService operationalRecordService;

    @Mock
    private CalculatedFlowProjectionService calculatedFlowProjectionService;

    @Mock
    private BrCalcAuditService brCalcAuditService;

    @Mock
    private BrCalcModuleExecutor ammoniaModuleExecutor;

    @Mock
    private BrCalcModuleExecutor no2ModuleExecutor;

    @Test
    void createRunShouldPersistCompletedAndPendingModuleResults() {
        when(ammoniaModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.AMMONIA);
        when(no2ModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.NO2);
        BrCalcRunService brCalcRunService = new BrCalcRunService(
                brCalcRunRepository,
                operationalRecordService,
                calculatedFlowProjectionService,
                brCalcAuditService,
                List.of(ammoniaModuleExecutor, no2ModuleExecutor),
                new ObjectMapper()
        );
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        OperationalRecord record = buildRecord();
        AmmoniaCalculationResult ammoniaResult = new AmmoniaCalculationResult(
                recordId,
                ClimateCondition.WARM,
                new BigDecimal("6.500000"),
                "NORMAL",
                List.of(),
                new AmmoniaCalculationResult.Summary(0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO)
        );

        when(operationalRecordService.getByIdOwnedBy(ownerId, recordId)).thenReturn(record);
        when(ammoniaModuleExecutor.execute(ownerId, recordId, ClimateCondition.WARM, new BigDecimal("6.500")))
                .thenReturn(new BrCalcModuleExecution("0 supported items, 0 unsupported items", ammoniaResult));
        when(brCalcRunRepository.save(org.mockito.ArgumentMatchers.any(BrCalcRun.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BrCalcRun run = brCalcRunService.createRun(
                ownerId,
                recordId,
                ClimateCondition.WARM,
                new BigDecimal("6.5"),
                List.of(BrCalcModuleCode.AMMONIA, BrCalcModuleCode.N2O)
        );

        ArgumentCaptor<BrCalcRun> captor = ArgumentCaptor.forClass(BrCalcRun.class);
        verify(brCalcRunRepository).save(captor.capture());
        BrCalcRun savedRun = captor.getValue();

        assertThat(run.getStatus()).isEqualTo(BrCalcRunStatus.PARTIAL);
        assertThat(run.getSoilPh()).isEqualByComparingTo("6.500");
        assertThat(run.getPhClass()).isEqualTo("NORMAL");
        assertThat(savedRun.getModuleResults()).hasSize(2);
        assertThat(savedRun.getModuleResults()).satisfiesExactly(
                ammoniaModule -> {
                    assertThat(ammoniaModule.getModuleCode()).isEqualTo(BrCalcModuleCode.AMMONIA);
                    assertThat(ammoniaModule.getStatus()).isEqualTo(BrCalcModuleStatus.COMPLETED);
                    assertThat(ammoniaModule.getNote()).contains("0 supported items");
                    assertThat(ammoniaModule.getResultPayloadJson()).contains("\"phClass\":\"NORMAL\"");
                },
                pendingModule -> {
                    assertThat(pendingModule.getModuleCode()).isEqualTo(BrCalcModuleCode.N2O);
                    assertThat(pendingModule.getStatus()).isEqualTo(BrCalcModuleStatus.PENDING);
                    assertThat(pendingModule.getResultPayloadJson()).isNull();
                }
        );
    }

    @Test
    void createRunShouldDefaultToFullModuleSetWhenModulesAreNotProvided() {
        when(ammoniaModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.AMMONIA);
        when(no2ModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.NO2);
        BrCalcRunService brCalcRunService = new BrCalcRunService(
                brCalcRunRepository,
                operationalRecordService,
                calculatedFlowProjectionService,
                brCalcAuditService,
                List.of(ammoniaModuleExecutor, no2ModuleExecutor),
                new ObjectMapper()
        );
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        OperationalRecord record = buildRecord();
        AmmoniaCalculationResult ammoniaResult = new AmmoniaCalculationResult(
                recordId,
                ClimateCondition.TEMPERATE,
                new BigDecimal("7.200000"),
                "HIGH",
                List.of(),
                new AmmoniaCalculationResult.Summary(0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO)
        );

        when(operationalRecordService.getByIdOwnedBy(ownerId, recordId)).thenReturn(record);
        when(ammoniaModuleExecutor.execute(ownerId, recordId, ClimateCondition.TEMPERATE, new BigDecimal("7.200")))
                .thenReturn(new BrCalcModuleExecution("0 supported items, 0 unsupported items", ammoniaResult));
        when(no2ModuleExecutor.execute(ownerId, recordId, ClimateCondition.TEMPERATE, new BigDecimal("7.200")))
                .thenReturn(new BrCalcModuleExecution("NO2 done", new No2CalculationResult(
                        recordId,
                        ClimateCondition.TEMPERATE,
                        new BigDecimal("7.200000"),
                        "HIGH",
                        List.of(),
                        new No2CalculationResult.Summary(
                                0,
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                new BigDecimal("0.012000"),
                                BigDecimal.ZERO
                        )
                )));
        when(brCalcRunRepository.save(org.mockito.ArgumentMatchers.any(BrCalcRun.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BrCalcRun run = brCalcRunService.createRun(
                ownerId,
                recordId,
                ClimateCondition.TEMPERATE,
                new BigDecimal("7.2"),
                null
        );

        assertThat(run.getStatus()).isEqualTo(BrCalcRunStatus.PARTIAL);
        assertThat(run.getModuleResults()).hasSize(BrCalcModuleCode.values().length);
        assertThat(run.getModuleResults().stream()
                .filter(moduleResult -> moduleResult.getStatus() == BrCalcModuleStatus.COMPLETED)
                .toList()).hasSize(2);
        assertThat(run.getModuleResults().stream()
                .filter(moduleResult -> moduleResult.getStatus() == BrCalcModuleStatus.PENDING)
                .toList()).hasSize(BrCalcModuleCode.values().length - 2);
    }

    @Test
    void findAllShouldApplyOwnedOperationalRecordFilterWhenProvided() {
        when(ammoniaModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.AMMONIA);
        when(no2ModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.NO2);
        BrCalcRunService brCalcRunService = new BrCalcRunService(
                brCalcRunRepository,
                operationalRecordService,
                calculatedFlowProjectionService,
                brCalcAuditService,
                List.of(ammoniaModuleExecutor, no2ModuleExecutor),
                new ObjectMapper()
        );
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        List<BrCalcRun> expected = List.of();

        when(brCalcRunRepository.findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerIdOrderByCreatedAtDesc(recordId, ownerId))
                .thenReturn(expected);

        List<BrCalcRun> result = brCalcRunService.findAll(ownerId, recordId);

        assertThat(result).isSameAs(expected);
        verify(brCalcRunRepository).findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerIdOrderByCreatedAtDesc(recordId, ownerId);
    }

    @Test
    void createRunShouldPersistNo2ModuleAsCompleted() {
        when(ammoniaModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.AMMONIA);
        when(no2ModuleExecutor.moduleCode()).thenReturn(BrCalcModuleCode.NO2);
        BrCalcRunService brCalcRunService = new BrCalcRunService(
                brCalcRunRepository,
                operationalRecordService,
                calculatedFlowProjectionService,
                brCalcAuditService,
                List.of(ammoniaModuleExecutor, no2ModuleExecutor),
                new ObjectMapper()
        );
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        OperationalRecord record = buildRecord();
        No2CalculationResult no2Result = new No2CalculationResult(
                recordId,
                ClimateCondition.COOL,
                new BigDecimal("5.900000"),
                "NORMAL",
                List.of(),
                new No2CalculationResult.Summary(
                        0,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        new BigDecimal("0.012000"),
                        new BigDecimal("0.000000")
                )
        );

        when(operationalRecordService.getByIdOwnedBy(ownerId, recordId)).thenReturn(record);
        when(no2ModuleExecutor.execute(ownerId, recordId, ClimateCondition.COOL, new BigDecimal("5.900")))
                .thenReturn(new BrCalcModuleExecution("NO2 done", no2Result));
        when(brCalcRunRepository.save(org.mockito.ArgumentMatchers.any(BrCalcRun.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BrCalcRun run = brCalcRunService.createRun(
                ownerId,
                recordId,
                ClimateCondition.COOL,
                new BigDecimal("5.9"),
                List.of(BrCalcModuleCode.NO2)
        );

        assertThat(run.getStatus()).isEqualTo(BrCalcRunStatus.COMPLETED);
        assertThat(run.getModuleResults()).singleElement().satisfies(moduleResult -> {
            assertThat(moduleResult.getModuleCode()).isEqualTo(BrCalcModuleCode.NO2);
            assertThat(moduleResult.getStatus()).isEqualTo(BrCalcModuleStatus.COMPLETED);
            assertThat(moduleResult.getResultPayloadJson()).contains("\"phClass\":\"NORMAL\"");
        });
    }

    private OperationalRecord buildRecord() {
        AppUser owner = new AppUser("Ana", "ana@example.com", "{bcrypt}secret");
        Farm farm = new Farm(owner, "Farm 1", "MT", new BigDecimal("100"), new BigDecimal("80"));
        Plot plot = new Plot(farm, "Plot A", new BigDecimal("10"), PlotStatus.ACTIVE);
        CropPeriod cropPeriod = new CropPeriod(plot, "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);
        return new OperationalRecord(plot, cropPeriod, LocalDate.of(2026, 2, 10), "compiled input");
    }
}
