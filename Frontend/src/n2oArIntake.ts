export type TipoSoloOrganicoN2OAr = "SELECT" | "GRASSLAND" | "PEATLANDS_MANAGED_FOR_EXTRACTION";

export type CulturaFcrN2OAr =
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

export type TipoResiduoCombustaoN2OAr =
  | "WHEAT_RESIDUES"
  | "MAIZE_RESIDUES"
  | "RICE_RESIDUES"
  | "SUGARCANE"
  | "OTHER_CROPS";

export type N2OArIntake = {
  nitrogenioFertilizantesMineraisKgN: number | null;
  nitrogenioFontesOrganicasKgN: number | null;
  nitrogenioResiduosCulturaKgN: number | null;
  culturaFcr: CulturaFcrN2OAr | null;
  rendimentoFrescoKgHa: number | null;
  fracaoMateriaSecaManual: number | null;
  fracaoResiduosRemovida: number | null;
  areaQueimadaHa: number | null;
  hectaresProdutivos: number | null;
  tipoResiduoQueimado: TipoResiduoCombustaoN2OAr | null;
  fracaoAreaRenovadaAnualmente: number | null;
  perdaCarbonoSoloTC: number | null;
  relacaoCnMateriaOrganicaSolo: number | null;
  areaSoloOrganicoHa: number | null;
  tipoSoloOrganico: TipoSoloOrganicoN2OAr | null;
  nitrogenioUrinaEstercoCppKgN: number | null;
  nitrogenioUrinaEstercoSoKgN: number | null;
  emissaoNh3MineralKg: number | null;
  emissaoNh3OrganicoVinhacaKg: number | null;
  nitrogenioOrganicoAplicadoParaVolatilizacaoKgN: number | null;
  nitrogenioPastejoIndiretoKgN: number | null;
  nitratoLixiviadoTotalKgNo3: number | null;
};

export type EntradaN2OArRequest = N2OArIntake;

export const CULTURAS_FCR_N2O_AR: Array<{ value: CulturaFcrN2OAr; label: string }> = [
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

export const TIPOS_SOLO_ORGANICO_N2O_AR: Array<{ value: TipoSoloOrganicoN2OAr; label: string }> = [
  { value: "SELECT", label: "Sem solo organico" },
  { value: "GRASSLAND", label: "Grassland" },
  { value: "PEATLANDS_MANAGED_FOR_EXTRACTION", label: "Peatlands Managed for Extraction" },
];

export const TIPOS_RESIDUO_COMBUSTAO_N2O_AR: Array<{ value: TipoResiduoCombustaoN2OAr; label: string }> = [
  { value: "WHEAT_RESIDUES", label: "Wheat residues" },
  { value: "MAIZE_RESIDUES", label: "Maize residues" },
  { value: "RICE_RESIDUES", label: "Rice residues" },
  { value: "SUGARCANE", label: "Sugarcane" },
  { value: "OTHER_CROPS", label: "Other Crops" },
];

export function criarN2OArIntakeInicial(): N2OArIntake {
  return {
    nitrogenioFertilizantesMineraisKgN: null,
    nitrogenioFontesOrganicasKgN: null,
    nitrogenioResiduosCulturaKgN: null,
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
    areaSoloOrganicoHa: null,
    tipoSoloOrganico: "SELECT",
    nitrogenioUrinaEstercoCppKgN: null,
    nitrogenioUrinaEstercoSoKgN: null,
    emissaoNh3MineralKg: null,
    emissaoNh3OrganicoVinhacaKg: null,
    nitrogenioOrganicoAplicadoParaVolatilizacaoKgN: null,
    nitrogenioPastejoIndiretoKgN: null,
    nitratoLixiviadoTotalKgNo3: null,
  };
}

export function toEntradaN2OArRequest(intake: N2OArIntake): EntradaN2OArRequest {
  return { ...intake, areaSoloOrganicoHa: 0, tipoSoloOrganico: "SELECT", nitrogenioUrinaEstercoCppKgN: 0, nitrogenioUrinaEstercoSoKgN: 0, nitrogenioPastejoIndiretoKgN: 0 };
}

export function somaCamposNumericosN2OAr(intake: EntradaN2OArRequest): number {
  return Object.values(toEntradaN2OArRequest(intake)).reduce<number>((total, valor) => {
    return total + (typeof valor === "number" ? valor : 0);
  }, 0);
}
