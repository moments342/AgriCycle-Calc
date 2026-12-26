import { abrirDetalheInsumo, abrirInventarioPelaFazenda } from "./percurso";
import { selecionarGrupoAmbiental } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return resposta.json();
}

async function preparar(request: APIRequestContext, territorial = false) {
  const email = `carbono-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente do Carbono", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Carbono agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda do Carbono", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: territorial ? [{ nome: "Norte", area: "10" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Safra do Carbono", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: territorial ? fazenda.talhoes.map((t: { id: string }) => t.id) : [],
    condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de solo da regressão" },
    versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  // O cenário de distribuição manual usa um Ciclo avulso já existente.
  if (territorial) await post(request, '/api/trabalho/revisoes/' + inventario.revisao.id + '/ciclos',
    { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}

async function iniciar(page: Page, email: string, cultura = "maize") {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra do Carbono");
  await page.getByRole("button", { name: /^(Iniciar Ciclo|Retomar preenchimento do Ciclo 1)$/ }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Carbono da safra");
  await page.getByLabel("Cultura", { exact: true }).selectOption(cultura);
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await expect(page.getByRole("checkbox", { name: "A produção informada corresponde à massa fresca colhida", exact: true })).toHaveCount(0);
}

async function producao(page: Page) {
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
}

async function ureia(page: Page) {
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await entrada.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await entrada.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  await abrirDetalheInsumo(entrada, "Composição do produto");
  await entrada.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
  await entrada.getByLabel("Quantidade", { exact: true }).fill("100");
}

async function verResultados(page: Page) {
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

test("consulta remoção por FCR e CO₂ fóssil da mesma aplicação sem Talhão", async ({ page, request }, testInfo) => {
  const erros: string[] = [];
  page.on("pageerror", erro => erros.push(erro.message));
  const { email } = await preparar(request);
  await iniciar(page, email);
  await page.getByRole("region", { name: "Fatores de produção", exact: true }).screenshot({ path: testInfo.outputPath("producao-automatica.png") });
  await producao(page);
  await ureia(page);
  await verResultados(page);
  const remocao = page.getByRole("article", { name: /^Remoção pela produção · Ciclo 1 · Atual$/ });
  await expect(remocao.locator(".mt-result-number")).toHaveText("9.091,50 kg CO₂");
  const fossil = page.getByRole("article", { name: /^CO₂ fóssil · Ciclo 1 · Atual$/ });
  await expect(fossil.locator(".mt-result-number")).toHaveText("146,67 kg CO₂");
  await fossil.getByText("Origem e aplicações do resultado", { exact: true }).click();
  const ureiaAplicada = fossil.getByRole("region", { name: "Aplicação consolidada normalizada", exact: true })
    .filter({ has: page.getByRole("heading", { name: "Ureia", exact: true }) });
  await expect(ureiaAplicada.getByText("Quantidade original: 100,00 kg/ha", { exact: true })).toBeVisible();
  const massa = ureiaAplicada.locator("dl > div").filter({ has: page.getByText("Massa do produto aplicada (kg)", { exact: true }) });
  await expect(massa.locator("dd")).toHaveText("200,00");
  await expect(remocao.getByText(/Direção: remoção do ar/)).toBeVisible();
  await expect(fossil.getByText(/Direção: saída para o ar/)).toBeVisible();
  const lucPendente = page.getByRole("article", { name: /^Mudança de uso da terra · Ciclo 1 · Pendente$/ });
  await expect(lucPendente).toContainText("Informe uma taxa externa BRLUC");
  await expect(lucPendente.locator(".mt-result-number")).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await remocao.screenshot({ path: testInfo.outputPath(`remocao-${testInfo.project.name}.png`) });
  await fossil.screenshot({ path: testInfo.outputPath(`fossil-${testInfo.project.name}.png`) });
  expect(erros).toEqual([]);
});

test("calcula pela área ocupada do Talhão e admite LUC zero sem metadados", async ({ page, request }, testInfo) => {
  const { email } = await preparar(request, true);
  await iniciar(page, email);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
  await page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true }).fill("0");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Fonte da produção", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await page.getByLabel("Situação da produção em Norte", { exact: true }).selectOption("INFORMADO");
  await page.getByLabel("Produção em Norte", { exact: true }).fill("6");
  await ureia(page);
  await verResultados(page);
  const remocao = page.getByRole("article", { name: /^Remoção pela produção · Ciclo 1 · Atual$/ });
  await expect(remocao.locator(".mt-result-number")).toHaveText("9.091,50 kg CO₂");
  await remocao.getByText("Resultados por recorte", { exact: true }).click();
  const recorte = remocao.getByRole("region", { name: "Resultado do Talhão Norte", exact: true });
  await expect(recorte).toContainText("Área de atividade: 2,00 ha");
  await expect(recorte).toContainText("9.091,50 kg CO₂");
  const luc = page.getByRole("article", { name: /^Mudança de uso da terra · Ciclo 1 · Atual$/ });
  await expect(luc.locator(".mt-result-number")).toHaveText("0,00 kg CO₂/ano");
  await expect(luc).toContainText("Taxa zero informada explicitamente");
  await expect(luc).not.toContainText("Não exigida para taxa zero");
  await recorte.screenshot({ path: testInfo.outputPath(`carbono-territorial-${testInfo.project.name}.png`) });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("retoma matéria seca manual, calcário e taxa BRLUC e preserva a base anual na prévia", async ({ page, request }, testInfo) => {
  const erros: string[] = [];
  page.on("pageerror", erro => erros.push(erro.message));
  const { email } = await preparar(request);
  await iniciar(page, email, "cana-de-acucar");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await page.getByLabel("Fração de matéria seca", { exact: true }).fill("0,5");
  await page.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check();
  await page.getByRole("checkbox", { name: "Personalizar carbono", exact: true }).check();
  await page.getByLabel("Fração de carbono da matéria seca", { exact: true }).fill("0,4");
  await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
  await page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true }).fill("1,25");
  await expect(page.getByLabel("Fonte da taxa anual de LUC", { exact: true })).toHaveCount(0);
  for (const campo of ["Período de referência BRLUC", "Produto agrícola da referência LUC", "Geografia da referência BRLUC"]) {
    await expect(page.getByLabel(campo, { exact: true })).toHaveCount(0);
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Dados de Carbono do Ciclo", exact: true }).screenshot({ path: testInfo.outputPath(`carbono-formulario-${testInfo.project.name}.png`) });
  await producao(page);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("CORRECAO_SOLO");
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await expect(entrada.getByLabel("Tipo de entrada", { exact: true })).toHaveValue("CORRETIVO");
  await expect(entrada.getByLabel("Buscar produto no catálogo", { exact: true })).toHaveCount(0);
  await entrada.getByLabel("Nome do produto", { exact: true }).fill("Calcário calcítico da regressão");
  await entrada.getByLabel("Tipo de corretivo", { exact: true }).selectOption("CALCARIO_NAO_DOLOMITICO");
  await entrada.getByLabel("Unidade de quantidade", { exact: true }).selectOption("kg");
  await entrada.getByLabel("Quantidade", { exact: true }).fill("100");
  await expect(entrada.getByRole("region", { name: "Classificação de CO₂ fóssil", exact: true })).toHaveCount(0);
  await expect(entrada.getByLabel("Fonte da classificação de CO₂ fóssil", { exact: true })).toHaveCount(0);
  await entrada.screenshot({ path: testInfo.outputPath(`corretivo-formulario-${testInfo.project.name}.png`) });
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.reload();
  await abrirInventarioPelaFazenda(page, "Safra do Carbono");
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Nome do produto", { exact: true })).toHaveValue("Calcário calcítico da regressão");
  await expect(page.getByLabel("Tipo de corretivo", { exact: true })).toHaveValue("CALCARIO_NAO_DOLOMITICO");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
  await expect(page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true })).toHaveValue("1,25");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await expect(page.getByLabel("Fração de carbono da matéria seca", { exact: true })).toHaveValue("0,40");
  await expect(page.getByLabel("Fonte da base de produção", { exact: true })).toHaveCount(0);
  await verResultados(page);
  const remocao = page.getByRole("article", { name: /^Remoção pela produção · Ciclo 1 · Atual$/ });
  const fossil = page.getByRole("article", { name: /^CO₂ fóssil · Ciclo 1 · Atual$/ });
  const luc = page.getByRole("article", { name: /^Mudança de uso da terra · Ciclo 1 · Atual$/ });
  await expect(remocao.locator(".mt-result-number")).toHaveText("4.400,00 kg CO₂");
  await expect(fossil.locator(".mt-result-number")).toHaveText("44,00 kg CO₂");
  await expect(luc.locator(".mt-result-number")).toHaveText("2.500,00 kg CO₂/ano");
  await expect(luc).not.toContainText("Fonte pendente");
  await expect(luc).not.toContainText(/Período BRLUC|Produto pendente|Geografia/);
  await expect(luc).toContainText("416,67");
  await expect(remocao).toContainText("Direção: remoção do ar");
  await luc.screenshot({ path: testInfo.outputPath(`luc-previa-${testInfo.project.name}.png`) });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  expect(erros).toEqual([]);
});
