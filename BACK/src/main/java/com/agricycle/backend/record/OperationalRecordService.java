package com.agricycle.backend.record;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OperationalRecordService {

    private final OperationalRecordRepository operationalRecordRepository;
    private final PlotService plotService;
    private final CropPeriodService cropPeriodService;

    public OperationalRecordService(
            OperationalRecordRepository operationalRecordRepository,
            PlotService plotService,
            CropPeriodService cropPeriodService
    ) {
        this.operationalRecordRepository = operationalRecordRepository;
        this.plotService = plotService;
        this.cropPeriodService = cropPeriodService;
    }

    @Transactional(readOnly = true)
    public List<OperationalRecord> findAll(UUID ownerId, UUID plotId, UUID cropPeriodId) {
        if (plotId != null && cropPeriodId != null) {
            return operationalRecordRepository.findByPlotIdAndCropPeriodIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(
                    plotId,
                    cropPeriodId,
                    ownerId
            );
        }
        if (plotId != null) {
            return operationalRecordRepository.findByPlotIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(plotId, ownerId);
        }
        if (cropPeriodId != null) {
            return operationalRecordRepository.findByCropPeriodIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(cropPeriodId, ownerId);
        }
        return operationalRecordRepository.findByPlotFarmOwnerIdOrderByApplicationDateDesc(ownerId);
    }

    @Transactional(readOnly = true)
    public OperationalRecord getByIdOwnedBy(UUID ownerId, UUID id) {
        return operationalRecordRepository.findByIdAndPlotFarmOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Operational record not found: " + id));
    }

    @Transactional
    public OperationalRecord create(
            UUID ownerId,
            UUID plotId,
            UUID cropPeriodId,
            LocalDate applicationDate,
            String notes,
            List<OperationalRecordItem> items
    ) {
        Plot plot = plotService.getByIdOwnedBy(ownerId, plotId);
        CropPeriod cropPeriod = cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId);
        if (!cropPeriod.getPlot().getId().equals(plot.getId())) {
            throw new BadRequestException("Crop period does not belong to the informed plot");
        }
        if (!cropPeriod.includes(applicationDate)) {
            throw new BadRequestException("Application date must be inside the crop period range");
        }
        if (items == null || items.isEmpty()) {
            throw new BadRequestException("Operational record must include at least one item");
        }

        OperationalRecord record = new OperationalRecord(plot, cropPeriod, applicationDate, notes);
        items.forEach(record::addItem);
        return operationalRecordRepository.save(record);
    }
}
