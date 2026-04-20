package com.agricycle.backend.brcalc;

public enum BrCalcModuleCode {
    AMMONIA("Emissions of Ammonia to the Air", true),
    FARMYARD_MANURE("Emissions from applied farmyard manure", false),
    VINASSE("Emissions from vinasse", false),
    NO2("Emissions of NO2 to the Air", true),
    NITRATE_LEACHING("Nitrate Leaching", false),
    N2O("Emissions of N2O to the air", false),
    PHOSPHORUS("Emissions of Phosphorus to the Water", false),
    FOSSIL_CO2("Release of Fossil CO2 after Liming", false),
    BIOMASS_BURNING("Emissions from Biomass Burning", false),
    CARBON_UPTAKE("Carbon Uptake", false),
    HEAVY_METALS("Emissions of Heavy Metals", false),
    PEST_LCI("Pesticides - PestLCI", false),
    LUC("LUC - BRLUC", false),
    SOLID_WASTES("Solid wastes", false);

    private final String displayName;
    private final boolean implemented;

    BrCalcModuleCode(String displayName, boolean implemented) {
        this.displayName = displayName;
        this.implemented = implemented;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isImplemented() {
        return implemented;
    }
}
