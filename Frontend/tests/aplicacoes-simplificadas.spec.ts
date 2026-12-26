import { snapshotDoUltimoLote, abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });
async function preparar(request: APIRequestContext, legado = false) {
  async function post(path: string, data: unknown, token?: string) {
    const r = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
  }
  const email = `aplicacoes57-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente aplicações", email, senhaTemporaria: "TempP03!!", papel: "USUARIO" }, admin.token);
  const temp = await post("/api/autenticacao/entrar", { email, senha: "TempP03!!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "TempP03!!", novaSenha: "SenhaFinalP03!" }, temp.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "SenhaFinalP03!" });
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const projeto = await post("/api/trabalho/projetos", { nome: "Aplicações 57", ...cmd(0) }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Aplicações 57", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], ...cmd(1) }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra aplicações", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", ...cmd(1) }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const entrada = (produto: string, tipo: string, valor: string, unidade: string, dados: object = {}) => ({ id: randomUUID(), produto, tipo, declaracao: "INFORMADO", quantidade: medida(valor, unidade), ...dados });
  const vinhaca: Record<string, unknown> = { origemTeorN: "MANUAL", nitrogenioTotalKgNM3: legado ? "" : "0.6", fonte: "Laudo histórico guardado" };
  if (!legado) vinhaca.personalizacao = { ativo: false, campos: ["nitrogenioTotalKgNM3"], camposConvertidos: ["nitrogenioTotalKgNM3"] };
  const documento = { ...ciclo.documento, nome: "Ciclo aplicações", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Aplicações", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [
      entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", { mineral: { grupo: "UREA", composicaoManual: { percentualN: "inválido", percentualP2o5: "", percentualK2o: "", fonte: "Backup antigo" } } }),
      entrada("Mistura original", "FERTILIZANTE_MINERAL", "100", "kg/ha", { mineral: { grupo: "UREA", composicaoManual: { percentualN: "45", percentualP2o5: "0", percentualK2o: "0" } }, co2Fossil: { tipo: "UREIA" } }),
      entrada("Vinhaça", "VINHACA", "120", "m3/ha", { vinhaca }),
      entrada("Esterco bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha", { esterco: { grupoAnimal: "CATTLE", tipo: "STAPLE_MANURE", fatorSazonalPercentual: "100" } }),
      entrada("Calcário", "CORRETIVO", "1000", "kg"),
    ] }] };
  const headers = { Authorization: `Bearer ${token}` };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  return { email, token, ciclo, headers };
}
async function abrir(page: Page) {
  await abrirInventarioPelaFazenda(page, "Safra aplicações");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await abrirEntradas(page);
}
async function abrirEntradas(page: Page) {
  for (let numero = 1; numero <= 5; numero++) {
    const detalhes = page.getByRole("region", { name: `Entrada ${numero}`, exact: true }).locator("details").first();
    if (await detalhes.getAttribute("open") === null) await detalhes.locator("summary").first().click();
  }
}

test("aplicações usam catálogo e padrão, recuperam ajuste e calculam sem citações", async ({ page, request }, info) => {
  const f = await preparar(request); const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token); await page.goto("/"); await abrir(page);
  const catalogada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await expect(catalogada.getByLabel("N (%)", { exact: true })).toHaveCount(0);
  await catalogada.getByText("Composição do catálogo congelado", { exact: true }).click(); await expect(catalogada).toContainText("N 45,00%");
  for (const [entrada, nome] of [[1, "Composição do fertilizante"], [4, "Origem do esterco"]] as const) {
    const regiao = page.getByRole("region", { name: `Entrada ${entrada}`, exact: true });
    const ajuda = regiao.getByRole("button", { name: `Ajuda sobre ${nome}`, exact: true });
    await ajuda.tap(); await expect(regiao.getByRole("region", { name: `Ajuda: ${nome}`, exact: true })).toBeVisible(); await ajuda.press("Escape"); await expect(ajuda).toBeFocused();
  }
  const semMutacao = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json(); expect(semMutacao.versao).toBe(2);
  const manual = page.getByRole("region", { name: "Entrada 2", exact: true });
  await expect(manual.getByLabel("N (%)", { exact: true })).toHaveValue("45,00");
  await expect(page.getByLabel(/Fonte da composição|Fonte do teor de N|Fonte do N total|Fonte da classificação/)).toHaveCount(0);
  const vin = page.getByRole("region", { name: "Entrada 3", exact: true });
  const modo = vin.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true });
  const n = vin.getByLabel("Teor de N da vinhaça (kg N/m³)", { exact: true });
  await expect(modo).not.toBeChecked(); await expect(n).toHaveCount(0); await expect(vin).toContainText("0,38 kg N/m³");
  const ajuda = vin.getByRole("button", { name: "Ajuda sobre Nitrogênio da vinhaça", exact: true });
  await ajuda.tap(); await expect(vin.getByRole("region", { name: "Ajuda: Nitrogênio da vinhaça", exact: true })).toBeVisible();
  await ajuda.press("Escape"); await expect(ajuda).toBeFocused(); await ajuda.press("Enter");
  await vin.getByRole("button", { name: "Fechar ajuda", exact: true }).click(); await expect(ajuda).toBeFocused();
  await modo.check(); await expect(n).toHaveValue("0,60"); await n.fill(""); await expect(n).toHaveAttribute("aria-invalid", "true");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible(); await page.reload(); await abrir(page);
  await expect(modo).toBeChecked(); await expect(n).toHaveValue("");
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Teor de N da vinhaça", exact: true }).click();
  await expect(n).toBeFocused(); await n.fill("0"); await expect(vin).toContainText("0 kg N/m³");
  await vin.getByRole("button", { name: "Voltar ao valor default: teor de N", exact: true }).click(); await expect(n).toHaveCount(0);
  await vin.getByRole("checkbox", { name: "Personalizar teor de N", exact: true }).check(); await expect(n).toHaveValue("0,00");
  await modo.uncheck(); await expect(n).toHaveCount(0);
  const esterco = page.getByRole("region", { name: "Entrada 4", exact: true });
  await expect(esterco.getByLabel("N total do esterco (%)", { exact: true })).toBeVisible();
  await expect(esterco.getByLabel("Densidade do esterco (kg/m³)", { exact: true })).toHaveCount(0);
  await esterco.getByLabel("N total do esterco (%)", { exact: true }).fill("5,2");
  const corretivo = page.getByRole("region", { name: "Entrada 5", exact: true });
  await corretivo.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_NAO_DOLOMITICO");
  await expect(corretivo.getByRole("region", { name: "Classificação de CO₂ fóssil", exact: true })).toHaveCount(0);
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("aplicacoes.png"), fullPage: true });
  await ajuda.tap(); await page.screenshot({ path: info.outputPath("aplicacoes-ajuda.png"), fullPage: true }); await ajuda.press("Escape");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const card = page.getByRole("article", { name: "CO₂ fóssil · Ciclo 1 · Atual", exact: true });
  await expect(card).toContainText("733,33 kg CO₂"); await card.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(card).not.toContainText("Fonte pendente"); await card.screenshot({ path: info.outputPath("co2-resultado.png") });
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`, { headers: f.headers })).json();
  const co2 = snapshotDoUltimoLote(lotes, "CO2_FOSSIL"); expect(co2.resultado.co2FossilKg).toBe(733.333333);
  const salvo = await (await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}`, { headers: f.headers })).json();
  expect(salvo.documento.etapas[0].entradas[2].vinhaca.fonte).toBe("Laudo histórico guardado"); expect(salvo.documento.etapas[0].entradas[2].vinhaca.nitrogenioTotalKgNM3).toBe("0");
  expect(erros).toEqual([]);
});

test("rascunho 11 migra vinhaça incompleta sem apagar a fonte nem publicar amônia com teor ausente", async ({ page, request }, info) => {
  const f = await preparar(request, true); await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), f.token); await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra aplicações");
  await page.getByRole("button", { name: "Atualizar documento Ciclo 1", exact: true }).click(); await page.getByRole("button", { name: "Confirmar atualização do documento", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click(); await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click(); await abrirEntradas(page);
  const vin = page.getByRole("region", { name: "Entrada 3", exact: true });
  await expect(vin.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true })).toBeChecked();
  await expect(vin.getByLabel("Teor de N da vinhaça (kg N/m³)", { exact: true })).toHaveAttribute("aria-invalid", "true");
  await vin.getByText("Ajuste guardado e origem", { exact: true }).click(); await expect(vin).toContainText("Laudo histórico guardado");
  const previa = await (await request.get(`${backend}/api/trabalho/revisoes/${f.ciclo.revisaoId}/previa`, { headers: f.headers })).json();
  expect(previa.contribuicoes.some((c: { motor: string }) => c.motor === "AMONIA")).toBe(false);
  await page.screenshot({ path: info.outputPath("aplicacoes-migradas.png"), fullPage: true }); expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});
