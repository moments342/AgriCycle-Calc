import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page, type Locator } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
async function preparar(request: APIRequestContext, page: Page) {
  async function post(path: string, data: object, token?: string) {
    const response = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy(); return response.json();
  }
  const email = `adapt-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Teste responsivo", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Teste responsivo", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda fictícia", areaTotal: "10", areaProdutiva: "10",
    regiaoId: "MESORREGIAO:AGRESTE ALAGOANO", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Adaptação de Ciclos", dataInicial: "2026-01-01", dataFinal: "2026-12-31",
    modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6", fonte: "Laudo fictício" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Adaptação de Ciclos");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  return async () => (await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers: { Authorization: `Bearer ${token}` } })).json()).documento;
}

async function conferirLargura(page: Page) {
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  const cortados = await page.locator(".mt-cycle-editor input, .mt-cycle-editor select, .mt-cycle-editor button").evaluateAll(elements => elements
    .filter(e => e.getClientRects().length).filter(e => { const r = e.getBoundingClientRect(); return r.left < 0 || r.right > innerWidth + 1; }).map(e => e.outerHTML));
  expect(cortados).toEqual([]);
  const pequenos = await page.locator(".mt-cycle-editor button, .mt-cycle-editor summary").evaluateAll(elements => elements
    .filter(e => e.getClientRects().length).filter(e => {
      const r = e.getBoundingClientRect();
      // A ajuda inline tem alvo próprio, verificado também em ajudas-layout.ts.
      if (e.matches(".mt-context-help-trigger")) return r.width !== 24 || r.height !== 24;
      return r.width < 44 || r.height < 44;
    }).map(e => e.textContent));
  expect(pequenos).toEqual([]);
}
async function conferirFocoVisivel(campo: Locator) {
  expect(await campo.evaluate(e => {
    const r = e.getBoundingClientRect();
    const barra = document.querySelector(".mt-cycle-savebar")!;
    const limite = getComputedStyle(barra).position === "sticky" ? barra.getBoundingClientRect().bottom : 0;
    return r.top >= limite && r.bottom <= innerHeight;
  })).toBe(true);
}

test("campos, correção, salvamento e percurso continuam acessíveis ao redimensionar", async ({ page, request }, info) => {
  const erros: string[] = []; page.on("pageerror", error => erros.push(error.message));
  const ler = await preparar(request, page);
  const barra = page.getByRole("region", { name: "Salvamento e navegação do Ciclo", exact: true });
  const area = page.getByLabel("Área do Ciclo", { exact: true });
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho de teste com identificação extensa da produção e do manejo");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Produção colhida", { exact: true }).fill("6,25");
  await area.fill("-1");
  await expect(area).toHaveAttribute("aria-invalid", "true");
  await expect(area).toHaveAccessibleDescription(/Unidade: ha.*Área do Ciclo/);
  await expect.poll(async () => (await ler()).area.valor).toBe("-1");
  await conferirLargura(page);
  await page.locator(".mt-cycle-pending summary").click();
  await page.getByRole("button", { name: "Corrigir Área do Ciclo", exact: true }).click();
  await expect(area).toBeFocused();
  await conferirFocoVisivel(area);
  await page.screenshot({ path: info.outputPath("campo-erro.png") });
  await area.fill("2");
  await expect(barra.getByRole("status")).toHaveText("Salvo no servidor");
  await page.locator(".mt-cycle-content").screenshot({ path: info.outputPath("perfil.png") });

  // Uma falha de transporte não confirma o dado nem permite perder o rascunho.
  const rota = "**/api/trabalho/ciclos/*/documento";
  await page.route(rota, route => route.abort("failed"));
  await area.fill("3,75");
  await expect(barra.getByRole("status")).toHaveText("Alterações sem confirmação");
  await page.getByRole("button", { name: "Ver resultados", exact: true }).scrollIntoViewIfNeeded();
  if (page.viewportSize()!.height > 480) await expect(barra).toBeInViewport();
  await page.screenshot({ path: info.outputPath("falha-salvamento.png") });
  await barra.getByRole("button", { name: "Ver falha no salvamento", exact: true }).click();
  const alerta = page.getByRole("alert").filter({ hasText: "Não recebemos a confirmação do salvamento" });
  await expect(alerta).toBeFocused();
  await conferirLargura(page);
  expect((await ler()).area.valor).toBe("2");
  await page.unroute(rota);
  await page.getByRole("button", { name: "Tentar salvar novamente", exact: true }).click();
  await expect(barra.getByRole("status")).toHaveText("Salvo no servidor");
  expect((await ler()).area.valor).toBe("3.75");

  for (const nome of ["Insumos agrícolas", "Parâmetros ambientais", "Revisão do Ciclo", "Perfil produtivo"]) {
    await barra.getByRole("button", { name: "Ir ao percurso", exact: true }).focus();
    await page.keyboard.press("Enter");
    await expect(page.locator(".mt-cycle-guide button[aria-current]")).toBeFocused();
    await conferirFocoVisivel(page.locator(".mt-cycle-guide button[aria-current]"));
    const destino = page.getByRole("button", { name: nome, exact: true });
    if (info.project.use.hasTouch) await destino.tap();
    else await destino.click();
    await conferirLargura(page);
    await page.screenshot({ path: info.outputPath(`${nome}.png`) });
  }
  // Mudar a largura durante a edição conserva valor, unidade e navegação.
  await page.setViewportSize({ width: 844, height: 390 });
  await area.focus();
  await conferirFocoVisivel(area);
  await conferirLargura(page);
  await expect(area).toHaveValue("3,75");
  await expect(page.getByLabel("Unidade de produção colhida", { exact: true })).toHaveValue("t");
  const ver = page.getByRole("button", { name: "Ver resultados", exact: true });
  await ver.scrollIntoViewIfNeeded();
  await expect(ver).toBeInViewport();
  await ver.focus(); await ver.press("Enter");
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  const editar = page.getByRole("button", { name: "Editar Ciclo 1", exact: true });
  await editar.scrollIntoViewIfNeeded();
  await expect(editar).toBeInViewport();
  await page.screenshot({ path: info.outputPath("previa-horizontal.png") });
  await editar.click();
  await expect(area).toHaveValue("3,75");
  expect(erros).toEqual([]);
});
