import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { abrirContextoInventario } from "./percurso";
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
  await page.getByRole("button", { name: `Abrir inventário ${inv.nome}`, exact: true }).click();
  await expect(page.getByRole("heading", { name: inv.nome, exact: true })).toBeVisible();
  return { headers, inv, fazenda, email, post };
}

async function rascunho(request: APIRequestContext, page: Page, comTalhoes = false, distribuida = false, clima = true) {
  const fixture = await preparar(request, page, comTalhoes, clima);
  const ciclo = await fixture.post(`/revisoes/${fixture.inv.revisao.id}/ciclos`, { versaoEsperada: 1 });
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const item = () => ({ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("", "kg/ha"), mineral: { grupo: "UREA" } });
  const doc = { ...ciclo.documento, nome: "Milho", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    talhaoIds: comTalhoes ? fixture.fazenda.talhoes.map((t: { id: string }) => t.id) : [],
    ...(comTalhoes ? { areasTalhoes: fixture.fazenda.talhoes.map((t: { id: string }) => ({ talhaoId: t.id, area: medida("1", "ha") })) } : {}),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: distribuida ? "DISTRIBUIDA" : "CONSOLIDADA", talhaoIds: distribuida ? fixture.fazenda.talhoes.map((t: { id: string }) => t.id) : [] },
      entradas: distribuida ? [] : [item()], ...(distribuida ? { recortes: fixture.fazenda.talhoes.map((t: { id: string }) => ({ talhaoId: t.id, declaracao: "INFORMADO", entradas: [item()] })) } : {}) }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: fixture.headers,
    data: { documento: doc, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await page.getByRole("button", { name: "Visão geral", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  return { ...fixture, ciclo: await salvo.json() };
}

for (const modo of ["sem Talhões", "com Talhões", "distribuída"] as const) test(`orientação ${modo} leva da pendência à aplicação, salva, retoma e conclui`, async ({ page, request }, info) => {
  const { ciclo, headers, inv } = await rascunho(request, page, modo !== "sem Talhões", modo === "distribuída");
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos pendentes para este cálculo", { exact: true })).toBeVisible();
  await consulta.screenshot({ path: info.outputPath("pendencias.png") });
  await consulta.getByRole("button", { name: "Preencher Preenchimento agrícola", exact: true }).first().click();
  await expect(page.getByLabel("Quantidade", { exact: true }).first()).toBeFocused();
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  const preencher = consulta.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Quantidade aplicada", exact: true }).first();
  await preencher.focus(); await preencher.press("Enter");
  await expect(page.getByLabel("Quantidade", { exact: true }).first()).toBeFocused();
  await page.getByLabel("Quantidade", { exact: true }).first().fill("100");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  if (modo === "distribuída") {
    await consulta.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Quantidade aplicada", exact: true }).click();
    await expect(page.getByLabel("Quantidade", { exact: true }).nth(1)).toBeFocused();
    await page.getByLabel("Quantidade", { exact: true }).nth(1).fill("100");
    await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  }
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Resultado: ainda não calculado.", { exact: true })).toBeVisible();
  await consulta.screenshot({ path: info.outputPath("suficientes.png") });
  await expect(consulta.locator("[data-calculo]")).toHaveCount(11);
  await expect(consulta.locator('[data-calculo="OPERACOES_AGRICOLAS"]')).toHaveCount(0);
  await expect(consulta.getByRole("region", { name: "Orientação das declarações de resíduos", exact: true })).toBeVisible();
  await expect(consulta.getByText("Os 11 cálculos têm orientação para o documento salvo. As declarações de resíduos estão em seção própria.", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("diagnostico.png"), fullPage: true });
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Quantidade", { exact: true }).first()).toHaveValue("100");
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo 1 concluído", exact: true })).toBeVisible();
  const previa = await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/previa`, { headers })).json();
  expect(previa.motores.find((m: { motor: string; cicloId: string }) => m.motor === "AMONIA" && m.cicloId === ciclo.id).snapshotAtual.resultado.totalKgNh3Ha).toBe(9.45);
  const historico = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(consulta.getByText(/Histórico preservado/)).toBeVisible();
  await expect(consulta.getByRole("button", { name: /Preencher|Conferir referência/ })).toHaveCount(0);
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual(historico);
});

test("clima pendente abre o contexto com foco e retorna depois da adoção explícita", async ({ page, request }) => {
  const { ciclo, headers, inv } = await rascunho(request, page, false, false, false);
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Preencher Condição climática", exact: true }).click();
  const clima = page.getByLabel("Condição climática da Revisão", { exact: true });
  await expect(clima).toBeFocused();
  await clima.selectOption("WARM");
  const antes = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/requisitos-calculo`, { headers })).json();
  expect(antes.calculos.find((c: { motor: string }) => c.motor === "AMONIA").requisitos.find((r: { codigo: string }) => r.codigo === "CLIMA").situacao).toBe("AUSENTE");
  await page.getByRole("button", { name: "Comparar contexto", exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Confirmar atualização", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos pendentes para este cálculo", { exact: true })).toBeVisible();
  await expect(consulta.getByRole("button", { name: "Preencher Condição climática", exact: true })).toHaveCount(0);
  const atual = await (await request.get(`${backend}/api/trabalho/inventarios/${inv.id}`, { headers })).json();
  expect(atual.revisao.contexto.condicaoClimatica).toBe("WARM");
});

