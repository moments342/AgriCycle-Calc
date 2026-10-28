// Three flow variants for one question:
// how should Sistema produtivo + Produção e área behave as a single guided step?

const variants = {
  A: "Ficha unificada",
  B: "Dupla confirmação",
  C: "Ciclos produtivos",
};

const steps = [
  { key: "project", label: "Projeto", eyebrow: "Configuração" },
  { key: "property", label: "Propriedade", eyebrow: "Contexto territorial" },
  { key: "plots", label: "Talhões", eyebrow: "Escopo" },
  { key: "productive", label: "Perfil produtivo", eyebrow: "Sistema + produção" },
  { key: "inputs", label: "Insumos agrícolas", eyebrow: "Entradas" },
  { key: "operations", label: "Operações agrícolas", eyebrow: "Mecanização" },
  { key: "parameters", label: "Parâmetros ambientais", eyebrow: "Fatores" },
  { key: "quality", label: "Qualidade dos dados", eyebrow: "Revisão" },
  { key: "results", label: "Resultados", eyebrow: "Inventário" },
  { key: "export", label: "Exportação LCI", eyebrow: "Entrega" },
];

function stepsForVariant(variant) {
  return variant === "C" ? steps.filter((step) => !["operations", "quality"].includes(step.key)) : steps;
}

const plots = [
  { id: "A01", crop: "Soja + milho", area: 42, progress: 82, status: "Em edição", tone: "warning" },
  { id: "B02", crop: "Soja", area: 58, progress: 100, status: "Pronto", tone: "success" },
  { id: "C03", crop: "Milho", area: 24, progress: 64, status: "Incompleto", tone: "neutral" },
];

const screenCopy = {
  project: ["Dê forma ao inventário", "Defina período, responsável e unidade funcional."],
  property: ["Onde este inventário acontece?", "Registre o contexto territorial que será usado no projeto."],
  plots: ["Quais áreas entram no inventário?", "Escolha a propriedade inteira ou os talhões avaliados."],
  productive: ["Descreva o que foi produzido", "Sistema produtivo, área e produção agora formam uma única etapa."],
  inputs: ["Registre o que entrou no campo", "Organize insumos por etapa agrícola."],
  operations: ["Descreva como o campo foi operado", "Escolha o nível de detalhe de cada operação."],
  parameters: ["Revise os parâmetros ambientais", "Confirme valores sugeridos e dados manuais."],
  quality: ["Feche as lacunas antes de calcular", "Revise cobertura, alertas e justificativas."],
  results: ["Leia o inventário do detalhe ao todo", "Compare talhões e abra o ICV consolidado."],
  export: ["Entregue um resultado rastreável", "Exporte relatório, ICV e dados por talhão."],
};

const params = new URLSearchParams(window.location.search);
const initialVariant = variants[params.get("variant")] ? params.get("variant") : "A";
const state = {
  variant: initialVariant,
  screen: stepsForVariant(initialVariant).some((step) => step.key === params.get("screen")) ? params.get("screen") : "productive",
  scope: "plots",
  activePlot: "A01",
  activeCycle: "summer",
  activeInputStage: "base",
};

const app = document.querySelector("#app");

