import { snapshotDoUltimoLote, abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { selecionarGrupoAmbiental } from "./percurso";

const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });
async function preparar(request: APIRequestContext, culturaCodigo = "maize", legado = false) {
  async function post(path: string, data: unknown, token?: string) {
    const response = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy(); return response.json();
  }
  const email = `producao56-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente produção", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temp = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "SenhaFinalP03!" }, temp.token);
  const login = await post("/api/autenticacao/entrar", { email, senha: "SenhaFinalP03!" });
  const token = login.token;
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const projeto = await post("/api/trabalho/projetos", { nome: "pH", ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "pH", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], ...cmd(1) }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra produção", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "7.1" }, ...cmd(1) }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, schemaVersao: 11, nome: "Ciclo produção", culturaCodigo, dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    contextoAmbiental: { baseProducao: "MASSA_FRESCA", fracaoMateriaSecaManual: medida("50", "%"), origens: { fracaoMateriaSecaManual: "Laudo histórico", baseProducao: "Pesagem histórica" }, personalizacaoProducao: { ativo: false, campos: ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"], camposConvertidos: ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"] } },
    contextoCarbono: { fracaoCarbonoMateriaSeca: medida("0.4", "fracao"), fonteFracaoCarbono: "Análise anterior" },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] },
      solo: { ph: "6.5", fonte: "Laudo histórico", personalizacao: { ativo: false, campos: ["ph"] } },
      entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } }] }] };
  if (legado) Reflect.deleteProperty(documento.contextoAmbiental, "personalizacaoProducao");
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` }, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  return { email, token, inventario, ciclo, headers: { Authorization: `Bearer ${token}` } };
}

