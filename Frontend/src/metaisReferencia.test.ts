import { createElement } from "react";
import { act, create } from "react-test-renderer";
import { describe, expect, it } from "vitest";
import { TeoresMetaisAplicacao } from "./MetaisCiclo";
import { referenciaMetaisProduto, teoresDaReferencia } from "./metaisReferencia";
import type { EntradaAgricola } from "./ciclosApi";

const entrada = (dados: Partial<EntradaAgricola> = {}): EntradaAgricola => ({ id: "entrada", tipo: "CORRETIVO", produto: "Marca do calcário",
  co2Fossil: { tipo: "CALCARIO_DOLOMITICO" }, declaracao: "INFORMADO", quantidade: { valor: "100", unidade: "kg/ha", escala: 6 }, ...dados });
function montar(inicial: EntradaAgricola) {
  let item = inicial;
  const props = () => ({ item, alterar: (proxima: EntradaAgricola) => { item = proxima; tela.update(createElement(TeoresMetaisAplicacao, props())); } });
  const tela = create(createElement(TeoresMetaisAplicacao, props()));
  const clicar = (nome: string) => act(() => tela.root.findAllByType("button").find(b => b.children.includes(nome))!.props.onClick());
  return { tela, item: () => item, clicar };
}

describe("referência de metais do produto", () => {
  it("reconhece calcário pelo tipo e preserva as lacunas da fonte", () => {
    const e = entrada();
    expect(teoresDaReferencia(referenciaMetaisProduto(e))).toMatchObject({ unidade: "mg/kg produto", valores: { cu: "6.0", cr: "9.9" } });
    expect(teoresDaReferencia(referenciaMetaisProduto(e))!.valores.cd).toBeUndefined();
    const { tela, item } = montar(e);
    expect(JSON.stringify(tela.toJSON())).toContain("Sem referência");
    expect(JSON.stringify(tela.toJSON())).toContain("6,0");
    expect(item().metais).toBeUndefined();
    tela.unmount();
  });

  it("inicia a edição com os valores de referência e conserva o manual ao alternar", () => {
    const { tela, item, clicar } = montar(entrada());
    clicar("Informar teores manualmente");
    expect(item().metais?.teores?.valores).toEqual({ cu: "6.0", cr: "9.9" });
    act(() => tela.root.findByProps({ "data-requisito-campo": "metais.teores.valores.cu" }).props.onChange({ target: { value: "0" } }));
    expect(item().metais?.teores?.valores.cu).toBe("0");
    clicar("Usar teores de referência");
    expect(item().metais?.usarReferencia).toBe(true);
    expect(item().metais?.teores?.valores.cu).toBe("0");
    expect(JSON.stringify(tela.toJSON())).toContain("6,0");
    clicar("Informar teores manualmente");
    expect(item().metais?.usarReferencia).toBe(false);
    expect(item().metais?.teores?.valores.cu).toBe("0");
    tela.unmount();
  });

  it("mantém análises antigas manuais sem misturar unidade ou completar ausências", () => {
    const { tela, item } = montar(entrada({ metais: { teores: { unidade: "mg/L", valores: { cd: "0" }, fonte: "Laudo anterior" } } }));
    expect(JSON.stringify(tela.toJSON())).toContain("Teores informados manualmente");
    expect(item().metais?.teores).toEqual({ unidade: "mg/L", valores: { cd: "0" }, fonte: "Laudo anterior" });
    tela.unmount();
  });

  it("permite associar uma referência ao nome comercial e exige matéria seca nos orgânicos", () => {
    const { tela, item } = montar(entrada({ tipo: "FERTILIZANTE_ORGANICO", produto: "Marca do esterco", co2Fossil: undefined }));
    act(() => tela.root.findByProps({ "data-requisito-campo": "metais.produtoReferencia" }).props.onChange({ target: { value: "icv-919" } }));
    expect(referenciaMetaisProduto(item())?.unidade).toBe("mg/kg MS");
    expect(JSON.stringify(tela.toJSON())).toContain("Fração de matéria seca da entrada");
    expect(item().metais?.teores).toBeUndefined();
    tela.unmount();
  });

  it("não atribui teores a um produto incompatível ou sem correspondência", () => {
    expect(referenciaMetaisProduto(entrada({ produto: "Urea", co2Fossil: undefined }))).toBeUndefined();
    expect(referenciaMetaisProduto(entrada({ tipo: "FERTILIZANTE_MINERAL", produto: "UAN" }))).toBeUndefined();
    expect(referenciaMetaisProduto(entrada({ metais: { produtoReferencia: "icv-898" } }))).toBeUndefined();
  });
});
