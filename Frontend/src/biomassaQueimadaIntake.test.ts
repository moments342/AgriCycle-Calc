import { describe, expect, it } from "vitest";
import { toEntradaBiomassaQueimadaRequest, type BiomassaQueimadaIntake } from "./biomassaQueimadaIntake";

describe("biomassa queimada intake mapper", () => {
  it("mantem area, massa seca e selecoes no payload do backend", () => {
    const intake: BiomassaQueimadaIntake = {
      areaQueimadaHa: 10,
      massaCombustivelKgHa: 1000,
      tipoResiduo: "SUGARCANE",
      categoriaFatorEmissao: "AGRICULTURAL_RESIDUES",
    };

    expect(toEntradaBiomassaQueimadaRequest(intake)).toEqual({
      areaQueimadaHa: 10,
      massaCombustivelKgHa: 1000,
      tipoResiduo: "SUGARCANE",
      categoriaFatorEmissao: "AGRICULTURAL_RESIDUES",
    });
  });
});
