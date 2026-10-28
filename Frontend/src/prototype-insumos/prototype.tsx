// PROTÓTIPO DESCARTÁVEL. Quatro estruturas para reduzir campos e cliques em Insumos agrícolas.
// Rota de desenvolvimento isolada, com o entorno do Ciclo, ?variant=A|B|C|D e estado só em memória.
import React, { useEffect, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import { referenciasMetais, teoresDaReferencia } from "../metaisReferencia";
import agricycleLogo from "../../../agricycle-logo.svg";
import "./prototype.css";

const variants = ["A", "B", "C", "D"] as const;
type Variant = typeof variants[number];
const proposals = {
  A: { name: "Grade de lançamentos", idea: "Editar produto, dose e unidade direto na lista. Complementos ficam fora do caminho até você precisar deles.", trade: "Mais ágil para lançar muitos produtos. A grade pede mais espaço em telas pequenas." },
  B: { name: "Uma aplicação por vez", idea: "Escolher um produto e informar quanto foi aplicado. Só duas decisões na tela, sem um formulário inteiro para começar.", trade: "Menos informação por vez. Comparar várias aplicações exige voltar à lista ao lado." },
  C: { name: "Linha do manejo", idea: "Seguir a ordem do manejo e abrir só a etapa em que está trabalhando. Os lançamentos são editados no próprio lugar.", trade: "Mantém a lógica agrícola. Um manejo longo pode exigir mais rolagem." },
  D: { name: "Lista e detalhe", idea: "Escolher uma aplicação à esquerda e trabalhar em um único editor à direita. Produto e dose ficam separados dos complementos.", trade: "Boa alternância entre lançamentos. No celular, lista e editor aparecem em momentos diferentes." },
};
const stages = ["Correção do solo", "Plantio / semeadura", "Fertilização de base", "Fertilização de cobertura", "Defensivos agrícolas", "Irrigação"];
type Product = { id: string; name: string; type: string; stage: string; unit: string; reference?: string; composition?: string };
const products: Product[] = [
  { id: "calcario", name: "Calcário dolomítico", type: "Corretivo", stage: stages[0], unit: "kg/ha", reference: "icv-911" },
  { id: "calcitico", name: "Calcário não dolomítico", type: "Corretivo", stage: stages[0], unit: "kg/ha", reference: "icv-911" },
  { id: "gesso", name: "Gesso agrícola", type: "Corretivo", stage: stages[0], unit: "kg/ha", reference: "icv-914" },
  { id: "ureia", name: "Ureia", type: "Fertilizante mineral", stage: stages[3], unit: "kg/ha", reference: "icv-898", composition: "N 45% · P₂O₅ 0% · K₂O 0%" },
  { id: "map", name: "Fosfato monoamônico (MAP)", type: "Fertilizante mineral", stage: stages[2], unit: "kg/ha", reference: "icv-900", composition: "N 9% · P₂O₅ 48% · K₂O 0%" },
  { id: "kcl", name: "Cloreto de potássio (KCl)", type: "Fertilizante mineral", stage: stages[2], unit: "kg/ha", reference: "icv-907", composition: "N 0% · P₂O₅ 0% · K₂O 50%" },
  { id: "esterco", name: "Esterco bovino sólido", type: "Fertilizante orgânico", stage: stages[2], unit: "t/ha", reference: "icv-919" },
  { id: "semente", name: "Semente de milho", type: "Semente", stage: stages[1], unit: "kg/ha" },
  { id: "defensivo", name: "Herbicida informado pelo técnico", type: "Defensivo", stage: stages[4], unit: "L/ha" },
  { id: "agua", name: "Água de irrigação", type: "Água", stage: stages[5], unit: "m3/ha" },
  { id: "outro", name: "Outro produto · informar nome", type: "A informar", stage: stages[2], unit: "kg/ha" },
];
type Entry = { id: number; product: string; amount: string; unit: string; stage: string; plot: string; name?: string; type?: string; manualMetals?: boolean; metals?: Record<string, string>; dryMatter?: string; activeSubstance?: string };
const units = ["kg/ha", "t/ha", "L/ha", "m3/ha", "kg", "t", "L", "m3"];
const metalNames = ["Cd", "Cu", "Pb", "Cr", "Hg", "As"];
const initialEntries = (plot = "Ciclo inteiro", offset = 0): Entry[] => [
  { id: offset + 1, product: "calcario", amount: "1200", unit: "kg/ha", stage: stages[0], plot },
  { id: offset + 2, product: "map", amount: "180", unit: "kg/ha", stage: stages[2], plot },
  { id: offset + 3, product: "kcl", amount: "100", unit: "kg/ha", stage: stages[2], plot },
  { id: offset + 4, product: "ureia", amount: "", unit: "kg/ha", stage: stages[3], plot },
  { id: offset + 5, product: "defensivo", amount: "2,5", unit: "L/ha", stage: stages[4], plot },
];
const productOf = (e: Entry) => products.find(p => p.id === e.product);
const nameOf = (e: Entry) => e.product === "outro" ? e.name || "Produto sem nome" : productOf(e)?.name || "Escolher produto";
const referenceOf = (e: Entry) => teoresDaReferencia(referenciasMetais.find(p => p.id === productOf(e)?.reference));
const needsAmount = (e: Entry) => !e.product || !e.amount.trim() || (e.product === "outro" && !e.name?.trim());
function Icon({ name }: { name: "plus" | "left" | "right" | "edit" | "trash" | "search" | "check" | "close" | "leaf" }) {
  const paths = { plus: "M12 5v14M5 12h14", left: "M19 12H5m6-6-6 6 6 6", right: "M5 12h14m-6-6 6 6-6 6", edit: "m15 5 4 4M4 20l4-1L20 7a2 2 0 0 0-4-4L4 15v5Z", trash: "M4 6h16M9 6V3h6v3M6 6l1 15h10l1-15M10 10v7m4-7v7", search: "m16 16 5 5M18 10a8 8 0 1 1-16 0 8 8 0 0 1 16 0Z", check: "m5 12 4 4L19 6", close: "m6 6 12 12M6 18 18 6", leaf: "M20 4C7 1 2 9 5 16s15 1 15-12ZM5 19 16 8" };
  return <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={paths[name]} /></svg>;
}
function Button({ children, primary, ...props }: React.ButtonHTMLAttributes<HTMLButtonElement> & { primary?: boolean }) { return <button type="button" {...props} className={`${primary ? "primary" : ""} ${props.className || ""}`}>{children}</button>; }
function ProductSelect({ entry, change, stageOnly = false }: { entry: Entry; change: (e: Entry) => void; stageOnly?: boolean }) {
  const choices = stageOnly ? products.filter(p => p.stage === entry.stage || p.id === entry.product || p.id === "outro" || (entry.stage.includes("Fertilização") && p.type.includes("Fertilizante"))) : products;
  return <select aria-label={`Produto da aplicação ${entry.id}`} value={entry.product} onChange={event => {
    const p = products.find(p => p.id === event.target.value)!;
    change({ ...entry, product: p.id, unit: p.unit, stage: stageOnly ? entry.stage : p.stage, manualMetals: false, metals: undefined });
  }}><option value="">Escolher produto</option>{[...new Set(choices.map(p => p.type))].map(type => <optgroup key={type} label={type}>{choices.filter(p => p.type === type).map(p => <option key={p.id} value={p.id}>{p.name}</option>)}</optgroup>)}</select>;
}
function Amount({ entry, change }: { entry: Entry; change: (e: Entry) => void }) { return <input aria-label={`Quantidade da aplicação ${entry.id}`} inputMode="decimal" placeholder="Informar" value={entry.amount} onChange={e => change({ ...entry, amount: e.target.value.replace(/[^\d,.]/g, "") })} />; }
function Unit({ entry, change }: { entry: Entry; change: (e: Entry) => void }) { return <select aria-label={`Unidade da aplicação ${entry.id}`} value={entry.unit} onChange={e => change({ ...entry, unit: e.target.value })}>{units.map(u => <option key={u}>{u}</option>)}</select>; }
function Status({ entry }: { entry: Entry }) { return <span className={`status ${needsAmount(entry) ? "pending" : "ready"}`}>{needsAmount(entry) ? "Falta preencher" : "Dose informada"}</span>; }
function Complements({ entry, change }: { entry: Entry; change: (e: Entry) => void }) {
  const product = productOf(entry), reference = referenceOf(entry);
  const metals = entry.manualMetals ? entry.metals || {} : reference?.valores || {};
  const missing = metalNames.filter(m => !metals[m.toLowerCase() as keyof typeof metals]);
  return <div className="complements">
    {product?.composition && <section className="reference-line"><Icon name="check" /><div><strong>Composição preenchida pelo produto</strong><p>{product.composition}</p></div></section>}
    {product?.type === "Corretivo" && <section><h3>Tipo de corretivo</h3><p>{product.name}. O tipo vem do produto escolhido.</p><label>Nome comercial, se houver<input value={entry.name || ""} onChange={e => change({ ...entry, name: e.target.value })} placeholder="Opcional" /></label></section>}
    {product?.reference && <section><div className="complement-head"><div><h3>Teores de metais</h3><p>{entry.manualMetals ? "Valores manuais" : "Referência do produto · ICV Calc 1.1"}</p></div><Button onClick={() => change({ ...entry, manualMetals: !entry.manualMetals, metals: entry.metals || { ...reference?.valores } })}>{entry.manualMetals ? "Usar referência" : "Informar manualmente"}</Button></div>
      {entry.manualMetals ? <div className="metals-grid">{metalNames.map(m => <label key={m}>{m} ({reference?.unidade})<input inputMode="decimal" value={entry.metals?.[m.toLowerCase()] || ""} placeholder="Sem informação" onChange={e => change({ ...entry, metals: { ...entry.metals, [m.toLowerCase()]: e.target.value } })} /></label>)}</div>
        : <dl className="metal-values">{metalNames.map(m => <div key={m}><dt>{m}</dt><dd>{metals[m.toLowerCase() as keyof typeof metals] || "Sem referência"}</dd></div>)}</dl>}
      {missing.length > 0 && <p className="subtle-warning">{missing.join(", ")}: sem teor informado. Isso deixa o cálculo de metais pendente, mas você pode continuar preenchendo o Ciclo.</p>}
      {product.type === "Fertilizante orgânico" && <label>Matéria seca da aplicação (%)<input inputMode="decimal" placeholder="Informar conforme análise" value={entry.dryMatter || ""} onChange={e => change({ ...entry, dryMatter: e.target.value })} /></label>}
    </section>}
    {product?.type === "Defensivo" && <section><h3>Detalhes do defensivo</h3><p>O produto e a dose já estão registrados. Dados externos do PestLCI entram como complemento.</p><label>Substância ativa<input placeholder="Nome informado pelo técnico" value={entry.activeSubstance || ""} onChange={e => change({ ...entry, activeSubstance: e.target.value })} /></label></section>}
    {!product?.reference && !product?.composition && product?.type !== "Defensivo" && <p>Não há complementos automáticos para este produto. Produto, quantidade e unidade permanecem visíveis no lançamento.</p>}
  </div>;
}
function CoreFields({ entry, change, territorial }: { entry: Entry; change: (e: Entry) => void; territorial: boolean }) { return <>
  <label>Produto aplicado<ProductSelect entry={entry} change={change} /></label>
  {entry.product === "outro" && <div className="fields two"><label>Nome do produto<input value={entry.name || ""} onChange={e => change({ ...entry, name: e.target.value })} /></label><label>Tipo de entrada<select value={entry.type || "Corretivo"} onChange={e => change({ ...entry, type: e.target.value })}>{["Corretivo", "Fertilizante mineral", "Fertilizante orgânico", "Defensivo", "Semente", "Água"].map(t => <option key={t}>{t}</option>)}</select></label></div>}
  <div className="fields dose"><label>Quantidade aplicada<Amount entry={entry} change={change} /></label><label>Unidade<Unit entry={entry} change={change} /></label></div>
  <div className="fields two"><label>Etapa do manejo<select value={entry.stage} onChange={e => change({ ...entry, stage: e.target.value })}>{stages.map(s => <option key={s}>{s}</option>)}</select></label>{territorial && <label>Talhão<select value={entry.plot} onChange={e => change({ ...entry, plot: e.target.value })}><option>Talhão Norte</option><option>Talhão Sul</option></select></label>}</div>
</>; }
type VariantProps = { entries: Entry[]; update: (e: Entry) => void; add: (e?: Partial<Entry>) => Entry; remove: (e: Entry) => void; territorial: boolean; edit: (e: Entry) => void };

export function VariantA({ entries, update, add, remove, edit }: VariantProps) {
  const [filter, setFilter] = useState("Todos");
  const shown = entries.filter(e => filter === "Todos" || filter === "Pendentes" && needsAmount(e) || filter === e.stage);
  return <section className="variant-a"><div className="section-heading"><div><h2>Todos os lançamentos</h2><p>Preencha direto nas linhas. Os detalhes ficam em segundo plano.</p></div><Button primary onClick={() => add()}><Icon name="plus" />Novo lançamento</Button></div>
    <div className="table-tools"><div className="segmented"><Button aria-pressed={filter === "Todos"} onClick={() => setFilter("Todos")}>Todos ({entries.length})</Button><Button aria-pressed={filter === "Pendentes"} onClick={() => setFilter("Pendentes")}>Doses pendentes ({entries.filter(needsAmount).length})</Button></div><label className="inline-label">Etapa<select value={stages.includes(filter) ? filter : "Todos"} onChange={e => setFilter(e.target.value)}><option>Todos</option>{stages.map(s => <option key={s}>{s}</option>)}</select></label></div>
    <div className="table-scroll"><table><thead><tr><th>Etapa / local</th><th>Produto</th><th>Quantidade</th><th>Unidade</th><th>Preenchimento</th><th><span className="sr-only">Ações</span></th></tr></thead><tbody>{shown.map(e => <tr key={e.id}><td><span className="stage-text">{e.stage}</span><small>{e.plot}</small></td><td><ProductSelect entry={e} change={update} />{e.product === "outro" && <input aria-label="Nome do produto manual" placeholder="Nome do produto" value={e.name || ""} onChange={event => update({ ...e, name: event.target.value })} />}</td><td><Amount entry={e} change={update} /></td><td><Unit entry={e} change={update} /></td><td><Status entry={e} /></td><td><div className="row-actions"><Button className="text" onClick={() => edit(e)}>Detalhes</Button><Button className="icon-button text" aria-label={`Remover ${nameOf(e)}`} onClick={() => remove(e)}><Icon name="trash" /></Button></div></td></tr>)}</tbody></table></div>
    {!shown.length && <div className="empty"><h3>Nenhum lançamento nesta seleção</h3><Button onClick={() => setFilter("Todos")}>Ver todos</Button></div>}
    <Button className="add-line" onClick={() => add()}><Icon name="plus" />Adicionar mais uma linha</Button><p className="quiet-note">Teores de metais e composição não precisam ocupar cada linha. Abra “Detalhes” quando quiser consultar ou ajustar.</p>
  </section>;
}

export function VariantB({ entries, update, add, remove, territorial }: VariantProps) {
  const [draft, setDraft] = useState<Entry | null>(null), [editing, setEditing] = useState(false), [category, setCategory] = useState("Todos"), [search, setSearch] = useState("");
  const quantity = useRef<HTMLInputElement>(null);
  useEffect(() => { if (draft) quantity.current?.focus(); }, [draft?.id, draft?.product]);
  const choose = (p: Product) => { setDraft({ id: Date.now(), product: p.id, amount: "", unit: p.unit, stage: p.stage, plot: territorial ? "Talhão Norte" : "Ciclo inteiro" }); setEditing(false); };
  const save = () => { if (!draft) return; if (editing) update(draft); else add(draft); setDraft(null); setSearch(""); };
  return <div className="variant-b"><section className="guided"><div className="guided-progress" aria-label="Passos da aplicação"><span className={!draft ? "active" : ""}>1. Produto</span><span className={draft ? "active" : ""}>2. Quantidade</span></div>
    {!draft ? <><h2>O que foi aplicado?</h2><p>Escolha um produto. O tipo de entrada e as referências vêm junto.</p><label className="search-field"><Icon name="search" /><span className="sr-only">Buscar produto</span><input type="search" placeholder="Buscar pelo nome do produto" value={search} onChange={e => setSearch(e.target.value)} /></label>
      <div className="category-tabs">{["Todos", "Corretivo", "Fertilizante mineral", "Fertilizante orgânico", "Defensivo", "Semente"].map(c => <Button key={c} aria-pressed={category === c} onClick={() => setCategory(c)}>{c}</Button>)}</div>
      <div className="product-picks">{products.filter(p => (category === "Todos" || p.type === category) && p.name.toLocaleLowerCase().includes(search.toLocaleLowerCase())).map(p => <Button key={p.id} onClick={() => choose(p)}><span><strong>{p.name}</strong><small>{p.type}{p.reference ? " · referência disponível" : ""}</small></span><Icon name="right" /></Button>)}</div></>
      : <><Button className="text back" onClick={() => setDraft(null)}><Icon name="left" />Trocar produto</Button><h2>Quanto foi aplicado?</h2><div className="chosen-product"><Icon name="leaf" /><div><strong>{nameOf(draft)}</strong><p>{productOf(draft)?.type} · {draft.stage}</p></div></div>
        {draft.product === "outro" && <label>Nome do produto<input value={draft.name || ""} onChange={e => setDraft({ ...draft, name: e.target.value })} /></label>}
        <div className="fields guided-dose"><label>Quantidade aplicada<input ref={quantity} inputMode="decimal" value={draft.amount} placeholder="Ex.: 1200" onKeyDown={e => { if (e.key === "Enter" && draft.amount) save(); }} onChange={e => setDraft({ ...draft, amount: e.target.value })} /></label><label>Unidade<Unit entry={draft} change={setDraft} /></label></div>
        {territorial && <label>Talhão<select value={draft.plot} onChange={e => setDraft({ ...draft, plot: e.target.value })}><option>Talhão Norte</option><option>Talhão Sul</option></select></label>}
        <details className="optional"><summary>Consultar referências ou informar complementos</summary><label>Etapa do manejo<select value={draft.stage} onChange={e => setDraft({ ...draft, stage: e.target.value })}>{stages.map(s => <option key={s}>{s}</option>)}</select></label><Complements entry={draft} change={setDraft} /></details>
        <Button primary className="guided-add" onClick={save}>{editing ? "Atualizar aplicação" : "Adicionar aplicação"}<Icon name="check" /></Button><small>Também é possível guardar uma aplicação sem quantidade e completar depois.</small></>}
  </section><aside className="guided-list"><h3>Aplicações deste Ciclo</h3><p>{entries.length} lançamentos · {entries.filter(needsAmount).length} com dose pendente</p>{entries.map(e => <div className="guided-record" key={e.id}><Button className="record-edit" onClick={() => { setDraft({ ...e }); setEditing(true); }}><strong>{nameOf(e)}</strong><span>{e.amount ? `${e.amount} ${e.unit}` : "Quantidade pendente"}</span><small>{e.stage} · {e.plot}</small></Button><Button className="icon-button text" aria-label={`Remover ${nameOf(e)}`} onClick={() => remove(e)}><Icon name="trash" /></Button></div>)}</aside></div>;
}

export function VariantC({ entries, update, add, remove }: VariantProps) {
  const [open, setOpen] = useState(stages[0]), [notOccurred, setNotOccurred] = useState<string[]>([]);
  return <div className="variant-c"><div className="section-heading"><div><h2>O manejo, na ordem em que acontece</h2><p>Abra uma etapa, registre as aplicações e siga para a próxima.</p></div><span className="subtle-count">{stages.length} etapas</span></div>
    <div className="timeline">{stages.map((s, index) => {
      const items = entries.filter(e => e.stage === s), none = notOccurred.includes(s);
      return <section className={`timeline-stage ${open === s ? "expanded" : ""}`} key={s}><div className="timeline-point">{index + 1}</div><header><Button className="timeline-title" aria-expanded={open === s} onClick={() => setOpen(open === s ? "" : s)}><span><h3>{s}</h3><p>{none ? "Não houve aplicação nesta etapa" : items.length ? items.map(e => `${nameOf(e)}${e.amount ? ` · ${e.amount} ${e.unit}` : " · falta quantidade"}`).join(" / ") : "Nenhuma aplicação registrada"}</p></span><span>{open === s ? "Recolher" : "Abrir"}</span></Button></header>
        {open === s && <div className="timeline-body"><label className="check-label"><input type="checkbox" checked={none} onChange={() => setNotOccurred(none ? notOccurred.filter(x => x !== s) : [...notOccurred, s])} />Não houve aplicação nesta etapa</label>
          {none ? <p className="quiet-note">Os lançamentos existentes ficam guardados nesta demonstração, fora do uso nesta etapa. Desmarque para retomá-los.</p> : <>{items.map(e => <article className="inline-entry" key={e.id}><div className="inline-entry-main"><label>Produto<ProductSelect entry={e} change={update} stageOnly /></label><label>Quantidade<Amount entry={e} change={update} /></label><label>Unidade<Unit entry={e} change={update} /></label><Button className="icon-button text" aria-label={`Remover ${nameOf(e)}`} onClick={() => remove(e)}><Icon name="trash" /></Button></div>{e.product === "outro" && <label className="custom-product-name">Nome do produto<input placeholder="Nome informado pelo técnico" value={e.name || ""} onChange={event => update({ ...e, name: event.target.value })} /></label>}<div className="inline-entry-bottom"><span>{e.plot}</span><Status entry={e} /><details><summary>Referências e complementos</summary><Complements entry={e} change={update} /></details></div></article>)}<Button className="text" onClick={() => add({ stage: s })}><Icon name="plus" />Adicionar produto nesta etapa</Button></>}
          <div className="timeline-next">{index < stages.length - 1 && <Button onClick={() => setOpen(stages[index + 1])}>Próxima: {stages[index + 1]}<Icon name="right" /></Button>}</div></div>}
      </section>;
    })}</div>
  </div>;
}

export function VariantD({ entries, update, add, remove, territorial }: VariantProps) {
  const [selected, setSelected] = useState<number | undefined>(entries.find(e => needsAmount(e))?.id || entries[0]?.id), [tab, setTab] = useState("dose"), [search, setSearch] = useState(""), [mobileEditor, setMobileEditor] = useState(false);
  const entry = entries.find(e => e.id === selected), shown = entries.filter(e => `${nameOf(e)} ${e.stage}`.toLocaleLowerCase().includes(search.toLocaleLowerCase()));
  const newEntry = () => { const e = add(); setSelected(e.id); setTab("dose"); setMobileEditor(true); };
  return <div className={`variant-d ${mobileEditor ? "show-editor" : ""}`}><aside className="master-list"><div className="master-heading"><h2>Aplicações</h2><Button primary className="icon-button" aria-label="Adicionar aplicação" onClick={newEntry}><Icon name="plus" /></Button></div><label className="search-field"><Icon name="search" /><span className="sr-only">Filtrar aplicações</span><input type="search" placeholder="Filtrar aplicações" value={search} onChange={e => setSearch(e.target.value)} /></label>
    <div className="master-items">{shown.map(e => <Button key={e.id} aria-current={selected === e.id ? "true" : undefined} onClick={() => { setSelected(e.id); setTab("dose"); setMobileEditor(true); }}><span className="master-type">{productOf(e)?.type || "Novo lançamento"}</span><strong>{nameOf(e)}</strong><span className={needsAmount(e) ? "pending-text" : ""}>{e.amount ? `${e.amount} ${e.unit}` : "Quantidade pendente"}</span><small>{e.stage} · {e.plot}</small></Button>)}</div>
  </aside><section className="detail-editor"><Button className="text mobile-back" onClick={() => setMobileEditor(false)}><Icon name="left" />Voltar às aplicações</Button>{entry ? <><header className="detail-heading"><div><h2>{nameOf(entry)}</h2><p>Aplicação selecionada · {entry.plot}</p></div><Button className="icon-button text" aria-label={`Remover ${nameOf(entry)}`} onClick={() => { remove(entry); setSelected(entries.find(e => e.id !== entry.id)?.id); }}><Icon name="trash" /></Button></header><nav className="detail-tabs" aria-label="Dados da aplicação"><Button aria-pressed={tab === "dose"} onClick={() => setTab("dose")}>Produto e dose</Button><Button aria-pressed={tab === "extra"} onClick={() => setTab("extra")}>Referências e complementos</Button></nav>
    {tab === "dose" ? <div className="detail-form"><CoreFields entry={entry} change={update} territorial={territorial} /><div className="detail-feedback"><Icon name={needsAmount(entry) ? "edit" : "check"} /><p>{needsAmount(entry) ? "Complete produto e quantidade. Você pode alternar para outra aplicação a qualquer momento." : "Produto e dose informados. Você pode seguir para a próxima aplicação."}</p></div></div> : <Complements entry={entry} change={update} />}
    </> : <div className="empty"><h2>Escolha uma aplicação</h2><p>O editor abre aqui, sem repetir os campos da lista.</p><Button primary onClick={newEntry}>Adicionar aplicação</Button></div>}</section></div>;
}

function PrototypeSwitcher({ variant, change }: { variant: Variant; change: (v: Variant) => void }) {
  if (!import.meta.env.DEV) return null;
  const cycle = (step: number) => change(variants[(variants.indexOf(variant) + step + variants.length) % variants.length]);
  useEffect(() => { const onKey = (e: KeyboardEvent) => { if ((e.target as HTMLElement).closest("input,textarea,select,[contenteditable=true]")) return; if (e.key === "ArrowLeft" || e.key === "ArrowRight") { e.preventDefault(); cycle(e.key === "ArrowLeft" ? -1 : 1); } }; window.addEventListener("keydown", onKey); return () => window.removeEventListener("keydown", onKey); }, [variant]);
  return <nav className="prototype-switcher" aria-label="Alternativas do protótipo"><Button className="icon-button" aria-label="Proposta anterior" onClick={() => cycle(-1)}><Icon name="left" /></Button><div className="switcher-label"><small>COMPARAR PROPOSTAS · {variants.indexOf(variant) + 1} DE 4</small><strong>{variant} · {proposals[variant].name}</strong></div><div className="variant-keys">{variants.map(v => <Button key={v} aria-label={`${v}: ${proposals[v].name}`} aria-pressed={variant === v} onClick={() => change(v)}>{v}</Button>)}</div><Button className="icon-button" aria-label="Próxima proposta" onClick={() => cycle(1)}><Icon name="right" /></Button></nav>;
}

function App() {
  const fromUrl = new URLSearchParams(location.search).get("variant")?.toUpperCase();
  const [variant, setVariant] = useState<Variant>(variants.includes(fromUrl as Variant) ? fromUrl as Variant : "A");
  const [mode, setMode] = useState("Ciclo inteiro"), [plot, setPlot] = useState("Todos os Talhões");
  const [all, setAll] = useState<Record<string, Entry[]>>({ "Ciclo inteiro": initialEntries(), "Por Talhão": [...initialEntries("Talhão Norte", 100), ...initialEntries("Talhão Sul", 200).slice(0, 3)] });
  const [drawer, setDrawer] = useState<number | null>(null), [removed, setRemoved] = useState<Entry | null>(null), [review, setReview] = useState(false), [message, setMessage] = useState("Dados de demonstração · alterações apenas nesta página");
  const entries = all[mode], visible = mode === "Por Talhão" && plot !== "Todos os Talhões" ? entries.filter(e => e.plot === plot) : entries;
  const update = (e: Entry) => { setAll(old => ({ ...old, [mode]: old[mode].map(item => item.id === e.id ? e : item) })); setMessage("Alteração aplicada na demonstração · nenhum dado enviado ao servidor"); };
  const add = (data: Partial<Entry> = {}) => { const e: Entry = { id: Date.now(), product: "", amount: "", unit: "kg/ha", stage: stages[0], plot: mode === "Por Talhão" ? plot === "Todos os Talhões" ? "Talhão Norte" : plot : "Ciclo inteiro", ...data }; setAll(old => ({ ...old, [mode]: [...old[mode], e] })); setMessage("Aplicação adicionada à demonstração"); return e; };
  const remove = (e: Entry) => { setAll(old => ({ ...old, [mode]: old[mode].filter(item => item.id !== e.id) })); setRemoved(e); setMessage("Aplicação removida. A opção Desfazer está disponível."); };
  const changeVariant = (v: Variant) => { const url = new URL(location.href); url.searchParams.set("variant", v); history.replaceState(null, "", url); setVariant(v); setDrawer(null); console.info("Estado completo do protótipo", { variant: v, mode, plot, applications: all }); };
  const props: VariantProps = { entries: visible, update, add, remove, territorial: mode === "Por Talhão", edit: e => setDrawer(e.id) };
  const editing = entries.find(e => e.id === drawer);
  return <div className={`prototype-app proposal-${variant}`}><div className="prototype-notice"><span>Protótipo descartável</span><span>Quatro propostas para comparar · dados de demonstração</span></div>
    <header className="app-header"><img src={agricycleLogo} alt="AgriCycle" /><nav aria-label="Navegação do ambiente"><span>Meu trabalho</span><span>Cálculos anteriores</span></nav><div className="account"><strong>Gabriel</strong><small>Assistente técnico</small></div></header>
    <main><div className="breadcrumbs">Meu trabalho <span>/</span> Casa amarela <span>/</span> Safra 2026 <span>/</span> Ciclo 1</div><div className="cycle-top"><div><h1>Milho · segunda safra</h1><p>Casa amarela · Revisão 1 · Rascunho</p></div><details className="cycle-context"><summary>Contexto do Ciclo</summary><p>Milho · 10 ha · 01/06/2026 a 31/12/2026</p><p>Talhão Norte: 6 ha. Talhão Sul: 4 ha. Dados ilustrativos, sem rateio entre locais.</p></details></div>
      <nav className="cycle-steps" aria-label="Percurso do Ciclo"><span>1. Perfil produtivo</span><strong aria-current="step">2. Insumos agrícolas</strong><span>3. Parâmetros ambientais</span><span>4. Revisão e conclusão</span></nav>
      <div className="screen-heading"><div><h2>Insumos agrícolas</h2><p>Registre o que foi aplicado. Confira os complementos quando precisar.</p></div><div className="source-controls"><label>Origem das aplicações<select value={mode} onChange={e => { setMode(e.target.value); setDrawer(null); setRemoved(null); }}><option>Ciclo inteiro</option><option>Por Talhão</option></select></label>{mode === "Por Talhão" && <label>Exibir<select value={plot} onChange={e => setPlot(e.target.value)}><option>Todos os Talhões</option><option>Talhão Norte</option><option>Talhão Sul</option></select></label>}</div></div>
      <div className="proposal-explanation"><strong>{variant} · {proposals[variant].name}</strong><p>{proposals[variant].idea}</p></div>
      <div className="working-surface">{variant === "A" ? <VariantA {...props} /> : variant === "B" ? <VariantB {...props} /> : variant === "C" ? <VariantC {...props} /> : <VariantD {...props} />}</div>
      <div className="workspace-footer"><span role="status">{message}</span><Button primary onClick={() => setReview(true)}>Conferir e continuar<Icon name="right" /></Button></div>
      <details className="prototype-state"><summary>O que esta proposta testa e estado da demonstração</summary><p>{proposals[variant].idea}</p><p>{proposals[variant].trade}</p><p>A troca de origem abre exemplos independentes. Não há rateio, cálculo, API ou persistência. Recarregar reinicia os dados.</p><pre>{JSON.stringify({ proposta: variant, origem: mode, filtroTalhao: plot, aplicacoes: all, painelAberto: drawer, removida: removed }, null, 2)}</pre></details>
    </main>
    {removed && <div className="undo-toast" role="status"><span>{nameOf(removed)} removido.</span><Button onClick={() => { add(removed); setRemoved(null); }}>Desfazer</Button><Button className="icon-button text" aria-label="Fechar aviso" onClick={() => setRemoved(null)}><Icon name="close" /></Button></div>}
    {editing && <div className="drawer-backdrop" onClick={() => setDrawer(null)}><aside className="drawer" aria-label={`Detalhes de ${nameOf(editing)}`} role="dialog" aria-modal="true" onClick={e => e.stopPropagation()}><header><div><h2>{nameOf(editing)}</h2><p>Detalhes da aplicação</p></div><Button className="icon-button" aria-label="Fechar detalhes" onClick={() => setDrawer(null)}><Icon name="close" /></Button></header><CoreFields entry={editing} change={update} territorial={mode === "Por Talhão"} /><Complements entry={editing} change={update} /><Button primary onClick={() => setDrawer(null)}>Voltar aos lançamentos</Button></aside></div>}
    {review && <div className="drawer-backdrop" onClick={() => setReview(false)}><section className="review-sheet" role="dialog" aria-modal="true" aria-label="Conferência da demonstração" onClick={e => e.stopPropagation()}><header><h2>Aplicações registradas</h2><Button className="icon-button" aria-label="Fechar conferência" onClick={() => setReview(false)}><Icon name="close" /></Button></header><p>Esta é a conferência simulada antes dos parâmetros ambientais.</p><ul>{entries.map(e => <li key={e.id}><strong>{nameOf(e)}</strong><span>{e.amount || "Quantidade pendente"} {e.amount ? e.unit : ""} · {e.plot}</span></li>)}</ul><p className="subtle-warning">Doses informadas não significam que todos os cálculos estão completos. Referências ausentes continuam pendentes.</p><Button primary onClick={() => setReview(false)}>Voltar aos insumos</Button></section></div>}
    <PrototypeSwitcher variant={variant} change={changeVariant} />
  </div>;
}

createRoot(document.getElementById("root")!).render(import.meta.env.DEV ? <App /> : <p>Protótipo disponível apenas no ambiente de desenvolvimento.</p>);
