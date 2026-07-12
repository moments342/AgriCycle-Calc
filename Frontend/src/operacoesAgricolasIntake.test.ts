import { describe, expect, it } from "vitest";

import {
  adicionarOperacaoAgricola,
  atualizarOperacaoAgricola,
  criarOperacoesAgricolasIntakeInicial,
  fromEntradaOperacoesAgricolasRequest,
  removerOperacaoAgricola,
  toEntradaOperacoesAgricolasRequest,
} from "./operacoesAgricolasIntake";

describe("operacoesAgricolasIntake", () => {
  it("serializa o modo resumido convertendo percentual de biodiesel em fracao", () => {
    const intake = criarOperacoesAgricolasIntakeInicial();
    intake.combustivelTotalLHa = 100;
    intake.fracaoBiodieselPercentual = 20;

    expect(toEntradaOperacoesAgricolasRequest(intake)).toEqual({
      combustivelTotalLHa: 100,
      fracaoBiodiesel: 0.2,
      operacoes: [],
      alocacao: null,
    });
  });

  it("serializa o modo detalhado sem expor clientId no contrato HTTP", () => {
    const intake = adicionarOperacaoAgricola(criarOperacoesAgricolasIntakeInicial());
    intake.modo = "DETALHADO";
    intake.modoAlocacao = "MANUAL";
    intake.operacoes[0] = {
      ...intake.operacoes[0],
      nomeOperacao: "Plantio",
      tier: "TIER_2",
      consumoCombustivel: 20,
      unidadeConsumo: "L_H",
      rendimentoOperacional: 2,
      unidadeRendimento: "HA_H",
      fracaoBiodieselPercentual: 15,
      fatorAlocacao: 0.5,
      equipamento: "Trator e plantadeira",
    };

    const entrada = toEntradaOperacoesAgricolasRequest(intake);

    expect(entrada).toEqual({
      combustivelTotalLHa: null,
      fracaoBiodiesel: null,
      operacoes: [
        {
          nomeOperacao: "Plantio",
          tier: "TIER_2",
          consumoCombustivel: 20,
          unidadeConsumo: "L_H",
          rendimentoOperacional: 2,
          unidadeRendimento: "HA_H",
          fracaoBiodiesel: 0.15,
          fatorAlocacao: 0.5,
          alvoAlocacao: null,
          anosOperacao: null,
          equipamento: "Trator e plantadeira",
        },
      ],
      alocacao: null,
    });
    expect(entrada.operacoes[0]).not.toHaveProperty("clientId");
  });

  it("forca fator unitario no modo simples de uma unica cultura", () => {
    const intake = adicionarOperacaoAgricola(criarOperacoesAgricolasIntakeInicial());
    intake.modo = "DETALHADO";
    intake.operacoes[0].fatorAlocacao = 0.25;

    expect(toEntradaOperacoesAgricolasRequest(intake).operacoes[0].fatorAlocacao).toBe(1);
  });

  it("adiciona, atualiza e remove linhas pelo identificador apenas da UI", () => {
    let intake = adicionarOperacaoAgricola(criarOperacoesAgricolasIntakeInicial());
    const clientId = intake.operacoes[0].clientId;
    intake = atualizarOperacaoAgricola(intake, clientId, { nomeOperacao: "Colheita" });

    expect(intake.operacoes[0]).toMatchObject({ clientId, nomeOperacao: "Colheita" });

    intake = removerOperacaoAgricola(intake, clientId);
    expect(intake.operacoes).toEqual([]);
  });

  it("reconstroi o intake detalhado a partir da entrada persistida", () => {
    const intake = fromEntradaOperacoesAgricolasRequest({
      combustivelTotalLHa: null,
      fracaoBiodiesel: null,
      operacoes: [
        {
          nomeOperacao: "Transporte interno",
          tier: "TIER_3",
          consumoCombustivel: 50,
          unidadeConsumo: "KG_HA",
          rendimentoOperacional: null,
          unidadeRendimento: null,
          fracaoBiodiesel: 0.2,
          fatorAlocacao: 1,
          alvoAlocacao: "Soja",
          anosOperacao: 2,
          equipamento: null,
        },
      ],
      alocacao: null,
    });

    expect(intake).toMatchObject({
      modo: "DETALHADO",
      operacoes: [
        {
          nomeOperacao: "Transporte interno",
          unidadeConsumo: "KG_HA",
          fracaoBiodieselPercentual: 20,
          alvoAlocacao: "Soja",
          anosOperacao: 2,
        },
      ],
    });
    expect(intake.operacoes[0].clientId).toMatch(/^operacao-agricola-/);
  });

  it("serializa alocacao avancada com alvo e ajuste temporal da operacao", () => {
    const intake = adicionarOperacaoAgricola(criarOperacoesAgricolasIntakeInicial());
    intake.modo = "DETALHADO";
    intake.modoAlocacao = "AVANCADA";
    Object.assign(intake.operacoes[0], {
      nomeOperacao: "Plantio",
      consumoCombustivel: 10,
      alvoAlocacao: "Soja",
      anosOperacao: 1,
    });
    Object.assign(intake.alocacao, { anosSistema: 2 });
    Object.assign(intake.alocacao.culturas[0], {
      nomeCultura: "Soja",
      fracaoAreaPercentual: 50,
      diasInformados: 365,
      tratamento: "NEUTRAL",
    });

    expect(toEntradaOperacoesAgricolasRequest(intake)).toMatchObject({
      operacoes: [{ alvoAlocacao: "Soja", anosOperacao: 1 }],
      alocacao: {
        anosSistema: 2,
        culturas: [
          {
            nomeCultura: "Soja",
            fracaoArea: 0.5,
            diasInformados: 365,
            tratamento: "NEUTRAL",
          },
        ],
      },
    });
  });
});