function icon(name, size = 18) {
  const paths = {
    leaf: '<path d="M5 21c7 0 12-4 14-16C9 5 5 9 5 16c0 1.5.4 3 1 4"/><path d="M4 21c3-5 7-8 12-10"/>',
    map: '<path d="m3 6 5-3 8 3 5-3v15l-5 3-8-3-5 3z"/><path d="M8 3v15M16 6v15"/>',
    building: '<path d="M3 21h18M6 21V5l6-3 6 3v16M9 9h.01M15 9h.01M9 14h.01M15 14h.01"/>',
    check: '<path d="m5 12 4 4L19 6"/>',
    alert: '<path d="M12 9v4M12 17h.01"/><path d="M10.3 3.7 2.2 18a2 2 0 0 0 1.7 3h16.2a2 2 0 0 0 1.7-3L13.7 3.7a2 2 0 0 0-3.4 0Z"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    back: '<path d="M19 12H5M11 18l-6-6 6-6"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
    file: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h6"/>',
    layers: '<path d="m12 2 9 5-9 5-9-5z"/><path d="m3 12 9 5 9-5M3 17l9 5 9-5"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l-2.8 2.8a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.6h-4a1.7 1.7 0 0 0-1-1.6 1.7 1.7 0 0 0-1.9.3L4.2 17a1.7 1.7 0 0 0 .3-1.9A1.7 1.7 0 0 0 3 14v-4a1.7 1.7 0 0 0 1.6-1 1.7 1.7 0 0 0-.3-1.9L7 4.2a1.7 1.7 0 0 0 1.9.3A1.7 1.7 0 0 0 10 3h4a1.7 1.7 0 0 0 1 1.6 1.7 1.7 0 0 0 1.9-.3L19.8 7a1.7 1.7 0 0 0-.3 1.9A1.7 1.7 0 0 0 21 10v4a1.7 1.7 0 0 0-1.6 1Z"/>',
    chart: '<path d="M4 19V9M10 19V5M16 19v-7M22 19V2"/>',
    more: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
  };
  return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] ?? paths.leaf}</svg>`;
}

function stepIndex() {
  return stepsForVariant(state.variant).findIndex((step) => step.key === state.screen);
}

function activePlot() {
  return plots.find((plot) => plot.id === state.activePlot) ?? plots[0];
}

function badge(label, tone = "neutral") {
  const iconName = tone === "success" ? "check" : tone === "warning" || tone === "danger" ? "alert" : "layers";
  return `<span class="badge badge-${tone}">${icon(iconName, 13)}${label}</span>`;
}

function progress(value, compact = false) {
  return `<div class="progress ${compact ? "progress-compact" : ""}"><span style="width:${value}%"></span></div>`;
}

function field(label, value, wide = false, suffix = "") {
  return `<label class="field ${wide ? "field-wide" : ""}"><span>${label}</span><div class="field-with-suffix"><input value="${value}" />${suffix ? `<em>${suffix}</em>` : ""}</div></label>`;
}

function selectField(label, value, options, wide = false) {
  return `<label class="field ${wide ? "field-wide" : ""}"><span>${label}</span><select>${options.map((option) => `<option ${option === value ? "selected" : ""}>${option}</option>`).join("")}</select></label>`;
}

function button(label, { tone = "primary", go, action, iconName } = {}) {
  return `<button class="button button-${tone}" ${go ? `data-go="${go}"` : ""} ${action ? `data-action="${action}"` : ""}>${iconName ? icon(iconName, 16) : ""}${label}</button>`;
}

function updateUrl() {
  const next = new URLSearchParams(window.location.search);
  next.set("variant", state.variant);
  next.set("screen", state.screen);
  history.replaceState(null, "", `${window.location.pathname}?${next}`);
}

function setScreen(screen) {
  if (!stepsForVariant(state.variant).some((step) => step.key === screen)) return;
  state.screen = screen;
  updateUrl();
  render();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function cycleVariant(direction) {
  const keys = Object.keys(variants);
  const current = keys.indexOf(state.variant);
  state.variant = keys[(current + direction + keys.length) % keys.length];
  state.screen = "productive";
  updateUrl();
  render();
}

function showToast(message) {
  const region = document.querySelector("#toast-region");
  region.innerHTML = `<div class="toast">${icon("check", 16)}${message}</div>`;
  window.setTimeout(() => {
    region.innerHTML = "";
  }, 2200);
}

function brand() {
  return `<div class="brand"><span class="brand-mark">${icon("leaf", 22)}</span><span><strong>agricycle</strong><small>Inventário agrícola</small></span></div>`;
}

function header() {
  return `<header class="global-header">
    ${brand()}
    <div class="project-chip"><span class="project-chip-dot"></span><span><small>Projeto ativo</small><strong>Soja — Safra 2026</strong></span></div>
    <div class="header-actions"><button class="icon-button">${icon("search")}</button><button class="profile-button"><span>MA</span><span><strong>Marina Alves</strong><small>Responsável técnica</small></span></button></div>
  </header>`;
}

function stepper() {
  const visibleSteps = stepsForVariant(state.variant);
  const current = stepIndex();
  return `<nav class="guided-stepper" aria-label="Etapas do inventário">
    <div class="stepper-heading"><small>NOVO FLUXO PROPOSTO</small><strong>${visibleSteps.length} etapas do inventário</strong>${progress(((current + 1) / visibleSteps.length) * 100, true)}</div>
    ${visibleSteps.map((step, index) => {
      const status = index < current ? "done" : index === current ? "active" : "future";
      return `<button class="guided-step guided-step-${status}" data-go="${step.key}">
        <span class="step-number">${status === "done" ? icon("check", 14) : String(index + 1).padStart(2, "0")}</span>
        <span><small>${step.eyebrow}</small><strong>${step.label}</strong></span>
      </button>`;
    }).join("")}
    <div class="merge-note">${icon("layers", 17)}<span><strong>Etapa reduzida</strong><small>Sistema e produção agora aparecem juntos.</small></span></div>
  </nav>`;
}

function contextPanel() {
  const plot = activePlot();
  const hideFocusedPlot = state.variant === "C" && state.screen === "export";
  return `<aside class="guided-context">
    <div class="context-card">
      <div class="context-card-head"><span>ESCOPO ATUAL</span>${badge("2 talhões", "success")}</div>
      <strong>Fazenda Horizonte</strong><p>Campo Novo do Parecis, MT</p>
      <div class="context-stat-row"><span>Área avaliada</span><strong>100 ha</strong></div>
      <div class="context-stat-row"><span>Safra</span><strong>2025/26</strong></div>
    </div>
    ${hideFocusedPlot ? "" : `<div class="context-card">
      <div class="context-card-head"><span>TALHÃO EM FOCO</span>${badge(plot.status, plot.tone)}</div>
      <div class="mini-plot"><span class="mini-plot-shape"></span><div><strong>Talhão ${plot.id}</strong><small>${plot.crop} · ${plot.area} ha</small></div></div>
      ${progress(plot.progress)}<small>${plot.progress}% do perfil preenchido</small>
      <div class="plot-context-switch">${plots.map((item) => `<button class="${item.id === plot.id ? "active" : ""}" data-plot="${item.id}">${item.id}</button>`).join("")}</div>
    </div>`}
    <div class="context-card flow-question">
      <span class="help-icon">?</span><strong>Decisão deste protótipo</strong>
      <p>Qual organização deixa claro que cultura, manejo, área e produção descrevem o mesmo contexto produtivo?</p>
    </div>
  </aside>`;
}

function screenHeader() {
  const visibleSteps = stepsForVariant(state.variant);
  const index = stepIndex();
  const [defaultTitle, defaultSubtitle] = screenCopy[state.screen];
  const isCycleParameters = state.variant === "C" && state.screen === "parameters";
  const title = isCycleParameters ? "Defina os parâmetros ambientais" : defaultTitle;
  const subtitle = state.variant === "C" && state.screen === "project"
    ? "Defina período e responsável pelo inventário."
    : isCycleParameters
      ? "Informe clima, solo e fatores compartilhados pelo inventário."
      : defaultSubtitle;
  return `<div class="screen-header">
    <div><span class="eyebrow">${String(index + 1).padStart(2, "0")} · ${visibleSteps[index].eyebrow}</span><h1>${title}</h1><p>${subtitle}</p></div>
    <div class="screen-header-actions">
      ${index > 0 ? button("Voltar", { tone: "ghost", go: visibleSteps[index - 1].key, iconName: "back" }) : ""}
      ${index < visibleSteps.length - 1 ? button("Salvar e continuar", { go: visibleSteps[index + 1].key, iconName: "arrow" }) : button("Concluir", { action: "fake-complete", iconName: "check" })}
    </div>
  </div>`;
}

function productiveIntro() {
  return `<div class="productive-context-bar">
    <div class="plot-identity"><span class="plot-symbol">${activePlot().id}</span><span><small>PERFIL PRODUTIVO DO TALHÃO</small><strong>Talhão ${activePlot().id}</strong><em>${activePlot().area} ha no escopo</em></span></div>
    <div class="productive-union"><span>${icon("leaf", 15)}Sistema produtivo</span><i>+</i><span>${icon("chart", 15)}Produção e área</span><strong>1 etapa</strong></div>
    ${badge("Rascunho", "neutral")}
  </div>`;
}

function VariantAProductive() {
  return `<div class="productive-variant productive-variant-a">${productiveIntro()}
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("leaf")}</span><span><h2>1. Culturas e sistema produtivo</h2><p>Primeiro defina o que aconteceu na área durante o período.</p></span></div>${badge("Completo", "success")}</div>
      <div class="season-strip">
        <article class="active"><small>VERÃO</small><strong>Soja</strong><span>Produto: grãos</span></article>
        <span>${icon("arrow")}</span>
        <article><small>INVERNO / SAFRINHA</small><strong>Milho</strong><span>Produto: grãos</span></article>
        <span>${icon("arrow")}</span>
        <article class="muted"><small>COBERTURA</small><strong>Braquiária</strong><span>Sem colheita</span></article>
      </div>
      <div class="form-grid productive-form">
        ${selectField("Sistema", "Sequeiro", ["Sequeiro", "Irrigado"])}
        ${selectField("Preparo do solo", "Plantio direto", ["Plantio direto", "Convencional"])}
        ${selectField("Sistema de plantio", "Semeadura mecanizada", ["Semeadura mecanizada", "Manual"])}
        ${selectField("Manejo de resíduos", "Mantidos no campo", ["Mantidos no campo", "Removidos", "Queimados"])}
      </div>
    </section>
    <div class="form-connector"><span></span><strong>O sistema acima contextualiza os valores abaixo</strong><span></span></div>
    <section class="surface">
      <div class="section-title"><div><span class="section-icon">${icon("chart")}</span><span><h2>2. Área e produção</h2><p>Informe os números do mesmo talhão e período.</p></span></div>${badge("1 campo a revisar", "warning")}</div>
      <div class="metric-input-grid">
        <label><span>Área avaliada</span><strong>42</strong><em>ha</em></label>
        <label><span>Produtividade da soja</span><strong>3.500</strong><em>kg/ha</em></label>
        <label class="calculated"><span>Produção total</span><strong>147.000</strong><em>kg</em><small>calculado</small></label>
        <label><span>Umidade</span><strong>13</strong><em>%</em></label>
      </div>
      <div class="inline-callout">${icon("leaf")}<span><strong>Matéria seca estimada: 127.890 kg</strong><small>Derivada da cultura e da produção informadas nesta mesma etapa.</small></span><button data-action="fake-review">Revisar</button></div>
    </section>
    <div class="flow-verdict"><span>${icon("check", 18)}</span><div><small>HIPÓTESE A</small><strong>Uma ficha longa torna a relação explícita pela ordem.</strong><p>O usuário conclui o sistema antes de informar os números, sem sair da etapa.</p></div></div>
  </div>`;
}

function dualPanel(side, complete = false) {
  if (side === "system") {
    return `<section class="dual-card ${complete ? "complete" : ""}">
      <header><span class="dual-number">01</span><div><small>CONTEXTO</small><h2>Sistema produtivo</h2></div>${badge("Completo", "success")}</header>
      <div class="selected-crops"><span><small>VERÃO</small><strong>Soja</strong></span><span><small>SAFRINHA</small><strong>Milho</strong></span><button data-action="fake-edit">${icon("settings", 15)}Editar</button></div>
      <div class="dual-summary"><span><small>Sistema</small><strong>Sequeiro</strong></span><span><small>Preparo</small><strong>Plantio direto</strong></span><span><small>Resíduos</small><strong>No campo</strong></span></div>
      ${button("Reabrir sistema", { tone: "secondary", action: "fake-edit" })}
    </section>`;
  }
  return `<section class="dual-card">
    <header><span class="dual-number">02</span><div><small>QUANTIFICAÇÃO</small><h2>Produção e área</h2></div>${badge("Em edição", "warning")}</header>
    <div class="dual-field-grid">
      ${field("Área avaliada", "42", false, "ha")}
      ${field("Produtividade", "3.500", false, "kg/ha")}
      ${field("Produção total", "147.000", false, "kg")}
      ${field("Umidade", "13", false, "%")}
    </div>
    <div class="dual-warning">${icon("alert", 15)}Confirme a matéria seca antes de concluir.</div>
    ${button("Confirmar produção", { action: "fake-confirm", iconName: "check" })}
  </section>`;
}

function VariantBProductive() {
  return `<div class="productive-variant productive-variant-b">${productiveIntro()}
    <div class="dual-progress"><span class="done">${icon("check", 14)}Sistema confirmado</span><i></i><span>Produção em edição</span><i></i><span>Resumo bloqueado</span></div>
    <div class="dual-grid">${dualPanel("system", true)}${dualPanel("production")}</div>
    <section class="surface joint-summary locked">
      <div><span class="section-icon">${icon("layers")}</span><span><small>RESUMO CONJUNTO</small><strong>Perfil produtivo do Talhão A01</strong><p>Será liberado quando os dois lados estiverem confirmados.</p></span></div>
      <button disabled>Concluir perfil produtivo</button>
    </section>
    <div class="flow-verdict"><span>${icon("check", 18)}</span><div><small>HIPÓTESE B</small><strong>Dois painéis deixam a união visível, mas preservam responsabilidades.</strong><p>O avanço exige confirmação independente de sistema e produção.</p></div></div>
  </div>`;
}

const cycles = {
  summer: { key: "01", season: "Verão", crop: "Soja", product: "Grãos", area: "42", productivity: "3.500", moisture: "13,0", total: "147.000", tone: "active" },
  winter: { key: "02", season: "Safrinha", crop: "Milho", product: "Grãos", area: "42", productivity: "5.800", moisture: "14,0", total: "243.600", tone: "" },
  cover: { key: "03", season: "Cobertura", crop: "Braquiária", product: "Sem colheita", area: "28", productivity: "—", moisture: "", total: "—", tone: "muted" },
};

function VariantCProductive() {
  const cycle = cycles[state.activeCycle];
  return `<div class="productive-variant productive-variant-c">${productiveIntro()}
    <section class="cycle-builder">
      <div class="cycle-list">
        <div class="cycle-list-title"><span><small>CICLOS DO PERÍODO</small><strong>3 ciclos produtivos</strong></span><button data-action="fake-add">${icon("plus", 15)}</button></div>
        ${Object.entries(cycles).map(([id, item]) => `<button class="cycle-list-item ${state.activeCycle === id ? "active" : ""}" data-cycle="${id}">
          <span>${item.key}</span><div><small>${item.season}</small><strong>${item.crop}</strong><em>${item.area} ha</em></div>${state.activeCycle === id ? icon("arrow", 15) : ""}
        </button>`).join("")}
        <button class="add-cycle" data-action="fake-add">${icon("plus", 14)}Adicionar ciclo</button>
      </div>
      <div class="cycle-editor">
        <header><div><span class="cycle-key">${cycle.key}</span><span><small>${cycle.season.toUpperCase()}</small><h2>${cycle.crop}</h2><p>O sistema e os números pertencem a este ciclo.</p></span></div>${badge(state.activeCycle === "cover" ? "Sem colheita" : "Em edição", state.activeCycle === "cover" ? "neutral" : "warning")}</header>
        <div class="cycle-editor-grid">
          <section>
            <div class="mini-section-title">${icon("leaf", 17)}<span><strong>Sistema do ciclo</strong><small>O que foi cultivado e como</small></span></div>
            ${selectField("Cultura", cycle.crop, [cycle.crop, "Soja", "Milho", "Braquiária"], true)}
            ${selectField("Produto colhido", cycle.product, [cycle.product, "Grãos", "Sem colheita"], true)}
            ${selectField("Sistema", "Sequeiro", ["Sequeiro", "Irrigado"], true)}
            ${selectField("Preparo do solo", "Plantio direto", ["Plantio direto", "Convencional"], true)}
          </section>
          <section class="cycle-production-side">
            <div class="mini-section-title">${icon("chart", 17)}<span><strong>Produção do ciclo</strong><small>Área, produtividade e umidade deste ciclo</small></span></div>
            ${field("Área deste ciclo", cycle.area, true, "ha")}
            ${field("Produtividade", cycle.product === "Sem colheita" ? "" : cycle.productivity, true, "kg/ha")}
            ${cycle.product === "Sem colheita"
              ? `<div class="cycle-not-applicable"><span>Umidade do grão</span><strong>Não se aplica</strong><small>Este ciclo não possui produto colhido.</small></div>`
              : field("Umidade do grão", cycle.moisture, true, "%")}
            <div class="cycle-total"><small>PRODUÇÃO CALCULADA</small><strong>${cycle.total}</strong><span>kg</span></div>
          </section>
        </div>
        <footer>${button("Salvar ciclo", { tone: "secondary", action: "fake-save" })}${button("Concluir e próximo ciclo", { action: "fake-next-cycle", iconName: "arrow" })}</footer>
      </div>
    </section>
    <div class="cycle-aggregate"><span>${icon("layers", 20)}</span><div><small>RESUMO DO TALHÃO</small><strong>3 ciclos · 2 produtos colhidos · 42 ha físicos</strong><p>As áreas dos ciclos não são somadas como se fossem área física adicional.</p></div>${badge("Revisar alocação", "warning")}</div>
    <div class="flow-verdict"><span>${icon("check", 18)}</span><div><small>HIPÓTESE C</small><strong>Cada ciclo vira a unidade que une sistema e produção.</strong><p>É a opção mais explícita quando verão, inverno e cobertura coexistem no mesmo talhão.</p></div></div>
  </div>`;
}

function projectScreen() {
  const isCycleFlow = state.variant === "C";
  return `<div class="content-stack"><section class="surface"><div class="section-title"><div><span class="section-icon">${icon("file")}</span><span><h2>Identificação do projeto</h2><p>Informações que acompanham o inventário.</p></span></div>${badge("Rascunho")}</div><div class="form-grid">${field("Nome do inventário", "Soja — Safra 2026", true)}${field("Empresa / organização", "Grupo Horizonte")}${field("Responsável técnico", "Marina Alves")}${selectField("Safra / ano-base", "2025/26", ["2025/26"], isCycleFlow)}${isCycleFlow ? "" : selectField("Unidade funcional", "1 kg de produto", ["1 kg de produto", "1 ha cultivado"])}</div></section></div>`;
}

function propertyScreen() {
  return `<div class="content-stack"><section class="surface"><div class="section-title"><div><span class="section-icon">${icon("building")}</span><span><h2>Propriedade e localização</h2><p>Contexto territorial compartilhado.</p></span></div>${badge("Localizada", "success")}</div><div class="form-grid">${field("Nome", "Fazenda Horizonte", true)}${field("Município", "Campo Novo do Parecis")}${selectField("Estado", "Mato Grosso", ["Mato Grosso"])}${selectField("Método de cálculo", "Talhões selecionados", ["Talhões selecionados", "Propriedade total"], true)}</div></section></div>`;
}

function plotsScreen() {
  return `<div class="content-stack"><section class="surface"><div class="section-title"><div><span class="section-icon">${icon("map")}</span><span><h2>Talhões no escopo</h2><p>2 selecionados · 100 ha avaliados.</p></span></div>${button("Adicionar talhão", { action: "fake-add", iconName: "plus" })}</div><div class="flow-plot-grid">${plots.map((plot) => `<button class="${plot.id === state.activePlot ? "active" : ""}" data-plot="${plot.id}" data-go="productive"><span class="plot-shape"></span><div><strong>Talhão ${plot.id}</strong><small>${plot.crop} · ${plot.area} ha</small>${progress(plot.progress, true)}</div>${badge(plot.status, plot.tone)}</button>`).join("")}</div></section></div>`;
}

const inputStages = {
  correction: {
    key: "01", label: "Correção do solo", count: 2, total: "1.800 kg/ha", description: "Condicionadores aplicados antes do estabelecimento da cultura.",
    products: [
      { name: "Calcário dolomítico", type: "Corretivo", dose: "1.500", unit: "kg/ha" },
      { name: "Gesso agrícola", type: "Condicionador", dose: "300", unit: "kg/ha" },
    ],
  },
  planting: {
    key: "02", label: "Plantio / semeadura", count: 2, total: "65 kg/ha + 0,2 L/ha", description: "Materiais utilizados na implantação do ciclo de soja.",
    products: [
      { name: "Semente de soja", type: "Semente", dose: "65", unit: "kg/ha" },
      { name: "Inoculante Bradyrhizobium", type: "Inoculante", dose: "0,2", unit: "L/ha" },
    ],
  },
  base: {
    key: "03", label: "Fertilização de base", count: 3, total: "425 kg/ha", description: "Nutrientes incorporados ou aplicados na linha de plantio.",
    products: [
      { name: "NPK 10-20-20", type: "Fertilizante mineral", dose: "300", unit: "kg/ha" },
      { name: "Superfosfato simples", type: "Fertilizante mineral", dose: "120", unit: "kg/ha" },
      { name: "Micronutriente Zn", type: "Micronutriente", dose: "5", unit: "kg/ha" },
    ],
  },
  defensives: {
    key: "04", label: "Defensivos agrícolas", count: 4, total: "5,1 L/ha", description: "Produtos fitossanitários vinculados ao ciclo produtivo.",
    products: [
      { name: "Glifosato", type: "Herbicida", dose: "2,0", unit: "L/ha" },
      { name: "2,4-D", type: "Herbicida", dose: "1,0", unit: "L/ha" },
      { name: "Azoxistrobina + ciproconazol", type: "Fungicida", dose: "0,6", unit: "L/ha" },
      { name: "Óleo mineral", type: "Adjuvante", dose: "1,5", unit: "L/ha" },
    ],
  },
};

function inputsScreenC() {
  const stage = inputStages[state.activeInputStage] ?? inputStages.base;
  return `<div class="content-stack inputs-c-stack">
    <section class="surface inputs-hub">
      <div class="section-title inputs-title">
        <div><span class="section-icon">${icon("layers")}</span><span><h2>Plano de insumos</h2><p>Cadastro estruturado por ciclo e etapa agrícola.</p></span></div>
        ${button("Adicionar insumo", { action: "fake-add", iconName: "plus" })}
      </div>
      <div class="inputs-summary-grid">
        <article><small>CICLO EM FOCO</small><strong>Verão · Soja</strong><span>Talhão A01</span></article>
        <article><small>ETAPAS COM INSUMOS</small><strong>4</strong><span>etapas agrícolas</span></article>
        <article><small>PRODUTOS CADASTRADOS</small><strong>11</strong><span>itens no ciclo</span></article>
      </div>
      <div class="inputs-workspace">
        <nav class="input-stage-list" aria-label="Etapas agrícolas dos insumos">
          <div class="input-stage-list-head"><small>ETAPAS AGRÍCOLAS</small><strong>Organização do cadastro</strong></div>
          ${Object.entries(inputStages).map(([id, item]) => `<button class="input-stage-item ${state.activeInputStage === id ? "active" : ""}" data-input-stage="${id}"><span>${item.key}</span><div><strong>${item.label}</strong><small>${item.count} ${item.count === 1 ? "produto" : "produtos"}</small></div>${state.activeInputStage === id ? icon("arrow", 15) : ""}</button>`).join("")}
        </nav>
        <section class="input-stage-detail">
          <header><div><small>ETAPA ${stage.key}</small><h3>${stage.label}</h3><p>${stage.description}</p></div>${badge(`${stage.count} produtos`, "success")}</header>
          <div class="input-product-table" role="table" aria-label="Produtos de ${stage.label}">
            <div class="input-product-row input-product-header" role="row"><span>Produto</span><span>Tipo</span><span>Dose</span><span>Situação</span></div>
            ${stage.products.map((product, index) => `<button class="input-product-row" role="row" data-action="fake-open"><span><i>${String(index + 1).padStart(2, "0")}</i><strong>${product.name}</strong></span><span>${product.type}</span><span><strong>${product.dose}</strong><small>${product.unit}</small></span><span>${badge("Cadastrado", "success")}${icon("arrow", 14)}</span></button>`).join("")}
          </div>
          <footer><span><small>TOTAL INFORMADO NESTA ETAPA</small><strong>${stage.total}</strong></span>${button("Adicionar nesta etapa", { tone: "secondary", action: "fake-add", iconName: "plus" })}</footer>
        </section>
      </div>
    </section>
  </div>`;
}

function parametersScreenC() {
  const parameterItem = (label, value, unit, source) => `<div class="environment-parameter"><small>${label}</small><span><strong>${value}</strong>${unit ? `<em>${unit}</em>` : ""}</span><p>${source}</p></div>`;
  return `<div class="content-stack parameters-c-stack">
    <section class="surface parameters-hub">
      <div class="section-title parameters-title">
        <div><span class="section-icon">${icon("map")}</span><span><h2>Contexto ambiental</h2><p>Condições compartilhadas pelo escopo do inventário.</p></span></div>
        ${button("Editar parâmetros", { tone: "ghost", action: "fake-open", iconName: "settings" })}
      </div>
      <div class="environment-scope-bar">
        <span class="environment-scope-icon">${icon("building", 20)}</span>
        <span><small>ESCOPO DE APLICAÇÃO</small><strong>Fazenda Horizonte</strong><p>Campo Novo do Parecis, MT · Safra 2025/26</p></span>
        <span class="environment-scope-meta"><small>ABRANGÊNCIA</small><strong>100 ha</strong><p>2 talhões</p></span>
        ${badge("Compartilhado", "success")}
      </div>
      <div class="environment-card-grid">
        <article class="environment-card climate-card">
          <header><span class="environment-card-icon">${icon("chart", 20)}</span><span><small>CLIMA</small><h3>Condições climáticas</h3><p>Referência anual utilizada nos ciclos produtivos.</p></span>${badge("Fonte regional", "neutral")}</header>
          <div class="environment-parameter-grid">
            ${parameterItem("Classificação climática", "Quente · Awa", "", "Classificação Köppen-Geiger")}
            ${parameterItem("Precipitação anual", "1.820", "mm", "Normal climatológica")}
            ${parameterItem("Temperatura média", "24,6", "°C", "Média anual")}
            ${parameterItem("Regime hídrico", "Sazonal", "", "Estação seca definida")}
          </div>
        </article>
        <article class="environment-card soil-card">
          <header><span class="environment-card-icon">${icon("leaf", 20)}</span><span><small>SOLO</small><h3>Características do solo</h3><p>Parâmetros predominantes da área avaliada.</p></span>${badge("Informado", "success")}</header>
          <div class="environment-parameter-grid">
            ${parameterItem("Classe predominante", "Latossolo Vermelho", "", "Perfil representativo")}
            ${parameterItem("Textura", "Argilosa", "", "Classe textural")}
            ${parameterItem("pH em água", "5,8", "", "Camada de 0–20 cm")}
            ${parameterItem("Carbono orgânico", "1,8", "%", "Teor no solo")}
            ${parameterItem("Fator de erodibilidade K", "0,032", "fator K", "Valor adotado no inventário")}
          </div>
        </article>
      </div>
      <section class="environment-sources">
        <div><span class="section-icon">${icon("file", 17)}</span><span><small>FONTES METODOLÓGICAS</small><strong>Origem dos parâmetros</strong><p>As fontes acompanham os valores exportados no ICV.</p></span></div>
        <div class="environment-source-list">
          <span><small>CLIMA</small><strong>INMET · normal 1991–2020</strong></span>
          <span><small>SOLO</small><strong>Cadastro agronômico da propriedade</strong></span>
          <span><small>UNIDADES</small><strong>Sistema métrico</strong></span>
        </div>
      </section>
    </section>
  </div>`;
}

function resultsScreenC() {
  const distribution = [
    { label: "Insumos agrícolas", value: 52, tone: "primary" },
    { label: "Energia e combustíveis", value: 24, tone: "secondary" },
    { label: "Emissões de campo", value: 18, tone: "lime" },
    { label: "Outros fluxos", value: 6, tone: "muted" },
  ];
  const flows = [
    { name: "Óxido nitroso", formula: "N₂O", compartment: "Ar", value: "12,40", unit: "kg/ha", origin: "Solo do ciclo", status: "Calculado" },
    { name: "Amônia", formula: "NH₃", compartment: "Ar", value: "8,72", unit: "kg/ha", origin: "Fertilização", status: "Calculado" },
    { name: "Dióxido de carbono fóssil", formula: "CO₂", compartment: "Ar", value: "94,10", unit: "kg/ha", origin: "Energia", status: "Informado" },
  ];
  return `<div class="content-stack results-c-stack">
    <section class="surface results-overview">
      <div class="section-title results-title">
        <div><span class="section-icon">${icon("chart")}</span><span><h2>Resumo consolidado</h2><p>Visão executiva do inventário selecionado.</p></span></div>
        <div class="results-title-actions">${badge("Cálculo concluído", "success")}${button("Ver por talhão", { tone: "ghost", action: "fake-open", iconName: "map" })}</div>
      </div>
      <div class="results-kpi-grid">
        <article><small>ÁREA AVALIADA</small><strong>100</strong><span>ha</span><p>2 talhões no escopo</p></article>
        <article><small>PRODUÇÃO INVENTARIADA</small><strong>390,6</strong><span>t</span><p>Soja e milho colhidos</p></article>
        <article><small>CICLOS PRODUTIVOS</small><strong>3</strong><span>ciclos</span><p>2 produtos colhidos</p></article>
        <article><small>FLUXOS CONSOLIDADOS</small><strong>54</strong><span>itens</span><p>Entradas e saídas rastreáveis</p></article>
      </div>
    </section>
    <div class="results-analysis-grid">
      <section class="surface results-distribution">
        <div class="results-section-head"><div><small>COMPOSIÇÃO DO INVENTÁRIO</small><h3>Distribuição por origem</h3><p>Participação relativa dos grupos de fluxos consolidados.</p></div>${badge("54 fluxos", "neutral")}</div>
        <div class="distribution-list">${distribution.map((item) => `<div class="distribution-row"><div><strong>${item.label}</strong><span>${item.value}%</span></div><div class="distribution-track"><i class="distribution-${item.tone}" style="width:${item.value}%"></i></div></div>`).join("")}</div>
        <div class="results-reading-note">${icon("layers", 17)}<span><strong>Leitura recomendada</strong><small>Insumos agrícolas concentram a maior parte dos registros do ICV.</small></span></div>
      </section>
      <section class="surface results-production">
        <div class="results-section-head"><div><small>RESULTADO AGRONÔMICO</small><h3>Produção por cultura</h3><p>Participação no total inventariado.</p></div></div>
        <div class="production-score-row"><div class="production-ring"><span><strong>390,6</strong><small>toneladas</small></span></div><div><strong>Produção consolidada</strong><p>Soma dos produtos colhidos nos ciclos de soja e milho.</p>${badge("2 culturas", "success")}</div></div>
        <div class="culture-production-list">
          <div><span><i class="culture-soy"></i><strong>Soja</strong><small>38%</small></span><strong>147,0 t</strong></div>
          <div><span><i class="culture-corn"></i><strong>Milho</strong><small>62%</small></span><strong>243,6 t</strong></div>
        </div>
      </section>
    </div>
    <section class="surface results-flow-table">
      <div class="results-section-head results-table-head"><div><small>DETALHE TÉCNICO</small><h3>Principais fluxos do ICV</h3><p>Valores consolidados por hectare na safra 2025/26.</p></div>${button("Abrir ICV completo", { tone: "secondary", action: "fake-open", iconName: "arrow" })}</div>
      <div class="flow-table" role="table" aria-label="Principais fluxos do inventário">
        <div class="flow-table-row flow-table-header" role="row"><span>Fluxo</span><span>Compartimento</span><span>Resultado</span><span>Origem</span><span>Rastreabilidade</span></div>
        ${flows.map((flow) => `<button class="flow-table-row" role="row" data-action="fake-open"><span><i>${flow.formula}</i><strong>${flow.name}</strong></span><span>${flow.compartment}</span><span><strong>${flow.value}</strong><small>${flow.unit}</small></span><span>${flow.origin}</span><span>${badge(flow.status, flow.status === "Informado" ? "neutral" : "success")}${icon("arrow", 14)}</span></button>`).join("")}
      </div>
    </section>
  </div>`;
}

function exportScreenC() {
  const checklist = (items) => `<div class="export-checklist">${items.map((item) => `<span>${icon("check", 13)}${item}</span>`).join("")}</div>`;
  return `<div class="content-stack export-c-stack">
    <section class="surface export-hub">
      <div class="section-title">
        <div><span class="section-icon">${icon("file")}</span><span><h2>Pacote de entrega</h2><p>Configure e gere cada produto de forma independente.</p></span></div>
        ${badge("Dados prontos", "success")}
      </div>
      <div class="export-module-grid">
        <article class="export-module export-module-pdf">
          <div class="export-module-head"><span class="export-module-icon">${icon("file", 21)}</span>${badge("Configurável", "neutral")}</div>
          <small>DOCUMENTO DE LEITURA</small>
          <h3>Relatório PDF</h3>
          <p>Uma entrega narrativa para revisão técnica, auditoria e compartilhamento.</p>
          ${checklist(["Resumo executivo", "Metodologia e escopo", "Resultados e qualidade"])}
          <div class="export-module-meta"><span><small>Previsão</small><strong>24 páginas</strong></span><span><small>Formato</small><strong>PDF/A</strong></span></div>
          ${button("Configurar relatório", { tone: "secondary", action: "fake-open", iconName: "settings" })}
        </article>
        <article class="export-module export-module-icv">
          <div class="export-module-head"><span class="export-module-icon">${icon("layers", 21)}</span>${badge("Consolidado", "success")}</div>
          <small>BASE ESTRUTURADA</small>
          <h3>ICV consolidado</h3>
          <p>Inventário modular para integração, conferência dos fluxos e uso em outros sistemas.</p>
          ${checklist(["Entradas e recursos", "Emissões e saídas", "Metadados de rastreabilidade"])}
          <div class="export-module-meta"><span><small>Conteúdo</small><strong>54 fluxos</strong></span><span><small>Formatos</small><strong>CSV + JSON</strong></span></div>
          ${button("Configurar ICV", { action: "fake-open", iconName: "settings" })}
        </article>
      </div>
    </section>
    <section class="surface export-support-module">
      <div><span class="section-icon">${icon("map")}</span><span><small>ENTREGA COMPLEMENTAR</small><strong>Dados por talhão</strong><p>Arquivos separados para A01, B02 e C03, mantendo o vínculo com o consolidado.</p></span></div>
      ${button("Abrir exportação detalhada", { tone: "ghost", action: "fake-open", iconName: "arrow" })}
    </section>
  </div>`;
}

function genericScreen() {
  if (state.variant === "C" && state.screen === "inputs") return inputsScreenC();
  if (state.variant === "C" && state.screen === "parameters") return parametersScreenC();
  if (state.variant === "C" && state.screen === "results") return resultsScreenC();
  if (state.variant === "C" && state.screen === "export") return exportScreenC();
  const content = {
    inputs: ["Insumos por etapa", ["Correção do solo · 2", "Plantio / semeadura · 2", "Fertilização de base · 3", "Defensivos agrícolas · 4"]],
    operations: ["Operações agrícolas", ["Tier 1 · 4 operações", "Tier 2 · 3 operações", "Tier 3 · 2 operações"]],
    parameters: ["Parâmetros ambientais", ["Climate condition · Warm", "Precipitação · 1.820 mm", "Soil pH · 5,8", "K erodibility · revisar"]],
    quality: ["Qualidade dos dados", ["A01 · 82% · revisar", "B02 · 100% · pronto", "C03 · 64% · incompleto"]],
    results: ["ICV consolidado", ["N₂O · Ar · 12,40 kg/ha", "NH₃ · Ar · 8,72 kg/ha", "CO₂ fóssil · Ar · 94,10 kg/ha"]],
    export: ["Exportação", ["Relatório PDF", "ICV consolidado", "Dados por talhão"]],
  }[state.screen];
  return `<div class="content-stack"><section class="surface generic-flow-screen"><div class="section-title"><div><span class="section-icon">${icon(state.screen === "results" ? "chart" : state.screen === "export" ? "file" : "layers")}</span><span><h2>${content[0]}</h2><p>Esta tela existe apenas para permitir avaliar a continuidade do fluxo.</p></span></div></div><div class="generic-list">${content[1].map((item, index) => `<button data-action="fake-open"><span>${String(index + 1).padStart(2, "0")}</span><strong>${item}</strong>${index === content[1].length - 1 ? badge("Revisar", "warning") : badge("Completo", "success")}${icon("arrow", 15)}</button>`).join("")}</div></section></div>`;
}

function body() {
  if (state.screen === "productive") {
    return { A: VariantAProductive, B: VariantBProductive, C: VariantCProductive }[state.variant]();
  }
  if (state.screen === "project") return projectScreen();
  if (state.screen === "property") return propertyScreen();
  if (state.screen === "plots") return plotsScreen();
  return genericScreen();
}

function switcher() {
  const local = ["localhost", "127.0.0.1"].includes(window.location.hostname) || window.location.protocol === "file:";
  if (!local) return "";
  return `<div class="prototype-switcher" role="group" aria-label="Alternar hipótese de fluxo">
    <button data-direction="-1" aria-label="Hipótese anterior">←</button>
    <span><small>FLUXO · HIPÓTESE ${state.variant}</small><strong>${variants[state.variant]}</strong></span>
    <button data-direction="1" aria-label="Próxima hipótese">→</button>
  </div>`;
}

function render() {
  const visibleSteps = stepsForVariant(state.variant);
  document.body.dataset.variant = state.variant;
  document.title = `Agricycle · ${variants[state.variant]} · ${visibleSteps[stepIndex()].label}`;
  app.innerHTML = `<div class="variant variant-a">${header()}<div class="guided-layout">${stepper()}<main class="guided-main">${screenHeader()}${body()}</main>${contextPanel()}</div></div>${switcher()}`;
  bind();
}

function bind() {
  document.querySelectorAll("[data-go]").forEach((element) => {
    element.addEventListener("click", (event) => {
      if (event.currentTarget.dataset.plot) state.activePlot = event.currentTarget.dataset.plot;
      setScreen(event.currentTarget.dataset.go);
    });
  });

  document.querySelectorAll("[data-plot]:not([data-go])").forEach((element) => {
    element.addEventListener("click", () => {
      state.activePlot = element.dataset.plot;
      render();
    });
  });

  document.querySelectorAll("[data-cycle]").forEach((element) => {
    element.addEventListener("click", () => {
      state.activeCycle = element.dataset.cycle;
      render();
    });
  });

  document.querySelectorAll("[data-input-stage]").forEach((element) => {
    element.addEventListener("click", () => {
      state.activeInputStage = element.dataset.inputStage;
      render();
    });
  });

  document.querySelectorAll("[data-direction]").forEach((element) => {
    element.addEventListener("click", () => cycleVariant(Number(element.dataset.direction)));
  });

  document.querySelectorAll("[data-action]").forEach((element) => {
    element.addEventListener("click", () => {
      const messages = {
        "fake-edit": "Demonstração: reabrir campos do sistema",
        "fake-confirm": "Demonstração: produção confirmada",
        "fake-review": "Demonstração: revisar matéria seca",
        "fake-add": "Demonstração: adicionar item",
        "fake-save": "Ciclo salvo apenas na memória",
        "fake-next-cycle": "Demonstração: avançar para o próximo ciclo",
        "fake-open": "Demonstração: abrir item",
        "fake-complete": "Fluxo concluído — registre a hipótese preferida",
      };
      showToast(messages[element.dataset.action] ?? "Ação simulada");
    });
  });
}

window.addEventListener("keydown", (event) => {
  if (event.target.matches("input, textarea, select, [contenteditable='true']")) return;
  if (event.key === "ArrowLeft") cycleVariant(-1);
  if (event.key === "ArrowRight") cycleVariant(1);
});

render();
