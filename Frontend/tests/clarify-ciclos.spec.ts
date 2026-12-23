import { abrirAplicacao, abrirDetalheInsumo, abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page, type Locator } from "@playwright/test";
import { randomUUID } from "node:crypto";
import type { Ciclo, RequisitosCalculo } from "../src/ciclosApi";

const backend = "http://127.0.0.1:18081";
const medida = (valor: string, unidade: string) => ({ valor, unidade, escala: 6 });

async function preparar(request: APIRequestContext, page: Page, produto = "Urea", semAplicacao = false) {
  async function post(path: string, data: object, token?: string) {
    const response = await request.post(backend + path, { data, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    expect(response.ok(), await response.text()).toBeTruthy(); return response.json();
  }
  const email = `clarify-${randomUUID()}@agricycle.local`;
  const admin = await post("/api/autenticacao/entrar", { email: "admin@agricycle.local", senha: "AdminP03!" });
  await post("/api/admin/usuarios", { nome: "Revisão fictícia", email, senhaTemporaria: "Temporaria123!", papel: "USUARIO" }, admin.token);
  const temporario = await post("/api/autenticacao/entrar", { email, senha: "Temporaria123!" });
  await post("/api/autenticacao/trocar-senha-temporaria", { senhaAtual: "Temporaria123!", novaSenha: "Definitiva123!" }, temporario.token);
  const { token } = await post("/api/autenticacao/entrar", { email, senha: "Definitiva123!" });
  const projeto = await post("/api/trabalho/projetos", { nome: "Clarify fictício", versaoEsperada: 0, chaveIdempotente: randomUUID() }, token);
  const fazenda = await post(`/api/trabalho/projetos/${projeto.id}/fazendas`, { nome: "Fazenda fictícia", areaTotal: "10", areaProdutiva: "10",
    regiaoId: "MESORREGIAO:AGRESTE ALAGOANO", talhoes: [], versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inv = await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`, { nome: "Inventário fictício", dataInicial: "2026-01-01", dataFinal: "2026-12-31",
    modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM", solo: { ph: "6", fonte: "Laudo fictício" }, versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const inicial: Ciclo = await post(`/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { versaoEsperada: 1, chaveIdempotente: randomUUID() }, token);
  const documento = { ...inicial.documento, nome: "Milho fictício", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30",
    area: medida("2", "ha"), producao: medida("6", "t"), etapas: [{ id: randomUUID(), tipo: "FERTILIZACAO_BASE", nome: "Adubação fictícia", declaracao: semAplicacao ? "NAO_OCORREU" : "INFORMADO",
      fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: semAplicacao ? [] : [{ id: randomUUID(), produto, tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: medida("100", "kg/ha"), mineral: { grupo: "UREA" } }] }] };
  const headers = { Authorization: `Bearer ${token}` };
  const salvo = await request.put(`${backend}/api/trabalho/ciclos/${inicial.id}/documento`, { headers,
    data: { documento, versaoEsperada: 1, sessaoEdicao: randomUUID(), chaveIdempotente: randomUUID() } });
  expect(salvo.ok(), await salvo.text()).toBeTruthy(); const ciclo: Ciclo = await salvo.json();
  await page.addInitScript(value => localStorage.setItem("agricycle-p03-token", value), token);
  await page.goto("/");
  await abrirInventarioPelaFazenda(page, "Inventário fictício");
  await page.getByRole("button", { name: "Retomar preenchimento do Ciclo 1", exact: true }).click();
  async function ler(): Promise<Ciclo> { return (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json(); }
  return { ciclo, headers, inv, ler };
}

const resumo = (page: Page) => page.getByRole("region", { name: "Requisitos conhecidos dos cálculos", exact: true });
const revisar = (page: Page) => page.getByRole("button", { name: "Revisão e conclusão", exact: true }).click();

async function conferirNomesDasAcoes(painel: Locator) {
  const nomes = [];
  for (const calculo of await painel.locator("[data-resumo-calculo]").all()) {
    const titulo = (await calculo.getByRole("heading").innerText()).trim();
    for (const item of await calculo.locator("[data-requisito-id]").all()) {
      const botao = item.getByRole("button");
      const texto = (await botao.innerText()).trim();
      const campo = (await item.locator("strong").innerText()).trim();
      expect(["Preencher dado", "Corrigir dados de origem", "Conferir cálculo de origem"]).toContain(texto);
      const nome = `${texto}: ${campo} para ${titulo}`;
      await expect(botao).toHaveAccessibleName(nome);
      nomes.push({ texto, campo, calculo: titulo, nome });
    }
  }
  expect(nomes.length).toBeGreaterThan(0);
  return nomes;
}

for (const naConfirmacao of [false, true]) {
  for (const semAplicacao of [false, true]) {
    test(`A1: nomes e atalhos na ${naConfirmacao ? "confirmação" : "revisão"}, ${semAplicacao ? "sem aplicação" : "com aplicação"}`, async ({ page, request }, info) => {
      const erros: string[] = []; page.on("pageerror", error => erros.push(error.message));
      const { ciclo, headers, ler } = await preparar(request, page, "Urea", semAplicacao);
      await revisar(page);
      await expect(resumo(page).locator("[data-resumo-calculo]")).toHaveCount(11);
      const dados: RequisitosCalculo = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/requisitos-calculo`, { headers })).json();
      const dependencia = dados.calculos.find(c => c.motor === "N2O_AR")!.requisitos.find(r => r.id === `DEPENDENCIA:${semAplicacao ? "AMONIA" : "NITRATE_LEACHING"}`)!;
      expect(dependencia.situacao).toBe(semAplicacao ? "FORNECEDOR_SEM_ESCOPO" : "FORNECEDOR_PENDENTE");
      const acoes = semAplicacao ? ["Conferir cálculo de origem"] : ["Preencher dado", "Corrigir dados de origem"];
      for (const acao of acoes) {
        if (naConfirmacao) {
          const concluir = page.getByRole("button", { name: "Concluir Ciclo", exact: true });
          await concluir.focus(); await page.keyboard.press("Enter");
        }
        const painel = naConfirmacao ? page.getByRole("region", { name: "Requisitos na confirmação", exact: true }) : resumo(page);
        await expect(painel.locator("[data-resumo-calculo]")).toHaveCount(11);
        for (const detalhes of await painel.locator("[data-resumo-calculo] details").all()) {
          if (await detalhes.getAttribute("open") !== null) continue;
          await detalhes.locator("summary").focus(); await page.keyboard.press("Enter");
        }
        const nomes = await conferirNomesDasAcoes(painel);
        expect(nomes.some(n => n.texto === acao)).toBeTruthy();
        await info.attach(`nomes-${acao}`, { body: JSON.stringify(nomes, null, 2), contentType: "application/json" });
        const calculo = painel.locator(`[data-resumo-calculo="${acao === "Preencher dado" ? "NITRATE_LEACHING" : "N2O_AR"}"]`);
        const item = calculo.locator(acao === "Preencher dado" ? '[data-requisito-id^="irrigacaoMmAno:"]' : `[data-requisito-id="${dependencia.id}"]`);
        const botao = item.getByRole("button");
        await expect(botao).toHaveText(acao);
        // Percorre a ordem nativa de Tab desde o expansor até a ação.
        await calculo.locator("summary").focus();
        for (let tab = 0; tab <= await calculo.getByRole("button").count(); tab++) {
          await page.keyboard.press("Tab");
          if (await botao.evaluate(e => e === document.activeElement)) break;
        }
        await expect(botao).toBeFocused();
        await page.keyboard.press("Shift+Tab"); await page.keyboard.press("Tab");
        await expect(botao).toBeFocused();
        const foco = await botao.evaluate(e => {
          const css = getComputedStyle(e), box = e.getBoundingClientRect();
          return { outlineStyle: css.outlineStyle, outlineWidth: css.outlineWidth, width: box.width, height: box.height };
        });
        expect(foco.outlineStyle).not.toBe("none"); expect(parseFloat(foco.outlineWidth)).toBeGreaterThan(0);
        expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
        await info.attach(`foco-${acao}`, { body: JSON.stringify(foco), contentType: "application/json" });
        await page.screenshot({ path: info.outputPath(`${acao}.png`) });
        await page.keyboard.press("Enter");
        await expect(page.getByRole("dialog")).toHaveCount(0);
        if (acao === "Conferir cálculo de origem") {
          const consulta = page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true });
          await expect(consulta.getByRole("heading", { name: "Cálculos deste Ciclo", exact: true })).toBeFocused();
          await expect(consulta.getByRole("article", { name: "Amônia", exact: true })).toBeVisible();
          await consulta.getByRole("button", { name: "Fechar consulta", exact: true }).click();
          await expect(page.getByRole("button", { name: "Cálculos deste Ciclo", exact: true })).toBeFocused();
        } else {
          const campo = acao === "Preencher dado" ? "irrigacaoMmAno" : dependencia.destino.campo;
          await expect(page.locator(`[data-requisito-campo="${campo}"]`).first()).toBeFocused();
          const voltar = page.getByRole("button", { name: "Salvar e voltar à revisão", exact: true });
          await voltar.focus(); await page.keyboard.press("Enter");
          await expect(resumo(page).getByRole("heading", { name: "Requisitos conhecidos dos cálculos", exact: true })).toBeFocused();
        }
      }
      expect((await ler()).documento).toEqual(ciclo.documento);
      expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual([]);
      expect(erros).toEqual([]);
    });
  }
}

test("revisão compartilha a consulta, distingue cobertura e leva ao dado por teclado", async ({ page, request }, info) => {
  const { ciclo, ler } = await preparar(request, page);
  let consultas = 0;
  page.on("request", r => { if (r.url().endsWith(`/ciclos/${ciclo.id}/requisitos-calculo`)) consultas++; });
  await revisar(page);
  const painel = resumo(page);
  await expect(painel.getByText(/versão salva 2/)).toBeVisible();
  await expect(page.getByText("Pendências de preenchimento (0)", { exact: true })).toBeVisible();
  await expect(painel.locator('[data-resumo-calculo="AMONIA"]')).toContainText("Dados: requisitos de dados atendidos. Resultado: ainda não calculado.");
  await expect(painel.locator('[data-resumo-calculo="NITRATE_LEACHING"]')).toContainText("Dados: requisitos pendentes.");
  await expect(painel.locator('[data-resumo-calculo="BIOMASSA_QUEIMADA"]')).toBeVisible();
  await expect(painel.locator('[data-resumo-calculo="PESTICIDAS_PESTLCI"]')).toBeVisible();
  await expect(painel.getByText(/confira na Prévia da Revisão os resultados atuais e os bloqueios/)).toBeVisible();
  await painel.getByRole("button", { name: "Ver requisitos e referências dos cálculos", exact: true }).click();
  await expect(page.getByRole("region", { name: "Cálculos deste Ciclo", exact: true }).getByRole("article", { name: "Amônia", exact: true })).toBeVisible();
  expect(consultas).toBe(1);
  await page.getByRole("button", { name: "Fechar consulta", exact: true }).click();
  const nitrato = painel.locator('[data-resumo-calculo="NITRATE_LEACHING"]');
  await nitrato.locator("summary").focus(); await page.keyboard.press("Enter");
  const acao = nitrato.getByRole("button", { name: "Preencher dado: Irrigação anual (mm/ano) para Lixiviação de nitrato", exact: true });
  await expect(acao).toHaveText("Preencher dado");
  await expect(acao).toHaveAccessibleName("Preencher dado: Irrigação anual (mm/ano) para Lixiviação de nitrato");
  await acao.focus(); await acao.press("Enter");
  await expect(page.getByLabel("Irrigação anual (mm/ano)", { exact: true })).toBeFocused();
  await page.getByLabel("Irrigação anual (mm/ano)", { exact: true }).fill("0");
  await expect(page.getByLabel("Fonte da irrigação", { exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Salvar e voltar à revisão", exact: true }).click();
  await expect(painel.getByRole("heading", { name: "Requisitos conhecidos dos cálculos", exact: true })).toBeFocused();
  const salvo = await ler();
  expect(salvo.documento.etapas[0].id).toBe(ciclo.documento.etapas[0].id);
  expect(salvo.documento.etapas[0].entradas[0]).toEqual(ciclo.documento.etapas[0].entradas[0]);
  expect(salvo.documento.contextoAmbiental?.irrigacaoMmAno?.valor).toBe("0");
  await expect(painel.getByText(new RegExp(`versão salva ${salvo.versao}`))).toBeVisible();
  await page.screenshot({ path: info.outputPath("revisao-requisitos.png"), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("confirmação mantém conclusão com resultados pendentes e escape devolve o foco", async ({ page, request }, info) => {
  const { ciclo, inv, headers, ler } = await preparar(request, page);
  await revisar(page);
  await expect(resumo(page).getByText(/versão salva 2/)).toBeVisible();
  const concluir = page.getByRole("button", { name: "Concluir Ciclo", exact: true });
  await concluir.focus(); await concluir.press("Enter");
  const dialogo = page.getByRole("dialog", { name: "Concluir Ciclo", exact: true });
  await expect(dialogo.locator('[data-resumo-calculo="NITRATE_LEACHING"]')).toContainText("requisitos pendentes");
  await expect(dialogo.getByRole("button", { name: "Confirmar conclusão", exact: true })).toBeEnabled();
  await dialogo.screenshot({ path: info.outputPath("confirmacao.png") });
  await page.keyboard.press("Escape"); await expect(concluir).toBeFocused();
  await concluir.press("Enter");
  const pendencias = dialogo.locator('[data-resumo-calculo="NITRATE_LEACHING"]');
  await pendencias.locator("summary").focus();
  await page.keyboard.press("Tab"); expect(await page.evaluate(() => !!document.activeElement?.closest("dialog"))).toBeTruthy();
  await page.keyboard.press("Shift+Tab"); await expect(pendencias.locator("summary")).toBeFocused();
  await page.keyboard.press("Enter");
  const irrigacao = pendencias.getByRole("button", { name: "Preencher dado: Irrigação anual (mm/ano) para Lixiviação de nitrato", exact: true });
  await expect(irrigacao).toHaveText("Preencher dado");
  await expect(irrigacao).toHaveAccessibleName("Preencher dado: Irrigação anual (mm/ano) para Lixiviação de nitrato");
  await irrigacao.focus(); await irrigacao.press("Enter");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByLabel("Irrigação anual (mm/ano)", { exact: true })).toBeFocused();
  await page.getByRole("button", { name: "Salvar e voltar à revisão", exact: true }).click();
  await concluir.click();
  await dialogo.getByRole("button", { name: "Confirmar conclusão", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ciclo 1 concluído", exact: true })).toBeVisible();
  expect((await ler()).estado).toBe("CONCLUIDO");
  const previa = await (await request.get(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/previa`, { headers })).json();
  expect(previa.motores.some((m: { cicloId: string; situacao: string }) => m.cicloId === ciclo.id && m.situacao === "PENDENTE")).toBeTruthy();
  expect(previa.bloqueiosPublicacao.length).toBeGreaterThan(0);
  const historico = await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json();
  await page.getByRole("button", { name: "Ciclos produtivos", exact: true }).click();
  await page.getByRole("button", { name: "Voltar aos Ciclos", exact: true }).click();
  await page.getByRole("button", { name: "Consultar Ciclo 1", exact: true }).click();
  await revisar(page);
  await expect(resumo(page).getByText(/Histórico preservado/)).toBeVisible();
  await expect(resumo(page).locator("[data-resumo-calculo]")).toHaveCount(0);
  await expect(resumo(page).getByRole("button", { name: /Preencher|Corrigir/ })).toHaveCount(0);
  expect(await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}/resultados`, { headers })).json()).toEqual(historico);
});

test("confirmação recusa resumo da Revisão anterior e atualiza a consulta compartilhada", async ({ page, request }) => {
  const { ciclo, inv, headers } = await preparar(request, page);
  await revisar(page); await expect(resumo(page).getByText(/Referências da Revisão na versão 3/)).toBeVisible();
  const novo = await request.post(`${backend}/api/trabalho/revisoes/${inv.revisao.id}/ciclos`, { headers,
    data: { versaoEsperada: 3, chaveIdempotente: randomUUID() } });
  expect(novo.ok(), await novo.text()).toBeTruthy();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  const dialogo = page.getByRole("dialog");
  await expect(dialogo.getByRole("alert")).toContainText("A Revisão mudou desde esta consulta");
  await expect(dialogo.locator("[data-resumo-calculo]")).toHaveCount(0);
  await dialogo.getByRole("button", { name: "Tentar consultar requisitos novamente", exact: true }).click();
  await expect(dialogo.getByText(/Referências da Revisão na versão 4/)).toBeVisible();
  await expect(dialogo.getByRole("button", { name: "Confirmar conclusão", exact: true })).toBeEnabled();
  expect((await (await request.get(`${backend}/api/trabalho/ciclos/${ciclo.id}`, { headers })).json()).estado).toBe("RASCUNHO");
  await page.keyboard.press("Escape");
});

test("carregamento, falha e retomada não viram suficiência nem bloqueiam a confirmação", async ({ page, request }) => {
  const { ciclo } = await preparar(request, page);
  let liberar!: () => void; const espera = new Promise<void>(r => { liberar = r; });
  let consultada = false;
  await page.route(`**/ciclos/${ciclo.id}/requisitos-calculo`, async route => {
    consultada = true; await espera; await route.fulfill({ status: 503, contentType: "application/json", body: JSON.stringify({ mensagem: "Consulta fictícia indisponível" }) });
  });
  await revisar(page);
  await expect(resumo(page).getByText("Consultando requisitos do documento salvo…", { exact: true })).toBeVisible();
  await expect.poll(() => consultada).toBeTruthy();
  await page.getByRole("button", { name: "Concluir Ciclo", exact: true }).click();
  const dialogo = page.getByRole("dialog");
  await expect(dialogo.getByRole("button", { name: "Confirmar conclusão", exact: true })).toBeEnabled();
  liberar();
  await expect(dialogo.getByRole("alert")).toContainText("Não foi possível conferir os requisitos");
  await expect(dialogo.locator("[data-resumo-calculo]")).toHaveCount(0);
  await page.unrouteAll({ behavior: "wait" });
  await dialogo.getByRole("button", { name: "Tentar consultar requisitos novamente", exact: true }).click();
  await expect(dialogo.locator('[data-resumo-calculo="AMONIA"]')).toContainText("requisitos de dados atendidos");
  await page.keyboard.press("Escape");
});

test("alterações sem confirmação suspendem o resumo e uma resposta atrasada é descartada", async ({ page, request }) => {
  const { ciclo } = await preparar(request, page);
  let liberarConsulta!: () => void; const esperaConsulta = new Promise<void>(r => { liberarConsulta = r; });
  let atrasada = false, entregou = false;
  await page.route(`**/ciclos/${ciclo.id}/requisitos-calculo`, async route => {
    if (atrasada) return route.continue(); atrasada = true;
    const response = await route.fetch(); await esperaConsulta;
    await route.fulfill({ response }); entregou = true;
  });
  await revisar(page); await expect.poll(() => atrasada).toBeTruthy();
  await page.getByRole("button", { name: "Editar produção", exact: true }).click();
  await page.route(`**/ciclos/${ciclo.id}/documento`, route => route.abort("failed"));
  await page.getByLabel("Nome do Ciclo", { exact: true }).fill("Nome ainda sem confirmação");
  await revisar(page);
  await expect(resumo(page).getByText(/Há alterações ainda não confirmadas no servidor/)).toBeVisible();
  await expect(resumo(page).locator("[data-resumo-calculo]")).toHaveCount(0);
  liberarConsulta(); await expect.poll(() => entregou).toBeTruthy();
  await expect(resumo(page).locator("[data-resumo-calculo]")).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Tentar salvar novamente", exact: true })).toBeVisible();
  await page.unrouteAll({ behavior: "wait" });
  await page.getByRole("button", { name: "Tentar salvar novamente", exact: true }).click();
  await expect(resumo(page).getByText(/Nome ainda sem confirmação · versão salva 3/)).toBeVisible();
});

test("dados suficientes coexistem com erro de resultado e versões incompatíveis são recusadas", async ({ page, request }) => {
  const { ciclo } = await preparar(request, page);
  let incorreta = false;
  await page.route(`**/ciclos/${ciclo.id}/requisitos-calculo`, async route => {
    const response = await route.fetch(); const dados: RequisitosCalculo = await response.json();
    if (incorreta) dados.cicloVersao++;
    else dados.calculos.find(c => c.motor === "AMONIA")!.situacaoResultado = "COM_ERRO";
    await route.fulfill({ response, json: dados });
  });
  await revisar(page);
  await expect(resumo(page).locator('[data-resumo-calculo="AMONIA"]')).toContainText("Dados: requisitos de dados atendidos. Resultado: a última tentativa teve erro.");
  const ajuda = resumo(page).getByRole("button", { name: "Ajuda sobre requisitos conhecidos dos cálculos", exact: true });
  await ajuda.click();
  await expect(page.getByText(/alguns resultados ainda podem ficar pendentes ou apresentar erro/)).toBeVisible();
  await ajuda.click();
  incorreta = true;
  await page.getByRole("button", { name: "Perfil produtivo", exact: true }).click();
  await revisar(page);
  await expect(resumo(page).getByRole("alert")).toContainText("não corresponde às versões confirmadas");
  await expect(resumo(page).locator("[data-resumo-calculo]")).toHaveCount(0);
});

test("preenche e salva o grupo do fertilizante escolhido e libera a escolha para nitrato de potássio", async ({ page, request }) => {
  const { ler } = await preparar(request, page);
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  const entrada = page.getByRole("region", { name: "Entrada 1", exact: true });
  await abrirAplicacao(entrada);
  await abrirDetalheInsumo(entrada, "Composição do produto");
  const grupo = entrada.getByLabel("Grupo do fertilizante", { exact: true });
  const salvo = async () => (await ler()).documento.etapas[0].entradas[0];
  for (const [produto, codigo, esperado] of [
    ["Fertilizante NPK", "ICV25-C320", "NPK_FERTILIZER"],
    ["Ureia", "ICV25-C415", "UREA"],
    ["Nitrato de potássio", "ICV25-C352", ""],
  ]) {
    await entrada.getByRole("button", { name: "Trocar produto" }).click();
    await entrada.getByRole("button", { name: produto, exact: true }).click();
    await page.getByRole("button", { name: "Confirmar troca de produto" }).click();
    await expect(grupo).toHaveValue(esperado);
    await expect.poll(async () => (await salvo()).referenciaIcv).toBe(codigo);
    expect((await salvo()).mineral?.grupo ?? "").toBe(esperado);
  }
  await grupo.selectOption("NK_FERTILIZER");
  await expect.poll(async () => (await salvo()).mineral?.grupo).toBe("NK_FERTILIZER");
});

test("troca e remoção usam nomes humanos preservando identidade e nomes persistidos", async ({ page, request }, info) => {
  const { ciclo, ler } = await preparar(request, page, "Mono-ammonium phosphate (MAP)");
  await page.getByRole("button", { name: "Insumos agrícolas", exact: true }).click();
  await page.locator(".mt-entry > details > summary").click();
  await page.getByRole("button", { name: "Trocar produto", exact: true }).click();
  await page.getByLabel("Buscar produto no catálogo", { exact: true }).fill("ureia");
  await page.getByRole("button", { name: "Ureia", exact: true }).click();
  const troca = page.getByRole("dialog", { name: "Trocar produto da aplicação", exact: true });
  await expect(troca.getByText('O produto passará de “Fosfato monoamônico (MAP)” para “Ureia”.', { exact: true })).toBeVisible();
  await troca.screenshot({ path: info.outputPath("troca-produto.png") });
  await page.keyboard.press("Escape");
  expect((await ler()).documento.etapas[0].entradas[0]).toEqual(ciclo.documento.etapas[0].entradas[0]);
  await page.getByRole("button", { name: "Manter produto atual", exact: true }).click();
  await page.getByRole("button", { name: "Remover entrada", exact: true }).click();
  const remocao = page.getByRole("dialog", { name: "Remover entrada", exact: true });
  await expect(remocao).toContainText('A entrada 1 “Fosfato monoamônico (MAP)”');
  await remocao.screenshot({ path: info.outputPath("remocao-produto.png") });
  await page.keyboard.press("Escape"); await expect(page.getByRole("button", { name: "Remover entrada", exact: true })).toBeFocused();
  expect((await ler()).documento.etapas[0].entradas[0].produto).toBe("Mono-ammonium phosphate (MAP)");
  await page.getByRole("button", { name: "Trocar produto", exact: true }).click();
  await page.getByRole("button", { name: "Ureia", exact: true }).click();
  await troca.getByRole("button", { name: "Confirmar troca de produto", exact: true }).click();
  await expect(page.getByLabel("Quantidade", { exact: true })).toBeFocused();
  await expect.poll(async () => (await ler()).documento.etapas[0].entradas[0].produto).toBe("Urea");
  const atual = (await ler()).documento.etapas[0].entradas[0];
  expect(atual.id).toBe(ciclo.documento.etapas[0].entradas[0].id);
  expect(atual.quantidade).toEqual(ciclo.documento.etapas[0].entradas[0].quantidade);
  await page.getByRole("button", { name: "Remover entrada", exact: true }).click();
  await expect(remocao).toContainText('“Ureia”');
  await remocao.getByRole("button", { name: "Confirmar remoção da entrada", exact: true }).click();
  await expect.poll(async () => (await ler()).documento.etapas[0].entradas).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});
