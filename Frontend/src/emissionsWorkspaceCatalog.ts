import { api } from "./api";
import { toEntradaAmoniaRequest } from "./amoniaIntake";
import { criarBiomassaQueimadaIntakeInicial, toEntradaBiomassaQueimadaRequest } from "./biomassaQueimadaIntake";
import { criarCarbonUptakeIntakeInicial, toEntradaCarbonUptakeRequest } from "./carbonUptakeIntake";
import { criarCo2FossilIntakeInicial, toEntradaCo2FossilRequest } from "./co2FossilIntake";
import { criarFosforoAguaIntakeInicial, toEntradaFosforoAguaRequest } from "./fosforoAguaIntake";
import { criarLucBrlucIntakeInicial, toEntradaLucBrlucRequest } from "./lucBrlucIntake";
import { criarMetaisPesadosIntakeInicial, somaMetaisPesadosValores, toEntradaMetaisPesadosRequest } from "./metaisPesadosIntake";
import { criarN2OArIntakeInicial, somaCamposNumericosN2OAr, toEntradaN2OArRequest } from "./n2oArIntake";
import { criarNitrateLeachingIntakeInicial, somaCamposNumericosNitrateLeaching, toEntradaNitrateLeachingRequest } from "./nitrateLeachingIntake";
import { criarNo2IntakeInicial, somaCamposNumericosNo2, toEntradaNo2Request } from "./no2Intake";
import { criarPesticidasPestLciIntakeInicial, temValoresPestLciInformados, toEntradaPesticidasPestLciRequest } from "./pesticidasPestLciIntake";
import { AVISO_RESIDUOS_SOLIDOS, criarResiduosSolidosIntakeInicial, toEntradaResiduosSolidosRequest } from "./residuosSolidosIntake";
import type { AmoniaIntake } from "./amoniaIntake";
import type { BiomassaQueimadaIntake } from "./biomassaQueimadaIntake";
import type { CarbonUptakeIntake } from "./carbonUptakeIntake";
import type { Co2FossilIntake } from "./co2FossilIntake";
import type { FosforoAguaIntake } from "./fosforoAguaIntake";
import type { LucBrlucIntake } from "./lucBrlucIntake";
import type { MetaisPesadosIntake } from "./metaisPesadosIntake";
import type { N2OArIntake } from "./n2oArIntake";
import type { NitrateLeachingIntake } from "./nitrateLeachingIntake";
import type { No2Intake } from "./no2Intake";
import type { PesticidasPestLciIntake } from "./pesticidasPestLciIntake";
import type { ResiduosSolidosIntake } from "./residuosSolidosIntake";
import type { CadastroEmissao, TipoCalculoEmissao } from "./types";

export type EmissionIntakes = {
  AMONIA_BR: AmoniaIntake;
  CARBON_UPTAKE: CarbonUptakeIntake;
  CO2_FOSSIL: Co2FossilIntake;
  BIOMASSA_QUEIMADA: BiomassaQueimadaIntake;
  FOSFORO_AGUA: FosforoAguaIntake;
  LUC_BRLUC: LucBrlucIntake;
  METAIS_PESADOS: MetaisPesadosIntake;
  N2O_AR: N2OArIntake;
  NITRATE_LEACHING: NitrateLeachingIntake;
  NO2: No2Intake;
  PESTICIDAS_PESTLCI: PesticidasPestLciIntake;
  RESIDUOS_SOLIDOS: ResiduosSolidosIntake;
};

export type EmissionSubmitResult =
  | { ok: true; cadastro: CadastroEmissao }
  | { ok: false; error: string };

type EmissionCalculationModule<T extends TipoCalculoEmissao> = {
  tipo: T;
  label: string;
  actionLabel?: string;
  emptyResultLabel?: string;
  createInitialIntake: () => EmissionIntakes[T];
  submit: (token: string, cadastroId: string, intake: EmissionIntakes[T]) => Promise<CadastroEmissao>;
  validate: (intake: EmissionIntakes[T]) => string | null;
};

