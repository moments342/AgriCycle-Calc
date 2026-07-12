import type { FertilizanteMineralIntake } from "./amoniaIntake";

export type ComposicaoFertilizante = {
  nome: string;
  fracaoNitrogenio: number;
  fracaoP2o5: number;
  fracaoK2o: number;
  fonte: string;
};

export function aplicarComposicaoCatalogada(
  atual: FertilizanteMineralIntake,
  composicao: ComposicaoFertilizante,
): FertilizanteMineralIntake {
  return {
    ...atual,
    fertilizante: composicao.nome,
    percentualN: composicao.fracaoNitrogenio * 100,
    percentualP2o5: composicao.fracaoP2o5 * 100,
    percentualK2o: composicao.fracaoK2o * 100,
  };
}

export function encontrarComposicaoCatalogada(
  catalogo: ComposicaoFertilizante[],
  nome: string,
): ComposicaoFertilizante | undefined {
  const chave = normalizarNome(nome);
  return catalogo.find((item) => normalizarNome(item.nome) === chave);
}

function normalizarNome(nome: string): string {
  const chave = nome.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toUpperCase().replace(/[^A-Z0-9]/g, "");
  return ALIASES[chave] ?? chave;
}

const ALIASES: Record<string, string> = {
  AN: "AMMONIUMNITRATEAN",
  AS: "AMMONIUMSULPHATEAS",
  CAN: "CALCIUMAMMONIUMNITRATECAN",
  DAP: "DIAMMONIUMPHOSPHATEDAP",
  MAP: "MONOAMMONIUMPHOSPHATEMAP",
  KCL: "POTASSIUMCHLORIDEKCL",
  SSP: "SINGLESUPERPHOSPHATESSP",
  TSP: "TRIPLESUPERPHOSPHATETSP",
  UREIA: "UREA",
  UAN: "UREAAMMONIUMNITRATEUAN",
  UAS: "UREAAMMONIUMSULPHATEUAS",
};
