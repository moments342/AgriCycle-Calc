import { abrirDetalheInsumo, abrirGruposAmbientais, abrirInventarioPelaFazenda, adicionarEtapa, personalizarPh,
  selecionarGrupoAmbiental, selecionarParametroAmbiental, snapshotDoUltimoLote } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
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
      ph: "6.2", fonte: "Laudo de solo 2026",
      teorArgilaPercentual: { valor: "30", unidade: "%", fonte: "Análise granulométrica 2026" },
      carbonoOrganicoSolo: { valor: "30", unidade: "t C/ha", fonte: "Análise de carbono 2026" },
    }, precipitacao: { valor: "1000", unidade: "mm/ano", fonte: "Pluviômetro da Fazenda" },
    solosTalhoes: territorial ? fazenda.talhoes.map(t => ({ talhaoId: t.id, solo: { ph: "6.2", fonte: "Laudo do Talhão", teorArgilaPercentual: { valor: "30", unidade: "%", fonte: "Análise granulométrica do Talhão" }, carbonoOrganicoSolo: { valor: "30", unidade: "t C/ha", fonte: "Análise de carbono do Talhão" } } })) : [],
    versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
}

async function entrar(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
}

async function preencherContextoCiclo(page: Page) {
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  const contexto = page.locator(".mt-parameter-editor");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await expect(page.getByRole("checkbox", { name: "A produção informada corresponde à massa fresca colhida", exact: true })).toHaveCount(0);
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await selecionarParametroAmbiental(page, "irrigacaoMmAno");
  await contexto.getByLabel("Irrigação anual (mm/ano)", { exact: true }).fill("0");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await contexto.getByLabel("Profundidade efetiva de raiz (m)", { exact: true }).fill("1");
  await selecionarParametroAmbiental(page, "nitrogenioAbsorvidoCulturaKgNHa");
  await contexto.getByLabel("Nitrogênio absorvido pela cultura (kg N/ha)", { exact: true }).fill("60");
  await expect(page.getByRole("button", { name: "Pastejo", exact: true })).toHaveCount(0);
  await expect(page.getByLabel(/Nitrogênio do pastejo/)).toHaveCount(0);
  await selecionarGrupoAmbiental(page, "Resíduos e solo");
  await selecionarParametroAmbiental(page, "fracaoResiduosRemovida");
  await contexto.getByLabel("Fração de resíduos removida (fração)", { exact: true }).fill("0");
  await selecionarParametroAmbiental(page, "perdaCarbonoSoloTC");
  await contexto.getByLabel("Perda de carbono do solo (t C)", { exact: true }).fill("0");
  await expect(contexto.getByLabel("Área de solo orgânico (ha)", { exact: true })).toHaveCount(0);
  await expect(contexto.getByLabel("Tipo de solo orgânico", { exact: true })).toHaveCount(0);
  await selecionarParametroAmbiental(page, "relacaoCnMateriaOrganicaSolo");
  await contexto.getByLabel("Relação C/N da matéria orgânica (C/N)", { exact: true }).fill("12");
  await selecionarGrupoAmbiental(page, "Queima de biomassa");
  await page.getByLabel("Situação da queima", { exact: true }).selectOption("NAO_OCORREU");
  await selecionarGrupoAmbiental(page, "Resíduos e solo");
  await selecionarParametroAmbiental(page, "relacaoCnMateriaOrganicaSolo");
  return contexto;
}

async function preencherAplicacao(page: Page, territorial = false) {
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  if (territorial) {
    await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
    await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  }
  const area = territorial ? page.getByRole("region", { name: "Recorte Norte", exact: true }) : page;
  if (territorial) await area.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
  await area.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await area.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const mineral = area.getByRole("region", { name: "Entrada 1", exact: true });
  await mineral.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await mineral.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await mineral.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  await abrirDetalheInsumo(mineral, "Composição do produto");
  await mineral.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
  await mineral.getByLabel("Quantidade", { exact: true }).fill("100");
  await area.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await area.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const vinhaca = area.getByRole("region", { name: "Entrada 2", exact: true });
  await vinhaca.getByLabel("Tipo de entrada", { exact: true }).selectOption("VINHACA");
  await vinhaca.getByLabel("Nome do produto", { exact: true }).fill("Vinhaça");
  await vinhaca.getByLabel("Unidade de quantidade", { exact: true }).selectOption("m3/ha");
  await vinhaca.getByLabel("Quantidade", { exact: true }).fill("120");
}

