import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { AplicacaoAgricola, percentualAgricola } from "./AplicacoesAgricolas";
import { valorParametro } from "./EditorParametros";
import { ResumoTeoresMetaisAplicacao } from "./MetaisCiclo";
import { ResumoFracoesProducao } from "./ProducaoFatores";
import { PestLciEntrada, ResultadoPestLci } from "./PestLciCiclo";
import type { EntradaAgricola } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";

const contexto: ContextoInventario = {
  fazenda: { id: "fazenda-1", projetoId: "projeto-1", nome: "Fazenda", produtor: null, areaTotal: "10", areaProdutiva: "10", regiao: { id: "BR", nome: "Brasil", nivel: "PAIS", nomeCanonico: "Brasil", versaoCatalogo: "1" }, arquivado: false, versao: 1 },
  talhoes: [], fatoresRegionais: {}, condicaoClimatica: "WARM", origemClima: "MANUAL", versaoRegional: "1", origemFatores: "CATALOGO",
  catalogos: { culturas: { dados: [] }, fertilizantes: { dados: [], versao: "1" } },
};

describe("aplicação agrícola compartilhada", () => {
  it("distingue zero de dado ausente e exibe a unidade salva em português", () => {
    expect(percentualAgricola("")).toBe("não informado");
    expect(percentualAgricola(0)).toBe("0,00%");
    expect(valorParametro(undefined, "kg/ha")).toBe("Não informado");
    expect(valorParametro({ valor: "0.5", unidade: "fracao", escala: 6 }, "fração")).toBe("0,50 fração");
    expect(valorParametro({ valor: "25", unidade: "%", escala: 6 }, "fração")).toBe("25,00 %");
  });

  it("não informa retorno ao padrão de matéria seca quando a cultura não tem referência", () => {
    const html = renderToStaticMarkup(createElement(ResumoFracoesProducao, {
      ambiente: { fracaoMateriaSecaNecessaria: { valor: "0", escala: 6, unidade: "fracao" } }, contexto, somenteMateriaSeca: true,
    }));
    expect(html).toContain("Matéria seca efetiva: pendente");
    expect(html).toContain("informe matéria seca maior que zero");
    expect(html).not.toMatch(/pendente fração|Zero usa a referência/);
  });

  it("não indica teores completos com um valor inválido e preserva zero nos demais", () => {
    const item: EntradaAgricola = { id: "entrada", produto: "Produto", tipo: "FERTILIZANTE_MINERAL", declaracao: "INFORMADO",
      quantidade: { valor: "10", unidade: "kg/ha", escala: 6 }, metais: { teores: { unidade: "mg/kg produto", valores: { cd: "0", cu: "0", cr: "0", as: "0", hg: "0", pb: "na" } } } };
    const html = renderToStaticMarkup(createElement(ResumoTeoresMetaisAplicacao, { item }));
    expect(html).toContain("1 teor pendente");
    expect(html).not.toContain("teores completos");
  });

  it("permite os dois grupos PestLCI e exige o par inicial após informar zero em um de seus campos", () => {
    const registro = { id: "substancia", substancia: "Ativo", inicial: {}, secundaria: {} };
    const item: EntradaAgricola = { id: "aplicacao", produto: "Produto", tipo: "DEFENSIVO", declaracao: "INFORMADO",
      quantidade: { valor: "1", unidade: "kg/ha", escala: 6 }, pestLci: [registro] };
    const mostrar = () => renderToStaticMarkup(createElement(PestLciEntrada, { item, alterar: () => undefined }));
    expect(mostrar()).toContain("Solo do campo e Fora do campo no mesmo grupo");
    const zero = { valor: "0", unidade: "kg/ha", escala: 12 };
    item.pestLci = [{ ...registro, inicial: { AIR: zero, FIELD_SOIL_SURFACE: zero }, secundaria: { OFF_FIELD_SURFACE: zero } }];
    expect(mostrar()).toContain("Falta preencher: Fora do campo inicial.");
  });

  it("mostra um resultado PestLCI por aplicação sem forjar intensidade por produto", () => {
    const html = renderToStaticMarkup(createElement(ResultadoPestLci, { resultado: { aviso: "", aplicacoes: [{
      aplicacaoId: "a", registroId: "s", substancia: "Substância teste", produto: "Produto", areaHa: 1,
      inicial: {}, secundaria: {}, projecoesLegadas: [],
      ar: { quantidadeKgHa: 0, quantidadeKg: 0, quantidadeKgPorKgProduto: null, origemValor: "INICIAL" },
    }] } }));
    expect(html).toContain("0,00 kg/ha");
    expect(html).toContain("requer a produção colhida");
    expect(html).not.toContain("não disponível kg/kg");
    expect(html.match(/Substância teste/g)).toHaveLength(1);
  });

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
