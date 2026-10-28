import { createElement } from "react";
import { act, create } from "react-test-renderer";
import { describe, expect, it } from "vitest";
import { ProdutoDaEntrada } from "./ProdutoDaEntrada";
import { tiposEntrada, type EntradaAgricola } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";

const contexto: ContextoInventario = {
  fazenda: { id: "fazenda-1", projetoId: "projeto-1", nome: "Fazenda", produtor: null, areaTotal: "10", areaProdutiva: "10", regiao: { id: "BR", nome: "Brasil", nivel: "PAIS", nomeCanonico: "Brasil", versaoCatalogo: "1" }, arquivado: false, versao: 1 },
  talhoes: [], fatoresRegionais: {}, condicaoClimatica: "WARM", origemClima: "MANUAL", versaoRegional: "1", origemFatores: "CATALOGO",
  catalogos: { culturas: { dados: [] }, fertilizantes: { dados: [{ nome: "Urea", fracaoNitrogenio: 0.45, fracaoP2o5: 0, fracaoK2o: 0, fonte: "Catálogo congelado" }], versao: "1" } },
};

function montar(tipo: EntradaAgricola["tipo"], produto = "", dados: Partial<EntradaAgricola> = {}) {
  let item: EntradaAgricola = { id: "entrada-1", produto, tipo, quantidade: { valor: "100", unidade: "kg/ha", escala: 6 }, declaracao: "INFORMADO", ...dados };
  const props = () => ({ item, contexto, alterar: (proxima: EntradaAgricola) => { item = proxima; tela.update(createElement(ProdutoDaEntrada, props())); }, focoQuantidade: () => null });
  const tela = create(createElement(ProdutoDaEntrada, props()));
  return { tela, item: () => item };
}

describe("produto conforme o tipo de entrada", () => {
  it.each(Object.keys(tiposEntrada).filter(tipo => tipo !== "FERTILIZANTE_MINERAL") as EntradaAgricola["tipo"][])("abre %s sem oferecer fertilizantes", tipo => {
    const { tela } = montar(tipo);
    expect(tela.root.findAllByProps({ type: "search" })).toHaveLength(0);
    expect(tela.root.findAllByProps({ "data-requisito-campo": "produto" }).length).toBeGreaterThan(0);
    expect(JSON.stringify(tela.toJSON())).not.toContain("Buscar no catálogo de fertilizantes");
    tela.unmount();
  });

  it("permite escolher ureia para fertilizante mineral", () => {
    const { tela, item } = montar("FERTILIZANTE_MINERAL");
    const ureia = tela.root.findAllByType("button").find(botao => botao.children.includes("Ureia"));
    expect(ureia).toBeDefined();
    act(() => ureia!.props.onClick({ currentTarget: null }));
    expect(item()).toMatchObject({ produto: "Urea", tipo: "FERTILIZANTE_MINERAL" });
    tela.unmount();
  });

  it("atualiza a busca ao trocar entre corretivo e fertilizante mineral", () => {
    const { tela, item } = montar("CORRETIVO");
    const trocarTipo = (tipo: EntradaAgricola["tipo"]) => act(() => tela.root.findAllByType("select")[0].props.onChange({ target: { value: tipo } }));
    trocarTipo("FERTILIZANTE_MINERAL");
    expect(tela.root.findAllByType("input").some(input => input.props.type === "search")).toBe(true);
    trocarTipo("CORRETIVO");
    expect(tela.root.findAllByType("input").some(input => input.props.type === "search")).toBe(false);
    expect(item().tipo).toBe("CORRETIVO");
    tela.unmount();
  });

  it("mantém o produto e os dados salvos ao abrir uma entrada de corretivo", () => {
    const { tela, item } = montar("CORRETIVO", "Calcário dolomítico");
    expect(tela.root.findByType("input").props.value).toBe("Calcário dolomítico");
    expect(JSON.stringify(tela.toJSON())).not.toContain("Buscar no catálogo de fertilizantes");
    expect(item()).toMatchObject({ produto: "Calcário dolomítico", tipo: "CORRETIVO", quantidade: { valor: "100", unidade: "kg/ha" } });
    tela.unmount();
  });

  it("mantém a composição manual ao selecionar novamente o mesmo tipo mineral", () => {
    const { tela } = montar("FERTILIZANTE_MINERAL");
    const manual = tela.root.findAllByType("button").find(botao => botao.children.includes("Produto não encontrado · informar manualmente"));
    act(() => manual!.props.onClick({ currentTarget: null }));
    act(() => tela.root.findByType("select").props.onChange({ target: { value: "FERTILIZANTE_MINERAL" } }));
    expect(tela.root.findByType("input").props["data-requisito-campo"]).toBe("produto");
    tela.unmount();
  });

  it.each([
    ["CALCARIO_DOLOMITICO", "Calcário dolomítico"],
    ["CALCARIO_NAO_DOLOMITICO", "Calcário não dolomítico"],
  ])("escolhe %s sem substituir o nome do produto", (tipo, produto) => {
    const { tela, item } = montar("CORRETIVO", `${produto} do fornecedor`);
    const escolha = tela.root.findAllByType("select")[1];
    act(() => escolha.props.onChange({ target: { value: tipo }, currentTarget: null }));
    expect(item()).toEqual({ id: "entrada-1", produto: `${produto} do fornecedor`, tipo: "CORRETIVO", co2Fossil: { tipo }, quantidade: { valor: "100", unidade: "kg/ha", escala: 6 }, declaracao: "INFORMADO" });
    expect(tela.root.findAllByType("select")[1].props.value).toBe(tipo);
    expect(tela.root.findByType("input").props.value).toBe(`${produto} do fornecedor`);
    tela.unmount();
  });

  it("permite informar nome e tipo diretamente sem presumir a classificação", () => {
    const { tela, item } = montar("CORRETIVO");
    expect(item().co2Fossil).toBeUndefined();
    act(() => tela.root.findByType("input").props.onChange({ target: { value: "Corretivo do laudo" } }));
    act(() => tela.root.findAllByType("select")[1].props.onChange({ target: { value: "NAO_FONTE_CO2_FOSSIL" } }));
    expect(item()).toMatchObject({ produto: "Corretivo do laudo", tipo: "CORRETIVO", co2Fossil: { tipo: "NAO_FONTE_CO2_FOSSIL" } });
    tela.unmount();
  });

  it("reconhece o calcário salvo sem regravar dados nem perder sua fonte", () => {
    const { tela, item } = montar("CORRETIVO", "Calcário dolomítico", { co2Fossil: { tipo: "CALCARIO_DOLOMITICO", fonte: "Laudo de calagem" } });
    expect(tela.root.findAllByType("select")[1].props.value).toBe("CALCARIO_DOLOMITICO");
    expect(JSON.stringify(tela.toJSON())).toContain("Laudo de calagem");
    expect(item().co2Fossil).toEqual({ tipo: "CALCARIO_DOLOMITICO", fonte: "Laudo de calagem" });
    tela.unmount();
  });
});
