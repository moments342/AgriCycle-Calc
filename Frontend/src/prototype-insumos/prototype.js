// Protótipo descartável: três organizações apenas da seção de insumos, via ?variant=A|B|C.
// Dados locais em memória. Nenhuma chamada à API ou gravação de dados agrícolas.
import "../styles.css";
import "../meuTrabalho.css";
import "../inventario.css";
import "../ciclos.css";
import "./prototype.css";
import logo from "../../../agricycle-logo.svg";
import catalogoMetais from "../../../Backend/src/main/resources/metais-produtos-icv-v1.json";

const root = document.getElementById("prototype-root");
const variants = { A: ["Lista compacta", "Etapas no topo e aplicações expansíveis."], B: ["Tabela de aplicações", "Doses editáveis em linha, complementos sob demanda."], C: ["Preenchimento guiado", "Um produto por vez, com revisão ao lado."] };
const stageTypes = ["Correção do solo", "Plantio / semeadura", "Fertilização de base", "Fertilização de cobertura", "Irrigação", "Defensivos agrícolas", "Colheita", "Transporte interno"];
const kinds = { FERTILIZANTE_MINERAL: "Fertilizante mineral", CORRETIVO: "Corretivo", FERTILIZANTE_ORGANICO: "Fertilizante orgânico", DEFENSIVO: "Defensivo", SEMENTE: "Semente", AGUA: "Água", OPERACAO: "Operação" };
const products = [
  { id: "uan", name: "Ureia e nitrato de amônio (UAN)", kind: "FERTILIZANTE_MINERAL", canonical: "Urea Ammonium Nitrate (UAN)", group: "Ureia e nitrato de amônio", npk: [30, 0, 0] },
  { id: "urea", name: "Ureia", kind: "FERTILIZANTE_MINERAL", canonical: "Urea", group: "Ureia", npk: [45, 0, 0] },
  { id: "tsp", name: "Superfosfato triplo (TSP)", kind: "FERTILIZANTE_MINERAL", canonical: "Triple superphosphate (TSP)", group: "Fosfatado", npk: [0, 41, 0] },
  { id: "lime", name: "Calcário dolomítico", kind: "CORRETIVO", canonical: "Limestone", group: "Calcário dolomítico" },
  { id: "gypsum", name: "Gesso agrícola", kind: "CORRETIVO", canonical: "Gypsum", group: "Não é fonte de CO₂ fóssil" },
  { id: "manure", name: "Esterco bovino sólido", kind: "FERTILIZANTE_ORGANICO", canonical: "Cattle staple manure", group: "Bovinos · esterco sólido" },
];
const metals = ["cd", "cu", "pb", "cr", "hg", "as"];
const symbol = m => m[0].toUpperCase() + m.slice(1);
const esc = s => String(s ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const icons = { plus: '<path d="M12 5v14M5 12h14"/>', up: '<path d="m6 14 6-6 6 6"/>', down: '<path d="m6 10 6 6 6-6"/>', left: '<path d="m14 6-6 6 6 6"/>', right: '<path d="m10 6 6 6-6 6"/>', trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5"/>', check: '<path d="m5 12 4 4L19 6"/>', edit: '<path d="m15 5 4 4M4 20l4-1L20 7l-4-4L4 15v5Z"/>', list: '<path d="M8 6h12M8 12h12M8 18h12M3 6h.01M3 12h.01M3 18h.01"/>', table: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M10 4v16"/>', steps: '<path d="M4 6h4v4H4zM10 14h4v4h-4zM16 6h4v4h-4zM8 8h8M12 10v4"/>' };
const icon = name => `<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">${icons[name] || icons.plus}</svg>`;
const btn = (action, text, extra = "", cls = "") => `<button type="button" data-action="${action}" ${extra} class="${cls}">${text}</button>`;
const options = (values, current) => values.map(v => `<option ${v === current ? "selected" : ""} value="${esc(v)}">${esc(v)}</option>`).join("");
const initial = () => [
  { id: "base", type: "Fertilização de base", name: "Adubação de base", status: "Informado", entries: [{ id: "uan-entry", kind: "FERTILIZANTE_MINERAL", product: "uan", quantity: "", unit: "kg/ha" }, { id: "tsp-entry", kind: "FERTILIZANTE_MINERAL", product: "tsp", quantity: "80", unit: "kg/ha" }] },
  { id: "correcao", type: "Correção do solo", name: "Correção do solo", status: "Informado", entries: [{ id: "lime-entry", kind: "CORRETIVO", product: "lime", quantity: "1500", unit: "kg/ha" }] },
];
let stages = initial(), activeId = "base", entryId = "uan-entry", step = 0, showAdd = false, undo = null, notice = "", showState = false;
let tableDetailId = null;
let variant = new URLSearchParams(location.search).get("variant")?.toUpperCase() || "A";
if (!variants[variant]) variant = "A";
const stage = () => stages.find(s => s.id === activeId) || stages[0];
const entry = () => stage()?.entries.find(e => e.id === entryId) || stage()?.entries[0];
const product = e => products.find(p => p.id === e.product);
const productName = e => product(e)?.name || e.name || "Escolher produto";
const pending = s => s.status === "Não ocorreu" ? 0 : s.entries.filter(e => !e.quantity || (!e.product && !e.name)).length;
const status = s => s.status === "Não ocorreu" ? "Não ocorreu" : !s.entries.length ? "Sem aplicações" : pending(s) ? `${pending(s)} dose${pending(s) > 1 ? "s" : ""} a informar` : "Doses informadas";
const pill = s => `<span class="ip-status ${pending(s) || !s.entries.length ? "ip-pending" : ""}">${esc(status(s))}</span>`;
function setVariant(next) {
  variant = next; const url = new URL(location.href); url.searchParams.set("variant", next); history.replaceState(null, "", url); render();
  console.info("Protótipo de insumos", { variant, activeId, stages: structuredClone(stages) });
}
const reference = e => catalogoMetais.produtos.find(p => p.nome === product(e)?.canonical && p.tipoEntrada === e.kind);

function stageTabs(vertical = false) {
  return `<nav class="${vertical ? "ip-stage-index" : "ip-stage-tabs"}" aria-label="Etapas da demonstração">${stages.map((s, i) => btn("stage", `<span class="ip-stage-order">${i + 1}</span><span><strong>${esc(s.name)}</strong><small>${s.entries.length} ${s.entries.length === 1 ? "aplicação" : "aplicações"}</small></span>${pending(s) ? '<span class="ip-pending-mark" aria-label="Dose pendente"></span>' : icon("check")}`, `data-id="${s.id}" aria-current="${s.id === activeId ? "step" : "false"}"`)).join("")}</nav>`;
}
function addStage() {
  return `${btn("toggle-add", `${icon("plus")}Adicionar etapa`, "", "ip-add-stage")}${showAdd ? `<div class="ip-add-stage-form"><label>Etapa agrícola<select id="new-stage-type">${options(stageTypes, "Fertilização de cobertura")}</select></label>${btn("add-stage", "Adicionar", "", "mt-primary")}${btn("toggle-add", "Cancelar", "", "mt-text")}</div>` : ""}`;
}
function stageHeader() {
  const s = stage(); if (!s) return "";
  return `<div class="ip-stage-heading"><div><h3>${esc(s.name)}</h3><p>${esc(s.type)} · Valor consolidado do Ciclo</p></div>${pill(s)}</div><details class="ip-settings"><summary>Ajustar nome, situação e ordem da etapa</summary><div class="ip-settings-fields"><label>Nome da etapa<input data-stage-field="name" value="${esc(s.name)}" /></label><label>Situação da etapa<select data-stage-field="status">${options(["Informado", "Não ocorreu", "Ainda não informado"], s.status)}</select></label><div class="ip-order">${btn("stage-up", icon("up"), `aria-label="Mover etapa para cima" ${stages.indexOf(s) === 0 ? "disabled" : ""}`)}${btn("stage-down", icon("down"), `aria-label="Mover etapa para baixo" ${stages.indexOf(s) === stages.length - 1 ? "disabled" : ""}`)}</div>${btn("remove-stage", `${icon("trash")}Remover etapa`, "", "ip-danger")}</div></details>`;
}
function productFields(e) {
  return `<div class="ip-product-fields"><label>Tipo de entrada<select data-entry-field="kind" data-entry="${e.id}">${Object.entries(kinds).map(([k, v]) => `<option value="${k}" ${e.kind === k ? "selected" : ""}>${v}</option>`).join("")}</select></label><label>Produto<select data-entry-field="product" data-entry="${e.id}"><option value="">Informar nome manualmente</option>${products.filter(p => p.kind === e.kind).map(p => `<option value="${p.id}" ${e.product === p.id ? "selected" : ""}>${p.name}</option>`).join("")}</select></label>${!e.product ? `<label class="ip-full">Nome do produto<input data-entry-field="name" data-entry="${e.id}" value="${esc(e.name)}" placeholder="Nome comercial do produto" /></label>` : ""}</div>`;
}
function doseFields(e) {
  return `<div class="ip-dose-fields"><label>Quantidade<input aria-label="Quantidade de ${esc(productName(e))}" data-entry-field="quantity" data-entry="${e.id}" inputmode="decimal" placeholder="Informe a quantidade" value="${esc(e.quantity)}" /></label><label>Unidade<select data-entry-field="unit" data-entry="${e.id}">${options(["kg/ha", "t/ha", "L/ha", "kg", "t", "L", "m3/ha"], e.unit)}</select></label></div><small class="ip-dose-hint">Dose aplicada por hectare ou quantidade total, conforme a unidade.</small>`;
}
function composition(e, open = false) {
  const p = product(e);
  return `<details class="ip-complement" ${open ? "open" : ""}><summary><span><strong>${e.kind === "CORRETIVO" ? "Tipo de corretivo" : "Composição do produto"}</strong><small>${esc(p?.group || "Dados a informar")}</small></span><span class="ip-disclosure">${icon("down")}</span></summary><div class="ip-complement-content">${e.kind === "CORRETIVO" ? `<label>Tipo de corretivo<select data-entry-field="correctiveType" data-entry="${e.id}">${options(["Calcário dolomítico", "Calcário não dolomítico", "Não é fonte de CO₂ fóssil"], e.correctiveType || p?.group)}</select></label>` : p?.npk ? `<p>Composição de referência do produto selecionado.</p><dl class="ip-npk">${["N", "P₂O₅", "K₂O"].map((n, i) => `<div><dt>${n}</dt><dd>${p.npk[i]}%</dd></div>`).join("")}</dl>` : `<label>Observações da composição<input data-entry-field="compositionNote" data-entry="${e.id}" value="${esc(e.compositionNote)}" placeholder="Descreva a composição conhecida" /></label>`}</div></details>`;
}
function metalFields(e, open = false) {
  const r = reference(e), manual = !!e.manualMetals;
  return `<details class="ip-complement" ${open || e.metalExpanded ? "open" : ""}><summary><span><strong>Teores de metais</strong><small>${manual ? "Valores manuais" : r ? "Referência do produto · ICV Calc" : "Sem referência para este produto"}</small></span><span class="ip-disclosure">${icon("down")}</span></summary><div class="ip-complement-content"><div class="ip-metal-heading"><p>${manual ? "Informe os teores da análise." : r ? `Referência de ${esc(r.rotulo)} · ${r.unidade}` : "Não há teores de referência para este produto."}</p>${btn("metal-mode", manual ? "Usar referência" : "Informar manualmente", `data-entry="${e.id}"`)}</div>${manual ? `<div class="ip-metals-fields">${metals.map(m => `<label>${symbol(m)}<input inputmode="decimal" data-metal="${m}" data-entry="${e.id}" value="${esc(e.metals?.[m] ?? r?.valores[m] ?? "")}" placeholder="Teor em mg/kg" /></label>`).join("")}</div>` : r ? `<dl class="ip-metal-values">${metals.map(m => `<div><dt>${symbol(m)}</dt><dd>${esc(r.valores[m] ?? "Sem referência")}</dd></div>`).join("")}</dl><small>Os teores sem referência permanecem pendentes; ausência não equivale a zero.</small>` : ""}</div></details>`;
}
function entryActions(e) {
  const i = stage().entries.indexOf(e);
  return `<div class="ip-entry-actions"><div><span>Posição ${i + 1} de ${stage().entries.length}</span>${stage().entries.length > 1 ? btn("entry-up", `${icon("up")}Subir`, `data-id="${e.id}" ${i === 0 ? "disabled" : ""}`) + btn("entry-down", `${icon("down")}Descer`, `data-id="${e.id}" ${i === stage().entries.length - 1 ? "disabled" : ""}`) : ""}</div>${btn("remove-entry", `${icon("trash")}Remover aplicação`, `data-id="${e.id}"`, "ip-danger")}</div>`;
}
function empty() { return `<div class="ip-empty">${icon("list")}<h4>${stage()?.status === "Não ocorreu" ? "Sem aplicação nesta etapa" : "Adicione o primeiro produto desta etapa"}</h4><p>${stage()?.status === "Não ocorreu" ? "A não ocorrência está declarada. Os dados existentes permanecem na demonstração." : "Escolha o produto e informe a quantidade aplicada."}</p>${stage()?.status !== "Não ocorreu" ? btn("add-entry", `${icon("plus")}Adicionar produto`, "", "mt-primary") : ""}</div>`; }
function footer() { return `<div class="ip-section-footer">${btn("add-entry", `${icon("plus")}Adicionar produto`, "", "mt-primary")}<span>${stage().entries.length} aplicações nesta etapa · ${esc(status(stage()))}</span></div>`; }

function VariantA() {
  return `<div class="ip-variant-a"><div class="ip-section-top"><h3>Etapas agrícolas</h3>${addStage()}</div>${stageTabs()}${stageHeader()}${stage().status === "Não ocorreu" || !stage().entries.length ? empty() : stage().entries.map((e, i) => `<details class="ip-application" ${e.id === entryId ? "open" : ""}><summary><span class="ip-entry-number">${i + 1}</span><span class="ip-application-title"><strong>${esc(productName(e))}</strong><small>${kinds[e.kind]} · ${e.quantity ? `${esc(e.quantity)} ${e.unit}` : "Quantidade a informar"}</small></span><span class="ip-entry-tag ${!e.quantity ? "ip-pending" : ""}">${e.quantity ? "Dose informada" : "Informar dose"}</span>${icon("down")}</summary><div class="ip-application-body">${productFields(e)}${doseFields(e)}<div class="ip-complements">${composition(e)}${metalFields(e)}</div>${entryActions(e)}</div></details>`).join("")}${stage().status !== "Não ocorreu" && stage().entries.length ? footer() : ""}</div>`;
}
function VariantB() {
  const s = stage();
  return `<div class="ip-variant-b"><aside class="ip-table-stages"><div class="ip-section-top"><h3>Etapas agrícolas</h3></div>${stageTabs(true)}${addStage()}</aside><div class="ip-table-main">${stageHeader()}${s.status === "Não ocorreu" || !s.entries.length ? empty() : `<div class="ip-table-scroll"><table class="ip-entries-table"><thead><tr><th>Produto</th><th>Quantidade</th><th>Unidade</th><th><span class="ip-sr">Complementos</span></th></tr></thead><tbody>${s.entries.map(e => `<tr class="${tableDetailId === e.id ? "ip-row-active" : ""}"><td><strong>${esc(productName(e))}</strong><small>${kinds[e.kind]}</small></td><td><input aria-label="Quantidade de ${esc(productName(e))}" data-entry-field="quantity" data-entry="${e.id}" inputmode="decimal" placeholder="Informar" value="${esc(e.quantity)}" /></td><td><select aria-label="Unidade de ${esc(productName(e))}" data-entry-field="unit" data-entry="${e.id}">${options(["kg/ha", "t/ha", "L/ha", "kg", "t", "L"], e.unit)}</select></td><td>${btn("entry", icon("edit"), `data-id="${e.id}" aria-label="Editar complementos de ${esc(productName(e))}" aria-expanded="${tableDetailId === e.id}"`)}</td></tr>${tableDetailId === e.id ? `<tr class="ip-table-detail"><td colspan="4"><div class="ip-detail-heading"><h4>Complementos de ${esc(productName(e))}</h4>${btn("close-detail", "Recolher", "", "mt-text")}</div>${productFields(e)}<div class="ip-complements">${composition(e)}${metalFields(e)}</div>${entryActions(e)}</td></tr>` : ""}`).join("")}</tbody></table></div>`}${s.status !== "Não ocorreu" && s.entries.length ? footer() : ""}</div></div>`;
}
function VariantC() {
  const s = stage(), e = entry();
  return `<div class="ip-variant-c"><div class="ip-guide-top"><label>Etapa agrícola<select id="guided-stage">${stages.map(s => `<option value="${s.id}" ${s.id === activeId ? "selected" : ""}>${esc(s.name)} · ${s.entries.length} aplicações</option>`).join("")}</select></label>${addStage()}</div>${stageHeader()}${s.status === "Não ocorreu" || !e ? empty() : `<div class="ip-guided-layout"><div class="ip-guided-form"><nav class="ip-steps" aria-label="Passos da aplicação">${["Produto", "Quantidade", "Complementos"].map((label, i) => btn("step", `<span>${i + 1}</span>${label}`, `data-step="${i}" aria-current="${step === i ? "step" : "false"}"`)).join("")}</nav><div class="ip-step-content"><h4>${["Qual produto foi aplicado?", "Quanto foi aplicado?", "Confira os complementos"][step]}</h4><p>${["Escolha o tipo de entrada e o produto.", "Use a dose por hectare ou a quantidade total, conforme a unidade.", "A composição e os metais acompanham o produto selecionado."][step]}</p>${step === 0 ? productFields(e) : step === 1 ? `<div class="ip-dose-product"><strong>${esc(productName(e))}</strong><small>${kinds[e.kind]}</small></div>${doseFields(e)}` : `${composition(e, true)}${metalFields(e)}`}</div><div class="ip-step-navigation">${btn("back-step", `${icon("left")}Voltar`, step === 0 ? "disabled" : "")}<span>${step + 1} de 3</span>${btn("next-step", step === 2 ? `${icon("check")}Conferir aplicação` : `Continuar${icon("right")}`, "", "mt-primary")}</div></div><aside class="ip-guided-summary"><div class="ip-detail-heading"><h4>Aplicações da etapa</h4><span>${s.entries.length}</span></div>${s.entries.map((item, i) => btn("entry", `<span class="ip-entry-number">${i + 1}</span><span><strong>${esc(productName(item))}</strong><small>${item.quantity ? `${esc(item.quantity)} ${item.unit}` : "Quantidade a informar"}</small></span>`, `data-id="${item.id}" aria-current="${e.id === item.id ? "true" : "false"}"`, "ip-summary-entry")).join("")}${btn("add-entry", `${icon("plus")}Adicionar produto`, "", "ip-add-product")}${entryActions(e)}</aside></div>`}</div>`;
}

function shell(content) {
  return `<div class="mt-app"><a class="mt-skip" href="#insumos">Ir para os insumos</a><header class="mt-header"><div class="mt-header-inner"><button class="mt-brand" data-shell aria-label="Agricycle, Meu trabalho"><img src="${logo}" alt="Agricycle" /></button><nav aria-label="Navegação principal"><button data-shell>Meu trabalho</button><button data-shell>Cálculos anteriores</button></nav><div class="mt-account"><span><strong>Assistente técnico</strong><small>Ambiente de demonstração</small></span><button data-shell>Sair</button></div></div></header><main class="mt-workspace" id="mt-conteudo"><nav class="mt-crumbs" aria-label="Localização"><button data-shell>Meu trabalho</button><span>/</span><button data-shell>Projeto agrícola</button><span>/</span><button data-shell>Fazenda</button><span>/</span><span>Safra 2026</span></nav><section class="ip-shell-inventory"><header class="mt-inventory-heading"><div><h1>Safra 2026</h1><div class="mt-inventory-title-meta"><span>Fazenda</span><h2>Revisão 1 · <span>Rascunho</span></h2></div></div><button data-shell>Inventários da Fazenda</button></header><section class="mt-cycle-editor"><header class="mt-cycle-head"><div class="mt-cycle-identity"><h2>Milho · safra 2026</h2><div class="mt-cycle-meta"><small>Ciclo 1 · Rascunho</small></div></div><div class="mt-actions"><button data-shell>Cálculos deste Ciclo</button><button data-shell>Voltar aos Ciclos</button></div></header><div class="mt-cycle-savebar"><p>Prévia local</p><button class="mt-text" data-action="to-guide">Ir ao percurso</button></div><div class="mt-cycle-layout"><div class="mt-cycle-guide" id="percurso"><nav aria-label="Preenchimento do Ciclo"><div class="mt-factor-heading"><p>Percurso do Ciclo</p></div>${["Perfil produtivo", "Insumos agrícolas", "Parâmetros ambientais", "Revisão e conclusão"].map((n, i) => `<button ${i === 1 ? 'aria-current="step"' : ""} data-shell><span>${String(i + 1).padStart(2, "0")}</span><strong>${n}</strong></button>`).join("")}</nav><details class="mt-cycle-scope"><summary>Contexto do Ciclo</summary><p>Milho · 10 ha · Safra 2026</p></details></div><div class="mt-cycle-content"><div class="mt-cycle-screen-head"><div><div class="mt-factor-heading"><h2>Organize o manejo do Ciclo</h2></div></div><span>2 de 4</span></div><nav class="mt-cycle-manejo" aria-label="Manejo do Ciclo"><button aria-current="page" data-shell>Etapas agrícolas</button><button data-shell>Queima de biomassa</button></nav><section class="mt-environment-reference"><p class="ip-shell-ph">pH 5,138425063505867 · Referência regional</p></section><section id="insumos" class="ip-prototype" data-variant="${variant}" aria-label="Protótipo de insumos agrícolas">${content}</section><div class="mt-cycle-navigation"><button class="mt-text" data-shell>Voltar</button><button class="mt-primary" data-shell>Salvar e continuar</button></div></div></div></section></section></main></div>`;
}
function render() {
  const content = !stages.length ? `<div class="ip-section-top"><h3>Etapas agrícolas</h3>${addStage()}</div><div class="ip-empty"><h4>Seu manejo começa pela primeira etapa.</h4><p>Adicione uma etapa para registrar os produtos aplicados.</p></div>` : ({ A: VariantA, B: VariantB, C: VariantC }[variant])();
  root.innerHTML = shell(content) + `<aside class="ip-switcher" aria-label="Comparar protótipos"><div class="ip-switcher-info"><strong>Protótipos de insumos</strong><small>Dados de demonstração · sem salvar no sistema</small></div><div class="ip-switcher-variants">${Object.entries(variants).map(([id, [name]]) => btn("variant", `<span>${id}</span>${name}`, `data-variant="${id}" aria-pressed="${variant === id}"`)).join("")}</div><div class="ip-switcher-nav">${btn("previous-variant", icon("left"), 'aria-label="Protótipo anterior"')}${btn("next-variant", icon("right"), 'aria-label="Próximo protótipo"')}${btn("reset", "Reiniciar", "", "ip-reset")}${btn("state", "Dados", 'aria-label="Ver dados da demonstração"')}</div></aside>${notice ? `<div class="ip-toast" role="status">${esc(notice)}${undo ? btn("undo", "Desfazer") : ""}${btn("dismiss", "Fechar")}</div>` : ""}${showState ? `<details open class="ip-state"><summary>Dados locais da demonstração ${btn("state", "Fechar")}</summary><pre>${esc(JSON.stringify({ variant, activeId, stages }, null, 2))}</pre></details>` : ""}`;
}
function move(list, index, delta) { const target = index + delta; if (target < 0 || target >= list.length) return; [list[index], list[target]] = [list[target], list[index]]; }
root.addEventListener("click", event => {
  const target = event.target.closest("[data-action], [data-shell]"); if (!target) return;
  if (target.hasAttribute("data-shell")) { notice = "Esta comparação altera somente os insumos. A navegação ao redor está preservada."; render(); return; }
  const action = target.dataset.action, s = stage();
  if (action === "variant") { setVariant(target.dataset.variant); return; }
  if (["previous-variant", "next-variant"].includes(action)) { const keys = Object.keys(variants); setVariant(keys[(keys.indexOf(variant) + (action === "next-variant" ? 1 : 2)) % 3]); return; }
  if (action === "stage") { activeId = target.dataset.id; entryId = stage().entries[0]?.id; step = 0; }
  if (action === "entry") { entryId = target.dataset.id; if (variant === "B") tableDetailId = tableDetailId === entryId ? null : entryId; step = 0; }
  if (action === "close-detail") tableDetailId = null;
  if (action === "toggle-add") showAdd = !showAdd;
  if (action === "add-stage") { const type = document.getElementById("new-stage-type").value; const added = { id: crypto.randomUUID(), name: type, type, status: "Informado", entries: [] }; stages.push(added); activeId = added.id; showAdd = false; }
  if (action === "add-entry") { const kind = ({ "Correção do solo": "CORRETIVO", "Plantio / semeadura": "SEMENTE", "Irrigação": "AGUA", "Defensivos agrícolas": "DEFENSIVO", "Colheita": "OPERACAO", "Transporte interno": "OPERACAO" })[s.type] || "FERTILIZANTE_MINERAL"; const added = { id: crypto.randomUUID(), kind, product: "", quantity: "", unit: "kg/ha" }; s.entries.push(added); entryId = added.id; tableDetailId = added.id; step = 0; }
  if (["remove-entry", "remove-stage"].includes(action)) { undo = structuredClone({ stages, activeId, entryId }); if (action === "remove-stage") { stages = stages.filter(item => item.id !== s.id); activeId = stages[0]?.id; entryId = stages[0]?.entries[0]?.id; notice = "Etapa removida da demonstração."; } else { s.entries = s.entries.filter(e => e.id !== target.dataset.id); entryId = s.entries[0]?.id; notice = "Aplicação removida da demonstração."; } }
  if (action === "undo" && undo) { ({ stages, activeId, entryId } = undo); undo = null; notice = "Remoção desfeita."; }
  if (["entry-up", "entry-down"].includes(action)) move(s.entries, s.entries.findIndex(e => e.id === target.dataset.id), action === "entry-up" ? -1 : 1);
  if (["stage-up", "stage-down"].includes(action)) move(stages, stages.indexOf(s), action === "stage-up" ? -1 : 1);
  if (action === "step") step = Number(target.dataset.step);
  if (action === "back-step") step = Math.max(0, step - 1);
  if (action === "next-step") { if (step < 2) step++; else { notice = entry()?.quantity ? "Aplicação conferida nesta demonstração. Você pode incluir outro produto." : "Informe a quantidade para completar esta aplicação."; if (!entry()?.quantity) step = 1; } }
  if (action === "metal-mode") { const e = s.entries.find(e => e.id === target.dataset.entry); e.manualMetals = !e.manualMetals; e.metalExpanded = true; }
  if (action === "reset") { stages = initial(); tableDetailId = null; activeId = "base"; entryId = "uan-entry"; step = 0; notice = "Dados de demonstração restaurados."; undo = null; }
  if (action === "dismiss") { notice = ""; undo = null; }
  if (action === "state") showState = !showState;
  if (action === "to-guide") { document.getElementById("percurso").scrollIntoView({ behavior: "smooth", block: "center" }); return; }
  render();
});
root.addEventListener("input", event => {
  const t = event.target, e = stage()?.entries.find(e => e.id === t.dataset.entry);
  if (e && t.dataset.entryField && t.tagName === "INPUT") e[t.dataset.entryField] = t.value;
  if (e && t.dataset.entryField === "quantity") {
    const badge = root.querySelector(".ip-stage-heading .ip-status");
    if (badge) { badge.textContent = status(stage()); badge.classList.toggle("ip-pending", pending(stage()) > 0); }
    const summary = root.querySelector(".ip-section-footer > span");
    if (summary) summary.textContent = `${stage().entries.length} aplicações nesta etapa · ${status(stage())}`;
  }
  if (e && t.dataset.metal) { e.metals ||= {}; e.metals[t.dataset.metal] = t.value; }
  if (t.dataset.stageField && t.tagName === "INPUT") stage()[t.dataset.stageField] = t.value;
});
root.addEventListener("change", event => {
  const t = event.target;
  if (t.id === "guided-stage") { activeId = t.value; entryId = stage().entries[0]?.id; step = 0; render(); return; }
  if (t.dataset.stageField && t.tagName === "SELECT") { stage()[t.dataset.stageField] = t.value; render(); }
  if (t.dataset.entryField && t.tagName === "SELECT") { const e = stage().entries.find(e => e.id === t.dataset.entry); e[t.dataset.entryField] = t.value; if (["kind", "product"].includes(t.dataset.entryField)) { if (t.dataset.entryField === "kind") e.product = ""; e.manualMetals = false; e.metals = {}; } render(); }
});
document.addEventListener("keydown", event => { if (event.altKey || event.ctrlKey || event.metaKey || event.target.closest("input, textarea, select, [contenteditable]")) return; if (event.key === "ArrowLeft" || event.key === "ArrowRight") { event.preventDefault(); const keys = Object.keys(variants); setVariant(keys[(keys.indexOf(variant) + (event.key === "ArrowRight" ? 1 : 2)) % 3]); } });
window.addEventListener("popstate", () => { variant = new URLSearchParams(location.search).get("variant")?.toUpperCase() || "A"; if (!variants[variant]) variant = "A"; render(); });
if (import.meta.env.DEV) render(); else root.textContent = "Este protótipo está disponível apenas no ambiente local de desenvolvimento.";
