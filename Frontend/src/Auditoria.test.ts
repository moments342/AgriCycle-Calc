import { createElement } from "react";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { afterEach, expect, it, vi } from "vitest";
import { Auditoria } from "./Auditoria";
import { trabalhoApi, type EventoAuditoria } from "./trabalhoApi";

function evento(acao: string, dados: EventoAuditoria["dados"] = {}): EventoAuditoria {
  return {
    acao, dados, id: acao, agregadoId: "alvo", atorId: "autor", atorNome: "João",
    instante: "2026-12-12T10:00:00Z", versaoAnterior: 1, versaoPosterior: 2,
  };
}

let tela: ReactTestRenderer;
afterEach(() => {
  act(() => tela?.unmount());
  vi.restoreAllMocks();
});

it("separa consultas e downloads das alterações sem perder eventos nem reler o histórico", async () => {
  const ler = vi.spyOn(trabalhoApi, "auditoria").mockResolvedValue([
    evento("CONCLUIR_CICLO"), evento("FINALIZAR_REVISAO"), evento("GERAR_EXPORTACAO"),
    evento("CONSULTAR_RESULTADO_FINALIZADO"), evento("BAIXAR_EXPORTACAO"),
  ]);
  await act(async () => { tela = create(createElement(Auditoria, { token: "teste", projetoId: "projeto", administrador: true })); });
  const titulos = () => tela.root.findAllByType("h2").map(h => h.children[0]);
  const filtrar = (value: string) => act(() => tela.root.findByType("select").props.onChange({ target: { value } }));
  const conclusoes = ["Revisão finalizada", "Ciclo concluído"];
  const consultas = ["Arquivo baixado pelo Administrador", "Resultado finalizado consultado pelo Administrador"];
  expect(titulos()).toEqual(["Exportação gerada", ...conclusoes]);
  filtrar("conclusoes");
  expect(titulos()).toEqual(conclusoes);
  filtrar("consultas");
  expect(titulos()).toEqual(consultas);
  filtrar("todas");
  expect(titulos()).toEqual([...consultas, "Exportação gerada", ...conclusoes]);
  expect(ler).toHaveBeenCalledTimes(1);
});

it("inclui em conclusões a mudança para Ciclo concluído, sem confundir reabertura ou recálculo com conclusão", async () => {
  const mudar = (estadoAnterior: string, estadoPosterior: string) => ({
    ...evento("ATUALIZAR_SITUACAO_CICLO", { estadoAnterior, estadoPosterior }), id: estadoPosterior,
  });
  vi.spyOn(trabalhoApi, "auditoria").mockResolvedValue([
    mudar("RASCUNHO", "CONCLUIDO"), mudar("CONCLUIDO", "RASCUNHO"), evento("CALCULO_AUTOMATICO"),
  ]);
  await act(async () => { tela = create(createElement(Auditoria, { token: "teste", projetoId: "projeto" })); });
  expect(tela.root.findByType("select").props.value).toBe("todas");
  expect(tela.root.findAllByType("article")).toHaveLength(3);
  act(() => tela.root.findByType("select").props.onChange({ target: { value: "conclusoes" } }));
  expect(tela.root.findAllByType("article")).toHaveLength(1);
  expect(tela.root.findByType("h2").children).toEqual(["Ciclo concluído"]);
});
