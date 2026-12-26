import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
async function preparar(request: APIRequestContext, page: Page) {
  const email = `historico-${randomUUID()}@agricycle.local`;
  const login = async (email: string, senha: string) => (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha } })).json();
  const admin = await login("admin@agricycle.local", "AdminP03!");
  await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${admin.token}` }, data: { nome: "Assistente do histórico", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
  const temporario = await login(email, "Temporaria123!");
  await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${temporario.token}` }, data: { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" } });
  const { token } = await login(email, "Definitiva123!");
  const headers = { Authorization: `Bearer ${token}` };
  async function post(path: string, data: object) {
    const r = await request.post(backend + path, { headers, data });
    expect(r.ok(), await r.text()).toBeTruthy(); return r.json();
  }
  const culturas = await (await request.get(`${backend}/api/culturas`, { headers })).json();
  const criar = async (nome: string, hectares: number, dataReferencia: string, tipo: string, entrada: object) => {
    const f = await post("/api/fazendas", { nome, hectaresTotais: 100, hectaresProdutivos: 80, produtividadeTonHa: 3, localizacao: "Local antigo" });
    const t = await post(`/api/fazendas/${f.id}/talhoes`, { nome: "Talhão " + nome, hectares, culturaId: culturas[0].id });
    const c = await post("/api/emissoes/cadastros", { talhaoId: t.id, dataReferencia });
    await post(`/api/emissoes/cadastros/${c.id}/calcular-${tipo}`, entrada);
    return c.id;
  };
  const co2 = await criar("Horizonte", 10, "2025-06-01", "co2-fossil", { calcarioNaoDolomiticoKg: 1000, calcarioDolomiticoKg: 0, ureiaKg: 0, uanKg: 0, uasKg: 0 });
  const amonia = await criar("Boa Vista", 8, "2024-05-01", "amonia", { fertilizantesMinerais: [], manures: [], vinhacas: [{ volume: 120, unidade: "M3_HA" }] });
  await page.addInitScript(t => localStorage.setItem("agricycle-p03-token", t), token);
  await page.goto("/");
  await page.getByRole("button", { name: "Projetos cadastrados", exact: true }).click();
  return { headers, co2, amonia, token, adminToken: admin.token as string };
}

