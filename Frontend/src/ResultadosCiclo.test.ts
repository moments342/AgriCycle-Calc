import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { describe, expect, it, vi } from "vitest";
import { MotorPreviaCard, OrigemResultado, PreviaCiclos, ResultadoMotor, textoBloqueio, situacaoMotor } from "./ResultadosCiclo";
import type { BiomassaQueimadaResultado, CarbonUptakeResultado, Co2FossilResultado, LucBrlucResultado } from "./types";
import { ciclosApi, type ComposicoesLegadasSnapshot, type PreviaRevisao, type SnapshotCiclo } from "./ciclosApi";
import { ResultadoMetaisPesados } from "./ErosaoResultados";
import { ResumoPrevia } from "./ResumoPrevia";
import { revisoesApi, type ResultadoFinalizado } from "./revisoesApi";
import type { MetaisPesadosResultado } from "./types";

const snapshot: SnapshotCiclo = {
  id: "snapshot-ambiental",
  loteId: "lote-1",
  motor: "NITRATE_LEACHING",
  versaoMotor: "nitrate-v1",
  situacao: "ATUAL",
  instante: "2026-09-16T12:00:00Z",
  contextoRevisao: {
    fazenda: { id: "fazenda-1", projetoId: "projeto-1", nome: "Fazenda", produtor: null, areaTotal: "10", areaProdutiva: "10", regiao: { id: "BR", nome: "Brasil", nivel: "PAIS", nomeCanonico: "Brasil", versaoCatalogo: "1" }, arquivado: false, versao: 1 },
    talhoes: [], fatoresRegionais: {}, condicaoClimatica: "WARM", origemClima: "MANUAL", versaoRegional: "1", origemFatores: "CATALOGO",
    catalogos: { culturas: { dados: [] }, fertilizantes: { dados: [], versao: "1" } },
  },
  documento: { schemaVersao: 4, nome: "Ciclo", culturaCodigo: "MAIZE", dataInicial: "2026-01-01", dataFinal: "2026-12-31",
    area: { valor: "2", unidade: "ha", escala: 6 }, producao: { valor: "6", unidade: "t", escala: 6 }, talhaoIds: [], etapas: [] },
  adaptacao: { areaHa: 2, producaoTon: 6, versaoAdaptador: "adapter-v1" },
  aplicacoesNormalizadas: [],
  origensAmbientais: [{ tipo: "AMBIENTAL", campo: "irrigacaoMmAno", valor: 0, unidade: "mm/ano", fonte: "Registro de irrigação" }],
};

