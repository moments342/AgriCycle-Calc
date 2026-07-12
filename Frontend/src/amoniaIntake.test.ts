import { describe, expect, it } from "vitest";
import { toEntradaAmoniaRequest, type AmoniaIntake } from "./amoniaIntake";

describe("amonia intake mapper", () => {
  it("monta o payload do backend a partir das secoes explicitas do intake", () => {
    const intake: AmoniaIntake = {
      contexto: {
        condicaoClimatica: "WARM",
        phSolo: 7,
      },
      fertilizantesMinerais: [
        {
          fertilizante: "Ureia",
          grupoCalculo: "UREA",
          quantidade: 100,
          unidade: "KG_HA",
          densidadeKgM3: null,
          percentualN: 45,
          percentualP2o5: 0,
          percentualK2o: 0,
        },
      ],
      dejetosAnimais: [
        {
          grupoAnimal: "CATTLE",
          tipo: "LIQUID_MANURE",
          quantidade: 12,
          unidade: "TON_HA",
          densidadeKgM3: null,
          fatorSazonalPercentual: 100,
        },
      ],
      vinhacas: [
        {
          volume: 50,
          unidade: "M3_HA",
          nitrogenioTotalKgNM3: null,
        },
      ],
    };

    expect(toEntradaAmoniaRequest(intake)).toEqual({
      contexto: {
        condicaoClimatica: "WARM",
        phSolo: 7,
      },
      fertilizantesMinerais: [
        {
          fertilizante: "Ureia",
          grupoCalculo: "UREA",
          quantidade: 100,
          unidade: "KG_HA",
          densidadeKgM3: null,
          percentualN: 45,
          percentualP2o5: 0,
          percentualK2o: 0,
        },
      ],
      manures: [
        {
          grupoAnimal: "CATTLE",
          tipo: "LIQUID_MANURE",
          quantidade: 12,
          unidade: "TON_HA",
          densidadeKgM3: null,
          fatorSazonalPercentual: 100,
        },
      ],
      vinhacas: [
        {
          volume: 50,
          unidade: "M3_HA",
          nitrogenioTotalKgNM3: null,
        },
      ],
    });
  });

  it("nao envia linhas sem aplicacao como fontes de emissao", () => {
    const intake: AmoniaIntake = {
      contexto: {
        condicaoClimatica: "TEMPERATE",
        phSolo: 6.5,
      },
      fertilizantesMinerais: [
        {
          fertilizante: "Ureia",
          grupoCalculo: "UREA",
          quantidade: 0,
          unidade: "KG_HA",
          densidadeKgM3: null,
          percentualN: 45,
          percentualP2o5: 0,
          percentualK2o: 0,
        },
      ],
      dejetosAnimais: [
        {
          grupoAnimal: "CATTLE",
          tipo: "LIQUID_MANURE",
          quantidade: 0,
          unidade: "M3_HA",
          densidadeKgM3: 1000,
          fatorSazonalPercentual: 100,
        },
      ],
      vinhacas: [
        {
          volume: 0,
          unidade: "M3_HA",
          nitrogenioTotalKgNM3: null,
        },
      ],
    };

    expect(toEntradaAmoniaRequest(intake)).toEqual({
      contexto: {
        condicaoClimatica: "TEMPERATE",
        phSolo: 6.5,
      },
      fertilizantesMinerais: [],
      manures: [],
      vinhacas: [],
    });
  });
});
