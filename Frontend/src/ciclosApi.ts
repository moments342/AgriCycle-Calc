import { solicitar, type Comando, type Solo, type ContextoInventario, type PersonalizacaoFatores } from "./trabalhoApi";
import type { BiomassaQueimadaResultado, CarbonUptakeResultado, Co2FossilResultado, FosforoAguaResultado, LucBrlucResultado, MetaisPesadosResultado, N2OArResultado, NitrateLeachingResultado, No2Resultado, OperacoesAgricolasResultado } from "./types";
import type { OperacoesCiclo } from "./OperacoesCiclo";

export type ResiduoSolido = { id: string; tipoResiduo: string; versaoReferencia: string;
  natureza: "APLICADO_AO_SOLO" | "GERADO_PARA_DESTINO" | null; quantidade: Medida; destino: string; observacao: string };
export type DeclaracaoSemProjecao = { id: string; cicloId: string; cicloNome: string; situacao: string; declaracao: ResiduoSolido };
export type Declaracao = "AUSENTE" | "INFORMADO" | "NAO_OCORREU";
export type Medida = { valor: string; unidade: string; escala: number };
export type LucBrlucCiclo = {
  taxa?: Medida;
  /** Campos históricos preservados apenas para compatibilidade com ciclos anteriores. */
  fonteLuc?: string;
  periodoBrluc?: string;
  produtoAgricola?: string;
  geografiaBrluc?: string;
};
/** Dados do Ciclo específicos de Carbono; a ausência mantém o motor pendente. */
export type ContextoCarbonoCiclo = {
  fracaoCarbonoMateriaSeca?: Medida;
  fonteFracaoCarbono?: string;
  lucBrluc?: LucBrlucCiclo;
};
/** Campos ambientais genuínos do Ciclo, preservados com unidade e origem. */
export type ContextoAmbientalCiclo = {
  personalizacaoProducao?: PersonalizacaoFatores;
  personalizacaoNitrogenio?: PersonalizacaoFatores;
  irrigacaoMmAno?: Medida;
  profundidadeRaizM?: Medida;
  nitrogenioAbsorvidoCulturaKgNHa?: Medida;
  /** Dados legados congelados: preservados, sem uso nos cálculos ou requisitos. */
  nitrogenioPastejoCppKgN?: Medida;
  nitrogenioPastejoSoKgN?: Medida;
  fracaoMateriaSecaManual?: Medida;
  fracaoMateriaSecaNecessaria?: Medida;
  fracaoResiduosRemovida?: Medida;
  areaQueimadaHa?: Medida;
  fracaoAreaRenovadaAnualmente?: Medida;
  perdaCarbonoSoloTC?: Medida;
  relacaoCnMateriaOrganicaSolo?: Medida;
  /** Dados históricos congelados; não consumidos pelos cálculos. */
  areaSoloOrganicoHa?: Medida;
  tipoSoloOrganico?: string;
  tipoResiduoQueimado?: string;
  /** Campo legado preservado; toda produção é considerada massa fresca colhida. */
  baseProducao?: "MASSA_FRESCA";
  origens?: Record<string, string>;
};
export type ModoFonte = "CONSOLIDADA" | "DISTRIBUIDA";
export type OcorrenciaQueima = {
  id: string;
  declaracao: Declaracao;
  areaQueimadaHa?: Medida;
  massaCombustivelKgHa?: Medida;
  tipoResiduo?: string;
  categoriaFatorEmissao?: string;
  fonte?: string;
};
export type QueimaAgricola = {
  modo: ModoFonte;
  consolidada?: OcorrenciaQueima;
  recortes: (OcorrenciaQueima & { talhaoId: string })[];
};
/** Fonte única de erosão compartilhada pelos motores de fósforo e metais pesados. */
export type ErosaoDados = {
  personalizacao?: { ativo: boolean; campos: string[]; camposConvertidos?: string[] };
  camposNecessarios?: string[];
  dadosNecessarios?: Record<string, Medida>;
  fatoresRegionaisConfirmados?: boolean;
  soloErodidoMedidoKgHaAno?: Medida;
  kErodibilidade?: Medida;
  lsDeclividade?: Medida;
  c1FatorCultura?: Medida;
  c2FatorPreparoSolo?: Medida;
  fatorPraticaConservacionista?: Medida;
  rErosividade?: Medida;
  teorFosforoTopsoilKgPKgSolo?: Medida;
  fatorEnriquecimentoFosforo?: Medida;
  fracaoSoloErodidoChegaRio?: Medida;
  fatorAcumulacaoMetais?: Medida;
  fatorErosaoMetais?: Medida;
  origens?: Record<string, string>;
};
export type ErosaoRecorte = { talhaoId: string; dados: ErosaoDados | null };
export type ErosaoAgricola = { modo: ModoFonte; consolidada?: ErosaoDados | null; recortes: ErosaoRecorte[] };
export const camposErosaoPersonalizados = ["soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "fatorPraticaConservacionista", "rErosividade", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais"];
export function documentoPrecisaMigracao(documento: DocumentoAgricola) {
  const dados = documento.erosao?.modo === "DISTRIBUIDA" ? documento.erosao.recortes.map(r => r.dados) : [documento.erosao?.consolidada];
  const ambiente = documento.contextoAmbiental;
  const producaoConvertida = ambiente && "personalizacaoProducao" in ambiente && ambiente.personalizacaoProducao != null;
  const producaoLegada = !producaoConvertida && (ambiente?.fracaoMateriaSecaManual !== undefined || documento.contextoCarbono?.fracaoCarbonoMateriaSeca !== undefined);
  const vinhacaLegada = documento.etapas.some(e => [...e.entradas, ...(e.recortes?.flatMap(r => r.entradas) ?? [])].some(i => i.tipo === "VINHACA" && !!i.vinhaca && !i.vinhaca.personalizacao?.camposConvertidos?.includes("nitrogenioTotalKgNM3")));
  return (documento.operacoes?.alocacao?.culturas ?? []).some(c => ["diasInformados", "diasPadrao"].some(campo => !c.personalizacao?.camposConvertidos?.includes(campo))) || documento.schemaVersao < 11 || producaoLegada || vinhacaLegada || (ambiente?.fracaoAreaRenovadaAnualmente !== undefined && !ambiente.personalizacaoNitrogenio) || dados.some(d => d != null && camposErosaoPersonalizados.some(c => !d.personalizacao?.camposConvertidos?.includes(c)));
}
export type MetaisValores = { cd?: string; cu?: string; pb?: string; cr?: string; hg?: string; as?: string };
export type UnidadeTeoresMetais = "mg/kg produto" | "mg/kg MS" | "mg/L" | "mg/kg N" | "mg/kg P2O5" | "mg/kg K2O";
export type TeoresMetais = { unidade: UnidadeTeoresMetais; fonte?: string; valores: MetaisValores };
export type MetaisComposicao = { teores?: TeoresMetais; produtoReferencia?: string; usarReferencia?: boolean; fracaoMateriaSeca?: Medida; fonteMateriaSeca?: string; densidadeKgM3?: Medida; fonteDensidade?: string };
export type MetaisCiclo = { anoReferencia?: string; baseAnualConfirmada?: boolean; fontePeriodo?: string; teoresColheita?: TeoresMetais };
export type TipoOcupacao = "CONSORCIO" | "AREAS_SEPARADAS";
export type Ocupacao = { cicloId: string; talhaoId: string | null; tipo: TipoOcupacao };
export type ParcelaProducao = { talhaoId: string; declaracao: Declaracao; quantidade: Medida };
export const etapasDisponiveis = { CORRECAO_SOLO: "Correção do solo", PLANTIO: "Plantio / semeadura", FERTILIZACAO_BASE: "Fertilização de base",
  FERTILIZACAO_COBERTURA: "Fertilização de cobertura", IRRIGACAO: "Irrigação", DEFENSIVOS: "Defensivos agrícolas" };