describe("consulta de resultados do inventário", () => {
  const completa: PreviaRevisao = {
    revisaoId: "r", revisaoVersao: 4, capacidadesNaoIntegradas: [], bloqueiosPublicacao: ["MOTORES_PENDENTES"],
    resumoCiclos: [{ id: "c1", numero: 1, nome: "Norte", estado: "RASCUNHO" }, { id: "c2", numero: 2, nome: "Sul", estado: "CONCLUIDO" }],
    motores: [
      { cicloId: "c1", cicloNumero: 1, cicloNome: "Norte", motor: "AMONIA", situacao: "PENDENTE", motivo: "Falta informar a dose." },
      { cicloId: "c1", cicloNumero: 1, cicloNome: "Norte", motor: "NO2", situacao: "PENDENTE", motivo: "Falta informar a dose." },
      { cicloId: "c2", cicloNumero: 2, cicloNome: "Sul", motor: "NO2", situacao: "ATUAL" },
      { cicloId: "c2", cicloNumero: 2, cicloNome: "Sul", motor: "N2O_AR", situacao: "BLOQUEADO" },
      { cicloId: "c2", cicloNumero: 2, cicloNome: "Sul", motor: "LUC_BRLUC", situacao: "DESATUALIZADO" },
      { cicloId: "c2", cicloNumero: 2, cicloNome: "Sul", motor: "METAIS_PESADOS", situacao: "COM_ERRO" },
      { cicloId: "c2", cicloNumero: 2, cicloNome: "Sul", motor: "BIOMASSA_QUEIMADA", situacao: "NAO_APLICAVEL" },
    ],
    contribuicoes: [{ id: "co", cicloId: "c2", codigoFluxo: "CO_AR", quantidadeAbsoluta: 3, unidade: "kg",
      produtoReferencia: "maize", mapeamento: "VALIDADO", baseTemporal: "CICLO" }],
  };
  const props = { token: "teste", revisaoId: "r", onVoltar: () => undefined };
  const doNorte = { ...completa, motores: completa.motores.slice(0, 2), contribuicoes: [] };

  it("abre o ciclo selecionado com todas as opções, agrupa a causa comum e limpa os filtros juntos", async () => {
    const previa = vi.spyOn(ciclosApi, "previa").mockImplementation(async (_, __, f) => f?.cicloId ? doNorte : completa);
    const corrigir = vi.fn();
    let tela!: ReactTestRenderer;
    try {
      await act(async () => { tela = create(createElement(PreviaCiclos, { ...props, cicloInicialId: "c1", apenasPendenciasInicial: true, onCorrigirCiclo: corrigir })); });
      const titulos = () => tela.root.findAllByType("article").map(a => a.props["aria-label"]);
      const seletores = tela.root.findAllByType("select");
      expect(seletores[0].props.value).toBe("c1");
      expect(seletores[1].findAllByType("option").map(o => o.props.value)).toContain("N2O_AR");
      expect(seletores[2].findAllByType("option").map(o => o.props.value)).toContain("maize");
      expect(titulos()).toEqual(["Ciclo 1 · 2 cálculos pendentes"]);
      expect(JSON.stringify(tela.toJSON()).match(/Falta informar a dose/g)).toHaveLength(1);
      act(() => tela.root.findByProps({ "aria-label": "Corrigir Ciclo 1" }).props.onClick());
      expect(corrigir).toHaveBeenCalledWith("c1");
      await act(async () => { tela.root.findAllByType("button").find(b => b.children.includes("Ver inventário inteiro"))!.props.onClick(); });
      expect(tela.root.findByType("input").props.checked).toBe(false);
      expect(tela.root.findAllByType("select")[0].props.value).toBe("");
      expect(titulos()).toContain("NO₂ · Ciclo 2 · Atual");
      const consultas = previa.mock.calls.length;
      act(() => tela.root.findByType("input").props.onChange({ target: { checked: true } }));
      expect(previa).toHaveBeenCalledTimes(consultas);
      expect(titulos()).toEqual(["Ciclo 1 · 2 cálculos pendentes", "N₂O · Ciclo 2 · Bloqueado",
        "Mudança de uso da terra · Ciclo 2 · Desatualizado", "Metais pesados · Ciclo 2 · Com erro"]);
      act(() => tela.root.findByProps({ "aria-label": "Corrigir N₂O do Ciclo 2" }).props.onClick());
      expect(corrigir).toHaveBeenCalledWith("c2", "N2O_AR");
    } finally {
      previa.mockRestore();
      act(() => tela?.unmount());
    }
  });

  it("descarta o retorno atrasado do ciclo depois de abrir o inventário inteiro", async () => {
    let concluir!: (d: PreviaRevisao) => void;
    const atrasada = new Promise<PreviaRevisao>(resolve => { concluir = resolve; });
    const previa = vi.spyOn(ciclosApi, "previa").mockImplementation(async (_, __, f) => f?.cicloId ? atrasada : completa);
    let tela!: ReactTestRenderer;
    try {
      await act(async () => { tela = create(createElement(PreviaCiclos, { ...props, cicloInicialId: "c1", somenteLeitura: true, onCorrigirCiclo: vi.fn() })); });
      await act(async () => { tela.root.findAllByType("button").find(b => b.children.includes("Ver inventário inteiro"))!.props.onClick(); });
      await act(async () => { concluir(doNorte); });
      expect(tela.root.findAllByType("select")[0].props.value).toBe("");
      expect(JSON.stringify(tela.toJSON())).toContain("NO₂ · Ciclo 2 · Atual");
      expect(tela.root.findAllByType("button").some(b => b.children.includes("Corrigir"))).toBe(false);
    } finally {
      previa.mockRestore();
      act(() => tela?.unmount());
    }
  });

  it("mantém o resultado oficial inteiro, sem chamar a prévia nem oferecer edição", async () => {
    const previa = vi.spyOn(ciclosApi, "previa");
    const oficial = vi.spyOn(revisoesApi, "resultado").mockResolvedValue({
      revisao: { numero: 1 }, resultados: completa, finalizadaEm: "2026-11-01", autorNome: "Assistente",
    } as ResultadoFinalizado);
    let tela!: ReactTestRenderer;
    try {
      await act(async () => { tela = create(createElement(PreviaCiclos, { ...props, oficial: true, finalizada: true,
        apenasPendenciasInicial: true, cicloInicialId: "c1", onCorrigirCiclo: vi.fn() })); });
      expect(previa).not.toHaveBeenCalled();
      expect(oficial).toHaveBeenCalledWith("teste", "r");
      expect(JSON.stringify(tela.toJSON())).toContain("NO₂ · Ciclo 2 · Atual");
      expect(JSON.stringify(tela.toJSON())).not.toMatch(/Corrigir|Mostrar apenas pendências|Filtrar por Ciclo/);
    } finally {
      previa.mockRestore();
      oficial.mockRestore();
      act(() => tela?.unmount());
    }
  });

  it("separa o CO₂ removido do emitido, com base e quantidade visíveis nas linhas recolhidas", () => {
    const html = renderToStaticMarkup(createElement(ResumoPrevia, { nomesMotor: {}, dados: { ...completa,
      subtotalValidado: ["REMOCAO_DO_AR", "SAIDA"].map((direcao, i) => ({
        codigoFluxo: "CO2_AR", substancia: "CO2", compartimento: "AR", direcao, unidade: "kg",
        quantidadeAbsoluta: i ? 146.67 : 9509.50, baseTemporal: "CICLO", contribuicaoIds: [String(i)], normalizacoes: [],
      })),
    } }));
    expect(html).toMatch(/<summary>[^]*?CO₂ removido do ar[^]*?Ciclo · Remoção do ar[^]*?9\.509,50 kg[^]*?<\/summary>/);
    expect(html).toMatch(/<summary>[^]*?CO₂ emitido para o ar[^]*?Ciclo · Saída[^]*?146,67 kg[^]*?<\/summary>/);
    expect(html).not.toContain("<details open");
  });
});

