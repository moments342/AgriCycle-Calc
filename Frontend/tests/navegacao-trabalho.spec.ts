import { abrirInventarioPelaFazenda } from "./percurso";
import { expect, test, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { backend, preparar } from "./insumos-fixture";
import { abrirContextoInventario, selecionarGrupoAmbiental } from "./percurso";

async function entrar(page: Page, token: string) {
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra dos insumos");
}
const percurso = (page: Page, nome: string) => page.getByRole("navigation", { name: "Preenchimento do Ciclo", exact: true }).getByRole("button", { name: nome, exact: true });

test("atualiza e percorre o histórico preservando Ciclo, etapa, grupo ambiental e consulta", async ({ page, request }, info) => {
  const f = await preparar(request, false), ciclo = await f.ler();
  await entrar(page, f.token);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await percurso(page, "Insumos agrícolas").click();
  const plantio = page.getByRole("button", { name: "2. Plantio / semeadura", exact: true });
  await plantio.click();
  await expect.poll(async () => (await f.ler()).pontoRetomada.subsecao).toBe(`ETAPA:${ciclo.documento.etapas[1].id}`);
  const etapaUrl = page.url();
  await page.reload();
  await expect(plantio).toHaveAttribute("aria-current", "step");
  await expect(page.getByRole("region", { name: "Preenchimento do Ciclo 1", exact: true })).toBeVisible();
  await expect(page).toHaveURL(etapaUrl);
  await percurso(page, "Perfil produtivo").click();
  await page.goBack();
  await expect(plantio).toHaveAttribute("aria-current", "step");
  await page.goForward();
  await expect(percurso(page, "Perfil produtivo")).toHaveAttribute("aria-current", "step");
  await percurso(page, "Parâmetros ambientais").click();
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await expect.poll(async () => (await f.ler()).pontoRetomada.subsecao).toBe("PARAMETROS:AGUA");
  await page.reload();
  await expect(page.locator(".mt-environment-active h3")).toHaveText("Água, raízes e nitrogênio");
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.reload();
  await expect(page.getByRole("heading", { name: "Cálculos deste Ciclo", exact: true })).toBeVisible();
  const consultaUrl = page.url();
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await percurso(page, "Perfil produtivo").click();
  await page.evaluate(() => history.go(-2));
  await expect(page.getByRole("heading", { name: "Cálculos deste Ciclo", exact: true })).toBeVisible();
  await expect(page).toHaveURL(consultaUrl);
  await page.evaluate(() => history.go(2));
  await expect(percurso(page, "Perfil produtivo")).toHaveAttribute("aria-current", "step");
  await page.goBack();
  await expect(page.getByRole("heading", { name: "Cálculos deste Ciclo", exact: true })).toHaveCount(0);
  await expect(page.locator(".mt-environment-active h3")).toHaveText("Água, raízes e nitrogênio");
  await page.screenshot({ path: info.outputPath("secao-retomada.png"), fullPage: true });
});

test("preserva áreas do Inventário e navega entre Projeto, Fazenda e Inventário", async ({ page, request }) => {
  const f = await preparar(request, false);
  await entrar(page, f.token);
  await abrirContextoInventario(page);
  await page.getByRole("button", { name: "Resultados", exact: true }).click();
  const resultadosUrl = page.url();
  await page.reload();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await expect(page).toHaveURL(resultadosUrl);
  await abrirContextoInventario(page);
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await page.reload();
  await expect(page.getByRole("button", { name: "Exportações", exact: true })).toHaveAttribute("aria-current", "page");
  await page.goBack();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await page.goForward();
  await expect(page.getByRole("button", { name: "Exportações", exact: true })).toHaveAttribute("aria-current", "page");
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Fazenda dos insumos", exact: true })).toBeVisible();
  await page.getByRole("navigation", { name: "Localização", exact: true }).getByRole("button", { name: "Produtos por etapa", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Produtos por etapa", exact: true })).toBeVisible();
  await page.goBack();
  await expect(page.getByRole("heading", { name: "Fazenda dos insumos", exact: true })).toBeVisible();
  await page.goBack();
  await expect(page.getByRole("button", { name: "Exportações", exact: true })).toHaveAttribute("aria-current", "page");
  await page.evaluate(() => history.go(2));
  await expect(page.getByRole("heading", { name: "Produtos por etapa", exact: true })).toBeVisible();
});

test("Voltar aguarda o salvamento e Avançar reabre os dados confirmados", async ({ page, request }) => {
  const f = await preparar(request, false);
  await entrar(page, f.token);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await percurso(page, "Perfil produtivo").click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Nome salvo ao voltar");
  await page.goBack();
  await expect(percurso(page, "Insumos agrícolas")).toHaveAttribute("aria-current", "step");
  expect((await f.ler()).documento.nome).toBe("Nome salvo ao voltar");
  await page.goForward();
  await expect(page.getByLabel("Nome do Ciclo", { exact: true })).toHaveValue("Nome salvo ao voltar");
});

for (const direcao of ["voltar", "avançar"] as const) {
  test(`falha no salvamento impede ${direcao} sem perder os campos nem o histórico`, async ({ page, request }) => {
    const f = await preparar(request, false);
    await entrar(page, f.token);
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
    await percurso(page, "Perfil produtivo").click();
    if (direcao === "avançar") {
      await percurso(page, "Insumos agrícolas").click();
      await expect.poll(async () => (await f.ler()).pontoRetomada.subsecao).toBe("ETAPAS");
      await page.goBack();
      await expect(percurso(page, "Perfil produtivo")).toHaveAttribute("aria-current", "step");
      await expect.poll(async () => (await f.ler()).pontoRetomada.subsecao).toBe("CULTURA");
    }
    const url = page.url(), campo = page.getByLabel("Nome do Ciclo", { exact: true });
    const endpoint = `**/api/trabalho/ciclos/${f.ciclo.id}/documento`;
    await page.route(endpoint, route => route.fulfill({ status: 503, contentType: "application/json", body: JSON.stringify({ mensagem: "Falha de comunicação simulada" }) }));
    await campo.fill("Preenchimento protegido");
    if (direcao === "voltar") await page.goBack(); else await page.goForward();
    await expect(page.getByText("Alterações sem confirmação", { exact: true })).toBeVisible();
    await expect(page).toHaveURL(url);
    await expect(campo).toHaveValue("Preenchimento protegido");
    await page.unroute(endpoint);
    await page.getByRole("button", { name: "Tentar salvar novamente", exact: true }).click();
    await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
    if (direcao === "voltar") {
      await page.goBack();
      await expect(percurso(page, "Insumos agrícolas")).toHaveAttribute("aria-current", "step");
      await page.goForward();
      await expect(campo).toHaveValue("Preenchimento protegido");
    } else {
      await page.goForward();
      await expect(percurso(page, "Insumos agrícolas")).toHaveAttribute("aria-current", "step");
      await page.goBack();
      await expect(campo).toHaveValue("Preenchimento protegido");
    }
  });
}

test("reabre a Revisão histórica do endereço e rejeita Ciclo de outra Revisão", async ({ page, request }) => {
  const f = await preparar(request, false);
  await entrar(page, f.token);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await percurso(page, "Perfil produtivo").click();
  const historicoUrl = page.url();
  const atual = await (await request.get(`${backend}/api/trabalho/inventarios/${f.inventario.id}`, { headers: f.headers })).json();
  const descarte = await request.post(`${backend}/api/trabalho/revisoes/${atual.revisao.id}/descarte`, { headers: f.headers,
    data: { versaoEsperada: atual.revisao.versao, inventarioVersaoEsperada: atual.versao, chaveIdempotente: randomUUID() } });
  expect(descarte.ok(), await descarte.text()).toBeTruthy();
  const descartado = await descarte.json();
  const nova = await request.post(`${backend}/api/trabalho/inventarios/${atual.id}/revisoes`, { headers: f.headers, data: {
    versaoEsperada: descartado.versao, origemRevisaoId: null, chaveIdempotente: randomUUID(),
    preparacao: { dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM" },
  } });
  expect(nova.ok(), await nova.text()).toBeTruthy();
  const novo = await nova.json();
  await page.reload();
  await expect(page.getByLabel("Nome do Ciclo", { exact: true })).toHaveValue("Ciclo dos insumos");
  await expect(page.getByLabel("Nome do Ciclo", { exact: true })).toBeDisabled();
  await expect(page).toHaveURL(historicoUrl);
  await page.goto(historicoUrl.replace(atual.revisao.id, novo.revisao.id));
  await expect(page.getByRole("alert")).toContainText("Este Ciclo pertence a outra Revisão");
  await expect(page.getByLabel("Nome do Ciclo", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("A primeira cultura começa aqui.", { exact: true })).toBeVisible();
});

test("distingue dois Ciclos ao atualizar e atravessar várias entradas do histórico", async ({ page, request }) => {
  const f = await preparar(request, false);
  const lista = await (await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/ciclos`, { headers: f.headers })).json();
  const resposta = await request.post(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/ciclos`, { headers: f.headers,
    data: { versaoEsperada: lista.revisaoVersao, chaveIdempotente: randomUUID() } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  const segundo = await resposta.json();
  await entrar(page, f.token);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await percurso(page, "Perfil produtivo").click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 2", exact: true }).click();
  await expect(page.getByRole("region", { name: "Preenchimento do Ciclo 2", exact: true })).toBeVisible();
  await expect(page).toHaveURL(new RegExp(segundo.id));
  await page.reload();
  await expect(page.getByRole("region", { name: "Preenchimento do Ciclo 2", exact: true })).toBeVisible();
  await page.evaluate(() => history.go(-2));
  await expect(page.getByRole("region", { name: "Preenchimento do Ciclo 1", exact: true })).toBeVisible();
  await expect(page.getByLabel("Nome do Ciclo", { exact: true })).toHaveValue("Ciclo dos insumos");
  await page.evaluate(() => history.go(2));
  await expect(page.getByRole("region", { name: "Preenchimento do Ciclo 2", exact: true })).toBeVisible();
});
