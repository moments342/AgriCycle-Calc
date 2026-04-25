package com.agricycle.backend.plot;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.farm.FarmService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PlotService {

    private final PlotRepository plotRepository;
    private final FarmService farmService;

    public PlotService(PlotRepository plotRepository, FarmService farmService) {
        this.plotRepository = plotRepository;
        this.farmService = farmService;
    }

    @Transactional(readOnly = true)
    public List<Plot> findAll(UUID ownerId, UUID farmId) {
        if (farmId != null) {
            return plotRepository.findByFarmIdAndFarmOwnerId(farmId, ownerId);
        }
        return plotRepository.findByFarmOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public Plot getByIdOwnedBy(UUID ownerId, UUID id) {
        return plotRepository.findByIdAndFarmOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Plot not found: " + id));
    }

    @Transactional
    public Plot getByIdOwnedByForUpdate(UUID ownerId, UUID id) {
        return plotRepository.lockByIdAndFarmOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Plot not found: " + id));
    }

    @Transactional
    public Plot create(UUID ownerId, UUID farmId, String name, BigDecimal areaHectares, PlotStatus status) {
        Farm farm = farmService.getByIdOwnedByForUpdate(ownerId, farmId);
        BigDecimal totalAllocatedArea = plotRepository.sumAreaHectaresByFarmId(farmId);
        BigDecimal totalAreaAfterCreation = totalAllocatedArea.add(areaHectares);
        if (totalAreaAfterCreation.compareTo(farm.getTotalAreaHectares()) > 0) {
            throw new BadRequestException("Total plot area cannot exceed farm total area");
        }
        return plotRepository.save(new Plot(farm, name, areaHectares, status));
    }

    @Transactional
    public Plot update(UUID ownerId, UUID id, String name, BigDecimal areaHectares, PlotStatus status) {
        Plot plot = getByIdOwnedByForUpdate(ownerId, id);
        Farm farm = farmService.getByIdOwnedByForUpdate(ownerId, plot.getFarm().getId());
        BigDecimal totalAllocatedArea = plotRepository.sumAreaHectaresByFarmId(farm.getId());
        BigDecimal totalAreaAfterUpdate = totalAllocatedArea.subtract(plot.getAreaHectares()).add(areaHectares);
        if (totalAreaAfterUpdate.compareTo(farm.getTotalAreaHectares()) > 0) {
            throw new BadRequestException("Total plot area cannot exceed farm total area");
        }
        plot.update(name, areaHectares, status);
        return plot;
    }
}
