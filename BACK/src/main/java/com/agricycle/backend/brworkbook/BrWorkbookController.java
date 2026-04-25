package com.agricycle.backend.brworkbook;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/br-workbook")
@Tag(name = "BR Workbook")
public class BrWorkbookController {

    private final BrWorkbookCatalogService catalogService;

    public BrWorkbookController(BrWorkbookCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/fields")
    public List<BrWorkbookField> fields(
            @RequestParam(required = false) String sheet,
            @RequestParam(required = false) String section
    ) {
        return catalogService.findFields(sheet, section);
    }

    @GetMapping("/sections")
    public List<BrWorkbookSection> sections(@RequestParam(required = false) String sheet) {
        return catalogService.findSections(sheet);
    }

    @GetMapping("/dependencies")
    public List<BrWorkbookDependency> dependencies() {
        return catalogService.dependencies();
    }
}
