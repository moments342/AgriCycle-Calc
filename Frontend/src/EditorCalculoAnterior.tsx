import { useEffect, useRef, useState } from "react";
import { calculosAnterioresApi, type CalculoAnterior, type DadosHistoricos, type NovaExecucaoAnterior } from "./calculosAnterioresApi";
import { rotuloHistorico, valorHistorico } from "./DadosCalculoAnterior";

const massas = ["calcarioNaoDolomiticoKg", "calcarioDolomiticoKg", "ureiaKg", "uanKg", "uasKg"];
type Campo = { nome: string; opcoes?: string[]; texto?: boolean; obrigatorio?: boolean };
const grupos: Record<string, Campo[]> = {
  fertilizantesMinerais: [{ nome: "fertilizante", texto: true, obrigatorio: true }, { nome: "grupoCalculo", obrigatorio: true, opcoes: ["UREA", "AMMONIUM_NITRATE_AN", "AMMONIUM_PHOSPHATE_AP", "AMMONIUM_SULPHATE_AS", "CALCIUM_AMMONIUM_NITRATE_CAN", "NPK_FERTILIZER", "NP_FERTILIZER", "NK_FERTILIZER", "N_SOLUTIONS", "ANHYDROUS_AMMONIA", "OTHER_STRAIGHT_COMPOUNDS"] }, { nome: "quantidade", obrigatorio: true }, { nome: "unidade", opcoes: ["KG_HA", "L_HA"], obrigatorio: true }, { nome: "densidadeKgM3" }, { nome: "percentualN" }, { nome: "percentualP2o5" }, { nome: "percentualK2o" }],
  manures: [{ nome: "grupoAnimal", opcoes: ["CATTLE", "PIGS", "POULTRY"], obrigatorio: true }, { nome: "tipo", opcoes: ["LIQUID_MANURE", "LOW_EXCREMENT_LIQUID_MANURE", "STAPLE_MANURE", "SOLID_MANURE_FORM_LOOSE_HOUSING", "SOLID_MANURE", "BROILER_MANURE", "LAYING_HEN_MANURE", "LAYING_HEN_LITTER", "DRIED_POULTRY_LITTER", "CATTLE_SLURRY"], obrigatorio: true }, { nome: "quantidade", obrigatorio: true }, { nome: "unidade", opcoes: ["KG_HA", "TON_HA", "L_HA", "M3_HA"], obrigatorio: true }, { nome: "densidadeKgM3" }, { nome: "fatorSazonalPercentual" }],
  vinhacas: [{ nome: "volume", obrigatorio: true }, { nome: "unidade", opcoes: ["M3_HA", "L_HA", "MM_LAMINA"], obrigatorio: true }, { nome: "nitrogenioTotalKgNM3" }],
};
type Rascunho = Record<string, string>;
type Aplicacao = Record<string, string>;
const strings = (d: DadosHistoricos): Rascunho => Object.fromEntries(Object.entries(d).map(([k, v]) => [k, v == null ? "" : String(v)]));
function objeto(v: unknown): DadosHistoricos { return v && typeof v === "object" && !Array.isArray(v) ? v as DadosHistoricos : {}; }