describe("proveniência do snapshot de Ciclo", () => {
  it("apresenta origens ambientais publicadas em coleção separada", () => {
    const html = renderToStaticMarkup(createElement(OrigemResultado, { snapshot }));
    expect(html).toContain("Dados ambientais considerados");
    expect(html).toContain("Irrigação");
    expect(html).toContain("Registro de irrigação");
  });

  it("preserva uma referência por Talhão mesmo quando os valores ambientais coincidem", () => {
    const talhoes = ["Norte", "Sul"].map(nome => ({ id: nome, nome, fazendaId: "fazenda-1", area: "1", versao: 1 }));
    const origensAmbientais = talhoes.map(talhao => ({ ...snapshot.origensAmbientais![0], talhaoId: talhao.id }));
    const html = renderToStaticMarkup(createElement(OrigemResultado, { snapshot: {
      ...snapshot, contextoRevisao: { ...snapshot.contextoRevisao, talhoes }, origensAmbientais,
      adaptacao: { areaHa: 2, producaoTon: null, origensAmbientais },
    } }));
    expect(html).toContain("Norte · Irrigação: 0,00 mm/ano");
    expect(html).toContain("Sul · Irrigação: 0,00 mm/ano");
    expect(html.match(/Registro de irrigação/g)).toHaveLength(2);
    expect(html).not.toContain("não disponível t");
  });
});