test("retoma o antigo grupo de pastejo sem campos ou perda de dados legados", async ({ page, request }, testInfo) => {
  const { email, token, fazenda } = await preparar(request);
  const inventario = await criarInventario(request, token, fazenda);
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const ciclo = await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const ambiente = { nitrogenioPastejoCppKgN: { valor: "registro antigo inválido", unidade: "kg N", escala: 6 }, nitrogenioPastejoSoKgN: { valor: "300", unidade: "kg N", escala: 6 },
    areaSoloOrganicoHa: { valor: "registro antigo inválido", unidade: "unidade antiga", escala: 6 }, tipoSoloOrganico: "tipo antigo inválido" };
  const headers = { Authorization: `Bearer ${token}` };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: {
    documento: { ...ciclo.documento, schemaVersao: 11, culturaCodigo: "maize", contextoAmbiental: ambiente }, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  const retomada = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/retomada`, { headers, data: { subsecao: "PARAMETROS:PASTEJO", ...cmd(ciclo.pontoRetomada.versao) } });
  expect(retomada.ok(), await retomada.text()).toBeTruthy();
  await entrar(page, email);
  await abrirInventarioPelaFazenda(page, "Safra do Nitrogênio");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await expect(page.locator(".mt-environment-active h3")).toHaveText("Produção e carbono");
  await abrirGruposAmbientais(page);
  const grupos = page.getByRole("navigation", { name: "Grupos ambientais", exact: true });
  await expect(grupos.getByRole("button")).toHaveCount(6);
  await expect(grupos.getByRole("button", { name: "Pastejo", exact: true })).toHaveCount(0);
  await expect(page.getByLabel(/Nitrogênio do pastejo/)).toHaveCount(0);
  await page.locator(".mt-environment-navigation").screenshot({ path: testInfo.outputPath("grupos-sem-pastejo.png") });
  await selecionarGrupoAmbiental(page, "Resíduos e solo");
  await expect(page.locator('[data-parametro-id="areaSoloOrganicoHa"], [data-parametro-id="tipoSoloOrganico"]')).toHaveCount(0);
  await expect(page.getByText(/Área de solo orgânico|Tipo de solo orgânico/)).toHaveCount(0);
  await page.locator(".mt-environment-active").screenshot({ path: testInfo.outputPath("solo-sem-organicos.png") });
  const atual = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(atual.documento.contextoAmbiental).toMatchObject(ambiente);
});

for (const secao of ["OPERACOES", "RESIDUOS"] as const) test(`retoma seção congelada ${secao} sem formulário nem perda dos registros`, async ({ page, request }, testInfo) => {
  const { email, token, fazenda } = await preparar(request);
  const inventario = await criarInventario(request, token, fazenda);
  const cmd = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });
  const ciclo = await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, cmd(1), token);
  const operacoes = { modo: "RESUMIDO", modoAlocacao: "SIMPLES", operacoes: [], resumo: { id: randomUUID(), consumo: { valor: "99999", unidade: "unidade antiga", escala: 6 }, fracaoBiodiesel: "legado inválido" } };
  const residuosSolidos = [{ id: randomUUID(), natureza: "APLICADO_AO_SOLO", tipoResiduo: "Registro antigo", versaoReferencia: "antiga", quantidade: { valor: "99999", unidade: "unidade antiga", escala: 6 } }];
  const headers = { Authorization: `Bearer ${token}` };
  const bloqueado = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: {
    documento: { ...ciclo.documento, operacoes }, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(bloqueado.status()).toBe(400);
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: {
    documento: { ...ciclo.documento, schemaVersao: 11, culturaCodigo: "maize", residuosSolidos }, sessaoEdicao: randomUUID(), ...cmd(1) } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  const retomada = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/retomada`, { headers, data: { subsecao: secao, ...cmd(ciclo.pontoRetomada.versao) } });
  expect(retomada.ok(), await retomada.text()).toBeTruthy();
  await entrar(page, email);
  await abrirInventarioPelaFazenda(page, "Safra do Nitrogênio");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await expect(page.locator(".mt-cycle-fields legend")).toHaveText("Etapas agrícolas");
  for (const nome of ["Operações e combustíveis", "Resíduos sólidos"])
    await expect(page.getByRole("button", { name: nome, exact: true })).toHaveCount(0);
  await page.locator(".mt-cycle-content").screenshot({ path: testInfo.outputPath(`familias-congeladas-${secao}.png`) });
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  await expect(page.getByRole("heading", { name: /Operações e combustíveis|Resíduos sólidos/ })).toHaveCount(0);
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(page.getByRole("article", { name: /Operações agrícolas|Resíduos declarados/ })).toHaveCount(0);
  const atual = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(atual.documento.operacoes).toBeUndefined();
  expect(atual.documento.residuosSolidos).toMatchObject(residuosSolidos);
});

