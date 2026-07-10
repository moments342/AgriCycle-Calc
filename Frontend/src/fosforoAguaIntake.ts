export type FosforoAguaIntake = {
  soloErodidoMedidoKgHaAno: number | null;
  teorFosforoTopsoilKgPKgSolo: number | null;
  fatorEnriquecimentoFosforo: number | null;
  fracaoSoloErodidoChegaRio: number | null;
  kErodibilidade: number | null;
  lsDeclividade: number | null;
  c1FatorCultura: number | null;
  c2FatorPreparoSolo: number | null;
  fatorPraticaConservacionista: number | null;
  rErosividade: number | null;
  unidadeTerritorialRegional: string;
};

export type EntradaFosforoAguaRequest = Omit<FosforoAguaIntake, "unidadeTerritorialRegional"> & {
  unidadeTerritorialRegional: string | null;
};

export function criarFosforoAguaIntakeInicial(): FosforoAguaIntake {
  return {
    soloErodidoMedidoKgHaAno: null,
    teorFosforoTopsoilKgPKgSolo: null,
    fatorEnriquecimentoFosforo: null,
    fracaoSoloErodidoChegaRio: null,
    kErodibilidade: null,
    lsDeclividade: null,
    c1FatorCultura: null,
    c2FatorPreparoSolo: null,
    fatorPraticaConservacionista: null,
    rErosividade: null,
    unidadeTerritorialRegional: "",
  };
}

export function toEntradaFosforoAguaRequest(intake: FosforoAguaIntake): EntradaFosforoAguaRequest {
  return {
    soloErodidoMedidoKgHaAno: intake.soloErodidoMedidoKgHaAno,
    teorFosforoTopsoilKgPKgSolo: intake.teorFosforoTopsoilKgPKgSolo,
    fatorEnriquecimentoFosforo: intake.fatorEnriquecimentoFosforo,
    fracaoSoloErodidoChegaRio: intake.fracaoSoloErodidoChegaRio,
    kErodibilidade: intake.kErodibilidade,
    lsDeclividade: intake.lsDeclividade,
    c1FatorCultura: intake.c1FatorCultura,
    c2FatorPreparoSolo: intake.c2FatorPreparoSolo,
    fatorPraticaConservacionista: intake.fatorPraticaConservacionista,
    rErosividade: intake.rErosividade,
    unidadeTerritorialRegional: textoOuNulo(intake.unidadeTerritorialRegional),
  };
}

function textoOuNulo(valor: string): string | null {
  const normalizado = valor.trim();
  return normalizado === "" ? null : normalizado;
}
