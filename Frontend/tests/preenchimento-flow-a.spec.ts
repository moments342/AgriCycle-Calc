import { test, expect, type APIRequestContext, type Page, type TestInfo } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function evidenciar(page: Page, info: TestInfo, nome: string) {
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath(nome + ".png"), fullPage: true });
  const cabecalho = page.locator(".mt-cycle-screen-head");
  if (await cabecalho.count()) await cabecalho.scrollIntoViewIfNeeded();
  await page.screenshot({ path: info.outputPath(nome + "-viewport.png") });
}

async function preparar(request: APIRequestContext, page: Page, comTalhoes = false) {
  const email = `flow-a-${randomUUID()}@agricycle.local`;
  const admin = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } })).json();
  const criado = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${admin.token}` },
    data: { nome: "Assistente do flow-a", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
  expect(criado.ok()).toBeTruthy();
  const temporario = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } })).json();
  expect((await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${temporario.token}` },
    data: { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" } })).ok()).toBeTruthy();
  const { token } = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Definitiva123!" } })).json();
  const headers = { Authorization: `Bearer ${token}` };
  async function post(path: string, data: object) {
    const response = await request.post(`${backend}/api/trabalho${path}`, { headers, data: { ...data, chaveIdempotente: randomUUID() } });
    expect(response.ok(), await response.text()).toBeTruthy();
    return response.json();
  }
  const projeto = await post("/projetos", { nome: "Cerrado", versaoEsperada: 0 });
  const fazenda = await post(`/projetos/${projeto.id}/fazendas`, { nome: "Horizonte", areaTotal: "100", areaProdutiva: "80", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: comTalhoes ? [{ nome: "Norte", area: "40" }, { nome: "Sul", area: "40" }] : [], versaoEsperada: 1 });
  const inv = await post(`/fazendas/${fazenda.id}/inventarios`, { nome: "Safra 2026", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: comTalhoes ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: fazenda.talhoes.map((t: { id: string }) => t.id), condicaoClimatica: "WARM", solo: { ph: "7.1", fonte: "Laudo do cenário de teste" }, versaoEsperada: 1 });
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir inventário Safra 2026", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Safra 2026", exact: true })).toBeVisible();
  return { headers, inv, fazenda, email, post };
}

test("ficha A reúne cultura, período, área e produção sem misturar parâmetros ambientais", async ({ page, request }, testInfo) => {
  await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Descreva o que foi produzido", exact: true })).toBeVisible();
  await expect(page.getByLabel("Cultura", { exact: true })).toBeVisible();
  await expect(page.getByLabel("Início do Ciclo", { exact: true })).toBeVisible();
  await expect(page.getByLabel("Área do Ciclo", { exact: true })).toBeVisible();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toBeVisible();
  await expect(page.getByLabel("Irrigação anual", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Cultura e período", exact: true })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Produção", exact: true })).toHaveCount(0);
  const insumos = page.getByRole("button", { name: "Insumos agrícolas", exact: true });
  await insumos.focus();
  await expect(insumos).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("heading", { name: "Organize o manejo do Ciclo", exact: true })).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(page.getByRole("button", { name: "Etapas agrícolas", exact: true })).toBeFocused();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await evidenciar(page, testInfo, "perfil-produtivo");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

