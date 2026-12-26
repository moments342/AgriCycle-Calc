import { createElement } from "react";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { afterEach, expect, it, vi } from "vitest";
import { SeletorUnidade } from "./SeletorUnidade";

let tela: ReactTestRenderer;
afterEach(async () => {
  await act(async () => tela?.unmount());
  vi.unstubAllGlobals();
});

function preparar(valor: string, unidade: string, destino: string) {
  vi.stubGlobal("document", { activeElement: null });
  vi.stubGlobal("HTMLElement", class {});
  const onChange = vi.fn();
  const medida = { valor, unidade, escala: 2 };
  act(() => {
    tela = create(createElement(SeletorUnidade, {
      medida, rotulo: "Unidade", opcoes: [unidade, destino], onChange,
    }));
  });
  const trocar = () => act(() => tela.root.findByType("select").props.onChange({ target: { value: destino } }));
  const clicar = (texto: string) => {
    const botao = tela.root.findAllByType("button").find(b => b.children.join("").startsWith(texto));
    expect(botao).toBeDefined();
    act(() => botao!.props.onClick());
  };
  trocar();
  return { trocar, clicar, onChange };
}

it("trocar e cancelar preserva a unidade inicial, sem acionar o salvamento", () => {
  const { trocar, clicar, onChange } = preparar("6500", "kg/ha", "t/ha");
  expect(tela.root.findByType("select").props.value).toBe("kg/ha");
  clicar("Cancelar");
  expect(onChange).not.toHaveBeenCalled();
  trocar();
  clicar("Converter para 6,5 t/ha");
  expect(onChange.mock.calls).toEqual([[{ valor: "6.5", unidade: "t/ha", escala: 2 }]]);
});

it("confirma explicitamente a manutenção do número quando a base muda", () => {
  const { clicar, onChange } = preparar("120", "m3/ha", "m3");
  expect(onChange).not.toHaveBeenCalled();
  expect(tela.root.findAllByType("button").some(b => b.children.join("").includes("Converter"))).toBe(false);
  clicar("Manter 120 m3");
  expect(onChange.mock.calls).toEqual([[{ valor: "120", unidade: "m3", escala: 2 }]]);
});

it.each(["", "0", "0.00"])("troca sem diálogo quando não há quantidade a converter em '%s'", valor => {
  const { onChange } = preparar(valor, "fracao", "%");
  expect(onChange.mock.calls).toEqual([[{ valor, unidade: "%", escala: 2 }]]);
  expect(tela.root.findAllByType("dialog")).toHaveLength(0);
});
