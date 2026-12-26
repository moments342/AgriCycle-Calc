import { test, expect, type APIRequestContext, type Page } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { preparar, abrir, backend } from './insumos-fixture';
import type { EntradaAgricola, EtapaAgricola } from '../src/ciclosApi';

async function prepararRevisao(request: APIRequestContext, distribuida = false) {
  const nome = `Revisão de manejo ${randomUUID().slice(0, 8)}`;
  const f = await preparar(request, distribuida, nome), atual = await f.ler();
  const medida = (valor: string, unidade = 'kg/ha') => ({ valor, unidade, escala: 6 });
  const entradas: EntradaAgricola[] = [
    { id: randomUUID(), produto: 'Urea Ammonium Nitrate (UAN)', tipo: 'FERTILIZANTE_MINERAL', declaracao: 'INFORMADO', quantidade: medida('100'), mineral: { grupo: 'UREA' } },
    { id: randomUUID(), produto: 'Triple superphosphate (TSP)', tipo: 'FERTILIZANTE_MINERAL', declaracao: 'INFORMADO', quantidade: medida('') },
  ];
  const etapa = (origem: EtapaAgricola, itens: EntradaAgricola[]) => ({ ...origem,
    entradas: distribuida ? [] : itens,
    recortes: distribuida ? origem.recortes!.map(r => ({ ...r, entradas: itens })) : [],
  });
  const documento = { ...atual.documento, nome: 'Milho — safra 2026', etapas: [
    etapa({ ...atual.documento.etapas[2], nome: 'Adubação de base' }, entradas),
    etapa(atual.documento.etapas[5], [{ id: randomUUID(), produto: '', tipo: 'DEFENSIVO', declaracao: 'INFORMADO', quantidade: medida('') }]),
  ], ...(distribuida ? { producao: medida('', 't'), producaoTerritorial: { modo: 'DISTRIBUIDA', parcelas: atual.documento.talhaoIds.map((talhaoId: string) => ({ talhaoId, declaracao: 'INFORMADO', quantidade: medida('6', 't') })) } } : {}) };
  const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers,
    data: { documento, versaoEsperada: atual.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return { ...f, nome, entradas, documento };
}

async function revisar(page: Page) {
  await page.getByRole('button', { name: 'Revisão e conclusão', exact: true }).click();
  await expect(page.getByRole('region', { name: 'Dados deste Ciclo', exact: true })).toBeVisible();
}

for (const distribuida of [false, true]) test(`[fluxo] revisão ${distribuida ? 'por Talhão' : 'consolidada'} edita e retorna ao mesmo destino`, async ({ page, request }) => {
  const f = await prepararRevisao(request, distribuida);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page, f.nome); await revisar(page);
  const resumo = page.getByRole('region', { name: 'Dados deste Ciclo', exact: true });
  const perfil = resumo.getByRole('region', { name: 'Perfil produtivo na revisão', exact: true });
  await expect(perfil).toContainText('Milho'); await expect(perfil).toContainText('2,00 ha');
  await expect(perfil).toContainText(distribuida ? 'Distribuída nos Talhões' : '6,00 t');
  const primeira = resumo.getByRole('article', { name: 'Revisão da aplicação Ureia e nitrato de amônio (UAN)', exact: true });
  await expect(primeira).toContainText('100,00 kg/ha'); await expect(primeira).toContainText(distribuida ? 'Norte' : 'Ciclo consolidado');
  await primeira.getByText('Composição e fontes da aplicação', { exact: true }).click();
  await expect(primeira).toContainText('Grupo mineral: Ureia e soluções UAN/UAS');
  const acao = resumo.locator(`[data-revisao-editar="${f.entradas[0].id}"]`);
  await acao.focus(); await acao.press('Enter');
  const quantidade = page.locator(`[data-entrada-id="${f.entradas[0].id}"]`).getByLabel('Quantidade', { exact: true });
  await expect(quantidade).toBeFocused(); await quantidade.fill('120');
  await page.getByRole('button', { name: 'Salvar e voltar à revisão', exact: true }).click();
  await expect(acao).toBeFocused(); await expect(primeira).toContainText('120,00 kg/ha');
  const salvo = await f.ler(), itens = distribuida ? salvo.documento.etapas[0].recortes[0].entradas : salvo.documento.etapas[0].entradas;
  expect(itens[0]).toMatchObject({ id: f.entradas[0].id, quantidade: { valor: '120', unidade: 'kg/ha' }, mineral: { grupo: 'UREA' } });
  expect(itens[1]).toEqual(f.entradas[1]);
  const editarEtapa = resumo.locator(`[data-revisao-editar="${salvo.documento.etapas[0].id}"]`);
  await editarEtapa.click(); await expect(page.getByLabel('Situação da etapa', { exact: true })).toBeFocused();
  await page.getByRole('button', { name: 'Salvar e voltar à revisão', exact: true }).click();
  await expect(editarEtapa).toBeFocused();
  const antesProducao = await f.ler();
  await resumo.getByRole('button', { name: 'Editar produção', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Descreva o que foi produzido', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Salvar e voltar à revisão', exact: true }).click();
  await expect(resumo.getByRole('button', { name: 'Editar produção', exact: true })).toBeFocused();
  expect((await f.ler()).documento).toEqual(antesProducao.documento);
});

