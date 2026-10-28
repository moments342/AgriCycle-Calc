import { useEffect, useRef, useState } from "react";
import { calculosAnterioresApi, type CalculoAnterior, type DadosHistoricos, type NovaExecucaoAnterior } from "./calculosAnterioresApi";
import { rotuloHistorico, valorHistorico } from "./DadosCalculoAnterior";
import { AjudaContextual } from "./AjudaContextual";

const massas = ["calcarioNaoDolomiticoKg", "calcarioDolomiticoKg", "ureiaKg", "uanKg", "uasKg"];
type Campo = { nome: string; opcoes?: string[]; texto?: boolean; obrigatorio?: boolean };
const grupos: Record<string, Campo[]> = {
  fertilizantesMinerais: [{ nome: "fertilizante", texto: true, obrigatorio: true }, { nome: "grupoCalculo", obrigatorio: true, opcoes: ["UREA", "AMMONIUM_NITRATE_AN", "AMMONIUM_PHOSPHATE_AP", "AMMONIUM_SULPHATE_AS", "CALCIUM_AMMONIUM_NITRATE_CAN", "NPK_FERTILIZER", "NP_FERTILIZER", "NK_FERTILIZER", "N_SOLUTIONS", "ANHYDROUS_AMMONIA", "OTHER_STRAIGHT_COMPOUNDS"] }, { nome: "quantidade", obrigatorio: true }, { nome: "unidade", opcoes: ["KG_HA", "L_HA"], obrigatorio: true }, { nome: "densidadeKgM3" }, { nome: "percentualN" }, { nome: "percentualP2o5" }, { nome: "percentualK2o" }],
  manures: [{ nome: "grupoAnimal", opcoes: ["CATTLE", "PIGS", "POULTRY"], obrigatorio: true }, { nome: "tipo", opcoes: ["LIQUID_MANURE", "LOW_EXCREMENT_LIQUID_MANURE", "STAPLE_MANURE", "SOLID_MANURE_FORM_LOOSE_HOUSING", "SOLID_MANURE", "BROILER_MANURE", "LAYING_HEN_MANURE", "LAYING_HEN_LITTER", "DRIED_POULTRY_LITTER", "CATTLE_SLURRY"], obrigatorio: true }, { nome: "quantidade", obrigatorio: true }, { nome: "unidade", opcoes: ["KG_HA", "TON_HA", "L_HA", "M3_HA"], obrigatorio: true }, { nome: "densidadeKgM3" }, { nome: "fatorSazonalPercentual" }],
  vinhacas: [{ nome: "volume", obrigatorio: true }, { nome: "unidade", opcoes: ["M3_HA", "L_HA", "MM_LAMINA"], obrigatorio: true }, { nome: "nitrogenioTotalKgNM3" }],
};
type Rascunho = Record<string, string>;
type Aplicacao = { valores: Rascunho; personalizacao?: { ativo: boolean; selecionado: boolean } };
const strings = (d: DadosHistoricos): Rascunho => Object.fromEntries(Object.entries(d).map(([k, v]) => [k, v == null ? "" : String(v)]));
function objeto(v: unknown): DadosHistoricos { return v && typeof v === "object" && !Array.isArray(v) ? v as DadosHistoricos : {}; }
function retomarAplicacao(v: unknown, grupo: string): Aplicacao {
  const { personalizacao, ...valores } = objeto(v), controle = objeto(personalizacao);
  const legado = valores.nitrogenioTotalKgNM3 != null;
  return { valores: strings(valores), personalizacao: grupo === "vinhacas" ? {
    ativo: typeof controle.ativo === "boolean" ? controle.ativo : legado,
    selecionado: Array.isArray(controle.campos) ? controle.campos.includes("nitrogenioTotalKgNM3") : legado,
  } : undefined };
}

