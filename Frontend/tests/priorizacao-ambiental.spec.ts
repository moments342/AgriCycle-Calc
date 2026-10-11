import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { abrirGruposAmbientais, selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";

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
  return { ler, ids, ciclo, headers, inventario };
}

test("A2: consultar e navegar não cria dados; edição única conserva metadados e retomada", async ({ page, request }) => {
  const { ler, ciclo, headers } = await preparar(request, page);
  const antes = await ler();
  await selecionarGrupoAmbiental(page, "Erosão e fósforo");
  for (const campo of ["soloErodidoMedidoKgHaAno", "kErodibilidade", "fatorEnriquecimentoFosforo", "fatorErosaoMetais"]) {
    await selecionarParametroAmbiental(page, campo);
    await expect(page.locator('.mt-parameter-editor input')).toHaveCount(2);
  }
  await page.getByText("Consultar todos os valores, unidades e origens", { exact: true }).click();
  await expect(page.locator('.mt-erosao-references').first()).toContainText("Padrão metodológico implementado");
  await page.getByRole('button', { name: 'Usar fatores regionais', exact: true }).click();
  await expect(page.getByRole('dialog')).toContainText('Referência regional da Revisão');
  await page.keyboard.press('Escape');
  await expect(page.getByRole('button', { name: 'Usar fatores regionais', exact: true })).toBeFocused();
  expect(await ler()).toEqual(antes);
  await selecionarGrupoAmbiental(page, "Água, raízes e nitrogênio");
  await selecionarParametroAmbiental(page, "profundidadeRaizM");
  await page.getByRole('combobox', { name: 'Unidade de profundidade efetiva de raiz (m)' }).selectOption('cm');
  await page.getByLabel('Profundidade efetiva de raiz (cm)', { exact: true }).fill('31,25');
  await page.getByLabel('Fonte da profundidade efetiva de raiz', { exact: true }).fill('Perfil de solo fictício A2');
  await page.getByLabel('Profundidade efetiva de raiz (cm)', { exact: true }).fill('');
  await selecionarParametroAmbiental(page, 'irrigacaoMmAno');
  await page.getByLabel('Irrigação anual (mm/ano)', { exact: true }).fill('0');
  await page.getByLabel('Fonte da irrigação', { exact: true }).fill('Registro fictício sem irrigação');
  await expect(page.locator('.mt-parameter-next')).toContainText('Profundidade efetiva de raiz');
  await page.locator('.mt-parameter-next button').click();
  await expect(page.getByLabel('Profundidade efetiva de raiz (cm)', { exact: true })).toBeFocused();
  await expect.poll(async () => (await ler()).contextoAmbiental).toMatchObject({ profundidadeRaizM: medida('', 'cm'), irrigacaoMmAno: medida('0', 'mm/ano'), origens: { profundidadeRaizM: 'Perfil de solo fictício A2' } });
  await page.getByRole('button', { name: 'Voltar aos Ciclos', exact: true }).click();
  expect((await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json()).pontoRetomada.subsecao).toBe('PARAMETROS:AGUA');
  await page.reload();
  await page.getByRole('button', { name: 'Abrir inventário Teste numérico', exact: true }).click();
  await page.getByRole('button', { name: 'Retomar preenchimento do Ciclo 1', exact: true }).click();
  await expect(page.locator('.mt-environment-active > h3')).toHaveText('Água, raízes e nitrogênio');
  await selecionarParametroAmbiental(page, 'profundidadeRaizM');
  await expect(page.getByLabel('Fonte da profundidade efetiva de raiz', { exact: true })).toHaveValue('Perfil de solo fictício A2');
  await expect(page.getByLabel('Profundidade efetiva de raiz (cm)', { exact: true })).toHaveValue('');
});

test("A2: confirmação por Talhão coexiste com ajuste incompleto e preserva as fontes", async ({ page, request }, info) => {
  const { ler, ids } = await preparar(request, page, true);
  await selecionarGrupoAmbiental(page, 'Erosão e fósforo');
  await page.getByLabel('Fonte territorial da erosão', { exact: true }).selectOption('DISTRIBUIDA');
  await page.getByRole('button', { name: 'Confirmar troca de fonte', exact: true }).click();
  await selecionarParametroAmbiental(page, 'kErodibilidade');
  await page.getByLabel('K de erodibilidade (t h/MJ/mm)', { exact: true }).fill('0,02');
  await page.getByLabel('Fonte de k de erodibilidade', { exact: true }).fill('Laudo fictício do Norte');
  await page.getByRole('button', { name: 'Usar fatores regionais', exact: true }).click();
  await expect(page.getByRole('dialog').getByRole('checkbox')).not.toBeChecked();
  await page.getByRole('button', { name: 'Confirmar fatores regionais', exact: true }).click();
  await page.getByLabel('K de erodibilidade (t h/MJ/mm)', { exact: true }).fill('');
  await expect(page.getByRole('region', { name: 'Erosão em Norte', exact: true })).toContainText('fatores regionais confirmados · ajuste manual incompleto');
  await page.getByRole('navigation', { name: 'Talhões da erosão' }).getByRole('button', { name: /^Sul/ }).click();
  await expect(page.getByRole('region', { name: 'Erosão em Norte', exact: true })).toHaveCount(0);
  await page.getByLabel('Solo erodido medido (kg solo/ha/ano)', { exact: true }).fill('0');
  await page.getByLabel('Fonte de solo erodido medido', { exact: true }).fill('Medição fictícia do Sul');
  await expect.poll(async () => (await ler()).erosao?.recortes).toEqual([
    { talhaoId: ids[0], dados: { kErodibilidade: medida('', 't h/MJ/mm'), origens: { kErodibilidade: 'Laudo fictício do Norte' }, fatoresRegionaisConfirmados: true } },
    { talhaoId: ids[1], dados: { soloErodidoMedidoKgHaAno: medida('0', 'kg solo/ha/ano'), origens: { soloErodidoMedidoKgHaAno: 'Medição fictícia do Sul' } } },
  ]);
  await page.getByRole('navigation', { name: 'Talhões da erosão' }).getByRole('button', { name: /^Norte/ }).click();
  await page.locator('.mt-parameter-next button').click();
  await expect(page.getByLabel('K de erodibilidade (t h/MJ/mm)', { exact: true })).toBeFocused();
  await page.getByRole('button', { name: 'Usar fatores regionais', exact: true }).click();
  await page.getByRole('dialog').getByRole('checkbox').check();
  await page.keyboard.press('Escape');
  expect((await ler()).erosao.recortes[0].dados.origens.kErodibilidade).toBe('Laudo fictício do Norte');
  await abrirGruposAmbientais(page);
  await page.locator('.mt-environment-navigation > summary').click();
  await page.evaluate(() => window.scrollTo(0, 0));
  await page.screenshot({ path: info.outputPath('a2-erosao-talhao.png'), fullPage: true });
});

