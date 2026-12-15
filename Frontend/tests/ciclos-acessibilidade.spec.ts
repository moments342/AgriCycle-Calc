import { abrirDetalheInsumo, abrirInventarioPelaFazenda, adicionarEtapa } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
const backend = "http://127.0.0.1:18081";
async function preparar(request: APIRequestContext, page: Page, comTalhoes = false) {
  const email = `flow-a-${randomUUID()}@agricycle.local`;
  const admin = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email: "admin@agricycle.local", senha: "AdminP03!" } })).json();
  const criado = await request.post(`${backend}/api/admin/usuarios`, { headers: { Authorization: `Bearer ${admin.token}` },
    data: { nome: "Assistente do flow-a", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" } });
  expect(criado.ok()).toBeTruthy();
  const temporario = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Temporaria123!" } })).json();
  expect((await request.post(`${backend}/api/autenticacao/trocar-senha-temporaria`, { headers: { Authorization: `Bearer ${temporario.token}` },
    data: { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" } })).ok()).toBeTruthy();
  const { token } = await (await request.post(`${backend}/api/autenticacao/entrar`, { data: { email, senha: "Definitiva123!" } })).json();
  const headers = { Authorization: `Bearer ${token}` };
  async function post(path: string, data: object) {
    const response = await request.post(`${backend}/api/trabalho${path}`, { headers, data: { ...data, chaveIdempotente: randomUUID() } });
    expect(response.ok(), await response.text()).toBeTruthy();
    return response.json();
  }
  const projeto = await post("/projetos", { nome: "Cerrado", versaoEsperada: 0 });
  const fazenda = await post(`/projetos/${projeto.id}/fazendas`, { nome: "Horizonte", areaTotal: "100", areaProdutiva: "80", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: comTalhoes ? [{ nome: "Norte", area: "40" }, { nome: "Sul", area: "40" }] : [], versaoEsperada: 1 });
  const inv = await post(`/fazendas/${fazenda.id}/inventarios`, { nome: "Safra 2026", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: comTalhoes ? "COM_TALHOES" : "SEM_TALHOES",
    talhaoIds: fazenda.talhoes.map((t: { id: string }) => t.id), condicaoClimatica: "WARM", solo: { ph: "7.1", fonte: "Laudo do cenário de teste" }, versaoEsperada: 1 });
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Safra 2026");
  await expect(page.getByRole("heading", { name: "Safra 2026", exact: true })).toBeVisible();
  return { headers, inv, fazenda, email, post };
}

test("protege a remoção de etapa e entradas até a confirmação", async ({ page, request }) => {
  const { headers, inv } = await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await abrirDetalheInsumo(page, "Ajustar nome, situação e ordem da etapa");
  await page.getByLabel("Nome da etapa", { exact: true }).fill("Adubação de outubro");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Nome do produto", { exact: true }).fill("Ureia manual");
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  const documento = async () => (await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json()).ciclos[0].documento;
  await expect.poll(async () => (await documento()).etapas[0]?.entradas[0]?.quantidade.valor).toBe("100");
  const remover = page.getByRole("button", { name: "Remover etapa", exact: true });
  await remover.click();
  const dialogo = page.getByRole("dialog", { name: "Remover etapa", exact: true });
  await expect(dialogo).toBeVisible();
  await expect(dialogo).toContainText("Adubação de outubro");
  await expect(dialogo).toContainText("1 entrada");
  expect((await documento()).etapas).toHaveLength(1);
  await page.keyboard.press("Escape");
  await expect(remover).toBeFocused();
  expect((await documento()).etapas[0].entradas).toHaveLength(1);
  await remover.click();
  await dialogo.getByRole("button", { name: "Confirmar remoção da etapa", exact: true }).click();
  await expect.poll(async () => (await documento()).etapas.length).toBe(0);
  await expect(page.locator(".mt-stage-create > summary")).toBeFocused();
});

test("identifica o erro, leva ao campo e preserva foco e consulta após concluir", async ({ page, request }, info) => {
  const { headers, inv } = await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho de outubro");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("-1");
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Resíduos sólidos", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  await page.getByLabel("Tipo de resíduo", { exact: true }).fill("Palha");
  await page.getByLabel("Natureza do resíduo", { exact: true }).selectOption("APLICADO_AO_SOLO");
  await page.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("3");
  await page.getByLabel("Tratamento ou destino", { exact: true }).fill("Aplicação ao solo");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const retomar = page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true });
  await expect(retomar).toHaveText("Retomar preenchimento");
  await retomar.click();
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
  await expect(page.getByRole("region", { name: "Dados deste Ciclo", exact: true })).toBeVisible();
  const concluir = page.getByRole("button", { name: "Concluir Ciclo", exact: true });
  for (const saida of ["Escape", "Voltar ao preenchimento", "Fechar"]) {
    await concluir.click();
    await expect(page.getByRole("dialog", { name: "Concluir Ciclo", exact: true })).toBeVisible();
    if (saida === "Escape") await page.keyboard.press("Escape");
    else await page.getByRole("dialog").getByRole("button", { name: saida, exact: true }).click();
    await expect(concluir).toBeFocused();
  }
  await concluir.click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  const dialogo = page.getByRole("dialog");
  await expect(dialogo.getByRole("alert")).toContainText("Área do Ciclo");
  await expect(dialogo.getByRole("alert")).toContainText("maior que zero");
  await page.screenshot({ path: info.outputPath("erro-conclusao.png") });
  await dialogo.getByRole("button", { name: "Corrigir Área do Ciclo", exact: true }).click();
  const area = page.getByLabel("Área do Ciclo", { exact: true });
  await expect(area).toBeFocused();
  await expect(area).toHaveAttribute("aria-invalid", "true");
  await expect(area).toHaveAccessibleDescription(/Unidade: ha.*6 casas.*Área do Ciclo/);
  const salvo = (await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json()).ciclos[0];
  expect(salvo.documento.area.valor).toBe("-1");
  expect(salvo.estado).toBe("RASCUNHO");
  await area.fill("2");
  await expect(area).not.toHaveAttribute("aria-invalid", "true");
  await concluir.click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo 1 concluído", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const consultar = page.getByRole("button", { name: "Consultar Ciclo 1", exact: true });
  await expect(consultar).toHaveText("Consultar Ciclo");
  await consultar.click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(area).toBeDisabled();
});

test("cancelar remoções preserva entradas e resíduos no servidor", async ({ page, request }) => {
  const { headers, inv } = await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Nome do produto", { exact: true }).fill("Calcário");
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  await page.getByRole("button", { name: "Remover entrada", exact: true }).click();
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  await expect(page.getByRole("button", { name: "Remover entrada", exact: true })).toBeFocused();
  await page.getByRole("button", { name: "Resíduos sólidos", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  await page.getByLabel("Tipo de resíduo", { exact: true }).fill("Embalagens");
  await page.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("3");
  const documento = async () => (await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json()).ciclos[0].documento;
  await expect.poll(async () => (await documento()).residuosSolidos?.[0]?.quantidade.valor).toBe("3");
  await page.getByRole("button", { name: "Remover resíduo 1", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("Embalagens");
  await page.keyboard.press("Escape");
  await expect(page.getByRole("button", { name: "Remover resíduo 1", exact: true })).toBeFocused();
  expect((await documento()).etapas[0].entradas).toHaveLength(1);
  expect((await documento()).residuosSolidos).toHaveLength(1);
  await page.getByRole("button", { name: "Remover resíduo 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção do resíduo", exact: true }).click();
  await expect(page.getByRole("button", { name: "Adicionar resíduo", exact: true })).toBeFocused();
  await expect.poll(async () => (await documento()).residuosSolidos.length).toBe(0);
});

test("localiza a entrada pendente dentro da etapa e do Talhão corretos", async ({ page, request }) => {
  await preparar(request, page, true);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar etapa", exact: true }).click();
  await page.getByLabel("Nome da etapa", { exact: true }).fill("Adubação do Norte");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await page.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Nome do produto", { exact: true }).fill("Calcário");
  await page.getByLabel("Quantidade", { exact: true }).fill("-1");
  await page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await page.getByRole("button", { name: "Corrigir Adubação do Norte · Calcário", exact: true }).click();
  await expect(page.getByLabel("Nome do produto", { exact: true })).toBeFocused();
  await expect(page.getByLabel("Quantidade", { exact: true })).toHaveAttribute("aria-invalid", "true");
  await expect(page.getByRole("region", { name: "Recorte Norte", exact: true })).toBeVisible();
});

