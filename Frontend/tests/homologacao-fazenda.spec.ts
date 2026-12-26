import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { createHash, randomUUID } from "node:crypto";
import { readFileSync } from "node:fs";
import { readFile, writeFile } from "node:fs/promises";
import { abrirAplicacao, abrirInventarioPelaFazenda, executarAcaoInventario, selecionarGrupoAmbiental } from "./percurso";
import { backend } from "./insumos-fixture";

type Perfil = {
  id: string; talhao: string; estacao: string; areaHa: number; inicio: string; fim: string;
  entradas: Record<string, string | number>; saidas: Record<string, number>;
};
const dados = (arquivo: string) => JSON.parse(readFileSync(new URL("../../Backend/src/test/resources/" + arquivo, import.meta.url), "utf8"));
const perfis: Perfil[] = dados("icvcalc-integrado/ciclos.json");
const botao = (page: Page, name: string) => page.getByRole("button", { name, exact: true });
const comando = (versaoEsperada: number) => ({ versaoEsperada, chaveIdempotente: randomUUID() });

function preencher(perfil: Perfil, talhaoId: string) {
  const modelo = dados("percurso-simplificado-66.json");
  const calc = (endereco: string) => String(perfil.entradas["BR - Calc!" + endereco]);
  const ambiente = modelo.contextoAmbiental;
  ambiente.personalizacaoNitrogenio.ativo = true;
  for (const [campo, celula] of Object.entries({
    irrigacaoMmAno: "D65", profundidadeRaizM: "F67", nitrogenioAbsorvidoCulturaKgNHa: "F70",
    fracaoResiduosRemovida: "E119", fracaoAreaRenovadaAnualmente: "E133", perdaCarbonoSoloTC: "E111",
    relacaoCnMateriaOrganicaSolo: "E112",
  })) ambiente[campo].valor = calc(celula);
  modelo.queima.consolidada.id = randomUUID();
  const luc = modelo.contextoCarbono.lucBrluc;
  luc.taxa.valor = perfil.id === "soja-verao" ? "" : calc("D227");
  modelo.erosao.consolidada.soloErodidoMedidoKgHaAno.valor = calc("D173");
  modelo.metais.anoReferencia = "2023/2024";
  const etapa = modelo.etapas[0], entrada = etapa.entradas[0];
  entrada.id = randomUUID();
  // A primeira dose ficará para o Assistente informar na tela.
  entrada.quantidade.valor = perfil.id === "soja-verao" ? "" : String(perfil.entradas[" Input Data!G415"]);
  entrada.metais.teores.valores = { cd: "0.03", cu: "3.94", pb: "0.72", cr: "1.31", hg: calc("I898"), as: calc("J898") };
  return {
    culturaCodigo: calc("E116").toLowerCase(), dataInicial: perfil.inicio, dataFinal: perfil.fim,
    contextoAmbiental: ambiente, contextoCarbono: modelo.contextoCarbono, queima: modelo.queima,
    erosao: modelo.erosao, metais: modelo.metais,
    etapas: [{ ...etapa, id: randomUUID(), fonte: { modo: "DISTRIBUIDA", talhaoIds: [talhaoId] },
      entradas: [], recortes: [{ talhaoId, declaracao: "INFORMADO", entradas: [entrada] }] }],
  };
}

