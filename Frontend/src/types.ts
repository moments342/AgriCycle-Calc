import type { EntradaAmoniaRequest } from "./amoniaIntake";
import type { CategoriaFatorEmissaoBiomassa, EntradaBiomassaQueimadaRequest, TipoResiduoBiomassa } from "./biomassaQueimadaIntake";
import type { CulturaFcrCarbonUptake, EntradaCarbonUptakeRequest } from "./carbonUptakeIntake";
import type { EntradaCo2FossilRequest } from "./co2FossilIntake";
import type { EntradaFosforoAguaRequest } from "./fosforoAguaIntake";
import type { EntradaLucBrlucRequest } from "./lucBrlucIntake";
import type { EntradaMetaisPesadosRequest, MetaisPesadosValoresRequest } from "./metaisPesadosIntake";
import type { EntradaN2OArRequest } from "./n2oArIntake";
import type { EntradaNitrateLeachingRequest } from "./nitrateLeachingIntake";
import type { EntradaNo2Request } from "./no2Intake";
import type { EntradaOperacoesAgricolasRequest } from "./operacoesAgricolasIntake";
import type { EntradaPesticidasPestLciRequest, TipoCatalogoPesticidaPestLci } from "./pesticidasPestLciIntake";
import type { EntradaResiduosSolidosRequest } from "./residuosSolidosIntake";

export type PapelUsuario = "ADMINISTRADOR" | "USUARIO";
export type StatusUsuario = "ATIVO" | "INATIVO";

export type ProjetoEquipe = {
  id: string;
  nome: string;
  responsavelId: string;
  responsavelNome: string;
  responsavelEmail: string;
  arquivado: boolean;
  bloqueadoParaEdicao: boolean;
  fazendas: number;
  emAndamento: number;
  finalizados: number;
  semRevisao: number;
  semCiclosAtivos: number;
  atualizadoEm: string;
};
export type VisaoGeralAdmin = { assistentesAtivos: number; projetos: ProjetoEquipe[] };

export type TipoCalculoEmissao = "AMONIA_BR" | "CARBON_UPTAKE" | "CO2_FOSSIL" | "BIOMASSA_QUEIMADA" | "FOSFORO_AGUA" | "LUC_BRLUC" | "METAIS_PESADOS" | "N2O_AR" | "NITRATE_LEACHING" | "NO2" | "OPERACOES_AGRICOLAS" | "PESTICIDAS_PESTLCI" | "RESIDUOS_SOLIDOS";
export type TipoResultadoEmissao = Exclude<TipoCalculoEmissao, "RESIDUOS_SOLIDOS">;

export type Usuario = {
  id: string;
  nome: string;
  email: string;
  papel: PapelUsuario;
  status: StatusUsuario;
  senhaTemporaria: boolean;
};

export type EntradaResponse = {
  token: string;
  expiraEm: string;
  usuario: Usuario;
  exigeTrocaSenha: boolean;
};

export type Cultura = {
  id: string;
  codigo: string;
  nome: string;
  perfilFcr: PerfilFcrCultura | null;
};

export type PerfilFcrCultura = {
  codigo: CulturaFcrCarbonUptake;
  nitrogenioAcimaSolo: number;
  nitrogenioAbaixoSolo: number;
  razaoResiduoAcimaSolo: number;
  razaoBiomassaAbaixoSolo: number;
  fracaoMateriaSeca: number;
};

export type Fazenda = {
  id: string;
  nome: string;
  hectaresTotais: number;
  hectaresProdutivos: number;
  produtividadeTonHa: number;
  localizacao: string;
  status: string;
};

export type Talhao = {
  id: string;
  fazendaId: string;
  nome: string;
  hectares: number;
  culturaId: string;
  culturaNome: string;
  status: string;
};

export type AmoniaComponentes = {
  fertilizantesMineraisKgNh3Ha: number;
  vinhacaKgNh3Ha: number;
  manureKgNh3Ha: number;
};

export type DetalheCalculoAmonia = {
  componente: string;
  item: string;
  emissaoKgNh3Ha: number;
  valores: Record<string, number>;
};

export type DetalheCalculoCarbonUptake = {
  componente: string;
  capturaKgCo2Ha: number;
  valores: Record<string, number>;
};

