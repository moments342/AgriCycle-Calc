import { beforeEach, describe, expect, it, vi } from "vitest";
import { api } from "./api";
import { createInitialEmissionIntakes, EMISSION_CALCULATION_MODULES, ACTIVE_EMISSION_CALCULATION_MODULES, getEmissionCalculationModule, submitEmissionCalculation } from "./emissionsWorkspaceCatalog";
import { adicionarOperacaoAgricola } from "./operacoesAgricolasIntake";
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
  "OPERACOES_AGRICOLAS",
  "PESTICIDAS_PESTLCI",
  "RESIDUOS_SOLIDOS",
];


async function submeterContratoCongelado(token: string, id: string, tipo: TipoCalculoEmissao, intakes: ReturnType<typeof createInitialEmissionIntakes>) {
  const modulo = getEmissionCalculationModule(tipo);
  const intake = intakes[tipo] as never;
  const error = modulo.validate(intake);
  return error ? { ok: false, error } : { ok: true, cadastro: await modulo.submit(token, id, intake) };
}

describe("catalogo do workspace de emissoes", () => {
  it.each(["OPERACOES_AGRICOLAS", "RESIDUOS_SOLIDOS"] as const)("bloqueia a submissão pública de %s sem chamar a API", async tipo => {
    const operacoes = vi.spyOn(api, "salvarECalcularOperacoesAgricolas");
    const residuos = vi.spyOn(api, "salvarEntradaResiduosSolidos");
    expect(ACTIVE_EMISSION_CALCULATION_MODULES.some(m => m.tipo === tipo)).toBe(false);
    expect(await submitEmissionCalculation("token", "cadastro", tipo, createInitialEmissionIntakes())).toMatchObject({ ok: false, error: expect.stringContaining("desativados") });
    expect(operacoes).not.toHaveBeenCalled();
    expect(residuos).not.toHaveBeenCalled();
  });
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
      "Operacoes agricolas",
      "Pesticidas PestLCI",
      "Residuos solidos",
    ]);
  });

  it("cria um estado inicial por calculo para o workspace resetar internamente", () => {
    const intakes = createInitialEmissionIntakes();

    expect(Object.keys(intakes)).toEqual(TODOS_OS_TIPOS);
    expect(intakes.AMONIA_BR.contexto.condicaoClimatica).toBe("WARM");
    expect(intakes.CARBON_UPTAKE.culturaFcr).toBeNull();
    expect(intakes.NO2.amoniaMineralKgNh3Ha).toBeNull();
    expect(intakes.OPERACOES_AGRICOLAS.modo).toBe("RESUMIDO");
    expect(intakes.PESTICIDAS_PESTLCI.aplicacoes[0].tipoCatalogo).toBe("INVENTORIED");
    expect(intakes.RESIDUOS_SOLIDOS.quantidadeKgHa).toBe(0);
  });

  it("deixa o backend usar a cultura do talhao nos calculos FCR", async () => {
    const intakes = createInitialEmissionIntakes();
    const cadastroCalculado = {
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao Milho",
      dataReferencia: "2026-07-14",
      tipoCalculo: "CARBON_UPTAKE" as const,
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: null,
    };
    const salvarCarbon = vi.spyOn(api, "salvarECalcularCarbonUptake").mockResolvedValue(cadastroCalculado);

    intakes.CARBON_UPTAKE.culturaFcr = null;
    expect((await submitEmissionCalculation("token", "cadastro-1", "CARBON_UPTAKE", intakes)).ok).toBe(true);
    expect(salvarCarbon).toHaveBeenLastCalledWith("token", "cadastro-1", expect.objectContaining({
      culturaFcr: null,
      rendimentoFrescoKgHa: 0,
    }));

    intakes.CARBON_UPTAKE.rendimentoFrescoKgHa = 10_000;

    const resultado = await submitEmissionCalculation("token", "cadastro-1", "CARBON_UPTAKE", intakes);

    expect(resultado.ok).toBe(true);
    expect(salvarCarbon).toHaveBeenCalledWith("token", "cadastro-1", expect.objectContaining({
      culturaFcr: null,
      rendimentoFrescoKgHa: 10_000,
    }));
  });

  it("valida e roteia operacoes agricolas pelo contrato resumido", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvarECalcularOperacoesAgricolas = vi.spyOn(api, "salvarECalcularOperacoesAgricolas").mockResolvedValue({
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: null,
    });

    expect(await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes)).toEqual({
      ok: false,
      error: "Informe o consumo total de combustível em L/ha.",
    });

    intakes.OPERACOES_AGRICOLAS.combustivelTotalLHa = 100;
    intakes.OPERACOES_AGRICOLAS.fracaoBiodieselPercentual = 20;
    const result = await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes);

    expect(result.ok).toBe(true);
    expect(salvarECalcularOperacoesAgricolas).toHaveBeenCalledWith("token", "cadastro-1", {
      combustivelTotalLHa: 100,
      fracaoBiodiesel: 0.2,
      operacoes: [],
      alocacao: null,
    });
  });

  it("exige rendimento no modo detalhado e ignora campos resumidos inativos", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvarECalcularOperacoesAgricolas = vi.spyOn(api, "salvarECalcularOperacoesAgricolas").mockResolvedValue({
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: null,
    });
    intakes.OPERACOES_AGRICOLAS = adicionarOperacaoAgricola(intakes.OPERACOES_AGRICOLAS);
    intakes.OPERACOES_AGRICOLAS.modo = "DETALHADO";
    intakes.OPERACOES_AGRICOLAS.combustivelTotalLHa = 100;
    intakes.OPERACOES_AGRICOLAS.fracaoBiodieselPercentual = 150;
    Object.assign(intakes.OPERACOES_AGRICOLAS.operacoes[0], {
      nomeOperacao: "Plantio",
      consumoCombustivel: 20,
      unidadeConsumo: "L_H",
      fracaoBiodieselPercentual: 0,
    });

    expect(await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes)).toEqual({
      ok: false,
      error: "Informe o rendimento operacional para consumos em L/h.",
    });

    intakes.OPERACOES_AGRICOLAS.operacoes[0].rendimentoOperacional = 2;
    const result = await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes);

    expect(result.ok).toBe(true);
    expect(salvarECalcularOperacoesAgricolas).toHaveBeenCalledWith(
      "token",
      "cadastro-1",
      expect.objectContaining({ combustivelTotalLHa: null, fracaoBiodiesel: null }),
    );
  });

  it("valida nome, consumo, mistura e alocacao de cada operacao detalhada", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvarECalcularOperacoesAgricolas = vi.spyOn(api, "salvarECalcularOperacoesAgricolas");
    intakes.OPERACOES_AGRICOLAS = adicionarOperacaoAgricola(intakes.OPERACOES_AGRICOLAS);
    intakes.OPERACOES_AGRICOLAS.modo = "DETALHADO";
    const operacao = intakes.OPERACOES_AGRICOLAS.operacoes[0];

    expect(await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes)).toEqual({
      ok: false,
      error: "Preencha o nome de cada operação agrícola.",
    });
    operacao.nomeOperacao = "Plantio";
    expect(await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes)).toEqual({
      ok: false,
      error: "Informe um consumo de combustível maior que zero para cada operação.",
    });
    operacao.consumoCombustivel = 20;
    operacao.fracaoBiodieselPercentual = 101;
    expect(await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes)).toEqual({
      ok: false,
      error: "Informe a mistura de biodiesel de cada operação entre 0% e 100%.",
    });
    operacao.fracaoBiodieselPercentual = 20;
    intakes.OPERACOES_AGRICOLAS.modoAlocacao = "MANUAL";
    operacao.fatorAlocacao = -0.1;
    expect(await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes)).toEqual({
      ok: false,
      error: "Informe zero ou um valor positivo para o fator de alocação.",
    });
    expect(salvarECalcularOperacoesAgricolas).not.toHaveBeenCalled();
  });

  it("aceita sistema de alocacao com zero dias para preservar o IFERROR da planilha", async () => {
    const intakes = createInitialEmissionIntakes();
    const salvar = vi.spyOn(api, "salvarECalcularOperacoesAgricolas").mockResolvedValue({
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: null,
    });
    intakes.OPERACOES_AGRICOLAS = adicionarOperacaoAgricola(intakes.OPERACOES_AGRICOLAS);
    Object.assign(intakes.OPERACOES_AGRICOLAS, { modo: "DETALHADO", modoAlocacao: "AVANCADA" });
    Object.assign(intakes.OPERACOES_AGRICOLAS.operacoes[0], {
      nomeOperacao: "Plantio",
      consumoCombustivel: 10,
      fracaoBiodieselPercentual: 0,
      alvoAlocacao: "Soja",
      anosOperacao: 1,
    });
    Object.assign(intakes.OPERACOES_AGRICOLAS.alocacao, { anosSistema: 0 });
    Object.assign(intakes.OPERACOES_AGRICOLAS.alocacao.culturas[0], { nomeCultura: "Soja" });

    const resultado = await submeterContratoCongelado("token", "cadastro-1", "OPERACOES_AGRICOLAS", intakes);

    expect(resultado.ok).toBe(true);
    expect(salvar).toHaveBeenCalledWith("token", "cadastro-1", expect.objectContaining({
      alocacao: expect.objectContaining({ anosSistema: 0 }),
    }));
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
      error: "Informe as fontes de nitrogênio ou as emissões de Amônia para calcular NO2.",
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

    const result = await submeterContratoCongelado("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes);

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

    expect(await submeterContratoCongelado("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes)).toEqual({
      ok: false,
      error: "Informe o nome ou o tipo do resíduo sólido.",
    });
    intakes.RESIDUOS_SOLIDOS.tipoResiduo = "Embalagens";
    expect(await submeterContratoCongelado("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes)).toEqual({
      ok: false,
      error: "Informe uma quantidade de resíduo sólido maior que zero, em kg/ha.",
    });
    intakes.RESIDUOS_SOLIDOS.quantidadeKgHa = 12.5;
    expect(await submeterContratoCongelado("token", "cadastro-1", "RESIDUOS_SOLIDOS", intakes)).toEqual({
      ok: false,
      error: "Informe o tratamento ou o destino do resíduo sólido.",
    });
    expect(salvarEntradaResiduosSolidos).not.toHaveBeenCalled();
  });
});
