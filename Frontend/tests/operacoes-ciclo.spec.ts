import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const response = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(response.ok(), await response.text()).toBeTruthy();
  return response.json();
}
async function preparar(request: APIRequestContext) {
  const email = `operacoes-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente de operações", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const inicial = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, inicial.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Operações agrícolas", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda das operações", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra das operações", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de teste" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}
async function iniciar(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra das operações", exact: true }).click();
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho com operações");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByLabel("Situação da etapa", { exact: true }).selectOption("NAO_OCORREU");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Operações e combustíveis", exact: true }).click();
}
async function concluir(page: Page) {
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

test("resumo persiste, retoma e calcula diesel e biodiesel uma vez", async ({ page, request }, testInfo) => {
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await page.getByLabel("Consumo resumido (L/ha)", { exact: true }).fill("100");
  await page.getByLabel("Fração de biodiesel (0 a 1)", { exact: true }).fill("0,1");
  await page.getByLabel("Fonte do consumo", { exact: true }).fill("Controle de abastecimento de teste");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveValue("100");
  await expect(page.getByLabel("Fração de biodiesel (0 a 1)", { exact: true })).toHaveValue("0,1");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("operacoes-resumo.png"), fullPage: true });
  await concluir(page);
  const resultado = page.getByRole("article", { name: "Operações agrícolas · Ciclo 1 · Atual", exact: true });
  await expect(resultado).toContainText("76,500000 kg/ha");
  await expect(resultado).toContainText("8,800000 kg/ha");
  await expect(resultado).toContainText("238,680000 kg/ha");
  await expect(resultado).toContainText("Controle de abastecimento de teste");
  const bx = resultado.getByRole("region", { name: "Projeção de Diesel BX", exact: true });
  await expect(bx).toContainText("85,300000 kg/ha");
  await expect(bx).toContainText("170,600000 kg no Ciclo");
  await bx.getByText("Conferência de unidades da referência", { exact: true }).click();
  await expect(bx).toContainText("100,000000 L/ha");
  await bx.screenshot({ path: testInfo.outputPath("diesel-bx.png") });
  await expect(page.getByRole("region", { name: "Bloqueios da publicação" })).not.toContainText("Diesel (BX)");
  const previa = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/previa`, { headers: { Authorization: `Bearer ${token}` } });
  expect(previa.ok()).toBeTruthy();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await resultado.screenshot({ path: testInfo.outputPath("operacoes-resultado.png") });
  expect(erros).toEqual([]);
});

