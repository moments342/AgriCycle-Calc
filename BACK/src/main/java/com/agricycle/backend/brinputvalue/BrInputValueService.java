package com.agricycle.backend.brinputvalue;

import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunRepository;
import com.agricycle.backend.brworkbook.BrWorkbookCatalogService;
import com.agricycle.backend.brworkbook.BrWorkbookField;
import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.dashboard.CalculatedFlowRepository;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.farm.FarmService;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BrInputValueService {

    private final BrInputValueRepository repository;
    private final FarmService farmService;
    private final PlotService plotService;
    private final CropPeriodService cropPeriodService;
    private final BrWorkbookCatalogService workbookCatalogService;
    private final BrCalcRunRepository brCalcRunRepository;
    private final CalculatedFlowRepository calculatedFlowRepository;

    public BrInputValueService(
            BrInputValueRepository repository,
            FarmService farmService,
            PlotService plotService,
            CropPeriodService cropPeriodService,
            BrWorkbookCatalogService workbookCatalogService,
            BrCalcRunRepository brCalcRunRepository,
            CalculatedFlowRepository calculatedFlowRepository
    ) {
        this.repository = repository;
        this.farmService = farmService;
        this.plotService = plotService;
        this.cropPeriodService = cropPeriodService;
        this.workbookCatalogService = workbookCatalogService;
        this.brCalcRunRepository = brCalcRunRepository;
        this.calculatedFlowRepository = calculatedFlowRepository;
    }

    @Transactional(readOnly = true)
    public List<BrInputValue> findValues(UUID ownerId, UUID farmId, UUID plotId, UUID cropPeriodId) {
        return repository.findByOwnerIdAndFarmIdAndPlotIdAndCropPeriodIdOrderByFieldKey(ownerId, farmId, plotId, cropPeriodId);
    }

    @Transactional(readOnly = true)
    public Map<String, String> valueMap(UUID ownerId, UUID farmId, UUID plotId, UUID cropPeriodId) {
        return findValues(ownerId, farmId, plotId, cropPeriodId).stream()
                .collect(Collectors.toMap(BrInputValue::getFieldKey, BrInputValue::getValue, (left, right) -> right, LinkedHashMap::new));
    }

    @Transactional
    public List<BrInputValue> upsertValues(UUID ownerId, UUID farmId, UUID plotId, UUID cropPeriodId, List<UpsertInput> inputs) {
        Farm farm = farmService.getByIdOwnedBy(ownerId, farmId);
        Plot plot = plotService.getByIdOwnedBy(ownerId, plotId);
        CropPeriod cropPeriod = cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId);
        if (!plot.getFarm().getId().equals(farm.getId())) {
            throw new BadRequestException("Plot does not belong to the informed farm");
        }
        if (!cropPeriod.getPlot().getId().equals(plot.getId())) {
            throw new BadRequestException("Crop period does not belong to the informed plot");
        }
        if (inputs == null || inputs.isEmpty()) {
            throw new BadRequestException("At least one BR input value is required");
        }

        Map<String, BrInputValue> existing = findValues(ownerId, farmId, plotId, cropPeriodId).stream()
                .collect(Collectors.toMap(BrInputValue::getFieldKey, Function.identity()));
        for (UpsertInput input : inputs) {
            BrWorkbookField field = validateInput(input);
            BrInputValue value = existing.get(input.fieldKey());
            if (value == null) {
                value = new BrInputValue(farm.getOwner(), farm, plot, cropPeriod, field.fieldKey(), input.value(), firstNonBlank(input.unit(), field.unit()), input.comment());
                existing.put(input.fieldKey(), value);
            } else {
                value.update(input.value(), firstNonBlank(input.unit(), field.unit()), input.comment());
            }
        }
        List<BrInputValue> savedValues = repository.saveAll(existing.values());
        markRunsStale(ownerId, plotId, cropPeriodId);
        return savedValues.stream()
                .filter(value -> inputs.stream().anyMatch(input -> input.fieldKey().equals(value.getFieldKey())))
                .sorted(java.util.Comparator.comparing(BrInputValue::getFieldKey))
                .toList();
    }

    private BrWorkbookField validateInput(UpsertInput input) {
        if (input.fieldKey() == null || input.fieldKey().isBlank()) {
            throw new BadRequestException("fieldKey is required");
        }
        BrWorkbookField field;
        try {
            field = workbookCatalogService.requireField(input.fieldKey());
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException(exception.getMessage());
        }
        if (field.calculated()) {
            throw new BadRequestException("Calculated workbook fields cannot be edited: " + input.fieldKey());
        }
        return field;
    }

    private void markRunsStale(UUID ownerId, UUID plotId, UUID cropPeriodId) {
        List<BrCalcRun> runs = brCalcRunRepository.findByOperationalRecordPlotIdAndOperationalRecordCropPeriodIdAndOperationalRecordPlotFarmOwnerId(
                plotId,
                cropPeriodId,
                ownerId
        );
        runs.forEach(run -> {
            run.markStale();
            calculatedFlowRepository.deleteByBrCalcRunId(run.getId());
        });
    }

    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    public record UpsertInput(String fieldKey, String value, String unit, String comment) {
    }
}
