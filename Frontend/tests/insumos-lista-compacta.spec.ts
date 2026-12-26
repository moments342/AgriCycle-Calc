import { test, expect, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { preparar, abrir, etapas } from "./insumos-fixture";
import { adicionarEtapa, abrirDetalheInsumo } from "./percurso";

const entrada = (page: Page, posicao: number) => page.getByRole("region", { name: `Entrada ${posicao}`, exact: true });
const cabecalho = (item: Locator) => item.locator(":scope > details > summary");
const salvo = (page: Page) => expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();

for (const distribuida of [false, true]) test(`lista compacta preserva identidade, expansão e salvamento ${distribuida ? "por Talhão" : "consolidado"}`, async ({ page, request }) => {
  const f = await preparar(request, distribuida);
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), f.token);
  await page.goto("/"); await abrir(page);
  const nav = page.getByRole("navigation", { name: "Etapas selecionadas", exact: true });
  const etapa = nav.getByRole("button", { name: "3. Fertilização de base", exact: true });
  await etapa.click(); await expect(etapa).toHaveAttribute("aria-current", "step");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  const primeira = entrada(page, 1);
  await expect(primeira.getByLabel("Buscar produto no catálogo", { exact: true })).toBeFocused();
  await primeira.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  const quantidade = primeira.getByLabel("Quantidade", { exact: true });
  await expect(quantidade).toBeFocused();
  await quantidade.fill("0"); await expect(cabecalho(primeira)).toContainText("0,00 kg/ha");
  await expect(cabecalho(primeira)).toContainText("Dose informada");
  await quantidade.fill("-1"); await expect(cabecalho(primeira)).toContainText("Conferir quantidade");
  await quantidade.fill(""); await expect(cabecalho(primeira)).toContainText("Quantidade a informar");
  await quantidade.fill("100");
  await abrirDetalheInsumo(primeira, "Composição do produto");
  await primeira.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  const segunda = entrada(page, 2);
  await segunda.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Superfosfato triplo (TSP)", exact: true }).click();
  await segunda.getByLabel("Quantidade", { exact: true }).fill("80");
  await segunda.getByLabel("Unidade de quantidade", { exact: true }).selectOption("L/ha");
  await expect(page.getByRole("dialog", { name: "Trocar unidade" })).toContainText("não têm conversão direta");
  await page.getByRole("button", { name: "Manter 80 L/ha", exact: true }).click();
  await expect(cabecalho(segunda)).toContainText("80,00 L/ha");
  await segunda.getByLabel("Unidade de quantidade", { exact: true }).selectOption("kg/ha");
  await page.getByRole("button", { name: "Manter 80 kg/ha", exact: true }).click();
  await expect(etapa).toContainText("2 aplicações");
  const ids = await page.locator(".mt-entry").evaluateAll(itens => itens.map(i => i.getAttribute("data-entrada-id")));
  await cabecalho(primeira).focus(); await cabecalho(primeira).press("Enter");
  await expect(primeira.locator(":scope > details")).not.toHaveAttribute("open", "");
  await nav.getByRole("button", { name: "1. Correção do solo", exact: true }).click();
  await etapa.click();
  await expect(primeira.locator(":scope > details")).not.toHaveAttribute("open", "");
  await expect(segunda.locator(":scope > details")).toHaveAttribute("open", "");
  await cabecalho(primeira).click();
  await expect(primeira.getByLabel("Grupo do fertilizante", { exact: true })).toBeVisible();
  await segunda.getByRole("button", { name: "Subir entrada 2", exact: true }).focus();
  await page.keyboard.press("Enter");
  await expect(cabecalho(primeira)).toBeFocused();
  await expect(cabecalho(primeira)).toContainText("Superfosfato triplo");
  await expect(primeira.locator(":scope > details")).toHaveAttribute("open", "");
  const lerEntradas = async () => {
    const e = (await f.ler()).documento.etapas.find((e: { tipo: string }) => e.tipo === "FERTILIZACAO_BASE");
    return distribuida ? e.recortes[0].entradas : e.entradas;
  };
  await salvo(page); expect((await lerEntradas()).map((e: { id: string }) => e.id)).toEqual([ids[1], ids[0]]);
  await primeira.getByRole("button", { name: "Remover entrada", exact: true }).click();
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  await expect(primeira.getByRole("button", { name: "Remover entrada", exact: true })).toBeFocused();
  expect((await lerEntradas()).length).toBe(2);
  await primeira.getByRole("button", { name: "Remover entrada", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção da entrada", exact: true }).click();
  await expect(page.getByRole("button", { name: "Adicionar entrada", exact: true })).toBeFocused();
  await salvo(page); expect((await lerEntradas())[0].id).toBe(ids[0]);
  const antes = await lerEntradas();
  await page.reload(); await abrir(page);
  await expect(etapa).toHaveAttribute("aria-current", "step");
  await expect(etapa).toContainText("1 aplicação");
  await cabecalho(primeira).click(); await expect(quantidade).toHaveValue("100,00");
  expect(await lerEntradas()).toEqual(antes);
  const idEtapa = await page.locator('.mt-stage-detail').getAttribute('data-etapa-id');
  await abrirDetalheInsumo(page, "Ajustar nome, situação e ordem da etapa");
  await page.getByRole('button', { name: 'Mover etapa 3 para cima', exact: true }).click();
  await expect(page.locator('.mt-stage-settings > summary')).toBeFocused();
  await expect(page.locator('.mt-stage-detail')).toHaveAttribute('data-etapa-id', idEtapa!);
  await expect(nav.getByRole('button', { name: '2. Fertilização de base', exact: true })).toContainText('1 aplicação');
  await adicionarEtapa(page, 'IRRIGACAO');
  await page.getByRole('button', { name: 'Remover etapa', exact: true }).click();
  await expect(page.getByRole('dialog')).toContainText('incluindo os dados por Talhão');
  await page.getByRole('button', { name: 'Manter dados', exact: true }).click();
  await page.getByRole('button', { name: 'Remover etapa', exact: true }).click();
  await page.getByRole('button', { name: 'Confirmar remoção da etapa', exact: true }).click();
  await expect(page.locator('.mt-stage-create > summary')).toBeFocused();
  await salvo(page); expect((await f.ler()).documento.etapas).toHaveLength(etapas.length);
});

test("complementos reais de mineral manual, orgânico, vinhaça e defensivo persistem", async ({ page, request }) => {
  const f = await preparar(request, false);
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), f.token);
  await page.goto("/"); await abrir(page);
  await page.getByRole('button', { name: '3. Fertilização de base', exact: true }).click();
  for (const [i, tipo] of ['FERTILIZANTE_MINERAL', 'FERTILIZANTE_ORGANICO', 'VINHACA', 'DEFENSIVO'].entries()) {
    await page.getByRole('button', { name: 'Adicionar entrada', exact: true }).click();
    const item = entrada(page, i + 1);
    await item.getByLabel('Tipo de entrada', { exact: true }).selectOption(tipo);
    if (i === 0) await item.getByRole('button', { name: 'Produto não encontrado · informar manualmente', exact: true }).click();
    if (tipo === 'DEFENSIVO') {
      await item.getByLabel('Classe do defensivo').selectOption('OUTRO');
      await item.getByRole('button', { name: 'Selecionar defensivo' }).click();
      await item.getByRole('button', { name: 'Informar produto manualmente' }).click();
    }
    await item.getByLabel('Nome do produto', { exact: true }).fill(['Mistura 10–20–30', 'Esterco bovino', 'Vinhaça da usina', 'Defensivo do laudo'][i]);
    await item.getByLabel('Quantidade', { exact: true }).fill('100');
    if (i < 3) await abrirDetalheInsumo(item, 'Composição do produto');
    if (i === 0) {
      await item.getByLabel('Grupo do fertilizante', { exact: true }).selectOption('NPK_FERTILIZER');
      for (const [nome, valor] of [['N (%)','10'],['P₂O₅ (%)','20'],['K₂O (%)','30']]) await item.getByLabel(nome, { exact: true }).fill(valor);
      await item.getByLabel('Fonte de CO₂ fóssil da aplicação', { exact: true }).selectOption('NAO_FONTE_CO2_FOSSIL');
    } else if (i === 1) {
      await item.getByLabel('Grupo animal', { exact: true }).selectOption('CATTLE');
      await item.getByLabel('Tipo de esterco', { exact: true }).selectOption('STAPLE_MANURE');
      await item.getByLabel('Fator sazonal (%)', { exact: true }).fill('50');
      await item.getByLabel('N total do esterco (%)', { exact: true }).fill('2');
    } else if (i === 2) {
      await item.getByLabel('Unidade de quantidade', { exact: true }).selectOption('m3/ha');
      await page.getByRole("button", { name: "Manter 100 m3/ha", exact: true }).click();
      await item.getByRole('checkbox', { name: 'Usar fatores personalizados', exact: true }).check();
      await item.getByRole('checkbox', { name: 'Personalizar teor de N', exact: true }).check();
      await item.getByLabel('Teor de N da vinhaça (kg N/m³)', { exact: true }).fill('0,6');
    } else {
      await abrirDetalheInsumo(item, 'Resultados externos PestLCI');
      await item.getByRole('button', { name: 'Adicionar substância', exact: true }).click();
      await item.getByLabel('Substância', { exact: true }).fill('Substância do laudo');
      await item.getByLabel('Versão informada', { exact: true }).fill('PestLCI externo 1');
      for (const nome of ['Ar inicial (kg/ha)', 'Solo do campo inicial (kg/ha)', 'Fora do campo inicial (kg/ha)']) await item.getByLabel(nome, { exact: true }).fill('0');
    }
  }
  await salvo(page);
  const antes = (await f.ler()).documento.etapas[2].entradas;
  expect(antes[0].mineral.composicaoManual).toMatchObject({ percentualN: '10', percentualP2o5: '20', percentualK2o: '30' });
  expect(antes[1].esterco).toMatchObject({ grupoAnimal: 'CATTLE', tipo: 'STAPLE_MANURE', fatorSazonalPercentual: '50', percentualN: '2' });
  expect(antes[2].vinhaca.nitrogenioTotalKgNM3).toBe('0.6');
  expect(antes[3].pestLci[0].inicial.AIR.valor).toBe('0');
  await page.reload(); await abrir(page);
  await expect(cabecalho(entrada(page, 4))).toContainText('Defensivo do laudo');
  expect((await f.ler()).documento.etapas[2].entradas).toEqual(antes);
});

