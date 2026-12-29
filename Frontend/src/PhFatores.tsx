import { textoReferencia } from "./textoReferencia";
import { useRef } from "react";
import type { ContextoInventario, Solo } from "./trabalhoApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";

export function modoPh(solo?: Solo | null, iniciado = false) {
  const selecionado = solo?.ph !== undefined || iniciado && solo?.fonte === undefined && solo?.phNecessario === undefined;
  return solo?.personalizacao ?? { ativo: selecionado, campos: selecionado ? ["ph"] : [], camposConvertidos: ["ph"] };
}
export function resolverPh(contexto: Pick<ContextoInventario, "solo" | "fatoresRegionais" | "origemFatores">, talhao?: Solo | null) {
  for (const [solo, origem] of [[talhao, "Ajuste do Talhão"], [contexto.solo, "Ajuste da Revisão"]] as const) {
    const modo = modoPh(solo);
    if (modo.ativo && modo.campos.includes("ph")) return { valor: solo?.ph ?? "", origem, fonte: solo?.fonte ?? "" };
  }
  const regional = { valor: contexto.fatoresRegionais.soilPh ?? "", origem: "Referência regional", fonte: contexto.origemFatores };
  if (!erroDecimal(regional.valor, { escala: 18, maximo: 14, pendente: true })) return regional;
  for (const [solo, origem] of [[talhao, "Dado necessário do Talhão"], [contexto.solo, "Dado necessário da Revisão"]] as const)
    if (solo?.phNecessario !== undefined) return { valor: solo.phNecessario, origem, fonte: "" };
  return regional;
}
export function PhResumo({ contexto, soloTalhao }: { contexto: ContextoInventario; soloTalhao?: Solo | null }) {
  const ph = resolverPh(contexto, soloTalhao);
  const erro = erroDecimal(ph.valor, { escala: ph.origem === "Referência regional" ? 18 : 6, maximo: 14, pendente: true });
  return <span data-requisito-campo="ph" tabIndex={-1}>pH {erro ? ph.valor || "pendente" : formatarDecimal(ph.valor)} · {ph.origem}{erro && " · Confira o pH"}</span>;
}
export function PhPersonalizado({ solo, alterar, referencia, referencias, nome, escopo, iniciado = false, somenteLeitura = false, personalizacaoAberta }: {
  solo?: Solo | null; alterar: (solo: Solo) => void; referencia: ReturnType<typeof resolverPh>; referencias?: (ReturnType<typeof resolverPh> & { nome: string })[]; nome: string; escopo: string; iniciado?: boolean; somenteLeitura?: boolean; personalizacaoAberta?: boolean;
}) {
  const selecao = useRef<HTMLInputElement>(null);
  const modo = modoPh(solo, iniciado), selecionado = modo.campos.includes("ph");
  const herdadas = referencias?.length ? referencias : [{ ...referencia, nome: "" }];
  const indisponivel = (ph: ReturnType<typeof resolverPh>) => !!erroDecimal(ph.valor, { escala: ph.origem === "Referência regional" ? 18 : 6, maximo: 14, pendente: true });
  const semReferencia = herdadas.some(ph => ph.origem === "Referência regional" && indisponivel(ph)
    || ph.origem.startsWith("Dado necessário") && (solo?.phNecessario !== undefined || indisponivel(ph)));
  const ajuste = modo.ativo && selecionado;
  const necessario = semReferencia && !ajuste;
  function mudar(patch: Partial<ReturnType<typeof modoPh>>) { alterar({ ...solo, personalizacao: { ...modo, camposConvertidos: modo.camposConvertidos ?? ["ph"], ...patch } }); }
  function selecionar(valor: boolean) { mudar({ ...(personalizacaoAberta !== undefined && valor ? { ativo: true } : {}), campos: valor ? [...new Set([...modo.campos, "ph"])] : modo.campos.filter(c => c !== "ph") }); }
  if (personalizacaoAberta === false && !necessario) return null;
  return <section className="mt-area-distribution mt-factor-block" role="region" aria-label={`Fatores ${escopo}`}>
    <div className="mt-factor-heading"><strong>{nome}</strong><AjudaContextual sobre={nome}><span>O pH indica a acidez ou alcalinidade do solo: abaixo de 7 é ácido, 7 é neutro e acima de 7 é alcalino. Informe de 0 a 14 conforme a análise do solo; esse dado influencia a estimativa de perda de nitrogênio como amônia. O valor mais específico tem prioridade: Talhão, Revisão e referência regional. Os insumos agrícolas usam esse valor automaticamente. Desligar a personalização guarda seu ajuste.</span><span>{ajuste ? `Ajuste ativo ${escopo}.` : necessario ? `Dado necessário ${escopo}.` : `Origem: ${referencia.origem}.`}{!ajuste && !necessario && referencia.fonte && ` Referência: ${textoReferencia(referencia.fonte)}.`}</span></AjudaContextual></div>
    {!somenteLeitura && personalizacaoAberta === undefined && <label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>}
    {!somenteLeitura && (personalizacaoAberta ?? modo.ativo) && <label className="mt-check"><input ref={selecao} type="checkbox" checked={personalizacaoAberta === undefined ? selecionado : ajuste} onChange={e => selecionar(e.target.checked)} />Personalizar pH</label>}
    {(ajuste || necessario) && <>
      {necessario && !solo?.phNecessario && <p role="status">Não há referência válida de pH. Informe o dado necessário para as aplicações minerais.</p>}
      <CampoDecimal nome={nome} campo="ph" valor={necessario ? solo?.phNecessario ?? "" : solo?.ph ?? ""} unidade="pH (adimensional)" maximo={14} pendente recolherInstrucao somenteLeitura={somenteLeitura} mensagemAusente={necessario ? "Informe o pH necessário; não há referência regional válida." : "Informe o pH ou use Voltar ao valor default."} alterar={ph => alterar({ ...solo, ...(necessario ? { phNecessario: ph } : { ph }), personalizacao: { ...modo, camposConvertidos: modo.camposConvertidos ?? ["ph"] } })} />
      {ajuste && !somenteLeitura && <button type="button" onClick={() => { selecionar(false); selecao.current?.focus(); }}>Voltar ao valor default</button>}
    </>}
    {!ajuste && !necessario && herdadas.map(ph => <p key={ph.nome}>pH herdado{ph.nome && ` em ${ph.nome}`}: {indisponivel(ph) ? "não disponível" : formatarDecimal(ph.valor)} · {ph.origem}</p>)}
    {(solo?.fonte || (!ajuste && solo?.ph)) && <details><summary>Ajustes guardados e origem</summary>{!ajuste && solo.ph && <p>pH guardado e fora do cálculo: {formatarDecimal(solo.ph)}.</p>}{solo.fonte && <p>Registro histórico: {textoReferencia(solo.fonte)}</p>}</details>}
  </section>;
}