describe("bloqueios de publicação", () => {
  it("explica a declaração de que não houve queima sem pedir providências ou afirmar emissão zero", () => {
    const html = renderToStaticMarkup(createElement(MotorPreviaCard, { motor: {
      cicloId: "c", cicloNumero: 1, cicloNome: "Milho", motor: "BIOMASSA_QUEIMADA", situacao: "NAO_APLICAVEL",
      motivo: "A ocorrência de queima foi declarada como não ocorrida.", orientacao: "Confira os dados e as fontes indicados para este cálculo.",
    }, contribuicoes: [] }));
    expect(html).toContain("Não aplicável");
    expect(html).toContain("não houve queima de biomassa");
    expect(html).not.toMatch(/Confira|não ocorrida|zero/);
  });

  it("distingue resultados desatualizados e motores não aplicáveis", () => {
    expect(situacaoMotor("DESATUALIZADO")).toBe("Desatualizado");
    expect(situacaoMotor("NAO_APLICAVEL")).toBe("Não aplicável");
    expect(situacaoMotor("BLOQUEADO")).toBe("Bloqueado");
    expect(situacaoMotor("NAO_CALCULADO")).toBe("Ainda não calculado");
  });
  it("apresenta códigos conhecidos em linguagem de domínio e não expõe códigos desconhecidos", () => {
    expect(textoBloqueio("MOTORES_PENDENTES")).toBe("Alguns cálculos ainda precisam de dados ou de resultados de outros cálculos. Confira as pendências indicadas.");
    expect(textoBloqueio("CODIGO_INTERNO_NAO_PUBLICAVEL")).toBe("Ainda há um impedimento para finalizar os resultados. Confira os itens indicados e resolva as pendências.");
    expect(textoBloqueio("CODIGO_INTERNO_NAO_PUBLICAVEL")).not.toContain("CODIGO_INTERNO_NAO_PUBLICAVEL");
  });
});

