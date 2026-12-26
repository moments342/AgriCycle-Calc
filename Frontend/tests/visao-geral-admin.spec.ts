import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

const api = "http://127.0.0.1:18081/api";
async function post(request: APIRequestContext, path: string, data: object, token?: string) {
  const resposta = await request.post(api + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return resposta.json();
}
const entrar = (request: APIRequestContext, email: string, senha: string) =>
  post(request, "/autenticacao/entrar", { email, senha });
const comando = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });

async function preparar(request: APIRequestContext, admin: string, nome: string, email: string, nomeProjeto: string) {
  const senhaTemporaria = "TempP03!!";
  await post(request, "/admin/usuarios", { nome, email, senhaTemporaria, papel: "USUARIO" }, admin);
  const sessao = await entrar(request, email, senhaTemporaria);
  const novaSenha = "Definitiva123!";
  await post(request, "/autenticacao/trocar-senha-temporaria", { senhaAtual: senhaTemporaria, novaSenha }, sessao.token);
  const { token } = await entrar(request, email, novaSenha);
  const projeto = await post(request, "/trabalho/projetos", { nome: nomeProjeto, ...comando(0) }, token);
  return { projeto, token };
}

test("o administrador distingue projetos homônimos e mantém os filtros ao voltar", async ({ page, request }, info) => {
  const { token } = await entrar(request, "admin@agricycle.local", "AdminP03!");
  const id = randomUUID().slice(0, 8);
  const nome = "Safra " + id, email = `bruna.${id}@exemplo.local`;
  const a = await preparar(request, token, "Bruna Gonçalves", email, nome);
  await preparar(request, token, "Rafael Nunes", `rafael.${id}@exemplo.local`, nome);
  const fazenda = await post(request, `/trabalho/projetos/${a.projeto.id}/fazendas`, {
    nome: "Fazenda Horizonte", areaTotal: "120", areaProdutiva: "115", municipioId: "5003702", talhoes: [], ...comando(1),
  }, a.token);
  await post(request, `/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Soja", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES",
    talhaoIds: [], condicaoClimatica: "WARM", ...comando(1),
  }, a.token);

  const leituras: string[] = [];
  page.on("request", r => { if (r.url().includes("/api/trabalho/")) leituras.push(r.url()); });
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1, name: "Visão geral" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Novo projeto" })).toHaveCount(0);
  for (const texto of ["Assistentes ativos", "Projetos ativos", "Inventários em andamento", "Inventários finalizados"]) {
    await expect(page.getByText(texto, { exact: true }).first()).toBeVisible();
  }
  const busca = page.getByLabel("Buscar projeto", { exact: true });
  const geometria = await busca.evaluate(el => {
    const lupa = el.parentElement!.querySelector("svg")!.getBoundingClientRect();
    return { inicioTexto: el.getBoundingClientRect().left + parseFloat(getComputedStyle(el).paddingLeft), fimIcone: lupa.right };
  });
  expect(geometria.inicioTexto).toBeGreaterThan(geometria.fimIcone);
  await busca.fill(nome);
  const linhas = page.locator("tbody tr");
  await expect(linhas).toHaveCount(2);
  await expect(linhas.filter({ hasText: "Bruna Gonçalves" })).toContainText("1 em andamento");
  await expect(linhas.filter({ hasText: "Bruna Gonçalves" })).toContainText("1 rascunho sem ciclos");
  await expect(linhas.filter({ hasText: "Rafael Nunes" })).toContainText("Sem inventários");
  await page.screenshot({ path: info.outputPath("visao-geral.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await busca.fill("goncalves");
  await expect(linhas.filter({ hasText: email })).toHaveCount(1);
  await busca.fill(email);
  await expect(linhas).toHaveCount(1);
  expect(leituras).toEqual([]);
  await page.getByRole("button", { name: "Filtros", exact: true }).click();
  await page.getByLabel("Responsável", { exact: true }).selectOption(a.projeto.responsavelId);
  await page.getByLabel("Situação do projeto", { exact: true }).selectOption("arquivados");
  await expect(page.getByText("Nenhum projeto encontrado", { exact: true })).toBeVisible();
  await page.getByLabel("Situação do projeto", { exact: true }).selectOption("andamento");
  await busca.fill("");
  await expect(linhas).toHaveCount(1);
  await linhas.getByRole("button", { name: /^Abrir projeto/ }).click();
  await expect(page.getByRole("button", { name: "Abrir Fazenda Fazenda Horizonte" })).toBeVisible();
  await page.goBack();
  await expect(linhas).toHaveCount(1);
  await expect(linhas).toContainText(email);
  await page.getByRole("button", { name: "Limpar filtros" }).click();
  await busca.fill(email);
  await linhas.getByRole("button", { name: /Histórico/ }).click();
  await expect(page.getByRole("heading", { name: "Histórico do Projeto" })).toBeVisible();
  await expect(page.locator(".mt-audit-event").first()).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("a visão geral permite tentar novamente, mostra a equipe vazia e atualiza sem perder a busca", async ({ page, request }) => {
  const { token } = await entrar(request, "admin@agricycle.local", "AdminP03!");
  const endpoint = "**/api/admin/visao-geral";
  await page.route(endpoint, route => route.fulfill({ status: 503, json: { message: "Resumo indisponível." } }));
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/");
  await expect(page.getByRole("alert")).toContainText("Resumo indisponível.");
  await page.unroute(endpoint);
  await page.route(endpoint, route => route.fulfill({ json: { assistentesAtivos: 0, projetos: [] } }));
  await page.getByRole("button", { name: "Tentar carregar novamente" }).click();
  await expect(page.getByRole("heading", { name: "Nenhum projeto cadastrado" })).toBeVisible();
  await expect(page.locator("dd")).toHaveText(["0", "0", "0", "0"]);
  await page.unroute(endpoint);
  const id = randomUUID().slice(0, 8);
  const email = `renata.${id}@exemplo.local`;
  await preparar(request, token, "Renata Santos", email, "Projeto " + id);
  await page.getByLabel("Buscar projeto", { exact: true }).fill(email);
  await page.getByRole("button", { name: "Atualizar", exact: true }).click();
  await expect(page.locator("tbody tr")).toHaveCount(1);
  await expect(page.locator("tbody tr")).toContainText(email);
  await expect(page.getByLabel("Buscar projeto", { exact: true })).toHaveValue(email);
});
