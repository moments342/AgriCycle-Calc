import { describe, expect, it } from "vitest";
import { dataCivil } from "./formatacaoTrabalho";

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
