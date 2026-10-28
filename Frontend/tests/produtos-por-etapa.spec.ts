import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import type { TipoEtapa, EtapaAgricola } from "../src/ciclosApi";

const backend = "http://127.0.0.1:18081";
const etapas: [TipoEtapa, string][] = [
  ["CORRECAO_SOLO", "Correção do solo"], ["PLANTIO", "Plantio / semeadura"], ["FERTILIZACAO_BASE", "Fertilização de base"],
  ["FERTILIZACAO_COBERTURA", "Fertilização de cobertura"], ["IRRIGACAO", "Irrigação"], ["DEFENSIVOS", "Defensivos agrícolas"],
  ["COLHEITA", "Colheita"], ["TRANSPORTE_INTERNO", "Transporte interno"],
];
const tiposEsperados = ["CORRETIVO", "SEMENTE", "FERTILIZANTE_MINERAL", "FERTILIZANTE_MINERAL", "AGUA", "DEFENSIVO", "OPERACAO", "OPERACAO"];

async function preparar(request: APIRequestContext, distribuida: boolean) {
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
  const projeto = await post("/api/trabalho/projetos", { nome: "Produtos por etapa", ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda dos insumos", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: distribuida ? [{ nome: "Norte", area: "10" }] : [], ...cmd(1) }, token);
  const ids: string[] = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra dos insumos", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: distribuida ? "COM_TALHOES" : "SEM_TALHOES", talhaoIds: ids, condicaoClimatica: "WARM", ...cmd(1) }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, nome: "Ciclo dos insumos", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"), talhaoIds: ids,
    areasTalhoes: ids.map(talhaoId => ({ talhaoId, area: medida("2", "ha") })),
    etapas: etapas.map(([tipo, nome]) => ({ id: randomUUID(), tipo, nome, declaracao: "INFORMADO", fonte: { modo: distribuida ? "DISTRIBUIDA" : "CONSOLIDADA", talhaoIds: ids }, entradas: [], recortes: ids.map(talhaoId => ({ talhaoId, declaracao: "INFORMADO", entradas: [] })) })) };
  const headers = { Authorization: `Bearer ${token}` };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  return { token, ciclo, headers, ler: async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json() };
}

