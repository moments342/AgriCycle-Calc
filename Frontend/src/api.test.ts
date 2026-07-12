import { beforeEach, describe, expect, it, vi } from "vitest";
import { api, API_URL } from "./api";
import type { EntradaAmoniaRequest } from "./amoniaIntake";
import type { EntradaBiomassaQueimadaRequest } from "./biomassaQueimadaIntake";
import type { EntradaCarbonUptakeRequest } from "./carbonUptakeIntake";
import type { EntradaCo2FossilRequest } from "./co2FossilIntake";
import type { EntradaFosforoAguaRequest } from "./fosforoAguaIntake";
import type { EntradaLucBrlucRequest } from "./lucBrlucIntake";
import type { EntradaMetaisPesadosRequest } from "./metaisPesadosIntake";
import type { EntradaN2OArRequest } from "./n2oArIntake";
import type { EntradaNitrateLeachingRequest } from "./nitrateLeachingIntake";
import type { EntradaNo2Request } from "./no2Intake";
import type { EntradaOperacoesAgricolasRequest } from "./operacoesAgricolasIntake";
import type { EntradaPesticidasPestLciRequest } from "./pesticidasPestLciIntake";
import type { EntradaResiduosSolidosRequest } from "./residuosSolidosIntake";

describe("api de emissoes", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => ({ id: "cadastro-1", estado: "PRONTO_PARA_CALCULO" }),
      }),
    );
  });

  it("consulta o catalogo autenticado de fertilizantes", async () => {
    await api.listarFertilizantes("token-123");

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/fertilizantes`);
    expect(headers.get("Authorization")).toBe("Bearer token-123");
  });

  it("salva entrada estruturada de amonia no endpoint atual do backend", async () => {
    const entrada: EntradaAmoniaRequest = {
      contexto: { condicaoClimatica: "WARM", phSolo: 7 },
      fertilizantesMinerais: [],
      manures: [],
      vinhacas: [{ volume: 50, unidade: "M3_HA", nitrogenioTotalKgNM3: null }],
    };

    await api.salvarEntradaAmonia("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/entrada-amonia`);
    expect(options).toMatchObject({
      method: "PUT",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula amonia com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaAmoniaRequest = {
      contexto: { condicaoClimatica: "WARM", phSolo: 7 },
      fertilizantesMinerais: [],
      manures: [],
      vinhacas: [{ volume: 120, unidade: "M3_HA", nitrogenioTotalKgNM3: null }],
    };

    await api.salvarECalcularAmonia("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-amonia`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula carbon uptake com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaCarbonUptakeRequest = {
      culturaFcr: "MAIZE",
      rendimentoFrescoKgHa: 10000,
      fracaoMateriaSecaManual: null,
      fracaoCarbonoMateriaSeca: null,
    };

    await api.salvarECalcularCarbonUptake("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-carbon-uptake`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula co2 fossil com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaCo2FossilRequest = {
      calcarioNaoDolomiticoKg: 1000,
      calcarioDolomiticoKg: 100,
      ureiaKg: 50,
      uanKg: 138.08,
      uasKg: 192.2,
    };

    await api.salvarECalcularCo2Fossil("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-co2-fossil`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula biomassa queimada com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaBiomassaQueimadaRequest = {
      areaQueimadaHa: 10,
      massaCombustivelKgHa: 1000,
      tipoResiduo: "SUGARCANE",
      categoriaFatorEmissao: "AGRICULTURAL_RESIDUES",
    };

    await api.salvarECalcularBiomassaQueimada("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-biomassa-queimada`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula fosforo agua com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaFosforoAguaRequest = {
      soloErodidoMedidoKgHaAno: 1000,
      teorFosforoTopsoilKgPKgSolo: null,
      fatorEnriquecimentoFosforo: null,
      fracaoSoloErodidoChegaRio: null,
      kErodibilidade: null,
      lsDeclividade: null,
      c1FatorCultura: null,
      c2FatorPreparoSolo: null,
      fatorPraticaConservacionista: null,
      rErosividade: null,
      unidadeTerritorialRegional: null,
    };

    await api.salvarECalcularFosforoAgua("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-fosforo-agua`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula luc brluc com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaLucBrlucRequest = {
      emissaoLucTco2HaAno: 1.23,
      fonteLuc: "BRLUC",
      periodoBrluc: "2020-2040",
      produtoAgricola: "Cana-de-acucar",
      geografiaBrluc: "Ribeirao Preto/SP",
    };

    await api.salvarECalcularLucBrluc("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-luc-brluc`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula metais pesados com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaMetaisPesadosRequest = {
      soloErodidoMedidoKgHaAno: 1000,
      kErodibilidade: null,
      lsDeclividade: null,
      c1FatorCultura: null,
      c2FatorPreparoSolo: null,
      fatorPraticaConservacionista: null,
      rErosividade: null,
      fatorAcumulacao: null,
      fatorErosaoAteAgua: null,
      entradaMineralMgHaAno: { cd: 10, cu: 20, pb: null, cr: null, hg: null, as: null },
      entradaManureMgHaAno: { cd: null, cu: null, pb: null, cr: null, hg: null, as: null },
      rendimentoMateriaSecaKgHaAno: null,
      teorCropMgKgMateriaSeca: { cd: null, cu: null, pb: null, cr: null, hg: null, as: null },
      origemTeorCrop: null,
      unidadeTerritorialRegional: null,
    };

    await api.salvarECalcularMetaisPesados("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-metais-pesados`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula n2o ar com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaN2OArRequest = {
      nitrogenioFertilizantesMineraisKgN: 1000,
      nitrogenioFontesOrganicasKgN: 200,
      nitrogenioResiduosCulturaKgN: 50,
      culturaFcr: null,
      rendimentoFrescoKgHa: null,
      fracaoMateriaSecaManual: null,
      fracaoResiduosRemovida: null,
      areaQueimadaHa: null,
      hectaresProdutivos: null,
      tipoResiduoQueimado: null,
      fracaoAreaRenovadaAnualmente: null,
      perdaCarbonoSoloTC: null,
      relacaoCnMateriaOrganicaSolo: null,
      areaSoloOrganicoHa: null,
      tipoSoloOrganico: "SELECT",
      nitrogenioUrinaEstercoCppKgN: null,
      nitrogenioUrinaEstercoSoKgN: null,
      emissaoNh3MineralKg: null,
      emissaoNh3OrganicoVinhacaKg: null,
      nitrogenioOrganicoAplicadoParaVolatilizacaoKgN: null,
      nitrogenioPastejoIndiretoKgN: null,
      nitratoLixiviadoTotalKgNo3: null,
    };

    await api.salvarECalcularN2OAr("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-n2o-ar`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula nitrate leaching com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaNitrateLeachingRequest = {
      irrigacaoMmAno: 100,
      precipitacaoMmAno: 900,
      teorArgilaPercentual: 20,
      profundidadeRaizM: 1.5,
      carbonoOrganicoSolo: 39,
      nitrogenioAbsorvidoCulturaKgNHa: 80,
      suprimentoNitrogenioManualKgNHa: null,
      nitrogenioMineralKgNHa: 100,
      cattleLiquidManureKgNHa: 10,
      cattleSlurryKgNHa: null,
      cattleStapleManureKgNHa: 5,
      cattleLooseHousingManureKgNHa: null,
      layingHenLitterKgNHa: null,
      broilerLitterKgNHa: null,
      layingHenManureKgNHa: null,
      pigLiquidManureKgNHa: null,
      pigSolidManureKgNHa: null,
      pulletLitterKgNHa: null,
      filterCakeKgNHa: 20,
      vinhacaKgNHa: 30,
      nitrogenioPastejoKgNHa: 100,
      nitrogenioResiduosCulturaKgNHa: 50,
      culturaFcr: null,
      rendimentoFrescoKgHa: null,
      fracaoMateriaSecaManual: null,
      fracaoResiduosRemovida: null,
      areaQueimadaHa: null,
      hectaresProdutivos: null,
      tipoResiduoQueimado: null,
      fracaoAreaRenovadaAnualmente: null,
      perdaCarbonoSoloTC: 1.5,
      relacaoCnMateriaOrganicaSolo: 10,
      unidadeTerritorialRegional: null,
    };

    await api.salvarECalcularNitrateLeaching("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-nitrate-leaching`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula no2 com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaNo2Request = {
      nitrogenioMineralKgNHa: 100,
      cattleLiquidManureKgNHa: 10,
      cattleSlurryKgNHa: 5,
      cattleStapleManureKgNHa: null,
      cattleLooseHousingManureKgNHa: null,
      layingHenLitterKgNHa: null,
      broilerLitterKgNHa: null,
      layingHenManureKgNHa: null,
      pigLiquidManureKgNHa: null,
      pigSolidManureKgNHa: null,
      pulletLitterKgNHa: null,
      filterCakeKgNHa: 20,
      nitrogenioVinhacaKgNHa: null,
      volumeVinhacaM3Ha: 100,
      nitrogenioTotalVinhacaKgNM3: null,
      amoniaMineralKgNh3Ha: 10,
      amoniaManureKgNh3Ha: 5,
      amoniaVinhacaKgNh3Ha: 3,
    };

    await api.salvarECalcularNo2("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-no2`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula pesticidas PestLCI com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaPesticidasPestLciRequest = {
      unidadeTerritorialRegional: "AGRESTE ALAGOANO",
      aplicacoes: [
        {
          produto: "Herbicida A",
          substancia: "Atrazine",
          tipoCatalogo: "INVENTORIED",
          quantidadeAplicada: 2.5,
          unidadeQuantidade: "kg/ha",
          fonteValoresPestLci: "PestLCI importado",
          distribuicaoInicial: {
            airKgHa: null,
            fieldSoilSurfaceKgHa: 1.2,
            leafSurfaceKgHa: 0,
            offFieldSurfaceKgHa: 0.4,
          },
          emissoesSecundarias: {
            airKgHa: 0.3,
            fieldSoilKgHa: 9,
            fieldCropLeafSurfacesKgHa: 8,
            leafUptakeKgHa: 0.2,
            groundwaterKgHa: 0.1,
            offFieldSurfacesKgHa: 7,
            fieldSoilAndCropDegradationKgHa: 0.05,
          },
        },
      ],
    };

    await api.salvarECalcularPesticidasPestLci("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-pesticidas-pestlci`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("calcula operacoes agricolas com entrada estruturada em uma unica chamada de workflow", async () => {
    const entrada: EntradaOperacoesAgricolasRequest = {
      combustivelTotalLHa: 100,
      fracaoBiodiesel: 0.2,
      operacoes: [],
      alocacao: null,
    };

    await api.salvarECalcularOperacoesAgricolas("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/calcular-operacoes-agricolas`);
    expect(options).toMatchObject({
      method: "POST",
      body: JSON.stringify(entrada),
    });
    expect(headers.get("Authorization")).toBe("Bearer token-123");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("registra residuos solidos sem chamar endpoint de calculo", async () => {
    const entrada: EntradaResiduosSolidosRequest = {
      tipoResiduo: "Embalagens contaminadas",
      quantidadeKgHa: 12.5,
      tratamentoOuDestino: "Logistica reversa",
      observacoes: null,
    };

    await api.salvarEntradaResiduosSolidos("token-123", "cadastro-1", entrada);

    const [url, options] = vi.mocked(fetch).mock.calls[0];
    expect(url).toBe(`${API_URL}/api/emissoes/cadastros/cadastro-1/entrada-residuos-solidos`);
    expect(options).toMatchObject({
      method: "PUT",
      body: JSON.stringify(entrada),
    });
  });
});
