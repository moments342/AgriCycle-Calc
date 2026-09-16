import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { OrigemResultado, textoBloqueio, situacaoMotor } from "./ResultadosCiclo";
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
