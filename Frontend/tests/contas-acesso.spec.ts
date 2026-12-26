import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
async function admin(request: APIRequestContext) {
  const resposta = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } });
  expect(resposta.ok()).toBeTruthy(); return (await resposta.json()).token as string;
}
async function abrir(page: Page, token: string) {
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Contas de acesso", exact: true }).click();
  await expect(page.getByRole("status").filter({ hasText: /conta.*cadastrada/ })).toBeVisible();
}
async function filtros(page: Page) {
  const botao = page.getByRole("button", { name: /^Filtros/ });
  if (await botao.isVisible() && await botao.getAttribute("aria-expanded") === "false") await botao.click();
}

async function assistenteAtivo(request: APIRequestContext, token: string) {
  const email = `acesso-${randomUUID()}@agricycle.local`, senha = "Definitiva123!";
  const resposta = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${token}` },
    data: { nome: "Assistente da gestão de acesso", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
  expect(resposta.ok()).toBeTruthy(); const conta = await resposta.json();
  const temporario = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } });
  const sessao = await temporario.json();
  expect((await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${sessao.token}` }, data: { senhaAtual: "Temporaria123!", novaSenha: senha } })).ok()).toBeTruthy();
  const entrada = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha } });
  expect(entrada.ok()).toBeTruthy();
  return { conta, email, senha, token: (await entrada.json()).token as string };
}

test("edita perfil, desativa e reativa preservando a conta e a senha", async ({ page, request }, info) => {
  const token = await admin(request), f = await assistenteAtivo(request, token);
  const headers = { Authorization: `Bearer ${token}` };
  async function contaAtual() {
    const resposta = await request.get(`${backend}/api/admin/usuarios`, { headers });
    expect(resposta.ok()).toBeTruthy(); return (await resposta.json()).find((conta: { id: string }) => conta.id === f.conta.id);
  }
  await abrir(page, token); await page.getByLabel("Buscar contas", { exact: true }).fill(f.email);
  const linha = page.locator(`[data-conta-id="${f.conta.id}"]`);
  const editar = linha.getByRole("button", { name: `Editar acesso de ${f.conta.nome}`, exact: true });
  await editar.click();
  let dialogo = page.getByRole("dialog", { name: "Editar acesso", exact: true });
  await expect(dialogo.getByLabel("Perfil de acesso", { exact: true })).toBeFocused();
  await expect(dialogo.getByRole("button", { name: "Salvar alterações", exact: true })).toBeDisabled();
  await dialogo.getByLabel("Perfil de acesso", { exact: true }).selectOption("ADMINISTRADOR");
  await expect(dialogo).toContainText("somente leitura");
  await dialogo.getByRole("button", { name: "Salvar alterações", exact: true }).click();
  await expect(dialogo).toHaveCount(0); await expect(linha).toContainText("Administrador");
  expect(await contaAtual()).toMatchObject({ id: f.conta.id, email: f.email, papel: "ADMINISTRADOR", status: "ATIVO", senhaTemporaria: false });
  const novaPermissao = await request.get(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${f.token}` } });
  expect(novaPermissao.status()).toBe(200);

  await editar.click(); dialogo = page.getByRole("dialog", { name: "Editar acesso", exact: true });
  await dialogo.getByLabel("Situação da conta", { exact: true }).selectOption("INATIVO");
  await expect(dialogo).toContainText("Projetos e históricos permanecem preservados");
  await page.screenshot({ path: info.outputPath("editar-acesso.png"), fullPage: true });
  await dialogo.getByRole("button", { name: "Salvar alterações", exact: true }).click();
  await expect(dialogo).toHaveCount(0); await expect(linha).toContainText("Inativa"); await expect(editar).toBeFocused();
  expect((await request.get(`${backend}/api/autenticacao/sessao`, { headers: { Authorization: `Bearer ${f.token}` } })).status()).toBe(403);
  expect((await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: f.email, senha: f.senha } })).status()).toBe(401);
  expect(await contaAtual()).toMatchObject({ id: f.conta.id, email: f.email, papel: "ADMINISTRADOR", status: "INATIVO", senhaTemporaria: false });

  await editar.click(); dialogo = page.getByRole("dialog", { name: "Editar acesso", exact: true });
  await dialogo.getByLabel("Situação da conta", { exact: true }).selectOption("ATIVO");
  await dialogo.getByLabel("Perfil de acesso", { exact: true }).selectOption("USUARIO");
  await dialogo.getByRole("button", { name: "Salvar alterações", exact: true }).click();
  await expect(dialogo).toHaveCount(0); await expect(linha).toContainText("Assistente técnico");
  expect(await contaAtual()).toMatchObject({ id: f.conta.id, papel: "USUARIO", status: "ATIVO", senhaTemporaria: false });
  const reativada = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: f.email, senha: f.senha } });
  expect(reativada.status()).toBe(200); expect((await reativada.json()).exigeTrocaSenha).toBeFalsy();
  expect((await request.get(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${f.token}` } })).status()).toBe(403);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("contas-com-edicao.png"), fullPage: true });
});

