package com.agricycle.backend.brcalc;

import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class No2CalculationService {

    private static final int SCALE = 6;
    private static final BigDecimal EF_NOX_N = new BigDecimal("0.012");
    private static final BigDecimal NO2_PER_N = new BigDecimal("46").divide(new BigDecimal("14"), SCALE, RoundingMode.HALF_UP);
    private static final BigDecimal N_PER_NH3 = new BigDecimal("14").divide(new BigDecimal("17"), SCALE, RoundingMode.HALF_UP);

    private final BrCompiledInputService brCompiledInputService;
    private final AmmoniaCalculationService ammoniaCalculationService;

    public No2CalculationService(
            BrCompiledInputService brCompiledInputService,
            AmmoniaCalculationService ammoniaCalculationService
    ) {
        this.brCompiledInputService = brCompiledInputService;
        this.ammoniaCalculationService = ammoniaCalculationService;
    }

    public No2CalculationResult calculate(UUID ownerId, UUID recordId, ClimateCondition climateCondition, BigDecimal soilPh) {
        BrCompiledInput compiledInput = brCompiledInputService.getByOperationalRecord(ownerId, recordId);
        AmmoniaCalculationResult ammoniaResult = ammoniaCalculationService.calculate(ownerId, recordId, climateCondition, soilPh);

        List<No2CalculationResult.No2CalculationItem> items = compiledInput.items().stream()
                .filter(item -> item.nitrogenKg() != null && item.nitrogenKg().compareTo(BigDecimal.ZERO) > 0)
                .map(item -> new No2CalculationResult.No2CalculationItem(
                        item.sourceItemId(),
                        item.catalogCode(),
                        item.itemName(),
                        item.catalogGroup(),
                        item.nitrogenKg(),
                        nitrogenOriginFor(item.catalogGroup())
                ))
                .toList();

        BigDecimal mineralNitrogen = sum(items.stream()
                .filter(item -> "MINERAL".equals(item.nitrogenOrigin()))
                .map(No2CalculationResult.No2CalculationItem::nitrogenAppliedKg)
                .toList());
        BigDecimal organicNitrogen = sum(items.stream()
                .filter(item -> "ORGANIC".equals(item.nitrogenOrigin()))
                .map(No2CalculationResult.No2CalculationItem::nitrogenAppliedKg)
                .toList());
        BigDecimal ammoniaLossKgNh3 = scale(ammoniaResult.summary().totalEmissionsKgNh3());
        BigDecimal ammoniaLossKgN = scale(ammoniaLossKgNh3.multiply(N_PER_NH3));
        BigDecimal availableNitrogen = scale(mineralNitrogen.add(organicNitrogen).subtract(ammoniaLossKgN));
        if (availableNitrogen.compareTo(BigDecimal.ZERO) < 0) {
            availableNitrogen = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal emissionsKgNo2 = scale(availableNitrogen.multiply(EF_NOX_N).multiply(NO2_PER_N));

        return new No2CalculationResult(
                compiledInput.sourceRecordId(),
                climateCondition,
                soilPh.setScale(SCALE, RoundingMode.HALF_UP),
                ammoniaResult.phClass(),
                items,
                new No2CalculationResult.Summary(
                        items.size(),
                        mineralNitrogen,
                        organicNitrogen,
                        ammoniaLossKgNh3,
                        ammoniaLossKgN,
                        availableNitrogen,
                        EF_NOX_N.setScale(SCALE, RoundingMode.HALF_UP),
                        emissionsKgNo2
                )
        );
    }

    private String nitrogenOriginFor(String catalogGroup) {
        return catalogGroup != null && "MANURE".equalsIgnoreCase(catalogGroup) ? "ORGANIC" : "MINERAL";
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return scale(values.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }
}