describe("resultados de Carbono do Ciclo", () => {
  it("mostra remoção positiva e direção própria sem transformar a saída em saldo ou CO2e", () => {
    const resultado: CarbonUptakeResultado = {
      versaoMotor: "carbon-v1", culturaFcr: "MAIZE", nomeCulturaFcr: "Milho", rendimentoFrescoKgHa: 3000,
      fracaoMateriaSeca: 0.87, fracaoMateriaSecaOrigem: "FCR_DATA", rendimentoMateriaSecaKgHa: 2610,
      fracaoCarbonoMateriaSeca: 0.475, fracaoCarbonoOrigem: "PADRAO_WFLDB_2019", carbonoMateriaSecaKgHa: 1239.75,
      co2CapturadoKgHa: 4545.75, co2CapturadoKgTalhao: 9091.5, porToneladaKgCo2: 1515.25, detalhes: [], alertas: [],
    };
    const html = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "CARBON_UPTAKE", resultado, contribuicao: {
      id: "contrib-carbono", cicloId: "ciclo-1", snapshotId: "snapshot-carbono", codigoFluxo: "CO2_AR", quantidadeAbsoluta: 9091.5,
      unidade: "kg CO2", mapeamento: "CARBON_UPTAKE", baseTemporal: "CICLO", direcao: "REMOCAO_DO_AR", natureza: "REMOCAO",
    } }));
    expect(html).toContain("Remoção de CO₂ da atmosfera pela produção");
    expect(html).toContain("9.091,50 kg CO₂");
    expect(html).toContain("remoção do ar");
    expect(html).toContain("FCR da cultura");
    expect(html).toContain("Padrão de carbono WFLDB 2019");
    expect(html).not.toContain("FCR_DATA");
    expect(html).not.toContain("PADRAO_WFLDB_2019");
    expect(html).not.toContain("CO2e");
    expect(html).not.toContain("saldo");
  });

  it("expõe componentes fósseis e a base anual de BRLUC sem os campos históricos", () => {
    const fossil: Co2FossilResultado = {
      versaoMotor: "fossil-v1", calcarioNaoDolomiticoKg: 0, calcarioDolomiticoKg: 0, ureiaKg: 200, uanKg: 0, uasKg: 0,
      componentes: { calcarioNaoDolomiticoKgCo2: 0, calcarioDolomiticoKgCo2: 0, ureiaKgCo2: 146.666667, uanKgCo2: 0, uasKgCo2: 0 },
      carbonoEmitidoKgC: 40, co2FossilKg: 146.666667, co2FossilKgHa: 73.3333335, porToneladaKgCo2: 24.4444445, detalhes: [], alertas: [],
    };
    const luc: LucBrlucResultado = {
      versaoMotor: "luc-v1", emissaoLucTco2HaAno: 0, fonteLuc: "BRLUC 2025", periodoBrluc: "2025", produtoAgricola: "Milho", geografiaBrluc: "Mato Grosso",
      co2LucKgHaAno: 0, co2LucKgTalhaoAno: 0, porToneladaKgCo2: 0, detalhes: [], alertas: [],
    };
    const lucZeroSemMetadados: LucBrlucResultado = { ...luc, fonteLuc: null, periodoBrluc: null, produtoAgricola: null, geografiaBrluc: null,
      alertas: ["LUC BRLUC sem taxa informada; resultado tratado como zero conforme D227 vazio."] };
    const fossilHtml = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "CO2_FOSSIL", resultado: fossil }));
    const lucHtml = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "LUC_BRLUC", resultado: luc, contribuicao: {
      id: "contrib-luc", cicloId: "ciclo-1", snapshotId: "snapshot-luc", codigoFluxo: "LUC_BRLUC", quantidadeAbsoluta: 0,
      unidade: "kg CO2", mapeamento: "LUC_BRLUC", baseTemporal: "ANUAL", direcao: "SAIDA", natureza: "EMISSAO",
    } }));
    const lucZeroHtml = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "LUC_BRLUC", resultado: lucZeroSemMetadados }));
    expect(fossilHtml).toContain("CO₂ fóssil das aplicações");
    expect(fossilHtml).toContain("146,67 kg CO₂");
    const legado = { ...fossil };
    Reflect.deleteProperty(legado, "componentes");
    const semComponentes = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "CO2_FOSSIL", resultado: legado }));
    expect(semComponentes).not.toContain("200,00 kg CO₂");
    expect(semComponentes).toContain("<dt>Ureia</dt><dd>Não disponível</dd>");
    expect(semComponentes).toContain("146,67 kg CO₂");
    expect(lucHtml).toContain("0,00 kg CO₂/ano");
    expect(lucHtml).toContain("Base anual explícita");
    expect(lucHtml).not.toMatch(/BRLUC 2025|Período BRLUC|Produto agrícola|Geografia/);
    expect(lucHtml).toContain("tCO₂/ha/ano");
    expect(lucZeroHtml).not.toContain("Não exigida para taxa zero");
    expect(lucZeroHtml).toContain("Taxa zero informada explicitamente.");
    expect(lucZeroHtml).not.toContain("D227");
  });
});

