import { abrirInventarioPelaFazenda } from "./percurso";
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
  await abrirInventarioPelaFazenda(page, "Safra PestLCI");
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
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Tipo de entrada", { exact: true }).selectOption("DEFENSIVO");
}
async function concluir(page: Page) {
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

async function iniciarBase(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra PestLCI");
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho com resíduos orientados");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");

}
test("corrige o par inicial na segunda substância, preserva zero e consulta destinos", async ({ page, request }, info) => {
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  const { email } = await preparar(request);
  await iniciar(page, email);
  await page.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  const primeira = page.getByRole("region", { name: "Resultado PestLCI 1", exact: true });
  await primeira.getByLabel("Substância", { exact: true }).fill("Zero declarado");
  for (const campo of ["Ar inicial (kg/ha)", "Solo do campo inicial (kg/ha)", "Fora do campo inicial (kg/ha)"])
    await primeira.getByLabel(campo, { exact: true }).fill("0");
  await page.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  const segunda = page.getByRole("region", { name: "Resultado PestLCI 2", exact: true });
  await segunda.getByLabel("Substância", { exact: true }).fill("Substância orientada");
  await segunda.getByLabel("Ar inicial (kg/ha)", { exact: true }).fill("0,05");
  await segunda.getByLabel("Solo do campo inicial (kg/ha)", { exact: true }).fill("0,944");
  await segunda.getByLabel("Fora do campo secundário (kg/ha)", { exact: true }).fill("9");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const calculo = page.locator('[data-calculo="PESTICIDAS_PESTLCI"]');
  await expect(calculo).toContainText("Requisitos pendentes");
  const ajuda = calculo.getByRole("button", { name: "Ajuda sobre orientação PestLCI", exact: true });
  await expect(ajuda).toHaveAttribute("aria-expanded", "false");
  await ajuda.click();
  await expect(calculo).toContainText("Use os dois valores do mesmo par, sem combinar valores iniciais e secundários.");
  await calculo.getByRole("region", { name: "Ajuda: orientação PestLCI", exact: true }).getByRole("button", { name: "Fechar ajuda", exact: true }).click();
  await calculo.getByRole("button", { name: "Preencher Fora do campo inicial", exact: true }).click();
  await expect(segunda.getByLabel("Fora do campo inicial (kg/ha)", { exact: true })).toBeFocused();
  await page.keyboard.type("0,00562");
  await expect(segunda.getByLabel("Fonte dos resultados", { exact: true })).toHaveCount(0);
  await expect(primeira.getByLabel("Fora do campo inicial (kg/ha)", { exact: true })).toHaveValue("0,00");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(calculo).toContainText("Requisitos de dados atendidos");
  await expect(calculo).toContainText("ainda não calculado");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await calculo.screenshot({ path: info.outputPath("pestlci-orientacao.png") });
  await page.screenshot({ path: info.outputPath("pestlci-orientacao-viewport.png") });
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(segunda.getByLabel("Fora do campo inicial (kg/ha)", { exact: true })).toHaveValue("5,62 × 10^-3");
  await concluir(page);
  const resultado = page.getByRole("article", { name: "PestLCI · Ciclo 1 · Atual", exact: true });
  await expect(resultado).toContainText("0,95 kg/ha");
  await expect(resultado).toContainText("3,55 × 10^-3 kg/ha");
  await expect(resultado).toContainText("4,57 × 10^-5 kg/ha");
  const fatores = resultado.locator("summary").filter({ hasText: "Fatores de distribuição de" });
  await fatores.first().press("Enter");
  await expect(fatores.first().locator("..").getByText("A soma deve ser 1.", { exact: false })).toBeVisible();
  await expect(fatores.first().locator("..").locator("li")).toHaveCount(3);
  await fatores.first().press("Space");
  await expect(fatores.first().locator("..").locator("ul")).not.toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("pestlci-previa.png"), fullPage: true });
  expect(erros).toEqual([]);
});

test("orienta a segunda declaração livre e mantém destino sem projeção separado", async ({ page, request }, info) => {
  const erros: string[] = []; page.on("pageerror", e => erros.push(e.message));
  const { email } = await preparar(request);
  await iniciarBase(page, email);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Resíduos sólidos", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  const primeira = page.getByRole("region", { name: "Resíduo 1", exact: true });
  await primeira.getByLabel("Tipo de resíduo", { exact: true }).fill("Nome livre repetido");
  await primeira.getByLabel("Natureza do resíduo", { exact: true }).selectOption("GERADO_PARA_DESTINO");
  await primeira.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("3");
  await primeira.getByLabel("Tratamento ou destino", { exact: true }).fill("Aplicação ao solo");
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  const segunda = page.getByRole("region", { name: "Resíduo 2", exact: true });
  await segunda.getByLabel("Tipo de resíduo", { exact: true }).fill("Nome livre repetido");
  await segunda.getByLabel("Natureza do resíduo", { exact: true }).selectOption("APLICADO_AO_SOLO");
  await segunda.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("12,5");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const declaracoes = page.locator('[data-declaracao="RESIDUOS_SOLIDOS"]');
  await expect(declaracoes.getByRole("button", { name: "Ajuda sobre orientação dos resíduos sólidos", exact: true })).toHaveCount(0);
  await expect(declaracoes).toContainText("quantidades aplicadas ao solo são declaradas diretamente");
  await declaracoes.getByText("Detalhes das declarações", { exact: true }).click();
  await expect(declaracoes).toContainText("cinco posições");
  await declaracoes.getByRole("button", { name: "Preencher Tratamento ou destino do resíduo", exact: true }).click();
  await expect(segunda.getByLabel("Tratamento ou destino", { exact: true })).toBeFocused();
  await page.keyboard.type("Incorporação declarada");
  await expect(primeira.getByLabel("Tratamento ou destino", { exact: true })).toHaveValue("Aplicação ao solo");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(declaracoes).toContainText("Requisitos das declarações atendidos");
  await declaracoes.screenshot({ path: info.outputPath("residuos-orientacao.png") });
  await page.screenshot({ path: info.outputPath("residuos-orientacao-viewport.png") });
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(segunda.getByLabel("Tratamento ou destino", { exact: true })).toHaveValue("Incorporação declarada");
  await concluir(page);
  await expect(page.getByRole("region", { name: "Resíduos com projeção", exact: true })).toContainText("25 kg");
  await expect(page.getByRole("region", { name: "Resíduos sem projeção", exact: true })).toContainText("3 kg/ha");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("residuos-previa.png"), fullPage: true });
  expect(erros).toEqual([]);
});
