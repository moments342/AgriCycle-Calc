import { createElement } from "react";
import { act, create } from "react-test-renderer";
import { describe, expect, it } from "vitest";
import { SeletorDefensivo } from "./SeletorDefensivo";
import { produtoIcv } from "./catalogoInsumosIcv";
import { ProdutoDaEntrada } from "./ProdutoDaEntrada";
import { unidadesAplicacao } from "./AplicacoesAgricolas";
import { PestLciEntrada } from "./PestLciCiclo";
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
  const tela = create(createElement(ProdutoDaEntrada, props()), {
    // A busca usa o próprio campo como destino de foco ao cancelar uma troca.
    createNodeMock: node => node.type === "input" ? { focus() {} } : null,
  });
  const escolherFertilizante = (nome: string) => {
    const lista = tela.root.findByProps({ role: "listbox", "aria-label": "Fertilizantes do catálogo" });
    const opcao = lista.findAllByProps({ role: "option" }).find(o => o.children.includes(nome));
    expect(opcao).toBeDefined();
    act(() => opcao!.props.onClick());
  };
  return { tela, item: () => item, escolherFertilizante };
}

describe("produto conforme o tipo de entrada", () => {
  it.each(["OPERACAO", "COMBUSTIVEL", "ENERGIA", "EMBALAGEM"] as const)("preserva a entrada antiga sem oferecer %s na lista de tipos", tipo => {
    const { tela, item } = montar(tipo, "Aplicação antiga");
    const seletor = tela.root.findAllByType("select")[0];
    expect(seletor.props.value).toBe("");
    expect(seletor.findAllByProps({ value: tipo })).toHaveLength(0);
    expect(item()).toMatchObject({ tipo, produto: "Aplicação antiga" });
    act(() => seletor.props.onChange({ target: { value: "MATERIAL" } }));
    expect(item()).toMatchObject({ tipo: "MATERIAL", produto: "Aplicação antiga" });
    expect(tela.root.findAllByProps({ value: tipo })).toHaveLength(0);
    tela.unmount();
  });

  it.each(Object.keys(tiposEntrada).filter(tipo => tipo !== "FERTILIZANTE_MINERAL") as EntradaAgricola["tipo"][])("abre %s sem oferecer fertilizantes", tipo => {
    const { tela } = montar(tipo);
    expect(tela.root.findAllByProps({ role: "combobox" })).toHaveLength(0);
    expect(tela.root.findAllByProps({ "data-requisito-campo": "produto" }).length > 0).toBe(!["AGUA", "DEFENSIVO"].includes(tipo));
    expect(JSON.stringify(tela.toJSON())).not.toContain("Buscar no catálogo de fertilizantes");
    tela.unmount();
  });

  // Agrupamentos de Input Data em docs/pesquisa-planilha/amonia/amonia.md.
  it.each([
    [152, "AMMONIUM_NITRATE_AN"], [246, "AMMONIUM_NITRATE_AN"],
    [163, "AMMONIUM_PHOSPHATE_AP"], [224, "AMMONIUM_PHOSPHATE_AP"], [266, "AMMONIUM_PHOSPHATE_AP"],
    [174, "AMMONIUM_SULPHATE_AS"], [184, "ANHYDROUS_AMMONIA"], [194, "ANHYDROUS_AMMONIA"],
    [204, "CALCIUM_AMMONIUM_NITRATE_CAN"], [214, "N_SOLUTIONS"], [278, "N_SOLUTIONS"], [288, "N_SOLUTIONS"],
    [298, "NK_FERTILIZER"], [309, "NP_FERTILIZER"], [320, "NPK_FERTILIZER"],
    [415, "UREA"], [425, "UREA"], [435, "UREA"], [445, "OTHER_STRAIGHT_COMPOUNDS"],
    [352, undefined], [384, undefined], [332, undefined],
  ] as const)("seleciona C%i e preenche apenas o grupo inequívoco do produto", (linha, grupo) => {
    const { tela, item, escolherFertilizante } = montar("FERTILIZANTE_MINERAL");
    const referencia = produtoIcv(`ICV25-C${linha}`)!;
    escolherFertilizante(referencia.rotulo!);
    expect(item()).toMatchObject({ produto: referencia.nome, referenciaIcv: referencia.codigo, tipo: "FERTILIZANTE_MINERAL" });
    expect(item().mineral?.grupo).toBe(grupo);
    tela.unmount();
  });

  it.each([undefined, "ICV25-C415"])("ao selecionar novamente a ureia, completa o grupo vazio e preserva a densidade e a escolha manual (%s)", referenciaIcv => {
    for (const grupo of ["", "N_SOLUTIONS"]) {
      const { tela, item, escolherFertilizante } = montar("FERTILIZANTE_MINERAL", "Urea", { referenciaIcv, mineral: { grupo, densidadeKgM3: "900" } });
      const botao = tela.root.findAllByType("button").find(b => b.children.includes("Trocar produto"));
      act(() => botao!.props.onClick());
      escolherFertilizante("Ureia");
      expect(item()).toMatchObject({ referenciaIcv: "ICV25-C415", mineral: { grupo: grupo || "UREA", densidadeKgM3: "900" } });
      tela.unmount();
    }
  });

  it("seleciona mineral da ICVCalc mesmo sem composição congelada na Revisão", () => {
    const { tela, item, escolherFertilizante } = montar("FERTILIZANTE_MINERAL");
    escolherFertilizante("Termofosfato magnesiano");
    expect(item()).toMatchObject({ produto: "Magnesium Thermophosphate", referenciaIcv: "ICV25-C256" });
    expect(item().mineral?.composicaoManual).toBeUndefined();
    tela.unmount();
  });

  it("preserva a origem da cal do catálogo sem exibir a referência da planilha", () => {
    const { tela, item } = montar("CORRETIVO");
    const seletor = tela.root.findAllByType("select").find(s => s.props["data-requisito-campo"] === "referenciaIcv");
    act(() => seletor!.props.onChange({ target: { value: "ICV25-C99" }, currentTarget: null }));
    expect(item().co2Fossil?.fonte).toContain("Input Data!C99 · BR - Calc!E191:E192");
    expect(JSON.stringify(tela.toJSON())).not.toMatch(/Origem registrada|Input Data!C99|BR - Calc!E191:E192/);
    tela.unmount();
  });

  it("mapeia o calcário magnesiano para a classe de CO₂ existente", () => {
    const { tela, item } = montar("CORRETIVO");
    const seletor = tela.root.findAllByType("select").find(s => s.props["data-requisito-campo"] === "referenciaIcv");
    act(() => seletor!.props.onChange({ target: { value: "ICV25-C128" }, currentTarget: null }));
    expect(item()).toMatchObject({ produto: "Magnesian Limestone", referenciaIcv: "ICV25-C128", co2Fossil: { tipo: "CALCARIO_NAO_DOLOMITICO" } });
    tela.unmount();
  });

  it("sugere a unidade de água somente antes de informar a dose", () => {
    for (const valor of ["", "100"]) {
      const { tela, item } = montar("AGUA", "", { quantidade: { valor, unidade: "kg/ha", escala: 6 } });
      const seletor = tela.root.findAllByType("select").find(s => s.props["data-requisito-campo"] === "referenciaIcv");
      act(() => seletor!.props.onChange({ target: { value: "ICV25-C46" }, currentTarget: null }));
      expect(item().quantidade).toMatchObject({ valor, unidade: valor ? "kg/ha" : "m3/ha" });
      expect(unidadesAplicacao(item().tipo, undefined, item().referenciaIcv)).toEqual(["m3/ha", "m3", "L/ha", "L"]);
      tela.unmount();
    }
  });

  it("classifica uma mistura genérica sem criar uma substância PestLCI fictícia", () => {
    const { tela, item } = montar("DEFENSIVO");
    const seletor = tela.root.findAllByType("select").find(s => s.props["data-requisito-campo"] === "classeDefensivo");
    act(() => seletor!.props.onChange({ target: { value: "FUNGICIDA" }, currentTarget: null }));
    const referencia = produtoIcv("ICV25-C701")!;
    act(() => tela.root.findByType(SeletorDefensivo).props.selecionar(referencia.nome, null, referencia));
    expect(item()).toMatchObject({ produto: "Fungicide, mix for maize crops", classeDefensivo: "FUNGICIDA", referenciaIcv: "ICV25-C701" });
    const pestLci = create(createElement(PestLciEntrada, { item: item(), alterar: () => undefined }));
    expect(pestLci.root.findAllByType("button").some(b => b.children.includes("Adicionar ingredientes do catálogo"))).toBe(false);
    expect(item().pestLci).toBeUndefined();
    pestLci.unmount();
    tela.unmount();
  });

  it("registra muda como material de plantio e oferece dose por peça sem alterar a quantidade", () => {
    const { tela, item } = montar("SEMENTE", "Muda de café");
    const material = tela.root.findAllByType("select")[1];
    act(() => material.props.onChange({ target: { value: "MUDA" } }));
    expect(item()).toMatchObject({ tipo: "SEMENTE", materialPlantio: "MUDA", quantidade: { valor: "100", unidade: "kg/ha" } });
    expect(unidadesAplicacao(item().tipo, item().materialPlantio)).toContain("un");
    expect(unidadesAplicacao("SEMENTE", "INOCULANTE")).not.toContain("un");
    tela.unmount();
  });

  it("mantém a classe selecionada ao informar um defensivo manualmente", () => {
    const { tela, item } = montar("DEFENSIVO");
    const campo = tela.root.findAllByType("select").find(s => s.props["data-requisito-campo"] === "classeDefensivo");
    expect(tela.root.findByType("button").props.disabled).toBe(true);
    act(() => campo!.props.onChange({ target: { value: "FUNGICIDA" }, currentTarget: null }));
    const seletor = tela.root.findByType(SeletorDefensivo);
    expect(seletor.props.classe).toBe("FUNGICIDA");
    act(() => seletor.props.informarManual(null));
    act(() => tela.root.findByType("input").props.onChange({ target: { value: "Produto do laudo" } }));
    expect(item()).toMatchObject({ produto: "Produto do laudo", classeDefensivo: "FUNGICIDA" });
    tela.unmount();
  });

  it("completa ingredientes faltantes sem substituir os resultados externos já digitados", () => {
    const existente = { id: "registrado", substancia: "Epoxiconazole", cas: "133855-98-8", versao: "externa",
      inicial: { AIR: { valor: "0.1", unidade: "kg/ha", escala: 12 } }, secundaria: {} };
    const item: EntradaAgricola = { id: "1", tipo: "DEFENSIVO", produto: "Abacus HC", quantidade: { valor: "", unidade: "kg/ha", escala: 6 },
      declaracao: "INFORMADO", pestLci: [existente] };
    let atualizado: EntradaAgricola | undefined;
    const tela = create(createElement(PestLciEntrada, { item, alterar: proxima => { atualizado = proxima; } }));
    const adicionar = tela.root.findAllByType("button").find(botao => botao.children.includes("Adicionar ingredientes do catálogo"));
    act(() => adicionar!.props.onClick());
    expect(atualizado?.pestLci).toEqual([existente, {
      id: expect.any(String), substancia: "Pyraclostrobin", cas: "175013-18-0", versao: "", inicial: {}, secundaria: {},
    }]);
    tela.unmount();
  });

  it("atualiza a busca ao trocar entre corretivo e fertilizante mineral", () => {
    const { tela, item } = montar("CORRETIVO");
    const trocarTipo = (tipo: EntradaAgricola["tipo"]) => act(() => tela.root.findAllByType("select")[0].props.onChange({ target: { value: tipo } }));
    trocarTipo("FERTILIZANTE_MINERAL");
    expect(tela.root.findAllByType("input").some(input => input.props.role === "combobox")).toBe(true);
    trocarTipo("CORRETIVO");
    expect(tela.root.findAllByType("input").some(input => input.props.role === "combobox")).toBe(false);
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
    expect(JSON.stringify(tela.toJSON())).not.toContain("Laudo de calagem");
    expect(item().co2Fossil).toEqual({ tipo: "CALCARIO_DOLOMITICO", fonte: "Laudo de calagem" });
    tela.unmount();
  });
});
