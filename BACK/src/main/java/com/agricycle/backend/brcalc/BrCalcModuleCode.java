package com.agricycle.backend.brcalc;

public enum BrCalcModuleCode {
    AMMONIA("Emissions of Ammonia to the Air", true),
    FARMYARD_MANURE("Emissions from applied farmyard manure", true),
    VINASSE("Emissions from vinasse", true),
    NO2("Emissions of NO2 to the Air", true),
    NITRATE_LEACHING("Nitrate Leaching", true),
    N2O("Emissions of N2O to the air", true),
    PHOSPHORUS("Emissions of Phosphorus to the Water", true),
    FOSSIL_CO2("Release of Fossil CO2 after Liming", true),
    BIOMASS_BURNING("Emissions from Biomass Burning", true),
    CARBON_UPTAKE("Carbon Uptake", true),
    HEAVY_METALS("Emissions of Heavy Metals", true),
    PEST_LCI("Pesticides - PestLCI", true),
    LUC("LUC - BRLUC", true),
    SOLID_WASTES("Solid wastes", true);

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
