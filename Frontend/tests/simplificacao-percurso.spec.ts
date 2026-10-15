import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { readFileSync } from "node:fs";
import { conferirAjudasAlinhadas } from "./ajudas-layout";
import { abrirContextoInventario, selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";

const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
const controle = (campos: string[], ativo = true) => ({ ativo, campos, camposConvertidos: campos });
const completo = JSON.parse(readFileSync(new URL("../../Backend/src/test/resources/percurso-simplificado-66.json", import.meta.url), "utf8"));
async function preparar(request: APIRequestContext, territorial = false) {
  async function post(path: string, data: unknown, token?: string) {
    const r = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
  }
  const email = `percurso66-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente percurso", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temp = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "SenhaFinalP03!" }, temp.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "SenhaFinalP03!" });
  const headers = { Authorization: `Bearer ${token}` };
  const projeto = await post("/api/trabalho/projetos", { nome: "Percurso 66", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda 66", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: territorial ? [{ nome: "Norte", area: "5" }, { nome: "Sul", area: "5" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const talhaoIds = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: `Safra 66 ${email}`, dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES", talhaoIds, condicaoClimatica: "WARM", versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const teores = { unidade: "mg/kg MS", valores: { cd: "0", cu: "0", pb: "0", cr: "0", hg: "0", as: "0" } };
  const documento = { ...ciclo.documento, nome: "Milho 66", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    ...(territorial ? { talhaoIds, areasTalhoes: talhaoIds.map((talhaoId: string) => ({ talhaoId, area: medida("1", "ha") })) } : {}),
    contextoAmbiental: { baseProducao: "MASSA_FRESCA" },
    erosao: { modo: "CONSOLIDADA", recortes: [], consolidada: { kErodibilidade: medida("0.01", "t h/MJ/mm"), personalizacao: { ...controle(["kErodibilidade"]), camposConvertidos: completo.erosao.consolidada.personalizacao.camposConvertidos } } },
    metais: { anoReferencia: "2026", baseAnualConfirmada: true, teoresColheita: teores },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" }, metais: { teores, fracaoMateriaSeca: medida("50", "%") } }] }] };
  const r = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, sessaoEdicao: randomUUID(), versaoEsperada: 1, chaveIdempotente: randomUUID() } }); expect(r.ok(), await r.text()).toBeTruthy();
  const ler = async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  const resultados = async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  return { token, admin: admin.token, headers, inventario, ciclo, ler, resultados, post, documento, fazenda };
}
async function entrar(page: Page, token: string) { await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token); await page.goto("/"); }
async function abrir(page: Page, consulta = false, nome = "Safra 66") {
  await page.getByRole("button", { name: `Abrir inventário ${nome}`, exact: true }).click();
  await page.getByRole("button", { name: `${consulta ? "Consultar Ciclo" : "Retomar preenchimento do Ciclo"} 1`, exact: true }).click();
}
async function conferirAjuda(page: Page, nome: string) {
  const ajuda = page.getByRole("button", { name: `Ajuda sobre ${nome}`, exact: true });
  await expect(ajuda).toBeEnabled(); await ajuda.focus(); await ajuda.press("Enter");
  await expect(page.getByRole("region", { name: `Ajuda: ${nome}`, exact: true })).toBeVisible();
  await ajuda.press("Escape"); await expect(ajuda).toBeFocused(); await ajuda.tap();
  await page.getByRole("region", { name: `Ajuda: ${nome}`, exact: true }).getByRole("button", { name: "Fechar ajuda", exact: true }).click(); await expect(ajuda).toBeFocused();
}

test("Administrador consulta ajuda específica de erosão e análises sem liberar escrita", async ({ request, page }, info) => {
  const f = await preparar(request); await entrar(page, f.admin); await abrir(page, true, f.inventario.nome);
  const antes = await f.ler(), resultados = await f.resultados();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  await selecionarParametroAmbiental(page, "kErodibilidade"); await conferirAjuda(page, "K de erodibilidade");
  await expect(page.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true })).toBeDisabled();
  await selecionarGrupoAmbiental(page, "Metais"); await conferirAjuda(page, "período anual dos metais");
  await selecionarParametroAmbiental(page, "teoresColheita.valores.hg"); await conferirAjuda(page, "teor de Hg na colheita");
  await expect(page.getByLabel("Teor de Hg (mg/kg MS)", { exact: true })).toBeDisabled();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("region", { name: "Entrada 1", exact: true }).locator("summary").first().click();
  await conferirAjuda(page, "matéria seca de Urea · Entrada 1 · Adubação · Ciclo consolidado");
  await expect(page.getByLabel("Fração de matéria seca da entrada", { exact: true })).toBeDisabled();
  await expect(page.getByRole("button", { name: "Adicionar entrada", exact: true })).toBeDisabled();
  expect((await f.ler()).documento).toEqual(antes.documento); expect((await f.ler()).versao).toBe(antes.versao); expect(await f.resultados()).toEqual(resultados);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await page.screenshot({ path: info.outputPath("consulta-ajuda.png"), fullPage: true });
});

test("consulta desabilita controles e ações agrícolas de operações queima e resíduos", async ({ request, page }, info) => {
  const f = await preparar(request), atual = await f.ler();
  const documento = { ...atual.documento,
    operacoes: { modo: "DETALHADO", modoAlocacao: "AVANCADA", operacoes: [{ id: randomUUID(), nomeOperacao: "Preparo", equipamento: "Trator", tier: "TIER_2", consumo: medida("10", "L/ha"), fracaoBiodiesel: "0", alvoAlocacao: "Milho", anosOperacao: "1" }], alocacao: { anosSistema: "1", culturas: [{ id: randomUUID(), nomeCultura: "Milho", fracaoArea: "1", tratamento: "NEUTRAL", diasInformados: "90", personalizacao: { ativo: true, campos: ["diasInformados"], camposConvertidos: ["diasInformados", "diasPadrao"] } }] } },
    queima: { modo: "CONSOLIDADA", recortes: [], consolidada: { id: randomUUID(), declaracao: "NAO_OCORREU", areaQueimadaHa: medida("1", "ha") } },
    residuosSolidos: [{ id: randomUUID(), tipoResiduo: "Palha", natureza: "APLICADO_AO_SOLO", quantidade: medida("2", "kg/ha"), destino: "Solo", observacao: "Registro salvo", versaoReferencia: "workbook-residuos-manual-v1" }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento, sessaoEdicao: randomUUID(), versaoEsperada: atual.versao, chaveIdempotente: randomUUID() } }); expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await entrar(page, f.admin); await abrir(page, true, f.inventario.nome);
  const antes = await f.ler(), resultados = await f.resultados();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  for (const [navegacao, regiao, ajuda, acoes] of [
    ["Operações e combustíveis", "Registro de operações e combustíveis", "origem e alocação do consumo", ["Adicionar operação", "Remover registro de operações", "Adicionar cultura à alocação", "Voltar ao automático — dias informados"]],
    ["Queima de biomassa", "Registro de queima", "registro de queima", ["Retirar dados da ocorrência"]],
    ["Resíduos sólidos", "Declarações de resíduos sólidos", "declarações de resíduos sólidos", ["Adicionar resíduo", "Remover resíduo 1"]],
  ] as const) {
    await page.getByRole("navigation", { name: "Manejo do Ciclo", exact: true }).getByRole("button", { name: navegacao, exact: true }).click();
    const grupo = page.getByRole("region", { name: regiao, exact: true });
    for (const campo of await grupo.locator("input,select,textarea").all()) await expect(campo).toBeDisabled();
    for (const acao of acoes) await expect(grupo.getByRole("button", { name: acao, exact: true })).toBeDisabled();
    await conferirAjuda(page, ajuda);
    if (navegacao === "Resíduos sólidos") {
      const referencia = grupo.getByText("Ver referência do resíduo 1", { exact: true });
      await referencia.press("Enter");
      await expect(referencia.locator("..").getByText("Referência deste registro: workbook-residuos-manual-v1.", { exact: true })).toBeVisible();
      await referencia.press("Space");
      await expect(referencia.locator("..").locator("p")).not.toBeVisible();
    }
    await page.screenshot({ path: info.outputPath(`consulta-${navegacao}.png`), fullPage: true });
  }
  expect((await f.ler()).documento).toEqual(antes.documento); expect((await f.ler()).versao).toBe(antes.versao); expect(await f.resultados()).toEqual(resultados);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("consulta apresenta ajustes do Ciclo e aplicação como dados informados legíveis", async ({ request, page }, info) => {
  const f = await preparar(request), atual = await f.ler();
  const documento = { ...atual.documento, contextoAmbiental: { ...atual.documento.contextoAmbiental, fracaoMateriaSecaManual: medida("50", "%"), personalizacaoProducao: { ativo: true, campos: ["fracaoMateriaSecaManual"], camposConvertidos: ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"] } },
    etapas: atual.documento.etapas.map((e: { entradas: unknown[] }) => ({ ...e, entradas: [...e.entradas, { id: randomUUID(), produto: "Vinhaça", tipo: "VINHACA", declaracao: "INFORMADO", quantidade: medida("10", "m3/ha"), vinhaca: { origemTeorN: "MANUAL", nitrogenioTotalKgNM3: "0.6", personalizacao: { ativo: true, campos: ["nitrogenioTotalKgNM3"], camposConvertidos: ["nitrogenioTotalKgNM3"] } } }] })) };
  const r = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento, sessaoEdicao: randomUUID(), versaoEsperada: atual.versao, chaveIdempotente: randomUUID() } }); expect(r.ok(), await r.text()).toBeTruthy();
  await entrar(page, f.admin); await abrir(page, true, f.inventario.nome);
  const antes = await f.ler(); await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  const carbono = consulta.locator('[data-calculo="CARBON_UPTAKE"]'), amonia = consulta.locator('[data-calculo="AMONIA"]');
  for (const calculo of [carbono, amonia]) await calculo.locator("summary").filter({ hasText: "Dados disponíveis e condições" }).click();
  const informadoCarbono = carbono.locator("section").filter({ has: page.getByRole("heading", { name: "Dados informados", exact: true }) });
  const informadoAmonia = amonia.locator("section").filter({ has: page.getByRole("heading", { name: "Dados informados", exact: true }) });
  await expect(informadoCarbono).toContainText("Ajuste do Ciclo: 0.5");
  await expect(informadoAmonia).toContainText("Ajuste da aplicação: 0.6");
  await expect(consulta).not.toContainText("AJUSTE_CICLO"); await expect(consulta).not.toContainText("AJUSTE_APLICACAO");
  expect(await f.ler()).toEqual(antes); expect(await f.resultados()).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await page.screenshot({ path: info.outputPath("origens-legiveis.png"), fullPage: true });
});

test("ajudas úteis e referências expansíveis são consultadas sem mutação", async ({ request, page }, info) => {
  const f = await preparar(request); await entrar(page, f.token); await abrir(page, false, f.inventario.nome);
  const antes = await f.ler();
  await expect(page.getByRole("button", { name: "Ajuda sobre percurso do Ciclo", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await conferirAjuda(page, "Perfil produtivo"); await conferirAjuda(page, "produção total colhida");
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click(); await expect(page.getByRole("button", { name: "Ajuda sobre Revisão e conclusão", exact: true })).toHaveCount(0);
  await conferirAjuda(page, "requisitos conhecidos dos cálculos");
  await expect(page.getByRole("button", { name: "Ajuda sobre conclusão do Ciclo", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("Salvar o rascunho não executa cálculos");
  await expect(page.getByRole("dialog")).toContainText("Concluir o Ciclo não finaliza o Inventário");
  await page.getByRole("button", { name: "Voltar ao preenchimento", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click(); await expect(page.getByRole("button", { name: "Ajuda sobre consulta dos cálculos do Ciclo", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await abrirContextoInventario(page); await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click(); await conferirAjuda(page, "preparação salva"); await conferirAjuda(page, "contexto ambiental preservado"); const fatoresRegionais = page.getByText("Ver fatores regionais PestLCI", { exact: true }); await fatoresRegionais.press("Enter"); await expect(fatoresRegionais.locator("..").getByText("Solo agrícola:", { exact: false })).toBeVisible(); await fatoresRegionais.press("Space"); await page.getByRole("button", { name: "Resultados", exact: true }).click();
  await conferirAjuda(page, "resultados da Revisão"); await conferirAjuda(page, "contribuições consolidadas");
  expect((await f.ler()).documento).toEqual(antes.documento); expect((await f.ler()).versao).toBe(antes.versao); expect(await f.resultados()).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await page.screenshot({ path: info.outputPath("previa-ajuda.png"), fullPage: true });
});

test("pH necessário fica separado do backup e não ativa o modo ao preencher", async ({ request, page }) => {
  const f = await preparar(request);
  const r = await request.put(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/personalizacao`, { headers: f.headers, data: { schemaVersao: 2, solo: { ph: "6.7", fonte: "Laudo antigo", personalizacao: controle(["ph"], false) }, versaoEsperada: 3, chaveIdempotente: randomUUID() } }); expect(r.ok(), await r.text()).toBeTruthy();
  let restaurada = false;
  // Somente a referência do GET de apresentação é fixture; os saves/leituras de estado são HTTP reais.
  await page.route("**/api/trabalho/**", async route => {
    if (route.request().method() !== "GET" || restaurada) return route.continue();
    const response = await route.fetch(), body = await response.json();
    for (const item of Array.isArray(body) ? body : [body]) {
      if (item.id === f.inventario.id && item.revisao) delete item.revisao.contexto.fatoresRegionais.soilPh;
      if (item.id === f.inventario.revisao.id && item.contexto) delete item.contexto.fatoresRegionais.soilPh;
    }
    await route.fulfill({ response, json: body });
  });
  await entrar(page, f.token); await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  const fatores = page.getByRole("region", { name: "Fatores da Revisão", exact: true }), campo = fatores.getByLabel("pH do solo", { exact: true });
  await expect(campo).toHaveValue(""); await expect(campo).toHaveAttribute("aria-invalid", "true"); await expect(fatores.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).not.toBeChecked();
  await campo.fill("7,1"); await page.getByRole("button", { name: "Salvar fatores personalizados", exact: true }).click(); await expect(page.getByText("Fatores personalizados salvos", { exact: true })).toBeVisible();
  const saved = await (await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}`, { headers: f.headers })).json();
  expect(saved.contexto.solo.ph).toBe("6.7"); expect(saved.contexto.solo.phNecessario).toBe("7.1"); expect(saved.contexto.solo.personalizacao.ativo).toBe(false); expect(saved.contexto.solo.fonte).toBe("Laudo antigo");
  restaurada = true; await page.reload(); await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(campo).toHaveCount(0); await expect(fatores).toContainText("Referência regional"); expect(await f.resultados()).toEqual([]);
});

test("pH necessário do Talhão permanece visível ao herdar outro necessário da Revisão", async ({ request, page }, info) => {
  const f = await preparar(request, true), norte = f.fazenda.talhoes[0].id;
  const save = await request.put(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/personalizacao`, { headers: f.headers, data: { schemaVersao: 2, solo: { ph: "6.7", phNecessario: "7.1", personalizacao: controle(["ph"], false) }, solosTalhoes: [{ talhaoId: norte, solo: { ph: "9", phNecessario: "8", personalizacao: controle(["ph"], false) } }], versaoEsperada: 3, chaveIdempotente: randomUUID() } }); expect(save.ok(), await save.text()).toBeTruthy();
  await page.route("**/api/trabalho/**", async route => {
    if (route.request().method() !== "GET") return route.continue(); const response = await route.fetch(), body = await response.json();
    for (const item of Array.isArray(body) ? body : [body]) { if (item.id === f.inventario.id && item.revisao) delete item.revisao.contexto.fatoresRegionais.soilPh; if (item.id === f.inventario.revisao.id && item.contexto) delete item.contexto.fatoresRegionais.soilPh; }
    await route.fulfill({ response, json: body });
  });
  await entrar(page, f.token); await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  const talhao = page.getByRole("region", { name: "Fatores do Talhão Norte", exact: true }); await expect(talhao.getByLabel("pH do solo em Norte", { exact: true })).toHaveValue("8");
  await expect(talhao.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).not.toBeChecked();
  const sul = page.getByRole("region", { name: "Fatores do Talhão Sul", exact: true }); await expect(sul.getByRole("textbox")).toHaveCount(0); await expect(sul).toContainText("pH herdado: 7,1");
  const antes = await (await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}`, { headers: f.headers })).json(); await conferirAjuda(page, "pH do solo em Norte"); expect(await (await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}`, { headers: f.headers })).json()).toEqual(antes); expect(await f.resultados()).toEqual([]);
  await page.screenshot({ path: info.outputPath("ph-necessario-talhao.png"), fullPage: true });
});

