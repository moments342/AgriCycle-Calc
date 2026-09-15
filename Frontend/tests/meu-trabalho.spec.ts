import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";

test("concilia duas abas e copia, reordena e remove etapas por identidade", async ({ page, request, context }, testInfo) => {
  const token = await sessaoAtiva(request, page), headers = { Authorization: `Bearer ${token}` };
  const projeto = await (await request.post(`${backend}/api/trabalho/projetos`, { headers, data: { nome: "Concorrência agrícola", versaoEsperada: 0, chaveIdempotente: randomUUID() } })).json();
  const fazenda = await (await request.post(`${backend}/api/trabalho/projetos/${projeto.id}/fazendas`, { headers, data: { nome: "Fazenda", areaTotal: "100", areaProdutiva: "100", talhoes: [], regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", versaoEsperada: 1, chaveIdempotente: randomUUID() } })).json();
  const inv = await (await request.post(`${backend}/api/trabalho/fazendas/${fazenda.id}/inventarios`, { headers, data: { nome: "Cópias e conflito", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], versaoEsperada: 1, chaveIdempotente: randomUUID() } })).json();
  const primeiro = await (await request.post(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers, data: { versaoEsperada: 1, chaveIdempotente: randomUUID() } })).json();
  const segundo = await (await request.post(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers, data: { versaoEsperada: 2, chaveIdempotente: randomUUID() } })).json();
  async function abrir(p: Page) { await p.goto("/"); await p.getByRole("button", { name: "Abrir inventário Cópias e conflito", exact: true }).click(); await p.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click(); }
  await abrir(page);
  const outra = await context.newPage(); await abrir(outra);
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Primeira aba");
  await expect(page.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  await outra.getByLabel("Nome do Ciclo", { exact: true }).fill("Segunda aba");
  await expect(outra.getByRole("alert")).toContainText("Outra aba");
  await outra.getByRole("button", { name: "Comparar com o servidor", exact: true }).click();
  await expect(outra.getByText("Primeira aba · Cultura pendente", { exact: true })).toBeVisible();
  await outra.screenshot({ path: testInfo.outputPath("ciclo-conflito.png"), fullPage: true });
  await outra.getByRole("button", { name: "Usar meus campos após comparação", exact: true }).click();
  await expect(outra.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  expect((await (await request.get(`${backend}/api/trabalho/ciclos/${primeiro.id}`, { headers })).json()).documento.nome).toBe("Segunda aba");
  await outra.getByRole("button", { name: "Etapas agrícolas", exact: true }).click();
  await outra.getByLabel("Etapa a adicionar", { exact: true }).selectOption("PLANTIO"); await outra.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await outra.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await outra.getByLabel("Produto ou operação", { exact: true }).fill("Sementes"); await outra.getByLabel("Quantidade", { exact: true }).fill("0");
  await outra.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await outra.getByRole("region", { name: "Entrada 2", exact: true }).getByLabel("Produto ou operação", { exact: true }).fill("Inoculante");
  await outra.getByRole("button", { name: "Mover entrada 2 para cima", exact: true }).click();
  await expect(outra.getByRole("region", { name: "Entrada 1", exact: true }).getByLabel("Produto ou operação", { exact: true })).toHaveValue("Inoculante");
  await outra.getByRole("button", { name: "Copiar para outro Ciclo", exact: true }).click();
  await outra.getByLabel("Ciclo de destino", { exact: true }).selectOption(segundo.id);
  await outra.getByRole("button", { name: "Confirmar cópia", exact: true }).click();
  await expect(outra.getByText("Etapa copiada. As próximas edições serão independentes.", { exact: true })).toBeVisible();
  const ler = async (id: string) => (await (await request.get(`${backend}/api/trabalho/ciclos/${id}`, { headers })).json()).documento;
  const original = await ler(primeiro.id), copia = await ler(segundo.id);
  expect(copia.etapas[0].id).not.toBe(original.etapas[0].id);
  expect(copia.etapas[0].entradas[0].id).not.toBe(original.etapas[0].entradas[0].id);
  expect(copia.etapas[0].entradas.map((i: { produto: string }) => i.produto)).toEqual(["Inoculante", "Sementes"]);
  await outra.getByRole("button", { name: "Copiar para outro Ciclo", exact: true }).click();
  await outra.getByLabel("Ciclo de destino", { exact: true }).selectOption(segundo.id);
  const foraDaTela = await (await request.get(`${backend}/api/trabalho/ciclos/${primeiro.id}`, { headers })).json();
  await request.put(`${backend}/api/trabalho/ciclos/${primeiro.id}/documento`, { headers, data: { documento: { ...foraDaTela.documento, nome: "Alterado por outra aba" }, versaoEsperada: foraDaTela.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  const conflitoCopia = outra.waitForResponse(r => r.url().endsWith("/copiar-etapa"));
  await outra.getByRole("button", { name: "Confirmar cópia", exact: true }).click();
  expect((await conflitoCopia).status()).toBe(409);
  expect((await ler(segundo.id)).etapas).toHaveLength(1);
  await outra.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await outra.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await outra.getByLabel("Etapa a adicionar", { exact: true }).selectOption("COLHEITA"); await outra.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await outra.getByRole("button", { name: "Mover etapa 2 para cima", exact: true }).click();
  await outra.getByRole("button", { name: "2. Plantio / semeadura", exact: true }).click();
  await outra.getByRole("region", { name: "Entrada 1", exact: true }).getByRole("button", { name: "Remover entrada", exact: true }).click();
  await outra.getByRole("button", { name: "Remover etapa", exact: true }).click();
  await expect(outra.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  expect((await ler(primeiro.id)).etapas.map((e: { tipo: string }) => e.tipo)).toEqual(["COLHEITA"]);
  expect((await ler(segundo.id)).etapas[0].entradas).toHaveLength(2);
  expect(await outra.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await outra.close();
});

test("salva Ciclo incompleto, organiza etapas e retoma após falha de rede e nova sessão", async ({ page, request }, testInfo) => {
  const token = await sessaoAtiva(request, page);
  const headers = { Authorization: `Bearer ${token}` };
  const sessao = await (await request.get(`${backend}/api/autenticacao/sessao`, { headers })).json();
  const projeto = await (await request.post(`${backend}/api/trabalho/projetos`, { headers, data: { nome: "Ciclos reais", versaoEsperada: 0, chaveIdempotente: randomUUID() } })).json();
  const fazenda = await (await request.post(`${backend}/api/trabalho/projetos/${projeto.id}/fazendas`, { headers, data: {
    nome: "Ciclos", areaTotal: "120", areaProdutiva: "100", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  } })).json();
  await request.post(`${backend}/api/trabalho/fazendas/${fazenda.id}/inventarios`, { headers, data: {
    nome: "Safra dos Ciclos", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  } });
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir inventário Safra dos Ciclos", exact: true }).click();
  const criadoPromise = page.waitForResponse(r => r.url().endsWith("/ciclos") && r.request().method() === "POST");
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  const criado = await (await criadoPromise).json();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Soja verão");
  await expect(page.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  await page.getByRole("button", { name: "Produção", exact: true }).click();
  let perder = true;
  await page.route(`**/ciclos/${criado.id}/documento`, async route => {
    if (perder) { expect((await route.fetch()).ok()).toBeTruthy(); perder = false; await route.abort("failed"); }
    else await route.continue();
  });
  await page.getByLabel("Produção colhida", { exact: true }).fill("1,230000");
  await expect(page.getByRole("alert")).toContainText("confirmação");
  await page.getByRole("button", { name: "Tentar salvar novamente", exact: true }).click();
  await expect(page.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  await page.getByRole("button", { name: "Etapas agrícolas", exact: true }).click();
  await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await expect(page.getByText("Distribuição por Talhão: Não aplicável. O Inventário foi preparado sem Talhões.", { exact: true })).toBeVisible();
  await expect(page.getByLabel("Situação da entrada", { exact: true }).locator('option[value="NAO_APLICAVEL"]')).toHaveCount(0);
  await page.getByLabel("Produto ou operação", { exact: true }).fill("Ureia");
  await page.getByLabel("Quantidade", { exact: true }).fill("100,000001");
  await expect(page.getByRole("status").filter({ hasText: "Salvo no servidor" })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
  await page.screenshot({ path: testInfo.outputPath("ciclo-etapas.png"), fullPage: true });
  await page.getByRole("button", { name: "Sair", exact: true }).click();
  await page.getByLabel("E-mail", { exact: true }).fill(sessao.email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra dos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Retomar Ciclo 1", exact: true }).click();
  await expect(page.getByLabel("Produto ou operação", { exact: true })).toHaveValue("Ureia");
  await expect(page.getByLabel("Quantidade", { exact: true })).toHaveValue("100,000001");
  await page.getByRole("button", { name: "Produção", exact: true }).click();
  await expect(page.getByLabel("Produção colhida", { exact: true })).toHaveValue("1,230000");
});

test("prepara Inventários independentes e reabre a Revisão por Meu trabalho e Fazenda", async ({ page, request }, testInfo) => {
  const token = await sessaoAtiva(request, page);
  const headers = { Authorization: `Bearer ${token}` };
  const sessao = await (await request.get(`${backend}/api/autenticacao/sessao`, { headers })).json();
  const projeto = await (await request.post(`${backend}/api/trabalho/projetos`, { headers, data: {
    nome: "Inventários reais", versaoEsperada: 0, chaveIdempotente: randomUUID(),
  } })).json();
  const fazenda = await (await request.post(`${backend}/api/trabalho/projetos/${projeto.id}/fazendas`, { headers, data: {
    nome: "Horizonte", produtor: "Maria", areaTotal: "120", areaProdutiva: "100", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: [{ nome: "Norte", area: "60" }, { nome: "Sul", area: "40" }], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  } })).json();
  await page.goto("/");
  await page.getByRole("button", { name: "Abrir projeto Inventários reais", exact: true }).click();
  await page.getByRole("button", { name: "Abrir Fazenda Horizonte", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Safra detalhada");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  await page.getByRole("radio", { name: "Com Talhões", exact: true }).check();
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  await expect(page.getByRole("alert")).toHaveText("Selecione ao menos um Talhão.");
  await page.getByRole("checkbox", { name: "Norte · 60 ha", exact: true }).check();
  await expect(page.getByRole("alert")).not.toBeVisible();
  await page.getByRole("button", { name: "Conferir contexto ambiental", exact: true }).click();
  await expect(page.getByText("5,383696842944581", { exact: true })).toBeVisible();
  await page.getByLabel("Condição climática", { exact: true }).selectOption("COOL");
  await page.screenshot({ path: testInfo.outputPath("preparar-inventario.png"), fullPage: true });
  let perderResposta = true;
  await page.route(`**/fazendas/${fazenda.id}/inventarios`, async route => {
    if (perderResposta && route.request().method() === "POST") {
      expect((await route.fetch()).ok()).toBeTruthy();
      perderResposta = false;
      await route.abort("failed");
    } else await route.continue();
  });
  const criacao = page.waitForResponse(response => response.url().endsWith(`/fazendas/${fazenda.id}/inventarios`) && response.request().method() === "POST");
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page.getByLabel("Nome do inventário", { exact: true })).toHaveValue("Safra detalhada");
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  const criado = await (await criacao).json();
  expect(await (await request.get(`${backend}/api/trabalho/fazendas/${fazenda.id}/inventarios`, { headers })).json()).toHaveLength(1);
  await expect(page.getByRole("heading", { name: "Safra detalhada", exact: true })).toBeVisible();
  await expect(page.getByText("Revisão 1 · Rascunho", { exact: true })).toBeVisible();
  await expect(page.getByText("Frio (Cool)", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Inventários da Fazenda", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Safra consolidada");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  await page.getByRole("radio", { name: "Sem Talhões", exact: true }).check();
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Safra consolidada", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Sair", exact: true }).click();
  await page.getByLabel("E-mail", { exact: true }).fill(sessao.email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  const leitura = page.waitForResponse(response => response.url().endsWith(`/inventarios/${criado.id}`));
  await page.getByRole("button", { name: "Abrir inventário Safra detalhada", exact: true }).click();
  expect((await (await leitura).json()).revisao.id).toBe(criado.revisao.id);
  await expect(page.getByRole("heading", { name: "Safra detalhada", exact: true })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath("inventario-reaberto.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
});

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
