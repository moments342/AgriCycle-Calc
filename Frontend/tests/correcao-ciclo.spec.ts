import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok(), await resposta.text()).toBeTruthy(); return resposta.json();
}
async function preparar(request: APIRequestContext) {
  const email = `correcao-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente Correções", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Correções", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda original", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra Correções", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "7.1", fonte: "Laudo" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const ciclo = await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });
  const documento = { ...ciclo.documento, nome: "Safra", culturaCodigo: inventario.revisao.contexto.catalogos.culturas.dados[0].codigo,
    dataInicial: "2026-01-01", dataFinal: "2026-12-31", area: medida("2", "ha"), producao: medida("6", "t"),
    etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação", declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] },
      entradas: [{ id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } }] }] };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` }, data: { documento, versaoEsperada: 1, chaveIdempotente: randomUUID(), sessaoEdicao: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  await post(request, `/api/trabalho/ciclos/${ciclo.id}/conclusao`, { versaoEsperada: 2, revisaoVersaoEsperada: 3, chaveIdempotente: randomUUID() }, token);
  return { email, token, fazenda, ciclo };
}

test("reabre, exclui da prévia, corrige e recupera resultados preservando o histórico", async ({ page, request }, info) => {
  const f = await preparar(request);
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra Correções", exact: true }).click();
  await page.getByRole("button", { name: "Reabrir Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar reabertura", exact: true }).click();
  await page.getByRole("button", { name: "Ver prévia", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Últimos sucessos fora dos totais", exact: true })).toBeVisible();
  await expect(page.getByText("Ainda não há resultados atuais para incluir nos totais. Confira as pendências abaixo.", { exact: true })).toBeVisible();
  await page.screenshot({ path: info.outputPath("correcao-excluidos.png"), fullPage: true });
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "1. Adubação", exact: true }).click();
  await page.getByRole("region", { name: "Entrada 1", exact: true }).locator("details > summary").first().click();
  await page.getByLabel("Quantidade", { exact: true }).fill("200");
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toContainText("37,800000");
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Recalcular Ciclo 1", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar recálculo", exact: true }).click();
  await expect(page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true })).toContainText("37,800000");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.getByRole("article", { name: "Amônia · Ciclo 1 · Atual", exact: true }).screenshot({ path: info.outputPath("correcao-recuperada.png") });
});

test("compara contexto, rejeita confirmação concorrente e adota a comparação renovada", async ({ page, request }, info) => {
  const f = await preparar(request);
  async function renomear(nome: string) {
    const atual = await (await request.get(`${backend}/api/trabalho/fazendas/${f.fazenda.id}`, { headers: { Authorization: `Bearer ${f.token}` } })).json();
    const arquivada = await post(request, `/api/trabalho/fazendas/${f.fazenda.id}/arquivamento`, { versaoEsperada: atual.versao, chaveIdempotente: randomUUID(), arquivado: true }, f.token);
    await post(request, `/api/trabalho/fazendas/${f.fazenda.id}/arquivamento`, { versaoEsperada: arquivada.versao, chaveIdempotente: randomUUID(), arquivado: false, novoNome: nome }, f.token);
  }
  await page.goto("/"); await page.getByLabel("E-mail", { exact: true }).fill(f.email); await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await page.getByRole("button", { name: "Abrir inventário Safra Correções", exact: true }).click();
  await page.getByRole("button", { name: "Escopo e contexto", exact: true }).click();
  await expect(page.getByRole("button", { name: "Comparar contexto", exact: true })).toBeVisible();
  await renomear("Fazenda atualizada");
  await page.getByRole("button", { name: "Comparar contexto", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("Fazenda original");
  await expect(page.getByRole("dialog")).toContainText("Fazenda atualizada");
  await page.getByRole("dialog").screenshot({ path: info.outputPath("comparacao-contexto.png") });
  await renomear("Fazenda definitiva");
  await page.getByRole("button", { name: "Confirmar atualização", exact: true }).click();
  await expect(page.getByRole("dialog").getByRole("alert")).toContainText("Faça uma nova comparação");
  await page.getByRole("button", { name: "Comparar novamente", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("Fazenda definitiva");
  await page.getByRole("button", { name: "Confirmar atualização", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await page.getByRole("button", { name: "Comparar contexto", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("O contexto já está atualizado");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});