test("ajuda abre com hover demorado, mantém o balão legível e alinha o ícone ao título", async ({ page, request }, info) => {
  const f = await preparar(request);
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra produção");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  const grupo = page.getByRole("region", { name: "Fatores de produção", exact: true });
  const ajuda = grupo.getByRole("button", { name: "Ajuda sobre Produção e carbono", exact: true });
  const balao = grupo.getByRole("region", { name: "Ajuda: Produção e carbono", exact: true });
  const antes = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  const icones = await page.locator(".mt-context-help-trigger").evaluateAll(botoes => botoes.map(botao => {
    const r = botao.getBoundingClientRect(), s = getComputedStyle(botao), icone = botao.querySelector(".mt-context-help-icon")!.getBoundingClientRect();
    return { largura: r.width, altura: r.height, fundo: s.backgroundColor, icone: { largura: icone.width, altura: icone.height } };
  }));
  expect(icones.length).toBeGreaterThan(0);
  await expect(page.getByRole("button", { name: "Ajuda sobre percurso do Ciclo", exact: true })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Ajuda sobre Parâmetros ambientais", exact: true })).toHaveCount(0);
  for (const icone of icones) expect(icone).toEqual({ largura: 24, altura: 24, fundo: "rgba(0, 0, 0, 0)", icone: { largura: 16, altura: 16 } });

  await ajuda.hover();
  await page.waitForTimeout(100);
  await expect(balao).toHaveCount(0);
  await expect(balao).toBeVisible();
  const geometria = await ajuda.evaluate(botao => {
    const texto = botao.closest(".mt-factor-heading")!.querySelector("strong")!.getBoundingClientRect();
    const icone = botao.getBoundingClientRect();
    const painel = document.getElementById(botao.getAttribute("aria-controls")!)!.getBoundingClientRect();
    return { desnivel: Math.abs(texto.y + texto.height / 2 - icone.y - icone.height / 2), circular: getComputedStyle(botao).borderRadius, dentro: painel.left >= 0 && painel.right <= innerWidth && painel.top >= 0 && painel.bottom <= innerHeight };
  });
  expect(geometria.desnivel).toBeLessThanOrEqual(1);
  expect(geometria.circular).toBe("50%");
  expect(geometria.dentro).toBeTruthy();
  await balao.hover();
  await page.waitForTimeout(450);
  await expect(balao).toBeVisible();
  await page.screenshot({ path: info.outputPath("tooltip-hover-alinhada.png"), fullPage: true });
  await page.mouse.move(0, 0);
  await expect(balao).toHaveCount(0);

  await ajuda.focus();
  await ajuda.press("Enter");
  await expect(balao).toBeVisible();
  await ajuda.press("Escape");
  await expect(balao).toHaveCount(0);
  await expect(ajuda).toBeFocused();
  await ajuda.tap();
  await expect(balao).toBeVisible();
  await balao.getByRole("button", { name: "Fechar ajuda", exact: true }).click();
  await expect(balao).toHaveCount(0);
  await expect(ajuda).toBeFocused();
  const depois = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  expect(depois.documento).toEqual(antes.documento);
  expect(depois.versao).toBe(antes.versao);
});


test("produção automática recupera ajustes, preserva vazio na recarga e oferece ajuda por toque e teclado", async ({ page, request }, testInfo) => {
  const f = await preparar(request);
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function abrir() {
    await abrirInventarioPelaFazenda(page, "Safra produção");
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
    await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
    await selecionarGrupoAmbiental(page, "Produção e carbono");
  }
  await abrir();
  const fatores = page.getByRole("region", { name: "Fatores de produção", exact: true });
  const modo = fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  await expect(modo).not.toBeChecked();
  await expect(fatores.getByLabel("Fração de matéria seca", { exact: true })).toHaveCount(0);
  await expect(fatores).toContainText("0,87"); await expect(fatores).toContainText("0,48");
  await expect(fatores.getByLabel(/Fonte da base|Fonte da fração/)).toHaveCount(0);
  await modo.check();
  const seca = fatores.getByLabel("Fração de matéria seca", { exact: true });
  await expect(seca).toHaveValue("50,00");
  const ajuda = fatores.getByRole("button", { name: "Ajuda sobre Produção e carbono", exact: true });
  await ajuda.tap(); await expect(fatores.getByRole("region", { name: "Ajuda: Produção e carbono", exact: true })).toBeVisible();
  await fatores.getByRole("button", { name: "Fechar ajuda", exact: true }).click(); await expect(ajuda).toBeFocused();
  await ajuda.press("Enter"); await ajuda.press("Escape"); await expect(ajuda).toBeFocused();
  await seca.fill(""); await expect(seca).toHaveAttribute("aria-invalid", "true");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.reload(); await abrir(); await expect(seca).toHaveValue(""); await expect(modo).toBeChecked();
  await fatores.getByRole("button", { name: "Voltar ao valor default: matéria seca", exact: true }).click();
  await expect(seca).toHaveCount(0); await expect(fatores.getByLabel("Fração de carbono da matéria seca", { exact: true })).toHaveValue("0,40");
  await fatores.getByRole("checkbox", { name: "Personalizar matéria seca", exact: true }).check(); await expect(seca).toHaveValue("");
  await seca.fill("50"); await modo.uncheck(); await expect(seca).toHaveCount(0); await modo.check(); await expect(seca).toHaveValue("50,00");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  const real = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  expect(real.documento.contextoAmbiental.origens.fracaoMateriaSecaManual).toBe("Laudo histórico");
  expect(real.documento.contextoCarbono.fonteFracaoCarbono).toBe("Análise anterior");
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json();
  expect(snapshotDoUltimoLote(lotes, "CARBON_UPTAKE").resultado.co2CapturadoKgTalhao).toBeGreaterThan(0);
  await page.screenshot({ path: testInfo.outputPath("producao-personalizada.png"), fullPage: true });
  await ajuda.tap(); await page.screenshot({ path: testInfo.outputPath("producao-ajuda.png"), fullPage: true }); await ajuda.press("Escape");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  expect(erros).toEqual([]);
});

test("cultura sem referência pede dado necessário sem consumir backup inativo e volta ao catálogo", async ({ page, request }, info) => {
  const f = await preparar(request, "cana-de-acucar");
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token);
  await page.goto("/");
  async function abrir() {
    await abrirInventarioPelaFazenda(page, "Safra produção");
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
    await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Produção e carbono");
  }
  await abrir();
  const fatores = page.getByRole("region", { name: "Fatores de produção", exact: true });
  const modo = fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  const seca = fatores.getByLabel("Fração de matéria seca", { exact: true });
  await expect(modo).not.toBeChecked(); await expect(seca).toHaveValue("");
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true }).getByRole("article", { name: "Captura de carbono", exact: true }).getByRole("button", { name: "Preencher Matéria seca da cultura", exact: true }).click();
  await expect(seca).toBeFocused();
  await seca.fill("0"); await expect(seca).toHaveAttribute("aria-invalid", "true");
  await fatores.getByRole("combobox", { name: "Unidade da fração de matéria seca", exact: true }).selectOption("%");
  await seca.fill("101"); await expect(seca).toHaveAttribute("aria-invalid", "true");
  await seca.fill("20"); await expect(fatores).toContainText("Matéria seca efetiva: 0,20 fração · Dado necessário");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.reload(); await abrir(); await expect(seca).toHaveValue("20,00"); await expect(modo).not.toBeChecked();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  const ajuda = page.getByRole("button", { name: "Ajuda sobre Perfil produtivo", exact: true });
  await ajuda.focus(); await ajuda.press("Enter"); await expect(page.getByRole("region", { name: "Ajuda: Perfil produtivo", exact: true })).toContainText("um Ciclo por cultura"); await ajuda.press("Escape"); await expect(ajuda).toBeFocused();
  const ajudaProducao = page.getByRole("button", { name: "Ajuda sobre produção total colhida", exact: true });
  await ajudaProducao.press("Enter"); await expect(page.getByRole("region", { name: "Ajuda: produção total colhida", exact: true })).toContainText("produtividade"); await ajudaProducao.press("Escape");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Produção e carbono");
  await expect(seca).toHaveCount(0); await expect(fatores).toContainText("Matéria seca efetiva: 0,87");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click(); await page.getByLabel("Cultura", { exact: true }).selectOption("cana-de-acucar");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Produção e carbono"); await expect(seca).toHaveValue("20,00");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  const real = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  expect(real.documento.contextoAmbiental.fracaoMateriaSecaManual.valor).toBe("50");
  expect(real.documento.contextoAmbiental.fracaoMateriaSecaNecessaria.valor).toBe("20");
  await page.screenshot({ path: info.outputPath("materia-seca-necessaria.png"), fullPage: true });
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json();
  expect(snapshotDoUltimoLote(lotes, "CARBON_UPTAKE").resultado.co2CapturadoKgTalhao).toBe(2090);
});

test("documento11 legado atualiza família produção explicitamente preservando pH e fontes", async ({ page, request }) => {
  const f = await preparar(request, "maize", true);
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token); await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra produção");
  await page.getByRole("button", { name: "Atualizar documento Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar atualização do documento", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Produção e carbono");
  const fatores = page.getByRole("region", { name: "Fatores de produção", exact: true });
  await expect(fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).toBeChecked();
  await expect(fatores.getByLabel("Fração de matéria seca", { exact: true })).toHaveValue("50,00");
  await expect(fatores.getByLabel(/Fonte/)).toHaveCount(0);
  const real = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  expect(real.documento.contextoAmbiental.personalizacaoProducao.camposConvertidos).toEqual(["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"]);
  expect(real.documento.etapas[0].solo.personalizacao.ativo).toBe(false);
  expect(real.documento.contextoAmbiental.origens.fracaoMateriaSecaManual).toBe("Laudo histórico");
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json();
  expect(snapshotDoUltimoLote(lotes, "CARBON_UPTAKE").resultado.co2CapturadoKgTalhao).toBeGreaterThan(0);
});
