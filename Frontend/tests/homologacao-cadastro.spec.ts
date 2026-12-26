import { test, expect, type APIRequestContext, type Page, type TestInfo } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { writeFile } from "node:fs/promises";
import type { Ciclo } from "../src/ciclosApi";
import { abrirAplicacao } from "./percurso";

test.use({ hasTouch: true, actionTimeout: 15_000 });
const botao = (page: Page, name: string) => page.getByRole("button", { name, exact: true });
const campo = (page: Page, nome: string) => page.getByLabel(nome, { exact: true });

// Só a conta sintética é preparada pela API. O cadastro agrícola inteiro passa pelos formulários.
async function entrar(page: Page, request: APIRequestContext) {
  const email = `cadastro-${randomUUID()}@agricycle.local`;
  async function post(path: string, data: object, token?: string) {
    const resposta = await request.post("http://127.0.0.1:18081/api/" + path, {
      data, headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    expect(resposta.ok(), await resposta.text()).toBeTruthy();
    return resposta;
  }
  const admin = await (await post("autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" })).json();
  await post("admin/usuarios", { nome: "Assistente técnico", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temp = await (await post("autenticacao/entrar", { email, senha: "Temporaria123!" })).json();
  await post("autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temp.token);
  await page.goto("/");
  await campo(page, "E-mail").fill(email);
  await campo(page, "Senha").fill("Definitiva123!");
  await botao(page, "Entrar").click();
  await expect(page.getByRole("heading", { name: "Meus projetos", exact: true })).toBeVisible();
}

type ResultadoAxe = { id: string; nodes: { target: string[]; failureSummary?: string }[] };
type Axe = { version: string; run: (root: Document | Element, options: object) => Promise<{
  violations: ResultadoAxe[]; incomplete: ResultadoAxe[]; passes: ResultadoAxe[];
}> };

async function conferirTela(page: Page, info: TestInfo, nome: string) {
  const menus = ".mt-stages-layout > nav, .mt-inventory-side-nav";
  const medidas = await page.evaluate(async seletor => {
    await document.fonts.ready;
    window.scrollTo(0, 0);
    const largura = document.documentElement.clientWidth;
    const cortes = Array.from(document.querySelectorAll<HTMLElement>("main button, main select, main input, main summary"))
      .filter(el => {
        const menu = el.closest(seletor);
        if (menu && getComputedStyle(menu).overflowX === "auto" && menu.scrollWidth > menu.clientWidth) return false;
        const r = el.getBoundingClientRect();
        return r.width > 1 && r.height > 1 && (r.left < -1 || r.right > largura + 1);
      }).map(el => el.getAttribute("aria-label") || el.outerHTML.slice(0, 120));
    return { largura, pagina: document.documentElement.scrollWidth, cortes };
  }, menus);
  expect.soft(medidas.pagina, nome).toBeLessThanOrEqual(medidas.largura);
  expect.soft(medidas.cortes, nome).toEqual([]);
  await page.screenshot({ path: info.outputPath(`${nome}.png`), fullPage: true });

  // Nos dois menus com rolagem horizontal cada botão precisa caber integralmente ao receber o foco.
  for (const menu of await page.locator(menus).all()) {
    if (!await menu.evaluate(el => el.clientWidth > 0 && el.scrollWidth > el.clientWidth)) continue;
    const itens = await menu.getByRole("button").all();
    expect(itens.length).toBeGreaterThan(0);
    await itens[0].focus();
    for (const [indice, item] of itens.entries()) {
      if (indice) await page.keyboard.press("Tab");
      await expect(item).toBeFocused();
      await expect(item).toBeInViewport({ ratio: 0.99 });
    }
  }

  if (!process.env.AGRICYCLE_AXE_PATH) return;
  if (!await page.evaluate(() => "axe" in window)) await page.addScriptTag({ path: process.env.AGRICYCLE_AXE_PATH });
  const resultado = await page.evaluate(async seletor => {
    const axe = (window as Window & typeof globalThis & { axe: Axe }).axe;
    const dados = await axe.run(document, { runOnly: { type: "rule", values: [
      "color-contrast", "label", "select-name", "button-name", "aria-input-field-name",
    ] } });
    const resumir = (itens: ResultadoAxe[]) => itens.map(({ id, nodes }) => ({
      id, pontos: nodes.map(({ target, failureSummary }) => ({ target, failureSummary })),
    }));
    // O axe não determina o fundo de um botão que está fora da parte visível do menu.
    const reconferidos = [];
    const inconclusivas = resumir(dados.incomplete);
    for (const grupo of inconclusivas.filter(g => g.id === "color-contrast")) {
      for (const ponto of [...grupo.pontos]) {
        const alvo = document.querySelector(ponto.target[0]);
        if (!alvo?.closest(seletor)) continue;
        alvo.scrollIntoView({ block: "center", inline: "center" });
        const revisao = await axe.run(alvo, { runOnly: { type: "rule", values: ["color-contrast"] } });
        dados.violations.push(...revisao.violations);
        if (revisao.passes.some(r => r.id === "color-contrast") && !revisao.incomplete.length) {
          reconferidos.push(ponto.target);
          grupo.pontos.splice(grupo.pontos.indexOf(ponto), 1);
        }
      }
    }
    return { versao: axe.version, aprovadas: dados.passes.map(r => r.id), violacoes: resumir(dados.violations),
      inconclusivas: inconclusivas.filter(g => g.pontos.length), reconferidos };
  }, menus);
  await writeFile(info.outputPath(`axe-${nome}.json`), JSON.stringify(resultado, null, 2));
  expect.soft(resultado.violacoes, nome).toEqual([]);
  expect.soft(resultado.aprovadas, nome).toContain("color-contrast");
}

async function cadastrar(page: Page, info: TestInfo) {
  await botao(page, "Novo projeto").press("Enter");
  const projeto = campo(page, "Nome do projeto");
  const dialogo = page.getByRole("dialog", { name: "Novo projeto" });
  await expect(dialogo.locator(":focus")).toHaveCount(1);
  if (await dialogo.getByRole("button", { name: "Fechar" }).evaluate(el => el.matches(":focus"))) await page.keyboard.press("Tab");
  await expect(projeto).toBeFocused();
  await projeto.fill("Safra de homologação");
  await projeto.press("Tab");
  await expect(botao(page, "Cancelar")).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(botao(page, "Criar projeto")).toBeFocused();
  await page.keyboard.press("Enter");
  await botao(page, "Adicionar Fazenda").click();
  await campo(page, "Nome da Fazenda").fill("Fazenda de teste");
  await campo(page, "Área total (ha)").fill("10");
  await campo(page, "Área produtiva (ha)").fill("8");
  await campo(page, "Estado (UF)").selectOption("MS");
  await campo(page, "Buscar município (opcional)").fill("Dourados");
  await campo(page, "Município").selectOption("5003702");
  await campo(page, "Número de Talhões").fill("2");
  await campo(page, "Nome do Talhão 1").fill("Norte");
  await campo(page, "Área do Talhão 1 (ha)").fill("3");
  await campo(page, "Nome do Talhão 2").fill("Sul");
  await campo(page, "Área do Talhão 2 (ha)").fill("5");
  await expect(page.getByRole("status").filter({ hasText: "Soma das áreas" })).toContainText("8,00 ha");
  await conferirTela(page, info, "fazenda");
  await botao(page, "Cadastrar Fazenda").click();
  await botao(page, "Editar Fazenda").click();
  await campo(page, "Nome da Fazenda").fill("Fazenda Horizonte");
  await botao(page, "Salvar Fazenda").click();
  await expect(page.getByRole("heading", { name: "Fazenda Horizonte", exact: true })).toBeVisible();
  await botao(page, "Editar Talhão Sul").click();
  await campo(page, "Nome do Talhão").fill("Oeste");
  await botao(page, "Salvar Talhão").click();
  await expect(botao(page, "Editar Talhão Oeste")).toBeVisible();

  await botao(page, "Novo inventário").click();
  await campo(page, "Nome do inventário").fill("Verão e inverno");
  await campo(page, "Data inicial").fill("2025-07-01");
  await campo(page, "Data final").fill("2026-06-30");
  await page.getByRole("radio", { name: "Por Talhão", exact: true }).check();
  for (const name of ["Norte · 3,00 ha", "Oeste · 5,00 ha"]) await page.getByRole("checkbox", { name, exact: true }).check();
  await expect(botao(page, "Criar inventário")).toBeEnabled();
  await conferirTela(page, info, "inventario");
  await botao(page, "Criar inventário").click();
  await botao(page, "Ver ciclos produtivos").click();
  await expect(page.getByRole("article", { name: "Oeste", exact: true })).toContainText("5,00 ha");
}

async function iniciar(page: Page, talhao: string, estacao: string, cultura: string, produtividade: string, comOpcaoDeReuso = false) {
  const cartao = page.getByRole("article", { name: talhao, exact: true });
  await cartao.getByRole("button", { name: `Iniciar ciclo de ${estacao}`, exact: true }).click();
  if (comOpcaoDeReuso) await botao(page, "Começar em branco").click();
  await expect(page.getByRole("heading", { name: `Ciclo de ${estacao} ${talhao}`, exact: true })).toBeVisible();
  await campo(page, "Cultura").selectOption(cultura);
  await campo(page, "Produtividade do Talhão").fill(produtividade);
  await campo(page, "Início do Ciclo").fill(estacao === "verão" ? "2025-10-01" : "2026-01-21");
  await campo(page, "Fim do Ciclo").fill(estacao === "verão" ? "2026-01-20" : "2026-06-05");
  await botao(page, "Salvar e continuar").click();
}

async function incluir(page: Page, etapa: string, produto: string, valor: string) {
  await page.locator(".mt-stage-create > summary").press("Enter");
  await campo(page, "Etapa a adicionar").selectOption(etapa);
  if (etapa === "CORRECAO_SOLO") {
    await campo(page, "Produto do catálogo").selectOption({ label: produto });
  } else if (etapa === "DEFENSIVOS") {
    const seletor = botao(page, "Selecionar defensivo");
    const classe = campo(page, "Classe do defensivo");
    await expect(classe).toBeFocused();
    await classe.selectOption("HERBICIDA");
    await seletor.press("Enter");
    const busca = page.getByRole("combobox", { name: "Buscar no catálogo", exact: true });
    await expect(busca).toBeFocused();
    await busca.fill(produto);
    await busca.press("ArrowDown");
    await busca.press("Enter");
  } else {
    const busca = campo(page, "Buscar produto no catálogo");
    await expect(busca).toBeFocused();
    await busca.fill(produto);
    await busca.press("ArrowDown");
    const opcao = page.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: produto, exact: true });
    await expect(busca).toHaveAttribute("aria-activedescendant", (await opcao.getAttribute("id"))!);
    await busca.press("Enter");
  }
  await expect(campo(page, "Quantidade")).toBeFocused();
  await campo(page, "Quantidade").fill(valor);
  await campo(page, "Quantidade").press("Tab");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
}

test("cadastra fazenda, edita talhão e retoma três safras com produtos do catálogo", { tag: "@homologacao" }, async ({ page, request }, info) => {
  test.setTimeout(120_000);
  await entrar(page, request);
  await cadastrar(page, info);
  await iniciar(page, "Norte", "verão", "soybeans", "3,2");
  await incluir(page, "CORRECAO_SOLO", "Calcário dolomítico", "450");
  await incluir(page, "FERTILIZACAO_BASE", "Ureia", "30");
  await incluir(page, "DEFENSIVOS", "Glyphosate", "1,25");
  await conferirTela(page, info, "defensivo");
  await botao(page, "Voltar aos Ciclos").click();
  await iniciar(page, "Norte", "inverno", "maize", "6,5");
  await incluir(page, "FERTILIZACAO_COBERTURA", "Ureia", "160");
  await botao(page, "Voltar aos Ciclos").click();
  await iniciar(page, "Oeste", "verão", "soybeans", "3,65", true);
  await incluir(page, "FERTILIZACAO_BASE", "Ureia", "40");
  await botao(page, "Voltar aos Ciclos").click();
  await expect(botao(page, "Retomar Ciclo de verão Oeste")).toBeVisible();
  const lista = page.waitForResponse(r => r.request().method() === "GET" && /\/revisoes\/[^/]+\/ciclos$/.test(r.url()));
  await page.reload();
  const resposta = await lista;
  expect(resposta.ok()).toBeTruthy();
  const { ciclos }: { ciclos: Ciclo[] } = await resposta.json();
  expect(ciclos).toHaveLength(3);
  for (const [nome, cultura, total, aplicacoes] of [
    ["Ciclo de verão Norte", "soybeans", "9.6", [["ICV25-C118", "450"], ["ICV25-C415", "30"], ["ICV25-C706", "1.25"]]],
    ["Ciclo de inverno Norte", "maize", "19.5", [["ICV25-C415", "160"]]],
    ["Ciclo de verão Oeste", "soybeans", "18.25", [["ICV25-C415", "40"]]],
  ] as const) {
    const ciclo = ciclos.find(c => c.documento.nome === nome)!;
    expect(ciclo, nome).toMatchObject({ estado: ciclo.pendencias.length ? "RASCUNHO" : "CONCLUIDO", documento: { culturaCodigo: cultura }, producaoTotal: { valor: total, unidade: "t" } });
    expect(ciclo.documento.etapas.map(e => e.recortes)).toEqual(aplicacoes.map(([referenciaIcv, valor]) => [
      expect.objectContaining({ talhaoId: ciclo.documento.talhaoIds[0], entradas: [
        expect.objectContaining({ referenciaIcv, quantidade: expect.objectContaining({ valor, unidade: "kg/ha" }) }),
      ] }),
    ]));
  }
  await expect(botao(page, "Retomar Ciclo de inverno Norte")).toBeVisible();
  await conferirTela(page, info, "safras");
  await botao(page, "Retomar Ciclo de verão Norte").click();
  const etapa = botao(page, "3. Defensivos agrícolas");
  await expect(etapa).toHaveAttribute("aria-current", "step");
  await abrirAplicacao(page.getByRole("region", { name: "Entrada 1", exact: true }));
  await expect(campo(page, "Quantidade")).toHaveValue("1,25");
  await botao(page, "Perfil produtivo").click();
  await expect(campo(page, "Cultura")).toHaveValue("soybeans");
  await expect(campo(page, "Produtividade do Talhão")).toHaveValue("3,20");
});
