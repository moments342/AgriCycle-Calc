import { useNumeroDoInventario } from "./formatacaoTrabalho";
import type { FosforoAguaResultado, MetaisPesadosResultado } from "./types";

const textoOrigem = (valor?: string | null) => valor && valor !== "MANUAL" ? valor : valor === "MANUAL" ? "Valor manual registrado em Origem do resultado" : "Origem não informada";
const nomesMetal = { cd: "Cd", cu: "Cu", pb: "Pb", cr: "Cr", hg: "Hg", as: "As" } as const;
type Metal = keyof typeof nomesMetal;
const metais: Metal[] = ["cd", "cu", "pb", "cr", "hg", "as"];

export function ResultadoFosforoAgua({ resultado }: { resultado: FosforoAguaResultado }) {
  const numero = useNumeroDoInventario(6, 6);
  return <section className="mt-result-body" aria-label="Resultado de Fósforo para água superficial">
    <p>Emissão anual de fósforo para água superficial pela erosão.</p>
    <dl className="mt-result-components">
      <div><dt>Fósforo por área</dt><dd>{numero(resultado.fosforoAguaKgPHaAno)} kg P/ha/ano</dd></div>
      <div><dt>Fósforo no Talhão ou Ciclo</dt><dd>{numero(resultado.fosforoAguaKgPTalhaoAno)} kg P/ano</dd></div>
      {resultado.porToneladaKgP != null && <div><dt>Fósforo por tonelada</dt><dd>{numero(resultado.porToneladaKgP)} kg P/t</dd></div>}
      <div><dt>Solo erodido</dt><dd>{numero(resultado.soloErodidoKgHaAno)} kg solo/ha/ano · {textoOrigem(resultado.origemSoloErodido)}</dd></div>
      <div><dt>Teor de fósforo no topsoil</dt><dd>{numero(resultado.teorFosforoTopsoilKgPKgSolo)} kg P/kg solo · {textoOrigem(resultado.origemTeorFosforoTopsoil)}</dd></div>
      <div><dt>Fator de enriquecimento</dt><dd>{numero(resultado.fatorEnriquecimentoFosforo)} · {textoOrigem(resultado.origemFatorEnriquecimentoFosforo)}</dd></div>
      <div><dt>Fração que chega ao rio</dt><dd>{numero(resultado.fracaoSoloErodidoChegaRio)} · {textoOrigem(resultado.origemFracaoSoloErodidoChegaRio)}</dd></div>
    </dl>
    <DetalhesErosao detalhes={resultado.detalhes} alertas={resultado.alertas} />
  </section>;
}

export function ResultadoMetaisPesados({ resultado }: { resultado: MetaisPesadosResultado }) {
  const numero = useNumeroDoInventario(6, 6);
  return <section className="mt-result-body" aria-label="Resultado de Metais pesados">
    <p>Emissões e saldo anual dos seis metais registrados. Os valores por Talhão e por tonelada seguem a produção e a área do escopo.</p>
    <div className="mt-metais-results"><TabelaMetais titulo="Erosão para água superficial" valores={resultado.erosaoAguaSuperficialKgTalhaoAno} unidade="kg/ano" />
      <TabelaMetais titulo="Saldo no solo agrícola" valores={resultado.soloAgricolaKgTalhaoAno} unidade="kg/ano" />
      <TabelaMetais titulo="Retirada pela colheita" valores={resultado.retiradaColheitaMgHaAno} unidade="mg/ha/ano" /></div>
    <dl className="mt-result-components">
      <div><dt>Solo erodido</dt><dd>{numero(resultado.soloErodidoKgHaAno)} kg solo/ha/ano · {textoOrigem(resultado.origemSoloErodido)}</dd></div>
      <div><dt>Fator de acumulação</dt><dd>{numero(resultado.fatorAcumulacao)} · {textoOrigem(resultado.origemFatorAcumulacao)}</dd></div>
      <div><dt>Fator de erosão até a água</dt><dd>{numero(resultado.fatorErosaoAteAgua)} · {textoOrigem(resultado.origemFatorErosaoAteAgua)}</dd></div>
    </dl>
    <DetalhesMetais detalhes={resultado.detalhes} alertas={resultado.alertas} />
  </section>;
}

function TabelaMetais({ titulo, valores, unidade }: { titulo: string; valores?: Record<string, number | null> | null; unidade: string }) {
  const numero = useNumeroDoInventario(6, 6);
  return <section className="mt-metais-result-table" aria-label={titulo}><h4>{titulo}</h4><dl>{metais.map(metal => <div key={metal}><dt>{nomesMetal[metal]}</dt><dd>{numero(valores?.[metal])} {unidade}</dd></div>)}</dl></section>;
}

function DetalhesErosao({ detalhes, alertas }: { detalhes?: FosforoAguaResultado["detalhes"]; alertas?: string[] }) {
  const numero = useNumeroDoInventario(6, 6);
  return <>{!!detalhes?.length && <details className="mt-result-details"><summary>Detalhes diagnósticos da erosão</summary><dl>{detalhes.map((detalhe, index) => <div key={`${detalhe.item}-${index}`}><dt>{detalhe.item}</dt><dd>{numero(detalhe.resultadoKgPHaAno)} kg P/ha/ano<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([campo, valor]) => <li key={campo}>{campo}: {numero(valor)}</li>)}</ul></details></dd></div>)}</dl></details>}{(alertas ?? []).map((alerta, index) => <p key={index}>{alerta}</p>)}</>;
}

function DetalhesMetais({ detalhes, alertas }: { detalhes?: MetaisPesadosResultado["detalhes"]; alertas?: string[] }) {
  const numero = useNumeroDoInventario(6, 6);
  return <>{!!detalhes?.length && <details className="mt-result-details"><summary>Detalhes diagnósticos dos metais</summary><dl>{detalhes.map((detalhe, index) => <div key={`${detalhe.nome}-${index}`}><dt>{detalhe.nome}</dt><dd><TabelaMetais titulo="Valores por área" valores={detalhe.resultadoKgHaAno as unknown as Record<string, number | null>} unidade="kg/ha/ano" /><details><summary>Parâmetros considerados</summary><ul>{Object.entries(detalhe.parametros ?? {}).map(([campo, valor]) => <li key={campo}>{campo}: {typeof valor === "number" ? numero(valor) : String(valor)}</li>)}</ul></details></dd></div>)}</dl></details>}{(alertas ?? []).map((alerta, index) => <p key={index}>{alerta}</p>)}</>;
}
