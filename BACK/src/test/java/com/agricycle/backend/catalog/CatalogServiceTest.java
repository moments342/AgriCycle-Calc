package com.agricycle.backend.catalog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogServiceTest {

    private final CatalogService catalogService = new CatalogService();

    @Test
    void fertilizersShouldExposeWorkbookBackedTechnicalCatalog() {
        assertThat(catalogService.fertilizers()).hasSize(89);
        assertThat(catalogService.fertilizers())
                .extracting(TechnicalCatalogItem::displayName)
                .contains("Gypsum", "Urea", "Calcium (Ca)", "Affix");
        assertThat(catalogService.fertilizers())
                .filteredOn(item -> item.displayName().equals("Urea"))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.group()).isEqualTo("MINERAL_FERTILIZER");
                    assertThat(item.inventoryUnit()).isEqualTo("kg");
                    assertThat(item.sourceSheet()).isEqualTo("Corrective and Fertilizers, kg");
                });
    }

    @Test
    void pesticidesShouldExposeWorkbookBackedTechnicalCatalog() {
        assertThat(catalogService.pesticides()).hasSize(139);
        assertThat(catalogService.pesticides())
                .extracting(TechnicalCatalogItem::displayName)
                .contains("Glyphosate", "Atrazine", "Other pesticides");
        assertThat(catalogService.pesticides()).allSatisfy(item ->
                assertThat(item.group()).isEqualTo("PESTICIDE")
        );
    }

    @Test
    void operationsShouldParseInventoryUnitFromWorkbookLabels() {
        assertThat(catalogService.operations()).hasSize(45);
        assertThat(catalogService.operations())
                .filteredOn(item -> item.displayName().equals("Harvesting, forestry harvester, hours"))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.inventoryUnit()).isEqualTo("hours");
                    assertThat(item.allowedUnits()).containsExactly("hours");
                });
        assertThat(catalogService.operations())
                .filteredOn(item -> item.displayName().equals("Irrigation, drip, m3"))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.inventoryUnit()).isEqualTo("m3");
                    assertThat(item.allowedUnits()).containsExactly("m3");
                });
    }

    @Test
    void manuresShouldExposeAnimalSpecificCatalog() {
        assertThat(catalogService.manures()).hasSize(10);
        assertThat(catalogService.manures())
                .extracting(ManureCatalogItem::displayName)
                .contains("Cattle liquid manure", "Pig solid manure", "Laying hen litter");
        assertThat(catalogService.manures())
                .filteredOn(item -> item.displayName().equals("Cattle liquid manure"))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.animalType()).isEqualTo("CATTLE");
                    assertThat(item.inventoryUnit()).isEqualTo("m3");
                    assertThat(item.allowedUnits()).containsExactly("m3", "m3/ha", "kg", "kg/ha");
                });
    }

    @Test
    void fertilizersShouldExposeDefaultNutrientCompositionWhenWorkbookItemIsDeterministic() {
        assertThat(catalogService.fertilizers())
                .filteredOn(item -> item.displayName().equals("Urea"))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.defaultCompositionNPercent()).isEqualByComparingTo("46");
                    assertThat(item.defaultCompositionP2o5Percent()).isNull();
                    assertThat(item.defaultCompositionK2oPercent()).isNull();
                });
    }

    @Test
    void brModulesShouldReflectWorkbookCoverageAndPlaceholders() {
        assertThat(catalogService.brModules())
                .extracting(BrModuleDefinition::code, BrModuleDefinition::status)
                .contains(
                        org.assertj.core.groups.Tuple.tuple("AMMONIA", "SUPPORTED_BY_WORKBOOK"),
                        org.assertj.core.groups.Tuple.tuple("CARBON_UPTAKE", "SUPPORTED_BY_WORKBOOK"),
                        org.assertj.core.groups.Tuple.tuple("PEST_LCI", "PLACEHOLDER"),
                        org.assertj.core.groups.Tuple.tuple("LUC", "PLACEHOLDER"),
                        org.assertj.core.groups.Tuple.tuple("SOLID_WASTES", "PLACEHOLDER")
                );
    }
}
