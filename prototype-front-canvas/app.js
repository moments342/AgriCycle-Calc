const variants = {
  A: "Jornada guiada",
  B: "Central de talhões",
  C: "Mesa de inventário",
};

const steps = [
  { key: "project", label: "Projeto", eyebrow: "Configuração" },
  { key: "property", label: "Propriedade", eyebrow: "Contexto territorial" },
  { key: "plots", label: "Talhões", eyebrow: "Escopo" },
  { key: "system", label: "Sistema produtivo", eyebrow: "Caracterização" },
  { key: "production", label: "Produção e área", eyebrow: "Dados de atividade" },
  { key: "inputs", label: "Insumos agrícolas", eyebrow: "Entradas" },
  { key: "operations", label: "Operações agrícolas", eyebrow: "Mecanização" },
  { key: "parameters", label: "Parâmetros ambientais", eyebrow: "Fatores" },
  { key: "quality", label: "Qualidade dos dados", eyebrow: "Revisão" },
  { key: "results", label: "Resultados", eyebrow: "Inventário" },
  { key: "export", label: "Exportação LCI", eyebrow: "Entrega" },
];

const plots = [
  { id: "A01", name: "Talhão A01", crop: "Soja", season: "Verão", area: 42, progress: 86, status: "Revisar", tone: "warning" },
  { id: "B02", name: "Talhão B02", crop: "Milho", season: "Safrinha", area: 58, progress: 100, status: "Pronto", tone: "success" },
  { id: "C03", name: "Talhão C03", crop: "Braquiária", season: "Cobertura", area: 24, progress: 64, status: "Em curso", tone: "neutral" },
  { id: "D04", name: "Talhão D04", crop: "Sorgo", season: "Verão", area: 31, progress: 42, status: "Incompleto", tone: "danger" },
];

const stageRows = [
  ["Correção do solo", "2", "Completo"],
  ["Preparo do solo", "0", "Não aplicável"],
  ["Plantio / semeadura", "2", "Completo"],
  ["Fertilização de base", "3", "Revisar"],
  ["Fertilização de cobertura", "1", "Completo"],
  ["Irrigação", "1", "Completo"],
  ["Defensivos agrícolas", "4", "Completo"],
  ["Colheita", "0", "Pendente"],
];

const screenCopy = {
  project: ["Dê forma ao inventário", "Defina período, responsável e unidade funcional antes de abrir o trabalho de campo."],
  property: ["Onde este inventário acontece?", "Cadastre o contexto territorial e revise os parâmetros sugeridos para a área."],
  plots: ["Escolha a área que será avaliada", "Trabalhe com a propriedade inteira ou selecione os talhões que entram no inventário."],
  system: ["Caracterize o sistema produtivo", "As culturas e práticas podem variar entre os talhões selecionados."],
  production: ["Informe produção e área", "Conecte área avaliada, produtividade, produção e matéria seca."],
  inputs: ["Registre o que entrou no campo", "Organize insumos por etapa agrícola e acompanhe o que precisa de revisão."],
  operations: ["Descreva como o campo foi operado", "Escolha o nível de detalhe adequado para cada operação agrícola."],
  parameters: ["Revise os parâmetros ambientais", "Valores sugeridos e manuais permanecem visíveis com suas fontes."],
  quality: ["Feche as lacunas antes de calcular", "A matriz mostra bloqueios, avisos e a cobertura de cada talhão."],
  results: ["Leia o inventário do detalhe ao todo", "Compare talhões e abra a contribuição de cada fluxo no ICV consolidado."],
  export: ["Entregue um resultado rastreável", "Exporte relatório, ICV ou dados por talhão com escopo e metodologia."],
};

const initialParams = new URLSearchParams(window.location.search);
const initialVariant = variants[initialParams.get("variant")] ? initialParams.get("variant") : "A";
const initialScreen = steps.some((step) => step.key === initialParams.get("screen"))
  ? initialParams.get("screen")
  : "project";

const state = {
  variant: initialVariant,
  screen: initialScreen,
  scope: "plots",
  activePlot: "A01",
  selectedPlots: new Set(["A01", "B02"]),
};

const app = document.querySelector("#app");

