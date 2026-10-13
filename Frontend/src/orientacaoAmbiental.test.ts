import { describe, expect, it } from "vitest";
import { correspondeParametro, erroMedidaParametro } from "./EditorParametros";
import { orientacaoAmbiental } from "./orientacaoAmbiental";
import { estadoFonteErosao } from "./ErosaoCiclo";
import type { Ciclo, DiagnosticoCalculo, RequisitosCalculo } from "./ciclosApi";

const ciclo: Ciclo = {
  id: "c", revisaoId: "r", numero: 1, versao: 2, estado: "RASCUNHO", pendencias: [],
  documento: { schemaVersao: 10, nome: "Milho", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: { valor: "1", unidade: "ha", escala: 6 }, producao: { valor: "1", unidade: "t", escala: 6 }, talhaoIds: [], etapas: [] },
  pontoRetomada: { subsecao: "PARAMETROS:AGUA", versao: 1 }, distribuicaoTerritorial: { situacao: "NAO_APLICAVEL", motivo: "Sem Talhões" },
};
const diagnostico: DiagnosticoCalculo = { motor: "NITRATE_LEACHING", nome: "Lixiviação de nitrato", finalidade: "", cobertura: "DISPONIVEL", aplicabilidade: "APLICAVEL", situacaoDados: "PENDENTES", situacaoResultado: "PENDENTE", motivo: "", dependencias: [], consumidores: [], requisitos: [
  { id: "fonte", codigo: "FONTE", rotulo: "Fonte da irrigação", finalidade: "", unidade: "", baseTerritorial: "", baseTemporal: "", condicao: "", situacao: "AUSENTE", motivo: "Fonte exigida para a medida informada, inclusive zero.", origem: { tipo: "", valor: "", fonte: "" }, consumidores: [], destino: { secao: "PARAMETROS", campo: "origens.irrigacaoMmAno", etapaId: null, entradaId: null, talhaoId: null } },
] };
const requisitos: RequisitosCalculo = { cicloId: "c", revisaoId: "r", cicloVersao: 2, revisaoVersao: 3, schemaVersao: 10, avaliacaoVersao: "requisitos-calculo-v3", somenteLeitura: false, aviso: "", calculos: [diagnostico], declaracoes: [] };

describe("orientação ambiental limitada ao documento confirmado", () => {
  it("preserva motivo e destino retornados pela API, inclusive o campo de fonte", () => {
    expect(orientacaoAmbiental(ciclo, requisitos, true, "AGUA")).toEqual({ rotulo: "Fonte da irrigação", motivo: diagnostico.requisitos[0].motivo, destino: diagnostico.requisitos[0].destino });
  });
  it("não transforma cobertura ausente, resposta antiga ou rascunho em orientação", () => {
    expect(orientacaoAmbiental(ciclo, requisitos, false, "AGUA")).toBeUndefined();
    expect(orientacaoAmbiental(ciclo, { ...requisitos, cicloVersao: 1 }, true, "AGUA")).toBeUndefined();
    expect(orientacaoAmbiental(ciclo, { ...requisitos, calculos: [{ ...diagnostico, cobertura: "INDISPONIVEL" }] }, true, "AGUA")).toBeUndefined();
    expect(orientacaoAmbiental(ciclo, requisitos, true, "EROSAO")).toBeUndefined();
  });
  it("prioriza uma pendência de preenchimento recebida sem inventar um requisito", () => {
    const pendencia = { campo: "contextoAmbiental.profundidadeRaizM", mensagem: "Confira a medida salva." };
    expect(orientacaoAmbiental({ ...ciclo, pendencias: [pendencia] }, requisitos, true, "AGUA")?.motivo).toBe(pendencia.mensagem);
  });
});

describe("estado de edição e confirmação independentes", () => {
  it("mantém zero, fonte avulsa, número apagado e confirmação como estados distintos", () => {
    expect(erroMedidaParametro(undefined)).toBe("");
    expect(erroMedidaParametro(undefined, "Laudo")).toContain("Informe o número");
    expect(erroMedidaParametro({ valor: "0", unidade: "cm", escala: 6 }, "Laudo")).toBe("");
    expect(estadoFonteErosao({ fatoresRegionaisConfirmados: true, kErodibilidade: { valor: "", unidade: "t h/MJ/mm", escala: 6 }, origens: { kErodibilidade: "Laudo" } })).toContain("Referências e ajustes selecionados · ajuste ativo pendente");
  });
  it("resolve a edição de fonte, unidade e metadados no parâmetro correspondente", () => {
    expect(correspondeParametro("contextoAmbiental.origens.profundidadeRaizM", "profundidadeRaizM")).toBe(true);
    expect(correspondeParametro("erosao.consolidada.origens.kErodibilidade", "kErodibilidade")).toBe(true);
    expect(correspondeParametro("contextoCarbono.fonteFracaoCarbono", "fracaoCarbonoMateriaSeca")).toBe(true);
    expect(correspondeParametro("metais.fontePeriodo", "anoReferencia")).toBe(true);
    expect(correspondeParametro("contextoCarbono.lucBrluc.geografiaBrluc", "lucBrluc.taxa")).toBe(true);
  });
});
