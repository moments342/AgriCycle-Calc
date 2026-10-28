import { describe, expect, it } from "vitest";
import {
  criarNitrateLeachingIntakeInicial,
  somaCamposNumericosNitrateLeaching,
  toEntradaNitrateLeachingRequest,
} from "./nitrateLeachingIntake";

describe("nitrateLeachingIntake", () => {
  it("ignora pastejo guardado no envio e na contagem sem apagar o estado", () => {
    const intake = { ...criarNitrateLeachingIntakeInicial(), nitrogenioMineralKgNHa: 100, nitrogenioPastejoKgNHa: -200 };
    expect(toEntradaNitrateLeachingRequest(intake).nitrogenioPastejoKgNHa).toBe(0);
    expect(somaCamposNumericosNitrateLeaching(intake)).toBe(100);
    expect(intake.nitrogenioPastejoKgNHa).toBe(-200);
  });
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
