export type CulturaFcrNitrateLeaching =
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

export type TipoResiduoCombustaoNitrateLeaching =
  | "WHEAT_RESIDUES"
  | "MAIZE_RESIDUES"
  | "RICE_RESIDUES"
  | "SUGARCANE"
  | "OTHER_CROPS";

export type NitrateLeachingIntake = {
  irrigacaoMmAno: number | null;
  precipitacaoMmAno: number | null;
  teorArgilaPercentual: number | null;
  profundidadeRaizM: number | null;
  carbonoOrganicoSolo: number | null;
  nitrogenioAbsorvidoCulturaKgNHa: number | null;
  suprimentoNitrogenioManualKgNHa: number | null;
  nitrogenioMineralKgNHa: number | null;
  cattleLiquidManureKgNHa: number | null;
  cattleSlurryKgNHa: number | null;
  cattleStapleManureKgNHa: number | null;
  cattleLooseHousingManureKgNHa: number | null;
  layingHenLitterKgNHa: number | null;
  broilerLitterKgNHa: number | null;
  layingHenManureKgNHa: number | null;
  pigLiquidManureKgNHa: number | null;
  pigSolidManureKgNHa: number | null;
  pulletLitterKgNHa: number | null;
  filterCakeKgNHa: number | null;
  vinhacaKgNHa: number | null;
  nitrogenioPastejoKgNHa: number | null;
  nitrogenioResiduosCulturaKgNHa: number | null;
  culturaFcr: CulturaFcrNitrateLeaching | null;
  rendimentoFrescoKgHa: number | null;
  fracaoMateriaSecaManual: number | null;
  fracaoResiduosRemovida: number | null;
  areaQueimadaHa: number | null;
  hectaresProdutivos: number | null;
  tipoResiduoQueimado: TipoResiduoCombustaoNitrateLeaching | null;
  fracaoAreaRenovadaAnualmente: number | null;
  perdaCarbonoSoloTC: number | null;
  relacaoCnMateriaOrganicaSolo: number | null;
  unidadeTerritorialRegional: string;
};

export type EntradaNitrateLeachingRequest = Omit<NitrateLeachingIntake, "unidadeTerritorialRegional"> & {
  unidadeTerritorialRegional: string | null;
};

export const CULTURAS_FCR_NITRATE_LEACHING: Array<{ value: CulturaFcrNitrateLeaching; label: string }> = [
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

export const TIPOS_RESIDUO_COMBUSTAO_NITRATE_LEACHING: Array<{ value: TipoResiduoCombustaoNitrateLeaching; label: string }> = [
  { value: "WHEAT_RESIDUES", label: "Wheat residues" },
  { value: "MAIZE_RESIDUES", label: "Maize residues" },
  { value: "RICE_RESIDUES", label: "Rice residues" },
  { value: "SUGARCANE", label: "Sugarcane" },
  { value: "OTHER_CROPS", label: "Other Crops" },
];

export function criarNitrateLeachingIntakeInicial(): NitrateLeachingIntake {
  return {
    irrigacaoMmAno: null,
    precipitacaoMmAno: null,
    teorArgilaPercentual: null,
    profundidadeRaizM: null,
    carbonoOrganicoSolo: null,
    nitrogenioAbsorvidoCulturaKgNHa: null,
    suprimentoNitrogenioManualKgNHa: null,
    nitrogenioMineralKgNHa: null,
    cattleLiquidManureKgNHa: null,
    cattleSlurryKgNHa: null,
    cattleStapleManureKgNHa: null,
    cattleLooseHousingManureKgNHa: null,
    layingHenLitterKgNHa: null,
    broilerLitterKgNHa: null,
    layingHenManureKgNHa: null,
    pigLiquidManureKgNHa: null,
    pigSolidManureKgNHa: null,
    pulletLitterKgNHa: null,
    filterCakeKgNHa: null,
    vinhacaKgNHa: null,
    nitrogenioPastejoKgNHa: null,
    nitrogenioResiduosCulturaKgNHa: null,
    culturaFcr: null,
    rendimentoFrescoKgHa: null,
    fracaoMateriaSecaManual: null,
    fracaoResiduosRemovida: null,
    areaQueimadaHa: null,
    hectaresProdutivos: null,
    tipoResiduoQueimado: null,
    fracaoAreaRenovadaAnualmente: null,
    perdaCarbonoSoloTC: null,
    relacaoCnMateriaOrganicaSolo: null,
    unidadeTerritorialRegional: "",
  };
}

export function toEntradaNitrateLeachingRequest(intake: NitrateLeachingIntake): EntradaNitrateLeachingRequest {
  return {
    ...intake,
    nitrogenioPastejoKgNHa: 0,
    unidadeTerritorialRegional: textoOuNulo(intake.unidadeTerritorialRegional),
  };
}

export function somaCamposNumericosNitrateLeaching(intake: EntradaNitrateLeachingRequest): number {
  return Object.values({ ...intake, nitrogenioPastejoKgNHa: 0 }).reduce<number>((total, valor) => {
    return total + (typeof valor === "number" ? valor : 0);
  }, 0);
}

function textoOuNulo(valor: string): string | null {
  const normalizado = valor.trim();
  return normalizado === "" ? null : normalizado;
}
