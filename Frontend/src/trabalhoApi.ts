import { API_URL } from "./api";
import { enviarPedido, mensagemDaResposta, lerResposta } from "./mensagensHttp";

export type Projeto = { id: string; responsavelId: string; nome: string; arquivado: boolean; versao: number; bloqueadoParaEdicao: boolean };
export type EventoAuditoria = { id: string; agregadoId: string; acao: string; atorId: string; atorNome: string; instante: string;
  versaoAnterior: number; versaoPosterior: number; dados: Record<string, unknown> };
export type Regiao = { id: string; nome: string; nivel: string; nomeCanonico: string; versaoCatalogo: string };
export type Municipio = { id: string; nome: string; uf: string; estado: string; codigoUf: string;
  mesorregiao: string; codigoMesorregiao: string; microrregiao: string; codigoMicrorregiao: string;
  observacao: string; regiaoId: string; versaoCatalogo: string };
export type TalhaoTrabalho = { id: string; fazendaId: string; nome: string; area: string; versao: number };
export type FazendaTrabalho = { id: string; projetoId: string; nome: string; produtor: string | null; areaTotal: string;
  areaProdutiva: string; municipio?: Municipio | null; regiao: Regiao; arquivado: boolean; versao: number; talhoes: TalhaoTrabalho[]; bloqueadoParaEdicao: boolean };
export function localizacaoFazenda(fazenda: Pick<FazendaTrabalho, "municipio" | "regiao">) {
  return fazenda.municipio ? `${fazenda.municipio.nome} / ${fazenda.municipio.uf}` : `Município não informado · ${fazenda.regiao.nome} (região anterior)`;
}
export type Comando = { chaveIdempotente: string; versaoEsperada: number };
export type ComparacaoContexto = { versaoEsperada: number; comparacao: string; anterior: ContextoInventario; proposto: ContextoInventario;
  diferencas: { campo: string; anterior: unknown; proposto: unknown }[]; ciclosReabertura: string[] };
export type Clima = "COOL" | "TEMPERATE" | "WARM";
export type DadoAmbiental = { valor: string; unidade: string; fonte?: string };
export type PersonalizacaoFatores = { ativo: boolean; campos: string[]; camposConvertidos?: string[] };
export type Solo = { ph?: string; phNecessario?: string; fonte?: string; personalizacao?: PersonalizacaoFatores; personalizacaoNitrogenio?: PersonalizacaoFatores; dadosNecessarios?: Partial<Record<"teorArgilaPercentual" | "carbonoOrganicoSolo", DadoAmbiental>>; teorArgilaPercentual?: DadoAmbiental; carbonoOrganicoSolo?: DadoAmbiental };
export type ContextoInventario = { fazenda: Omit<FazendaTrabalho, "talhoes" | "bloqueadoParaEdicao">; talhoes: (TalhaoTrabalho & { solo?: Solo | null })[];
  solo?: Solo | null; precipitacao?: DadoAmbiental | null; personalizacaoPrecipitacao?: PersonalizacaoFatores; precipitacaoNecessaria?: DadoAmbiental;
  fatoresRegionais: Record<string, string>; condicaoClimatica: Clima | null; origemClima: string; versaoRegional: string; origemFatores: string;
  referenciaResiduos?: { versao: string; fonte: string };
  catalogos: { culturas: { dados: { codigo: string; nome: string; perfilFcr?: string | null; perfil_fcr?: string | null; parametrosFcr?: { fracaoMateriaSeca?: string | number } }[] }; fertilizantes?: { dados: { nome: string; fracaoNitrogenio: number; fracaoP2o5: number; fracaoK2o: number; fonte: string }[]; versao: string } } };
export type Inventario = { id: string; fazendaId: string; projetoId: string; nome: string; arquivado: boolean; versao: number; bloqueadoParaEdicao: boolean;
  rascunhoAtivoId: string | null; revisaoOficialId: string | null;
  revisao: { id: string; inventarioId: string; numero: number; schemaVersao?: number; estado: string; nome: string; dataInicial: string;
    dataFinal: string; modoTerritorial: "COM_TALHOES" | "SEM_TALHOES"; contexto: ContextoInventario; versao: number } };
export type NovoInventario = Comando & { nome: string; dataInicial: string; dataFinal: string;
  modoTerritorial: "COM_TALHOES" | "SEM_TALHOES"; talhaoIds: string[]; condicaoClimatica: Clima | null; solo?: Solo | null; solosTalhoes?: { talhaoId: string; solo: Solo }[]; precipitacao?: DadoAmbiental; personalizacaoPrecipitacao?: PersonalizacaoFatores; precipitacaoNecessaria?: DadoAmbiental };
export type NovaFazenda = Comando & { nome: string; produtor: string; areaTotal: string; areaProdutiva: string;
  municipioId: string; talhoes: { nome: string; area: string }[] };

export class ErroTrabalho extends Error {
  constructor(public status: number, mensagem: string) { super(mensagem); }
}