it("formata parâmetros de metais por elemento e mantém ausências distintas de zero", () => {
  const valores = { cd: 2.5, cu: 0, pb: null, cr: null, hg: null, as: null };
  const resultado: MetaisPesadosResultado = { versaoMotor: "v1", origemSoloErodido: "MEDIDO", soloErodidoKgHaAno: 2, alertas: [],
    fatorAcumulacao: 1, origemFatorAcumulacao: "PADRAO_WFLDB_BR", fatorErosaoAteAgua: 0.2, origemFatorErosaoAteAgua: "PADRAO_WFLDB_BR",
    fatorPraticaConservacionista: 0.5, rErosividade: 1, kErodibilidade: 1, lsDeclividade: 1, c1FatorCultura: 1, c2FatorPreparoSolo: 1,
    teorSoloMgKg: valores, erosaoAguaSuperficialMgHaAno: valores, erosaoAguaSuperficialKgHaAno: valores,
    erosaoAguaSuperficialKgTalhaoAno: valores, erosaoAguaSuperficialPorToneladaKg: valores,
    entradaMineralMgHaAno: valores, entradaManureMgHaAno: valores, rendimentoMateriaSecaKgHaAno: 100,
    teorCropMgKgMateriaSeca: valores, retiradaColheitaMgHaAno: valores, soloAgricolaMgHaAno: valores,
    soloAgricolaKgHaAno: valores, soloAgricolaKgTalhaoAno: valores, soloAgricolaPorToneladaKg: valores,
    detalhes: [{ nome: "soloAgricolaKgHaAno", resultadoKgHaAno: valores, parametros: { entradaMineralMgHaAno: valores } }],
  };
  const html = renderToStaticMarkup(createElement(ResultadoMetaisPesados, { resultado }));
  expect(html).toContain("Entradas minerais");
  expect(html).toContain("2,50 mg/ha/ano");
  expect(html).toContain("0,00 mg/ha/ano");
  expect(html).toContain("<dt>Pb</dt><dd>Não disponível</dd>");
  expect(html).not.toMatch(/\[object Object\]|entradaMineralMgHaAno|MEDIDO/);
});

it("separa contribuições provisórias e evita mostrar resultados de filtros anteriores após falha", async () => {
  const dados: PreviaRevisao = {
    revisaoId: "r", revisaoVersao: 1, capacidadesNaoIntegradas: [], bloqueiosPublicacao: ["MOTORES_PENDENTES"],
    resumoCiclos: [{ id: "c", numero: 1, nome: "Milho", estado: "CONCLUIDO" }],
    motores: [{ cicloId: "c", cicloNome: "Milho", cicloNumero: 1, motor: "BIOMASSA_QUEIMADA", situacao: "ATUAL",
      snapshotAtual: { ...snapshot, motor: "BIOMASSA_QUEIMADA", resultado: resultadoBiomassa } }],
    contribuicoes: [{ id: "c1", cicloId: "c", snapshotId: snapshot.id, codigoFluxo: "CO_AR", quantidadeAbsoluta: 999,
      unidade: "kg", mapeamento: "PROVISORIO", baseTemporal: "CICLO", substancia: "CO", compartimento: "AR" }],
    subtotalValidado: [],
  };
  const previa = vi.spyOn(ciclosApi, "previa").mockResolvedValueOnce(dados).mockRejectedValueOnce(new Error("Falha na consulta"))
    .mockResolvedValueOnce({ ...dados, motores: [], contribuicoes: [] });
  let tela!: ReactTestRenderer;
  try {
    await act(async () => { tela = create(createElement(PreviaCiclos, { token: "teste", revisaoId: "r", onVoltar: () => undefined })); });
    const conteudo = () => JSON.stringify(tela.toJSON());
    expect(conteudo()).not.toContain("999,00");
    expect(conteudo()).not.toMatch(/Cálculos ainda não disponíveis|Operações agrícolas|Declarações/);
    expect(conteudo()).toContain("Tipo de biomassa");
    await act(async () => { tela.root.findAllByType("select")[0].props.onChange({ target: { value: "c" } }); });
    expect(conteudo()).toContain("Falha na consulta");
    expect(conteudo()).not.toContain("Tipo de biomassa");
    await act(async () => { tela.root.findAllByType("button").find(b => b.children.includes("Recarregar prévia"))!.props.onClick(); });
    expect(conteudo()).toContain("Ajuste ou limpe os filtros");
    expect(conteudo()).toContain("abrangem toda a Revisão");
  } finally {
    previa.mockRestore();
    act(() => tela?.unmount());
  }
});

