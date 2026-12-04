import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { preparar, backend } from "./insumos-fixture";

test("responsável consulta histórico agrupado e cada salvamento preservado", async ({ page, request }, info) => {
  const f = await preparar(request, false, `Auditoria ${randomUUID()}`);
  const sessaoEdicao = randomUUID();
  const documento = (await f.ler()).documento;
  for (const [indice, nome] of ["Primeiro registro", "Último registro"].entries()) {
    const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, {
      headers: f.headers, data: { documento: { ...documento, nome }, versaoEsperada: indice + 2, chaveIdempotente: randomUUID(), sessaoEdicao },
    });
    expect(resposta.ok(), await resposta.text()).toBeTruthy();
  }
  const projetoId = f.inventario.projetoId;
  const retomada = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/retomada`, {
    headers: f.headers, data: { subsecao: "PARAMETROS:SOLO", versaoEsperada: 0, chaveIdempotente: randomUUID() },
  });
  expect(retomada.ok(), await retomada.text()).toBeTruthy();
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), f.token);
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir projeto Produtos por etapa", exact: true }).click();
  await page.getByRole("button", { name: "Histórico do Projeto", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Histórico do Projeto", exact: true })).toBeVisible();
  await expect(page.getByText("2 salvamentos na mesma sessão", { exact: false })).toBeVisible();
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("salvo automaticamente");
  await expect(page.locator(".mt-audit-event")).toHaveCount(2);
  await page.getByLabel("Mostrar cada salvamento", { exact: true }).check();
  await expect(page.locator(".mt-audit-event")).toHaveCount(3);
  const primeiro = page.locator(".mt-audit-event").filter({ hasText: "Primeiro registro" });
  await primeiro.getByText("Contexto do evento", { exact: true }).click();
  await expect(primeiro).not.toContainText("SALVAR_CICLO");
  await expect(primeiro).toContainText("Primeiro registro");
  await expect(primeiro).toContainText("Assistente de insumos");
  await expect(primeiro).toContainText("UTC");
  await expect(primeiro).toContainText("Versão 2 → 3");
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("nenhum evento corresponde");
  await expect(page.getByText("Nenhum evento encontrado para essa busca.")).toBeVisible();
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("");
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("Ponto de retomada salvo");
  const ponto = page.locator(".mt-audit-event");
  await ponto.getByText("Contexto do evento", { exact: true }).click();
  await expect(ponto).toContainText("Parâmetros ambientais · Resíduos e solo");
  await expect(ponto).not.toContainText("PARAMETROS:SOLO");
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("");
  await page.screenshot({ path: info.outputPath("auditoria.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  const outro = await preparar(request, false, `Isolado ${randomUUID()}`);
  const negado = await request.get(`${backend}/api/trabalho/projetos/${projetoId}/auditoria?agruparAutosaves=false`, { headers: outro.headers });
  expect(negado.status()).toBe(404);
});

test("Administrador supervisiona dados e auditoria sem comandos agrícolas", async ({ page, request }, info) => {
  const nome = `Supervisão ${randomUUID()}`;
  const f = await preparar(request, false, nome);
  const mutacoes: string[] = [];
  page.on("request", pedido => { if (pedido.url().includes("/api/trabalho/") && !["GET", "OPTIONS"].includes(pedido.method())) mutacoes.push(pedido.url()); });
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill("admin@agricycle.local");
  await page.getByLabel("Senha", { exact: true }).fill("AdminP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await expect(page.getByRole("button", { name: "Contas de acesso", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Novo projeto", exact: true })).toHaveCount(0);
  await abrirInventarioPelaFazenda(page, `${nome}`);
  await page.getByRole("button", { name: "Consultar Ciclo 1", exact: true }).click();
  await expect(page.getByText("Supervisão administrativa · somente leitura. O trabalho permanece sob responsabilidade do Assistente técnico.")).toBeVisible();
  await expect(page.getByRole("button", { name: "Concluir Ciclo", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Histórico do Projeto", exact: true }).click();
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("consultado pelo Administrador");
  await expect(page.locator(".mt-audit-event").first()).toContainText("Administrador");
  await expect(page.getByRole("heading", { name: "Histórico consultado pelo Administrador", exact: true }).first()).toBeVisible();
  await page.screenshot({ path: info.outputPath("supervisao-administrativa.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  expect(mutacoes).toEqual([]);
  const outro = await preparar(request, false, `Outro ${randomUUID()}`);
  await page.evaluate(t => localStorage.setItem("agricycle-p03-token", t), outro.token);
  await page.reload();
  await expect(page.getByRole("button", { name: `Abrir inventário ${nome}`, exact: true })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Contas de acesso", exact: true })).toHaveCount(0);
});
