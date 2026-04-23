package com.agricycle.backend.lci;

import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.record.OperationalItemCategory;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class LciProjectionCatalog {

    private final List<TechnosphereCategoryDefinition> technosphereCategories;
    private final Map<OperationalItemCategory, TechnosphereCategoryDefinition> technosphereCategoriesByCode;
    private final List<BiosphereModuleDefinition> biosphereModules;

    public LciProjectionCatalog(ObjectMapper objectMapper) {
        this.technosphereCategories = loadList(
                objectMapper,
                "lci/technosphere-categories.json",
                new TypeReference<>() {
                }
        );
        this.technosphereCategoriesByCode = new EnumMap<>(OperationalItemCategory.class);
        technosphereCategories.forEach(definition -> technosphereCategoriesByCode.put(definition.categoryCode(), definition));
        this.biosphereModules = loadList(
                objectMapper,
                "lci/biosphere-modules.json",
                new TypeReference<>() {
                }
        );
    }

    public List<TechnosphereCategoryDefinition> technosphereCategories() {
        return technosphereCategories;
    }

    public TechnosphereCategoryDefinition findTechnosphereCategory(OperationalItemCategory category) {
        return technosphereCategoriesByCode.get(category);
    }

    public List<BiosphereModuleDefinition> biosphereModules() {
        return biosphereModules;
    }

    private <T> List<T> loadList(
            ObjectMapper objectMapper,
            String resourcePath,
            TypeReference<List<T>> typeReference
    ) {
        try (InputStream inputStream = new ClassPathResource(resourcePath).getInputStream()) {
            return objectMapper.readValue(inputStream, typeReference);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load LCI projection catalog resource: " + resourcePath, exception);
        }
    }

    public record TechnosphereCategoryDefinition(
            OperationalItemCategory categoryCode,
            String displayName,
            String workbookName,
            String workbookSheetName,
            LciProjectionStatus projectionStatus
    ) {
    }

    public record BiosphereModuleDefinition(
            BrCalcModuleCode moduleCode,
            String moduleDisplayName,
            String workbookName,
            String workbookSheetName,
            LciProjectionStatus projectionStatus,
            String note
    ) {
    }
}