export type TipoEtapaDisponivel = keyof typeof etapasDisponiveis;
// Mantém os rótulos das etapas já salvas nos ciclos e na auditoria.
export const etapasAgricolas = { ...etapasDisponiveis, COLHEITA: "Colheita", TRANSPORTE_INTERNO: "Transporte interno" };
export type TipoEtapa = keyof typeof etapasAgricolas;
export const tiposInsumo = {
  MATERIAL: "Material", FERTILIZANTE_MINERAL: "Fertilizante mineral", FERTILIZANTE_ORGANICO: "Fertilizante orgânico",
  FERTILIZANTE_FOLIAR: "Fertilizante foliar", NUTRIENTE: "Nutriente avulso",
  VINHACA: "Vinhaça", CINZAS_CANA: "Cinzas da cana", TORTA_FILTRO: "Torta de filtro",
  CORRETIVO: "Corretivo", SEMENTE: "Semente", DEFENSIVO: "Defensivo", ADJUVANTE: "Adjuvante",
  AGUA: "Água",
};
export type TipoInsumo = keyof typeof tiposInsumo;
// O histórico e a auditoria ainda podem conter entradas anteriores à retirada desses tipos.
export const tiposEntrada = { ...tiposInsumo, ENERGIA: "Energia e eletricidade", EMBALAGEM: "Embalagem", COMBUSTIVEL: "Combustível", OPERACAO: "Operação" };
export const insumoAtivo = (item: EntradaAgricola) =>
  item.tipo in tiposInsumo && !["kWh", "kWh/ha", "MJ", "MJ/ha", "h", "km"].includes(item.quantidade.unidade);
