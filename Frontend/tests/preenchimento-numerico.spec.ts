import { selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
const errosPorPagina = new WeakMap<Page, string[]>();
test.beforeEach(async ({ page }) => { const erros: string[] = []; errosPorPagina.set(page, erros); page.on("pageerror", error => erros.push(error.message)); });
test.afterEach(async ({ page }) => { expect(errosPorPagina.get(page)).toEqual([]); });

async function preparar(request: APIRequestContext, page: Page, territorial = false) {
  async function post(path: string, data: unknown, token?: string) {
    const response = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy();
    return response.json();
  }
  const email = `preenchimento-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Teste de preenchimento", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Teste de preenchimento", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda fictícia", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "MESORREGIAO:AGRESTE ALAGOANO",
    talhoes: territorial ? [{ nome: "Norte", area: "5" }, { nome: "Sul", area: "5" }] : [], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const ids: string[] = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Teste numérico", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: territorial ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: ids, condicaoClimatica: "WARM", solo: { ph: "6", fonte: "Laudo fictício" }, versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const ciclo = await post(`/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const documento = { ...ciclo.documento, nome: "Ciclo fictício", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30",
    area: medida("2", "ha"), producao: medida("6", "t"), talhaoIds: ids,
    ...(territorial ? { areasTalhoes: ids.map(talhaoId => ({ talhaoId, area: medida("1", "ha") })) } : {}),
  };
  const headers = { Authorization: `Bearer ${token}` };
  const salvamento = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, {
    headers, data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() },
  });
  expect(salvamento.ok(), await salvamento.text()).toBeTruthy();
  async function ler() {
    const response = await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers });
    expect(response.ok()).toBeTruthy(); return (await response.json()).documento;
  }
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Teste numérico", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  return { ler, ids };
}

async function retomar(page: Page, grupo = "Produção e carbono") {
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.reload();
  await page.getByRole("button", { name: "Abrir inventário Teste numérico", exact: true }).click();
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Parâmetros ambientais", exact: true }).click();
  await selecionarGrupoAmbiental(page, grupo);
}

test("unidade antes do número e fontes sobrevivem à edição, ao autosave e à retomada", async ({ page, request }) => {
  const { ler } = await preparar(request, page);
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await page.getByLabel("Unidade de profundidade efetiva de raiz (m)", { exact: true }).selectOption("cm");
  await expect.poll(async () => (await ler()).contextoAmbiental?.profundidadeRaizM).toEqual(medida("", "cm"));
  const raiz = page.getByLabel("Profundidade efetiva de raiz (cm)", { exact: true });
  await raiz.fill("30,125");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await page.getByLabel("Fonte da profundidade efetiva de raiz", { exact: true }).fill("Perfil de solo fictício");
  await expect.poll(async () => (await ler()).contextoAmbiental?.profundidadeRaizM).toEqual(medida("30.125", "cm"));
  await raiz.fill("");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await selecionarParametroAmbiental(page, "fracaoCarbonoMateriaSeca");
  await page.getByLabel("Unidade de fração manual de carbono da matéria seca (fração)", { exact: true }).selectOption("%");
  await selecionarParametroAmbiental(page, "fracaoCarbonoMateriaSeca");
  await page.getByLabel("Fração manual de carbono da matéria seca (%)", { exact: true }).fill("47,5");
  await selecionarParametroAmbiental(page, "fracaoCarbonoMateriaSeca");
  await page.getByLabel("Fonte da fração manual de carbono", { exact: true }).fill("Análise fictícia de carbono");
  await selecionarParametroAmbiental(page, "fracaoCarbonoMateriaSeca");
  await page.getByLabel("Fração manual de carbono da matéria seca (%)", { exact: true }).fill("");
  await expect.poll(async () => (await ler()).contextoCarbono).toMatchObject({
    fracaoCarbonoMateriaSeca: medida("", "%"), fonteFracaoCarbono: "Análise fictícia de carbono",
  });
  await retomar(page);
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await expect(raiz).toHaveValue("");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await expect(page.getByLabel("Fonte da profundidade efetiva de raiz", { exact: true })).toHaveValue("Perfil de solo fictício");
  await selecionarGrupoAmbiental(page, "Produção e carbono");
  await selecionarParametroAmbiental(page, "fracaoCarbonoMateriaSeca");
  await expect(page.getByLabel("Unidade de fração manual de carbono da matéria seca (%)", { exact: true })).toHaveValue("%");
  await selecionarParametroAmbiental(page, "fracaoCarbonoMateriaSeca");
  await expect(page.getByLabel("Fonte da fração manual de carbono", { exact: true })).toHaveValue("Análise fictícia de carbono");
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await raiz.fill("31.25");
  await expect.poll(async () => (await ler()).contextoAmbiental).toMatchObject({
    profundidadeRaizM: medida("31.25", "cm"), origens: { profundidadeRaizM: "Perfil de solo fictício" },
  });
});

