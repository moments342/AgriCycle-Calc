import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return resposta.json();
}

async function preparar(request: APIRequestContext, territorial = false) {
  const email = `queima-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente da Queima", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Queima agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda da Queima", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: territorial ? [{ nome: "Norte", area: "5" }, { nome: "Sul", area: "5" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Safra da Queima", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: territorial ? fazenda.talhoes.map((t: { id: string }) => t.id) : [],
    condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de solo da regressão" },
    versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  return { email, token, inventario };
}

for (const modo of ["sem Talhões", "consolidado com Talhões", "distribuído"] as const) test(`queima orientada: correção e retomada ${modo}`, async ({ page, request }, info) => {
  const territorial = modo !== "sem Talhões", distribuido = modo === "distribuído";
  const { token, inventario } = await preparar(request, territorial);
  const headers = { Authorization: `Bearer ${token}` };
  const ciclo = await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const ids = inventario.revisao.contexto.talhoes.map((t: { id: string }) => t.id);
  const ocorrencia = { id: randomUUID(), declaracao: "INFORMADO", areaQueimadaHa: medida("0.5", "ha"), tipoResiduo: "MAIZE_RESIDUES", categoriaFatorEmissao: "AGRICULTURAL_RESIDUES" };
  const documento = { ...ciclo.documento, nome: "Milho com queima", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"), talhaoIds: ids,
    ...(territorial ? { areasTalhoes: ids.map((talhaoId: string) => ({ talhaoId, area: medida("1", "ha") })) } : {}),
    etapas: [{ id: randomUUID(), nome: "Adubação", tipo: "FERTILIZACAO_BASE", declaracao: "NAO_OCORREU", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [] }],
    queima: distribuido ? { modo: "DISTRIBUIDA", recortes: [{ id: randomUUID(), talhaoId: ids[1], declaracao: "NAO_OCORREU" }, { ...ocorrencia, talhaoId: ids[0] }] }
      : { modo: "CONSOLIDADA", consolidada: ocorrencia, recortes: [] },
  };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir inventário Safra da Queima", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const calculo = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true }).getByRole("article", { name: "Queima de biomassa", exact: true });
  const massa = calculo.locator(`[data-requisito-id="MASSA_SECA_QUEIMA:${ocorrencia.id}"]`).getByRole("button");
  await massa.focus(); await massa.press("Enter");
  const registro = page.locator(`[data-entrada-id="${ocorrencia.id}"]`);
  await expect(registro.getByLabel("Massa seca disponível (kg/ha)", { exact: true })).toBeFocused();
  await registro.getByLabel("Massa seca disponível (kg/ha)", { exact: true }).fill("1000");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await calculo.locator(`[data-requisito-id="FONTE_QUEIMA:${ocorrencia.id}"]`).getByRole("button").click();
  await expect(registro.getByLabel("Fonte dos dados da queima", { exact: true })).toBeFocused();
  await registro.getByLabel("Fonte dos dados da queima", { exact: true }).fill("Registro de campo da safra");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(calculo.getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await expect(calculo).toContainText("NOx da queima tem base em NO");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await calculo.screenshot({ path: info.outputPath(`orientacao-queima-${modo}.png`) });
  await calculo.getByText(/Dados disponíveis e condições/).click();
  await calculo.locator(`[data-requisito-id="MASSA_SECA_QUEIMA:${ocorrencia.id}"]`).getByRole("button").click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(registro.getByLabel("Massa seca disponível (kg/ha)", { exact: true })).toHaveValue("1000");
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const lotes = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  const resultado = lotes[0].snapshots.find((s: { motor: string }) => s.motor === "BIOMASSA_QUEIMADA").resultado;
  expect(resultado.massaQueimadaKg).toBe(400);
  expect(resultado.emissoes.noxKg).toBe(1);
  expect(resultado.emissoes.n2oKg).toBe(0.028);
});

