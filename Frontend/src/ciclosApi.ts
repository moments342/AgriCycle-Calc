import { solicitar, type Comando, type Solo, type ContextoInventario } from "./trabalhoApi";

export type Declaracao = "AUSENTE" | "INFORMADO" | "NAO_OCORREU";
export type Medida = { valor: string; unidade: string; escala: number };
export type ModoFonte = "CONSOLIDADA" | "DISTRIBUIDA";
export type TipoOcupacao = "CONSORCIO" | "AREAS_SEPARADAS";
export type Ocupacao = { cicloId: string; talhaoId: string | null; tipo: TipoOcupacao };
export type ParcelaProducao = { talhaoId: string; declaracao: Declaracao; quantidade: Medida };
export const etapasAgricolas = { CORRECAO_SOLO: "Correção do solo", PLANTIO: "Plantio / semeadura", FERTILIZACAO_BASE: "Fertilização de base",
  FERTILIZACAO_COBERTURA: "Fertilização de cobertura", IRRIGACAO: "Irrigação", DEFENSIVOS: "Defensivos agrícolas", COLHEITA: "Colheita", TRANSPORTE_INTERNO: "Transporte interno" };
export type TipoEtapa = keyof typeof etapasAgricolas;
export const tiposEntrada = { MATERIAL: "Material", FERTILIZANTE_MINERAL: "Fertilizante mineral", FERTILIZANTE_ORGANICO: "Fertilizante orgânico", VINHACA: "Vinhaça", CORRETIVO: "Corretivo", SEMENTE: "Semente", DEFENSIVO: "Defensivo", AGUA: "Água", COMBUSTIVEL: "Combustível", OPERACAO: "Operação" };
export type Mineral = { grupo?: string; densidadeKgM3?: string; composicaoManual?: { percentualN: string; percentualP2o5: string; percentualK2o: string; fonte: string } };
export type Esterco = { grupoAnimal?: string; tipo?: string; densidadeKgM3?: string; fatorSazonalPercentual?: string };
export type Vinhaca = { origemTeorN?: string; nitrogenioTotalKgNM3?: string; fonte?: string };
export type EntradaAgricola = { id: string; produto: string; tipo: keyof typeof tiposEntrada; quantidade: Medida; declaracao: Declaracao; mineral?: Mineral; esterco?: Esterco; vinhaca?: Vinhaca };
export type RecorteEtapa = { talhaoId: string; declaracao: Declaracao; entradas: EntradaAgricola[] };
export type EtapaAgricola = { id: string; tipo: TipoEtapa; nome: string; declaracao: Declaracao;
  fonte: { modo: "CONSOLIDADA" | "DISTRIBUIDA"; talhaoIds: string[] }; entradas: EntradaAgricola[]; recortes?: RecorteEtapa[]; solo?: Solo };
export type DocumentoAgricola = { schemaVersao: number; nome: string; culturaCodigo: string; dataInicial: string; dataFinal: string;
  area: Medida; producao: Medida; talhaoIds: string[]; etapas: EtapaAgricola[]; areasTalhoes?: { talhaoId: string; area: Medida }[];
  producaoTerritorial?: { modo: ModoFonte; parcelas: ParcelaProducao[] }; ocupacoes?: Ocupacao[] };
export type PontoRetomada = { subsecao: string; versao: number };
export type OverviewEtapa = { etapaId: string; situacao: "DISPONIVEL" | "PENDENTE"; produtos: { situacao: "VARIA_POR_TALHAO" | "INFORMADO" | "NAO_OCORREU" | "PENDENTE"; valores: string[] };
  quantidades: { tipo: keyof typeof tiposEntrada; medida: Medida; regra: "PONDERACAO_POR_AREA" | "SOMA" }[];
  campos?: { codigo: string; rotulo: string; unidade: string; regra: "PONDERACAO_POR_MASSA" | "PONDERACAO_POR_VOLUME" | "PRESERVADO_POR_ENTRADA";
    situacao: "DISPONIVEL" | "PENDENTE" | "SEM_BASE" | "VARIA_POR_TALHAO"; valor: string | null;
    origens: { talhaoId: string | null; entradaId: string; produto: string; valor: string | null; fonte: string }[] }[] };
