import { describe, expect, it } from "vitest";
import {
  criarN2OArIntakeInicial,
  somaCamposNumericosN2OAr,
  toEntradaN2OArRequest,
} from "./n2oArIntake";

describe("n2oArIntake", () => {
  it("cria intake vazio com solo organico desativado por padrao", () => {
    const intake = criarN2OArIntakeInicial();

    expect(intake.tipoSoloOrganico).toBe("SELECT");
    expect(intake.nitrogenioFertilizantesMineraisKgN).toBeNull();
    expect(intake.culturaFcr).toBeNull();
  });

  it("preserva campos agregados e soma apenas numeros informados", () => {
    const intake = criarN2OArIntakeInicial();
    intake.nitrogenioFertilizantesMineraisKgN = 1000;
    intake.nitrogenioFontesOrganicasKgN = 200;
    intake.tipoSoloOrganico = "GRASSLAND";

    const request = toEntradaN2OArRequest(intake);

    expect(request.tipoSoloOrganico).toBe("GRASSLAND");
    expect(request.nitrogenioFertilizantesMineraisKgN).toBe(1000);
    expect(somaCamposNumericosN2OAr(request)).toBe(1200);
  });
});
