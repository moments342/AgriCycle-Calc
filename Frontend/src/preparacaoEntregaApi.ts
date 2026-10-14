import { solicitar, type Comando } from "./trabalhoApi";
import type { ContribuicaoCiclo } from "./ciclosApi";

export type ValoresEntrega = Record<string, string | number | null>;
export type DadosEntrega = Record<string, ValoresEntrega>;
export function campoPreparacaoAtivo(grupo: string, codigo: string) {
  return !((grupo === "metadados" && (codigo === "fonte" || codigo === "referencias")) || (grupo === "qualidade" && codigo === "fonte"));
}
export type CampoEntrega = { grupo: string; codigo: string; rotulo: string; tipo: "texto" | "nota" | "decimal" };
export type PreparacaoEntregaDados = {
  revisaoId: string; revisaoVersao: number; schemaVersao: number; dados: DadosEntrega;
  autorId?: string; autorNome?: string; atualizadoEm?: string; campos: CampoEntrega[]; metadadosCompletos: boolean; preparacaoCompleta: boolean;
  qualidades: { chave: string; dados: ValoresEntrega; autorId: string; autorNome?: string; atualizadoEm: string; atual: boolean; contribuicao: ContribuicaoCiclo }[];
  pendencias: { campo: string; grupo: string; mensagem: string; secao: string; contribuicaoId?: string }[];
};
export const preparacaoEntregaApi = {
  obter: (token: string, id: string) => solicitar<PreparacaoEntregaDados>(token, `/revisoes/${id}/preparacao-entrega`),
  salvarMetadados: (token: string, id: string, comando: Comando & { dados: DadosEntrega }) => solicitar<PreparacaoEntregaDados>(token, `/revisoes/${id}/preparacao-entrega`, "PUT", comando),
  salvarQualidade: (token: string, id: string, fluxo: string, comando: Comando & { dados: ValoresEntrega }) => solicitar<PreparacaoEntregaDados>(token, `/revisoes/${id}/qualidade/${fluxo}`, "PUT", comando),
};