const resultadoBiomassa: BiomassaQueimadaResultado = {
  versaoMotor: "biomassa-v1", areaQueimadaHa: 0.5, massaCombustivelKgHa: 1000, tipoResiduo: "MAIZE_RESIDUES",
  nomeTipoResiduo: "Resíduo de milho", categoriaFatorEmissao: "AGRICULTURAL_RESIDUES", nomeCategoriaFatorEmissao: "Resíduos agrícolas",
  fatorCombustao: 0.8, fatoresEmissao: { co2GKg: 1515, coGKg: 92, ch4GKg: 2.7, n2oGKg: 0.07, noxGKg: 2.5 }, massaQueimadaKg: 400,
  emissoes: { co2BiogenicoKg: 0, coKg: 36.8, ch4Kg: 1.08, n2oKg: 0.028, noxKg: 1 }, detalhes: [],
  alertas: ["CO2 biogenico zerado para residuos agricolas conforme formula ativa G212.", "A queima calcula NOx. Na referência de inventário, a linha que reúne esse resultado é apresentada como NO2. Considere essa diferença de identificação ao interpretar o total."],
};

describe("resultados da queima de biomassa", () => {
  it("mostra cada espécie no compartimento do ar e preserva o zero biogênico", () => {
    const html = renderToStaticMarkup(createElement(ResultadoMotor, {
      motor: "BIOMASSA_QUEIMADA", resultado: resultadoBiomassa, contribuicoes: [
        { id: "co2", cicloId: "ciclo-1", snapshotId: "queima", codigoFluxo: "CO2_BIOGENICO_AR", quantidadeAbsoluta: 0, unidade: "kg", mapeamento: "VALIDADO", baseTemporal: "CICLO", substancia: "CO2", compartimento: "AR" },
        { id: "co", cicloId: "ciclo-1", snapshotId: "queima", codigoFluxo: "CO_AR", quantidadeAbsoluta: 36.8, unidade: "kg", mapeamento: "VALIDADO", baseTemporal: "CICLO", substancia: "CO", compartimento: "AR" },
        { id: "ch4", cicloId: "ciclo-1", snapshotId: "queima", codigoFluxo: "CH4_AR", quantidadeAbsoluta: 1.08, unidade: "kg", mapeamento: "VALIDADO", baseTemporal: "CICLO", substancia: "CH4", compartimento: "AR" },
        { id: "n2o", cicloId: "ciclo-1", snapshotId: "queima", codigoFluxo: "N2O_AR", quantidadeAbsoluta: 0.028, unidade: "kg", mapeamento: "VALIDADO", baseTemporal: "CICLO", substancia: "N2O", compartimento: "AR" },
        { id: "nox", cicloId: "ciclo-1", snapshotId: "queima", codigoFluxo: "NOX_AR", quantidadeAbsoluta: 1, unidade: "kg", mapeamento: "VALIDADO", baseTemporal: "CICLO", substancia: "NOx", compartimento: "AR" },
      ],
    }));
    expect(html).toContain("0,00 kg CO₂");
    expect(html).toContain("36,80 kg CO");
    expect(html).toContain("1,08 kg CH₄");
    expect(html).toContain("0,03 kg N₂O");
    expect(html).toContain("1,00 kg NOx");
    expect(html).not.toContain("1,00 kg NO₂");
    expect(html).toContain("Resíduo de milho");
    expect(html).toContain("Resíduos agrícolas");
    expect(html).toContain("CO₂ biogênico preservado como zero");
    expect(html).toContain("A queima calcula NOx");
    expect(html).not.toContain("G212");
  });

  it("mostra composições legadas por origem sem somá-las novamente nem expor códigos de planilha", () => {
    const composicoesLegadas: ComposicoesLegadasSnapshot = {
      versao: "composicoes-legadas-v1", papel: "PROJECAO_LEGADA", regraNoX: "NO2 + NOx",
      D798: { regra: "NO2 + NOx", situacao: "ATUAL", componentesObrigatorios: 2, somaNumericaLegada: 2,
        unidadeSoma: "BASES_DISTINTAS", validacao: "PENDENTE_UNIDADE_FONTE", alerta: "Este total da referência original reúne unidades diferentes. Ele serve apenas para consulta e não deve ser somado aos resultados validados.", componentes: [
        { motor: "NO2", substancia: "NO2", quantidadeFonte: 1, unidade: "kg/ha", baseTemporal: "CICLO", origem: "NO2", snapshotId: "no2-1" },
        { motor: "BIOMASSA_QUEIMADA", substancia: "NOx", quantidadeFonte: 1, unidade: "kg", baseTemporal: "EVENTO", origem: "BIOMASSA_QUEIMADA", snapshotId: "queima-1" },
      ] },
      D797: { regra: "N2O + biomassa", situacao: "PENDENTE", componentesObrigatorios: 2, componentes: [] },
    };
    const html = renderToStaticMarkup(createElement(ResultadoMotor, {
      motor: "BIOMASSA_QUEIMADA", resultado: resultadoBiomassa, composicoesLegadas,
    }));
    expect(html).toContain("Composição legada de óxidos de nitrogênio");
    expect(html).toContain("Composição legada de N₂O");
    expect(html).toContain("NO₂ + NOx");
    expect(html).toContain("Por evento de queima");
    expect(html).toContain("não entra nos totais");
    expect(html).toContain("reúne unidades diferentes");
    expect(html).toContain("kg/ha");
    expect(html).not.toContain("composicoes-legadas-v1");
    expect(html).not.toContain("D798");
    expect(html).not.toContain("D797");
    expect(html).not.toContain("PROJECAO_LEGADA");
  });

});

