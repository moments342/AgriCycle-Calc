import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function preparar(request: APIRequestContext, page: Page, comTalhoes = false, clima = true) {
  const email = `requisitos-${randomUUID()}@agricycle.local`;
  const admin = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } })).json();
  const criado = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${admin.token}` },
    data: { nome: "Assistente de requisitos", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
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
  const inv = await post(`/fazendas/${fazenda.id}/inventarios`, { nome: `Safra requisitos ${randomUUID().slice(0, 8)}`, dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: comTalhoes ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: fazenda.talhoes.map((t: { id: string }) => t.id), condicaoClimatica: clima ? "WARM" : null, solo: { ph: "7.1", fonte: "Laudo do cenário de teste" }, versaoEsperada: 1 });
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, `${inv.nome}`);
  await expect(page.getByRole("heading", { name: inv.nome, exact: true })).toBeVisible();
  return { headers, inv, fazenda, email, post };
}

for (const modo of ["sem Talhões", "com Talhões", "distribuída"] as const) test(`fósforo e metais: correção guiada ${modo} preserva contexto e fontes`, async ({ page, request }, info) => {
  const erros: string[] = []; page.on("pageerror", erro => erros.push(erro.message));
  const fixture = await preparar(request, page, modo !== "sem Talhões");
  const { inv, fazenda, headers } = fixture;
  const ciclo = await fixture.post(`/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1 });
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const teores = (unidade: string, valor: string) => ({ unidade, fonte: "Análise sintética, não é catálogo", valores: { cd: valor, cu: valor, pb: valor, cr: valor, hg: valor, as: valor } });
  const item = () => ({ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("1000", "kg/ha"), mineral: { grupo: "UREA" }, metais: { teores: { ...teores("mg/kg produto", "1"), fonte: "", valores: { ...teores("mg/kg produto", "1").valores, hg: "" } } } });
  const dados = (fonte: string) => ({ soloErodidoMedidoKgHaAno: medida(fonte ? "1000" : "", "kg solo/ha/ano"), origens: { soloErodidoMedidoKgHaAno: fonte } });
  const ids: string[] = fazenda.talhoes.map((t: { id: string }) => t.id);
  const distribuida = modo === "distribuída";
  const colheita = teores("mg/kg MS", "0.1"); colheita.valores.as = "";
  const doc = { ...ciclo.documento, nome: "Metais da safra", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("2", "ha"), producao: medida(distribuida ? "" : "6", "t"), talhaoIds: ids,
    areasTalhoes: ids.map(talhaoId => ({ talhaoId, area: medida("1", "ha") })),
    ...(distribuida ? { producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map(talhaoId => ({ talhaoId, declaracao: "INFORMADO", quantidade: medida("3", "t") })) } } : {}),
    contextoAmbiental: { baseProducao: "MASSA_FRESCA", fracaoMateriaSecaManual: medida("50", "%"), origens: { baseProducao: "Pesagem anual sintética", fracaoMateriaSecaManual: "Laudo sintético MS" }, personalizacaoProducao: { ativo: true, campos: ["fracaoMateriaSecaManual"], camposConvertidos: ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"] } },
    metais: { anoReferencia: "2026", baseAnualConfirmada: true, fontePeriodo: "Totais anuais sintéticos", teoresColheita: colheita },
    erosao: distribuida ? { modo: "DISTRIBUIDA", consolidada: null, recortes: ids.map((talhaoId, i) => ({ talhaoId, dados: dados(i ? "Medição do Sul" : "") })) } : { modo: "CONSOLIDADA", consolidada: dados(""), recortes: [] },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: distribuida ? "DISTRIBUIDA" : "CONSOLIDADA", talhaoIds: distribuida ? ids : [] }, entradas: distribuida ? [] : [item()], ...(distribuida ? { recortes: ids.map(talhaoId => ({ talhaoId, declaracao: "INFORMADO", entradas: [item()] })) } : {}) }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento: doc, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: "Atualizar documento Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar atualização do documento", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  const p = consulta.getByRole("article", { name: "Fósforo na água", exact: true });
  const m = consulta.getByRole("article", { name: "Metais pesados", exact: true });
  await expect(p.getByText("Requisitos pendentes para este cálculo", { exact: true })).toBeVisible();
  const preencher = p.getByRole("button", { name: "Preencher Solo erodido medido", exact: true });
  await preencher.focus(); await preencher.press("Enter");
  const fonte = page.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true });
  await expect(fonte).toBeFocused();
  if (distribuida) await expect(page.getByRole("region", { name: "Erosão em Norte", exact: true })).toBeVisible();
  await fonte.fill("1000");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(p.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await m.getByRole("button", { name: "Preencher Teor de As da colheita", exact: true }).click();
  await expect(page.getByLabel("Teor de As (mg/kg MS)", { exact: true })).toBeFocused();
  await page.getByLabel("Teor de As (mg/kg MS)", { exact: true }).fill("0,1");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  for (let i = 0; i < (distribuida ? 2 : 1); i++) {
    await m.getByRole("button", { name: "Preencher Teor de Hg da aplicação", exact: true }).first().click();
    const teor = page.locator('input[data-requisito-campo="metais.teores.valores.hg"]:focus');
    await expect(teor).toBeFocused(); await expect(teor).toHaveAttribute("aria-invalid", "true");
    if (distribuida) {
      const recorte = page.getByRole("region", { name: `Recorte ${i ? "Sul" : "Norte"}`, exact: true });
      await expect(recorte.locator('input[data-requisito-campo="metais.teores.valores.hg"]')).toBeFocused();
      await expect(recorte.getByRole("button", { name: new RegExp(`Ajuda sobre teor de Hg.*Talhão ${i ? "Sul" : "Norte"}`) })).toBeVisible();
    }
    await teor.fill("1"); await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  }
  await expect(m.getByRole("button", { name: /Preencher Fonte/ })).toHaveCount(0);
  await expect(m.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await expect(m.getByText("Resultado: ainda não calculado.", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await consulta.screenshot({ path: info.outputPath("requisitos-fosforo-metais.png") });
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(m.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByText("0,409200 kg P/ano", { exact: false }).first()).toBeVisible();
  expect(erros).toEqual([]);
});
