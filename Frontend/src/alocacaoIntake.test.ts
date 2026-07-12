import { describe, expect, it } from "vitest";
import {
  criarSistemaAlocacaoInicial,
  toSistemaAlocacaoCulturasRequest,
} from "./alocacaoIntake";

describe("intake de alocacao de culturas", () => {
  it("deixa os dias padrao vazios para o backend aplicar o default da planilha", () => {
    const sistema = criarSistemaAlocacaoInicial();

    expect(sistema.culturas[0].diasPadrao).toBeNull();
  });

  it("serializa percentuais, datas e tratamentos sem expor clientId", () => {
    const sistema = criarSistemaAlocacaoInicial();
    Object.assign(sistema, {
      anosSistema: null,
      dataPlantioPrimeiraCultura: "2025-01-01",
      dataColheitaUltimaCultura: "2026-01-01",
    });
    Object.assign(sistema.culturas[0], {
      nomeCultura: "  Soja  ",
      fracaoAreaPercentual: 50,
      diasInformados: 100,
      diasPadrao: 125,
      tratamento: "RECEIVE_LOADS",
    });

    const request = toSistemaAlocacaoCulturasRequest(sistema);

    expect(request).toEqual({
      anosSistema: null,
      dataPlantioPrimeiraCultura: "2025-01-01",
      dataColheitaUltimaCultura: "2026-01-01",
      culturas: [{
        nomeCultura: "Soja",
        fracaoArea: 0.5,
        diasInformados: 100,
        diasPadrao: 125,
        tratamento: "RECEIVE_LOADS",
      }],
    });
    expect(request.culturas[0]).not.toHaveProperty("clientId");
  });
});