export const materiaisPlantio = { SEMENTE: "Semente", MUDA: "Muda", COLMO: "Colmo", INOCULANTE: "Inoculante", OUTRO: "Outro material de plantio" };
export const classesDefensivo = {
  INSETICIDA: "Inseticida", HERBICIDA: "Herbicida", FUNGICIDA: "Fungicida", BACTERICIDA: "Bactericida",
  RODENTICIDA: "Rodenticida", DESINFETANTE: "Desinfetante", OLEO_MINERAL: "Óleo mineral",
  REGULADOR_CRESCIMENTO: "Regulador de crescimento", ACARICIDA: "Acaricida", NEMATICIDA: "Nematicida",
  INSETICIDA_ACARICIDA: "Inseticida e acaricida", OUTRO: "Outro",
};
export type Mineral = { grupo?: string; densidadeKgM3?: string; composicaoManual?: { percentualN: string; percentualP2o5: string; percentualK2o: string; fonte: string } };
export type Esterco = { grupoAnimal?: string; tipo?: string; densidadeKgM3?: string; fatorSazonalPercentual?: string; percentualN?: string; fonte?: string };
export type Vinhaca = { origemTeorN?: string; nitrogenioTotalKgNM3?: string; fonte?: string; personalizacao?: PersonalizacaoFatores; p2o5KgM3?: string; k2oKgM3?: string };
export type TipoCo2FossilCiclo = "CALCARIO_NAO_DOLOMITICO" | "CALCARIO_DOLOMITICO" | "UREIA" | "UAN" | "UAS" | "NAO_FONTE_CO2_FOSSIL";
export type Co2FossilCiclo = { tipo: TipoCo2FossilCiclo | string; fonte?: string };
export type PestLciCampo = "AIR" | "FIELD_SOIL_SURFACE" | "LEAF_SURFACE" | "OFF_FIELD_SURFACE" | "LEAF_UPTAKE" | "GROUNDWATER" | "DEGRADATION";
export type PestLciAgricola = { id: string; substancia: string; cas?: string; fonte?: string; versao?: string; inicial: Partial<Record<PestLciCampo, Medida>>; secundaria: Partial<Record<PestLciCampo, Medida>> };
type PestLciQuantidade = { quantidadeKgHa?: number; quantidadeKg?: number; quantidadeKgPorKgProduto?: number | null };
type PestLciDestino = PestLciQuantidade & { destinoPretendido: string; origemValor: string; fatorIdentificado: string; fator?: number | null; celulaFormula: string; indiceBusca: number; colunaResolvida: string };
export type PestLciResultadoCiclo = { aviso: string; aplicacoes: { aplicacaoId: string; registroId: string; substancia: string; produto: string; fonte?: string; versao?: string; cas?: string;
  areaHa: number; talhaoId?: string; inicial: PestLciAgricola["inicial"]; secundaria: PestLciAgricola["secundaria"];
  ar: PestLciQuantidade & { origemValor: string }; destinos?: PestLciDestino[]; projecoesLegadas: PestLciDestino[] }[] };
export type EntradaAgricola = { id: string; produto: string; tipo: keyof typeof tiposEntrada; quantidade: Medida; declaracao: Declaracao; mineral?: Mineral; esterco?: Esterco; vinhaca?: Vinhaca; co2Fossil?: Co2FossilCiclo; metais?: MetaisComposicao; pestLci?: PestLciAgricola[]; materialPlantio?: keyof typeof materiaisPlantio; classeDefensivo?: keyof typeof classesDefensivo; composicaoResiduo?: { percentualN?: string; percentualP2o5?: string; percentualK2o?: string }; referenciaIcv?: string };
export type RecorteEtapa = { talhaoId: string; declaracao: Declaracao; entradas: EntradaAgricola[] };
export type EtapaAgricola = { id: string; tipo: TipoEtapa; nome: string; declaracao: Declaracao;
  fonte: { modo: "CONSOLIDADA" | "DISTRIBUIDA"; talhaoIds: string[] }; entradas: EntradaAgricola[]; recortes?: RecorteEtapa[]; solo?: Solo };
