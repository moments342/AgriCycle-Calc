import { describe, expect, it } from "vitest";
import { dataCivil, formatarDuasCasas, somarAreas } from "./formatacaoTrabalho";

describe("apresentação de datas civis", () => {
  it.each([
    ["2026-01-01", "01/01/2026"],
    ["2026-06-30", "30/06/2026"],
    ["2026-01-31", "31/01/2026"],
    ["2026-02-01", "01/02/2026"],
    ["2025-12-31", "31/12/2025"],
    ["2024-02-28", "28/02/2024"],
    ["2024-02-29", "29/02/2024"],
    ["2024-03-01", "01/03/2024"],
    ["2000-02-29", "29/02/2000"],
    ["", ""],
  ])("apresenta %s como %s sem deslocar o dia", (canonica, apresentada) => {
    expect(dataCivil(canonica)).toBe(apresentada);
  });
});

it("soma hectares com seis casas sem erro binário e mantém campos incompletos pendentes", () => {
  expect(somarAreas(["0.1", "0.2", "0.000001"])).toBe("0.300001");
  expect(somarAreas(["9999999999999.999999", "0.000001"])).toBe("10000000000000.000000");
  expect(somarAreas(["10", ""])).toBeNull();
  expect(somarAreas(["0.0000001"])).toBeNull();
});

it.each([
  ["", ""],
  ["6", "6,00"],
  ["0.475", "0,48"],
  ["-0.005", "-0,01"],
  ["999999999999999999.995", "1000000000000000000,00"],
])("apresenta %s como %s na precisão do Inventário com Talhões", (valor, esperado) => {
  expect(formatarDuasCasas(valor)).toBe(esperado);
});
