import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

test.use({ hasTouch: true });

const backend = "http://127.0.0.1:18081";
async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const response = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(response.ok(), await response.text()).toBeTruthy();
  return response.json();
}
async function preparar(request: APIRequestContext) {
  const email = `residuos-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente Resíduos", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const inicial = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, inicial.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Cadastro Resíduos", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda Resíduos", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra Resíduos", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de teste" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}

async function abrir(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra Resíduos");
}
test("exportações dispensam formulários e preservam a preparação histórica", async ({ request, page }, info) => {
  const f = await preparar(request);
  const revisao = `/api/trabalho/revisoes/${f.inventario.revisao.id}`;
  const dados = {
    metadados: { identificacao: "Identificação histórica", coberturaGeografica: "Mato Grosso", fonte: "Caderno antigo", referencias: "Referências antigas", metodoQualidadeDados: "Método histórico" },
    fluxoReferencia: { nome: "Referência histórica", produto: "Milho", quantidade: "1", unidadeSi: "kg" },
  };
  const historico = await request.put(`${backend}${revisao}/preparacao-entrega`, { headers: { Authorization: `Bearer ${f.token}` }, data: {
    versaoEsperada: 1, chaveIdempotente: randomUUID(), dados,
  } });
  expect(historico.ok(), await historico.text()).toBeTruthy();
  await abrir(page, f.email);
  const nav = page.getByRole("navigation", { name: "Áreas do Inventário" });
  await nav.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByRole("region", { name: "Preparação das entregas" })).toHaveCount(0);
  for (const rotulo of ["Identificação do conjunto de dados", "Cobertura geográfica", "Nome do fluxo de referência", "Regra de alocação"])
    await expect(page.getByLabel(rotulo, { exact: true })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Salvar fluxo de referência", exact: true })).toHaveCount(0);
  await nav.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await nav.getByRole("button", { name: "Exportações", exact: true }).click();
  await page.reload();
  await expect(page.getByRole("heading", { name: "Centro de exportações", exact: true })).toBeVisible();
  const resposta = await request.get(`${backend}${revisao}/preparacao-entrega`, { headers: { Authorization: `Bearer ${f.token}` } });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  const preservada = await resposta.json();
  expect(preservada.dados).toEqual(dados);
  expect(preservada.revisaoVersao).toBe(2);
  expect(preservada.pendencias).toHaveLength(0);
  expect(preservada.campos).toHaveLength(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("region", { name: "Centro de exportações" }).screenshot({ path: info.outputPath("exportacoes-sem-preparacao.png") });
});

test("filtra contribuições e rastreia recortes sem alterar totais", async ({ request, page }, info) => {
  const f = await preparar(request);
  const revisao = `/api/trabalho/revisoes/${f.inventario.revisao.id}`;
  const ciclo = await post(request, `${revisao}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, f.token);
  const doc = ciclo.documento;
  Object.assign(doc, { nome: "Milho", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: { valor: "2", unidade: "ha", escala: 6 }, producao: { valor: "6", unidade: "t", escala: 6 } });
  doc.etapas = [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: { valor: "100", unidade: "kg/ha", escala: 6 }, mineral: { grupo: "UREA" } }] }];
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${f.token}` }, data: { documento: doc, versaoEsperada: 1, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  expect((await salvo.json()).estado).toBe("CONCLUIDO");
  await abrir(page, f.email);
  await page.getByRole("navigation", { name: "Áreas do Inventário" }).getByRole("button", { name: "Resultados", exact: true }).click();
  const pendencias = page.getByRole("checkbox", { name: "Mostrar apenas pendências" });
  await pendencias.check();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual" })).toHaveCount(0);
  await expect(page.getByRole("article", { name: /Ciclo 1 · (Pendente|Bloqueado|\d+ cálculos pendentes)/ }).first()).toBeVisible();
  await page.getByRole("button", { name: "Ver inventário inteiro" }).click();
  await expect(pendencias).not.toBeChecked();
  await page.getByLabel("Filtrar por origem").selectOption("AMONIA");
  await expect(page.getByRole("article", { name: "Total NH₃", exact: true })).toBeVisible();
  await expect(page.getByRole("article", { name: "Total NH₃", exact: true })).toContainText("17,82 kg");
  await expect(page.getByText("Produto: Milho", { exact: true })).toBeHidden();
  await page.getByText("Rastrear 1 contribuição", { exact: true }).click();
  await expect(page.getByText("Produto: Milho", { exact: true })).toBeVisible();
  await expect(page.getByRole("article", { name: "Total NH₃", exact: true })).toContainText("8,91 kg/ha");
  await expect(page.getByRole("article", { name: "Total NH₃", exact: true })).toContainText("2,97 × 10^-3 kg/kg");
  await expect(page.getByRole("article", { name: /^Total / })).toHaveCount(1);
  await expect(page.getByRole("article", { name: "Total NH₃", exact: true })).toContainText("Produto: Milho");
  await expect(page.getByRole("article", { name: "Total NH₃", exact: true })).toContainText("01/01/2026 a 30/06/2026");
  const enderecoResultados = page.url();
  await page.getByRole("link", { name: "Ver cálculo e recortes", exact: true }).click();
  await expect(page).toHaveURL(enderecoResultados);
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toBeInViewport();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toBeFocused();
  await expect(page.getByRole("heading", { name: "Componentes de diagnóstico" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Avaliar qualidade dos fluxos", exact: true })).toHaveCount(0);
  await page.getByLabel("Filtrar por Ciclo").selectOption(ciclo.id);
  await page.getByLabel("Filtrar por cultura").selectOption("maize");
  await page.locator(".mt-preview-warnings").screenshot({ path: info.outputPath("avisos-previa.png") });
  await page.getByRole("heading", { name: "Prévia da Revisão", exact: true }).scrollIntoViewIfNeeded();
  await page.screenshot({ path: info.outputPath("previa.png"), fullPage: true });
});
