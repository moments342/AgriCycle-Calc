import { snapshotDoUltimoLote, abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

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
      solo: { ph: "99", fonte: "Laudo histórico", personalizacao: { ativo: true, campos: ["ph"] } },
      entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } }] }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` }, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  const headers = { Authorization: `Bearer ${token}` };
  const revisao = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}`, { headers });
  expect(revisao.ok()).toBeTruthy();
  const versaoEsperada = (await revisao.json()).versao;
  return { email, token, inventario, ciclo, headers, versaoEsperada };
}

for (const origem of ["personalizado", "regional"] as const) test(`insumos herdam pH ${origem} sem escolha local e preservam ajuste antigo`, async ({ page, request }, testInfo) => {
  const f = await preparar(request);
  if (origem === "regional") {
    const resposta = await request.put(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/personalizacao`, { headers: f.headers,
      data: { schemaVersao: 2, solo: { personalizacao: { ativo: false, campos: ["ph"] } }, versaoEsperada: f.versaoEsperada, chaveIdempotente: randomUUID() } });
    expect(resposta.ok(), await resposta.text()).toBeTruthy();
  }
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email);
  await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function abrir() {
    await abrirInventarioPelaFazenda(page, "Safra pH");
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
    await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  }
  await abrir();
  const herdado = page.getByRole("region", { name: "pH utilizado nos insumos", exact: true });
  await expect(herdado).toContainText(origem === "regional" ? "Referência regional" : "pH 7,10 · Ajuste da Revisão");
  await expect(page.getByRole("region", { name: "Fatores da etapa", exact: true })).toHaveCount(0);
  await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("checkbox", { name: "Personalizar pH", exact: true })).toHaveCount(0);
  await herdado.screenshot({ path: testInfo.outputPath(`ph-herdado-${origem}.png`) });
  await page.reload(); await abrir();
  await expect(herdado).toContainText(origem === "regional" ? "Referência regional" : "Ajuste da Revisão");
  const atual = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  expect(atual.documento.etapas[0].solo).toMatchObject({ ph: "99", fonte: "Laudo histórico", personalizacao: { ativo: true, campos: ["ph"] } });
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const historico = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json();
  const amonia = snapshotDoUltimoLote(historico, "AMONIA");
  expect(amonia.adaptacao).toMatchObject({ entrada: { contexto: { phSolo: origem === "regional" ? 5.383696842944581 : 7.1 } } });
  expect(amonia.resultado.totalKgNh3Talhao).toBe(origem === "regional" ? 17.82 : 18.9);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("contexto salva pH vazio, alterna herança e calcula Amônia sem citação", async ({ page, request }) => {
  const f = await preparar(request);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function contexto() {
    await abrirInventarioPelaFazenda(page, "Safra pH");
    await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  }
  await contexto();
  const historico = async () => {
    const resposta = await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers });
    expect(resposta.ok()).toBeTruthy();
    return resposta.json();
  };
  const original = await historico();
  expect(original).toHaveLength(1);
  expect(snapshotDoUltimoLote(original, "AMONIA").resultado.totalKgNh3Talhao).toBeCloseTo(18.9);
  const fatores = page.getByRole("region", { name: "Fatores da Revisão", exact: true });
  const modo = fatores.getByRole("checkbox", { name: "Personalizar pH", exact: true });
  const ph = fatores.getByLabel("pH do solo", { exact: true });
  await expect(ph).toHaveValue("7,10"); await ph.fill("");
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  await page.reload(); await contexto(); await expect(ph).toHaveValue(""); await expect(ph).toHaveAttribute("aria-invalid", "true");
  await modo.uncheck();
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  const regional = await historico();
  expect(snapshotDoUltimoLote(regional, "AMONIA").resultado.totalKgNh3Talhao).toBeCloseTo(17.82);
  await page.reload(); await contexto();
  await page.getByRole("button", { name: "Usar fatores personalizados", exact: true }).click(); await expect(modo).not.toBeChecked();
  await modo.check(); await expect(ph).toHaveValue("");
  await fatores.getByRole("button", { name: "Voltar ao valor default", exact: true }).click();
  await fatores.getByRole("checkbox", { name: "Personalizar pH", exact: true }).check();
  await ph.fill("7,1");
  await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click();
  await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await expect(page.getByText("18,90 kg NH₃", { exact: true })).toBeVisible();
  const hist = await historico();
  expect(hist.length).toBeGreaterThan(regional.length);
  expect(hist[0]).toEqual(original[0]);
  expect(snapshotDoUltimoLote(hist, "AMONIA").adaptacao).toMatchObject({ entrada: { contexto: { phSolo: 7.1 } } });
});

test("resposta de contexto sem referência mantém entrada necessária visível com modo desativado", async ({ page, request }) => {
  const f = await preparar(request);
  expect((await request.put(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/personalizacao`, { headers: f.headers,
    data: { schemaVersao: 2, solo: { ph: "", personalizacao: { ativo: false, campos: ["ph"] } }, versaoEsperada: f.versaoEsperada, chaveIdempotente: randomUUID() } })).ok()).toBeTruthy();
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
  await abrirInventarioPelaFazenda(page, "Safra pH");
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  const fatores = page.getByRole("region", { name: "Fatores da Revisão", exact: true });
  await expect(page.getByRole("button", { name: "Usar fatores personalizados", exact: true })).toHaveAttribute("aria-expanded", "false");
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
