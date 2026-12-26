import { enviarPedido, mensagemDaResposta, lerResposta } from "./mensagensHttp";
import type {
  CadastroEmissao,
  Cultura,
  EntradaResponse,
  Fazenda,
  IndicadorPeriodo,
  VisaoGeralAdmin,
  Talhao,
  Usuario,
} from "./types";
import type { EntradaAmoniaRequest } from "./amoniaIntake";
import type { EntradaBiomassaQueimadaRequest } from "./biomassaQueimadaIntake";
import type { EntradaCarbonUptakeRequest } from "./carbonUptakeIntake";
import type { EntradaCo2FossilRequest } from "./co2FossilIntake";
import type { EntradaFosforoAguaRequest } from "./fosforoAguaIntake";
import type { EntradaLucBrlucRequest } from "./lucBrlucIntake";
import type { EntradaMetaisPesadosRequest } from "./metaisPesadosIntake";
import type { EntradaN2OArRequest } from "./n2oArIntake";
import type { EntradaNitrateLeachingRequest } from "./nitrateLeachingIntake";
import type { EntradaNo2Request } from "./no2Intake";
import type { EntradaOperacoesAgricolasRequest } from "./operacoesAgricolasIntake";
import type { EntradaPesticidasPestLciRequest } from "./pesticidasPestLciIntake";
import type { EntradaResiduosSolidosRequest } from "./residuosSolidosIntake";
import type { ComposicaoFertilizante } from "./fertilizantesCatalog";

const API_HOST = import.meta.env.VITE_API_HOST;

export const API_URL = import.meta.env.VITE_API_URL ?? (API_HOST ? `https://${API_HOST}` : "http://localhost:8080");

async function request<T>(path: string, options: RequestInit & { token?: string } = {}): Promise<T> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (options.token) headers.set("Authorization", `Bearer ${options.token}`);
  const response = await enviarPedido(`${API_URL}${path}`, { ...options, headers });
  if (!response.ok) {
    throw new Error(await mensagemDaResposta(response));
  }
  if (response.status === 204) return undefined as T;
  return lerResposta<T>(response);
}

