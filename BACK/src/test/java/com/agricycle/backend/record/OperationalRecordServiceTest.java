package com.agricycle.backend.record;

import com.agricycle.backend.brcalc.BrCalcRunRepository;
import com.agricycle.backend.catalog.CatalogReference;
import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.dashboard.CalculatedFlowRepository;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OperationalRecordServiceTest {

    @Mock
    private OperationalRecordRepository operationalRecordRepository;

    @Mock
    private PlotService plotService;

    @Mock
    private CropPeriodService cropPeriodService;

    @Mock
    private CatalogService catalogService;

    @Mock
    private BrCalcRunRepository brCalcRunRepository;

    @Mock
    private CalculatedFlowRepository calculatedFlowRepository;

    @InjectMocks
    private OperationalRecordService operationalRecordService;

    @Test
    void findAllShouldApplyCombinedFilterWhenPlotAndCropPeriodAreInformed() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        List<OperationalRecord> expected = List.of();

        when(operationalRecordRepository.findByPlotIdAndCropPeriodIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(plotId, cropPeriodId, ownerId))
                .thenReturn(expected);

        List<OperationalRecord> result = operationalRecordService.findAll(ownerId, plotId, cropPeriodId);

        assertThat(result).isSameAs(expected);
        verify(operationalRecordRepository).findByPlotIdAndCropPeriodIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(plotId, cropPeriodId, ownerId);
    }

    @Test
    void createShouldResolveCatalogReferenceAndPersistCanonicalCatalogData() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        Plot plot = buildPlot(plotId);
        CropPeriod cropPeriod = buildCropPeriod(cropPeriodId, plot);
        OperationalRecordService.CreateOperationalRecordItemInput itemInput = new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "custom urea label",
                "urea",
                new BigDecimal("50"),
                "kg/ha",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(plotService.getByIdOwnedBy(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId)).thenReturn(cropPeriod);
        when(catalogService.requiresCatalog(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER)).thenReturn(true);
        when(catalogService.findCatalogReference(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER, "urea"))
                .thenReturn(Optional.of(new CatalogReference(
                        "urea",
                        "Urea",
                        "MINERAL_FERTILIZER",
                        "kg",
                        List.of("kg", "kg/ha"),
                        new BigDecimal("46"),
                        null,
                        null,
                        "workbook.xlsx",
                        "Corrective and Fertilizers, kg"
                )));
        when(operationalRecordRepository.save(any(OperationalRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OperationalRecord result = operationalRecordService.create(
                ownerId,
                plotId,
                cropPeriodId,
                LocalDate.of(2026, 2, 10),
                "notes",
                List.of(itemInput)
        );

        ArgumentCaptor<OperationalRecord> captor = ArgumentCaptor.forClass(OperationalRecord.class);
        verify(operationalRecordRepository).save(captor.capture());
        OperationalRecord savedRecord = captor.getValue();

        assertThat(result.getItems()).singleElement().satisfies(item -> {
            assertThat(item.getItemName()).isEqualTo("Urea");
            assertThat(item.getCatalogCode()).isEqualTo("urea");
            assertThat(item.getUnit()).isEqualTo("kg/ha");
            assertThat(item.getCompositionNPercent()).isEqualByComparingTo("46");
        });
        assertThat(savedRecord.getItems()).singleElement().satisfies(item -> {
            assertThat(item.getItemName()).isEqualTo("Urea");
            assertThat(item.getCatalogCode()).isEqualTo("urea");
            assertThat(item.getCompositionNPercent()).isEqualByComparingTo("46");
        });
    }

    @Test
    void createShouldRejectMissingCatalogCodeForCatalogBackedCategory() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        Plot plot = buildPlot(plotId);
        CropPeriod cropPeriod = buildCropPeriod(cropPeriodId, plot);
        OperationalRecordService.CreateOperationalRecordItemInput itemInput = new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "Urea",
                null,
                new BigDecimal("50"),
                "kg/ha",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(plotService.getByIdOwnedBy(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId)).thenReturn(cropPeriod);
        when(catalogService.requiresCatalog(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER)).thenReturn(true);

        assertThatThrownBy(() -> operationalRecordService.create(
                ownerId,
                plotId,
                cropPeriodId,
                LocalDate.of(2026, 2, 10),
                "notes",
                List.of(itemInput)
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Catalog code is required");
    }

    @Test
    void createShouldRejectOperationUnitThatDoesNotMatchCatalogItem() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        Plot plot = buildPlot(plotId);
        CropPeriod cropPeriod = buildCropPeriod(cropPeriodId, plot);
        OperationalRecordService.CreateOperationalRecordItemInput itemInput = new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.AGRICULTURAL_OPERATION,
                "Harvesting",
                "harvesting-forestry-harvester-hours",
                BigDecimal.ONE,
                "ha",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(plotService.getByIdOwnedBy(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId)).thenReturn(cropPeriod);
        when(catalogService.requiresCatalog(OperationalItemCategory.AGRICULTURAL_OPERATION)).thenReturn(true);
        when(catalogService.findCatalogReference(OperationalItemCategory.AGRICULTURAL_OPERATION, "harvesting-forestry-harvester-hours"))
                .thenReturn(Optional.of(new CatalogReference(
                        "harvesting-forestry-harvester-hours",
                        "Harvesting, forestry harvester, hours",
                        "OPERATION",
                        "hours",
                        List.of("hours"),
                        null,
                        null,
                        null,
                        "workbook.xlsx",
                        "Agricultural Operations"
                )));

        assertThatThrownBy(() -> operationalRecordService.create(
                ownerId,
                plotId,
                cropPeriodId,
                LocalDate.of(2026, 2, 10),
                "notes",
                List.of(itemInput)
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unit ha is not allowed");
    }

    @Test
    void createShouldRejectPedigreeScoreOutsidePlanilhaScale() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        Plot plot = buildPlot(plotId);
        CropPeriod cropPeriod = buildCropPeriod(cropPeriodId, plot);
        OperationalRecordService.CreateOperationalRecordItemInput itemInput = new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.TREATED_WATER,
                "Treated water",
                null,
                BigDecimal.ONE,
                "m3",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                6,
                null,
                null,
                null,
                null,
                null
        );

        when(plotService.getByIdOwnedBy(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId)).thenReturn(cropPeriod);

        assertThatThrownBy(() -> operationalRecordService.create(
                ownerId,
                plotId,
                cropPeriodId,
                LocalDate.of(2026, 2, 10),
                "notes",
                List.of(itemInput)
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Reliability score must be between 1 and 5");
    }

    @Test
    void createShouldRejectMissingCatalogCodeForNewLciCategoryCatalogs() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        UUID cropPeriodId = UUID.randomUUID();
        Plot plot = buildPlot(plotId);
        CropPeriod cropPeriod = buildCropPeriod(cropPeriodId, plot);
        OperationalRecordService.CreateOperationalRecordItemInput itemInput = new OperationalRecordService.CreateOperationalRecordItemInput(
                OperationalItemCategory.PACKAGING,
                "Cardboard packaging",
                null,
                BigDecimal.ONE,
                "L",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(plotService.getByIdOwnedBy(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId)).thenReturn(cropPeriod);
        when(catalogService.requiresCatalog(OperationalItemCategory.PACKAGING)).thenReturn(true);

        assertThatThrownBy(() -> operationalRecordService.create(
                ownerId,
                plotId,
                cropPeriodId,
                LocalDate.of(2026, 2, 10),
                "notes",
                List.of(itemInput)
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Catalog code is required for category PACKAGING");
    }

    private Plot buildPlot(UUID plotId) {
        Plot plot = org.mockito.Mockito.mock(Plot.class);
        when(plot.getId()).thenReturn(plotId);
        return plot;
    }

    private CropPeriod buildCropPeriod(UUID cropPeriodId, Plot plot) {
        return new CropPeriod(plot, "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);
    }
}
