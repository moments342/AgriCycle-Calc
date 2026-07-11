import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { EmissoesView } from "./emissionsWorkspace";
import { AVISO_RESIDUOS_SOLIDOS } from "./residuosSolidosIntake";
import type { CadastroEmissao } from "./types";

describe("workspace de emissoes", () => {
  it("renderiza o formulario declarado e o aviso de que nao ha calculo LCI", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-11",
      tipoCalculo: "RESIDUOS_SOLIDOS",
      estado: "DADO_DECLARADO",
      status: "ATIVO",
      entradaResiduosSolidos: {
        tipoResiduo: "Embalagens contaminadas",
        quantidadeKgHa: 12.5,
        tratamentoOuDestino: "Logistica reversa",
        observacoes: null,
      },
      resultado: null,
    };
    const html = renderToStaticMarkup(
      createElement(EmissoesView, {
        token: "token",
        fazendas: [],
        talhoes: [],
        cadastros: [cadastro],
        onChange: async () => undefined,
      }),
    );

    expect(html).toContain("Tipo de residuo solido");
    expect(html).toContain("Quantidade (kg/ha)");
    expect(html).toContain("Destino ou tratamento");
    expect(html).toContain("Observacao tecnica");
    expect(html).toContain("Registrar dado de residuos solidos");
    expect(html).toContain("Embalagens contaminadas");
    expect(html).toContain(AVISO_RESIDUOS_SOLIDOS);
  });
});
