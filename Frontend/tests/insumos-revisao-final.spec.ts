import { test, expect } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { preparar, abrir, backend } from './insumos-fixture';
import { abrirAplicacao } from './percurso';

test('pendência genérica do recorte leva à declaração do Talhão correto', async ({ page, request }) => {
  const f = await preparar(request, true), inicial = await f.ler();
  const documento = { ...inicial.documento, etapas: inicial.documento.etapas.map((etapa: { recortes: object[] }, i: number) => i ? etapa : {
    ...etapa, recortes: etapa.recortes.map(recorte => ({ ...recorte, declaracao: 'AUSENTE' })),
  }) };
  const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers,
    data: { documento, versaoEsperada: inicial.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  expect((await f.ler()).pendencias.some((p: { campo: string }) => p.campo.includes('/talhao:'))).toBe(true);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await page.getByRole('button', { name: '3. Fertilização de base', exact: true }).click();
  const pendencias = page.getByRole('region', { name: 'Verificação do preenchimento', exact: true });
  await pendencias.locator('summary').click();
  await pendencias.getByRole('button', { name: 'Corrigir Correção do solo', exact: true }).click();
  const recorte = page.getByRole('region', { name: 'Recorte Norte', exact: true });
  await expect(recorte.getByLabel('Situação do recorte', { exact: true })).toBeFocused();
  await expect(recorte.getByLabel('Situação do recorte', { exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: '1. Correção do solo', exact: true })).toHaveAttribute('aria-current', 'step');
  await recorte.getByLabel('Situação do recorte', { exact: true }).selectOption('NAO_OCORREU');
  await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
  expect((await f.ler()).documento.etapas[0].recortes[0].declaracao).toBe('NAO_OCORREU');
});

test('resumo da etapa aguarda o recibo mesmo ao desfazer a dose para o último valor confirmado', async ({ page, request }) => {
  const f = await preparar(request, false), inicial = await f.ler();
  const documento = { ...inicial.documento, etapas: inicial.documento.etapas.map((etapa: object, i: number) => i ? etapa : { ...etapa,
    entradas: [{ id: randomUUID(), produto: 'Calcário da revisão', tipo: 'CORRETIVO', declaracao: 'INFORMADO', quantidade: { valor: '100', unidade: 'kg/ha', escala: 6 }, co2Fossil: { tipo: 'CALCARIO_DOLOMITICO' } }],
  }) };
  const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers,
    data: { documento, versaoEsperada: inicial.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await page.getByRole('button', { name: '1. Correção do solo', exact: true }).click();
  await abrirAplicacao(page.getByRole('region', { name: 'Entrada 1', exact: true }));
  const quantidade = page.getByLabel('Quantidade', { exact: true });
  const resumo = page.getByRole('region', { name: 'Resumo derivado da etapa', exact: true });
  await resumo.locator('summary').first().click();
  await expect(resumo).toContainText('100 kg/ha');
  let perderRecibo = true;
  await page.route(`**/api/trabalho/ciclos/${f.ciclo.id}/documento`, async route => {
    if (perderRecibo) {
      perderRecibo = false;
      const resposta = await route.fetch(); expect(resposta.ok(), await resposta.text()).toBeTruthy();
      await route.abort('failed');
    } else await route.continue();
  });
  await quantidade.fill('200');
  await expect(page.getByText('Alterações sem confirmação', { exact: true })).toBeVisible();
  await quantidade.fill('100');
  await expect(resumo).toContainText('Aguardando a confirmação do salvamento dos campos atuais.');
  await expect(resumo.getByText('100 kg/ha', { exact: true })).toHaveCount(0);
  expect((await f.ler()).documento.etapas[0].entradas[0].quantidade.valor).toBe('200');
  await page.getByRole('button', { name: 'Tentar salvar novamente', exact: true }).click();
  await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
  await expect(resumo).not.toContainText('Aguardando a confirmação');
  await expect(resumo).toContainText('100 kg/ha');
  expect((await f.ler()).documento.etapas[0].entradas[0].quantidade.valor).toBe('100');
});

test('pendência de teor sem referência abre os metais sem ativar edição manual', async ({ page, request }) => {
  const f = await preparar(request, false);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await page.getByRole('button', { name: '1. Correção do solo', exact: true }).click();
  await page.getByRole('button', { name: 'Adicionar entrada', exact: true }).click();
  const entrada = page.getByRole('region', { name: 'Entrada 1', exact: true });
  await entrada.getByLabel('Nome do produto', { exact: true }).fill('Calcário da revisão');
  await entrada.getByLabel('Tipo de corretivo', { exact: true }).selectOption('CALCARIO_DOLOMITICO');
  await entrada.getByLabel('Quantidade', { exact: true }).fill('100');
  await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
  const antes = await f.ler();
  await page.getByRole('button', { name: 'Cálculos deste Ciclo', exact: true }).click();
  await page.getByRole('article', { name: 'Metais pesados', exact: true }).getByRole('button', { name: 'Preencher Teor de Cd da aplicação', exact: true }).click();
  const metais = entrada.getByRole('region', { name: 'Teores de metais da entrada', exact: true });
  await expect(metais).toBeVisible();
  await expect(metais).toBeFocused();
  await expect(metais.getByRole('button', { name: 'Informar teores manualmente', exact: true })).toBeVisible();
  const consultado = await f.ler();
  expect(consultado.documento).toEqual(antes.documento); expect(consultado.versao).toBe(antes.versao);
  await metais.getByRole('button', { name: 'Informar teores manualmente', exact: true }).click();
  await metais.getByLabel('Teor de Cd (mg/kg de produto)', { exact: true }).fill('0');
  await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
  expect((await f.ler()).documento.etapas[0].entradas[0].metais.teores.valores.cd).toBe('0');
});
