import { describe, expect, it } from "vitest";
import { dataCivil, formatarDuasCasas, normalizarBusca, somarAreas } from "./formatacaoTrabalho";

it("compara buscas com e sem acentos sem mudar os espaços internos ou os números", () => {
  expect(normalizarBusca("  TALHÃO São João 02  ")).toBe("talhao sao joao 02");
  expect(normalizarBusca(" 01/05/2024 ")).toBe("01/05/2024");
});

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
  ["-0.005", "-5,00 × 10^-3"],
  ["0.00297", "2,97 × 10^-3"],
  ["0.000000", "0,00"],
  [0.000045743553, "4,57 × 10^-5"],
  [0.01, "0,01"],
  [2500, "2.500,00"],
  ["999999999999999999.995", "1000000000000000000,00"],
])("apresenta %s como %s em todos os inventários", (valor, esperado) => {
  expect(formatarDuasCasas(valor)).toBe(esperado);
});
