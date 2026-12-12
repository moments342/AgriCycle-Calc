import { createElement } from "react";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MetaisCiclo } from "./MetaisCiclo";
import type { MetaisCiclo as DadosMetais } from "./ciclosApi";

describe("período anual dos metais", () => {
  let tela: ReactTestRenderer;
  beforeEach(() => {
    vi.stubGlobal("window", { matchMedia: () => ({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }) });
  });
  afterEach(() => {
    act(() => tela?.unmount());
    vi.unstubAllGlobals();
  });

  function abrir(dataInicial: string, dataFinal: string, metais?: DadosMetais) {
    const alterar = vi.fn();
    const documento = { schemaVersao: 7, dataInicial, dataFinal, metais };
    act(() => { tela = create(createElement(MetaisCiclo, { documento, alterar })); });
    return alterar;
  }

  const campo = (nome: string) => tela.root.findAllByType("input").find(i => i.props["data-requisito-campo"] === nome)!;

  it("sugere os dois anos pelas datas do Ciclo sem confirmar os totais", () => {
    const alterar = abrir("2023-09-20", "2024-02-28");
    const sugestao = tela.root.findAllByType("button").find(b => b.children.join("") === "Usar safra 2023/2024");
    expect(sugestao).toBeDefined();
    expect(alterar).not.toHaveBeenCalled();
    act(() => sugestao!.props.onClick());
    expect(alterar).toHaveBeenCalledWith({ anoReferencia: "2023/2024", baseAnualConfirmada: false });
  });

  it("informa o ano civil sugerido e explica que os dados se limitam ao Ciclo", () => {
    const alterar = abrir("2025-02-01", "2025-05-31");
    const estado = tela.root.findByProps({ role: "status" });
    expect(campo("anoReferencia").props["aria-describedby"]).toContain(estado.props.id);
    expect(estado.children.join("")).toContain("2025");
    const escopo = tela.root.findByProps({ id: campo("baseAnualConfirmada").props["aria-describedby"] });
    expect(escopo.children.join("")).toContain("parcela de erosão deste Ciclo");
    expect(escopo.children.join("")).toContain("não repita");
    const sugestao = tela.root.findAllByType("button").find(b => b.children.join("") === "Usar ano 2025");
    act(() => sugestao!.props.onClick());
    expect(alterar).toHaveBeenCalledWith({ anoReferencia: "2025", baseAnualConfirmada: false });
  });

  it("insere a barra no teclado numérico e pede nova confirmação sem perder os demais dados", () => {
    const alterar = abrir("2025-02-01", "2025-05-31", { anoReferencia: "2025", baseAnualConfirmada: true, fontePeriodo: "Caderno de campo" });
    const ano = campo("anoReferencia");
    expect(ano.props.inputMode).toBe("numeric");
    expect(ano.props.maxLength).toBe(9);
    act(() => ano.props.onChange({ target: { value: "20242025" } }));
    expect(alterar).toHaveBeenCalledWith({ anoReferencia: "2024/2025", baseAnualConfirmada: false, fontePeriodo: "Caderno de campo" });
  });

  it.each([
    ["2025-01-01", "2025-12-31", "2025"],
    ["2025-02-01", "2025-05-31", "2024/2025"],
    ["2025-09-01", "2025-12-31", "2025/2026"],
    ["2023-09-01", "2024-08-31", "2023/2024"],
    ["2024-02-29", "2025-02-28", "2024/2025"],
  ])("permite confirmar o Ciclo de %s a %s em %s", (inicio, fim, anoReferencia) => {
    const alterar = abrir(inicio, fim, { anoReferencia });
    expect(campo("anoReferencia").props["aria-invalid"]).not.toBe(true);
    const confirmar = campo("baseAnualConfirmada");
    expect(confirmar.props.disabled).not.toBe(true);
    act(() => confirmar.props.onChange({ target: { checked: true } }));
    expect(alterar).toHaveBeenCalledWith({ anoReferencia, baseAnualConfirmada: true });
  });

  it.each([
    ["2023-09-01", "2024-02-29", "2024"],
    ["2023-09-01", "2024-02-29", "2023"],
    ["2025-02-01", "2025-05-31", "2023/2025"],
    ["2025-02-01", "2025-05-31", "2023/2024"],
    ["2025-02-01", "2025-05-31", "2025/2024"],
    ["2025-02-01", "2025-05-31", "2025/26"],
  ])("impede confirmar %s a %s com referência incompatível %s", (inicio, fim, anoReferencia) => {
    abrir(inicio, fim, { anoReferencia });
    expect(campo("anoReferencia").props["aria-invalid"]).toBe(true);
    expect(campo("baseAnualConfirmada").props.disabled).toBe(true);
  });

  it.each([
    ["2023-09-01", ""],
    ["", "2024-01-10"],
    ["2023-09-01", "2023-08-31"],
    ["2023-09-01", "2024-02-30"],
    ["2023-09-01", "2024-09-01"],
    ["2024-02-29", "2025-03-01"],
  ])("mantém rascunho sem sugerir ou permitir confirmação de %s a %s", (inicio, fim) => {
    const alterar = abrir(inicio, fim, { anoReferencia: "2023" });
    expect(campo("anoReferencia").props.value).toBe("2023");
    expect(campo("baseAnualConfirmada").props.disabled).toBe(true);
    expect(tela.root.findAllByType("button").some(b => b.children.join("").startsWith("Usar "))).toBe(false);
    expect(alterar).not.toHaveBeenCalled();
  });
});
