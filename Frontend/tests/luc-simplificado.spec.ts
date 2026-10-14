import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { selecionarGrupoAmbiental } from "./percurso";
const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });
async function post(request: APIRequestContext, caminho: string, data: unknown, token?: string) {
  const r = await request.post(backend + caminho, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
}
async function preparar(request: APIRequestContext, zero = false) {
  const email = `luc60-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente LUC", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temp = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temp.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Projeto LUC 60", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda LUC 60", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const nomeInv = `Inventário LUC 60 ${randomUUID().slice(0, 8)}`;
  const inv = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: nomeInv, dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const ciclo = await post(request, `/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, nome: "LUC sem citação", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("2", "ha"), producao: medida("6", "t"),
    contextoCarbono: { lucBrluc: { taxa: medida(zero ? "0" : "1.25", "tCO2/ha/ano"), ...(zero ? {} : { periodoBrluc: "2000–2020", produtoAgricola: "Milho" }) } } };
  const headers = { Authorization: `Bearer ${token}` };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy(); return { token, ciclo, inv, headers, nomeInv, admin: admin.token };
}

test("taxa externa visível sem citação, pendência com foco, ajuda acessível e resultado anual", async ({ page, request }, info) => {
  const { token, ciclo, headers, nomeInv } = await preparar(request);
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/"); await page.getByRole("button", { name: `Abrir inventário ${nomeInv}`, exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const luc = page.getByRole("article", { name: "Mudança de uso da terra", exact: true });
  await expect(luc.getByRole("button", { name: "Preencher Fonte da taxa anual de LUC", exact: true })).toHaveCount(0);
  await luc.getByRole("button", { name: "Preencher Geografia da referência BRLUC", exact: true }).click();
  await expect(page.getByLabel("Geografia da referência BRLUC", { exact: true })).toBeFocused();
  await expect(page.getByLabel("Fonte da taxa anual de LUC", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).toHaveCount(0);
  const ajuda = page.getByRole("button", { name: "Ajuda sobre Taxa externa de mudança de uso da terra", exact: true });
  await ajuda.focus(); await page.keyboard.press("Enter");
  await expect(page.getByRole("region", { name: "Ajuda: Taxa externa de mudança de uso da terra", exact: true })).toContainText("Zero");
  await page.keyboard.press("Escape"); await expect(ajuda).toBeFocused();
  await ajuda.click(); await page.getByRole("button", { name: "Fechar ajuda", exact: true }).click(); await expect(ajuda).toBeFocused();
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual([]);
  await page.getByLabel("Geografia da referência BRLUC", { exact: true }).fill("Mato Grosso");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(luc.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click(); await page.reload();
  await page.getByRole("button", { name: `Abrir inventário ${nomeInv}`, exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
  await expect(page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true })).toHaveValue("1,25");
  await page.getByRole("region", { name: "Dados de Carbono do Ciclo", exact: true }).screenshot({ path: info.outputPath("luc-formulario.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click(); await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo 1 concluído", exact: true })).toBeVisible();
  const resultado = page.getByRole("article", { name: /^Mudança de uso da terra · Ciclo 1 · Atual$/ });
  await expect(resultado.locator(".mt-result-number")).toHaveText("2.500,000000 kg CO₂/ano");
  await expect(resultado).not.toContainText("Fonte pendente");
  await resultado.screenshot({ path: info.outputPath("luc-resultado.png") });
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  expect(lotes[0].snapshots.find((s: { motor: string }) => s.motor === "LUC_BRLUC").resultado.co2LucKgTalhaoAno).toBe(2500);
});

test("zero sem metadados conserva consulta e ajuda em somente leitura", async ({ page, request }, info) => {
  const { token, admin, ciclo, inv, headers, nomeInv } = await preparar(request, true);
  const revisao = await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}`, { headers })).json();
  await post(request, `/api/trabalho/ciclos/${ciclo.id}/conclusao`, { versaoEsperada: 2, revisaoVersaoEsperada: revisao.versao, chaveIdempotente: randomUUID() }, token);
  const antes = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  const historico = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  expect(historico[0].snapshots.find((s: { motor: string }) => s.motor === "LUC_BRLUC").resultado.co2LucKgTalhaoAno).toBe(0);
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), admin);
  await page.goto("/");
  await page.getByRole("button", { name: `Abrir inventário ${nomeInv}`, exact: true }).click();
  await page.getByRole("button", { name: "Consultar Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
  await expect(page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true })).toBeDisabled();
  const ajuda = page.getByRole("button", { name: "Ajuda sobre Taxa externa de mudança de uso da terra", exact: true });
  await expect(ajuda).toBeEnabled(); await ajuda.focus(); await page.keyboard.press("Space"); await page.keyboard.press("Escape"); await expect(ajuda).toBeFocused();
  await ajuda.tap(); await expect(page.getByRole("region", { name: "Ajuda: Taxa externa de mudança de uso da terra", exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("luc-somente-leitura.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json()).toEqual(antes);
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual(historico);
});
