import { describe, expect, it } from "vitest";
import { aplicarComposicaoCatalogada, encontrarComposicaoCatalogada, type ComposicaoFertilizante } from "./fertilizantesCatalog";
import type { FertilizanteMineralIntake } from "./amoniaIntake";

describe("catalogo de fertilizantes", () => {
  it("aplica nome canonico e percentual de nitrogenio sem alterar os demais dados", () => {
    const atual: FertilizanteMineralIntake = {
      fertilizante: "Produto anterior",
      grupoCalculo: "UREA",
      quantidade: 120,
      unidade: "KG_HA",
      densidadeKgM3: null,
      percentualN: 46,
      percentualP2o5: null,
      percentualK2o: null,
    };
    const ureia: ComposicaoFertilizante = {
      nome: "Urea",
      fracaoNitrogenio: 0.45,
      fracaoP2o5: 0,
      fracaoK2o: 0,
      fonte: "MAPA",
    };

    expect(aplicarComposicaoCatalogada(atual, ureia)).toEqual({
      ...atual,
      fertilizante: "Urea",
      percentualN: 45,
      percentualP2o5: 0,
      percentualK2o: 0,
    });
  });

  it.each([
    ["AN", "Ammonium nitrate (AN)"],
    ["AMMONIUM_NITRATE_AN", "Ammonium nitrate (AN)"],
    ["AS", "Ammonium sulphate (AS)"],
    ["AMMONIUM_SULPHATE_AS", "Ammonium sulphate (AS)"],
    ["CAN", "Calcium ammonium nitrate (CAN)"],
    ["CALCIUM_AMMONIUM_NITRATE_CAN", "Calcium ammonium nitrate (CAN)"],
    ["DAP", "Di-Ammonium Phosphate (DAP)"],
    ["MAP", "Mono-ammonium phosphate (MAP)"],
    ["KCl", "Potassium chloride (KCl)"],
    ["POTASSIUM_NITRATE", "Potassium nitrate"],
    ["SSP", "Single Superphosphate (SSP)"],
    ["TSP", "Triple superphosphate (TSP)"],
    ["Ureia", "Urea"],
    ["UREA", "Urea"],
    ["UAN", "Urea Ammonium Nitrate (UAN)"],
    ["UAS", "Urea Ammonium Sulphate (UAS)"],
  ])("reconhece o alias %s como produto catalogado", (alias, nome) => {
    const catalogo = [{ nome, fracaoNitrogenio: 0, fracaoP2o5: 0, fracaoK2o: 0, fonte: "MAPA" }];

    expect(encontrarComposicaoCatalogada(catalogo, alias)?.nome).toBe(nome);
  });
});