for (const territorial of [false, true]) test(`novo Inventário ${territorial ? "com" : "sem"} Talhões retoma conclui finaliza e copia sem citações`, async ({ request, page }, info) => {
  test.setTimeout(120_000);
  const f = await preparar(request, territorial); await entrar(page, f.token);
  await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click(); await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await conferirAjuda(page, "preparação do Inventário"); await conferirAjuda(page, "organização territorial do Inventário");
  await conferirAjudasAlinhadas(page);
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Novo 66"); await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01"); await page.getByLabel("Data final", { exact: true }).fill("2026-12-31"); await page.getByLabel("Condição climática", { exact: true }).selectOption("WARM");
  if (territorial) { await page.getByRole("radio", { name: "Com Talhões", exact: true }).check(); await page.getByRole("checkbox", { name: "Norte · 5 ha", exact: true }).check(); await page.getByRole("checkbox", { name: "Sul · 5 ha", exact: true }).check(); }
  const criada = page.waitForResponse(r => r.url().endsWith(`/fazendas/${f.fazenda.id}/inventarios`) && r.request().method() === "POST"); await page.getByRole("button", { name: "Criar inventário", exact: true }).click(); const novo = await (await criada).json();
  const iniciado = page.waitForResponse(r => r.url().endsWith(`/revisoes/${novo.revisao.id}/ciclos`) && r.request().method() === "POST"); await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click(); const ciclo = await (await iniciado).json();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho anual sem citações"); await page.getByLabel("Cultura", { exact: true }).selectOption("maize"); await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01"); await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-12-31"); await page.getByLabel("Área do Ciclo", { exact: true }).fill("2"); await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  const path = `/api/trabalho/ciclos/${ciclo.id}`;
  await expect.poll(async () => (await (await request.get(`${backend}${path}`, { headers: f.headers })).json()).documento.producao.valor).toBe("6");
  const atual = await (await request.get(`${backend}${path}`, { headers: f.headers })).json();
  // Os demais dados agrícolas são uma fixture pública explícita, sem fontes bibliográficas.
  const documento = { ...atual.documento, ...structuredClone(completo), ...(territorial ? { talhaoIds: f.fazenda.talhoes.map((t: { id: string }) => t.id), areasTalhoes: f.fazenda.talhoes.map((t: { id: string }) => ({ talhaoId: t.id, area: medida("1", "ha") })) } : {}) };
  const salvo = await request.put(`${backend}${path}/documento`, { headers: f.headers, data: { documento, sessaoEdicao: randomUUID(), versaoEsperada: atual.versao, chaveIdempotente: randomUUID() } }); expect(salvo.ok(), await salvo.text()).toBeTruthy(); const documentoPersistido = (await salvo.json()).documento;
  await page.reload(); await page.getByRole("button", { name: "Abrir inventário Novo 66", exact: true }).click(); await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click(); await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click(); await conferirAjuda(page, "produção total colhida");
  if (territorial) await conferirAjuda(page, "áreas dos Talhões");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click(); await expect(page.getByRole("button", { name: "Ajuda sobre Insumos agrícolas", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await expect(page.getByRole("button", { name: "Ajuda sobre Parâmetros ambientais", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click(); await expect(page.getByRole("region", { name: "Dados deste Ciclo", exact: true })).not.toContainText("Fonte pendente");
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click(); await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click(); await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const resultados = await (await request.get(`${backend}${path}/resultados`, { headers: f.headers })).json();
  expect(resultados).toHaveLength(1); const amonia = resultados[0].snapshots.find((s: { motor: string }) => s.motor === "AMONIA"); expect(amonia.resultado.totalKgNh3Ha).toBe(8.91);
  const carbono = resultados[0].snapshots.find((s: { motor: string }) => s.motor === "CARBON_UPTAKE"); expect(carbono.resultado.co2CapturadoKgTalhao).toBe(9091.5);
  await conferirAjuda(page, "resultados da Revisão"); await abrirContextoInventario(page); await page.getByRole("button", { name: "Conferir finalização", exact: true }).click(); await expect(page.getByRole("button", { name: "Confirmar finalização", exact: true })).toBeEnabled(); await expect(page.getByRole("button", { name: "Ajuda sobre finalização do Inventário", exact: true })).toHaveCount(0); await page.getByRole("button", { name: "Confirmar finalização", exact: true }).click(); await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  const oficial = await (await request.get(`${backend}/api/trabalho/inventarios/${novo.id}/resultado-oficial`, { headers: f.headers })).json();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click(); await page.getByRole("button", { name: "Consultar Ciclo 1", exact: true }).click(); await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Metais"); await selecionarParametroAmbiental(page, "teoresColheita.valores.hg"); await conferirAjuda(page, "teor de Hg na colheita"); await expect(page.getByLabel("Teor de Hg (mg/kg MS)", { exact: true })).toBeDisabled();
  await abrirContextoInventario(page); await page.getByRole("button", { name: "Corrigir inventário", exact: true }).click(); await expect(page.getByRole("dialog")).toContainText("catálogos preservados na original"); await expect(page.getByRole("button", { name: "Ajuda sobre correção do Inventário", exact: true })).toHaveCount(0); await page.getByRole("button", { name: "Criar revisão corretiva", exact: true }).click(); await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  const copia = await (await request.get(`${backend}/api/trabalho/inventarios/${novo.id}`, { headers: f.headers })).json(); expect(copia.revisao.id).not.toBe(oficial.revisao.id); expect(copia.revisao.contexto.catalogos).toEqual(oficial.revisao.contexto.catalogos); const copiados = await (await request.get(`${backend}/api/trabalho/revisoes/${copia.revisao.id}/ciclos`, { headers: f.headers })).json(); expect(copiados.ciclos[0].documento).toEqual(documentoPersistido);
  expect((await (await request.get(`${backend}/api/trabalho/inventarios/${novo.id}/resultado-oficial`, { headers: f.headers })).json())).toEqual(oficial);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await page.screenshot({ path: info.outputPath(`novo-${territorial ? "com" : "sem"}-talhoes.png`), fullPage: true });
});

test("pendência distribuída de pH herdado abre o ajuste da Revisão sem ativar Talhão", async ({ request, page }) => {
  const f = await preparar(request, true), doc = structuredClone(f.documento), etapa = doc.etapas[0], entradas = etapa.entradas;
  etapa.fonte = { modo: "DISTRIBUIDA", talhaoIds: doc.talhaoIds }; etapa.entradas = [];
  Object.assign(etapa, { recortes: doc.talhaoIds.map((talhaoId: string) => ({ talhaoId, declaracao: "INFORMADO", entradas: entradas.map((e: object) => ({ ...e, id: randomUUID() })) })) });
  const save = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento: doc, sessaoEdicao: randomUUID(), versaoEsperada: 2, chaveIdempotente: randomUUID() } }); expect(save.ok(), await save.text()).toBeTruthy();
  const ajuste = await request.put(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/personalizacao`, { headers: f.headers, data: { schemaVersao: 2, solo: { ph: "", personalizacao: controle(["ph"]) }, solosTalhoes: doc.talhaoIds.map((talhaoId: string) => ({ talhaoId, solo: { ph: "6.7", personalizacao: controle(["ph"], false) } })), versaoEsperada: 4, chaveIdempotente: randomUUID() } }); expect(ajuste.ok(), await ajuste.text()).toBeTruthy();
  await entrar(page, f.token); await abrir(page, false, f.inventario.nome); const antes = await f.ler();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher pH do solo", exact: true }).first().click();
  const revisao = page.getByRole("region", { name: "Fatores da Revisão", exact: true }); await expect(revisao.getByLabel("pH do solo", { exact: true })).toBeFocused(); await expect(revisao.getByLabel("pH do solo", { exact: true })).toHaveAttribute("aria-invalid", "true");
  for (const nome of ["Norte", "Sul"]) { const talhao = page.getByRole("region", { name: `Fatores do Talhão ${nome}`, exact: true }); await expect(talhao.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).not.toBeChecked(); await expect(talhao.getByRole("textbox")).toHaveCount(0); }
  expect((await f.ler()).documento).toEqual(antes.documento); expect(await f.resultados()).toEqual([]);
});

test("erosão sem referência em consulta mantém necessário vazio bloqueado e ajuda acionável", async ({ request, page }, info) => {
  const f = await preparar(request); const doc = structuredClone(f.documento); doc.erosao.consolidada.personalizacao.ativo = false;
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento: doc, sessaoEdicao: randomUUID(), versaoEsperada: 2, chaveIdempotente: randomUUID() } }); expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.route("**/api/trabalho/**", async route => {
    if (route.request().method() !== "GET") return route.continue(); const response = await route.fetch(), body = await response.json();
    for (const item of Array.isArray(body) ? body : [body]) { if (item.id === f.inventario.id && item.revisao) delete item.revisao.contexto.fatoresRegionais.erodibilityFactor; if (item.id === f.inventario.revisao.id && item.contexto) delete item.contexto.fatoresRegionais.erodibilityFactor; }
    await route.fulfill({ response, json: body });
  });
  await entrar(page, f.admin); await abrir(page, true, f.inventario.nome); const antes = await f.ler(); await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  const campo = page.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true }); await expect(campo).toHaveValue(""); await expect(campo).toBeDisabled(); await expect(campo).toHaveAttribute("aria-invalid", "true"); await conferirAjuda(page, "K de erodibilidade");
  expect((await f.ler()).documento).toEqual(antes.documento); expect((await f.ler()).versao).toBe(antes.versao); expect(await f.resultados()).toEqual([]); await page.screenshot({ path: info.outputPath("necessario-readonly.png"), fullPage: true });
});

test("rascunho migrado guarda citações antigas e ajustes mistos até finalização e adoção explícita", async ({ request, page }, info) => {
  const f = await preparar(request); await f.post(`/api/trabalho/ciclos/${f.ciclo.id}/descarte`, { versaoEsperada: 2, chaveIdempotente: randomUUID() }, f.token); const ciclo = await f.post(`/api/trabalho/revisoes/${f.inventario.revisao.id}/ciclos`, { versaoEsperada: 4, chaveIdempotente: randomUUID() }, f.token);
  const doc = { ...ciclo.documento, ...structuredClone(completo), schemaVersao: 10 };
  delete doc.contextoAmbiental.personalizacaoNitrogenio; delete doc.contextoAmbiental.personalizacaoProducao; delete doc.erosao.consolidada.personalizacao; delete doc.etapas[0].solo.personalizacao;
  doc.etapas[0].solo.ph = "7.1"; doc.etapas[0].solo.fonte = "Laudo histórico da Etapa";
  const path = `/api/trabalho/ciclos/${ciclo.id}`;
  const save = await request.put(`${backend}${path}/documento`, { headers: f.headers, data: { documento: doc, sessaoEdicao: randomUUID(), versaoEsperada: 1, chaveIdempotente: randomUUID() } }); expect(save.ok(), await save.text()).toBeTruthy();
  await entrar(page, f.token); await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Consultar Ciclo 2", exact: true }).click(); await expect(page.getByRole("button", { name: "Ajuda sobre percurso do Ciclo", exact: true })).toHaveCount(0); await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Atualizar documento Ciclo 2", exact: true }).click(); await page.getByRole("button", { name: "Confirmar atualização do documento", exact: true }).click(); await expect(page.getByRole("button", { name: "Retomar preenchimento do Ciclo 2", exact: true })).toBeVisible();
  const migrado = await (await request.get(`${backend}${path}`, { headers: f.headers })).json(); expect(migrado.documento.etapas[0].solo.ph).toBe("7.1"); expect(migrado.documento.etapas[0].solo.fonte).toBe("Laudo histórico da Etapa"); expect(migrado.documento.contextoAmbiental.personalizacaoNitrogenio.ativo).toBe(true); expect(migrado.documento.contextoAmbiental.fracaoAreaRenovadaAnualmente.valor).toBe("");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 2", exact: true }).click(); await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Resíduos e solo"); await selecionarParametroAmbiental(page, "fracaoAreaRenovadaAnualmente");
  const renovacao = page.getByRole("region", { name: "Renovação anual", exact: true }); await expect(renovacao.getByLabel("Fração da área renovada por ano", { exact: true })).toHaveAttribute("aria-invalid", "true"); await renovacao.getByRole("button", { name: "Voltar ao automático", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click(); const ph = page.getByRole("region", { name: "Fatores da etapa", exact: true }); await ph.getByLabel("pH específico da etapa", { exact: true }).fill(""); await expect(ph.getByLabel("pH específico da etapa", { exact: true })).toHaveAttribute("aria-invalid", "true"); await ph.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).uncheck();
  await expect.poll(async () => (await (await request.get(`${backend}${path}`, { headers: f.headers })).json()).documento.etapas[0].solo.personalizacao.ativo).toBe(false); await page.reload(); await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 2", exact: true }).click(); await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click(); await ph.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check(); await expect(ph.getByLabel("pH específico da etapa", { exact: true })).toHaveValue(""); await ph.getByRole("button", { name: "Voltar ao automático", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click(); await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click(); await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await page.reload(); await page.getByRole("button", { name: `Abrir inventário ${f.inventario.nome}`, exact: true }).click(); await page.getByRole("button", { name: "Conferir finalização", exact: true }).click(); await page.getByRole("button", { name: "Confirmar finalização", exact: true }).click(); await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  const oficial = await (await request.get(`${backend}/api/trabalho/inventarios/${f.inventario.id}/resultado-oficial`, { headers: f.headers })).json(); await page.getByRole("button", { name: "Corrigir inventário", exact: true }).click(); await page.getByRole("button", { name: "Criar revisão corretiva", exact: true }).click(); await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible(); await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await page.getByLabel("Condição climática da Revisão", { exact: true }).selectOption("TEMPERATE"); await page.getByRole("button", { name: "Comparar contexto", exact: true }).click(); await expect(page.getByRole("dialog")).toContainText("Disponível para adoção"); await page.getByRole("button", { name: "Confirmar atualização", exact: true }).click(); await expect(page.getByRole("dialog")).toHaveCount(0);
  const adotado = await (await request.get(`${backend}/api/trabalho/inventarios/${f.inventario.id}`, { headers: f.headers })).json(); expect(adotado.revisao.contexto.condicaoClimatica).toBe("TEMPERATE"); expect(adotado.revisao.contexto.catalogos).toEqual(oficial.revisao.contexto.catalogos); expect(await (await request.get(`${backend}/api/trabalho/inventarios/${f.inventario.id}/resultado-oficial`, { headers: f.headers })).json()).toEqual(oficial);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await page.screenshot({ path: info.outputPath("migrado-adocao-explicita.png"), fullPage: true });
});
