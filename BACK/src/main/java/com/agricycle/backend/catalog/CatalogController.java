package com.agricycle.backend.catalog;

import com.agricycle.backend.record.OperationalItemCategory;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/catalogs")
@Tag(name = "Catalogs")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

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

    @GetMapping("/fertilizers")
    public List<TechnicalCatalogItem> fertilizers() {
        return catalogService.fertilizers();
    }

    @GetMapping("/pesticides")
    public List<TechnicalCatalogItem> pesticides() {
        return catalogService.pesticides();
    }

    @GetMapping("/operations")
    public List<TechnicalCatalogItem> operations() {
        return catalogService.operations();
    }

    @GetMapping("/manures")
    public List<ManureCatalogItem> manures() {
        return catalogService.manures();
    }

    @GetMapping("/br-modules")
    public List<BrModuleDefinition> brModules() {
        return catalogService.brModules();
    }

    public record ItemCategoryResponse(
            String code,
            String displayName,
            List<String> suggestedUnits
    ) {
    }
}
