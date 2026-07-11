import { describe, expect, it } from "vitest";
import {
  adicionarAplicacaoPestLci,
  criarPesticidasPestLciIntakeInicial,
  removerAplicacaoPestLci,
  somaValoresPestLci,
  temValoresPestLciInformados,
  toEntradaPesticidasPestLciRequest,
} from "./pesticidasPestLciIntake";

describe("pesticidas PestLCI intake", () => {
  it("cria uma aplicacao inicial vazia para o workspace", () => {
    const intake = criarPesticidasPestLciIntakeInicial();

    expect(intake.unidadeTerritorialRegional).toBe("");
    expect(intake.aplicacoes).toHaveLength(1);
    expect(intake.aplicacoes[0].tipoCatalogo).toBe("INVENTORIED");
    expect(intake.aplicacoes[0].distribuicaoInicial.airKgHa).toBeNull();
  });

  it("normaliza textos vazios para null e preserva zeros PestLCI", () => {
    const intake = criarPesticidasPestLciIntakeInicial();
    intake.unidadeTerritorialRegional = " AGRESTE ALAGOANO ";
    intake.aplicacoes[0].substancia = " Atrazine ";
    intake.aplicacoes[0].fonteValoresPestLci = "";
    intake.aplicacoes[0].distribuicaoInicial.leafSurfaceKgHa = 0;
    intake.aplicacoes[0].emissoesSecundarias.airKgHa = 0.3;

    const entrada = toEntradaPesticidasPestLciRequest(intake);

    expect(entrada.unidadeTerritorialRegional).toBe("AGRESTE ALAGOANO");
    expect(entrada.aplicacoes[0].substancia).toBe("Atrazine");
    expect(entrada.aplicacoes[0]).not.toHaveProperty("clientId");
    expect(entrada.aplicacoes[0].fonteValoresPestLci).toBeNull();
    expect(entrada.aplicacoes[0].distribuicaoInicial.leafSurfaceKgHa).toBe(0);
    expect(somaValoresPestLci(entrada)).toBe(0.3);
    expect(temValoresPestLciInformados(entrada)).toBe(true);
  });

  it("trata zero como valor PestLCI informado", () => {
    const intake = criarPesticidasPestLciIntakeInicial();
    intake.aplicacoes[0].distribuicaoInicial.airKgHa = 0;

    expect(temValoresPestLciInformados(toEntradaPesticidasPestLciRequest(intake))).toBe(true);
  });

  it("adiciona e remove aplicacoes mantendo ao menos uma linha editavel", () => {
    const intake = criarPesticidasPestLciIntakeInicial();
    intake.aplicacoes[0].substancia = "Atrazine";

    const comDuasAplicacoes = adicionarAplicacaoPestLci(intake);
    comDuasAplicacoes.aplicacoes[1].substancia = "Glyphosate";

    expect(comDuasAplicacoes.aplicacoes).toHaveLength(2);
    expect(comDuasAplicacoes.aplicacoes[0].clientId).not.toBe(comDuasAplicacoes.aplicacoes[1].clientId);
    expect(comDuasAplicacoes.aplicacoes[0].substancia).toBe("Atrazine");
    expect(comDuasAplicacoes.aplicacoes[1].tipoCatalogo).toBe("INVENTORIED");

    const semPrimeira = removerAplicacaoPestLci(comDuasAplicacoes, comDuasAplicacoes.aplicacoes[0].clientId);
    expect(semPrimeira.aplicacoes).toHaveLength(1);
    expect(semPrimeira.aplicacoes[0].substancia).toBe("Glyphosate");

    const preservada = removerAplicacaoPestLci(semPrimeira, semPrimeira.aplicacoes[0].clientId);
    expect(preservada.aplicacoes).toHaveLength(1);
    expect(preservada.aplicacoes[0].substancia).toBe("Glyphosate");
  });

  it("serializa todas as aplicacoes sem enviar identificadores de UI", () => {
    const intake = adicionarAplicacaoPestLci(criarPesticidasPestLciIntakeInicial());
    intake.unidadeTerritorialRegional = "AGRESTE ALAGOANO";
    intake.aplicacoes[0].produto = "Herbicida A";
    intake.aplicacoes[0].substancia = "Atrazine";
    intake.aplicacoes[0].distribuicaoInicial.airKgHa = 1;
    intake.aplicacoes[1].produto = "Herbicida B";
    intake.aplicacoes[1].substancia = "Glyphosate";
    intake.aplicacoes[1].emissoesSecundarias.airKgHa = 2;

    const entrada = toEntradaPesticidasPestLciRequest(intake);

    expect(entrada.aplicacoes).toHaveLength(2);
    expect(entrada.aplicacoes[0].produto).toBe("Herbicida A");
    expect(entrada.aplicacoes[1].substancia).toBe("Glyphosate");
    expect(entrada.aplicacoes.every((aplicacao) => !("clientId" in aplicacao))).toBe(true);
    expect(somaValoresPestLci(entrada)).toBe(3);
    expect(temValoresPestLciInformados(entrada)).toBe(true);
  });
});
