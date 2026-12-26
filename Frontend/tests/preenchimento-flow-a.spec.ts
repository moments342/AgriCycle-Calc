import { abrirInventarioPelaFazenda } from "./percurso";
import { adicionarEtapa, abrirDetalheInsumo, selecionarGrupoAmbiental } from "./percurso";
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
  // Os novos cartões criam uma safra por Talhão. A produção distribuída é de Ciclos anteriores sem estação.
  if (comTalhoes) {
    const caminho = `/revisoes/${inv.revisao.id}/ciclos`;
    for (let i = 0; i < 2; i++) {
      const { revisaoVersao } = await (await request.get(`${backend}/api/trabalho${caminho}`, { headers })).json();
      await post(caminho, { versaoEsperada: revisaoVersao });
    }
  }
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra 2026");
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
  await expect(page.getByLabel("Cultura", { exact: true }).locator('option[value="maize"]')).toHaveText("Milho");
  await expect(page.getByLabel("Cultura", { exact: true }).locator('option[value="soybeans"]')).toHaveText("Soja");
  await expect(page.getByText("Produção total colhida no Ciclo", { exact: true })).toBeVisible();
  const ajudaProducao = page.getByRole("button", { name: "Ajuda sobre produção total colhida", exact: true });
  await ajudaProducao.click();
  await expect(page.getByRole("region", { name: "Ajuda: produção total colhida", exact: true })).toContainText("3 t/ha em 2 ha correspondem a 6 t de produção total");
  await ajudaProducao.press("Escape");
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
  const pendencias = page.getByRole("region", { name: "Verificação do preenchimento", exact: true });
  await pendencias.locator("summary").click();
  await pendencias.getByRole("button", { name: "Corrigir Produção total colhida", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toBeFocused();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveAccessibleDescription(/Produção total colhida em kg ou t/);
  await page.getByLabel("Produção colhida", { exact: true }).scrollIntoViewIfNeeded();
  await page.screenshot({ path: testInfo.outputPath("producao-total.png") });
  // Ampliação no computador; no celular mantemos a largura suportada de 390 px.
  if (testInfo.project.name === "desktop") {
    await page.evaluate(() => { document.documentElement.style.zoom = "2"; });
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    await page.getByLabel("Produção colhida", { exact: true }).scrollIntoViewIfNeeded();
    await page.screenshot({ path: testInfo.outputPath("producao-zoom-200.png") });
    await page.evaluate(() => { document.documentElement.style.zoom = ""; });
  }
  await evidenciar(page, testInfo, "perfil-produtivo");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

for (const comTalhoes of [false, true]) {
  test(`preenche dois Ciclos completos ${comTalhoes ? "com" : "sem"} Talhões e consulta a prévia real`, async ({ page, request }, testInfo) => {
    const { headers, inv } = await preparar(request, page, comTalhoes);
    if (!comTalhoes) await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
    for (const numero of [1, 2]) {
      if (comTalhoes) await page.getByRole("button", { name: `Retomar preenchimento do Ciclo ${numero}`, exact: true }).click();
      await page.getByLabel("Nome do Ciclo", { exact: true }).fill(numero === 1 ? "Milho verão" : "Trigo inverno");
      await page.getByLabel("Cultura", { exact: true }).selectOption({ label: numero === 1 ? "Milho" : "Trigo de inverno" });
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
      await adicionarEtapa(page, "FERTILIZACAO_BASE");
      await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
      await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
      await page.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
      await page.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
      await page.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
      await expect(page.locator(".mt-product-selected")).toContainText("Ureia");
      await abrirDetalheInsumo(page, "Composição do produto");
      await page.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
      await page.getByLabel("Quantidade", { exact: true }).fill("100");
      await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
      await abrirInventarioPelaFazenda(page, "Safra 2026");
      await page.getByRole("button", { name: new RegExp(`^(Retomar preenchimento do Ciclo|Consultar Ciclo) ${numero}$`), exact: true }).click();
      await expect(page.getByLabel("Quantidade", { exact: true })).toHaveValue("100,00");
      await expect(page.getByRole("region", { name: "Resumo derivado da etapa", exact: true })).toContainText("Produtos informados · Ureia");
      await evidenciar(page, testInfo, `insumos-${comTalhoes}-${numero}`);
      await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
      await expect(page.getByText("Pendências de preenchimento (0)", { exact: true })).toBeVisible();
      await expect(page.getByText(/Mesmo sem pendências de preenchimento, alguns resultados podem continuar pendentes/)).toBeVisible();
      const resumo = page.getByRole("region", { name: "Dados deste Ciclo", exact: true });
      await expect(resumo).toContainText(numero === 1 ? "Milho" : "Trigo de inverno");
      await expect(resumo).toContainText("Grupo mineral: Ureia e soluções UAN/UAS");
      await expect(resumo).not.toContainText("UREA");
      await page.getByRole("button", { name: "Consultar requisitos dos cálculos", exact: true }).click();
      const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
      await expect(consulta.getByRole("article", { name: "Lixiviação de nitrato", exact: true })).toContainText("Requisitos pendentes para este cálculo");
      await consulta.screenshot({ path: testInfo.outputPath(`requisitos-${numero}.png`) });
      await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
      await evidenciar(page, testInfo, `conclusao-${comTalhoes}-${numero}`);
      await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
      await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
      if (numero === 1) await page.getByRole("button", { name: comTalhoes ? "Voltar aos Talhões" : "Adicionar outro Ciclo", exact: true }).click();
    }
    const lista = await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json();
    expect(lista.ciclos.map((c: { estado: string }) => c.estado)).toEqual(["CONCLUIDO", "CONCLUIDO"]);
    expect(lista.ciclos.map((c: { documento: { culturaCodigo: string; etapas: { entradas: { produto: string }[] }[] } }) =>
      [c.documento.culturaCodigo, c.documento.etapas[0].entradas[0].produto])).toEqual([["maize", "Urea"], ["winter-wheat", "Urea"]]);
    // Oráculo já documentado na regressão de Amônia: 18,9 kg por Ciclo de 2 ha.
    await expect(page.getByText("18,90 kg NH₃", { exact: true }).first()).toBeVisible();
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
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await page.getByLabel("Irrigação anual (mm/ano)", { exact: true }).fill("0");
  await expect(page.getByLabel("Fonte da irrigação", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra 2026");
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await expect(page.getByLabel("Irrigação anual (mm/ano)", { exact: true })).toHaveValue("0,00");
  await expect(page.getByRole("heading", { name: "Confira os parâmetros ambientais", exact: true })).toBeVisible();
  const salvo = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(salvo.pontoRetomada.subsecao).toBe("PARAMETROS:AGUA");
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
    await adicionarEtapa(page, tipo);
  }
  await abrirDetalheInsumo(page, "Ajustar nome, situação e ordem da etapa");
  await page.getByLabel("Nome da etapa", { exact: true }).fill("Adubação de plantio");
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra 2026");
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Nome da etapa", { exact: true })).toHaveValue("Adubação de plantio");
  await expect(page.getByRole("navigation", { name: "Áreas do Inventário", exact: true })).not.toBeVisible();
  await page.locator(".mt-inventory-tools > summary").focus();
  await page.keyboard.press("Enter");
  await page.getByRole("button", { name: "Visão geral", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Visão geral do Inventário", exact: true })).toBeVisible();
  await evidenciar(page, testInfo, "visao-geral");
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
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
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByRole("heading", { name: "Confira os parâmetros ambientais", exact: true })).toBeVisible();
});