export type CarbonUptakeResultado = {
  versaoMotor: string;
  culturaFcr?: CulturaFcrCarbonUptake | null;
  nomeCulturaFcr?: string | null;
  rendimentoFrescoKgHa: number;
  fracaoMateriaSeca: number;
  fracaoMateriaSecaOrigem: string;
  rendimentoMateriaSecaKgHa: number;
  fracaoCarbonoMateriaSeca: number;
  fracaoCarbonoOrigem: string;
  carbonoMateriaSecaKgHa: number;
  co2CapturadoKgHa: number;
  co2CapturadoKgTalhao: number;
  porToneladaKgCo2: number;
  detalhes: DetalheCalculoCarbonUptake[];
  alertas: string[];
};

export type Co2FossilComponentes = {
  calcarioNaoDolomiticoKgCo2: number;
  calcarioDolomiticoKgCo2: number;
  ureiaKgCo2: number;
  uanKgCo2: number;
  uasKgCo2: number;
};

export type DetalheCalculoCo2Fossil = {
  componente: string;
  emissaoKgCo2: number;
  valores: Record<string, number>;
};

export type Co2FossilResultado = {
  versaoMotor: string;
  calcarioNaoDolomiticoKg: number;
  calcarioDolomiticoKg: number;
  ureiaKg: number;
  uanKg: number;
  uasKg: number;
  componentes: Co2FossilComponentes;
  carbonoEmitidoKgC: number;
  co2FossilKg: number;
  co2FossilKgHa: number;
  porToneladaKgCo2: number;
  detalhes: DetalheCalculoCo2Fossil[];
  alertas: string[];
};

export type BiomassaQueimadaFatoresEmissao = {
  co2GKg: number;
  coGKg: number;
  ch4GKg: number;
  n2oGKg: number;
  noxGKg: number;
};

export type BiomassaQueimadaEmissoes = {
  co2BiogenicoKg: number;
  coKg: number;
  ch4Kg: number;
  n2oKg: number;
  noxKg: number;
};

export type DetalheCalculoBiomassaQueimada = {
  gas: string;
  emissaoKg: number;
  valores: Record<string, number>;
};

export type BiomassaQueimadaResultado = {
  versaoMotor: string;
  areaQueimadaHa: number;
  massaCombustivelKgHa: number;
  tipoResiduo: TipoResiduoBiomassa;
  nomeTipoResiduo: string;
  categoriaFatorEmissao: CategoriaFatorEmissaoBiomassa;
  nomeCategoriaFatorEmissao: string;
  fatorCombustao: number;
  fatoresEmissao: BiomassaQueimadaFatoresEmissao;
  massaQueimadaKg: number;
  emissoes: BiomassaQueimadaEmissoes;
  detalhes: DetalheCalculoBiomassaQueimada[];
  alertas: string[];
};

export type DetalheCalculoFosforoAgua = {
  item: string;
  resultadoKgPHaAno: number;
  valores: Record<string, number>;
};

export type FosforoAguaResultado = {
  versaoMotor: string;
  soloErodidoKgHaAno: number;
  origemSoloErodido: string;
  teorFosforoTopsoilKgPKgSolo: number;
  origemTeorFosforoTopsoil: string;
  fatorEnriquecimentoFosforo: number;
  origemFatorEnriquecimentoFosforo: string;
  fracaoSoloErodidoChegaRio: number;
  origemFracaoSoloErodidoChegaRio: string;
  kErodibilidade: number;
  lsDeclividade: number;
  c1FatorCultura: number;
  c2FatorPreparoSolo: number;
  fatorPraticaConservacionista: number;
  rErosividade: number;
  fosforoAguaKgPHaAno: number;
  fosforoAguaKgPTalhaoAno: number;
  porToneladaKgP: number | null;
  detalhes: DetalheCalculoFosforoAgua[];
  alertas: string[];
};

export type DetalheCalculoLucBrluc = {
  item: string;
  emissaoKgCo2HaAno: number;
  valores: Record<string, number>;
};

export type LucBrlucResultado = {
  versaoMotor: string;
  emissaoLucTco2HaAno: number;
  fonteLuc?: string | null;
  periodoBrluc?: string | null;
  produtoAgricola?: string | null;
  geografiaBrluc?: string | null;
  co2LucKgHaAno: number;
  co2LucKgTalhaoAno: number;
  porToneladaKgCo2: number;
  detalhes: DetalheCalculoLucBrluc[];
  alertas: string[];
};

export type DetalheCalculoMetaisPesados = {
  nome: string;
  resultadoKgHaAno: MetaisPesadosValoresRequest;
  parametros: Record<string, unknown>;
};

