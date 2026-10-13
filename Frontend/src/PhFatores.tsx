import { useId, useRef } from "react";
import type { ContextoInventario, Solo } from "./trabalhoApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";
import { formatarDecimal } from "./formatacaoTrabalho";

export function modoPh(solo?: Solo | null, iniciado = false) {
  const selecionado = solo?.ph !== undefined || iniciado && solo?.fonte === undefined;
  return solo?.personalizacao ?? { ativo: selecionado, campos: selecionado ? ["ph"] : [], camposConvertidos: ["ph"] };
}
export function resolverPh(contexto: ContextoInventario, etapa?: Solo | null, talhao?: Solo | null) {
  for (const [solo, origem, iniciado] of [[etapa, "Ajuste da etapa", !!etapa], [talhao, "Ajuste do Talhão", false], [contexto.solo, "Ajuste da Revisão", false]] as const) {
    const modo = modoPh(solo, iniciado);
    if (modo.ativo && modo.campos.includes("ph")) return { valor: solo?.ph ?? "", origem, fonte: solo?.fonte ?? "" };
  }
  return { valor: contexto.fatoresRegionais.soilPh ?? "", origem: "Referência regional", fonte: contexto.origemFatores };
}
export function PhResumo({ contexto, soloEtapa, soloTalhao }: { contexto: ContextoInventario; soloEtapa?: Solo | null; soloTalhao?: Solo | null }) {
  const ph = resolverPh(contexto, soloEtapa, soloTalhao);
  const erro = erroDecimal(ph.valor, { escala: ph.origem === "Referência regional" ? 18 : 6, maximo: 14, pendente: true });
  return <span data-requisito-campo="ph" tabIndex={-1}>pH {erro ? ph.valor || "pendente" : formatarDecimal(ph.valor)} · {ph.origem}{erro && " · Confira o pH"}</span>;
}
export function PhPersonalizado({ solo, alterar, referencia, referencias, nome, escopo, iniciado = false, somenteLeitura = false }: {
  solo?: Solo | null; alterar: (solo: Solo) => void; referencia: ReturnType<typeof resolverPh>; referencias?: (ReturnType<typeof resolverPh> & { nome: string })[]; nome: string; escopo: string; iniciado?: boolean; somenteLeitura?: boolean;
}) {
  const id = useId(), selecao = useRef<HTMLInputElement>(null);
  const modo = modoPh(solo, iniciado), selecionado = modo.campos.includes("ph");
  const herdadas = referencias?.length ? referencias : [{ ...referencia, nome: "" }];
  const indisponivel = (ph: ReturnType<typeof resolverPh>) => !!erroDecimal(ph.valor, { escala: ph.origem === "Referência regional" ? 18 : 6, maximo: 14, pendente: true });
  const semReferencia = herdadas.some(indisponivel);
  function mudar(patch: Partial<ReturnType<typeof modoPh>>) { alterar({ ...solo, personalizacao: { ...modo, camposConvertidos: modo.camposConvertidos ?? ["ph"], ...patch } }); }
  function selecionar(valor: boolean) { mudar({ campos: valor ? [...new Set([...modo.campos, "ph"])] : modo.campos.filter(c => c !== "ph") }); }
  return <section className="mt-area-distribution mt-factor-block" role="region" aria-label={`Fatores ${escopo}`}>
    <div className="mt-factor-heading"><strong>{nome}</strong><AjudaContextual sobre={nome}>
      <span>A precedência do pH é: Etapa, Talhão aplicável, Revisão e referência regional. Desativar preserva a seleção e o número guardado. Apagar o número mantém a pendência até informar outro valor ou voltar ao automático.</span>
      <span>Origem herdada: {referencia.origem}. {referencia.fonte && `Referência preservada: ${referencia.fonte}.`}</span>
      <span>Use vírgula ou ponto, sem separador de milhares. Ajustes de pH aceitam até seis casas decimais, entre zero e 14.</span>
    </AjudaContextual></div>
    {somenteLeitura ? <p>{modo.ativo && selecionado ? `pH personalizado: ${solo?.ph || "pendente"}.` : "Consulta dos fatores preservados."}</p> : <label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>}
    {!somenteLeitura && modo.ativo && <label className="mt-check"><input ref={selecao} type="checkbox" checked={selecionado} onChange={e => selecionar(e.target.checked)} />Personalizar pH</label>}
    {!somenteLeitura && (modo.ativo && selecionado || semReferencia) && <>
      {semReferencia && !(modo.ativo && selecionado) && <p role="status">Não há referência válida de pH. Informe o dado necessário para as aplicações minerais.</p>}
      <CampoDecimal nome={nome} campo="ph" valor={solo?.ph ?? ""} unidade="pH (adimensional)" maximo={14} pendente recolherInstrucao mensagemAusente="Informe o pH ou use Voltar ao automático." alterar={ph => alterar({ ...solo, ph, personalizacao: { ...modo, ativo: true, campos: [...new Set([...modo.campos, "ph"])], camposConvertidos: modo.camposConvertidos ?? ["ph"] } })} />
      <button type="button" onClick={() => { selecionar(false); selecao.current?.focus(); }}>Voltar ao automático</button>
    </>}
    {!(modo.ativo && selecionado) && herdadas.map(ph => <p key={ph.nome}>pH herdado{ph.nome && ` em ${ph.nome}`}: {indisponivel(ph) ? "não disponível" : formatarDecimal(ph.valor)} · {ph.origem}</p>)}
    {solo && <details><summary>Ajustes guardados e origem</summary><p>pH guardado: {solo.ph || "não informado"}. {modo.ativo && selecionado ? "Ajuste em uso." : "Ajuste sem prioridade local."}</p>{solo.fonte && <p>Registro histórico: {solo.fonte}</p>}</details>}
    <span id={id} className="mt-factor-unit">Unidade do pH: adimensional.</span>
  </section>;
}
