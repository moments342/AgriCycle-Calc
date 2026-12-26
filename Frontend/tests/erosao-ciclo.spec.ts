import { abrirDetalheInsumo, abrirInventarioPelaFazenda, adicionarEtapa, selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";
import type { PreviaRevisao } from "../src/ciclosApi";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { readFileSync } from "node:fs";

const referenciaMetais: { fontes: Record<string, string>; entradas: Record<string, Record<string, string>>; esperado: Record<string, Record<string, string>> } = JSON.parse(
  readFileSync(new URL("../../Backend/src/test/resources/metais-cenario-bibliografico.json", import.meta.url), "utf8"),
);

const backend = "http://127.0.0.1:18081";

async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return resposta.json();
}

async function preparar(request: APIRequestContext, territorial = false, regiaoId = "UNIDADE_FEDERATIVA:Mato Grosso") {
  const email = `erosao-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente da Erosão", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Erosão agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda da Erosão", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId,
    talhoes: territorial ? [{ nome: "Norte", area: "5" }, { nome: "Sul", area: "5" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Safra da Erosão", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: territorial ? fazenda.talhoes.map((t: { id: string }) => t.id) : [],
    condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de solo da regressão" },
    versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  return { email, token, inventario };
}

async function iniciar(page: Page, email: string, retomarAvulso = false) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra da Erosão");
  await page.getByRole("button", { name: retomarAvulso ? "Retomar preenchimento do Ciclo 1" : "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Erosão da safra");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page);
  await abrirDetalheInsumo(page, "Ajustar nome, situação e ordem da etapa");
  await page.getByLabel("Situação da etapa", { exact: true }).selectOption("NAO_OCORREU");
}

async function dadosErosao(page: Page) {
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  const erosao = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  await erosao.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check();
  await erosao.getByRole("checkbox", { name: "Personalizar Solo erodido medido", exact: true }).check();
  await page.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true }).fill("1000");
}

async function dadosMetais(page: Page, negativo = false) {
  await dadosErosao(page);
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await expect(page.getByRole("checkbox", { name: "A produção informada corresponde à massa fresca colhida", exact: true })).toHaveCount(0);
  await page.getByRole("region", { name: "Fatores de produção", exact: true }).getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check();
  await page.getByRole("checkbox", { name: "Personalizar matéria seca", exact: true }).check();
  await page.getByLabel("Fração de matéria seca", { exact: true }).fill("0,5");
  await selecionarGrupoAmbiental(page, "Metais");
  await selecionarParametroAmbiental(page, "anoReferencia");
  await page.getByLabel("Ano de referência dos metais", { exact: true }).fill("2026");
  await page.getByRole("checkbox", { name: "Confirmo que os totais informados representam o ano de referência", exact: true }).check();
  const colheita = page.locator(".mt-parameter-editor");
  for (const metal of ["Cd", "Cu", "Pb", "Cr", "Hg", "As"]) { await selecionarParametroAmbiental(page, `teoresColheita.valores.${metal.toLowerCase()}`); await colheita.getByLabel(`Teor de ${metal} (mg/kg MS)`, { exact: true }).fill(negativo && metal === "Cd" ? "1" : "0,1"); }
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await entrada.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await entrada.getByRole("button", { name: "Buscar no catálogo de fertilizantes", exact: true }).click();
  await entrada.getByRole("listbox", { name: "Fertilizantes do catálogo" }).getByRole("option", { name: "Ureia", exact: true }).click();
  await abrirDetalheInsumo(entrada, "Composição do produto");
  await entrada.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("UREA");
  // 1000 kg/ha em 2 ha = 2000 kg de produto, sem redigitar dose na análise.
  await entrada.getByLabel("Quantidade", { exact: true }).fill("1000");
  await abrirDetalheInsumo(entrada, "Teores de metais");
  await entrada.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  let valor = 1;
  for (const metal of ["Cd", "Cu", "Pb", "Cr", "Hg", "As"]) await entrada.getByLabel(`Teor de ${metal} (mg/kg de produto)`, { exact: true }).fill(String(valor++));
  await expect(page.getByRole("status").filter({ hasText: /^Salvo no servidor$/ })).toBeVisible();
}

async function verResultados(page: Page) {
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

test("cenário bibliográfico CONTASOL e IPE556 preserva seis metais sem citações na retomada e prévia", async ({ page, request }, testInfo) => {
  test.setTimeout(120_000);
  const erros: string[] = []; page.on("pageerror", erro => erros.push(erro.message));
  const { email, inventario } = await preparar(request);
  const { entradas, esperado } = referenciaMetais;
  await iniciar(page, email);
  await dadosErosao(page);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Cenário bibliográfico CONTASOL/IPE556");
  await page.getByLabel("Cultura", { exact: true }).selectOption("spring-wheat");
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await expect(page.getByRole("checkbox", { name: "A produção informada corresponde à massa fresca colhida", exact: true })).toHaveCount(0);
  await page.getByRole("region", { name: "Fatores de produção", exact: true }).getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check();
  await page.getByRole("checkbox", { name: "Personalizar matéria seca", exact: true }).check();
  await page.getByLabel("Fração de matéria seca", { exact: true }).fill("0,85");
  await selecionarGrupoAmbiental(page, "Metais");
  await selecionarParametroAmbiental(page, "anoReferencia");
  await page.getByLabel("Ano de referência dos metais", { exact: true }).fill("2026");
  await page.getByRole("checkbox", { name: "Confirmo que os totais informados representam o ano de referência", exact: true }).check();
  const colheita = page.locator(".mt-parameter-editor");
  for (const [metal, valor] of Object.entries(entradas.colheita)) {
    await selecionarParametroAmbiental(page, `teoresColheita.valores.${metal}`);
    await colheita.getByLabel(`Teor de ${metal[0].toUpperCase() + metal.slice(1)} (mg/kg MS)`, { exact: true }).fill(valor); }
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const mineral = page.getByRole("region", { name: "Entrada 1", exact: true });
  await mineral.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await mineral.getByLabel("Nome do produto", { exact: true }).fill("Nitrato CONTASOL 27% N");
  await abrirDetalheInsumo(mineral, "Composição do produto");
  await mineral.getByLabel("Grupo do fertilizante", { exact: true }).selectOption("AMMONIUM_NITRATE_AN");
  await mineral.getByLabel("N (%)", { exact: true }).fill("27");
  await mineral.getByLabel("P₂O₅ (%)", { exact: true }).fill("0");
  await mineral.getByLabel("K₂O (%)", { exact: true }).fill("0");
  await mineral.getByLabel("Quantidade", { exact: true }).fill("300");
  await abrirDetalheInsumo(mineral, "Teores de metais");
  await mineral.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  for (const [metal, valor] of Object.entries(entradas.mineral))
    await mineral.getByLabel(`Teor de ${metal[0].toUpperCase() + metal.slice(1)} (mg/kg de produto)`, { exact: true }).fill(valor);
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const organico = page.getByRole("region", { name: "Entrada 2", exact: true });
  await organico.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_ORGANICO");
  await organico.getByLabel("Nome do produto", { exact: true }).fill("Esterco bovino CONTASOL");
  await abrirDetalheInsumo(organico, "Composição do produto");
  await organico.getByLabel("Grupo animal", { exact: true }).selectOption("CATTLE");
  await organico.getByLabel("Tipo de esterco", { exact: true }).selectOption("STAPLE_MANURE");
  await organico.getByLabel("Unidade de quantidade", { exact: true }).selectOption("t/ha");
  await organico.getByLabel("Quantidade", { exact: true }).fill("25");
  await abrirDetalheInsumo(organico, "Teores de metais");
  await organico.getByRole("button", { name: "Informar teores manualmente", exact: true }).click();
  const analise = organico.getByRole("region", { name: "Teores de metais da entrada", exact: true });
  await analise.getByRole("combobox", { name: "Unidade dos teores", exact: true }).selectOption("mg/kg MS");
  await analise.getByRole("combobox", { name: "Unidade da fração", exact: true }).selectOption("%");
  await analise.getByLabel("Fração de matéria seca da entrada", { exact: true }).fill("20");
  for (const [metal, valor] of Object.entries(entradas.organico))
    await analise.getByLabel(`Teor de ${metal[0].toUpperCase() + metal.slice(1)} (mg/kg MS)`, { exact: true }).fill(valor);
  await expect(page.getByRole("status").filter({ hasText: /^Salvo no servidor$/ })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await analise.screenshot({ path: testInfo.outputPath(`bibliografia-formulario-${testInfo.project.name}.png`) });
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Metais");
  await selecionarParametroAmbiental(page, "teoresColheita.valores.cd");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await page.getByRole("region", { name: "Fatores de produção", exact: true }).getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check();
  await page.getByRole("checkbox", { name: "Personalizar matéria seca", exact: true }).check();
  await expect(page.getByLabel("Fração de matéria seca", { exact: true })).toHaveValue("0,85");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "2. Fertilização de base", exact: true }).click();
  const resposta = page.waitForResponse(r => new URL(r.url()).pathname === `/api/trabalho/revisoes/${inventario.revisao.id}/previa` && r.request().method() === "GET");
  await verResultados(page);
  const previa: PreviaRevisao = await (await resposta).json();
  const calculo = previa.motores.find(m => m.motor === "METAIS_PESADOS" && m.cicloNumero === 1)?.snapshotAtual?.resultado;
  const resultado = page.getByRole("article", { name: /^Metais pesados · Ciclo 1 · Atual$/ });
  await resultado.getByText("Detalhes técnicos", { exact: true }).click();
  for (const [titulo, campo, unidade] of [
    ["Erosão para água superficial", "erosaoAguaSuperficialKgTalhaoAno", "kg/ano"],
    ["Saldo no solo agrícola", "soloAgricolaKgTalhaoAno", "kg/ano"],
    ["Retirada pela colheita", "retiradaColheitaMgHaAno", "mg/ha/ano"],
  ]) {
    const tabela = resultado.getByRole("region", { name: titulo, exact: true });
    for (const [metal, valor] of Object.entries(esperado[campo])) {
      const linha = tabela.locator("dl > div").filter({ has: page.getByText(metal[0].toUpperCase() + metal.slice(1), { exact: true }) });
      // A resposta da prévia preserva seis casas e a tabela usa duas, com notação científica abaixo de 0,01.
      const numero = Number(valor);
      expect(calculo).toHaveProperty([campo, metal], numero);
      const exibido = numero.toLocaleString("pt-BR", { notation: numero !== 0 && Math.abs(numero) < 0.01 ? "scientific" : "standard",
        minimumFractionDigits: 2, maximumFractionDigits: 2 }).replace("E", " × 10^");
      await expect(linha.locator("dd")).toHaveText(`${exibido} ${unidade}`);
    }
  }
  await resultado.getByText("Contribuições de metais incluídas nos totais", { exact: true }).click();
  await expect(resultado.getByRole("region", { name: "Contribuições por substância e compartimento", exact: true }).locator("dt")).toHaveCount(12);
  await resultado.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(resultado).not.toContainText("Fonte pendente");
  await expect(page.getByRole("article", { name: /^Fósforo para água superficial · Ciclo 1 · Atual$/ })).toContainText("0,41 kg P/ano");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await resultado.screenshot({ path: testInfo.outputPath(`bibliografia-resultado-${testInfo.project.name}.png`) });
  expect(erros).toEqual([]);
});

for (const negativo of [false, true]) {
  test(`edita, retoma e consulta fósforo e metais com saldo ${negativo ? "negativo" : "válido"}`, async ({ page, request }, testInfo) => {
    const erros: string[] = []; page.on("pageerror", erro => erros.push(erro.message));
    const { email } = await preparar(request);
    await iniciar(page, email); await dadosMetais(page, negativo);
    if (!negativo) {
      const analise = page.getByRole("region", { name: "Teores de metais da entrada", exact: true });
      await analise.getByRole("combobox", { name: "Unidade dos teores", exact: true }).selectOption("mg/kg MS");
      await page.getByRole("button", { name: "Manter teores em mg/kg MS", exact: true }).click();
      // A unidade deve poder ser escolhida antes de preencher o valor.
      await analise.getByRole("combobox", { name: "Unidade da fração", exact: true }).selectOption("%");
      await expect(analise.getByRole("combobox", { name: "Unidade da fração", exact: true })).toHaveValue("%");
      await analise.getByLabel("Fração de matéria seca da entrada", { exact: true }).fill("50");
      await analise.getByLabel("Teor de Cd (mg/kg MS)", { exact: true }).fill("2");
      // 2000 kg × 50% × 2 mg/kg MS preserva os mesmos 2000 mg de Cd.
      await expect(page.getByRole("status").filter({ hasText: /^Salvo no servidor$/ })).toBeVisible();
    }
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    await page.getByRole("region", { name: "Teores de metais da entrada", exact: true }).screenshot({ path: testInfo.outputPath(`teores-${testInfo.project.name}.png`) });
    await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
    await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
    await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
    await selecionarGrupoAmbiental(page, "Erosão e fósforo");
    await expect(page.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true })).toHaveValue("1000,00");
    await selecionarGrupoAmbiental(page, "Metais");
    await selecionarParametroAmbiental(page, "teoresColheita.valores.cd");
    await selecionarGrupoAmbiental(page, "Erosão e fósforo");
    await page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true }).screenshot({ path: testInfo.outputPath(`erosao-${testInfo.project.name}.png`) });
    await verResultados(page);
    const p = page.getByRole("article", { name: /^Fósforo para água superficial · Ciclo 1 · Atual$/ });
    await expect(p).toContainText("0,41 kg P/ano");
    await expect(p).toContainText("Direção: saída para água superficial");
    const m = page.getByRole("article", { name: negativo ? /^Metais pesados · Ciclo 1 · Com erro$/ : /^Metais pesados · Ciclo 1 · Atual$/ });
    await m.getByText("Detalhes técnicos", { exact: true }).click();
    await expect(m).toContainText(negativo ? "-1,00 × 10^-3 kg/ano" : "1,70 × 10^-3 kg/ano");
    await expect(m).toContainText("Retirada pela colheita");
    await expect(m).toContainText("3,24 × 10^-4 kg/ano");
    if (negativo) {
      await expect(m).toContainText("Nenhuma contribuição de metais é publicada");
      await expect(m.getByRole("region", { name: "Contribuições por substância e compartimento", exact: true })).toHaveCount(0);
    }
    if (!negativo) {
      await m.getByText("Contribuições de metais incluídas nos totais", { exact: true }).click();
      await expect(m.getByRole("region", { name: "Contribuições por substância e compartimento", exact: true }).locator("dt")).toHaveCount(12);
    }
    await m.getByText("Origem e aplicações do resultado", { exact: true }).click();
    await expect(m).toContainText("SP 35% / MG 65%");
    await expect(m.getByText("Quantidade original: 1000,00 kg/ha", { exact: true })).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    await m.screenshot({ path: testInfo.outputPath(`metais-${negativo ? "negativo" : "valido"}-${testInfo.project.name}.png`) });
    expect(erros).toEqual([]);
  });
}

test("troca a fonte de erosão sem rateio e consulta fósforo por Talhão", async ({ page, request }, testInfo) => {
  const { email, token, inventario } = await preparar(request, true);
  // Um Ciclo avulso existente permite comparar os dois Talhões no mesmo cálculo.
  await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  await iniciar(page, email, true); await dadosErosao(page);
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  for (const nome of ["Norte", "Sul"]) {
    await page.getByRole("checkbox", { name: nome, exact: true }).check();
    await page.getByLabel(`Área do Ciclo em ${nome}`, { exact: true }).fill("1");
  }
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  await page.getByLabel("Fonte territorial da erosão", { exact: true }).selectOption("DISTRIBUIDA");
  await expect(page.getByRole("dialog", { name: "Trocar fonte da erosão" })).toBeVisible();
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  for (const [nome, valor] of [["Norte", "1000"], ["Sul", "2000"]]) {
    const recorte = page.getByRole("region", { name: `Erosão em ${nome}`, exact: true });
    await selecionarGrupoAmbiental(page, "Erosão e fósforo");
    await page.getByRole("navigation", { name: "Talhões da erosão" }).getByRole("button", { name: new RegExp(`^${nome}`) }).click();
    await recorte.getByRole("checkbox", { name: "Usar fatores personalizados", exact: true }).check();
    await recorte.getByRole("checkbox", { name: "Personalizar Solo erodido medido", exact: true }).check();
    await expect(recorte.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true })).toHaveValue("");
    await recorte.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true }).fill(valor);
  }
  await expect(page.getByRole("status").filter({ hasText: /^Salvo no servidor$/ })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await verResultados(page);
  const resultado = page.getByRole("article", { name: /^Fósforo para água superficial · Ciclo 1 · Atual$/ });
  await expect(resultado).toContainText("0,61 kg P/ano");
  await resultado.getByText("Resultados por recorte", { exact: true }).click();
  await expect(resultado).toContainText("Resultado do Talhão Norte");
  await expect(resultado).toContainText("Resultado do Talhão Sul");
  await expect(resultado).toContainText("0,20 kg P/ano");
  await expect(resultado).toContainText("0,41 kg P/ano");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await resultado.screenshot({ path: testInfo.outputPath(`fosforo-territorial-${testInfo.project.name}.png`) });
});



test("usa e retoma fatores regionais automaticamente com metais pendentes por falta de teores", async ({ page, request }, testInfo) => {
  const { email } = await preparar(request, false, "MESORREGIAO:AGRESTE ALAGOANO");
  await iniciar(page, email);
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  const form = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  await expect(page.getByRole("status").filter({ hasText: /^Salvo no servidor$/ })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await expect(form).toContainText("Referências automáticas da Revisão");
  await verResultados(page);
  const p = page.getByRole("article", { name: /^Fósforo para água superficial · Ciclo 1 · Atual$/ });
  await expect(p).toContainText("0,10 kg P/ano");
  await p.getByText("Origem e aplicações do resultado", { exact: true }).click();
  await expect(p).toContainText("fatores-regionais-br.csv");
  await expect(page.getByRole("article", { name: /^Metais pesados · Ciclo 1 · Pendente$/ })).toContainText("teores");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await p.screenshot({ path: testInfo.outputPath(`fosforo-regional-${testInfo.project.name}.png`) });
});
