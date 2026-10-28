import { describe, expect, it } from "vitest";
import {
  criarN2OArIntakeInicial,
  somaCamposNumericosN2OAr,
  toEntradaN2OArRequest,
} from "./n2oArIntake";

describe("n2oArIntake", () => {
  it("ignora pastejo guardado no envio e na contagem sem apagar o estado", () => {
    const intake = { ...criarN2OArIntakeInicial(), nitrogenioFertilizantesMineraisKgN: 100,
      nitrogenioUrinaEstercoCppKgN: -200, nitrogenioUrinaEstercoSoKgN: 300, nitrogenioPastejoIndiretoKgN: 400 };
    expect(toEntradaN2OArRequest(intake)).toMatchObject({ nitrogenioUrinaEstercoCppKgN: 0, nitrogenioUrinaEstercoSoKgN: 0, nitrogenioPastejoIndiretoKgN: 0 });
    expect(somaCamposNumericosN2OAr(intake)).toBe(100);
    expect(intake.nitrogenioUrinaEstercoCppKgN).toBe(-200);
  });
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

    expect(request.tipoSoloOrganico).toBe("SELECT");
    expect(request.nitrogenioFertilizantesMineraisKgN).toBe(1000);
    expect(somaCamposNumericosN2OAr(request)).toBe(1200);
  });

  it("ignora solos orgânicos legados no envio e na contagem sem apagar o estado", () => {
    const intake = { ...criarN2OArIntakeInicial(), nitrogenioFertilizantesMineraisKgN: 100,
      areaSoloOrganicoHa: -200, tipoSoloOrganico: "GRASSLAND" as const };
    expect(toEntradaN2OArRequest(intake)).toMatchObject({ areaSoloOrganicoHa: 0, tipoSoloOrganico: "SELECT" });
    expect(somaCamposNumericosN2OAr(intake)).toBe(100);
    expect(intake.areaSoloOrganicoHa).toBe(-200);
    expect(intake.tipoSoloOrganico).toBe("GRASSLAND");
  });
});