export const EMISSION_CALCULATION_MODULES = [
  {
    tipo: "AMONIA_BR",
    label: "Amonia BR",
    createInitialIntake: criarAmoniaIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularAmonia(token, cadastroId, toEntradaAmoniaRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaAmoniaRequest(intake);
      return entrada.fertilizantesMinerais.length === 0 && entrada.manures.length === 0 && entrada.vinhacas.length === 0
        ? "Informe pelo menos uma aplicacao para calcular amonia."
        : null;
    },
  },
  {
    tipo: "CARBON_UPTAKE",
    label: "Carbon Uptake",
    createInitialIntake: criarCarbonUptakeIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularCarbonUptake(token, cadastroId, toEntradaCarbonUptakeRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaCarbonUptakeRequest(intake);
      return !entrada.culturaFcr && !entrada.fracaoMateriaSecaManual
        ? "Informe uma cultura FCR ou a fracao de materia seca manual."
        : null;
    },
  },
  {
    tipo: "CO2_FOSSIL",
    label: "CO2 fossil",
    createInitialIntake: criarCo2FossilIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularCo2Fossil(token, cadastroId, toEntradaCo2FossilRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaCo2FossilRequest(intake);
      const totalAplicado = Object.values(entrada).reduce((total, valor) => total + valor, 0);
      return totalAplicado <= 0 ? "Informe pelo menos uma aplicacao para calcular CO2 fossil." : null;
    },
  },
  {
    tipo: "BIOMASSA_QUEIMADA",
    label: "Biomassa queimada",
    createInitialIntake: criarBiomassaQueimadaIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularBiomassaQueimada(token, cadastroId, toEntradaBiomassaQueimadaRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaBiomassaQueimadaRequest(intake);
      return entrada.areaQueimadaHa <= 0 || entrada.massaCombustivelKgHa <= 0
        ? "Informe area queimada e massa seca disponivel para calcular biomassa queimada."
        : null;
    },
  },
  {
    tipo: "FOSFORO_AGUA",
    label: "Fosforo agua",
    createInitialIntake: criarFosforoAguaIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularFosforoAgua(token, cadastroId, toEntradaFosforoAguaRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaFosforoAguaRequest(intake);
      return temSoloMedidoOuFatoresErosao(entrada) ? null : "Informe solo erodido medido ou os fatores de erosao para calcular fosforo.";
    },
  },
  {
    tipo: "LUC_BRLUC",
    label: "LUC BRLUC",
    createInitialIntake: criarLucBrlucIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularLucBrluc(token, cadastroId, toEntradaLucBrlucRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaLucBrlucRequest(intake);
      const taxaLuc = entrada.emissaoLucTco2HaAno ?? 0;
      if (taxaLuc < 0) return "Informe uma taxa de LUC maior ou igual a zero.";
      if (taxaLuc > 0 && (!entrada.fonteLuc || !entrada.periodoBrluc || !entrada.produtoAgricola || !entrada.geografiaBrluc)) {
        return "Informe fonte, periodo, produto e geografia usados para obter a taxa LUC.";
      }
      return null;
    },
  },
  {
    tipo: "METAIS_PESADOS",
    label: "Metais Pesados",
    createInitialIntake: criarMetaisPesadosIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularMetaisPesados(token, cadastroId, toEntradaMetaisPesadosRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaMetaisPesadosRequest(intake);
      const somaEntradasSolo =
        somaMetaisPesadosValores(entrada.entradaMineralMgHaAno) +
        somaMetaisPesadosValores(entrada.entradaManureMgHaAno) +
        somaMetaisPesadosValores(entrada.teorCropMgKgMateriaSeca);
      return temSoloMedidoOuFatoresErosao(entrada) || somaEntradasSolo > 0
        ? null
        : "Informe solo erodido/fatores de erosao ou valores agregados por metal para calcular Metais Pesados.";
    },
  },
  {
    tipo: "N2O_AR",
    label: "N2O Ar",
    createInitialIntake: criarN2OArIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularN2OAr(token, cadastroId, toEntradaN2OArRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaN2OArRequest(intake);
      const temFcrCalculavel = entrada.culturaFcr !== null && entrada.rendimentoFrescoKgHa !== null && entrada.rendimentoFrescoKgHa > 0;
      return somaCamposNumericosN2OAr(entrada) <= 0 && !temFcrCalculavel
        ? "Informe pelo menos uma entrada de nitrogenio, FCR, NH3 ou nitrato para calcular N2O Ar."
        : null;
    },
  },
  {
    tipo: "NITRATE_LEACHING",
    label: "Nitrate Leaching",
    createInitialIntake: criarNitrateLeachingIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularNitrateLeaching(token, cadastroId, toEntradaNitrateLeachingRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaNitrateLeachingRequest(intake);
      const temFcrCalculavel = entrada.culturaFcr !== null && entrada.rendimentoFrescoKgHa !== null && entrada.rendimentoFrescoKgHa > 0;
      return somaCamposNumericosNitrateLeaching(entrada) <= 0 && !temFcrCalculavel
        ? "Informe agua/solo/nitrogenio ou dados de residuos de cultura para calcular Nitrate Leaching."
        : null;
    },
  },
  {
    tipo: "NO2",
    label: "NO2 Ar",
    createInitialIntake: criarNo2IntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularNo2(token, cadastroId, toEntradaNo2Request(intake)),
    validate: (intake) => {
      const entrada = toEntradaNo2Request(intake);
      return somaCamposNumericosNo2(entrada) <= 0 ? "Informe fontes de nitrogenio ou emissoes de amonia para calcular NO2." : null;
    },
  },
  {
    tipo: "PESTICIDAS_PESTLCI",
    label: "Pesticidas PestLCI",
    createInitialIntake: criarPesticidasPestLciIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarECalcularPesticidasPestLci(token, cadastroId, toEntradaPesticidasPestLciRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaPesticidasPestLciRequest(intake);
      if (!entrada.unidadeTerritorialRegional) return "Informe a unidade territorial regional para aplicar fatores PestLCI.";
      return temValoresPestLciInformados(entrada) ? null : "Informe ou importe pelo menos um valor PestLCI para calcular pesticidas.";
    },
  },
  {
    tipo: "RESIDUOS_SOLIDOS",
    label: "Residuos solidos",
    actionLabel: "Registrar dado de residuos solidos",
    emptyResultLabel: AVISO_RESIDUOS_SOLIDOS,
    createInitialIntake: criarResiduosSolidosIntakeInicial,
    submit: (token, cadastroId, intake) => api.salvarEntradaResiduosSolidos(token, cadastroId, toEntradaResiduosSolidosRequest(intake)),
    validate: (intake) => {
      const entrada = toEntradaResiduosSolidosRequest(intake);
      if (!entrada.tipoResiduo) return "Informe o tipo de residuo solido.";
      if (entrada.quantidadeKgHa <= 0) return "Informe a quantidade de residuo solido em kg/ha maior que zero.";
      return entrada.tratamentoOuDestino ? null : "Informe o tratamento ou destino do residuo solido.";
    },
  },
] satisfies { [K in TipoCalculoEmissao]: EmissionCalculationModule<K> }[TipoCalculoEmissao][];