export const estacoesCiclo = { VERAO: "verão", INVERNO: "inverno" } as const;
export type EstacaoCiclo = keyof typeof estacoesCiclo;
export type ModelosSafra = Partial<Record<EstacaoCiclo, { cicloId: string; automatico: boolean }>>;
export type NovaSafra = { talhaoId: string; estacao: EstacaoCiclo; escolhaSafra?: { cicloId: string; reutilizar: boolean } };
export type DocumentoAgricola = { schemaVersao: number; nome: string; culturaCodigo: string; dataInicial: string; dataFinal: string;
  area: Medida; producao: Medida; talhaoIds: string[]; etapas: EtapaAgricola[]; areasTalhoes?: { talhaoId: string; area: Medida }[];
  safra?: { estacao: EstacaoCiclo; produtividade: Medida };
  producaoTerritorial?: { modo: ModoFonte; parcelas: ParcelaProducao[] }; ocupacoes?: Ocupacao[]; contextoAmbiental?: ContextoAmbientalCiclo; contextoCarbono?: ContextoCarbonoCiclo; queima?: QueimaAgricola; erosao?: ErosaoAgricola; metais?: MetaisCiclo; operacoes?: OperacoesCiclo; residuosSolidos?: ResiduoSolido[] };
export type PontoRetomada = { subsecao: string; versao: number };
export type OverviewEtapa = { etapaId: string; situacao: "DISPONIVEL" | "PENDENTE"; produtos: { situacao: "VARIA_POR_TALHAO" | "INFORMADO" | "NAO_OCORREU" | "NAO_INFORMADO" | "PENDENTE"; valores: string[] };
  quantidades: { tipo: keyof typeof tiposEntrada; medida: Medida; regra: "PONDERACAO_POR_AREA" | "SOMA" }[];
  campos?: { codigo: string; rotulo: string; unidade: string; regra: "PONDERACAO_POR_MASSA" | "PONDERACAO_POR_VOLUME" | "PRESERVADO_POR_ENTRADA";
    situacao: "DISPONIVEL" | "PENDENTE" | "SEM_BASE" | "VARIA_POR_TALHAO"; valor: string | null;
    origens: { talhaoId: string | null; entradaId: string; produto: string; valor: string | null; fonte: string }[] }[] };
export const estadosCiclo = { RASCUNHO: "Rascunho", CONCLUIDO: "Concluído", DESCARTADO: "Descartado" };
export type Ciclo = { id: string; revisaoId: string; numero: number; estado: keyof typeof estadosCiclo; versao: number; documento: DocumentoAgricola;
  irrigacaoInsumos?: { valor: string; unidade: string; fonte: string; disponibilidade: string; motivo: string } | null;
  pendencias: { campo: string; mensagem: string }[]; pontoRetomada: PontoRetomada; producaoTotal?: Medida; overviewEtapas?: OverviewEtapa[]; distribuicaoTerritorial: { situacao: "APLICAVEL" | "NAO_APLICAVEL"; motivo: string } };
