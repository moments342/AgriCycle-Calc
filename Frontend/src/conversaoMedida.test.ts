import { describe, expect, it } from "vitest";
import { converterMedida, producaoEmToneladas } from "./conversaoMedida";

describe("troca de unidade", () => {
  it.each([
    ["6500", "kg/ha", "t/ha", "6.5"],
    ["6,50", "t/ha", "kg/ha", "6500"],
    ["900719925474099.125", "t", "kg", "900719925474099125"],
    ["001.005", "kg C", "t C", "0.001005"],
    ["1.03", "t C/ha", "kg C/ha", "1030"],
    ["0.65", "m", "cm", "65"],
    ["25", "%", "fracao", "0.25"],
    ["0.0045", "fracao", "%", "0.45"],
    ["15", "mm", "m3/ha", "150"],
    ["0.01", "mm", "L/ha", "100"],
    ["200", "L", "m3", "0.2"],
    ["0.00", "t", "kg", "0"],
  ])("converte %s %s para %s sem perder dígitos", (valor, unidade, destino, esperado) => {
    expect(converterMedida({ valor, unidade, escala: 6 }, destino)).toEqual({ valor: esperado });
  });

  it.each([
    ["kg/ha", "L/ha"], ["kg/ha", "kg"], ["m3", "m3/ha"], ["kg C", "kg C/ha"], ["un", "kg"],
  ])("não presume equivalência entre %s e %s", (unidade, destino) => {
    expect(converterMedida({ valor: "10", unidade, escala: 6 }, destino)).toHaveProperty("aviso");
  });

  it("não arredonda ao exceder a precisão do destino", () => {
    expect(converterMedida({ valor: "6501", unidade: "kg/ha", escala: 2 }, "t/ha"))
      .toMatchObject({ aviso: expect.stringContaining("6,501 t/ha") });
    expect(converterMedida({ valor: "1000000000000000", unidade: "t", escala: 6 }, "kg")).toHaveProperty("aviso");
  });

  it("não confunde ausência ou número inválido com zero", () => {
    for (const valor of ["", "-1", "1,5.2", "3.", "NaN"]) {
      expect(converterMedida({ valor, unidade: "kg", escala: 6 }, "t")).toHaveProperty("aviso");
    }
  });

  it("prevê a produção das duas escolhas usando a área do Talhão", () => {
    const produtividade = { valor: "6500", unidade: "kg/ha", escala: 2 };
    expect(producaoEmToneladas("2", produtividade)).toBe("13");
    expect(producaoEmToneladas("2", { ...produtividade, unidade: "t/ha" })).toBe("13000");
    expect(producaoEmToneladas("1.3425", { ...produtividade, valor: "0.01" })).toBe("0.000013425");
    expect(producaoEmToneladas("", produtividade)).toBeNull();
  });
});
