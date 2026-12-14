import { describe, expect, it } from "vitest";
import { criarLucBrlucIntakeInicial, toEntradaLucBrlucRequest, type LucBrlucIntake } from "./lucBrlucIntake";

describe("luc brluc intake", () => {
  it("inicia sem taxa e sem metadados", () => {
    expect(criarLucBrlucIntakeInicial()).toEqual({
      emissaoLucTco2HaAno: null,
    });
  });

  it("envia somente a taxa anual", () => {
    const intake: LucBrlucIntake = { emissaoLucTco2HaAno: 1.23 };
    expect(toEntradaLucBrlucRequest(intake)).toEqual({ emissaoLucTco2HaAno: 1.23 });
  });
});
