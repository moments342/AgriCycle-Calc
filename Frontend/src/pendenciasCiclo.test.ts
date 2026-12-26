import { expect, it } from "vitest";
import type { Ciclo, DiagnosticoCalculo, EtapaAgricola, RequisitoCalculo } from "./ciclosApi";
import { correcoesPorCampo, localizarPendencia } from "./pendenciasCiclo";

it("agrupa uma correção por campo, sem misturar entradas, etapas ou Talhões", () => {
  const destino = { secao: "ETAPA:a", campo: "esterco.percentualN", etapaId: "a", entradaId: "1", talhaoId: "norte" };
  const requisito = (alteracoes = {}) => ({ situacao: "AUSENTE", destino, ...alteracoes } as RequisitoCalculo);
  const diagnostico = (nome: string, requisitos: RequisitoCalculo[]) => ({
    nome, cobertura: "DISPONIVEL", aplicabilidade: "APLICAVEL", requisitos,
  } as DiagnosticoCalculo);
  const itens = correcoesPorCampo([
    diagnostico("Lixiviação de nitrato", [requisito(), requisito({ destino: { ...destino, entradaId: "2" } })]),
    diagnostico("NO₂", [requisito(), requisito({ destino: { ...destino, talhaoId: "sul" } }),
      requisito({ destino: { ...destino, etapaId: "b" } }), requisito({ situacao: "ATENDIDO" })]),
    diagnostico("N₂O", [requisito({ destino: { ...destino, secao: "CALCULOS:NO2" } })]),
    { ...diagnostico("Não aplicável", [requisito()]), aplicabilidade: "NAO_APLICAVEL" },
  ]);
  expect(itens).toHaveLength(4);
  expect(itens[0].calculos).toEqual(["Lixiviação de nitrato", "NO₂"]);
});

it("distingue produto, quantidade e unidade da mesma entrada distribuída", () => {
  const etapas: EtapaAgricola[] = [{ id: "e", nome: "Adubação", tipo: "FERTILIZACAO_BASE", declaracao: "INFORMADO",
    fonte: { modo: "DISTRIBUIDA", talhaoIds: ["norte"] }, entradas: [], recortes: [{
      talhaoId: "norte", declaracao: "INFORMADO", entradas: [{ id: "i", produto: "Urea", tipo: "FERTILIZANTE_MINERAL",
        declaracao: "INFORMADO", quantidade: { valor: "", unidade: "kg/ha", escala: 6 } }],
    }] }];
  const ciclo = { documento: { etapas } } as Ciclo;
  const pendencia = { campo: "entrada:i", mensagem: "Confira o número: sem valor negativo." };
  expect(localizarPendencia(pendencia, ciclo)).toMatchObject({
    mensagem: "Informe a quantidade em kg/ha.",
    destino: { secao: "ETAPA:e", campo: "quantidade.valor", entradaId: "i", talhaoId: "norte" },
  });
  expect(localizarPendencia({ ...pendencia, mensagem: "Informe o nome do produto." }, ciclo).destino.campo).toBe("produto");
  expect(localizarPendencia({ ...pendencia, campo: "entrada:i/quantidade.unidade" }, ciclo).destino.campo).toBe("quantidade.unidade");
});
