import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { EmissoesView } from "./emissionsWorkspace";
import { AVISO_RESIDUOS_SOLIDOS } from "./residuosSolidosIntake";
import type { CadastroEmissao } from "./types";

describe("workspace de emissoes", () => {
  const motoresSemPastejo: CadastroEmissao["tipoCalculo"][] = ["N2O_AR", "NITRATE_LEACHING"];
  it.each(motoresSemPastejo)("não oferece pastejo no formulário legado de %s", tipoCalculo => {
    const cadastro: CadastroEmissao = { id: "legado", fazendaId: "f", fazendaNome: "Fazenda", talhaoId: "t", talhaoNome: "Talhão",
      dataReferencia: "2026-10-20", tipoCalculo, estado: "PRONTO_PARA_CALCULO", status: "ATIVO", resultado: null };
    const html = renderToStaticMarkup(createElement(EmissoesView, { token: "token", fazendas: [], talhoes: [], cadastros: [cadastro], onChange: async () => undefined }));
    expect(html).not.toContain("N pastejo");
    expect(html).not.toContain("Area solo organico");
    expect(html).not.toContain("Tipo solo organico");
    expect(html).toContain(tipoCalculo === "N2O_AR" ? "NH3 mineral" : "Irrigacao");
  });
  it("usa o catalogo compartilhado no formulario de amonia", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-amonia",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "AMONIA_BR",
      estado: "PRONTO_PARA_CALCULO",
      status: "ATIVO",
      resultado: null,
    };

    const html = renderToStaticMarkup(createElement(EmissoesView, {
      token: "token",
      fazendas: [],
      talhoes: [],
      cadastros: [cadastro],
      fertilizantes: [
        { nome: "Urea", fracaoNitrogenio: 0.45, fracaoP2o5: 0, fracaoK2o: 0, fonte: "MAPA" },
        { nome: "Di-Ammonium Phosphate (DAP)", fracaoNitrogenio: 0.17, fracaoP2o5: 0.45, fracaoK2o: 0, fonte: "MAPA" },
      ],
      onChange: async () => undefined,
    }));

    expect(html).toContain("Di-Ammonium Phosphate (DAP)");
    expect(html).toContain("Unspecified / composicao manual");
    expect(html).toContain("N (%) do catalogo");
    expect(html).toContain("P2O5 (%) do catalogo");
    expect(html).toContain("K2O (%) do catalogo");
    expect(html).toContain("readonly");
    expect(html).toMatch(/<input[^>]*readonly=""[^>]*value="0,00"/);
  });

  it("preserva o registro histórico de resíduos sem oferecer formulário", () => {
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

    expect(html).not.toContain("Tipo de residuo solido");
    expect(html).not.toContain("Quantidade (kg/ha)");
    expect(html).not.toContain("Destino ou tratamento");
    expect(html).not.toContain("Observacao tecnica");
    expect(html).not.toContain("Registrar dado de residuos solidos");
    expect(html).toContain("Embalagens contaminadas");
    expect(html).toContain(AVISO_RESIDUOS_SOLIDOS);
  });

  it("preserva o resultado histórico de operações sem oferecer formulário", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-operacoes",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: {
        id: "resultado-1",
        tipoCalculo: "OPERACOES_AGRICOLAS",
        versaoMotor: "operacoes-agricolas-br-v1",
        operacoesAgricolas: {
          versaoMotor: "operacoes-agricolas-br-v1",
          modoEntrada: "RESUMIDO",
          dieselKgHa: 68,
          biodieselKgHa: 17.6,
          dieselKgPorKgProduto: 0.0068,
          biodieselKgPorKgProduto: 0.00176,
          produtividadeKgHa: 10000,
          consumos: [],
          emissoes: [],
          detalhes: [],
          alertas: [],
        },
        statusCalculo: "CALCULADO",
        detalhes: [],
        alertas: [],
      },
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

    expect(html).not.toContain("Modo de entrada");
    expect(html).not.toContain("Consumo total de combustivel (L/ha)");
    expect(html).not.toContain("Mistura de biodiesel (%)");
    expect(html).toContain("Diesel: 68,00 kg/ha");
    expect(html).toContain("Biodiesel: 17,60 kg/ha");
  });

});