export const api = {
  entrar: (email: string, senha: string) =>
    request<EntradaResponse>("/api/autenticacao/entrar", {
      method: "POST",
      body: JSON.stringify({ email, senha }),
    }),
  sessao: (token: string) => request<Usuario>("/api/autenticacao/sessao", { token }),
  sair: (token: string) => request<void>("/api/autenticacao/sair", { method: "POST", token }),
  trocarSenha: (token: string, senhaAtual: string, novaSenha: string) =>
    request<Usuario>("/api/autenticacao/trocar-senha-temporaria", {
      method: "POST",
      token,
      body: JSON.stringify({ senhaAtual, novaSenha }),
    }),
  visaoGeralAdmin: (token: string) => request<VisaoGeralAdmin>("/api/admin/visao-geral", { token }),
  listarUsuarios: (token: string) => request<Usuario[]>("/api/admin/usuarios", { token }),
  criarUsuario: (token: string, input: { nome: string; email: string; senhaTemporaria: string; papel: string }) =>
    request<Usuario>("/api/admin/usuarios", { method: "POST", token, body: JSON.stringify(input) }),
  atualizarUsuario: (token: string, id: string, input: Pick<Usuario, "papel" | "status"> & Partial<Pick<Usuario, "nome" | "email">>) =>
    request<Usuario>(`/api/admin/usuarios/${id}`, { method: "PUT", token, body: JSON.stringify(input) }),
  redefinirSenhaTemporaria: (token: string, id: string, senhaTemporaria: string) =>
    request<Usuario>(`/api/admin/usuarios/${id}/senha-temporaria`, { method: "POST", token, body: JSON.stringify({ senhaTemporaria }) }),
  listarCulturas: (token: string) => request<Cultura[]>("/api/culturas", { token }),
  listarFertilizantes: (token: string) => request<ComposicaoFertilizante[]>("/api/fertilizantes", { token }),
  listarFazendas: (token: string) => request<Fazenda[]>("/api/fazendas", { token }),
  criarFazenda: (token: string, input: Omit<Fazenda, "id" | "status">) =>
    request<Fazenda>("/api/fazendas", { method: "POST", token, body: JSON.stringify(input) }),
  atualizarFazenda: (token: string, id: string, input: Omit<Fazenda, "id" | "status">) =>
    request<Fazenda>(`/api/fazendas/${id}`, { method: "PUT", token, body: JSON.stringify(input) }),
  listarTalhoes: (token: string, fazendaId: string) => request<Talhao[]>(`/api/fazendas/${fazendaId}/talhoes`, { token }),
  criarTalhao: (token: string, fazendaId: string, input: { nome: string; hectares: number; culturaId: string }) =>
    request<Talhao>(`/api/fazendas/${fazendaId}/talhoes`, { method: "POST", token, body: JSON.stringify(input) }),
  listarCadastros: (token: string) => request<CadastroEmissao[]>("/api/emissoes/cadastros", { token }),
  criarCadastro: (token: string, input: { talhaoId: string; dataReferencia: string }) =>
    request<CadastroEmissao>("/api/emissoes/cadastros", { method: "POST", token, body: JSON.stringify(input) }),
  salvarEntradaAmonia: (token: string, id: string, entrada: EntradaAmoniaRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-amonia`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaCarbonUptake: (token: string, id: string, entrada: EntradaCarbonUptakeRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-carbon-uptake`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaCo2Fossil: (token: string, id: string, entrada: EntradaCo2FossilRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-co2-fossil`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaBiomassaQueimada: (token: string, id: string, entrada: EntradaBiomassaQueimadaRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-biomassa-queimada`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaFosforoAgua: (token: string, id: string, entrada: EntradaFosforoAguaRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-fosforo-agua`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaLucBrluc: (token: string, id: string, entrada: EntradaLucBrlucRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-luc-brluc`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaMetaisPesados: (token: string, id: string, entrada: EntradaMetaisPesadosRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-metais-pesados`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaN2OAr: (token: string, id: string, entrada: EntradaN2OArRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-n2o-ar`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaNitrateLeaching: (token: string, id: string, entrada: EntradaNitrateLeachingRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-nitrate-leaching`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaNo2: (token: string, id: string, entrada: EntradaNo2Request) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-no2`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaPesticidasPestLci: (token: string, id: string, entrada: EntradaPesticidasPestLciRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-pesticidas-pestlci`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaOperacoesAgricolas: (token: string, id: string, entrada: EntradaOperacoesAgricolasRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-operacoes-agricolas`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarEntradaResiduosSolidos: (token: string, id: string, entrada: EntradaResiduosSolidosRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/entrada-residuos-solidos`, {
      method: "PUT",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularAmonia: (token: string, id: string, entrada: EntradaAmoniaRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-amonia`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularCarbonUptake: (token: string, id: string, entrada: EntradaCarbonUptakeRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-carbon-uptake`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularCo2Fossil: (token: string, id: string, entrada: EntradaCo2FossilRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-co2-fossil`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularBiomassaQueimada: (token: string, id: string, entrada: EntradaBiomassaQueimadaRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-biomassa-queimada`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularFosforoAgua: (token: string, id: string, entrada: EntradaFosforoAguaRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-fosforo-agua`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularLucBrluc: (token: string, id: string, entrada: EntradaLucBrlucRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-luc-brluc`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularMetaisPesados: (token: string, id: string, entrada: EntradaMetaisPesadosRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-metais-pesados`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularN2OAr: (token: string, id: string, entrada: EntradaN2OArRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-n2o-ar`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularNitrateLeaching: (token: string, id: string, entrada: EntradaNitrateLeachingRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-nitrate-leaching`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularNo2: (token: string, id: string, entrada: EntradaNo2Request) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-no2`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularPesticidasPestLci: (token: string, id: string, entrada: EntradaPesticidasPestLciRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-pesticidas-pestlci`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  salvarECalcularOperacoesAgricolas: (token: string, id: string, entrada: EntradaOperacoesAgricolasRequest) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular-operacoes-agricolas`, {
      method: "POST",
      token,
      body: JSON.stringify(entrada),
    }),
  calcular: (token: string, id: string) =>
    request<CadastroEmissao>(`/api/emissoes/cadastros/${id}/calcular`, { method: "POST", token, body: JSON.stringify({}) }),
  dashboardSemestral: (token: string) => request<IndicadorPeriodo[]>("/api/dashboards/semestral", { token }),
  dashboardAnual: (token: string) => request<IndicadorPeriodo[]>("/api/dashboards/anual", { token }),
};