for (const comTalhoes of [false, true]) {
  test(`preenche dois Ciclos completos ${comTalhoes ? "com" : "sem"} Talhões e consulta a prévia real`, async ({ page, request }, testInfo) => {
    const { headers, inv } = await preparar(request, page, comTalhoes);
    await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
    for (const numero of [1, 2]) {
      await page.getByLabel("Nome do Ciclo", { exact: true }).fill(numero === 1 ? "Milho verão" : "Trigo inverno");
      await page.getByLabel("Cultura", { exact: true }).selectOption(numero === 1 ? "maize" : "winter-wheat");
      await page.getByLabel("Início do Ciclo", { exact: true }).fill(numero === 1 ? "2026-01-01" : "2026-07-01");
      await page.getByLabel("Fim do Ciclo", { exact: true }).fill(numero === 1 ? "2026-06-30" : "2026-12-31");
      await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
      if (comTalhoes) {
        for (const nome of ["Norte", "Sul"]) {
          await page.getByRole("checkbox", { name: nome, exact: true }).check();
          await page.getByLabel(`Área do Ciclo em ${nome}`, { exact: true }).fill("1");
        }
        await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
        await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
        for (const nome of ["Norte", "Sul"]) {
          await page.getByLabel(`Situação da produção em ${nome}`, { exact: true }).selectOption("INFORMADO");
          await page.getByLabel(`Produção em ${nome}`, { exact: true }).fill("3");
        }
      } else await page.getByLabel("Produção colhida", { exact: true }).fill("6");
      await evidenciar(page, testInfo, `perfil-${comTalhoes}-${numero}`);
      await page.getByRole("button", { name: "Salvar e continuar", exact: true }).click();
      await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("FERTILIZACAO_BASE");
      await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
      await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
      await page.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
      await page.getByLabel("Produto do catálogo", { exact: true }).selectOption("Urea");
      await page.getByLabel("Produto ou operação", { exact: true }).fill("Ureia");
      await page.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
      await page.getByLabel("Quantidade", { exact: true }).fill("100");
      await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
      await page.getByRole("button", { name: "Abrir inventário Safra 2026", exact: true }).click();
      await page.getByRole("button", { name: `Retomar Ciclo ${numero}`, exact: true }).click();
      await expect(page.getByLabel("Quantidade", { exact: true })).toHaveValue("100");
      await evidenciar(page, testInfo, `insumos-${comTalhoes}-${numero}`);
      await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
      await evidenciar(page, testInfo, `conclusao-${comTalhoes}-${numero}`);
      await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
      await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
      await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
      if (numero === 1) await page.getByRole("button", { name: "Adicionar outro Ciclo", exact: true }).click();
    }
    const lista = await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json();
    expect(lista.ciclos.map((c: { estado: string }) => c.estado)).toEqual(["CONCLUIDO", "CONCLUIDO"]);
    // Oráculo já documentado na regressão de Amônia: 18,9 kg por Ciclo de 2 ha.
    await expect(page.getByText("18,900000 kg NH₃", { exact: true }).first()).toBeVisible();
    await evidenciar(page, testInfo, `previa-${comTalhoes}`);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  });
}

test("contexto fica no Inventário e parâmetros específicos retomam na seção salva", async ({ page, request }, testInfo) => {
  const { headers } = await preparar(request, page);
  await expect(page.getByRole("heading", { name: "Preparação salva", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Contexto ambiental preservado", exact: true })).toBeVisible();
  await evidenciar(page, testInfo, "escopo-contexto");
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  const criado = page.waitForResponse(r => r.url().endsWith("/ciclos") && r.request().method() === "POST");
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  const ciclo = await (await criado).json();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Soja de verão");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await page.getByLabel("Irrigação anual (mm/ano)", { exact: true }).fill("0");
  await page.getByLabel("Fonte da irrigação", { exact: true }).fill("Registro de sequeiro");
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra 2026", exact: true }).click();
  await page.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await expect(page.getByLabel("Irrigação anual (mm/ano)", { exact: true })).toHaveValue("0");
  await expect(page.getByRole("heading", { name: "Confira os parâmetros ambientais", exact: true })).toBeVisible();
  const salvo = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(salvo.pontoRetomada.subsecao).toBe("PARAMETROS");
  expect(salvo.documento.contextoAmbiental.irrigacaoMmAno.valor).toBe("0");
  expect(salvo.estado).toBe("RASCUNHO");
  await evidenciar(page, testInfo, "parametros-ambientais");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("retoma a última etapa adicionada e abre a visão geral sem perder o rascunho", async ({ page, request }, testInfo) => {
  await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  for (const tipo of ["CORRECAO_SOLO", "FERTILIZACAO_BASE"]) {
    await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption(tipo);
    await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  }
  await page.getByLabel("Nome da etapa", { exact: true }).fill("Adubação de plantio");
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra 2026", exact: true }).click();
  await page.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await expect(page.getByLabel("Nome da etapa", { exact: true })).toHaveValue("Adubação de plantio");
  await page.getByRole("button", { name: "Visão geral", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Visão geral do Inventário", exact: true })).toBeVisible();
  await evidenciar(page, testInfo, "visao-geral");
  await page.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await expect(page.getByLabel("Nome da etapa", { exact: true })).toHaveValue("Adubação de plantio");
});

test("preserva a seção atual quando a confirmação da retomada falha", async ({ page, request }) => {
  await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.route("**/retomada", route => route.abort("failed"));
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("Ainda não confirmamos onde você parou");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Confira os parâmetros ambientais", exact: true })).toBeVisible();
  await page.unroute("**/retomada");
  await page.getByRole("button", { name: "Confirmar seção atual", exact: true }).click();
  await expect(page.getByRole("alert")).toHaveCount(0);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Confira os parâmetros ambientais", exact: true })).toBeVisible();
});
