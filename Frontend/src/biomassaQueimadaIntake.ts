export type TipoResiduoBiomassa =
  | "WHEAT_RESIDUES"
  | "MAIZE_RESIDUES"
  | "RICE_RESIDUES"
  | "SUGARCANE"
  | "OTHER_CROPS";

export type CategoriaFatorEmissaoBiomassa =
  | "AGRICULTURAL_RESIDUES"
  | "BIOFUEL_BURNING"
  | "EXTRA_TROPICAL_FOREST"
  | "SAVANNA_AND_GRASSLAND"
  | "TROPICAL_FOREST";

export const TIPOS_RESIDUO_BIOMASSA: Array<{ value: TipoResiduoBiomassa; label: string }> = [
  { value: "WHEAT_RESIDUES", label: "Residuo de trigo" },
  { value: "MAIZE_RESIDUES", label: "Residuo de milho" },
  { value: "RICE_RESIDUES", label: "Residuo de arroz" },
  { value: "SUGARCANE", label: "Cana-de-acucar" },
  { value: "OTHER_CROPS", label: "Outras culturas" },
];

export const CATEGORIAS_FATOR_EMISSAO_BIOMASSA: Array<{ value: CategoriaFatorEmissaoBiomassa; label: string }> = [
  { value: "AGRICULTURAL_RESIDUES", label: "Residuos agricolas" },
  { value: "BIOFUEL_BURNING", label: "Queima de biofuel" },
  { value: "EXTRA_TROPICAL_FOREST", label: "Floresta extra tropical" },
  { value: "SAVANNA_AND_GRASSLAND", label: "Savana e pastagem" },
  { value: "TROPICAL_FOREST", label: "Floresta tropical" },
];

export type BiomassaQueimadaIntake = {
  areaQueimadaHa: number;
  massaCombustivelKgHa: number;
  tipoResiduo: TipoResiduoBiomassa;
  categoriaFatorEmissao: CategoriaFatorEmissaoBiomassa;
};

export type EntradaBiomassaQueimadaRequest = BiomassaQueimadaIntake;

export function criarBiomassaQueimadaIntakeInicial(): BiomassaQueimadaIntake {
  return {
    areaQueimadaHa: 0,
    massaCombustivelKgHa: 0,
    tipoResiduo: "SUGARCANE",
    categoriaFatorEmissao: "AGRICULTURAL_RESIDUES",
  };
}

export function toEntradaBiomassaQueimadaRequest(intake: BiomassaQueimadaIntake): EntradaBiomassaQueimadaRequest {
  return {
    areaQueimadaHa: intake.areaQueimadaHa,
    massaCombustivelKgHa: intake.massaCombustivelKgHa,
    tipoResiduo: intake.tipoResiduo,
    categoriaFatorEmissao: intake.categoriaFatorEmissao,
  };
}
