import { abrirInventarioPelaFazenda } from "./percurso";
import { adicionarEtapa, abrirDetalheInsumo, abrirAplicacao, personalizarPh, selecionarGrupoAmbiental } from "./percurso";
import { etapas } from "./insumos-fixture";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function preparar(request: APIRequestContext, ajustesSolo = false, tresTalhoes = false) {
  async function post(path: string, data: unknown, token?: string) {
    const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(resposta.ok()).toBeTruthy(); return resposta.json();
  }
  const email = `territorial-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente territorial", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Território agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda territorial", areaTotal: "10", areaProdutiva: "10",
    regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [{ nome: "Norte", area: "3" },
      ...(tresTalhoes ? [{ nome: "Sul", area: "5" }, { nome: "Leste", area: "2" }] : [{ nome: "Sul", area: "7" }])], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra territorial", dataInicial: "2026-01-01", dataFinal: "2026-12-31",
    modoTerritorial: "COM_TALHOES", talhaoIds: fazenda.talhoes.map((t: { id: string }) => t.id), condicaoClimatica: "WARM",
    solo: ajustesSolo ? { ph: "6.2", fonte: "Laudo geral" } : null,
    solosTalhoes: ajustesSolo ? fazenda.talhoes.map((t: { id: string; nome: string }, i: number) => ({ talhaoId: t.id, solo: { ph: i === 0 ? "5.5" : "7.1", fonte: `Laudo ${t.nome}` } })) : [],
    versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}

async function criarCicloLegado(request: APIRequestContext, token: string, revisaoId: string) {
  const url = `${backend}/api/trabalho/revisoes/${revisaoId}/ciclos`;
  const headers = { Authorization: `Bearer ${token}` };
  const listagem = await request.get(url, { headers });
  const { revisaoVersao } = await listagem.json();
  const criado = await request.post(url, { headers, data: { versaoEsperada: revisaoVersao, chaveIdempotente: randomUUID() } });
  expect(criado.ok(), await criado.text()).toBeTruthy();
}

async function preencherCiclo(page: Page, request: APIRequestContext, ajustesSolo = false) {
  const { email, token, inventario } = await preparar(request, ajustesSolo);
  await criarCicloLegado(request, token, inventario.revisao.id);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Safra por Talhão");
  await page.getByLabel("Cultura", { exact: true }).selectOption({ index: 1 });
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("5");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01"); await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check(); await page.getByRole("checkbox", { name: "Sul", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByLabel("Área do Ciclo em Sul", { exact: true }).fill("3");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click(); await page.getByLabel("Produção colhida", { exact: true }).fill("10");
  return { token, inventario };
}

test("troca de unidade da produtividade confirma antes de salvar e preserva a produção ao converter", async ({ page, request }, info) => {
  const { token, inventario } = await preparar(request);
  await page.addInitScript(valor => localStorage.setItem("agricycle-p03-token", valor), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("article", { name: "Norte", exact: true }).getByRole("button", { name: "Iniciar ciclo de verão", exact: true }).click();
  const produtividade = page.getByLabel("Produtividade do Talhão", { exact: true });
  const unidade = page.getByLabel("Unidade de produtividade do talhão", { exact: true });
  const dialogo = page.getByRole("dialog", { name: "Trocar unidade", exact: true });
  const ler = async () => {
    const r = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
    return (await r.json()).ciclos[0];
  };
  await unidade.selectOption("kg/ha");
  await expect(dialogo).toHaveCount(0);
  await produtividade.fill("6500");
  await expect.poll(async () => (await ler()).producaoTotal?.valor).toBe("19.5");
  const original = await ler();
  await unidade.focus();
  await unidade.selectOption("t/ha");
  await expect(dialogo).toContainText("Produção de 19,5 t");
  await expect(dialogo).toContainText("Produção de 19.500 t");
  await page.screenshot({ path: info.outputPath("troca-unidade.png") });
  await page.keyboard.press("Escape");
  await expect(dialogo).toHaveCount(0);
  await expect(unidade).toBeFocused();
  await expect(unidade).toHaveValue("kg/ha");
  await expect(produtividade).toHaveValue("6500,00");
  expect((await ler()).versao).toBe(original.versao);

  await unidade.selectOption("t/ha");
  await dialogo.getByRole("button", { name: /^Converter para 6,5 t\/ha/ }).click();
  await expect(produtividade).toHaveValue("6,50");
  await expect.poll(ler).toMatchObject({
    documento: { safra: { produtividade: { valor: "6.5", unidade: "t/ha" } } }, producaoTotal: { valor: "19.5" },
  });
  await unidade.selectOption("kg/ha");
  await dialogo.getByRole("button", { name: /^Manter 6,5 kg\/ha/ }).click();
  await expect.poll(async () => (await ler()).producaoTotal.valor).toBe("0.0195");
  await unidade.selectOption("t/ha");
  await expect(dialogo).toContainText("0,0065 t/ha");
  await expect(dialogo.getByRole("button", { name: /Converter para/ })).toHaveCount(0);
  await dialogo.getByRole("button", { name: "Cancelar" }).click();
  await expect(unidade).toHaveValue("kg/ha");
});

test("irrigação da safra usa a área do Talhão e permite voltar ao lançamento", async ({ page, request }) => {
  const { token } = await preparar(request);
  await page.addInitScript(valor => localStorage.setItem("agricycle-p03-token", valor), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("article", { name: "Norte", exact: true }).getByRole("button", { name: "Iniciar ciclo de verão", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.locator(".mt-stage-create > summary").click();
  await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("IRRIGACAO");
  await expect(page.getByRole("radio", { name: /energia/i })).toHaveCount(0);
  await page.getByLabel("Produto do catálogo", { exact: true }).selectOption("ICV25-C46");
  await expect(page.getByLabel("Nome do produto", { exact: true })).toHaveCount(0);
  await page.getByLabel("Unidade de quantidade", { exact: true }).selectOption("m3");
  await page.getByLabel("Quantidade", { exact: true }).fill("300");
  await expect(page.getByText(/Irrigação anual do Ciclo · 10,00 mm\/ano/)).toBeVisible();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await expect(page.getByRole("status", { name: "Irrigação anual dos insumos" })).toContainText("10,00 mm/ano");
  await page.getByRole("button", { name: "Ver irrigação nos insumos", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Irrigação", exact: true })).toBeVisible();
});

test("inicia e retoma a safra no cartão do Talhão", async ({ page, request }, info) => {
  const { token, inventario } = await preparar(request);
  await page.addInitScript(valor => localStorage.setItem("agricycle-p03-token", valor), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra territorial", "Visão geral");
  await expect(page.getByText("Nenhum ciclo ativo")).toBeVisible();
  await expect(page.getByRole("button", { name: /Iniciar ciclo/i })).toHaveCount(0);
  await page.getByRole("button", { name: "Ver ciclos produtivos" }).click();
  const norte = page.getByRole("article", { name: "Norte", exact: true });
  const sul = page.getByRole("article", { name: "Sul", exact: true });
  await expect(norte.getByText("3,00 ha")).toBeVisible();
  await expect(sul.getByText("7,00 ha")).toBeVisible();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toHaveCount(0);
  await page.screenshot({ path: info.outputPath("cartoes-talhoes.png"), fullPage: true });

  await norte.getByRole("button", { name: "Iniciar ciclo de verão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo de verão Norte", exact: true })).toBeVisible();
  for (const rotulo of ["Área cultivada", "Área do Ciclo", "Produção colhida", "Nome do Ciclo", "Talhão"]) {
    await expect(page.getByLabel(rotulo, { exact: true })).toHaveCount(0);
  }
  await expect(page.getByRole("region", { name: "Ocupação simultânea", exact: true })).toHaveCount(0);
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-04-30");
  await page.getByLabel("Produtividade do Talhão", { exact: true }).fill("4,2");
  await page.getByLabel("Produtividade do Talhão", { exact: true }).blur();
  await expect(page.getByLabel("Produtividade do Talhão", { exact: true })).toHaveValue("4,20");
  await page.screenshot({ path: info.outputPath("produtividade-talhao.png"), fullPage: true });

  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await expect(page.getByText(/Carbono efetivo: 0,48 fração/)).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(norte.getByText("Milho · 4,20 t/ha")).toBeVisible();
  await expect(norte.getByText("Dados preenchidos", { exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("ciclos-produtivos.png"), fullPage: true });
  await page.getByRole("button", { name: "Visão geral", exact: true }).click();
  const resumo = page.getByRole("region", { name: "Talhões do Inventário" });
  await expect(resumo.getByRole("row").filter({ hasText: "Norte" })).toContainText("Milho");
  await expect(resumo.getByText("Sem ciclo")).toHaveCount(3);
  await expect(resumo.getByRole("button", { name: /Retomar Ciclo 1/ })).toBeVisible();
  await expect(page.getByRole("button", { name: /Iniciar ciclo/ })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("painel-talhoes.png"), fullPage: true });
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await expect(sul.getByRole("button", { name: "Iniciar ciclo de verão", exact: true })).toBeVisible();
  await norte.getByRole("button", { name: "Iniciar ciclo de inverno", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo de inverno Norte", exact: true })).toBeVisible();
  await expect(page.getByLabel("Produtividade do Talhão", { exact: true })).toHaveValue("");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await norte.getByRole("button", { name: "Retomar Ciclo de verão Norte", exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produtividade do Talhão", { exact: true })).toHaveValue("4,20");

  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
  expect(resposta.ok()).toBeTruthy();
  const { ciclos } = await resposta.json();
  expect(ciclos.map((c: { producaoTotal: { valor: string } }) => c.producaoTotal.valor)).toEqual(["12.6", ""]);
});

test("reutiliza dados por estação uma vez e preserva as edições de cada Talhão", async ({ page, request }, info) => {
  const { token, inventario } = await preparar(request, false, true);
  await page.addInitScript(valor => localStorage.setItem("agricycle-p03-token", valor), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  const iniciar = (nome: string, estacao: string) => page.getByRole("article", { name: nome, exact: true })
    .getByRole("button", { name: `Iniciar ciclo de ${estacao}`, exact: true }).click();
  const voltar = () => page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const cultura = page.getByLabel("Cultura", { exact: true });
  const produtividade = page.getByLabel("Produtividade do Talhão", { exact: true });
  const inicio = page.getByLabel("Início do Ciclo", { exact: true });
  const fim = page.getByLabel("Fim do Ciclo", { exact: true });
  await iniciar("Norte", "verão");
  await cultura.selectOption("maize");
  await inicio.fill("2026-01-01");
  await fim.fill("2026-04-30");
  await produtividade.fill("4,2");
  await voltar();
  await iniciar("Sul", "verão");
  const verao = page.getByRole("dialog", { name: "Reutilizar dados do ciclo de verão?" });
  await expect(verao).toContainText("Ciclo de verão Norte");
  await expect(verao).toContainText("Milho · 4,20 t/ha");
  await page.screenshot({ path: info.outputPath("reutilizar-safra.png") });
  await page.keyboard.press("Escape");
  await expect(verao).toHaveCount(0);
  await iniciar("Sul", "verão");
  await verao.getByRole("button", { name: "Reutilizar dados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo de verão Sul", exact: true })).toBeVisible();
  await expect(cultura).toHaveValue("maize");
  await expect(produtividade).toHaveValue("4,20");
  await expect(inicio).toHaveValue("2026-01-01");
  await expect(fim).toHaveValue("2026-04-30");
  await produtividade.fill("6");
  await voltar();
  await expect(page.getByRole("button", { name: "Retomar Ciclo de verão Sul" })).toBeVisible();
  await page.reload();
  await iniciar("Leste", "verão");
  await expect(produtividade).toHaveValue("4,20");
  await voltar();
  await iniciar("Sul", "inverno");
  await expect(produtividade).toHaveValue("");
  await expect(cultura).toHaveValue("");
  await cultura.selectOption("soybeans");
  await produtividade.fill("2,8");
  await page.goBack();
  await expect(page.getByRole("button", { name: "Retomar Ciclo de inverno Sul" })).toBeVisible();
  await iniciar("Norte", "inverno");
  const inverno = page.getByRole("dialog", { name: "Reutilizar dados do ciclo de inverno?" });
  await expect(inverno).toContainText("Ciclo de inverno Sul");
  await expect(inverno).toContainText("Soja · 2,80 t/ha");
  await inverno.getByRole("button", { name: "Começar em branco" }).click();
  await expect(cultura).toHaveValue("");
  await voltar();
  await iniciar("Leste", "inverno");
  await expect(produtividade).toHaveValue("");
  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
  const { ciclos } = await resposta.json();
  expect(ciclos.map((c: { producaoTotal: { valor: string } }) => c.producaoTotal.valor)).toEqual(["12.6", "30", "8.4", "14", "", ""]);
});

test("omite Colheita e Transporte interno e mantém Material disponível no Plantio", async ({ page, request }) => {
  const { token, inventario } = await preparar(request);
  await page.addInitScript(valor => localStorage.setItem("agricycle-p03-token", valor), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("article", { name: "Norte", exact: true }).getByRole("button", { name: "Iniciar ciclo de verão" }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.locator(".mt-stage-create > summary").click();
  const seletor = page.getByLabel("Etapa a adicionar", { exact: true });
  await expect(seletor.locator("option")).toHaveText(["Selecione a etapa", ...etapas.map(([, nome]) => nome)]);
  await seletor.selectOption("PLANTIO");
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await expect(entrada.getByRole("radio", { name: "Semente", exact: true })).toBeChecked();
  await expect(entrada.getByRole("radio", { name: /^(Operação|Combustível)$/ })).toHaveCount(0);
  await expect(entrada.locator('option[value="OPERACAO"], option[value="COMBUSTIVEL"]')).toHaveCount(0);
  await entrada.getByRole("radio", { name: "Material", exact: true }).check();
  await entrada.getByLabel("Nome do produto", { exact: true }).fill("Caixa");
  await page.getByRole("button", { name: "Adicionar outro insumo", exact: true }).click();
  await expect(page.getByRole("region", { name: "Entrada 2" }).getByRole("radio", { name: "Semente", exact: true })).toBeChecked();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByRole("button", { name: "Retomar Ciclo de verão Norte" })).toBeVisible();
  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
  const { ciclos } = await resposta.json();
  expect(ciclos[0].documento.etapas).toHaveLength(1);
  const [plantio] = ciclos[0].documento.etapas;
  expect(plantio.tipo).toBe("PLANTIO");
  expect(plantio.recortes[0].entradas.map((entrada: { tipo: string }) => entrada.tipo)).toEqual(["MATERIAL", "SEMENTE"]);
});

test("abre o catálogo pela etapa e registra queima nos parâmetros do Talhão", async ({ page, request }, info) => {
  const { token, inventario } = await preparar(request);
  await page.addInitScript(valor => localStorage.setItem("agricycle-p03-token", valor), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("article", { name: "Norte", exact: true }).getByRole("button", { name: "Iniciar ciclo de verão" }).click();
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-04-30");
  await page.getByLabel("Produtividade do Talhão", { exact: true }).fill("5,25");
  await page.getByRole("button", { name: "Salvar e continuar", exact: true }).click();
  await expect(page.getByRole("button", { name: "Queima de biomassa", exact: true })).toHaveCount(0);
  async function escolherEtapa(tipo: string) {
    await page.locator(".mt-stage-create > summary").click();
    const escolha = page.getByLabel("Etapa a adicionar", { exact: true });
    const titulo = (await escolha.locator(`option[value="${tipo}"]`).innerText()).trim();
    await escolha.selectOption(tipo);
    await expect(page.locator(".mt-stage-detail h3").first()).toHaveText(titulo);
    const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
    await expect(entrada.getByLabel("Quantidade", { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Adicionar entrada", exact: true })).toHaveCount(0);
    return entrada;
  }

  const corretivo = await escolherEtapa("CORRECAO_SOLO");
  await corretivo.getByLabel("Produto do catálogo", { exact: true }).selectOption({ label: "Calcário dolomítico" });
  await expect(corretivo.getByLabel("Tipo de corretivo", { exact: true })).toHaveValue("CALCARIO_DOLOMITICO");
  await corretivo.getByLabel("Quantidade", { exact: true }).fill("100");

  const plantio = await escolherEtapa("PLANTIO");
  await plantio.getByLabel("Material de plantio", { exact: true }).selectOption("MUDA");
  await plantio.getByLabel("Nome do produto", { exact: true }).fill("Muda");
  await plantio.getByLabel("Unidade de quantidade", { exact: true }).selectOption("un/ha");
  await plantio.getByLabel("Quantidade", { exact: true }).fill("250");

  const adubo = await escolherEtapa("FERTILIZACAO_BASE");
  for (const tipo of ["Fertilizante orgânico", "Fertilizante foliar", "Vinhaça", "Cinzas da cana", "Torta de filtro"]) {
    await expect(adubo.getByRole("radio", { name: tipo, exact: true })).toBeVisible();
  }
  await adubo.getByLabel("Buscar produto no catálogo", { exact: true }).fill("sulfato de amônio");
  await adubo.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Sulfato de amônio (AS)", exact: true }).click();
  await adubo.getByLabel("Quantidade", { exact: true }).fill("75,5");
  await page.getByRole("button", { name: "Adicionar outro insumo", exact: true }).click();
  const outroAdubo = page.getByRole("region", { name: "Entrada 2", exact: true });
  await outroAdubo.getByRole("radio", { name: "Fertilizante orgânico", exact: true }).check();
  await outroAdubo.getByLabel("Grupo animal", { exact: true }).selectOption("POULTRY");
  await outroAdubo.getByLabel("Tipo de esterco", { exact: true }).selectOption("PULLET_LITTER");
  await expect(outroAdubo.getByLabel("Nome do produto", { exact: true })).toHaveValue("Cama de frangas");
  await outroAdubo.getByLabel("Quantidade", { exact: true }).fill("50");
  await page.screenshot({ path: info.outputPath("insumos-subitens.png"), fullPage: true });

  const defensivo = await escolherEtapa("DEFENSIVOS");
  const seletor = defensivo.getByRole("button", { name: "Selecionar defensivo", exact: true });
  const buscaDefensivo = defensivo.getByRole("combobox", { name: "Buscar no catálogo", exact: true });
  const opcoes = defensivo.getByRole("listbox", { name: "Defensivos do catálogo", exact: true });
  await expect(defensivo.getByRole("radio", { name: "Embalagem" })).toHaveCount(0);
  const classe = defensivo.getByLabel("Classe do defensivo", { exact: true });
  await expect(classe).toBeFocused();
  await expect(seletor).toBeDisabled();
  await classe.selectOption("HERBICIDA");
  await expect(seletor).toHaveAttribute("aria-expanded", "false");
  await seletor.click();
  await expect(buscaDefensivo).toBeFocused();
  const roundup = opcoes.getByRole("option", { name: "Roundup Transorb", exact: true });
  await expect(roundup).toBeAttached();
  await expect(opcoes.getByRole("option", { name: "Pratico", exact: true })).toHaveCount(0);
  await expect(opcoes.getByRole("option", { name: "Abacus HC", exact: true })).toHaveCount(0);
  await page.screenshot({ path: info.outputPath("defensivos-seletor-aberto.png") });
  await buscaDefensivo.press("Escape");
  await expect(seletor).toBeFocused();
  await expect(opcoes).toHaveCount(0);
  await seletor.click();
  await buscaDefensivo.fill("produto fora do catálogo");
  await expect(defensivo.getByRole("status")).toHaveText("Nenhum defensivo encontrado.");
  await defensivo.getByRole("button", { name: "Informar produto manualmente", exact: true }).click();
  await expect(defensivo.getByLabel("Nome do produto", { exact: true })).toBeFocused();
  await defensivo.getByRole("button", { name: "Usar catálogo de defensivos", exact: true }).click();
  await expect(seletor).toBeFocused();
  await seletor.click();
  await buscaDefensivo.fill("Roundup Transorb");
  await buscaDefensivo.press("ArrowDown");
  await expect(buscaDefensivo).toHaveAttribute("aria-activedescendant", (await roundup.getAttribute("id"))!);
  await buscaDefensivo.press("Enter");
  await expect(defensivo.getByLabel("Classe do defensivo", { exact: true })).toHaveValue("HERBICIDA");
  await defensivo.getByLabel("Quantidade", { exact: true }).fill("2");
  const selecionado = defensivo.getByRole("button", { name: "Roundup Transorb", exact: true });
  await classe.selectOption("FUNGICIDA");
  const confirmarTroca = page.getByRole("dialog", { name: "Trocar produto da aplicação" });
  await confirmarTroca.getByRole("button", { name: "Manter produto atual", exact: true }).click();
  await expect(selecionado).toBeVisible();
  await expect(classe).toHaveValue("HERBICIDA");
  await classe.selectOption("FUNGICIDA");
  await confirmarTroca.getByRole("button", { name: "Confirmar troca de produto", exact: true }).click();
  await seletor.click();
  await expect(roundup).toHaveCount(0);
  await expect(opcoes.getByRole("option", { name: "Pratico", exact: true })).toBeAttached();
  await expect(opcoes.getByRole("option", { name: "Defensivo não especificado", exact: true })).toHaveCount(0);
  await buscaDefensivo.fill("pyraclostrobin");
  await opcoes.getByRole("option", { name: "Abacus HC", exact: true }).click();
  await expect(classe).toHaveValue("FUNGICIDA");
  const dose = defensivo.getByLabel("Quantidade", { exact: true });
  await expect(dose).toBeFocused();
  await expect(dose).toHaveValue("2");
  await dose.blur();
  await expect(dose).toHaveValue("2,00");

  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Queima de biomassa");
  await page.getByLabel("Situação da queima", { exact: true }).selectOption("NAO_OCORREU");
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  const parametros = page.getByRole("region", { name: "Parâmetros ambientais na revisão", exact: true });
  await expect(parametros.getByText("Não ocorreu", { exact: true })).toBeVisible();
  await parametros.getByRole("button", { name: "Editar queima", exact: true }).click();
  await expect(page.getByLabel("Situação da queima", { exact: true })).toHaveValue("NAO_OCORREU");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByRole("button", { name: "Retomar Ciclo de verão Norte", exact: true })).toBeVisible();

  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
  const { ciclos } = await resposta.json();
  expect(ciclos[0].pontoRetomada.subsecao).toBe("QUEIMA");
  expect(ciclos[0].documento.etapas[2].recortes[0].entradas).toHaveLength(2);
  expect(ciclos[0].documento.etapas[3].recortes[0].entradas[0]).toMatchObject({
    classeDefensivo: "FUNGICIDA", produto: "Abacus HC", quantidade: { valor: "2" },
  });
  expect(ciclos[0].documento.queima.consolidada.declaracao).toBe("NAO_OCORREU");

  await page.getByRole("article", { name: "Sul", exact: true }).getByRole("button", { name: "Iniciar ciclo de verão" }).click();
  await page.getByRole("button", { name: "Reutilizar dados", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const etapas = page.getByRole("navigation", { name: "Etapas selecionadas" });
  await etapas.getByRole("button", { name: "1. Correção do solo" }).click();
  await abrirAplicacao(page.getByRole("region", { name: "Entrada 1", exact: true }));
  await expect(page.getByLabel("Tipo de corretivo", { exact: true })).toHaveValue("CALCARIO_DOLOMITICO");
  await etapas.getByRole("button", { name: "3. Fertilização de base" }).click();
  await abrirAplicacao(outroAdubo);
  await expect(outroAdubo.getByLabel("Tipo de esterco", { exact: true })).toHaveValue("PULLET_LITTER");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Queima de biomassa");
  await expect(page.getByLabel("Situação da queima", { exact: true })).toHaveValue("NAO_OCORREU");
});

test("preenche parcelas exatas e retoma a área territorial", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("Nenhuma pendência de preenchimento", { exact: true })).toBeVisible();
  await page.reload(); await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Área do Ciclo em Norte", { exact: true })).toHaveValue("2,00");
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveValue("3,00");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("areas-territoriais.png"), fullPage: true });
});

test("troca a fonte da produção com confirmação e consulta o total derivado", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await expect(page.getByRole("dialog")).toContainText("O valor consolidado será retirado");
  await page.getByRole("button", { name: "Manter fonte atual", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).blur();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveValue("10,00");
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveCount(0);
  await page.getByLabel("Situação da produção em Norte", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Produção em Norte", { exact: true }).fill("2");
  await page.getByLabel("Situação da produção em Sul", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Unidade de produção em sul", { exact: true }).selectOption("kg");
  await page.getByLabel("Produção em Sul", { exact: true }).fill("3000");
  await expect(page.getByText("Produção total: 5,00 t", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("producao-distribuida.png"), fullPage: true });
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("Nenhuma pendência de preenchimento", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveValue("3000,00");
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("CONSOLIDADA");
  await expect(page.getByRole("dialog")).toContainText("As parcelas de produção serão retiradas");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveCount(0);
});

test("compara áreas produção e entradas territoriais entre duas abas", async ({ page, request, context }, testInfo) => {
  const { email, token, inventario } = await preparar(request);
  const headers = { Authorization: `Bearer ${token}` };
  const resposta = await request.post(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers, data: { versaoEsperada: 1, chaveIdempotente: randomUUID() } });
  expect(resposta.ok()).toBeTruthy(); const ciclo = await resposta.json();
  const ids: string[] = inventario.revisao.contexto.talhoes.map((t: { id: string }) => t.id);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, schemaVersao: 11, nome: "Comparação territorial", culturaCodigo: inventario.revisao.contexto.catalogos.culturas.dados[0].codigo,
    dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("5", "ha"), producao: medida("", "t"), talhaoIds: ids,
    areasTalhoes: ids.map((talhaoId, i) => ({ talhaoId, area: medida(i === 0 ? "2" : "3", "ha") })),
    producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map((talhaoId, i) => ({ talhaoId, declaracao: "INFORMADO", quantidade: medida(i === 0 ? "2" : "3", "t") })) },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "DISTRIBUIDA", talhaoIds: ids }, entradas: [], solo: { ph: "8", fonte: "Análise da etapa", personalizacao: { ativo: true, campos: ["ph"], camposConvertidos: ["ph"] } },
      recortes: ids.map((talhaoId, i) => ({ talhaoId, declaracao: i === 0 ? "INFORMADO" : "NAO_OCORREU", entradas: i === 0 ? [{ id: randomUUID(), produto: "Material Norte", tipo: "MATERIAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha") }] : [] })) }] };
  expect((await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } })).ok()).toBeTruthy();
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function abrir(p: Page) {
    await abrirInventarioPelaFazenda(p, "Safra territorial");
    await p.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
    await p.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  }
  await abrir(page);
  const outra = await context.newPage(); await outra.goto("/"); await abrir(outra);
  await page.getByRole("region", { name: "Entrada 1", exact: true }).locator("summary").click();
  await outra.getByRole("region", { name: "Entrada 1", exact: true }).locator("summary").click();
  await page.getByLabel("Quantidade", { exact: true }).fill("111");
  await expect(page.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  await outra.getByLabel("Quantidade", { exact: true }).fill("222");
  await expect(outra.getByRole("alert")).toContainText("Outra aba");
  await outra.getByRole("button", { name: "Comparar com o servidor", exact: true }).click();
  const local = outra.getByRole("region", { name: "Nesta tela", exact: true });
  const servidor = outra.getByRole("region", { name: "No servidor", exact: true });
  await expect(local).toBeVisible();
  await expect(local).toContainText("Material Norte: 222,00 kg/ha");
  await expect(servidor).toContainText("Material Norte: 111,00 kg/ha");
  await expect(local).toContainText("Produção total em Sul: 3,00 t");
  await expect(local).toContainText("Área em Norte: 2,00 ha");
  await expect(local).toContainText("Referência regional");
  await expect(local).not.toContainText("Ajuste da etapa");
  await local.screenshot({ path: testInfo.outputPath("comparacao-territorial.png") });
  expect(await outra.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await outra.getByRole("button", { name: "Usar meus campos após comparação", exact: true }).click();
  await expect(outra.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  const reconciliado = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(reconciliado.documento.etapas[0].solo).toEqual(documento.etapas[0].solo);
  expect(reconciliado.documento.etapas[0].recortes[0].entradas[0].quantidade.valor).toBe("222");
  await outra.close();
});

test("classifica ocupação simultânea por Talhão e retoma o consórcio", async ({ page, request }, testInfo) => {
  const { token, inventario } = await preencherCiclo(page, request);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true })).toBeVisible();
  await criarCicloLegado(request, token, inventario.revisao.id);
  await page.reload();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 2", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Segundo cultivo");
  await page.getByLabel("Cultura", { exact: true }).selectOption({ index: 2 });
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("5");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-12-31");
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check();
  await page.getByRole("checkbox", { name: "Sul", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByLabel("Área do Ciclo em Sul", { exact: true }).fill("3");
  const ocupacao = page.getByRole("region", { name: "Ocupação simultânea", exact: true });
  await expect(ocupacao).toBeVisible();
  await ocupacao.getByLabel("Ocupação com Ciclo 1 em Norte", { exact: true }).selectOption("AREAS_SEPARADAS");
  await ocupacao.getByLabel("Ocupação com Ciclo 1 em Sul", { exact: true }).selectOption("AREAS_SEPARADAS");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("10");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 2$/, exact: true }).click();
  await page.getByText(/Pendências de preenchimento/).click();
  await expect(page.getByText(/A ocupação simultânea excede a capacidade de Norte/)).toBeVisible();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await ocupacao.getByLabel("Ocupação com Ciclo 1 em Norte", { exact: true }).selectOption("CONSORCIO");
  await expect(page.getByText("Pendências de preenchimento (0)", { exact: true })).toBeVisible();
  await ocupacao.screenshot({ path: testInfo.outputPath("ocupacao-simultanea.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 2$/, exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(ocupacao.getByLabel("Ocupação com Ciclo 1 em Norte", { exact: true })).toHaveValue("CONSORCIO");
  await expect(ocupacao.getByLabel("Ocupação com Ciclo 1 em Sul", { exact: true })).toHaveValue("AREAS_SEPARADAS");
});

test("preserva dados do Talhão retirado até remoção explícita", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    await page.getByLabel(`Situação da produção em ${nome}`, { exact: true }).selectOption("INFORMADO");
    await page.getByLabel(`Produção em ${nome}`, { exact: true }).fill(nome === "Norte" ? "2" : "3");
  }
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    const recorte = page.getByRole("region", { name: `Recorte ${nome}`, exact: true });
    await recorte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
    await recorte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await recorte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
    await recorte.getByLabel("Nome do produto", { exact: true }).fill(`Material ${nome}`);
    await recorte.getByLabel("Quantidade", { exact: true }).fill(nome === "Norte" ? "100" : "200");
  }
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByRole("checkbox", { name: "Sul", exact: true }).uncheck();
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveValue("3,00");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveValue("3,00");
  await page.getByLabel("Produção em Norte", { exact: true }).fill("4");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const sul = page.getByRole("region", { name: "Recorte Sul", exact: true });
  await expect(sul).toContainText("Fora dos participantes");
  await abrirAplicacao(page.getByRole("region", { name: "Recorte Norte", exact: true }).getByRole("region", { name: "Entrada 1", exact: true }));
  await page.getByRole("region", { name: "Recorte Norte", exact: true }).getByLabel("Quantidade", { exact: true }).fill("120");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await expect(sul.getByLabel("Quantidade", { exact: true })).toHaveValue("200,00");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveValue("3,00");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByRole("button", { name: "Remover dados de Sul", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("produção e entradas");
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveValue("3,00");
  await page.getByRole("button", { name: "Remover dados de Sul", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção dos dados", exact: true }).click();
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveCount(0);
  await expect(page.getByText("Produção total: 4,00 t", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("participante-removido.png"), fullPage: true });
});

test("distribui aplicações com declaração explícita em cada Talhão", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await expect(page.getByRole("dialog")).toContainText("As entradas consolidadas serão retiradas");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  const norte = page.getByRole("region", { name: "Recorte Norte", exact: true });
  const sul = page.getByRole("region", { name: "Recorte Sul", exact: true });
  await norte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
  await norte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await norte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await norte.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await norte.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await norte.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  await norte.getByLabel("Quantidade", { exact: true }).fill("100");
  await sul.getByLabel("Situação do recorte", { exact: true }).selectOption("NAO_OCORREU");
  await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("Nenhuma pendência de preenchimento", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await expect(norte.getByLabel("Quantidade", { exact: true })).toHaveValue("100,00");
  await expect(sul.getByLabel("Situação do recorte", { exact: true })).toHaveValue("NAO_OCORREU");
  await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("region", { name: "pH utilizado nos insumos", exact: true })).toContainText("Referência regional");
  await expect(page.getByLabel("Fonte do pH da etapa", { exact: true })).toHaveCount(0);
  const resumo = page.getByRole("region", { name: "Resumo derivado da etapa", exact: true });
  await expect(resumo).toContainText("Varia por Talhão");
  await expect(resumo).toContainText("40,00 kg/ha");
  await expect(resumo).toContainText("Ponderação pela área do Ciclo");
  await expect(resumo).toContainText("Composição média das aplicações minerais: N");
  await expect(resumo).toContainText("45,00 %");
  await expect(resumo).toContainText("Ponderação pela massa aplicada");
  await resumo.screenshot({ path: testInfo.outputPath("resumo-territorial.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("etapa-distribuida.png"), fullPage: true });
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("CONSOLIDADA");
  await expect(page.getByRole("dialog")).toContainText("As entradas dos Talhões serão retiradas");
  await page.getByRole("button", { name: "Manter fonte atual", exact: true }).click();
  await expect(norte.getByLabel("Quantidade", { exact: true })).toHaveValue("100,00");
});

test("prepara ajustes de solo distintos e consulta suas fontes preservadas", async ({ page, request }, testInfo) => {
  const { email } = await preparar(request);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra territorial");
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Solos da safra");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01"); await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  await page.getByRole("radio", { name: "Por Talhão", exact: true }).check();
  await page.getByRole("checkbox", { name: "Norte · 3 ha", exact: true }).check();
  await page.getByRole("checkbox", { name: "Sul · 7 ha", exact: true }).check();
  await expect(page.getByRole("combobox", { name: "Condição climática", exact: true })).toHaveCount(0);
  await personalizarPh(page, "da Revisão");
  await page.getByLabel("pH do solo", { exact: true }).fill("6,2");
  await personalizarPh(page, "do Talhão Norte");
  await page.getByLabel("pH do solo em Norte", { exact: true }).fill("5,5");
  await personalizarPh(page, "do Talhão Sul");
  await page.getByLabel("pH do solo em Sul", { exact: true }).fill("7,1");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("preparacao-solo-territorial.png"), fullPage: true });
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  const talhoes = page.getByRole("region", { name: "Talhões selecionados", exact: true });
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(talhoes).toContainText("pH 5,50 · Ajuste do Talhão");
  await expect(talhoes).toContainText("pH 7,10 · Ajuste do Talhão");
  await page.reload();
  await abrirInventarioPelaFazenda(page, "Solos da safra");
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(talhoes).toContainText("pH 5,50 · Ajuste do Talhão");
  await expect(talhoes).toContainText("pH 7,10 · Ajuste do Talhão");
});

for (const misto of [false, true]) test(`calcula Amônia ${misto ? "com blocos mistos" : "consolidada com Talhões"} e preserva o contexto`, async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request, true);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await page.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await page.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  await abrirDetalheInsumo(page, "Composição do produto");
  await page.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  if (misto) {
    await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
    await adicionarEtapa(page, "FERTILIZACAO_COBERTURA");
    await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
    await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
    for (const nome of ["Norte", "Sul"]) {
      const recorte = page.getByRole("region", { name: `Recorte ${nome}`, exact: true });
      await recorte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
      await recorte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await recorte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
      await recorte.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
      await recorte.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await recorte.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
      await abrirDetalheInsumo(recorte, "Composição do produto");
      await recorte.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
      await recorte.getByLabel("Quantidade", { exact: true }).fill("100");
    }
  }
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByText(`${misto ? "90,72" : "44,55"} kg NH₃`, { exact: true })).toBeVisible();
  await expect(page.getByText(misto ? "18,14 kg NH₃/ha · 9,07 kg NH₃/t de produto" : "8,91 kg NH₃/ha · 4,46 kg NH₃/t de produto", { exact: true })).toBeVisible();
  if (misto) {
    await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Resultados por recorte", { exact: true }).click();
    await expect(page.getByRole("region", { name: "Resultado do Talhão Norte", exact: true })).toContainText("17,82 kg NH₃");
    await expect(page.getByRole("region", { name: "Resultado do Talhão Sul", exact: true })).toContainText("28,35 kg NH₃");
  } else {
    await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Origem e aplicações do resultado", { exact: true }).click();
    await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })
      .getByText("pH utilizado: 6,20 · condição climática: Quente · fonte do pH: Ajuste da Revisão: Laudo geral.", { exact: true })).toBeVisible();
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Prévia da Revisão", exact: true }).screenshot({ path: testInfo.outputPath("amonia-contexto.png") });
});

test("calcula Amônia distribuída com fatores distintos e consulta cada recorte", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request, true);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    const recorte = page.getByRole("region", { name: `Recorte ${nome}`, exact: true });
    await recorte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
    await recorte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await recorte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
    await recorte.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
    await recorte.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await recorte.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
    await abrirDetalheInsumo(recorte, "Composição do produto");
    await recorte.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
    await recorte.getByLabel("Quantidade", { exact: true }).fill("100");
  }
  await expect(page.getByRole("button", { name: "Ver resultados", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByText("46,17 kg NH₃", { exact: true })).toBeVisible();
  await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Resultados por recorte", { exact: true }).click();
  const norte = page.getByRole("region", { name: "Resultado do Talhão Norte", exact: true });
  const sul = page.getByRole("region", { name: "Resultado do Talhão Sul", exact: true });
  await expect(norte).toContainText("17,82 kg NH₃");
  await expect(norte).toContainText("Ajuste do Talhão: Laudo Norte");
  await expect(sul).toContainText("28,35 kg NH₃");
  await expect(sul).toContainText("Ajuste do Talhão: Laudo Sul");
  await expect(sul).toContainText("Produção sem distribuição territorial");
  await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Origem e aplicações do resultado", { exact: true }).click();
  const aplicacao = page.getByRole("region", { name: "Aplicação normalizada em Norte", exact: true });
  await expect(aplicacao).toContainText("Área da aplicação: 2,00 ha");
  await expect(aplicacao).toContainText("Nitrogênio (kg N/ha)");
  await expect(aplicacao).toContainText("45,00");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("amonia-territorial.png"), fullPage: true });
});
