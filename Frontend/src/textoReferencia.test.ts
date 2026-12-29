import { readFileSync } from "node:fs";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { MotorPreviaCard, OrigemResultado } from "./ResultadosCiclo";
import type { MotorPrevia, SnapshotCiclo } from "./ciclosApi";
import { ResumoEntradas } from "./Ciclos";
import { ValoresAuditoria } from "./Auditoria";
import { DadosCalculoAnterior } from "./DadosCalculoAnterior";
import { produtosIcv } from "./catalogoInsumosIcv";
import type { EntradaAgricola } from "./ciclosApi";
import { textoReferencia } from "./textoReferencia";

const termosTecnicos = /planilh|workbook|icv\s*calc|input data|br - (calc|lci)|C320|B899|J899|\.xlsx/i;

describe("origem dos dados nas telas", () => {
  it("filtra as fontes em listas da auditoria sem ocultar códigos de substâncias", () => {
    const valor = { fontes: ["Methodologies", "C320", "Laudo local"], aba: "Guidance", celulaOrigem: "A1", substancia: "SC42" };
    const html = renderToStaticMarkup(createElement(ValoresAuditoria, { valor }));
    expect(html).not.toMatch(/Methodologies|C320|Guidance|celulaOrigem|A1/);
    expect(html).toContain("SC42");
    expect(html).toContain("Laudo local");
  });

  it("preserva o pH dos recortes sem exibir os endereços antigos da referência regional", () => {
    const phOrigem = "REGIONAL: fatores-regionais-br.csv; planilha BR - Calc!B948:Q1114";
    const snapshotAtual = { id: "amonia", instante: "2026-10-01T12:00:00Z", motor: "AMONIA", documento: { etapas: [] },
      subexecucoes: [{ talhaoId: "t1", adaptacao: { phOrigem, entrada: { contexto: { phSolo: 5.94 } } } }] };
    const motor = { motor: "AMONIA", cicloNumero: 1, situacao: "ATUAL", snapshotAtual } as unknown as MotorPrevia;
    const html = renderToStaticMarkup(createElement(MotorPreviaCard, { motor, contribuicoes: [] }));
    expect(html).toContain("Resultados por recorte");
    expect(html).toContain("pH 5,94 · Referência regional");
    expect(html).not.toMatch(/B948|Q1114|planilha|BR - Calc|fatores-regionais/i);
    expect(textoReferencia("Laudo local")).toBe("Laudo local");
  });

  it("mostra a versão bibliográfica da remoção de carbono nos resultados, dependências e histórico", () => {
    const versaoMotor = "carbon-uptake-wfldb-2019";
    const snapshotAtual = { id: "carbono", instante: "2026-10-01T12:00:00Z", motor: "CARBON_UPTAKE", versaoMotor, documento: { etapas: [] } };
    const motor = { motor: "CARBON_UPTAKE", cicloNumero: 1, situacao: "ATUAL", snapshotAtual,
      dependencias: [{ motor: "CARBON_UPTAKE", situacao: "ATUAL", versaoMotor }] } as unknown as MotorPrevia;
    const html = renderToStaticMarkup(createElement(MotorPreviaCard, { motor, contribuicoes: [] }));
    expect(html).not.toContain(versaoMotor);
    expect(html.match(/WFLDB 2019/g)).toHaveLength(2);
    for (const tela of [DadosCalculoAnterior, ValoresAuditoria]) {
      const historico = renderToStaticMarkup(createElement(tela, { valor: { versaoMotor } }));
      expect(historico).toContain("WFLDB 2019");
      expect(historico).not.toContain(versaoMotor);
    }
  });

  it("traduz a procedência antiga no histórico e nos resultados de nitrogênio", () => {
    const valor = { origemFatorRegional: "BR_CALC_VLOOKUP_INDEX_14_AGRICULTURAL_SOIL_FACTOR", fonte: "NoBufferRes!S:U" };
    const historico = renderToStaticMarkup(createElement(DadosCalculoAnterior, { valor }));
    expect(historico).toContain("Fator regional de solo agrícola");
    expect(historico).not.toMatch(/VLOOKUP|BR_CALC|NoBufferRes/);
    const snapshot = { id: "n2o", instante: "2026-10-01T12:00:00Z", motor: "N2O_AR", documento: { etapas: [] },
      origensAmbientais: [{ tipo: "AMBIENTAL", campo: "fracaoAreaRenovadaAnualmente", valor: 1, unidade: "fracao",
        origem: "PADRAO_MODELO", fonte: "PADRAO_MODELO:N2O_AR_E133=1" }] } as unknown as SnapshotCiclo;
    const resultado = renderToStaticMarkup(createElement(OrigemResultado, { snapshot }));
    expect(resultado).toContain("Renovação anual padrão");
    expect(resultado).not.toContain("E133");
    expect(resultado).toContain("1,00 fração");
  });

  it("reconhece nomes isolados e intervalos sem confundir termos agrícolas e bibliográficos", () => {
    const abas: string[] = JSON.parse(readFileSync("../Backend/src/test/resources/origens-abas.json", "utf8"));
    expect(abas).toHaveLength(47);
    for (const aba of abas) {
      for (const fonte of [aba, "Aba: " + aba, 'Referência da aba "' + aba + '".', "'" + aba + "'!$B:$D", aba + "!3:10", aba + "!A1", aba + "!$B$22:$D$23"]) {
        expect(textoReferencia(fonte), fonte).not.toContain(aba);
        const html = renderToStaticMarkup(createElement(DadosCalculoAnterior, { valor: { fonte } }));
        expect(html, fonte).not.toContain(aba);
      }
    }
    for (const citacao of ["IPCC (2019). Refinement to the 2006 Guidelines.", "Technical Guidance to Prepare National Emission Inventories", "Laudo 2026", "CO2", "NO2", "N2O"])
      expect(textoReferencia(citacao)).toBe(citacao);
  });

  it("mantém a composição do NPK e a edição manual de metais em revisões anteriores", () => {
    const fonte = "Valores iniciais: ICVCalc_jun2025_v1.1; BR - Calc!B899:J899; edição manual";
    const entrada: EntradaAgricola = {
      id: "1", tipo: "FERTILIZANTE_MINERAL", produto: "NPK fertilizer", referenciaIcv: "ICV25-C320",
      declaracao: "INFORMADO", quantidade: { valor: "322", unidade: "kg/ha", escala: 6 },
      mineral: { grupo: "NPK_FERTILIZER", composicaoManual: {
        percentualN: "1", percentualP2o5: "1", percentualK2o: "1", fonte: "Laudo da fazenda",
      } },
      metais: { teores: { unidade: "mg/kg produto", fonte, valores: { cd: "0", cu: "1", pb: "2", cr: "3", hg: "4", as: "5" } } },
    };
    const html = renderToStaticMarkup(createElement(ResumoEntradas, { entradas: [entrada], apenasDetalhes: true }));
    expect(html).not.toMatch(termosTecnicos);
    expect(html).toContain("Fertilizante NPK");
    expect(html).toContain("N 1,00%");
    expect(html).toContain("Laudo da fazenda");
    expect(html).toContain("teores completos");
    expect(html).toContain("editados manualmente");
    expect(entrada.metais?.teores?.fonte).toBe(fonte);
  });

  it("trata a origem antiga sem ocultar avisos agrícolas nem referências bibliográficas", () => {
    const valor = { fonte: "ICVCalc_jun2025_v1.1 · Input Data!C320", celulaFormula: "BR - LCI!D806",
      alertas: ["A fórmula da planilha não inclui torta de filtro nem chorume bovino neste cálculo."] };
    const html = renderToStaticMarkup(createElement(DadosCalculoAnterior, { valor }));
    expect(html).not.toMatch(termosTecnicos);
    expect(html).toContain("torta de filtro nem chorume bovino");
    expect(textoReferencia("WFLDB 2019")).toBe("WFLDB 2019");
    expect(textoReferencia("BR - Calc!E1261:E1266; média fixa SP 35% / MG 65%")).toContain("65%");
    expect(textoReferencia("workbook-residuos-manual-v1")).not.toMatch(termosTecnicos);
    expect(produtosIcv("DEFENSIVO").map(p => p.grupo).join(" ")).not.toMatch(termosTecnicos);
  });
});
