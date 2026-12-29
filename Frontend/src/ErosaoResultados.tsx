import { textoReferencia } from "./textoReferencia";
import { formatarResultado as numero } from "./formatacaoTrabalho";
import type { FosforoAguaResultado, MetaisPesadosResultado } from "./types";

const origens: Record<string, string> = {
  MANUAL: "Valor usado no cálculo", MEDIDO: "Medição de campo", PADRAO_WFLDB_BR: "Padrão WFLDB Brasil",
  FATORES_EROSAO: "Estimativa pelos fatores de erosão", FATORES_EROSAO_REGIONAL: "Estimativa com fatores regionais",
  POR_TALHAO: "Média dos Talhões ponderada pela área",
};
const textoOrigem = (valor?: string | null) => valor ? origens[valor] ?? valor : "Origem não informada";
const nomesMetal = { cd: "Cd", cu: "Cu", pb: "Pb", cr: "Cr", hg: "Hg", as: "As" } as const;
type Metal = keyof typeof nomesMetal;
const metais: Metal[] = ["cd", "cu", "pb", "cr", "hg", "as"];

export function ResultadoFosforoAgua({ resultado, mostrarTotal = true }: { resultado: FosforoAguaResultado; mostrarTotal?: boolean }) {
  return <>
    <dl className="mt-result-components">
      <div><dt>Fósforo por área</dt><dd>{numero(resultado.fosforoAguaKgPHaAno)} kg P/ha/ano</dd></div>
      {mostrarTotal && <div><dt>Fósforo total</dt><dd>{numero(resultado.fosforoAguaKgPTalhaoAno)} kg P/ano</dd></div>}
      {resultado.porToneladaKgP != null && <div><dt>Fósforo por tonelada</dt><dd>{numero(resultado.porToneladaKgP)} kg P/t/ano</dd></div>}
      <div><dt>Solo erodido</dt><dd>{numero(resultado.soloErodidoKgHaAno)} kg solo/ha/ano · {textoOrigem(resultado.origemSoloErodido)}</dd></div>
      {resultado.origemSoloErodido !== "POR_TALHAO" && <>
        <div><dt>Teor de fósforo na camada superficial do solo</dt><dd>{numero(resultado.teorFosforoTopsoilKgPKgSolo)} kg P/kg solo · {textoOrigem(resultado.origemTeorFosforoTopsoil)}</dd></div>
        <div><dt>Fator de enriquecimento</dt><dd>{numero(resultado.fatorEnriquecimentoFosforo)} · {textoOrigem(resultado.origemFatorEnriquecimentoFosforo)}</dd></div>
        <div><dt>Fração do solo erodido que chega ao rio</dt><dd>{numero(resultado.fracaoSoloErodidoChegaRio)} · {textoOrigem(resultado.origemFracaoSoloErodidoChegaRio)}</dd></div>
      </>}
    </dl>
    <DetalhesErosao detalhes={resultado.detalhes} alertas={resultado.alertas} />
  </>;
}

export function ResultadoMetaisPesados({ resultado }: { resultado: MetaisPesadosResultado }) {
  return <>
    <p>Os totais anuais para a água e o solo estão em kg. A retirada pela colheita é apresentada em mg por hectare ao ano.</p>
    <div className="mt-metais-results"><TabelaMetais titulo="Erosão para água superficial" valores={resultado.erosaoAguaSuperficialKgTalhaoAno} unidade="kg/ano" />
      <TabelaMetais titulo="Saldo no solo agrícola" valores={resultado.soloAgricolaKgTalhaoAno} unidade="kg/ano" />
      <TabelaMetais titulo="Retirada pela colheita" valores={resultado.retiradaColheitaMgHaAno} unidade="mg/ha/ano" /></div>
    <dl className="mt-result-components">
      <div><dt>Solo erodido</dt><dd>{numero(resultado.soloErodidoKgHaAno)} kg solo/ha/ano · {textoOrigem(resultado.origemSoloErodido)}</dd></div>
      {resultado.origemSoloErodido !== "POR_TALHAO" && <>
        <div><dt>Fator de acumulação</dt><dd>{numero(resultado.fatorAcumulacao)} · {textoOrigem(resultado.origemFatorAcumulacao)}</dd></div>
        <div><dt>Fator de erosão até a água</dt><dd>{numero(resultado.fatorErosaoAteAgua)} · {textoOrigem(resultado.origemFatorErosaoAteAgua)}</dd></div>
      </>}
    </dl>
    <DetalhesMetais detalhes={resultado.detalhes} alertas={resultado.alertas} />
  </>;
}