export type SalvarCiclo = Comando & { documento: DocumentoAgricola; sessaoEdicao: string };
export type MotorCiclo = "AMONIA" | "NITRATE_LEACHING" | "NO2" | "N2O_AR" | "BIOMASSA_QUEIMADA" | "CARBON_UPTAKE" | "CO2_FOSSIL" | "LUC_BRLUC" | "FOSFORO_AGUA" | "METAIS_PESADOS" | "OPERACOES_AGRICOLAS" | "PESTICIDAS_PESTLCI";
export type ContextoMotor = { phSolo: number; condicaoClimatica: string };
export type OrigemBiomassaSnapshot = {
  tipo: "QUEIMA";
  id: string;
  talhaoId?: string | null;
  declaracao?: Declaracao | string;
  fonte?: string;
  areaQueimadaHa?: number | Medida;
  massaCombustivelKgHa?: number | Medida;
  massaQueimadaKg?: number;
  tipoResiduo?: string;
  nomeTipoResiduo?: string;
  categoriaFatorEmissao?: string;
  nomeCategoriaFatorEmissao?: string;
};
export type AdaptacaoCiclo = { areaHa: number; producaoTon: number | null; versaoAdaptador?: string;
  anoReferencia?: string; fontePeriodo?: string; fonteTeorSolo?: string; fonteTeorColheita?: string;
  catalogoFertilizantesVersao?: string; phOrigem?: string; entrada?: { contexto?: ContextoMotor | null };
  modo?: ModoFonte | "RESUMIDO" | "DETALHADO"; recortes?: unknown[];
  alocacaoCalculada?: { anosTotais: number; culturas: { nomeCultura: string; cargaCultura: number; fatorAlocacao: number }[] };
  mapeamentoDieselBx?: { projecaoLegada: "VALIDADA_EM_MASSA" | "NAO_APLICAVEL" | "NAO_CALCULADA" | "BLOQUEADO_UNIDADE";
    versao?: string; escopo?: "RESUMIDO" | "TIER_2"; massaKgHa?: number; massaKgCiclo?: number; massaKgPorKgProduto?: number;
    mensagem?: string; legado?: { volumeLHa: number } };
  origensOperacoes?: { id: string; nomeOperacao?: string; tier?: string; fonte: string; anosSistemaCalculados?: number;
    cargaAlocacao?: number; fatorAlocacaoCalculado?: number; ajusteTemporal?: number; fatorAlocacaoEfetivo?: number }[];
  /** Os adaptadores publicam aplicações e dados ambientais separados para auditoria. */
  origensAplicacoes?: OrigemSnapshot[]; origensAmbientais?: OrigemAmbientalSnapshot[];
  origensQueima?: OrigemBiomassaSnapshot[]; massaQueimadaKg?: number;
  composicoesLegadas?: ComposicoesLegadasSnapshot };
/** Aplicação normalizada pelo adaptador de Amônia/NO₂. */
export type AplicacaoAmoniaNormalizada = { entradaId: string; etapaId?: string; talhaoId?: string; areaAtividadeHa?: number; tipo: "MINERAL" | "ESTERCO" | "VINHACA" | "N_TOTAL_SEM_FATOR_NH3";
  quantidadeOriginal?: { valor: number | string; unidade: string }; fonte?: string; origemComposicao?: string; origemTeorN?: string; unidadeTeorN?: string; conversao?: string;
  valores?: Record<string, number>; emissaoKgNh3Ha?: number; baseTerritorial?: string; papel?: string };
/** Aplicação normalizada pelo adaptador de Nitrate Leaching. */
export type AplicacaoNitrateNormalizada = { entradaId: string; etapaId?: string; talhaoId?: string; areaAtividadeHa?: number; produto?: string; tipoEntrada: string;
  unidadeN?: string; fonteN?: string; fonteComposicao?: string; mapeamento?: string;
  quantidadeOriginal?: { valor: number | string; unidade: string }; doseKgHa?: number; volumeM3Ha?: number;
  percentualN?: number; nitrogenioTotalKgNHa?: number; grupoAnimal?: string; tipoManure?: string;
  quantidadeNaBaseTeor?: number; unidadeTeor?: string; massaMetaisMgAno?: Record<string, number | null>;
  fonteComposicaoNpk?: string; composicaoMetais?: unknown; nutrientesOriginais?: unknown; baseTemporal?: string };
export type AplicacaoCo2Normalizada = AplicacaoNitrateNormalizada & {
  classificacao: string; fonteClassificacao: string; quantidadeKg: number; nitrogenioKgHa?: number;
};
export type AplicacaoNormalizada = AplicacaoAmoniaNormalizada | AplicacaoNitrateNormalizada | AplicacaoCo2Normalizada;
export type OrigemAmbientalSnapshot = { tipo: "AMBIENTAL"; campo: string; valor: number; unidade: string; fonte?: string | null; origem?: string };
export type OrigemDependenciaSnapshot = { tipo?: "DEPENDENCIA"; motor: MotorCiclo; versaoMotor?: string; snapshotId?: string;
  unidade?: string; baseTemporal?: string; campo?: string };
export type OrigemSnapshot = AplicacaoNormalizada | OrigemAmbientalSnapshot | OrigemDependenciaSnapshot | OrigemBiomassaSnapshot;
export type ComponenteComposicaoLegada = { motor?: MotorCiclo | string; substancia?: string; quantidadeFonte: number;
  unidade: string; baseTemporal: string; origem?: string; papel?: string; snapshotId?: string; codigoFluxo?: string };
