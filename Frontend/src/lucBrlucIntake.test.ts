import { describe, expect, it } from "vitest";
import { criarLucBrlucIntakeInicial, toEntradaLucBrlucRequest, type LucBrlucIntake } from "./lucBrlucIntake";

describe("luc brluc intake", () => {
  it("inicia sem taxa e sem metadados", () => {
    expect(criarLucBrlucIntakeInicial()).toEqual({
      emissaoLucTco2HaAno: null,
      fonteLuc: "",
      periodoBrluc: "",
      produtoAgricola: "",
      geografiaBrluc: "",
    });
  });

  it("normaliza metadados vazios para null no contrato da API", () => {
    const intake: LucBrlucIntake = {
      emissaoLucTco2HaAno: 1.23,
      fonteLuc: " BRLUC ",
      periodoBrluc: "2020-2040",
      produtoAgricola: "Cana-de-acucar",
      geografiaBrluc: "Ribeirao Preto/SP",
    };

    expect(toEntradaLucBrlucRequest(intake)).toEqual({
      emissaoLucTco2HaAno: 1.23,
      fonteLuc: "BRLUC",
      periodoBrluc: "2020-2040",
      produtoAgricola: "Cana-de-acucar",
      geografiaBrluc: "Ribeirao Preto/SP",
    });
  });
});