function TabelaMetais({ titulo, valores, unidade }: { titulo: string; valores?: Record<string, number | null> | null; unidade: string }) {
  return <section className="mt-metais-result-table" aria-label={titulo}><h4>{titulo}</h4><dl>{metais.map(metal => <div key={metal}><dt>{nomesMetal[metal]}</dt><dd>{valores?.[metal] == null ? "Não disponível" : `${numero(valores[metal])} ${unidade}`}</dd></div>)}</dl></section>;
}

const parametros: Record<string, [string, string]> = {
  soloErodidoKgHaAno: ["Solo erodido", "kg solo/ha/ano"],
  teorFosforoTopsoilKgPKgSolo: ["Teor de fósforo na camada superficial", "kg P/kg solo"],
  fatorEnriquecimentoFosforo: ["Fator de enriquecimento de fósforo", ""],
  fracaoSoloErodidoChegaRio: ["Fração do solo erodido que chega ao rio", ""],
  teorSoloMgKg: ["Teores no solo", "mg/kg solo"],
  fatorAcumulacao: ["Fator de acumulação", ""],
  fatorErosaoAteAgua: ["Fator de erosão até a água", ""],
  entradaMineralMgHaAno: ["Entradas minerais", "mg/ha/ano"],
  entradaManureMgHaAno: ["Entradas orgânicas", "mg/ha/ano"],
  rendimentoMateriaSecaKgHaAno: ["Rendimento de matéria seca", "kg/ha/ano"],
  teorCropMgKgMateriaSeca: ["Teores na colheita", "mg/kg de matéria seca"],
};

function Parametros({ valores }: { valores: Record<string, unknown> }) {
  return <ul>{Object.entries(valores).map(([campo, valor]) => {
    const [rotulo, unidade] = parametros[campo] ?? [campo, ""];
    if (valor && typeof valor === "object" && metais.some(m => m in valor)) {
      return <li key={campo}><TabelaMetais titulo={rotulo} valores={valor as Record<string, number | null>} unidade={unidade} /></li>;
    }
    return <li key={campo}>{rotulo}: {typeof valor === "number" ? `${numero(valor)} ${unidade}`.trim() : typeof valor === "string" ? valor : "Não disponível"}</li>;
  })}</ul>;
}

function DetalhesErosao({ detalhes, alertas }: { detalhes?: FosforoAguaResultado["detalhes"]; alertas?: string[] }) {
  return <>{!!detalhes?.length && <details className="mt-result-details"><summary>Detalhes diagnósticos da erosão</summary>
    <dl>{detalhes.map((detalhe, index) => <div key={`${detalhe.item}-${index}`}><dt>{detalhe.item === "fosforoAguaKgPHaAno" ? "Fósforo transportado pela erosão" : detalhe.item}</dt>
      <dd>{numero(detalhe.resultadoKgPHaAno)} kg P/ha/ano<Parametros valores={detalhe.valores ?? {}} /></dd></div>)}</dl>
  </details>}{(alertas ?? []).map((alerta, index) => <p key={index}>{textoReferencia(alerta).replace("fatores de erosao", "fatores de erosão")}</p>)}</>;
}

function DetalhesMetais({ detalhes, alertas }: { detalhes?: MetaisPesadosResultado["detalhes"]; alertas?: string[] }) {
  const nomes: Record<string, string> = { erosaoAguaSuperficialKgHaAno: "Erosão para água superficial por área", soloAgricolaKgHaAno: "Saldo no solo agrícola por área" };
  return <>{!!detalhes?.length && <details className="mt-result-details"><summary>Detalhes diagnósticos dos metais</summary>
    {detalhes.map((detalhe, index) => <div key={`${detalhe.nome}-${index}`}>
      <TabelaMetais titulo={nomes[detalhe.nome] ?? detalhe.nome} valores={detalhe.resultadoKgHaAno} unidade="kg/ha/ano" />
      <details><summary>Parâmetros considerados</summary><Parametros valores={detalhe.parametros ?? {}} /></details>
    </div>)}
  </details>}{(alertas ?? []).map((alerta, index) => <p key={index}>{textoReferencia(alerta)}</p>)}</>;
}
