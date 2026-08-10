// PROTOTIPO THROWAWAY: uma unica hipotese de shell para validar Projeto > Fazenda.

const projects = [
  {
    id: "cerrado-vivo",
    name: "Cerrado Vivo",
    region: "Médio-norte de Mato Grosso",
    coordinator: "Marina Alves",
    farms: [
      {
        id: "fazenda-horizonte",
        name: "Fazenda Horizonte",
        location: "Campo Novo do Parecis, MT",
        producer: "João Henrique Martins",
        area: "1.248 ha",
        crops: "Soja, milho e braquiária",
        updated: "Hoje, 09:42",
        inventories: [
          { name: "Inventário 2025/26", period: "01/09/2025 a 31/08/2026", scope: "Todas as culturas", status: "Em preenchimento", version: "v1" },
          { name: "Pegada da soja 2025", period: "15/09/2025 a 20/03/2026", scope: "Somente soja", status: "Pronto para revisar", version: "v2" },
          { name: "Linha de base 2024/25", period: "01/09/2024 a 31/08/2025", scope: "Todas as culturas", status: "Finalizado", version: "v1" },
        ],
        plots: [
          { code: "A01", name: "Chapadão", area: "312 ha", soil: "Latossolo vermelho", crop: "Soja + milho" },
          { code: "B02", name: "Baixada", area: "286 ha", soil: "Latossolo argiloso", crop: "Soja" },
          { code: "C03", name: "Vereda", area: "198 ha", soil: "Latossolo vermelho-amarelo", crop: "Milho + braquiária" },
          { code: "D04", name: "Sede", area: "174 ha", soil: "Latossolo vermelho", crop: "Soja" },
        ],
      },
      {
        id: "fazenda-boa-esperanca",
        name: "Fazenda Boa Esperança",
        location: "Sapezal, MT",
        producer: "Luciana R. Prado",
        area: "860 ha",
        crops: "Soja e algodão",
        updated: "Ontem, 16:18",
        inventories: [
          { name: "Safra 2025/26", period: "01/08/2025 a 31/07/2026", scope: "Todas as culturas", status: "Em preenchimento", version: "v1" },
        ],
        plots: [
          { code: "N01", name: "Norte", area: "420 ha", soil: "Latossolo vermelho", crop: "Soja" },
          { code: "S02", name: "Sul", area: "380 ha", soil: "Latossolo argiloso", crop: "Algodão" },
        ],
      },
      {
        id: "sitio-santa-luzia",
        name: "Sítio Santa Luzia",
        location: "Diamantino, MT",
        producer: "Cooperativa Santa Luzia",
        area: "184 ha",
        crops: "Milho e feijão",
        updated: "08 ago, 14:05",
        inventories: [],
        plots: [
          { code: "T01", name: "Talhão único", area: "164 ha", soil: "Neossolo quartzarênico", crop: "Milho + feijão" },
        ],
      },
    ],
  },
  {
    id: "rota-do-algodao",
    name: "Rota do Algodão",
    region: "Oeste de Mato Grosso",
    coordinator: "Marina Alves",
    farms: [
      {
        id: "fazenda-canario",
        name: "Fazenda Canário",
        location: "Campo Verde, MT",
        producer: "Grupo Canário",
        area: "2.040 ha",
        crops: "Algodão, soja e milheto",
        updated: "07 ago, 11:36",
        inventories: [
          { name: "Algodão 2025/26", period: "01/10/2025 a 30/09/2026", scope: "Somente algodão", status: "Em preenchimento", version: "v1" },
        ],
        plots: [
          { code: "P01", name: "Pioneiro", area: "640 ha", soil: "Latossolo vermelho", crop: "Soja + algodão" },
          { code: "P02", name: "Cruzeiro", area: "580 ha", soil: "Latossolo vermelho", crop: "Algodão" },
        ],
      },
      {
        id: "fazenda-aurora",
        name: "Fazenda Aurora",
        location: "Primavera do Leste, MT",
        producer: "Renato e Ana Luiza Costa",
        area: "1.530 ha",
        crops: "Soja e algodão",
        updated: "05 ago, 08:12",
        inventories: [],
        plots: [
          { code: "L01", name: "Leste", area: "520 ha", soil: "Latossolo argiloso", crop: "Soja" },
        ],
      },
    ],
  },
  {
    id: "campos-do-araguaia",
    name: "Campos do Araguaia",
    region: "Vale do Araguaia",
    coordinator: "Marina Alves",
    farms: [
      {
        id: "fazenda-ipora",
        name: "Fazenda Iporá",
        location: "Querência, MT",
        producer: "Agropecuária Iporá",
        area: "975 ha",
        crops: "Soja, milho e gergelim",
        updated: "02 ago, 17:20",
        inventories: [
          { name: "Inventário completo 2025", period: "01/01/2025 a 31/12/2025", scope: "Todas as culturas", status: "Pronto para revisar", version: "v1" },
        ],
        plots: [
          { code: "Q01", name: "Quati", area: "340 ha", soil: "Latossolo vermelho-amarelo", crop: "Soja + milho" },
        ],
      },
    ],
  },
];

