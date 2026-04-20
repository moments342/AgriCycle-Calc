package com.agricycle.backend.brcalc;

import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.record.OperationalItemCategory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class No2CalculationServiceTest {

    @Mock
    private BrCompiledInputService brCompiledInputService;

    @Mock
    private AmmoniaCalculationService ammoniaCalculationService;

    @Test
    void calculateShouldUseMineralAndOrganicNitrogenMinusAmmoniaLosses() {
        No2CalculationService service = new No2CalculationService(brCompiledInputService, ammoniaCalculationService);
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        BrCompiledInput compiledInput = new BrCompiledInput(
                recordId,
                UUID.randomUUID(),
                "Plot A",
                new BigDecimal("10"),
                UUID.randomUUID(),
                "Soy",
                LocalDate.of(2026, 2, 10),
                List.of(
                        compiledItem("urea", "Urea", "MINERAL_FERTILIZER", new BigDecimal("100")),
                        compiledItem("cattle-liquid-manure", "Cattle liquid manure", "MANURE", new BigDecimal("40")),
                        compiledItem("glyphosate", "Glyphosate", "PESTICIDE", null)
                ),
                List.of(),
                new BrCompiledInput.Summary(3, 3, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("140"), BigDecimal.ZERO, BigDecimal.ZERO)
        );
        AmmoniaCalculationResult ammoniaResult = new AmmoniaCalculationResult(
                recordId,
                ClimateCondition.TEMPERATE,
                new BigDecimal("6.800000"),
                "NORMAL",
                List.of(),
                new AmmoniaCalculationResult.Summary(2, 1, 1, new BigDecimal("140.000000"), new BigDecimal("15.900000"))
        );

        when(brCompiledInputService.getByOperationalRecord(ownerId, recordId)).thenReturn(compiledInput);
        when(ammoniaCalculationService.calculate(ownerId, recordId, ClimateCondition.TEMPERATE, new BigDecimal("6.8")))
                .thenReturn(ammoniaResult);

        No2CalculationResult result = service.calculate(ownerId, recordId, ClimateCondition.TEMPERATE, new BigDecimal("6.8"));

        assertThat(result.summary().mineralNitrogenKg()).isEqualByComparingTo("100.000000");
        assertThat(result.summary().organicNitrogenKg()).isEqualByComparingTo("40.000000");
        assertThat(result.summary().ammoniaLossKgNh3()).isEqualByComparingTo("15.900000");
        assertThat(result.summary().ammoniaLossKgN()).isEqualByComparingTo("13.094111");
        assertThat(result.summary().availableNitrogenKg()).isEqualByComparingTo("126.905889");
        assertThat(result.summary().emissionFactorKgNoxNPerKgN()).isEqualByComparingTo("0.012000");
        assertThat(result.summary().emissionsKgNo2()).isEqualByComparingTo("5.003717");
        assertThat(result.items()).hasSize(2);
        assertThat(result.items()).extracting(No2CalculationResult.No2CalculationItem::nitrogenOrigin)
                .containsExactly("MINERAL", "ORGANIC");
    }

    private BrCompiledInput.BrCompiledItem compiledItem(
            String catalogCode,
            String itemName,
            String catalogGroup,
            BigDecimal nitrogenKg
    ) {
        return new BrCompiledInput.BrCompiledItem(
                UUID.randomUUID(),
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "internal." + catalogCode,
                itemName,
                catalogCode,
                itemName,
                catalogGroup,
                "Sheet",
                BigDecimal.ONE,
                "kg",
                BigDecimal.ONE,
                "kg",
                BigDecimal.ONE,
                "kg/ha",
                BigDecimal.ONE,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                nitrogenKg,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
