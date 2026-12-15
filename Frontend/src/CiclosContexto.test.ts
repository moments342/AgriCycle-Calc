import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { ContextoAmbientalCicloForm, ContextoCarbonoCicloForm } from "./Ciclos";
import type { ContextoAmbientalCiclo } from "./ciclosApi";

describe("contexto ambiental do Ciclo", () => {
  it("apresenta medidas de irrigação e raiz com unidade e origem preservadas", () => {
    const contexto: ContextoAmbientalCiclo = {
      irrigacaoMmAno: { valor: "120", unidade: "mm/ano", escala: 6 },
      profundidadeRaizM: { valor: "0.3", unidade: "m", escala: 6 },
      origens: { irrigacaoMmAno: "Registro de irrigação", profundidadeRaizM: "Perfil de solo" },
    };
    const html = renderToStaticMarkup(createElement(ContextoAmbientalCicloForm, { contexto, alterar: () => undefined }));
    expect(html).toContain("Dados ambientais do Ciclo");
    expect(html).toContain("Irrigação anual");
    expect(html).not.toContain("Fonte da irrigação");
    expect(html).not.toContain("Registro de irrigação");
    expect(html).toContain("Profundidade efetiva de raiz");
    expect(html).not.toContain("Perfil de solo");
    expect(html).toContain("mm/ano");
  });

  it.each([undefined, "SOLO"] as const)("oculta solos orgânicos legados no formulário %s", grupo => {
    const html = renderToStaticMarkup(createElement(ContextoAmbientalCicloForm, { contexto: {
      tipoSoloOrganico: "GRASSLAND", tipoResiduoQueimado: "MAIZE_RESIDUES", origens: { tipoSoloOrganico: "Cadastro do solo", tipoResiduoQueimado: "Registro da queima" },
      areaSoloOrganicoHa: { valor: "100", unidade: "ha", escala: 6 },
    }, grupo, alterar: () => undefined }));
    expect(html).not.toContain("Pastagem");
    expect(html).not.toContain("solo orgânico");
    expect(html).toContain("Perda de carbono do solo");
    expect(html).not.toContain("Tipo de resíduo queimado");
    expect(html).not.toContain(">GRASSLAND<");
    expect(html).not.toContain(">MAIZE_RESIDUES<");
  });
});

describe("contexto de Carbono do Ciclo", () => {
  it("apresenta fração manual sem citação e a taxa BRLUC com base anual explícita", () => {
    const html = renderToStaticMarkup(createElement(ContextoCarbonoCicloForm, { contexto: {
      fracaoCarbonoMateriaSeca: { valor: "0.475", unidade: "fracao", escala: 6 }, fonteFracaoCarbono: "Referência de carbono",
      lucBrluc: { taxa: { valor: "0", unidade: "tCO2/ha/ano", escala: 6 }, fonteLuc: "BRLUC 2025", periodoBrluc: "2025", produtoAgricola: "Milho", geografiaBrluc: "Mato Grosso" },
    }, alterar: () => undefined }));
    expect(html).toContain("Fração de carbono da matéria seca");
    expect(html).not.toContain("Fonte da fração manual de carbono");
    expect(html).toContain("Taxa anual de LUC (tCO₂/ha/ano)");
    expect(html).toContain('value="0,00"');
    expect(html).not.toContain("Fonte da taxa anual de LUC");
    expect(html).toContain("Ajuda sobre Taxa externa de mudança de uso da terra");
    expect(html).not.toMatch(/Período de referência BRLUC|Produto agrícola da referência LUC|Geografia da referência BRLUC|BRLUC 2025|Mato Grosso/);
  });

  it("não cria a seção de BRLUC quando o contexto está ausente", () => {
    const html = renderToStaticMarkup(createElement(ContextoAmbientalCicloForm, { contexto: {}, alterar: () => undefined }));
    expect(html).not.toContain("Taxa anual de LUC");
  });
});
