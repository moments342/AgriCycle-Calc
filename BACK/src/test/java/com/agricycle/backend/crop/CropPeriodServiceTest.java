package com.agricycle.backend.crop;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotStatus;
import com.agricycle.backend.plot.PlotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class CropPeriodServiceTest {

    @Mock
    private CropPeriodRepository cropPeriodRepository;

    @Mock
    private PlotService plotService;

    @InjectMocks
    private CropPeriodService cropPeriodService;

    @Test
    void createShouldRejectOverlappingPeriodsForSamePlot() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 6, 30);
        Plot plot = new Plot(null, "Plot A", java.math.BigDecimal.ONE, PlotStatus.ACTIVE);

        when(plotService.getByIdOwnedByForUpdate(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodRepository.existsOverlappingPeriod(plotId, startDate, endDate)).thenReturn(true);

        assertThatThrownBy(() -> cropPeriodService.create(ownerId, plotId, "Soybean", startDate, endDate, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Crop period cannot overlap an existing period for the same plot");

        verify(plotService).getByIdOwnedByForUpdate(ownerId, plotId);
        verify(cropPeriodRepository).existsOverlappingPeriod(plotId, startDate, endDate);
        verify(cropPeriodRepository, never()).save(org.mockito.ArgumentMatchers.any(CropPeriod.class));
    }

    @Test
    void createShouldUseOpenEndedOverlapCheckWhenEndDateIsNull() {
        UUID ownerId = UUID.randomUUID();
        UUID plotId = UUID.randomUUID();
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        Plot plot = new Plot(null, "Plot A", java.math.BigDecimal.ONE, PlotStatus.ACTIVE);

        when(plotService.getByIdOwnedByForUpdate(ownerId, plotId)).thenReturn(plot);
        when(cropPeriodRepository.existsOverlappingOpenEndedPeriod(plotId, startDate)).thenReturn(true);

        assertThatThrownBy(() -> cropPeriodService.create(ownerId, plotId, "Soybean", startDate, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Crop period cannot overlap an existing period for the same plot");

        verify(plotService).getByIdOwnedByForUpdate(ownerId, plotId);
        verify(cropPeriodRepository).existsOverlappingOpenEndedPeriod(plotId, startDate);
        verify(cropPeriodRepository, never()).save(org.mockito.ArgumentMatchers.any(CropPeriod.class));
    }
}
