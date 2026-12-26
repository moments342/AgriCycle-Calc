import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

const backend = "http://127.0.0.1:18081";
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });

async function post(request: APIRequestContext, path: string, data: unknown, token?: string) {
  const resposta = await request.post(`${backend}${path}`, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
  expect(resposta.ok(), await resposta.text()).toBeTruthy();
  return resposta.json();
}

async function preparar(request: APIRequestContext, cenario: "anual" | "curto" | "incompleto") {
  const email = `composicoes-${randomUUID()}@agricycle.local`;
  const admin = await post(request, "/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post(request, "/api/admin/usuarios", { nome: "Conferência das composições", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post(request, "/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post(request, "/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post(request, "/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post(request, "/api/trabalho/projetos", { nome: "Conferência das composições", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(request, `/api/trabalho/projetos/${projeto.id}/fazendas`, {
    nome: "Fazenda da Conferência", areaTotal: "10", areaProdutiva: "10", regiaoId: "UNIDADE_FEDERATIVA:Mato Grosso",
    talhoes: [{ nome: "Norte", area: "1" }, { nome: "Sul", area: "1" }], versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const ids: string[] = fazenda.talhoes.map((t: { id: string }) => t.id);
  const inventario = await post(request, `/api/trabalho/fazendas/${fazenda.id}/inventarios`, {
    nome: "Safra da Conferência", dataInicial: "2026-01-01", dataFinal: "2026-12-31", modoTerritorial: "COM_TALHOES", talhaoIds: ids,
    condicaoClimatica: "WARM", precipitacao: { valor: "1000", unidade: "mm/ano", fonte: "Estação de campo" },
    solo: { ph: "6.5", fonte: "Laudo de solo", teorArgilaPercentual: { valor: "30", unidade: "%", fonte: "Laudo de solo" },
      carbonoOrganicoSolo: { valor: "30", unidade: "t C/ha", fonte: "Laudo de solo" } },
    versaoEsperada: 1, chaveIdempotente: randomUUID(),
  }, token);
  const ciclo = await post(request, `/api/trabalho/revisoes/${inventario.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const cultura = inventario.revisao.contexto.catalogos.culturas.dados.find((c: { perfil_fcr: string }) => c.perfil_fcr === "MAIZE");
  const documento = { ...ciclo.documento, schemaVersao: 11, nome: "Conferência territorial", culturaCodigo: cultura.codigo,
    dataInicial: "2026-01-01", dataFinal: cenario === "curto" ? "2026-06-30" : "2026-12-31",
    area: medida("2", "ha"), producao: medida("", "t"), talhaoIds: ids,
    areasTalhoes: ids.map(talhaoId => ({ talhaoId, area: medida("1", "ha") })),
    producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map(talhaoId => ({ talhaoId, declaracao: "INFORMADO", quantidade: medida("3", "t") })) },
    contextoCarbono: { lucBrluc: { taxa: medida("0", "tCO2/ha/ano") } },
    queima: { modo: "DISTRIBUIDA", recortes: ids.map(talhaoId => ({ id: randomUUID(), talhaoId, declaracao: "INFORMADO",
      areaQueimadaHa: medida("0.25", "ha"), massaCombustivelKgHa: medida("1000", "kg/ha"),
      tipoResiduo: "MAIZE_RESIDUES", categoriaFatorEmissao: "AGRICULTURAL_RESIDUES", fonte: "Registro de campo" })) },
  };
  if (cenario !== "incompleto") {
    const dados: Record<string, [string, string]> = {
      irrigacaoMmAno: ["0", "mm/ano"], profundidadeRaizM: ["1", "m"], nitrogenioAbsorvidoCulturaKgNHa: ["60", "kg N/ha"],
      nitrogenioPastejoCppKgN: ["0", "kg N"], nitrogenioPastejoSoKgN: ["0", "kg N"], fracaoResiduosRemovida: ["0", "fracao"],
      fracaoAreaRenovadaAnualmente: ["1", "fracao"], perdaCarbonoSoloTC: ["0", "t C"], relacaoCnMateriaOrganicaSolo: ["15", "C/N"], areaSoloOrganicoHa: ["0", "ha"],
    };
    documento.contextoAmbiental = { baseProducao: "MASSA_FRESCA", tipoSoloOrganico: "SELECT",
      ...Object.fromEntries(Object.entries(dados).map(([campo, [valor, unidade]]) => [campo, medida(valor, unidade)])),
      origens: Object.fromEntries(["baseProducao", "tipoSoloOrganico", ...Object.keys(dados)].map(campo => [campo, "Registro agrícola"])) };
    documento.etapas = [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Fertilização territorial", declaracao: "INFORMADO",
      fonte: { modo: "DISTRIBUIDA", talhaoIds: ids }, entradas: [], recortes: ids.map(talhaoId => ({ talhaoId, declaracao: "INFORMADO", entradas: [
        { id: randomUUID(), produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } },
        { id: randomUUID(), produto: "Vinhaça", tipo: "VINHACA", declaracao: "INFORMADO", quantidade: medida("120", "m3/ha"), vinhaca: { origemTeorN: "PADRAO_BR" } },
      ] })) }];
  }
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`, { headers: { Authorization: `Bearer ${token}` },
    data: { documento, sessaoEdicao: randomUUID(), versaoEsperada: 1, chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy();
  expect((await salvo.json()).estado).toBe("CONCLUIDO");
  return email;
}

for (const cenario of ["anual", "curto", "incompleto"] as const) {
  test(`confere composições no cenário ${cenario}`, async ({ page, request }, testInfo) => {
    const erros: string[] = [];
    page.on("pageerror", erro => erros.push(erro.message));
    const email = await preparar(request, cenario);
    await page.goto("/");
    await page.getByLabel("E-mail", { exact: true }).fill(email);
    await page.getByLabel("Senha", { exact: true }).fill("Definitiva123!");
    await page.getByRole("button", { name: "Entrar", exact: true }).click();
    await abrirInventarioPelaFazenda(page, "Safra da Conferência");
    await page.getByRole("button", { name: "Ver prévia", exact: true }).click();
    await page.getByRole("article", { name: "Queima de biomassa · Ciclo 1 · Atual", exact: true }).getByText("Detalhes técnicos", { exact: true }).click();
    const nox = page.getByRole("region", { name: "Composição legada de óxidos de nitrogênio", exact: true });
    const n2o = page.getByRole("region", { name: "Composição legada de N₂O", exact: true });
    if (cenario === "incompleto") {
      await expect(nox).toContainText("Composição em base comum indisponível");
      await expect(n2o).toContainText("Falta uma parcela válida");
    } else {
      await expect(nox).toContainText("7,02 kg de NOx expresso como NO₂");
      await expect(nox).toContainText("Soma numérica da fórmula legada: 3,74");
      await nox.getByText("Como as parcelas foram reconciliadas", { exact: true }).click();
      await expect(nox).toContainText("1,00 kg de NOx como NO × 46/30 = 1,53 kg");
      await expect(nox).toContainText("2 ocorrências de queima");
      if (cenario === "anual") {
        await expect(n2o).toContainText("5,40 kg de N₂O");
        await n2o.getByText("Como as parcelas foram reconciliadas", { exact: true }).click();
        await expect(n2o).toContainText("5,37 kg = 5,37 kg de N₂O");
        await expect(n2o).toContainText("0,03 kg = 0,03 kg de N₂O");
      } else {
        await expect(n2o).toContainText("Composição em base comum indisponível");
        await expect(n2o).toContainText("sem rateio por dias");
        await expect(n2o).toContainText("5,37 kg");
        await expect(n2o).not.toContainText("5,40 kg de N₂O");
      }
    }
    const composicoes = page.getByRole("region", { name: "Composições legadas rastreáveis", exact: true });
    await expect(composicoes).not.toContainText(/D798|D797|ADR-0026|composicoes-legadas/);
    await composicoes.screenshot({ path: testInfo.outputPath(`composicoes-${cenario}-${testInfo.project.name}.png`) });
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
    expect(erros).toEqual([]);
  });
}
