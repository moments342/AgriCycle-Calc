import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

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
  await page.getByRole("button", { name: "Abrir inventário Safra Resíduos", exact: true }).click();
}
test("salva metadados incompletos, retoma autoria e localiza pendências", async ({ request, page }, info) => {
  const f = await preparar(request);
  await abrir(page, f.email);
  const nav = page.getByRole("navigation", { name: "Áreas do Inventário" });
  await nav.getByRole("button", { name: "Exportações", exact: true }).click();
  await page.getByLabel("Fonte dos dados", { exact: true }).fill("Caderno da safra 2026");
  await page.getByLabel("Cobertura geográfica", { exact: true }).fill("Fazenda Resíduos, Mato Grosso");
  await page.getByRole("button", { name: "Salvar metadados", exact: true }).click();
  await expect(page.getByText("Dados salvos.", { exact: true })).toBeVisible();
  await expect(page.getByText(/Último salvamento:/)).toBeVisible();
  await page.getByText(/campos pendentes para a entrega/).click();
  await page.getByRole("link", { name: "Complete: Produto de referência", exact: true }).click();
  await expect(page.getByLabel("Produto de referência", { exact: true })).toBeInViewport();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: `../.scratch/issue35-${info.project.name}-metadados.png` });
  await nav.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await nav.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByLabel("Fonte dos dados", { exact: true })).toHaveValue("Caderno da safra 2026");
  // Navegar também salva uma edição pendente, sem fabricar completude.
  await page.getByLabel("Idioma", { exact: true }).fill("Português");
  await nav.getByRole("button", { name: "Resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await nav.getByRole("button", { name: "Exportações", exact: true }).click();
  await expect(page.getByLabel("Idioma", { exact: true })).toHaveValue("Português");
});

test("filtra contribuições, rastreia recortes e salva cinco notas sem alterar totais", async ({ request, page }, info) => {
  const f = await preparar(request);
  const revisao = `/api/trabalho/revisoes/${f.inventario.revisao.id}`;
  const ciclo = await post(request, `${revisao}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, f.token);
  const doc = ciclo.documento;
  Object.assign(doc, { nome: "Milho", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: { valor: "2", unidade: "ha", escala: 6 }, producao: { valor: "6", unidade: "t", escala: 6 } });
  doc.etapas = [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: { valor: "100", unidade: "kg/ha", escala: 6 }, mineral: { grupo: "UREA" } }] }];
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${f.token}` }, data: { documento: doc, versaoEsperada: 1, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await post(request, `/api/trabalho/ciclos/${ciclo.id}/conclusao`, { versaoEsperada: 2, revisaoVersaoEsperada: 3, chaveIdempotente: randomUUID() }, f.token);
  await abrir(page, f.email);
  await page.getByRole("navigation", { name: "Áreas do Inventário" }).getByRole("button", { name: "Resultados", exact: true }).click();
  await page.getByLabel("Filtrar por origem").selectOption("AMONIA");
  await expect(page.getByRole("article", { name: "Total NH3", exact: true })).toBeVisible();
  await expect(page.getByRole("article", { name: "Total NH3", exact: true })).toContainText("17,82 kg");
  await expect(page.getByRole("article", { name: "Total NH3", exact: true })).toContainText("8,91 kg/ha");
  await expect(page.getByRole("article", { name: "Total NH3", exact: true })).toContainText("0,00297 kg/kg");
  await expect(page.getByRole("article", { name: /^Total / })).toHaveCount(1);
  await page.getByText("Rastrear 1 contribuições", { exact: true }).click();
  await page.getByRole("link", { name: "Ver cálculo e recortes", exact: true }).click();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toBeInViewport();
  await page.getByRole("button", { name: "Avaliar qualidade dos fluxos", exact: true }).click();
  for (const [i, campo] of ["Confiabilidade", "Completude", "Diferença temporal", "Diferença geográfica", "Diferença tecnológica"].entries()) {
    await page.getByLabel(campo, { exact: true }).selectOption(String(i + 1));
  }
  await page.getByLabel("Comentário de qualidade", { exact: true }).fill("Conferido com o caderno da safra");
  await page.getByRole("button", { name: "Salvar qualidade", exact: true }).click();
  await expect(page.getByText("Dados salvos.", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: `../.scratch/issue35-${info.project.name}-qualidade.png` });
  await page.getByRole("button", { name: "Fechar avaliação de qualidade", exact: true }).click();
  await page.getByRole("button", { name: "Avaliar qualidade dos fluxos", exact: true }).click();
  await expect(page.getByLabel("Diferença tecnológica", { exact: true })).toHaveValue("5");
  await expect(page.getByLabel("Comentário de qualidade", { exact: true })).toHaveValue("Conferido com o caderno da safra");
  await page.getByRole("button", { name: "Fechar avaliação de qualidade", exact: true }).click();
  await page.getByLabel("Filtrar por Ciclo").selectOption(ciclo.id);
  await page.getByLabel("Filtrar por cultura").selectOption("maize");
  await page.getByRole("heading", { name: "Prévia da Revisão", exact: true }).scrollIntoViewIfNeeded();
  await page.screenshot({ path: `../.scratch/issue35-${info.project.name}-previa.png` });
});
