import type { ContribuicaoCiclo } from "./ciclosApi";

export type ValoresEntrega = Record<string, string | number | null>;
export type DadosEntrega = Record<string, ValoresEntrega>;
export type CampoEntrega = { grupo: string; codigo: string; rotulo: string; tipo: "texto" | "nota" | "decimal" };
export type PreparacaoEntregaDados = {
  revisaoId: string; revisaoVersao: number; schemaVersao: number; dados: DadosEntrega;
  autorId?: string; autorNome?: string; atualizadoEm?: string; campos: CampoEntrega[]; metadadosCompletos: boolean; preparacaoCompleta: boolean;
  qualidades: { chave: string; dados: ValoresEntrega; autorId: string; autorNome?: string; atualizadoEm: string; atual: boolean; contribuicao: ContribuicaoCiclo }[];
  pendencias: { campo: string; grupo: string; mensagem: string; secao: string; contribuicaoId?: string }[];
};
