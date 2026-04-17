package com.agricycle.backend.catalog;

import com.agricycle.backend.record.OperationalItemCategory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/catalogs")
public class CatalogController {

    @GetMapping("/item-categories")
    public List<ItemCategoryResponse> itemCategories() {
        return Arrays.stream(OperationalItemCategory.values())
                .map(category -> new ItemCategoryResponse(
                        category.name(),
                        category.getDisplayName(),
                        category.getSuggestedUnits()
                ))
                .toList();
    }

    @GetMapping("/br-modules")
    public List<BrModuleResponse> brModules() {
        return List.of(
                new BrModuleResponse("AMMONIA", "Emissions of Ammonia to the Air", "PLANNED"),
                new BrModuleResponse("FARMYARD_MANURE", "Emissions from applied farmyard manure", "PLANNED"),
                new BrModuleResponse("VINASSE", "Emissions from vinasse", "PLANNED"),
                new BrModuleResponse("NO2", "Emissions of NO2 to the Air", "PLANNED"),
                new BrModuleResponse("NITRATE_LEACHING", "Nitrate Leaching", "PLANNED"),
                new BrModuleResponse("N2O", "Emissions of N2O to the air", "PLANNED"),
                new BrModuleResponse("PHOSPHORUS", "Emissions of Phosphorus to the Water", "PLANNED"),
                new BrModuleResponse("FOSSIL_CO2", "Release of Fossil CO2 after Liming", "PLANNED"),
                new BrModuleResponse("BIOMASS_BURNING", "Emissions from Biomass Burning", "PLANNED"),
                new BrModuleResponse("HEAVY_METALS", "Emissions of Heavy Metals", "PLANNED")
        );
    }

    public record ItemCategoryResponse(
            String code,
            String displayName,
            List<String> suggestedUnits
    ) {
    }

    public record BrModuleResponse(
            String code,
            String displayName,
            String status
    ) {
    }
}
