import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { AplicacaoAgricola } from "./AplicacoesAgricolas";
import type { EntradaAgricola } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";

const contexto: ContextoInventario = {
  fazenda: { id: "fazenda-1", projetoId: "projeto-1", nome: "Fazenda", produtor: null, areaTotal: "10", areaProdutiva: "10", regiao: { id: "BR", nome: "Brasil", nivel: "PAIS", nomeCanonico: "Brasil", versaoCatalogo: "1" }, arquivado: false, versao: 1 },
  talhoes: [], fatoresRegionais: {}, condicaoClimatica: "WARM", origemClima: "MANUAL", versaoRegional: "1", origemFatores: "CATALOGO",
  catalogos: { culturas: { dados: [] }, fertilizantes: { dados: [], versao: "1" } },
};

describe("aplicação agrícola compartilhada", () => {
  it("permite registrar nitrogênio total do esterco sem exigir citação, separado do TAN", () => {
    const item: EntradaAgricola = { id: "entrada-1", produto: "Esterco bovino", tipo: "FERTILIZANTE_ORGANICO", declaracao: "INFORMADO", quantidade: { valor: "1", unidade: "t/ha", escala: 6 },
      esterco: { grupoAnimal: "CATTLE", tipo: "STAPLE_MANURE", densidadeKgM3: "", fatorSazonalPercentual: "100", percentualN: "5.2", fonte: "Laudo de nitrogênio total" } };
    const html = renderToStaticMarkup(createElement(AplicacaoAgricola, { item, contexto, alterar: () => undefined }));
    expect(html).toContain("N total do esterco (%)");
    expect(html).not.toContain('data-requisito-campo="esterco.fonte"');
    expect(html).toContain("Laudo de nitrogênio total");
  });

  it("exibe a classificação do fertilizante mineral sem mostrar a origem registrada", () => {
    const item: EntradaAgricola = { id: "entrada-ureia", produto: "Urea", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO", quantidade: { valor: "100", unidade: "kg/ha", escala: 6 },
      co2Fossil: { tipo: "UREIA", fonte: "ICVCalc · BR - Calc!E191:E192" } };
    const html = renderToStaticMarkup(createElement(AplicacaoAgricola, { item, contexto, alterar: () => undefined }));
    expect(html).toContain("Fonte de CO₂ fóssil da aplicação");
    expect(html).not.toMatch(/Origem registrada|BR - Calc!E191:E192/);
  });

  it("não repete a classificação de calcário abaixo da escolha do produto", () => {
    const item: EntradaAgricola = { id: "entrada-calcario", produto: "Calcário dolomítico", tipo: "CORRETIVO", declaracao: "INFORMADO", quantidade: { valor: "100", unidade: "kg/ha", escala: 6 },
      co2Fossil: { tipo: "CALCARIO_DOLOMITICO", fonte: "Laudo de calagem" } };
    const html = renderToStaticMarkup(createElement(AplicacaoAgricola, { item, contexto, alterar: () => undefined }));
    expect(html).toBe("");
  });
});
