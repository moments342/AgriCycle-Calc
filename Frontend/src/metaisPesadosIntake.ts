export type MetaisPesadosValoresIntake = {
  cd: number | null;
  cu: number | null;
  pb: number | null;
  cr: number | null;
  hg: number | null;
  as: number | null;
};

export type MetaisPesadosIntake = {
  soloErodidoMedidoKgHaAno: number | null;
  kErodibilidade: number | null;
  lsDeclividade: number | null;
  c1FatorCultura: number | null;
  c2FatorPreparoSolo: number | null;
  fatorPraticaConservacionista: number | null;
  rErosividade: number | null;
  fatorAcumulacao: number | null;
  fatorErosaoAteAgua: number | null;
  entradaMineralMgHaAno: MetaisPesadosValoresIntake;
  entradaManureMgHaAno: MetaisPesadosValoresIntake;
  rendimentoMateriaSecaKgHaAno: number | null;
  teorCropMgKgMateriaSeca: MetaisPesadosValoresIntake;
  origemTeorCrop: string;
  unidadeTerritorialRegional: string;
};

export type MetaisPesadosValoresRequest = MetaisPesadosValoresIntake;

export type EntradaMetaisPesadosRequest = Omit<MetaisPesadosIntake, "origemTeorCrop" | "unidadeTerritorialRegional"> & {
  origemTeorCrop: string | null;
  unidadeTerritorialRegional: string | null;
};

export function criarMetaisPesadosValoresInicial(): MetaisPesadosValoresIntake {
  return {
    cd: null,
    cu: null,
    pb: null,
    cr: null,
    hg: null,
    as: null,
  };
}

export function criarMetaisPesadosIntakeInicial(): MetaisPesadosIntake {
  return {
    soloErodidoMedidoKgHaAno: null,
    kErodibilidade: null,
    lsDeclividade: null,
    c1FatorCultura: null,
    c2FatorPreparoSolo: null,
    fatorPraticaConservacionista: null,
    rErosividade: null,
    fatorAcumulacao: null,
    fatorErosaoAteAgua: null,
    entradaMineralMgHaAno: criarMetaisPesadosValoresInicial(),
    entradaManureMgHaAno: criarMetaisPesadosValoresInicial(),
    rendimentoMateriaSecaKgHaAno: null,
    teorCropMgKgMateriaSeca: criarMetaisPesadosValoresInicial(),
    origemTeorCrop: "",
    unidadeTerritorialRegional: "",
  };
}

export function toEntradaMetaisPesadosRequest(intake: MetaisPesadosIntake): EntradaMetaisPesadosRequest {
  return {
    soloErodidoMedidoKgHaAno: intake.soloErodidoMedidoKgHaAno,
    kErodibilidade: intake.kErodibilidade,
    lsDeclividade: intake.lsDeclividade,
    c1FatorCultura: intake.c1FatorCultura,
    c2FatorPreparoSolo: intake.c2FatorPreparoSolo,
    fatorPraticaConservacionista: intake.fatorPraticaConservacionista,
    rErosividade: intake.rErosividade,
    fatorAcumulacao: intake.fatorAcumulacao,
    fatorErosaoAteAgua: intake.fatorErosaoAteAgua,
    entradaMineralMgHaAno: intake.entradaMineralMgHaAno,
    entradaManureMgHaAno: intake.entradaManureMgHaAno,
    rendimentoMateriaSecaKgHaAno: intake.rendimentoMateriaSecaKgHaAno,
    teorCropMgKgMateriaSeca: intake.teorCropMgKgMateriaSeca,
    origemTeorCrop: textoOuNulo(intake.origemTeorCrop),
    unidadeTerritorialRegional: textoOuNulo(intake.unidadeTerritorialRegional),
  };
}

export function somaMetaisPesadosValores(valores: MetaisPesadosValoresIntake): number {
  return Object.values(valores).reduce<number>((total, valor) => total + (valor ?? 0), 0);
}

function textoOuNulo(valor: string): string | null {
  const normalizado = valor.trim();
  return normalizado === "" ? null : normalizado;
}