test("protege a própria conta e mantém alterações em caso de falha", async ({ page, request }) => {
  const token = await admin(request), f = await assistenteAtivo(request, token);
  await abrir(page, token);
  await page.getByLabel("Buscar contas", { exact: true }).fill("admin@agricycle.local");
  await page.getByRole("button", { name: "Editar acesso de Administrador AgriCycle", exact: true }).click();
  let dialogo = page.getByRole("dialog", { name: "Editar acesso", exact: true });
  await expect(dialogo).toContainText("Esta é sua própria conta");
  await expect(dialogo.getByLabel("Perfil de acesso", { exact: true })).toBeDisabled();
  await expect(dialogo.getByLabel("Situação da conta", { exact: true })).toBeDisabled();
  await expect(dialogo.getByRole("button", { name: "Salvar alterações", exact: true })).toHaveCount(0);
  await dialogo.getByRole("button", { name: "Voltar às contas", exact: true }).click();

  await page.getByLabel("Buscar contas", { exact: true }).fill(f.email);
  await filtros(page); await page.getByLabel("Perfil", { exact: true }).selectOption("USUARIO");
  await page.getByRole("button", { name: `Editar acesso de ${f.conta.nome}`, exact: true }).click();
  dialogo = page.getByRole("dialog", { name: "Editar acesso", exact: true });
  await dialogo.getByLabel("Perfil de acesso", { exact: true }).selectOption("ADMINISTRADOR");
  await page.route(`**/api/admin/usuarios/${f.conta.id}`, route => route.fulfill({ status: 503, contentType: "application/json", body: JSON.stringify({ message: "Não foi possível salvar o acesso nesta tentativa." }) }));
  await dialogo.getByRole("button", { name: "Salvar alterações", exact: true }).click();
  await expect(dialogo.getByRole("alert")).toContainText("Não foi possível salvar");
  await expect(dialogo.getByLabel("Perfil de acesso", { exact: true })).toHaveValue("ADMINISTRADOR");
  await expect(page.locator(`[data-conta-id="${f.conta.id}"]`)).toContainText("Assistente técnico");
  await page.unroute(`**/api/admin/usuarios/${f.conta.id}`);
  await dialogo.getByRole("button", { name: "Salvar alterações", exact: true }).click();
  await expect(dialogo).toHaveCount(0);
  await expect(page.getByRole("status").filter({ hasText: "Acesso de Assistente da gestão de acesso atualizado" })).toBeVisible();
  await expect(page.locator(`[data-conta-id="${f.conta.id}"]`)).toHaveCount(0);
  await expect(page.getByLabel("Buscar contas", { exact: true })).toBeFocused();
});

