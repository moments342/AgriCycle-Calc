import { describe, expect, it } from "vitest";
import { criarResiduosSolidosIntakeInicial, toEntradaResiduosSolidosRequest } from "./residuosSolidosIntake";

describe("intake de residuos solidos", () => {
  it("converte o dado declarado sem inferir fator ou resultado ambiental", () => {
    const intake = criarResiduosSolidosIntakeInicial();
    intake.tipoResiduo = "  Embalagens contaminadas  ";
    intake.quantidadeKgHa = 12.5;
    intake.tratamentoOuDestino = "  Logistica reversa  ";
    intake.observacoes = "  Armazenado em local coberto  ";

    expect(toEntradaResiduosSolidosRequest(intake)).toEqual({
      tipoResiduo: "Embalagens contaminadas",
      quantidadeKgHa: 12.5,
      tratamentoOuDestino: "Logistica reversa",
      observacoes: "Armazenado em local coberto",
    });
  });
});
