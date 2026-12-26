import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { conferirAjudasAlinhadas } from "./ajudas-layout";
import { readFileSync } from "node:fs";
import { snapshotDoUltimoLote, abrirDetalheInsumo, selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";

const backend = "http://127.0.0.1:18081";
const ficha = JSON.parse(readFileSync(new URL("../../Backend/src/test/resources/metais-cenario-bibliografico.json", import.meta.url), "utf8"));
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
test.use({ hasTouch: true });

async function preparar(request: APIRequestContext, page: Page, { incompleta = false, safra = false } = {}) {
  const email = `metais59-${randomUUID()}@agricycle.local`;
  const admin = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } })).json();
  const criado = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${admin.token}` }, data: { nome: "Assistente das análises", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } }); expect(criado.ok()).toBeTruthy();
  const temporario = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } })).json();
  const troca = await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${temporario.token}` }, data: { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" } }); expect(troca.ok()).toBeTruthy();
  const login = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Definitiva123!" } })).json();
  const headers = { Authorization: `Bearer ${login.token}` };
  async function post(path: string, data: unknown) { const r = await request.post(`${backend}/api/trabalho${path}`, { headers, data }); expect(r.ok(), await r.text()).toBeTruthy(); return r.json(); }
  const projeto = await post("/projetos", { nome: "Análises", versaoEsperada: 0, chaveIdempotente: randomUUID() });
  const fazenda = await post(`/projetos/${projeto.id}/fazendas`, { nome: "Fazenda", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() });
  const dataInicial = safra ? "2023-10-01" : "2026-01-01";
  const inventario = await post(`/fazendas/${fazenda.id}/inventarios`, { nome: "Safra Metais", dataInicial, dataFinal: safra ? "2024-09-30" : "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", versaoEsperada: 1, chaveIdempotente: randomUUID() });
  const ciclo = await post(`/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() });
  const teores = (unidade: string, valores: Record<string, string>) => ({ unidade, valores: { ...valores } });
  const colheita = teores("mg/kg MS", ficha.entradas.colheita); if (incompleta) delete colheita.valores.hg;
  const documento = { ...ciclo.documento, nome: "CONTASOL/IPE556 sem citações", culturaCodigo: safra ? "soybeans" : "spring-wheat", dataInicial, dataFinal: safra ? "2024-01-20" : "2026-06-30", area: medida("2", "ha"), producao: medida("6", "t"),
    contextoAmbiental: { baseProducao: "MASSA_FRESCA", fracaoMateriaSecaManual: medida("85", "%"), personalizacaoProducao: { ativo: true, campos: ["fracaoMateriaSecaManual"], camposConvertidos: ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"] } },
    erosao: { modo: "CONSOLIDADA", recortes: [], consolidada: { soloErodidoMedidoKgHaAno: medida("1000", "kg solo/ha/ano"), personalizacao: { ativo: true, campos: ["soloErodidoMedidoKgHaAno"], camposConvertidos: ["soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "fatorPraticaConservacionista", "rErosividade", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais"] } } },
    metais: { anoReferencia: safra ? "2023" : "2026", baseAnualConfirmada: !safra, teoresColheita: colheita },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [
      { id: randomUUID(), produto: "Nitrato CONTASOL 27% N", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("300", "kg/ha"), mineral: { grupo: "AMMONIUM_NITRATE_AN", composicaoManual: { percentualN: "27", percentualP2o5: "0", percentualK2o: "0", fonte: "NPK legado, família57" } }, metais: { teores: teores("mg/kg produto", ficha.entradas.mineral) } },
      { id: randomUUID(), produto: "Esterco CONTASOL", tipo: "FERTILIZANTE_ORGANICO", declaracao: "INFORMADO", quantidade: medida("25", "t/ha"), esterco: { grupoAnimal: "CATTLE", tipo: "STAPLE_MANURE" }, metais: { teores: teores("mg/kg MS", ficha.entradas.organico), fracaoMateriaSeca: medida("20", "%") } },
    ] }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } }); expect(salvo.ok(), await salvo.text()).toBeTruthy();
  const ler = async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  const resultados = async () => (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  await page.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), login.token);
  await page.goto("/"); await abrir(page);
  return { headers, ciclo, ler, resultados };
}
async function abrir(page: Page) {
  await page.getByRole("navigation", { name: "Navegação principal" }).getByRole("button", { name: "Meus projetos", exact: true }).click();
  await page.getByRole("button", { name: "Abrir projeto Análises", exact: true }).click();
  await page.getByRole("button", { name: "Abrir Fazenda Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra Metais", exact: true }).click();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
}

test("soja entre dois anos exige confirmação e preserva a safra no cálculo dos metais", async ({ page, request }) => {
  const f = await preparar(request, page, { safra: true });
  async function abrirMetais() {
    await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
    await selecionarGrupoAmbiental(page, "Metais");
    await selecionarParametroAmbiental(page, "anoReferencia");
  }
  await abrirMetais();
  const ano = page.getByLabel("Ano de referência dos metais", { exact: true });
  const confirmar = page.getByRole("checkbox", { name: "Confirmo que os totais informados representam o ano de referência", exact: true });
  await expect(ano).toHaveValue("2023");
  await expect(confirmar).toBeDisabled();
  await page.getByRole("button", { name: "Usar safra 2023/2024", exact: true }).click();
  await expect(ano).toHaveValue("2023/2024");
  await expect(confirmar).not.toBeChecked();
  await confirmar.check();
  await ano.fill("20232025");
  await expect(ano).toHaveAttribute("aria-invalid", "true");
  await expect(confirmar).toBeDisabled();
  await ano.fill("20232024");
  await expect(ano).toHaveValue("2023/2024");
  await expect(confirmar).not.toBeChecked();
  await expect.poll(async () => (await f.ler()).documento.metais).toMatchObject({ anoReferencia: "2023/2024", baseAnualConfirmada: false });
  await confirmar.check();
  await expect.poll(async () => (await f.ler()).documento.metais).toMatchObject({ anoReferencia: "2023/2024", baseAnualConfirmada: true });
  await page.reload();
  await abrir(page);
  await abrirMetais();
  await expect(ano).toHaveValue("2023/2024");
  await expect(confirmar).toBeChecked();
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const snapshot = snapshotDoUltimoLote(await f.resultados(), "METAIS_PESADOS");
  expect(snapshot.adaptacao).toMatchObject({ anoReferencia: "2023/2024", baseTemporal: "ANUAL" });
  const resultado = page.getByRole("article", { name: "Metais pesados · Ciclo 1 · Atual", exact: true });
  await resultado.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(resultado.getByRole("region", { name: "Análises dos metais e período anual" })).toContainText("Ano agrícola 2023/2024");
});

test("pendência revela teor, ajuda não altera dados e seis metais sem citações sobrevivem à recarga", async ({ page, request }, info) => {
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  const f = await preparar(request, page, { incompleta: true });
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const m = page.getByRole("article", { name: "Metais pesados", exact: true });
  await m.getByRole("button", { name: "Preencher Teor de Hg da colheita", exact: true }).click();
  const campo = page.getByLabel("Teor de Hg (mg/kg MS)", { exact: true }); await expect(campo).toBeFocused(); await expect(campo).toHaveAttribute("aria-invalid", "true");
  const antes = await f.ler(), historico = await f.resultados();
  const ajuda = page.getByRole("button", { name: "Ajuda sobre teor de Hg na colheita", exact: true });
  await ajuda.focus(); await ajuda.press("Enter");
  await expect(page.getByRole("region", { name: "Ajuda: teor de Hg na colheita", exact: true })).toBeVisible();
  await expect(campo).toBeVisible(); await expect(page.getByText("Teor de Hg (mg/kg MS): Informe o teor de Hg; ausência não equivale a zero.", { exact: true })).toBeVisible();
  await page.keyboard.press("Escape"); await expect(ajuda).toBeFocused();
  if (info.project.name === "celular") await ajuda.tap(); else await ajuda.click();
  await page.getByRole("button", { name: "Fechar ajuda", exact: true }).click(); await expect(ajuda).toBeFocused();
  expect((await f.ler()).documento).toEqual(antes.documento); expect((await f.ler()).versao).toBe(antes.versao); expect(await f.resultados()).toEqual(historico);
  await expect(page.locator('.mt-cycle-metais input[data-requisito-campo*="fonte"]')).toHaveCount(0);
  await campo.fill("0,006"); await expect.poll(async () => (await f.ler()).documento.metais.teoresColheita.valores.hg).toBe("0.006");
  await page.reload(); await abrir(page); await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click(); await selecionarGrupoAmbiental(page, "Metais"); await selecionarParametroAmbiental(page, "teoresColheita.valores.hg");
  await expect(campo).toHaveValue("6,00 × 10^-3"); expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Metais pesados do Ciclo", exact: true }).screenshot({ path: info.outputPath("metais-formulario.png") });
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click(); await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const snapshot = snapshotDoUltimoLote(await f.resultados(), "METAIS_PESADOS");
  expect(snapshot.adaptacao).toMatchObject({ anoReferencia: "2026", baseTemporal: "ANUAL" });
  for (const grupo of ["entradaMineralMgHaAno", "entradaManureMgHaAno", "retiradaColheitaMgHaAno", "soloAgricolaKgTalhaoAno", "erosaoAguaSuperficialKgTalhaoAno"])
    for (const metal of ["cd", "cu", "pb", "cr", "hg", "as"]) expect(snapshot.resultado[grupo]).toMatchObject({ [metal]: Number(ficha.esperado[grupo][metal]) });
  const resultado = page.getByRole("article", { name: /^Metais pesados · Ciclo 1 · Atual$/ }); await expect(resultado.getByRole("region", { name: "Contribuições por substância e compartimento", exact: true }).locator("dt")).toHaveCount(12);
  await resultado.getByText("Origem e aplicações do resultado", { exact: true }).click(); await expect(resultado).not.toContainText("Fonte pendente");
  await resultado.screenshot({ path: info.outputPath("metais-resultado.png") }); expect(erros).toEqual([]);
});

test("volume e base seca mantêm dados necessários e guardam medidas fora da base", async ({ page, request }, info) => {
  const f = await preparar(request, page);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true }); await entrada.locator("summary").first().click();
  await entrada.getByLabel("Unidade de quantidade", { exact: true }).selectOption("L/ha");
  await page.getByRole("button", { name: "Manter 300 L/ha", exact: true }).click();
  await abrirDetalheInsumo(entrada, "Teores de metais");
  const analise = entrada.getByRole("region", { name: "Teores de metais da entrada", exact: true });
  const densidade = analise.getByLabel("Densidade usada pelos metais (kg/m³)", { exact: true }); await expect(densidade).toBeVisible(); await expect(densidade).toHaveAttribute("aria-invalid", "true"); await densidade.fill("1000");
  await analise.getByRole("combobox", { name: "Unidade dos teores", exact: true }).selectOption("mg/kg MS");
  await page.getByRole("button", { name: "Manter teores em mg/kg MS", exact: true }).click();
  await analise.getByRole("combobox", { name: "Unidade da fração", exact: true }).selectOption("%"); await analise.getByLabel("Fração de matéria seca da entrada", { exact: true }).fill("50");
  const ajuda = analise.getByRole("button", { name: /Ajuda sobre matéria seca de Nitrato CONTASOL.*Entrada 1.*Ciclo consolidado/ }); await ajuda.click(); await expect(analise.getByRole("region", { name: /Ajuda: matéria seca/ })).toContainText("A fração da cultura não substitui esta análise"); await ajuda.press("Escape");
  await expect(analise.locator('input[data-requisito-campo*="fonte"]')).toHaveCount(0);
  await analise.getByRole("combobox", { name: "Unidade dos teores", exact: true }).selectOption("mg/L");
  await page.getByRole("button", { name: "Manter teores em mg/L", exact: true }).click();
  await expect(densidade).toHaveCount(0); await expect(analise.getByLabel("Fração de matéria seca da entrada", { exact: true })).toHaveCount(0);
  await expect.poll(async () => (await f.ler()).documento.etapas[0].entradas[0].metais.teores.unidade).toBe("mg/L");
  await page.reload(); await abrir(page); await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click(); await entrada.locator("summary").first().click();
  await abrirDetalheInsumo(entrada, "Teores de metais");
  await analise.getByRole("combobox", { name: "Unidade dos teores", exact: true }).selectOption("mg/kg MS");
  await page.getByRole("button", { name: "Manter teores em mg/kg MS", exact: true }).click();
  await expect(densidade).toHaveValue("1000,00"); await expect(analise.getByLabel("Fração de matéria seca da entrada", { exact: true })).toHaveValue("50,00");
  await conferirAjudasAlinhadas(page);
  const seca = analise.getByRole("button", { name: /Ajuda sobre matéria seca/ });
  expect(await seca.evaluate(botao => botao.closest(".mt-decimal")?.querySelector("label")?.textContent)).toBe("Fração de matéria seca da entrada");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy(); await analise.screenshot({ path: info.outputPath("metais-volume-ms.png") });
  await expect.poll(async () => (await f.ler()).documento.etapas[0].entradas[0].metais.teores.unidade).toBe("mg/kg MS");
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click(); await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const snapshot = snapshotDoUltimoLote(await f.resultados(), "METAIS_PESADOS"); expect(snapshot.resultado.entradaMineralMgHaAno).toMatchObject({ cd: 27.6 });
});