export type ReconciliacaoComposicao = {
  versao: string; validacao: string; explicacao: string; quantidadeComposta?: number; unidade: string;
  baseMassa: "NOX_COMO_NO2" | "N2O"; baseTemporal: string; areaAtividadeHa: number;
  dataInicial: string; dataFinal: string; ocorrencias: { id: string; talhaoId?: string | null }[];
  parcelas?: { codigoFluxo: string; substancia: string; snapshotId: string; baseMassaFonte: string;
    quantidadeAbsolutaFonte: number; quantidadeNaBaseComum: number; fatorNumerador: number; fatorDenominador: number }[];
};
export type ComposicaoLegadaSnapshot = { regra?: string; situacao: "ATUAL" | "PENDENTE"; componentesObrigatorios?: number;
  componentes: ComponenteComposicaoLegada[]; somaNumericaLegada?: number; unidadeSoma?: string; validacao?: string; alerta?: string;
  reconciliacao?: ReconciliacaoComposicao };
export type ComposicoesLegadasSnapshot = { versao: string; papel?: string; regraNoX?: string; D798?: ComposicaoLegadaSnapshot; D797?: ComposicaoLegadaSnapshot };
export type AmoniaResultadoCiclo = { totalKgNh3Ha: number; totalKgNh3Talhao: number; porToneladaKgNh3: number;
  componentes: { fertilizantesMineraisKgNh3Ha: number; manureKgNh3Ha: number; vinhacaKgNh3Ha: number }; alertas: string[] };
/** No agregado, dados que variam entre Talhões permanecem nos recortes. */
export type BiomassaQueimadaResultadoCiclo = Omit<BiomassaQueimadaResultado, "massaCombustivelKgHa" | "tipoResiduo" | "categoriaFatorEmissao" | "fatorCombustao" | "fatoresEmissao"> & {
  massaCombustivelKgHa: number | null;
  tipoResiduo: BiomassaQueimadaResultado["tipoResiduo"] | null;
  categoriaFatorEmissao: BiomassaQueimadaResultado["categoriaFatorEmissao"] | null;
  fatorCombustao: number | null;
  fatoresEmissao: BiomassaQueimadaResultado["fatoresEmissao"] | null;
};
export type ResultadoMotorCiclo = AmoniaResultadoCiclo | NitrateLeachingResultado | No2Resultado | N2OArResultado | CarbonUptakeResultado | Co2FossilResultado | LucBrlucResultado | FosforoAguaResultado | MetaisPesadosResultado | BiomassaQueimadaResultadoCiclo | OperacoesAgricolasResultado | PestLciResultadoCiclo;
export type SubexecucaoMotor = { etapaId: string | null; talhaoId: string | null; situacao: string; erro: string | null;
  adaptacao?: AdaptacaoCiclo; resultado: ResultadoMotorCiclo | null; aplicacoesNormalizadas?: OrigemSnapshot[];
  origens?: OrigemSnapshot[]; origensAmbientais?: OrigemAmbientalSnapshot[];
  dependencias?: OrigemDependenciaSnapshot[] };
export type SubexecucaoAmonia = SubexecucaoMotor & { resultado: (Omit<AmoniaResultadoCiclo, "porToneladaKgNh3"> & { porToneladaKgNh3: number | null }) | null };
export type SnapshotBase = { id: string; loteId: string; motor: MotorCiclo; versaoMotor: string; situacao: string; instante: string;
  contextoRevisao: ContextoInventario; documento: DocumentoAgricola; subexecucoes?: SubexecucaoMotor[];
  erro?: { codigo: string; mensagem: string }; adaptacao?: AdaptacaoCiclo; aplicacoesNormalizadas?: OrigemSnapshot[];
  /** Compatibilidade com snapshots que mantêm as coleções com nomes explícitos. */
  origens?: OrigemSnapshot[]; origensAmbientais?: OrigemAmbientalSnapshot[];
  dependencias?: OrigemDependenciaSnapshot[] };
