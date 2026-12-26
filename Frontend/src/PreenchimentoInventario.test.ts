import { createElement } from "react";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { afterEach, expect, it, vi } from "vitest";
import { ciclosApi, type Ciclo } from "./ciclosApi";
import { revisoesApi, type Prontidao } from "./revisoesApi";
import { trabalhoApi, type Inventario } from "./trabalhoApi";
import { GestaoRevisoes } from "./RevisoesInventario";
import { VisaoGeralInventario } from "./VisaoGeralInventario";

const inventario: Inventario = {
  id: "i", projetoId: "p", fazendaId: "f", versao: 1, nome: "Milho", arquivado: false, bloqueadoParaEdicao: false,
  revisaoOficialId: null, rascunhoAtivoId: "r",
  revisao: {
    id: "r", inventarioId: "i", numero: 1, versao: 3, estado: "RASCUNHO", nome: "Milho", modoTerritorial: "SEM_TALHOES",
    dataInicial: "2026-01-01", dataFinal: "2026-12-31",
    contexto: {
      fazenda: { id: "f", projetoId: "p", nome: "Campo", produtor: null, areaTotal: "1", areaProdutiva: "1", arquivado: false, versao: 1,
        regiao: { id: "ms", nome: "Mato Grosso do Sul", nivel: "UNIDADE_FEDERATIVA", nomeCanonico: "Mato Grosso do Sul", versaoCatalogo: "1" } },
      talhoes: [], catalogos: { culturas: { dados: [] } }, fatoresRegionais: {}, origemFatores: "", versaoRegional: "1", condicaoClimatica: "WARM", origemClima: "",
    },
  },
};
const pendente: Prontidao = {
  revisaoId: "r", revisaoVersao: 3, versoesCiclos: { c: 2 }, pronta: false, preparacaoCompleta: true, pendenciasEntrega: [],
  checklist: [{ codigo: "MOTORES_NAO_ATUAIS", mensagem: "Cálculos atualizados", atendido: false }],
  bloqueios: [{ codigo: "MOTORES_NAO_ATUAIS", mensagem: "Cálculos desatualizados" }], motivosPublicacao: [],
};
const ciclo: Ciclo = {
  id: "c", revisaoId: "r", numero: 1, versao: 2, estado: "CONCLUIDO", pendencias: [],
  documento: { schemaVersao: 11, nome: "Milho", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30",
    area: { valor: "1", unidade: "ha", escala: 6 }, producao: { valor: "1", unidade: "t", escala: 6 }, talhaoIds: [], etapas: [] },
  pontoRetomada: { subsecao: "CULTURA", versao: 1 }, distribuicaoTerritorial: { situacao: "NAO_APLICAVEL", motivo: "Sem Talhões" },
};
let tela: ReactTestRenderer;
afterEach(async () => {
  await act(async () => tela?.unmount());
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

it("mostra o preenchimento dos ciclos ativos sem omitir um bloqueio dos cálculos", async () => {
  vi.spyOn(ciclosApi, "listar").mockResolvedValue({ revisaoVersao: 3, ciclos: [ciclo, { ...ciclo, id: "d", numero: 2, estado: "DESCARTADO" }], modelosSafra: {} });
  vi.spyOn(revisoesApi, "prontidao").mockResolvedValue(pendente);
  await act(async () => {
    tela = create(createElement(VisaoGeralInventario, { token: "t", revisao: inventario.revisao, onCiclos: vi.fn(), onResultados: vi.fn(), onFinalizar: vi.fn() }));
  });
  expect(tela.root.findByType("progress").props).toMatchObject({ value: 1, max: 1 });
  expect(tela.root.findByProps({ className: "vg-status" }).children).toEqual(["Dados preenchidos"]);
  expect(tela.root.findByType("summary").children).toEqual(["1 pendência para finalizar"]);
  expect(tela.root.findByType("li").children.join("")).toContain("cálculos pendentes");
});

async function abrirAcao(item: Inventario, rotulo: string) {
  vi.stubGlobal("document", { activeElement: null });
  vi.stubGlobal("HTMLElement", class {});
  vi.spyOn(trabalhoApi, "inventario").mockResolvedValue(item);
  vi.spyOn(revisoesApi, "obter").mockResolvedValue(item.revisao);
  await act(async () => {
    tela = create(createElement(GestaoRevisoes, { token: "t", item, bloqueado: false, antesDeAbrir: async () => true,
      onSelecionar: vi.fn(), onAtualizado: vi.fn(), children: ({ acoes }) => acoes }));
  });
  const botao = tela.root.findByProps({ children: rotulo });
  await act(async () => { await botao.props.onClick(); });
}

it("bloqueia a confirmação de finalização enquanto faltarem resultados atuais", async () => {
  vi.spyOn(revisoesApi, "prontidao").mockResolvedValue(pendente);
  const finalizar = vi.spyOn(revisoesApi, "finalizar");
  await abrirAcao(inventario, "Conferir finalização");
  expect(tela.root.findByProps({ children: "Confirmar finalização" }).props.disabled).toBe(true);
  await act(async () => { await tela.root.findByType("form").props.onSubmit({ preventDefault: vi.fn() }); });
  expect(finalizar).not.toHaveBeenCalled();
});

it("explica a atualização automática dos cálculos ao corrigir uma revisão oficial", async () => {
  await abrirAcao({ ...inventario, rascunhoAtivoId: null, revisaoOficialId: "r", revisao: { ...inventario.revisao, estado: "FINALIZADA" } }, "Corrigir inventário");
  const texto = tela.root.findAllByType("p").flatMap(p => p.children).join(" ");
  expect(texto).toContain("atualizará os cálculos automaticamente");
  expect(texto).toContain("só se torna oficial quando você finalizar o Inventário");
  expect(texto).not.toMatch(/conclu[ií]|reabrir|recalcular/i);
});