test("Administrador abre aplicações, complementos e ajuda sem escrever", async ({ page, request }) => {
  const nome = `Consulta de insumos ${randomUUID()}`;
  const f = await preparar(request, true, nome), inicial = await f.ler();
  // A fixture é salva pela API real antes da consulta do Administrador.
  const documento = { ...inicial.documento, etapas: inicial.documento.etapas.map((e: object, i: number) => i ? e : { ...e, recortes: [{ talhaoId: inicial.documento.talhaoIds[0], declaracao: 'INFORMADO', entradas: [{ id: randomUUID(), tipo: 'CORRETIVO', produto: 'Calcário para consulta', declaracao: 'INFORMADO', quantidade: { valor: '100', unidade: 'kg/ha', escala: 6 }, co2Fossil: { tipo: 'CALCARIO_DOLOMITICO' } }] }] }) };
  const r = await request.put(`http://127.0.0.1:18081/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento, versaoEsperada: inicial.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(r.ok(), await r.text()).toBeTruthy();
  const antes = await f.ler(), escritas: string[] = [];
  page.on('request', r => { if (/\/api\/trabalho\//.test(r.url()) && ['PUT','POST','PATCH','DELETE'].includes(r.method())) escritas.push(r.method() + ' ' + new URL(r.url()).pathname); });
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.admin);
  await page.goto('/'); await abrir(page, nome, f.email);
  await page.getByRole('button', { name: '1. Correção do solo', exact: true }).click();
  await cabecalho(entrada(page, 1)).focus(); await page.keyboard.press('Enter');
  await abrirDetalheInsumo(entrada(page, 1), 'Teores de metais');
  for (const controle of await page.locator('.mt-stage-detail input, .mt-stage-detail select, .mt-stage-detail textarea').all()) await expect(controle).toBeDisabled();
  await expect(page.getByRole('button', { name: 'Adicionar entrada', exact: true })).toBeDisabled();
  const ajuda = entrada(page, 1).getByRole('button', { name: /Ajuda sobre base analítica/ });
  await ajuda.click(); await expect(page.getByRole('region', { name: /Ajuda: base analítica/ })).toBeVisible();
  await page.keyboard.press('Escape'); await expect(ajuda).toBeFocused();
  expect(await f.ler()).toEqual(antes); expect(escritas).toEqual([]);
});

test('troca de produto cancela ou confirma a substituição dos complementos', async ({ page, request }) => {
  const f = await preparar(request, false);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await page.getByRole('button', { name: '3. Fertilização de base', exact: true }).click();
  await page.getByRole('button', { name: 'Adicionar entrada', exact: true }).click();
  const item = entrada(page, 1), quantidade = item.getByLabel('Quantidade', { exact: true });
  await item.getByRole('listbox', { name: 'Fertilizantes do catálogo' }).getByRole('option', { name: 'Ureia', exact: true }).click(); await quantidade.fill('50');
  await abrirDetalheInsumo(item, 'Composição do produto');
  await item.getByLabel('Grupo do fertilizante', { exact: true }).selectOption('UREA');
  await abrirDetalheInsumo(item, 'Teores de metais');
  await item.getByRole('button', { name: 'Informar teores manualmente', exact: true }).click();
  await item.getByLabel('Teor de Cu (mg/kg de produto)', { exact: true }).fill('12');
  await salvo(page); const antes = (await f.ler()).documento.etapas[2].entradas[0];
  await item.getByRole('button', { name: 'Trocar produto', exact: true }).click();
  await expect(item.getByLabel('Buscar produto no catálogo', { exact: true })).toBeFocused();
  const tsp = item.getByRole('listbox', { name: 'Fertilizantes do catálogo' }).getByRole('option', { name: 'Superfosfato triplo (TSP)', exact: true });
  await tsp.click(); await expect(page.getByRole('dialog')).toContainText('Quantidade, unidade e situação serão preservadas');
  await page.getByRole('button', { name: 'Manter produto atual', exact: true }).last().click();
  const busca = item.getByLabel('Buscar produto no catálogo', { exact: true });
  await expect(busca).toBeFocused();
  await expect(busca).toHaveAttribute('aria-activedescendant', (await tsp.getAttribute('id'))!);
  expect((await f.ler()).documento.etapas[2].entradas[0]).toEqual(antes);
  await tsp.click(); await page.getByRole('button', { name: 'Confirmar troca de produto', exact: true }).click();
  await expect(quantidade).toBeFocused();
  await expect(cabecalho(item)).toContainText('Superfosfato triplo (TSP)');
  await salvo(page); const depois = (await f.ler()).documento.etapas[2].entradas[0];
  expect(depois).toMatchObject({ id: antes.id, quantidade: antes.quantidade, declaracao: antes.declaracao });
  expect(depois.mineral).toBeUndefined(); expect(depois.metais).toBeUndefined();
});

test('desfazer o nome antes do autosave mantém a confirmação do documento original', async ({ page, request }) => {
  const f = await preparar(request, false);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await abrirDetalheInsumo(page, 'Ajustar nome, situação e ordem da etapa');
  const antes = await f.ler(), campo = page.getByLabel('Nome da etapa', { exact: true });
  const nome = await campo.inputValue(), escritas: string[] = [];
  page.on('request', r => { if (r.method() === 'PUT' && r.url().endsWith('/documento')) escritas.push(r.url()); });
  await campo.fill('Nome temporário'); await campo.fill(nome);
  await salvo(page);
  await page.waitForTimeout(700);
  expect((await f.ler()).documento).toEqual(antes.documento);
  expect((await f.ler()).versao).toBe(antes.versao); expect(escritas).toEqual([]);
});

test('desfazer com recibo incerto aguarda a recuperação antes de confirmar o documento', async ({ page, request }) => {
  const f = await preparar(request, false);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await abrirDetalheInsumo(page, 'Ajustar nome, situação e ordem da etapa');
  const antes = await f.ler(), campo = page.getByLabel('Nome da etapa', { exact: true });
  const nome = await campo.inputValue(), comandos: { chaveIdempotente: string }[] = [];
  let perderRecibo = true;
  await page.route(`**/api/trabalho/ciclos/${f.ciclo.id}/documento`, async route => {
    comandos.push(route.request().postDataJSON());
    if (perderRecibo) {
      perderRecibo = false;
      const resposta = await route.fetch(); expect(resposta.ok(), await resposta.text()).toBeTruthy();
      await route.abort('failed');
    } else await route.continue();
  });
  await campo.fill('Nome enviado com recibo perdido');
  await expect(page.getByText('Alterações sem confirmação', { exact: true })).toBeVisible();
  expect((await f.ler()).documento.etapas[0].nome).toBe('Nome enviado com recibo perdido');
  await campo.fill(nome);
  await expect(page.getByText('Alterações sem confirmação', { exact: true })).toBeVisible();
  await expect(page.getByText('Salvo no servidor', { exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Tentar salvar novamente', exact: true }).click();
  await salvo(page);
  const depois = await f.ler();
  expect(depois.documento).toEqual(antes.documento); expect(depois.versao).toBe(antes.versao + 2);
  expect(comandos).toHaveLength(3);
  expect(comandos[0].chaveIdempotente).toBe(comandos[1].chaveIdempotente);
  expect(comandos[2].chaveIdempotente).not.toBe(comandos[1].chaveIdempotente);
});
