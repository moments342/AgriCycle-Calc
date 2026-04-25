package com.agricycle.backend.dev;

import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.brcalc.BrCalcModuleResult;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunService;
import com.agricycle.backend.brcalc.ClimateCondition;
import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.catalog.TechnicalCatalogItem;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class DevCanonicalScenarioService {

    private static final String SCENARIO_TAG = "CANONICAL_DEV_SCENARIO_V2";
    private static final String FARM_NAME = "AgriCycle Demo Farm";
    private static final String PLOT_NAME = "Main Demo Plot";
    private static final String CROP_NAME = "Soy";
    private static final LocalDate APPLICATION_DATE = LocalDate.of(2026, 2, 10);
    private static final LocalDate START_DATE = LocalDate.of(2026, 1, 1);
    private static final LocalDate END_DATE = LocalDate.of(2026, 12, 31);
    private static final BigDecimal SOIL_PH = new BigDecimal("6.5");
    private static final List<BrCalcModuleCode> RUN_MODULES = List.of(
            BrCalcModuleCode.AMMONIA,
            BrCalcModuleCode.NO2,
            BrCalcModuleCode.N2O
    );

    private final AppUserService appUserService;
    private final PasswordEncoder passwordEncoder;
    private final FarmService farmService;
    private final PlotService plotService;
    private final CropPeriodService cropPeriodService;
    private final OperationalRecordService operationalRecordService;
    private final BrCalcRunService brCalcRunService;
    private final CatalogService catalogService;
    private final String canonicalEmail;
    private final String canonicalPassword;
    private final String canonicalFullName;

    public DevCanonicalScenarioService(
            AppUserService appUserService,
            PasswordEncoder passwordEncoder,
            FarmService farmService,
            PlotService plotService,
            CropPeriodService cropPeriodService,
            OperationalRecordService operationalRecordService,
            BrCalcRunService brCalcRunService,
            CatalogService catalogService,
            @Value("${app.dev.seed.user-email:demo@agricycle.local}") String canonicalEmail,
            @Value("${app.dev.seed.user-password:AgriCycle123!}") String canonicalPassword,
            @Value("${app.dev.seed.user-full-name:AgriCycle Demo User}") String canonicalFullName
    ) {
        this.appUserService = appUserService;
        this.passwordEncoder = passwordEncoder;
        this.farmService = farmService;
        this.plotService = plotService;
        this.cropPeriodService = cropPeriodService;
        this.operationalRecordService = operationalRecordService;
        this.brCalcRunService = brCalcRunService;
        this.catalogService = catalogService;
        this.canonicalEmail = canonicalEmail;
        this.canonicalPassword = canonicalPassword;
        this.canonicalFullName = canonicalFullName;
    }

    @Transactional
    public DevCanonicalScenarioResult ensureScenario() {
        AppUser user = findOrCreateUser();
        Farm farm = findOrCreateFarm(user.getId());
        Plot plot = findOrCreatePlot(user.getId(), farm.getId());
        CropPeriod cropPeriod = findOrCreateCropPeriod(user.getId(), plot.getId());
        OperationalRecord record = findOrCreateOperationalRecord(user.getId(), plot.getId(), cropPeriod.getId());
        BrCalcRun run = findOrCreateRun(user.getId(), record.getId());
        ensureComparativeDashboardData(user.getId(), farm.getId(), plot.getId(), cropPeriod.getId());

        return new DevCanonicalScenarioResult(
                canonicalEmail,
                canonicalPassword,
                user.getId(),
                farm.getId(),
                plot.getId(),
                cropPeriod.getId(),
                record.getId(),
                run.getId()
        );
    }

    private AppUser findOrCreateUser() {
        return appUserService.findByEmail(canonicalEmail)
                .map(this::syncCanonicalPasswordIfNeeded)
                .orElseGet(() -> appUserService.create(
                        canonicalFullName,
                        canonicalEmail,
                        passwordEncoder.encode(canonicalPassword)
                ));
    }

    private AppUser syncCanonicalPasswordIfNeeded(AppUser user) {
        if (passwordEncoder.matches(canonicalPassword, user.getPasswordHash())) {
            return user;
        }
        return appUserService.updatePassword(user.getId(), passwordEncoder.encode(canonicalPassword));
    }

    private Farm findOrCreateFarm(UUID ownerId) {
        return findOrCreateFarm(ownerId, FARM_NAME, "Mato Grosso, Brazil", new BigDecimal("100"), new BigDecimal("80"));
    }

    private Farm findOrCreateFarm(
            UUID ownerId,
            String name,
            String location,
            BigDecimal totalAreaHectares,
            BigDecimal productiveAreaHectares
    ) {
        return farmService.findAll(ownerId).stream()
                .filter(farm -> name.equals(farm.getName()))
                .findFirst()
                .orElseGet(() -> farmService.create(
                        ownerId,
                        name,
                        location,
                        totalAreaHectares,
                        productiveAreaHectares
                ));
    }

    private Plot findOrCreatePlot(UUID ownerId, UUID farmId) {
        return findOrCreatePlot(ownerId, farmId, PLOT_NAME, new BigDecimal("10"));
    }

    private Plot findOrCreatePlot(UUID ownerId, UUID farmId, String name, BigDecimal areaHectares) {
        return plotService.findAll(ownerId, farmId).stream()
                .filter(plot -> name.equals(plot.getName()))
                .findFirst()
                .orElseGet(() -> plotService.create(
                        ownerId,
                        farmId,
                        name,
                        areaHectares,
                        PlotStatus.ACTIVE
                ));
    }

    private CropPeriod findOrCreateCropPeriod(UUID ownerId, UUID plotId) {
        return cropPeriodService.findAll(ownerId, plotId).stream()
                .filter(cropPeriod -> CROP_NAME.equals(cropPeriod.getCropName()))
                .filter(cropPeriod -> START_DATE.equals(cropPeriod.getStartDate()))
                .filter(cropPeriod -> END_DATE.equals(cropPeriod.getEndDate()))
                .findFirst()
                .orElseGet(() -> cropPeriodService.create(
                        ownerId,
                        plotId,
                        CROP_NAME,
                        START_DATE,
                        END_DATE,
                        SCENARIO_TAG
                ));
    }

    private OperationalRecord findOrCreateOperationalRecord(UUID ownerId, UUID plotId, UUID cropPeriodId) {
        return findOrCreateOperationalRecord(ownerId, plotId, cropPeriodId, APPLICATION_DATE, SCENARIO_TAG, new BigDecimal("50"));
    }

    private OperationalRecord findOrCreateOperationalRecord(
            UUID ownerId,
            UUID plotId,
            UUID cropPeriodId,
            LocalDate applicationDate,
            String notes,
            BigDecimal ureaQuantity
    ) {
        return operationalRecordService.findAll(ownerId, plotId, cropPeriodId).stream()
                .filter(record -> applicationDate.equals(record.getApplicationDate()))
                .filter(record -> notes.equals(record.getNotes()))
                .findFirst()
                .orElseGet(() -> operationalRecordService.create(
                        ownerId,
                        plotId,
                        cropPeriodId,
                        applicationDate,
                        notes,
                        List.of(
                                canonicalEnvironmentalInput(),
                                canonicalFertilizerInput(ureaQuantity),
                                canonicalSugarcaneResidueInput(),
                                canonicalPesticideInput(),
                                canonicalAdjuvantInput(),
                                canonicalPackagingInput(),
                                canonicalTreatedWaterInput(),
                                canonicalElectricityInput(),
                                canonicalOperationInput(),
                                canonicalDryingInput(),
                                canonicalVehicleFuelInput()
                        )
                ));
    }

    private BrCalcRun findOrCreateRun(UUID ownerId, UUID operationalRecordId) {
        return brCalcRunService.findAll(ownerId, operationalRecordId).stream()
                .filter(run -> run.getClimateCondition() == ClimateCondition.WARM)
                .filter(run -> run.getSoilPh().compareTo(new BigDecimal("6.500")) == 0)
                .filter(run -> run.getModuleResults().stream().map(BrCalcModuleResult::getModuleCode).toList().equals(RUN_MODULES))
                .findFirst()
                .orElseGet(() -> brCalcRunService.createRun(
                        ownerId,
                        operationalRecordId,
                        ClimateCondition.WARM,
                        SOIL_PH,
                        RUN_MODULES
                ));
    }

    private void ensureComparativeDashboardData(UUID ownerId, UUID primaryFarmId, UUID primaryPlotId, UUID primaryCropPeriodId) {
        OperationalRecord marchRecord = findOrCreateOperationalRecord(
                ownerId,
                primaryPlotId,
                primaryCropPeriodId,
                LocalDate.of(2026, 3, 15),
                SCENARIO_TAG + "_MARCH",
                new BigDecimal("65")
        );
        findOrCreateRun(ownerId, marchRecord.getId());

        Farm secondFarm = findOrCreateFarm(
                ownerId,
                "AgriCycle Demo Farm West",
                "Goias, Brazil",
                new BigDecimal("140"),
                new BigDecimal("110")
        );
        Plot secondPlot = findOrCreatePlot(ownerId, secondFarm.getId(), "West Demo Plot", new BigDecimal("18"));
        CropPeriod secondCropPeriod = cropPeriodService.findAll(ownerId, secondPlot.getId()).stream()
                .filter(cropPeriod -> CROP_NAME.equals(cropPeriod.getCropName()))
                .filter(cropPeriod -> START_DATE.equals(cropPeriod.getStartDate()))
                .filter(cropPeriod -> END_DATE.equals(cropPeriod.getEndDate()))
                .findFirst()
                .orElseGet(() -> cropPeriodService.create(
                        ownerId,
                        secondPlot.getId(),
                        CROP_NAME,
                        START_DATE,
                        END_DATE,
                        SCENARIO_TAG + "_WEST"
                ));
        OperationalRecord aprilRecord = findOrCreateOperationalRecord(
                ownerId,
                secondPlot.getId(),
                secondCropPeriod.getId(),
                LocalDate.of(2026, 4, 20),
                SCENARIO_TAG + "_APRIL_WEST",
                new BigDecimal("35")
        );
        findOrCreateRun(ownerId, aprilRecord.getId());
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalEnvironmentalInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.ENVIRONMENTAL_AND_PROPAGATION,
                findCode(catalogService.environmentalAndPropagation(), "Seed, kg"),
                new BigDecimal("80"),
                "kg",
                2,
                "Canonical seed input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalFertilizerInput() {
        return canonicalFertilizerInput(new BigDecimal("50"));
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalFertilizerInput(BigDecimal quantity) {
        return new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "Urea",
                findCode(catalogService.fertilizers(), "Urea"),
                quantity,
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
                "Canonical fertilizer input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalSugarcaneResidueInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.SUGARCANE_RESIDUE,
                findCode(catalogService.sugarcaneResidues(), "Vinasse, m3"),
                new BigDecimal("12"),
                "m3",
                2,
                "Canonical sugarcane residue input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalPesticideInput() {
        return new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.PESTICIDE,
                "Glyphosate",
                findCode(catalogService.pesticides(), "Glyphosate"),
                new BigDecimal("2"),
                "kg",
                null,
                null,
                "Glyphosate",
                new BigDecimal("48"),
                null,
                null,
                null,
                2,
                2,
                3,
                3,
                3,
                "Canonical pesticide input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalAdjuvantInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.ADJUVANT,
                findCode(catalogService.adjuvants(), "Mineral oil"),
                new BigDecimal("1.5"),
                "kg",
                2,
                "Canonical adjuvant input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalPackagingInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.PACKAGING,
                findCode(catalogService.packaging(), "Packaging for pesticide"),
                new BigDecimal("0.5"),
                "kg",
                2,
                "Canonical packaging input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalTreatedWaterInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.TREATED_WATER,
                findCode(catalogService.treatedWater(), "Tap water"),
                new BigDecimal("150"),
                "kg",
                2,
                "Canonical treated water input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalElectricityInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.ELECTRICITY_AND_HEAT,
                findCode(catalogService.electricityAndHeat(), "Electricity, high voltage, market group {BR}"),
                new BigDecimal("25"),
                "kWh",
                2,
                "Canonical electricity input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalOperationInput() {
        return new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.AGRICULTURAL_OPERATION,
                "Fertilizing, by broadcaster, ha",
                findCode(catalogService.operations(), "Fertilizing, by broadcaster, ha"),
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
                "Canonical operation input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalDryingInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.DRYING,
                findCode(catalogService.drying(), "Drying of maize grain"),
                new BigDecimal("20"),
                "L",
                2,
                "Canonical drying input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalVehicleFuelInput() {
        return canonicalCatalogInput(
                OperationalItemCategory.VEHICLE_FUEL,
                findCode(catalogService.vehicleFuels(), "Diesel (BX)"),
                new BigDecimal("30"),
                "kg",
                2,
                "Canonical vehicle fuel input derived from BR-LCI categories"
        );
    }

    private OperationalRecordService.CreateOperationalRecordItemInput canonicalCatalogInput(
            OperationalItemCategory category,
            String catalogCode,
            BigDecimal quantity,
            String unit,
            Integer pedigreeScore,
            String notes
    ) {
        return new OperationalRecordService.CreateOperationalRecordItemInput(
                category,
                null,
                catalogCode,
                quantity,
                unit,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                pedigreeScore,
                pedigreeScore,
                pedigreeScore,
                pedigreeScore,
                pedigreeScore,
                notes
        );
    }

    private String findCode(List<TechnicalCatalogItem> catalog, String displayName) {
        return catalog.stream()
                .filter(item -> item.displayName().equals(displayName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(displayName + " catalog entry not found in planilha-based catalog"))
                .code();
    }

    public record DevCanonicalScenarioResult(
            String email,
            String password,
            UUID userId,
            UUID farmId,
            UUID plotId,
            UUID cropPeriodId,
            UUID operationalRecordId,
            UUID brCalcRunId
    ) {
    }
}