test("salva o Ciclo e captura a prévia dos quatro motores de nitrogênio", async ({ page, request }, testInfo) => {
  const errosConsole: string[] = [], errosPagina: string[] = [];
  page.on("console", mensagem => { if (mensagem.type() === "error") errosConsole.push(mensagem.text()); });
  page.on("pageerror", erro => errosPagina.push(erro.message));
  const { email, token, fazenda } = await preparar(request, true);
  const inventario = await criarInventario(request, token, fazenda, true);
  // A distribuição manual por recorte pertence ao fluxo de Ciclos avulsos existentes.
  const ciclo = await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`,
    { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);

  await entrar(page, email);
  await abrirInventarioPelaFazenda(page, "Safra do Nitrogênio");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Ciclo integrado de nitrogênio");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-12-31");
  const contexto = await preencherContextoCiclo(page);
  await contexto.screenshot({ path: testInfo.outputPath(`nitrogenio-contexto-${testInfo.project.name}.png`) });
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await page.getByLabel("Situação da produção em Norte", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Produção em Norte", { exact: true }).fill("6");
  await preencherAplicacao(page, true);
  await expect(page.getByRole("button", { name: "Ver resultados", exact: true })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath(`nitrogenio-ciclo-${testInfo.project.name}.png`), fullPage: true });

  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  for (const nome of ["Amônia", "Lixiviação de nitrato", "NO₂", "N₂O"]) {
    const card = page.getByRole("article", { name: new RegExp(`^${nome} · Ciclo 1 · Atual$`) });
    await expect(card).toBeVisible();
    await expect(card.locator(".mt-result-number")).toHaveText(/\d/);
    await expect(card.locator(".mt-result-number")).not.toContainText("não disponível");
  }
  const nitrate = page.getByRole("article", { name: /^Lixiviação de nitrato · Ciclo 1 · Atual$/ });
  const n2o = page.getByRole("article", { name: /^N₂O · Ciclo 1 · Atual$/ });
  await n2o.getByText("Detalhes técnicos", { exact: true }).click();
  await n2o.getByText("Origem e aplicações do resultado", { exact: true }).click();
  for (const valores of await n2o.getByText("Valores considerados", { exact: true }).all()) await valores.click();
  // Os fatores têm a mesma exibição a duas casas. Confira também a precisão do cálculo publicado.
  const historico = await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers: { Authorization: `Bearer ${token}` } });
  expect(historico.ok()).toBeTruthy();
  const calculo = snapshotDoUltimoLote(await historico.json(), "N2O_AR");
  expect(calculo.resultado.detalhes).toContainEqual(expect.objectContaining({
    item: "n2oIndiretoKg", valores: expect.objectContaining({ fatorNoxN: 0.012, fatorLixiviacaoEf5: 0.011 }),
  }));
  await expect(n2o.getByText("Fator de emissão de NOx-N: 0,01 kg NOx-N/kg N", { exact: true })).toBeVisible();
  await expect(n2o.getByText("Fator de lixiviação (EF5): 0,01 kg N₂O-N/kg N", { exact: true })).toBeVisible();
  await expect(n2o.getByText(/N volatilizado de fertilizantes minerais:/)).toBeVisible();
  await n2o.screenshot({ path: testInfo.outputPath(`n2o-volatilizacao-${testInfo.project.name}.png`) });
  await n2o.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await nitrate.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(nitrate.getByRole("heading", { name: "Dados ambientais considerados", exact: true })).toBeVisible();
  await expect(nitrate).toContainText("Irrigação");
  await expect(nitrate).not.toContainText("Fonte pendente");
  await nitrate.getByText("Resultados por recorte", { exact: true }).click();
  await expect(nitrate.getByRole("heading", { name: "Resultado do Talhão Norte", exact: true })).toBeVisible();
  await nitrate.screenshot({ path: testInfo.outputPath(`nitrogenio-resultado-origens-${testInfo.project.name}.png`) });
  await expect(page.getByText("NH3_AR", { exact: true })).toHaveCount(0);
  await expect(page.getByText("CICLO", { exact: true })).toHaveCount(0);
  await expect(page.getByText("VALIDADO", { exact: true })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await nitrate.getByText("Resultados por recorte", { exact: true }).click();
  await nitrate.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await page.getByRole("region", { name: "Prévia da Revisão", exact: true }).screenshot({ path: testInfo.outputPath(`nitrogenio-previa-${testInfo.project.name}.png`) });
  expect(errosConsole, errosConsole.join("\n")).toEqual([]);
  expect(errosPagina, errosPagina.join("\n")).toEqual([]);
  expect(inventario.id).toBeTruthy();
});

test("preserva pH selecionado vazio como pendência ao criar a Revisão", async ({ page, request }, testInfo) => {
  const errosConsole: string[] = [];
  page.on("console", mensagem => { if (mensagem.type() === "error") errosConsole.push(mensagem.text()); });
  const { email, fazenda } = await preparar(request);
  let payload: { solo?: { ph?: string; fonte?: string; carbonoOrganicoSolo?: { valor: string; unidade: string; fonte: string } } } | undefined;
  await page.route("**/api/trabalho/fazendas/*/inventarios", async route => {
    payload = route.request().postDataJSON();
    await route.continue();
  });
  await entrar(page, email);
  await page.getByRole("button", { name: "Abrir projeto Nitrogênio agrícola", exact: true }).click();
  await page.getByRole("button", { name: "Abrir Fazenda Fazenda do Nitrogênio", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Ajuste de solo sem pH");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  await personalizarPh(page, "da Revisão");
  await page.getByLabel("pH do solo", { exact: true }).fill("6,2");
  await expect(page.getByLabel("Fonte do pH", { exact: true })).toHaveCount(0);
  const soloNitrogenio = page.getByRole("region", { name:"Teor de argila da Revisão", exact:true });
  await soloNitrogenio.getByRole("checkbox", {name:"Personalizar carbono orgânico do solo (0–30 cm)",exact:true}).check();
  await soloNitrogenio.getByLabel("Carbono orgânico do solo (0–30 cm)", { exact: true }).fill("40");
  await page.getByLabel("pH do solo", { exact: true }).fill("");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath(`solo-sem-ph-${testInfo.project.name}.png`), fullPage: true });
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  await expect.poll(() => payload).toBeTruthy();
  expect(payload?.solo).toEqual({ ph: "", personalizacao: { ativo: true, campos: ["ph"], camposConvertidos: ["ph"] }, personalizacaoNitrogenio: { ativo:true, campos:["carbonoOrganicoSolo"], camposConvertidos:["teorArgilaPercentual","carbonoOrganicoSolo"] }, carbonoOrganicoSolo: { valor: "40", unidade: "t C/ha" } });
  await expect(page.getByRole("heading", { name: "Ajuste de solo sem pH", exact: true })).toBeVisible();
  expect(errosConsole, errosConsole.join("\n")).toEqual([]);
});
