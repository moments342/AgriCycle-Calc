import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { createContext, useContext, useEffect, useId, useRef, useState, type ReactNode } from "react";
import type { DestinoRequisito, Medida } from "./ciclosApi";
import { erroDecimal } from "./CampoDecimal";
import { ContextoLeituraAgricola } from "./ControlesAgricolas";

export type OrientacaoParametro = { rotulo: string; motivo: string; destino: DestinoRequisito };
export const ContextoEditorParametros = createContext<{
  destino?: DestinoRequisito | null; somenteLeitura?: boolean; orientacao?: OrientacaoParametro;
  onDestino?: (destino: DestinoRequisito) => void;
}>({});
export type Parametro = { id: string; rotulo: string; valor: string; fonte: string; erro?: string; bloco?: string; editor: ReactNode };

export function erroMedidaParametro(medida?: Medida | null, fonte = "", fonteObrigatoria = true, maximo?: number) {
  if (!medida && !fonte.trim()) return "";
  return erroDecimal(medida?.valor ?? "", { escala: medida?.escala ?? 6, pendente: true, maximo })
    || (fonteObrigatoria && !fonte.trim() ? "Informe a fonte deste parâmetro." : "");
}
export function valorParametro(medida: Medida | null | undefined, unidade: string) {
  if (!medida?.valor) return "Não informado";
  const rotulo = medida.unidade === "fracao" ? "fração" : medida.unidade === "razao" ? "razão" : medida.unidade;
  return `${formatarDecimal(medida.valor)} ${rotulo || unidade}`.trim();
}
export function correspondeParametro(campo: string, id: string) {
  campo = campo.replace(/^metais\./, "").replace(/^contextoCarbono\./, "");
  if (campo === "fonteFracaoCarbono") campo = "fracaoCarbonoMateriaSeca";
  if (["baseAnualConfirmada", "fontePeriodo"].includes(campo)) campo = "anoReferencia";
  if (campo.startsWith("lucBrluc.")) campo = "lucBrluc.taxa";
  return campo === id || campo.endsWith(`.${id}`) || campo.endsWith(`.${id}.valor`) || campo.endsWith(`.${id}.unidade`)
    || campo === `${id}.valor` || campo === `${id}.unidade`;
}

/** Seleção é estado de apresentação: nunca escreve no documento agrícola. */
export function EditorParametros({ parametros, nome = "Parâmetros deste grupo", ajuda = "Escolha um parâmetro para conferir valor e unidade. Esta organização não confirma suficiência para os cálculos.", recolherOrientacao = false }: {
  parametros: Parametro[]; nome?: string; ajuda?: string; recolherOrientacao?: boolean;
}) {
  const { destino, somenteLeitura, orientacao, onDestino } = useContext(ContextoEditorParametros);
  const pedido = parametros.find(p => correspondeParametro(destino?.campo ?? "", p.id));
  const [selecionado, setSelecionado] = useState(parametros[0]?.id);
  const ativo = pedido ?? parametros.find(p => p.id === selecionado) ?? parametros[0];
  const [focar, setFocar] = useState(false);
  const [compacto, setCompacto] = useState(() => typeof window !== "undefined" && window.matchMedia("(max-width: 600px)").matches);
  const [listaAberta, setListaAberta] = useState(false);
  const area = useRef<HTMLDivElement>(null), id = useId();
  useEffect(() => {
    const media = window.matchMedia("(max-width: 600px)");
    const mudar = () => setCompacto(media.matches);
    media.addEventListener("change", mudar);
    return () => media.removeEventListener("change", mudar);
  }, []);
  useEffect(() => { if (pedido) setSelecionado(pedido.id); }, [pedido?.id]);
  useEffect(() => {
    if (!focar) return;
    const alvo = (!somenteLeitura && (area.current?.querySelector<HTMLElement>('[aria-invalid="true"]') ?? area.current?.querySelector<HTMLElement>("input:not(:disabled), select:not(:disabled)"))) || area.current?.querySelector<HTMLElement>("h4");
    alvo?.focus(); alvo?.scrollIntoView({ block: "center" }); setFocar(false);
  }, [ativo?.id, focar, somenteLeitura]);
  if (!ativo) return null;
  const blocos = [...new Set(parametros.map(p => p.bloco).filter(Boolean))];
  const incompleto = parametros.find(p => p.erro);
  const sugerido = incompleto ?? parametros.find(p => correspondeParametro(orientacao?.destino.campo ?? "", p.id));
  function abrir(chave: string) { setSelecionado(chave); setFocar(true); setListaAberta(false); }
  return <section className="mt-parameter-workspace" aria-label={nome}>
    {(!recolherOrientacao || incompleto || orientacao) && <div className="mt-parameter-next">
      <h4>{somenteLeitura ? "Conferência dos parâmetros" : "Próxima ação sugerida"}</h4>
      <p>{incompleto ? `${incompleto.rotulo}: ${incompleto.erro}` : orientacao ? `${orientacao.rotulo}: ${orientacao.motivo}` : ajuda}</p>
      {(sugerido || orientacao) && <button type="button" onClick={() => incompleto ? abrir(incompleto.id) : orientacao && onDestino ? onDestino(orientacao.destino) : sugerido && abrir(sugerido.id)}>{somenteLeitura ? "Consultar" : "Conferir"} {sugerido?.rotulo ?? orientacao?.rotulo}</button>}
      {!somenteLeitura && (sugerido || orientacao) && <small>Você pode escolher outro parâmetro ou deixar este grupo para depois.</small>}
    </div>}
    {blocos.length > 1 && <nav className="mt-parameter-blocks" aria-label="Blocos de erosão">{blocos.map(bloco => <button type="button" key={bloco} aria-current={ativo.bloco === bloco ? "true" : undefined}
      onClick={() => abrir(parametros.find(p => p.bloco === bloco)!.id)}>{bloco}</button>)}</nav>}
    <div className="mt-parameter-layout">
      <details className="mt-parameter-picker" open={!compacto || listaAberta} onToggle={e => { if (compacto) setListaAberta(e.currentTarget.open); }}>
      <summary>Escolher parâmetro <span>{ativo.rotulo} · {ativo.valor}</span></summary>
      <nav className="mt-parameter-list" aria-label={nome}>{parametros.filter(p => !ativo.bloco || p.bloco === ativo.bloco).map(p => <button type="button" key={p.id} data-parametro={p.id}
        aria-current={p.id === ativo.id ? "true" : undefined} aria-controls={`${id}-editor`} onClick={() => abrir(p.id)}>
        <strong>{p.rotulo}</strong><span>{p.valor}</span><small>{textoReferencia(p.fonte)}</small>{p.erro && <small className="mt-field-error">Conferir dado</small>}
      </button>)}</nav>
      </details>
      <div className="mt-parameter-editor" ref={area} id={`${id}-editor`}>
        <h4 tabIndex={-1}>{ativo.rotulo}</h4>
        <ContextoLeituraAgricola.Provider value={!!somenteLeitura}><fieldset><legend className="mt-sr-only">{somenteLeitura ? "Consulta" : "Edição"} de {ativo.rotulo}</legend>{ativo.editor}</fieldset></ContextoLeituraAgricola.Provider>
      </div>
    </div>
  </section>;
}