test("seleciona o registro, preserva histórico e executa com contexto confirmado", async ({ page, request }, info) => {
  const { headers, co2, amonia } = await preparar(request, page);
  await expect(page.getByRole("heading", { name: "Projetos cadastrados", exact: true })).toBeVisible();
  await page.getByRole("combobox", { name: "Tipo de registro", exact: true }).selectOption("AMONIA_BR");
  await expect(page.getByRole("button", { name: "Consultar Horizonte", exact: true })).toHaveCount(0);
  await page.getByRole("combobox", { name: "Tipo de registro", exact: true }).selectOption("");
  await page.getByLabel("Buscar Fazenda, Talhão ou data").fill("01/05/2024");
  await expect(page.getByRole("button", { name: "Consultar Boa Vista", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Consultar Horizonte", exact: true })).toHaveCount(0);
  await page.getByLabel("Buscar Fazenda, Talhão ou data").fill("inexistente");
  await expect(page.getByRole("heading", { name: "Nenhum registro corresponde à busca" })).toBeVisible();
  await page.getByLabel("Buscar Fazenda, Talhão ou data").fill("");
  await page.screenshot({ path: info.outputPath("lista.png"), fullPage: true });
  await expect(page.getByRole("button", { name: "Preparar nova execução" })).toHaveCount(0);
  await page.getByRole("button", { name: "Consultar Boa Vista", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Boa Vista · Talhão Boa Vista" })).toBeFocused();
  await expect(page.getByText("120,00", { exact: true }).first()).toBeVisible();
  await page.getByRole("button", { name: "Voltar à lista" }).click();
  const abrir = page.getByRole("button", { name: "Consultar Horizonte", exact: true });
  await abrir.focus(); await page.keyboard.press("Enter");
  await expect(page.getByRole("heading", { name: "Horizonte · Talhão Horizonte" })).toBeFocused();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("consulta.png"), fullPage: true });
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await expect(page.getByRole("heading", { name: "Preparar nova execução" })).toBeFocused();
  await expect(page.getByLabel("Fonte dos dados confirmados")).toHaveCount(0);
  await page.getByLabel("Área confirmada (ha)", { exact: true }).fill("20");
  await page.getByLabel("Produção confirmada (t)", { exact: true }).fill("40");
  await page.getByLabel("Cultura confirmada").fill("Milho");
  await page.getByLabel("Início do período").fill("2025-01-01");
  await page.getByLabel("Fim do período").fill("2025-12-31");
  await page.getByLabel("Motivo da nova execução").fill("Correção da área conferida");
  await page.getByLabel("Ureia (kg)", { exact: true }).fill("0.0000000000000001");
  await page.screenshot({ path: info.outputPath("edicao.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  page.once("dialog", d => d.dismiss());
  await page.getByRole("button", { name: "Meus projetos", exact: true }).first().click();
  await expect(page.getByLabel("Área confirmada (ha)", { exact: true })).toHaveValue("20,00");
  page.once("dialog", d => d.dismiss());
  await page.goto(`/#calculos-anteriores/${amonia}`);
  await expect(page).toHaveURL(new RegExp(co2 + "$"));
  await expect(page.getByLabel("Área confirmada (ha)", { exact: true })).toHaveValue("20,00");
  await page.route("**/calculos-anteriores/*/execucoes", route => route.abort("failed"), { times: 1 });
  await page.getByRole("button", { name: "Salvar nova execução" }).click();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page.getByLabel("Produção confirmada (t)", { exact: true })).toHaveValue("40,00");
  let liberar!: () => void;
  const aguardando = new Promise<void>(resolve => { liberar = resolve; });
  await page.route("**/calculos-anteriores/*/execucoes", async route => { await aguardando; await route.continue(); }, { times: 1 });
  await page.getByRole("button", { name: "Salvar nova execução" }).click();
  await expect(page.getByText("Salvando a execução. Aguarde a confirmação antes de sair.")).toBeVisible();
  await page.getByRole("button", { name: "Voltar à lista" }).click();
  await page.getByRole("button", { name: "Meus projetos", exact: true }).first().click();
  await expect(page.getByLabel("Área confirmada (ha)", { exact: true })).toHaveValue("20,00");
  liberar();
  await expect(page.getByText("Nova execução avulsa · não integra Inventário", { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByRole("heading", { name: "Horizonte · Talhão Horizonte" })).toBeVisible();
  await page.getByRole("link", { name: "Ir para o conteúdo" }).focus();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("heading", { name: "Projetos cadastrados", exact: true })).toBeFocused();
  await expect(page).toHaveURL(new RegExp(co2 + "$"));
  const detalhe = await (await request.get(`${backend}/api/trabalho/calculos-anteriores/${co2}`, { headers })).json();
  expect(detalhe.historico).toHaveLength(2);
  expect(detalhe.historico[1].entrada.ureiaKg).toBe("0.0000000000000001");
  expect(Number(detalhe.historico[0].resultado.co2FossilKgHa)).toBe(44);
  expect(Number(detalhe.historico[1].resultado.co2FossilKgHa)).toBe(22);
  await page.screenshot({ path: info.outputPath("execucao.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Voltar a Meus projetos", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Meus projetos", exact: true })).toBeVisible();
});

test("confirma aplicações de amônia e não substitui um registro indisponível", async ({ page, request }, info) => {
  const { headers, amonia } = await preparar(request, page);
  await page.getByRole("button", { name: "Consultar Boa Vista", exact: true }).click();
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await expect(page.getByLabel("Área confirmada (ha)", { exact: true })).toHaveValue("");
  await expect(page.getByLabel("Volume na unidade informada")).toHaveValue("120,00");
  await page.getByLabel("Volume na unidade informada").fill("120000");
  await page.getByRole("combobox", { name: "Unidade", exact: true }).selectOption("L_HA");
  await expect(page.getByLabel("Nitrogênio total (kg N/m³)", { exact: true })).toHaveCount(0);
  await page.getByLabel("Área confirmada (ha)", { exact: true }).fill("8");
  await page.getByLabel("Produção confirmada (t)", { exact: true }).fill("24");
  await page.getByLabel("Cultura confirmada").fill("Cana-de-açúcar");
  await page.getByLabel("Início do período").fill("2024-01-01");
  await page.getByLabel("Fim do período").fill("2024-12-31");
  await page.getByLabel("Motivo da nova execução").fill("Conferência do volume em litros por hectare");
  const confirmacao = page.getByRole("checkbox", { name: "Conferi todas as aplicações", exact: false });
  await page.getByRole("button", { name: "Salvar nova execução" }).click();
  await expect(confirmacao).not.toBeChecked();
  expect(await confirmacao.evaluate((e: HTMLInputElement) => e.validity.valueMissing)).toBeTruthy();
  await confirmacao.check();
  await page.screenshot({ path: info.outputPath("amonia-edicao.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Salvar nova execução" }).click();
  await expect(page.getByText("Nova execução avulsa · não integra Inventário", { exact: true })).toBeVisible();
  const detalhe = await (await request.get(`${backend}/api/trabalho/calculos-anteriores/${amonia}`, { headers })).json();
  expect(detalhe.historico).toHaveLength(2);
  expect(detalhe.historico[1].entrada.vinhacas[0].nitrogenioTotalKgNM3).toBeNull();
  expect(detalhe.historico[1].entrada.vinhacas[0].personalizacao.ativo).toBe(false);
  expect(Number(detalhe.historico[1].resultado.totalKgNh3Ha)).toBe(16.611429);
  await page.goto(`/#calculos-anteriores/${randomUUID()}`);
  await expect(page.getByRole("alert")).toContainText("Não encontramos este cálculo anterior");
  await expect(page.getByRole("button", { name: "Preparar nova execução" })).toHaveCount(0);
  await page.getByRole("button", { name: "Voltar à lista" }).click();
  await expect(page.getByRole("button", { name: "Consultar Boa Vista", exact: true })).toBeVisible();
});

async function confirmarContexto(page: Page, amonia = false) {
  await page.getByLabel("Área confirmada (ha)", { exact: true }).fill("20");
  await page.getByLabel("Produção confirmada (t)", { exact: true }).fill("40");
  await page.getByLabel("Cultura confirmada").fill("Milho");
  await page.getByLabel("Início do período").fill("2025-01-01");
  await page.getByLabel("Fim do período").fill("2025-12-31");
  await page.getByLabel("Motivo da nova execução").fill("Conferência sem citação");
  if (amonia) await page.getByRole("checkbox", { name: "Conferi todas as aplicações" }).check();
}
async function ajuda(page: Page, sobre: string, toque: boolean) {
  const botao = page.getByRole("button", { name: `Ajuda sobre ${sobre}`, exact: true });
  await expect(botao).toHaveAttribute("aria-expanded", "false");
  if (toque) await botao.dispatchEvent("click", { pointerType: "touch" });
  else { await botao.focus(); await page.keyboard.press("Enter"); }
  await expect(page.getByRole("region", { name: `Ajuda: ${sobre}`, exact: true })).toBeVisible();
  await botao.focus(); await page.keyboard.press("Escape");
  await expect(botao).toBeFocused(); await expect(botao).toHaveAttribute("aria-expanded", "false");
}

test("personaliza só vinhaça, guarda ajustes desligados e mantém vazio pendente ao reabrir", async ({ page, request }, info) => {
  const { headers, amonia } = await preparar(request, page);
  const path = `${backend}/api/trabalho/calculos-anteriores/${amonia}`;
  const original = await (await request.get(path, { headers })).json();
  await page.getByRole("button", { name: "Consultar Boa Vista", exact: true }).click();
  await ajuda(page, "consulta de cálculos anteriores", info.project.name === "celular");
  expect((await (await request.get(path, { headers })).json())).toEqual(original);
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await ajuda(page, "contexto da execução avulsa", false);
  await ajuda(page, "referência da vinhaça 1", info.project.name === "celular");
  await expect(page.getByRole("region", { name: "Ajuda: referência da vinhaça 1" })).toHaveCount(0);
  await expect(page.getByLabel("pH do solo", { exact: true })).toBeVisible();
  await expect(page.getByRole("checkbox", { name: "Usar fatores personalizados na vinhaça 1", exact: true })).not.toBeChecked();
  await page.getByRole("checkbox", { name: "Usar fatores personalizados na vinhaça 1", exact: true }).check();
  await expect(page.getByLabel("Nitrogênio total (kg N/m³)", { exact: true })).toHaveCount(0);
  await page.getByRole("checkbox", { name: "Personalizar nitrogênio total da vinhaça 1", exact: true }).check();
  const teor = page.getByLabel("Nitrogênio total (kg N/m³)", { exact: true });
  await teor.fill("0"); await confirmarContexto(page, true);
  await page.getByRole("button", { name: "Salvar nova execução", exact: true }).click();
  await expect(page.getByText("Nova execução avulsa · não integra Inventário", { exact: true })).toBeVisible();
  await page.reload();
  let salvo = await (await request.get(path, { headers })).json();
  expect(Number(salvo.historico[1].resultado.totalKgNh3Ha)).toBe(0);
  expect(salvo.historico[0]).toEqual(original.historico[0]);
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await expect(teor).toHaveValue("0,00");
  await expect(page.getByLabel("Área confirmada (ha)", { exact: true })).toHaveValue("");
  await page.getByRole("checkbox", { name: "Usar fatores personalizados na vinhaça 1", exact: true }).uncheck();
  await expect(teor).toHaveCount(0); await confirmarContexto(page, true);
  await page.getByRole("button", { name: "Salvar nova execução", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Preparar nova execução", exact: true })).toHaveCount(0);
  await page.reload();
  salvo = await (await request.get(path, { headers })).json();
  expect(salvo.historico).toHaveLength(3);
  expect(Number(salvo.historico[2].resultado.totalKgNh3Ha)).toBe(16.611429);
  expect(salvo.historico[2].entrada.vinhacas[0].nitrogenioTotalKgNM3).toBe("0");
  expect(salvo.historico[2].entrada.vinhacas[0].personalizacao.campos).toEqual(["nitrogenioTotalKgNM3"]);
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await page.getByRole("checkbox", { name: "Usar fatores personalizados na vinhaça 1", exact: true }).check();
  await expect(teor).toHaveValue("0,00"); await teor.fill(""); await confirmarContexto(page, true);
  await page.getByRole("button", { name: "Salvar nova execução", exact: true }).click();
  expect(await teor.evaluate((e: HTMLInputElement) => e.validity.valueMissing)).toBeTruthy();
  await expect(page.getByText("Informe o nitrogênio total da vinhaça ou escolha Voltar ao valor default.")).toBeVisible();
  expect((await (await request.get(path, { headers })).json()).historico).toHaveLength(3);
  await page.getByRole("button", { name: "Voltar ao valor default", exact: true }).click();
  await expect(teor).toHaveCount(0);
  await page.getByRole("button", { name: "Salvar nova execução", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Preparar nova execução", exact: true })).toHaveCount(0);
  await page.reload();
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await expect(page.getByRole("checkbox", { name: "Personalizar nitrogênio total da vinhaça 1", exact: true })).not.toBeChecked();
  await page.getByRole("checkbox", { name: "Personalizar nitrogênio total da vinhaça 1", exact: true }).check();
  await expect(teor).toHaveValue("");
  await page.screenshot({ path: info.outputPath("personalizacao-pendente.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("mantém dados obrigatórios, conflito explícito e repetição idempotente sem duplicata", async ({ page, request }, info) => {
  const { headers, co2 } = await preparar(request, page);
  const path = `${backend}/api/trabalho/calculos-anteriores/${co2}`;
  await page.getByRole("button", { name: "Consultar Horizonte", exact: true }).click();
  await page.getByRole("button", { name: "Preparar nova execução" }).click();
  await confirmarContexto(page);
  const massa = page.getByLabel("Calcário não dolomítico (kg)", { exact: true }); await massa.fill("");
  await page.getByRole("button", { name: "Salvar nova execução", exact: true }).click();
  expect(await massa.evaluate((e: HTMLInputElement) => e.validity.valueMissing)).toBeTruthy();
  expect((await (await request.get(path, { headers })).json()).historico).toHaveLength(1);
  await massa.fill("1000");
  const comando = { tipoEsperado: "CO2_FOSSIL", aplicacoesConferidas: false, versaoEsperada: 0, chaveIdempotente: randomUUID(), motivo: "Outra sessão",
    contexto: { areaHa: "20", producaoTon: "40", cultura: "Milho", dataInicial: "2025-01-01", dataFinal: "2025-12-31" },
    entrada: { calcarioNaoDolomiticoKg: "1000", calcarioDolomiticoKg: "0", ureiaKg: "0", uanKg: "0", uasKg: "0" } };
  const primeiro = await request.post(path + "/execucoes", { headers, data: comando }); expect(primeiro.ok()).toBeTruthy();
  const repetido = await request.post(path + "/execucoes", { headers, data: comando }); expect(await repetido.json()).toEqual(await primeiro.json());
  await page.getByRole("button", { name: "Salvar nova execução", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("Outra execução foi salva");
  await expect(page.getByLabel("Produção confirmada (t)", { exact: true })).toHaveValue("40,00");
  expect((await (await request.get(path, { headers })).json()).historico).toHaveLength(2);
  await page.screenshot({ path: info.outputPath("conflito.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("administrador consulta referências e ajuda sem editar e outros tipos continuam em consulta", async ({ page, request, browser }, info) => {
  const { headers, co2, adminToken } = await preparar(request, page);
  const path = `${backend}/api/trabalho/calculos-anteriores/${co2}`;
  const comando = { tipoEsperado: "CO2_FOSSIL", aplicacoesConferidas: false, versaoEsperada: 0, chaveIdempotente: randomUUID(), motivo: "Registro histórico com referência",
    contexto: { areaHa: "20", producaoTon: "40", cultura: "Milho", dataInicial: "2025-01-01", dataFinal: "2025-12-31", fonte: "Caderno histórico consultável" },
    entrada: { calcarioNaoDolomiticoKg: "1000", calcarioDolomiticoKg: "0", ureiaKg: "0", uanKg: "0", uasKg: "0" } };
  const r = await request.post(path + "/execucoes", { headers, data: comando }); expect(r.ok()).toBeTruthy(); const antes = await r.json();
  const context = await browser.newContext({ viewport: info.project.use.viewport, hasTouch: info.project.name === "celular" });
  const consulta = await context.newPage();
  await consulta.addInitScript(token => localStorage.setItem("agricycle-p03-token", token), adminToken);
  await consulta.goto(`http://127.0.0.1:15173/#calculos-anteriores/${co2}`);
  await expect(consulta.getByRole("button", { name: "Preparar nova execução", exact: true })).toHaveCount(0);
  await ajuda(consulta, "consulta de cálculos anteriores", false);
  if (info.project.name === "celular") {
    await consulta.getByRole("button", { name: "Ajuda sobre consulta de cálculos anteriores", exact: true }).tap();
    await expect(consulta.getByRole("region", { name: "Ajuda: consulta de cálculos anteriores", exact: true })).toBeVisible();
    await consulta.getByRole("button", { name: "Fechar ajuda", exact: true }).tap();
  }
  await expect(consulta.getByText("Caderno histórico consultável", { exact: true })).not.toBeVisible();
  await consulta.getByText("Referência histórica", { exact: true }).click();
  await expect(consulta.getByText("Caderno histórico consultável", { exact: true })).toBeVisible();
  await consulta.reload();
  await expect(consulta.getByText("Referência histórica", { exact: true })).toBeVisible();
  expect((await (await request.get(path, { headers })).json())).toEqual(antes);
  await consulta.screenshot({ path: info.outputPath("administrador-historico.png"), fullPage: true });
  expect(await consulta.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  const negado = await request.post(path + "/execucoes", { headers: { Authorization: `Bearer ${adminToken}` }, data: comando }); expect(negado.status()).toBe(403);
  await context.close();
  const cadastro = await (await request.get(`${backend}/api/emissoes/cadastros/${co2}`, { headers })).json();
  for (const [tipo, entrada] of [
    ["luc-brluc", { emissaoLucTco2HaAno: "0" }],
    ["pesticidas-pestlci", { unidadeTerritorialRegional: "AGRESTE ALAGOANO", aplicacoes: [{ produto: "Herbicida", substancia: "Atrazine", tipoCatalogo: "INVENTORIED", quantidadeAplicada: "1", unidadeQuantidade: "kg/ha", fonteValoresPestLci: "Documento externo histórico", distribuicaoInicial: { airKgHa: "1" }, emissoesSecundarias: {} }] }],
  ] as const) {
    const criado = await request.post(`${backend}/api/emissoes/cadastros`, { headers, data: { talhaoId: cadastro.talhaoId, dataReferencia: "2025-07-01" } }); expect(criado.ok()).toBeTruthy();
    const id = (await criado.json()).id;
    const calculado = await request.post(`${backend}/api/emissoes/cadastros/${id}/calcular-${tipo}`, { headers, data: entrada }); expect(calculado.ok()).toBeTruthy();
    await page.goto(`/#calculos-anteriores/${id}`);
    await expect(page.getByRole("heading", { name: "Consulta do registro", exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Preparar nova execução", exact: true })).toHaveCount(0);
    await ajuda(page, "consulta de cálculos anteriores", false);
  }
  const isolado = await browser.newContext({ baseURL: "http://127.0.0.1:15173", viewport: info.project.use.viewport });
  const outro = await isolado.newPage(); await preparar(request, outro);
  await outro.goto(`/#calculos-anteriores/${co2}`);
  await expect(outro.getByRole("alert")).toContainText("Não encontramos este cálculo anterior");
  await expect(outro.getByRole("button", { name: "Preparar nova execução", exact: true })).toHaveCount(0);
  await isolado.close();
});