test("descarta diagnóstico atrasado e suspende orientação durante conflito até reconciliar", async ({ page, request }) => {
  const { ciclo, headers } = await rascunho(request, page);
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Quantidade aplicada", exact: true }).click();
  let liberar!: () => void;
  const espera = new Promise<void>(resolve => { liberar = resolve; });
  let interceptada = false, entregou = false;
  await page.route(`**/ciclos/${ciclo.id}/requisitos-calculo`, async route => {
    if (interceptada) return route.continue();
    interceptada = true;
    const antiga = await route.fetch();
    await espera;
    await route.fulfill({ response: antiga }); entregou = true;
  });
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect.poll(() => interceptada).toBe(true);
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  await expect(consulta.getByText(/Avaliação pendente/)).toBeVisible();
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
  liberar(); await expect.poll(() => entregou).toBe(true);
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos pendentes para este cálculo", { exact: true })).toHaveCount(0);
  const servidor = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  servidor.documento.etapas[0].entradas[0].quantidade.valor = "300";
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers,
    data: { documento: servidor.documento, versaoEsperada: servidor.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok()).toBeTruthy();
  await page.getByLabel("Quantidade", { exact: true }).fill("400");
  await page.getByRole("button", { name: "Comparar com o servidor", exact: true }).click();
  await expect(consulta.getByText(/Avaliação pendente/)).toBeVisible();
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Usar dados do servidor", exact: true }).click();
  await expect(page.getByLabel("Quantidade", { exact: true })).toHaveValue("300");
  await expect(consulta.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
});

test("recusa resposta de outro Ciclo e mantém consulta administrativa sem edição", async ({ page, request }) => {
  const { ciclo, headers, inv } = await rascunho(request, page);
  const segundo = await request.post(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers,
    data: { versaoEsperada: 3, chaveIdempotente: randomUUID() } });
  expect(segundo.ok()).toBeTruthy();
  const outro = await segundo.json();
  await page.route(`**/ciclos/${ciclo.id}/requisitos-calculo`, async route => {
    const response = await request.get(`${backend}/api/trabalho/ciclos/${outro.id}/requisitos-calculo`, { headers });
    await route.fulfill({ response });
  });
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(page.getByRole("alert").getByText(/não corresponde às versões confirmadas/)).toBeVisible();
  await page.unrouteAll({ behavior: "wait" });
  await page.getByRole("button", { name: "Atualizar consulta", exact: true }).click();
  await expect(page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Quantidade aplicada", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Sair", exact: true }).click();
  await page.getByLabel("E-mail", { exact: true }).fill("admin@agricycle.local");
  await page.getByLabel("Senha", { exact: true }).fill("AdminP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: `Abrir inventário ${inv.nome}`, exact: true }).first().click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
  await expect(consulta.getByText(/Somente leitura\./)).toBeVisible();
  await expect(consulta.getByRole("button", { name: /Preencher|Conferir referência/ })).toHaveCount(0);
});

test("exige reabrir o Inventário quando o contexto é adotado em outra sessão", async ({ page, request }) => {
  const { headers, inv } = await rascunho(request, page);
  const path = `${backend}/api/trabalho/revisoes/${inv.revisao.id}/atualizacoes-contexto`;
  const comparacao = await (await request.get(`${path}?condicaoClimatica=COOL`, { headers })).json();
  const adocao = await request.post(path, { headers, data: { versaoEsperada: comparacao.versaoEsperada, comparacao: comparacao.comparacao,
    condicaoClimatica: "COOL", chaveIdempotente: randomUUID() } });
  expect(adocao.ok()).toBeTruthy();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(page.getByRole("alert").getByText(/contexto da Revisão mudou/)).toBeVisible();
  await expect(page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Quantidade aplicada", exact: true })).toHaveCount(0);
});

test("produção distribuída foca a quantidade e a declaração do Talhão pendente", async ({ page, request }) => {
  const { ciclo, headers, fazenda } = await rascunho(request, page, true);
  const doc = ciclo.documento;
  doc.producao.valor = "";
  doc.producaoTerritorial = { modo: "DISTRIBUIDA", parcelas: fazenda.talhoes.map((t: { id: string }, i: number) => ({
    talhaoId: t.id, declaracao: i === 0 ? "INFORMADO" : "AUSENTE", quantidade: { valor: "", unidade: "t", escala: 6 },
  })) };
  doc.etapas[0].entradas[0].quantidade.valor = "100";
  expect((await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers,
    data: { documento: doc, versaoEsperada: ciclo.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } })).ok()).toBeTruthy();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Produção colhida no Talhão", exact: true }).click();
  const quantidade = page.getByLabel(`Produção em ${fazenda.talhoes[0].nome}`, { exact: true });
  await expect(quantidade).toBeFocused(); await quantidade.fill("6");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("article", { name: "Amônia", exact: true }).getByRole("button", { name: "Preencher Situação da produção no Talhão", exact: true }).click();
  const declaracao = page.getByRole("combobox", { name: `Situação da produção em ${fazenda.talhoes[1].nome}`, exact: true });
  await expect(declaracao).toBeFocused(); await declaracao.selectOption("NAO_OCORREU");
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(page.getByRole("article", { name: "Amônia", exact: true }).getByText("Requisitos de dados atendidos nesta consulta.", { exact: true })).toBeVisible();
});

test("retorno do contexto não reabre a consulta ao navegar para outra seção", async ({ page, request }) => {
  await rascunho(request, page, false, false, false);
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Preencher Condição climática", exact: true }).click();
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true })).toBeVisible();
  await abrirContextoInventario(page);
  await page.getByRole("button", { name: "Visão geral", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Visão geral do Inventário", exact: true })).toBeVisible();
  await expect(page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await expect(page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true })).toBeVisible();
});