export type SnapshotAmonia = SnapshotBase & { motor: "AMONIA"; resultado?: AmoniaResultadoCiclo };
export type SnapshotNitrateLeaching = SnapshotBase & { motor: "NITRATE_LEACHING"; resultado?: NitrateLeachingResultado };
export type SnapshotNo2 = SnapshotBase & { motor: "NO2"; resultado?: No2Resultado };
export type SnapshotN2OAr = SnapshotBase & { motor: "N2O_AR"; resultado?: N2OArResultado };
export type SnapshotCarbonUptake = SnapshotBase & { motor: "CARBON_UPTAKE"; resultado?: CarbonUptakeResultado };
export type SnapshotCo2Fossil = SnapshotBase & { motor: "CO2_FOSSIL"; resultado?: Co2FossilResultado };
export type SnapshotLucBrluc = SnapshotBase & { motor: "LUC_BRLUC"; resultado?: LucBrlucResultado };
export type SnapshotFosforoAgua = SnapshotBase & { motor: "FOSFORO_AGUA"; resultado?: FosforoAguaResultado };
export type SnapshotMetaisPesados = SnapshotBase & { motor: "METAIS_PESADOS"; resultado?: MetaisPesadosResultado };
export type SnapshotBiomassaQueimada = SnapshotBase & { motor: "BIOMASSA_QUEIMADA"; resultado?: BiomassaQueimadaResultadoCiclo };
export type SnapshotOperacoes = SnapshotBase & { motor: "OPERACOES_AGRICOLAS"; resultado?: OperacoesAgricolasResultado };
export type SnapshotPestLci = SnapshotBase & { motor: "PESTICIDAS_PESTLCI"; resultado?: PestLciResultadoCiclo };
export type SnapshotCiclo = SnapshotAmonia | SnapshotNitrateLeaching | SnapshotNo2 | SnapshotN2OAr | SnapshotCarbonUptake | SnapshotCo2Fossil | SnapshotLucBrluc | SnapshotFosforoAgua | SnapshotMetaisPesados | SnapshotBiomassaQueimada | SnapshotOperacoes | SnapshotPestLci;
export type ContribuicaoCiclo = { id: string; cicloId: string; snapshotId?: string; codigoFluxo: string; quantidadeAbsoluta: number; unidade: string;
  quantidadePorHa?: number; quantidadePorKgProduto?: number; declaracaoId?: string; mapeamento: string; baseTemporal: string; motor?: MotorCiclo; substancia?: string; versaoMotor?: string; versaoAdaptador?: string;
  areaAtividadeHa?: number; producaoRealTon?: number | null; direcao?: string; natureza?: string; papel?: string;
  tipo?: string; compartimento?: string; subcompartimento?: string; regiao?: string; versaoMapeamento?: string;
  versaoSemantica?: string; produtoReferencia?: string; alocacao?: string; dataInicial?: string; dataFinal?: string; anoReferencia?: string;
  origem?: string; origemContribuicao?: string; tierOrigem?: string; operacaoId?: string; operacao?: string; tipoCombustivel?: string;
  fonteOperacao?: string; fontesOperacao?: { id: string; fonte: string; nomeOperacao?: string; tier?: string }[] };
export type MotorPrevia = { cicloId: string; cicloNumero: number; cicloNome: string; motor: MotorCiclo; situacao: string; motivo?: string;
  orientacao?: string; dependencias?: DependenciaMotor[]; snapshotAtual?: SnapshotCiclo; composicoesLegadas?: ComposicoesLegadasSnapshot };
export type DependenciaMotor = { motor: MotorCiclo; situacao: string; snapshotId?: string; versaoMotor?: string; motivo?: string };
export type TotalPrevia = Pick<ContribuicaoCiclo, "codigoFluxo" | "substancia" | "compartimento" | "subcompartimento" | "direcao" | "unidade" | "baseTemporal" | "anoReferencia" | "regiao" | "quantidadeAbsoluta"> & {
  dataInicial?: string; dataFinal?: string; versaoReferencia?: string; versaoMapeamento?: string;
  contribuicaoIds: string[]; normalizacoes: { produtoReferencia: string; alocacao: string; areaAtividadeHa?: number; producaoRealTon?: number; quantidadePorHa?: number; quantidadePorKgProduto?: number; pendencia?: string }[];
};
export type PreviaRevisao = { revisaoId: string; revisaoVersao: number; resumoCiclos: { id: string; numero: number; nome: string; estado: keyof typeof estadosCiclo }[];
  revisao?: { numero: number; nome: string; estado?: string; contexto?: ContextoInventario }; contagens?: Record<string, number>; orientacoes?: string[];
  subtotalValidado?: TotalPrevia[]; estimativaProvisoria?: ContribuicaoCiclo[]; contribuicoesExcluidas?: ContribuicaoCiclo[];
  historicoResultadosExcluidos?: { cicloId: string; motor: MotorCiclo; motivo: string; snapshot: SnapshotCiclo }[];
  motores: MotorPrevia[]; contribuicoes: ContribuicaoCiclo[]; capacidadesNaoIntegradas: string[]; bloqueiosPublicacao: string[]; declaracoesSemProjecao?: DeclaracaoSemProjecao[];
  projecaoLegadaResiduos?: { quantidadeFluxos: number; fluxos: { codigoFluxo: string; nome: string }[]; bloqueios: string[] } };
