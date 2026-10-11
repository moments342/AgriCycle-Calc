import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { ContextoEditorParametros } from "./EditorParametros";
import { MetaisCiclo, TeoresMetaisAplicacao } from "./MetaisCiclo";
import type { EntradaAgricola } from "./ciclosApi";

describe("destinos públicos da orientação dos metais", () => {
  it("abre a fonte comum da colheita sem exigir selecionar um metal primeiro", () => {
    const html = renderToStaticMarkup(createElement(ContextoEditorParametros.Provider, {
      value: { destino: { secao: "PARAMETROS", campo: "metais.teoresColheita.fonte", etapaId: null, entradaId: null, talhaoId: null } },
    }, createElement(MetaisCiclo, { documento: { schemaVersao: 10, metais: { teoresColheita: { unidade: "mg/kg MS", fonte: "Fonte preservada", valores: { cd: "0" } } } }, alterar: () => undefined })));
    expect(html).toContain('value="Fonte preservada"');
    expect(html).toContain("Fonte dos teores de metais da colheita");
    expect(html).toContain("não certificam equivalência analítica");
  });

  it("mantém zero como concentração visível e não fornece metais por nome do produto", () => {
    const item: EntradaAgricola = { id: "insumo", tipo: "FERTILIZANTE_MINERAL", produto: "Urea", declaracao: "INFORMADO", quantidade: { valor: "10", unidade: "kg/ha", escala: 6 }, mineral: { grupo: "UREA" }, metais: { teores: { unidade: "mg/kg produto", fonte: "Laudo da amostra", valores: { cd: "0" } } } };
    const html = renderToStaticMarkup(createElement(TeoresMetaisAplicacao, { item, alterar: () => undefined }));
    expect(html).toContain('value="0"');
    expect(html).toContain("Laudo da amostra");
    expect(html).toContain("Teor de As (mg/kg de produto)");
    expect(html).toContain("zero informado continua sendo um valor válido");
  });
});
