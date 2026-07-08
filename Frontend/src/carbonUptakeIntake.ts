export type CulturaFcrCarbonUptake =
  | "ALFAFA"
  | "BARLEY"
  | "BEANS_AND_PULSES"
  | "GENERIC_GRAINS"
  | "GENERIC_VALUE"
  | "GRASS_CLOVER_MIXTURES"
  | "MAIZE"
  | "MILLET"
  | "N_FIXING_FORAGES"
  | "NON_LEGUME_HAY"
  | "NON_N_FIXING_GORAGES"
  | "OATS"
  | "PEANUTS"
  | "PERENNIAL_GRASSES"
  | "POTATOES_AND_TUBERS"
  | "RICE"
  | "RYE"
  | "SORGHUM"
  | "SOYBEANS"
  | "SPRING_WHEAT"
  | "WINTER_WHEAT";

export const CULTURAS_FCR_CARBON_UPTAKE: Array<{ value: CulturaFcrCarbonUptake; label: string }> = [
  { value: "ALFAFA", label: "Alfafa" },
  { value: "BARLEY", label: "Barley" },
  { value: "BEANS_AND_PULSES", label: "Beans and Pulses" },
  { value: "GENERIC_GRAINS", label: "Generic grains" },
  { value: "GENERIC_VALUE", label: "Generic value" },
  { value: "GRASS_CLOVER_MIXTURES", label: "Grass-Clover Mixtures" },
  { value: "MAIZE", label: "Maize" },
  { value: "MILLET", label: "Millet" },
  { value: "N_FIXING_FORAGES", label: "N-fixing forages" },
  { value: "NON_LEGUME_HAY", label: "Non-legume hay" },
  { value: "NON_N_FIXING_GORAGES", label: "Non-N-fixing gorages" },
  { value: "OATS", label: "Oats" },
  { value: "PEANUTS", label: "Peanuts" },
  { value: "PERENNIAL_GRASSES", label: "Perennial grasses" },
  { value: "POTATOES_AND_TUBERS", label: "Potatoes and Tubers" },
  { value: "RICE", label: "Rice" },
  { value: "RYE", label: "Rye" },
  { value: "SORGHUM", label: "Sorghum" },
  { value: "SOYBEANS", label: "Soybeans" },
  { value: "SPRING_WHEAT", label: "Spring wheat" },
  { value: "WINTER_WHEAT", label: "Winter wheat" },
];

export type CarbonUptakeIntake = {
  culturaFcr: CulturaFcrCarbonUptake | null;
  rendimentoFrescoKgHa: number;
  fracaoMateriaSecaManual: number | null;
  fracaoCarbonoMateriaSeca: number | null;
};

export type EntradaCarbonUptakeRequest = CarbonUptakeIntake;

export function criarCarbonUptakeIntakeInicial(): CarbonUptakeIntake {
  return {
    culturaFcr: "MAIZE",
    rendimentoFrescoKgHa: 0,
    fracaoMateriaSecaManual: null,
    fracaoCarbonoMateriaSeca: null,
  };
}

export function toEntradaCarbonUptakeRequest(intake: CarbonUptakeIntake): EntradaCarbonUptakeRequest {
  return {
    culturaFcr: intake.culturaFcr,
    rendimentoFrescoKgHa: intake.rendimentoFrescoKgHa,
    fracaoMateriaSecaManual: intake.fracaoMateriaSecaManual,
    fracaoCarbonoMateriaSeca: intake.fracaoCarbonoMateriaSeca,
  };
}
