import { adicionarEtapa, abrirDetalheInsumo, abrirAplicacao, personalizarPh } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function preparar(request: APIRequestContext, ajustesSolo = false) {
  async function post(path: string, data: unknown, token?: string) {
    const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(resposta.ok()).toBeTruthy(); return resposta.json();
  }
  const email = `territorial-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Assistente territorial", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Território agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda territorial", areaTotal: "10", areaProdutiva: "10",
    regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [{ nome: "Norte", area: "3" }, { nome: "Sul", area: "7" }], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra territorial", dataInicial: "2026-01-01", dataFinal: "2026-12-31",
    modoTerritorial: "COM_TALHOES", talhaoIds: fazenda.talhoes.map((t: { id: string }) => t.id), condicaoClimatica: "WARM",
    solo: ajustesSolo ? { ph: "6.2", fonte: "Laudo geral" } : null,
    solosTalhoes: ajustesSolo ? fazenda.talhoes.map((t: { id: string; nome: string }, i: number) => ({ talhaoId: t.id, solo: { ph: i === 0 ? "5.5" : "7.1", fonte: `Laudo ${t.nome}` } })) : [],
    versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}

async function preencherCiclo(page: Page, request: APIRequestContext, ajustesSolo = false) {
  const { email } = await preparar(request, ajustesSolo);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra territorial", exact: true }).click();
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Safra por Talhão");
  await page.getByLabel("Cultura", { exact: true }).selectOption({ index: 1 });
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("5");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01"); await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check(); await page.getByRole("checkbox", { name: "Sul", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByLabel("Área do Ciclo em Sul", { exact: true }).fill("3");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click(); await page.getByLabel("Produção colhida", { exact: true }).fill("10");
}

test("preenche parcelas exatas e retoma a área territorial", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("Nenhuma pendência de preenchimento", { exact: true })).toBeVisible();
  await page.reload(); await page.getByRole("button", { name: "Abrir inventário Safra territorial", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Área do Ciclo em Norte", { exact: true })).toHaveValue("2");
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveValue("3");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("areas-territoriais.png"), fullPage: true });
});

test("troca a fonte da produção com confirmação e consulta o total derivado", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await expect(page.getByRole("dialog")).toContainText("O valor consolidado será retirado");
  await page.getByRole("button", { name: "Manter fonte atual", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveValue("10");
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveCount(0);
  await page.getByLabel("Situação da produção em Norte", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Produção em Norte", { exact: true }).fill("2");
  await page.getByLabel("Situação da produção em Sul", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Unidade de produção em sul", { exact: true }).selectOption("kg");
  await page.getByLabel("Produção em Sul", { exact: true }).fill("3000");
  await expect(page.getByText("Produção total: 5 t", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("producao-distribuida.png"), fullPage: true });
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("Nenhuma pendência de preenchimento", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveValue("3000");
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("CONSOLIDADA");
  await expect(page.getByRole("dialog")).toContainText("As parcelas de produção serão retiradas");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveCount(0);
});

test("compara áreas produção e entradas territoriais entre duas abas", async ({ page, request, context }, testInfo) => {
  const { email, token, inventario } = await preparar(request);
  const headers = { Authorization: `Bearer ${token}` };
  const resposta = await request.post(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers, data: { versaoEsperada: 1, chaveIdempotente: randomUUID() } });
  expect(resposta.ok()).toBeTruthy(); const ciclo = await resposta.json();
  const ids: string[] = inventario.revisao.contexto.talhoes.map((t: { id: string }) => t.id);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, schemaVersao: 11, nome: "Comparação territorial", culturaCodigo: inventario.revisao.contexto.catalogos.culturas.dados[0].codigo,
    dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: medida("5", "ha"), producao: medida("", "t"), talhaoIds: ids,
    areasTalhoes: ids.map((talhaoId, i) => ({ talhaoId, area: medida(i === 0 ? "2" : "3", "ha") })),
    producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map((talhaoId, i) => ({ talhaoId, declaracao: "INFORMADO", quantidade: medida(i === 0 ? "2" : "3", "t") })) },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "DISTRIBUIDA", talhaoIds: ids }, entradas: [], solo: { ph: "8", fonte: "Análise da etapa", personalizacao: { ativo: true, campos: ["ph"], camposConvertidos: ["ph"] } },
      recortes: ids.map((talhaoId, i) => ({ talhaoId, declaracao: i === 0 ? "INFORMADO" : "NAO_OCORREU", entradas: i === 0 ? [{ id: randomUUID(), produto: "Material Norte", tipo: "MATERIAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha") }] : [] })) }] };
  expect((await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: { documento, versaoEsperada: 1, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } })).ok()).toBeTruthy();
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  async function abrir(p: Page) {
    await p.getByRole("button", { name: "Abrir inventário Safra territorial", exact: true }).click();
    await p.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
    await p.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  }
  await abrir(page);
  const outra = await context.newPage(); await outra.goto("/"); await abrir(outra);
  await page.getByRole("region", { name: "Entrada 1", exact: true }).locator("summary").click();
  await outra.getByRole("region", { name: "Entrada 1", exact: true }).locator("summary").click();
  await page.getByLabel("Quantidade", { exact: true }).fill("111");
  await expect(page.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  await outra.getByLabel("Quantidade", { exact: true }).fill("222");
  await expect(outra.getByRole("alert")).toContainText("Outra aba");
  await outra.getByRole("button", { name: "Comparar com o servidor", exact: true }).click();
  const local = outra.getByRole("region", { name: "Nesta tela", exact: true });
  const servidor = outra.getByRole("region", { name: "No servidor", exact: true });
  await expect(local).toBeVisible();
  await expect(local).toContainText("Material Norte: 222 kg/ha");
  await expect(servidor).toContainText("Material Norte: 111 kg/ha");
  await expect(local).toContainText("Produção total em Sul: 3 t");
  await expect(local).toContainText("Área em Norte: 2 ha");
  await expect(local).toContainText("Referência regional");
  await expect(local).not.toContainText("Ajuste da etapa");
  await local.screenshot({ path: testInfo.outputPath("comparacao-territorial.png") });
  expect(await outra.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await outra.getByRole("button", { name: "Usar meus campos após comparação", exact: true }).click();
  await expect(outra.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  const reconciliado = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  expect(reconciliado.documento.etapas[0].solo).toEqual(documento.etapas[0].solo);
  expect(reconciliado.documento.etapas[0].recortes[0].entradas[0].quantidade.valor).toBe("222");
  await outra.close();
});

test("classifica ocupação simultânea por Talhão e retoma o consórcio", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Segundo cultivo");
  await page.getByLabel("Cultura", { exact: true }).selectOption({ index: 2 });
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("5");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-12-31");
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check();
  await page.getByRole("checkbox", { name: "Sul", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByLabel("Área do Ciclo em Sul", { exact: true }).fill("3");
  const ocupacao = page.getByRole("region", { name: "Ocupação simultânea", exact: true });
  await expect(ocupacao).toBeVisible();
  await ocupacao.getByLabel("Ocupação com Ciclo 1 em Norte", { exact: true }).selectOption("AREAS_SEPARADAS");
  await ocupacao.getByLabel("Ocupação com Ciclo 1 em Sul", { exact: true }).selectOption("AREAS_SEPARADAS");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("10");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 2$/, exact: true }).click();
  await page.getByText(/Pendências de preenchimento/).click();
  await expect(page.getByText(/A ocupação simultânea excede a capacidade de Norte/)).toBeVisible();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await ocupacao.getByLabel("Ocupação com Ciclo 1 em Norte", { exact: true }).selectOption("CONSORCIO");
  await expect(page.getByText("Pendências de preenchimento (0)", { exact: true })).toBeVisible();
  await ocupacao.screenshot({ path: testInfo.outputPath("ocupacao-simultanea.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 2$/, exact: true }).click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(ocupacao.getByLabel("Ocupação com Ciclo 1 em Norte", { exact: true })).toHaveValue("CONSORCIO");
  await expect(ocupacao.getByLabel("Ocupação com Ciclo 1 em Sul", { exact: true })).toHaveValue("AREAS_SEPARADAS");
});

test("preserva dados do Talhão retirado até remoção explícita", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    await page.getByLabel(`Situação da produção em ${nome}`, { exact: true }).selectOption("INFORMADO");
    await page.getByLabel(`Produção em ${nome}`, { exact: true }).fill(nome === "Norte" ? "2" : "3");
  }
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    const recorte = page.getByRole("region", { name: `Recorte ${nome}`, exact: true });
    await recorte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
    await recorte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await recorte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
    await recorte.getByLabel("Produto ou operação", { exact: true }).fill(`Material ${nome}`);
    await recorte.getByLabel("Quantidade", { exact: true }).fill(nome === "Norte" ? "100" : "200");
  }
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByRole("checkbox", { name: "Sul", exact: true }).uncheck();
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveValue("3");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveValue("3");
  await page.getByLabel("Produção em Norte", { exact: true }).fill("4");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const sul = page.getByRole("region", { name: "Recorte Sul", exact: true });
  await expect(sul).toContainText("Fora dos participantes");
  await abrirAplicacao(page.getByRole("region", { name: "Recorte Norte", exact: true }).getByRole("region", { name: "Entrada 1", exact: true }));
  await page.getByRole("region", { name: "Recorte Norte", exact: true }).getByLabel("Quantidade", { exact: true }).fill("120");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await expect(sul.getByLabel("Quantidade", { exact: true })).toHaveValue("200");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveValue("3");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByRole("button", { name: "Remover dados de Sul", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("produção e entradas");
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveValue("3");
  await page.getByRole("button", { name: "Remover dados de Sul", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção dos dados", exact: true }).click();
  await expect(page.getByLabel("Área do Ciclo em Sul", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(page.getByLabel("Produção em Sul", { exact: true })).toHaveCount(0);
  await expect(page.getByText("Produção total: 4 t", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("participante-removido.png"), fullPage: true });
});

test("distribui aplicações com declaração explícita em cada Talhão", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await expect(page.getByRole("dialog")).toContainText("As entradas consolidadas serão retiradas");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  const norte = page.getByRole("region", { name: "Recorte Norte", exact: true });
  const sul = page.getByRole("region", { name: "Recorte Sul", exact: true });
  await norte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
  await norte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await norte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await norte.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await norte.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await norte.getByRole("button", { name: "Ureia", exact: true }).click();
  await norte.getByLabel("Quantidade", { exact: true }).fill("100");
  await sul.getByLabel("Situação do recorte", { exact: true }).selectOption("NAO_OCORREU");
  await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await expect(page.getByText("Nenhuma pendência de preenchimento", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await expect(norte.getByLabel("Quantidade", { exact: true })).toHaveValue("100");
  await expect(sul.getByLabel("Situação do recorte", { exact: true })).toHaveValue("NAO_OCORREU");
  await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("region", { name: "pH utilizado nos insumos", exact: true })).toContainText("Referência regional");
  await expect(page.getByLabel("Fonte do pH da etapa", { exact: true })).toHaveCount(0);
  const resumo = page.getByRole("region", { name: "Resumo derivado da etapa", exact: true });
  await expect(resumo).toContainText("Varia por Talhão");
  await expect(resumo).toContainText("40 kg/ha");
  await expect(resumo).toContainText("Ponderação pela área do Ciclo");
  await expect(resumo).toContainText("Composição média das aplicações minerais: N");
  await expect(resumo).toContainText("45 %");
  await expect(resumo).toContainText("Ponderação pela massa aplicada");
  await resumo.screenshot({ path: testInfo.outputPath("resumo-territorial.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("etapa-distribuida.png"), fullPage: true });
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("CONSOLIDADA");
  await expect(page.getByRole("dialog")).toContainText("As entradas dos Talhões serão retiradas");
  await page.getByRole("button", { name: "Manter fonte atual", exact: true }).click();
  await expect(norte.getByLabel("Quantidade", { exact: true })).toHaveValue("100");
});

test("prepara ajustes de solo distintos e consulta suas fontes preservadas", async ({ page, request }, testInfo) => {
  const { email } = await preparar(request);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra territorial", exact: true }).click();
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Solos da safra");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01"); await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  await page.getByRole("radio", { name: "Com Talhões", exact: true }).check();
  await page.getByRole("checkbox", { name: "Norte · 3 ha", exact: true }).check();
  await page.getByRole("checkbox", { name: "Sul · 7 ha", exact: true }).check();
  await page.getByLabel("Condição climática", { exact: true }).selectOption("WARM");
  await personalizarPh(page, "da Revisão");
  await page.getByLabel("pH do solo", { exact: true }).fill("6,2");
  await personalizarPh(page, "do Talhão Norte");
  await page.getByLabel("pH do solo em Norte", { exact: true }).fill("5,5");
  await personalizarPh(page, "do Talhão Sul");
  await page.getByLabel("pH do solo em Sul", { exact: true }).fill("7,1");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("preparacao-solo-territorial.png"), fullPage: true });
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  const talhoes = page.getByRole("region", { name: "Talhões selecionados", exact: true });
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(talhoes).toContainText("pH 5,5 · Ajuste do Talhão");
  await expect(talhoes).toContainText("pH 7,1 · Ajuste do Talhão");
  await page.reload();
  await page.getByRole("button", { name: "Abrir inventário Solos da safra", exact: true }).click();
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(talhoes).toContainText("pH 5,5 · Ajuste do Talhão");
  await expect(talhoes).toContainText("pH 7,1 · Ajuste do Talhão");
});

for (const misto of [false, true]) test(`conclui Amônia ${misto ? "com blocos mistos" : "consolidada com Talhões"} e preserva o contexto`, async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request, true);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await page.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await page.getByRole("button", { name: "Ureia", exact: true }).click();
  await abrirDetalheInsumo(page, "Composição do produto");
  await page.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  if (misto) {
    await expect(page.getByLabel("pH específico da etapa", { exact: true })).toHaveCount(0);
    await adicionarEtapa(page, "FERTILIZACAO_COBERTURA");
    await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
    await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
    for (const nome of ["Norte", "Sul"]) {
      const recorte = page.getByRole("region", { name: `Recorte ${nome}`, exact: true });
      await recorte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
      await recorte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await recorte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
      await recorte.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
      await recorte.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await recorte.getByRole("button", { name: "Ureia", exact: true }).click();
      await abrirDetalheInsumo(recorte, "Composição do produto");
      await recorte.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
      await recorte.getByLabel("Quantidade", { exact: true }).fill("100");
    }
  }
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByText(`${misto ? "90,720000" : "44,550000"} kg NH₃`, { exact: true })).toBeVisible();
  await expect(page.getByText(misto ? "18,144000 kg NH₃/ha · 9,072000 kg NH₃/t de produto" : "8,910000 kg NH₃/ha · 4,455000 kg NH₃/t de produto", { exact: true })).toBeVisible();
  if (misto) {
    await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Resultados por recorte", { exact: true }).click();
    await expect(page.getByRole("region", { name: "Resultado do Talhão Norte", exact: true })).toContainText("17,820000 kg NH₃");
    await expect(page.getByRole("region", { name: "Resultado do Talhão Sul", exact: true })).toContainText("28,350000 kg NH₃");
  } else {
    await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Origem e aplicações do resultado", { exact: true }).click();
    await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })
      .getByText("pH utilizado: 6,200000 · condição climática: Quente · fonte do pH: Ajuste da Revisão: Laudo geral.", { exact: true })).toBeVisible();
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Prévia da Revisão", exact: true }).screenshot({ path: testInfo.outputPath("amonia-contexto.png") });
});

test("conclui Amônia distribuída com fatores distintos e consulta cada recorte", async ({ page, request }, testInfo) => {
  await preencherCiclo(page, request, true);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    const recorte = page.getByRole("region", { name: `Recorte ${nome}`, exact: true });
    await recorte.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
    await recorte.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await recorte.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
    await recorte.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
    await recorte.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await recorte.getByRole("button", { name: "Ureia", exact: true }).click();
    await abrirDetalheInsumo(recorte, "Composição do produto");
    await recorte.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
    await recorte.getByLabel("Quantidade", { exact: true }).fill("100");
  }
  await expect(page.getByRole("button", { name: "Concluir Ciclo", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByText("46,170000 kg NH₃", { exact: true })).toBeVisible();
  await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Resultados por recorte", { exact: true }).click();
  const norte = page.getByRole("region", { name: "Resultado do Talhão Norte", exact: true });
  const sul = page.getByRole("region", { name: "Resultado do Talhão Sul", exact: true });
  await expect(norte).toContainText("17,820000 kg NH₃");
  await expect(norte).toContainText("Ajuste do Talhão: Laudo Norte");
  await expect(sul).toContainText("28,350000 kg NH₃");
  await expect(sul).toContainText("Ajuste do Talhão: Laudo Sul");
  await expect(sul).toContainText("Produção sem distribuição territorial");
  await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).getByText("Origem e aplicações do resultado", { exact: true }).click();
  const aplicacao = page.getByRole("region", { name: "Aplicação normalizada em Norte", exact: true });
  await expect(aplicacao).toContainText("Área da aplicação: 2 ha");
  await expect(aplicacao).toContainText("Nitrogênio (kg N/ha)");
  await expect(aplicacao).toContainText("45,000000");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("amonia-territorial.png"), fullPage: true });
});