export function EditorCalculoAnterior({ token, dados, onSalvo, onCancelar, onPendente, onEmExecucao }: {
  token: string; dados: CalculoAnterior; onSalvo: (d: CalculoAnterior) => void; onCancelar: () => void; onPendente: (v: boolean) => void; onEmExecucao: (v: boolean) => void;
}) {
  const ultimaNova = [...dados.historico].reverse().find(h => h.numero != null && h.tipoCalculo === dados.registro.tipoCalculo);
  const entrada = ultimaNova?.entrada || dados.entradaSalva || {};
  const co2 = dados.registro.tipoCalculo === "CO2_FOSSIL";
  // Contexto nunca é preenchido a partir do cadastro atual ou dos valores de outro registro.
  const [contexto, setContexto] = useState<Rascunho>({ areaHa: "", producaoTon: "", cultura: "", dataInicial: "", dataFinal: "", fonte: "" });
  const [motivo, setMotivo] = useState("");
  const [conferidas, setConferidas] = useState(false);
  const [massa, setMassa] = useState(() => strings(entrada));
  const [ambiente, setAmbiente] = useState(() => strings(objeto(entrada.contexto)));
  const [aplicacoes, setAplicacoes] = useState<Record<string, Aplicacao[]>>(() => Object.fromEntries(Object.keys(grupos).map(g => [g, Array.isArray(entrada[g]) ? (entrada[g] as unknown[]).map(v => strings(objeto(v))) : []])));
  const [erro, setErro] = useState(""); const [salvando, setSalvando] = useState(false);
  const tentativa = useRef<{ payload: string; chave: string }>();
  const montado = useRef(true);
  const titulo = useRef<HTMLHeadingElement>(null);
  useEffect(() => { montado.current = true; titulo.current?.focus(); return () => { montado.current = false; }; }, []);
  const alterar = (fn: () => void) => { fn(); onPendente(true); };
  function linha(grupo: string, index: number, campo: string, value: string) {
    alterar(() => setAplicacoes(atual => ({ ...atual, [grupo]: atual[grupo].map((v, i) => i === index ? { ...v, [campo]: value } : v) })));
  }
  async function salvar(event: React.FormEvent) {
    event.preventDefault(); if (salvando) return;
    const dadosEntrada: DadosHistoricos = co2 ? Object.fromEntries(massas.map(k => [k, massa[k] === "" || massa[k] == null ? null : massa[k]])) : {
      contexto: { condicaoClimatica: ambiente.condicaoClimatica || null, phSolo: ambiente.phSolo || null },
      ...Object.fromEntries(Object.entries(grupos).map(([g, campos]) => [g, aplicacoes[g].map(l => Object.fromEntries(campos.map(c => [c.nome, l[c.nome] == null || l[c.nome] === "" ? null : l[c.nome]])))])),
    };
    const comando = { versaoEsperada: dados.versao, motivo, entrada: dadosEntrada, tipoEsperado: dados.registro.tipoCalculo, aplicacoesConferidas: conferidas,
      contexto: { areaHa: contexto.areaHa, producaoTon: contexto.producaoTon, cultura: contexto.cultura, dataInicial: contexto.dataInicial, dataFinal: contexto.dataFinal, fonte: contexto.fonte } };
    const payload = JSON.stringify(comando);
    if (tentativa.current?.payload !== payload) tentativa.current = { payload, chave: crypto.randomUUID() };
    setSalvando(true); onEmExecucao(true); setErro("");
    try { const salvo = await calculosAnterioresApi.executar(token, dados.registro.id, { ...comando, chaveIdempotente: tentativa.current.chave } satisfies NovaExecucaoAnterior); if (montado.current) { onPendente(false); onSalvo(salvo); } }
    catch (e) { setErro(e instanceof Error ? e.message : "Não recebemos a confirmação do salvamento. Mantenha esta tela aberta e tente salvar novamente."); }
    finally { if (montado.current) setSalvando(false); onEmExecucao(false); }
  }
  return <form className="ca-editor" onSubmit={salvar}>
    <h2 ref={titulo} tabIndex={-1}>Preparar nova execução</h2>
    <p>As entradas abaixo pertencem a este registro. Confirme o contexto desta execução; o resultado salvo será mantido.</p>
    {erro && <p className="mt-error" role="alert">{erro}</p>}
    <fieldset disabled={salvando}><legend>Contexto confirmado</legend><div className="ca-fields">
      {Object.entries({ areaHa: "Área confirmada (ha)", producaoTon: "Produção confirmada (t)", cultura: "Cultura confirmada", dataInicial: "Início do período", dataFinal: "Fim do período", fonte: "Fonte dos dados confirmados" }).map(([k, nome]) => <label key={k}>{nome}<input required maxLength={k === "fonte" ? 2000 : 200} type={k.startsWith("data") ? "date" : k === "areaHa" || k === "producaoTon" ? "number" : "text"} step="any" min={k === "areaHa" || k === "producaoTon" ? "0" : undefined} value={contexto[k]} onChange={e => alterar(() => setContexto(v => ({ ...v, [k]: e.target.value })))} /></label>)}
    </div></fieldset>
    <fieldset disabled={salvando}><legend>Entradas desta execução</legend>
      {co2 ? <><p>Informe as massas totais aplicadas no período, em kg. Calcário não dolomítico exclui a parcela dolomítica. Zero significa ausência confirmada.</p><div className="ca-fields">{massas.map(k => <label key={k}>{rotuloHistorico(k)}<input type="number" required step="any" min="0" value={massa[k] ?? ""} onChange={e => alterar(() => setMassa(v => ({ ...v, [k]: e.target.value })))} /></label>)}</div></> : <>
        <div className="ca-fields"><label>Condição climática<select value={ambiente.condicaoClimatica || ""} onChange={e => alterar(() => setAmbiente(v => ({ ...v, condicaoClimatica: e.target.value })))}><option value="">Não informada</option><option value="COOL">Frio</option><option value="TEMPERATE">Temperado</option><option value="WARM">Quente</option></select></label>
          <label>pH do solo<input type="number" min="0" max="14" step="any" value={ambiente.phSolo || ""} onChange={e => alterar(() => setAmbiente(v => ({ ...v, phSolo: e.target.value })))} /></label></div>
        <p>Clima e pH são exigidos quando necessários às aplicações minerais. Composições catalogadas usam o catálogo vigente; produtos não catalogados exigem N, P₂O₅ e K₂O. Densidade é exigida nas unidades volumétricas aplicáveis. Campos opcionais vazios continuam ausentes.</p>
        <p>Na vinhaça, nitrogênio não informado usa o valor metodológico de 0,38 kg N/m³. Informe zero somente quando o teor zero tiver sido confirmado.</p>
        {Object.entries(grupos).map(([g, campos]) => <section key={g}><h3>{rotuloHistorico(g)}</h3>
          {aplicacoes[g].map((l, i) => <fieldset key={i}><legend>{rotuloHistorico(g)} {i + 1}</legend><div className="ca-fields">{campos.map(c => <label key={c.nome}>{rotuloHistorico(c.nome)}{c.opcoes ? <select required={c.obrigatorio} value={l[c.nome] || ""} onChange={e => linha(g, i, c.nome, e.target.value)}><option value="">Selecione</option>{c.opcoes.map(o => <option key={o} value={o}>{valorHistorico(o)}</option>)}</select> : <input required={c.obrigatorio} type={c.texto ? "text" : "number"} step="any" min="0" value={l[c.nome] ?? ""} onChange={e => linha(g, i, c.nome, e.target.value)} />}</label>)}</div><button type="button" className="mt-text" onClick={() => alterar(() => setAplicacoes(v => ({ ...v, [g]: v[g].filter((_, j) => j !== i) })))}>Remover aplicação {i + 1}</button></fieldset>)}
          {!aplicacoes[g].length && <p>Nenhuma aplicação. Adicione se houve uso.</p>}
          <button type="button" onClick={() => alterar(() => setAplicacoes(v => ({ ...v, [g]: [...v[g], {}] })))}>Adicionar {rotuloHistorico(g).toLowerCase()}</button>
        </section>)}
      </>}
      {!co2 && <label className="ca-check"><input type="checkbox" required checked={conferidas} onChange={e => alterar(() => setConferidas(e.target.checked))} />Conferi todas as aplicações; listas vazias significam ausência de uso confirmada.</label>}
    </fieldset>
    <label>Motivo da nova execução<input required maxLength={2000} value={motivo} disabled={salvando} onChange={e => alterar(() => setMotivo(e.target.value))} /></label>
    <div className="mt-actions"><button className="mt-primary" disabled={salvando}>{salvando ? "Salvando…" : "Salvar nova execução"}</button><button type="button" className="mt-text" disabled={salvando} onClick={onCancelar}>Cancelar edição</button></div>
  </form>;
}
