import { beforeEach, describe, expect, it, vi } from "vitest";
import { api } from "./api";
import { createInitialEmissionIntakes, EMISSION_CALCULATION_MODULES, submitEmissionCalculation } from "./emissionsWorkspaceCatalog";
import type { TipoCalculoEmissao } from "./types";

const TODOS_OS_TIPOS: TipoCalculoEmissao[] = [
  "AMONIA_BR",
  "CARBON_UPTAKE",
  "CO2_FOSSIL",
  "BIOMASSA_QUEIMADA",
  "FOSFORO_AGUA",
  "LUC_BRLUC",
  "METAIS_PESADOS",
  "N2O_AR",
  "NITRATE_LEACHING",
  "NO2",
  "PESTICIDAS_PESTLCI",
  "RESIDUOS_SOLIDOS",
];

describe("catalogo do workspace de emissoes", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it("cobre todos os tipos de calculo com um modulo nomeado", () => {
    expect(EMISSION_CALCULATION_MODULES.map((module) => module.tipo)).toEqual(TODOS_OS_TIPOS);
    expect(EMISSION_CALCULATION_MODULES.map((module) => module.label)).toEqual([
      "Amonia BR",
      "Carbon Uptake",
      "CO2 fossil",
      "Biomassa queimada",
      "Fosforo agua",
      "LUC BRLUC",
      "Metais Pesados",
      "N2O Ar",
      "Nitrate Leaching",
      "NO2 Ar",
      "Pesticidas PestLCI",
      "Residuos solidos",
    ]);
  });

  it("cria um estado inicial por calculo para o workspace resetar internamente", () => {
    const intakes = createInitialEmissionIntakes();

    expect(Object.keys(intakes)).toEqual(TODOS_OS_TIPOS);
    expect(intakes.AMONIA_BR.contexto.condicaoClimatica).toBe("WARM");
    expect(intakes.NO2.amoniaMineralKgNh3Ha).toBeNull();
    expect(intakes.PESTICIDAS_PESTLCI.aplicacoes[0].tipoCatalogo).toBe("INVENTORIED");
    expect(intakes.RESIDUOS_SOLIDOS.quantidadeKgHa).toBe(0);
  });

  it("valida e roteia a submissao pelo modulo selecionado", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvarECalcularNo2 = vi.spyOn(api, "salvarECalcularNo2").mockResolvedValue({
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-05-10",
      tipoCalculo: "NO2",
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: null,
    });

    expect(await submitEmissionCalculation("token", "cadastro-1", "NO2", intakes)).toEqual({
      ok: false,
      error: "Informe fontes de nitrogenio ou emissoes de amonia para calcular NO2.",
    });

    intakes.NO2.nitrogenioMineralKgNHa = 100;
    const result = await submitEmissionCalculation("token", "cadastro-1", "NO2", intakes);

    expect(result.ok).toBe(true);
    expect(salvarECalcularNo2).toHaveBeenCalledWith("token", "cadastro-1", expect.objectContaining({ nitrogenioMineralKgNHa: 100 }));
  });

  it("registra residuos solidos sem chamar uma operacao de calculo", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvarEntradaResiduosSolidos = vi.spyOn(api, "salvarEntradaResiduosSolidos").mockResolvedValue({
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-11",
      tipoCalculo: "RESIDUOS_SOLIDOS",
      estado: "DADO_DECLARADO",
      status: "ATIVO",
      resultado: null,
    });
    intakes.RESIDUOS_SOLIDOS.tipoResiduo = "Embalagens contaminadas";
    intakes.RESIDUOS_SOLIDOS.quantidadeKgHa = 12.5;
    intakes.RESIDUOS_SOLIDOS.tratamentoOuDestino = "Logistica reversa";

    const result = await submitEmissionCalculation("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes);

    expect(result.ok).toBe(true);
    expect(salvarEntradaResiduosSolidos).toHaveBeenCalledWith("token", "cadastro-1", {
      tipoResiduo: "Embalagens contaminadas",
      quantidadeKgHa: 12.5,
      tratamentoOuDestino: "Logistica reversa",
      observacoes: null,
    });
  });

  it("valida os campos obrigatorios do dado declarado antes de chamar a API", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvarEntradaResiduosSolidos = vi.spyOn(api, "salvarEntradaResiduosSolidos");

    expect(await submitEmissionCalculation("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes)).toEqual({
      ok: false,
      error: "Informe o tipo de residuo solido.",
    });
    intakes.RESIDUOS_SOLIDOS.tipoResiduo = "Embalagens";
    expect(await submitEmissionCalculation("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes)).toEqual({
      ok: false,
      error: "Informe a quantidade de residuo solido em kg/ha maior que zero.",
    });
    intakes.RESIDUOS_SOLIDOS.quantidadeKgHa = 12.5;
    expect(await submitEmissionCalculation("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes)).toEqual({
      ok: false,
      error: "Informe o tratamento ou destino do residuo solido.",
    });
    expect(salvarEntradaResiduosSolidos).not.toHaveBeenCalled();
  });
});
