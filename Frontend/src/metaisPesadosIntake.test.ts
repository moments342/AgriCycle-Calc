import { describe, expect, it } from "vitest";
import {
  criarMetaisPesadosIntakeInicial,
  somaMetaisPesadosValores,
  toEntradaMetaisPesadosRequest,
} from "./metaisPesadosIntake";

describe("metaisPesadosIntake", () => {
  it("cria intake vazio preservando campos por metal", () => {
    const intake = criarMetaisPesadosIntakeInicial();

    expect(intake.soloErodidoMedidoKgHaAno).toBeNull();
    expect(intake.entradaMineralMgHaAno).toEqual({
      cd: null,
      cu: null,
      pb: null,
      cr: null,
      hg: null,
      as: null,
    });
  });

  it("normaliza origem textual e soma valores preenchidos", () => {
    const intake = criarMetaisPesadosIntakeInicial();
    intake.soloErodidoMedidoKgHaAno = 1000;
    intake.entradaMineralMgHaAno = {
      cd: 10,
      cu: 20,
      pb: null,
      cr: null,
      hg: null,
      as: null,
    };
    intake.origemTeorCrop = "  Analise vegetal  ";
    intake.unidadeTerritorialRegional = " AGRESTE ALAGOANO ";

    const request = toEntradaMetaisPesadosRequest(intake);

    expect(request.soloErodidoMedidoKgHaAno).toBe(1000);
    expect(request.origemTeorCrop).toBe("Analise vegetal");
    expect(request.unidadeTerritorialRegional).toBe("AGRESTE ALAGOANO");
    expect(somaMetaisPesadosValores(request.entradaMineralMgHaAno)).toBe(30);
  });
});
