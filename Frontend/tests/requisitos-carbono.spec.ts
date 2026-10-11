
import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok()).toBeTruthy();
  return resposta.json();
}

async function preparar(request: APIRequestContext, territorial = false) {
  const email = `req-carbono-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente do Carbono orientado", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Carbono orientado agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda do Carbono orientado", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: territorial ? [{ nome: "Norte", area: "10" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  return { email, token, fazenda, territorial };
}

async function criarInventario(request: APIRequestContext, token: string, fazenda: { id: string; talhoes: { id: string }[] }, territorial = false) {
  return post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Safra do Carbono orientado", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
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


for (const modo of ["sem Talhões", "com Talhões", "distribuído"] as const) test(`carbono: fontes, correção e retomada em ${modo}`, async ({ page, request }, info) => {
  test.setTimeout(120_000);
  const territorial = modo !== "sem Talhões", distribuido = modo === "distribuído";
  const { token, fazenda } = await preparar(request, territorial);
  const inv = await criarInventario(request, token, fazenda, territorial);
  const headers = { Authorization: `Bearer ${token}` };
  const ciclo = await post(request, `/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const ids = fazenda.talhoes.map((t: { id: string }) => t.id);
  const entrada = { id: randomUUID(), tipo: "FERTILIZANTE_MINERAL", produto: "Urea", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" }, co2Fossil: { tipo: "UREIA", fonte: "" } };
  const documento = { ...ciclo.documento, nome: "Carbono orientado", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("2", "ha"), producao: medida(distribuido ? "" : "6", "t"),
    talhaoIds: ids, ...(territorial ? { areasTalhoes: ids.map((id: string) => ({ talhaoId: id, area: medida("2", "ha") })) } : {}),
    ...(distribuido ? { producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map((id: string) => ({ talhaoId: id, declaracao: "INFORMADO", quantidade: medida("6", "t") })) } } : {}),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: distribuido ? "DISTRIBUIDA" : "CONSOLIDADA", talhaoIds: distribuido ? ids : [] },
      entradas: distribuido ? [] : [entrada], recortes: distribuido ? ids.map((id: string) => ({ talhaoId: id, declaracao: "INFORMADO", entradas: [entrada] })) : [] }],
    contextoAmbiental: { baseProducao: "MASSA_FRESCA", origens: {}, fracaoMateriaSecaManual: medida("0", "fracao") },
    contextoCarbono: { fracaoCarbonoMateriaSeca: medida("0", "fracao"), lucBrluc: { taxa: medida("1.25", "tCO2/ha/ano") } },
  };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir inventário Safra do Carbono orientado", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  const captura = consulta.getByRole("article", { name: "Captura de carbono", exact: true });
  const fossil = consulta.getByRole("article", { name: "CO₂ fóssil", exact: true });
  const luc = consulta.getByRole("article", { name: "Mudança de uso da terra", exact: true });
  for (const artigo of [captura, fossil, luc]) await expect(artigo.getByText("Requisitos pendentes para este cálculo", { exact: true })).toBeVisible();
  const fonteBase = captura.getByRole("button", { name: "Preencher Fonte da base de produção", exact: true });
  await fonteBase.focus(); await fonteBase.press("Enter");
  await expect(page.getByLabel("Fonte da base de produção", { exact: true })).toBeFocused();
  await page.getByLabel("Fonte da base de produção", { exact: true }).fill("Pesagem fresca da colheita");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(captura.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await fossil.getByRole("button", { name: "Preencher Fonte da classificação de CO₂ fóssil", exact: true }).click();
  await expect(page.getByLabel("Fonte da classificação de CO₂ fóssil", { exact: true })).toBeFocused();
  await page.getByLabel("Fonte da classificação de CO₂ fóssil", { exact: true }).fill("Ficha técnica da ureia");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(fossil.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await luc.getByRole("button", { name: "Preencher Fonte da taxa anual de LUC", exact: true }).click();
  await expect(page.getByLabel("Fonte da taxa anual de LUC", { exact: true })).toBeFocused();
  await page.getByLabel("Fonte da taxa anual de LUC", { exact: true }).fill("Cenário BRLUC de regressão");
  await page.getByLabel("Período de referência BRLUC", { exact: true }).fill("2000–2020");
  await page.getByLabel("Produto agrícola da referência LUC", { exact: true }).fill("Milho");
  await page.getByLabel("Geografia da referência BRLUC", { exact: true }).fill("Mato Grosso");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(luc.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await captura.getByText(/Dados disponíveis e condições/).click();
  await expect(captura.locator('[data-requisito-id^="CARBON_UPTAKE:MATERIA_SECA_EFETIVA:"]')).toContainText("0.87");
  await expect(captura.locator('[data-requisito-id^="CARBON_UPTAKE:CARBONO_EFETIVO:"]')).toContainText("0.475");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await consulta.screenshot({ path: info.outputPath(`carbono-${modo}.png`) });
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual([]);
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  for (const artigo of [captura, fossil, luc]) await expect(artigo.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo 1 concluído", exact: true })).toBeVisible();
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  const snapshots = lotes[0].snapshots as { motor: string; resultado: Record<string, number> }[];
  expect(snapshots.find(s => s.motor === "CARBON_UPTAKE")?.resultado.co2CapturadoKgTalhao).toBe(9091.5);
  expect(snapshots.find(s => s.motor === "CO2_FOSSIL")?.resultado.co2FossilKg).toBe(146.666667);
  expect(snapshots.find(s => s.motor === "LUC_BRLUC")?.resultado.co2LucKgTalhaoAno).toBe(2500);
});
