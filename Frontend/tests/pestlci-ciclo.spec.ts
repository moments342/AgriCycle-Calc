import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const response = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(response.ok(), await response.text()).toBeTruthy();
  return response.json();
}
async function preparar(request: APIRequestContext) {
  const email = `pestlci-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente PestLCI", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const inicial = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, inicial.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Cadastro PestLCI", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda PestLCI", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra PestLCI", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de teste" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}
async function iniciar(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra PestLCI", exact: true }).click();
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho com PestLCI");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("DEFENSIVOS");
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByLabel("Situação da etapa", { exact: true }).selectOption("INFORMADO");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByLabel("Tipo de entrada", { exact: true }).selectOption("DEFENSIVO");
}
async function concluir(page: Page) {
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

test("digita resultados externos, retoma o rascunho e consulta os quatro destinos validados", async ({ page, request }, testInfo) => {
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  const { email } = await preparar(request);
  await iniciar(page, email);
  await page.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  const registro = page.getByRole("region", { name: "Resultado PestLCI 1", exact: true });
  await registro.getByLabel("Substância", { exact: true }).fill("Glifosato");
  await registro.getByLabel("Fonte dos resultados", { exact: true }).fill("Embrapa Documentos 132, figura 16, p. 27");
  await registro.getByLabel("Versão informada", { exact: true }).fill("Consensus 1.0");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await expect(registro.getByLabel("Substância", { exact: true })).toHaveValue("Glifosato");
  await expect(registro.getByLabel("Ar inicial (kg/ha)", { exact: true })).toHaveValue("");
  await registro.getByLabel("Ar inicial (kg/ha)", { exact: true }).fill("0,05");
  await registro.getByLabel("Solo do campo inicial (kg/ha)", { exact: true }).fill("0,944");
  await registro.getByLabel("Superfície foliar inicial (kg/ha)", { exact: true }).fill("0");
  await registro.getByLabel("Fora do campo inicial (kg/ha)", { exact: true }).fill("0,00562");
  await registro.getByLabel("Ar secundário (kg/ha)", { exact: true }).fill("9");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await expect(page.getByRole("region", { name: "Resumo derivado da etapa" })).toContainText("Produto comercial não informado");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await registro.screenshot({ path: testInfo.outputPath("pestlci-formulario.png") });
  await concluir(page);
  const resultado = page.getByRole("article", { name: "PestLCI · Ciclo 1 · Atual", exact: true });
  await expect(resultado).toContainText("0,050000 kg/ha");
  await expect(resultado).toContainText("0,100000 kg no escopo");
  await expect(resultado).toContainText("Glifosato");
  await expect(resultado).toContainText("Consensus 1.0");
  await expect(resultado).not.toContainText("CO₂");
  const destinos = resultado.getByRole("region", { name: "Destinos ambientais validados" });
  await expect(destinos).toContainText("Solo agrícola");
  await expect(destinos).toContainText("0,946020357668 kg/ha");
  await expect(destinos).toContainText("Solo natural");
  await expect(destinos).toContainText("0,003553898779 kg/ha");
  await expect(destinos).toContainText("Água superficial");
  await expect(destinos).toContainText("0,000045743553 kg/ha");
  await resultado.getByText("Conferir projeções da referência", { exact: true }).click();
  await expect(resultado).toContainText("pH do solo");
  await expect(resultado).not.toContainText("BR - LCI!");
  await expect(page.getByRole("region", { name: "Bloqueios da publicação" }).getByText(/PestLCI/)).toHaveCount(0);
  await resultado.screenshot({ path: testInfo.outputPath("pestlci-resultado.png") });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  expect(erros).toEqual([]);
});

test("corrige valor rejeitado e preserva zero inicial entre várias substâncias", async ({ page, request }) => {
  const { email, token, inventario } = await preparar(request);
  await iniciar(page, email);
  await page.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  const primeiro = page.getByRole("region", { name: "Resultado PestLCI 1", exact: true });
  await primeiro.getByLabel("Substância", { exact: true }).fill("Substância com zero");
  await primeiro.getByLabel("Ar inicial (kg/ha)", { exact: true }).fill("-1");
  await expect(primeiro.getByRole("alert")).toContainText("zero ou um valor positivo");
  await expect(page.getByRole("alert").filter({ hasText: "Informe um resultado PestLCI igual ou maior que zero" })).toBeVisible();
  await primeiro.getByLabel("Ar inicial (kg/ha)", { exact: true }).fill("0");
  await primeiro.getByLabel("Solo do campo inicial (kg/ha)", { exact: true }).fill("0");
  await primeiro.getByLabel("Fora do campo inicial (kg/ha)", { exact: true }).fill("0");
  await primeiro.getByLabel("Ar secundário (kg/ha)", { exact: true }).fill("8");
  await page.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  const segundo = page.getByRole("region", { name: "Resultado PestLCI 2", exact: true });
  await segundo.getByLabel("Substância", { exact: true }).fill("Substância secundária");
  await segundo.getByLabel("Ar secundário (kg/ha)", { exact: true }).fill("0,25");
  await segundo.getByLabel("Solo do campo secundário (kg/ha)", { exact: true }).fill("0,5");
  await segundo.getByLabel("Fora do campo secundário (kg/ha)", { exact: true }).fill("0,1");
  await page.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  await page.getByRole("button", { name: "Remover substância 3", exact: true }).click();
  await expect(page.getByRole("region", { name: "Resultado PestLCI 3", exact: true })).toHaveCount(0);
  await concluir(page);
  const resultado = page.getByRole("article", { name: "PestLCI · Ciclo 1 · Atual", exact: true });
  await expect(resultado).toContainText("0,000000 kg/ha");
  await expect(resultado).toContainText("0,250000 kg/ha");
  await expect(resultado.getByRole("heading", { name: /· Aplicação 1$/ })).toHaveCount(2);
  await expect(resultado).not.toContainText("Aplicação 2");
  await expect(resultado).not.toContainText("CO₂");
  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/previa`, { headers: { Authorization: `Bearer ${token}` } });
  expect(resposta.ok()).toBeTruthy();
  const previa = await resposta.json();
  const contribuicoes = previa.contribuicoes.filter((c: { motor: string }) => c.motor === "PESTICIDAS_PESTLCI");
  expect(contribuicoes).toHaveLength(8);
  expect(contribuicoes.filter((c: { compartimento: string }) => c.compartimento === "AR").map((c: { quantidadeAbsoluta: number }) => c.quantidadeAbsoluta).sort()).toEqual([0, 0.5]);
  const solos = contribuicoes.filter((c: { compartimento: string; subcompartimento: string }) => c.compartimento === "SOLO" && c.subcompartimento === "AGRICOLA");
  expect(solos.map((c: { quantidadeAbsoluta: number }) => c.quantidadeAbsoluta).sort()[1]).toBeCloseTo(1.0718988494062585, 12);
  expect(contribuicoes.filter((c: { quantidadeAbsoluta: number }) => c.quantidadeAbsoluta === 0)).toHaveLength(4);
  expect(previa.bloqueiosPublicacao).not.toContain("MAPEAMENTO_PESTLCI_PENDENTE");
  await page.reload();
  await page.getByRole("button", { name: "Abrir inventário Safra PestLCI", exact: true }).click();
  await page.getByRole("button", { name: "Ver prévia", exact: true }).click();
  await expect(page.getByRole("article", { name: "PestLCI · Ciclo 1 · Atual", exact: true }).getByRole("region", { name: "Destinos ambientais validados" })).toHaveCount(2);
});
