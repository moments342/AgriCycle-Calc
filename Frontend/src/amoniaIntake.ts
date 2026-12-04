export type CondicaoClimatica = "COOL" | "TEMPERATE" | "WARM";
export type GrupoFertilizante =
  | "ANHYDROUS_AMMONIA"
  | "AMMONIUM_NITRATE_AN"
  | "AMMONIUM_PHOSPHATE_AP"
  | "AMMONIUM_SULPHATE_AS"
  | "CALCIUM_AMMONIUM_NITRATE_CAN"
  | "NK_FERTILIZER"
  | "NPK_FERTILIZER"
  | "NP_FERTILIZER"
  | "N_SOLUTIONS"
  | "OTHER_STRAIGHT_COMPOUNDS"
  | "UREA";
export type GrupoAnimal = "CATTLE" | "PIGS" | "POULTRY";
export type TipoManure =
  | "LIQUID_MANURE"
  | "LOW_EXCREMENT_LIQUID_MANURE"
  | "STAPLE_MANURE"
  | "SOLID_MANURE_FORM_LOOSE_HOUSING"
  | "SOLID_MANURE"
  | "BROILER_MANURE"
  | "LAYING_HEN_MANURE"
  | "LAYING_HEN_LITTER"
  | "DRIED_POULTRY_LITTER"
  | "CATTLE_SLURRY";
export type UnidadeAplicacao = "KG_HA" | "TON_HA" | "L_HA" | "M3_HA" | "MM_LAMINA";

export type ContextoAmoniaIntake = {
  condicaoClimatica: CondicaoClimatica;
  phSolo: number;
};

export type FertilizanteMineralIntake = {
  fertilizante: string;
  grupoCalculo: GrupoFertilizante;
  quantidade: number;
  unidade: UnidadeAplicacao;
  densidadeKgM3: number | null;
  percentualN: number | null;
  percentualP2o5: number | null;
  percentualK2o: number | null;
};

export type DejetoAnimalIntake = {
  grupoAnimal: GrupoAnimal;
  tipo: TipoManure;
  quantidade: number;
  unidade: UnidadeAplicacao;
  densidadeKgM3: number | null;
  fatorSazonalPercentual: number | null;
};

export type VinhacaIntake = {
  volume: number;
  unidade: UnidadeAplicacao;
  nitrogenioTotalKgNM3: number | null;
};

export type AmoniaIntake = {
  contexto: ContextoAmoniaIntake;
  fertilizantesMinerais: FertilizanteMineralIntake[];
  dejetosAnimais: DejetoAnimalIntake[];
  vinhacas: VinhacaIntake[];
};

export type EntradaAmoniaRequest = {
  contexto: ContextoAmoniaIntake;
  fertilizantesMinerais: FertilizanteMineralIntake[];
  manures: DejetoAnimalIntake[];
  vinhacas: VinhacaIntake[];
};

export function toEntradaAmoniaRequest(intake: AmoniaIntake): EntradaAmoniaRequest {
  return {
    contexto: { ...intake.contexto, condicaoClimatica: "WARM" },
    fertilizantesMinerais: intake.fertilizantesMinerais
      .filter((fertilizante) => fertilizante.quantidade > 0)
      .map((fertilizante) => ({ ...fertilizante })),
    manures: intake.dejetosAnimais
      .filter((dejeto) => dejeto.quantidade > 0)
      .map((dejeto) => ({ ...dejeto })),
    vinhacas: intake.vinhacas
      .filter((vinhaca) => vinhaca.volume > 0)
      .map((vinhaca) => ({ ...vinhaca })),
  };
}
