import { expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import type { TipoEtapaDisponivel } from "../src/ciclosApi";
import { abrirInventarioDaEquipe, abrirInventarioPelaFazenda } from "./percurso";

export const backend = "http://127.0.0.1:18081";
export const etapas: [TipoEtapaDisponivel, string][] = [
  ["CORRECAO_SOLO", "Correção do solo"], ["PLANTIO", "Plantio / semeadura"], ["FERTILIZACAO_BASE", "Fertilização de base"],
  ["FERTILIZACAO_COBERTURA", "Fertilização de cobertura"], ["IRRIGACAO", "Irrigação"], ["DEFENSIVOS", "Defensivos agrícolas"],
];

export async function preparar(request: APIRequestContext, distribuida: boolean, nome = "Safra dos insumos", nomeProjeto = "Produtos por etapa") {
  async function post(path: string, data: unknown, token?: string) {
    const resposta = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(resposta.ok(), await resposta.text()).toBeTruthy(); return resposta.json();
  }
  const email = `produtos-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente de insumos", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const projeto = await post("/api/trabalho/projetos", { nome: nomeProjeto, ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda dos insumos", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: distribuida ? [{ nome: "Norte", area: "10" }] : [], ...cmd(1) }, token);
  const ids: string[] = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome, dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: distribuida ? "COM_TALHOES" : "SEM_TALHOES", talhaoIds: ids, condicaoClimatica: "WARM", ...cmd(1) }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, nome: "Ciclo dos insumos", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"), talhaoIds: ids,
    areasTalhoes: ids.map(talhaoId => ({ talhaoId, area: medida("2", "ha") })),
    etapas: etapas.map(([tipo, nome]) => ({ id: randomUUID(), tipo, nome, declaracao: "INFORMADO", fonte: { modo: distribuida ? "DISTRIBUIDA" : "CONSOLIDADA", talhaoIds: ids }, entradas: [], recortes: ids.map(talhaoId => ({ talhaoId, declaracao: "INFORMADO", entradas: [] })) })) };
  const headers = { Authorization: `Bearer ${token}` };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  return { email, nomeProjeto, token, admin: admin.token, inventario, ciclo, headers, ler: async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json() };
}

export async function abrir(page: Page, nome = "Safra dos insumos", emailResponsavel?: string) {
  if (emailResponsavel) await abrirInventarioDaEquipe(page, emailResponsavel, nome);
  else await abrirInventarioPelaFazenda(page, nome);
  await page.getByRole("button", { name: `${emailResponsavel ? "Consultar Ciclo" : "Retomar preenchimento do Ciclo"} 1`, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
}
