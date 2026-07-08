import { describe, expect, it } from "vitest";
import { toEntradaCarbonUptakeRequest, type CarbonUptakeIntake } from "./carbonUptakeIntake";

describe("carbon uptake intake mapper", () => {
  it("mantem cultura FCR e fracoes opcionais no payload do backend", () => {
    const intake: CarbonUptakeIntake = {
      culturaFcr: "MAIZE",
      rendimentoFrescoKgHa: 10000,
      fracaoMateriaSecaManual: null,
      fracaoCarbonoMateriaSeca: null,
    };

    expect(toEntradaCarbonUptakeRequest(intake)).toEqual({
      culturaFcr: "MAIZE",
      rendimentoFrescoKgHa: 10000,
      fracaoMateriaSecaManual: null,
      fracaoCarbonoMateriaSeca: null,
    });
  });

  it("permite usar fracao de materia seca manual sem cultura FCR", () => {
    const intake: CarbonUptakeIntake = {
      culturaFcr: null,
      rendimentoFrescoKgHa: 1000,
      fracaoMateriaSecaManual: 0.2,
      fracaoCarbonoMateriaSeca: 0.5,
    };

    expect(toEntradaCarbonUptakeRequest(intake)).toEqual({
      culturaFcr: null,
      rendimentoFrescoKgHa: 1000,
      fracaoMateriaSecaManual: 0.2,
      fracaoCarbonoMateriaSeca: 0.5,
    });
  });
});
