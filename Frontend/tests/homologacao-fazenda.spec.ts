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
  luc.taxa.valor = calc("D227");
  luc.geografiaBrluc = calc("C5");
  luc.produtoAgricola = calc("E116") === "Soybeans" ? "Soja" : "Milho";
  // Sem o período da referência externa a taxa positiva não pode entrar no inventário oficial.
  if (perfil.id !== "soja-verao") luc.periodoBrluc = "2024";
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

test("fazenda com três talhões e quatro ciclos", { tag: "@homologacao" }, async ({ page, request }, info) => {
  test.setTimeout(180_000);
  page.setDefaultTimeout(15_000);
  const f = await preparar(request);
  async function concluir(numero: number) {
    await botao(page, "Revisão e conclusão").click();
    await botao(page, "Concluir Ciclo").click();
    await botao(page, "Confirmar conclusão").click();
    await expect(page.getByRole("heading", { name: `Ciclo ${numero} concluído`, exact: true })).toBeVisible();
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
    await concluir(ciclo.numero);
    if (ciclo.perfil.id === "soja-verao") {
      const pendente = page.getByRole("article", { name: `Mudança de uso da terra · Ciclo ${ciclo.numero} · Pendente` });
      await expect(pendente).toContainText("Período de referência BRLUC");
      expect((await (await f.previa()).json()).bloqueiosPublicacao).toContain("MOTORES_PENDENTES");
      await botao(page, "Voltar aos Talhões").click();
      await botao(page, "Reabrir Ciclo " + ciclo.numero).click();
      await botao(page, "Confirmar reabertura").click();
      await botao(page, "Retomar " + ciclo.nome).click();
      await botao(page, "Parâmetros ambientais").click();
      await selecionarGrupoAmbiental(page, "Mudança de uso da terra");
      await page.getByLabel("Período de referência BRLUC", { exact: true }).fill("2024");
      await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
      await concluir(ciclo.numero);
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
