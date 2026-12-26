import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { act, create } from "react-test-renderer";
import { afterEach, expect, it, vi } from "vitest";
import type { Ciclo, PreviaRevisao } from "./ciclosApi";
import { localizarPendencia } from "./pendenciasCiclo";
import { ResumoPrevia } from "./ResumoPrevia";
import { Exportacoes } from "./Exportacoes";
import { exportacoesApi, type PreparacaoExportacao } from "./exportacoesApi";
import type { Inventario } from "./trabalhoApi";

afterEach(() => { vi.restoreAllMocks(); });

it("separa pendências de produtividade por hectare e de produção total", () => {
  const pendencia = { campo: "producao", mensagem: "Confira o número: valor inválido." };
  const total = localizarPendencia(pendencia, { documento: {} } as Ciclo);
  const talhao = localizarPendencia(pendencia, { documento: { safra: {} } } as Ciclo);
  expect(total.mensagem).toContain("produção total colhida em kg ou t");
  expect(talhao.mensagem).toContain("produtividade do Talhão em kg/ha ou t/ha");
  expect(talhao.mensagem).not.toContain("multiplique");
});

it("distingue bloqueios, pendências, origem externa e zero na consolidação", () => {
  const dados: PreviaRevisao = {
    revisaoId: "r", revisaoVersao: 1, capacidadesNaoIntegradas: [], bloqueiosPublicacao: [], motores: [],
    resumoCiclos: [{ id: "c", numero: 2, nome: "", estado: "CONCLUIDO" }],
    contagens: { ciclosIncluidos: 1, motoresIncluidos: 1, motoresPENDENTE: 2, motoresBLOQUEADO: 1 },
    contribuicoes: [{ cicloId: "c", id: "f", codigoFluxo: "PESTLCI_AR", mapeamento: "VALIDADO",
      quantidadeAbsoluta: 0, unidade: "kg", baseTemporal: "CICLO", natureza: "CALCULADA",
      origemContribuicao: "RESULTADO_EXTERNO_DECLARADO", dataInicial: "2026-02-01", dataFinal: "2026-03-01" }],
    subtotalValidado: [{ codigoFluxo: "PESTLCI_AR", contribuicaoIds: ["f"], quantidadeAbsoluta: 0,
      unidade: "kg", substancia: "Glifosato", compartimento: "AR", baseTemporal: "CICLO", direcao: "SAIDA",
      normalizacoes: [{ produtoReferencia: "maize", alocacao: "INTEGRAL", quantidadePorHa: 0 }] }],
  };
  const html = renderToStaticMarkup(createElement(ResumoPrevia, { dados, nomesMotor: {} }));
  expect(html).toContain("1 Ciclo e 1 cálculo");
  expect(html).toContain("2 cálculos pendentes · 1 cálculo bloqueado");
  expect(html).toContain("Produto: Milho");
  expect(html).toContain("0,00 kg/ha");
  expect(html).toContain("Resultado externo declarado");
  expect(html).toContain("01/02/2026 a 01/03/2026");
  expect(html).toContain("Rastrear 1 contribuição");
  expect(html).not.toMatch(/NaN|undefined|0 cálculos|1 contribuições/);
});

it("só oferece para exportação Talhões com Ciclos próprios e sem participação em Ciclos conjuntos", async () => {
  const item = { id: "i", revisaoOficialId: "r", revisao: { id: "r", estado: "FINALIZADA", modoTerritorial: "COM_TALHOES",
    contexto: { talhoes: ["Norte", "Sul", "Leste", "Oeste"].map(nome => ({ id: nome, nome })) } } } as Inventario;
  const ciclos: PreparacaoExportacao["ciclos"] = [["Norte"], ["Leste"], ["Leste", "Sul"]].map((ids, indice) => ({
    id: String(indice), numero: indice + 1, documento: { nome: "Safra", culturaCodigo: "maize", areasTalhoes: ids.map(talhaoId => ({ talhaoId })) },
  }));
  vi.spyOn(exportacoesApi, "preparacao").mockResolvedValue({ revisaoId: "r", versaoEsperada: 1, podeGerar: true, pendencias: [], modulos: [], ciclos });
  vi.spyOn(exportacoesApi, "listar").mockResolvedValue([]);
  let tela!: ReturnType<typeof create>;
  await act(async () => { tela = create(createElement(Exportacoes, { item, token: "teste", bloqueado: false })); });
  act(() => tela.root.findByProps({ id: "exportacao-escopo" }).props.onChange({ target: { value: "TALHAO" } }));
  const opcoes = tela.root.findByProps({ id: "exportacao-selecao" }).findAllByType("option");
  expect(opcoes.map(o => o.props.value)).toEqual(["", "Norte"]);
  act(() => tela.unmount());
});