export const ciclosApi = {
  requisitos: (token: string, id: string) => solicitar<RequisitosCalculo>(token, `/ciclos/${id}/requisitos-calculo`),
  reabrir: (token: string, id: string, comando: Comando) => solicitar<Ciclo>(token, `/ciclos/${id}/reabertura`, "POST", comando),
  descartar: (token: string, id: string, comando: Comando) => solicitar<Ciclo>(token, `/ciclos/${id}/descarte`, "POST", comando),
  restaurar: (token: string, id: string, comando: Comando) => solicitar<Ciclo>(token, `/ciclos/${id}/restauracao`, "POST", comando),
  migrar: (token: string, id: string, comando: Comando) => solicitar<Ciclo>(token, `/ciclos/${id}/migracao`, "POST", comando),
  recalcular: (token: string, id: string, comando: Comando & { revisaoVersaoEsperada: number }) => solicitar<{ ciclo: Ciclo; lote: { id: string } }>(token, `/ciclos/${id}/recalculos`, "POST", comando),
  previa: (token: string, revisaoId: string, filtros: Record<string, string> = {}) => solicitar<PreviaRevisao>(token, `/revisoes/${revisaoId}/previa?${new URLSearchParams(Object.entries(filtros).filter(([, v]) => !!v))}`),
  concluir: (token: string, id: string, comando: Comando & { revisaoVersaoEsperada: number }) => solicitar<{ ciclo: Ciclo; lote: { id: string } }>(token, `/ciclos/${id}/conclusao`, "POST", comando),
  listar: (token: string, revisaoId: string) => solicitar<{ revisaoVersao: number; ciclos: Ciclo[]; modelosSafra: ModelosSafra }>(token, `/revisoes/${revisaoId}/ciclos`),
  criar: (token: string, revisaoId: string, comando: Comando & (NovaSafra | { talhaoId?: never; estacao?: never })) =>
    solicitar<Ciclo>(token, `/revisoes/${revisaoId}/ciclos`, "POST", comando),
  obter: (token: string, id: string) => solicitar<Ciclo>(token, `/ciclos/${id}`),
  salvar: (token: string, id: string, comando: SalvarCiclo) => solicitar<Ciclo>(token, `/ciclos/${id}/documento`, "PUT", comando),
  retomar: (token: string, id: string, comando: Comando & { subsecao: string }) => solicitar<PontoRetomada>(token, `/ciclos/${id}/retomada`, "PUT", comando),
  copiar: (token: string, id: string, comando: Comando & { origemCicloId: string; origemVersaoEsperada: number; etapaId: string }) => solicitar<Ciclo>(token, `/ciclos/${id}/copiar-etapa`, "POST", comando),
};

export type DestinoRequisito = { secao: string; campo: string; etapaId: string | null; entradaId: string | null; talhaoId: string | null };
export type RequisitoCalculo = { id: string; codigo: string; rotulo: string; finalidade: string; unidade: string;
  baseTerritorial: string; baseTemporal: string; condicao: string; situacao: string; motivo: string;
  origem: { tipo: string; valor: string; fonte: string }; consumidores: MotorCiclo[]; destino: DestinoRequisito };
export type DiagnosticoCalculo = { motor: MotorCiclo; nome: string; finalidade: string; cobertura: string; aplicabilidade: string;
  situacaoDados: string; situacaoResultado: string; motivo: string; dependencias: MotorCiclo[]; consumidores: MotorCiclo[]; requisitos: RequisitoCalculo[] };
export type RequisitosCalculo = { cicloId: string; revisaoId: string; cicloVersao: number; revisaoVersao: number;
  schemaVersao: number; avaliacaoVersao: string; somenteLeitura: boolean; aviso: string; calculos: DiagnosticoCalculo[]; declaracoes: DiagnosticoDeclaracao[] };

export type DiagnosticoDeclaracao = { tipo: string; nome: string; cobertura: string; situacaoDados: string; formaProjecao: string; motivo: string; requisitos: RequisitoCalculo[] };
