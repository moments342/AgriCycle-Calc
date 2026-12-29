import { abrirDetalheInsumo, abrirInventarioPelaFazenda } from "./percurso";
import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";
import type { EtapaAgricola } from "../src/ciclosApi";

import { preparar, abrir, etapas, backend } from "./insumos-fixture";
const tiposEsperados = ["CORRETIVO", "SEMENTE", "FERTILIZANTE_MINERAL", "FERTILIZANTE_MINERAL", "AGUA", "DEFENSIVO"];

test("revisão do NPK preserva a aplicação sem expor coordenadas antigas", async ({ page, request }, info) => {
  const f = await preparar(request, false);
  const inicial = await f.ler();
  const fonte = "Valores iniciais: ICVCalc_jun2025_v1.1; BR - Calc!B899:J899; edição manual";
  const entrada = {
    id: randomUUID(), produto: "NPK fertilizer", tipo: "FERTILIZANTE_MINERAL", referenciaIcv: "ICV25-C320",
    declaracao: "INFORMADO", quantidade: { valor: "322", unidade: "kg/ha", escala: 6 },
    mineral: { grupo: "NPK_FERTILIZER", composicaoManual: { percentualN: "1", percentualP2o5: "1", percentualK2o: "1", fonte: "" } },
    metais: { usarReferencia: false, teores: { unidade: "mg/kg produto", fonte, valores: { cd: "0", cu: "1", pb: "2", cr: "3", hg: "4", as: "5" } } },
  };
  const documento = inicial.documento;
  documento.etapas[2].entradas = [entrada];
  const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, {
    headers: f.headers, data: { documento, versaoEsperada: inicial.versao, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() },
  });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/");
  await abrir(page);
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  const aplicacao = page.getByRole("article", { name: "Revisão da aplicação Fertilizante NPK" });
  await aplicacao.getByText("Composição e fontes da aplicação").click();
  await expect(aplicacao).toContainText("322,00 kg/ha");
  await expect(aplicacao).toContainText("N 1,00%");
  await expect(aplicacao).toContainText("teores completos");
  await expect(page.locator("main")).not.toContainText(/planilh|ICV\s*Calc|Input Data|BR - (Calc|LCI)|workbook|C320|B899|J899/i);
  await aplicacao.screenshot({ path: info.outputPath("revisao-npk.png") });
  expect((await f.ler()).documento.etapas[2].entradas[0].metais.teores.fonte).toBe(fonte);
});

