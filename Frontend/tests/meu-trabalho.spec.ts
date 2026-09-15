import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

async function sessaoAtiva(request: APIRequestContext, page: Page) {
  const email = `e2e-${randomUUID()}@agricycle.local`;
  const admin = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } });
  const { token: tokenAdmin } = await admin.json();
  const criado = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${tokenAdmin}` },
    data: { nome: "Assistente de teste", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
  expect(criado.ok()).toBeTruthy();
  const entrada = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } });
  const { token: temporario } = await entrada.json();
  const troca = await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${temporario}` },
    data: { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" } });
  expect(troca.ok()).toBeTruthy();
  const definitiva = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Definitiva123!" } });
  const { token } = await definitiva.json();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  return token as string;
}

test("carregamento, falha de resposta, conflito e expiração preservam o trabalho", async ({ page, request }, testInfo) => {
  const token = await sessaoAtiva(request, page);
  let liberar!: () => void;
  const espera = new Promise<void>(resolve => { liberar = resolve; });
  await page.route("**/api/trabalho/projetos", async route => { await espera; await route.continue(); });
  await page.goto("/");
  await expect(page.getByRole("status")).toHaveText("Carregando seu trabalho…");
  liberar();
  await expect(page.getByRole("heading", { name: "Seu primeiro Projeto começa aqui" })).toBeVisible();
  await page.unroute("**/api/trabalho/projetos");
  await page.screenshot({ path: testInfo.outputPath("meu-trabalho-vazio.png"), fullPage: true });

  let perderResposta = true;
  await page.route("**/api/trabalho/projetos", async route => {
    if (route.request().method() === "POST" && perderResposta) {
      const resposta = await route.fetch();
      expect(resposta.ok()).toBeTruthy();
      perderResposta = false;
      await route.abort("failed");
    } else await route.continue();
  });
  await page.getByRole("button", { name: "Novo projeto", exact: true }).click();
  await page.getByLabel("Nome do projeto", { exact: true }).fill("Resposta perdida");
  await page.getByRole("button", { name: "Criar projeto", exact: true }).click();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page.getByLabel("Nome do projeto", { exact: true })).toHaveValue("Resposta perdida");
  await page.getByRole("button", { name: "Criar projeto", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Resposta perdida", exact: true })).toBeVisible();
  const lista = await request.get(`${backend}/api/trabalho/projetos`, { headers: { Authorization: `Bearer ${token}` } });
  const projetos = await lista.json();
  expect(projetos).toHaveLength(1);

  await page.getByRole("button", { name: "Renomear projeto", exact: true }).click();
  const concorrente = await request.put(`${backend}/api/trabalho/projetos/${projetos[0].id}`, {
    headers: { Authorization: `Bearer ${token}` }, data: { nome: "Outra aba", versaoEsperada: 1, chaveIdempotente: randomUUID() } });
  expect(concorrente.ok()).toBeTruthy();
  await page.getByLabel("Nome do projeto", { exact: true }).fill("Nome revisado");
  await page.getByRole("button", { name: "Salvar nome", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("outra sessão");
  await expect(page.getByLabel("Nome do projeto", { exact: true })).toHaveValue("Nome revisado");
  await page.screenshot({ path: testInfo.outputPath("projeto-conflito.png"), fullPage: true });
  await page.getByRole("button", { name: "Recarregar versão mantendo o nome digitado", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("Versão atualizada");
  await page.getByRole("button", { name: "Salvar nome", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Nome revisado", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await request.post(`${backend}/api/autenticacao/sair`, { headers: { Authorization: `Bearer ${token}` } });
  await page.getByRole("navigation", { name: "Navegação principal" }).getByRole("button", { name: "Meu trabalho", exact: true }).click();
  await expect(page.getByRole("button", { name: "Entrar", exact: true })).toBeVisible();
  await expect(page.getByText("Sua sessão expirou. Entre novamente para continuar.", { exact: true })).toBeVisible();
});

test("cria Projeto e Fazenda com Talhões, preserva quantidade e reabre após sair", async ({ page, request }, testInfo) => {
  const email = `e2e-${randomUUID()}@agricycle.local`;
  const login = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } });
  expect(login.ok()).toBeTruthy();
  const { token } = await login.json();
  const criado = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${token}` },
    data: { nome: "Assistente de teste", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
  expect(criado.ok()).toBeTruthy();
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Temporaria123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByLabel("Senha temporaria", { exact: true }).fill("Temporaria123!");
  await page.getByLabel("Nova senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Salvar senha" }).click();
  await expect(page.getByRole("heading", { name: "Meu trabalho", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Novo projeto", exact: true }).click();
  await page.getByLabel("Nome do projeto", { exact: true }).fill("Cerrado vivo");
  await page.getByRole("button", { name: "Criar projeto", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Cerrado vivo", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Adicionar Fazenda", exact: true }).click();
  await page.getByLabel("Nome da Fazenda", { exact: true }).fill("Horizonte");
  await page.getByLabel("Produtor (opcional)", { exact: true }).fill("Maria");
  await page.getByLabel("Área total (ha)", { exact: true }).fill("120");
  await page.getByLabel("Área produtiva (ha)", { exact: true }).fill("100");
  await page.getByLabel("Região", { exact: true }).selectOption("UNIDADE_FEDERATIVA:Mato Grosso");
  await page.getByLabel("Número de Talhões", { exact: true }).fill("3");
  for (let i = 1; i <= 3; i++) {
    await expect(page.getByLabel(`Nome do Talhão ${i}`, { exact: true })).toHaveValue("");
    await expect(page.getByLabel(`Área do Talhão ${i} (ha)`, { exact: true })).toHaveValue("");
    await page.getByLabel(`Nome do Talhão ${i}`, { exact: true }).fill(["Norte", "Sul", "Leste"][i - 1]);
    await page.getByLabel(`Área do Talhão ${i} (ha)`, { exact: true }).fill("30");
  }
  await page.getByLabel("Número de Talhões", { exact: true }).fill("2");
  await expect(page.getByLabel("Nome do Talhão 3", { exact: true })).toHaveCount(0);
  await page.getByLabel("Número de Talhões", { exact: true }).fill("3");
  await expect(page.getByLabel("Nome do Talhão 3", { exact: true })).toHaveValue("Leste");
  await expect(page.getByLabel("Área do Talhão 3 (ha)", { exact: true })).toHaveValue("30");
  await page.getByRole("navigation", { name: "Navegação principal" }).getByRole("button", { name: "Meu trabalho", exact: true }).click();
  await page.getByRole("button", { name: "Retomar cadastro", exact: true }).click();
  await expect(page.getByLabel("Nome da Fazenda", { exact: true })).toHaveValue("Horizonte");
  await expect(page.getByLabel("Número de Talhões", { exact: true })).toHaveValue("3");
  await expect(page.getByLabel("Nome do Talhão 3", { exact: true })).toHaveValue("Leste");
  await page.getByLabel("Área do Talhão 3 (ha)", { exact: true }).fill("60");
  await page.getByRole("button", { name: "Cadastrar Fazenda", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("soma das áreas");
  await expect(page.getByLabel("Nome do Talhão 1", { exact: true })).toHaveValue("Norte");
  await page.getByLabel("Área do Talhão 3 (ha)", { exact: true }).fill("30");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("fazenda-formulario.png"), fullPage: true });
  await page.getByRole("button", { name: "Cadastrar Fazenda", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Horizonte", exact: true })).toBeVisible();
  await expect(page.getByText("Norte", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Sair", exact: true }).click();
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir projeto Cerrado vivo", exact: true }).click();
  await page.getByRole("button", { name: "Abrir Fazenda Horizonte", exact: true }).click();
  await expect(page.getByText("Leste", { exact: true })).toBeVisible();
  await expect(page.getByText("Maria", { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("fazenda-reaberta.png"), fullPage: true });
});
