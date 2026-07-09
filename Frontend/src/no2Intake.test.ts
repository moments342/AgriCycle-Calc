import { describe, expect, it } from "vitest";
import {
  criarNo2IntakeInicial,
  somaCamposNumericosNo2,
  toEntradaNo2Request,
} from "./no2Intake";

describe("no2Intake", () => {
  it("cria intake vazio para fontes de N e amonia", () => {
    const intake = criarNo2IntakeInicial();

    expect(intake.nitrogenioMineralKgNHa).toBeNull();
    expect(intake.volumeVinhacaM3Ha).toBeNull();
    expect(intake.amoniaMineralKgNh3Ha).toBeNull();
  });

  it("preserva N aplicado, vinhaca e NH3 informado", () => {
    const intake = criarNo2IntakeInicial();
    intake.nitrogenioMineralKgNHa = 100;
    intake.volumeVinhacaM3Ha = 100;
    intake.amoniaMineralKgNh3Ha = 10;

    const request = toEntradaNo2Request(intake);

    expect(request.nitrogenioMineralKgNHa).toBe(100);
    expect(request.volumeVinhacaM3Ha).toBe(100);
    expect(request.amoniaMineralKgNh3Ha).toBe(10);
    expect(somaCamposNumericosNo2(request)).toBe(210);
  });
});
