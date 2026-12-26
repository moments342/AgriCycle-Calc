import { test, expect, type APIRequestContext, type Page, type Locator } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { abrirDetalheInsumo, abrirGruposAmbientais, abrirInventarioPelaFazenda, adicionarEtapa, selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";

const backend = "http://127.0.0.1:18081";
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
const origens = { profundidadeRaizM: "Perfil de solo fictício", irrigacaoMmAno: "Registro fictício de ausência de irrigação" };
const errosPorPagina = new WeakMap<Page, string[]>();
test.beforeEach(async ({ page }) => { const erros: string[] = []; errosPorPagina.set(page, erros); page.on("pageerror", error => erros.push(error.message)); });
test.afterEach(async ({ page }) => { expect(errosPorPagina.get(page)).toEqual([]); });

async function preparar(request: APIRequestContext, page: Page, territorial = false) {
  async function post(path: string, data: unknown, token?: string) {
    const response = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy();
    return response.json();
  }
  const email = `preenchimento-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Teste de preenchimento", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Teste de preenchimento", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda fictícia", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "MESORREGIAO:AGRESTE ALAGOANO",
    talhoes: territorial ? [{ nome: "Norte", area: "5" }, { nome: "Sul", area: "5" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const ids: string[] = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Teste numérico", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: ids, condicaoClimatica: "WARM", solo: { ph: "6", fonte: "Laudo fictício" }, versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const documento = { ...ciclo.documento, nome: "Ciclo fictício", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30",
    area: medida("2", "ha"), producao: medida("6", "t"), talhaoIds: ids,
    // As fontes textuais antigas são preservadas no documento e consultadas só na revisão.
    contextoAmbiental: { origens },
    ...(territorial ? { areasTalhoes: ids.map(talhaoId => ({ talhaoId, area: medida("1", "ha") })) } : {}),
  };
  const headers = { Authorization: `Bearer ${token}` };
  const salvamento = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, {
    headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() },
  });
  expect(salvamento.ok(), await salvamento.text()).toBeTruthy();
  async function ler() {
    const response = await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers });
    expect(response.ok()).toBeTruthy(); return (await response.json()).documento;
  }
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Teste numérico");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  return { ler, ids, ciclo, headers, inventario };
}

for (const territorial of [false, true]) {
  test(`grupos preservam medidas, fontes e retomada ${territorial ? "com" : "sem"} Talhões`, async ({ page, request }, info) => {
    const { ler, ciclo, headers } = await preparar(request, page, territorial);
    await expect(page.locator(".mt-environment-navigation")).not.toHaveAttribute("open");
    await page.locator(".mt-environment-navigation > summary").focus();
    await page.keyboard.press("Enter");
    const indice = page.getByRole("navigation", { name: "Grupos ambientais", exact: true });
    await expect(indice.getByRole("button")).toHaveCount(territorial ? 7 : 6);
    await expect(indice.getByRole("button", { name: "Queima de biomassa", exact: true })).toHaveCount(territorial ? 1 : 0);
    await expect(page.locator(".mt-environment-active input")).toHaveCount(1);
    await expect(page.getByLabel("Irrigação anual (mm/ano)", { exact: true })).toHaveCount(0);
    await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
    await expect(page.locator(".mt-environment-active h3")).toBeFocused();
    await selecionarParametroAmbiental(page, "profundidadeRaizM");
    await page.getByLabel("Unidade de profundidade efetiva de raiz (m)", { exact: true }).selectOption("cm");
    const raiz = page.getByLabel("Profundidade efetiva de raiz (cm)", { exact: true });
    await raiz.fill("30,125");
    await expect(page.getByLabel("Fonte da profundidade efetiva de raiz", { exact: true })).toHaveCount(0);
    await expect.poll(async () => (await ler()).contextoAmbiental).toMatchObject({ profundidadeRaizM: medida("30.125", "cm"), origens });
    await raiz.fill("");
    await selecionarParametroAmbiental(page, "irrigacaoMmAno");
    await page.getByLabel("Irrigação anual (mm/ano)", { exact: true }).fill("0");
    await expect(page.getByLabel("Fonte da irrigação", { exact: true })).toHaveCount(0);
    await page.getByRole("button", { name: "Salvar e continuar", exact: true }).click();
    await expect(indice.getByRole("button", { name: "Resíduos e solo", exact: true })).toHaveAttribute("aria-current", "step");
    await expect.poll(async () => (await ler()).contextoAmbiental).toMatchObject({ profundidadeRaizM: medida("", "cm"), irrigacaoMmAno: medida("0", "mm/ano"), origens });
    await expect.poll(async () => {
      const response = await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers });
      return (await response.json()).pontoRetomada?.subsecao;
    }).toBe("PARAMETROS:SOLO");
    await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
    await page.reload();
    await abrirInventarioPelaFazenda(page, "Teste numérico");
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
    await abrirGruposAmbientais(page);
    await expect(indice.getByRole("button", { name: "Resíduos e solo", exact: true })).toHaveAttribute("aria-current", "step");
    await page.getByRole("button", { name: "Anterior", exact: true }).click();
    await selecionarParametroAmbiental(page, "profundidadeRaizM");
    await expect(raiz).toHaveValue("");
    expect((await ler()).contextoAmbiental.origens).toMatchObject(origens);
    await selecionarParametroAmbiental(page, "irrigacaoMmAno");
    const irrigacao = page.getByLabel("Irrigação anual (mm/ano)", { exact: true });
    await irrigacao.blur();
    await expect(irrigacao).toHaveValue("0,00");
    const antes = await ler();
    for (const nome of ["Produção e carbono", "Resíduos e solo", "Erosão e fósforo", "Metais", "Mudança de uso da terra"]) {
      await selecionarGrupoAmbiental(page, nome);
      await expect(page.locator(".mt-environment-active > h3")).toHaveText(nome);
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    }
    expect(await ler()).toEqual(antes);
    await page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true }).fill("0");
    if (territorial) {
      await page.getByRole("button", { name: "Salvar e continuar", exact: true }).click();
      await expect(page.locator(".mt-environment-active > h3")).toHaveText("Queima de biomassa");
    }
    await page.getByRole("button", { name: "Salvar e revisar Ciclo", exact: true }).click();
    await page.getByRole("button", { name: "Editar água, raízes e nitrogênio", exact: true }).click();
    await selecionarParametroAmbiental(page, "profundidadeRaizM");
    await expect(raiz).toBeVisible();
    await raiz.fill("31,25");
    await page.getByRole("button", { name: "Salvar e voltar à revisão", exact: true }).click();
    await expect(page.getByRole("button", { name: "Editar água, raízes e nitrogênio", exact: true })).toBeFocused();
    await page.getByText("Ver dados e fontes de água, raízes e nitrogênio", { exact: true }).click();
    await expect(page.getByRole("region", { name: "Dados deste Ciclo", exact: true })).toContainText("31,25 cm · Perfil de solo fictício");
    await expect(page.getByRole("region", { name: "Dados deste Ciclo", exact: true })).toContainText("0,00 mm/ano · " + origens.irrigacaoMmAno);
    await page.locator(".mt-review-summary").screenshot({ path: info.outputPath(`revisao-${territorial}.png`) });
    await page.getByRole("button", { name: "Editar erosão", exact: true }).click();
    await abrirGruposAmbientais(page);
    await expect(indice.getByRole("button", { name: "Erosão e fósforo", exact: true })).toHaveAttribute("aria-current", "step");
    expect((await ler()).erosao).toBeUndefined();
    await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
    await page.locator(".mt-cycle-fields").screenshot({ path: info.outputPath(`grupo-${territorial}.png`) });
  });
}

test("catálogo, resumos e revisão mantêm identidade e complementos da aplicação", async ({ page, request }, info) => {
  const { ler } = await preparar(request, page);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await entrada.getByLabel("Buscar produto no catálogo", { exact: true }).fill("ureia");
  await entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  await expect(entrada.getByLabel("Tipo de entrada", { exact: true })).toHaveValue("FERTILIZANTE_MINERAL");
  await expect(entrada.getByLabel("Produto do catálogo", { exact: true })).toHaveCount(0);
  await entrada.getByLabel("Quantidade", { exact: true }).fill("100");
  await abrirDetalheInsumo(entrada, "Composição do produto");
  await expect(entrada.getByLabel("Grupo do fertilizante", { exact: true })).toHaveValue("UREA");
  await expect.poll(async () => (await ler()).etapas[0]?.entradas[0]).toMatchObject({ produto: "Urea", referenciaIcv: "ICV25-C415", tipo: "FERTILIZANTE_MINERAL", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } });
  const antes = (await ler()).etapas[0].entradas[0];
  await entrada.getByRole("button", { name: "Trocar produto", exact: true }).click();
  await entrada.getByLabel("Buscar produto no catálogo", { exact: true }).fill("fosfato");
  await entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: /Fosfato.*MAP/ }).click();
  await expect(page.getByRole("dialog", { name: "Trocar produto da aplicação", exact: true })).toContainText("Quantidade, unidade e situação serão preservadas");
  await page.getByRole("dialog").getByRole("button", { name: "Manter produto atual", exact: true }).click();
  expect((await ler()).etapas[0].entradas[0]).toEqual(antes);
  await entrada.getByRole("button", { name: "Manter produto atual", exact: true }).click();
  await entrada.locator("details > summary").first().click();
  await expect(entrada.getByLabel("Quantidade", { exact: true })).not.toBeVisible();
  await expect(entrada.locator(":scope > details > summary")).toContainText("100,00 kg/ha");
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Editar esta aplicação", exact: true }).click();
  await expect(entrada.getByLabel("Quantidade", { exact: true })).toBeFocused();
  await entrada.getByLabel("Quantidade", { exact: true }).fill("125");
  await page.getByRole("button", { name: "Salvar e voltar à revisão", exact: true }).click();
  await expect(page.getByRole("button", { name: "Editar esta aplicação", exact: true })).toBeFocused();
  const depois = (await ler()).etapas[0].entradas[0];
  expect(depois).toEqual({ ...antes, quantidade: medida("125", "kg/ha") });
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await expect(entrada.getByLabel("Quantidade", { exact: true })).toBeVisible();
  await entrada.locator(":scope > details > summary").click();
  await expect(entrada.getByLabel("Quantidade", { exact: true })).not.toBeVisible();
  await page.locator(".mt-stage-detail").screenshot({ path: info.outputPath("aplicacao-resumida.png") });
  await entrada.locator("details > summary").first().focus();
  await page.keyboard.press("Enter");
  await expect(entrada.getByLabel("Quantidade", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await entrada.screenshot({ path: info.outputPath("aplicacao-aberta.png") });
});

for (const territorial of [false, true]) {
  test(`escolha e troca de produto preservam foco e continuidade ${territorial ? "por Talhão" : "entre aplicações"}`, async ({ page, request }, info) => {
    const { ler } = await preparar(request, page, territorial);
    await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
    await adicionarEtapa(page, "FERTILIZACAO_BASE");
    if (territorial) {
      await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
      await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
    }
    const grupos = territorial
      ? [page.getByRole("region", { name: "Recorte Norte", exact: true }), page.getByRole("region", { name: "Recorte Sul", exact: true })]
      : [page.locator(".mt-stage-detail"), page.locator(".mt-stage-detail")];
    const entradas: Locator[] = [];
    async function conferirFoco(campo: Locator) {
      await expect(campo).toBeFocused();
      await expect(campo).toBeInViewport();
      expect(await campo.evaluate(element => {
        const rect = element.getBoundingClientRect(), estilo = getComputedStyle(element);
        const barra = document.querySelector(".mt-cycle-savebar")!;
        const limite = getComputedStyle(barra).position === "sticky" ? barra.getBoundingClientRect().bottom : 0;
        return rect.top >= limite && rect.bottom <= innerHeight && estilo.outlineStyle !== "none" && parseFloat(estilo.outlineWidth) >= 2;
      })).toBe(true);
    }
    for (const [indice, grupo] of grupos.entries()) {
      if (territorial) await grupo.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
      await grupo.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
      const entrada = grupo.getByRole("region", { name: `Entrada ${territorial ? 1 : indice + 1}`, exact: true });
      entradas.push(entrada);
      await entrada.getByLabel("Buscar produto no catálogo", { exact: true }).fill("ureia");
      const ureia = entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true });
      if (!indice && info.project.use.hasTouch) await ureia.tap();
      else {
        await page.keyboard.press("ArrowDown");
        await expect(entrada.getByLabel("Buscar produto no catálogo", { exact: true })).toHaveAttribute("aria-activedescendant", (await ureia.getAttribute("id"))!);
        await page.keyboard.press("Enter");
      }
      const quantidade = entrada.getByLabel("Quantidade", { exact: true });
      await conferirFoco(quantidade);
      await page.keyboard.press("Tab");
      await expect(entrada.getByLabel("Unidade de quantidade", { exact: true })).toBeFocused();
      await quantidade.fill(indice ? "100" : "25");
      await abrirDetalheInsumo(entrada, "Composição do produto");
      await expect(entrada.getByLabel("Grupo do fertilizante", { exact: true })).toHaveValue("UREA");
    }
    const entrada = entradas[1], quantidade = entrada.getByLabel("Quantidade", { exact: true });
    const trocar = entrada.getByRole("button", { name: "Trocar produto", exact: true });
    const busca = entrada.getByLabel("Buscar produto no catálogo", { exact: true });
    const manual = entrada.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true });
    const map = entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: /Fosfato.*MAP/ });
    const dialogo = page.getByRole("dialog", { name: "Trocar produto da aplicação", exact: true });
    const alvoSalvo = (documento: Awaited<ReturnType<typeof ler>>) => territorial ? documento.etapas[0]?.recortes?.[1]?.entradas[0] : documento.etapas[0]?.entradas[1];
    await expect.poll(async () => alvoSalvo(await ler())).toMatchObject({
      referenciaIcv: "ICV25-C415", mineral: { grupo: "UREA" }, quantidade: medida("100", "kg/ha"),
    });
    const antes = await ler();
    await trocar.press("Enter");
    await expect(busca).toBeFocused();
    // Reescolher o mesmo produto não abre confirmação nem apaga complementos.
    await busca.fill("ureia");
    await busca.press("ArrowDown"); await busca.press("Enter");
    await conferirFoco(quantidade);
    await expect(dialogo).toHaveCount(0);
    expect(await ler()).toEqual(antes);
    await trocar.press("Enter");
    await busca.fill("MAP");
    for (const saida of ["Manter produto atual", "Escape", "Fechar"]) {
      await busca.press("ArrowDown");
      await busca.press("Enter");
      await expect(dialogo).toBeVisible();
      if (saida === "Escape") await page.keyboard.press("Escape");
      else await dialogo.getByRole("button", { name: saida, exact: true }).press("Enter");
      await conferirFoco(busca);
      await expect(busca).toHaveAttribute("aria-activedescendant", (await map.getAttribute("id"))!);
      await page.keyboard.press("Tab");
      await expect(manual).toBeFocused();
      expect(await ler()).toEqual(antes);
    }
    await entrada.getByRole("button", { name: "Manter produto atual", exact: true }).press("Enter");
    await conferirFoco(trocar);
    await page.keyboard.press("Tab");
    await expect(quantidade).toBeFocused();
    await trocar.press("Enter");
    await busca.fill("MAP");
    await busca.press("ArrowDown");
    await busca.press("Enter");
    await expect(dialogo.getByRole("button", { name: "Fechar", exact: true })).toBeFocused();
    await page.keyboard.press("Tab");
    await expect(dialogo.getByRole("button", { name: "Manter produto atual", exact: true })).toBeFocused();
    await page.keyboard.press("Tab");
    await expect(dialogo.getByRole("button", { name: "Confirmar troca de produto", exact: true })).toBeFocused();
    await page.screenshot({ path: info.outputPath(`troca-produto-${territorial}.png`) });
    await page.keyboard.press("Enter");
    await conferirFoco(quantidade);
    await expect(quantidade).toHaveValue("100");
    await page.screenshot({ path: info.outputPath(`foco-quantidade-${territorial}.png`) });
    await page.keyboard.press("Tab");
    await expect(entrada.getByLabel("Unidade de quantidade", { exact: true })).toBeFocused();
    const esperado = structuredClone(antes), alvo = alvoSalvo(esperado);
    alvo.produto = "Mono-ammonium phosphate (MAP)";
    alvo.referenciaIcv = "ICV25-C266";
    alvo.mineral = { grupo: "AMMONIUM_PHOSPHATE_AP" };
    await expect.poll(ler).toEqual(esperado);
    // A troca para preenchimento manual leva ao nome e preserva a dose.
    await trocar.press("Enter");
    await manual.press("Enter");
    await page.keyboard.press("Escape");
    await conferirFoco(manual);
    expect(await ler()).toEqual(esperado);
    await manual.press("Enter");
    await dialogo.getByRole("button", { name: "Confirmar troca de produto", exact: true }).press("Enter");
    const nomeManual = entrada.getByLabel("Nome do produto", { exact: true });
    await conferirFoco(nomeManual);
    await expect(nomeManual).toHaveValue("");
    await expect(quantidade).toHaveValue("100,00");
    await quantidade.focus();
    await page.keyboard.press("Tab");
    await expect(entrada.getByLabel("Unidade de quantidade", { exact: true })).toBeFocused();
    await expect(entrada.getByLabel("Nome do produto", { exact: true })).toBeVisible();
    alvo.produto = "";
    delete alvo.referenciaIcv;
    delete alvo.mineral;
    await expect.poll(ler).toEqual(esperado);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  });
}