export const estadosCiclo = { RASCUNHO: "Rascunho", CONCLUIDO: "Concluído", DESCARTADO: "Descartado" };
export type Ciclo = { id: string; revisaoId: string; numero: number; estado: keyof typeof estadosCiclo; versao: number; documento: DocumentoAgricola;
  pendencias: { campo: string; mensagem: string }[]; pontoRetomada: PontoRetomada; producaoTotal?: Medida; overviewEtapas?: OverviewEtapa[]; distribuicaoTerritorial: { situacao: "APLICAVEL" | "NAO_APLICAVEL"; motivo: string } };
export type SalvarCiclo = Comando & { documento: DocumentoAgricola; sessaoEdicao: string };
export type SnapshotAmonia = { id: string; loteId: string; motor: string; versaoMotor: string; situacao: string; instante: string;
  contextoRevisao: ContextoInventario; documento: DocumentoAgricola; subexecucoes?: SubexecucaoAmonia[];
  erro?: { codigo: string; mensagem: string }; resultado?: { totalKgNh3Ha: number; totalKgNh3Talhao: number; porToneladaKgNh3: number;
    componentes: { fertilizantesMineraisKgNh3Ha: number; manureKgNh3Ha: number; vinhacaKgNh3Ha: number }; alertas: string[] };
  adaptacao: { areaHa: number; producaoTon: number; versaoAdaptador: string; catalogoFertilizantesVersao: string; phOrigem: string;
    entrada: { contexto: { phSolo: number; condicaoClimatica: string } | null } };
  aplicacoesNormalizadas: { entradaId: string; talhaoId?: string; areaAtividadeHa?: number; tipo: string; fonte: string; origemComposicao?: string; origemTeorN?: string; unidadeTeorN: string; conversao: string; valores: Record<string, number> }[] };
export type SubexecucaoAmonia = { etapaId: string | null; talhaoId: string | null; situacao: string; erro: string | null;
  adaptacao: Omit<SnapshotAmonia["adaptacao"], "producaoTon"> & { producaoTon: number | null };
  resultado: (Omit<NonNullable<SnapshotAmonia["resultado"]>, "porToneladaKgNh3"> & { porToneladaKgNh3: number | null }) | null };
export type PreviaRevisao = { revisaoId: string; revisaoVersao: number; resumoCiclos: { id: string; numero: number; nome: string; estado: keyof typeof estadosCiclo }[];
  motores: { cicloId: string; cicloNumero: number; cicloNome: string; motor: string; situacao: string; motivo?: string; orientacao?: string; snapshotAtual?: SnapshotAmonia }[];
  contribuicoes: { id: string; cicloId: string; snapshotId: string; codigoFluxo: string; quantidadeAbsoluta: number; unidade: string; mapeamento: string; baseTemporal: string }[];
  capacidadesNaoIntegradas: string[]; bloqueiosPublicacao: string[] };
export const ciclosApi = {
  previa: (token: string, revisaoId: string) => solicitar<PreviaRevisao>(token, `/revisoes/${revisaoId}/previa`),
  concluir: (token: string, id: string, comando: Comando & { revisaoVersaoEsperada: number }) => solicitar<{ ciclo: Ciclo; lote: { id: string } }>(token, `/ciclos/${id}/conclusao`, "POST", comando),
  listar: (token: string, revisaoId: string) => solicitar<{ revisaoVersao: number; ciclos: Ciclo[] }>(token, `/revisoes/${revisaoId}/ciclos`),
  criar: (token: string, revisaoId: string, comando: Comando) => solicitar<Ciclo>(token, `/revisoes/${revisaoId}/ciclos`, "POST", comando),
  obter: (token: string, id: string) => solicitar<Ciclo>(token, `/ciclos/${id}`),
  salvar: (token: string, id: string, comando: SalvarCiclo) => solicitar<Ciclo>(token, `/ciclos/${id}/documento`, "PUT", comando),
  retomar: (token: string, id: string, comando: Comando & { subsecao: string }) => solicitar<PontoRetomada>(token, `/ciclos/${id}/retomada`, "PUT", comando),
  copiar: (token: string, id: string, comando: Comando & { origemCicloId: string; origemVersaoEsperada: number; etapaId: string }) => solicitar<Ciclo>(token, `/ciclos/${id}/copiar-etapa`, "POST", comando),
};
