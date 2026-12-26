import { abrirInventarioDaEquipe, abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { abrirContextoInventario, executarAcaoInventario } from "./percurso";

const backend = "http://127.0.0.1:18081";
async function preparar(request: APIRequestContext, comCiclo = false, nome = "Safra 2026") {
  async function post(path: string, data: unknown, token?: string) {
    const r = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
  }
  const email = `inventario-b-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente do Inventário", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const projeto = await post("/api/trabalho/projetos", { nome: "Inventários agrícolas", ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda Casa Amarela", areaTotal: "100", areaProdutiva: "80", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], ...cmd(1) }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome, dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", ...cmd(1) }, token);
  if (comCiclo) {
    const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
    const r = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` }, data: { documento: { ...ciclo.documento, nome: "Milho · Segunda safra", culturaCodigo: "maize", dataInicial: "2026-06-01", dataFinal: "2026-12-31" }, sessaoEdicao: randomUUID(), ...cmd(1) } });
    expect(r.ok(), await r.text()).toBeTruthy();
  }
  return { email, token, inventario };
}
async function entrar(page: Page, email: string, senha = "Definitiva123!", inventario = "Safra 2026") {
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill(senha);
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, `${inventario}`);
}

test("variante B apresenta o Inventário vazio e navega sem alterar o documento", async ({ page, request }, info) => {
  const f = await preparar(request); await entrar(page, f.email);
  const alteracoes: string[] = [];
  page.on("request", r => { if (["POST", "PUT", "DELETE"].includes(r.method()) && r.url().includes("/api/trabalho/")) alteracoes.push(r.url()); });
  await expect(page.getByRole("heading", { name: "Safra 2026", exact: true })).toHaveCount(1);
  await expect(page.getByText("A primeira cultura começa aqui.", { exact: true })).toBeVisible();
  const navegacao = page.getByRole("navigation", { name: "Áreas do Inventário", exact: true });
  await expect(navegacao.getByRole("button")).toHaveCount(5);
  await expect(navegacao.getByRole("button", { name: "Ciclos produtivos", exact: true })).toHaveAttribute("aria-current", "page");
  const geometria = await page.locator(".mt-inventory-workspace").evaluate(el => {
    const nav = el.querySelector(".mt-inventory-sidebar")!.getBoundingClientRect(), content = el.querySelector(".mt-inventory-content")!.getBoundingClientRect();
    return { lateral: nav.right <= content.left + 1, acima: nav.bottom <= content.top + 1 };
  });
  expect(info.project.name === "desktop" ? geometria.lateral : geometria.acima).toBeTruthy();
  await page.screenshot({ path: info.outputPath("inventario-vazio.png"), fullPage: true });
  for (const [nome, titulo] of [["Visão geral", "Visão geral do Inventário"], ["Escopo e contexto", "Preparação salva"], ["Resultados", "Prévia da Revisão"], ["Exportações", "Centro de exportações"]]) {
    await navegacao.getByRole("button", { name: nome, exact: true }).click();
    await expect(page.getByRole("heading", { name: titulo, exact: true })).toBeVisible();
  }
  await executarAcaoInventario(page, "Histórico de Revisões");
  await expect(page.getByRole("dialog", { name: "Histórico de Revisões", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Consultar Revisão 1", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(navegacao.getByRole("button", { name: "Ciclos produtivos", exact: true })).toHaveAttribute("aria-current", "page");
  const resumoMenu = page.locator(".mt-inventory-actions-menu > summary");
  await resumoMenu.focus(); await resumoMenu.press("Enter"); await resumoMenu.press("Escape");
  await expect(resumoMenu).toBeFocused(); await expect(page.locator(".mt-inventory-actions-menu")).not.toHaveAttribute("open");
  expect(alteracoes).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("lista os Ciclos reais e preserva a edição ao navegar pelo Inventário", async ({ page, request }, info) => {
  const f = await preparar(request, true); await entrar(page, f.email);
  await expect(page.getByRole("heading", { name: "Milho · Segunda safra", exact: true })).toBeVisible();
  await expect(page.getByText("01/06/2026 a 31/12/2026", { exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("inventario-com-ciclo.png"), fullPage: true });
  await page.locator(".mt-inventory-cycles article").first().screenshot({ path: info.outputPath("acoes-do-ciclo.png") });
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho revisado");
  await executarAcaoInventario(page, "Histórico de Revisões");
  await expect(page.getByRole("dialog", { name: "Histórico de Revisões", exact: true })).toBeVisible();
  await page.getByRole("dialog").press("Escape");
  await abrirContextoInventario(page);
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Contexto ambiental preservado", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Milho revisado", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("o Administrador consulta a navegação sem receber ações de edição", async ({ page, request }) => {
  const nome = `Consulta ${randomUUID().slice(0, 8)}`;
  const f = await preparar(request, true, nome);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill("admin@agricycle.local");
  await page.getByLabel("Senha", { exact: true }).fill("AdminP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioDaEquipe(page, f.email, nome);
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toHaveCount(0);
  const menu = page.locator(".mt-inventory-actions-menu > summary");
  if (await menu.isVisible()) await menu.click();
  for (const nome of ["Conferir finalização", "Descartar rascunho", "Arquivar Inventário"]) await expect(page.getByRole("button", { name: nome, exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Consultar Ciclo 1", exact: true }).click();
  await expect(page.getByLabel("Nome do Ciclo", { exact: true })).toBeDisabled();
});
