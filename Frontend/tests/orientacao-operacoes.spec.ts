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
  const email = `operacoes-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente de operações", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const inicial = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, inicial.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Operações agrícolas", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda das operações", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra das operações", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de teste" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}
async function iniciar(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra das operações");
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho com operações");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByLabel("Situação da etapa", { exact: true }).selectOption("NAO_OCORREU");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Operações e combustíveis", exact: true }).click();
}
async function concluir(page: Page) {
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

test("orienta fração sem fonte, preserva cancelamento de trocas, retoma e conclui", async ({ page, request }, testInfo) => {
  const { email } = await preparar(request);
  await iniciar(page, email);
  await page.getByLabel("Consumo resumido (L/ha)", { exact: true }).fill("100");
  await expect(page.getByLabel("Fonte do consumo", { exact: true })).toHaveCount(0);
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true }).click();
  const calculo = page.locator('[data-calculo="OPERACOES_AGRICOLAS"]');
  await expect(calculo).toContainText("Requisitos pendentes");
  await calculo.getByRole("button", { name: "Preencher Fração de biodiesel", exact: true }).click();
  await expect(page.getByLabel("Fração de biodiesel (0 a 1)", { exact: true })).toBeFocused();
  await page.keyboard.type("0,1");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar a Cálculos deste Ciclo", exact: true }).click();
  await expect(calculo).toContainText("Requisitos de dados atendidos");
  await expect(calculo).toContainText("ainda não calculado");
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("DETALHADO");
  await page.getByRole("button", { name: "Manter modo atual", exact: true }).click();
  await expect(page.getByLabel("Consumo resumido (L/ha)", { exact: true })).toHaveValue("100,00");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(page.getByLabel("Fração de biodiesel (0 a 1)", { exact: true })).toHaveValue("0,10");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("orientacao-operacoes.png"), fullPage: true });
  await concluir(page);
  await expect(page.getByRole("region", { name: "Projeção de Diesel BX", exact: true })).toContainText("85,30 kg/ha");
});

test("trocas de alocação e unidade exigem confirmar a remoção de dados", async ({ page, request }) => {
  const { email } = await preparar(request);
  await iniciar(page, email);
  await page.getByLabel("Modo de operações", { exact: true }).selectOption("DETALHADO");
  await page.getByRole("button", { name: "Confirmar troca de modo", exact: true }).click();
  await page.getByLabel("Alocação das operações", { exact: true }).selectOption("MANUAL");
  await page.getByRole("button", { name: "Adicionar operação", exact: true }).click();
  await page.getByLabel("Nome da operação", { exact: true }).fill("Colheita");
  await page.getByLabel("Consumo de combustível", { exact: true }).fill("20");
  await page.getByLabel("Fator de alocação", { exact: true }).fill("0,5");
  await page.getByLabel("Alocação das operações", { exact: true }).selectOption("AVANCADA");
  await page.getByRole("button", { name: "Manter alocação atual", exact: true }).click();
  await expect(page.getByLabel("Fator de alocação", { exact: true })).toHaveValue("0,50");
  await page.getByLabel("Unidade do consumo", { exact: true }).selectOption("L/h");
  await page.getByLabel("Rendimento operacional", { exact: true }).fill("2");
  await page.getByLabel("Unidade do consumo", { exact: true }).selectOption("L/ha");
  await page.getByRole("button", { name: "Manter unidade atual", exact: true }).click();
  await expect(page.getByLabel("Rendimento operacional", { exact: true })).toHaveValue("2,00");
  await page.getByLabel("Unidade do consumo", { exact: true }).selectOption("L/ha");
  await page.getByRole("button", { name: "Confirmar troca de unidade", exact: true }).click();
  await expect(page.getByLabel("Rendimento operacional", { exact: true })).toHaveCount(0);
  await expect(page.getByLabel("Consumo de combustível", { exact: true })).toHaveValue("20,00");
  await page.getByLabel("Alocação das operações", { exact: true }).selectOption("SIMPLES");
  await page.getByRole("button", { name: "Confirmar troca de alocação", exact: true }).click();
  await expect(page.getByLabel("Fator de alocação", { exact: true })).toHaveCount(0);
  await expect(page.getByLabel("Nome da operação", { exact: true })).toHaveValue("Colheita");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});
