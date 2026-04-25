package com.agricycle.backend.record;

import com.agricycle.backend.catalog.CatalogReference;
import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.brcalc.BrCalcRunRepository;
import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.crop.CropPeriodService;
import com.agricycle.backend.dashboard.CalculatedFlowRepository;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OperationalRecordService {

    private final OperationalRecordRepository operationalRecordRepository;
    private final PlotService plotService;
    private final CropPeriodService cropPeriodService;
    private final CatalogService catalogService;
    private final BrCalcRunRepository brCalcRunRepository;
    private final CalculatedFlowRepository calculatedFlowRepository;

    public OperationalRecordService(
            OperationalRecordRepository operationalRecordRepository,
            PlotService plotService,
            CropPeriodService cropPeriodService,
            CatalogService catalogService,
            BrCalcRunRepository brCalcRunRepository,
            CalculatedFlowRepository calculatedFlowRepository
    ) {
        this.operationalRecordRepository = operationalRecordRepository;
        this.plotService = plotService;
        this.cropPeriodService = cropPeriodService;
        this.catalogService = catalogService;
        this.brCalcRunRepository = brCalcRunRepository;
        this.calculatedFlowRepository = calculatedFlowRepository;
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
            List<CreateOperationalRecordItemInput> items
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
        items.stream()
                .map(this::validateAndBuildItem)
                .forEach(record::addItem);
        return operationalRecordRepository.save(record);
    }

    @Transactional
    public OperationalRecord update(
            UUID ownerId,
            UUID id,
            UUID plotId,
            UUID cropPeriodId,
            LocalDate applicationDate,
            String notes,
            List<CreateOperationalRecordItemInput> items
    ) {
        OperationalRecord record = getByIdOwnedBy(ownerId, id);
        Plot plot = plotService.getByIdOwnedBy(ownerId, plotId);
        CropPeriod cropPeriod = cropPeriodService.getByIdOwnedBy(ownerId, cropPeriodId);
        validateRecordShape(plot, cropPeriod, applicationDate, items);

        List<OperationalRecordItem> nextItems = items.stream()
                .map(this::validateAndBuildItem)
                .toList();
        record.update(plot, cropPeriod, applicationDate, notes);
        record.replaceItems(nextItems);
        markRunsStale(ownerId, id);
        return record;
    }

    private void validateRecordShape(
            Plot plot,
            CropPeriod cropPeriod,
            LocalDate applicationDate,
            List<CreateOperationalRecordItemInput> items
    ) {
        if (!cropPeriod.getPlot().getId().equals(plot.getId())) {
            throw new BadRequestException("Crop period does not belong to the informed plot");
        }
        if (!cropPeriod.includes(applicationDate)) {
            throw new BadRequestException("Application date must be inside the crop period range");
        }
        if (items == null || items.isEmpty()) {
            throw new BadRequestException("Operational record must include at least one item");
        }
    }

    private void markRunsStale(UUID ownerId, UUID operationalRecordId) {
        List<BrCalcRun> runs = brCalcRunRepository.findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerId(
                operationalRecordId,
                ownerId
        );
        runs.forEach(BrCalcRun::markStale);
        calculatedFlowRepository.deleteByOperationalRecordId(operationalRecordId);
    }

    private OperationalRecordItem validateAndBuildItem(CreateOperationalRecordItemInput input) {
        validateRequiredItemFields(input);
        validateOptionalNumericFields(input);

        CatalogReference catalogReference = catalogService.findCatalogReference(input.category(), input.catalogCode())
                .orElse(null);

        if (catalogService.requiresCatalog(input.category())) {
            if (input.catalogCode() == null || input.catalogCode().isBlank()) {
                throw new BadRequestException("Catalog code is required for category " + input.category().name());
            }
            if (catalogReference == null) {
                throw new BadRequestException("Catalog item not found for category " + input.category().name() + ": " + input.catalogCode());
            }
            if (!catalogReference.allowedUnits().contains(input.unit())) {
                throw new BadRequestException("Unit " + input.unit() + " is not allowed for catalog item " + catalogReference.code());
            }
        } else {
            if (input.catalogCode() != null && !input.catalogCode().isBlank()) {
                throw new BadRequestException("Catalog code is not supported for category " + input.category().name());
            }
            if (input.itemName() == null || input.itemName().isBlank()) {
                throw new BadRequestException("Item name is required for category " + input.category().name());
            }
            if (!input.category().getSuggestedUnits().contains(input.unit())) {
                throw new BadRequestException("Unit " + input.unit() + " is not allowed for category " + input.category().name());
            }
        }

        String resolvedItemName = catalogReference != null ? catalogReference.displayName() : input.itemName();
        String resolvedCatalogCode = catalogReference != null ? catalogReference.code() : null;
        java.math.BigDecimal resolvedCompositionNPercent = input.compositionNPercent() != null
                ? input.compositionNPercent()
                : catalogReference != null ? catalogReference.defaultCompositionNPercent() : null;
        java.math.BigDecimal resolvedCompositionP2o5Percent = input.compositionP2o5Percent() != null
                ? input.compositionP2o5Percent()
                : catalogReference != null ? catalogReference.defaultCompositionP2o5Percent() : null;
        java.math.BigDecimal resolvedCompositionK2oPercent = input.compositionK2oPercent() != null
                ? input.compositionK2oPercent()
                : catalogReference != null ? catalogReference.defaultCompositionK2oPercent() : null;

        return new OperationalRecordItem(
                input.category(),
                resolvedItemName,
                resolvedCatalogCode,
                input.quantity(),
                input.unit(),
                input.densityKgPerM3(),
                input.benefitTimeYears(),
                input.activeIngredientName(),
                input.activeIngredientConcentration(),
                resolvedCompositionNPercent,
                resolvedCompositionP2o5Percent,
                resolvedCompositionK2oPercent,
                input.reliabilityScore(),
                input.completenessScore(),
                input.temporalDifferenceScore(),
                input.geographicalDifferenceScore(),
                input.technologicalDifferenceScore(),
                input.notes()
        );
    }

    private void validateRequiredItemFields(CreateOperationalRecordItemInput input) {
        if (input.category() == null) {
            throw new BadRequestException("Item category is required");
        }
        if (input.quantity() == null || input.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Item quantity must be greater than zero");
        }
        if (input.unit() == null || input.unit().isBlank()) {
            throw new BadRequestException("Item unit is required");
        }
    }

    private void validateOptionalNumericFields(CreateOperationalRecordItemInput input) {
        validatePositive(input.densityKgPerM3(), "Density must be greater than zero");
        validatePositive(input.benefitTimeYears(), "Benefit time must be greater than zero");
        validatePercentage(input.activeIngredientConcentration(), "Active ingredient concentration must be between 0 and 100");
        validatePercentage(input.compositionNPercent(), "Nitrogen composition must be between 0 and 100");
        validatePercentage(input.compositionP2o5Percent(), "P2O5 composition must be between 0 and 100");
        validatePercentage(input.compositionK2oPercent(), "K2O composition must be between 0 and 100");
        validatePedigreeScore(input.reliabilityScore(), "Reliability score must be between 1 and 5");
        validatePedigreeScore(input.completenessScore(), "Completeness score must be between 1 and 5");
        validatePedigreeScore(input.temporalDifferenceScore(), "Temporal difference score must be between 1 and 5");
        validatePedigreeScore(input.geographicalDifferenceScore(), "Geographical difference score must be between 1 and 5");
        validatePedigreeScore(input.technologicalDifferenceScore(), "Technological difference score must be between 1 and 5");
    }

    private void validatePositive(BigDecimal value, String message) {
        if (value != null && value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException(message);
        }
    }

    private void validatePercentage(BigDecimal value, String message) {
        if (value != null && (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(new BigDecimal("100")) > 0)) {
            throw new BadRequestException(message);
        }
    }

    private void validatePedigreeScore(Integer value, String message) {
        if (value != null && (value < 1 || value > 5)) {
            throw new BadRequestException(message);
        }
    }

    public record CreateOperationalRecordItemInput(
            OperationalItemCategory category,
            String itemName,
            String catalogCode,
            java.math.BigDecimal quantity,
            String unit,
            java.math.BigDecimal densityKgPerM3,
            java.math.BigDecimal benefitTimeYears,
            String activeIngredientName,
            java.math.BigDecimal activeIngredientConcentration,
            java.math.BigDecimal compositionNPercent,
            java.math.BigDecimal compositionP2o5Percent,
            java.math.BigDecimal compositionK2oPercent,
            Integer reliabilityScore,
            Integer completenessScore,
            Integer temporalDifferenceScore,
            Integer geographicalDifferenceScore,
            Integer technologicalDifferenceScore,
            String notes
    ) {
    }
}
