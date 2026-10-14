import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { abrirContextoInventario } from "./percurso";

const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });
async function preparar(request: APIRequestContext) {
  async function post(path: string, data: unknown, token?: string) {
    const response = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy(); return response.json();
  }
  const email = `ph54-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente pH", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temp = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "SenhaFinalP03!" }, temp.token);
  const login = await post("/api/autenticacao/entrar", { email, senha: "SenhaFinalP03!" });
  const token = login.token;
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const projeto = await post("/api/trabalho/projetos", { nome: "pH", ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "pH", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], ...cmd(1) }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra pH", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "7.1" }, ...cmd(1) }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, schemaVersao: 11, nome: "Ciclo pH", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] },
      solo: { ph: "6.5", fonte: "Laudo histórico", personalizacao: { ativo: false, campos: ["ph"] } },
      entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } }] }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` }, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  return { email, token, inventario, ciclo, headers: { Authorization: `Bearer ${token}` } };
}

test("pH da etapa preserva seleção e valor, ajuda acessível e pendência após recarga", async ({ page, request }, testInfo) => {
  const f = await preparar(request);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function abrir() {
    await page.getByRole("button", { name: "Abrir inventário Safra pH", exact: true }).click();
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
    await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  }
  await abrir();
  const fatores = page.getByRole("region", { name: "Fatores da etapa", exact: true });
  const modo = fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  await expect(modo).not.toBeChecked();
  await expect(fatores.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
  await modo.check();
  const ph = fatores.getByLabel("pH específico da etapa", { exact: true });
  await expect(ph).toHaveValue("6,5");
  await expect(fatores.getByLabel(/Fonte/)).toHaveCount(0);
  const ajuda = fatores.getByRole("button", { name: "Ajuda sobre pH específico da etapa", exact: true });
  await ajuda.tap();
  await expect(fatores.getByRole("region", { name: "Ajuda: pH específico da etapa", exact: true })).toBeVisible();
  await fatores.getByRole("button", { name: "Fechar ajuda", exact: true }).click();
  await ajuda.focus(); await ajuda.press("Enter");
  await expect(fatores.getByRole("region", { name: "Ajuda: pH específico da etapa", exact: true })).toBeVisible();
  await ajuda.press("Escape"); await expect(ajuda).toBeFocused();
  await ph.fill("");
  await expect(ph).toHaveAttribute("aria-invalid", "true");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.reload(); await abrir();
  await expect(ph).toHaveValue("");
  await expect(modo).toBeChecked();
  await fatores.getByRole("button", { name: "Voltar ao automático", exact: true }).click();
  await expect(ph).toHaveCount(0);
  await fatores.getByRole("checkbox", { name: "Personalizar pH", exact: true }).check();
  await expect(ph).toHaveValue("");
  await ph.fill("7,1");
  await modo.uncheck(); await expect(ph).toHaveCount(0); await modo.check(); await expect(ph).toHaveValue("7,1");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath("ph-personalizado.png"), fullPage: true });
  await ajuda.tap(); await page.screenshot({ path: testInfo.outputPath("ph-ajuda.png"), fullPage: true }); await ajuda.press("Escape");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await abrirContextoInventario(page); await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(page.getByRole("region", { name: "Fatores da Revisão", exact: true })).toBeVisible();
  expect((await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json()).length).toBe(0);
});

test("contexto salva pH vazio, alterna herança e conclui Amônia sem citação", async ({ page, request }) => {
  const f = await preparar(request);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function contexto() {
    await page.getByRole("button", { name: "Abrir inventário Safra pH", exact: true }).click();
    await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  }
  await contexto();
  const fatores = page.getByRole("region", { name: "Fatores da Revisão", exact: true });
  const modo = fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  const ph = fatores.getByLabel("pH do solo", { exact: true });
  await expect(ph).toHaveValue("7,1"); await ph.fill("");
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  await page.reload(); await contexto(); await expect(ph).toHaveValue(""); await expect(ph).toHaveAttribute("aria-invalid", "true");
  await modo.uncheck();
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  await page.reload(); await contexto(); await expect(modo).not.toBeChecked();
  await modo.check(); await expect(ph).toHaveValue("");
  await fatores.getByRole("button", { name: "Voltar ao automático", exact: true }).click();
  await fatores.getByRole("checkbox", { name: "Personalizar pH", exact: true }).check();
  await ph.fill("7,1");
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await expect(page.getByText("18,900000 kg NH₃", { exact: true })).toBeVisible();
  const hist = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json();
  expect(hist).toHaveLength(1);
  expect(hist[0].snapshots.find((s: { motor: string }) => s.motor === "AMONIA").adaptacao.entrada.contexto.phSolo).toBe(7.1);
});

test("resposta de contexto sem referência mantém entrada necessária visível com modo desativado", async ({ page, request }) => {
  const f = await preparar(request);
  expect((await request.put(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/personalizacao`, { headers: f.headers,
    data: { schemaVersao: 2, solo: { ph: "", personalizacao: { ativo: false, campos: ["ph"] } }, versaoEsperada: 3, chaveIdempotente: randomUUID() } })).ok()).toBeTruthy();
  // Fixture na borda HTTP da apresentação; os comandos/observações de persistência continuam reais.
  await page.route("**/api/trabalho/**", async route => {
    if (route.request().method() !== "GET") return route.continue();
    const response = await route.fetch(), body = await response.json();
    for (const item of Array.isArray(body) ? body : [body]) {
      if (item.id === f.inventario.id && item.revisao) delete item.revisao.contexto.fatoresRegionais.soilPh;
      if (item.id === f.inventario.revisao.id && item.contexto) delete item.contexto.fatoresRegionais.soilPh;
    }
    await route.fulfill({ response, json: body });
  });
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra pH", exact: true }).click();
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  const fatores = page.getByRole("region", { name: "Fatores da Revisão", exact: true });
  await expect(fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).not.toBeChecked();
  const ph = fatores.getByLabel("pH do solo", { exact: true });
  await expect(ph).toBeVisible(); await expect(ph).toHaveAttribute("aria-invalid", "true");
  await expect(fatores.getByText("Não há referência válida de pH. Informe o dado necessário para as aplicações minerais.", { exact: true })).toBeVisible();
  await ph.fill("7,1");
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  const real = await (await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}`, { headers: f.headers })).json();
  expect(real.contexto.solo.ph).toBe(""); expect(real.contexto.solo.phNecessario).toBe("7.1"); expect(real.contexto.solo.personalizacao.ativo).toBe(false);
  expect(real.contexto.fatoresRegionais.soilPh).toBe("5.383696842944581");
});