function icon(name, size = 18) {
  const paths = {
    leaf: '<path d="M5 21c7 0 12-4 14-16C9 5 5 9 5 16c0 1.5.4 3 1 4"/><path d="M4 21c3-5 7-8 12-10"/>',
    map: '<path d="m3 6 5-3 8 3 5-3v15l-5 3-8-3-5 3z"/><path d="M8 3v15M16 6v15"/>',
    building: '<path d="M3 21h18M6 21V5l6-3 6 3v16M9 9h.01M9 13h.01M9 17h.01M15 9h.01M15 13h.01M15 17h.01"/>',
    check: '<path d="m5 12 4 4L19 6"/>',
    alert: '<path d="M12 9v4M12 17h.01"/><path d="M10.3 3.7 2.2 18a2 2 0 0 0 1.7 3h16.2a2 2 0 0 0 1.7-3L13.7 3.7a2 2 0 0 0-3.4 0Z"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    back: '<path d="M19 12H5M11 18l-6-6 6-6"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
    filter: '<path d="M4 5h16M7 12h10M10 19h4"/>',
    chart: '<path d="M4 19V9M10 19V5M16 19v-7M22 19V2"/>',
    file: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h6"/>',
    layers: '<path d="m12 2 9 5-9 5-9-5z"/><path d="m3 12 9 5 9-5M3 17l9 5 9-5"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-2.8 2.8-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.6v.2h-4V21a1.7 1.7 0 0 0-1-1.6 1.7 1.7 0 0 0-1.9.3l-.1.1L4.2 17l.1-.1a1.7 1.7 0 0 0 .3-1.9A1.7 1.7 0 0 0 3 14H2.8v-4H3a1.7 1.7 0 0 0 1.6-1 1.7 1.7 0 0 0-.3-1.9L4.2 7 7 4.2l.1.1A1.7 1.7 0 0 0 9 4.6a1.7 1.7 0 0 0 1-1.6v-.2h4V3a1.7 1.7 0 0 0 1 1.6 1.7 1.7 0 0 0 1.9-.3l.1-.1L19.8 7l-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.6 1h.2v4H21a1.7 1.7 0 0 0-1.6 1Z"/>',
    more: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
  };
  return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] ?? paths.leaf}</svg>`;
}

function stepIndex(key = state.screen) {
  return steps.findIndex((step) => step.key === key);
}

function activePlot() {
  return plots.find((plot) => plot.id === state.activePlot) ?? plots[0];
}

function statusBadge(label, tone = "neutral") {
  const iconName = tone === "success" ? "check" : tone === "warning" || tone === "danger" ? "alert" : "layers";
  return `<span class="badge badge-${tone}">${icon(iconName, 13)}${label}</span>`;
}

function progressBar(value, compact = false) {
  return `<div class="progress ${compact ? "progress-compact" : ""}" aria-label="${value}% concluído"><span style="width:${value}%"></span></div>`;
}

function field(label, value, helper = "", wide = false) {
  return `<label class="field ${wide ? "field-wide" : ""}"><span>${label}</span><input value="${value}" />${helper ? `<small>${helper}</small>` : ""}</label>`;
}

function selectField(label, value, options, wide = false) {
  return `<label class="field ${wide ? "field-wide" : ""}"><span>${label}</span><select>${options.map((option) => `<option ${option === value ? "selected" : ""}>${option}</option>`).join("")}</select></label>`;
}

function button(label, options = {}) {
  const { tone = "primary", go, action, iconName, disabled = false } = options;
  const attrs = [
    go ? `data-go="${go}"` : "",
    action ? `data-action="${action}"` : "",
    disabled ? "disabled" : "",
  ].filter(Boolean).join(" ");
  return `<button class="button button-${tone}" ${attrs}>${iconName ? icon(iconName, 16) : ""}${label}</button>`;
}

function updateUrl() {
  const params = new URLSearchParams(window.location.search);
  params.set("variant", state.variant);
  params.set("screen", state.screen);
  history.replaceState(null, "", `${window.location.pathname}?${params.toString()}`);
}

function setScreen(screen) {
  if (!steps.some((step) => step.key === screen)) return;
  state.screen = screen;
  updateUrl();
  render();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function cycleVariant(direction) {
  const keys = Object.keys(variants);
  const current = keys.indexOf(state.variant);
  state.variant = keys[(current + direction + keys.length) % keys.length];
  updateUrl();
  render();
}

function showToast(message) {
  const region = document.querySelector("#toast-region");
  region.innerHTML = `<div class="toast">${icon("check", 17)}${message}</div>`;
  window.setTimeout(() => {
    region.innerHTML = "";
  }, 2400);
}

function brandMark(light = false) {
  return `<div class="brand ${light ? "brand-light" : ""}">
    <span class="brand-mark">${icon("leaf", 22)}</span>
    <span><strong>agricycle</strong><small>Inventário agrícola</small></span>
  </div>`;
}

function globalHeader({ dark = false, compact = false } = {}) {
  return `<header class="global-header ${dark ? "global-header-dark" : ""} ${compact ? "global-header-compact" : ""}">
    ${brandMark(dark)}
    <div class="project-chip">
      <span class="project-chip-dot"></span>
      <span><small>Projeto ativo</small><strong>Soja — Safra 2026</strong></span>
    </div>
    <div class="header-actions">
      <button class="icon-button" data-action="fake-search" aria-label="Buscar">${icon("search")}</button>
      <button class="profile-button"><span>MA</span><span><strong>Marina Alves</strong><small>Responsável técnica</small></span></button>
    </div>
  </header>`;
}

function guidedStepper() {
  const current = stepIndex();
  return `<nav class="guided-stepper" aria-label="Etapas do inventário">
    <div class="stepper-heading"><small>PROGRESSO DO PROJETO</small><strong>7 de 11 seções</strong>${progressBar(64, true)}</div>
    ${steps.map((step, index) => {
      const status = index < current ? "done" : index === current ? "active" : "future";
      return `<button class="guided-step guided-step-${status}" data-go="${step.key}">
        <span class="step-number">${status === "done" ? icon("check", 14) : String(index + 1).padStart(2, "0")}</span>
        <span><small>${step.eyebrow}</small><strong>${step.label}</strong></span>
      </button>`;
    }).join("")}
    <div class="stepper-save"><span class="save-pulse"></span><span><strong>Rascunho salvo</strong><small>agora mesmo</small></span></div>
  </nav>`;
}

function guidedContext() {
  const plot = activePlot();
  return `<aside class="guided-context">
    <div class="context-card context-project">
      <div class="context-card-head"><span>ESCOPO ATUAL</span>${icon("more")}</div>
      <strong>${state.scope === "plots" ? `${state.selectedPlots.size} talhões selecionados` : "Propriedade total"}</strong>
      <p>Fazenda Horizonte · Campo Novo do Parecis, MT</p>
      <div class="context-stat-row"><span>Área avaliada</span><strong>${state.scope === "plots" ? "100 ha" : "245 ha"}</strong></div>
      <div class="context-stat-row"><span>Safra</span><strong>2025/26</strong></div>
    </div>
    <div class="context-card">
      <div class="context-card-head"><span>TALHÃO EM FOCO</span>${statusBadge(plot.status, plot.tone)}</div>
      <div class="mini-plot"><span class="mini-plot-shape"></span><div><strong>${plot.name}</strong><small>${plot.crop} · ${plot.area} ha</small></div></div>
      ${progressBar(plot.progress)}
      <small>${plot.progress}% dos dados preenchidos</small>
    </div>
    <div class="context-card context-help">
      <span class="help-icon">?</span>
      <strong>O que estamos avaliando?</strong>
      <p>Este protótipo testa se um fluxo guiado reduz a complexidade sem esconder o contexto dos talhões.</p>
    </div>
  </aside>`;
}

function screenHeader() {
  const [title, subtitle] = screenCopy[state.screen];
  const index = stepIndex();
  return `<div class="screen-header">
    <div><span class="eyebrow">${String(index + 1).padStart(2, "0")} · ${steps[index].eyebrow}</span><h1>${title}</h1><p>${subtitle}</p></div>
    <div class="screen-header-actions">
      ${index > 0 ? button("Voltar", { tone: "ghost", go: steps[index - 1].key, iconName: "back" }) : ""}
      ${index < steps.length - 1 ? button("Salvar e continuar", { go: steps[index + 1].key, iconName: "arrow" }) : button("Concluir protótipo", { action: "fake-complete", iconName: "check" })}
    </div>
  </div>`;
}

function scopeCards() {
  return `<div class="scope-grid">
    <button class="scope-card ${state.scope === "property" ? "selected" : ""}" data-action="scope-property">
      <span class="scope-icon">${icon("building", 24)}</span><span><strong>Propriedade total</strong><small>Um único conjunto de dados para toda a área produtiva.</small></span><span class="radio-dot"></span>
    </button>
    <button class="scope-card ${state.scope === "plots" ? "selected" : ""}" data-action="scope-plots">
      <span class="scope-icon">${icon("map", 24)}</span><span><strong>Talhões selecionados</strong><small>Dados, qualidade e resultados separados por área.</small></span><span class="radio-dot"></span>
    </button>
  </div>`;
}

function plotCards({ selectable = true, compact = false } = {}) {
  return `<div class="plot-grid ${compact ? "plot-grid-compact" : ""}">${plots.map((plot) => {
    const selected = state.selectedPlots.has(plot.id);
    return `<article class="plot-card ${state.activePlot === plot.id ? "active" : ""}" data-plot="${plot.id}">
      <div class="plot-card-map plot-${plot.id.toLowerCase()}"><span>${plot.id}</span>${selectable ? `<button class="plot-check ${selected ? "checked" : ""}" data-toggle-plot="${plot.id}" aria-label="Selecionar ${plot.name}">${selected ? icon("check", 14) : ""}</button>` : ""}</div>
      <div class="plot-card-content">
        <div class="plot-card-title"><div><strong>${plot.name}</strong><small>${plot.crop} · ${plot.season}</small></div>${statusBadge(plot.status, plot.tone)}</div>
        <div class="plot-card-meta"><span><small>ÁREA</small><strong>${plot.area} ha</strong></span><span><small>COBERTURA</small><strong>${plot.progress}%</strong></span></div>
        ${progressBar(plot.progress, true)}
      </div>
    </article>`;
  }).join("")}</div>`;
}

function mapPanel() {
  return `<div class="map-panel">
    <div class="map-toolbar"><div class="search-box">${icon("search", 16)}<span>Buscar talhão</span></div><button class="icon-button">${icon("layers")}</button><button class="icon-button">${icon("filter")}</button></div>
    <div class="map-art">
      <span class="map-road road-one"></span><span class="map-road road-two"></span><span class="map-river"></span>
      <button class="field-shape field-a ${state.selectedPlots.has("A01") ? "selected" : ""}" data-plot="A01"><span>A01</span><small>42 ha</small></button>
      <button class="field-shape field-b ${state.selectedPlots.has("B02") ? "selected" : ""}" data-plot="B02"><span>B02</span><small>58 ha</small></button>
      <button class="field-shape field-c ${state.selectedPlots.has("C03") ? "selected" : ""}" data-plot="C03"><span>C03</span><small>24 ha</small></button>
      <button class="field-shape field-d ${state.selectedPlots.has("D04") ? "selected" : ""}" data-plot="D04"><span>D04</span><small>31 ha</small></button>
      <div class="map-legend"><span><i class="legend-selected"></i>No inventário</span><span><i class="legend-pending"></i>Fora do escopo</span></div>
    </div>
  </div>`;
}

function guidedProject() {
  return `<div class="content-stack">
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("file")}</span><span><h2>Identificação do projeto</h2><p>Informações que acompanham o inventário até a exportação.</p></span></div>${statusBadge("Rascunho", "neutral")}</div>
      <div class="form-grid">
        ${field("Nome do inventário", "Soja — Safra 2026", "", true)}
        ${field("Empresa / organização", "Grupo Horizonte")}
        ${field("Responsável técnico", "Marina Alves")}
        ${selectField("Safra / ano-base", "2025/26", ["2025/26", "2024/25", "2023/24"])}
        ${selectField("Unidade funcional", "1 kg de produto colhido", ["1 kg de produto colhido", "1 ha cultivado", "Safra total"])}
      </div>
    </section>
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("layers")}</span><span><h2>Como deseja organizar o inventário?</h2><p>A escolha pode ser revisada antes do cálculo.</p></span></div></div>
      ${scopeCards()}
    </section>
  </div>`;
}

function guidedProperty() {
  return `<div class="content-stack">
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("building")}</span><span><h2>Propriedade e localização</h2><p>Contexto compartilhado pelo escopo avaliado.</p></span></div>${statusBadge("Localização encontrada", "success")}</div>
      <div class="form-grid">
        ${field("Nome da propriedade", "Fazenda Horizonte", "", true)}
        ${selectField("País", "Brasil", ["Brasil"])}
        ${selectField("Estado / UF", "Mato Grosso", ["Mato Grosso", "Mato Grosso do Sul", "Goiás"])}
        ${field("Município", "Campo Novo do Parecis")}
        ${selectField("Unidade territorial", "Parecis", ["Parecis", "Dourados", "Centro-Sul MS"])}
      </div>
    </section>
    <section class="split-surface">
      <div class="surface map-mini-surface"><div class="fake-location-map"><span class="location-ring"></span><span class="location-pin">${icon("map", 18)}</span></div><div class="map-caption"><strong>12°34' S · 57°52' O</strong><small>Coordenadas aproximadas da sede</small></div></div>
      <div class="surface">
        <div class="section-title"><div><span class="section-icon">${icon("settings")}</span><span><h2>Parâmetros sugeridos</h2><p>Revisáveis mais adiante.</p></span></div></div>
        <div class="parameter-list"><span><small>Condição climática</small><strong>Warm</strong></span><span><small>Ecozona</small><strong>Tropical moist</strong></span><span><small>Precipitação</small><strong>1.820 mm</strong></span><span><small>Erodibilidade K</small><strong>0,027</strong></span></div>
      </div>
    </section>
  </div>`;
}

function guidedPlots() {
  return `<div class="content-stack">
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("map")}</span><span><h2>Selecione os talhões do inventário</h2><p>${state.selectedPlots.size} selecionados · ${[...state.selectedPlots].reduce((sum, id) => sum + plots.find((plot) => plot.id === id).area, 0)} ha no escopo</p></span></div>${button("Adicionar talhão", { tone: "secondary", action: "fake-add-plot", iconName: "plus" })}</div>
      ${plotCards()}
    </section>
  </div>`;
}

function plotNavigationStrip() {
  const current = activePlot();
  const plotSteps = steps.slice(3, 9);
  return `<div class="plot-workspace-header">
    <div class="plot-identity"><span class="plot-symbol">${current.id}</span><span><small>TALHÃO EM FOCO</small><strong>${current.name}</strong><em>${current.crop} · ${current.area} ha</em></span></div>
    <div class="plot-tabs">${plotSteps.map((step) => `<button class="${state.screen === step.key ? "active" : ""}" data-go="${step.key}">${step.label}</button>`).join("")}</div>
  </div>`;
}

function guidedSystem() {
  return `<div class="content-stack">${plotNavigationStrip()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("leaf")}</span><span><h2>Culturas e sucessão</h2><p>Organize o sistema produtivo do período avaliado.</p></span></div></div>
      <div class="crop-cycle">
        <article class="crop-card crop-primary"><small>CULTURA DE VERÃO</small><strong>Soja</strong><span>Produto: grãos</span><button data-action="fake-edit">Editar</button></article>
        <span class="cycle-arrow">${icon("arrow")}</span>
        <article class="crop-card"><small>CULTURA DE INVERNO</small><strong>Milho safrinha</strong><span>Produto: grãos</span><button data-action="fake-edit">Editar</button></article>
        <span class="cycle-arrow">${icon("arrow")}</span>
        <article class="crop-card crop-muted"><small>COBERTURA</small><strong>Braquiária</strong><span>Sem produto colhido</span><button data-action="fake-edit">Editar</button></article>
      </div>
      <div class="form-grid form-grid-spaced">
        ${selectField("Sistema", "Sequeiro", ["Sequeiro", "Irrigado"])}
        ${selectField("Preparo do solo", "Plantio direto", ["Plantio direto", "Convencional", "Mínimo"])}
        ${selectField("Sistema de plantio", "Semeadura mecanizada", ["Semeadura mecanizada", "Manual"])}
        ${selectField("Manejo de resíduos", "Mantidos no campo", ["Mantidos no campo", "Removidos", "Queimados"])}
      </div>
    </section>
  </div>`;
}

function guidedProduction() {
  return `<div class="content-stack">${plotNavigationStrip()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("chart")}</span><span><h2>Produção e área do ${activePlot().name}</h2><p>Os totais são calculados apenas como demonstração visual.</p></span></div>${statusBadge("Dados coerentes", "success")}</div>
      <div class="metric-input-grid">
        <label><span>Área avaliada</span><strong>42</strong><em>ha</em></label>
        <label><span>Produtividade</span><strong>3.500</strong><em>kg/ha</em></label>
        <label class="calculated"><span>Produção total</span><strong>147.000</strong><em>kg</em><small>calculado</small></label>
        <label><span>Umidade</span><strong>13</strong><em>%</em></label>
      </div>
      <div class="inline-callout">${icon("leaf")}<span><strong>Matéria seca estimada: 127.890 kg</strong><small>O valor pode ser substituído na edição avançada.</small></span><button data-action="fake-edit">Revisar cálculo</button></div>
    </section>
  </div>`;
}

function guidedInputs() {
  return `<div class="content-stack">${plotNavigationStrip()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("layers")}</span><span><h2>Insumos por etapa agrícola</h2><p>13 registros no ${activePlot().name} · 1 requer revisão.</p></span></div>${button("Adicionar insumo", { action: "fake-add-input", iconName: "plus" })}</div>
      <div class="stage-table">
        <div class="stage-row stage-head"><span>Etapa</span><span>Registros</span><span>Status</span><span></span></div>
        ${stageRows.map(([stage, count, status]) => {
          const tone = status === "Completo" ? "success" : status === "Revisar" || status === "Pendente" ? "warning" : "neutral";
          return `<button class="stage-row" data-action="fake-open-stage"><span><i class="stage-dot"></i>${stage}</span><strong>${count}</strong>${statusBadge(status, tone)}<span>${icon("arrow", 16)}</span></button>`;
        }).join("")}
      </div>
    </section>
  </div>`;
}

function guidedOperations() {
  return `<div class="content-stack">${plotNavigationStrip()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("settings")}</span><span><h2>Operações agrícolas</h2><p>Escolha o nível de detalhe por operação.</p></span></div>${button("Adicionar operação", { action: "fake-add-operation", iconName: "plus" })}</div>
      <div class="tier-grid">
        <article><span class="tier-number">01</span><small>OPERAÇÃO INVENTARIADA</small><h3>Tier 1</h3><p>Selecione uma operação pronta e informe a área.</p><strong>4 operações</strong></article>
        <article class="tier-featured"><span class="tier-number">02</span><small>COMBUSTÍVEL INFORMADO</small><h3>Tier 2</h3><p>Informe consumo, unidade e fração de biodiesel.</p><strong>3 operações</strong></article>
        <article><span class="tier-number">03</span><small>MÁQUINA DETALHADA</small><h3>Tier 3</h3><p>Detalhe máquina, implemento e rendimento.</p><strong>2 operações</strong></article>
      </div>
      <div class="operation-line"><span class="operation-icon">PL</span><span><strong>Pulverização</strong><small>Tier 2 · Diesel 3 L/ha · 42 ha</small></span>${statusBadge("Completo", "success")}<button class="icon-button">${icon("more")}</button></div>
    </section>
  </div>`;
}

function guidedParameters() {
  const parameters = [
    ["Condição climática", "Warm", "Regional", "Confirmado"],
    ["Precipitação anual", "1.820 mm", "Regional", "Confirmado"],
    ["Carbono no solo", "1,7%", "Análise laboratorial", "Confirmado"],
    ["Erodibilidade K", "0,027", "Manual", "Justificar"],
    ["pH do solo", "5,8", "Análise laboratorial", "Confirmado"],
  ];
  return `<div class="content-stack">${plotNavigationStrip()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("settings")}</span><span><h2>Parâmetros ambientais</h2><p>Origem e nível de confiança permanecem visíveis.</p></span></div>${button("Editar parâmetros", { tone: "secondary", action: "fake-edit", iconName: "settings" })}</div>
      <div class="data-table">
        <div class="data-row data-head"><span>Parâmetro</span><span>Valor</span><span>Origem</span><span>Qualidade</span></div>
        ${parameters.map(([name, value, source, quality]) => `<div class="data-row"><strong>${name}</strong><span>${value}</span><span>${source}</span>${statusBadge(quality, quality === "Justificar" ? "warning" : "success")}</div>`).join("")}
      </div>
    </section>
  </div>`;
}

function coverageMatrix() {
  const columns = ["Sistema", "Produção", "Insumos", "Operações", "Parâmetros"];
  return `<div class="coverage-matrix">
    <div class="coverage-row coverage-head"><span>Talhão</span>${columns.map((column) => `<span>${column}</span>`).join("")}<span>Status</span></div>
    ${plots.map((plot, plotIndex) => `<div class="coverage-row">
      <span><i class="plot-tiny plot-${plot.id.toLowerCase()}"></i><strong>${plot.id}</strong><small>${plot.crop}</small></span>
      ${columns.map((_, columnIndex) => {
        const incomplete = plotIndex === 0 && columnIndex === 3 || plotIndex === 2 && columnIndex > 2 || plotIndex === 3 && columnIndex > 1;
        return `<button class="coverage-cell ${incomplete ? "cell-warning" : "cell-done"}" data-action="fake-cell">${incomplete ? icon("alert", 15) : icon("check", 15)}</button>`;
      }).join("")}
      ${statusBadge(plot.status, plot.tone)}
    </div>`).join("")}
  </div>`;
}

function guidedQuality() {
  return `<div class="content-stack">${plotNavigationStrip()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("check")}</span><span><h2>Qualidade e cobertura</h2><p>2 bloqueios e 3 avisos em quatro talhões.</p></span></div><div class="quality-score"><strong>82</strong><span>/100<small>qualidade geral</small></span></div></div>
      ${coverageMatrix()}
    </section>
    <section class="surface pending-list">
      <div class="pending-row"><span class="pending-severity severity-high">!</span><span><strong>Fonte da pulverização ausente</strong><small>Talhão A01 · Operações agrícolas</small></span>${button("Resolver", { tone: "secondary", action: "fake-resolve" })}</div>
      <div class="pending-row"><span class="pending-severity severity-medium">!</span><span><strong>Fator K manual sem justificativa</strong><small>Talhão A01 · Parâmetros ambientais</small></span>${button("Revisar", { tone: "ghost", action: "fake-resolve" })}</div>
    </section>
  </div>`;
}

function resultTable() {
  const rows = [
    ["N₂O", "BR-Calc", "Ar", "12,40", "0,0035"],
    ["NH₃", "BR-Calc", "Ar", "8,72", "0,0025"],
    ["CO₂ fóssil", "Operações", "Ar", "94,10", "0,0269"],
    ["Diesel (BX)", "Operações", "Tecnossistema", "18,60", "0,0053"],
    ["Ureia", "Insumos", "Tecnossistema", "121,00", "0,0346"],
    ["Glyphosate", "Insumos", "Tecnossistema", "2,40", "0,0007"],
  ];
  return `<div class="result-table"><div class="result-row result-head"><span>Fluxo / processo</span><span>Origem</span><span>Compartimento</span><span>kg/ha</span><span>kg/kg</span></div>${rows.map((row) => `<button class="result-row" data-action="fake-result-detail">${row.map((cell, index) => index === 0 ? `<strong>${cell}</strong>` : `<span>${cell}</span>`).join("")}</button>`).join("")}</div>`;
}

function guidedResults() {
  return `<div class="content-stack">
    <section class="result-hero">
      <div><span class="eyebrow">INVENTÁRIO CALCULADO · 100 HA</span><h2>Soja — Safra 2026</h2><p>Último cálculo hoje, 10:42 · 2 talhões no escopo</p></div>
      <div class="result-view-toggle"><button class="active">Por hectare</button><button>Por kg</button><button>Safra total</button></div>
    </section>
    <div class="metric-grid">
      <article><small>PRODUÇÃO TOTAL</small><strong>350.000 <em>kg</em></strong><span>3.500 kg/ha</span></article>
      <article><small>ÁREA AVALIADA</small><strong>100 <em>ha</em></strong><span>41% da propriedade</span></article>
      <article class="metric-accent"><small>QUALIDADE GERAL</small><strong>82 <em>/100</em></strong><span>2 avisos aceitos</span></article>
    </div>
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("chart")}</span><span><h2>ICV consolidado</h2><p>Abra qualquer linha para rastrear a contribuição por talhão.</p></span></div>${button("Comparar talhões", { tone: "secondary", action: "fake-compare", iconName: "layers" })}</div>
      ${resultTable()}
    </section>
  </div>`;
}

function guidedExport() {
  return `<div class="content-stack">
    <section class="export-hero"><span class="export-illustration">${icon("file", 42)}</span><div><span class="eyebrow">INVENTÁRIO PRONTO</span><h2>Escolha como compartilhar o resultado</h2><p>Todos os formatos incluem escopo, período, metodologia e rastreabilidade das fontes.</p></div></section>
    <div class="export-grid">
      <article><span>${icon("file", 26)}</span><small>RELATÓRIO</small><h3>PDF estruturado</h3><p>Resumo executivo, metodologia, qualidade e resultados detalhados.</p>${button("Gerar PDF", { action: "fake-export", iconName: "arrow" })}</article>
      <article class="export-featured"><span>${icon("layers", 26)}</span><small>INTERCÂMBIO</small><h3>ICV consolidado</h3><p>Fluxos normalizados, compartimentos e origens para uso técnico.</p>${button("Exportar ICV", { action: "fake-export", iconName: "arrow" })}</article>
      <article><span>${icon("map", 26)}</span><small>DETALHAMENTO</small><h3>Dados por talhão</h3><p>Planilha com entradas, operações, pendências e resultados individuais.</p>${button("Exportar dados", { action: "fake-export", iconName: "arrow" })}</article>
    </div>
  </div>`;
}

function guidedBody() {
  const bodies = {
    project: guidedProject,
    property: guidedProperty,
    plots: guidedPlots,
    system: guidedSystem,
    production: guidedProduction,
    inputs: guidedInputs,
    operations: guidedOperations,
    parameters: guidedParameters,
    quality: guidedQuality,
    results: guidedResults,
    export: guidedExport,
  };
  return bodies[state.screen]();
}

function VariantA() {
  return `<div class="variant variant-a">
    ${globalHeader()}
    <div class="guided-layout">
      ${guidedStepper()}
      <main class="guided-main">${screenHeader()}${guidedBody()}</main>
      ${guidedContext()}
    </div>
  </div>`;
}

function commandRail() {
  return `<aside class="command-rail">
    ${brandMark(true)}
    <nav class="command-nav">
      <button data-go="project" class="${["project","property"].includes(state.screen) ? "active" : ""}">${icon("file")}<span>Projeto</span></button>
      <button data-go="plots" class="${["plots","system","production","inputs","operations","parameters"].includes(state.screen) ? "active" : ""}">${icon("map")}<span>Talhões</span><em>4</em></button>
      <button data-go="quality" class="${state.screen === "quality" ? "active" : ""}">${icon("check")}<span>Qualidade</span><em class="alert-count">2</em></button>
      <button data-go="results" class="${state.screen === "results" ? "active" : ""}">${icon("chart")}<span>Resultados</span></button>
      <button data-go="export" class="${state.screen === "export" ? "active" : ""}">${icon("file")}<span>Exportar</span></button>
    </nav>
    <div class="rail-footer"><button>${icon("settings")}<span>Configurações</span></button><div class="rail-profile"><span>MA</span><div><strong>Marina</strong><small>Responsável</small></div></div></div>
  </aside>`;
}

function commandTopbar() {
  return `<header class="command-topbar">
    <div><small>FAZENDA HORIZONTE / SAFRA 2025–26</small><strong>${screenCopy[state.screen][0]}</strong></div>
    <div class="command-top-actions"><div class="command-search">${icon("search", 16)}<span>Buscar no inventário…</span><kbd>⌘ K</kbd></div>${button("Ação rápida", { action: "fake-quick", iconName: "plus" })}</div>
  </header>`;
}

function plotListRail() {
  return `<div class="plot-list-rail">
    <div class="plot-list-title"><span><small>PORTFÓLIO</small><strong>Talhões</strong></span><button class="icon-button">${icon("filter")}</button></div>
    ${plots.map((plot) => `<button class="plot-list-item ${plot.id === state.activePlot ? "active" : ""}" data-plot="${plot.id}" data-go="${state.screen === "plots" ? "system" : state.screen}">
      <i class="plot-list-shape plot-${plot.id.toLowerCase()}"></i><span><strong>${plot.id}</strong><small>${plot.crop} · ${plot.area} ha</small>${progressBar(plot.progress, true)}</span><em>${plot.progress}%</em>
    </button>`).join("")}
    <button class="add-plot-row" data-action="fake-add-plot">${icon("plus", 15)}Adicionar talhão</button>
  </div>`;
}

function commandPlots() {
  return `<div class="command-dashboard">
    <section class="command-map">${mapPanel()}</section>
    <aside class="command-summary">
      <div class="summary-title"><span><small>ESCOPO DO INVENTÁRIO</small><strong>${state.selectedPlots.size} talhões selecionados</strong></span>${statusBadge("100 ha", "success")}</div>
      <div class="scope-stats"><span><strong>4</strong><small>talhões</small></span><span><strong>2</strong><small>culturas</small></span><span><strong>82%</strong><small>cobertura</small></span></div>
      <div class="summary-list">${plots.map((plot) => `<button data-plot="${plot.id}" data-go="system"><i class="plot-tiny plot-${plot.id.toLowerCase()}"></i><span><strong>${plot.name}</strong><small>${plot.crop} · ${plot.area} ha</small></span>${statusBadge(plot.status, plot.tone)}</button>`).join("")}</div>
      ${button("Trabalhar nos selecionados", { go: "system", iconName: "arrow" })}
    </aside>
  </div>`;
}

function commandSectionContent() {
  const plot = activePlot();
  const sectionMap = {
    system: {
      title: "Sistema produtivo",
      caption: "Três ciclos no período",
      content: `<div class="command-cycle"><span><i>01</i><small>VERÃO</small><strong>Soja</strong><em>Grãos</em></span><b></b><span><i>02</i><small>SAFRINHA</small><strong>Milho</strong><em>Grãos</em></span><b></b><span><i>03</i><small>COBERTURA</small><strong>Braquiária</strong><em>Sem colheita</em></span></div>`,
    },
    production: {
      title: "Produção e área",
      caption: "Período 2025–26",
      content: `<div class="command-metrics"><span><small>ÁREA</small><strong>${plot.area}</strong><em>ha</em></span><span><small>PRODUTIVIDADE</small><strong>3.500</strong><em>kg/ha</em></span><span><small>PRODUÇÃO</small><strong>147.000</strong><em>kg</em></span><span><small>UMIDADE</small><strong>13</strong><em>%</em></span></div>`,
    },
    inputs: {
      title: "Insumos agrícolas",
      caption: "13 registros por etapa",
      content: `<div class="command-stage-bars">${stageRows.slice(0, 6).map(([stage, count, status], index) => `<button data-action="fake-open-stage"><span><i style="width:${28 + index * 9}%"></i></span><strong>${stage}</strong><em>${count}</em>${status === "Revisar" ? statusBadge("Revisar", "warning") : ""}</button>`).join("")}</div>`,
    },
    operations: {
      title: "Operações agrícolas",
      caption: "9 operações em três níveis",
      content: `<div class="command-tiers"><article><small>TIER 1</small><strong>4</strong><span>Inventariadas</span></article><article class="active"><small>TIER 2</small><strong>3</strong><span>Combustível</span></article><article><small>TIER 3</small><strong>2</strong><span>Máquinas</span></article></div>`,
    },
    parameters: {
      title: "Parâmetros ambientais",
      caption: "4 regionais · 2 manuais",
      content: `<div class="command-parameters"><span><small>Climate condition</small><strong>Warm</strong><em>Regional</em></span><span><small>Precipitation</small><strong>1.820 mm</strong><em>Regional</em></span><span><small>Soil pH</small><strong>5,8</strong><em>Laboratório</em></span><span class="warning"><small>K erodibility</small><strong>0,027</strong><em>Justificar</em></span></div>`,
    },
  };
  const section = sectionMap[state.screen] ?? sectionMap.system;
  return `<div class="command-workspace">
    ${plotListRail()}
    <main class="command-workspace-main">
      <div class="command-plot-head"><div><span class="plot-code">${plot.id}</span><span><small>${plot.crop.toUpperCase()} · ${plot.area} HA</small><h1>${section.title}</h1><p>${section.caption}</p></span></div><div>${statusBadge(plot.status, plot.tone)}${button("Editar seção", { tone: "secondary", action: "fake-edit" })}</div></div>
      <div class="command-section-tabs">${steps.slice(3, 9).map((step) => `<button class="${state.screen === step.key ? "active" : ""}" data-go="${step.key}">${step.label}</button>`).join("")}</div>
      <section class="command-data-card">${section.content}</section>
      <section class="command-timeline"><div class="timeline-head"><strong>Atividade recente</strong><button>Ver histórico</button></div><span><i></i><div><strong>Marina atualizou esta seção</strong><small>Hoje, 09:46</small></div></span><span><i></i><div><strong>Dados copiados do Talhão B02</strong><small>Ontem, 16:20</small></div></span></section>
    </main>
    <aside class="command-inspector">
      <div class="inspector-score"><span class="score-ring"><strong>${plot.progress}</strong><small>%</small></span><div><small>COBERTURA</small><strong>${plot.status}</strong><span>Dados preenchidos</span></div></div>
      <div class="inspector-section"><small>PRÓXIMA AÇÃO</small><strong>${plot.progress === 100 ? "Revisar inventário" : "Completar dados"}</strong><p>Há ${plot.progress === 100 ? "0" : "2"} itens que merecem atenção neste talhão.</p>${button(plot.progress === 100 ? "Abrir qualidade" : "Ver pendências", { go: "quality", tone: "secondary", iconName: "arrow" })}</div>
      <div class="inspector-section"><small>OUTROS TALHÕES</small>${plots.filter((item) => item.id !== plot.id).slice(0, 3).map((item) => `<button class="inspector-plot" data-plot="${item.id}"><i class="plot-tiny plot-${item.id.toLowerCase()}"></i><span><strong>${item.id}</strong><small>${item.crop}</small></span><em>${item.progress}%</em></button>`).join("")}</div>
    </aside>
  </div>`;
}

function commandQuality() {
  return `<div class="command-wide-page"><div class="command-page-head"><div><span class="eyebrow">CENTRO DE QUALIDADE</span><h1>Cobertura do inventário</h1><p>Veja primeiro onde o trabalho está incompleto; depois entre no detalhe.</p></div><div class="quality-score-large"><strong>82</strong><span>/100<small>Boa</small></span></div></div><section class="dark-matrix">${coverageMatrix()}</section><div class="issue-board"><article><span class="issue-count">2</span><div><small>BLOQUEIOS</small><strong>Impedem o cálculo final</strong></div><button data-action="fake-resolve">Abrir fila</button></article><article><span class="issue-count warning">3</span><div><small>AVISOS</small><strong>Podem ser justificados</strong></div><button data-action="fake-resolve">Revisar</button></article><article><span class="issue-count success">41</span><div><small>CONCLUÍDOS</small><strong>Dados verificados</strong></div><button>Ver amostra</button></article></div></div>`;
}

function commandResults() {
  return `<div class="command-wide-page command-results"><div class="command-page-head"><div><span class="eyebrow">RESULTADOS DO INVENTÁRIO</span><h1>Do território ao fluxo consolidado</h1><p>Selecione um talhão no mapa ou leia o agregado dos 100 hectares.</p></div><div class="result-view-toggle dark"><button class="active">Consolidado</button><button>A01</button><button>B02</button></div></div><div class="result-command-grid"><section class="result-command-chart"><div class="chart-title"><span><small>EMISSÕES POR ORIGEM</small><strong>kg/ha</strong></span><button>${icon("more")}</button></div><div class="bar-chart"><div><span style="height:74%"></span><small>Insumos</small></div><div><span style="height:52%"></span><small>Operações</small></div><div><span style="height:86%"></span><small>Diretas</small></div><div><span style="height:34%"></span><small>Solo</small></div><div><span style="height:26%"></span><small>Água</small></div></div></section><section class="result-command-map">${mapPanel()}</section></div><section class="surface command-result-table"><div class="section-title"><div><span><h2>ICV consolidado</h2><p>Clique em um fluxo para abrir sua origem territorial.</p></span></div>${button("Exportar", { go: "export", tone: "secondary", iconName: "arrow" })}</div>${resultTable()}</section></div>`;
}

function commandFallback() {
  if (state.screen === "project" || state.screen === "property") {
    const nextScreen = state.screen === "project" ? "property" : "plots";
    const nextLabel = state.screen === "project" ? "Continuar para propriedade" : "Continuar para talhões";
    return `<div class="command-onboarding"><div class="onboarding-copy"><span class="eyebrow">${state.screen === "project" ? "NOVO INVENTÁRIO" : "CONTEXTO TERRITORIAL"}</span><h1>${screenCopy[state.screen][0]}</h1><p>${screenCopy[state.screen][1]}</p><div class="onboarding-progress"><span class="active"></span><span class="${state.screen === "property" ? "active" : ""}"></span><span></span></div></div><section class="onboarding-form">${state.screen === "project" ? guidedProject() : guidedProperty()}<div class="onboarding-action">${button(nextLabel, { go: nextScreen, iconName: "arrow" })}</div></section></div>`;
  }
  if (state.screen === "export") return `<div class="command-wide-page">${guidedExport()}</div>`;
  return commandSectionContent();
}

function VariantB() {
  let content;
  if (state.screen === "plots") content = commandPlots();
  else if (state.screen === "quality") content = commandQuality();
  else if (state.screen === "results") content = commandResults();
  else content = commandFallback();
  return `<div class="variant variant-b">${commandRail()}<div class="command-shell">${commandTopbar()}${content}</div></div>`;
}

function matrixTopbar() {
  return `<header class="matrix-topbar">
    ${brandMark()}
    <div class="matrix-project"><small>PROJETO</small><strong>Soja — Safra 2026</strong><span>Fazenda Horizonte · 100 ha</span></div>
    <div class="matrix-actions"><span class="live-status"><i></i>Rascunho salvo</span><button class="icon-button">${icon("search")}</button><button class="icon-button">${icon("more")}</button><span class="avatar">MA</span></div>
  </header>`;
}

function matrixPhaseBar() {
  return `<nav class="matrix-phase-bar">${steps.map((step, index) => `<button class="${state.screen === step.key ? "active" : ""} ${index < stepIndex() ? "done" : ""}" data-go="${step.key}"><span>${index < stepIndex() ? icon("check", 12) : index + 1}</span>${step.label}</button>`).join("")}</nav>`;
}

function matrixInventoryTable() {
  const cols = [
    ["system", "Sistema"],
    ["production", "Produção"],
    ["inputs", "Insumos"],
    ["operations", "Operações"],
    ["parameters", "Parâmetros"],
    ["quality", "Qualidade"],
  ];
  return `<div class="inventory-sheet">
    <div class="sheet-toolbar"><div class="sheet-title"><span class="sheet-icon">${icon("layers")}</span><span><small>PLANILHA DE COBERTURA</small><strong>Inventário por talhão</strong></span></div><div class="sheet-tools"><button>${icon("filter", 15)}Filtrar</button><button>${icon("settings", 15)}Colunas</button><button data-action="fake-add-plot">${icon("plus", 15)}Talhão</button></div></div>
    <div class="sheet-grid sheet-head"><span class="sticky-col">Talhão</span><span>Área</span><span>Cultura</span>${cols.map(([key, label]) => `<button data-go="${key}" class="${state.screen === key ? "active" : ""}">${label}</button>`).join("")}<span>Resultado</span></div>
    ${plots.map((plot, rowIndex) => `<div class="sheet-grid sheet-data-row ${plot.id === state.activePlot ? "selected" : ""}" data-plot="${plot.id}">
      <button class="sticky-col sheet-plot" data-plot="${plot.id}"><i class="plot-tiny plot-${plot.id.toLowerCase()}"></i><span><strong>${plot.id}</strong><small>${plot.name}</small></span></button>
      <span>${plot.area} ha</span><span>${plot.crop}</span>
      ${cols.map(([key], colIndex) => {
        const warning = rowIndex === 0 && colIndex === 3 || rowIndex === 2 && colIndex > 2 || rowIndex === 3 && colIndex > 1;
        const empty = rowIndex === 3 && colIndex > 3;
        return `<button class="sheet-status ${warning ? "warning" : empty ? "empty" : "done"}" data-go="${key}" data-plot="${plot.id}">${empty ? "—" : warning ? icon("alert", 13) + "Revisar" : icon("check", 13) + "Completo"}</button>`;
      }).join("")}
      <button class="sheet-result" data-go="results" data-plot="${plot.id}">${plot.progress === 100 ? "Abrir" : `${plot.progress}%`}${icon("arrow", 13)}</button>
    </div>`).join("")}
    <div class="sheet-grid sheet-total"><span class="sticky-col">TOTAL SELECIONADO</span><span>100 ha</span><span>2 culturas</span><span>4/4</span><span>4/4</span><span>4/4</span><span>3/4</span><span>2/4</span><span>2 avisos</span><button data-go="results">Consolidado ${icon("arrow", 13)}</button></div>
  </div>`;
}

function matrixDetailPanel() {
  const plot = activePlot();
  const [title, subtitle] = screenCopy[state.screen];
  if (state.screen === "project" || state.screen === "property" || state.screen === "plots") {
    return `<aside class="matrix-detail"><div class="detail-handle"></div><div class="detail-head"><span><small>${steps[stepIndex()].eyebrow}</small><h2>${title}</h2><p>${subtitle}</p></span>${statusBadge("Em edição", "neutral")}</div><div class="detail-form">${state.screen === "project" ? `${field("Nome do inventário", "Soja — Safra 2026", "", true)}${selectField("Safra", "2025/26", ["2025/26"], true)}${scopeCards()}` : state.screen === "property" ? `${field("Propriedade", "Fazenda Horizonte", "", true)}${field("Município / UF", "Campo Novo do Parecis · MT", "", true)}${selectField("Unidade territorial", "Parecis", ["Parecis"], true)}` : `<div class="detail-selection"><strong>${state.selectedPlots.size} talhões no escopo</strong><p>A01 e B02 somam 100 hectares avaliados.</p>${button("Editar seleção no mapa", { action: "fake-map", tone: "secondary", iconName: "map" })}</div>`}</div><div class="detail-footer">${button("Continuar", { go: steps[Math.min(stepIndex() + 1, steps.length - 1)].key, iconName: "arrow" })}</div></aside>`;
  }

  if (state.screen === "results") {
    return `<aside class="matrix-detail matrix-result-detail"><div class="detail-handle"></div><div class="detail-head"><span><small>RESULTADO SELECIONADO</small><h2>ICV consolidado</h2><p>100 ha · A01 + B02</p></span>${statusBadge("Calculado", "success")}</div><div class="detail-metrics"><span><small>N₂O</small><strong>12,40</strong><em>kg/ha</em></span><span><small>NH₃</small><strong>8,72</strong><em>kg/ha</em></span><span><small>CO₂ fóssil</small><strong>94,10</strong><em>kg/ha</em></span></div>${resultTable()}<div class="detail-footer">${button("Preparar exportação", { go: "export", iconName: "arrow" })}</div></aside>`;
  }

  if (state.screen === "export") {
    return `<aside class="matrix-detail"><div class="detail-handle"></div><div class="detail-head"><span><small>ENTREGA</small><h2>Exportar inventário</h2><p>Escolha um pacote e confirme o escopo.</p></span>${statusBadge("Pronto", "success")}</div><div class="compact-export-options"><button data-action="fake-export">${icon("file", 22)}<span><strong>Relatório PDF</strong><small>Leitura executiva e técnica</small></span></button><button data-action="fake-export">${icon("layers", 22)}<span><strong>ICV consolidado</strong><small>Fluxos e compartimentos</small></span></button><button data-action="fake-export">${icon("map", 22)}<span><strong>Dados por talhão</strong><small>Entradas e resultados</small></span></button></div></aside>`;
  }

  const detailContent = {
    system: `<div class="detail-stack"><span><small>VERÃO</small><strong>Soja</strong><em>Grãos</em></span><span><small>SAFRINHA</small><strong>Milho</strong><em>Grãos</em></span><span><small>COBERTURA</small><strong>Braquiária</strong><em>Sem colheita</em></span></div>`,
    production: `<div class="detail-metrics"><span><small>ÁREA</small><strong>${plot.area}</strong><em>ha</em></span><span><small>PRODUTIVIDADE</small><strong>3.500</strong><em>kg/ha</em></span><span><small>PRODUÇÃO</small><strong>147.000</strong><em>kg</em></span></div>`,
    inputs: `<div class="detail-stage-list">${stageRows.slice(0, 6).map(([stage, count, status]) => `<button data-action="fake-open-stage"><span><strong>${stage}</strong><small>${status}</small></span><em>${count}</em></button>`).join("")}</div>`,
    operations: `<div class="detail-stack"><span><small>TIER 1</small><strong>4 operações</strong><em>Inventariadas</em></span><span class="highlight"><small>TIER 2</small><strong>3 operações</strong><em>Combustível</em></span><span><small>TIER 3</small><strong>2 operações</strong><em>Máquina detalhada</em></span></div>`,
    parameters: `<div class="detail-parameter-list"><span><small>Climate condition</small><strong>Warm</strong></span><span><small>Precipitation</small><strong>1.820 mm</strong></span><span class="warning"><small>K erodibility</small><strong>0,027 · justificar</strong></span></div>`,
    quality: `<div class="detail-quality"><div class="quality-score-large"><strong>${plot.progress}</strong><span>/100<small>${plot.status}</small></span></div><button data-action="fake-resolve"><i>!</i><span><strong>Fonte da pulverização</strong><small>Operações · bloqueio</small></span>${icon("arrow", 14)}</button><button data-action="fake-resolve"><i>!</i><span><strong>Fator manual</strong><small>Parâmetros · aviso</small></span>${icon("arrow", 14)}</button></div>`,
  };
  return `<aside class="matrix-detail"><div class="detail-handle"></div><div class="detail-head"><span><small>${plot.id} · ${plot.crop.toUpperCase()} · ${plot.area} HA</small><h2>${steps[stepIndex()].label}</h2><p>${subtitle}</p></span>${statusBadge(plot.status, plot.tone)}</div>${detailContent[state.screen]}<div class="detail-footer">${button("Salvar seção", { action: "fake-save", tone: "secondary" })}${button("Próxima etapa", { go: steps[Math.min(stepIndex() + 1, steps.length - 1)].key, iconName: "arrow" })}</div></aside>`;
}

function VariantC() {
  return `<div class="variant variant-c">${matrixTopbar()}${matrixPhaseBar()}<main class="matrix-main"><div class="matrix-summary"><div><span class="eyebrow">MESA DE INVENTÁRIO</span><h1>Veja o todo. Corrija o detalhe.</h1><p>A matriz mantém talhões e etapas visíveis enquanto você trabalha.</p></div><div class="matrix-summary-stats"><span><strong>4</strong><small>talhões</small></span><span><strong>155</strong><small>hectares</small></span><span><strong>82%</strong><small>cobertura</small></span><span class="warning"><strong>2</strong><small>bloqueios</small></span></div></div>${matrixInventoryTable()}</main>${matrixDetailPanel()}</div>`;
}

function prototypeSwitcher() {
  const localOnly = ["localhost", "127.0.0.1"].includes(window.location.hostname) || window.location.protocol === "file:";
  if (!localOnly) return "";
  return `<div class="prototype-switcher" role="group" aria-label="Alternar variação do protótipo">
    <button data-variant-direction="-1" aria-label="Variação anterior">←</button>
    <span><small>PROTÓTIPO · VARIAÇÃO ${state.variant}</small><strong>${variants[state.variant]}</strong></span>
    <button data-variant-direction="1" aria-label="Próxima variação">→</button>
  </div>`;
}

function render() {
  const variantsMap = { A: VariantA, B: VariantB, C: VariantC };
  document.body.dataset.variant = state.variant;
  document.title = `Agricycle · ${variants[state.variant]} · ${steps[stepIndex()].label}`;
  app.innerHTML = `${variantsMap[state.variant]()}${prototypeSwitcher()}`;
  bindEvents();
}

function bindEvents() {
  document.querySelectorAll("[data-go]").forEach((element) => {
    element.addEventListener("click", (event) => {
      const plotId = event.currentTarget.dataset.plot;
      if (plotId) state.activePlot = plotId;
      setScreen(event.currentTarget.dataset.go);
    });
  });

  document.querySelectorAll("[data-plot]:not([data-go])").forEach((element) => {
    element.addEventListener("click", (event) => {
      if (event.target.closest("[data-toggle-plot]")) return;
      state.activePlot = event.currentTarget.dataset.plot;
      if (state.variant === "B" && state.screen === "plots") state.screen = "system";
      updateUrl();
      render();
    });
  });

  document.querySelectorAll("[data-toggle-plot]").forEach((element) => {
    element.addEventListener("click", (event) => {
      event.stopPropagation();
      const id = event.currentTarget.dataset.togglePlot;
      if (state.selectedPlots.has(id)) state.selectedPlots.delete(id);
      else state.selectedPlots.add(id);
      render();
    });
  });

  document.querySelectorAll("[data-variant-direction]").forEach((element) => {
    element.addEventListener("click", () => cycleVariant(Number(element.dataset.variantDirection)));
  });

  document.querySelectorAll("[data-action]").forEach((element) => {
    element.addEventListener("click", () => {
      const action = element.dataset.action;
      if (action === "scope-property") {
        state.scope = "property";
        render();
        return;
      }
      if (action === "scope-plots") {
        state.scope = "plots";
        render();
        return;
      }
      const messages = {
        "fake-add-plot": "Demonstração: abrir cadastro de novo talhão",
        "fake-add-input": "Demonstração: abrir formulário de insumo",
        "fake-add-operation": "Demonstração: escolher Tier da operação",
        "fake-open-stage": "Demonstração: abrir registros desta etapa",
        "fake-edit": "Demonstração: habilitar edição",
        "fake-resolve": "Demonstração: abrir pendência no contexto",
        "fake-cell": "Demonstração: abrir célula da matriz",
        "fake-result-detail": "Demonstração: abrir contribuição por talhão",
        "fake-compare": "Demonstração: comparar talhões",
        "fake-export": "Demonstração: preparar arquivo para exportação",
        "fake-complete": "Protótipo concluído — anote sua variação preferida",
        "fake-search": "Demonstração: busca global",
        "fake-quick": "Demonstração: adicionar insumo, operação ou talhão",
        "fake-save": "Seção salva somente na memória do protótipo",
        "fake-map": "Demonstração: abrir mapa de seleção",
      };
      showToast(messages[action] ?? "Ação simulada — nenhuma informação foi persistida");
    });
  });
}

window.addEventListener("keydown", (event) => {
  const target = event.target;
  const editing = target.matches("input, textarea, select, [contenteditable='true']");
  if (editing) return;
  if (event.key === "ArrowLeft") cycleVariant(-1);
  if (event.key === "ArrowRight") cycleVariant(1);
});

render();
