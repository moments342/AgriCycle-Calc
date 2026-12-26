import { describe, expect, it } from "vitest";
import { filtrarProdutos, type OpcaoProduto } from "./BuscaProdutoCatalogo";
import { produtoIcv } from "./catalogoInsumosIcv";

describe("busca compartilhada do catálogo de produtos", () => {
  const ureia = { nome: "Urea", rotulo: "Ureia", referencia: produtoIcv("ICV25-C415") };
  const mistura = { nome: "Urea Ammonium Nitrate (UAN)", rotulo: "Ureia e nitrato de amônio (UAN)" };
  const mineral: OpcaoProduto[] = [mistura, ureia, { nome: "AS", rotulo: "Sulfato de amônio" }];

  it("prioriza correspondência exata, mantendo a composição e o grupo do catálogo", () => {
    const encontrados = filtrarProdutos(mineral, " UREIA  ");
    expect(encontrados).toEqual([ureia, mistura]);
    expect(encontrados[0].referencia?.grupoMineral).toBe("UREA");
    expect(mineral[0]).toBe(mistura);
  });
  it("ordena por rótulo e aceita nome original, abreviação e texto sem acentos", () => {
    expect(filtrarProdutos(mineral, "amonio")).toEqual([mineral[2], mistura]);
    expect(filtrarProdutos(mineral, "Ammonium")).toEqual([mistura]);
    expect(filtrarProdutos(mineral, "uan")).toEqual([mistura]);
    expect(filtrarProdutos(mineral, "produto ausente")).toEqual([]);
  });
  it("mantém a busca por substância do defensivo", () => {
    const produto = { nome: "Produto A", rotulo: "Produto A", substancias: ["pyraclostrobin"] };
    expect(filtrarProdutos([produto], "PYRACLO")).toEqual([produto]);
  });
});
