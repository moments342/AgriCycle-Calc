package com.agricycle.backend.plot;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.farm.FarmService;
import com.agricycle.backend.user.AppUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlotServiceTest {

    @Mock
    private PlotRepository plotRepository;

    @Mock
    private FarmService farmService;

    @InjectMocks
    private PlotService plotService;

    @Test
    void createShouldRejectWhenTotalAllocatedAreaExceedsFarmArea() {
        UUID ownerId = UUID.randomUUID();
        UUID farmId = UUID.randomUUID();
        Farm farm = new Farm(
                new AppUser("Owner", "owner@example.com", "{bcrypt}hash"),
                "Farm A",
                "MT",
                new BigDecimal("100.00"),
                new BigDecimal("90.00")
        );

        when(farmService.getByIdOwnedByForUpdate(ownerId, farmId)).thenReturn(farm);
        when(plotRepository.sumAreaHectaresByFarmId(farmId)).thenReturn(new BigDecimal("95.00"));

        assertThatThrownBy(() -> plotService.create(ownerId, farmId, "Plot 2", new BigDecimal("10.00"), PlotStatus.ACTIVE))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Total plot area cannot exceed farm total area");

        verify(farmService).getByIdOwnedByForUpdate(ownerId, farmId);
        verify(plotRepository, never()).save(org.mockito.ArgumentMatchers.any(Plot.class));
    }
}