const params = new URLSearchParams(window.location.search);
const state = {
  projectId: params.get("project"),
  farmId: params.get("farm"),
  tab: params.get("tab") ?? "overview",
  searchOpen: false,
  profileOpen: false,
  searchTerm: "",
  selectedPlot: null,
};

const app = document.querySelector("#app");

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#039;",
  })[character]);
}

function icon(name, size = 20) {
  const paths = {
    search: '<circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 4 4"/>',
    chevron: '<path d="m9 6 6 6-6 6"/>',
    farm: '<path d="M3 20V9l9-5 9 5v11"/><path d="M8 20v-6h8v6M3 10h18"/>',
    field: '<path d="M3 18c4-5 8-7 18-8M3 13c5-4 10-6 18-6M4 7c4-2 9-3 15-3"/>',
    folder: '<path d="M3 6h7l2 2h9v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',
    inventory: '<path d="M6 3h12v18H6z"/><path d="M9 7h6M9 11h6M9 15h4"/>',
    file: '<path d="M7 3h7l4 4v14H7z"/><path d="M14 3v5h5M10 13h5M10 17h5"/>',
    person: '<circle cx="12" cy="8" r="4"/><path d="M5 21c.6-4 3-6 7-6s6.4 2 7 6"/>',
    close: '<path d="m6 6 12 12M18 6 6 18"/>',
    check: '<path d="m5 12 4 4 10-10"/>',
    pin: '<path d="M12 21s6-5.5 6-11a6 6 0 1 0-12 0c0 5.5 6 11 6 11Z"/><circle cx="12" cy="10" r="2"/>',
  };
  return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] ?? paths.field}</svg>`;
}

function currentProject() {
  return projects.find((project) => project.id === state.projectId) ?? null;
}

function currentFarm() {
  return currentProject()?.farms.find((farm) => farm.id === state.farmId) ?? null;
}

function updateUrl(replace = false) {
  const next = new URLSearchParams();
  if (state.projectId) next.set("project", state.projectId);
  if (state.farmId) next.set("farm", state.farmId);
  if (state.farmId && state.tab !== "overview") next.set("tab", state.tab);
  const url = next.size ? `?${next}` : window.location.pathname;
  history[replace ? "replaceState" : "pushState"](null, "", url);
}

function navigate({ projectId = null, farmId = null, tab = "overview" }, replace = false) {
  state.projectId = projectId;
  state.farmId = farmId;
  state.tab = tab;
  state.searchOpen = false;
  state.profileOpen = false;
  state.selectedPlot = null;
  updateUrl(replace);
  render();
  window.scrollTo({ top: 0, behavior: "auto" });
}

function showToast(message) {
  const region = document.querySelector("#toast-region");
  region.innerHTML = `<div class="toast">${icon("check", 17)}<span>${message}</span></div>`;
  window.clearTimeout(showToast.timeout);
  showToast.timeout = window.setTimeout(() => { region.innerHTML = ""; }, 2600);
}

function status(status) {
  const tone = status === "Finalizado" ? "done" : status === "Pronto para revisar" ? "review" : "active";
  return `<span class="status status-${tone}">${status}</span>`;
}

function header() {
  return `<header class="app-header">
    <button class="brand-button" data-route="projects" aria-label="Ir para Projetos">
      <img src="/assets/agricycle-logo.svg" alt="Agricycle" />
      <span>Novo fluxo de inventário</span>
    </button>
    <div class="header-context">${state.farmId ? `<span>Ambiente da Fazenda</span><strong>${currentFarm()?.name ?? "Fazenda"}</strong>` : state.projectId ? `<span>Projeto atual</span><strong>${currentProject()?.name ?? "Projeto"}</strong>` : `<span>Área de trabalho</span><strong>Projetos do Assistente técnico</strong>`}</div>
    <div class="header-actions">
      <button class="plain-icon-button" data-action="toggle-search" aria-label="Buscar">${icon("search")}</button>
      <button class="profile-button" data-action="toggle-profile" aria-expanded="${state.profileOpen}">
        <span class="avatar">MA</span><span><strong>Marina Alves</strong><small>Assistente técnico</small></span>
      </button>
    </div>
    ${state.profileOpen ? `<div class="profile-popover"><strong>Marina Alves</strong><span>marina.alves@agricycle.local</span><small>Sessão simulada do protótipo</small></div>` : ""}
  </header>`;
}

function searchOverlay() {
  if (!state.searchOpen) return "";
  const term = state.searchTerm.trim().toLocaleLowerCase("pt-BR");
  const matches = projects.flatMap((project) => [
    { type: "Projeto", name: project.name, projectId: project.id },
    ...project.farms.map((farm) => ({ type: "Fazenda", name: farm.name, projectId: project.id, farmId: farm.id })),
  ]).filter((item) => !term || item.name.toLocaleLowerCase("pt-BR").includes(term));
  return `<section class="search-drawer" aria-label="Busca local">
    <div class="search-head"><div>${icon("search")}<input id="global-search" value="${escapeHtml(state.searchTerm)}" placeholder="Buscar Projeto ou Fazenda" autocomplete="off" autofocus /></div><button class="plain-icon-button" data-action="toggle-search" aria-label="Fechar busca">${icon("close")}</button></div>
    <p>A busca usa somente os dados simulados deste protótipo.</p>
    <div class="search-results">${matches.slice(0, 6).map((item) => `<button data-search-project="${item.projectId}" ${item.farmId ? `data-search-farm="${item.farmId}"` : ""}><small>${item.type}</small><strong>${item.name}</strong>${icon("chevron", 17)}</button>`).join("") || `<span>Nenhum resultado encontrado.</span>`}</div>
  </section>`;
}

function breadcrumb(items) {
  return `<nav class="breadcrumbs" aria-label="Caminho atual">${items.map((item, index) => `${index ? `<span aria-hidden="true">${icon("chevron", 13)}</span>` : ""}${item.route ? `<button data-route="${item.route}" ${item.projectId ? `data-breadcrumb-project="${item.projectId}"` : ""}>${item.label}</button>` : `<strong aria-current="page">${item.label}</strong>`}`).join("")}</nav>`;
}

function projectsScreen() {
  return `<main class="workspace projects-screen">
    ${breadcrumb([{ label: "Projetos" }])}
    <section class="projects-intro">
      <div class="intro-copy"><h1>Projetos que você acompanha</h1><p>Cada Projeto organiza as Fazendas sob sua responsabilidade. Os dados agrícolas continuam separados em cada ambiente.</p></div>
      <div class="field-ledger" aria-hidden="true"><span></span><span></span><span></span><b>MT</b></div>
    </section>
    <div class="section-heading"><h2>Pastas de Fazendas</h2><p>${projects.length} Projetos ativos</p></div>
    <section class="project-list" aria-label="Projetos">
      ${projects.map((project, index) => `<article class="project-row">
        <div class="project-index">0${index + 1}</div>
        <div class="project-name"><small>${project.region}</small><h3>${project.name}</h3><span>${project.farms.length} ${project.farms.length === 1 ? "Fazenda" : "Fazendas"} sob sua responsabilidade</span></div>
        <div class="project-owner">${icon("person", 18)}<span><small>Assistente técnico</small><strong>${project.coordinator}</strong></span></div>
        <button class="open-button" data-project-id="${project.id}">Abrir Projeto ${icon("chevron", 17)}</button>
      </article>`).join("")}
    </section>
    <aside class="scope-note"><strong>O que um Projeto faz</strong><p>Organiza acesso e retomada. Área, produção, inventários e resultados nunca são somados entre Fazendas aqui.</p></aside>
  </main>`;
}

function projectScreen(project) {
  return `<main class="workspace project-screen">
    ${breadcrumb([{ label: "Projetos", route: "projects" }, { label: project.name }])}
    <section class="project-title">
      <div><span class="context-label">Pasta organizacional</span><h1>${project.name}</h1><p>${project.region}. Selecione uma Fazenda para entrar no ambiente agrícola isolado.</p></div>
      <div class="project-rule"><strong>${String(project.farms.length).padStart(2, "0")}</strong><span>Fazendas sob responsabilidade de<br />${project.coordinator}</span></div>
    </section>
    <div class="section-heading"><h2>Fazendas do projeto</h2><p>Dados mantidos separadamente</p></div>
    <section class="farm-list" aria-label="Fazendas do projeto">
      ${project.farms.map((farm) => `<article class="farm-row">
        <div class="farm-monogram">${farm.name.split(" ").slice(-1)[0].slice(0, 2).toUpperCase()}</div>
        <div class="farm-primary"><small>${farm.location}</small><h3>${farm.name}</h3><span>Produtor: ${farm.producer}</span></div>
        <div class="farm-facts"><span><small>Perfil produtivo</small><strong>${farm.crops}</strong></span><span><small>Última atividade</small><strong>${farm.updated}</strong></span></div>
        <button class="open-button" data-farm-id="${farm.id}">Entrar na Fazenda ${icon("chevron", 17)}</button>
      </article>`).join("")}
    </section>
    <aside class="project-boundary">${icon("folder", 22)}<div><strong>Nenhuma consolidação agrícola neste nível</strong><p>Os detalhes exibidos servem somente para localizar a Fazenda correta. Cálculos e entregas começam dentro dela.</p></div></aside>
  </main>`;
}

const tabs = [
  ["overview", "Visão geral"],
  ["inventories", "Inventários"],
  ["plots", "Talhões"],
  ["documents", "Documentos"],
];

function farmNav(farm) {
  return `<aside class="farm-nav">
    <div class="farm-identity"><div class="farm-contour" aria-hidden="true"><span></span></div><small>Ambiente da Fazenda</small><strong>${farm.name}</strong><span>${farm.location}</span></div>
    <nav aria-label="Áreas da Fazenda">${tabs.map(([key, label]) => `<button class="${state.tab === key ? "active" : ""}" data-tab="${key}" ${state.tab === key ? 'aria-current="page"' : ""}>${icon(key === "overview" ? "farm" : key === "inventories" ? "inventory" : key === "plots" ? "field" : "file", 19)}<span>${label}</span></button>`).join("")}</nav>
    <div class="isolation-card"><span>Dados desta Fazenda</span><strong>Ambiente isolado</strong><p>Nenhuma informação de outras Fazendas entra nesta área.</p></div>
  </aside>`;
}

function overviewTab(farm) {
  const current = farm.inventories[0];
  return `<section class="farm-content" aria-labelledby="farm-page-title">
    <div class="farm-page-heading"><div><span class="context-label">Visão geral</span><h1 id="farm-page-title">Bom trabalho começa pelo contexto certo.</h1><p>Retome um Inventário ou confira a estrutura permanente da ${farm.name}.</p></div><span class="updated-note">Atualizado ${farm.updated.toLowerCase()}</span></div>
    <section class="farm-summary-strip">
      <div><small>Área cadastrada</small><strong>${farm.area}</strong><span>Somente esta Fazenda</span></div>
      <div><small>Talhões permanentes</small><strong>${farm.plots.length}</strong><button data-tab="plots">Ver cadastro</button></div>
      <div><small>Inventários</small><strong>${farm.inventories.length}</strong><button data-tab="inventories">Abrir lista</button></div>
      <div><small>Produtor associado</small><strong class="producer-name">${farm.producer}</strong><span>Destinatário das entregas</span></div>
    </section>
    <div class="overview-grid">
      <article class="resume-panel">
        <div class="panel-heading"><div>${icon("inventory", 22)}<span><small>Retomar trabalho</small><h2>${current?.name ?? "Nenhum Inventário iniciado"}</h2></span></div>${current ? status(current.status) : ""}</div>
        ${current ? `<div class="inventory-route"><span><small>Período</small><strong>${current.period}</strong></span><span><small>Abrangência</small><strong>${current.scope}</strong></span><span><small>Versão</small><strong>${current.version}</strong></span></div><div class="resume-footer"><p>Último ponto simulado: preparação do escopo territorial.</p><button class="primary-action" data-action="future-inventory">Continuar Inventário ${icon("chevron", 17)}</button></div>` : `<p>Esta Fazenda ainda não possui Inventários. A criação será demonstrada no próximo ticket.</p>`}
      </article>
      <article class="farm-record">
        <div class="record-heading"><span>Ficha da Fazenda</span><strong>Cadastro permanente</strong></div>
        <dl><div><dt>Localização</dt><dd>${farm.location}</dd></div><div><dt>Perfil produtivo</dt><dd>${farm.crops}</dd></div><div><dt>Produtor</dt><dd>${farm.producer}</dd></div><div><dt>Área cadastrada</dt><dd>${farm.area}</dd></div></dl>
      </article>
    </div>
  </section>`;
}

function inventoriesTab(farm) {
  return `<section class="farm-content" aria-labelledby="farm-page-title">
    <div class="farm-page-heading"><div><span class="context-label">Inventários</span><h1 id="farm-page-title">Avaliações independentes no tempo.</h1><p>Períodos podem se sobrepor sem misturar escopo, estado ou versão.</p></div><button class="primary-action" data-action="future-inventory">Novo Inventário</button></div>
    <div class="inventory-list">${farm.inventories.map((inventory) => `<article>
      <div><small>${inventory.version} · ${inventory.scope}</small><h2>${inventory.name}</h2><span>${inventory.period}</span></div>
      <div>${status(inventory.status)}<button class="text-action" data-action="future-inventory">Abrir ${icon("chevron", 15)}</button></div>
    </article>`).join("") || `<div class="empty-state"><strong>Nenhum Inventário nesta Fazenda</strong><p>Crie a primeira avaliação quando a preparação do próximo ticket estiver disponível.</p></div>`}</div>
  </section>`;
}

function plotsTab(farm) {
  const selected = farm.plots.find((plot) => plot.code === state.selectedPlot);
  return `<section class="farm-content" aria-labelledby="farm-page-title">
    <div class="farm-page-heading"><div><span class="context-label">Talhões</span><h1 id="farm-page-title">O território permanente da Fazenda.</h1><p>Talhões pertencem à Fazenda e poderão ser reutilizados em diferentes Inventários.</p></div><button class="primary-action" data-action="future-plot">Cadastrar Talhão</button></div>
    <div class="plots-layout">
      <div class="plot-map" aria-label="Representação simulada dos Talhões"><span class="contour contour-a">A01</span><span class="contour contour-b">B02</span><span class="contour contour-c">C03</span><span class="map-caption">Croqui ilustrativo<br />sem geoprocessamento</span></div>
      <div class="plot-list">${farm.plots.map((plot) => `<button class="${state.selectedPlot === plot.code ? "selected" : ""}" data-plot="${plot.code}"><span class="plot-code">${plot.code}</span><span><strong>${plot.name}</strong><small>${plot.crop}</small></span><em>${plot.area}</em>${icon("chevron", 16)}</button>`).join("")}</div>
    </div>
    ${selected ? `<article class="plot-detail"><div><small>Talhão selecionado</small><h2>${selected.code} · ${selected.name}</h2></div><dl><div><dt>Área</dt><dd>${selected.area}</dd></div><div><dt>Solo informado</dt><dd>${selected.soil}</dd></div><div><dt>Culturas recentes</dt><dd>${selected.crop}</dd></div></dl></article>` : ""}
  </section>`;
}

function documentsTab(farm) {
  return `<section class="farm-content" aria-labelledby="farm-page-title">
    <div class="farm-page-heading"><div><span class="context-label">Documentos</span><h1 id="farm-page-title">Referências ligadas à Fazenda.</h1><p>Arquivos demonstrativos apoiam o trabalho sem pertencer a um Projeto agregado.</p></div><button class="primary-action" data-action="future-document">Adicionar documento</button></div>
    <div class="document-list">
      ${[
        ["Mapa de uso do solo 2025.pdf", "Cartografia", "2,4 MB"],
        ["Análise de solo - Talhões A01 e B02.pdf", "Laboratório", "860 KB"],
        ["Cadastro Ambiental Rural.pdf", "Regularização", "1,1 MB"],
      ].map(([name, type, size]) => `<button data-action="open-document"><span>${icon("file", 20)}</span><span><small>${type}</small><strong>${name}</strong></span><em>${size}</em>${icon("chevron", 16)}</button>`).join("")}
    </div>
  </section>`;
}

function farmScreen(project, farm) {
  const tabContent = state.tab === "inventories" ? inventoriesTab(farm) : state.tab === "plots" ? plotsTab(farm) : state.tab === "documents" ? documentsTab(farm) : overviewTab(farm);
  return `<main class="farm-workspace">
    <div class="farm-breadcrumb-wrap">${breadcrumb([{ label: "Projetos", route: "projects" }, { label: project.name, route: "project", projectId: project.id }, { label: farm.name }])}</div>
    <div class="farm-shell">${farmNav(farm)}${tabContent}</div>
  </main>`;
}

function render() {
  const project = currentProject();
  const farm = currentFarm();
  if (state.farmId && !farm) {
    navigate({}, true);
    return;
  }
  if (state.projectId && !project) {
    navigate({}, true);
    return;
  }
  app.innerHTML = `${header()}${searchOverlay()}${farm ? farmScreen(project, farm) : project ? projectScreen(project) : projectsScreen()}`;
  if (state.searchOpen) document.querySelector("#global-search")?.focus();
}

document.addEventListener("click", (event) => {
  const target = event.target.closest("button");
  if (!target) return;

  if (target.dataset.projectId) {
    navigate({ projectId: target.dataset.projectId });
    return;
  }
  if (target.dataset.farmId) {
    navigate({ projectId: state.projectId, farmId: target.dataset.farmId });
    return;
  }
  if (target.dataset.searchProject) {
    navigate({ projectId: target.dataset.searchProject, farmId: target.dataset.searchFarm ?? null });
    return;
  }
  if (target.dataset.breadcrumbProject) {
    navigate({ projectId: target.dataset.breadcrumbProject });
    return;
  }
  if (target.dataset.route === "projects") {
    navigate({});
    return;
  }
  if (target.dataset.tab) {
    state.tab = target.dataset.tab;
    state.selectedPlot = null;
    updateUrl();
    render();
    return;
  }
  if (target.dataset.plot) {
    state.selectedPlot = target.dataset.plot;
    render();
    return;
  }
  if (target.dataset.action === "toggle-search") {
    state.searchOpen = !state.searchOpen;
    state.profileOpen = false;
    render();
    return;
  }
  if (target.dataset.action === "toggle-profile") {
    state.profileOpen = !state.profileOpen;
    state.searchOpen = false;
    render();
    return;
  }

  const messages = {
    "future-inventory": "A preparação do Inventário começa no próximo ticket.",
    "future-plot": "Cadastro simulado reservado para a preparação do Inventário.",
    "future-document": "Documento simulado adicionado à fila local.",
    "open-document": "Pré-visualização simulada aberta. Nenhum arquivo real foi acessado.",
  };
  if (messages[target.dataset.action]) showToast(messages[target.dataset.action]);
});

document.addEventListener("input", (event) => {
  if (event.target.id !== "global-search") return;
  state.searchTerm = event.target.value;
  render();
});

window.addEventListener("popstate", () => {
  const next = new URLSearchParams(window.location.search);
  state.projectId = next.get("project");
  state.farmId = next.get("farm");
  state.tab = next.get("tab") ?? "overview";
  render();
});

render();
