import { test, expect } from '@playwright/test';
import { preparar, abrir } from './insumos-fixture';
import { abrirDetalheInsumo } from './percurso';

test('geometria e separação de duas aplicações em 320, 390, 768 e 1440 px', async ({ page, request }, info) => {
  const f = await preparar(request, false);
  await page.addInitScript(t => localStorage.setItem('agricycle-p03-token', t), f.token);
  await page.goto('/'); await abrir(page);
  await page.getByRole('button', { name: '3. Fertilização de base', exact: true }).click();
  for (const [i, produto] of ['Ureia e nitrato de amônio (UAN)', 'Superfosfato triplo (TSP)'].entries()) {
    await page.getByRole('button', { name: 'Adicionar entrada', exact: true }).click();
    const item = page.getByRole('region', { name: `Entrada ${i + 1}`, exact: true });
    await item.getByRole('listbox', { name: 'Fertilizantes do catálogo' }).getByRole('option', { name: produto, exact: true }).click();
    await item.getByLabel('Quantidade', { exact: true }).fill(i ? '80' : '100');
  }
  await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
  const evidencias = [];
  for (const width of [320, 390, 768, 1440]) {
    await page.setViewportSize({ width, height: width < 500 ? 920 : 1000 });
    const itens = page.locator('.mt-entry');
    for (const estado of ['abertas', 'recolhidas', 'mistas']) {
      await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
      for (let i = 0; i < 2; i++) {
        const detalhe = itens.nth(i).locator(':scope > details');
        const abrir = estado === 'abertas' || (estado === 'mistas' && i === 0);
        if ((await detalhe.getAttribute('open') !== null) !== abrir) await detalhe.locator(':scope > summary').click();
      }
      await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
      const caixas = await itens.evaluateAll(lista => lista.map(el => {
        const r = el.getBoundingClientRect(), css = getComputedStyle(el);
        const resumo = getComputedStyle(el.querySelector(':scope > details > summary')!);
        return { x: r.x, right: r.right, top: r.top, bottom: r.bottom, border: css.borderTopWidth, radius: css.borderTopLeftRadius, color: css.borderColor, background: resumo.backgroundColor };
      }));
      expect(caixas[1].top - caixas[0].bottom).toBe(16);
      for (const caixa of caixas) { expect(caixa.border).toBe('1px'); expect(caixa.radius).toBe('10px'); expect(caixa.x).toBeGreaterThanOrEqual(0); expect(caixa.right).toBeLessThanOrEqual(width); }
      if (estado === 'mistas') expect(caixas[0].color).not.toBe(caixas[1].color);
      const controles = await itens.locator('input:visible, select:visible, .mt-entry-actions button:visible').evaluateAll(els => els.map(el => { const r = el.getBoundingClientRect(); return { x: r.x, right: r.right, height: r.height }; }));
      for (const c of controles) { expect(c.x).toBeGreaterThanOrEqual(0); expect(c.right).toBeLessThanOrEqual(width); expect(c.height).toBeGreaterThanOrEqual(44); }
      evidencias.push({ width, estado, caixas, controles: controles.length });
      await page.evaluate(() => window.scrollTo(0, 0));
      const painel = await page.locator('.mt-cycle-fields').boundingBox();
      await page.screenshot({ path: info.outputPath(`insumos-${width}-${estado}.png`), fullPage: true, clip: painel! });
    }
    // Os maiores nomes continuam dentro do painel e a rolagem das etapas é local.
    await abrirDetalheInsumo(page, 'Ajustar nome, situação e ordem da etapa');
    await page.getByLabel('Nome da etapa', { exact: true }).fill('Fertilização de base com identificação territorial extensa para conferir a quebra de texto');
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
    await page.getByLabel('Nome da etapa', { exact: true }).fill('Fertilização de base');
    await expect(page.getByText('Salvo no servidor', { exact: true })).toBeVisible();
    await page.locator('.mt-stage-settings > summary').click();
  }
  await info.attach('geometria.json', { body: JSON.stringify(evidencias, null, 2), contentType: 'application/json' });
});
