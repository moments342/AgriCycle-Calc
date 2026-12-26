import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { readFile, mkdir } from "node:fs/promises";
import { resolve } from "node:path";
import { executarAcaoInventario } from "./percurso";

test.use({ hasTouch: true });

test("Administrador consulta resultados e Revisões, baixa entregas e deixa auditoria", async ({ page, request }, info) => {
  const nome = `Entrega supervisionada ${randomUUID()}`;
  const f = await preparar(request, nome);
  await concluir(request, f.token, f.inventario.revisao.id);
  const oficial = await prepararEntrega(request, f.token, f.inventario.revisao.id);
  await post(request, `/api/trabalho/inventarios/${f.inventario.id}/exportacoes`, { revisaoId: oficial.revisao.id, versaoEsperada: oficial.revisao.versao, chaveIdempotente: randomUUID() }, f.token);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill("admin@agricycle.local");
  await page.getByLabel("Senha", { exact: true }).fill("AdminP03!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, `${nome}`);
  await executarAcaoInventario(page, "Histórico de Revisões");
  await page.getByRole("button", { name: "Consultar Revisão 1", exact: true }).click();
  await page.getByRole("button", { name: "Resultados", exact: true }).click();
  await expect(page.getByRole("button", { name: "Recalcular Ciclo 1", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByRole("button", { name: "Baixar PDF da Revisão 1", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Gerar exportação", exact: true })).toHaveCount(0);
  for (const tipo of ["PDF", "ICV"]) {
    const evento = page.waitForEvent("download");
    await page.getByRole("button", { name: `Baixar ${tipo} da Revisão 1`, exact: true }).click();
    const arquivo = await evento;
    expect(arquivo.suggestedFilename()).toMatch(tipo === "PDF" ? /\.pdf$/ : /\.zip$/);
    expect(await arquivo.failure()).toBeNull();
  }
  await page.screenshot({ path: info.outputPath("entregas-administrador.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Histórico do Projeto", exact: true }).click();
  await page.getByLabel("Buscar no histórico", { exact: true }).fill("Arquivo baixado");
  await expect(page.locator(".mt-audit-event")).toHaveCount(2);
  const eventos = await get(request, `/api/trabalho/projetos/${f.inventario.projetoId}/auditoria`, f.token);
  expect(eventos.filter((e: { acao: string }) => e.acao === "BAIXAR_EXPORTACAO").map((e: { dados: { tipo: string } }) => e.dados.tipo).sort()).toEqual(["ICV", "PDF"]);
});

const backend = "http://127.0.0.1:18081";
async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const r = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
}
async function preparar(request: APIRequestContext, nome = "Safra Revisões") {
  const email = `revisao-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente Revisões", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temp = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temp.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Revisões", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda Revisões", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome, dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "7.1", fonte: "Laudo" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}
async function entrar(page: Page, email: string) {
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra Revisões");
}
async function get(request: APIRequestContext, path: string, token: string) {
  const r = await request.get(`${backend}${path}`, { headers: { Authorization: `Bearer ${token}` } });
  expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
}
async function concluir(request: APIRequestContext, token: string, revisaoId: string) {
  const ciclo = await post(request, `/api/trabalho/revisoes/${revisaoId}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const teores = (valor: string, unidade: string) => ({ unidade, fonte: "Fixture sintética", valores: Object.fromEntries(["cd", "cu", "pb", "cr", "hg", "as"].map(m => [m, valor])) });
  const medidas = [
    ["irrigacaoMmAno", "0", "mm/ano"], ["profundidadeRaizM", "1", "m"], ["nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"],
    ["nitrogenioPastejoCppKgN", "0", "kg N"], ["nitrogenioPastejoSoKgN", "0", "kg N"], ["fracaoResiduosRemovida", "0", "fracao"],
    ["fracaoAreaRenovadaAnualmente", "1", "fracao"], ["perdaCarbonoSoloTC", "0", "t C"], ["relacaoCnMateriaOrganicaSolo", "15", "C/N"], ["areaSoloOrganicoHa", "0", "ha"],
  ];
  const documento = { ...ciclo.documento, nome: "Milho anual", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    contextoAmbiental: { baseProducao: "MASSA_FRESCA", tipoSoloOrganico: "SELECT", ...Object.fromEntries(medidas.map(([k,v,u]) => [k, medida(v,u)])),
      origens: Object.fromEntries(["baseProducao", "tipoSoloOrganico", ...medidas.map(m => m[0])].map(k => [k, "Fixture sintética"])) },
    queima: { modo: "CONSOLIDADA", recortes: [], consolidada: { id: randomUUID(), declaracao: "NAO_OCORREU", fonte: "Registro sintético" } },
    contextoCarbono: { lucBrluc: { taxa: medida("0", "tCO2/ha/ano"), fonteLuc: "BRLUC sintético", periodoBrluc: "2026", produtoAgricola: "Milho", geografiaBrluc: "Mato Grosso" } },
    erosao: { modo: "CONSOLIDADA", recortes: [], consolidada: { soloErodidoMedidoKgHaAno: medida("1000", "kg solo/ha/ano"), origens: { soloErodidoMedidoKgHaAno: "Fixture anual" } } },
    metais: { anoReferencia: "2026", baseAnualConfirmada: true, fontePeriodo: "Ano civil completo", teoresColheita: teores("0", "mg/kg MS") },
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] },
      entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" }, metais: { teores: teores("1", "mg/kg produto") } }] }],
  };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` }, data: { documento, versaoEsperada: 1, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  return post(request, `/api/trabalho/ciclos/${ciclo.id}/conclusao`, { versaoEsperada: 2, revisaoVersaoEsperada: 3, chaveIdempotente: randomUUID() }, token);
}

async function prepararEntrega(request: APIRequestContext, token: string, revisaoId: string) {
  const path = `/api/trabalho/revisoes/${revisaoId}`;
  const pronta = await get(request, `${path}/prontidao`, token);
  expect(pronta.preparacaoCompleta).toBeTruthy();
  expect(pronta.pendenciasEntrega).toHaveLength(0);
  return post(request, `${path}/finalizacao`, { versaoEsperada: pronta.revisaoVersao, versoesCiclos: pronta.versoesCiclos, chaveIdempotente: randomUUID() }, token);
}

test("gera dupla PDF e ICV, baixa arquivos reais e preserva histórico após recorte", async ({ page, request }, info) => {
  const f = await preparar(request); await concluir(request, f.token, f.inventario.revisao.id);
  await prepararEntrega(request, f.token, f.inventario.revisao.id);
  await entrar(page, f.email);
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Centro de exportações" })).toBeVisible();
  await page.getByRole("button", { name: "Gerar exportação", exact: true }).click();
  await expect(page.getByText("Exportação gerada. Os arquivos estão disponíveis no histórico abaixo.")).toBeVisible();
  for (const tipo of ["PDF", "ICV"] as const) {
    const evento = page.waitForEvent("download");
    await page.getByRole("button", { name: `Baixar ${tipo} da Revisão 1`, exact: true }).click();
    const download = await evento;
    expect(download.suggestedFilename()).toMatch(tipo === "PDF" ? /\.pdf$/ : /\.zip$/);
    const path = info.outputPath(`entrega.${tipo === "PDF" ? "pdf" : "zip"}`); await download.saveAs(path);
    const bytes = await readFile(path);
    expect(bytes.subarray(0, tipo === "PDF" ? 5 : 2).toString()).toBe(tipo === "PDF" ? "%PDF-" : "PK");
  }
  const center = page.getByRole("region", { name: "Centro de exportações" });
  const checkbox = await center.getByRole("checkbox").first().boundingBox();
  expect(checkbox?.width).toBe(20); expect(checkbox?.height).toBe(20);
  await page.evaluate(() => window.scrollTo(0, 0));
  const pasta = resolve("../.impeccable/review"); await mkdir(pasta, { recursive: true });
  await page.screenshot({ path: resolve(pasta, `exportacoes-${info.project.name}.png`), fullPage: true });
  await center.screenshot({ path: resolve(pasta, `exportacoes-painel-${info.project.name}.png`) });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await expect(page.locator('#exportacao-escopo option[value="TALHAO"]')).toBeDisabled();
  await page.getByLabel("Escopo", { exact: true }).selectOption("CULTURA");
  await page.getByLabel("Cultura para exportar").selectOption("maize");
  await expect(page.getByLabel("Método de qualidade dos dados", { exact: true })).toHaveCount(0);
  await page.getByRole("checkbox", { name: "Metodologia e referências", exact: true }).uncheck();
  await page.getByRole("button", { name: "Gerar exportação", exact: true }).click();
  await expect(page.getByRole("button", { name: "Baixar PDF da Revisão 1", exact: true })).toHaveCount(2);
  await expect(page.locator(".mt-export-history li").first()).toContainText("Milho");
  await page.reload();
  await expect(page.getByRole("heading", { name: "Centro de exportações", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Baixar ICV da Revisão 1", exact: true })).toHaveCount(2);
});

test("rascunho dispensa os formulários de preparação manual da exportação", async ({ page, request }, info) => {
  const f = await preparar(request); await entrar(page, f.email);
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByRole("button", { name: "Gerar exportação", exact: true })).toBeDisabled();
  await expect(page.getByText("Finalize o Inventário para liberar as exportações desta Revisão.")).toBeVisible();
  await expect(page.getByLabel("Identificação do conjunto de dados", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("group", { name: "Metadados do Inventário", exact: true })).toHaveCount(0);
  await expect(page.getByRole("group", { name: "Fluxo de referência", exact: true })).toHaveCount(0);
  await expect(page.getByRole("region", { name: "Preparação das entregas" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Salvar fluxo de referência", exact: true })).toHaveCount(0);
  const salvo = await get(request, `/api/trabalho/revisoes/${f.inventario.revisao.id}/preparacao-entrega`, f.token);
  expect(salvo.preparacaoCompleta).toBeTruthy();
  expect(salvo.campos).toHaveLength(0);
  expect(salvo.dados.metadados).toBeUndefined();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Centro de exportações" }).screenshot({ path: info.outputPath("exportacao-sem-formularios.png") });
});

test("histórico preserva downloads e orienta gerar somente na Revisão oficial atual", async ({ page, request }, info) => {
  const f = await preparar(request); await concluir(request, f.token, f.inventario.revisao.id);
  const primeira = await prepararEntrega(request, f.token, f.inventario.revisao.id);
  const inventarioPath = `/api/trabalho/inventarios/${f.inventario.id}`;
  await post(request, `${inventarioPath}/exportacoes`, { revisaoId: primeira.revisao.id, versaoEsperada: primeira.revisao.versao, chaveIdempotente: randomUUID(), modulos: ["IDENTIFICACAO"] }, f.token);
  const inventario = await get(request, inventarioPath, f.token);
  const nova = await post(request, `${inventarioPath}/revisoes`, { versaoEsperada: inventario.versao, origemRevisaoId: primeira.revisao.id, chaveIdempotente: randomUUID() }, f.token);
  const path = `/api/trabalho/revisoes/${nova.revisao.id}`;
  const { ciclos } = await get(request, `${path}/ciclos`, f.token);
  const revisao = await get(request, path, f.token);
  await post(request, `/api/trabalho/ciclos/${ciclos[0].id}/conclusao`, { versaoEsperada: ciclos[0].versao, revisaoVersaoEsperada: revisao.versao, chaveIdempotente: randomUUID() }, f.token);
  await prepararEntrega(request, f.token, nova.revisao.id);
  await entrar(page, f.email);
  await executarAcaoInventario(page, "Histórico de Revisões");
  await page.getByRole("button", { name: "Consultar Revisão 1", exact: true }).click();
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.locator(".mt-export-pending details")).toHaveCount(0);
  await expect(page.locator(".mt-export-pending > p")).toHaveText("Selecione a Revisão oficial atual do Inventário para gerar outra entrega. Os downloads históricos continuam disponíveis.");
  await expect(page.getByRole("button", { name: "Gerar exportação", exact: true })).toBeDisabled();
  await expect(page.getByRole("button", { name: "Baixar PDF da Revisão 1", exact: true })).toBeEnabled();
  const pasta = resolve("../.impeccable/review"); await mkdir(pasta, { recursive: true });
  await page.getByRole("region", { name: "Centro de exportações" }).screenshot({ path: resolve(pasta, `exportacoes-historica-${info.project.name}.png`) });
});