describe("origem da queima", () => {
  it("detalha Talhão, massa, espécie e categoria sem expor enums", () => {
    const biomassSnapshot: SnapshotCiclo = {
      ...snapshot,
      motor: "BIOMASSA_QUEIMADA",
      contextoRevisao: { ...snapshot.contextoRevisao, talhoes: [{ id: "talhao-1", fazendaId: "fazenda-1", nome: "Norte", area: "5", versao: 1 }] },
      adaptacao: { areaHa: 1, producaoTon: null, origensQueima: [{ tipo: "QUEIMA", id: "ocorrencia-1", declaracao: "INFORMADO", talhaoId: "talhao-1", fonte: "Registro de campo da queima", areaQueimadaHa: { valor: "0.5", unidade: "ha", escala: 6 }, massaCombustivelKgHa: { valor: "1000", unidade: "kg/ha", escala: 6 }, massaQueimadaKg: 400, tipoResiduo: "MAIZE_RESIDUES", nomeTipoResiduo: "Resíduo de milho", categoriaFatorEmissao: "AGRICULTURAL_RESIDUES", nomeCategoriaFatorEmissao: "Resíduos agrícolas" }] },
      resultado: resultadoBiomassa,
    };
    const html = renderToStaticMarkup(createElement(OrigemResultado, { snapshot: biomassSnapshot }));
    expect(html).toContain("Origem da queima");
    expect(html).toContain("Norte");
    expect(html).toContain("Registro de campo da queima");
    expect(html).toContain("0,50 ha");
    expect(html).toContain("1.000,00 kg/ha");
    expect(html).toContain("400,00 kg");
    expect(html).toContain("Resíduo de milho");
    expect(html).not.toContain("MAIZE_RESIDUES");
    expect(html).not.toContain("AGRICULTURAL_RESIDUES");
  });
});
