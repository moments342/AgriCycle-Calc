import { abrirDetalheInsumo, abrirInventarioPelaFazenda, adicionarEtapa } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
const backend = "http://127.0.0.1:18081";
async function preparar(request: APIRequestContext, page: Page, legado?: "territorial" | "residuos") {
  const comTalhoes = legado === "territorial";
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
  // O editor atual aceita ciclos sem estação e preserva resíduos de documentos antigos.
  if (legado) {
    const caminho = `/revisoes/${inv.revisao.id}/ciclos`;
    const { revisaoVersao } = await (await request.get(`${backend}/api/trabalho${caminho}`, { headers })).json();
    const ciclo = await post(caminho, { versaoEsperada: revisaoVersao });
    if (legado === "residuos") {
      const residuo = { id: randomUUID(), tipoResiduo: "Embalagens", natureza: "GERADO_PARA_DESTINO",
        quantidade: { valor: "3", unidade: "kg/ha", escala: 6 }, destino: "Reciclagem", observacao: "" };
      const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers, data: {
        documento: { ...ciclo.documento, residuosSolidos: [residuo] },
        versaoEsperada: ciclo.versao, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID(),
      } });
      expect(salvo.ok(), await salvo.text()).toBeTruthy();
    }
  }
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

test("identifica o erro, leva ao campo e preserva foco e edição após o cálculo", async ({ page, request }, info) => {
  const { headers, inv } = await preparar(request, page);
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho de outubro");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("-1");
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  const retomar = page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true });
  await expect(retomar).toHaveText("Retomar");
  await retomar.click();
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  await expect(page.getByRole("region", { name: "Dados deste Ciclo", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Concluir Ciclo", exact: true })).toHaveCount(0);
  const pendencias = page.getByRole("region", { name: "Verificação do preenchimento" });
  const expansor = pendencias.locator("summary");
  await expansor.focus();
  await expansor.press("Enter");
  await expect(pendencias).toContainText("Área do Ciclo");
  await expect(pendencias).toContainText("maior que zero");
  await page.screenshot({ path: info.outputPath("pendencias-preenchimento.png") });
  await pendencias.getByRole("button", { name: "Corrigir Área do Ciclo", exact: true }).press("Enter");
  const area = page.getByLabel("Área do Ciclo", { exact: true });
  await expect(area).toBeFocused();
  await expect(area).toHaveAttribute("aria-invalid", "true");
  await expect(area).toHaveAccessibleDescription(/Unidade: ha.*6 casas.*Área do Ciclo/);
  const salvo = (await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json()).ciclos[0];
  expect(salvo.documento.area.valor).toBe("-1");
  expect(salvo.estado).toBe("RASCUNHO");
  await area.fill("2");
  await expect(area).not.toHaveAttribute("aria-invalid", "true");
  await page.getByRole("button", { name: "Ver resultados", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await retomar.click();
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await expect(area).toBeEnabled();
});

test("cancelar remoções preserva as entradas e editar o ciclo mantém os resíduos históricos", async ({ page, request }) => {
  const { headers, inv } = await preparar(request, page, "residuos");
  const documento = async () => (await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers })).json()).ciclos[0].documento;
  const originais = (await documento()).residuosSolidos;
  expect(originais).toMatchObject([{ tipoResiduo: "Embalagens", quantidade: { valor: "3" } }]);
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  const adicionar = page.getByRole("button", { name: "Adicionar entrada", exact: true });
  await adicionar.click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).click();
  await page.getByLabel("Nome do produto", { exact: true }).fill("Calcário");
  await page.getByLabel("Quantidade", { exact: true }).fill("100");
  await expect.poll(async () => (await documento()).etapas[0]?.entradas[0]?.quantidade.valor).toBe("100");
  const remover = page.getByRole("button", { name: "Remover entrada", exact: true });
  await remover.click();
  await page.getByRole("button", { name: "Manter dados", exact: true }).click();
  await expect(remover).toBeFocused();
  await remover.click();
  await expect(page.getByRole("dialog")).toContainText("Calcário");
  await page.keyboard.press("Escape");
  await expect(remover).toBeFocused();
  expect((await documento()).etapas[0].entradas).toHaveLength(1);
  expect((await documento()).residuosSolidos).toEqual(originais);
  await remover.click();
  await page.getByRole("button", { name: "Confirmar remoção da entrada", exact: true }).click();
  await expect(adicionar).toBeFocused();
  await expect.poll(async () => (await documento()).etapas[0].entradas.length).toBe(0);
  expect((await documento()).residuosSolidos).toEqual(originais);
});

test("localiza a entrada pendente dentro da etapa e do Talhão corretos", async ({ page, request }) => {
  await preparar(request, page, "territorial");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");
  await page.getByRole("checkbox", { name: "Norte", exact: true }).check();
  await page.getByLabel("Área do Ciclo em Norte", { exact: true }).fill("2");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await adicionarEtapa(page, "FERTILIZACAO_BASE");
  await abrirDetalheInsumo(page, "Ajustar nome, situação e ordem da etapa");
  await page.getByLabel("Nome da etapa", { exact: true }).fill("Adubação do Norte");
  await page.getByLabel("Fonte territorial", { exact: true }).selectOption("DISTRIBUIDA");
  await page.getByRole("button", { name: "Confirmar troca de fonte", exact: true }).click();
  await page.getByLabel("Situação do recorte", { exact: true }).selectOption("INFORMADO");
  await page.getByRole("button", { name: "Adicionar entrada", exact: true }).click();
  await page.getByRole("button", { name: "Produto não encontrado · informar manualmente", exact: true }).last().click();
  await page.getByLabel("Nome do produto", { exact: true }).fill("Calcário");
  await page.getByLabel("Quantidade", { exact: true }).fill("-1");
  await page.getByRole("button", { name: "Revisão do Ciclo", exact: true }).click();
  await page.getByRole("region", { name: "Verificação do preenchimento" }).locator("summary").click();
  await page.getByRole("button", { name: "Corrigir Adubação do Norte · Calcário", exact: true }).click();
  const norte = page.getByRole("region", { name: "Recorte Norte", exact: true });
  const entrada = norte.getByRole("region", { name: "Entrada 1", exact: true });
  await expect(norte).toBeVisible();
  // A pendência identifica a entrada completa. O foco vai ao primeiro campo editável dela.
  await expect(entrada.getByRole("combobox", { name: "Tipo de entrada", exact: true })).toBeFocused();
  await expect(entrada.getByLabel("Nome do produto", { exact: true })).toHaveValue("Calcário");
  await expect(entrada.getByLabel("Quantidade", { exact: true })).toHaveAttribute("aria-invalid", "true");
});

