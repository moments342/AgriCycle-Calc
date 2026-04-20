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
class AmmoniaCalculationServiceTest {

    @Mock
    private BrCompiledInputService brCompiledInputService;

    @Test
    void calculateShouldApplyWorkbookFactorTableAndFlagUnsupportedItems() {
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        AmmoniaCalculationService service = new AmmoniaCalculationService(brCompiledInputService);
        BrCompiledInput compiledInput = new BrCompiledInput(
                recordId,
                UUID.randomUUID(),
                "Plot A",
                new BigDecimal("10"),
                UUID.randomUUID(),
                "Soy",
                LocalDate.of(2026, 2, 10),
                List.of(
                        compiledItem(
                                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                                "corrective_and_fertilizer.urea",
                                "Urea",
                                "urea",
                                "Urea",
                                "MINERAL_FERTILIZER",
                                "Corrective and Fertilizers, kg",
                                new BigDecimal("250"),
                                "kg",
                                new BigDecimal("250"),
                                "kg",
                                new BigDecimal("25"),
                                "kg/ha",
                                new BigDecimal("250"),
                                null,
                                null,
                                new BigDecimal("100")
                        ),
                        compiledItem(
                                OperationalItemCategory.PESTICIDE,
                                "pesticide.glyphosate",
                                "Glyphosate",
                                "glyphosate",
                                "Glyphosate",
                                "PESTICIDE",
                                "Pesticides, kg",
                                new BigDecimal("20"),
                                "kg",
                                new BigDecimal("20"),
                                "kg",
                                new BigDecimal("2"),
                                "kg/ha",
                                new BigDecimal("20"),
                                null,
                                null,
                                null
                        )
                ),
                List.of(),
                new BrCompiledInput.Summary(2, 2, 0, new BigDecimal("270"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO)
        );

        when(brCompiledInputService.getByOperationalRecord(ownerId, recordId)).thenReturn(compiledInput);

        AmmoniaCalculationResult result = service.calculate(ownerId, recordId, ClimateCondition.TEMPERATE, new BigDecimal("6.8"));

        assertThat(result.phClass()).isEqualTo("NORMAL");
        assertThat(result.summary().supportedItems()).isEqualTo(1);
        assertThat(result.summary().unsupportedItems()).isEqualTo(1);
        assertThat(result.summary().totalNitrogenAppliedKg()).isEqualByComparingTo("100.000000");
        assertThat(result.summary().totalEmissionsKgNh3()).isEqualByComparingTo("15.900000");
        assertThat(result.items()).satisfiesExactly(
                item -> {
                    assertThat(item.ammoniaFactorGroup()).isEqualTo("UREA");
                    assertThat(item.emissionFactorGramsNh3PerKgN()).isEqualByComparingTo("159");
                    assertThat(item.emissionsKgNh3()).isEqualByComparingTo("15.900000");
                    assertThat(item.status()).isEqualTo("SUPPORTED");
                },
                item -> {
                    assertThat(item.status()).isEqualTo("UNSUPPORTED");
                    assertThat(item.note()).contains("not mapped");
                }
        );
    }

    private BrCompiledInput.BrCompiledItem compiledItem(
            OperationalItemCategory category,
            String internalKey,
            String itemName,
            String catalogCode,
            String catalogDisplayName,
            String catalogGroup,
            String catalogSourceSheet,
            BigDecimal originalQuantity,
            String originalUnit,
            BigDecimal normalizedQuantity,
            String normalizedUnit,
            BigDecimal quantityPerHectare,
            String quantityPerHectareUnit,
            BigDecimal estimatedMassKg,
            BigDecimal estimatedVolumeM3,
            BigDecimal activeIngredientKg,
            BigDecimal nitrogenKg
    ) {
        return new BrCompiledInput.BrCompiledItem(
                UUID.randomUUID(),
                category,
                internalKey,
                itemName,
                catalogCode,
                catalogDisplayName,
                catalogGroup,
                catalogSourceSheet,
                originalQuantity,
                originalUnit,
                normalizedQuantity,
                normalizedUnit,
                quantityPerHectare,
                quantityPerHectareUnit,
                estimatedMassKg,
                estimatedVolumeM3,
                activeIngredientKg,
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
