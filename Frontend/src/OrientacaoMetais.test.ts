import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { ContextoEditorParametros } from "./EditorParametros";
import { MetaisCiclo, TeoresMetaisAplicacao } from "./MetaisCiclo";
import type { EntradaAgricola } from "./ciclosApi";

describe("destinos públicos da orientação dos metais", () => {
  it("abre o teor ausente da colheita com ajuda contextual e sem input de citação", () => {
    const html = renderToStaticMarkup(createElement(ContextoEditorParametros.Provider, {
      value: { destino: { secao: "PARAMETROS", campo: "metais.teoresColheita.valores.as", etapaId: null, entradaId: null, talhaoId: null } },
    }, createElement(MetaisCiclo, { documento: { schemaVersao: 10, metais: { teoresColheita: { unidade: "mg/kg MS", fonte: "Fonte preservada", valores: { cd: "0" } } } }, alterar: () => undefined })));
    expect(html).not.toContain('value="Fonte preservada"');
    expect(html).not.toContain("Fonte dos teores de metais da colheita<input");
    expect(html).toContain("Teor de As (mg/kg MS)");
    expect(html).toContain('aria-invalid="true"');
    expect(html).toContain("Ajuda sobre teor de As na colheita");
  });

  it("mantém zero como concentração visível e não fornece metais por nome do produto", () => {
    const item: EntradaAgricola = { id: "insumo", tipo: "FERTILIZANTE_MINERAL", produto: "Urea", declaracao: "INFORMADO", quantidade: { valor: "10", unidade: "kg/ha", escala: 6 }, mineral: { grupo: "UREA" }, metais: { teores: { unidade: "mg/kg produto", fonte: "Laudo da amostra", valores: { cd: "0" } } } };
    const html = renderToStaticMarkup(createElement(TeoresMetaisAplicacao, { item, alterar: () => undefined }));
    expect(html).toContain('value="0,00"');
    expect(html).not.toContain('value="Laudo da amostra"');
    expect(html).toContain("Teor de As (mg/kg de produto)");
    expect(html).toContain('aria-label="Ajuda sobre teor de Cd em Urea"');
    expect(html).not.toContain("Fração de matéria seca da entrada");
    expect(html).not.toContain("Densidade usada pelos metais (kg/m³)");
  });
});
