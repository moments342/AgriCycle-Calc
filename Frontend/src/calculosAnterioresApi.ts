import { solicitar } from "./trabalhoApi";

export type DadosHistoricos = { [campo: string]: unknown };
export type RegistroAnterior = { id: string; fazendaNome: string; talhaoNome: string; dataReferencia: string;
  tipoCalculo: string; estado: string; status: string; origemIdentificacao: string; podeExecutar: boolean; orientacao: string };
export type ExecucaoAnterior = { id: string; origem: string; tipoCalculo: string; criadoEm: string; motivo?: string;
  contexto: DadosHistoricos; entrada: DadosHistoricos | null; entradaEfetiva?: DadosHistoricos; resultado: DadosHistoricos | null; numero?: string; ativoNoLegado?: boolean;
  identificacao?: { fazendaNome: string; talhaoNome: string } };
export type CalculoAnterior = { registro: RegistroAnterior; entradaSalva: DadosHistoricos | null; historico: ExecucaoAnterior[]; versao: number };
export type NovaExecucaoAnterior = { versaoEsperada: number; chaveIdempotente: string; motivo: string; entrada: DadosHistoricos; tipoEsperado: string; aplicacoesConferidas: boolean;
  contexto: { areaHa: string; producaoTon: string; cultura: string; dataInicial: string; dataFinal: string; fonte?: string } };
const base = "/calculos-anteriores";
export const calculosAnterioresApi = {
  listar: (token: string) => solicitar<RegistroAnterior[]>(token, base),
  consultar: (token: string, id: string) => solicitar<CalculoAnterior>(token, `${base}/${encodeURIComponent(id)}`),
  executar: (token: string, id: string, comando: NovaExecucaoAnterior) => solicitar<CalculoAnterior>(token, `${base}/${encodeURIComponent(id)}/execucoes`, "POST", comando),
};

export const tiposAnteriores: Record<string, string> = {
  AMONIA_BR: "Amônia", CO2_FOSSIL: "CO₂ fóssil", CARBON_UPTAKE: "Captura de carbono", BIOMASSA_QUEIMADA: "Biomassa queimada",
  FOSFORO_AGUA: "Fósforo na água", LUC_BRLUC: "Mudança de uso da terra", METAIS_PESADOS: "Metais pesados", N2O_AR: "N₂O no ar",
  NITRATE_LEACHING: "Lixiviação de nitrato", NO2: "NO₂", OPERACOES_AGRICOLAS: "Operações agrícolas", PESTICIDAS_PESTLCI: "Pesticidas · PestLCI", RESIDUOS_SOLIDOS: "Resíduos sólidos",
};
export const situacoesAnteriores: Record<string, string> = { RASCUNHO: "Rascunho", CALCULADO: "Resultado salvo", DADO_DECLARADO: "Dado declarado", PRONTO_PARA_CALCULO: "Entrada salva", ERRO: "Cálculo com erro" };
