import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import type { Ciclo, DocumentoAgricola } from "../src/ciclosApi";

// O servidor de testes é iniciado exclusivamente com H2 em memória.
const backend = "http://127.0.0.1:18081";

async function preparar(request: APIRequestContext, page: Page, datas: string[]) {
  async function post(path: string, data: object, token?: string) {
    const response = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy(); return response.json();
  }
  const email = `datas-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Inspeção de datas", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Datas civis · teste", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda fictícia", areaTotal: "10", areaProdutiva: "10",
    regiaoId: "MESORREGIAO:AGRESTE ALAGOANO", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inv = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Inventário fictício", dataInicial: "2024-01-01", dataFinal: "2026-12-31",
    modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6", fonte: "Laudo fictício" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inicial: Ciclo = await post(`/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const headers = { Authorization: `Bearer ${token}` };
  async function salvar(documento: DocumentoAgricola, versaoEsperada: number): Promise<Ciclo> {
    const response = await request.put(`${backend}/api/trabalho/ciclos/${inicial.id}/documento`, { headers,
      data: { documento, versaoEsperada, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
    expect(response.ok(), await response.text()).toBeTruthy(); return response.json();
  }
  const ciclo = await salvar({ ...inicial.documento, nome: "Milho fictício", culturaCodigo: "maize", dataInicial: datas[0], dataFinal: datas[1],
    area: { valor: "2", unidade: "ha", escala: 6 }, producao: { valor: "6", unidade: "t", escala: 6 } }, inicial.versao);
  async function abrir() {
    await page.goto("/");
    await abrirInventarioPelaFazenda(page, "Inventário fictício");
    await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  }
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await abrir();
  async function ler(): Promise<Ciclo> { return (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json(); }
  return { ciclo, salvar, ler, abrir };
}

const casos = [
  { nome: "datas comuns", local: ["2026-01-01", "2026-06-30"], servidor: ["2026-02-01", "2026-07-31"],
    localVisivel: "01/01/2026 a 30/06/2026", servidorVisivel: "01/02/2026 a 31/07/2026" },
  { nome: "mudanças de mês e ano", local: ["2025-12-31", "2026-01-01"], servidor: ["2026-01-31", "2026-02-01"],
    localVisivel: "31/12/2025 a 01/01/2026", servidorVisivel: "31/01/2026 a 01/02/2026" },
  { nome: "ano bissexto", local: ["2024-02-29", "2024-03-01"], servidor: ["2024-02-28", "2024-02-29"],
    localVisivel: "29/02/2024 a 01/03/2024", servidorVisivel: "28/02/2024 a 29/02/2024" },
  { nome: "início ou fim ausente", local: ["", "2026-06-30"], servidor: ["2026-01-01", ""],
    localVisivel: "Início pendente a 30/06/2026", servidorVisivel: "01/01/2026 a Fim pendente" },
  { nome: "ambas ausentes", local: ["", ""], servidor: ["", ""],
    localVisivel: "Início pendente a Fim pendente", servidorVisivel: "Início pendente a Fim pendente" },
];

for (const caso of casos) {
  test(`A3: revisão e comparação preservam datas civis — ${caso.nome}`, async ({ page, request }, info) => {
    const erros: string[] = []; page.on("pageerror", error => erros.push(error.message));
    const { ciclo, salvar, ler, abrir } = await preparar(request, page, caso.local);
    const resumo = page.getByRole("region", { name: "Dados deste Ciclo", exact: true });
    const revisar = () => page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();
    const perfil = () => page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
    await revisar();
    await expect(resumo).toContainText(caso.localVisivel);
    expect((await ler()).documento).toEqual(ciclo.documento);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    if (caso.nome === "datas comuns") {
      await resumo.locator(":scope > section").first().screenshot({ path: info.outputPath("revisao-periodo.png") });
      await resumo.scrollIntoViewIfNeeded();
      await page.screenshot({ path: info.outputPath("revisao.png") });
    }

    await perfil();
    await expect(page.getByLabel("Início do Ciclo", { exact: true })).toHaveValue(caso.local[0]);
    await expect(page.getByLabel("Fim do Ciclo", { exact: true })).toHaveValue(caso.local[1]);
    const atual = await ler();
    const remoto = await salvar({ ...atual.documento, dataInicial: caso.servidor[0], dataFinal: caso.servidor[1] }, atual.versao);
    await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Milho fictício · edição local");
    await page.getByRole("button", { name: "Comparar com o servidor", exact: true }).click();
    for (const [titulo, esperado] of [["Nesta tela", caso.localVisivel], ["No servidor", caso.servidorVisivel]]) {
      const comparacao = page.getByRole("region", { name: titulo, exact: true });
      await expect(comparacao).toContainText(esperado);
      if (caso.nome === "datas comuns") {
        await comparacao.getByRole("heading", { name: titulo, exact: true }).scrollIntoViewIfNeeded();
        await page.screenshot({ path: info.outputPath(`comparacao-${titulo === "Nesta tela" ? "local" : "servidor"}.png`) });
      }
    }
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    expect((await ler()).documento).toEqual(remoto.documento);
    // Adotar a versão remota também verifica revisão e retomada com fim ausente.
    await page.getByRole("button", { name: "Usar dados do servidor", exact: true }).click();
    await expect(page.getByLabel("Início do Ciclo", { exact: true })).toHaveValue(caso.servidor[0]);
    await expect(page.getByLabel("Fim do Ciclo", { exact: true })).toHaveValue(caso.servidor[1]);
    await revisar();
    await expect(resumo).toContainText(caso.servidorVisivel);
    await page.reload();
    await abrir();
    await revisar();
    await expect(resumo).toContainText(caso.servidorVisivel);
    expect((await ler()).documento).toEqual(remoto.documento);
    expect(erros).toEqual([]);
  });
}