test("detalhe mantém identidade na edição e separa massa Tier 2 de consumo horário Tier 3", async ({ page, request }, testInfo) => {
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("DETALHADO");
  await page.getByRole("button", { name: "Confirmar troca de modo", exact: true }).click();
  await page.getByLabel("Alocação das operações", { exact: true }).selectOption("MANUAL");
  await page.getByRole("button", { name: "Adicionar operação", exact: true }).click();
  const primeira = page.getByRole("region", { name: "Operação 1", exact: true });
  await primeira.getByLabel("Nome da operação", { exact: true }).fill("Plantio");
  await primeira.getByLabel("Unidade do consumo", { exact: true }).selectOption("kg/ha");
  await primeira.getByLabel("Consumo de combustível", { exact: true }).fill("90");
  await primeira.getByLabel("Fração de biodiesel (0 a 1)", { exact: true }).fill("0,1");
  await primeira.getByLabel("Fator de alocação", { exact: true }).fill("0,5");
  await primeira.getByLabel("Fonte do consumo", { exact: true }).fill("Pesagem de combustível de teste");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  const listar = async () => {
    const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
    expect(resposta.ok()).toBeTruthy(); return resposta.json();
  };
  const idOriginal = (await listar()).ciclos[0].documento.operacoes.operacoes[0].id;
  await primeira.getByLabel("Consumo de combustível", { exact: true }).fill("100");
  await page.getByRole("button", { name: "Adicionar operação", exact: true }).click();
  const segunda = page.getByRole("region", { name: "Operação 2", exact: true });
  await segunda.getByLabel("Nome da operação", { exact: true }).fill("Colheita");
  await segunda.getByLabel("Modelagem da operação", { exact: true }).selectOption("TIER_3");
  await segunda.getByLabel("Unidade do consumo", { exact: true }).selectOption("L/h");
  await segunda.getByLabel("Consumo de combustível", { exact: true }).fill("20");
  await segunda.getByLabel("Unidade do rendimento", { exact: true }).selectOption("t/h");
  await segunda.getByLabel("Rendimento operacional", { exact: true }).fill("2");
  await segunda.getByLabel("Fração de biodiesel (0 a 1)", { exact: true }).fill("0");
  await segunda.getByLabel("Fator de alocação", { exact: true }).fill("1");
  await segunda.getByLabel("Equipamento", { exact: true }).fill("Colheitadeira de teste");
  await segunda.getByLabel("Fonte do consumo", { exact: true }).fill("Horímetro de teste");
  await page.getByRole("button", { name: "Adicionar operação", exact: true }).click();
  const terceira = page.getByRole("region", { name: "Operação 3", exact: true });
  await terceira.getByLabel("Nome da operação", { exact: true }).fill("Pulverização");
  await terceira.getByLabel("Unidade do consumo", { exact: true }).selectOption("L/h");
  await terceira.getByLabel("Consumo de combustível", { exact: true }).fill("20");
  await terceira.getByLabel("Rendimento operacional", { exact: true }).fill("2");
  await terceira.getByLabel("Fração de biodiesel (0 a 1)", { exact: true }).fill("0");
  await terceira.getByLabel("Fator de alocação", { exact: true }).fill("1");
  await terceira.getByLabel("Fonte do consumo", { exact: true }).fill("Registro de área por hora de teste");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(primeira.getByLabel("Consumo de combustível", { exact: true })).toHaveValue("100");
  await expect(segunda.getByLabel("Unidade do rendimento", { exact: true })).toHaveValue("t/h");
  const salvo = (await listar()).ciclos[0].documento.operacoes;
  expect(salvo.operacoes[0].id).toBe(idOriginal);
  expect(salvo.resumo).toBeFalsy();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Registro de operações e combustíveis", exact: true }).screenshot({ path: testInfo.outputPath("operacoes-detalhadas.png") });
  await concluir(page);
  const resultado = page.getByRole("article", { name: "Operações agrícolas · Ciclo 1 · Atual", exact: true });
  await expect(resultado.getByRole("region", { name: "Consumo alocado 1", exact: true })).toContainText("45,000000 kg/ha");
  await expect(resultado.getByRole("region", { name: "Consumo alocado 1", exact: true })).toContainText("5,000000 kg/ha");
  await expect(resultado.getByRole("region", { name: "Consumo alocado 2", exact: true })).toContainText("25,500000 kg/ha");
  await expect(resultado.getByRole("region", { name: "Consumo alocado 3", exact: true })).toContainText("8,500000 kg/ha");
  await expect(resultado).toContainText("Tier 2"); await expect(resultado).toContainText("Tier 3");
  await expect(resultado).toContainText("79,560000 kg/ha");
  await expect(resultado.getByRole("region", { name: "Projeção de Diesel BX", exact: true })).toContainText("58,500000 kg/ha");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await resultado.screenshot({ path: testInfo.outputPath("operacoes-tiers.png") });
});

test("alocação avançada retoma Donate Neutral Receive e aplica período uma única vez", async ({ page, request }, testInfo) => {
  const { email } = await preparar(request);
  await iniciar(page, email);
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("DETALHADO");
  await page.getByRole("button", { name: "Confirmar troca de modo", exact: true }).click();
  await page.getByLabel("Alocação das operações", { exact: true }).selectOption("AVANCADA");
  await page.getByLabel("Anos do sistema", { exact: true }).fill("1");
  for (const [index, nome, tratamento] of [[1, "Cobertura", "DONATE_LOADS"], [2, "Pastagem", "NEUTRAL"], [3, "Milho", "RECEIVE_LOADS"]] as const) {
    if (index > 1) await page.getByRole("button", { name: "Adicionar cultura à alocação", exact: true }).click();
    const cultura = page.getByRole("region", { name: `Cultura da alocação ${index}`, exact: true });
    await cultura.getByLabel("Nome da cultura na alocação", { exact: true }).fill(nome);
    await cultura.getByLabel("Fração da área (0 a 1)", { exact: true }).fill("1");
    await cultura.getByLabel("Dias informados", { exact: true }).fill("100");
    await cultura.getByLabel("Tratamento da carga", { exact: true }).selectOption(tratamento);
  }
  await page.getByRole("button", { name: "Adicionar operação", exact: true }).click();
  const operacao = page.getByRole("region", { name: "Operação 1", exact: true });
  await operacao.getByLabel("Nome da operação", { exact: true }).fill("Plantio compartilhado");
  await operacao.getByLabel("Consumo de combustível", { exact: true }).fill("100");
  await operacao.getByLabel("Fração de biodiesel (0 a 1)", { exact: true }).fill("0");
  await operacao.getByLabel("Cultura que recebe esta operação", { exact: true }).selectOption("Milho");
  await operacao.getByLabel("Período da operação (anos)", { exact: true }).fill("2");
  await operacao.getByLabel("Fonte do consumo", { exact: true }).fill("Operação compartilhada de teste");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(operacao.getByLabel("Cultura que recebe esta operação", { exact: true })).toHaveValue("Milho");
  await expect(page.getByRole("region", { name: "Cultura da alocação 1", exact: true }).getByLabel("Tratamento da carga", { exact: true })).toHaveValue("DONATE_LOADS");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Alocação entre culturas", exact: true }).screenshot({ path: testInfo.outputPath("alocacao-avancada.png") });
  await concluir(page);
  const resultado = page.getByRole("article", { name: "Operações agrícolas · Ciclo 1 · Atual", exact: true });
  await expect(resultado).toContainText("30,856164 kg/ha");
  await expect(resultado).toContainText("0,363014");
  await expect(resultado.getByRole("region", { name: "Fatores calculados de alocação", exact: true })).toContainText("0,726027");
  await expect(resultado).toContainText("Doar carga (Donate)");
  await expect(resultado).toContainText("Manter carga (Neutral)");
  await expect(resultado).toContainText("Receber carga (Receive)");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await resultado.getByRole("region", { name: "Origem das operações", exact: true }).screenshot({ path: testInfo.outputPath("alocacao-resultado.png") });
});