export function EditorCalculoAnterior({ token, dados, onSalvo, onCancelar, onPendente, onEmExecucao }: {
  token: string; dados: CalculoAnterior; onSalvo: (d: CalculoAnterior) => void; onCancelar: () => void; onPendente: (v: boolean) => void; onEmExecucao: (v: boolean) => void;
}) {
  const ultimaNova = [...dados.historico].reverse().find(h => h.numero != null && h.tipoCalculo === dados.registro.tipoCalculo);
  const entrada = ultimaNova?.entrada || dados.entradaSalva || {};
  const co2 = dados.registro.tipoCalculo === "CO2_FOSSIL";
  // Contexto nunca é preenchido a partir do cadastro atual ou dos valores de outro registro.
  const [contexto, setContexto] = useState<Rascunho>({ areaHa: "", producaoTon: "", cultura: "", dataInicial: "", dataFinal: "" });
  const [motivo, setMotivo] = useState("");
  const [conferidas, setConferidas] = useState(false);
  const [massa, setMassa] = useState(() => strings(entrada));
  const [ambiente, setAmbiente] = useState(() => strings(objeto(entrada.contexto)));
  const [aplicacoes, setAplicacoes] = useState<Record<string, Aplicacao[]>>(() => Object.fromEntries(Object.keys(grupos).map(g => [g, Array.isArray(entrada[g]) ? (entrada[g] as unknown[]).map(v => retomarAplicacao(v, g)) : []])));
  const [erro, setErro] = useState(""); const [salvando, setSalvando] = useState(false);
  const tentativa = useRef<{ payload: string; chave: string }>();
  const montado = useRef(true);
  const titulo = useRef<HTMLHeadingElement>(null);
  useEffect(() => { montado.current = true; titulo.current?.focus(); return () => { montado.current = false; }; }, []);
  const alterar = (fn: () => void) => { fn(); onPendente(true); };
  function linha(grupo: string, index: number, campo: string, value: string) {
    alterar(() => setAplicacoes(atual => ({ ...atual, [grupo]: atual[grupo].map((v, i) => i === index ? { ...v, valores: { ...v.valores, [campo]: value } } : v) })));
  }
  function personalizar(index: number, escolha: Partial<NonNullable<Aplicacao["personalizacao"]>>) {
    alterar(() => setAplicacoes(atual => ({ ...atual, vinhacas: atual.vinhacas.map((v, i) => i === index ? { ...v, personalizacao: { ativo: false, selecionado: false, ...v.personalizacao, ...escolha } } : v) })));
  }
  async function salvar(event: React.FormEvent) {
    event.preventDefault(); if (salvando) return;
    const dadosEntrada: DadosHistoricos = co2 ? Object.fromEntries(massas.map(k => [k, massa[k] === "" || massa[k] == null ? null : massa[k]])) : {
      versaoPersonalizacao: 1, contexto: { condicaoClimatica: ambiente.condicaoClimatica || null, phSolo: ambiente.phSolo || null },
      ...Object.fromEntries(Object.entries(grupos).map(([g, campos]) => [g, aplicacoes[g].map(l => ({
        ...Object.fromEntries(campos.map(c => [c.nome, l.valores[c.nome] == null || l.valores[c.nome] === "" ? null : l.valores[c.nome]])),
        ...(g === "vinhacas" ? { personalizacao: { ativo: l.personalizacao?.ativo ?? false, campos: l.personalizacao?.selecionado ? ["nitrogenioTotalKgNM3"] : [], camposConvertidos: ["nitrogenioTotalKgNM3"] } } : {}),
      }))])),
    };
    const comando = { versaoEsperada: dados.versao, motivo, entrada: dadosEntrada, tipoEsperado: dados.registro.tipoCalculo, aplicacoesConferidas: conferidas,
      contexto: { areaHa: contexto.areaHa, producaoTon: contexto.producaoTon, cultura: contexto.cultura, dataInicial: contexto.dataInicial, dataFinal: contexto.dataFinal } };
    const payload = JSON.stringify(comando);
    if (tentativa.current?.payload !== payload) tentativa.current = { payload, chave: crypto.randomUUID() };
    setSalvando(true); onEmExecucao(true); setErro("");
    try { const salvo = await calculosAnterioresApi.executar(token, dados.registro.id, { ...comando, chaveIdempotente: tentativa.current.chave } satisfies NovaExecucaoAnterior); if (montado.current) { onPendente(false); onSalvo(salvo); } }
    catch (e) { setErro(e instanceof Error ? e.message : "Não recebemos a confirmação do salvamento. Mantenha esta tela aberta e tente salvar novamente."); }
    finally { if (montado.current) setSalvando(false); onEmExecucao(false); }
  }
  return <form className="ca-editor" onSubmit={salvar}>
    <h2 ref={titulo} tabIndex={-1}>Preparar nova execução</h2>
    <p>Confirme o contexto desta execução. O resultado anterior será mantido.</p>
    {erro && <p className="mt-error" role="alert">{erro}</p>}
    <fieldset disabled={salvando}><legend>Contexto confirmado<AjudaContextual sobre="contexto da execução avulsa">Define a área em hectares, a produção total em toneladas, a cultura e as datas às quais este cálculo avulso se refere. Esses dados delimitam o resultado e suas quantidades por hectare ou por produto. Confira os valores desta execução; o cadastro da Fazenda não os preenche automaticamente.</AjudaContextual></legend><div className="ca-fields">
      {Object.entries({ areaHa: "Área confirmada (ha)", producaoTon: "Produção confirmada (t)", cultura: "Cultura confirmada", dataInicial: "Início do período", dataFinal: "Fim do período" }).map(([k, nome]) => <label key={k}>{nome}<input required maxLength={200} type={k.startsWith("data") ? "date" : k === "areaHa" || k === "producaoTon" ? "number" : "text"} step="any" min={k === "areaHa" || k === "producaoTon" ? "0" : undefined} value={contexto[k]} onChange={e => alterar(() => setContexto(v => ({ ...v, [k]: e.target.value })))} /></label>)}
    </div></fieldset>
    <fieldset disabled={salvando}><legend>Entradas desta execução</legend>
      {co2 ? <><div className="mt-factor-heading"><p>Massas totais no período, em kg. Zero significa ausência confirmada.</p><AjudaContextual sobre="massas de CO₂ fóssil">São as massas totais dos produtos aplicados durante o período desta execução, em kg. Separe calcário dolomítico, calcário não dolomítico, ureia, UAN e UAS nos respectivos campos. Zero declara que o produto não foi aplicado. Os fatores usados para transformar essas massas em CO₂ ficam na memória do resultado.</AjudaContextual></div><div className="ca-fields">{massas.map(k => <label key={k}>{rotuloHistorico(k)}<input type="number" required step="any" min="0" value={massa[k] ?? ""} onChange={e => alterar(() => setMassa(v => ({ ...v, [k]: e.target.value })))} /></label>)}</div></> : <>
        <div className="ca-fields"><label>Condição climática<select value={ambiente.condicaoClimatica || ""} onChange={e => alterar(() => setAmbiente(v => ({ ...v, condicaoClimatica: e.target.value })))}><option value="">Não informada</option><option value="COOL">Frio</option><option value="TEMPERATE">Temperado</option><option value="WARM">Quente</option></select></label>
          <label>pH do solo<input type="number" min="0" max="14" step="any" value={ambiente.phSolo || ""} onChange={e => alterar(() => setAmbiente(v => ({ ...v, phSolo: e.target.value })))} /></label></div>
        <div className="mt-factor-heading"><p>Clima e pH são necessários para fertilizantes minerais. Densidade e composição continuam necessárias quando aplicáveis.</p><AjudaContextual sobre="aplicações de Amônia">Cada aplicação registra a dose e o tipo de fertilizante usados para estimar a perda de nitrogênio como amônia. O clima e o pH do solo orientam os fatores dos minerais; produtos sem catálogo precisam das porcentagens de N, P₂O₅ e K₂O. A densidade converte doses em volume para massa. Nos dejetos, o fator sazonal ajusta a emissão à época da aplicação.</AjudaContextual></div>
        {Object.entries(grupos).map(([g, campos]) => <section key={g}><h3>{rotuloHistorico(g)}</h3>
          {aplicacoes[g].map((l, i) => <fieldset key={i}><legend>{rotuloHistorico(g)} {i + 1}</legend>
            {g === "vinhacas" && <><span className="mt-factor-heading"><span>Nitrogênio da vinhaça</span><AjudaContextual sobre={`referência da vinhaça ${i + 1}`}>É a quantidade de nitrogênio total em um metro cúbico de vinhaça. O padrão é 0,38 kg N/m³. Use uma análise para personalizar o teor; zero é aceito como valor declarado. Desligar a personalização guarda o ajuste e volta a usar o padrão.</AjudaContextual></span>
              <label className="ca-check"><input type="checkbox" checked={l.personalizacao?.ativo ?? false} onChange={e => personalizar(i, { ativo: e.target.checked })} />Usar fatores personalizados na vinhaça {i + 1}</label>
              {l.personalizacao?.ativo && <label className="ca-check"><input type="checkbox" checked={l.personalizacao.selecionado} onChange={e => personalizar(i, { selecionado: e.target.checked })} />Personalizar nitrogênio total da vinhaça {i + 1}</label>}</>}
            <div className="ca-fields">{campos.filter(c => c.nome !== "nitrogenioTotalKgNM3" || l.personalizacao?.ativo && l.personalizacao.selecionado).map(c => <label key={c.nome}>{rotuloHistorico(c.nome)}{c.opcoes ? <select required={c.obrigatorio} value={l.valores[c.nome] || ""} onChange={e => linha(g, i, c.nome, e.target.value)}><option value="">Selecione</option>{c.opcoes.map(o => <option key={o} value={o}>{valorHistorico(o)}</option>)}</select> : <input required={c.obrigatorio || c.nome === "nitrogenioTotalKgNM3" || c.nome === "fatorSazonalPercentual"} type={c.texto ? "text" : "number"} step="any" min="0" value={l.valores[c.nome] ?? ""} onChange={e => linha(g, i, c.nome, e.target.value)} />}</label>)}</div>
            {g === "vinhacas" && l.personalizacao?.ativo && l.personalizacao.selecionado && !l.valores.nitrogenioTotalKgNM3 && <p role="status">Informe o nitrogênio total da vinhaça ou escolha Voltar ao automático.</p>}
            <div className="mt-actions">
              {g === "vinhacas" && l.personalizacao?.ativo && l.personalizacao.selecionado && <button type="button" onClick={() => personalizar(i, { selecionado: false })}>Voltar ao automático</button>}
              <button type="button" className="mt-text" onClick={() => alterar(() => setAplicacoes(v => ({ ...v, [g]: v[g].filter((_, j) => j !== i) })))}>Remover aplicação {i + 1}</button>
            </div></fieldset>)}
          {!aplicacoes[g].length && <p>Nenhuma aplicação. Adicione se houve uso.</p>}
          <button type="button" onClick={() => alterar(() => setAplicacoes(v => ({ ...v, [g]: [...v[g], retomarAplicacao({}, g)] })))}>Adicionar {rotuloHistorico(g).toLowerCase()}</button>
        </section>)}
      </>}
      {!co2 && <label className="ca-check"><input type="checkbox" required checked={conferidas} onChange={e => alterar(() => setConferidas(e.target.checked))} />Conferi todas as aplicações; listas vazias significam ausência de uso confirmada.</label>}
    </fieldset>
    <label>Motivo da nova execução<input required maxLength={2000} value={motivo} disabled={salvando} onChange={e => alterar(() => setMotivo(e.target.value))} /></label>
    <div className="mt-actions"><button className="mt-primary" disabled={salvando}>{salvando ? "Salvando…" : "Salvar nova execução"}</button><button type="button" className="mt-text" disabled={salvando} onClick={onCancelar}>Cancelar edição</button></div>
  </form>;
}
