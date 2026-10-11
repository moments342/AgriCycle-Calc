import { describe, expect, it } from "vitest";
import { erroDecimal } from "./CampoDecimal";
import { CampoDecimal } from "./CampoDecimal";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";

describe("validação decimal do preenchimento", () => {
  it("retoma um número nulo da API como ausência", () => {
    const html = renderToStaticMarkup(createElement(CampoDecimal, { nome: "Teor de Cd", valor: null, alterar: () => undefined }));
    expect(html).toContain('value=""');
    expect(html).not.toContain('aria-invalid="true"');
  });
  it.each(["abc", "NaN", "Infinity", "1e3", "-1", "-0", "1.234.56", "1 000", "1.", " "])("preserva mas sinaliza o texto inválido %s", valor => {
    expect(erroDecimal(valor)).not.toBe("");
  });
  it("distingue ausência, pendência e zero", () => {
    expect(erroDecimal("")).toBe("");
    expect(erroDecimal("", { pendente: true })).toContain("preservadas");
    expect(erroDecimal("0")).toBe("");
    expect(erroDecimal("0", { positivo: true })).toContain("maior que zero");
  });
  it("preserva a precisão nos limites de dígitos e casas", () => {
    expect(erroDecimal("999999999999999999.999999")).toBe("");
    expect(erroDecimal("1000000000000000000")).not.toBe("");
    expect(erroDecimal("0.1234567")).not.toBe("");
    expect(erroDecimal("0.123456789012", { escala: 12 })).toBe("");
    expect(erroDecimal("0.1234567890123", { escala: 12 })).not.toBe("");
  });
  it("respeita os limites de fração, percentual e pH sem arredondar", () => {
    for (const maximo of [1, 100, 14]) {
      expect(erroDecimal(String(maximo), { maximo })).toBe("");
      expect(erroDecimal(`${maximo}.000001`, { maximo })).not.toBe("");
    }
  });
});
