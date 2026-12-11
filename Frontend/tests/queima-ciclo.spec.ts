import { abrirDetalheInsumo, abrirInventarioPelaFazenda, selecionarGrupoAmbiental } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
test.use({ hasTouch: true });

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

async function iniciar(page: Page, email: string, retomarLegado = false) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra da Queima");
  await page.getByRole("button", { name: retomarLegado ? "Retomar preenchimento do Ciclo 1" : "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Queima da safra");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await abrirDetalheInsumo(page, "Ajustar nome, situação e ordem da etapa");
  await page.getByLabel("Situação da etapa", { exact: true }).selectOption("NAO_OCORREU");
}

test("registra, retoma e consulta as espécies da queima sem duplicar o cadastro", async ({ page, request }, testInfo) => {
  const erros: string[] = [];
  page.on("pageerror", erro => erros.push(erro.message));
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Queima de biomassa", exact: true }).click();
  await page.getByLabel("Situação da queima", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Área efetivamente queimada (ha)", { exact: true }).fill("0,5");
  await page.getByLabel("Massa seca disponível (kg/ha)", { exact: true }).fill("1000");
  await page.getByLabel("Tipo de resíduo queimado", { exact: true }).selectOption("MAIZE_RESIDUES");
  await page.getByLabel("Categoria dos fatores de emissão", { exact: true }).selectOption("AGRICULTURAL_RESIDUES");
  await expect(page.getByLabel("Fonte dos dados da queima", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  const headers = { Authorization: `Bearer ${token}` };
  const lista = await (await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers })).json();
  const caminho = `${backend}/api/trabalho/ciclos/${lista.ciclos[0].id}`;
  const antes = await (await request.get(caminho, { headers })).json();
  const ajuda = page.getByRole("button", { name: "Ajuda sobre registro de queima", exact: true });
  await ajuda.focus(); await ajuda.press("Enter");
  await expect(page.getByRole("region", { name: "Ajuda: registro de queima", exact: true })).toContainText("uma única vez");
  await ajuda.press("Escape"); await expect(ajuda).toBeFocused();
  await expect(ajuda).toHaveAttribute("aria-expanded", "false");
  await ajuda.tap();
  await page.getByRole("button", { name: "Fechar ajuda", exact: true }).click();
  await expect(ajuda).toBeFocused();
  const referencias = page.getByRole("button", { name: "Ajuda sobre fatores de referência da queima", exact: true });
  await referencias.click();
  await expect(page.getByRole("region", { name: "Ajuda: fatores de referência da queima", exact: true })).toContainText("Os fatores são automáticos");
  await referencias.press("Escape");
  expect(await (await request.get(caminho, { headers })).json()).toEqual(antes);
  expect(await (await request.get(`${caminho}/resultados`, { headers })).json()).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Registro de queima", exact: true }).screenshot({ path: testInfo.outputPath(`queima-formulario-${testInfo.project.name}.png`) });
  await page.screenshot({ path: testInfo.outputPath(`queima-tela-${testInfo.project.name}.png`), fullPage: true });
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Massa seca disponível (kg/ha)", { exact: true })).toHaveValue("1000");
  await expect(page.getByLabel("Fonte dos dados da queima", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  const resultado = page.getByRole("article", { name: /^Queima de biomassa · Ciclo 1 · Atual$/ });
  await expect(resultado).toContainText("36,800000 kg CO");
  await expect(resultado).toContainText("1,080000 kg CH₄");
  await expect(resultado).toContainText("0,028000 kg N₂O");
  await expect(resultado).toContainText("1,000000 kg NOx");
  await expect(resultado).toContainText("0,000000 kg CO₂");
  await expect(resultado).toContainText("Por evento de queima");
  await expect(resultado).not.toContainText("G212");
  await resultado.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(resultado).toContainText("Ciclo consolidado");
  await resultado.screenshot({ path: testInfo.outputPath(`queima-resultado-${testInfo.project.name}.png`) });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  expect(erros).toEqual([]);
  const historico = await (await request.get(`${caminho}/resultados`, { headers })).json();
  const documentoConcluido = await (await request.get(caminho, { headers })).json();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Consultar Ciclo 1", exact: true }).click();
  await expect(page.getByRole("status").filter({ hasText: "Somente leitura" })).toBeVisible();
  const consulta = page.getByRole("region", { name: "Resumo da queima", exact: true });
  await consulta.getByRole("button", { name: "Ajuda sobre consulta da queima", exact: true }).tap();
  await expect(consulta).toContainText("O mesmo registro fornece dados aos cálculos de biomassa queimada, nitrato e óxido nitroso (N₂O)");
  await consulta.screenshot({ path: testInfo.outputPath(`queima-consulta-${testInfo.project.name}.png`) });
  await consulta.getByRole("button", { name: "Fechar ajuda", exact: true }).click();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  await expect(page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true }).getByRole("button", { name: /^Preencher / })).toHaveCount(0);
  expect(await (await request.get(caminho, { headers })).json()).toEqual(documentoConcluido);
  expect(await (await request.get(`${caminho}/resultados`, { headers })).json()).toEqual(historico);
  expect(erros).toEqual([]);
});

test("valida a área ocupada e combina queima em um Talhão com ausência em outro", async ({ page, request }, testInfo) => {
  const { email, token, inventario } = await preparar(request, true);
  await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  await iniciar(page, email, true);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    await page.getByRole("checkbox", { name: nome, exact: true }).check();
    await page.getByLabel(`Área do Ciclo em ${nome}`, { exact: true }).fill("1");
  }
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Queima de biomassa");
  await page.getByLabel("Fonte territorial da queima", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  const norte = page.getByRole("region", { name: "Queima em Norte", exact: true });
  const sul = page.getByRole("region", { name: "Queima em Sul", exact: true });
  await norte.getByLabel("Situação da queima", { exact: true }).selectOption("INFORMADO");
  await norte.getByLabel("Área efetivamente queimada (ha)", { exact: true }).fill("2");
  await norte.getByLabel("Massa seca disponível (kg/ha)", { exact: true }).fill("1000");
  await norte.getByLabel("Tipo de resíduo queimado", { exact: true }).selectOption("MAIZE_RESIDUES");
  await norte.getByLabel("Categoria dos fatores de emissão", { exact: true }).selectOption("AGRICULTURAL_RESIDUES");
  await expect(norte.getByLabel("Fonte dos dados da queima", { exact: true })).toHaveCount(0);
  await sul.getByLabel("Situação da queima", { exact: true }).selectOption("NAO_OCORREU");
  await expect(sul.getByLabel("Fonte dos dados da queima", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("dialog").getByRole("alert")).toContainText("área queimada");
  await page.getByRole("button", { name: "Voltar ao preenchimento", exact: true }).click();
  await norte.getByLabel("Área efetivamente queimada (ha)", { exact: true }).fill("0,5");
  await norte.getByLabel("Massa seca disponível (kg/ha)", { exact: true }).fill("0");
  await expect(norte.getByText(/Massa seca disponível.*maior que zero/)).toBeVisible();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("dialog").getByRole("alert")).toContainText("maior que zero");
  await page.getByRole("button", { name: "Voltar ao preenchimento", exact: true }).click();
  await norte.getByLabel("Massa seca disponível (kg/ha)", { exact: true }).fill("1000");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("region", { name: "Registro de queima", exact: true }).screenshot({ path: testInfo.outputPath(`queima-talhoes-${testInfo.project.name}.png`) });
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  const resultado = page.getByRole("article", { name: /^Queima de biomassa · Ciclo 1 · Atual$/ });
  await expect(resultado).toContainText("36,80 kg CO");
  await expect(resultado).toContainText("1,00 kg NOx");
  await resultado.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(resultado).toContainText("Norte");
  await expect(resultado).toContainText("Não ocorreu");
  await expect(resultado).toContainText("produção: 6,00 t");
  await resultado.screenshot({ path: testInfo.outputPath(`queima-territorial-resultado-${testInfo.project.name}.png`) });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("migra o registro anterior preservando a origem e pede os dados que faltam", async ({ page, request }, testInfo) => {
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const headers = { Authorization: `Bearer ${token}` };
  const lista = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers });
  expect(lista.ok()).toBeTruthy();
  const ciclo = (await lista.json()).ciclos[0];
  const documento = { ...ciclo.documento, schemaVersao: 11, contextoAmbiental: {
    areaQueimadaHa: { valor: "0.5", unidade: "ha", escala: 6 }, tipoResiduoQueimado: "MAIZE_RESIDUES",
    origens: { areaQueimadaHa: "Medição de área anterior", tipoResiduoQueimado: "Registro de resíduos anterior" },
  } };
  const legado = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: {
    documento, versaoEsperada: ciclo.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID(),
  } });
  expect(legado.ok(), await legado.text()).toBeTruthy();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Queima de biomassa", exact: true }).click();
  await page.getByRole("button", { name: "Migrar registro de queima", exact: true }).click();
  await expect(page.getByLabel("Área efetivamente queimada (ha)", { exact: true })).toHaveValue("0,5");
  await expect(page.getByLabel("Tipo de resíduo queimado", { exact: true })).toHaveValue("MAIZE_RESIDUES");
  await expect(page.getByLabel("Massa seca disponível (kg/ha)", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Categoria dos fatores de emissão", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Fonte dos dados da queima", { exact: true })).toHaveCount(0);
  const referencia = page.getByText("Ver referência da queima", { exact: true });
  await referencia.press("Enter");
  await expect(referencia.locator("..")).toContainText("Medição de área anterior; Registro de resíduos anterior");
  await expect(referencia.locator("..").locator("p")).toBeVisible();
  await referencia.press("Space");
  await expect(referencia.locator("..").locator("p")).not.toBeVisible();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("dialog").getByRole("alert")).toContainText("massa seca");
  await page.getByRole("button", { name: "Voltar ao preenchimento", exact: true }).click();
  await page.getByLabel("Massa seca disponível (kg/ha)", { exact: true }).fill("1000");
  await page.getByLabel("Categoria dos fatores de emissão", { exact: true }).selectOption("AGRICULTURAL_RESIDUES");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Massa seca disponível (kg/ha)", { exact: true })).toHaveValue("1000");
  const salvo = await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers });
  const migrado = (await salvo.json()).documento;
  expect(migrado.schemaVersao).toBe(11);
  expect(migrado.contextoAmbiental.areaQueimadaHa).toBeUndefined();
  expect(migrado.contextoAmbiental.tipoResiduoQueimado).toBeUndefined();
  await page.getByRole("region", { name: "Registro de queima", exact: true }).screenshot({ path: testInfo.outputPath(`queima-migrada-${testInfo.project.name}.png`) });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("article", { name: /^Queima de biomassa · Ciclo 1 · Atual$/ })).toContainText("36,800000 kg CO");
});