test("consulta contas na primeira tela, busca sem acentos e combina filtros", async ({ page, request }, info) => {
  const token = await admin(request), sufixo = randomUUID();
  const headers = { Authorization: `Bearer ${token}` };
  for (const [nome, status] of [[`João ${sufixo}`, "ATIVO"], [`José ${sufixo}`, "INATIVO"]]) {
    const resposta = await request.post(`${backend}/api/admin/usuarios`, { headers, data: { nome, email: `${randomUUID()}@agricycle.local`, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
    expect(resposta.ok()).toBeTruthy();
    if (status === "INATIVO") {
      const conta = await resposta.json();
      expect((await request.put(`${backend}/api/admin/usuarios/${conta.id}`, { headers, data: { papel: "USUARIO", status } })).ok()).toBeTruthy();
    }
  }
  await abrir(page, token);
  await expect(page.getByRole("heading", { level: 1 })).toHaveCount(1);
  await expect(page.getByRole("button", { name: "Contas de acesso", exact: true })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  if (info.project.name === "celular") {
    const posicao = await page.locator(".mt-access-table tbody tr").first().boundingBox();
    expect(posicao!.y).toBeLessThan(844 * 0.6);
  }
  await page.getByLabel("Buscar contas", { exact: true }).fill(`joao ${sufixo}`);
  await expect(page.locator(".mt-access-table tbody tr")).toHaveCount(1);
  await expect(page.locator(".mt-access-table")).toContainText("João");
  await page.getByLabel("Buscar contas", { exact: true }).fill(sufixo);
  await filtros(page);
  await page.getByLabel("Situação", { exact: true }).selectOption("INATIVO");
  await expect(page.locator(".mt-access-table tbody tr")).toHaveCount(1);
  await expect(page.locator(".mt-access-table")).toContainText("Inativa");
  await page.getByLabel("Perfil", { exact: true }).selectOption("ADMINISTRADOR");
  await expect(page.getByRole("heading", { name: "Nenhuma conta encontrada", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Limpar busca e filtros", exact: true }).click();
  await expect(page.getByLabel("Buscar contas", { exact: true })).toHaveValue("");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("contas-lista.png"), fullPage: true });
});

test("cadastro sob demanda mantém foco, senha protegida e primeiro acesso obrigatório", async ({ page, request }, info) => {
  await abrir(page, await admin(request));
  const nova = page.getByRole("button", { name: "Nova conta", exact: true });
  await nova.click();
  let dialogo = page.getByRole("dialog", { name: "Nova conta", exact: true });
  await expect(dialogo.getByLabel("Nome completo", { exact: true })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(dialogo).toHaveCount(0); await expect(nova).toBeFocused();
  await nova.click(); dialogo = page.getByRole("dialog", { name: "Nova conta", exact: true });
  const email = `${randomUUID()}@agricycle.local`;
  await dialogo.getByLabel("Nome completo", { exact: true }).fill("Marina da avaliação");
  await dialogo.getByLabel("E-mail", { exact: true }).fill(email);
  const senha = dialogo.getByLabel("Senha temporária", { exact: true });
  await senha.fill("Temporaria123!"); await expect(senha).toHaveAttribute("type", "password");
  await dialogo.getByRole("button", { name: "Mostrar senha", exact: true }).click(); await expect(senha).toHaveAttribute("type", "text");
  await dialogo.getByRole("button", { name: "Ocultar senha", exact: true }).click();
  await dialogo.getByLabel("Perfil de acesso", { exact: true }).selectOption("ADMINISTRADOR");
  await expect(dialogo).toContainText("consulta todos os Projetos em somente leitura");
  await dialogo.getByLabel("Perfil de acesso", { exact: true }).selectOption("USUARIO");
  await page.screenshot({ path: info.outputPath("nova-conta.png"), fullPage: true });
  await dialogo.getByRole("button", { name: "Criar conta", exact: true }).click();
  await expect(dialogo).toHaveCount(0);
  await expect(page.getByRole("status").filter({ hasText: "Conta de Marina da avaliação criada" })).toBeVisible();
  await page.getByLabel("Buscar contas", { exact: true }).fill(email);
  await expect(page.locator(".mt-access-table")).toContainText("Troca de senha pendente");
  await expect(page.locator(".mt-access-table")).toContainText("Assistente técnico");
  const entrada = await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } });
  expect(entrada.ok()).toBeTruthy(); expect((await entrada.json()).exigeTrocaSenha).toBeTruthy();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("erro de consulta permite tentar novamente e conflito preserva o cadastro", async ({ page, request }) => {
  const token = await admin(request);
  await page.route("**/api/admin/usuarios", async route => {
    if (route.request().method() === "GET") await route.fulfill({ status: 503, contentType: "application/json", body: JSON.stringify({ message: "Contas indisponíveis nesta tentativa." }) });
    else await route.continue();
  });
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/"); await page.getByRole("button", { name: "Contas de acesso", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("Contas indisponíveis");
  await expect(page.getByText("Consulta de contas indisponível.", { exact: true })).toHaveCount(0);
  await page.unroute("**/api/admin/usuarios");
  await page.getByRole("button", { name: "Tentar novamente", exact: true }).click();
  await expect(page.locator(".mt-access-table")).toContainText("admin@agricycle.local");
  await page.getByRole("button", { name: "Nova conta", exact: true }).click();
  const dialogo = page.getByRole("dialog", { name: "Nova conta", exact: true });
  await dialogo.getByLabel("Nome completo", { exact: true }).fill("Cadastro em conflito");
  await dialogo.getByLabel("E-mail", { exact: true }).fill("admin@agricycle.local");
  await dialogo.getByLabel("Senha temporária", { exact: true }).fill("Temporaria123!");
  await dialogo.getByRole("button", { name: "Criar conta", exact: true }).click();
  await expect(dialogo.getByRole("alert")).toBeVisible();
  await expect(dialogo.getByLabel("Nome completo", { exact: true })).toHaveValue("Cadastro em conflito");
  await expect(dialogo.getByLabel("E-mail", { exact: true })).toHaveValue("admin@agricycle.local");
});
