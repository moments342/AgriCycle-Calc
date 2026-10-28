import type { Page } from "@playwright/test";

export async function personalizarPh(page: Page, escopo: string) {
  if (escopo !== "da etapa") {
    const abrir = page.getByRole("button", { name: "Usar fatores personalizados", exact: true });
    await abrir.waitFor({ state: "visible" });
    if (await abrir.getAttribute("aria-expanded") === "false") await abrir.click();
  }
  const bloco = page.getByRole("region", { name: `Fatores ${escopo}`, exact: true });
  const modo = bloco.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  if (await modo.count()) await modo.check();
  await bloco.getByRole("checkbox", { name: "Personalizar pH", exact: true }).check();
}

export async function abrirGruposAmbientais(page: Page) {
  const grupos = page.locator(".mt-environment-navigation");
  if (await grupos.getAttribute("open") === null) await grupos.locator("summary").first().click();
}

export async function selecionarGrupoAmbiental(page: Page, nome: string) {
  await abrirGruposAmbientais(page);
  await page.getByRole("navigation", { name: "Grupos ambientais", exact: true }).getByRole("button", { name: nome, exact: true }).click();
}

/** Abre o editor pela navegação visível, sem mudar o documento. */
export async function selecionarParametroAmbiental(page: Page, campo: string) {
  const blocos: Record<string, string> = {
    soloErodidoMedidoKgHaAno: "Solo erodido", kErodibilidade: "Fatores de erosão", lsDeclividade: "Fatores de erosão",
    c1FatorCultura: "Fatores de erosão", c2FatorPreparoSolo: "Fatores de erosão", fatorPraticaConservacionista: "Fatores de erosão", rErosividade: "Fatores de erosão",
    teorFosforoTopsoilKgPKgSolo: "Fósforo para água superficial", fatorEnriquecimentoFosforo: "Fósforo para água superficial", fracaoSoloErodidoChegaRio: "Fósforo para água superficial",
    fatorAcumulacaoMetais: "Fatores compartilhados com metais pesados", fatorErosaoMetais: "Fatores compartilhados com metais pesados",
  };
  if (blocos[campo]) await page.getByRole("navigation", { name: "Blocos de erosão" }).getByRole("button", { name: blocos[campo], exact: true }).click();
  const seletor = page.locator(".mt-parameter-picker");
  if (await seletor.getAttribute("open") === null) await seletor.locator("summary").click();
  await page.locator(`[data-parametro="${campo}"]`).click();
}

export async function abrirContextoInventario(page: Page) {
  const contexto = page.locator(".mt-inventory-tools");
  if (await contexto.getAttribute("open") === null) await contexto.locator("summary").first().click();
}

export async function executarAcaoInventario(page: Page, nome: string) {
  const acao = page.getByRole("button", { name: nome, exact: true });
  if (!await acao.isVisible()) {
    const menu = page.locator(".mt-inventory-actions-menu");
    if (await menu.getAttribute("open") === null) await menu.locator("summary").click();
  }
  await acao.click();
}
