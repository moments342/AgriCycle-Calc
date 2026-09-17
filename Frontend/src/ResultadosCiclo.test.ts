import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { OrigemResultado, ResultadoMotor, textoBloqueio, situacaoMotor } from "./ResultadosCiclo";
import type { CarbonUptakeResultado, Co2FossilResultado, LucBrlucResultado } from "./types";
import type { SnapshotCiclo } from "./ciclosApi";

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

describe("proveniência do snapshot de Ciclo", () => {
  it("apresenta origens ambientais publicadas em coleção separada", () => {
    const html = renderToStaticMarkup(createElement(OrigemResultado, { snapshot }));
    expect(html).toContain("Dados ambientais considerados");
    expect(html).toContain("Irrigação");
    expect(html).toContain("Registro de irrigação");
  });
});

describe("bloqueios de publicação", () => {
  it("distingue resultados desatualizados e motores não aplicáveis", () => {
    expect(situacaoMotor("DESATUALIZADO")).toBe("Desatualizado");
    expect(situacaoMotor("NAO_APLICAVEL")).toBe("Não aplicável");
  });
  it("apresenta códigos conhecidos em linguagem de domínio e não expõe códigos desconhecidos", () => {
    expect(textoBloqueio("MOTORES_PENDENTES")).toBe("Há motores aguardando dados ou resultado.");
    expect(textoBloqueio("CODIGO_INTERNO_NAO_PUBLICAVEL")).toBe("Há um bloqueio de publicação que precisa de revisão.");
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
    expect(html).toContain("9.091,500000 kg CO₂");
    expect(html).toContain("remoção do ar");
    expect(html).toContain("FCR da cultura");
    expect(html).toContain("Padrão de carbono WFLDB 2019");
    expect(html).not.toContain("FCR_DATA");
    expect(html).not.toContain("PADRAO_WFLDB_2019");
    expect(html).not.toContain("CO2e");
    expect(html).not.toContain("saldo");
  });

  it("expõe componentes fósseis e a base anual/metadados de BRLUC", () => {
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
    expect(fossilHtml).toContain("146,666667 kg CO₂");
    expect(lucHtml).toContain("0,000000 kg CO₂/ano");
    expect(lucHtml).toContain("Base anual explícita");
    expect(lucHtml).toContain("BRLUC 2025");
    expect(lucHtml).toContain("tCO₂/ha/ano");
    expect(lucZeroHtml).toContain("Não exigida para taxa zero");
    expect(lucZeroHtml).toContain("Taxa zero informada explicitamente.");
    expect(lucZeroHtml).not.toContain("D227");
  });
});
