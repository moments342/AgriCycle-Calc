import type { Page, Locator } from "@playwright/test";

/** Mostra as pendências confirmadas pelo salvamento sem sair da etapa em edição. */
export async function mostrarPendencias(page: Page) {
  await page.getByText("Salvo no servidor", { exact: true }).waitFor();
  const painel = page.getByRole("region", { name: "Verificação do preenchimento", exact: true });
  if (await painel.locator("details").getAttribute("open") === null) await painel.locator("summary").click();
  return painel;
}

type Lote = {
  avaliacoes: { snapshotId?: string }[];
  snapshots: { id: string; motor: string; resultado: Record<string, unknown>; adaptacao: Record<string, unknown> }[];
};

/** O lote mais recente pode apontar para resultados preservados de um lote anterior. */
export function snapshotsDoUltimoLote(lotes: Lote[]) {
  const ids = new Set(lotes.at(-1)?.avaliacoes.map(a => a.snapshotId).filter(Boolean));
  return lotes.flatMap(lote => lote.snapshots).filter(snapshot => ids.has(snapshot.id));
}

export function snapshotDoUltimoLote(lotes: Lote[], motor: string) {
  const snapshot = snapshotsDoUltimoLote(lotes).find(s => s.motor === motor);
  if (!snapshot) throw new Error(`O último lote não referencia um resultado de ${motor}.`);
  return snapshot;
}

/** Cada cenário cria um responsável próprio com um Projeto e uma Fazenda. */
export async function abrirInventarioDaEquipe(page: Page, email: string, nome: string, destino: "Ciclos produtivos" | "Visão geral" = "Ciclos produtivos") {
  await page.getByLabel("Buscar projeto", { exact: true }).fill(email);
  await page.getByRole("row").filter({ hasText: email }).getByRole("button", { name: /^Abrir projeto / }).click();
  await page.getByRole("button", { name: /^Abrir Fazenda / }).click();
  await page.getByRole("button", { name: `Abrir inventário ${nome}`, exact: true }).click();
  if (destino === "Ciclos produtivos") await page.getByRole("button", { name: destino, exact: true }).click();
}

/** Os fluxos de preenchimento entram em Ciclos produtivos após abrir o painel inicial. */
export async function abrirInventarioPelaFazenda(page: Page, nome: string, destino: "Ciclos produtivos" | "Visão geral" = "Ciclos produtivos") {
  const inicio = () => page.getByRole("navigation", { name: "Navegação principal", exact: true }).getByRole("button", { name: "Meus projetos", exact: true }).click();
  await inicio();
  await page.locator(".mt-project").first().waitFor();
  const projetos = await page.locator(".mt-project").count();
  for (let projeto = 0; projeto < projetos; projeto++) {
    const cartao = page.locator(".mt-project").nth(projeto);
    const nomeProjeto = await cartao.locator("h3").innerText();
    await cartao.click();
    // A lista vazia pode aparecer antes de o projeto e suas fazendas chegarem da API.
    await page.getByRole("heading", { level: 1, name: nomeProjeto, exact: true }).waitFor();
    await page.locator(".mt-loading").waitFor({ state: "hidden" });
    const fazendas = await page.locator(".mt-farm button[aria-label^='Abrir Fazenda']").count();
    for (let fazenda = 0; fazenda < fazendas; fazenda++) {
      await page.locator(".mt-farm button[aria-label^='Abrir Fazenda']").nth(fazenda).click();
      await page.getByRole("region", { name: "Inventários", exact: true }).waitFor();
      const abrir = page.getByRole("button", { name: `Abrir inventário ${nome}`, exact: true });
      if (await abrir.count()) {
        await abrir.click();
        if (destino === "Ciclos produtivos") await page.getByRole("button", { name: destino, exact: true }).click();
        return;
      }
      await inicio(); await page.locator(".mt-project").nth(projeto).click();
    }
    await inicio();
  }
  throw new Error(`Inventário não encontrado no teste: ${nome}`);
}

/** Usa os disclosures reais para revelar os campos sem escrever no documento. */
export async function abrirDetalheInsumo(escopo: Page | Locator, titulo: string) {
  const resumo = escopo.locator('.mt-entry-complement > summary, .mt-stage-settings > summary').filter({ hasText: titulo });
  if (await resumo.locator('..').getAttribute('open') === null) await resumo.click();
}

export async function abrirAplicacao(item: Locator) {
  const detalhe = item.locator(':scope > details');
  if (await detalhe.getAttribute('open') === null) await detalhe.locator(':scope > summary').click();
}

export async function adicionarEtapa(page: Page, tipo?: string) {
  const criacao = page.locator('.mt-stage-create');
  if (await criacao.getAttribute('open') === null) await criacao.locator('summary').click();
  if (tipo) await page.getByLabel('Etapa a adicionar', { exact: true }).selectOption(tipo);
  await page.getByRole('button', { name: 'Adicionar etapa', exact: true }).click();
}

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
