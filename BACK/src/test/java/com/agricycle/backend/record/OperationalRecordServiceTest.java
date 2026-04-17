package com.agricycle.backend.record;

import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.plot.PlotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
}
