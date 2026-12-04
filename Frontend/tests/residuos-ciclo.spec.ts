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
  const email = `residuos-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Assistente Resíduos", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const inicial = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, inicial.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Cadastro Resíduos", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda Resíduos", produtor: "", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Safra Resíduos", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6.2", fonte: "Laudo de teste" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  return { email, token, inventario };
}
async function iniciar(page: Page, email: string) {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await abrirInventarioPelaFazenda(page, "Safra Resíduos");
  await page.getByRole("button", { name: "Iniciar Ciclo", exact: true }).click();
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho com Resíduos");
  await page.getByLabel("Cultura", { exact: true }).selectOption("maize");
  await page.getByLabel("Área do Ciclo", { exact: true }).fill("2");
  await page.getByLabel("Início do Ciclo", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Fim do Ciclo", { exact: true }).fill("2026-06-30");
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await page.getByLabel("Produção colhida", { exact: true }).fill("6");

}
async function concluir(page: Page) {
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Prévia da Revisão", exact: true })).toBeVisible();
}

test("registra resíduos livres, retoma e consulta a projeção declarada", async ({ request, page }, info) => {
  const erros: string[] = [];
  page.on("pageerror", erro => erros.push(erro.message));
  const f = await preparar(request);
  await iniciar(page, f.email);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Resíduos sólidos", exact: true }).click();
  const ajuda = page.getByRole("button", { name: "Ajuda sobre declarações de resíduos sólidos", exact: true });
  await expect(ajuda).toHaveAttribute("aria-expanded", "false"); await ajuda.click();
  await expect(page.getByRole("region", { name: "Ajuda: declarações de resíduos sólidos", exact: true })).toContainText("Resíduos aplicados ao solo entram diretamente nos totais");
  await page.getByRole("region", { name: "Ajuda: declarações de resíduos sólidos", exact: true }).getByRole("button", { name: "Fechar ajuda", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  const registro = page.getByRole("region", { name: "Resíduo 1", exact: true });
  await registro.getByLabel("Tipo de resíduo", { exact: true }).fill("Resíduo declarado livremente");
  await registro.getByLabel("Natureza do resíduo", { exact: true }).selectOption("APLICADO_AO_SOLO");
  await registro.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("12,5");
  await registro.getByLabel("Tratamento ou destino", { exact: true }).fill("Incorporação");
  await registro.getByLabel("Observação", { exact: true }).fill("Informado pelo assistente");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await expect(registro.getByLabel("Tipo de resíduo", { exact: true })).toHaveValue("Resíduo declarado livremente");
  await expect(registro.getByLabel("Quantidade (kg/ha)", { exact: true })).toHaveValue("12,5");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("residuos-cadastro.png"), fullPage: true });
  await concluir(page);
  const projecoes = page.getByRole("region", { name: "Resíduos com projeção", exact: true });
  await expect(projecoes).toContainText("Resíduo declarado livremente");
  await expect(projecoes).toContainText("12,5 kg/ha");
  await expect(projecoes).toContainText("25 kg");
  await expect(projecoes).toContainText("0,004166666667 kg/kg de produto");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await page.screenshot({ path: info.outputPath("residuos-previa.png"), fullPage: true });
  expect(erros).toEqual([]);
});

test("corrige quantidade, remove uma declaração e conclui somente com resíduos sem projeção", async ({ request, page }) => {
  const f = await preparar(request);
  await iniciar(page, f.email);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Resíduos sólidos", exact: true }).click();
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  const r = page.getByRole("region", { name: "Resíduo 1", exact: true });
  await r.getByLabel("Tipo de resíduo", { exact: true }).fill("Embalagens");
  await r.getByLabel("Natureza do resíduo", { exact: true }).selectOption("GERADO_PARA_DESTINO");
  await r.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("0");
  await r.getByLabel("Tratamento ou destino", { exact: true }).fill("Aplicação ao solo");
  await expect(page.getByRole("status").filter({ hasText: "Salvo" })).toBeVisible();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("dialog")).toContainText("quantidade de resíduo maior que zero");
  await page.getByRole("button", { name: "Voltar ao preenchimento", exact: true }).click();
  await r.getByLabel("Quantidade (kg/ha)", { exact: true }).fill("3");
  await page.getByRole("button", { name: "Adicionar resíduo", exact: true }).click();
  await page.getByRole("button", { name: "Remover resíduo 2", exact: true }).click();
  await page.getByRole("button", { name: "Confirmar remoção do resíduo", exact: true }).click();
  await expect(page.getByRole("region", { name: "Resíduo 2", exact: true })).toHaveCount(0);
  await concluir(page);
  const declaracoes = page.getByRole("region", { name: "Resíduos sem projeção", exact: true });
  await expect(declaracoes).toContainText("Embalagens");
  await expect(declaracoes).toContainText("Gerado para outro destino");
  await expect(page.getByRole("region", { name: "Resíduos com projeção", exact: true })).toHaveCount(0);
  const resposta = await request.get(`${backend}/api/trabalho/revisoes/${f.inventario.revisao.id}/previa`, { headers: { Authorization: `Bearer ${f.token}` } });
  expect(resposta.ok()).toBeTruthy();
  const previa = await resposta.json();
  expect(previa.contribuicoes.filter((c: { tipo: string }) => c.tipo === "RESIDUO_SOLIDO")).toEqual([]);
  expect(previa.declaracoesSemProjecao).toHaveLength(1);
  expect(previa.motores.some((m: { motor: string }) => m.motor.includes("RESIDUO"))).toBeFalsy();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: /^(Retomar preenchimento do Ciclo|Consultar Ciclo) 1$/, exact: true }).click();
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.getByRole("button", { name: "Resíduos sólidos", exact: true }).click();
  await expect(r.getByLabel("Tipo de resíduo", { exact: true })).toBeDisabled();
  await expect(page.getByRole("button", { name: "Adicionar resíduo", exact: true })).toBeDisabled();
  const ajudaConsulta = page.getByRole("button", { name: "Ajuda sobre consulta das declarações de resíduos sólidos", exact: true });
  await expect(ajudaConsulta).toBeEnabled(); await ajudaConsulta.focus(); await page.keyboard.press("Enter");
  await expect(page.getByRole("region", { name: "Ajuda: consulta das declarações de resíduos sólidos", exact: true })).toContainText("fora dos totais");
  await page.keyboard.press("Escape"); await expect(ajudaConsulta).toBeFocused();
});