test("troca de modo exige confirmação e não conserva duas fontes ativas", async ({ page, request }) => {
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await page.getByLabel("Consumo resumido (L/ha)", { exact: true }).fill("100");
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("DETALHADO");
  await page.getByRole("button", { name: "Manter modo atual", exact: true }).click();
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveValue("100");
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("DETALHADO");
  await page.getByRole("button", { name: "Confirmar troca de modo", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar operação", exact: true }).click();
  await page.getByLabel("Nome da operação", { exact: true }).fill("Preparo");
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("RESUMIDO");
  await page.getByRole("button", { name: "Confirmar troca de modo", exact: true }).click();
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveValue("");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
  expect(resposta.ok()).toBeTruthy();
  const bloco = (await resposta.json()).ciclos[0].documento.operacoes;
  expect(bloco.modo).toBe("RESUMIDO"); expect(bloco.operacoes).toEqual([]);
  expect(bloco.resumo.consumo.valor).toBe(""); expect(bloco.alocacao).toBeFalsy();
  await page.getByRole("button", { name: "Remover registro de operações", exact: true }).click();
  await page.getByRole("button", { name: "Manter registro", exact: true }).click();
  await expect(page.getByRole("button", { name: "Remover registro de operações", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Remover registro de operações", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção do registro", exact: true }).click();
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  const removido = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers: { Authorization: `Bearer ${token}` } });
  expect(removido.ok()).toBeTruthy();
  expect((await removido.json()).ciclos[0].documento.operacoes).toBeFalsy();
});

test("retoma rascunhos da API preservando a escala e aceitando campos incompletos", async ({ page, request }) => {
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const headers = { Authorization: `Bearer ${token}` };
  const lista = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers });
  expect(lista.ok()).toBeTruthy();
  const ciclo = (await lista.json()).ciclos[0];
  const salvar = async (operacoes: unknown, versao: number) => {
    const resposta = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: {
      documento: { ...ciclo.documento, schemaVersao: 11, operacoes }, sessaoEdicao: randomUUID(), versaoEsperada: versao, chaveIdempotente: randomUUID(),
    } });
    expect(resposta.ok(), await resposta.text()).toBeTruthy(); return resposta.json();
  };
  await salvar({ modo: "RESUMIDO", modoAlocacao: "SIMPLES", resumo: {
    id: randomUUID(), consumo: { valor: "12.34", unidade: "L/ha", escala: 2 },
  } }, ciclo.versao);
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveValue("12,34");
  await page.getByLabel("Consumo resumido (L/ha)", { exact: true }).fill("12,345");
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveAttribute("aria-invalid", "true");
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveAccessibleDescription(/2 casas decimais/);
  await page.getByLabel("Consumo resumido (L/ha)", { exact: true }).fill("12,35");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const alterados = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers });
  expect(alterados.ok()).toBeTruthy();
  const alterado = (await alterados.json()).ciclos[0];
  expect(alterado.documento.operacoes.resumo.consumo).toEqual({ valor: "12.35", unidade: "L/ha", escala: 2 });
  await salvar({ modo: "DETALHADO", modoAlocacao: "AVANCADA", operacoes: [{ id: randomUUID(),
    consumo: { valor: "20", unidade: "L/h", escala: 2 }, rendimento: { valor: "2.00", unidade: "ha/h", escala: 2 },
  }], alocacao: { culturas: [{ id: randomUUID() }] } }, alterado.versao);
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Nome da operação", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Nome da cultura na alocação", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Cultura que recebe esta operação", { exact: true })).toBeVisible();
  await page.getByLabel("Unidade do rendimento", { exact: true }).selectOption("t/h");
  await page.getByLabel("Rendimento operacional", { exact: true }).fill("2,50");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  const final = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers });
  expect(final.ok()).toBeTruthy();
  expect((await final.json()).ciclos[0].documento.operacoes.operacoes[0].rendimento).toEqual({ valor: "2.50", unidade: "t/h", escala: 2 });
  expect(erros).toEqual([]);
});
