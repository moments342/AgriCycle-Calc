package com.agricycle.backend.record;

import java.util.List;

public enum OperationalItemCategory {
    ENVIRONMENTAL_AND_PROPAGATION("Inputs from Environmental & Seeds", List.of("kg", "ha", "m3", "MJ", "p")),
    CORRECTIVE_AND_FERTILIZER("Correctives and Fertilizers", List.of("kg", "kg/ha")),
    SUGARCANE_RESIDUE("Sugarcane Agro-industrial Residue", List.of("kg", "m3", "%")),
    PESTICIDE("Pesticide", List.of("kg", "kg/ha", "L", "L/ha")),
    ADJUVANT("Adjuvant", List.of("kg", "kg/ha", "L", "L/ha")),
    PACKAGING("Packaging", List.of("kg")),
    TREATED_WATER("Treated Water", List.of("kg", "m3")),
    ELECTRICITY_AND_HEAT("Electricity and Heat", List.of("kWh", "MJ")),
    AGRICULTURAL_OPERATION("Agricultural Operation", List.of("ha", "hours", "m3", "p")),
    DRYING("Drying", List.of("L")),
    VEHICLE_FUEL("Vehicle Fuel", List.of("kg", "L"));

    private final String displayName;
    private final List<String> suggestedUnits;

    OperationalItemCategory(String displayName, List<String> suggestedUnits) {
        this.displayName = displayName;
        this.suggestedUnits = suggestedUnits;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getSuggestedUnits() {
        return suggestedUnits;
    }
}
