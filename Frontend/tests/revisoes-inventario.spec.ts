import { abrirAplicacao, abrirInventarioPelaFazenda, executarAcaoInventario } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { createHash, randomUUID } from "node:crypto";
import { readFile } from "node:fs/promises";

test.use({ hasTouch: true });

const backend = "http://127.0.0.1:18081";
async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const r = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
}
async function preparar(request: APIRequestContext) {
  const email = `revisao-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente Revisões", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temp = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temp.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Revisões", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda Revisões", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra Revisões", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "7.1", fonte: "Laudo" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario, fazenda };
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
async function prepararCiclo(request: APIRequestContext, token: string, revisaoId: string) {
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
  return salvo.json();
}
const botao = (page: Page, name: string) => page.getByRole("button", { name, exact: true });
async function abrirDose(page: Page) {
  await botao(page, "Retomar preenchimento do Ciclo 1").click();
  await botao(page, "Insumos agrícolas").click();
  await botao(page, "1. Adubação").click();
  await abrirAplicacao(page.getByRole("region", { name: "Entrada 1", exact: true }));
  return page.getByLabel("Quantidade", { exact: true });
}

async function baixarArquivos(page: Page, revisao: number) {
  const assinaturas: Record<string, string> = {};
  for (const tipo of ["PDF", "ICV"]) {
    const evento = page.waitForEvent("download");
    await botao(page, `Baixar ${tipo} da Revisão ${revisao}`).click();
    const bytes = await readFile(await (await evento).path());
    expect(bytes.subarray(0, tipo === "PDF" ? 5 : 2).toString()).toBe(tipo === "PDF" ? "%PDF-" : "PK");
    assinaturas[tipo] = createHash("sha256").update(bytes).digest("hex");
  }
  return assinaturas;
}

test("corrige a dose em nova revisão e preserva as entregas após alteração cadastral", { tag: "@integridade" }, async ({ page, request }) => {
  test.setTimeout(120_000);
  const f = await preparar(request);
  await prepararCiclo(request, f.token, f.inventario.revisao.id);
  await entrar(page, f.email);
  const oficial = () => get(request, `/api/trabalho/inventarios/${f.inventario.id}/resultado-oficial`, f.token);
  async function finalizarEExportar(amonia: string) {
    await executarAcaoInventario(page, "Conferir finalização");
    await botao(page, "Confirmar finalização").click();
    await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
    await expect(page.getByText(`${amonia} kg NH₃`, { exact: true })).toBeVisible();
    await botao(page, "Exportações").click();
    await botao(page, "Gerar exportação").click();
    await expect(page.getByText("Exportação gerada. Os arquivos estão disponíveis no histórico abaixo.")).toBeVisible({ timeout: 30_000 });
  }
  await finalizarEExportar("18,90");
  const original = await oficial();
  const arquivos = await baixarArquivos(page, 1);
  const caminho = `/api/trabalho/fazendas/${f.fazenda.id}`;
  const atual = await get(request, caminho, f.token);
  const arquivada = await post(request, caminho + "/arquivamento", {
    versaoEsperada: atual.versao, chaveIdempotente: randomUUID(), arquivado: true,
  }, f.token);
  await post(request, caminho + "/arquivamento", {
    versaoEsperada: arquivada.versao, chaveIdempotente: randomUUID(), arquivado: false, novoNome: "Fazenda atualizada",
  }, f.token);
  expect((await get(request, caminho, f.token)).nome).toBe("Fazenda atualizada");
  expect(await oficial()).toEqual(original);

  await executarAcaoInventario(page, "Corrigir inventário");
  await botao(page, "Criar revisão corretiva").click();
  await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  const dose = await abrirDose(page);
  await expect(dose).toHaveValue("100,00");
  await dose.fill("200");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  await botao(page, "Revisão do Ciclo").click();
  await botao(page, "Ver resultados").click();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toContainText("37,80");
  expect(await oficial()).toEqual(original);
  await botao(page, "Voltar aos Ciclos").click();
  await finalizarEExportar("37,80");
  const corrigido = await oficial();
  type Contribuicao = { motor: string; quantidadeAbsoluta: number };
  const valores = (dados: { resultados: { contribuicoes: Contribuicao[] } }, motor: string) => dados.resultados.contribuicoes
    .filter(c => c.motor === motor).map(c => c.quantidadeAbsoluta);
  for (const motor of ["AMONIA", "N2O_AR", "NO2", "CO2_FOSSIL", "NITRATE_LEACHING", "METAIS_PESADOS"]) {
    expect(valores(original, motor), motor).not.toHaveLength(0);
    expect(valores(corrigido, motor), motor).not.toHaveLength(0);
    expect(valores(corrigido, motor), motor).not.toEqual(valores(original, motor));
  }
  expect(valores(original, "CARBON_UPTAKE")).not.toHaveLength(0);
  expect(valores(corrigido, "CARBON_UPTAKE")).toEqual(valores(original, "CARBON_UPTAKE"));
  const novos = await baixarArquivos(page, 2);
  expect(novos.PDF).not.toBe(arquivos.PDF);
  expect(novos.ICV).not.toBe(arquivos.ICV);
  expect(await baixarArquivos(page, 1)).toEqual(arquivos);
});

async function abrirRascunho(page: Page, request: APIRequestContext) {
  const f = await preparar(request);
  const ciclo = await prepararCiclo(request, f.token, f.inventario.revisao.id);
  const ler = () => get(request, `/api/trabalho/ciclos/${ciclo.id}`, f.token);
  await entrar(page, f.email);
  // A ficha sintética usa o formato anterior de personalização dos fatores.
  await botao(page, "Atualizar documento Ciclo 1").click();
  await botao(page, "Confirmar atualização do documento").click();
  const local = await abrirDose(page);
  return { local, ler, caminho: `**/api/trabalho/ciclos/${ciclo.id}/documento` };
}

test("retoma um envio interrompido e salva também a edição posterior", { tag: "@integridade" }, async ({ page, request }) => {
  const { local, ler, caminho } = await abrirRascunho(page, request);
  const inicial = await ler();
  const envios: { chaveIdempotente: string; versaoEsperada: number }[] = [];
  await page.route(caminho, async route => {
    if (route.request().method() !== "PUT") return route.continue();
    envios.push(route.request().postDataJSON());
    if (envios.length === 1) return route.abort("failed");
    return route.continue();
  });
  await local.fill("150");
  await expect(page.getByText("Alterações sem confirmação", { exact: true })).toBeVisible();
  expect((await ler()).versao).toBe(inicial.versao);
  await local.fill("175");
  await botao(page, "Tentar salvar novamente").click();
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  expect(envios).toHaveLength(3);
  expect(envios[1]).toEqual(envios[0]);
  expect(envios[2].chaveIdempotente).not.toBe(envios[0].chaveIdempotente);
  expect(envios[2].versaoEsperada).toBe(inicial.versao + 1);
  const salvo = await ler();
  expect(salvo.versao).toBe(inicial.versao + 2);
  expect(salvo.documento.etapas[0].entradas[0].quantidade.valor).toBe("175");
  await botao(page, "Voltar aos Ciclos").click();
  await expect(await abrirDose(page)).toHaveValue("175,00");
});

test("recupera recibo perdido sem ocultar a alteração feita em outra aba", { tag: "@integridade" }, async ({ page, request, context }) => {
  const { local, ler, caminho } = await abrirRascunho(page, request);
  const envios: unknown[] = [];
  await page.route(caminho, async route => {
    if (route.request().method() !== "PUT") return route.continue();
    envios.push(route.request().postDataJSON());
    if (envios.length !== 1) return route.continue();
    const resposta = await route.fetch();
    expect(resposta.ok(), await resposta.text()).toBeTruthy();
    await route.abort("failed");
  });
  await local.fill("150");
  await expect(page.getByText("Alterações sem confirmação", { exact: true })).toBeVisible();
  expect((await ler()).documento.etapas[0].entradas[0].quantidade.valor).toBe("150");
  const outra = await context.newPage();
  await outra.goto("/");
  await abrirInventarioPelaFazenda(outra, "Safra Revisões");
  const remota = await abrirDose(outra);
  await expect(remota).toHaveValue("150,00");
  await remota.fill("200");
  await expect(outra.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  const gravado = await ler();
  expect(gravado.documento.etapas[0].entradas[0].quantidade.valor).toBe("200");
  await botao(page, "Tentar salvar novamente").click();
  await expect(botao(page, "Comparar com o servidor")).toBeVisible();
  await expect(local).toHaveValue("150,00");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toHaveCount(0);
  await botao(page, "Comparar com o servidor").click();
  await botao(page, "Usar dados do servidor").click();
  await expect(local).toHaveValue("200,00");
  await expect(page.getByText("Salvo no servidor", { exact: true })).toBeVisible();
  expect(envios).toHaveLength(2);
  expect(envios[1]).toEqual(envios[0]);
  expect((await ler()).versao).toBe(gravado.versao);

  // Um ciclo com resultados continua editável até ser descartado ou o inventário ser finalizado.
  await botao(outra, "Voltar aos Ciclos").click();
  await botao(outra, "Descartar Ciclo 1").click();
  await botao(outra, "Confirmar descarte").click();
  await expect(botao(outra, "Restaurar Ciclo 1")).toBeVisible();
  await local.fill("250");
  await botao(page, "Comparar com o servidor").click();
  await expect(page.getByText(/A versão do Ciclo no servidor agora só permite consulta/)).toBeVisible();
  await expect(local).toHaveValue("250,00");
  await expect(botao(page, "Usar meus campos após comparação")).toHaveCount(0);
  await botao(page, "Descartar meus campos e consultar os dados do servidor").click();
  await expect(page.getByRole("region", { name: "Salvamento e navegação do Ciclo" })).toContainText("Somente leitura");
  expect((await ler()).documento.etapas[0].entradas[0].quantidade.valor).toBe("200");
});

test("a visão geral mantém os ciclos visíveis se a conferência falhar e permite tentar de novo", async ({ page, request }) => {
  const f = await preparar(request);
  await prepararCiclo(request, f.token, f.inventario.revisao.id);
  await entrar(page, f.email);
  await expect(botao(page, "Descartar Ciclo 1")).toBeVisible();
  await expect(botao(page, "Reabrir Ciclo 1")).toHaveCount(0);
  await page.route("**/prontidao", route => route.abort());
  await botao(page, "Visão geral").click();
  await expect(page.getByRole("alert")).toContainText("Não foi possível conferir as pendências");
  await expect(page.getByRole("progressbar")).toHaveAttribute("aria-valuetext", "1 de 1 ciclo ativo");
  await expect(page.getByRole("row").filter({ hasText: "Milho anual" })).toBeVisible();
  await page.unroute("**/prontidao");
  await botao(page, "Atualizar visão geral").click();
  await expect(page.getByText("Finalize o inventário para liberar as exportações em PDF e ICV.")).toBeVisible();
  await botao(page, "Ver prévia").click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
});

test("a visão geral oferece a finalização quando todos os ciclos ativos têm dados válidos", async ({ page, request }, info) => {
  const f = await preparar(request);
  await prepararCiclo(request, f.token, f.inventario.revisao.id);
  await post(request, `/api/trabalho/revisoes/${f.inventario.revisao.id}/ciclos`, { versaoEsperada: (await get(request, `/api/trabalho/revisoes/${f.inventario.revisao.id}`, f.token)).versao, chaveIdempotente: randomUUID() }, f.token);
  await entrar(page, f.email);
  await botao(page, "Visão geral").click();
  const finalizar = botao(page, "Finalizar inventário");
  const orientacao = page.getByText("1 ciclo em preenchimento", { exact: true });
  await expect(orientacao).toBeVisible();
  const progresso = page.getByRole("progressbar", { name: "Ciclos ativos com dados preenchidos" });
  await expect(progresso).toHaveAttribute("aria-valuetext", "1 de 2 ciclos ativos");
  await expect(botao(page, "Descartar Ciclo 2")).toHaveCount(0);
  await expect(finalizar).toHaveCount(0);
  await page.getByText(/pendências? para finalizar/).click();
  const pendencias = page.getByRole("region", { name: "Pendências do Ciclo 2" });
  await expect(pendencias.getByRole("button", { name: "Corrigir Cultura", exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("pendencias.png"), fullPage: true });
  await botao(page, "Continuar Ciclo 2").click();
  await expect(page.getByLabel("Cultura", { exact: true })).toBeVisible();
  await botao(page, "Voltar aos Ciclos").click();
  await expect(progresso).toHaveCount(0);
  await botao(page, "Descartar Ciclo 2").click();
  await botao(page, "Confirmar descarte").click();
  await expect(botao(page, "Restaurar Ciclo 2")).toBeVisible();
  await botao(page, "Visão geral").click();
  await expect(progresso).toHaveAttribute("aria-valuetext", "1 de 1 ciclo ativo");
  await expect(page.getByText("Todos os ciclos ativos têm os dados preenchidos")).toBeVisible();
  await expect(orientacao).toHaveCount(0);
  await expect(botao(page, "Ver prévia")).toBeVisible();
  await expect(finalizar).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("finalizar-inventario.png"), fullPage: true });
  await finalizar.click();
  await expect(page.getByRole("dialog", { name: "Finalizar inventário" })).toBeVisible();
  await botao(page, "Confirmar finalização").click();
  await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  await botao(page, "Visão geral").click();
  await expect(botao(page, "Consultar resultado finalizado")).toBeVisible();
  await expect(finalizar).toHaveCount(0);
  await botao(page, "Ciclos produtivos").click();
  await expect(botao(page, "Retomar preenchimento do Ciclo 1")).toHaveCount(0);
  await botao(page, "Consultar Ciclo 1").click();
  await expect(page.getByText("Somente leitura", { exact: true }).first()).toBeVisible();
  await botao(page, "Perfil produtivo").click();
  await expect(page.getByLabel("Área do Ciclo", { exact: true })).toBeDisabled();
});

test("finaliza, preserva resultado oficial e retoma correção independente", async ({ page, request }, info) => {
  const f = await preparar(request); await prepararCiclo(request, f.token, f.inventario.revisao.id);
  const caminhoPreparacao = `/api/trabalho/revisoes/${f.inventario.revisao.id}/preparacao-entrega`;
  const historico = await request.put(`${backend}${caminhoPreparacao}`, { headers: { Authorization: `Bearer ${f.token}` }, data: {
    versaoEsperada: (await get(request, `/api/trabalho/revisoes/${f.inventario.revisao.id}`, f.token)).versao, chaveIdempotente: randomUUID(), dados: { metadados: { fonte: "Fonte original histórica", referencias: "Referência original histórica" }, fluxoReferencia: { nome: "Produção original preservada" } },
  } });
  expect(historico.ok(), await historico.text()).toBeTruthy();
  await entrar(page, f.email);
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByLabel("Nome do fluxo de referência", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await executarAcaoInventario(page, "Conferir finalização");
  await expect(page.getByRole("button", { name: "Ajuda sobre finalização do Inventário", exact: true })).toHaveCount(0);
  await expect(page.getByRole("dialog")).toContainText("será preservada como Resultado oficial");
  await expect(page.getByRole("dialog")).toContainText("Após a finalização, acesse Exportações para gerar o PDF e o pacote ICV.");
  await expect(page.getByRole("button", { name: "Confirmar finalização", exact: true })).toBeEnabled();
  await page.getByRole("dialog").screenshot({ path: info.outputPath("prontidao-completa.png") });
  await page.getByRole("button", { name: "Confirmar finalização", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  await expect(page.getByText(/Revisão 1 · Finalizada em/)).toBeVisible();
  await expect(page.getByText("18,90 kg NH₃", { exact: true })).toBeVisible();
  const oficialPath = `/api/trabalho/inventarios/${f.inventario.id}/resultado-oficial`;
  const oficial = await get(request, oficialPath, f.token);
  expect(oficial.preparacaoEntrega.dados.metadados.fonte).toBe("Fonte original histórica");
  expect(oficial.preparacaoEntrega.dados.metadados.referencias).toBe("Referência original histórica");
  expect(oficial.resultados.contribuicoes.some((c: { motor: string; quantidadeAbsoluta: number }) => c.motor === "LUC_BRLUC" && c.quantidadeAbsoluta === 0)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("resultado-oficial.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByRole("region", { name: "Preparação das entregas" })).toHaveCount(0);
  await expect(page.getByLabel("Nome do fluxo de referência", { exact: true })).toHaveCount(0);
  expect(oficial.preparacaoEntrega.dados.fluxoReferencia.nome).toBe("Produção original preservada");
  await executarAcaoInventario(page, "Corrigir inventário");
  await page.getByRole("button", { name: "Criar revisão corretiva", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByLabel("Nome do fluxo de referência", { exact: true })).toHaveCount(0);
  const corrigido = await get(request, `/api/trabalho/inventarios/${f.inventario.id}`, f.token);
  const preparacaoCopiada = await get(request, `/api/trabalho/revisoes/${corrigido.revisao.id}/preparacao-entrega`, f.token);
  expect(preparacaoCopiada.dados).toEqual(oficial.preparacaoEntrega.dados);
  await page.getByRole("button", { name: "Resultados", exact: true }).click();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toContainText("18,90");
  await executarAcaoInventario(page, "Ver Resultado oficial");
  await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  await executarAcaoInventario(page, "Retomar rascunho");
  await executarAcaoInventario(page, "Descartar rascunho");
  await page.getByRole("button", { name: "Confirmar descarte", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByRole("heading", { name: "Revisão 1 · Oficial", exact: true })).toBeVisible();
  await executarAcaoInventario(page, "Histórico de Revisões");
  await page.getByRole("button", { name: "Restaurar Revisão 2", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar restauração", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("correcao-restaurada.png") });
  expect(await get(request, oficialPath, f.token)).toEqual(oficial);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("sem oficial cria revisão vazia com novo período e preserva histórico", async ({ page, request }) => {
  const f = await preparar(request);
  await post(request, `/api/trabalho/revisoes/${f.inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, f.token);
  await entrar(page, f.email);
  await executarAcaoInventario(page, "Descartar rascunho");
  await page.getByRole("button", { name: "Confirmar descarte", exact: true }).click();
  await executarAcaoInventario(page, "Criar rascunho vazio");
  await page.getByLabel("Data inicial da nova Revisão").fill("2027-01-01");
  await page.getByLabel("Data final da nova Revisão").fill("2027-12-31");
  await page.getByRole("button", { name: "Criar novo rascunho", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  await expect(page.getByText("A primeira cultura começa aqui.", { exact: true })).toBeVisible();
  await executarAcaoInventario(page, "Histórico de Revisões");
  await expect(page.getByRole("button", { name: "Restaurar Revisão 1", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Consultar Revisão 1", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 1 · Descartada", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toHaveCount(0);
  await executarAcaoInventario(page, "Retomar rascunho");
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(page.getByText("01/01/2027 a 31/12/2027, incluindo as duas datas.", { exact: true })).toBeVisible();
});
test("confere pendências, descarta e restaura o primeiro rascunho", async ({ page, request }, info) => {
  const f = await preparar(request); await entrar(page, f.email);
  await botao(page, "Visão geral").click();
  await expect(page.getByText("Nenhum ciclo ativo")).toBeVisible();
  await expect(botao(page, "Finalizar inventário")).toHaveCount(0);
  await executarAcaoInventario(page, "Conferir finalização");
  await expect(page.getByRole("dialog")).toContainText("Ao menos um Ciclo ativo");
  await expect(page.getByRole("button", { name: "Confirmar finalização", exact: true })).toBeDisabled();
  await page.getByRole("dialog").screenshot({ path: info.outputPath("prontidao-pendente.png") });
  await page.getByRole("button", { name: "Fechar", exact: true }).click();
  await executarAcaoInventario(page, "Descartar rascunho");
  await page.getByRole("button", { name: "Confirmar descarte", exact: true }).click();
  await expect(page.getByText("Sem rascunho ativo", { exact: true })).toBeVisible();
  await executarAcaoInventario(page, "Histórico de Revisões");
  await page.getByRole("button", { name: "Restaurar Revisão 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar restauração", exact: true }).click();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});