export async function solicitar<T>(token: string, path: string, method = "GET", data?: unknown): Promise<T> {
  const response = await enviarPedido(`${API_URL}/api/trabalho${path}`, {
    method, headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: data === undefined ? undefined : JSON.stringify(data),
  });
  if (!response.ok) {
    if (response.status === 401 || response.status === 403) {
      const sessao = await enviarPedido(`${API_URL}/api/autenticacao/sessao`, { headers: { Authorization: `Bearer ${token}` } }).catch(() => null);
      if (sessao?.status === 401 || sessao?.status === 403) window.dispatchEvent(new Event("agricycle-sessao-expirada"));
    }
    throw new ErroTrabalho(response.status, await mensagemDaResposta(response));
  }
  return lerResposta<T>(response);
}

export const trabalhoApi = {
  auditoria: (token: string, projetoId: string, agruparAutosaves = true) => solicitar<EventoAuditoria[]>(token, `/projetos/${projetoId}/auditoria?agruparAutosaves=${agruparAutosaves}`),
  personalizarContexto: (token: string, id: string, comando: Comando & { schemaVersao: number; precipitacao?: DadoAmbiental | null; personalizacaoPrecipitacao?: PersonalizacaoFatores; precipitacaoNecessaria?: DadoAmbiental; solo?: Solo; solosTalhoes?: { talhaoId: string; solo: Solo }[] }) => solicitar<Inventario["revisao"]>(token, `/revisoes/${id}/personalizacao`, "PUT", comando),
  migrarPersonalizacaoContexto: (token: string, id: string, comando: Comando) => solicitar<Inventario["revisao"]>(token, `/revisoes/${id}/migracao-personalizacao`, "POST", comando),
  compararContexto: (token: string, id: string, condicaoClimatica?: Clima) => solicitar<ComparacaoContexto>(token, `/revisoes/${id}/atualizacoes-contexto${condicaoClimatica ? `?condicaoClimatica=${condicaoClimatica}` : ""}`),
  adotarContexto: (token: string, id: string, comando: Comando & { comparacao: string; condicaoClimatica?: Clima }) => solicitar<Inventario["revisao"]>(token, `/revisoes/${id}/atualizacoes-contexto`, "POST", comando),
  arquivarProjeto: (token: string, id: string, comando: Comando & { arquivado: boolean; novoNome: string }) => solicitar<Projeto>(token, `/projetos/${id}/arquivamento`, "POST", comando),
  arquivarFazenda: (token: string, id: string, comando: Comando & { arquivado: boolean; novoNome: string }) => solicitar<FazendaTrabalho>(token, `/fazendas/${id}/arquivamento`, "POST", comando),
  arquivarInventario: (token: string, id: string, comando: Comando & { arquivado: boolean; novoNome: string }) => solicitar<Inventario>(token, `/inventarios/${id}/arquivamento`, "POST", comando),
  moverFazenda: (token: string, id: string, comando: Comando & { projetoDestinoId: string; versaoProjetoOrigem: number; versaoProjetoDestino: number }) => solicitar<FazendaTrabalho>(token, `/fazendas/${id}/movimentacao`, "POST", comando),
  editarTalhao: (token: string, fazendaId: string, id: string, comando: Comando & { nome: string; area: string; versaoFazenda: number }) => solicitar<FazendaTrabalho>(token, `/fazendas/${fazendaId}/talhoes/${id}`, "PUT", comando),
  excluirTalhao: (token: string, fazendaId: string, id: string, comando: Comando & { versaoFazenda: number }) => solicitar<FazendaTrabalho>(token, `/fazendas/${fazendaId}/talhoes/${id}/exclusao`, "POST", comando),
  inventarios: (token: string) => solicitar<Inventario[]>(token, "/inventarios"),
  inventario: (token: string, id: string) => solicitar<Inventario>(token, `/inventarios/${id}`),
  contexto: (token: string, fazendaId: string) => solicitar<ContextoInventario>(token, `/fazendas/${fazendaId}/contexto`),
  criarInventario: (token: string, fazendaId: string, comando: NovoInventario) => solicitar<Inventario>(token, `/fazendas/${fazendaId}/inventarios`, "POST", comando),
  projetos: (token: string) => solicitar<Projeto[]>(token, "/projetos"),
  projeto: (token: string, id: string) => solicitar<Projeto>(token, `/projetos/${id}`),
  criarProjeto: (token: string, comando: Comando & { nome: string }) => solicitar<Projeto>(token, "/projetos", "POST", comando),
  renomearProjeto: (token: string, id: string, comando: Comando & { nome: string }) => solicitar<Projeto>(token, `/projetos/${id}`, "PUT", comando),
  municipios: (token: string) => solicitar<Municipio[]>(token, "/municipios"),
  fazendas: (token: string, projetoId: string) => solicitar<FazendaTrabalho[]>(token, `/projetos/${projetoId}/fazendas`),
  fazenda: (token: string, id: string) => solicitar<FazendaTrabalho>(token, `/fazendas/${id}`),
  criarFazenda: (token: string, projetoId: string, comando: NovaFazenda) => solicitar<FazendaTrabalho>(token, `/projetos/${projetoId}/fazendas`, "POST", comando),
  editarFazenda: (token: string, id: string, comando: Comando & { nome: string; produtor: string; areaTotal: string; areaProdutiva: string; municipioId?: string }) => solicitar<FazendaTrabalho>(token, `/fazendas/${id}`, "PUT", comando),
  criarTalhao: (token: string, fazendaId: string, comando: Comando & { nome: string; area: string }) => solicitar<FazendaTrabalho>(token, `/fazendas/${fazendaId}/talhoes`, "POST", comando),
};
