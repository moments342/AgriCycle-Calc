import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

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
  return { email, token, inventario };
}
async function entrar(page: Page, email: string) {
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra Revisões", exact: true }).click();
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

test("finaliza, preserva resultado oficial e retoma correção independente", async ({ page, request }, info) => {
  const f = await preparar(request); await concluir(request, f.token, f.inventario.revisao.id);
  const caminhoPreparacao = `/api/trabalho/revisoes/${f.inventario.revisao.id}/preparacao-entrega`;
  const historico = await request.put(`${backend}${caminhoPreparacao}`, { headers: { Authorization: `Bearer ${f.token}` }, data: {
    versaoEsperada: 4, chaveIdempotente: randomUUID(), dados: { metadados: { fonte: "Fonte original histórica", referencias: "Referência original histórica" } },
  } });
  expect(historico.ok(), await historico.text()).toBeTruthy();
  await entrar(page, f.email);
  let liberarLeituraAntiga!: () => void;
  const leituraAntiga = new Promise<void>(resolve => { liberarLeituraAntiga = resolve; });
  let leituras = 0;
  await page.route(`**/revisoes/${f.inventario.revisao.id}/preparacao-entrega`, async route => {
    if (route.request().method() === "GET" && ++leituras === 1) {
      const resposta = await route.fetch(); await leituraAntiga; await route.fulfill({ response: resposta });
    } else await route.continue();
  });
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await page.getByLabel("Identificação do conjunto de dados", { exact: true }).fill("Caderno original preservado");
  const antigaRecebida = page.waitForResponse(r => r.url().endsWith("/preparacao-entrega") && r.request().method() === "GET");
  liberarLeituraAntiga(); await antigaRecebida;
  await expect(page.getByLabel("Identificação do conjunto de dados", { exact: true })).toHaveValue("Caderno original preservado");
  await page.getByRole("button", { name: "Resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Conferir finalização", exact: true }).click();
  const ajudaFinal = page.getByRole("button", { name: "Ajuda sobre finalização do Inventário", exact: true });
  await ajudaFinal.tap();
  await expect(page.getByRole("region", { name: "Ajuda: finalização do Inventário", exact: true })).toContainText("não gera arquivos");
  await ajudaFinal.press("Escape"); await expect(ajudaFinal).toBeFocused();
  await expect(page.getByRole("button", { name: "Confirmar finalização", exact: true })).toBeEnabled();
  await page.getByRole("dialog").screenshot({ path: info.outputPath("prontidao-completa.png") });
  await page.getByRole("button", { name: "Confirmar finalização", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  await expect(page.getByText(/Revisão 1 · Finalizada em/)).toBeVisible();
  await expect(page.getByText("18,900000 kg NH₃", { exact: true })).toBeVisible();
  const oficialPath = `/api/trabalho/inventarios/${f.inventario.id}/resultado-oficial`;
  const oficial = await get(request, oficialPath, f.token);
  expect(oficial.preparacaoEntrega.dados.metadados.fonte).toBe("Fonte original histórica");
  expect(oficial.preparacaoEntrega.dados.metadados.referencias).toBe("Referência original histórica");
  expect(oficial.resultados.contribuicoes.some((c: { motor: string; quantidadeAbsoluta: number }) => c.motor === "LUC_BRLUC" && c.quantidadeAbsoluta === 0)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("resultado-oficial.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByLabel("Identificação do conjunto de dados", { exact: true })).toHaveValue("Caderno original preservado");
  await expect(page.getByLabel("Identificação do conjunto de dados", { exact: true })).toBeDisabled();
  await expect(page.getByLabel("Fonte dos dados", { exact: true })).toHaveCount(0);
  const ajudaConsulta = page.getByRole("button", { name: "Ajuda sobre preparação das entregas", exact: true });
  await ajudaConsulta.tap();
  await expect(page.getByRole("region", { name: "Ajuda: preparação das entregas", exact: true })).toBeVisible();
  await ajudaConsulta.press("Escape"); await expect(ajudaConsulta).toBeFocused();
  await page.getByRole("button", { name: "Corrigir inventário", exact: true }).click();
  await page.getByRole("button", { name: "Criar revisão corretiva", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByLabel("Identificação do conjunto de dados", { exact: true })).toHaveValue("Caderno original preservado");
  await page.getByLabel("Identificação do conjunto de dados", { exact: true }).fill("Caderno da revisão corretiva");
  await page.getByRole("button", { name: "Resultados", exact: true }).click();
  await expect(page.getByText("Ainda não há resultados atuais para incluir nos totais. Confira as pendências abaixo.", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Ver Resultado oficial", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Resultado oficial", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Retomar rascunho", exact: true }).click();
  await page.getByRole("button", { name: "Descartar rascunho", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar descarte", exact: true }).click();
  await page.getByRole("button", { name: "Histórico de Revisões", exact: true }).click();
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
  await page.getByRole("button", { name: "Descartar rascunho", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar descarte", exact: true }).click();
  await page.getByRole("button", { name: "Criar rascunho vazio", exact: true }).click();
  await page.getByLabel("Data inicial da nova Revisão").fill("2027-01-01");
  await page.getByLabel("Data final da nova Revisão").fill("2027-12-31");
  await page.getByRole("button", { name: "Criar novo rascunho", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 2 · Rascunho", exact: true })).toBeVisible();
  await expect(page.getByText("Nenhum Ciclo cadastrado.", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Histórico de Revisões", exact: true }).click();
  await expect(page.getByRole("button", { name: "Restaurar Revisão 1", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Consultar Revisão 1", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Revisão 1 · Descartada", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Retomar rascunho", exact: true }).click();
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(page.getByText("01/01/2027 a 31/12/2027, incluindo as duas datas.", { exact: true })).toBeVisible();
});
test("confere pendências, descarta e restaura o primeiro rascunho", async ({ page, request }, info) => {
  const f = await preparar(request); await entrar(page, f.email);
  await page.getByRole("button", { name: "Conferir finalização", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("Ao menos um Ciclo ativo");
  await expect(page.getByRole("button", { name: "Confirmar finalização", exact: true })).toBeDisabled();
  await page.getByRole("dialog").screenshot({ path: info.outputPath("prontidao-pendente.png") });
  await page.getByRole("button", { name: "Fechar", exact: true }).click();
  await page.getByRole("button", { name: "Descartar rascunho", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar descarte", exact: true }).click();
  await expect(page.getByText("Sem rascunho ativo", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Histórico de Revisões", exact: true }).click();
  await page.getByRole("button", { name: "Restaurar Revisão 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar restauração", exact: true }).click();
  await expect(page.getByRole("button", { name: "Iniciar Ciclo", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});
