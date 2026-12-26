import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { DadosCalculoAnterior, resultadoParaConsulta } from "./DadosCalculoAnterior";
import { EditorCalculoAnterior } from "./EditorCalculoAnterior";
import type { CalculoAnterior } from "./calculosAnterioresApi";

const exibir = (valor: unknown) => renderToStaticMarkup(createElement(DadosCalculoAnterior, { valor }));

describe("consulta de cálculos avulsos", () => {
  it("preserva o texto das identificações e fontes e apresenta datas e medidas em português", () => {
    const html = exibir({ talhao: "001", fazenda: "RICE", fonte: "2025", dataInicial: "2024-05-01", volume: "120", item: "POULTRY PULLET_LITTER" });
    for (const texto of [">001<", ">RICE<", ">2025<", ">01/05/2024<", ">120,00<", "Aves · Cama de frangas"]) expect(html).toContain(texto);
  });

  it("distingue a unidade anual de LUC da emissão de CO₂ fóssil por tonelada", () => {
    expect(exibir({ co2LucKgHaAno: "0", porToneladaKgCo2: "0" })).toContain("(kg CO₂/t/ano)");
    expect(exibir({ co2FossilKg: "0", porToneladaKgCo2: "0" })).toContain("(kg CO₂/t)");
  });

  it("distingue taxa zero de taxa ausente na entrada sem reescrever o histórico", () => {
    const alerta = "Sem taxa informada, o cálculo anterior de mudança de uso da terra usa zero conforme a metodologia legada.";
    const resultado = { alertas: [alerta, alerta] };
    expect(resultadoParaConsulta(resultado, { emissaoLucTco2HaAno: "0.000000" })?.alertas).toEqual(["A taxa de mudança de uso da terra foi informada como zero."]);
    expect(resultadoParaConsulta(resultado, { emissaoLucTco2HaAno: null })?.alertas).toEqual([alerta]);
    expect(resultado.alertas).toEqual([alerta, alerta]);
  });
});

describe("nova execução avulsa de Amônia", () => {
  function editor(grupoAnimal: string) {
    const dados: CalculoAnterior = {
      registro: { id: "1", fazendaNome: "Norte", talhaoNome: "A", dataReferencia: "2024-05-01", tipoCalculo: "AMONIA_BR",
        estado: "CALCULADO", status: "ATIVO", origemIdentificacao: "", podeExecutar: true, orientacao: "" },
      versao: 0, entradaSalva: { manures: [{ grupoAnimal }] }, historico: [],
    };
    const ignorar = () => undefined;
    return renderToStaticMarkup(createElement(EditorCalculoAnterior, {
      token: "", dados, onSalvo: ignorar, onCancelar: ignorar, onEmExecucao: ignorar, onPendente: ignorar,
    }));
  }

  it("exibe os tipos aceitos pelo cálculo para cada grupo animal", () => {
    const bovinos = editor("CATTLE"), aves = editor("POULTRY"), suinos = editor("PIGS");
    expect(bovinos).toContain('value="STAPLE_MANURE"');
    expect(bovinos).not.toContain('value="CATTLE_SLURRY"');
    expect(bovinos).not.toContain('value="PULLET_LITTER"');
    expect(aves).toContain('value="PULLET_LITTER"');
    expect(aves).not.toContain('value="LIQUID_MANURE"');
    expect(suinos).toContain('value="SOLID_MANURE"');
    expect(suinos).not.toContain('value="STAPLE_MANURE"');
  });
});
