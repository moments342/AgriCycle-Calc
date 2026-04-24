package com.agricycle.backend.catalog;

import com.agricycle.backend.record.OperationalItemCategory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class CatalogService {

    private static final String LCI_WORKBOOK = "ICV AgriCycle - BR-LCI - Input datas.xlsx";
    private static final String CALC_WORKBOOK = "ICV AgriCycle - BR-Calc.xlsx";
    private static final Map<String, NutrientProfile> FERTILIZER_NUTRIENT_PROFILES = Map.ofEntries(
            Map.entry("ammonium-nitrate-an", new NutrientProfile(new BigDecimal("33"), null, null)),
            Map.entry("ammonium-phosphate-ap", new NutrientProfile(new BigDecimal("16"), new BigDecimal("20"), null)),
            Map.entry("ammonium-sulphate-as", new NutrientProfile(new BigDecimal("21"), null, null)),
            Map.entry("anhydrous-ammonia", new NutrientProfile(new BigDecimal("82"), null, null)),
            Map.entry("aqua-ammonia", new NutrientProfile(new BigDecimal("24"), null, null)),
            Map.entry("calcium-ammonium-nitrate-can", new NutrientProfile(new BigDecimal("27"), null, null)),
            Map.entry("calcium-nitrate", new NutrientProfile(new BigDecimal("15.5"), null, null)),
            Map.entry("di-ammonium-phosphate-dap", new NutrientProfile(new BigDecimal("18"), new BigDecimal("46"), null)),
            Map.entry("magnesium-ammonium-nitrate", new NutrientProfile(new BigDecimal("27"), null, null)),
            Map.entry("mono-ammonium-phosphate-map", new NutrientProfile(new BigDecimal("11"), new BigDecimal("52"), null)),
            Map.entry("potassium-nitrate", new NutrientProfile(new BigDecimal("13"), null, new BigDecimal("46"))),
            Map.entry("sodium-nitrate", new NutrientProfile(new BigDecimal("16"), null, null)),
            Map.entry("urea", new NutrientProfile(new BigDecimal("46"), null, null)),
            Map.entry("urea-ammonium-nitrate-uan", new NutrientProfile(new BigDecimal("32"), null, null)),
            Map.entry("urea-ammonium-sulphate-uas", new NutrientProfile(new BigDecimal("28"), null, null))
    );

    private final List<TechnicalCatalogItem> fertilizers;
    private final List<TechnicalCatalogItem> pesticides;
    private final List<TechnicalCatalogItem> operations;
    private final List<TechnicalCatalogItem> environmentalAndPropagation;
    private final List<TechnicalCatalogItem> sugarcaneResidues;
    private final List<TechnicalCatalogItem> adjuvants;
    private final List<TechnicalCatalogItem> packaging;
    private final List<TechnicalCatalogItem> treatedWater;
    private final List<TechnicalCatalogItem> electricityAndHeat;
    private final List<TechnicalCatalogItem> drying;
    private final List<TechnicalCatalogItem> vehicleFuels;
    private final List<ManureCatalogItem> manures;
    private final List<BrModuleDefinition> brModules;

    public CatalogService() {
        this.fertilizers = loadTechnicalCatalog(
                "catalog/fertilizers.csv",
                "Corrective and Fertilizers, kg",
                LCI_WORKBOOK,
                OperationalItemCategory.CORRECTIVE_AND_FERTILIZER.getSuggestedUnits(),
                "kg",
                "CORRECTIVE_AND_FERTILIZER"
        );
        this.pesticides = loadTechnicalCatalog(
                "catalog/pesticides.txt",
                "Pesticides, kg",
                LCI_WORKBOOK,
                OperationalItemCategory.PESTICIDE.getSuggestedUnits(),
                "kg",
                "PESTICIDE"
        );
        this.operations = loadTechnicalCatalogWithParsedUnit(
                "catalog/operations.txt",
                "Agricultural Operations",
                LCI_WORKBOOK,
                OperationalItemCategory.AGRICULTURAL_OPERATION.getSuggestedUnits()
        );
        this.environmentalAndPropagation = loadLciCatalog(
                "catalog/environmental-propagation.txt",
                OperationalItemCategory.ENVIRONMENTAL_AND_PROPAGATION,
                "Inputs from Environmental & See"
        );
        this.sugarcaneResidues = loadLciCatalog(
                "catalog/sugarcane-residues.txt",
                OperationalItemCategory.SUGARCANE_RESIDUE,
                "Sugarcane agro-industrial resid"
        );
        this.adjuvants = loadLciCatalog(
                "catalog/adjuvants.txt",
                OperationalItemCategory.ADJUVANT,
                "Adjuvants, kg"
        );
        this.packaging = loadLciCatalog(
                "catalog/packaging.txt",
                OperationalItemCategory.PACKAGING,
                "Packaging, kg"
        );
        this.treatedWater = loadLciCatalog(
                "catalog/treated-water.txt",
                OperationalItemCategory.TREATED_WATER,
                "Treated water, kg"
        );
        this.electricityAndHeat = loadLciCatalog(
                "catalog/electricity-heat.txt",
                OperationalItemCategory.ELECTRICITY_AND_HEAT,
                "Electricity and heat, kWh"
        );
        this.drying = loadLciCatalog(
                "catalog/drying.txt",
                OperationalItemCategory.DRYING,
                "Drying, L of evaporated water"
        );
        this.vehicleFuels = loadLciCatalog(
                "catalog/vehicle-fuels.txt",
                OperationalItemCategory.VEHICLE_FUEL,
                "Vehicle fuels, kg"
        );
        this.manures = loadManures("catalog/manures.csv");
        this.brModules = List.of(
                new BrModuleDefinition("AMMONIA", "Emissions of Ammonia to the Air", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions of Ammonia to the Air"),
                new BrModuleDefinition("FARMYARD_MANURE", "Emissions from applied farmyard manure", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions from applied farmyard"),
                new BrModuleDefinition("VINASSE", "Emissions from vinasse", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions from vinasse - Nemece"),
                new BrModuleDefinition("NO2", "Emissions of NO2 to the Air", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions of NO2 to the Air - W"),
                new BrModuleDefinition("NITRATE_LEACHING", "Nitrate Leaching", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Nitrate Leaching - The SQCB-NO3"),
                new BrModuleDefinition("N2O", "Emissions of N2O to the air", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions of N2O to the air - T"),
                new BrModuleDefinition("PHOSPHORUS", "Emissions of Phosphorus to the Water", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions of Phosphorus to the "),
                new BrModuleDefinition("FOSSIL_CO2", "Release of Fossil CO2 after Liming", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Release of Fossil CO2 after Lim"),
                new BrModuleDefinition("BIOMASS_BURNING", "Emissions from Biomass Burning", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions from Biomass Burning "),
                new BrModuleDefinition("CARBON_UPTAKE", "Carbon Uptake", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Carbon Uptake - WFLDB 2019"),
                new BrModuleDefinition("HEAVY_METALS", "Emissions of Heavy Metals", "SUPPORTED_BY_WORKBOOK", CALC_WORKBOOK, "Emissions of Heavy Metals to Ag"),
                new BrModuleDefinition("PEST_LCI", "Pesticides - PestLCI", "PLACEHOLDER", CALC_WORKBOOK, "Pesticides - PestLCI"),
                new BrModuleDefinition("LUC", "LUC - BRLUC", "PLACEHOLDER", CALC_WORKBOOK, "LUC - BRLUC"),
                new BrModuleDefinition("SOLID_WASTES", "Solid wastes", "PLACEHOLDER", CALC_WORKBOOK, "Solid wastes")
        );
    }

    public List<TechnicalCatalogItem> fertilizers() {
        return fertilizers;
    }

    public List<TechnicalCatalogItem> pesticides() {
        return pesticides;
    }

    public List<TechnicalCatalogItem> operations() {
        return operations;
    }

    public List<TechnicalCatalogItem> environmentalAndPropagation() {
        return environmentalAndPropagation;
    }

    public List<TechnicalCatalogItem> sugarcaneResidues() {
        return sugarcaneResidues;
    }

    public List<TechnicalCatalogItem> adjuvants() {
        return adjuvants;
    }

    public List<TechnicalCatalogItem> packaging() {
        return packaging;
    }

    public List<TechnicalCatalogItem> treatedWater() {
        return treatedWater;
    }

    public List<TechnicalCatalogItem> electricityAndHeat() {
        return electricityAndHeat;
    }

    public List<TechnicalCatalogItem> drying() {
        return drying;
    }

    public List<TechnicalCatalogItem> vehicleFuels() {
        return vehicleFuels;
    }

    public List<ManureCatalogItem> manures() {
        return manures;
    }

    public List<BrModuleDefinition> brModules() {
        return brModules;
    }

    public boolean requiresCatalog(OperationalItemCategory category) {
        return switch (category) {
            case ENVIRONMENTAL_AND_PROPAGATION,
                 CORRECTIVE_AND_FERTILIZER,
                 SUGARCANE_RESIDUE,
                 PESTICIDE,
                 ADJUVANT,
                 PACKAGING,
                 TREATED_WATER,
                 ELECTRICITY_AND_HEAT,
                 AGRICULTURAL_OPERATION,
                 DRYING,
                 VEHICLE_FUEL -> true;
        };
    }

    public Optional<CatalogReference> findCatalogReference(OperationalItemCategory category, String catalogCode) {
        if (catalogCode == null || catalogCode.isBlank()) {
            return Optional.empty();
        }

        return switch (category) {
            case CORRECTIVE_AND_FERTILIZER -> findFertilizerReference(catalogCode)
                    .or(() -> findManureReference(catalogCode));
            case PESTICIDE -> pesticides.stream()
                    .filter(item -> item.code().equals(catalogCode))
                    .findFirst()
                    .map(this::toReference);
            case AGRICULTURAL_OPERATION -> operations.stream()
                    .filter(item -> item.code().equals(catalogCode))
                    .findFirst()
                    .map(this::toReference);
            case ENVIRONMENTAL_AND_PROPAGATION -> findTechnicalReference(environmentalAndPropagation, catalogCode);
            case SUGARCANE_RESIDUE -> findTechnicalReference(sugarcaneResidues, catalogCode);
            case ADJUVANT -> findTechnicalReference(adjuvants, catalogCode);
            case PACKAGING -> findTechnicalReference(packaging, catalogCode);
            case TREATED_WATER -> findTechnicalReference(treatedWater, catalogCode);
            case ELECTRICITY_AND_HEAT -> findTechnicalReference(electricityAndHeat, catalogCode);
            case DRYING -> findTechnicalReference(drying, catalogCode);
            case VEHICLE_FUEL -> findTechnicalReference(vehicleFuels, catalogCode);
            default -> Optional.empty();
        };
    }

    private List<TechnicalCatalogItem> loadTechnicalCatalog(
            String resourcePath,
            String sourceSheet,
            String sourceWorkbook,
            List<String> allowedUnits,
            String inventoryUnit,
            String defaultGroup
    ) {
        return readLines(resourcePath).stream()
                .map(line -> parseCatalogLine(line, defaultGroup))
                .map(parts -> new TechnicalCatalogItem(
                        slugify(parts[1]),
                        parts[1],
                        parts[0],
                        inventoryUnit,
                        allowedUnits,
                        nutrientProfileFor(slugify(parts[1])).nitrogenPercent(),
                        nutrientProfileFor(slugify(parts[1])).phosphorusPentoxidePercent(),
                        nutrientProfileFor(slugify(parts[1])).potassiumOxidePercent(),
                        sourceWorkbook,
                        sourceSheet
                ))
                .toList();
    }

    private List<TechnicalCatalogItem> loadTechnicalCatalogWithParsedUnit(
            String resourcePath,
            String sourceSheet,
            String sourceWorkbook,
            List<String> allowedUnits
    ) {
        return readLines(resourcePath).stream()
                .map(displayName -> {
                    String inventoryUnit = parseOperationUnit(displayName);
                    return new TechnicalCatalogItem(
                        slugify(displayName),
                        displayName,
                        "OPERATION",
                        inventoryUnit,
                        allowedUnitsForOperation(allowedUnits, inventoryUnit),
                        null,
                        null,
                        null,
                        sourceWorkbook,
                        sourceSheet
                    );
                })
                .toList();
    }

    private List<TechnicalCatalogItem> loadLciCatalog(
            String resourcePath,
            OperationalItemCategory category,
            String sourceSheet
    ) {
        return readLines(resourcePath).stream()
                .map(line -> line.split("\\|", 3))
                .filter(parts -> parts.length == 3)
                .map(parts -> new TechnicalCatalogItem(
                        slugify(parts[2]),
                        parts[2],
                        parts[0],
                        parts[1],
                        allowedUnitsForCategory(category, parts[1]),
                        null,
                        null,
                        null,
                        LCI_WORKBOOK,
                        sourceSheet
                ))
                .toList();
    }

    private List<ManureCatalogItem> loadManures(String resourcePath) {
        return readLines(resourcePath).stream()
                .map(line -> line.split("\\|", 4))
                .filter(parts -> parts.length == 4)
                .map(parts -> new ManureCatalogItem(
                        slugify(parts[2]),
                        parts[0],
                        parts[1],
                        parts[2],
                        parts[3],
                        allowedUnitsForManure(parts[3]),
                        null,
                        null,
                        null,
                        CALC_WORKBOOK,
                        "Emissions from applied farmyard"
                ))
                .toList();
    }

    private Optional<CatalogReference> findFertilizerReference(String catalogCode) {
        return fertilizers.stream()
                .filter(item -> item.code().equals(catalogCode))
                .findFirst()
                .map(this::toReference);
    }

    private Optional<CatalogReference> findManureReference(String catalogCode) {
        return manures.stream()
                .filter(item -> item.code().equals(catalogCode))
                .findFirst()
                .map(item -> new CatalogReference(
                        item.code(),
                        item.displayName(),
                        "MANURE",
                        item.inventoryUnit(),
                        item.allowedUnits(),
                        item.defaultCompositionNPercent(),
                        item.defaultCompositionP2o5Percent(),
                        item.defaultCompositionK2oPercent(),
                        item.sourceWorkbook(),
                        item.sourceSheet()
                ));
    }

    private Optional<CatalogReference> findTechnicalReference(List<TechnicalCatalogItem> items, String catalogCode) {
        return items.stream()
                .filter(item -> item.code().equals(catalogCode))
                .findFirst()
                .map(this::toReference);
    }

    private List<String> readLines(String resourcePath) {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isBlank())
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load catalog resource: " + resourcePath, exception);
        }
    }

    private String[] parseCatalogLine(String line, String defaultGroup) {
        String[] parts = line.split("\\|", 2);
        if (parts.length == 2) {
            return parts;
        }
        return new String[]{defaultGroup, line};
    }

    private String parseOperationUnit(String displayName) {
        int separatorIndex = displayName.lastIndexOf(',');
        if (separatorIndex < 0 || separatorIndex == displayName.length() - 1) {
            return "ha";
        }
        return displayName.substring(separatorIndex + 1).trim();
    }

    private List<String> allowedUnitsForManure(String inventoryUnit) {
        return "m3".equalsIgnoreCase(inventoryUnit)
                ? List.of("m3", "m3/ha", "kg", "kg/ha")
                : List.of("kg", "kg/ha", "m3", "m3/ha");
    }

    private List<String> allowedUnitsForOperation(List<String> categoryUnits, String inventoryUnit) {
        String normalizedInventoryUnit = inventoryUnit.trim().toLowerCase(Locale.ROOT);
        return categoryUnits.stream()
                .filter(unit -> unit.equalsIgnoreCase(normalizedInventoryUnit))
                .findFirst()
                .map(List::of)
                .orElseGet(() -> List.of(inventoryUnit));
    }

    private List<String> allowedUnitsForCategory(OperationalItemCategory category, String inventoryUnit) {
        String normalizedInventoryUnit = inventoryUnit.trim().toLowerCase(Locale.ROOT);
        List<String> matchingUnits = category.getSuggestedUnits().stream()
                .filter(unit -> unit.equalsIgnoreCase(normalizedInventoryUnit))
                .toList();
        return matchingUnits.isEmpty() ? List.of(inventoryUnit) : matchingUnits;
    }

    private NutrientProfile nutrientProfileFor(String catalogCode) {
        return FERTILIZER_NUTRIENT_PROFILES.getOrDefault(catalogCode, NutrientProfile.EMPTY);
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return normalized
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "")
                .replaceAll("-{2,}", "-");
    }

    private CatalogReference toReference(TechnicalCatalogItem item) {
        return new CatalogReference(
                item.code(),
                item.displayName(),
                item.group(),
                item.inventoryUnit(),
                item.allowedUnits(),
                item.defaultCompositionNPercent(),
                item.defaultCompositionP2o5Percent(),
                item.defaultCompositionK2oPercent(),
                item.sourceWorkbook(),
                item.sourceSheet()
        );
    }

    private record NutrientProfile(
            BigDecimal nitrogenPercent,
            BigDecimal phosphorusPentoxidePercent,
            BigDecimal potassiumOxidePercent
    ) {
        private static final NutrientProfile EMPTY = new NutrientProfile(null, null, null);
    }
}
