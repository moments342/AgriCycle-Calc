package com.agricycle.backend.crop;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class CropPeriodService {

    private final CropPeriodRepository cropPeriodRepository;
    private final PlotService plotService;

    public CropPeriodService(CropPeriodRepository cropPeriodRepository, PlotService plotService) {
        this.cropPeriodRepository = cropPeriodRepository;
        this.plotService = plotService;
    }

    @Transactional(readOnly = true)
    public List<CropPeriod> findAll(UUID ownerId, UUID plotId) {
        if (plotId != null) {
            return cropPeriodRepository.findByPlotIdAndPlotFarmOwnerIdOrderByStartDateDesc(plotId, ownerId);
        }
        return cropPeriodRepository.findByPlotFarmOwnerIdOrderByStartDateDesc(ownerId);
    }

    @Transactional(readOnly = true)
    public CropPeriod getByIdOwnedBy(UUID ownerId, UUID id) {
        return cropPeriodRepository.findByIdAndPlotFarmOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Crop period not found: " + id));
    }

    @Transactional
    public CropPeriod create(UUID ownerId, UUID plotId, String cropName, LocalDate startDate, LocalDate endDate, String notes) {
        validateDateRange(startDate, endDate);
        Plot plot = plotService.getByIdOwnedByForUpdate(ownerId, plotId);
        boolean overlaps = endDate == null
                ? cropPeriodRepository.existsOverlappingOpenEndedPeriod(plotId, startDate)
                : cropPeriodRepository.existsOverlappingPeriod(plotId, startDate, endDate);
        if (overlaps) {
            throw new BadRequestException("Crop period cannot overlap an existing period for the same plot");
        }
        return cropPeriodRepository.save(new CropPeriod(plot, cropName, startDate, endDate, notes));
    }

    @Transactional
    public CropPeriod update(UUID ownerId, UUID id, String cropName, LocalDate startDate, LocalDate endDate, String notes) {
        validateDateRange(startDate, endDate);
        CropPeriod cropPeriod = getByIdOwnedBy(ownerId, id);
        UUID plotId = cropPeriod.getPlot().getId();
        plotService.getByIdOwnedByForUpdate(ownerId, plotId);
        if (hasOverlap(ownerId, plotId, id, startDate, endDate)) {
            throw new BadRequestException("Crop period cannot overlap an existing period for the same plot");
        }
        cropPeriod.update(cropName, startDate, endDate, notes);
        return cropPeriod;
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("Crop period end date cannot be before start date");
        }
    }

    private boolean hasOverlap(UUID ownerId, UUID plotId, UUID ignoredId, LocalDate startDate, LocalDate endDate) {
        LocalDate normalizedEndDate = endDate == null ? LocalDate.MAX : endDate;
        return cropPeriodRepository.findByPlotIdAndPlotFarmOwnerIdOrderByStartDateDesc(plotId, ownerId).stream()
                .filter(existing -> ignoredId == null || !java.util.Objects.equals(existing.getId(), ignoredId))
                .anyMatch(existing -> overlaps(
                        startDate,
                        normalizedEndDate,
                        existing.getStartDate(),
                        existing.getEndDate() == null ? LocalDate.MAX : existing.getEndDate()
                ));
    }

    private boolean overlaps(LocalDate leftStart, LocalDate leftEnd, LocalDate rightStart, LocalDate rightEnd) {
        return !leftStart.isAfter(rightEnd) && !rightStart.isAfter(leftEnd);
    }
}