async function abrir(page: Page) {
  await page.getByRole("button", { name: "Abrir inventário Safra dos insumos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
}

for (const distribuida of [false, true]) test(`metais usam referência e preservam edição manual ${distribuida ? "por Talhão" : "consolidada"}`, async ({ page, request }, info) => {
  const f = await preparar(request, distribuida);
  const erros: string[] = []; page.on("pageerror", erro => erros.push(erro.message));
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/"); await abrir(page);
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await entrada.getByLabel("Nome do produto", { exact: true }).fill("Calcário do fornecedor");
  await entrada.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_DOLOMITICO");
  await entrada.getByLabel("Quantidade", { exact: true }).fill("100");
  const metais = entrada.getByRole("region", { name: "Teores de metais da entrada", exact: true });
  await expect(metais).toContainText("Automático: Calcário");
  await expect(metais).toContainText("Sem referência para Cd, Pb, Hg, As");
  await expect(metais.locator("dl")).toContainText("6,0");
  await expect(metais.locator("dl")).toContainText("9,9");
  await metais.screenshot({ path: info.outputPath("metais-referencia.png") });
  await metais.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  const teor = (metal: string) => metais.getByLabel(`Teor de ${metal} (mg/kg de produto)`, { exact: true });
  await expect(teor("Cu")).toHaveValue("6,0"); await expect(teor("Cd")).toHaveValue("");
  await teor("Cu").fill("12,5"); await teor("Cd").fill("1");
  for (const metal of ["Pb", "Hg", "As"]) await teor(metal).fill("0");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await metais.screenshot({ path: info.outputPath("metais-manual.png") });
  await metais.getByRole("button", { name: "Usar teores de referência", exact: true }).click();
  await expect(metais.locator("dl")).toContainText("6,0");
  const lerEntrada = async () => {
    const etapa = (await f.ler()).documento.etapas[0];
    return distribuida ? etapa.recortes[0].entradas[0] : etapa.entradas[0];
  };
  await expect.poll(async () => (await lerEntrada())?.metais?.usarReferencia).toBe(true);
  expect((await lerEntrada()).metais.teores.valores.cu).toBe("12.5");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.reload(); await abrir(page); await page.locator(".mt-entry > details > summary").click();
  await expect(metais.locator("dl")).toContainText("6,0");
  await metais.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  await expect(teor("Cu")).toHaveValue("12,5"); await expect(teor("Hg")).toHaveValue("0");
  await expect.poll(async () => (await lerEntrada())?.metais?.usarReferencia).toBe(false);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  expect(erros).toEqual([]);
});

for (const distribuida of [false, true]) {
  test(`produtos acompanham a etapa, o tipo e a retomada ${distribuida ? "por Talhão" : "consolidada"}`, async ({ page, request }, info) => {
    const f = await preparar(request, distribuida);
    const erros: string[] = []; page.on("pageerror", erro => erros.push(erro.message));
    await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
    await page.goto("/"); await abrir(page);
    for (const [indice, [tipo, nome]] of etapas.entries()) {
      await page.getByRole("navigation", { name: "Etapas selecionadas", exact: true }).getByRole("button", { name: `${indice + 1}. ${nome}`, exact: true }).click();
      await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
      const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
      const tipoEntrada = entrada.getByLabel("Tipo de entrada", { exact: true });
      const busca = entrada.getByLabel("Buscar produto no catálogo", { exact: true });
      await expect(tipoEntrada).toHaveValue(tiposEsperados[indice]);
      await expect(entrada.getByLabel("Situação da entrada", { exact: true })).toHaveCount(0);
      await expect(page.getByRole("button", { name: "Copiar para outro Ciclo", exact: true })).toHaveCount(0);
      if (tipo.startsWith("FERTILIZACAO")) {
        await expect(busca).toBeVisible();
        await tipoEntrada.selectOption("FERTILIZANTE_ORGANICO");
        await expect(busca).toHaveCount(0);
        await expect(entrada.getByLabel("Produto ou operação", { exact: true })).toBeVisible();
        await tipoEntrada.selectOption("FERTILIZANTE_MINERAL");
        await expect(busca).toBeVisible();
        await entrada.getByRole("button", { name: "Ureia", exact: true }).click();
        await expect(entrada.locator(".mt-product-selected")).toContainText("Ureia");
      } else {
        await expect(busca).toHaveCount(0);
        await expect(entrada.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true })).toHaveCount(0);
        if (tipo === "CORRECAO_SOLO") {
          await entrada.getByLabel("Nome do produto", { exact: true }).fill("Calcário dolomítico");
          await entrada.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_DOLOMITICO");
        }
        else await entrada.getByLabel("Produto ou operação", { exact: true }).fill(`Produto de ${nome}`);
      }
      await entrada.getByLabel("Quantidade", { exact: true }).fill("100");
      if (tipo === "CORRECAO_SOLO") {
        await expect(entrada.getByRole("region", { name: "Classificação de CO₂ fóssil", exact: true })).toHaveCount(0);
        await expect(entrada.getByLabel("Fonte de CO₂ fóssil da aplicação", { exact: true })).toHaveCount(0);
        await entrada.screenshot({ path: info.outputPath(`corretivo-${distribuida ? "talhao" : "consolidado"}.png`) });
      }
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    }
    const entradas = (etapa: EtapaAgricola) => distribuida ? etapa.recortes![0].entradas : etapa.entradas;
    await expect.poll(async () => (await f.ler()).documento.etapas.map((etapa: EtapaAgricola) => entradas(etapa)[0]?.tipo)).toEqual(tiposEsperados);
    await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
    const anterior = (await f.ler()).documento;
    await page.reload(); await abrir(page);
    await page.getByRole("navigation", { name: "Etapas selecionadas", exact: true }).getByRole("button", { name: "1. Correção do solo", exact: true }).click();
    await page.locator(".mt-entry > details > summary").click();
    await expect(page.getByLabel("Tipo de entrada", { exact: true })).toHaveValue("CORRETIVO");
    await expect(page.getByLabel("Nome do produto", { exact: true })).toHaveValue("Calcário dolomítico");
    await expect(page.getByLabel("Tipo de corretivo", { exact: true })).toHaveValue("CALCARIO_DOLOMITICO");
    expect(entradas((await f.ler()).documento.etapas[0])[0]).toMatchObject({ produto: "Calcário dolomítico", co2Fossil: { tipo: "CALCARIO_DOLOMITICO" } });
    await expect(page.getByLabel("Fonte de CO₂ fóssil da aplicação", { exact: true })).toHaveCount(0);
    await expect(page.getByLabel("Buscar produto no catálogo", { exact: true })).toHaveCount(0);
    expect((await f.ler()).documento).toEqual(anterior);
    expect(erros).toEqual([]);
  });
}

