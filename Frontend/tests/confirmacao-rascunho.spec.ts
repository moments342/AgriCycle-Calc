import { expect, test } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { abrir, backend, preparar } from './insumos-fixture';

test('produção e pendências aguardam o recibo mesmo quando a edição é desfeita', async ({ page, request }, info) => {
  const f = await preparar(request, true), inicial = await f.ler();
  const talhaoId = inicial.documento.talhaoIds[0];
  const documento = { ...inicial.documento, producao: { valor: '', unidade: 't', escala: 6 }, producaoTerritorial: { modo: 'DISTRIBUIDA', parcelas: [
    { talhaoId, declaracao: 'INFORMADO', quantidade: { valor: '6', unidade: 't', escala: 6 } },
  ] } };
  const resposta = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers,
    data: { documento, versaoEsperada: inicial.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  const antes = await f.ler();
  expect(antes.producaoTotal.valor).toBe('6');
  expect(antes.pendencias.length).toBeGreaterThan(0);
  await page.addInitScript(token => localStorage.setItem('agricycle-p03-token', token), f.token);
  await page.goto('/'); await abrir(page);
  await page.getByRole('button', { name: 'Perfil produtivo', exact: true }).click();
  const producao = page.getByLabel('Produção em Norte', { exact: true });
  const total = `Produção total: ${antes.producaoTotal.valor.replace('.', ',')} ${antes.producaoTotal.unidade}`;
  await expect(page.getByText(total, { exact: true })).toBeVisible();
  const pendencias = page.getByRole('region', { name: 'Verificação do preenchimento', exact: true });
  await pendencias.locator('summary').click();
  const tituloPendencias = await pendencias.locator('summary').innerText();
  await expect(pendencias.getByRole('button', { name: /^Corrigir / }).first()).toBeVisible();

  let perderRecibo = true;
  await page.route(`**/api/trabalho/ciclos/${f.ciclo.id}/documento`, async route => {
    if (perderRecibo) {
      perderRecibo = false;
      const resposta = await route.fetch(); expect(resposta.ok(), await resposta.text()).toBeTruthy();
      await route.abort('failed');
    } else await route.continue();
  });
  await producao.fill('9');
  await expect(page.getByText('Alterações sem confirmação', { exact: true })).toBeVisible();
  expect((await f.ler()).documento.producaoTerritorial.parcelas[0].quantidade.valor).toBe('9');
  await producao.fill('6');
  await expect(producao).toBeEnabled();
  await expect(page.getByText(total, { exact: true })).toHaveCount(0);
  await expect(page.getByText('Aguardando confirmação do salvamento para atualizar a produção total.', { exact: true })).toBeVisible();
  await expect(pendencias.locator('summary')).toHaveText('Pendências de preenchimento · Aguardando confirmação');
  await expect(pendencias.getByRole('listitem')).toHaveCount(0);
  await expect(pendencias.getByRole('button', { name: /^Corrigir / })).toHaveCount(0);
  await expect(pendencias.getByRole('status')).toContainText('Aguardando confirmação');
  await expect(page.getByRole('region', { name: 'Salvamento e navegação do Ciclo', exact: true }).getByRole('status')).toHaveAttribute('data-situacao', 'erro');
  await page.screenshot({ path: info.outputPath('confirmacao-pendente.png') });

  await page.getByRole('button', { name: 'Tentar salvar novamente', exact: true }).click();
  await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
  await expect(page.getByText(total, { exact: true })).toBeVisible();
  await expect(pendencias.locator('summary')).toHaveText(tituloPendencias);
  await expect(pendencias.getByRole('button', { name: /^Corrigir / }).first()).toBeVisible();
  expect((await f.ler()).documento.producaoTerritorial.parcelas[0].quantidade.valor).toBe('6');
});
