package com.agricycle.backend.dev;

import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.brcalc.BrCalcModuleResult;
import com.agricycle.backend.brcalc.BrCalcModuleStatus;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunService;
import com.agricycle.backend.brcalc.BrCalcRunStatus;
import com.agricycle.backend.brcalc.ClimateCondition;
import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.farm.FarmService;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import com.agricycle.backend.plot.PlotStatus;
import com.agricycle.backend.record.OperationalItemCategory;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import com.agricycle.backend.user.AppUser;
import com.agricycle.backend.user.AppUserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevCanonicalScenarioServiceTest {

    private static final String EMAIL = "demo@agricycle.local";
    private static final String PASSWORD = "AgriCycle123!";
    private static final String FULL_NAME = "AgriCycle Demo User";

    @Mock
    private AppUserService appUserService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private FarmService farmService;

    @Mock
    private PlotService plotService;

    @Mock
    private CropPeriodService cropPeriodService;

    @Mock
    private OperationalRecordService operationalRecordService;

    @Mock
    private BrCalcRunService brCalcRunService;

    private final CatalogService catalogService = new CatalogService();

    @Test
    void ensureScenarioShouldCreateCanonicalDataWhenNothingExists() {
        DevCanonicalScenarioService service = new DevCanonicalScenarioService(
                appUserService,
                passwordEncoder,
                farmService,
                plotService,
                cropPeriodService,
                operationalRecordService,
                brCalcRunService,
                catalogService,
                EMAIL,
                PASSWORD,
                FULL_NAME
        );

        AppUser user = user(UUID.randomUUID(), FULL_NAME, EMAIL);
        Farm farm = farm(user, UUID.randomUUID(), "AgriCycle Demo Farm");
        Plot plot = plot(farm, UUID.randomUUID(), "Main Demo Plot");
        CropPeriod cropPeriod = cropPeriod(plot, UUID.randomUUID(), "Soy");
        OperationalRecord record = record(plot, cropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2");
        BrCalcRun run = run(record, UUID.randomUUID());
        Farm westFarm = farm(user, UUID.randomUUID(), "AgriCycle Demo Farm West");
        Plot westPlot = plot(westFarm, UUID.randomUUID(), "West Demo Plot");
        CropPeriod westCropPeriod = cropPeriod(westPlot, UUID.randomUUID(), "Soy");

        when(appUserService.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(PASSWORD)).thenReturn("{bcrypt}encoded");
        when(appUserService.create(FULL_NAME, EMAIL, "{bcrypt}encoded")).thenReturn(user);
        when(farmService.findAll(user.getId())).thenReturn(List.of());
        when(farmService.create(user.getId(), "AgriCycle Demo Farm", "Mato Grosso, Brazil", new BigDecimal("100"), new BigDecimal("80")))
                .thenReturn(farm);
        when(farmService.create(user.getId(), "AgriCycle Demo Farm West", "Goias, Brazil", new BigDecimal("140"), new BigDecimal("110")))
                .thenReturn(westFarm);
        when(plotService.findAll(user.getId(), farm.getId())).thenReturn(List.of());
        when(plotService.create(user.getId(), farm.getId(), "Main Demo Plot", new BigDecimal("10"), PlotStatus.ACTIVE))
                .thenReturn(plot);
        when(plotService.findAll(user.getId(), westFarm.getId())).thenReturn(List.of());
        when(plotService.create(user.getId(), westFarm.getId(), "West Demo Plot", new BigDecimal("18"), PlotStatus.ACTIVE))
                .thenReturn(westPlot);
        when(cropPeriodService.findAll(user.getId(), plot.getId())).thenReturn(List.of());
        when(cropPeriodService.create(user.getId(), plot.getId(), "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "CANONICAL_DEV_SCENARIO_V2"))
                .thenReturn(cropPeriod);
        when(cropPeriodService.findAll(user.getId(), westPlot.getId())).thenReturn(List.of());
        when(cropPeriodService.create(user.getId(), westPlot.getId(), "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "CANONICAL_DEV_SCENARIO_V2_WEST"))
                .thenReturn(westCropPeriod);
        when(operationalRecordService.findAll(user.getId(), plot.getId(), cropPeriod.getId())).thenReturn(List.of());
        when(operationalRecordService.findAll(user.getId(), westPlot.getId(), westCropPeriod.getId())).thenReturn(List.of());
        when(operationalRecordService.create(any(), any(), any(), any(), any(), any())).thenReturn(record);
        when(brCalcRunService.findAll(user.getId(), record.getId())).thenReturn(List.of());
        when(brCalcRunService.createRun(user.getId(), record.getId(), ClimateCondition.WARM, new BigDecimal("6.5"),
                List.of(BrCalcModuleCode.AMMONIA, BrCalcModuleCode.NO2, BrCalcModuleCode.N2O)))
                .thenReturn(run);

        DevCanonicalScenarioService.DevCanonicalScenarioResult result = service.ensureScenario();

        ArgumentCaptor<List<OperationalRecordService.CreateOperationalRecordItemInput>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(operationalRecordService).create(
                org.mockito.ArgumentMatchers.eq(user.getId()),
                org.mockito.ArgumentMatchers.eq(plot.getId()),
                org.mockito.ArgumentMatchers.eq(cropPeriod.getId()),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2026, 2, 10)),
                org.mockito.ArgumentMatchers.eq("CANONICAL_DEV_SCENARIO_V2"),
                itemsCaptor.capture()
        );
        List<OperationalRecordService.CreateOperationalRecordItemInput> items = itemsCaptor.getValue();

        assertThat(result.email()).isEqualTo(EMAIL);
        assertThat(result.password()).isEqualTo(PASSWORD);
        assertThat(result.userId()).isEqualTo(user.getId());
        assertThat(result.operationalRecordId()).isEqualTo(record.getId());
        assertThat(result.brCalcRunId()).isEqualTo(run.getId());
        assertThat(items).hasSize(11);
        assertThat(items)
                .extracting(OperationalRecordService.CreateOperationalRecordItemInput::category)
                .containsExactly(
                        OperationalItemCategory.ENVIRONMENTAL_AND_PROPAGATION,
                        OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                        OperationalItemCategory.SUGARCANE_RESIDUE,
                        OperationalItemCategory.PESTICIDE,
                        OperationalItemCategory.ADJUVANT,
                        OperationalItemCategory.PACKAGING,
                        OperationalItemCategory.TREATED_WATER,
                        OperationalItemCategory.ELECTRICITY_AND_HEAT,
                        OperationalItemCategory.AGRICULTURAL_OPERATION,
                        OperationalItemCategory.DRYING,
                        OperationalItemCategory.VEHICLE_FUEL
                );
        assertThat(items).anySatisfy(item -> {
            assertThat(item.category()).isEqualTo(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER);
            assertThat(item.catalogCode()).isEqualTo("urea");
            assertThat(item.unit()).isEqualTo("kg/ha");
        });
        assertThat(items).anySatisfy(item -> {
            assertThat(item.category()).isEqualTo(OperationalItemCategory.AGRICULTURAL_OPERATION);
            assertThat(item.catalogCode()).isEqualTo("fertilizing-by-broadcaster-ha");
            assertThat(item.unit()).isEqualTo("ha");
        });
        assertThat(items).anySatisfy(item -> {
            assertThat(item.category()).isEqualTo(OperationalItemCategory.TREATED_WATER);
            assertThat(item.catalogCode()).isEqualTo("tap-water");
            assertThat(item.unit()).isEqualTo("kg");
        });
        assertThat(items).anySatisfy(item -> {
            assertThat(item.category()).isEqualTo(OperationalItemCategory.VEHICLE_FUEL);
            assertThat(item.catalogCode()).isEqualTo("diesel-bx");
            assertThat(item.unit()).isEqualTo("kg");
        });
    }

    @Test
    void ensureScenarioShouldReuseExistingCanonicalData() {
        DevCanonicalScenarioService service = new DevCanonicalScenarioService(
                appUserService,
                passwordEncoder,
                farmService,
                plotService,
                cropPeriodService,
                operationalRecordService,
                brCalcRunService,
                catalogService,
                EMAIL,
                PASSWORD,
                FULL_NAME
        );

        AppUser user = user(UUID.randomUUID(), FULL_NAME, EMAIL);
        Farm farm = farm(user, UUID.randomUUID(), "AgriCycle Demo Farm");
        Plot plot = plot(farm, UUID.randomUUID(), "Main Demo Plot");
        CropPeriod cropPeriod = cropPeriod(plot, UUID.randomUUID(), "Soy");
        OperationalRecord record = record(plot, cropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2");
        OperationalRecord marchRecord = record(plot, cropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2_MARCH", LocalDate.of(2026, 3, 15));
        Farm westFarm = farm(user, UUID.randomUUID(), "AgriCycle Demo Farm West");
        Plot westPlot = plot(westFarm, UUID.randomUUID(), "West Demo Plot");
        CropPeriod westCropPeriod = cropPeriod(westPlot, UUID.randomUUID(), "Soy");
        OperationalRecord aprilRecord = record(westPlot, westCropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2_APRIL_WEST", LocalDate.of(2026, 4, 20));
        BrCalcRun run = run(record, UUID.randomUUID());
        BrCalcRun marchRun = run(marchRecord, UUID.randomUUID());
        BrCalcRun aprilRun = run(aprilRecord, UUID.randomUUID());

        when(appUserService.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).thenReturn(true);
        when(farmService.findAll(user.getId())).thenReturn(List.of(farm, westFarm));
        when(plotService.findAll(user.getId(), farm.getId())).thenReturn(List.of(plot));
        when(plotService.findAll(user.getId(), westFarm.getId())).thenReturn(List.of(westPlot));
        when(cropPeriodService.findAll(user.getId(), plot.getId())).thenReturn(List.of(cropPeriod));
        when(cropPeriodService.findAll(user.getId(), westPlot.getId())).thenReturn(List.of(westCropPeriod));
        when(operationalRecordService.findAll(user.getId(), plot.getId(), cropPeriod.getId())).thenReturn(List.of(record, marchRecord));
        when(operationalRecordService.findAll(user.getId(), westPlot.getId(), westCropPeriod.getId())).thenReturn(List.of(aprilRecord));
        when(brCalcRunService.findAll(user.getId(), record.getId())).thenReturn(List.of(run));
        when(brCalcRunService.findAll(user.getId(), marchRecord.getId())).thenReturn(List.of(marchRun));
        when(brCalcRunService.findAll(user.getId(), aprilRecord.getId())).thenReturn(List.of(aprilRun));

        DevCanonicalScenarioService.DevCanonicalScenarioResult result = service.ensureScenario();

        assertThat(result.userId()).isEqualTo(user.getId());
        assertThat(result.brCalcRunId()).isEqualTo(run.getId());
        verify(appUserService, never()).create(any(), any(), any());
        verify(farmService, never()).create(any(), any(), any(), any(), any());
        verify(plotService, never()).create(any(), any(), any(), any(), any());
        verify(cropPeriodService, never()).create(any(), any(), any(), any(), any(), any());
        verify(operationalRecordService, never()).create(any(), any(), any(), any(), any(), any());
        verify(brCalcRunService, never()).createRun(any(), any(), any(), any(), any());
    }

    @Test
    void ensureScenarioShouldSyncCanonicalPasswordWhenExistingUserPasswordDrifts() {
        DevCanonicalScenarioService service = new DevCanonicalScenarioService(
                appUserService,
                passwordEncoder,
                farmService,
                plotService,
                cropPeriodService,
                operationalRecordService,
                brCalcRunService,
                catalogService,
                EMAIL,
                PASSWORD,
                FULL_NAME
        );

        AppUser user = user(UUID.randomUUID(), FULL_NAME, EMAIL);
        AppUser updatedUser = user(user.getId(), FULL_NAME, EMAIL);
        Farm farm = farm(updatedUser, UUID.randomUUID(), "AgriCycle Demo Farm");
        Plot plot = plot(farm, UUID.randomUUID(), "Main Demo Plot");
        CropPeriod cropPeriod = cropPeriod(plot, UUID.randomUUID(), "Soy");
        OperationalRecord record = record(plot, cropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2");
        OperationalRecord marchRecord = record(plot, cropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2_MARCH", LocalDate.of(2026, 3, 15));
        Farm westFarm = farm(updatedUser, UUID.randomUUID(), "AgriCycle Demo Farm West");
        Plot westPlot = plot(westFarm, UUID.randomUUID(), "West Demo Plot");
        CropPeriod westCropPeriod = cropPeriod(westPlot, UUID.randomUUID(), "Soy");
        OperationalRecord aprilRecord = record(westPlot, westCropPeriod, UUID.randomUUID(), "CANONICAL_DEV_SCENARIO_V2_APRIL_WEST", LocalDate.of(2026, 4, 20));
        BrCalcRun run = run(record, UUID.randomUUID());
        BrCalcRun marchRun = run(marchRecord, UUID.randomUUID());
        BrCalcRun aprilRun = run(aprilRecord, UUID.randomUUID());

        when(appUserService.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("{bcrypt}updated");
        when(appUserService.updatePassword(user.getId(), "{bcrypt}updated")).thenReturn(updatedUser);
        when(farmService.findAll(updatedUser.getId())).thenReturn(List.of(farm, westFarm));
        when(plotService.findAll(updatedUser.getId(), farm.getId())).thenReturn(List.of(plot));
        when(plotService.findAll(updatedUser.getId(), westFarm.getId())).thenReturn(List.of(westPlot));
        when(cropPeriodService.findAll(updatedUser.getId(), plot.getId())).thenReturn(List.of(cropPeriod));
        when(cropPeriodService.findAll(updatedUser.getId(), westPlot.getId())).thenReturn(List.of(westCropPeriod));
        when(operationalRecordService.findAll(updatedUser.getId(), plot.getId(), cropPeriod.getId())).thenReturn(List.of(record, marchRecord));
        when(operationalRecordService.findAll(updatedUser.getId(), westPlot.getId(), westCropPeriod.getId())).thenReturn(List.of(aprilRecord));
        when(brCalcRunService.findAll(updatedUser.getId(), record.getId())).thenReturn(List.of(run));
        when(brCalcRunService.findAll(updatedUser.getId(), marchRecord.getId())).thenReturn(List.of(marchRun));
        when(brCalcRunService.findAll(updatedUser.getId(), aprilRecord.getId())).thenReturn(List.of(aprilRun));

        DevCanonicalScenarioService.DevCanonicalScenarioResult result = service.ensureScenario();

        assertThat(result.userId()).isEqualTo(updatedUser.getId());
        verify(appUserService).updatePassword(user.getId(), "{bcrypt}updated");
        verify(appUserService, never()).create(any(), any(), any());
    }

    private AppUser user(UUID id, String fullName, String email) {
        AppUser user = new AppUser(fullName, email, "{bcrypt}secret");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Farm farm(AppUser owner, UUID id, String name) {
        Farm farm = new Farm(owner, name, "MT", new BigDecimal("100"), new BigDecimal("80"));
        ReflectionTestUtils.setField(farm, "id", id);
        return farm;
    }

    private Plot plot(Farm farm, UUID id, String name) {
        Plot plot = new Plot(farm, name, new BigDecimal("10"), PlotStatus.ACTIVE);
        ReflectionTestUtils.setField(plot, "id", id);
        return plot;
    }

    private CropPeriod cropPeriod(Plot plot, UUID id, String cropName) {
        CropPeriod cropPeriod = new CropPeriod(plot, cropName, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "CANONICAL_DEV_SCENARIO_V2");
        ReflectionTestUtils.setField(cropPeriod, "id", id);
        return cropPeriod;
    }

    private OperationalRecord record(Plot plot, CropPeriod cropPeriod, UUID id, String notes) {
        return record(plot, cropPeriod, id, notes, LocalDate.of(2026, 2, 10));
    }

    private OperationalRecord record(Plot plot, CropPeriod cropPeriod, UUID id, String notes, LocalDate applicationDate) {
        OperationalRecord record = new OperationalRecord(plot, cropPeriod, applicationDate, notes);
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }

    private BrCalcRun run(OperationalRecord record, UUID id) {
        BrCalcRun run = new BrCalcRun(record, ClimateCondition.WARM, new BigDecimal("6.500"), "NORMAL", BrCalcRunStatus.PARTIAL);
        ReflectionTestUtils.setField(run, "id", id);
        run.addModuleResult(new BrCalcModuleResult(
                BrCalcModuleCode.AMMONIA,
                "Emissions of Ammonia to the Air",
                BrCalcModuleStatus.COMPLETED,
                "done",
                "{\"summary\":{\"totalEmissionsKgNh3\":1.250000}}"
        ));
        run.addModuleResult(new BrCalcModuleResult(
                BrCalcModuleCode.NO2,
                "Emissions of NO2 to the Air",
                BrCalcModuleStatus.COMPLETED,
                "done",
                "{\"summary\":{\"emissionsKgNo2\":0.375000}}"
        ));
        run.addModuleResult(new BrCalcModuleResult(
                BrCalcModuleCode.N2O,
                "Emissions of N2O to the air",
                BrCalcModuleStatus.PENDING,
                "pending",
                null
        ));
        return run;
    }
}