test("erros numéricos acessíveis preservam o texto salvo e os limites de cada campo", async ({ page, request }, testInfo) => {
  const { ler } = await preparar(request, page);
  const campos = [page.getByLabel("Irrigação anual (mm/ano)", { exact: true }), page.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true }), page.getByLabel("Teor de Cd (mg/kg MS)", { exact: true })];
  const grupos = ["Água, raízes e nitrogênio", "Erosão e fósforo", "Metais"];
  for (const [indice, campo] of campos.entries()) {
    await selecionarGrupoAmbiental(page, grupos[indice]);
    await selecionarParametroAmbiental(page, ["irrigacaoMmAno", "soloErodidoMedidoKgHaAno", "teoresColheita.valores.cd"][indice]);
    for (const valor of ["abc", "-1", "1e3", "0,1234567", "1000000000000000000"]) {
      await campo.fill(valor); await campo.blur();
      await expect(campo).toHaveAttribute("aria-invalid", "true");
      await expect(campo).toHaveAccessibleDescription(/Informe|Use até/);
    }
    await campo.fill("0"); await campo.blur(); await expect(campo).not.toHaveAttribute("aria-invalid", "true");
  }
  await page.getByRole("button", { name: "Erosão e fósforo", exact: true }).click();
  await campos[1].fill("abc");
  await expect.poll(async () => (await ler()).erosao?.consolidada?.soloErodidoMedidoKgHaAno?.valor).toBe("abc");
  await retomar(page, "Erosão e fósforo");
  await expect(campos[1]).toHaveValue("abc"); await expect(campos[1]).toHaveAttribute("aria-invalid", "true");
  await page.getByRole("button", { name: "Produção e carbono", exact: true }).click();
  await selecionarParametroAmbiental(page, "fracaoMateriaSecaManual");
  await page.getByLabel("Fração manual de matéria seca (fração)", { exact: true }).fill("1,000001");
  await selecionarParametroAmbiental(page, "fracaoMateriaSecaManual");
  await expect(page.getByLabel("Fração manual de matéria seca (fração)", { exact: true })).toHaveAccessibleDescription(/entre zero e 1/);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("button", { name: "Erosão e fósforo", exact: true }).click();
  await campos[1].scrollIntoViewIfNeeded();
  await page.screenshot({ path: testInfo.outputPath("validacao-numerica.png") });
});

test("erosão distingue edição, confirmação, substituição e limpeza no documento salvo", async ({ page, request }, testInfo) => {
  const { ler } = await preparar(request, page);
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  const form = page.getByRole("region", { name: "Erosão e fósforo para água superficial", exact: true });
  const solo = form.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true });
  await solo.fill("1000");
  await form.getByLabel("Fonte de solo erodido medido", { exact: true }).fill("Medição fictícia");
  await solo.fill("");
  await expect(form).toContainText("fatores regionais ainda não confirmados");
  await expect.poll(async () => (await ler()).erosao?.consolidada).toMatchObject({ soloErodidoMedidoKgHaAno: medida("", "kg solo/ha/ano"), origens: { soloErodidoMedidoKgHaAno: "Medição fictícia" } });
  expect((await ler()).erosao.consolidada.fatoresRegionaisConfirmados).not.toBe(true);
  const antes = (await ler()).erosao;
  await form.getByRole("button", { name: "Usar fatores regionais", exact: true }).click();
  const dialogo = page.getByRole("dialog", { name: "Confirmar fatores regionais de erosão", exact: true });
  await dialogo.getByText("Fonte e versão das referências regionais", { exact: true }).click();
  await expect(dialogo).toContainText("fatores-regionais-br.csv");
  await dialogo.getByText("Fonte e versão das referências regionais", { exact: true }).click();
  await dialogo.getByRole("checkbox").check();
  await page.screenshot({ path: testInfo.outputPath("confirmacao-regional.png") });
  await dialogo.getByRole("button", { name: "Manter dados", exact: true }).click();
  expect((await ler()).erosao).toEqual(antes);
  await expect(form.getByRole("button", { name: "Usar fatores regionais", exact: true })).toBeFocused();
  await form.getByRole("button", { name: "Usar fatores regionais", exact: true }).click();
  await dialogo.getByRole("checkbox").check();
  await dialogo.getByRole("button", { name: "Confirmar fatores regionais", exact: true }).click();
  await expect.poll(async () => (await ler()).erosao?.consolidada).toEqual({ fatoresRegionaisConfirmados: true });
  await retomar(page, "Erosão e fósforo");
  await expect(form).toContainText("fatores regionais confirmados");
  await form.getByRole("button", { name: "Limpar contexto de erosão", exact: true }).click();
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  expect((await ler()).erosao.consolidada.fatoresRegionaisConfirmados).toBe(true);
  await form.getByRole("button", { name: "Limpar contexto de erosão", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar limpeza da erosão", exact: true }).click();
  await expect.poll(async () => (await ler()).erosao).toBeUndefined();
});