async function preparar(request: APIRequestContext) {
  const email = `fazenda-${randomUUID()}@agricycle.local`;
  async function enviar(caminho: string, data: unknown, token?: string, method = "POST") {
    const r = await request.fetch(backend + "/api/" + caminho, {
      method, data, headers: token ? { Authorization: "Bearer " + token } : {},
    });
    if (!r.ok()) throw new Error(`${method} ${caminho} (${r.status()}): ${await r.text()}`);
    return r.json();
  }
  const admin = await enviar("autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await enviar("admin/usuarios", { nome: "Assistente da Fazenda Modelo", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temp = await enviar("autenticacao/entrar", { email, senha: "Temporaria123!" });
  await enviar("autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temp.token);
  const { token } = await enviar("autenticacao/entrar", { email, senha: "Definitiva123!" });
  const post = (path: string, data: unknown) => enviar("trabalho/" + path, data, token);
  const ler = async (path: string) => {
    const resposta = await request.get(backend + "/api/trabalho/" + path, { headers: { Authorization: "Bearer " + token } });
    expect(resposta.ok()).toBeTruthy();
    return resposta;
  };
  const projeto = await post("projetos", { nome: "Safra modelo", ...comando(0) });
  const areas = new Map(perfis.map(p => [p.talhao, String(p.areaHa)]));
  const fazenda = await post(`projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda Modelo", areaTotal: "10", areaProdutiva: "7", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: Array.from(areas, ([nome, area]) => ({ nome, area })), ...comando(1),
  });
  const talhoes: { nome: string; id: string }[] = fazenda.talhoes;
  const inventario = await post(`fazendas/${fazenda.id}/inventarios`, {
    nome: "Soja e milho em três talhões", dataInicial: "2023-07-01", dataFinal: "2024-06-30",
    modoTerritorial: "COM_TALHOES", talhaoIds: talhoes.map(t => t.id), condicaoClimatica: "WARM", ...comando(1),
  });
  const caminho = "revisoes/" + inventario.revisao.id;
  const ciclos = [];
  for (const perfil of perfis) {
    const talhaoId = talhoes.find(t => t.nome === perfil.talhao)!.id;
    const revisao = await (await ler(caminho)).json();
    const ciclo = await post(caminho + "/ciclos", { talhaoId, estacao: perfil.estacao, ...comando(revisao.versao) });
    const documento = { ...ciclo.documento, ...preencher(perfil, talhaoId) };
    documento.safra.produtividade = { ...documento.safra.produtividade, valor: String(perfil.entradas[" Input Data!G14"]), unidade: "kg/ha" };
    const salvo = await enviar("trabalho/ciclos/" + ciclo.id + "/documento", {
      documento, sessaoEdicao: randomUUID(), ...comando(ciclo.versao),
    }, token, "PUT");
    ciclos.push({ perfil, nome: salvo.documento.nome, numero: salvo.numero, id: salvo.id });
  }
  return { email, inventario, ciclos, talhoes, previa: () => ler(caminho + "/previa") };
}

test("retoma e corrige o campo certo nos quatro ciclos, com prévia por ciclo e por inventário", async ({ page, request }, info) => {
  if (info.project.name === "desktop") await page.setViewportSize({ width: 1366, height: 768 });
  const f = await preparar(request);
  const ciclo = f.ciclos.find(c => c.perfil.id === "soja-verao")!;
  const largura = () => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await botao(page, "Entrar").click();
  await abrirInventarioPelaFazenda(page, f.inventario.nome, "Visão geral");
  await expect(botao(page, "Continuar " + ciclo.nome)).toBeVisible();
  await botao(page, "Retomar Ciclo 2 · Ciclo de inverno Norte").click();
  await botao(page, "Perfil produtivo").click();
  const unidade = page.getByLabel("Unidade de produtividade do talhão", { exact: true });
  await unidade.selectOption("t/ha");
  const dialogo = page.getByRole("dialog", { name: "Trocar unidade" });
  await expect(dialogo).toContainText("Produção de 13 t");
  await expect(dialogo).toContainText("Produção de 13.000 t");
  await page.screenshot({ path: info.outputPath("produtividade.png") });
  await dialogo.getByRole("button", { name: "Cancelar", exact: true }).click();
  await expect(unidade).toHaveValue("kg/ha");
  await botao(page, "Voltar aos Ciclos").click();
  await botao(page, "Visão geral").click();
  await page.locator(".vg-pendencias summary").click();
  const lista = page.getByRole("region", { name: "Pendências do Ciclo " + ciclo.numero });
  await expect(lista).toContainText("Informe a quantidade");
  expect(await largura()).toBeTruthy();
  await page.screenshot({ path: info.outputPath("painel-pendencias.png"), fullPage: true });
  await lista.getByRole("button", { name: /^Corrigir / }).first().click();
  const dose = page.getByLabel("Quantidade", { exact: true });
  await expect(dose).toBeFocused();
  await expect(dose).toHaveValue("");
  await botao(page, "Perfil produtivo").click();
  await expect(page.getByLabel("Cultura", { exact: true })).toBeInViewport();
  console.log("Posição do campo Cultura", await page.getByLabel("Cultura", { exact: true }).evaluate(e => e.getBoundingClientRect().top));
  await page.screenshot({ path: info.outputPath("perfil.png") });
  await botao(page, "Ver resultados").click();
  const seletor = page.locator(".mt-preview-filters select").first();
  await expect(seletor).toHaveValue(ciclo.id);
  await expect(page.getByRole("article", { name: /Ciclo 1 · 11 cálculos pendentes/ })).toHaveCount(1);
  await page.reload();
  await expect(seletor).toHaveValue(ciclo.id);
  await botao(page, "Ver inventário inteiro").click();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 2 · Atual" })).toBeVisible();
  await expect(page.getByText("CO₂ emitido para o ar", { exact: true }).first()).toBeVisible();
  await expect(page.getByText("CO₂ removido do ar", { exact: true }).first()).toBeVisible();
  expect(await largura()).toBeTruthy();
  await page.screenshot({ path: info.outputPath("previa-inteira.png"), fullPage: false });
  console.log("Altura da prévia", await page.evaluate(() => document.documentElement.scrollHeight));
  const filtro = page.getByRole("checkbox", { name: "Mostrar apenas pendências" });
  await filtro.check();
  await expect(page.locator(".mt-preview-calculation")).toHaveCount(1);
  await page.screenshot({ path: info.outputPath("so-pendencias.png"), fullPage: true });
  await botao(page, "Corrigir Ciclo " + ciclo.numero).click();
  await expect(dose).toBeFocused();
  await dose.fill(String(ciclo.perfil.entradas[" Input Data!G415"]));
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await botao(page, "Ver resultados").click();
  await expect(seletor).toHaveValue(ciclo.id);
  await botao(page, "Voltar aos Talhões").click();
  await botao(page, "Visão geral").click();
  await botao(page, "Conferir pendências").click();
  await page.getByRole("dialog").getByRole("button", { name: "Ver cálculos pendentes" }).click();
  await expect(filtro).toBeChecked();
  await botao(page, "Corrigir Mudança de uso da terra do Ciclo " + ciclo.numero).click();
  const taxa = page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true });
  await expect(taxa).toBeFocused();
  await taxa.fill(String(ciclo.perfil.entradas["BR - Calc!D227"]).replace(".", ","));
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await botao(page, "Voltar aos Ciclos").click();
  await botao(page, "Visão geral").click();
  await expect(botao(page, "Finalizar inventário")).toBeVisible();
  await botao(page, `Retomar Ciclo ${ciclo.numero} · ${ciclo.nome}`).click();
  await expect(taxa).toBeVisible();
});

test("fazenda com três talhões e quatro ciclos", { tag: "@homologacao" }, async ({ page, request }, info) => {
  test.setTimeout(180_000);
  page.setDefaultTimeout(15_000);
  const f = await preparar(request);
  async function verResultados(numero: number) {
    await botao(page, "Revisão do Ciclo").click();
    await botao(page, "Ver resultados").click();
    await expect(page.getByRole("article", { name: `Amônia · Ciclo ${numero} · Atual`, exact: true })).toBeVisible();
  }
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await botao(page, "Entrar").click();
  await abrirInventarioPelaFazenda(page, f.inventario.nome);
  for (const ciclo of f.ciclos) {
    await botao(page, "Retomar " + ciclo.nome).click();
    if (ciclo.perfil.id === "soja-verao") {
      await botao(page, "Insumos agrícolas").click();
      await botao(page, "1. Adubação").click();
      const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
      await abrirAplicacao(entrada);
      const dose = entrada.getByLabel("Quantidade", { exact: true });
      await expect(dose).toHaveValue("");
      await dose.fill(String(ciclo.perfil.entradas[" Input Data!G415"]));
      await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
    }
    await verResultados(ciclo.numero);
    if (ciclo.perfil.id === "soja-verao") {
      const pendente = page.getByRole("article", { name: `Mudança de uso da terra · Ciclo ${ciclo.numero} · Pendente` });
      await expect(pendente).toContainText("Informe a taxa externa anual");
      expect((await (await f.previa()).json()).bloqueiosPublicacao).toContain("MOTORES_PENDENTES");
      await botao(page, "Voltar aos Talhões").click();
      await expect(botao(page, "Reabrir Ciclo " + ciclo.numero)).toHaveCount(0);
      await botao(page, "Retomar " + ciclo.nome).click();
      await botao(page, "Parâmetros ambientais").click();
      await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
      await page.getByLabel("Taxa anual de LUC (tCO₂/ha/ano)", { exact: true }).fill(String(ciclo.perfil.entradas["BR - Calc!D227"]).replace(".", ","));
      await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
      await verResultados(ciclo.numero);
      await expect(page.getByRole("article", { name: `Mudança de uso da terra · Ciclo ${ciclo.numero} · Atual` })).toBeVisible();
    }
    await botao(page, "Voltar aos Talhões").click();
  }
  await botao(page, "Resultados").click();
  const previa = await f.previa();
  const { contribuicoes, bloqueiosPublicacao, subtotalValidado } = await previa.json();
  expect(bloqueiosPublicacao).toEqual([]);
  expect(contribuicoes).toHaveLength(80);
  for (const ciclo of f.ciclos) {
    const parcelas = contribuicoes.filter((c: { cicloId: string }) => c.cicloId === ciclo.id);
    expect(parcelas).toHaveLength(20);
    const amonia = parcelas.find((c: { motor: string }) => c.motor === "AMONIA");
    expect(amonia.quantidadeAbsoluta).toBeCloseTo(ciclo.perfil.saidas["BR - LCI!D796"] * ciclo.perfil.areaHa, 6);
    await expect(page.getByRole("article", { name: `Amônia · Ciclo ${ciclo.numero} · Atual`, exact: true })).toBeVisible();
  }
  const total = subtotalValidado.find((t: { codigoFluxo: string }) => t.codigoFluxo === "NH3_AR");
  expect(total.quantidadeAbsoluta).toBeCloseTo(49.005, 6);
  expect(total.normalizacoes).toEqual(expect.arrayContaining([
    expect.objectContaining({ produtoReferencia: "soybeans", areaAtividadeHa: 7, producaoRealTon: 23.375 }),
    expect.objectContaining({ produtoReferencia: "maize", areaAtividadeHa: 2, producaoRealTon: 13 }),
  ]));
  await writeFile(info.outputPath("previa.json"), await previa.body());
  await executarAcaoInventario(page, "Conferir finalização");
  await botao(page, "Confirmar finalização").click();
  await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  await botao(page, "Exportações").click();
  const selecoes = { FAZENDA: "", CULTURA: "soybeans", TALHAO: f.talhoes.find(t => t.nome === "Norte")!.id, CICLO: f.ciclos[1].id };
  for (const [escopo, id] of Object.entries(selecoes)) {
    await page.getByLabel("Escopo", { exact: true }).selectOption(escopo);
    if (escopo === "CULTURA") {
      const opcoes = page.getByLabel(/para exportar$/);
      await expect(opcoes.getByRole("option", { name: "Soja", exact: true })).toHaveAttribute("value", "soybeans");
      await expect(opcoes.getByRole("option", { name: "Milho", exact: true })).toHaveAttribute("value", "maize");
    }
    if (id) await page.getByLabel(/para exportar$/).selectOption(id);
    const evento = page.waitForResponse(r => r.request().method() === "POST" && r.url().endsWith("/exportacoes"), { timeout: 45_000 });
    await botao(page, "Gerar exportação").click();
    const resposta = await evento;
    if (!resposta.ok()) throw new Error(await resposta.text());
    const exportacao = await resposta.json();
    expect(exportacao.escopo).toBe(escopo);
    if (escopo === "CULTURA") expect(exportacao.selecaoNome).toBe("Soja");
    if (id) expect(exportacao.selecao).toBe(id);
    const item = page.getByRole("listitem").filter({ hasText: exportacao.id });
    for (const tipo of ["PDF", "ICV"]) {
      const download = page.waitForEvent("download");
      await item.getByRole("button", { name: `Baixar ${tipo} da Revisão 1`, exact: true }).click();
      const arquivo = await download;
      const destino = info.outputPath(escopo + (tipo === "PDF" ? ".pdf" : ".zip"));
      await arquivo.saveAs(destino);
      expect(createHash("sha256").update(await readFile(destino)).digest("hex")).toBe(exportacao.arquivos[tipo].sha256);
    }
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  }
  await page.screenshot({ path: info.outputPath("exportacoes.png"), fullPage: true });
});