test('[consulta] revisão abre detalhes e preserva o documento sem ações de edição', async ({ page, request }) => {
  const f = await prepararRevisao(request, true), antes = await f.ler();
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.admin);
  await page.goto('/'); await abrir(page, f.nome, true); await revisar(page);
  const resumo = page.getByRole('region', { name: 'Dados deste Ciclo', exact: true });
  await expect(resumo.locator('[data-revisao-editar]')).toHaveCount(0);
  await resumo.getByText('Composição e fontes da aplicação', { exact: true }).first().click();
  await expect(resumo).toContainText('Grupo mineral: Ureia e soluções UAN/UAS');
  await resumo.getByText('Ver dados e fontes de produção e carbono', { exact: true }).click();
  await expect(resumo.getByText('Base da produção: massa fresca colhida', { exact: true })).toHaveCount(1);
  await expect(resumo.getByText(/^Fração da área renovada por ano:/)).toHaveCount(1);
  const depois = await f.ler(); expect(depois.documento).toEqual(antes.documento); expect(depois.versao).toBe(antes.versao);
});

test('[geometria] revisão separa ações e dados em 320, 390, 768 e 1440 px', async ({ page, request }, info) => {
  const f = await prepararRevisao(request);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page, f.nome); await revisar(page);
  const resumo = page.getByRole('region', { name: 'Dados deste Ciclo', exact: true });
  const medidas = [];
  for (const width of [320, 390, 768, 1440]) {
    await page.setViewportSize({ width, height: width < 500 ? 920 : 1000 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    const botoes = await resumo.locator('.mt-review-edit').evaluateAll(els => els.map(el => {
      const r = el.getBoundingClientRect(); return { x: r.x, right: r.right, top: r.top, bottom: r.bottom, width: r.width, height: r.height };
    }));
    for (const botao of botoes) { expect(botao.x).toBeGreaterThanOrEqual(0); expect(botao.right).toBeLessThanOrEqual(width); expect(botao.height).toBeGreaterThanOrEqual(46); }
    for (const etapa of await resumo.locator('.mt-review-stage').all()) {
      const cabecalho = await etapa.locator(':scope > .mt-review-row').boundingBox();
      const aplicacao = await etapa.locator('.mt-review-application').first().boundingBox();
      expect(aplicacao!.y - cabecalho!.y - cabecalho!.height).toBeGreaterThanOrEqual(16);
    }
    for (const aplicacao of await resumo.locator('.mt-review-application').all()) {
      const cabecalho = await aplicacao.locator('.mt-review-row').boundingBox();
      const fatos = await aplicacao.locator('.mt-review-facts').boundingBox();
      expect(fatos!.y - cabecalho!.y - cabecalho!.height).toBeGreaterThanOrEqual(16);
    }
    await expect(resumo).toContainText('Quantidade a informar');
    await expect(resumo).not.toContainText('Quantidade pendente kg/ha');
    medidas.push({ width, botoes });
    await page.evaluate(() => window.scrollTo(0, 0));
    const painel = await page.locator('.mt-cycle-fields').boundingBox();
    await page.screenshot({ path: info.outputPath(`revisao-${width}.png`), fullPage: true, clip: painel! });
    if (width === 1440) await page.screenshot({ path: info.outputPath('revisao-inicio.png'), fullPage: true, clip: { ...painel!, height: Math.min(painel!.height, 1120) } });
  }
  await resumo.locator(`[data-revisao-editar="${f.documento.etapas[0].id}"]`).click();
  await page.getByLabel('Nome da etapa', { exact: true }).fill(`Manejo-${'x'.repeat(150)}`);
  await page.getByRole('button', { name: 'Salvar e voltar à revisão', exact: true }).click();
  for (const width of [320, 390, 768, 1440]) {
    await page.setViewportSize({ width, height: 920 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  }
  await info.attach('geometria.json', { body: JSON.stringify(medidas), contentType: 'application/json' });
});
