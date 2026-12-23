import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
const backend = "http://127.0.0.1:18081";

async function sessao(request: APIRequestContext, page: Page) {
  const email = `cliente-${randomUUID()}@agricycle.local`;
  const admin = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } })).json();
  expect((await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${admin.token}` }, data: { nome: "Assistente", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } })).ok()).toBeTruthy();
  const temporaria = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } })).json();
  expect((await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${temporaria.token}` }, data: { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" } })).ok()).toBeTruthy();
  const { token } = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Definitiva123!" } })).json();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  return { Authorization: `Bearer ${token}` };
}

test("entrada sem os textos retirados pelo cliente", async ({ page }, info) => {
  await page.goto("/");
  await expect(page.getByRole("button", { name: "Entrar", exact: true })).toBeVisible();
  await expect(page.locator(".login-landscape")).toHaveText("");
  await expect(page.getByText("Gestão ambiental agrícola", { exact: true })).toHaveCount(0);
  await page.screenshot({ path: info.outputPath("entrada.png"), fullPage: true });
});

test("cadastro, visão geral, culturas, edição e clima fixo", async ({ page, request }, info) => {
  const headers = await sessao(request, page);
  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Meus projetos", exact: true })).toBeVisible();
  await expect(page.getByRole("region", { name: "Inventários", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Novo projeto", exact: true }).click();
  await page.getByLabel("Nome do projeto", { exact: true }).fill("Projeto do cliente");
  await page.getByRole("button", { name: "Criar projeto", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar Fazenda", exact: true }).click();
  await page.getByLabel("Nome da Fazenda", { exact: true }).fill("Fazenda do cliente");
  await page.getByLabel("Área total (ha)", { exact: true }).fill("10");
  await page.getByLabel("Área produtiva (ha)", { exact: true }).fill("8");
  await page.getByLabel("Estado (UF)", { exact: true }).selectOption("MS");
  await page.getByLabel("Buscar município (opcional)", { exact: true }).fill("Dourados");
  await page.getByLabel("Município", { exact: true }).selectOption("5003702");
  await page.getByLabel("Número de Talhões", { exact: true }).fill("2");
  for (const [indice, nome, area] of [[1, "Norte", "0.1"], [2, "Sul", "0.2"]]) {
    await page.getByLabel(`Nome do Talhão ${indice}`, { exact: true }).fill(String(nome));
    await page.getByLabel(`Área do Talhão ${indice} (ha)`, { exact: true }).fill(String(area));
  }
  await expect(page.getByRole("status")).toContainText("Soma das áreas dos Talhões: 0,3 ha");
  await page.screenshot({ path: info.outputPath("cadastro-fazenda.png"), fullPage: true });
  await page.getByRole("button", { name: "Cadastrar Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Inventário do cliente");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  await expect(page.getByRole("combobox", { name: /Condição climática/ })).toHaveCount(0);
  await expect(page.getByText("Ver fatores regionais PestLCI", { exact: true })).toHaveCount(0);
  await page.getByRole("radio", { name: "Por Talhão", exact: true }).check();
  await page.getByRole("checkbox", { name: "Norte · 0,1 ha", exact: true }).check();
  await page.getByRole("button", { name: "Usar fatores personalizados", exact: true }).click();
  const argila = page.getByRole("region", { name: "Teor de argila da Revisão", exact: true });
  await argila.getByRole("checkbox", { name: "Personalizar teor de argila", exact: true }).check();
  await argila.getByLabel("Teor de argila", { exact: true }).fill("40");
  await expect(argila.getByRole("heading", { name: "Carbono orgânico do solo", exact: true })).toBeVisible();
  await expect(argila.getByText("Ajuste guardado de teor de argila", { exact: true })).toHaveCount(0);
  await argila.getByRole("button", { name: "Voltar ao valor default", exact: true }).click();
  const resposta = page.waitForResponse(r => r.url().endsWith("/inventarios") && r.request().method() === "POST");
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  const inv = await (await resposta).json();
  expect(inv.revisao.contexto.condicaoClimatica).toBe("WARM");
  await expect(page.getByRole("heading", { name: "Visão geral do Inventário", exact: true })).toBeVisible();
  await expect(page.getByRole("region", { name: "Talhões do Inventário", exact: true })).toContainText("Norte");
  await page.screenshot({ path: info.outputPath("visao-geral.png"), fullPage: true });
  await page.getByRole("button", { name: "Ver ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: "Iniciar ciclo de verão", exact: true }).click();
  await expect(page.getByLabel("Cultura", { exact: true })).toBeVisible();
  const opcoes = await page.getByLabel("Cultura", { exact: true }).locator("option").allTextContents();
  expect(opcoes.slice(1, 4)).toEqual(["Soja", "Milho", "Sorgo"]);
  expect(opcoes.slice(4)).toEqual([...opcoes.slice(4)].sort((a, b) => a.localeCompare(b, "pt-BR", { sensitivity: "base" })));
  const revisaoAntesDaEdicao = (await (await request.get(`${backend}/api/trabalho/inventarios/${inv.id}`, { headers })).json()).revisao;
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Editar Fazenda", exact: true }).click();
  await page.getByLabel("Nome da Fazenda", { exact: true }).fill("Fazenda atualizada");
  await page.getByLabel("Área produtiva (ha)", { exact: true }).fill("9");
  await page.getByRole("button", { name: "Salvar Fazenda", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Fazenda atualizada", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Adicionar Talhão", exact: true }).click();
  await page.getByLabel("Nome do Talhão", { exact: true }).fill("Leste");
  await page.getByLabel("Área do Talhão (ha)", { exact: true }).fill("1");
  await page.getByRole("button", { name: "Cadastrar Talhão", exact: true }).click();
  await page.getByRole("button", { name: "Editar Talhão Leste", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await page.getByLabel("Nome do Talhão", { exact: true }).fill("Leste atualizado");
  await page.screenshot({ path: info.outputPath("edicao-talhao.png"), fullPage: true });
  await page.getByRole("button", { name: "Salvar Talhão", exact: true }).click();
  await expect(page.getByRole("button", { name: "Editar Talhão Leste atualizado", exact: true })).toBeVisible();
  expect((await (await request.get(`${backend}/api/trabalho/inventarios/${inv.id}`, { headers })).json()).revisao).toEqual(revisaoAntesDaEdicao);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("navigation", { name: "Localização", exact: true }).getByRole("button", { name: "Projeto do cliente", exact: true }).click();
  await page.screenshot({ path: info.outputPath("projeto-fazendas.png"), fullPage: true });
  await page.getByRole("button", { name: "Novo inventário em Fazenda atualizada", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Novo inventário", exact: true })).toBeVisible();
  await expect(page.locator(".mt-form-context")).toContainText("Fazenda atualizada");
});
