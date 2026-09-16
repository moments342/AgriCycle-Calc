import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { ContextoAmbientalCicloForm } from "./Ciclos";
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
    expect(html).toContain("Fonte da irrigação");
    expect(html).toContain("Registro de irrigação");
    expect(html).toContain("Profundidade efetiva de raiz");
    expect(html).toContain("Perfil de solo");
    expect(html).toContain("mm/ano");
  });

  it("apresenta opções de domínio com rótulos humanos", () => {
    const html = renderToStaticMarkup(createElement(ContextoAmbientalCicloForm, { contexto: {
      tipoSoloOrganico: "GRASSLAND", tipoResiduoQueimado: "MAIZE_RESIDUES", origens: { tipoSoloOrganico: "Cadastro do solo", tipoResiduoQueimado: "Registro da queima" },
    }, alterar: () => undefined }));
    expect(html).toContain("Pastagem");
    expect(html).toContain("Resíduos de milho");
    expect(html).not.toContain(">GRASSLAND<");
    expect(html).not.toContain(">MAIZE_RESIDUES<");
  });
});
