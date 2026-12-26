import { selecionarGrupoAmbiental } from "./percurso";
import { test, expect, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { preparar, backend } from "./insumos-fixture";

const botao = (page: Page, name: string) => page.getByRole("button", { name, exact: true });

async function entrar(page: Page, email: string, senha: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill(senha);
  await botao(page, "Entrar").click();
  await expect(page.getByLabel("Buscar projeto", { exact: true })).toBeVisible();
}

async function abrirInventario(page: Page, f: Awaited<ReturnType<typeof preparar>>) {
  await page.getByLabel("Buscar projeto", { exact: true }).fill(f.nomeProjeto);
  await botao(page, `Abrir projeto ${f.nomeProjeto}`).click();
  await botao(page, "Abrir Fazenda Fazenda dos insumos").click();
  await botao(page, `Abrir inventário ${f.inventario.nome}`).click();
  await botao(page, "Ciclos produtivos").click();
}

test("responsável consulta histórico agrupado e cada salvamento preservado", { tag: "@homologacao" }, async ({ page, request }, info) => {
  const f = await preparar(request, false, "Safra auditada", `Auditoria ${randomUUID()}`);
  await entrar(page, f.email, "Definitiva123!");
  await expect(botao(page, "Contas de acesso")).toHaveCount(0);
  await abrirInventario(page, f);
  await botao(page, "Retomar preenchimento do Ciclo 1").click();
  await botao(page, "Perfil produtivo").click();
  for (const nome of ["Primeiro registro", "Último registro"]) {
    await page.getByLabel("Nome do Ciclo", { exact: true }).fill(nome);
    await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
    expect((await f.ler()).documento.nome).toBe(nome);
  }
  await botao(page, "Parâmetros ambientais").click();
  await selecionarGrupoAmbiental(page, "Resíduos e solo");
  await expect.poll(async () => (await f.ler()).pontoRetomada.subsecao).toBe("PARAMETROS:SOLO");
  await botao(page, "Histórico do Projeto").click();
  await expect(page.getByRole("heading", { name: "Histórico do Projeto", exact: true })).toBeFocused();
  await expect(page.getByText("2 salvamentos na mesma sessão", { exact: false })).toBeVisible();
  const busca = page.getByLabel("Buscar no histórico", { exact: true });
  await busca.fill("salvo automaticamente");
  await expect(page.locator(".mt-audit-event")).toHaveCount(2);
  const grupo = page.locator(".mt-audit-event").filter({ hasText: "2 salvamentos na mesma sessão" });
  await grupo.getByText("Contexto do evento", { exact: true }).click();
  await expect(grupo.locator("time")).toHaveCount(2);
  await expect(grupo.getByText("Primeiro valor", { exact: true })).toBeVisible();
  await expect(grupo.getByText("Último valor", { exact: true })).toBeVisible();
  const isolado = page.locator(".mt-audit-event").filter({ hasNotText: "2 salvamentos na mesma sessão" });
  await isolado.getByText("Contexto do evento", { exact: true }).click();
  await expect(isolado.getByText("Documento salvo", { exact: true })).toHaveCount(1);
  await expect(isolado.getByText(/^(Primeiro|Último) valor$/)).toHaveCount(0);
  const individuais = page.getByLabel("Mostrar cada salvamento", { exact: true });
  await busca.press("Tab");
  await expect(individuais).toBeFocused();
  await individuais.press("Space");
  await expect(individuais).toBeChecked();
  await expect(page.locator(".mt-audit-event")).toHaveCount(3);
  const primeiro = page.locator(".mt-audit-event").filter({ hasText: "Primeiro registro" });
  await primeiro.getByText("Contexto do evento", { exact: true }).press("Enter");
  await expect(primeiro.getByText(f.ciclo.id, { exact: true })).toBeVisible();
  await expect(primeiro).not.toContainText("SALVAR_CICLO");
  await expect(primeiro).toContainText("Primeiro registro");
  await expect(primeiro).toContainText("Assistente de insumos");
  await expect(primeiro).toContainText("UTC");
  await expect(primeiro).toContainText("Versão 2 → 3");
  await busca.fill("nenhum evento corresponde");
  await expect(page.getByText("Nenhum evento encontrado para essa busca.")).toBeVisible();
  await busca.fill("Ponto de retomada salvo");
  const ponto = page.locator(".mt-audit-event").first();
  await ponto.getByText("Contexto do evento", { exact: true }).click();
  await expect(ponto.getByText("Parâmetros ambientais · Resíduos e solo", { exact: true })).toBeVisible();
  await expect(ponto).not.toContainText("PARAMETROS:SOLO");
  await busca.fill("");
  await page.screenshot({ path: info.outputPath("auditoria.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  const outro = await preparar(request, false, `Isolado ${randomUUID()}`);
  const negado = await request.get(`${backend}/api/trabalho/projetos/${f.inventario.projetoId}/auditoria?agruparAutosaves=false`, { headers: outro.headers });
  expect(negado.status()).toBe(404);
});

test("Administrador supervisiona dados e auditoria sem comandos agrícolas", { tag: "@homologacao" }, async ({ page, request }, info) => {
  const f = await preparar(request, false, "Safra supervisionada", `Supervisão ${randomUUID()}`);
  const antes = await f.ler();
  const mutacoes: string[] = [];
  page.on("request", pedido => { if (pedido.url().includes("/api/trabalho/") && !["GET", "OPTIONS"].includes(pedido.method())) mutacoes.push(pedido.url()); });
  await entrar(page, "admin@agricycle.local", "AdminP03!");
  await expect(botao(page, "Contas de acesso")).toBeVisible();
  await expect(botao(page, "Novo projeto")).toHaveCount(0);
  await abrirInventario(page, f);
  await botao(page, "Consultar Ciclo 1").click();
  await expect(page.getByText("Supervisão administrativa · somente leitura. O trabalho permanece sob responsabilidade do Assistente técnico.")).toBeVisible();
  await expect(page.getByRole("region", { name: "Salvamento e navegação do Ciclo" })).toContainText("Somente leitura");
  await botao(page, "Perfil produtivo").click();
  const nome = page.getByLabel("Nome do Ciclo", { exact: true });
  await expect(nome).toHaveValue(antes.documento.nome);
  await expect(nome).toBeDisabled();
  await expect(page.getByRole("combobox", { name: "Cultura", exact: true })).toBeDisabled();
  await botao(page, "Revisão e conclusão").click();
  await expect(botao(page, "Concluir Ciclo")).toHaveCount(0);
  await botao(page, "Histórico do Projeto").click();
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("consultado pelo Administrador");
  await expect(page.locator(".mt-audit-event").first()).toContainText("Administrador");
  await expect(page.getByRole("heading", { name: "Histórico consultado pelo Administrador", exact: true }).first()).toBeVisible();
  const consulta = page.locator(".mt-audit-event").filter({ hasText: "Ciclo consultado pelo Administrador" }).first();
  await consulta.getByText("Contexto do evento", { exact: true }).click();
  await expect(consulta.getByText(f.ciclo.id, { exact: true })).toBeVisible();
  await expect(consulta).toContainText(`Versão ${antes.versao}`);
  await expect(consulta).not.toContainText("→");
  await expect(consulta.getByText("Ciclo consultado pelo Administrador", { exact: true })).toHaveCount(1);
  await page.screenshot({ path: info.outputPath("supervisao-administrativa.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  expect(mutacoes).toEqual([]);
  const depois = await f.ler();
  expect(depois.versao).toBe(antes.versao);
  expect(depois.documento).toEqual(antes.documento);
  expect(depois.pontoRetomada).toEqual(antes.pontoRetomada);
  await botao(page, "Sair").click();
  await expect(page.getByLabel("E-mail", { exact: true })).toBeVisible();
  const outro = await preparar(request, false, "Outra safra");
  await entrar(page, outro.email, "Definitiva123!");
  await expect(botao(page, `Abrir projeto ${outro.nomeProjeto}`)).toBeVisible();
  await expect(botao(page, `Abrir projeto ${f.nomeProjeto}`)).toHaveCount(0);
  await expect(botao(page, "Contas de acesso")).toHaveCount(0);
});