export type MetaisPesadosResultado = {
  versaoMotor: string;
  soloErodidoKgHaAno: number;
  origemSoloErodido: string;
  fatorAcumulacao: number;
  origemFatorAcumulacao: string;
  fatorErosaoAteAgua: number;
  origemFatorErosaoAteAgua: string;
  fatorPraticaConservacionista: number;
  rErosividade: number;
  kErodibilidade: number;
  lsDeclividade: number;
  c1FatorCultura: number;
  c2FatorPreparoSolo: number;
  teorSoloMgKg: MetaisPesadosValoresRequest;
  erosaoAguaSuperficialMgHaAno: MetaisPesadosValoresRequest;
  erosaoAguaSuperficialKgHaAno: MetaisPesadosValoresRequest;
  erosaoAguaSuperficialKgTalhaoAno: MetaisPesadosValoresRequest;
  erosaoAguaSuperficialPorToneladaKg: MetaisPesadosValoresRequest;
  entradaMineralMgHaAno: MetaisPesadosValoresRequest;
  entradaManureMgHaAno: MetaisPesadosValoresRequest;
  rendimentoMateriaSecaKgHaAno: number;
  teorCropMgKgMateriaSeca: MetaisPesadosValoresRequest;
  origemTeorCrop?: string | null;
  retiradaColheitaMgHaAno: MetaisPesadosValoresRequest;
  soloAgricolaMgHaAno: MetaisPesadosValoresRequest;
  soloAgricolaKgHaAno: MetaisPesadosValoresRequest;
  soloAgricolaKgTalhaoAno: MetaisPesadosValoresRequest;
  soloAgricolaPorToneladaKg: MetaisPesadosValoresRequest;
  detalhes: DetalheCalculoMetaisPesados[];
  alertas: string[];
};

export type DetalheCalculoN2OAr = {
  item: string;
  resultado: number;
  valores: Record<string, number>;
};

export type N2OArResultado = {
  versaoMotor: string;
  nitrogenioFertilizantesMineraisKgN: number;
  nitrogenioFontesOrganicasKgN: number;
  nitrogenioResiduosCulturaKgN: number;
  origemNitrogenioResiduosCultura: string;
  nitrogenioMineralizadoSoloKgN: number;
  n2oNInsumosKg: number;
  n2oNSolosOrganicosKg: number;
  fatorEmissaoSoloOrganico: number;
  n2oNPastejoKg: number;
  n2oDiretoKg: number;
  fracGasf: number;
  fracGasm: number;
  nitrogenioPastejoIndiretoKgN: number;
  n2oNDeposicaoAtmosfericaKg: number;
  n2oNLixiviacaoEscoamentoKg: number;
  n2oIndiretoKg: number;
  n2oTotalKg: number;
  n2oTotalKgHa: number;
  n2oPorToneladaKg: number;
  hectaresTalhao: number;
  produtividadeTonHa: number;
  detalhes: DetalheCalculoN2OAr[];
  alertas: string[];
};

export type DetalheCalculoNitrateLeaching = {
  item: string;
  resultado: number;
  valores: Record<string, number>;
};

export type NitrateLeachingResultado = {
  versaoMotor: string;
  irrigacaoMmAno: number;
  precipitacaoMmAno: number;
  aguaAnualMmAno: number;
  teorArgilaPercentual: number;
  profundidadeRaizM: number;
  suprimentoNitrogenioKgNHa: number;
  origemSuprimentoNitrogenio: string;
  carbonoOrganicoSolo: number;
  carbonoOrganicoPercentual: number;
  nitrogenioOrganicoSoloKgNHa: number;
  nitrogenioAbsorvidoCulturaKgNHa: number;
  nitratoLixiviadoDiretoKgNo3HaAno: number;
  nitrogenioPastejoKgNHa: number;
  nitrogenioResiduosCulturaKgNHa: number;
  origemNitrogenioResiduosCultura: string;
  nitrogenioMineralizadoSoloKgNHa: number;
  fracLeach: number;
  nitratoResiduosSoloKgNo3HaAno: number;
  nitratoTotalTecnicoKgNo3HaAno: number;
  nitratoLciKgNo3HaAno: number;
  nitratoTotalTecnicoKgNo3TalhaoAno: number;
  nitratoTotalTecnicoPorToneladaKgNo3: number;
  hectaresTalhao: number;
  produtividadeTonHa: number;
  detalhes: DetalheCalculoNitrateLeaching[];
  alertas: string[];
};

