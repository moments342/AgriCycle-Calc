package com.agricycle.backend.brworkbook;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class BrWorkbookCatalogService {

    private final List<BrWorkbookField> fields;
    private final List<BrWorkbookSection> sections;
    private final List<BrWorkbookDependency> dependencies;

    public BrWorkbookCatalogService() {
        this.fields = loadFields();
        this.sections = loadSections();
        this.dependencies = loadDependencies();
    }

    public List<BrWorkbookField> findFields(String sheet, String section) {
        return fields.stream()
                .filter(field -> matches(field.sheet(), sheet))
                .filter(field -> matches(field.section(), section))
                .sorted(Comparator.comparing(BrWorkbookField::sheet)
                        .thenComparing(BrWorkbookField::section)
                        .thenComparing(BrWorkbookField::cell))
                .toList();
    }

    public List<BrWorkbookSection> findSections(String sheet) {
        return sections.stream()
                .filter(section -> matches(section.sheet(), sheet))
                .sorted(Comparator.comparing(BrWorkbookSection::sheet)
                        .thenComparingInt(BrWorkbookSection::startRow))
                .toList();
    }

    public List<BrWorkbookDependency> dependencies() {
        return dependencies;
    }

    public BrWorkbookField requireField(String fieldKey) {
        return fields.stream()
                .filter(field -> field.fieldKey().equals(fieldKey))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("BR workbook field not found: " + fieldKey));
    }

    private boolean matches(String actual, String expected) {
        return expected == null || expected.isBlank()
                || normalize(actual).equals(normalize(expected));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private List<BrWorkbookField> loadFields() {
        return readTsv("brworkbook/fields.tsv").stream()
                .skip(1)
                .map(columns -> new BrWorkbookField(
                        columns[0],
                        columns[1],
                        columns[2],
                        columns[3],
                        columns[4],
                        columns[5],
                        columns[6],
                        BrWorkbookFieldType.valueOf(columns[7]),
                        Boolean.parseBoolean(columns[8]),
                        Boolean.parseBoolean(columns[9]),
                        columns[10],
                        columns[11],
                        columns[12]
                ))
                .toList();
    }

    private List<BrWorkbookSection> loadSections() {
        return readTsv("brworkbook/sections.tsv").stream()
                .skip(1)
                .map(columns -> new BrWorkbookSection(
                        columns[0],
                        columns[1],
                        columns[2],
                        Integer.parseInt(columns[3]),
                        columns[4]
                ))
                .toList();
    }

    private List<BrWorkbookDependency> loadDependencies() {
        return readTsv("brworkbook/dependencies.tsv").stream()
                .skip(1)
                .map(columns -> new BrWorkbookDependency(
                        columns[0],
                        columns[1],
                        columns[2],
                        Integer.parseInt(columns[3]),
                        columns[4]
                ))
                .toList();
    }

    private List<String[]> readTsv(String resourcePath) {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(line -> line.split("\t", -1))
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load BR workbook resource: " + resourcePath, exception);
        }
    }
}
