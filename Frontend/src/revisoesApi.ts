import { solicitar, type Comando, type Inventario, type Clima } from "./trabalhoApi";
import type { PreviaRevisao } from "./ciclosApi";
import type { PreparacaoEntregaDados } from "./preparacaoEntregaApi";

export type Revisao = Inventario["revisao"];
export type Prontidao = {
  revisaoId: string; revisaoVersao: number; versoesCiclos: Record<string, number>; pronta: boolean;
  checklist: { codigo: string; mensagem: string; atendido: boolean }[];
  bloqueios: { codigo: string; mensagem: string }[]; motivosPublicacao: string[];
  preparacaoCompleta: boolean; pendenciasEntrega: PreparacaoEntregaDados["pendencias"];
};
export type ResultadoFinalizado = { revisao: Revisao; resultados: PreviaRevisao; preparacaoEntrega: PreparacaoEntregaDados;
  finalizadaEm: string; autorNome: string; exportacaoDisponivel: boolean };
export type PreparacaoNovaRevisao = { dataInicial: string; dataFinal: string; modoTerritorial: "SEM_TALHOES" | "COM_TALHOES"; talhaoIds: string[]; condicaoClimatica: Clima | null };
export const estadosRevisao: Record<string, string> = { RASCUNHO: "Rascunho", FINALIZADA: "Finalizada", DESCARTADA: "Descartada" };
export const revisoesApi = {
  sincronizarCalculos: (token: string, id: string) => solicitar<number>(token, `/revisoes/${id}/sincronizar-calculos`, "POST"),
  obter: (token: string, id: string) => solicitar<Revisao>(token, `/revisoes/${id}`),
  listar: (token: string, id: string) => solicitar<Revisao[]>(token, `/inventarios/${id}/revisoes`),
  prontidao: (token: string, id: string) => solicitar<Prontidao>(token, `/revisoes/${id}/prontidao`),
  finalizar: (token: string, id: string, comando: Comando & { versoesCiclos: Record<string, number> }) => solicitar<ResultadoFinalizado>(token, `/revisoes/${id}/finalizacao`, "POST", comando),
  resultado: (token: string, id: string) => solicitar<ResultadoFinalizado>(token, `/revisoes/${id}/resultado-finalizado`),
  criar: (token: string, id: string, comando: Comando & { origemRevisaoId: string | null; preparacao?: PreparacaoNovaRevisao }) => solicitar<Inventario>(token, `/inventarios/${id}/revisoes`, "POST", comando),
  descartar: (token: string, id: string, comando: Comando & { inventarioVersaoEsperada: number }) => solicitar<Inventario>(token, `/revisoes/${id}/descarte`, "POST", comando),
  restaurar: (token: string, id: string, comando: Comando & { inventarioVersaoEsperada: number }) => solicitar<Inventario>(token, `/revisoes/${id}/restauracao`, "POST", comando),
};
