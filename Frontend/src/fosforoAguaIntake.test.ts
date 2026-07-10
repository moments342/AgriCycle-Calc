import { describe, expect, it } from "vitest";
import { criarFosforoAguaIntakeInicial, toEntradaFosforoAguaRequest, type FosforoAguaIntake } from "./fosforoAguaIntake";

describe("fosforo agua intake", () => {
  it("inicia com campos opcionais nulos para usar defaults do backend", () => {
    expect(criarFosforoAguaIntakeInicial()).toEqual({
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
    });
  });

  it("preserva medicao e fatores manuais no contrato da API", () => {
    const intake: FosforoAguaIntake = {
      soloErodidoMedidoKgHaAno: 1000,
      teorFosforoTopsoilKgPKgSolo: 0.00055,
      fatorEnriquecimentoFosforo: 1.86,
      fracaoSoloErodidoChegaRio: 0.2,
      kErodibilidade: null,
      lsDeclividade: null,
      c1FatorCultura: null,
      c2FatorPreparoSolo: null,
      fatorPraticaConservacionista: null,
      rErosividade: null,
      unidadeTerritorialRegional: " AGRESTE ALAGOANO ",
    };

    expect(toEntradaFosforoAguaRequest(intake)).toEqual({
      ...intake,
      unidadeTerritorialRegional: "AGRESTE ALAGOANO",
    });
  });
});