export function createInitialEmissionIntakes(): EmissionIntakes {
  return Object.fromEntries(
    EMISSION_CALCULATION_MODULES.map((module) => [module.tipo, module.createInitialIntake()]),
  ) as EmissionIntakes;
}

export function getEmissionCalculationModule(tipo: TipoCalculoEmissao) {
  return EMISSION_CALCULATION_MODULES.find((module) => module.tipo === tipo) ?? EMISSION_CALCULATION_MODULES[0];
}

export async function submitEmissionCalculation(
  token: string,
  cadastroId: string,
  tipo: TipoCalculoEmissao,
  intakes: EmissionIntakes,
): Promise<EmissionSubmitResult> {
  const module = getEmissionCalculationModule(tipo);
  const intake = intakes[tipo] as never;
  const error = module.validate(intake);
  if (error) return { ok: false, error };
  return { ok: true, cadastro: await module.submit(token, cadastroId, intake) };
}

function criarAmoniaIntakeInicial(): AmoniaIntake {
  return {
    contexto: {
      condicaoClimatica: "WARM",
      phSolo: 7,
    },
    fertilizantesMinerais: [
      {
        fertilizante: "Ureia",
        grupoCalculo: "UREA",
        quantidade: 0,
        unidade: "KG_HA",
        densidadeKgM3: null,
        percentualN: 45,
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
}

function temSoloMedidoOuFatoresErosao(entrada: {
  soloErodidoMedidoKgHaAno: number | null;
  kErodibilidade: number | null;
  lsDeclividade: number | null;
  c1FatorCultura: number | null;
  c2FatorPreparoSolo: number | null;
  rErosividade: number | null;
  unidadeTerritorialRegional?: string | null;
}) {
  const temSoloMedido = entrada.soloErodidoMedidoKgHaAno !== null && entrada.soloErodidoMedidoKgHaAno > 0;
  const temFatoresErosao = [
    entrada.kErodibilidade,
    entrada.lsDeclividade,
    entrada.c1FatorCultura,
    entrada.c2FatorPreparoSolo,
    entrada.rErosividade,
  ].every((valor) => valor !== null && valor > 0);
  const temFatoresRegionais = entrada.unidadeTerritorialRegional !== undefined
    && entrada.unidadeTerritorialRegional !== null
    && entrada.unidadeTerritorialRegional.trim() !== "";
  return temSoloMedido || temFatoresErosao || temFatoresRegionais;
}
