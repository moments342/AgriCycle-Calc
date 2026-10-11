import { selecionarParametroAmbiental } from "./percurso";
import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok()).toBeTruthy();
  return resposta.json();
}

async function preparar(request: APIRequestContext, territorial = false) {
  const email = `nitrogenio-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente do Nitrogênio", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Nitrogênio agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda do Nitrogênio", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: territorial ? [{ nome: "Norte", area: "10" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  return { email, token, fazenda, territorial };
}

async function criarInventario(request: APIRequestContext, token: string, fazenda: { id: string; talhoes: { id: string }[] }, territorial = false) {
  return post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Safra do Nitrogênio", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: territorial ? fazenda.talhoes.map(t => t.id) : [],
    condicaoClimatica: "WARM", solo: {
      ph: "6.5", fonte: "Laudo de solo 2026",
      teorArgilaPercentual: { valor: "30", unidade: "%", fonte: "Análise granulométrica 2026" },
      carbonoOrganicoSolo: { valor: "30", unidade: "t C/ha", fonte: "Análise de carbono 2026" },
    }, precipitacao: { valor: "1000", unidade: "mm/ano", fonte: "Pluviômetro da Fazenda" },
    solosTalhoes: territorial ? fazenda.talhoes.map(t => ({ talhaoId: t.id, solo: { ph: "6.5", fonte: "Laudo do Talhão", teorArgilaPercentual: { valor: "30", unidade: "%", fonte: "Análise granulométrica do Talhão" }, carbonoOrganicoSolo: { valor: "30", unidade: "t C/ha", fonte: "Análise de carbono do Talhão" } } })) : [],
    versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
}


for (const modo of ["sem Talhões", "com Talhões", "distribuído"] as const) test(`nitrogênio: correção guiada e dependências em ${modo}`, async ({ page, request }, info) => {
  const territorial = modo !== "sem Talhões", distribuido = modo === "distribuído";
  const { token, fazenda } = await preparar(request, territorial);
  const inv = await criarInventario(request, token, fazenda, territorial);
  const headers = { Authorization: `Bearer ${token}` };
  const ciclo = await post(request, `/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const aplicacoes = [
    { id: randomUUID(), tipo: "FERTILIZANTE_MINERAL", produto: "Urea", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } },
    { id: randomUUID(), tipo: "VINHACA", produto: "Vinhaça", declaracao: "INFORMADO", quantidade: medida("120", "m3/ha"), vinhaca: { origemTeorN: "PADRAO_BR" } },
  ];
  const ids = fazenda.talhoes.map((t: { id: string }) => t.id);
  const doc = { ...ciclo.documento, nome: "Milho orientado", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("2", "ha"), producao: medida("6", "t"),
    talhaoIds: ids, ...(territorial ? { areasTalhoes: ids.map((id: string) => ({ talhaoId: id, area: medida("2", "ha") })) } : {}),
    ...(distribuido ? { producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map((id: string) => ({ talhaoId: id, declaracao: "INFORMADO", quantidade: medida("6", "t") })) } } : {}),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: distribuido ? "DISTRIBUIDA" : "CONSOLIDADA", talhaoIds: distribuido ? ids : [] },
      entradas: distribuido ? [] : aplicacoes, recortes: distribuido ? ids.map((id: string) => ({ talhaoId: id, declaracao: "INFORMADO", entradas: aplicacoes })) : [] }],
    contextoAmbiental: { baseProducao: "MASSA_FRESCA", profundidadeRaizM: medida("1", "m"), nitrogenioAbsorvidoCulturaKgNHa: medida("60", "kg N/ha"),
      nitrogenioPastejoCppKgN: medida("0", "kg N"), nitrogenioPastejoSoKgN: medida("0", "kg N"), fracaoResiduosRemovida: medida("0", "fracao"),
      areaQueimadaHa: medida("0.5", "ha"), tipoResiduoQueimado: "MAIZE_RESIDUES", fracaoAreaRenovadaAnualmente: medida("1", "fracao"),
      perdaCarbonoSoloTC: medida("0", "t C"), relacaoCnMateriaOrganicaSolo: medida("15", "C/N"), areaSoloOrganicoHa: medida("0", "ha"), tipoSoloOrganico: "SELECT",
      origens: Object.fromEntries(["baseProducao", "nitrogenioAbsorvidoCulturaKgNHa", "nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN", "fracaoResiduosRemovida", "areaQueimadaHa", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC", "relacaoCnMateriaOrganicaSolo", "areaSoloOrganicoHa"].map(c => [c, "Registro agrícola 2026"])) },
  };
  if (distribuido) { doc.contextoAmbiental.areaQueimadaHa = medida("0", "ha"); doc.producao = medida("", "t"); }
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento: doc, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir inventário Safra do Nitrogênio", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  const nitrato = consulta.getByRole("article", { name: "Lixiviação de nitrato", exact: true });
  const n2o = consulta.getByRole("article", { name: "N₂O no ar", exact: true });
  await expect(nitrato.getByText("Requisitos pendentes para este cálculo", { exact: true })).toBeVisible();
  await expect(consulta.getByRole("article", { name: "NO₂", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  const irrigacao = nitrato.locator('[data-requisito-id^="irrigacaoMmAno:"]').getByRole("button");
  await irrigacao.focus(); await irrigacao.press("Enter");
  await expect(page.getByLabel("Irrigação anual (mm/ano)", { exact: true })).toBeFocused();
  await page.getByLabel("Irrigação anual (mm/ano)", { exact: true }).fill("0");
  await page.getByLabel("Fonte da irrigação", { exact: true }).fill("Registro da irrigação 2026");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await nitrato.locator('[data-requisito-id^="FONTE_profundidadeRaizM:"]').getByRole("button").click();
  await expect(page.getByLabel("Fonte da profundidade efetiva de raiz", { exact: true })).toBeFocused();
  await page.getByLabel("Fonte da profundidade efetiva de raiz", { exact: true }).fill("Perfil de solo medido");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(nitrato.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await expect(n2o.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await expect(n2o.getByText("Os dados do fornecedor estão completos. Será executado automaticamente na conclusão.", { exact: true })).toHaveCount(2);
  await nitrato.getByText(/Dados disponíveis e condições/).click();
  await expect(nitrato.getByText(/MASSA_FRESCA|CATALOGO_CONGELADO:|REGIONAL_FATOR_CONGELADO:|PADRAO_MODELO:|MAIZE_RESIDUES/)).toHaveCount(0);
  await expect(nitrato.getByText("Massa fresca", { exact: true })).toBeVisible();
  await nitrato.locator('[data-requisito-id^="perdaCarbonoSoloTC:"]').getByRole("button").click();
  await expect(page.getByLabel("Perda de carbono do solo (t C)", { exact: true })).toBeFocused();
  await page.getByLabel("Perda de carbono do solo (t C)", { exact: true }).fill("1");
  await selecionarParametroAmbiental(page, "relacaoCnMateriaOrganicaSolo");
  await page.getByLabel("Relação C/N da matéria orgânica (C/N)", { exact: true }).fill("");
  await selecionarParametroAmbiental(page, "areaSoloOrganicoHa");
  await page.getByLabel("Área de solo orgânico (ha)", { exact: true }).fill("1");
  await selecionarParametroAmbiental(page, "tipoSoloOrganico");
  await page.getByLabel("Tipo de solo orgânico", { exact: true }).selectOption("");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(n2o.locator('[data-requisito-id^="TIPO_SOLO_ORGANICO:"]').getByRole("button")).toBeVisible();
  await nitrato.locator('[data-requisito-id^="relacaoCnMateriaOrganicaSolo:"]').getByRole("button").click();
  await expect(page.getByLabel("Relação C/N da matéria orgânica (C/N)", { exact: true })).toBeFocused();
  await page.getByLabel("Relação C/N da matéria orgânica (C/N)", { exact: true }).fill("15");
  await page.getByLabel("Fonte da relação C/N da matéria orgânica", { exact: true }).fill("Registro agrícola 2026");
  await selecionarParametroAmbiental(page, "perdaCarbonoSoloTC");
  await page.getByLabel("Perda de carbono do solo (t C)", { exact: true }).fill("0");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await n2o.locator('[data-requisito-id^="TIPO_SOLO_ORGANICO:"]').getByRole("button").click();
  await expect(page.getByLabel("Tipo de solo orgânico", { exact: true })).toBeFocused();
  await selecionarParametroAmbiental(page, "areaSoloOrganicoHa");
  await page.getByLabel("Área de solo orgânico (ha)", { exact: true }).fill("0");
  await selecionarParametroAmbiental(page, "tipoSoloOrganico");
  await page.getByLabel("Tipo de solo orgânico", { exact: true }).selectOption("SELECT");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(n2o.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await n2o.screenshot({ path: info.outputPath(`dependencias-${modo}.png`) });
  await n2o.getByRole("button", { name: "Conferir cálculo de origem Resultado de Lixiviação de nitrato", exact: true }).click();
  await expect(nitrato.getByRole("heading", { name: "Lixiviação de nitrato", exact: true })).toBeFocused();
  await nitrato.getByText(/Dados disponíveis e condições/).click();
  await nitrato.locator('[data-requisito-id^="precipitacaoMmAno:"]').getByRole("button").click();
  await expect(page.locator('[data-requisito-campo="precipitacao"]')).toBeFocused();
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  for (const campo of ["teorArgilaPercentual", "carbonoOrganicoSolo"]) {
    await nitrato.getByText(/Dados disponíveis e condições/).click();
    await nitrato.locator(`[data-requisito-id^="${campo}:"]`).getByRole("button").click();
    const referencia = distribuido ? page.locator(`[data-talhao-id="${ids[0]}"] [data-requisito-campo="${campo}"]`) : page.locator(`[data-requisito-campo="${campo}"]`).first();
    await expect(referencia).toBeFocused();
    await expect(referencia).toContainText(distribuido ? "do Talhão" : "2026");
    await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  }
  await expect(nitrato.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await nitrato.screenshot({ path: info.outputPath(`orientacao-${modo}.png`) });
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual([]);
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo 1 concluído", exact: true })).toBeVisible();
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  const snapshots = lotes[0].snapshots as { motor: string; resultado: Record<string, number> }[];
  expect(snapshots.find(s => s.motor === "NO2")?.resultado.emissaoNo2KgTalhao).toBe(5.487066);
  expect(snapshots.find(s => s.motor === "NITRATE_LEACHING")?.resultado.nitratoTotalTecnicoKgNo3TalhaoAno).toBe(distribuido ? 310.761722 : 304.103985);
  expect(snapshots.find(s => s.motor === "N2O_AR")?.resultado.n2oTotalKg).toBe(distribuido ? 5.492018 : 5.367597);
});

test("N total do esterco tem preenchimento próprio, fonte e referência legível", async ({ page, request }) => {
  const { token, fazenda } = await preparar(request);
  const inv = await criarInventario(request, token, fazenda);
  const headers = { Authorization: `Bearer ${token}` };
  const ciclo = await post(request, `/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, nome: "N total com fonte", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("2", "ha"), producao: medida("6", "t"),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] },
      entradas: [{ id: randomUUID(), tipo: "FERTILIZANTE_ORGANICO", produto: "Dejeto bovino", declaracao: "INFORMADO", quantidade: medida("1", "t/ha"), esterco: { grupoAnimal: "CATTLE", tipo: "CATTLE_SLURRY", fatorSazonalPercentual: "100" } }], recortes: [] }],
  };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir inventário Safra do Nitrogênio", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const nitrato = page.getByRole("article", { name: "Lixiviação de nitrato", exact: true });
  await nitrato.locator('[data-requisito-id^="N_TOTAL_ESTERCO:"]').getByRole("button").click();
  await expect(page.getByLabel("N total do esterco (%)", { exact: true })).toBeFocused();
  await page.getByLabel("N total do esterco (%)", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await nitrato.locator('[data-requisito-id^="FONTE_N_TOTAL:"]').getByRole("button").click();
  await expect(page.getByLabel("Fonte do N total", { exact: true })).toBeFocused();
  await page.getByLabel("Fonte do N total", { exact: true }).fill("Laudo do teor de N total");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await nitrato.getByText(/Dados disponíveis e condições/).click();
  await expect(nitrato.getByText("Dejeto líquido bovino", { exact: true })).toBeVisible();
  await expect(nitrato.getByText("CATTLE_SLURRY", { exact: true })).toHaveCount(0);
  const atual = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(atual.documento.etapas[0].entradas[0].esterco).toMatchObject({ tipo: "CATTLE_SLURRY", percentualN: "2", fonte: "Laudo do teor de N total" });
});
