/* PROTÓTIPO DESCARTÁVEL. Sem API, sem localStorage, sem integração com a aplicação. */
const variants = ["A", "B", "C"];
const variantNames = { A: "Área de trabalho", B: "Navegação lateral", C: "Percurso guiado" };
const rationales = {
  A: "Abas horizontais, ação principal junto do estado vazio e contexto da Fazenda na lateral. Conserva a familiaridade da página atual com uma hierarquia mais clara.",
  B: "Áreas do Inventário em uma navegação lateral e Ciclos em uma lista de trabalho. Favorece a alternância entre seções e a operação com vários Ciclos.",
  C: "Preparação, preenchimento e revisão aparecem como um percurso. O próximo passo ganha destaque; a lista de Ciclos continua ao lado. Favorece quem está começando."
};
const tabs = { overview: "Visão geral", context: "Escopo e contexto", cycles: "Ciclos produtivos", results: "Resultados", exports: "Exportações" };
const paths = {
  arrow: '<path d="M4 12h15m-6-6 6 6-6 6"/>', back: '<path d="M20 12H5m6-6-6 6 6 6"/>', chevron: '<path d="m9 5 7 7-7 7"/>',
  plus: '<path d="M12 5v14M5 12h14"/>', more: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
  book: '<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 3v18m3-12h5m-5 4h5"/>',
  field: '<path d="M4 20V7l8-4 8 4v13H4Z"/><path d="M8 20V9m4 11V7m4 13V9"/>',
  overview: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
  context: '<path d="m3 6 6-3 6 3 6-3v15l-6 3-6-3-6 3V6Zm6-3v15m6-12v15"/>',
  cycles: '<path d="M6 5h11l-2-2m3 16H7l2 2M4 8a8 8 0 0 0 0 8m16-8a8 8 0 0 1 0 8"/>',
  results: '<path d="M4 3v17h17M9 16V9m5 7V5m5 11v-4"/>', exports: '<path d="M12 3v12m-4-4 4 4 4-4M4 16v5h16v-5"/>',
  check: '<path d="m5 12 4 4L19 6"/>', history: '<path d="M3 11a9 9 0 1 1 3 8M3 4v7h7m2-4v6l4 2"/>', shield: '<path d="m12 3 8 3v6c0 5-8 9-8 9s-8-4-8-9V6l8-3Z"/><path d="m8 12 3 3 5-5"/>'
};
const icon = name => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] || paths.book}</svg>`;
const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char]));
const requested = new URLSearchParams(location.search).get("variant")?.toUpperCase();
const state = { variant: variants.includes(requested) ? requested : "A", tab: "cycles", scenario: "empty", cycles: [], revision: 1, officialResult: false };
const sampleCycles = () => [
  { id: 1, name: "Soja · Safra de verão", culture: "Soja", start: "2026-01-01", end: "2026-05-31", resume: "Insumos agrícolas", detail: "Perfil produtivo preenchido; falta detalhar o manejo." },
  { id: 2, name: "Milho · Segunda safra", culture: "Milho", start: "2026-06-01", end: "2026-12-31", resume: "Parâmetros ambientais", detail: "Confira os parâmetros e as pendências antes de concluir." }
];
const date = value => value.split("-").reverse().join("/");
const newButton = (label = "Iniciar Ciclo", className = "primary") => `<button class="${className}" data-action="new">${icon("plus")}${label}</button>`;
function breadcrumbs() { return `<nav class="breadcrumbs" aria-label="Localização"><button data-action="home">Meu trabalho</button>${icon("chevron")}<button data-action="project">Frontend teste</button>${icon("chevron")}<button data-action="farm">Casa amarela</button>${icon("chevron")}<span>Frontend teste</span></nav>`; }
function menu() { return `<details class="actions-menu"><summary aria-label="Ações do Inventário">${icon("more")}</summary><div><button data-action="history">Histórico de Revisões</button><button data-action="archive">Arquivar Inventário</button><button data-action="discard">Descartar rascunho</button></div></details>`; }
function heading() { return `<header class="page-heading"><div><h1>Frontend teste</h1><div class="title-meta"><span>Fazenda Casa amarela</span><span aria-hidden="true">·</span><span>Revisão 1</span><span class="badge">Rascunho</span></div></div><div class="page-actions"><button data-action="farm" aria-label="Inventários da Fazenda">${icon("back")}Inventários da Fazenda</button>${menu()}</div></header>`; }
function navigation(className = "tabs") { return `<nav class="${className}" aria-label="Áreas do Inventário">${Object.entries(tabs).map(([key, label]) => `<button data-tab="${key}" ${state.tab === key ? 'aria-current="page"' : ""}>${className === "side-nav" ? icon(key) : ""}${label}</button>`).join("")}</nav>`; }
function cycleList(compact = false) { return `<div class="cycle-list">${state.cycles.map(cycle => `<article class="cycle-row"><div class="cycle-mark">${icon("field")}</div><div><h3>${escapeHtml(cycle.name)}</h3><p>${date(cycle.start)} a ${date(cycle.end)}</p><p>Retomar em ${escapeHtml(cycle.resume)}</p>${compact ? "" : '<span class="badge">Rascunho</span>'}</div><button data-action="edit" data-id="${cycle.id}" aria-label="Retomar ${escapeHtml(cycle.name)}">Retomar ${icon("arrow")}</button></article>`).join("")}</div>`; }
function contextNote() { return `<aside class="context-note"><h3>Neste Inventário</h3><dl><div><dt>Fazenda</dt><dd>Casa amarela</dd></div><div><dt>Período de avaliação</dt><dd>01 jan a 31 dez de 2026</dd></div><div><dt>Organização territorial</dt><dd>Sem Talhões</dd></div><div><dt>Responsável</dt><dd>Gabriel · Assistente técnico</dd></div></dl><div class="revision-note"><strong class="small">Sem resultado oficial</strong><p>Conclua os Ciclos e confira as pendências antes de finalizar a Revisão.</p><button class="text-button" data-action="finalize">Conferir finalização ${icon("arrow")}</button></div></aside>`; }
function emptyWorkspace() { return `<div class="paper empty-workspace"><div class="empty-symbol">${icon("book")}</div><h3>Um Ciclo por cultura.<br>Todo o manejo no mesmo lugar.</h3><p>Comece pela cultura e pelo período. Depois, complete os dados aos poucos e retome de onde parou.</p>${newButton("Iniciar primeiro Ciclo")}<div class="process-hint"><span>Perfil produtivo</span>${icon("chevron")}<span>Insumos</span>${icon("chevron")}<span>Parâmetros</span>${icon("chevron")}<span>Revisão e conclusão</span></div></div>`; }
function cycleHeading(showPrimary = true) { return `<div class="section-heading"><div><h2>Ciclos produtivos${state.cycles.length ? ` <span class="muted small">(${state.cycles.length})</span>` : ""}</h2><p>Cada cultura tem seu próprio período e preenchimento.</p></div>${state.cycles.length && showPrimary ? newButton() : '<button class="text-button" data-action="preview">Ver prévia ' + icon("arrow") + '</button>'}</div>`; }
function otherSection() {
  const sections = {
    overview: `<h2>O trabalho desta Revisão</h2><p>Organize os Ciclos da Fazenda, confira seus resultados e finalize quando as pendências estiverem resolvidas.</p><dl class="facts"><div><dt>Fazenda</dt><dd>Casa amarela</dd></div><div><dt>Período</dt><dd>01/01/2026 a 31/12/2026</dd></div><div><dt>Ciclos em preenchimento</dt><dd>${state.cycles.length ? `${state.cycles.length} em rascunho` : "Nenhum Ciclo iniciado"}</dd></div><div><dt>Resultado oficial</dt><dd>Ainda não disponível</dd></div></dl><button class="primary" data-tab="cycles">Ir para Ciclos produtivos ${icon("arrow")}</button>`,
    context: `<h2>Escopo e contexto</h2><p>O contexto da Fazenda e as referências ambientais ficam preservados nesta Revisão.</p><dl class="facts"><div><dt>Período de avaliação</dt><dd>01/01/2026 a 31/12/2026</dd></div><div><dt>Organização territorial</dt><dd>Sem Talhões</dd></div><div><dt>Região de exemplo</dt><dd>Nordeste Mato-grossense</dd></div><div><dt>Condição climática</dt><dd>Quente (Warm)</dd></div></dl><p class="plain-notice">Nesta exploração, os valores são demonstrativos. O fluxo de edição do contexto continua fora deste protótipo.</p>`,
    results: `<h2>Prévia da Revisão</h2><p>${state.cycles.length ? "Os Ciclos desta demonstração estão em rascunho. Seus resultados ainda não estão disponíveis." : "Comece um Ciclo para preencher os dados que alimentarão os resultados desta Revisão."}</p><p class="plain-notice">Ainda não há resultado oficial. A prévia e o resultado oficial são etapas diferentes.</p><button data-tab="cycles">Voltar aos Ciclos ${icon("arrow")}</button>`,
    exports: `<h2>Preparação de entrega</h2><p>A geração de arquivos de exportação ainda não está disponível no percurso atual.</p><p>Os metadados e a qualidade da entrega pertencem à Revisão. A navegação desta demonstração não gera arquivos.</p><button data-tab="results">Consultar resultados ${icon("arrow")}</button>`
  };
  return `<section class="paper generic-section">${sections[state.tab]}</section>`;
}
function VariantA() { return `${breadcrumbs()}${heading()}${navigation()}${state.tab === "cycles" ? `<div class="workspace-grid"><section>${cycleHeading()}${state.cycles.length ? cycleList() + '<p class="list-foot">Preenchimento e conclusão são etapas independentes de cada Ciclo.</p>' : emptyWorkspace()}</section>${contextNote()}</div>` : otherSection()}`; }
function VariantB() { return `${breadcrumbs()}<div class="side-layout"><aside class="inventory-sidebar"><div class="sidebar-id"><strong>Casa amarela</strong><span>Inventário · Revisão 1</span></div>${navigation("side-nav")}<div class="sidebar-foot"><span class="badge">Rascunho</span><p>Sem resultado oficial</p><button class="text-button" data-action="history">${icon("history")}Histórico de Revisões</button></div></aside><div class="side-content">${heading()}${state.tab === "cycles" ? `<section><div class="section-heading"><div><h2>Ciclos produtivos</h2><p>${state.cycles.length ? `${state.cycles.length} Ciclos em preenchimento` : "Uma cultura, um período, um Ciclo."}</p></div>${newButton()}</div>${state.cycles.length ? cycleList() : `<div class="table-frame"><div class="table-labels"><span>Cultura e Ciclo</span><span>Período</span><span>Situação</span></div><div class="empty-table"><div class="empty-symbol">${icon("field")}</div><h3>A primeira cultura começa aqui.</h3><p>Use “Iniciar Ciclo” para registrar a produção desta Fazenda. Você pode completar os dados em várias sessões.</p></div></div>`}<div class="quiet-review"><div><strong>Revisão em preenchimento</strong><p>Conclua os Ciclos antes de finalizar o Inventário.</p></div><button class="text-button" data-action="preview">Ver prévia ${icon("arrow")}</button></div></section>` : `<div style="margin-top:30px">${otherSection()}</div>`}</div></div>`; }
function journey() { return `<nav class="journey" aria-label="Percurso do Inventário"><button data-tab="context" ${state.tab === "context" ? 'aria-current="page"' : ""}><span class="step-index complete">${icon("check")}</span><span><strong>Preparar contexto</strong><small>Escopo da Revisão</small></span></button><button data-tab="cycles" ${state.tab === "cycles" ? 'aria-current="page"' : ""}><span class="step-index">2</span><span><strong>Preencher Ciclos</strong><small>Produção e manejo</small></span></button><button data-tab="results" ${state.tab === "results" ? 'aria-current="page"' : ""}><span class="step-index">3</span><span><strong>Revisar resultados</strong><small>Conferir e finalizar</small></span></button></nav><nav class="guide-utils" aria-label="Consultas do Inventário"><button class="text-button" data-tab="overview" ${state.tab === "overview" ? 'aria-current="page"' : ""}>Visão geral</button><button class="text-button" data-tab="exports" ${state.tab === "exports" ? 'aria-current="page"' : ""}>Exportações</button></nav>`; }
function VariantC() { return `${breadcrumbs()}${heading()}${journey()}${state.tab === "cycles" ? `<div class="guide-grid"><section class="guide-callout"><h2>${state.cycles.length ? "Retome o trabalho de onde parou." : "Comece pela primeira cultura."}</h2><p>${state.cycles.length ? "Cada Ciclo guarda seu próprio preenchimento. Escolha o que deseja continuar e confira o que ainda falta." : "A Revisão já tem seu contexto. Agora, reúna a produção e o manejo em um Ciclo para cada cultura."}</p>${state.cycles.length ? `<button class="inverse" data-action="edit" data-id="${state.cycles[0].id}">Retomar ${escapeHtml(state.cycles[0].culture)} ${icon("arrow")}</button>` : newButton("Iniciar primeiro Ciclo", "inverse")}<div class="callout-foot">${icon("shield")}Você pode preencher em várias sessões.</div></section><section class="guide-ledger"><div class="section-heading"><h2>Ciclos desta Revisão${state.cycles.length ? ` (${state.cycles.length})` : ""}</h2>${state.cycles.length ? newButton("Adicionar", "text-button") : ""}</div>${state.cycles.length ? cycleList(true) : `<div class="ledger-empty"><h3>Ainda não há Ciclos.</h3><p>O preenchimento de cada um reúne quatro partes:</p><ol class="cycle-outline"><li><div>Perfil produtivo<small>Cultura, período, área e produção</small></div></li><li><div>Insumos agrícolas<small>Aplicações e manejo da cultura</small></div></li><li><div>Parâmetros ambientais<small>Dados específicos da produção</small></div></li><li><div>Revisão e conclusão<small>Conferência antes dos cálculos</small></div></li></ol></div>`}</section></div><div class="guide-bottom"><div><strong class="small">Revisão 1 · Rascunho</strong><p>O resultado oficial será preservado após a finalização.</p></div><button class="text-button" data-action="finalize">Conferir finalização ${icon("arrow")}</button></div>` : otherSection()}`; }
function render() {
  const main = document.querySelector("main");
  main.className = `layout-${state.variant.toLowerCase()}`;
  main.innerHTML = ({ A: VariantA, B: VariantB, C: VariantC })[state.variant]();
  document.querySelector("#variant").value = state.variant;
  document.querySelector("#scenario").value = state.scenario === "empty" ? "empty" : "filled";
  document.querySelector("#design-rationale").textContent = rationales[state.variant];
  const visibleState = { proposta: `${state.variant} · ${variantNames[state.variant]}`, pergunta: "Como organizar a página do Inventário?", seção: tabs[state.tab], cenário: state.scenario, revisão: state.revision, situação: "RASCUNHO", resultadoOficial: state.officialResult, ciclos: state.cycles, persistência: "Nenhuma; recarregar limpa a demonstração." };
  document.querySelector("#prototype-state").textContent = JSON.stringify(visibleState, null, 2);
  console.info("Estado do protótipo AgriCycle", visibleState);
  document.title = `AgriCycle · ${state.variant} · ${variantNames[state.variant]} (protótipo)`;
}
function chooseVariant(variant) {
  state.variant = variant;
  const url = new URL(location.href); url.searchParams.set("variant", variant); history.replaceState({}, "", url);
  render();
}
function cycleVariant(direction) { chooseVariant(variants[(variants.indexOf(state.variant) + direction + variants.length) % variants.length]); }
document.querySelector("#previous-variant").addEventListener("click", () => cycleVariant(-1));
document.querySelector("#next-variant").addEventListener("click", () => cycleVariant(1));
document.querySelector("#variant").addEventListener("change", event => chooseVariant(event.target.value));
document.querySelector("#scenario").addEventListener("change", event => { state.scenario = event.target.value; state.cycles = state.scenario === "empty" ? [] : sampleCycles(); render(); });
document.addEventListener("keydown", event => {
  if (document.querySelector("dialog").open || event.target.closest("input, textarea, select, [contenteditable]")) return;
  if (event.key === "ArrowLeft" || event.key === "ArrowRight") { event.preventDefault(); cycleVariant(event.key === "ArrowLeft" ? -1 : 1); }
});
const dialog = document.querySelector("#prototype-dialog");
function showDialog(title, body) {
  document.querySelector("#dialog-content").innerHTML = `<h2 id="dialog-title">${title}</h2>${body}`;
  dialog.showModal();
}
function message(title, body) { showDialog(title, `${body}<div class="dialog-actions"><button data-action="close">Voltar à demonstração</button></div>`); }
function editCycle(id) {
  const cycle = state.cycles.find(item => item.id === id);
  showDialog(cycle ? "Retomar preenchimento" : "Iniciar Ciclo", `<p>Exemplo interativo do perfil produtivo. Os dados ficam somente nesta demonstração.</p><form id="cycle-form" data-id="${cycle?.id || ""}"><label>Nome do Ciclo<input name="name" required maxlength="100" value="${escapeHtml(cycle?.name || "")}" placeholder="Ex.: Soja · Safra de verão"></label><label>Cultura<select name="culture"><option ${cycle?.culture === "Soja" ? "selected" : ""}>Soja</option><option ${cycle?.culture === "Milho" ? "selected" : ""}>Milho</option><option ${cycle?.culture === "Algodão" ? "selected" : ""}>Algodão</option></select></label><div class="date-pair"><label>Data inicial<input name="start" type="date" required min="2026-01-01" max="2026-12-31" value="${cycle?.start || "2026-01-01"}"></label><label>Data final<input name="end" type="date" required min="2026-01-01" max="2026-12-31" value="${cycle?.end || "2026-12-31"}"></label></div><div class="dialog-actions"><button type="button" data-action="close">Cancelar</button><button class="primary">${cycle ? "Atualizar exemplo" : "Adicionar à demonstração"}</button></div></form>`);
}
document.addEventListener("submit", event => {
  if (event.target.id !== "cycle-form") return;
  event.preventDefault();
  const form = event.target, values = Object.fromEntries(new FormData(form));
  const id = Number(form.dataset.id) || Date.now();
  const cycle = { id, name: values.name, culture: values.culture, start: values.start, end: values.end, resume: "Perfil produtivo", detail: "Exemplo criado nesta sessão." };
  state.cycles = state.cycles.some(item => item.id === id) ? state.cycles.map(item => item.id === id ? cycle : item) : [...state.cycles, cycle];
  state.scenario = "edited"; state.tab = "cycles"; dialog.close(); render();
});
document.addEventListener("click", event => {
  const target = event.target.closest("[data-tab], [data-action]");
  if (!target) return;
  if (target.dataset.tab) { state.tab = target.dataset.tab; render(); document.querySelector(`[data-tab="${state.tab}"]`)?.focus({ preventScroll: true }); return; }
  const action = target.dataset.action;
  if (action === "close") return dialog.close();
  if (action === "new" || action === "edit") return editCycle(Number(target.dataset.id));
  if (action === "preview") { state.tab = "results"; return render(); }
  if (action === "history") return message("Histórico de Revisões", '<p>Esta demonstração tem uma única Revisão.</p><ul><li><strong>Revisão 1 · Rascunho atual</strong><br>01/01/2026 a 31/12/2026</li></ul>');
  if (action === "finalize") return message("Conferir finalização", `<p>Este Inventário ainda não tem resultado oficial.</p><ul><li>${state.cycles.length ? `${state.cycles.length} Ciclos de exemplo ainda em rascunho.` : "Inicie e preencha ao menos um Ciclo."}</li><li>Conclua os Ciclos e confira as pendências da Revisão.</li><li>Na aplicação, a finalização preserva o resultado oficial.</li></ul><p>Nenhuma finalização é executada nesta demonstração.</p>`);
  if (action === "archive" || action === "discard") return message(action === "archive" ? "Arquivar Inventário" : "Descartar rascunho", '<p>A ação fica agrupada no menu para liberar espaço para o preenchimento dos Ciclos.</p><p>Este protótipo apenas demonstra sua localização. Nenhum Inventário ou rascunho será alterado.</p>');
  const titles = { home: "Meu trabalho", project: "Projeto Frontend teste", farm: "Inventários da Fazenda", previous: "Cálculos anteriores", session: "Sessão de demonstração" };
  message(titles[action] || "Demonstração", '<p>Este é o limite da exploração da página do Inventário. Use as áreas e os Ciclos de exemplo para comparar os três layouts.</p>');
});
render();