test("A2: consultas falhas e alterações não salvas não reutilizam requisitos antigos", async ({ page, request }) => {
  await page.route('**/requisitos-calculo', route => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ mensagem: 'Falha fictícia A2' }) }));
  await preparar(request, page);
  await selecionarGrupoAmbiental(page, 'Água, raízes e nitrogênio');
  await expect(page.getByRole('alert')).toContainText('Orientação indisponível');
  await expect(page.locator('.mt-parameter-next')).toContainText('Esta organização não confirma suficiência');
  await page.unroute('**/requisitos-calculo');
  await page.getByRole('button', { name: 'Tentar consultar requisitos novamente', exact: true }).click();
  await expect(page.getByRole('alert')).toHaveCount(0);
  await page.route('**/documento', route => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ mensagem: 'Salvamento indisponível A2' }) }));
  await page.getByLabel('Irrigação anual (mm/ano)', { exact: true }).fill('abc');
  await expect(page.locator('.mt-parameter-next')).toContainText('Informe um número sem sinal');
  await expect(page.getByText(/As sugestões dos cálculos aguardam o salvamento/)).toBeVisible();
  await expect(page.getByRole('button', { name: 'Tentar salvar novamente', exact: true })).toBeVisible();
  await page.unroute('**/documento');
  await page.getByRole('button', { name: 'Tentar salvar novamente', exact: true }).click();
  await expect(page.getByText(/As sugestões dos cálculos aguardam o salvamento/)).toHaveCount(0);
});

test("A2: consulta de Ciclo concluído permite navegar sem editar nem confirmar fatores", async ({ page, request }) => {
  const { ler, ciclo, headers, inventario } = await preparar(request, page, true);
  await selecionarGrupoAmbiental(page, 'Erosão e fósforo');
  await page.getByLabel('Fonte territorial da erosão', { exact: true }).selectOption('DISTRIBUIDA');
  await page.getByRole('button', { name: 'Confirmar troca de fonte', exact: true }).click();
  await page.getByRole('button', { name: 'Usar fatores regionais', exact: true }).click();
  await page.getByRole('button', { name: 'Confirmar fatores regionais', exact: true }).click();
  await page.getByRole('navigation', { name: 'Talhões da erosão' }).getByRole('button', { name: /^Sul/ }).click();
  await page.getByRole('button', { name: 'Usar fatores regionais', exact: true }).click();
  await page.getByRole('button', { name: 'Confirmar fatores regionais', exact: true }).click();
  await page.getByRole('button', { name: 'Voltar aos Ciclos', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Retomar preenchimento do Ciclo 1', exact: true })).toBeVisible();
  const atual = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json();
  const revisao = await (await request.get(`${backend}/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { headers })).json();
  const conclusao = await request.post(`${backend}/api/trabalho/ciclos/${ciclo.id}/conclusao`, { headers, data: { versaoEsperada: atual.versao, revisaoVersaoEsperada: revisao.revisaoVersao, chaveIdempotente: randomUUID() } });
  expect(conclusao.ok(), await conclusao.text()).toBeTruthy();
  const antes = await ler();
  await page.reload();
  await page.getByRole('button', { name: 'Abrir inventário Teste numérico', exact: true }).click();
  await page.getByRole('button', { name: 'Consultar Ciclo 1', exact: true }).click();
  await page.getByRole('button', { name: 'Parâmetros ambientais', exact: true }).click();
  await selecionarGrupoAmbiental(page, 'Erosão e fósforo');
  await page.getByRole('navigation', { name: 'Talhões da erosão' }).getByRole('button', { name: /^Sul/ }).click();
  await selecionarParametroAmbiental(page, 'kErodibilidade');
  await expect(page.getByLabel('K de erodibilidade (t h/MJ/mm)', { exact: true })).toBeDisabled();
  await page.getByRole('button', { name: 'Consultar fatores regionais', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Confirmar fatores regionais', exact: true })).toHaveCount(0);
  await page.keyboard.press('Escape');
  await selecionarGrupoAmbiental(page, 'Metais');
  await selecionarParametroAmbiental(page, 'teoresColheita.valores.cu');
  await expect(page.getByLabel('Teor de Cu (mg/kg MS)', { exact: true })).toBeDisabled();
  expect(await ler()).toEqual(antes);
});
