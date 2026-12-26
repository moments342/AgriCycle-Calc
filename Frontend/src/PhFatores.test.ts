import { describe, expect, it } from "vitest";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { PhPersonalizado, resolverPh } from "./PhFatores";

const controle = { ativo: true, campos: ["ph"] };
const contexto = { fatoresRegionais: { soilPh: "5.2" }, origemFatores: "Referência congelada", solo: { ph: "7.1", personalizacao: controle } };

describe("pH herdado pelos insumos", () => {
  it("usa a Revisão nas aplicações consolidadas e o Talhão nas distribuídas", () => {
    expect(resolverPh(contexto)).toMatchObject({ valor: "7.1", origem: "Ajuste da Revisão" });
    expect(resolverPh(contexto, { ph: "8.1", personalizacao: controle })).toMatchObject({ valor: "8.1", origem: "Ajuste do Talhão" });
  });
  it("usa a referência regional quando os ajustes estão desligados", () => {
    const automatico = { ...contexto, solo: { ...contexto.solo, personalizacao: { ...controle, ativo: false } } };
    expect(resolverPh(automatico, { ph: "9", personalizacao: { ...controle, ativo: false } })).toMatchObject({ valor: "5.2", origem: "Referência regional" });
  });
  it("mantém pendente um ajuste selecionado vazio", () => {
    expect(resolverPh(contexto, { ph: "", personalizacao: controle })).toMatchObject({ valor: "", origem: "Ajuste do Talhão" });
  });
  it("busca o dado necessário fora da etapa quando falta referência regional", () => {
    expect(resolverPh({ fatoresRegionais: {}, origemFatores: "", solo: { phNecessario: "6.8" } })).toMatchObject({ valor: "6.8", origem: "Dado necessário da Revisão" });
  });
  it("mostra o pH necessário do Talhão sem apresentar outro valor como herdado", () => {
    const html = renderToStaticMarkup(createElement(PhPersonalizado, {
      solo: { phNecessario: "8", ph: "5", personalizacao: { ativo: false, campos: ["ph"] } },
      referencia: resolverPh({ fatoresRegionais: {}, origemFatores: "", solo: { phNecessario: "6.8" } }),
      nome: "pH do solo em Norte", escopo: "do Talhão Norte", alterar: () => undefined, personalizacaoAberta: false,
    }));
    expect(html).toContain('value="8,00"');
    expect(html).not.toContain("pH herdado");
    expect(html).not.toContain("Informe o dado necessário");
    expect(html).toContain("pH guardado e fora do cálculo: 5,00");
  });
});