test("confirmação regional pertence a cada Talhão e conserva ajustes manuais", async ({ page, request }) => {
  const { ler, ids } = await preparar(request, page, true);
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  await page.getByLabel("Fonte territorial da erosão", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  const norte = page.getByRole("region", { name: "Erosão em Norte", exact: true });
  const sul = page.getByRole("region", { name: "Erosão em Sul", exact: true });
  await selecionarParametroAmbiental(page, "kErodibilidade");
  await norte.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true }).fill("0,02");
  await norte.getByLabel("Fonte de k de erodibilidade", { exact: true }).fill("Laudo de Norte");
  await norte.getByRole("button", { name: "Usar fatores regionais", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar fatores regionais", exact: true }).click();
  await page.getByRole("navigation", { name: "Talhões da erosão" }).getByRole("button", { name: /^Sul/ }).click();
  await sul.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true }).fill("0");
  await sul.getByLabel("Fonte de solo erodido medido", { exact: true }).fill("Laudo de Sul");
  await sul.getByLabel("Solo erodido medido (kg solo/ha/ano)", { exact: true }).fill("");
  await expect.poll(async () => (await ler()).erosao?.recortes).toEqual([
    { talhaoId: ids[0], dados: { kErodibilidade: medida("0.02", "t h/MJ/mm"), origens: { kErodibilidade: "Laudo de Norte" }, fatoresRegionaisConfirmados: true } },
    { talhaoId: ids[1], dados: { soloErodidoMedidoKgHaAno: medida("", "kg solo/ha/ano"), origens: { soloErodidoMedidoKgHaAno: "Laudo de Sul" } } },
  ]);
  await retomar(page, "Erosão e fósforo");
  await expect(norte).toContainText("fatores regionais confirmados");
  await expect(page.getByRole("navigation", { name: "Talhões da erosão" }).getByRole("button", { name: /^Sul/ })).toContainText("fatores regionais ainda não confirmados");
  await selecionarParametroAmbiental(page, "kErodibilidade");
  await expect(norte.getByLabel("K de erodibilidade (t h/MJ/mm)", { exact: true })).toHaveValue("0,02");
});

test("medidas de metais preservam unidade e fonte e PestLCI mantém doze casas", async ({ page, request }) => {
  const { ler } = await preparar(request, page);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByLabel("Etapa a adicionar", { exact: true }).selectOption("FERTILIZACAO_BASE");
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await entrada.getByLabel("Tipo de entrada", { exact: true }).selectOption("FERTILIZANTE_MINERAL");
  await entrada.getByRole("button", { name: "Informar teores de metais", exact: true }).click();
  await entrada.getByRole("combobox", { name: "Unidade da fração", exact: true }).selectOption("%");
  await entrada.getByLabel("Fração de matéria seca da entrada", { exact: true }).fill("50");
  await entrada.getByLabel("Fonte da fração de matéria seca", { exact: true }).fill("Laudo fictício MS");
  await entrada.getByLabel("Fração de matéria seca da entrada", { exact: true }).fill("");
  await expect.poll(async () => (await ler()).etapas[0]?.entradas[0]?.metais).toMatchObject({
    fracaoMateriaSeca: medida("", "%"), fonteMateriaSeca: "Laudo fictício MS",
  });
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  const defensivo = page.getByRole("region", { name: "Entrada 2", exact: true });
  await defensivo.getByLabel("Tipo de entrada", { exact: true }).selectOption("DEFENSIVO");
  await defensivo.getByRole("button", { name: "Adicionar substância", exact: true }).click();
  const ar = defensivo.getByLabel("Ar inicial (kg/ha)", { exact: true });
  await ar.fill("0,1234567890123");
  await expect(ar).toHaveAttribute("aria-invalid", "true");
  await ar.fill("0,123456789012");
  await expect(ar).not.toHaveAttribute("aria-invalid", "true");
  await expect.poll(async () => (await ler()).etapas[0]?.entradas[1]?.pestLci?.[0]?.inicial.AIR).toEqual({ valor: "0.123456789012", unidade: "kg/ha", escala: 12 });
  await retomar(page);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await expect(entrada.getByRole("combobox", { name: "Unidade da fração", exact: true })).toHaveValue("%");
  await expect(entrada.getByLabel("Fonte da fração de matéria seca", { exact: true })).toHaveValue("Laudo fictício MS");
  await expect(ar).toHaveValue("0,123456789012");
});