export type DetalheCalculoNo2 = {
  item: string;
  resultado: number;
  valores: Record<string, number>;
};

export type No2Resultado = {
  versaoMotor: string;
  nitrogenioMineralKgNHa: number;
  nitrogenioOrganicoKgNHa: number;
  nitrogenioVinhacaKgNHa: number;
  origemNitrogenioVinhaca: string;
  nitrogenioAplicadoTotalKgNHa: number;
  amoniaMineralKgNh3Ha: number;
  amoniaManureKgNh3Ha: number;
  amoniaVinhacaKgNh3Ha: number;
  amoniaTotalKgNh3Ha: number;
  nitrogenioVolatilizadoComoNh3NKgNHa: number;
  nitrogenioBaseNo2KgNHa: number;
  fatorEmissaoNoxN: number;
  emissaoNoxNKgNHa: number;
  conversaoNoxNParaNo2: number;
  emissaoNo2KgHa: number;
  emissaoNo2KgTalhao: number;
  emissaoNo2PorToneladaKg: number;
  hectaresTalhao: number;
  produtividadeTonHa: number;
  detalhes: DetalheCalculoNo2[];
  alertas: string[];
};

export type CompartimentoPestLci =
  | "AIR"
  | "FIELD_SOIL_SURFACE"
  | "LEAF_SURFACE"
  | "OFF_FIELD_SURFACE"
  | "GROUNDWATER"
  | "LEAF_UPTAKE"
  | "FIELD_SOIL_AND_CROP_DEGRADATION";

export type PestLciCompartimentoResultado = {
  compartimento: CompartimentoPestLci;
  valorBaseKgHa: number;
  origemValorBase: string;
  fatorRegional: number;
  emissaoKgHa: number;
  emissaoKgTalhao: number;
  emissaoKgPorKgProduto: number;
};

export type PesticidaPestLciResultado = {
  produto?: string | null;
  substancia?: string | null;
  tipoCatalogo?: TipoCatalogoPesticidaPestLci | null;
  quantidadeAplicada: number;
  unidadeQuantidade?: string | null;
  fonteValoresPestLci?: string | null;
  compartimentos: PestLciCompartimentoResultado[];
  totalKgHa: number;
  totalKgTalhao: number;
  totalKgPorKgProduto: number;
};

export type DetalheCalculoPesticidasPestLci = {
  item: string;
  resultadoKgHa: number;
  valores: Record<string, unknown>;
};

export type PesticidasPestLciResultado = {
  versaoMotor: string;
  unidadeTerritorialRegional?: string | null;
  fatorRegional: number;
  origemFatorRegional: string;
  totalKgHa: number;
  totalKgTalhao: number;
  totalKgPorKgProduto: number;
  hectaresTalhao: number;
  produtividadeKgHa: number;
  aplicacoes: PesticidaPestLciResultado[];
  detalhes: DetalheCalculoPesticidasPestLci[];
  alertas: string[];
};

export type ConsumoCombustivelOperacao = {
  operacao: string;
  equipamento?: string | null;
  tierOrigem: string;
  volumeNormalizadoLHa?: number | null;
  massaTotalNormalizadaKgHa?: number | null;
  dieselKgHa: number;
  biodieselKgHa: number;
  fracaoBiodiesel: number;
  fatorAlocacao: number;
};

export type EmissaoOperacaoAgricola = {
  operacaoOuCombustivel: string;
  poluente: string;
  emissaoKgHa: number;
  emissaoKgPorKgProduto: number;
  tierOrigem: string;
  tipoCombustivel: "DIESEL" | "BIODIESEL";
};

export type DetalheCalculoOperacoesAgricolas = {
  item: string;
  resultadoKgHa: number;
  valores: Record<string, unknown>;
};

export type OperacoesAgricolasResultado = {
  versaoMotor: string;
  modoEntrada: "RESUMIDO" | "DETALHADO";
  dieselKgHa: number;
  biodieselKgHa: number;
  dieselKgPorKgProduto: number;
  biodieselKgPorKgProduto: number;
  produtividadeKgHa: number;
  consumos: ConsumoCombustivelOperacao[];
  emissoes: EmissaoOperacaoAgricola[];
  detalhes: DetalheCalculoOperacoesAgricolas[];
  alertas: string[];
};

