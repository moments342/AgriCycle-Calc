import { describe, expect, it } from "vitest";
import {
  criarNitrateLeachingIntakeInicial,
  somaCamposNumericosNitrateLeaching,
  toEntradaNitrateLeachingRequest,
} from "./nitrateLeachingIntake";

describe("nitrateLeachingIntake", () => {
  it("cria intake vazio com FCR desativado por padrao", () => {
    const intake = criarNitrateLeachingIntakeInicial();

    expect(intake.culturaFcr).toBeNull();
    expect(intake.tipoResiduoQueimado).toBeNull();
    expect(intake.irrigacaoMmAno).toBeNull();
    expect(intake.unidadeTerritorialRegional).toBe("");
  });

  it("preserva campos do calculo direto, residuos e soma apenas numeros informados", () => {
    const intake = criarNitrateLeachingIntakeInicial();
    intake.irrigacaoMmAno = 100;
    intake.precipitacaoMmAno = 900;
    intake.teorArgilaPercentual = 20;
    intake.culturaFcr = "MAIZE";
    intake.unidadeTerritorialRegional = " AGRESTE ALAGOANO ";

    const request = toEntradaNitrateLeachingRequest(intake);

    expect(request.culturaFcr).toBe("MAIZE");
    expect(request.precipitacaoMmAno).toBe(900);
    expect(request.unidadeTerritorialRegional).toBe("AGRESTE ALAGOANO");
    expect(somaCamposNumericosNitrateLeaching(request)).toBe(1020);
  });
});
