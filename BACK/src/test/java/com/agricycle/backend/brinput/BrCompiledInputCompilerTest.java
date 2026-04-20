package com.agricycle.backend.brinput;

import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.plot.PlotStatus;
import com.agricycle.backend.catalog.CatalogService;
import com.agricycle.backend.record.OperationalItemCategory;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordItem;
import com.agricycle.backend.user.AppUser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BrCompiledInputCompilerTest {

    private final BrCompiledInputCompiler compiler = new BrCompiledInputCompiler(new CatalogService());

    @Test
    void compileShouldNormalizePerHectareInputsAndDeriveMassAndNutrients() {
        OperationalRecord record = buildRecord();
        record.addItem(new OperationalRecordItem(
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "Urea 20-10-05",
                "urea",
                new BigDecimal("50"),
                "kg/ha",
                null,
                null,
                null,
                null,
                new BigDecimal("20"),
                new BigDecimal("10"),
                new BigDecimal("5"),
                5,
                4,
                3,
                2,
                1,
                "fertilizer input"
        ));

        BrCompiledInput compiledInput = compiler.compile(record);
        BrCompiledInput.BrCompiledItem item = compiledInput.items().getFirst();

        assertThat(item.internalKey()).isEqualTo("corrective_and_fertilizer.urea-20-10-05");
        assertThat(item.catalogCode()).isEqualTo("urea");
        assertThat(item.catalogDisplayName()).isEqualTo("Urea");
        assertThat(item.catalogGroup()).isEqualTo("MINERAL_FERTILIZER");
        assertThat(item.normalizedQuantity()).isEqualByComparingTo("500.000000");
        assertThat(item.normalizedUnit()).isEqualTo("kg");
        assertThat(item.quantityPerHectare()).isEqualByComparingTo("50.000000");
        assertThat(item.quantityPerHectareUnit()).isEqualTo("kg/ha");
        assertThat(item.estimatedMassKg()).isEqualByComparingTo("500.000000");
        assertThat(item.nitrogenKg()).isEqualByComparingTo("100.000000");
        assertThat(item.phosphorusPentoxideKg()).isEqualByComparingTo("50.000000");
        assertThat(item.potassiumOxideKg()).isEqualByComparingTo("25.000000");

        assertThat(compiledInput.summary().totalItems()).isEqualTo(1);
        assertThat(compiledInput.summary().matchedItems()).isEqualTo(1);
        assertThat(compiledInput.summary().unmatchedItems()).isEqualTo(0);
        assertThat(compiledInput.summary().nitrogenKg()).isEqualByComparingTo("100.000000");
        assertThat(compiledInput.categoryAggregates()).singleElement().satisfies(category -> {
            assertThat(category.category()).isEqualTo(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER);
            assertThat(category.itemCount()).isEqualTo(1);
            assertThat(category.normalizedTotals()).singleElement().satisfies(total -> {
                assertThat(total.unit()).isEqualTo("kg");
                assertThat(total.quantity()).isEqualByComparingTo("500.000000");
            });
        });
    }

    @Test
    void compileShouldUseDensityToDeriveVolumeMassAndActiveIngredient() {
        OperationalRecord record = buildRecord();
        record.addItem(new OperationalRecordItem(
                OperationalItemCategory.PESTICIDE,
                "Liquid Product",
                null,
                new BigDecimal("2"),
                "L/ha",
                new BigDecimal("800"),
                null,
                "Ingredient X",
                new BigDecimal("25"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ));

        BrCompiledInput compiledInput = compiler.compile(record);
        BrCompiledInput.BrCompiledItem item = compiledInput.items().getFirst();

        assertThat(item.catalogCode()).isNull();
        assertThat(item.normalizedQuantity()).isEqualByComparingTo("20.000000");
        assertThat(item.normalizedUnit()).isEqualTo("L");
        assertThat(item.quantityPerHectare()).isEqualByComparingTo("2.000000");
        assertThat(item.quantityPerHectareUnit()).isEqualTo("L/ha");
        assertThat(item.estimatedVolumeM3()).isEqualByComparingTo("0.020000");
        assertThat(item.estimatedMassKg()).isEqualByComparingTo("16.000000");
        assertThat(item.activeIngredientKg()).isEqualByComparingTo("4.000000");
        assertThat(compiledInput.summary().matchedItems()).isEqualTo(0);
        assertThat(compiledInput.summary().unmatchedItems()).isEqualTo(1);
        assertThat(compiledInput.summary().estimatedVolumeM3()).isEqualByComparingTo("0.020000");
        assertThat(compiledInput.summary().activeIngredientKg()).isEqualByComparingTo("4.000000");
    }

    @Test
    void compileShouldFallbackToCatalogNutrientCompositionWhenRecordOmitsPercentages() {
        OperationalRecord record = buildRecord();
        record.addItem(new OperationalRecordItem(
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "Urea",
                "urea",
                new BigDecimal("50"),
                "kg/ha",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ));

        BrCompiledInput compiledInput = compiler.compile(record);
        BrCompiledInput.BrCompiledItem item = compiledInput.items().getFirst();

        assertThat(item.catalogCode()).isEqualTo("urea");
        assertThat(item.estimatedMassKg()).isEqualByComparingTo("500.000000");
        assertThat(item.nitrogenKg()).isEqualByComparingTo("230.000000");
        assertThat(item.phosphorusPentoxideKg()).isNull();
        assertThat(item.potassiumOxideKg()).isNull();
    }

    @Test
    void compileShouldHandleLiquidManureInCubicMetersPerHectare() {
        OperationalRecord record = buildRecord();
        record.addItem(new OperationalRecordItem(
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER,
                "Cattle liquid manure",
                "cattle-liquid-manure",
                new BigDecimal("3"),
                "m3/ha",
                new BigDecimal("950"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ));

        BrCompiledInput compiledInput = compiler.compile(record);
        BrCompiledInput.BrCompiledItem item = compiledInput.items().getFirst();

        assertThat(item.catalogCode()).isEqualTo("cattle-liquid-manure");
        assertThat(item.normalizedQuantity()).isEqualByComparingTo("30.000000");
        assertThat(item.normalizedUnit()).isEqualTo("m3");
        assertThat(item.quantityPerHectare()).isEqualByComparingTo("3.000000");
        assertThat(item.quantityPerHectareUnit()).isEqualTo("m3/ha");
        assertThat(item.estimatedVolumeM3()).isEqualByComparingTo("30.000000");
        assertThat(item.estimatedMassKg()).isEqualByComparingTo("28500.000000");
        assertThat(compiledInput.summary().estimatedVolumeM3()).isEqualByComparingTo("30.000000");
        assertThat(compiledInput.summary().estimatedMassKg()).isEqualByComparingTo("28500.000000");
    }

    private OperationalRecord buildRecord() {
        AppUser owner = new AppUser("Ana", "ana@example.com", "{bcrypt}secret");
        Farm farm = new Farm(owner, "Farm 1", "MT", new BigDecimal("100"), new BigDecimal("80"));
        Plot plot = new Plot(farm, "Plot A", new BigDecimal("10"), PlotStatus.ACTIVE);
        CropPeriod cropPeriod = new CropPeriod(plot, "Soy", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);
        return new OperationalRecord(plot, cropPeriod, LocalDate.of(2026, 2, 10), "compiled input");
    }
}
