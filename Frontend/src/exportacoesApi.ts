import { API_URL } from "./api";
import { ErroTrabalho, solicitar, type Comando } from "./trabalhoApi";
import { enviarPedido, mensagemDaResposta } from "./mensagensHttp";

export type Exportacao = { id: string; revisaoId: string; revisaoNumero: number; criadoEm: string; autorNome: string;
  escopo: string; selecao: string | null; selecaoNome?: string; modulos: string[]; perfil: string; snapshotSha256: string;
  arquivos: Partial<Record<"ICV" | "PDF", { sha256: string; bytes: number }>> };
export type PreparacaoExportacao = { revisaoId: string; versaoEsperada: number; podeGerar: boolean; pendencias: string[]; modulos: string[];
  ciclos: { id: string; numero: number; documento: { nome: string; culturaCodigo: string; areasTalhoes?: { talhaoId: string }[] } }[] };
export type GerarExportacao = Comando & { revisaoId: string; escopo: string; selecao?: string; modulos: string[]; perfil: string };
export const exportacoesApi = {
  preparacao: (token: string, id: string) => solicitar<PreparacaoExportacao>(token, `/revisoes/${id}/exportacoes/preparacao`),
  listar: (token: string, id: string) => solicitar<Exportacao[]>(token, `/inventarios/${id}/exportacoes`),
  gerar: (token: string, id: string, dados: GerarExportacao) => solicitar<Exportacao>(token, `/inventarios/${id}/exportacoes`, "POST", dados),
  async baixar(token: string, id: string, tipo: "ICV" | "PDF") {
    const resposta = await enviarPedido(`${API_URL}/api/trabalho/exportacoes/${id}/arquivos/${tipo}`, { headers: { Authorization: `Bearer ${token}` } });
    if (!resposta.ok) throw new ErroTrabalho(resposta.status, await mensagemDaResposta(resposta));
    const arquivo = await resposta.blob();
    const url = URL.createObjectURL(arquivo), link = document.createElement("a");
    link.href = url; link.download = `agricycle-${id}.${tipo === "PDF" ? "pdf" : "zip"}`;
    document.body.appendChild(link); link.click(); link.remove(); setTimeout(() => URL.revokeObjectURL(url), 30_000);
  },
};