export type Resultado = {
  id: string;
  tipoCalculo: TipoResultadoEmissao;
  versaoMotor: string;
  componentes?: AmoniaComponentes | null;
  totalKgNh3Ha?: number | null;
  totalKgNh3Talhao?: number | null;
  porToneladaKgNh3?: number | null;
  carbonUptake?: CarbonUptakeResultado | null;
  co2CapturadoKgHa?: number | null;
  co2CapturadoKgTalhao?: number | null;
  porToneladaKgCo2?: number | null;
  co2Fossil?: Co2FossilResultado | null;
  co2FossilKg?: number | null;
  co2FossilKgHa?: number | null;
  co2FossilPorToneladaKg?: number | null;
  biomassaQueimada?: BiomassaQueimadaResultado | null;
  biomassaQueimadaCo2BiogenicoKg?: number | null;
  biomassaQueimadaCoKg?: number | null;
  biomassaQueimadaCh4Kg?: number | null;
  biomassaQueimadaN2oKg?: number | null;
  biomassaQueimadaNoxKg?: number | null;
  fosforoAgua?: FosforoAguaResultado | null;
  fosforoAguaKgPHaAno?: number | null;
  fosforoAguaKgPTalhaoAno?: number | null;
  fosforoAguaPorToneladaKgP?: number | null;
  lucBrluc?: LucBrlucResultado | null;
  lucBrlucCo2KgHaAno?: number | null;
  lucBrlucCo2KgTalhaoAno?: number | null;
  lucBrlucCo2PorToneladaKg?: number | null;
  metaisPesados?: MetaisPesadosResultado | null;
  n2oAr?: N2OArResultado | null;
  nitrateLeaching?: NitrateLeachingResultado | null;
  no2?: No2Resultado | null;
  operacoesAgricolas?: OperacoesAgricolasResultado | null;
  pesticidasPestLci?: PesticidasPestLciResultado | null;
  statusCalculo: string;
  detalhes: DetalheCalculoAmonia[];
  detalhesCarbonUptake?: DetalheCalculoCarbonUptake[];
  detalhesCo2Fossil?: DetalheCalculoCo2Fossil[];
  detalhesBiomassaQueimada?: DetalheCalculoBiomassaQueimada[];
  detalhesFosforoAgua?: DetalheCalculoFosforoAgua[];
  detalhesLucBrluc?: DetalheCalculoLucBrluc[];
  detalhesMetaisPesados?: DetalheCalculoMetaisPesados[];
  detalhesN2OAr?: DetalheCalculoN2OAr[];
  detalhesNitrateLeaching?: DetalheCalculoNitrateLeaching[];
  detalhesNo2?: DetalheCalculoNo2[];
  detalhesOperacoesAgricolas?: DetalheCalculoOperacoesAgricolas[];
  detalhesPesticidasPestLci?: DetalheCalculoPesticidasPestLci[];
  alertas: string[];
};

export type CadastroEmissao = {
  id: string;
  fazendaId: string;
  fazendaNome: string;
  talhaoId: string;
  talhaoNome: string;
  dataReferencia: string;
  tipoCalculo: TipoCalculoEmissao;
  estado: string;
  status: string;
  entradaAmonia?: EntradaAmoniaRequest | null;
  entradaCarbonUptake?: EntradaCarbonUptakeRequest | null;
  entradaCo2Fossil?: EntradaCo2FossilRequest | null;
  entradaBiomassaQueimada?: EntradaBiomassaQueimadaRequest | null;
  entradaFosforoAgua?: EntradaFosforoAguaRequest | null;
  entradaLucBrluc?: EntradaLucBrlucRequest | null;
  entradaMetaisPesados?: EntradaMetaisPesadosRequest | null;
  entradaN2OAr?: EntradaN2OArRequest | null;
  entradaNitrateLeaching?: EntradaNitrateLeachingRequest | null;
  entradaNo2?: EntradaNo2Request | null;
  entradaOperacoesAgricolas?: EntradaOperacoesAgricolasRequest | null;
  entradaPesticidasPestLci?: EntradaPesticidasPestLciRequest | null;
  entradaResiduosSolidos?: EntradaResiduosSolidosRequest | null;
  resultado?: Resultado | null;
};

export type IndicadorPeriodo = {
  rotulo: string;
  ano: number;
  semestre?: number | null;
  totalKgNh3Talhao: number;
  totalKgNh3Ha: number;
  porToneladaKgNh3: number;
  cadastros: number;
};