test("corretivo permite editar nome e tipo separadamente e retoma os dados", async ({ page, request }, info) => {
  const f = await preparar(request, false);
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/"); await abrir(page);
  await page.getByRole("navigation", { name: "Etapas selecionadas", exact: true }).getByRole("button", { name: "1. Correção do solo", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  const nome = page.getByLabel("Nome do produto", { exact: true });
  const tipo = page.getByLabel("Tipo de corretivo", { exact: true });
  await expect(nome).toBeVisible(); await expect(tipo).toBeVisible();
  await expect(page.getByRole("region", { name: "Produto da entrada", exact: true }).getByRole("combobox")).toHaveCount(2);
  await nome.fill("Calcário do fornecedor");
  await tipo.selectOption("CALCARIO_DOLOMITICO");
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  const entrada = async () => (await f.ler()).documento.etapas[0].entradas[0];
  await expect.poll(async () => (await entrada())?.co2Fossil?.tipo).toBe("CALCARIO_DOLOMITICO");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  const anterior = await entrada();
  await tipo.selectOption("CALCARIO_NAO_DOLOMITICO");
  await expect.poll(async () => (await entrada()).co2Fossil?.tipo).toBe("CALCARIO_NAO_DOLOMITICO");
  expect(await entrada()).toMatchObject({ id: anterior.id, produto: "Calcário do fornecedor", quantidade: anterior.quantidade });
  await nome.fill("Gesso agrícola do laudo");
  await tipo.selectOption("NAO_FONTE_CO2_FOSSIL");
  await expect.poll(async () => (await entrada()).co2Fossil?.tipo).toBe("NAO_FONTE_CO2_FOSSIL");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.getByRole("region", { name: "Entrada 1", exact: true }).screenshot({ path: info.outputPath("corretivo-nome-tipo.png") });
  await page.reload(); await abrir(page);
  await page.getByRole("navigation", { name: "Etapas selecionadas", exact: true }).getByRole("button", { name: "1. Correção do solo", exact: true }).click();
  await page.locator(".mt-entry > details > summary").click();
  await expect(nome).toHaveValue("Gesso agrícola do laudo");
  await expect(tipo).toHaveValue("NAO_FONTE_CO2_FOSSIL");
  await expect(page.getByLabel("Quantidade", { exact: true })).toHaveValue("100");
  await expect(page.getByRole("region", { name: "Classificação de CO₂ fóssil", exact: true })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("ações de entrada orientam inclusão, ordem e remoção com salvamento", async ({ page, request }, info) => {
  const f = await preparar(request, false);
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/"); await abrir(page);
  const adicionar = page.getByRole("button", { name: "Adicionar entrada", exact: true });
  await adicionar.click();
  const primeira = page.getByRole("region", { name: "Entrada 1", exact: true });
  await expect(primeira.getByLabel("Nome do produto", { exact: true })).toBeFocused();
  await expect(primeira.getByRole("group", { name: /Ordem da entrada/ })).toHaveCount(0);
  await primeira.getByLabel("Nome do produto", { exact: true }).fill("Calcário A");
  await primeira.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_DOLOMITICO");
  await primeira.getByLabel("Quantidade", { exact: true }).fill("100");
  await adicionar.click();
  const segunda = page.getByRole("region", { name: "Entrada 2", exact: true });
  await expect(segunda.getByLabel("Nome do produto", { exact: true })).toBeFocused();
  await segunda.getByLabel("Nome do produto", { exact: true }).fill("Calcário B");
  await segunda.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_NAO_DOLOMITICO");
  await segunda.getByLabel("Quantidade", { exact: true }).fill("200");
  await expect(primeira.getByText("Posição 1 de 2", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Subir entrada 1", exact: true })).toBeDisabled();
  await expect(page.getByRole("button", { name: "Descer entrada 2", exact: true })).toBeDisabled();
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  const antes = (await f.ler()).documento.etapas[0].entradas;
  const subir = page.getByRole("button", { name: "Subir entrada 2", exact: true });
  await subir.focus(); await subir.press("Enter");
  await expect(primeira.locator("details > summary").first()).toBeFocused();
  await expect(primeira.getByLabel("Nome do produto", { exact: true })).toHaveValue("Calcário B");
  await expect.poll(async () => (await f.ler()).documento.etapas[0].entradas.map((e: { id: string }) => e.id)).toEqual([antes[1].id, antes[0].id]);
  await primeira.screenshot({ path: info.outputPath("acoes-entrada.png") });
  const botoes = primeira.locator(".mt-entry-actions button");
  for (const botao of await botoes.all()) { const caixa = await botao.boundingBox(); expect(caixa!.height).toBeGreaterThanOrEqual(44); }
  await primeira.getByRole("button", { name: "Remover entrada", exact: true }).click();
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  expect((await f.ler()).documento.etapas[0].entradas).toHaveLength(2);
  await primeira.getByRole("button", { name: "Remover entrada", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção da entrada", exact: true }).click();
  await expect(adicionar).toBeFocused();
  await expect(page.getByRole("group", { name: /Ordem da entrada/ })).toHaveCount(0);
  await expect.poll(async () => (await f.ler()).documento.etapas[0].entradas.length).toBe(1);
  expect((await f.ler()).documento.etapas[0].entradas[0]).toEqual(antes[0]);
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.reload(); await abrir(page); await page.locator(".mt-entry > details > summary").click();
  await expect(primeira.getByLabel("Nome do produto", { exact: true })).toHaveValue("Calcário A");
  await expect(primeira.getByLabel("Quantidade", { exact: true })).toHaveValue("100");
  await expect(page.getByLabel("Situação da entrada", { exact: true })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("entrada antiga preserva a situação ao abrir e confirma o preenchimento ao editar", async ({ page, request }) => {
  const f = await preparar(request, false), inicial = await f.ler();
  const legado = { id: randomUUID(), produto: "Calcário legado", tipo: "CORRETIVO", declaracao: "AUSENTE", quantidade: { valor: "", unidade: "kg/ha", escala: 6 }, co2Fossil: { tipo: "CALCARIO_DOLOMITICO", fonte: "Laudo preservado" } };
  const documento = { ...inicial.documento, etapas: inicial.documento.etapas.map((etapa: EtapaAgricola, i: number) => i === 0 ? { ...etapa, entradas: [legado] } : etapa) };
  const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento, versaoEsperada: inicial.versao, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy(); const salvo = await f.ler();
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/"); await abrir(page);
  await expect(page.getByLabel("Situação da entrada", { exact: true })).toHaveCount(0);
  expect((await f.ler()).documento).toEqual(salvo.documento);
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  await expect.poll(async () => (await f.ler()).documento.etapas[0].entradas[0].declaracao).toBe("INFORMADO");
  expect((await f.ler()).documento.etapas[0].entradas[0]).toMatchObject({ id: legado.id, produto: legado.produto, co2Fossil: legado.co2Fossil, quantidade: { valor: "100", unidade: "kg/ha" } });
});