test("salva produtos do catálogo nos grupos complementares de insumos", async ({ page, request }) => {
  const nome = "Referências de insumos";
  const f = await preparar(request, false, nome);
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, nome);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const navegacao = page.getByRole("navigation", { name: "Etapas selecionadas", exact: true });
  const grupos = [
    { etapa: "1. Correção do solo", indice: 0, itens: [["CORRETIVO", "ICV25-C128", "kg/ha"]] },
    { etapa: "3. Fertilização de base", indice: 2, itens: [["FERTILIZANTE_FOLIAR", "ICV25-C602", "kg/ha"], ["NUTRIENTE", "ICV25-C590", "kg/ha"]] },
    { etapa: "5. Irrigação", indice: 4, itens: [["AGUA", "ICV25-C46", "m3/ha"]] },
    { etapa: "6. Defensivos agrícolas", indice: 5, itens: [["DEFENSIVO", "ICV25-C701", "kg/ha"], ["ADJUVANTE", "ICV25-C845", "kg/ha"]] },
  ];
  for (const grupo of grupos) {
    await navegacao.getByRole("button", { name: grupo.etapa, exact: true }).click();
    for (const [indice, [tipo, codigo, unidade]] of grupo.itens.entries()) {
      await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
      const entrada = page.getByRole("region", { name: `Entrada ${indice + 1}`, exact: true });
      await entrada.getByRole("combobox", { name: "Tipo de entrada", exact: true }).selectOption(tipo);
      if (tipo === "DEFENSIVO") {
        await entrada.getByLabel("Classe do defensivo").selectOption("FUNGICIDA");
        await entrada.getByRole("button", { name: "Selecionar defensivo" }).click();
        await entrada.getByRole("option", { name: "Fungicida em mistura para milho", exact: true }).click();
      } else await entrada.getByRole("combobox", { name: "Produto do catálogo", exact: true }).selectOption(codigo);
      await expect(entrada.getByRole("combobox", { name: "Unidade de quantidade", exact: true })).toHaveValue(unidade);
      await entrada.getByRole("textbox", { name: "Quantidade", exact: true }).fill("10");
    }
  }
  await expect.poll(async () => {
    const etapasSalvas = (await f.ler()).documento.etapas;
    return grupos.map(({ indice }) => etapasSalvas[indice].entradas.map((e: { tipo: string; referenciaIcv: string; quantidade: { unidade: string } }) =>
      [e.tipo, e.referenciaIcv, e.quantidade.unidade]));
  }).toEqual(grupos.map(({ itens }) => itens));
  const ciclo = await f.ler();
  expect(ciclo.documento.etapas[0].entradas[0].co2Fossil.tipo).toBe("CALCARIO_NAO_DOLOMITICO");
  expect(ciclo.documento.etapas[5].entradas[0]).toMatchObject({ classeDefensivo: "FUNGICIDA" });
  expect(ciclo.documento.etapas[5].entradas[0].pestLci).toBeUndefined();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("salva muda por peça, composição da torta e ingredientes de um defensivo catalogado", async ({ page, request }) => {
  const nomeInventario = "Safra dos subitens do catálogo";
  const f = await preparar(request, false, nomeInventario);
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, nomeInventario);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const etapasSelecionadas = page.getByRole("navigation", { name: "Etapas selecionadas", exact: true });
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  const adicionar = page.getByRole("button", { name: "Adicionar entrada", exact: true });

  await etapasSelecionadas.getByRole("button", { name: "2. Plantio / semeadura", exact: true }).click();
  await adicionar.click();
  await entrada.getByRole("combobox", { name: "Material de plantio", exact: true }).selectOption("MUDA");
  await entrada.getByLabel("Nome do produto", { exact: true }).fill("Muda de café");
  await entrada.getByLabel("Unidade de quantidade", { exact: true }).selectOption("un");
  await entrada.getByLabel("Quantidade", { exact: true }).fill("100");

  await etapasSelecionadas.getByRole("button", { name: "3. Fertilização de base", exact: true }).click();
  await adicionar.click();
  await entrada.getByLabel("Tipo de entrada", { exact: true }).selectOption("TORTA_FILTRO");
  await abrirDetalheInsumo(entrada, "Composição do produto");
  await entrada.getByLabel("N total (%)", { exact: true }).fill("1,5");
  await entrada.getByLabel("P₂O₅ (%)", { exact: true }).fill("2");
  await entrada.getByLabel("K₂O (%)", { exact: true }).fill("0,5");
  await entrada.getByLabel("Quantidade", { exact: true }).fill("2000");

  await etapasSelecionadas.getByRole("button", { name: "6. Defensivos agrícolas", exact: true }).click();
  await adicionar.click();
  await entrada.getByLabel("Classe do defensivo").selectOption("FUNGICIDA");
  await entrada.getByRole("button", { name: "Selecionar defensivo" }).click();
  await entrada.getByRole("option", { name: "Abacus HC", exact: true }).click();
  await expect(entrada.getByRole("combobox", { name: "Classe do defensivo", exact: true })).toHaveValue("FUNGICIDA");
  await abrirDetalheInsumo(entrada, "Resultados externos PestLCI");
  await entrada.getByRole("button", { name: "Adicionar ingredientes do catálogo", exact: true }).click();
  await expect(entrada.getByLabel("Substância", { exact: true }).nth(1)).toHaveValue("Pyraclostrobin");
  await expect(entrada.getByLabel("CAS (opcional)", { exact: true }).nth(1)).toHaveValue("175013-18-0");

  await expect.poll(async () => {
    const etapasSalvas = (await f.ler()).documento.etapas;
    return [etapasSalvas[1].entradas[0], etapasSalvas[2].entradas[0], etapasSalvas[5].entradas[0]];
  }).toMatchObject([
    { materialPlantio: "MUDA", quantidade: { valor: "100", unidade: "un" } },
    { tipo: "TORTA_FILTRO", composicaoResiduo: { percentualN: "1.5", percentualP2o5: "2", percentualK2o: "0.5" } },
    { classeDefensivo: "FUNGICIDA", pestLci: [{ substancia: "Epoxiconazole", inicial: {} }, { substancia: "Pyraclostrobin", inicial: {} }] },
  ]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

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
  await abrirDetalheInsumo(entrada, "Teores de metais");
  const metais = entrada.getByRole("region", { name: "Teores de metais da entrada", exact: true });
  await expect(metais).toContainText("Automático: Calcário");
  await expect(metais).not.toContainText(/planilha|ICV\s*Calc|BR - Calc|Input Data!/i);
  await expect(metais).toContainText("Sem referência para Cd, Pb, Hg, As");
  await expect(metais.locator("dl")).toContainText("6,0");
  await expect(metais.locator("dl")).toContainText("9,9");
  await metais.screenshot({ path: info.outputPath("metais-referencia.png") });
  await metais.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  const teor = (metal: string) => metais.getByLabel(`Teor de ${metal} (mg/kg de produto)`, { exact: true });
  await expect(teor("Cu")).toHaveValue("6,00"); await expect(teor("Cd")).toHaveValue("");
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
  await abrirDetalheInsumo(entrada, "Teores de metais");
  await expect(metais.locator("dl")).toContainText("6,0");
  await metais.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  await expect(teor("Cu")).toHaveValue("12,50"); await expect(teor("Hg")).toHaveValue("0,00");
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
      await expect(tipoEntrada.locator('option[value="OPERACAO"], option[value="COMBUSTIVEL"], option[value="ENERGIA"], option[value="EMBALAGEM"]')).toHaveCount(0);
      await expect(entrada.getByLabel("Situação da entrada", { exact: true })).toHaveCount(0);
      await expect(page.getByRole("button", { name: "Copiar para outro Ciclo", exact: true })).toHaveCount(0);
      if (tipo.startsWith("FERTILIZACAO")) {
        await expect(busca).toBeVisible();
        await tipoEntrada.selectOption("FERTILIZANTE_ORGANICO");
        await expect(busca).toHaveCount(0);
        await expect(entrada.getByLabel("Nome do produto", { exact: true })).toBeVisible();
        await tipoEntrada.selectOption("FERTILIZANTE_MINERAL");
        await expect(busca).toBeVisible();
        await entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
        await expect(entrada.locator(".mt-product-selected")).toContainText("Ureia");
      } else {
        await expect(busca).toHaveCount(0);
        await expect(entrada.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true })).toHaveCount(0);
        if (tipo === "CORRECAO_SOLO") {
          await entrada.getByLabel("Nome do produto", { exact: true }).fill("Calcário dolomítico");
          await entrada.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_DOLOMITICO");
        }
        else if (tipo === "IRRIGACAO") {
          await entrada.getByLabel("Produto do catálogo").selectOption("ICV25-C46");
          await expect(entrada.getByLabel("Nome do produto", { exact: true })).toHaveCount(0);
        } else if (tipo === "DEFENSIVOS") {
          await entrada.getByLabel("Classe do defensivo").selectOption("HERBICIDA");
          await entrada.getByRole("button", { name: "Selecionar defensivo" }).click();
          await entrada.getByRole("option", { name: "Roundup Transorb", exact: true }).click();
        } else await entrada.getByLabel("Nome do produto", { exact: true }).fill(`Produto de ${nome}`);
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
  const produto = page.getByRole("region", { name: "Produto da entrada", exact: true });
  for (const campo of ["Tipo de entrada", "Tipo de corretivo", "Produto do catálogo"])
    await expect(produto.getByRole("combobox", { name: campo, exact: true })).toBeVisible();
  await expect(produto).not.toContainText(/planilha|ICV\s*Calc|Input Data!/i);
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
  await expect(page.getByLabel("Quantidade", { exact: true })).toHaveValue("100,00");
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
  await expect(primeira.getByLabel("Quantidade", { exact: true })).toHaveValue("100,00");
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
