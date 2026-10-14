import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";

const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
async function preparar(request: APIRequestContext, territorial = false) {
  async function post(path: string, data: unknown, token?: string) {
    const r = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
  }
  const email = `erosao58-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente erosão", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temp = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "SenhaFinalP03!" }, temp.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "SenhaFinalP03!" });
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const projeto = await post("/api/trabalho/projetos", { nome: "Erosão", ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda", areaTotal: "10", areaProdutiva: "10", regiaoId: "MESORREGIAO:AGRESTE ALAGOANO", talhoes: territorial ? [{ nome: "Norte", area: "1" }, { nome: "Sul", area: "1" }] : [], ...cmd(1) }, token);
  const ids = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra Erosão", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES", talhaoIds: ids, ...cmd(1) }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const documento = { ...ciclo.documento, schemaVersao: 11, nome: "Ciclo Erosão", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("2", "ha"), producao: medida("6", "t"), talhaoIds: ids, areasTalhoes: ids.map((talhaoId: string) => ({ talhaoId, area: medida("1", "ha") })), contextoCarbono: { lucBrluc: { taxa: medida("0", "tCO2/ha/ano") } } };
  const headers = { Authorization: `Bearer ${token}` };
  const r = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } }); expect(r.ok(), await r.text()).toBeTruthy();
  const ler = async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  const resultados = async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  return { email, token, inventario, ciclo, headers, ler, resultados };
}
async function abrir(page: Page) {
  await page.getByRole("button", { name: "Abrir inventário Safra Erosão", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
}
async function entrar(page: Page, email: string) {
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!"); await page.getByRole("button", { name: "Entrar", exact: true }).click(); await abrir(page);
}
test("automático sem bloco, ajuda por toque e teclado e oráculo regional após concluir", async ({ page, request }, info) => {
  const f = await preparar(request); const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  await entrar(page, f.email);
  const grupo = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  await expect(grupo.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).not.toBeChecked();
  await expect(grupo.getByLabel(/Fonte de/)).toHaveCount(0);
  await expect(grupo.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true })).toHaveCount(0);
  const ajuda = grupo.getByRole("button", { name: "Ajuda sobre erosão e fósforo", exact: true });
  await ajuda.tap(); await expect(grupo.getByRole("region", { name: "Ajuda: erosão e fósforo", exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("erosao-ajuda.png"), fullPage: true });
  await ajuda.press("Escape"); await expect(ajuda).toBeFocused(); await ajuda.press("Enter"); await grupo.getByRole("button", { name: "Fechar ajuda", exact: true }).click(); await expect(ajuda).toBeFocused();
  expect((await f.ler()).documento.erosao).toBeUndefined(); expect(await f.resultados()).toHaveLength(0);
  await page.screenshot({ path: info.outputPath("erosao-automatica.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click(); await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const snapshot = (await f.resultados())[0].snapshots.find((s: { motor: string }) => s.motor === "FOSFORO_AGUA");
  expect(snapshot.resultado.soloErodidoKgHaAno).toBe(246.886241); expect(snapshot.resultado.fosforoAguaKgPHaAno).toBe(0.050513); expect(erros).toEqual([]);
});

test("medição zero, apagar número, retorno ao automático e backups sobrevivem à recarga", async ({ page, request }) => {
  const f = await preparar(request); await entrar(page, f.email);
  const grupo = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  const modo = grupo.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }); await modo.check();
  await grupo.getByRole("checkbox", { name: "Personalizar Solo erodido medido", exact: true }).check();
  const solo = grupo.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true }); await solo.fill("0");
  await expect.poll(async () => (await f.ler()).documento.erosao?.consolidada?.soloErodidoMedidoKgHaAno?.valor).toBe("0");
  await modo.uncheck(); await expect(solo).toHaveCount(0); await page.reload(); await abrir(page); await modo.check(); await expect(solo).toHaveValue("0");
  await solo.fill(""); await expect(solo).toHaveAttribute("aria-invalid", "true");
  await expect.poll(async () => (await f.ler()).documento.erosao?.consolidada?.soloErodidoMedidoKgHaAno?.valor).toBe("");
  await page.reload(); await abrir(page); await expect(solo).toHaveValue(""); await expect(solo).toHaveAttribute("aria-invalid", "true");
  await grupo.getByRole("button", { name: "Voltar ao automático", exact: true }).click(); await expect(solo).toHaveCount(0);
  await grupo.getByRole("checkbox", { name: "Personalizar Solo erodido medido", exact: true }).check(); await solo.fill("0");
  await selecionarParametroAmbiental(page, "kErodibilidade"); await grupo.getByRole("checkbox", { name: "Personalizar K de erodibilidade", exact: true }).check();
  await expect(grupo.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true })).toHaveAttribute("aria-invalid", "true");
  await expect.poll(async () => { const diagnostico = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/requisitos-calculo`, { headers: f.headers })).json(); return diagnostico.calculos.find((c: { motor: string }) => c.motor === "FOSFORO_AGUA").situacaoDados; }).toBe("SUFICIENTES");
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click(); await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click(); await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  expect((await f.resultados())[0].snapshots.find((s: { motor: string }) => s.motor === "FOSFORO_AGUA").resultado.soloErodidoKgHaAno).toBe(0);
});
test("ajuste parcial por Talhão mantém os outros automáticos e não publica recorte inválido", async ({ page, request }) => {
  const f = await preparar(request, true); await entrar(page, f.email);
  await page.getByLabel("Fonte territorial da erosão", { exact: true }).selectOption("DISTRIBUIDA"); await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  const norte = page.getByRole("region", { name: "Erosão em Norte", exact: true });
  await norte.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check(); await selecionarParametroAmbiental(page, "kErodibilidade");
  await norte.getByRole("checkbox", { name: "Personalizar K de erodibilidade", exact: true }).check(); await norte.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true }).fill("0");
  await expect.poll(async () => (await f.ler()).documento.erosao?.recortes[0].dados?.kErodibilidade?.valor).toBe("0");
  await page.getByRole("navigation", { name: "Talhões da erosão", exact: true }).getByRole("button", { name: /^Sul/ }).click();
  const sul = page.getByRole("region", { name: "Erosão em Sul", exact: true }); await expect(sul.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).not.toBeChecked();
  await sul.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check(); await selecionarParametroAmbiental(page, "kErodibilidade"); await sul.getByRole("checkbox", { name: "Personalizar K de erodibilidade", exact: true }).check();
  await expect(sul.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true })).toHaveAttribute("aria-invalid", "true");
  await expect.poll(async () => (await f.ler()).documento.erosao?.recortes[1].dados?.personalizacao.campos).toEqual(["kErodibilidade"]);
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click(); await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click(); await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const historico = await f.resultados(); expect(historico[0].snapshots.filter((s: { motor: string }) => s.motor === "FOSFORO_AGUA")).toHaveLength(0);
  const previa = await (await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/previa`, { headers: f.headers })).json(); expect(previa.contribuicoes.filter((c: { motor: string }) => c.motor === "FOSFORO_AGUA")).toHaveLength(0);
});
test("campo sem referência fica visível no automático e a entrada explícita preserva o modo", async ({ page, request }) => {
  const f = await preparar(request);
  // Fixture de apresentação no GET; salvar e observar persistência usam HTTP real.
  await page.route("**/api/trabalho/**", async route => {
    if (route.request().method() !== "GET") return route.continue();
    const response = await route.fetch(), body = await response.json();
    for (const item of Array.isArray(body) ? body : [body]) {
      if (item.revisao?.id === f.inventario.revisao.id) delete item.revisao.contexto.fatoresRegionais.erodibilityFactor;
      if (item.id === f.inventario.revisao.id && item.contexto) delete item.contexto.fatoresRegionais.erodibilityFactor;
    }
    await route.fulfill({ response, json: body });
  });
  await entrar(page, f.email);
  const grupo = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  const modo = grupo.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }); await expect(modo).not.toBeChecked();
  const k = grupo.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true }); await expect(k).toBeVisible(); await expect(k).toHaveValue(""); await expect(k).toHaveAttribute("aria-invalid", "true");
  await k.fill("0,02"); await expect.poll(async () => (await f.ler()).documento.erosao?.consolidada?.camposNecessarios).toEqual(["kErodibilidade"]);
  await expect(modo).not.toBeChecked(); await page.reload(); await abrir(page); await expect(k).toHaveValue("0,02"); await expect(modo).not.toBeChecked(); expect(await f.resultados()).toHaveLength(0);
});
test("dado necessário de erosão preserva ajuste inativo após recarga e reativação", async ({ page, request }, info) => {
  const f = await preparar(request), atual = await f.ler();
  const campos = ["soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "rErosividade", "fatorPraticaConservacionista", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais"];
  const documento = { ...atual.documento, erosao: { modo: "CONSOLIDADA", recortes: [], consolidada: { kErodibilidade: medida("0.02", "t h/MJ/mm"), origens: { kErodibilidade: "Laudo antigo K" }, personalizacao: { ativo: false, campos: ["kErodibilidade"], camposConvertidos: campos } } } };
  const response = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento, versaoEsperada: atual.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } }); expect(response.ok(), await response.text()).toBeTruthy();
  let restaurada = false;
  // Somente o GET de apresentação perde a referência; persistência e observações de estado são HTTP reais.
  await page.route("**/api/trabalho/**", async route => {
    if (route.request().method() !== "GET" || restaurada) return route.continue();
    const response = await route.fetch(), body = await response.json();
    for (const item of Array.isArray(body) ? body : [body]) {
      if (item.revisao?.id === f.inventario.revisao.id) delete item.revisao.contexto.fatoresRegionais.erodibilityFactor;
      if (item.id === f.inventario.revisao.id && item.contexto) delete item.contexto.fatoresRegionais.erodibilityFactor;
    }
    await route.fulfill({ response, json: body });
  });
  await entrar(page, f.email);
  const grupo = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  const modo = grupo.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  const k = grupo.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true });
  await expect(k).toHaveValue(""); await k.fill("0,03");
  await expect.poll(async () => (await f.ler()).versao).toBeGreaterThan(atual.versao + 1);
  await expect.poll(async () => (await f.ler()).documento.erosao?.consolidada?.kErodibilidade?.valor).toBe("0.02");
  await expect.poll(async () => (await f.ler()).documento.erosao?.consolidada?.dadosNecessarios?.kErodibilidade?.valor).toBe("0.03");
  await page.reload(); await abrir(page); await expect(k).toHaveValue("0,03"); await expect(modo).not.toBeChecked();
  await modo.check(); await selecionarParametroAmbiental(page, "kErodibilidade"); await expect(k).toHaveValue("0,02");
  await expect(grupo.getByRole("checkbox", { name: "Personalizar K de erodibilidade", exact: true })).toBeChecked();
  await modo.uncheck(); await expect(k).toHaveValue("0,03"); restaurada = true; await page.reload(); await abrir(page); await expect(k).toHaveCount(0);
  const guardado = (await f.ler()).documento.erosao.consolidada;
  expect(guardado.kErodibilidade).toEqual(medida("0.02", "t h/MJ/mm")); expect(guardado.dadosNecessarios.kErodibilidade).toEqual(medida("0.03", "t h/MJ/mm")); expect(guardado.origens.kErodibilidade).toBe("Laudo antigo K");
  expect(guardado.personalizacao.ativo).toBe(false); expect(guardado.personalizacao.campos).toEqual(["kErodibilidade"]); expect(await f.resultados()).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await page.screenshot({ path: info.outputPath("erosao-backup-preservado.png"), fullPage: true });
});

test("migração conjunta de erosão e produção no schema11 conserva objeto iniciado e expõe pendência", async ({ page, request }) => {
  const f = await preparar(request), atual = await f.ler();
  const documento = { ...atual.documento, contextoAmbiental: { baseProducao: "MASSA_FRESCA", fracaoMateriaSecaManual: medida("50", "%"), origens: { fracaoMateriaSecaManual: "Laudo histórico de produção" } }, erosao: { modo: "CONSOLIDADA", consolidada: {}, recortes: [] } };
  const response = await request.put(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/documento`, { headers: f.headers, data: { documento, versaoEsperada: atual.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } }); expect(response.ok(), await response.text()).toBeTruthy();
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("SenhaFinalP03!"); await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra Erosão", exact: true }).click();
  await page.getByRole("button", { name: "Atualizar documento Ciclo 1", exact: true }).click(); await page.getByRole("button", { name: "Confirmar atualização do documento", exact: true }).click();
  await expect.poll(async () => (await f.ler()).documento.erosao?.consolidada?.personalizacao?.campos).toEqual(["soloErodidoMedidoKgHaAno"]);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click(); await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  await expect(page.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true })).toHaveAttribute("aria-invalid", "true"); expect(await f.resultados()).toHaveLength(0);
  expect((await f.ler()).documento.contextoCarbono).toEqual(atual.documento.contextoCarbono);
  const migrado = (await f.ler()).documento.contextoAmbiental;
  expect(migrado.personalizacaoProducao).toEqual({ ativo: true, campos: ["fracaoMateriaSecaManual"], camposConvertidos: ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"] });
  expect(migrado.fracaoMateriaSecaManual).toEqual(documento.contextoAmbiental.fracaoMateriaSecaManual);
  expect(migrado.origens).toEqual(documento.contextoAmbiental.origens);
});
