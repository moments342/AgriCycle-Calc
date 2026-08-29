// PROTOTIPO THROWAWAY: uma unica hipotese para validar Projeto > Fazenda > Inventario > Ciclo.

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

const soilFieldCatalog = [
  { property: "ph", parameter: "soil", label: "pH", placeholder: "5,4" },
  { property: "clay", parameter: "clay", label: "Argila (%)", placeholder: "58" },
  { property: "carbon", parameter: "carbon", label: "Carbono orgânico (%)", placeholder: "1,8" },
  { property: "erodibility", parameter: "erodibility", label: "Erodibilidade", placeholder: "0,021" },
];

const exportModuleCatalog = [
  { id: "identification", label: "Identificação" },
  { id: "production", label: "Produção" },
  { id: "inputs", label: "Insumos" },
  { id: "results", label: "Resultados" },
  { id: "methodology", label: "Metodologia" },
  { id: "traceability", label: "Rastreabilidade" },
];

const regionalSoilContext = {
  ph: "5,2",
  clay: "58",
  carbon: "1,8",
  erodibility: "0,021",
};

function plotSoilAdjustmentsFrom(searchParams, selectedPlots) {
  return Object.fromEntries(selectedPlots.flatMap((code) => {
    const values = Object.fromEntries(soilFieldCatalog.flatMap((field) => {
      const value = searchParams?.get(`${field.parameter}_${code}`) ?? "";
      return value ? [[field.property, value]] : [];
    }));
    return Object.keys(values).length ? [[code, values]] : [];
  }));
}

function inventorySoilAdjustmentsFrom(searchParams) {
  return Object.fromEntries(soilFieldCatalog.flatMap((field) => {
    const value = searchParams?.get(field.parameter) ?? "";
    return value ? [[field.property, value]] : [];
  }));
}

function normalizeOverlapDecisions(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) return {};
  return Object.fromEntries(
    Object.entries(value)
      .filter(([number, occupation]) => Number(number) > 0 && ["intercropped", "separate-areas"].includes(occupation)),
  );
}

function createInventoryDraft(searchParams) {
  const selectedPlots = (searchParams?.get("plots") ?? searchParams?.get("plot") ?? "").split(",").filter(Boolean);
  const plotSoilAdjustments = plotSoilAdjustmentsFrom(searchParams, selectedPlots);
  let customPlots = [];
  try {
    const parsed = JSON.parse(searchParams?.get("customPlots") ?? "[]");
    if (Array.isArray(parsed)) {
      customPlots = parsed.filter((plot) => plot && typeof plot.code === "string" && typeof plot.name === "string" && typeof plot.area === "string");
    }
  } catch {
    customPlots = [];
  }
  return {
    name: searchParams?.get("inventory") ?? "",
    startDate: searchParams?.get("start") ?? "",
    endDate: searchParams?.get("end") ?? "",
    cropScope: searchParams?.get("scope") === "specific" ? "specific" : "all",
    specificCrop: searchParams?.get("crop") ?? "",
    territorialMode: searchParams?.get("mode") === "without-plots" ? "without-plots" : "with-plots",
    selectedPlots,
    adjustedPrecipitation: searchParams?.get("precipitation") ?? "",
    inventorySoilAdjustments: inventorySoilAdjustmentsFrom(searchParams),
    plotSoilAdjustments,
    customPlots,
  };
}

function normalizeStageInputList(value) {
  const inputs = Array.isArray(value) ? value : value && typeof value === "object" ? [value] : [];
  return inputs
    .filter((input) => input && typeof input === "object")
    .map((input) => ({
      name: typeof input.name === "string" ? input.name : "",
      quantity: typeof input.quantity === "string" ? input.quantity : "",
    }));
}

function parseStageInputsFromSearchParams(searchParams) {
  try {
    const parsed = JSON.parse(searchParams?.get("cycleStageInputs") ?? "{}");
    return parsed && typeof parsed === "object" && !Array.isArray(parsed) ? parsed : {};
  } catch {
    return {};
  }
}

function createCycleDraft(searchParams) {
  const selectedStages = (searchParams?.get("cycleStages") ?? "").split(",").filter(Boolean);
  const savedStageInputs = parseStageInputsFromSearchParams(searchParams);
  const stageInputs = Object.fromEntries(selectedStages.map((stage) => {
    const legacyInput = {
      name: searchParams?.get(`cycleInput_${stage}`) ?? "",
      quantity: searchParams?.get(`cycleQuantity_${stage}`) ?? "",
    };
    const source = Object.hasOwn(savedStageInputs, stage) ? savedStageInputs[stage] : legacyInput;
    const normalized = normalizeStageInputList(source);
    return [stage, normalized.some((input) => input.name || input.quantity) ? normalized : []];
  }));
  let overlapDecisions = {};
  try {
    overlapDecisions = normalizeOverlapDecisions(JSON.parse(searchParams?.get("cycleOverlaps") ?? "{}"));
  } catch {
    overlapDecisions = {};
  }
  return {
    plotCode: searchParams?.get("cyclePlot") ?? "",
    crop: searchParams?.get("cycleCrop") ?? (searchParams?.get("scope") === "specific" ? searchParams?.get("crop") ?? "" : ""),
    season: searchParams?.get("cycleSeason") ?? "",
    startDate: searchParams?.get("cycleStart") ?? "",
    endDate: searchParams?.get("cycleEnd") ?? "",
    area: searchParams?.get("cycleArea") ?? "",
    production: searchParams?.get("cycleProduction") ?? "",
    productivity: searchParams?.get("cycleProductivity") ?? "",
    moisture: searchParams?.get("cycleMoisture") ?? "",
    selectedStages,
    stageInputs,
    overlapDecisions,
    status: searchParams?.get("cycleStatus") === "completed" ? "completed" : "draft",
  };
}

function normalizeCycleSnapshot(cycle, number) {
  const selectedStages = Array.isArray(cycle.selectedStages) ? cycle.selectedStages.filter((stage) => typeof stage === "string") : [];
  const sourceInputs = cycle.stageInputs && typeof cycle.stageInputs === "object" ? cycle.stageInputs : {};
  const stageInputs = Object.fromEntries(selectedStages.map((stage) => [stage, normalizeStageInputList(sourceInputs[stage])]));
  const overlapDecisions = normalizeOverlapDecisions(cycle.overlapDecisions);
  return {
    number: Math.max(1, Number(number) || 1),
    plotCode: typeof cycle.plotCode === "string" ? cycle.plotCode : "",
    crop: typeof cycle.crop === "string" ? cycle.crop : "",
    season: typeof cycle.season === "string" ? cycle.season : "",
    startDate: typeof cycle.startDate === "string" ? cycle.startDate : "",
    endDate: typeof cycle.endDate === "string" ? cycle.endDate : "",
    area: typeof cycle.area === "string" ? cycle.area : "",
    production: typeof cycle.production === "string" ? cycle.production : "",
    productivity: typeof cycle.productivity === "string" ? cycle.productivity : "",
    moisture: typeof cycle.moisture === "string" ? cycle.moisture : "",
    selectedStages,
    stageInputs,
    overlapDecisions,
  };
}

function createCompletedCycles(searchParams) {
  try {
    const parsed = JSON.parse(searchParams?.get("completedCycles") ?? "[]");
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter((cycle) => cycle && typeof cycle.crop === "string" && typeof cycle.season === "string")
      .map((cycle, index) => normalizeCycleSnapshot(cycle, cycle.number ?? index + 1));
  } catch {
    return [];
  }
}

function normalizeStageCopy(copy) {
  if (!copy || typeof copy !== "object") return null;
  const stageId = typeof copy.stageId === "string" ? copy.stageId : "";
  const destinationType = ["cycle", "plot"].includes(copy.destinationType) ? copy.destinationType : "";
  const destinationId = typeof copy.destinationId === "string" || typeof copy.destinationId === "number"
    ? String(copy.destinationId)
    : "";
  const destinationLabel = typeof copy.destinationLabel === "string" ? copy.destinationLabel : "";
  if (!stageId || !destinationType || !destinationId || !destinationLabel) return null;
  return {
    stageId,
    destinationType,
    destinationId,
    destinationLabel,
    inputs: normalizeStageInputList(copy.inputs),
  };
}

function createStageCopies(searchParams) {
  try {
    const parsed = JSON.parse(searchParams?.get("stageCopies") ?? "[]");
    return Array.isArray(parsed) ? parsed.map(normalizeStageCopy).filter(Boolean) : [];
  } catch {
    return [];
  }
}

function parseCollection(searchParams, parameter) {
  try {
    const parsed = JSON.parse(searchParams?.get(parameter) ?? "[]");
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function createExportDraft(searchParams) {
  const availableModules = new Set(exportModuleCatalog.map((module) => module.id));
  const selectedModules = (searchParams?.get("exportModules") ?? exportModuleCatalog.map((module) => module.id).join(","))
    .split(",")
    .filter((module) => availableModules.has(module));
  return {
    format: searchParams?.get("exportFormat") === "icv" ? "icv" : "pdf",
    scope: searchParams?.get("exportScope") ?? "inventory",
    modules: selectedModules.length ? selectedModules : exportModuleCatalog.map((module) => module.id),
    confirmed: searchParams?.get("exportConfirmed") === "1",
  };
}

function createExportRecords(searchParams) {
  return parseCollection(searchParams, "exports").flatMap((record) => {
    if (!record || typeof record !== "object" || typeof record.id !== "string") return [];
    return [{
      id: record.id,
      revision: Math.max(1, Number(record.revision) || 1),
      format: record.format === "ICV" ? "ICV" : "PDF",
      scopeLabel: typeof record.scopeLabel === "string" ? record.scopeLabel : "Inventário completo",
      modules: Array.isArray(record.modules) ? record.modules.filter((module) => typeof module === "string") : [],
      createdAt: typeof record.createdAt === "string" ? record.createdAt : "Gerado nesta sessão",
    }];
  });
}

function createRevisionHistory(searchParams) {
  return parseCollection(searchParams, "revisionHistory").flatMap((revision) => {
    const number = Number(revision?.number);
    if (!revision || typeof revision !== "object" || !Number.isInteger(number) || number < 1) return [];
    return [{
      number,
      status: revision.status === "draft" ? "draft" : "final",
      note: typeof revision.note === "string" ? revision.note : "",
      snapshot: normalizeRevisionSnapshot(revision.snapshot),
    }];
  });
}

function normalizeRevisionSnapshot(snapshot) {
  if (!snapshot || typeof snapshot !== "object" || !snapshot.inventory || !Array.isArray(snapshot.cycles)) return null;
  const inventory = snapshot.inventory;
  return {
    inventory: {
      name: typeof inventory.name === "string" ? inventory.name : "",
      startDate: typeof inventory.startDate === "string" ? inventory.startDate : "",
      endDate: typeof inventory.endDate === "string" ? inventory.endDate : "",
      cropScope: inventory.cropScope === "specific" ? "specific" : "all",
      specificCrop: typeof inventory.specificCrop === "string" ? inventory.specificCrop : "",
      territorialMode: inventory.territorialMode === "without-plots" ? "without-plots" : "with-plots",
      selectedPlots: Array.isArray(inventory.selectedPlots) ? inventory.selectedPlots.filter((plot) => typeof plot === "string") : [],
    },
    cycles: snapshot.cycles
      .filter((cycle) => cycle && typeof cycle === "object")
      .map((cycle, index) => normalizeCycleSnapshot(cycle, cycle.number ?? index + 1)),
  };
}

function stageCopyKey(copy) {
  return `${copy.stageId}:${copy.destinationType}:${copy.destinationId}`;
}

function cloneStageInputs(inputs) {
  return normalizeStageInputList(inputs).map((input) => ({ ...input }));
}

function applyStageCopyToCycle(cycle, copy) {
  if (!cycle.selectedStages.includes(copy.stageId)) cycle.selectedStages = [...cycle.selectedStages, copy.stageId];
  cycle.stageInputs = { ...cycle.stageInputs, [copy.stageId]: cloneStageInputs(copy.inputs) };
}

function applyStageCopyToCompletedCycle(copy) {
  if (copy.destinationType !== "cycle") return;
  const cycle = state.completedCycles.find((candidate) => String(candidate.number) === copy.destinationId);
  if (!cycle) return;
  applyStageCopyToCycle(cycle, copy);
}

function applyPendingStageCopiesForPlot(plotCode) {
  if (!plotCode) return;
  const pendingCopies = state.stageCopies.filter((copy) => copy.destinationType === "plot" && copy.destinationId === plotCode);
  if (!pendingCopies.length) return;
  pendingCopies.forEach((copy) => applyStageCopyToCycle(state.cycleDraft, copy));
  const appliedKeys = new Set(pendingCopies.map(stageCopyKey));
  state.stageCopies = state.stageCopies.filter((copy) => !appliedKeys.has(stageCopyKey(copy)));
}

const cycleStageCatalog = [
  { id: "correction", label: "Correção", example: "Calcário, gesso e condicionadores" },
  { id: "planting", label: "Plantio ou semeadura", example: "Sementes, mudas, inoculantes e tratamento" },
  { id: "fertilization", label: "Fertilização", example: "Fertilizantes de base e cobertura" },
  { id: "irrigation", label: "Irrigação", example: "Água, energia e horas de operação" },
  { id: "crop-protection", label: "Defensivos", example: "Herbicidas, fungicidas e inseticidas" },
  { id: "harvest", label: "Colheita", example: "Operações, combustíveis e materiais" },
  { id: "internal-transport", label: "Transporte interno", example: "Deslocamentos dentro da Fazenda" },
];
const supportedCycleCrops = ["Soja", "Milho", "Braquiária", "Algodão"];

const cycleSteps = ["identification", "production", "inputs", "conclusion"];
const cycleStepLabels = {
  identification: "Identificação",
  production: "Produção",
  inputs: "Insumos",
  conclusion: "Conclusão",
};
const inventorySections = ["overview", "cycles", "results", "exports"];

function inventorySectionFrom(searchParams) {
  const section = searchParams.get("inventorySection") ?? "cycles";
  return inventorySections.includes(section) ? section : "cycles";
}

function revisionStatusFrom(searchParams) {
  if (searchParams.get("revisionStatus") === "final") return "final";
  return "draft";
}

const initialRevisionNumber = Math.max(1, Number(params.get("revision")) || 1);
const initialRevisionStatus = revisionStatusFrom(params);

const state = {
  projectId: params.get("project"),
  farmId: params.get("farm"),
  tab: params.get("tab") ?? "overview",
  screen: params.get("screen"),
  preparationStep: params.get("step") ?? "identity",
  searchOpen: false,
  profileOpen: false,
  searchTerm: "",
  selectedPlot: null,
  inventoryDraft: createInventoryDraft(params),
  formErrors: [],
  inlinePlotOpen: false,
  newPlot: { code: "", name: "", area: "" },
  environmentAdjustmentOpen: params.get("adjust") === "1",
  dependentDataStarted: params.get("started") === "1",
  pendingMode: null,
  restartNotice: false,
  inventorySection: inventorySectionFrom(params),
  cycleStep: params.get("cycleStep") ?? "identification",
  cycleDraft: createCycleDraft(params),
  completedCycles: createCompletedCycles(params),
  stageCopies: createStageCopies(params),
  stageCopyDraft: null,
  cycleErrors: [],
  cyclePeriodConflict: false,
  cycleNumber: Math.max(1, Number(params.get("cycleNumber")) || 1),
  cycleOutcome: ["plot-completed", "entry-ended"].includes(params.get("cycleOutcome")) ? params.get("cycleOutcome") : null,
  autosaveStatus: "idle",
  resultPreview: null,
  revisionNumber: initialRevisionNumber,
  revisionStatus: initialRevisionStatus,
  currentFinalRevision: Math.max(0, Number(params.get("currentRevision")) || (initialRevisionStatus === "final" ? initialRevisionNumber : 0)),
  revisionBase: Math.max(0, Number(params.get("revisionBase")) || 0),
  revisionNote: params.get("revisionNote") ?? "",
  revisionHistory: createRevisionHistory(params),
  exportDraft: createExportDraft(params),
  exportRecords: createExportRecords(params),
  lastExportId: null,
  exportPreviewId: null,
  revisionPreviewNumber: null,
};

const autosaveKeyPrefix = "agricycle.prototype.inventory";

function autosaveKey(projectId, farmId) {
  return `${autosaveKeyPrefix}:${projectId}:${farmId}`;
}

function readSavedInventory(projectId, farmId) {
  if (!projectId || !farmId) return null;
  try {
    const parsed = JSON.parse(localStorage.getItem(autosaveKey(projectId, farmId)) ?? "null");
    if (!parsed || typeof parsed.path !== "string") return null;
    const url = new URL(parsed.path, window.location.origin);
    if (url.origin !== window.location.origin
      || url.searchParams.get("project") !== projectId
      || url.searchParams.get("farm") !== farmId
      || !["inventory-preparation", "first-cycle"].includes(url.searchParams.get("screen"))) return null;
    return { ...parsed, path: `${url.pathname}${url.search}` };
  } catch {
    return null;
  }
}

function updateAutosaveIndicator() {
  const indicator = document.querySelector("#autosave-indicator");
  if (!indicator) return;
  indicator.dataset.state = state.autosaveStatus;
  indicator.textContent = autosaveStatusText();
}

function autosaveStatusText() {
  const messages = {
    idle: "Salvamento automático local",
    saving: "Salvando alterações...",
    saved: "Salvo neste navegador",
    error: "Falha ao salvar neste navegador",
  };
  return messages[state.autosaveStatus] ?? messages.idle;
}

function scheduleAutosave() {
  if (!state.projectId || !state.farmId || !["inventory-preparation", "first-cycle"].includes(state.screen)) return;
  state.autosaveStatus = "saving";
  updateAutosaveIndicator();
  window.clearTimeout(scheduleAutosave.timeout);
  const currentStep = cycleSteps.includes(state.cycleStep) ? state.cycleStep : "identification";
  const status = state.cycleDraft.status === "completed"
    ? "Concluído"
    : state.screen === "inventory-preparation" || currentCycleHasProgress() ? "Em preenchimento" : "Não iniciado";
  const saved = {
    path: `${window.location.pathname}${window.location.search}`,
    inventoryName: state.inventoryDraft.name || "Inventário demonstrativo",
    startDate: state.inventoryDraft.startDate,
    endDate: state.inventoryDraft.endDate,
    status,
    cycleNumber: state.cycleNumber,
    cycleStep: currentStep,
    cycleStepLabel: cycleStepLabels[currentStep],
    savedAt: new Date().toISOString(),
  };
  const storageKey = autosaveKey(state.projectId, state.farmId);
  scheduleAutosave.timeout = window.setTimeout(() => {
    try {
      localStorage.setItem(storageKey, JSON.stringify(saved));
      state.autosaveStatus = "saved";
    } catch {
      state.autosaveStatus = "error";
    }
    updateAutosaveIndicator();
  }, 180);
}

function autosaveIndicator() {
  return `<span class="autosave-indicator" id="autosave-indicator" data-state="${state.autosaveStatus}" role="status" aria-live="polite">${autosaveStatusText()}</span>`;
}

function isPositiveDecimal(value) {
  const normalized = String(value).trim().replace(",", ".");
  if (!/^\d+(?:\.\d+)?$/.test(normalized)) return false;
  const numericValue = Number(normalized);
  return Number.isFinite(numericValue) && numericValue > 0;
}

function cycleProductionErrors() {
  return isPositiveDecimal(state.cycleDraft.production)
    ? []
    : ["Informe a produção total do Ciclo com um valor numérico maior que zero."];
}

function cycleCropsForInventory() {
  return state.inventoryDraft.cropScope === "specific"
    ? [state.inventoryDraft.specificCrop].filter(Boolean)
    : supportedCycleCrops;
}

const overlapOccupationLabels = {
  intercropped: "Mesma área em consórcio",
  "separate-areas": "Áreas separadas",
};

function cyclesOverlap(first, second) {
  return Boolean(
    first.startDate
    && first.endDate
    && second.startDate
    && second.endDate
    && first.startDate <= second.endDate
    && second.startDate <= first.endDate,
  );
}

function overlappingCompletedCycles() {
  const cycle = state.cycleDraft;
  return state.completedCycles.filter((completed) => {
    if (completed.number === state.cycleNumber) return false;
    const sameTerritory = state.inventoryDraft.territorialMode === "without-plots"
      || (cycle.plotCode && completed.plotCode === cycle.plotCode);
    return sameTerritory && cyclesOverlap(cycle, completed);
  });
}

function missingOverlapDecisions() {
  return overlappingCompletedCycles().filter((completed) => !overlapOccupationLabels[state.cycleDraft.overlapDecisions[completed.number]]);
}

function pruneOverlapDecisions() {
  const activeNumbers = new Set(overlappingCompletedCycles().map((completed) => String(completed.number)));
  const next = Object.fromEntries(
    Object.entries(state.cycleDraft.overlapDecisions).filter(([number]) => activeNumbers.has(number)),
  );
  const changed = JSON.stringify(next) !== JSON.stringify(state.cycleDraft.overlapDecisions);
  state.cycleDraft.overlapDecisions = next;
  return changed;
}

function formatOverlapRelation(number, occupation) {
  return `${overlapOccupationLabels[occupation]} com o Ciclo ${String(number).padStart(2, "0")}`;
}

function resetCycleState({ plotCode = "", crop = "", number = 1 } = {}) {
  state.cycleStep = "identification";
  state.cycleDraft = createCycleDraft();
  state.cycleDraft.plotCode = plotCode;
  state.cycleDraft.crop = crop;
  applyPendingStageCopiesForPlot(plotCode);
  state.cycleErrors = [];
  state.cyclePeriodConflict = false;
  state.cycleNumber = number;
  state.cycleOutcome = null;
}

function archiveCurrentCycle() {
  const snapshot = normalizeCycleSnapshot(state.cycleDraft, state.cycleNumber);
  const relatedCycles = state.completedCycles
    .filter((completed) => completed.number !== state.cycleNumber)
    .map((completed) => {
      const occupation = snapshot.overlapDecisions[completed.number];
      if (!occupation) return completed;
      return {
        ...completed,
        overlapDecisions: {
          ...completed.overlapDecisions,
          [snapshot.number]: occupation,
        },
      };
    });
  state.completedCycles = [
    ...relatedCycles,
    snapshot,
  ].sort((first, second) => first.number - second.number);
}

function hasDependentCycleData() {
  return Boolean(
    state.dependentDataStarted
    || state.completedCycles.length
    || state.cycleNumber > 1
    || state.cycleOutcome
    || state.cycleDraft.status === "completed"
    || cycleDraftHasEnteredData({ includeTerritory: true })
  );
}

function cycleDraftHasEnteredData({ includeTerritory = false } = {}) {
  const cycle = state.cycleDraft;
  const cropWasEntered = Boolean(cycle.crop) && (
    state.inventoryDraft.cropScope !== "specific"
    || cycle.crop !== state.inventoryDraft.specificCrop
  );
  return Boolean(
    cropWasEntered
    || (includeTerritory && cycle.plotCode)
    || cycle.season
    || cycle.startDate
    || cycle.endDate
    || cycle.area
    || cycle.production
    || cycle.productivity
    || cycle.moisture
    || cycle.selectedStages.length
  );
}

function currentCycleHasProgress() {
  return Boolean(
    state.cycleStep !== "identification"
    || state.cycleDraft.status === "completed"
    || cycleDraftHasEnteredData()
  );
}

function restoreCustomPlotsToFarm() {
  const project = projects.find((item) => item.id === state.projectId);
  const farm = project?.farms.find((item) => item.id === state.farmId);
  if (!farm) return;
  state.inventoryDraft.customPlots.forEach((plot) => {
    if (!farm.plots.some((item) => item.code === plot.code)) farm.plots.push(plot);
  });
}

restoreCustomPlotsToFarm();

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

function agriMark(name, size = 20) {
  const paths = {
    farm: '<path d="M4 16c3-5 8-8 16-9M4 11c4-3 9-5 15-5"/><path d="M5 20c3-3 8-5 15-5"/>',
    field: '<path d="M3 18c4-5 8-7 18-8M3 13c5-4 10-6 18-6M4 7c4-2 9-3 15-3"/>',
    inventory: '<path d="M7 3h10l2 3v15H7z"/><path d="M10 9c2-2 4-2 6-2-1 3-3 5-6 5M10 16h6"/>',
    document: '<path d="M7 3h8l3 4v14H7z"/><path d="M15 3v5h4M10 13c2-2 4-2 6-2-1 3-3 4-6 4"/>',
  };
  return `<svg class="agri-mark" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] ?? paths.field}</svg>`;
}

function directionMark() {
  return '<span class="direction-mark" aria-hidden="true">↗</span>';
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
  if (state.screen) next.set("screen", state.screen);
  if (state.screen === "inventory-preparation") next.set("step", state.preparationStep);
  if (["inventory-preparation", "first-cycle"].includes(state.screen)) {
    const draft = state.inventoryDraft;
    if (draft.name) next.set("inventory", draft.name);
    if (draft.startDate) next.set("start", draft.startDate);
    if (draft.endDate) next.set("end", draft.endDate);
    next.set("scope", draft.cropScope);
    if (draft.cropScope === "specific" && draft.specificCrop) next.set("crop", draft.specificCrop);
    next.set("mode", draft.territorialMode);
    if (draft.selectedPlots.length) next.set("plots", draft.selectedPlots.join(","));
    if (draft.adjustedPrecipitation) next.set("precipitation", draft.adjustedPrecipitation);
    soilFieldCatalog.forEach((field) => {
      const value = draft.inventorySoilAdjustments[field.property];
      if (value) next.set(field.parameter, value);
    });
    Object.entries(draft.plotSoilAdjustments).forEach(([code, values]) => {
      soilFieldCatalog.forEach((field) => {
        if (values?.[field.property]) next.set(`${field.parameter}_${code}`, values[field.property]);
      });
    });
    if (draft.customPlots.length) next.set("customPlots", JSON.stringify(draft.customPlots));
    if (state.completedCycles.length) next.set("completedCycles", JSON.stringify(state.completedCycles));
    if (state.stageCopies.length) next.set("stageCopies", JSON.stringify(state.stageCopies));
  }
  if (state.screen === "first-cycle") {
    if (state.inventorySection !== "cycles") next.set("inventorySection", state.inventorySection);
    if (state.revisionNumber > 1) next.set("revision", String(state.revisionNumber));
    next.set("revisionStatus", state.revisionStatus);
    if (state.currentFinalRevision > 0) next.set("currentRevision", String(state.currentFinalRevision));
    if (state.revisionBase) next.set("revisionBase", String(state.revisionBase));
    if (state.revisionNote) next.set("revisionNote", state.revisionNote);
    if (state.revisionHistory.length) next.set("revisionHistory", JSON.stringify(state.revisionHistory));
    if (state.exportRecords.length) next.set("exports", JSON.stringify(state.exportRecords));
    if (state.exportDraft.format !== "pdf") next.set("exportFormat", state.exportDraft.format);
    if (state.exportDraft.scope !== "inventory") next.set("exportScope", state.exportDraft.scope);
    const allExportModules = exportModuleCatalog.map((module) => module.id);
    if (state.exportDraft.modules.join(",") !== allExportModules.join(",")) next.set("exportModules", state.exportDraft.modules.join(","));
    if (state.exportDraft.confirmed) next.set("exportConfirmed", "1");
    next.set("cycleStep", state.cycleStep);
    if (state.cycleNumber > 1) next.set("cycleNumber", String(state.cycleNumber));
    if (state.cycleOutcome) next.set("cycleOutcome", state.cycleOutcome);
    const cycle = state.cycleDraft;
    if (cycle.plotCode) next.set("cyclePlot", cycle.plotCode);
    if (cycle.crop) next.set("cycleCrop", cycle.crop);
    if (cycle.season) next.set("cycleSeason", cycle.season);
    if (cycle.startDate) next.set("cycleStart", cycle.startDate);
    if (cycle.endDate) next.set("cycleEnd", cycle.endDate);
    if (cycle.area) next.set("cycleArea", cycle.area);
    if (cycle.production) next.set("cycleProduction", cycle.production);
    if (cycle.productivity) next.set("cycleProductivity", cycle.productivity);
    if (cycle.moisture) next.set("cycleMoisture", cycle.moisture);
    if (cycle.selectedStages.length) next.set("cycleStages", cycle.selectedStages.join(","));
    if (cycle.selectedStages.length) {
      const stageInputs = Object.fromEntries(
        cycle.selectedStages.map((stage) => [stage, normalizeStageInputList(cycle.stageInputs[stage])]),
      );
      next.set("cycleStageInputs", JSON.stringify(stageInputs));
      cycle.selectedStages.forEach((stage) => {
        const [firstInput] = stageInputs[stage];
        if (firstInput?.name) next.set(`cycleInput_${stage}`, firstInput.name);
        if (firstInput?.quantity) next.set(`cycleQuantity_${stage}`, firstInput.quantity);
      });
    }
    if (Object.keys(cycle.overlapDecisions).length) next.set("cycleOverlaps", JSON.stringify(cycle.overlapDecisions));
    if (cycle.status === "completed") next.set("cycleStatus", "completed");
  }
  if (state.screen === "inventory-preparation" && state.dependentDataStarted) next.set("started", "1");
  if (state.screen === "inventory-preparation" && state.environmentAdjustmentOpen) next.set("adjust", "1");
  const url = next.size ? `?${next}` : window.location.pathname;
  history[replace ? "replaceState" : "pushState"](null, "", url);
  scheduleAutosave();
}

function navigate({ projectId = null, farmId = null, tab = "overview" }, replace = false) {
  state.projectId = projectId;
  state.farmId = farmId;
  state.tab = tab;
  state.screen = null;
  state.searchOpen = false;
  state.profileOpen = false;
  state.selectedPlot = null;
  state.resultPreview = null;
  state.exportPreviewId = null;
  state.revisionPreviewNumber = null;
  updateUrl(replace);
  render();
  window.scrollTo({ top: 0, behavior: "auto" });
}

function openNewInventory() {
  state.screen = "inventory-preparation";
  state.preparationStep = "identity";
  state.inventoryDraft = createInventoryDraft();
  state.formErrors = [];
  state.inlinePlotOpen = false;
  state.newPlot = { code: "", name: "", area: "" };
  state.environmentAdjustmentOpen = false;
  state.dependentDataStarted = false;
  state.pendingMode = null;
  state.restartNotice = false;
  state.resultPreview = null;
  state.exportPreviewId = null;
  state.revisionPreviewNumber = null;
  state.inventorySection = "cycles";
  state.completedCycles = [];
  state.stageCopies = [];
  state.stageCopyDraft = null;
  state.revisionNumber = 1;
  state.revisionStatus = "draft";
  state.currentFinalRevision = 0;
  state.revisionBase = 0;
  state.revisionNote = "";
  state.revisionHistory = [];
  state.exportDraft = createExportDraft();
  state.exportRecords = [];
  state.lastExportId = null;
  resetCycleState();
  updateUrl();
  render();
  window.scrollTo({ top: 0, behavior: "auto" });
}

function showToast(message) {
  const region = document.querySelector("#toast-region");
  region.innerHTML = `<div class="toast"><span>${message}</span></div>`;
  window.clearTimeout(showToast.timeout);
  showToast.timeout = window.setTimeout(() => { region.innerHTML = ""; }, 2600);
}

function renderStatusBadge(inventoryStatus) {
  const tone = ["Finalizado", "Concluído"].includes(inventoryStatus) ? "done" : inventoryStatus === "Pronto para revisar" ? "review" : "active";
  return `<span class="status status-${tone}">${inventoryStatus}</span>`;
}

function header() {
  return `<header class="app-header">
    <button class="brand-button" data-route="projects" aria-label="Ir para Projetos">
      <img src="/assets/agricycle-logo.svg" alt="Agricycle" />
      <span>Novo fluxo de inventário</span>
    </button>
    <div class="header-context">${state.farmId ? `<span>Ambiente da Fazenda</span><strong>${currentFarm()?.name ?? "Fazenda"}</strong>` : state.projectId ? `<span>Projeto atual</span><strong>${currentProject()?.name ?? "Projeto"}</strong>` : `<span>Área de trabalho</span><strong>Projetos do Assistente técnico</strong>`}</div>
    <div class="header-actions">
      <button class="search-button" data-action="toggle-search">Buscar</button>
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
    <div class="search-head"><div><input id="global-search" value="${escapeHtml(state.searchTerm)}" placeholder="Buscar Projeto ou Fazenda" autocomplete="off" autofocus /></div><button class="search-close-button" data-action="toggle-search">Fechar</button></div>
    <p>A busca usa somente os dados simulados deste protótipo.</p>
    <div class="search-results">${matches.slice(0, 6).map((item) => `<button data-search-project="${item.projectId}" ${item.farmId ? `data-search-farm="${item.farmId}"` : ""}><small>${item.type}</small><strong>${item.name}</strong>${directionMark()}</button>`).join("") || `<span>Nenhum resultado encontrado.</span>`}</div>
  </section>`;
}

function breadcrumb(items) {
  return `<nav class="breadcrumbs" aria-label="Caminho atual">${items.map((item, index) => `${index ? '<span aria-hidden="true">/</span>' : ""}${item.route ? `<button data-route="${item.route}" ${item.projectId ? `data-breadcrumb-project="${item.projectId}"` : ""}>${item.label}</button>` : `<strong aria-current="page">${item.label}</strong>`}`).join("")}</nav>`;
}

function projectsScreen() {
  return `<main class="workspace projects-screen">
    ${breadcrumb([{ label: "Projetos" }])}
    <section class="projects-intro">
      <div class="intro-copy"><h1>Projetos que você acompanha</h1><p>Cada Projeto organiza as Fazendas sob sua responsabilidade. Os dados agrícolas continuam separados em cada ambiente.</p></div>
      <div class="project-register"><strong>03</strong><span>Projetos em Mato Grosso</span><ol><li>Médio-norte</li><li>Oeste</li><li>Araguaia</li></ol></div>
    </section>
    <div class="section-heading"><h2>Pastas de Fazendas</h2><p>${projects.length} Projetos ativos</p></div>
    <section class="project-list" aria-label="Projetos">
      ${projects.map((project, index) => `<article class="project-row">
        <div class="project-index">0${index + 1}</div>
        <div class="project-name"><small>${project.region}</small><h3>${project.name}</h3><span>${project.farms.length} ${project.farms.length === 1 ? "Fazenda" : "Fazendas"} sob sua responsabilidade</span></div>
        <div class="project-owner"><span><small>Assistente técnico</small><strong>${project.coordinator}</strong></span></div>
        <button class="open-button" data-project-id="${project.id}">Abrir Projeto ${directionMark()}</button>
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
        <button class="open-button" data-farm-id="${farm.id}">Entrar na Fazenda ${directionMark()}</button>
      </article>`).join("")}
    </section>
    <aside class="project-boundary"><div><strong>Nenhuma consolidação agrícola neste nível</strong><p>Os detalhes exibidos servem somente para localizar a Fazenda correta. Cálculos e entregas começam dentro dela.</p></div></aside>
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
    <nav aria-label="Áreas da Fazenda">${tabs.map(([key, label]) => `<button class="${state.tab === key ? "active" : ""}" data-tab="${key}" ${state.tab === key ? 'aria-current="page"' : ""}>${agriMark(key === "overview" ? "farm" : key === "inventories" ? "inventory" : key === "plots" ? "field" : "document", 19)}<span>${label}</span></button>`).join("")}</nav>
    <div class="isolation-card"><span>Dados desta Fazenda</span><strong>Ambiente isolado</strong><p>Nenhuma informação de outras Fazendas entra nesta área.</p></div>
  </aside>`;
}

function overviewTab(farm) {
  const saved = readSavedInventory(state.projectId, farm.id);
  const current = saved ? {
    name: saved.inventoryName,
    period: saved.startDate && saved.endDate ? `${saved.startDate} a ${saved.endDate}` : "Período em preparação",
    scope: "Cenário salvo localmente",
    status: saved.status,
    version: "rascunho",
  } : farm.inventories[0];
  const resumePoint = saved
    ? `Último ponto salvo: Ciclo ${String(saved.cycleNumber).padStart(2, "0")} · ${saved.cycleStepLabel}.`
    : "Último ponto simulado: preparação do escopo territorial.";
  const resumeAction = saved ? "resume-saved-inventory" : "future-inventory";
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
        <div class="panel-heading"><div>${agriMark("inventory", 22)}<span><small>Retomar trabalho</small><h2>${current?.name ?? "Nenhum Inventário iniciado"}</h2></span></div>${current ? renderStatusBadge(current.status) : ""}</div>
        ${current ? `<div class="inventory-route"><span><small>Período</small><strong>${current.period}</strong></span><span><small>Abrangência</small><strong>${current.scope}</strong></span><span><small>Versão</small><strong>${current.version}</strong></span></div><div class="resume-footer"><p>${escapeHtml(resumePoint)}</p><button class="primary-action" data-action="${resumeAction}">${saved ? "Retomar exatamente daqui" : "Continuar Inventário"} ${directionMark()}</button></div>` : `<p>Esta Fazenda ainda não possui Inventários. A criação será demonstrada no próximo ticket.</p>`}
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
    <div class="farm-page-heading"><div><span class="context-label">Inventários</span><h1 id="farm-page-title">Avaliações independentes no tempo.</h1><p>Períodos podem se sobrepor sem misturar escopo, estado ou versão.</p></div><button class="primary-action" data-action="new-inventory">Novo Inventário</button></div>
    <div class="inventory-list">${farm.inventories.map((inventory) => `<article>
      <div><small>${inventory.version} · ${inventory.scope}</small><h2>${inventory.name}</h2><span>${inventory.period}</span></div>
      <div>${renderStatusBadge(inventory.status)}<button class="text-action" data-action="future-inventory">Abrir ${directionMark()}</button></div>
    </article>`).join("") || `<div class="empty-state"><strong>Nenhum Inventário nesta Fazenda</strong><p>Crie a primeira avaliação quando a preparação do próximo ticket estiver disponível.</p></div>`}</div>
  </section>`;
}

function preparationErrors() {
  if (!state.formErrors.length) return "";
  return `<div class="form-errors" role="alert"><strong>Revise os campos obrigatórios</strong><ul>${state.formErrors.map((error) => `<li>${error}</li>`).join("")}</ul></div>`;
}

function inventoryIdentityErrors() {
  const errors = [];
  if (!state.inventoryDraft.name.trim()) errors.push("Informe um nome para o Inventário.");
  if (!state.inventoryDraft.startDate) errors.push("Informe a data inicial.");
  if (!state.inventoryDraft.endDate) errors.push("Informe a data final.");
  if (state.inventoryDraft.startDate && state.inventoryDraft.endDate && state.inventoryDraft.endDate < state.inventoryDraft.startDate) errors.push("A data final deve ser posterior à data inicial.");
  return errors;
}

function focusFirstInvalidIdentityField() {
  const selector = !state.inventoryDraft.name.trim()
    ? "#inventory-name"
    : !state.inventoryDraft.startDate ? "#inventory-start" : "#inventory-end";
  document.querySelector(selector)?.focus();
}

function inventoryScopeErrors() {
  const errors = [];
  if (state.inventoryDraft.cropScope === "specific" && !state.inventoryDraft.specificCrop) errors.push("Selecione a cultura específica.");
  if (state.inventoryDraft.territorialMode === "with-plots" && !state.inventoryDraft.selectedPlots.length) errors.push("Selecione ao menos um Talhão participante.");
  const farm = currentFarm();
  const unknownPlot = state.inventoryDraft.selectedPlots.find((code) => !farm?.plots.some((plot) => plot.code === code));
  if (state.inventoryDraft.territorialMode === "with-plots" && unknownPlot) errors.push(`O Talhão ${unknownPlot} não pertence a esta Fazenda.`);
  return errors;
}

function preparationIdentityStep() {
  const { name, startDate, endDate } = state.inventoryDraft;
  return `<div class="preparation-heading"><span>Etapa 1 de 3</span><h2 id="preparation-title">Qual avaliação você vai preparar?</h2><p>O nome ajuda na retomada. As datas definem o período exato do Inventário.</p></div>
    ${preparationErrors()}
    <div class="form-grid">
      <label class="field field-wide" for="inventory-name"><span>Nome do Inventário</span><input id="inventory-name" data-inventory-field="name" value="${escapeHtml(name)}" placeholder="Ex.: Inventário 2025/26" autocomplete="off" required /></label>
      <label class="field" for="inventory-start"><span>Data inicial</span><input id="inventory-start" data-inventory-field="startDate" type="date" value="${escapeHtml(startDate)}" required /></label>
      <label class="field" for="inventory-end"><span>Data final</span><input id="inventory-end" data-inventory-field="endDate" type="date" value="${escapeHtml(endDate)}" required /></label>
    </div>
    <div class="preparation-actions"><button class="text-action" data-action="cancel-inventory-preparation">Cancelar</button><button class="primary-action" data-action="continue-inventory-identity">Continuar para o escopo ${directionMark()}</button></div>`;
}

function preparationScopeStep(farm) {
  const draft = state.inventoryDraft;
  return `<div class="preparation-heading"><span>Etapa 2 de 3</span><h2 id="preparation-title">Defina a abrangência e o modo territorial.</h2><p>As duas escolhas organizam o Inventário inteiro, sem montar os Ciclos antecipadamente.</p></div>
    ${preparationErrors()}
    <section class="choice-section" aria-labelledby="crop-scope-title">
      <div class="choice-heading"><h3 id="crop-scope-title">Abrangência cultural</h3><p>Você pode avaliar todas as culturas do período ou uma cultura específica.</p></div>
      <div class="choice-grid">
        <button class="choice-card ${draft.cropScope === "all" ? "selected" : ""}" data-scope="all"><small>Escopo completo</small><strong>Todas as culturas</strong><span>O Inventário considera os Ciclos cadastrados no período.</span></button>
        <button class="choice-card ${draft.cropScope === "specific" ? "selected" : ""}" data-scope="specific"><small>Recorte cultural</small><strong>Uma cultura específica</strong><span>Somente a cultura escolhida fará parte desta avaliação.</span></button>
      </div>
      ${draft.cropScope === "specific" ? `<label class="field specific-crop-field" for="specific-crop"><span>Cultura avaliada</span><select id="specific-crop" data-inventory-field="specificCrop"><option value="">Selecione</option>${["Soja", "Milho", "Braquiária", "Algodão"].map((crop) => `<option ${draft.specificCrop === crop ? "selected" : ""}>${crop}</option>`).join("")}</select></label>` : ""}
    </section>
    <section class="choice-section" aria-labelledby="territorial-mode-title">
      <div class="choice-heading"><h3 id="territorial-mode-title">Modo territorial</h3><p>Escolha como os Ciclos produtivos serão organizados nesta Fazenda.</p></div>
      <div class="choice-grid">
        <button class="choice-card ${draft.territorialMode === "with-plots" ? "selected" : ""}" data-mode="with-plots"><small>Recorte permanente</small><strong>Com Talhões</strong><span>Selecione os Talhões já cadastrados na Fazenda.</span></button>
        <button class="choice-card ${draft.territorialMode === "without-plots" ? "selected" : ""}" data-mode="without-plots"><small>Fluxo simplificado</small><strong>Sem Talhões</strong><span>Cada Ciclo será informado diretamente na Fazenda.</span></button>
      </div>
      ${state.restartNotice ? `<aside class="restart-notice" role="status"><strong>O conteúdo dependente foi reiniciado.</strong><p>O novo modo territorial está ativo e o Inventário pode ser organizado novamente.</p></aside>` : ""}
      <div class="dependent-data-simulation"><div><strong>${state.dependentDataStarted ? "Dados dependentes simulados" : "Testar uma troca tardia"}</strong><span>${state.dependentDataStarted ? "A troca de modo agora exige confirmação." : "Simule o início dos dados para conferir a proteção contra perda de conteúdo."}</span></div><button class="text-action" data-action="${state.dependentDataStarted ? "clear-dependent-data" : "simulate-dependent-data"}">${state.dependentDataStarted ? "Remover simulação" : "Simular dados iniciados"}</button></div>
      ${draft.territorialMode === "with-plots" ? `<div class="plot-selection">
        <div class="choice-heading"><h3>Talhões participantes</h3><p>Estes cadastros permanecem na Fazenda e podem ser reutilizados em outros Inventários.</p></div>
        ${farm.plots.map((plot) => `<button data-select-plot="${plot.code}" class="plot-choice ${draft.selectedPlots.includes(plot.code) ? "selected" : ""}"><span>${plot.code}</span><strong>${plot.name}</strong><small>${plot.area} · ${plot.crop}</small></button>`).join("")}
        <button class="add-plot-button" data-action="add-plot-inline">+ Cadastrar Talhão ausente</button>
        ${state.inlinePlotOpen ? `<div class="inline-plot-form">
          <div class="choice-heading"><h3>Novo Talhão da Fazenda</h3><p>O cadastro ficará disponível para esta e outras avaliações simuladas.</p></div>
          <label class="field" for="new-plot-code"><span>Código</span><input id="new-plot-code" data-new-plot-field="code" value="${escapeHtml(state.newPlot.code)}" placeholder="Ex.: E05" /></label>
          <label class="field" for="new-plot-name"><span>Nome do Talhão</span><input id="new-plot-name" data-new-plot-field="name" value="${escapeHtml(state.newPlot.name)}" placeholder="Ex.: Capão novo" /></label>
          <label class="field" for="new-plot-area"><span>Área (ha)</span><input id="new-plot-area" data-new-plot-field="area" value="${escapeHtml(state.newPlot.area)}" inputmode="decimal" /></label>
          <div class="inline-plot-actions"><button class="text-action" data-action="cancel-plot-inline">Cancelar</button><button class="primary-action" data-action="save-plot-inline">Cadastrar e incluir</button></div>
        </div>` : ""}
      </div>` : `<aside class="without-plots-note"><strong>Preenchimento diretamente na Fazenda</strong><p>A seleção territorial não aparece. Cada cultura do período será detalhada em seu próprio Ciclo produtivo, sem rateio automático.</p></aside>`}
    </section>
    <div class="preparation-actions"><button class="text-action" data-action="back-to-inventory-identity">Voltar</button><button class="primary-action" data-action="continue-inventory-scope">Continuar para o contexto ${directionMark()}</button></div>`;
}

function preparationContextStep(farm) {
  const draft = state.inventoryDraft;
  const territory = draft.territorialMode === "with-plots"
    ? `${draft.selectedPlots.length} ${draft.selectedPlots.length === 1 ? "Talhão selecionado" : "Talhões selecionados"}`
    : "Sem Talhões · ciclos ligados diretamente à Fazenda";
  return `<div class="preparation-heading"><span>Etapa 3 de 3</span><h2 id="preparation-title">Confira o contexto ambiental regional.</h2><p>Os fatores derivados da localização aparecem uma única vez no Inventário e não serão repetidos em cada Ciclo.</p></div>
    <section class="regional-context" data-regional-context>
      <div class="regional-context-heading"><span>Referência territorial simulada</span><h3>Contexto ambiental regional</h3><p>${farm.location} · ${territory}</p></div>
      <dl class="regional-factors">
        <div><dt>Clima predominante</dt><dd>Tropical sazonal</dd><span>Referência regional</span></div>
        <div><dt>Precipitação anual</dt><dd>1.860 mm</dd><span>Referência regional</span></div>
        <div><dt>Solo de referência</dt><dd>Latossolo vermelho</dd><span>Ajustável quando houver dado local</span></div>
      </dl>
      <button class="text-action context-adjust-action" data-action="toggle-environment-adjustment">${state.environmentAdjustmentOpen ? "Usar somente a referência regional" : "Ajustar com informação mais específica"}</button>
      ${state.environmentAdjustmentOpen ? `<div class="environment-adjustment">
        <div class="choice-heading"><h3>Ajustes opcionais</h3><p>Campos vazios continuam usando a referência regional. O ajuste é apenas demonstrativo.</p></div>
        <label class="field" for="adjusted-precipitation"><span>Precipitação anual (mm)</span><input id="adjusted-precipitation" data-inventory-field="adjustedPrecipitation" inputmode="decimal" value="${escapeHtml(draft.adjustedPrecipitation)}" placeholder="1.860" /></label>
        ${draft.territorialMode === "with-plots"
          ? draft.selectedPlots.map((code) => {
            const plot = farm.plots.find((item) => item.code === code);
            const values = draft.plotSoilAdjustments[code] ?? {};
            return `<fieldset class="soil-adjustment-group"><legend><strong>${code} · ${plot?.name ?? "Talhão"}</strong><span>Substituições usadas por todos os Ciclos deste Talhão</span></legend><div class="soil-adjustment-fields">${soilFieldCatalog.map((field) => `<label class="field" for="adjusted-soil-${field.property}-${code}"><span>${field.label}</span><input id="adjusted-soil-${field.property}-${code}" data-plot-soil-code="${code}" data-plot-soil-property="${field.property}" inputmode="decimal" value="${escapeHtml(values[field.property] ?? "")}" placeholder="${field.placeholder}" /></label>`).join("")}</div></fieldset>`;
          }).join("")
          : `<fieldset class="soil-adjustment-group"><legend><strong>Solo do Inventário</strong><span>Referência única para os Ciclos ligados diretamente à Fazenda</span></legend><div class="soil-adjustment-fields">${soilFieldCatalog.map((field) => `<label class="field" for="adjusted-soil-${field.property}"><span>${field.label}</span><input id="adjusted-soil-${field.property}" data-inventory-soil-property="${field.property}" inputmode="decimal" value="${escapeHtml(draft.inventorySoilAdjustments[field.property] ?? "")}" placeholder="${field.placeholder}" /></label>`).join("")}</div></fieldset>`}
      </div>` : ""}
    </section>
    <aside class="preparation-summary"><span>Próximo passo</span><strong>Primeiro Ciclo produtivo</strong><p>A preparação termina aqui. Cultura, datas, área, produção e manejo serão informados dentro do Ciclo.</p></aside>
    <div class="preparation-actions"><button class="text-action" data-action="back-to-inventory-scope">Voltar</button><button class="primary-action" data-action="finish-inventory-preparation">Iniciar primeiro Ciclo ${directionMark()}</button></div>`;
}

function modeChangeDialog() {
  if (!state.pendingMode) return "";
  const destination = state.pendingMode === "with-plots" ? "Com Talhões" : "Sem Talhões";
  return `<div class="modal-backdrop"><section class="mode-dialog" role="dialog" aria-modal="true" aria-labelledby="mode-dialog-title">
    <span class="context-label">Proteção do conteúdo</span>
    <h2 id="mode-dialog-title">Trocar o modo territorial?</h2>
    <p>Já existem dados dependentes deste recorte. Ao mudar para <strong>${destination}</strong>, esse conteúdo será reiniciado porque não há conversão segura entre os modos.</p>
    <div class="mode-dialog-actions"><button class="text-action" data-action="cancel-mode-change">Manter modo atual</button><button class="primary-action" data-action="confirm-mode-change">Trocar e reiniciar</button></div>
  </section></div>`;
}

function inventoryPreparationScreen(project, farm) {
  const stepContent = state.preparationStep === "context"
    ? preparationContextStep(farm)
    : state.preparationStep === "scope" ? preparationScopeStep(farm) : preparationIdentityStep();
  return `<main class="preparation-workspace">
    ${breadcrumb([
      { label: "Projetos", route: "projects" },
      { label: project.name, route: "project", projectId: project.id },
      { label: farm.name, route: "farm" },
      { label: "Novo Inventário" },
    ])}
    <div class="preparation-autosave">${autosaveIndicator()}</div>
    <section class="preparation-shell">
      <aside class="preparation-rail">
        <span class="context-label">Preparação única</span>
        <h1>Preparar novo Inventário</h1>
        <p>Defina somente o que vale para toda a avaliação. Depois, você entra direto no primeiro Ciclo produtivo.</p>
        <ol class="preparation-progress">
          <li class="${state.preparationStep === "identity" ? "active" : "done"}"><span>01</span><strong>Identificação e período</strong></li>
          <li class="${state.preparationStep === "scope" ? "active" : state.preparationStep === "context" ? "done" : ""}"><span>02</span><strong>Escopo territorial</strong></li>
          <li class="${state.preparationStep === "context" ? "active" : ""}"><span>03</span><strong>Contexto ambiental</strong></li>
        </ol>
      </aside>
      <section class="preparation-card" aria-labelledby="preparation-title">${stepContent}</section>
    </section>
    ${modeChangeDialog()}
  </main>`;
}

function cycleIdentificationErrors() {
  const errors = [];
  const cycle = state.cycleDraft;
  const inventory = state.inventoryDraft;
  if (inventory.territorialMode === "with-plots" && !cycle.plotCode) errors.push("Escolha o Talhão deste Ciclo.");
  if (inventory.territorialMode === "with-plots" && cycle.plotCode && !inventory.selectedPlots.includes(cycle.plotCode)) errors.push(`O Talhão ${cycle.plotCode} não participa deste Inventário.`);
  if (!cycleCropsForInventory().includes(cycle.crop)) errors.push("Selecione uma cultura incluída na abrangência deste Inventário.");
  if (!cycle.season.trim()) errors.push("Informe a época ou identificação do Ciclo.");
  if (!cycle.startDate) errors.push("Informe a data inicial do Ciclo.");
  if (!cycle.endDate) errors.push("Informe a data final do Ciclo.");
  if (cycle.startDate && cycle.endDate && cycle.endDate < cycle.startDate) errors.push("A data final do Ciclo deve ser posterior à data inicial.");
  if (!isPositiveDecimal(cycle.area)) errors.push("Informe uma área cultivada com um valor numérico maior que zero.");
  const outsideInventory = Boolean(
    cycle.startDate
    && cycle.endDate
    && inventory.startDate
    && inventory.endDate
    && (cycle.startDate < inventory.startDate || cycle.endDate > inventory.endDate),
  );
  if (outsideInventory) errors.push("O intervalo do Ciclo está fora do período do Inventário.");
  if (!outsideInventory && missingOverlapDecisions().length) errors.push("Classifique a ocupação de cada sobreposição antes de continuar.");
  return { errors, outsideInventory };
}

function focusFirstInvalidCycleField() {
  const cycle = state.cycleDraft;
  const inventory = state.inventoryDraft;
  const selector = state.inventoryDraft.territorialMode === "with-plots" && (!cycle.plotCode || !state.inventoryDraft.selectedPlots.includes(cycle.plotCode))
    ? "[data-cycle-plot]"
    : !cycleCropsForInventory().includes(cycle.crop) ? "#cycle-crop"
      : !cycle.season.trim() ? "#cycle-season"
        : !cycle.startDate || (inventory.startDate && cycle.startDate < inventory.startDate) ? "#cycle-start"
          : !cycle.endDate || (inventory.endDate && cycle.endDate > inventory.endDate) || cycle.endDate < cycle.startDate ? "#cycle-end"
            : !isPositiveDecimal(cycle.area) ? "#cycle-area"
              : missingOverlapDecisions().length ? `[data-overlap-cycle="${missingOverlapDecisions()[0].number}"]`
                : "#cycle-area";
  document.querySelector(selector)?.focus();
}

function cycleErrors() {
  if (!state.cycleErrors.length) return "";
  return `<div class="cycle-errors form-errors" role="alert"><strong>Revise o Ciclo produtivo</strong><ul>${state.cycleErrors.map((error) => `<li>${error}</li>`).join("")}</ul></div>`;
}

function cycleOverlapContext() {
  const overlaps = overlappingCompletedCycles();
  if (!overlaps.length) return "";
  const currentCrop = state.cycleDraft.crop || "cultura atual";
  return `<section class="cycle-overlap-context" aria-labelledby="cycle-overlap-title">
    <div><span>Sobreposição válida</span><h3 id="cycle-overlap-title">Os intervalos se sobrepõem.</h3><p>Isso não é um erro. Informe como cada par de Ciclos ocupa o território para que o resumo não presuma a soma das áreas.</p></div>
    ${overlaps.map((completed) => {
      const selected = state.cycleDraft.overlapDecisions[completed.number];
      return `<fieldset class="cycle-overlap-decision"><legend>Ciclo ${String(completed.number).padStart(2, "0")} · ${escapeHtml(completed.crop)} · ${escapeHtml(completed.startDate)} a ${escapeHtml(completed.endDate)}</legend>
        <button type="button" class="overlap-choice ${selected === "intercropped" ? "selected" : ""}" data-overlap-cycle="${completed.number}" data-overlap-occupation="intercropped" aria-pressed="${selected === "intercropped"}"><strong>Mesma área em consórcio</strong><span>${escapeHtml(completed.crop)} e ${escapeHtml(currentCrop)} na mesma área.</span></button>
        <button type="button" class="overlap-choice ${selected === "separate-areas" ? "selected" : ""}" data-overlap-cycle="${completed.number}" data-overlap-occupation="separate-areas" aria-pressed="${selected === "separate-areas"}"><strong>Áreas separadas</strong><span>${escapeHtml(completed.crop)} e ${escapeHtml(currentCrop)} em áreas separadas.</span></button>
      </fieldset>`;
    }).join("")}
  </section>`;
}

function displayDecimal(value) {
  return String(value).replace(".", ",");
}

function cycleSoilContext() {
  const draft = state.inventoryDraft;
  const withPlots = draft.territorialMode === "with-plots";
  if (withPlots && !state.cycleDraft.plotCode) return "";
  const adjustments = withPlots
    ? draft.plotSoilAdjustments[state.cycleDraft.plotCode] ?? {}
    : draft.inventorySoilAdjustments;
  const values = Object.fromEntries(soilFieldCatalog.map((field) => [
    field.property,
    adjustments[field.property] || regionalSoilContext[field.property],
  ]));
  const source = withPlots ? `Talhão ${state.cycleDraft.plotCode}` : "Inventário";
  return `<section class="cycle-soil-context" aria-label="Contexto de solo reutilizado">
    <div><span>Contexto territorial</span><strong>Solo reutilizado do ${escapeHtml(source)}</strong><p>Estes valores vêm do contexto já conferido. Clima e precipitação permanecem no contexto geral do Inventário e não são solicitados novamente.</p></div>
    <ul><li><strong>pH</strong> ${escapeHtml(displayDecimal(values.ph))}</li><li><strong>Argila</strong> ${escapeHtml(displayDecimal(values.clay))}%</li><li><strong>Carbono orgânico</strong> ${escapeHtml(displayDecimal(values.carbon))}%</li><li><strong>Erodibilidade</strong> ${escapeHtml(displayDecimal(values.erodibility))}</li></ul>
  </section>`;
}

function cycleIdentificationStep(farm, cycleCrops) {
  const cycle = state.cycleDraft;
  const draft = state.inventoryDraft;
  const participatingPlots = farm.plots.filter((plot) => draft.selectedPlots.includes(plot.code));
  const selectedPlot = participatingPlots.find((plot) => plot.code === cycle.plotCode);
  const territory = draft.territorialMode === "with-plots"
    ? `<aside class="cycle-territory"><small>Talhão do Ciclo</small><strong>${selectedPlot ? `${selectedPlot.code} · ${selectedPlot.name}` : "Escolha um Talhão participante"}</strong><p>O ciclo reutiliza o contexto de solo do recorte escolhido.</p><div class="cycle-plot-options">${participatingPlots.map((plot) => `<button class="cycle-plot-choice ${cycle.plotCode === plot.code ? "selected" : ""}" data-cycle-plot="${plot.code}"><span>${plot.code}</span><strong>${plot.name}</strong><small>${plot.area}</small></button>`).join("")}</div></aside>`
    : `<aside class="cycle-territory"><small>Unidade de preenchimento</small><strong>${farm.name} · sem Talhões</strong><p>O Ciclo pertence diretamente à Fazenda e pode representar toda a área produtiva considerada quando esta for a única cultura. Área e produção são informadas neste Ciclo, sem rateio automático.</p></aside>`;
  const introduction = draft.territorialMode === "with-plots"
    ? "Escolha o recorte e informe o intervalo exato antes de avançar para os dados de produção."
    : "Informe cultura, intervalo e área diretamente na Fazenda antes de avançar para os dados de produção.";
  const cycleTitle = state.cycleNumber === 1 ? "Primeiro Ciclo produtivo" : `Ciclo produtivo ${String(state.cycleNumber).padStart(2, "0")}`;
  return `<div class="cycle-heading"><span>Identificação</span><h2 id="cycle-step-title" tabindex="-1">${cycleTitle}</h2><p>${introduction}</p></div>
    ${territory}
    <div class="cycle-step-content">
      ${cycleErrors()}
      ${state.cyclePeriodConflict ? `<aside class="cycle-period-guidance" role="status"><strong>Datas fora do período do Inventário</strong><p>Ajuste as datas do Ciclo ou amplie o período do Inventário. Nenhum corte temporal será aplicado.</p><button class="text-action" data-action="edit-inventory-period">Ampliar período do Inventário</button></aside>` : ""}
      ${cycleOverlapContext()}
      <div class="cycle-form">
        <label class="field" for="cycle-crop"><span>Cultura</span><select id="cycle-crop" data-cycle-field="crop">${draft.cropScope === "all" ? '<option value="">Selecione a cultura</option>' : ""}${cycleCrops.map((crop) => `<option value="${crop}" ${cycle.crop === crop || (draft.cropScope === "specific" && draft.specificCrop === crop) ? "selected" : ""}>${crop}</option>`).join("")}</select></label>
        <label class="field" for="cycle-season"><span>Época ou identificação</span><input id="cycle-season" data-cycle-field="season" value="${escapeHtml(cycle.season)}" placeholder="Ex.: verão 2026" /></label>
        <label class="field" for="cycle-start"><span>Data inicial</span><input id="cycle-start" data-cycle-field="startDate" type="date" value="${escapeHtml(cycle.startDate)}" /></label>
        <label class="field" for="cycle-end"><span>Data final</span><input id="cycle-end" data-cycle-field="endDate" type="date" value="${escapeHtml(cycle.endDate)}" /></label>
        <label class="field" for="cycle-area"><span>Área cultivada (ha)</span><input id="cycle-area" data-cycle-field="area" inputmode="decimal" value="${escapeHtml(cycle.area)}" /></label>
      </div>
    </div>
    <div class="cycle-footer"><button class="text-action" data-action="review-inventory-preparation">Revisar preparação</button><span>Rascunho salvo na URL durante o percurso.</span><button class="primary-action" data-action="continue-cycle-identification">Continuar para produção ${directionMark()}</button></div>`;
}

function cycleProductionStep() {
  const cycle = state.cycleDraft;
  const withoutPlots = state.inventoryDraft.territorialMode === "without-plots";
  return `<div class="cycle-heading"><span>Produção</span><h2 id="cycle-step-title" tabindex="-1">Registre o resultado agrícola.</h2><p>Produção, produtividade e umidade pertencem somente a este Ciclo produtivo.</p></div>
    <aside class="cycle-territory"><small>${withoutPlots ? "Fazenda do Ciclo" : "Talhão escolhido"}</small><strong>${escapeHtml(state.cycleDraft.plotCode || currentFarm()?.name || "Fazenda")}</strong><p>${withoutPlots ? "A cultura permanece como uma unidade independente de preenchimento." : "O recorte permanece visível durante todo o preenchimento."}</p></aside>
    <div class="cycle-step-content">
      ${cycleErrors()}
      <div class="cycle-form cycle-production-form">
        <label class="field" for="cycle-production"><span>Produção total (t) · obrigatória</span><input id="cycle-production" data-cycle-field="production" inputmode="decimal" value="${escapeHtml(cycle.production)}" /></label>
        <label class="field" for="cycle-productivity"><span>Produtividade (kg/ha) · opcional</span><input id="cycle-productivity" data-cycle-field="productivity" inputmode="decimal" value="${escapeHtml(cycle.productivity)}" /></label>
        <label class="field" for="cycle-moisture"><span>Umidade do grão (%) · opcional</span><input id="cycle-moisture" data-cycle-field="moisture" inputmode="decimal" value="${escapeHtml(cycle.moisture)}" /></label>
      </div>
    </div>
    <div class="cycle-footer"><button class="text-action" data-action="back-to-cycle-identification">Voltar à identificação</button><span>Campos opcionais vazios não impedem a conclusão.</span><button class="primary-action" data-action="continue-cycle-production">Continuar para insumos ${directionMark()}</button></div>`;
}

function cycleInputRows(stageId, inputs) {
  if (!inputs.length) return '<p class="cycle-input-empty">Nenhum insumo adicionado. A etapa permanece compacta até você incluir o primeiro item.</p>';
  return inputs.map((input, index) => {
    const suffix = index === 0 ? "" : `-${index + 1}`;
    return `<div class="cycle-input-row">
      <label class="field cycle-input-name" for="cycle-input-${stageId}-name${suffix}"><span>Insumo</span><input id="cycle-input-${stageId}-name${suffix}" data-cycle-input-field="name" data-cycle-input-stage="${stageId}" data-stage-input-index="${index}" value="${escapeHtml(input.name)}" placeholder="Ex.: ${stageId === "fertilization" ? "Ureia" : "Produto utilizado"}" /></label>
      <label class="field cycle-input-quantity" for="cycle-input-${stageId}-quantity${suffix}"><span>Quantidade</span><input id="cycle-input-${stageId}-quantity${suffix}" data-cycle-input-field="quantity" data-cycle-input-stage="${stageId}" data-stage-input-index="${index}" value="${escapeHtml(input.quantity)}" inputmode="decimal" /></label>
      <button class="text-action cycle-input-remove" data-remove-stage-input="${stageId}" data-stage-input-index="${index}" aria-label="Remover ${escapeHtml(input.name || `insumo ${index + 1}`)}">Remover</button>
    </div>`;
  }).join("");
}

function compatibleStageDestinations() {
  const cycleDestinations = state.completedCycles
    .filter((cycle) => cycle.number !== state.cycleNumber)
    .map((cycle) => ({
      key: `cycle:${cycle.number}`,
      type: "cycle",
      id: String(cycle.number),
      label: `Ciclo ${String(cycle.number).padStart(2, "0")} · ${cycle.crop} · ${cycle.season}`,
    }));
  if (state.inventoryDraft.territorialMode === "without-plots") return cycleDestinations;
  const farm = currentFarm();
  const plotDestinations = state.inventoryDraft.selectedPlots
    .filter((code) => code !== state.cycleDraft.plotCode)
    .map((code) => {
      const plot = farm?.plots.find((candidate) => candidate.code === code)
        ?? state.inventoryDraft.customPlots.find((candidate) => candidate.code === code);
      return {
        key: `plot:${code}`,
        type: "plot",
        id: code,
        label: `Talhão ${code}${plot?.name ? ` · ${plot.name}` : ""}`,
      };
    });
  return [...cycleDestinations, ...plotDestinations];
}

function stageCopyPanel() {
  const draft = state.stageCopyDraft;
  if (!draft) return "";
  const stage = cycleStageCatalog.find((candidate) => candidate.id === draft.stageId);
  const destinations = compatibleStageDestinations();
  return `<section class="stage-copy-panel" aria-labelledby="stage-copy-title">
    <div><h3 id="stage-copy-title">Copiar ${escapeHtml(stage?.label ?? "Etapa agrícola")}</h3><p>Escolha um ou mais destinos. Depois da confirmação, cada cópia poderá ser alterada sem modificar a origem ou os demais destinos.</p></div>
    <div class="stage-copy-destinations">${destinations.length
      ? destinations.map((destination) => `<button data-copy-destination="${destination.key}" aria-pressed="${draft.destinations.includes(destination.key)}" class="stage-copy-destination ${draft.destinations.includes(destination.key) ? "selected" : ""}"><strong>${escapeHtml(destination.label)}</strong><span>${destination.type === "cycle" ? "Ciclo existente" : "Próximo Ciclo neste Talhão"}</span></button>`).join("")
      : '<p class="stage-copy-empty">Não há outro Ciclo ou Talhão compatível neste cenário.</p>'}</div>
    <div class="stage-copy-actions"><button class="text-action" data-action="cancel-stage-copy">Cancelar</button><button class="primary-action" data-action="confirm-stage-copy" ${draft.destinations.length ? "" : "disabled"}>Confirmar cópia</button></div>
  </section>`;
}

function stageCopyRegistry() {
  if (!state.stageCopies.length) return "";
  return `<section class="stage-copy-registry" aria-labelledby="stage-copy-registry-title">
    <div class="stage-copy-registry-heading"><h3 id="stage-copy-registry-title">Etapas preparadas para outros destinos</h3><p>Edite uma cópia abaixo para conferir que a origem e os demais destinos não mudam.</p></div>
    <div class="stage-copy-records">${state.stageCopies.map((copy) => {
      const stage = cycleStageCatalog.find((candidate) => candidate.id === copy.stageId);
      const key = stageCopyKey(copy);
      return `<article class="stage-copy-record" data-stage-copy-record="${key}">
        <div><strong>${escapeHtml(copy.destinationLabel)}</strong><small>${escapeHtml(stage?.label ?? "Etapa agrícola")} · ${copy.destinationType === "cycle" ? "Ciclo de destino" : "próximo Ciclo no Talhão"}</small></div>
        <div class="stage-copy-inputs">${copy.inputs.map((input, index) => `<div><label class="field"><span>Insumo copiado</span><input data-stage-copy-input-name="${index}" value="${escapeHtml(input.name)}" /></label><label class="field"><span>Quantidade</span><input data-stage-copy-input-quantity="${index}" value="${escapeHtml(input.quantity)}" inputmode="decimal" /></label></div>`).join("")}</div>
      </article>`;
    }).join("")}</div>
  </section>`;
}

function cycleInputsStep() {
  const cycle = state.cycleDraft;
  return `<div class="cycle-heading"><span>Insumos</span><h2 id="cycle-step-title" tabindex="-1">Quais Etapas agrícolas ocorreram?</h2><p>Abra somente os grupos usados neste Ciclo. Nenhuma operação aparece como aba global.</p></div>
    <aside class="cycle-territory"><small>Contexto preservado</small><strong>${escapeHtml(cycle.plotCode || currentFarm()?.name || "Fazenda")} · ${escapeHtml(cycle.crop)}</strong><p>${escapeHtml(cycle.season)} · ${escapeHtml(cycle.area)} ha</p></aside>
    <div class="cycle-step-content">
      <div class="cycle-stage-heading"><strong>Etapas agrícolas realizadas</strong><span>Seleção opcional</span></div>
      <div class="cycle-stage-options">${cycleStageCatalog.map((stage) => `<button class="cycle-stage-choice ${cycle.selectedStages.includes(stage.id) ? "selected" : ""}" data-cycle-stage="${stage.id}" aria-pressed="${cycle.selectedStages.includes(stage.id)}"><strong>${stage.label}</strong><span>${stage.example}</span></button>`).join("")}</div>
      ${cycle.selectedStages.map((stageId) => {
        const stage = cycleStageCatalog.find((item) => item.id === stageId);
        const inputs = normalizeStageInputList(cycle.stageInputs[stageId]);
        return `<section class="cycle-input-group" data-cycle-input-stage-group="${stageId}">
          <div class="cycle-input-group-heading"><div><strong>${stage?.label ?? "Etapa agrícola"}</strong><span>${inputs.length} ${inputs.length === 1 ? "insumo simulado" : "insumos simulados"}</span></div><div class="cycle-input-group-actions"><button class="text-action" data-copy-stage="${stageId}" ${inputs.some((input) => input.name) ? "" : "disabled"}>Copiar etapa</button><button class="secondary-action" data-add-stage-input="${stageId}">Adicionar insumo</button></div></div>
          <div class="cycle-input-list">${cycleInputRows(stageId, inputs)}</div>
        </section>`;
      }).join("")}
      ${stageCopyPanel()}
      ${stageCopyRegistry()}
    </div>
    <div class="cycle-footer"><button class="text-action" data-action="back-to-cycle-production">Voltar à produção</button><span>Etapas não selecionadas não criam blocos vazios.</span><button class="primary-action" data-action="continue-cycle-inputs">Revisar e concluir ${directionMark()}</button></div>`;
}

function cycleConclusionStep() {
  const cycle = state.cycleDraft;
  const selectedPlot = currentFarm()?.plots.find((plot) => plot.code === cycle.plotCode);
  const withoutPlots = state.inventoryDraft.territorialMode === "without-plots";
  const inputs = cycle.selectedStages.flatMap((stageId) => {
    return normalizeStageInputList(cycle.stageInputs[stageId]).flatMap((input) => input.name ? [input.name] : []);
  });
  const overlapSummary = Object.entries(cycle.overlapDecisions)
    .filter(([, occupation]) => overlapOccupationLabels[occupation])
    .map(([number, occupation]) => formatOverlapRelation(number, occupation));
  return `<div class="cycle-heading"><span>Conclusão</span><h2 id="cycle-step-title" tabindex="-1">Confira antes de concluir.</h2><p>O rascunho só muda de estado quando você confirmar explicitamente.</p></div>
    <aside class="cycle-territory"><small>Estado atual</small><strong>Em preenchimento</strong><p>Campos opcionais podem permanecer vazios.</p></aside>
    <div class="cycle-step-content">
      ${cycleErrors()}
      <dl class="cycle-summary">
        <div><dt>${withoutPlots ? "Fazenda" : "Talhão"}</dt><dd>${escapeHtml(withoutPlots ? currentFarm()?.name || "Fazenda" : selectedPlot ? `${selectedPlot.code} · ${selectedPlot.name}` : cycle.plotCode)}</dd></div>
        <div><dt>Cultura e época</dt><dd>${escapeHtml(cycle.crop)} · ${escapeHtml(cycle.season)}</dd></div>
        <div><dt>Intervalo</dt><dd>${escapeHtml(cycle.startDate)} a ${escapeHtml(cycle.endDate)}</dd></div>
        <div><dt>Área</dt><dd>${escapeHtml(cycle.area)} ha</dd></div>
        <div><dt>Produção</dt><dd>${escapeHtml(cycle.production)} t</dd></div>
        ${overlapSummary.length ? `<div><dt>Ocupação simultânea</dt><dd>${overlapSummary.map(escapeHtml).join("; ")}</dd></div>` : ""}
        <div><dt>Insumos informados</dt><dd>${inputs.length ? inputs.map(escapeHtml).join(", ") : "Nenhum · opcional"}</dd></div>
      </dl>
    </div>
    <div class="cycle-footer"><button class="text-action" data-action="back-to-cycle-inputs">Voltar aos insumos</button><span>Esta ação encerra o rascunho do Ciclo ${String(state.cycleNumber).padStart(2, "0")}.</span><button class="primary-action" data-action="complete-cycle">Concluir ciclo</button></div>`;
}

function formatCycleValue(value) {
  const normalized = String(value).replace(",", ".");
  const number = Number(normalized);
  return Number.isFinite(number) ? number.toLocaleString("pt-BR", { maximumFractionDigits: 2 }) : value;
}

function completedCyclesPanel() {
  if (!state.completedCycles.length) return "";
  const withoutPlots = state.inventoryDraft.territorialMode === "without-plots";
  return `<section class="completed-cycles" aria-label="Ciclos produtivos concluídos">
    <div class="completed-cycles-heading"><div><span>${withoutPlots ? "Culturas preenchidas separadamente" : "Histórico do recorte territorial"}</span><h2>Ciclos já concluídos</h2></div><strong>${state.completedCycles.length}</strong></div>
    <p class="completed-cycles-note">Cada Ciclo mantém sua própria área, produção, umidade e insumos. Sobreposições registram se a ocupação ocorre em consórcio ou em áreas separadas.</p>
    <div class="completed-cycles-list">${state.completedCycles.map((cycle) => {
      const inputs = cycle.selectedStages.flatMap((stageId) => {
        return normalizeStageInputList(cycle.stageInputs[stageId]).flatMap((input) => (
          input.name ? [`${input.name}${input.quantity ? ` · ${input.quantity}` : ""}`] : []
        ));
      });
      const currentOccupation = state.cycleDraft.overlapDecisions[cycle.number];
      const storedRelations = Object.entries(cycle.overlapDecisions ?? {})
        .filter(([, occupation]) => overlapOccupationLabels[occupation]);
      const relations = currentOccupation
        ? [...storedRelations.filter(([number]) => Number(number) !== state.cycleNumber), [String(state.cycleNumber), currentOccupation]]
        : storedRelations;
      return `<article class="completed-cycle-card" data-completed-cycle="${cycle.number}"><div><span>Ciclo ${String(cycle.number).padStart(2, "0")}</span><strong>${escapeHtml(cycle.crop)} · ${escapeHtml(cycle.season)}</strong><small>${escapeHtml(cycle.startDate)} a ${escapeHtml(cycle.endDate)}</small></div><dl>${withoutPlots ? "" : `<div><dt>Talhão</dt><dd>${escapeHtml(cycle.plotCode || "Não informado")}</dd></div>`}<div><dt>Área</dt><dd>${escapeHtml(formatCycleValue(cycle.area))} ha</dd></div><div><dt>Produção</dt><dd>${escapeHtml(formatCycleValue(cycle.production))} t</dd></div><div><dt>Umidade</dt><dd>${cycle.moisture ? `${escapeHtml(formatCycleValue(cycle.moisture))}%` : "Não informada"}</dd></div><div><dt>Insumos</dt><dd>${inputs.length ? inputs.map(escapeHtml).join(", ") : "Nenhum"}</dd></div>${relations.map(([number, occupation]) => `<div class="cycle-overlap-summary"><dt>Ocupação simultânea</dt><dd>${escapeHtml(formatOverlapRelation(number, occupation))}</dd></div>`).join("")}</dl></article>`;
    }).join("")}</div>
  </section>`;
}

function cycleCompletedStep() {
  const cycle = state.cycleDraft;
  const withoutPlots = state.inventoryDraft.territorialMode === "without-plots";
  const nextPlotCode = nextUnstartedPlotCode();
  const overlapSummary = Object.entries(cycle.overlapDecisions ?? {})
    .filter(([, occupation]) => overlapOccupationLabels[occupation])
    .map(([number, occupation]) => formatOverlapRelation(number, occupation));
  return `<div class="cycle-completed">
    <span class="completion-mark" aria-hidden="true">✓</span>
    <div><strong>Ciclo produtivo concluído</strong><h2 id="cycle-step-title" tabindex="-1">${escapeHtml(cycle.crop)} · ${escapeHtml(cycle.season)}</h2><p>O ciclo agora faz parte do progresso ${withoutPlots ? "da Fazenda" : "deste Talhão"}. Escolha como continuar sem retornar à Visão geral.</p>${overlapSummary.length ? `<div class="cycle-completed-overlap"><span>Ocupação simultânea</span><strong>${overlapSummary.map(escapeHtml).join("; ")}</strong></div>` : ""}</div>
    <div class="cycle-next-actions">
      <button class="primary-action" data-action="${withoutPlots ? "add-cycle-to-farm" : "add-cycle-same-plot"}">Adicionar outro ciclo ${withoutPlots ? "na Fazenda" : "neste Talhão"} ${directionMark()}</button>
      ${withoutPlots ? "" : nextPlotCode
    ? `<button class="next-action" data-action="add-cycle-next-plot"><strong>Próximo Talhão</strong><span>Concluir ${escapeHtml(cycle.plotCode)} e abrir ${escapeHtml(nextPlotCode)} em um novo Ciclo.</span></button>`
    : `<button class="next-action" data-action="complete-current-plot"><strong>Concluir este Talhão</strong><span>Fechar ${escapeHtml(cycle.plotCode)}; todos os recortes selecionados foram percorridos.</span></button>`}
      <button class="next-action" data-action="end-cycle-entry"><strong>Encerrar o cadastro</strong><span>Manter o restante do Inventário como trabalho pendente.</span></button>
    </div>
  </div>`;
}

function cycleOutcomeStep(farm) {
  const cycle = state.cycleDraft;
  if (state.cycleOutcome === "plot-completed") {
    const currentIndex = state.inventoryDraft.selectedPlots.indexOf(cycle.plotCode);
    const nextCode = state.inventoryDraft.selectedPlots[currentIndex + 1];
    const nextPlot = farm.plots.find((plot) => plot.code === nextCode);
    return `<div class="cycle-outcome"><span class="completion-mark" aria-hidden="true">✓</span><div><strong>Talhão ${escapeHtml(cycle.plotCode)} concluído</strong><h2 id="cycle-step-title" tabindex="-1">O recorte foi fechado.</h2><p>${nextPlot ? `O próximo Talhão participante é ${escapeHtml(nextPlot.code)} · ${escapeHtml(nextPlot.name)}.` : "Todos os Talhões selecionados já foram percorridos."}</p><span>O Ciclo concluído permanece registrado neste protótipo local.</span></div></div>`;
  }
  if (state.inventoryDraft.territorialMode === "without-plots") {
    const crops = state.completedCycles.map((completed) => completed.crop);
    const cropList = crops.length > 1 ? `${crops.slice(0, -1).join(", ")} e ${crops.at(-1)}` : crops[0] ?? "nenhuma cultura";
    return `<div class="cycle-outcome"><span class="completion-mark" aria-hidden="true">✓</span><div><strong>Cadastro de ciclos encerrado</strong><h2 id="cycle-step-title" tabindex="-1">O progresso da Fazenda foi preservado.</h2><p>${state.completedCycles.length} Ciclos produtivos concluídos: ${escapeHtml(cropList)}.</p><span>Área, produção, umidade e insumos continuam independentes por Ciclo.</span></div></div>`;
  }
  return `<div class="cycle-outcome"><span class="completion-mark" aria-hidden="true">✓</span><div><strong>Cadastro encerrado</strong><h2 id="cycle-step-title" tabindex="-1">O progresso foi preservado.</h2><p>O Ciclo concluído permanece incluído e o restante do Inventário continua como trabalho pendente.</p><span>Nenhum resultado final ou exportação foi gerado nesta etapa.</span></div></div>`;
}

function cyclePresentation(farm, cycleCrops) {
  if (state.cycleOutcome) {
    return {
      content: cycleOutcomeStep(farm),
      status: state.cycleOutcome === "plot-completed" ? "Talhão concluído" : "Cadastro encerrado",
      progress: Object.fromEntries(cycleSteps.map((step) => [step, "done"])),
    };
  }
  if (state.cycleDraft.status === "completed") {
    return {
      content: cycleCompletedStep(),
      status: "Concluído",
      progress: Object.fromEntries(cycleSteps.map((step) => [step, "done"])),
    };
  }
  const currentStep = cycleSteps.includes(state.cycleStep) ? state.cycleStep : "identification";
  const currentIndex = cycleSteps.indexOf(currentStep);
  const renderers = {
    identification: () => cycleIdentificationStep(farm, cycleCrops),
    production: cycleProductionStep,
    inputs: cycleInputsStep,
    conclusion: cycleConclusionStep,
  };
  return {
    content: renderers[currentStep](),
    status: currentCycleHasProgress() ? "Em preenchimento" : "Não iniciado",
    progress: Object.fromEntries(cycleSteps.map((step, index) => [
      step,
      index < currentIndex ? "done" : index === currentIndex ? "active" : "",
    ])),
  };
}

function nextUnstartedPlotCode() {
  const startedPlots = new Set([
    ...state.completedCycles.map((cycle) => cycle.plotCode),
    state.cycleDraft.plotCode,
  ].filter(Boolean));
  return state.inventoryDraft.selectedPlots.find((code) => !startedPlots.has(code)) ?? null;
}

function inventoryLocalNav() {
  const item = (section, label) => `<button class="${state.inventorySection === section ? "active" : ""}" data-inventory-section="${section}" ${state.inventorySection === section ? 'aria-current="page"' : ""}>${label}</button>`;
  return `<nav class="inventory-local-nav" aria-label="Áreas disponíveis do Inventário">${item("overview", "Visão geral")}${item("cycles", "Ciclos produtivos")}${item("results", "Resultados")}${item("exports", "Exportações")}</nav>`;
}

function buildInventoryOverviewEntries(farm) {
  const withoutPlots = state.inventoryDraft.territorialMode === "without-plots";
  const completed = state.completedCycles.map((cycle) => ({
    key: `cycle-${cycle.number}`,
    title: `Ciclo ${String(cycle.number).padStart(2, "0")}`,
    description: `${cycle.crop || "Cultura não informada"}${withoutPlots ? "" : ` · Talhão ${cycle.plotCode || "não informado"}`}`,
    status: "Concluído",
  }));
  const currentWasArchived = state.completedCycles.some((cycle) => cycle.number === state.cycleNumber);
  const currentStatus = state.cycleDraft.status === "completed"
    ? "Concluído"
    : currentCycleHasProgress() ? "Em preenchimento" : "Não iniciado";
  const current = state.cycleOutcome || currentWasArchived ? [] : [{
    key: `cycle-${state.cycleNumber}`,
    title: `Ciclo ${String(state.cycleNumber).padStart(2, "0")}`,
    description: `${state.cycleDraft.crop || "Cultura a informar"}${withoutPlots ? ` · ${farm.name}` : ` · ${state.cycleDraft.plotCode ? `Talhão ${state.cycleDraft.plotCode}` : "Talhão a escolher"}`}`,
    status: currentStatus,
    current: true,
  }];
  const occupiedPlots = new Set([
    ...state.completedCycles.map((cycle) => cycle.plotCode),
    state.cycleDraft.plotCode,
  ].filter(Boolean));
  const pendingPlots = withoutPlots ? [] : state.inventoryDraft.selectedPlots
    .filter((code) => !occupiedPlots.has(code))
    .map((code) => {
      const plot = farm.plots.find((candidate) => candidate.code === code)
        ?? state.inventoryDraft.customPlots.find((candidate) => candidate.code === code);
      return {
        key: `plot-${code}`,
        title: `Talhão ${code}`,
        description: plot?.name || "Recorte participante",
        status: "Não iniciado",
      };
    });
  return [...completed, ...current, ...pendingPlots];
}

function inventoryOverview(farm) {
  const entries = buildInventoryOverviewEntries(farm);
  const statuses = ["Concluído", "Em preenchimento", "Não iniciado"];
  const count = (status) => entries.filter((entry) => entry.status === status).length;
  return `<section class="inventory-overview" aria-labelledby="inventory-overview-title">
    <div class="inventory-overview-heading"><div><h2 id="inventory-overview-title">Acompanhe o preenchimento sem interromper o Ciclo.</h2><p>Este resumo é opcional. Você pode voltar diretamente ao ponto atual ou localizar a primeira pendência obrigatória.</p></div><div class="inventory-overview-summary" aria-label="Resumo dos estados">${statuses.map((status) => `<span><strong>${count(status)}</strong> ${status.toLocaleLowerCase("pt-BR")}</span>`).join("")}</div></div>
    <div class="inventory-progress-list">${entries.map((entry) => `<article class="inventory-progress-card" data-progress-entry="${entry.key}"><div><span>${escapeHtml(entry.title)}</span><strong>${escapeHtml(entry.description)}</strong></div><span class="inventory-progress-state" data-status="${entry.status}">${entry.status}</span>${entry.current ? `<div class="inventory-progress-actions">${entry.status === "Concluído" ? "" : '<button class="text-action" data-action="resolve-cycle-pending">Primeira pendência obrigatória</button>'}<button class="primary-action" data-action="resume-current-cycle">Retomar Ciclo ${directionMark()}</button></div>` : ""}</article>`).join("")}</div>
  </section>`;
}

const simulatedCycleIndicators = {
  Soja: { emissions: "286,4", intensity: "0,47" },
  Milho: { emissions: "318,7", intensity: "0,59" },
  Braquiária: { emissions: "74,2", intensity: "0,31" },
  Algodão: { emissions: "401,8", intensity: "0,72" },
};

function cyclesIncludedInResults() {
  const cycles = [...state.completedCycles];
  if (state.cycleDraft.status === "completed" && !cycles.some((cycle) => cycle.number === state.cycleNumber)) {
    cycles.push(normalizeCycleSnapshot(state.cycleDraft, state.cycleNumber));
  }
  return cycles.sort((first, second) => first.number - second.number);
}

function resultsAreConsolidated(cycles, farm) {
  return cycles.length > 0
    && buildInventoryOverviewEntries(farm).every((entry) => entry.status === "Concluído");
}

function resultCycleRow(cycle, withPlots) {
  const indicators = simulatedCycleIndicators[cycle.crop] ?? { emissions: "126,0", intensity: "0,50" };
  return `<article class="result-cycle" data-result-cycle="${cycle.number}">
    <div><span>Ciclo ${String(cycle.number).padStart(2, "0")}</span><strong>${escapeHtml(cycle.crop)} · ${escapeHtml(cycle.season)}</strong><small>${escapeHtml(cycle.startDate)} a ${escapeHtml(cycle.endDate)}</small></div>
    <dl>${withPlots ? `<div><dt>Talhão</dt><dd>${escapeHtml(cycle.plotCode)}</dd></div>` : ""}<div><dt>Produção informada</dt><dd>${escapeHtml(formatCycleValue(cycle.production))} t</dd></div><div><dt>Emissões demonstrativas</dt><dd>${indicators.emissions} t CO₂e</dd></div><div><dt>Intensidade demonstrativa</dt><dd>${indicators.intensity} t CO₂e/t</dd></div></dl>
  </article>`;
}

function resultCropDrilldown(cycles, withPlots) {
  const groups = new Map();
  cycles.forEach((cycle) => groups.set(cycle.crop, [...(groups.get(cycle.crop) ?? []), cycle]));
  return [...groups.entries()].map(([crop, cropCycles]) => `<details class="result-drilldown" data-result-crop="${escapeHtml(crop)}"><summary><strong>${escapeHtml(crop)}</strong><span>${cropCycles.length} ${cropCycles.length === 1 ? "Ciclo incluído" : "Ciclos incluídos"}</span></summary><div>${cropCycles.map((cycle) => resultCycleRow(cycle, withPlots)).join("")}</div></details>`).join("");
}

function resultPlotDrilldown(cycles, farm) {
  return state.inventoryDraft.selectedPlots.map((code) => {
    const plot = farm.plots.find((candidate) => candidate.code === code)
      ?? state.inventoryDraft.customPlots.find((candidate) => candidate.code === code);
    const plotCycles = cycles.filter((cycle) => cycle.plotCode === code);
    return `<details class="result-drilldown" data-result-plot="${escapeHtml(code)}"><summary><strong>Talhão ${escapeHtml(code)} · ${escapeHtml(plot?.name || "Recorte participante")}</strong><span>${plotCycles.length ? `${plotCycles.length} ${plotCycles.length === 1 ? "Ciclo incluído" : "Ciclos incluídos"}` : "Preenchimento pendente"}</span></summary><div>${plotCycles.length ? plotCycles.map((cycle) => resultCycleRow(cycle, true)).join("") : '<p class="result-empty">Nenhum Ciclo concluído incluído neste recorte.</p>'}</div></details>`;
  }).join("");
}

function resultPreviewDialog(cycles, farm) {
  if (!state.resultPreview) return "";
  const isIcv = state.resultPreview === "icv";
  const title = isIcv ? "Prévia simulada do ICV" : "Prévia do relatório consolidado";
  return `<div class="result-preview-backdrop"><section class="result-preview" data-preview-type="${state.resultPreview}" role="dialog" aria-modal="true" aria-labelledby="result-preview-title">
    <header><div><h3 id="result-preview-title" tabindex="-1">${title}</h3><p>${farm.name} · ${escapeHtml(state.inventoryDraft.startDate)} a ${escapeHtml(state.inventoryDraft.endDate)}</p></div><button class="text-action" data-action="close-result-preview" aria-label="Fechar ${title}">Fechar</button></header>
    <div class="result-preview-body"><p>${isIcv ? "Inventário demonstrativo dos fluxos incluídos, sem execução de metodologia ou cálculo real." : "Síntese demonstrativa dos Ciclos concluídos e das métricas mock revisadas nesta interface."}</p><dl><div><dt>Escopo</dt><dd>${state.inventoryDraft.territorialMode === "with-plots" ? `${state.inventoryDraft.selectedPlots.length} Talhões` : "Fazenda sem Talhões"}</dd></div><div><dt>Ciclos incluídos</dt><dd>${cycles.length}</dd></div><div><dt>Persistência</dt><dd>Somente navegador local</dd></div></dl><div class="result-preview-cycles">${cycles.map((cycle) => `<div><span>Ciclo ${String(cycle.number).padStart(2, "0")}</span><strong>${escapeHtml(cycle.crop)} · ${escapeHtml(cycle.season)}</strong><small>${escapeHtml(formatCycleValue(cycle.production))} t informadas</small></div>`).join("")}</div><p class="result-preview-disclaimer">Prévia visual simulada. Nenhum arquivo real foi gerado.</p></div>
  </section></div>`;
}

function setResultBackgroundInert(inert) {
  document.querySelectorAll(".inventory-results > :not(.result-preview-backdrop)").forEach((element) => {
    element.inert = inert;
  });
}

function closeResultPreview() {
  const previousPreview = state.resultPreview;
  if (!previousPreview) return;
  state.resultPreview = null;
  render();
  document.querySelector(`[data-action="${previousPreview === "icv" ? "preview-icv" : "preview-final-report"}"]`)?.focus();
}

function exportScopeOptions(farm, cycles) {
  const options = [
    { value: "inventory", label: "Inventário completo" },
    { value: "farm", label: `Fazenda: ${farm.name}` },
  ];
  [...new Set(cycles.map((cycle) => cycle.crop).filter(Boolean))]
    .forEach((crop) => options.push({ value: `crop:${crop}`, label: `Cultura: ${crop}` }));
  if (state.inventoryDraft.territorialMode === "with-plots") {
    state.inventoryDraft.selectedPlots.forEach((code) => options.push({ value: `plot:${code}`, label: `Talhão ${code}` }));
  }
  cycles.forEach((cycle) => options.push({ value: `cycle:${cycle.number}`, label: `Ciclo ${String(cycle.number).padStart(2, "0")} · ${cycle.crop}` }));
  return options;
}

function createRevisionSnapshot() {
  return normalizeRevisionSnapshot({
    inventory: {
      name: state.inventoryDraft.name,
      startDate: state.inventoryDraft.startDate,
      endDate: state.inventoryDraft.endDate,
      cropScope: state.inventoryDraft.cropScope,
      specificCrop: state.inventoryDraft.specificCrop,
      territorialMode: state.inventoryDraft.territorialMode,
      selectedPlots: [...state.inventoryDraft.selectedPlots],
    },
    cycles: cyclesIncludedInResults(),
  });
}

function revisionHistoryEntries() {
  const revisions = new Map(state.revisionHistory.map((revision) => [revision.number, revision]));
  if (state.currentFinalRevision > 0 && !revisions.has(state.currentFinalRevision)) {
    revisions.set(state.currentFinalRevision, { number: state.currentFinalRevision, status: "final", note: "Versão finalizada", snapshot: null });
  }
  if (!revisions.has(state.revisionNumber)) {
    revisions.set(state.revisionNumber, { number: state.revisionNumber, status: state.revisionStatus, note: state.revisionNote, snapshot: null });
  }
  return [...revisions.values()].sort((first, second) => second.number - first.number);
}

function exportHistoryMarkup() {
  const revisions = revisionHistoryEntries();
  return `<section class="revision-history" aria-labelledby="revision-history-title">
    <div><h3 id="revision-history-title">Versões e exportações anteriores</h3><p>Cada confirmação permanece ligada à Revisão que a originou.</p></div>
    <div class="revision-history-list">${revisions.map((revision) => {
      const exportsForRevision = state.exportRecords.filter((record) => record.revision === revision.number);
      return `<details class="revision-record" ${revision.number === state.revisionNumber ? "open" : ""}><summary><strong>Revisão ${String(revision.number).padStart(2, "0")}</strong><span>${revision.status === "final" ? "Finalizada" : "Rascunho"}${revision.number === state.currentFinalRevision ? " · vigente" : ""}</span></summary><div><p>${escapeHtml(revision.note || (revision.status === "final" ? "Versão finalizada" : "Correção em preparação"))}</p>${revision.snapshot ? `<button class="text-action" data-view-revision="${revision.number}">Abrir conteúdo da Revisão ${String(revision.number).padStart(2, "0")}</button>` : ""}${exportsForRevision.length ? `<div class="archived-exports">${exportsForRevision.map((record) => `<button class="text-action" data-view-export="${escapeHtml(record.id)}">Abrir ${record.format} · ${escapeHtml(record.scopeLabel)}</button>`).join("")}</div>` : '<span class="history-empty">Nenhuma exportação simulada nesta Revisão.</span>'}</div></details>`;
    }).join("")}</div>
  </section>`;
}

function archivedExportPreview() {
  const record = state.exportRecords.find((candidate) => candidate.id === state.exportPreviewId);
  if (!record) return "";
  return `<section class="archived-export-preview" aria-labelledby="archived-export-title"><div><h3 id="archived-export-title" tabindex="-1">Exportação ${record.format} da Revisão ${String(record.revision).padStart(2, "0")}</h3><p>${escapeHtml(record.scopeLabel)} · ${escapeHtml(record.createdAt)}</p></div><p>${record.modules.map(escapeHtml).join(" · ")}</p><p>Nenhum arquivo real foi gerado. Esta é uma prévia visual mantida somente no navegador.</p><button class="text-action" data-action="close-export-preview">Fechar prévia</button></section>`;
}

function archivedRevisionPreview() {
  const revision = state.revisionHistory.find((candidate) => candidate.number === state.revisionPreviewNumber);
  const snapshot = revision?.snapshot;
  if (!snapshot) return "";
  const inventory = snapshot.inventory;
  return `<section class="archived-revision-preview" aria-labelledby="archived-revision-title"><div><h3 id="archived-revision-title" tabindex="-1">Conteúdo da Revisão ${String(revision.number).padStart(2, "0")}</h3><p>${escapeHtml(inventory.name || "Inventário demonstrativo")} · ${escapeHtml(inventory.startDate)} a ${escapeHtml(inventory.endDate)}</p></div><dl><div><dt>Abrangência</dt><dd>${inventory.cropScope === "specific" ? escapeHtml(inventory.specificCrop) : "Todas as culturas"}</dd></div><div><dt>Território</dt><dd>${inventory.territorialMode === "with-plots" ? `${inventory.selectedPlots.length} Talhões` : "Fazenda sem Talhões"}</dd></div><div><dt>Estado</dt><dd>Finalizada · somente leitura</dd></div></dl><div class="archived-revision-cycles">${snapshot.cycles.map((cycle) => `<div><span>Ciclo ${String(cycle.number).padStart(2, "0")}</span><strong>${escapeHtml(cycle.crop)} · ${escapeHtml(cycle.season)}</strong><small>${inventory.territorialMode === "with-plots" ? `Talhão ${escapeHtml(cycle.plotCode)} · ` : ""}${escapeHtml(formatCycleValue(cycle.production))} t</small></div>`).join("")}</div><button class="text-action" data-action="close-revision-preview">Fechar conteúdo</button></section>`;
}

function inventoryExports(farm) {
  const cycles = cyclesIncludedInResults();
  const consolidated = resultsAreConsolidated(cycles, farm);
  const scopes = exportScopeOptions(farm, cycles);
  if (!scopes.some((scope) => scope.value === state.exportDraft.scope)) state.exportDraft.scope = "inventory";
  const selectedScope = scopes.find((scope) => scope.value === state.exportDraft.scope) ?? scopes[0];
  const selectedModules = exportModuleCatalog.filter((module) => state.exportDraft.modules.includes(module.id));
  const currentFinal = state.revisionStatus === "final" && state.revisionNumber === state.currentFinalRevision;
  const canGenerate = consolidated && currentFinal && state.exportDraft.confirmed && selectedModules.length > 0;
  const lastExport = state.exportRecords.find((record) => record.id === state.lastExportId);
  const canFinalizeRevision = consolidated && state.revisionStatus === "draft";
  const revisionControl = state.revisionStatus === "final"
    ? `<div><strong>Revisão vigente ${String(state.currentFinalRevision).padStart(2, "0")} · Finalizada</strong><span>Somente leitura</span><p>Os dados desta versão não podem ser alterados. Uma correção sempre começa em um novo rascunho.</p></div><button class="secondary-action" data-action="create-correction">Corrigir em nova revisão</button>`
    : `<div><strong>Revisão ${String(state.revisionNumber).padStart(2, "0")} · Rascunho</strong><span>${state.currentFinalRevision > 0 ? `Revisão vigente ${String(state.currentFinalRevision).padStart(2, "0")} permanece publicada` : "Ainda sem Revisão vigente"}</span><p>${state.revisionBase > 0 ? `Baseada na Revisão ${String(state.revisionBase).padStart(2, "0")} finalizada. ` : ""}A versão vigente só muda após a finalização simulada.</p></div><div class="revision-draft-editor"><label for="revision-note">Motivo da correção</label><textarea id="revision-note" data-revision-field="note" rows="3" placeholder="Descreva o ajuste desta Revisão">${escapeHtml(state.revisionNote)}</textarea>${canFinalizeRevision ? "" : '<span class="revision-finalize-guidance">Conclua os dados copiados desta Revisão antes de finalizá-la.</span>'}<button class="primary-action" data-action="finalize-revision" ${canFinalizeRevision ? "" : "disabled"}>Finalizar Revisão simulada</button></div>`;
  return `<section class="inventory-exports" aria-labelledby="inventory-exports-title">
    <header class="exports-heading"><div><h2 id="inventory-exports-title">Centro de Exportação</h2><p>Configure uma entrega simulada e confira exatamente o conteúdo antes de confirmar.</p></div><p class="exports-limit">Protótipo local: sem backend, persistência remota ou arquivo real.</p></header>
    <section class="revision-status" data-revision-status="${state.revisionStatus}">${revisionControl}</section>
    <section class="export-center" aria-labelledby="export-center-title">
      <div class="export-center-heading"><div><h3 id="export-center-title">Preparar exportação simulada</h3><p>${consolidated ? "Resultado consolidado disponível para esta versão." : "Conclua todas as pendências para liberar uma exportação."}</p></div><strong>${escapeHtml(selectedScope.label)}</strong></div>
      <fieldset class="export-format"><legend>Formato da entrega</legend><div>${["pdf", "icv"].map((format) => `<button type="button" data-export-format="${format}" aria-pressed="${state.exportDraft.format === format}">${format.toUpperCase()}<span>${format === "pdf" ? "Relatório visual" : "Inventário de ciclo de vida"}</span></button>`).join("")}</div></fieldset>
      <label class="export-scope" for="export-scope"><span>Escopo da exportação</span><select id="export-scope" data-export-field="scope">${scopes.map((scope) => `<option value="${escapeHtml(scope.value)}" ${scope.value === state.exportDraft.scope ? "selected" : ""}>${escapeHtml(scope.label)}</option>`).join("")}</select></label>
      <fieldset class="export-modules"><legend>Módulos incluídos</legend><div>${exportModuleCatalog.map((module) => `<button type="button" data-export-module="${module.id}" aria-pressed="${state.exportDraft.modules.includes(module.id)}">${module.label}</button>`).join("")}</div></fieldset>
      <div class="export-confirmation"><div><strong>Confirmação explícita</strong><p>Revise formato, escopo e módulos. A ação abaixo apenas simula a emissão no navegador.</p></div><button class="secondary-action" data-action="confirm-export-simulation" aria-pressed="${state.exportDraft.confirmed}" ${consolidated && currentFinal ? "" : "disabled"}>${state.exportDraft.confirmed ? "Configuração confirmada" : "Confirmar configuração"}</button><button class="primary-action" data-action="generate-simulated-export" ${canGenerate ? "" : "disabled"}>Gerar confirmação visual</button></div>
      ${lastExport ? `<section class="export-result" role="status"><strong>Exportação simulada confirmada</strong><p>${lastExport.format} · ${escapeHtml(lastExport.scopeLabel)}</p><p>${lastExport.modules.map(escapeHtml).join(" · ")}</p><p>Nenhum arquivo real foi gerado.</p></section>` : ""}
    </section>
    ${exportHistoryMarkup()}
    ${archivedRevisionPreview()}
    ${archivedExportPreview()}
  </section>`;
}

function inventoryResults(farm) {
  const cycles = cyclesIncludedInResults();
  const consolidated = resultsAreConsolidated(cycles, farm);
  const withPlots = state.inventoryDraft.territorialMode === "with-plots";
  const pending = buildInventoryOverviewEntries(farm).filter((entry) => entry.status !== "Concluído").length;
  const production = cycles.reduce((total, cycle) => total + (Number(String(cycle.production).replace(",", ".")) || 0), 0);
  const stateLabel = consolidated ? "Resultado consolidado" : "Resultado parcial";
  const stateExplanation = consolidated
    ? `${cycles.length} ${cycles.length === 1 ? "Ciclo concluído" : "Ciclos concluídos"} compõem a leitura final deste Inventário.`
    : `${cycles.length} ${cycles.length === 1 ? "Ciclo concluído incluído" : "Ciclos concluídos incluídos"} · ${pending} ${pending === 1 ? "pendência visível" : "pendências visíveis"}.`;
  return `<section class="inventory-results" data-result-state="${consolidated ? "final" : "partial"}" aria-labelledby="inventory-results-title">
    <header class="results-heading"><div><h2 id="inventory-results-title">${farm.name}</h2><p>${escapeHtml(state.inventoryDraft.name || "Inventário demonstrativo")} · ${escapeHtml(state.inventoryDraft.startDate || "Período inicial não informado")} a ${escapeHtml(state.inventoryDraft.endDate || "Período final não informado")}</p></div><div class="result-state" role="status"><strong>${stateLabel}</strong><span>${stateExplanation}</span></div></header>
    <dl class="result-metrics"><div><dt>Ciclos incluídos</dt><dd>${cycles.length}</dd><span>Somente Ciclos concluídos</span></div><div><dt>Produção informada</dt><dd>${formatCycleValue(production)} t</dd><span>Soma demonstrativa dos Ciclos incluídos</span></div><div><dt>Escopo da leitura</dt><dd>${withPlots ? `${state.inventoryDraft.selectedPlots.length} Talhões` : "Fazenda"}</dd><span>${withPlots ? "Recortes participantes" : "Sem camada territorial"}</span></div></dl>
    <aside class="result-method-note"><strong>Indicadores demonstrativos</strong><p>Emissões e intensidades são dados mock realistas para revisar a interface. Este protótipo não executa cálculo de ICV nem substitui metodologia validada.</p></aside>
    <section class="result-breakdown" aria-labelledby="result-crops-title"><h3 id="result-crops-title">Leitura por cultura e Ciclo</h3>${cycles.length ? resultCropDrilldown(cycles, withPlots) : '<p class="result-empty">Conclua ao menos um Ciclo para incluir métricas nesta leitura.</p>'}</section>
    ${withPlots ? `<section class="result-breakdown" aria-labelledby="result-plots-title"><h3 id="result-plots-title">Leitura por Talhão e Ciclo</h3>${resultPlotDrilldown(cycles, farm)}</section>` : ""}
    <section class="result-deliverables" aria-labelledby="result-deliverables-title"><div><h3 id="result-deliverables-title">Entregas finais</h3><p>${consolidated ? "O cadastro de Ciclos está completo neste cenário simulado." : "Relatório final e ICV permanecem indisponíveis enquanto houver pendências."}</p></div><div><button class="secondary-action" data-action="preview-icv" ${consolidated ? "" : "disabled"}>${consolidated ? "Abrir prévia do ICV" : "ICV indisponível"}</button><button class="primary-action" data-action="preview-final-report" ${consolidated ? "" : "disabled"}>${consolidated ? "Abrir relatório consolidado" : "Relatório final indisponível"}</button></div></section>
    ${consolidated ? resultPreviewDialog(cycles, farm) : ""}
  </section>`;
}

function firstCycleScreen(project, farm) {
  const draft = state.inventoryDraft;
  const cycleCrops = cycleCropsForInventory();
  const presentation = cyclePresentation(farm, cycleCrops);
  const progress = cycleSteps.map((step, index) => {
    const tag = index === 0 ? "strong" : "span";
    return `<${tag} class="${presentation.progress[step]}">${cycleStepLabels[step]}</${tag}>`;
  }).join("");
  const mutableSection = state.inventorySection === "overview"
    ? inventoryOverview(farm)
    : `<div class="cycle-progress" aria-label="Percurso do Ciclo">${progress}</div>
      ${completedCyclesPanel()}
      ${cycleSoilContext()}
      <section class="cycle-shell" aria-labelledby="cycle-step-title">${presentation.content}</section>`;
  const sectionContent = state.inventorySection === "results"
    ? inventoryResults(farm)
    : state.inventorySection === "exports"
      ? inventoryExports(farm)
      : `<div class="revision-controlled" data-revision-readonly="${state.revisionStatus === "final"}">${state.revisionStatus === "final" ? '<p class="revision-readonly-notice">Revisão finalizada em modo somente leitura. Use “Corrigir em nova revisão” no Centro de Exportação para alterar dados.</p>' : ""}${mutableSection}</div>`;
  return `<main class="cycle-workspace">
    ${breadcrumb([
      { label: "Projetos", route: "projects" },
      { label: project.name, route: "project", projectId: project.id },
      { label: farm.name, route: "farm" },
      { label: draft.name || "Novo Inventário" },
      { label: `Ciclo ${String(state.cycleNumber).padStart(2, "0")}` },
    ])}
    <section class="inventory-header">
      <div><span class="context-label">${state.revisionStatus === "final" ? "Inventário finalizado" : "Inventário em preparação"}</span><h1>${escapeHtml(draft.name || "Inventário demonstrativo")}</h1><p>${draft.startDate || "01/01/2026"} a ${draft.endDate || "31/12/2026"} · ${draft.cropScope === "specific" ? draft.specificCrop : "Todas as culturas"}</p></div>
      <div class="inventory-header-status">${autosaveIndicator()}<div class="inventory-state"><span>Ciclo ${String(state.cycleNumber).padStart(2, "0")}</span><strong>${presentation.status}</strong></div></div>
    </section>
    ${inventoryLocalNav()}
    ${sectionContent}
  </main>`;
}

function plotsTab(farm) {
  const selected = farm.plots.find((plot) => plot.code === state.selectedPlot);
  const mapPlots = farm.plots.slice(0, 3);
  return `<section class="farm-content" aria-labelledby="farm-page-title">
    <div class="farm-page-heading"><div><span class="context-label">Talhões</span><h1 id="farm-page-title">O território permanente da Fazenda.</h1><p>Talhões pertencem à Fazenda e poderão ser reutilizados em diferentes Inventários.</p></div><button class="primary-action" data-action="future-plot">Cadastrar Talhão</button></div>
    <div class="plots-layout">
      <div class="plot-map" aria-label="Representação simulada dos Talhões">${mapPlots.map((plot, index) => `<span class="contour contour-${index + 1}">${plot.code}</span>`).join("")}<span class="map-caption">Croqui ilustrativo<br />sem geoprocessamento</span></div>
      <div class="plot-list">${farm.plots.map((plot) => `<button class="${state.selectedPlot === plot.code ? "selected" : ""}" data-plot="${plot.code}"><span class="plot-code">${plot.code}</span><span><strong>${plot.name}</strong><small>${plot.crop}</small></span><em>${plot.area}</em>${directionMark()}</button>`).join("")}</div>
    </div>
    ${selected ? `<article class="plot-detail"><div><small>Talhão selecionado</small><h2>${selected.code} · ${selected.name}</h2></div><dl><div><dt>Área</dt><dd>${selected.area}</dd></div><div><dt>Solo informado</dt><dd>${selected.soil}</dd></div><div><dt>Culturas recentes</dt><dd>${selected.crop}</dd></div></dl></article>` : ""}
  </section>`;
}

function documentsTab(farm) {
  const soilPlots = farm.plots.slice(0, 2).map((plot) => plot.code).join(" e ");
  return `<section class="farm-content" aria-labelledby="farm-page-title">
    <div class="farm-page-heading"><div><span class="context-label">Documentos</span><h1 id="farm-page-title">Referências ligadas à Fazenda.</h1><p>Arquivos demonstrativos apoiam o trabalho sem pertencer a um Projeto agregado.</p></div><button class="primary-action" data-action="future-document">Adicionar documento</button></div>
    <div class="document-list">
      ${[
        ["Mapa de uso do solo 2025.pdf", "Cartografia", "2,4 MB"],
        [`Análise de solo - ${soilPlots}.pdf`, "Laboratório", "860 KB"],
        ["Cadastro Ambiental Rural.pdf", "Regularização", "1,1 MB"],
      ].map(([name, type, size]) => `<button data-action="open-document"><span>${agriMark("document", 20)}</span><span><small>${type}</small><strong>${name}</strong></span><em>${size}</em>${directionMark()}</button>`).join("")}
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
  if (farm && state.screen === "first-cycle") {
    const identityErrors = inventoryIdentityErrors();
    const scopeErrors = inventoryScopeErrors();
    if (identityErrors.length || scopeErrors.length) {
      state.screen = "inventory-preparation";
      state.preparationStep = identityErrors.length ? "identity" : "scope";
      state.formErrors = identityErrors.length ? identityErrors : scopeErrors;
      updateUrl(true);
      render();
      return;
    }
    if (pruneOverlapDecisions()) updateUrl(true);
    if (state.cycleDraft.status === "completed" || state.cycleOutcome) {
      const cycleIdentity = cycleIdentificationErrors();
      const productionErrors = cycleProductionErrors();
      if (cycleIdentity.errors.length || productionErrors.length) {
        state.cycleDraft.status = "draft";
        state.cycleOutcome = null;
        state.cycleStep = cycleIdentity.errors.length ? "identification" : "production";
        state.cycleErrors = cycleIdentity.errors.length ? cycleIdentity.errors : productionErrors;
        state.cyclePeriodConflict = cycleIdentity.outsideInventory;
        updateUrl(true);
        render();
        return;
      }
      if (state.cycleOutcome && state.cycleDraft.status !== "completed") {
        state.cycleOutcome = null;
        state.cycleStep = "conclusion";
        state.cycleErrors = ["Conclua o Ciclo explicitamente antes de escolher a próxima ação."];
        updateUrl(true);
        render();
        return;
      }
    }
    if (state.revisionStatus === "final" && !resultsAreConsolidated(cyclesIncludedInResults(), farm)) {
      const previousFinal = Math.max(0, ...state.revisionHistory
        .filter((revision) => revision.status === "final" && revision.number < state.revisionNumber)
        .map((revision) => revision.number));
      state.revisionStatus = "draft";
      state.currentFinalRevision = previousFinal;
      state.revisionBase = previousFinal;
      updateUrl(true);
      render();
      return;
    }
  }
  const content = farm && state.screen === "inventory-preparation"
    ? inventoryPreparationScreen(project, farm)
    : farm && state.screen === "first-cycle"
      ? firstCycleScreen(project, farm)
      : farm ? farmScreen(project, farm) : project ? projectScreen(project) : projectsScreen();
  app.innerHTML = `${header()}${searchOverlay()}${content}`;
  document.querySelectorAll('[data-revision-readonly="true"] input, [data-revision-readonly="true"] select, [data-revision-readonly="true"] textarea, [data-revision-readonly="true"] button')
    .forEach((control) => { control.disabled = true; });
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
  if (target.dataset.route === "farm") {
    navigate({ projectId: state.projectId, farmId: state.farmId, tab: "inventories" });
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
  if (target.dataset.action === "resume-saved-inventory") {
    const saved = readSavedInventory(state.projectId, state.farmId);
    if (saved) window.location.assign(saved.path);
    return;
  }
  if (target.dataset.inventorySection) {
    state.inventorySection = target.dataset.inventorySection;
    state.resultPreview = null;
    state.exportPreviewId = null;
    updateUrl();
    render();
    document.querySelector(`[data-inventory-section="${state.inventorySection}"]`)?.focus();
    return;
  }
  if (target.dataset.exportFormat) {
    state.exportDraft.format = target.dataset.exportFormat;
    state.exportDraft.confirmed = false;
    state.lastExportId = null;
    updateUrl(true);
    render();
    document.querySelector(`[data-export-format="${state.exportDraft.format}"]`)?.focus();
    return;
  }
  if (target.dataset.exportModule) {
    const module = target.dataset.exportModule;
    if (state.exportDraft.modules.includes(module) && state.exportDraft.modules.length === 1) {
      showToast("Mantenha ao menos um módulo incluído na exportação.");
      target.focus();
      return;
    }
    state.exportDraft.modules = state.exportDraft.modules.includes(module)
      ? state.exportDraft.modules.filter((candidate) => candidate !== module)
      : exportModuleCatalog.map((candidate) => candidate.id).filter((candidate) => [...state.exportDraft.modules, module].includes(candidate));
    state.exportDraft.confirmed = false;
    state.lastExportId = null;
    updateUrl(true);
    render();
    document.querySelector(`[data-export-module="${module}"]`)?.focus();
    return;
  }
  if (target.dataset.action === "confirm-export-simulation") {
    state.exportDraft.confirmed = true;
    state.lastExportId = null;
    updateUrl(true);
    render();
    document.querySelector('[data-action="generate-simulated-export"]')?.focus();
    return;
  }
  if (target.dataset.action === "generate-simulated-export") {
    const cycles = cyclesIncludedInResults();
    const farm = currentFarm();
    if (!farm || !resultsAreConsolidated(cycles, farm) || state.revisionStatus !== "final" || state.currentFinalRevision !== state.revisionNumber || !state.exportDraft.confirmed) return;
    const scope = exportScopeOptions(farm, cycles).find((candidate) => candidate.value === state.exportDraft.scope);
    const record = {
      id: `export-r${state.revisionNumber}-${state.exportRecords.length + 1}`,
      revision: state.revisionNumber,
      format: state.exportDraft.format.toUpperCase(),
      scopeLabel: scope?.label ?? "Inventário completo",
      modules: exportModuleCatalog.filter((module) => state.exportDraft.modules.includes(module.id)).map((module) => module.label),
      createdAt: "Gerado nesta sessão",
    };
    if (!record.modules.length) return;
    state.exportRecords = [...state.exportRecords, record];
    state.lastExportId = record.id;
    state.exportDraft.confirmed = false;
    updateUrl(true);
    render();
    document.querySelector(".export-result")?.scrollIntoView({ block: "center", behavior: "auto" });
    return;
  }
  if (target.dataset.action === "create-correction") {
    if (state.revisionStatus !== "final") return;
    const finalizedSnapshot = createRevisionSnapshot();
    if (!state.revisionHistory.some((revision) => revision.number === state.revisionNumber)) {
      state.revisionHistory = [...state.revisionHistory, {
        number: state.revisionNumber,
        status: "final",
        note: state.revisionNote || "Versão finalizada",
        snapshot: finalizedSnapshot,
      }];
    }
    state.revisionBase = state.currentFinalRevision;
    state.revisionNumber = state.currentFinalRevision + 1;
    state.revisionStatus = "draft";
    state.revisionNote = "";
    state.completedCycles = state.completedCycles.filter((cycle) => cycle.number !== state.cycleNumber);
    state.cycleDraft = { ...state.cycleDraft, status: "draft" };
    state.cycleOutcome = null;
    state.cycleStep = "production";
    state.exportDraft.confirmed = false;
    state.lastExportId = null;
    state.revisionPreviewNumber = null;
    updateUrl();
    render();
    document.querySelector("#revision-note")?.focus();
    return;
  }
  if (target.dataset.action === "finalize-revision") {
    const farm = currentFarm();
    if (!farm || !resultsAreConsolidated(cyclesIncludedInResults(), farm)) return;
    if (!state.revisionNote.trim()) {
      showToast("Informe o motivo da correção antes de finalizar a Revisão.");
      document.querySelector("#revision-note")?.focus();
      return;
    }
    state.revisionHistory = [
      ...state.revisionHistory.filter((revision) => revision.number !== state.revisionNumber),
      { number: state.revisionNumber, status: "final", note: state.revisionNote.trim(), snapshot: createRevisionSnapshot() },
    ];
    state.revisionStatus = "final";
    state.currentFinalRevision = state.revisionNumber;
    state.revisionBase = 0;
    state.exportDraft.confirmed = false;
    updateUrl();
    render();
    document.querySelector(".revision-status")?.scrollIntoView({ block: "center", behavior: "auto" });
    return;
  }
  if (target.dataset.viewExport) {
    state.exportPreviewId = target.dataset.viewExport;
    render();
    document.querySelector("#archived-export-title")?.focus();
    return;
  }
  if (target.dataset.viewRevision) {
    state.revisionPreviewNumber = Number(target.dataset.viewRevision);
    render();
    document.querySelector("#archived-revision-title")?.focus();
    return;
  }
  if (target.dataset.action === "close-revision-preview") {
    const previousNumber = state.revisionPreviewNumber;
    state.revisionPreviewNumber = null;
    render();
    const trigger = [...document.querySelectorAll("[data-view-revision]")]
      .find((candidate) => Number(candidate.dataset.viewRevision) === previousNumber);
    if (trigger) {
      trigger.closest("details").open = true;
      trigger.focus();
    }
    return;
  }
  if (target.dataset.action === "close-export-preview") {
    const previousId = state.exportPreviewId;
    state.exportPreviewId = null;
    render();
    const trigger = [...document.querySelectorAll("[data-view-export]")]
      .find((candidate) => candidate.dataset.viewExport === previousId);
    if (trigger) {
      trigger.closest("details").open = true;
      trigger.focus();
    }
    return;
  }
  if (target.dataset.action === "resume-current-cycle") {
    state.inventorySection = "cycles";
    updateUrl();
    render();
    document.querySelector("#cycle-step-title")?.focus();
    return;
  }
  if (["preview-icv", "preview-final-report"].includes(target.dataset.action)) {
    state.resultPreview = target.dataset.action === "preview-icv" ? "icv" : "report";
    render();
    setResultBackgroundInert(true);
    document.querySelector("#result-preview-title")?.focus();
    return;
  }
  if (target.dataset.action === "close-result-preview") {
    closeResultPreview();
    return;
  }
  if (target.dataset.action === "resolve-cycle-pending") {
    state.inventorySection = "cycles";
    const identification = cycleIdentificationErrors();
    if (identification.errors.length) {
      state.cycleStep = "identification";
      state.cycleErrors = identification.errors;
      state.cyclePeriodConflict = identification.outsideInventory;
      updateUrl();
      render();
      focusFirstInvalidCycleField();
      return;
    }
    const production = cycleProductionErrors();
    if (production.length) {
      state.cycleStep = "production";
      state.cycleErrors = production;
      state.cyclePeriodConflict = false;
      updateUrl();
      render();
      document.querySelector("#cycle-production")?.focus();
      return;
    }
    updateUrl();
    render();
    document.querySelector("#cycle-step-title")?.focus();
    return;
  }
  if (target.dataset.action === "new-inventory") {
    openNewInventory();
    return;
  }
  if (target.dataset.action === "cancel-inventory-preparation") {
    navigate({ projectId: state.projectId, farmId: state.farmId, tab: "inventories" });
    return;
  }
  if (target.dataset.action === "continue-inventory-identity") {
    const errors = inventoryIdentityErrors();
    state.formErrors = errors;
    if (errors.length) {
      render();
      focusFirstInvalidIdentityField();
      return;
    }
    state.preparationStep = "scope";
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "back-to-inventory-identity") {
    state.preparationStep = "identity";
    state.formErrors = [];
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "continue-inventory-scope") {
    const errors = inventoryScopeErrors();
    state.formErrors = errors;
    if (errors.length) {
      render();
      document.querySelector(".form-errors")?.scrollIntoView({ block: "center" });
      return;
    }
    state.preparationStep = "context";
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "back-to-inventory-scope") {
    state.preparationStep = "scope";
    state.formErrors = [];
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "toggle-environment-adjustment") {
    state.environmentAdjustmentOpen = !state.environmentAdjustmentOpen;
    if (!state.environmentAdjustmentOpen) {
      state.inventoryDraft.adjustedPrecipitation = "";
      state.inventoryDraft.inventorySoilAdjustments = {};
      state.inventoryDraft.plotSoilAdjustments = {};
    }
    updateUrl(true);
    render();
    return;
  }
  if (target.dataset.action === "finish-inventory-preparation") {
    const identityErrors = inventoryIdentityErrors();
    const scopeErrors = inventoryScopeErrors();
    if (identityErrors.length || scopeErrors.length) {
      state.formErrors = identityErrors.length ? identityErrors : scopeErrors;
      state.preparationStep = identityErrors.length ? "identity" : "scope";
      updateUrl();
      render();
      if (identityErrors.length) focusFirstInvalidIdentityField();
      return;
    }
    state.screen = "first-cycle";
    state.formErrors = [];
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "review-inventory-preparation") {
    state.dependentDataStarted = hasDependentCycleData();
    state.screen = "inventory-preparation";
    state.preparationStep = "context";
    updateUrl();
    render();
    return;
  }
  if (target.dataset.cyclePlot) {
    state.cycleDraft.plotCode = target.dataset.cyclePlot;
    applyPendingStageCopiesForPlot(state.cycleDraft.plotCode);
    pruneOverlapDecisions();
    state.cycleErrors = [];
    state.cyclePeriodConflict = false;
    updateUrl(true);
    render();
    return;
  }
  if (target.dataset.overlapCycle && target.dataset.overlapOccupation) {
    state.cycleDraft.overlapDecisions[target.dataset.overlapCycle] = target.dataset.overlapOccupation;
    state.cycleErrors = [];
    updateUrl(true);
    render();
    return;
  }
  if (target.dataset.action === "continue-cycle-identification") {
    const result = cycleIdentificationErrors();
    state.cycleErrors = result.errors;
    state.cyclePeriodConflict = result.outsideInventory;
    if (result.errors.length) {
      updateUrl(true);
      render();
      focusFirstInvalidCycleField();
      return;
    }
    state.cycleStep = "production";
    state.cycleErrors = [];
    state.cyclePeriodConflict = false;
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "back-to-cycle-identification") {
    state.cycleStep = "identification";
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "continue-cycle-production") {
    state.cycleErrors = cycleProductionErrors();
    if (state.cycleErrors.length) {
      render();
      document.querySelector("#cycle-production")?.focus();
      return;
    }
    state.cycleStep = "inputs";
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "back-to-cycle-production") {
    state.cycleStep = "production";
    state.cycleErrors = [];
    updateUrl();
    render();
    return;
  }
  if (target.dataset.copyStage) {
    state.stageCopyDraft = { stageId: target.dataset.copyStage, destinations: [] };
    render();
    document.querySelector(".stage-copy-panel")?.scrollIntoView({ block: "center", behavior: "auto" });
    return;
  }
  if (target.dataset.copyDestination && state.stageCopyDraft) {
    const destination = target.dataset.copyDestination;
    state.stageCopyDraft.destinations = state.stageCopyDraft.destinations.includes(destination)
      ? state.stageCopyDraft.destinations.filter((key) => key !== destination)
      : [...state.stageCopyDraft.destinations, destination];
    render();
    document.querySelector(`[data-copy-destination="${destination}"]`)?.focus();
    return;
  }
  if (target.dataset.action === "cancel-stage-copy") {
    state.stageCopyDraft = null;
    render();
    return;
  }
  if (target.dataset.action === "confirm-stage-copy" && state.stageCopyDraft?.destinations.length) {
    const draft = state.stageCopyDraft;
    const destinations = new Map(compatibleStageDestinations().map((destination) => [destination.key, destination]));
    const sourceInputs = normalizeStageInputList(state.cycleDraft.stageInputs[draft.stageId]);
    const copies = draft.destinations.flatMap((key) => {
      const destination = destinations.get(key);
      if (!destination) return [];
      return [{
        stageId: draft.stageId,
        destinationType: destination.type,
        destinationId: destination.id,
        destinationLabel: destination.label,
        inputs: cloneStageInputs(sourceInputs),
      }];
    });
    const copiedKeys = new Set(copies.map(stageCopyKey));
    state.stageCopies = [
      ...state.stageCopies.filter((copy) => !copiedKeys.has(stageCopyKey(copy))),
      ...copies,
    ];
    copies.forEach(applyStageCopyToCompletedCycle);
    state.stageCopyDraft = null;
    updateUrl(true);
    render();
    showToast(`${copies.length} ${copies.length === 1 ? "cópia independente criada" : "cópias independentes criadas"}.`);
    return;
  }
  if (target.dataset.addStageInput) {
    const stage = target.dataset.addStageInput;
    const inputs = normalizeStageInputList(state.cycleDraft.stageInputs[stage]);
    inputs.push({ name: "", quantity: "" });
    state.cycleDraft.stageInputs[stage] = inputs;
    updateUrl(true);
    render();
    const suffix = inputs.length === 1 ? "" : `-${inputs.length}`;
    document.querySelector(`#cycle-input-${stage}-name${suffix}`)?.focus();
    return;
  }
  if (target.dataset.removeStageInput) {
    const stage = target.dataset.removeStageInput;
    const index = Number(target.dataset.stageInputIndex);
    const inputs = normalizeStageInputList(state.cycleDraft.stageInputs[stage]);
    if (Number.isInteger(index) && index >= 0) inputs.splice(index, 1);
    state.cycleDraft.stageInputs[stage] = inputs;
    updateUrl(true);
    render();
    document.querySelector(`[data-add-stage-input="${stage}"]`)?.focus();
    return;
  }
  if (target.dataset.cycleStage) {
    const stage = target.dataset.cycleStage;
    const selected = state.cycleDraft.selectedStages.includes(stage);
    state.cycleDraft.selectedStages = selected
      ? state.cycleDraft.selectedStages.filter((item) => item !== stage)
      : [...state.cycleDraft.selectedStages, stage];
    if (!selected && !normalizeStageInputList(state.cycleDraft.stageInputs[stage]).length) {
      state.cycleDraft.stageInputs[stage] = [{ name: "", quantity: "" }];
    }
    if (selected && state.stageCopyDraft?.stageId === stage) state.stageCopyDraft = null;
    updateUrl(true);
    render();
    return;
  }
  if (target.dataset.action === "continue-cycle-inputs") {
    state.cycleStep = "conclusion";
    state.cycleErrors = [];
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "back-to-cycle-inputs") {
    state.cycleStep = "inputs";
    state.cycleErrors = [];
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "complete-cycle") {
    const identification = cycleIdentificationErrors();
    if (identification.errors.length) {
      state.cycleStep = "identification";
      state.cycleErrors = identification.errors;
      state.cyclePeriodConflict = identification.outsideInventory;
      updateUrl(true);
      render();
      focusFirstInvalidCycleField();
      return;
    }
    const productionErrors = cycleProductionErrors();
    if (productionErrors.length) {
      state.cycleStep = "production";
      state.cycleErrors = productionErrors;
      updateUrl(true);
      render();
      document.querySelector("#cycle-production")?.focus();
      return;
    }
    state.cycleDraft.status = "completed";
    state.cycleErrors = [];
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (["add-cycle-same-plot", "add-cycle-to-farm"].includes(target.dataset.action)) {
    archiveCurrentCycle();
    const plotCode = target.dataset.action === "add-cycle-same-plot" ? state.cycleDraft.plotCode : "";
    const crop = state.inventoryDraft.cropScope === "specific" ? state.inventoryDraft.specificCrop : "";
    resetCycleState({ plotCode, crop, number: state.cycleNumber + 1 });
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "add-cycle-next-plot") {
    const nextPlotCode = nextUnstartedPlotCode();
    if (!nextPlotCode) return;
    archiveCurrentCycle();
    const crop = state.inventoryDraft.cropScope === "specific" ? state.inventoryDraft.specificCrop : "";
    resetCycleState({ plotCode: nextPlotCode, crop, number: state.cycleNumber + 1 });
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "complete-current-plot") {
    archiveCurrentCycle();
    state.cycleOutcome = "plot-completed";
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "end-cycle-entry") {
    archiveCurrentCycle();
    state.cycleOutcome = "entry-ended";
    updateUrl();
    render();
    window.scrollTo({ top: 0, behavior: "auto" });
    return;
  }
  if (target.dataset.action === "edit-inventory-period") {
    state.screen = "inventory-preparation";
    state.preparationStep = "identity";
    updateUrl();
    render();
    document.querySelector("#inventory-start")?.focus();
    return;
  }
  if (target.dataset.scope) {
    state.inventoryDraft.cropScope = target.dataset.scope;
    if (target.dataset.scope === "all") state.inventoryDraft.specificCrop = "";
    state.formErrors = [];
    updateUrl(true);
    render();
    return;
  }
  if (target.dataset.mode) {
    if (target.dataset.mode === state.inventoryDraft.territorialMode) return;
    if (hasDependentCycleData()) {
      state.pendingMode = target.dataset.mode;
      render();
      return;
    }
    state.inventoryDraft.territorialMode = target.dataset.mode;
    if (target.dataset.mode === "without-plots") {
      state.inventoryDraft.selectedPlots = [];
      state.inventoryDraft.plotSoilAdjustments = {};
    } else {
      state.inventoryDraft.inventorySoilAdjustments = {};
    }
    state.formErrors = [];
    state.restartNotice = false;
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "simulate-dependent-data") {
    state.dependentDataStarted = true;
    state.restartNotice = false;
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "clear-dependent-data") {
    state.dependentDataStarted = false;
    updateUrl();
    render();
    return;
  }
  if (target.dataset.action === "cancel-mode-change") {
    state.pendingMode = null;
    render();
    return;
  }
  if (target.dataset.action === "confirm-mode-change") {
    state.inventoryDraft.territorialMode = state.pendingMode;
    state.inventoryDraft.selectedPlots = [];
    state.inventoryDraft.plotSoilAdjustments = {};
    state.inventoryDraft.inventorySoilAdjustments = {};
    state.completedCycles = [];
    state.stageCopies = [];
    state.stageCopyDraft = null;
    resetCycleState({ crop: state.inventoryDraft.cropScope === "specific" ? state.inventoryDraft.specificCrop : "" });
    state.dependentDataStarted = false;
    state.pendingMode = null;
    state.restartNotice = true;
    state.formErrors = [];
    updateUrl();
    render();
    return;
  }
  if (target.dataset.selectPlot) {
    const selected = state.inventoryDraft.selectedPlots;
    state.inventoryDraft.selectedPlots = selected.includes(target.dataset.selectPlot)
      ? selected.filter((code) => code !== target.dataset.selectPlot)
      : [...selected, target.dataset.selectPlot];
    updateUrl(true);
    render();
    return;
  }
  if (target.dataset.action === "add-plot-inline") {
    state.inlinePlotOpen = true;
    state.newPlot = { code: "", name: "", area: "" };
    render();
    document.querySelector("#new-plot-code")?.focus();
    return;
  }
  if (target.dataset.action === "cancel-plot-inline") {
    state.inlinePlotOpen = false;
    state.newPlot = { code: "", name: "", area: "" };
    render();
    return;
  }
  if (target.dataset.action === "save-plot-inline") {
    const code = state.newPlot.code.trim().toUpperCase();
    const name = state.newPlot.name.trim();
    const area = state.newPlot.area.trim();
    if (!code || !name || !area) {
      showToast("Informe código, nome e área para cadastrar o Talhão.");
      return;
    }
    const farm = currentFarm();
    if (!farm.plots.some((plot) => plot.code === code)) {
      const plot = { code, name, area: `${area} ha`, soil: "A confirmar", crop: "Ainda não informado" };
      farm.plots.push(plot);
      state.inventoryDraft.customPlots.push(plot);
    }
    if (!state.inventoryDraft.selectedPlots.includes(code)) state.inventoryDraft.selectedPlots.push(code);
    state.inlinePlotOpen = false;
    state.newPlot = { code: "", name: "", area: "" };
    updateUrl(true);
    render();
    showToast(`${code} cadastrado na Fazenda e incluído no Inventário.`);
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

document.addEventListener("keydown", (event) => {
  if (state.resultPreview) {
    if (event.key === "Escape") {
      event.preventDefault();
      closeResultPreview();
      return;
    }
    if (event.key === "Tab") {
      const dialog = document.querySelector(".result-preview");
      const focusable = [...dialog.querySelectorAll('button:not(:disabled), [href], [tabindex="0"]')];
      if (!focusable.length) return;
      const first = focusable[0];
      const last = focusable.at(-1);
      if (event.shiftKey || document.activeElement === last) {
        event.preventDefault();
        (event.shiftKey ? last : first).focus();
      } else if (!dialog.contains(document.activeElement)) {
        event.preventDefault();
        first.focus();
      }
      return;
    }
  }
  const summary = event.target.closest(".result-drilldown > summary, .revision-record > summary");
  if (!summary || !["Enter", " "].includes(event.key)) return;
  event.preventDefault();
  summary.parentElement.open = !summary.parentElement.open;
});

document.addEventListener("input", (event) => {
  if (event.target.dataset.exportField === "scope") {
    state.exportDraft.scope = event.target.value;
    state.exportDraft.confirmed = false;
    state.lastExportId = null;
    updateUrl(true);
    render();
    document.querySelector("#export-scope")?.focus();
    return;
  }
  if (event.target.dataset.revisionField === "note") {
    state.revisionNote = event.target.value;
    updateUrl(true);
    return;
  }
  const copyField = Object.hasOwn(event.target.dataset, "stageCopyInputName")
    ? "name"
    : Object.hasOwn(event.target.dataset, "stageCopyInputQuantity") ? "quantity" : null;
  if (copyField) {
    const record = event.target.closest("[data-stage-copy-record]");
    const copy = state.stageCopies.find((candidate) => stageCopyKey(candidate) === record?.dataset.stageCopyRecord);
    const index = Number(copyField === "name" ? event.target.dataset.stageCopyInputName : event.target.dataset.stageCopyInputQuantity);
    if (copy?.inputs[index]) {
      copy.inputs[index][copyField] = event.target.value;
      applyStageCopyToCompletedCycle(copy);
    }
    updateUrl(true);
    return;
  }
  if (event.target.dataset.cycleInputField) {
    const stage = event.target.dataset.cycleInputStage;
    const index = Number(event.target.dataset.stageInputIndex);
    const inputs = normalizeStageInputList(state.cycleDraft.stageInputs[stage]);
    while (inputs.length <= index) inputs.push({ name: "", quantity: "" });
    inputs[index][event.target.dataset.cycleInputField] = event.target.value;
    state.cycleDraft.stageInputs[stage] = inputs;
    updateUrl(true);
    return;
  }
  if (event.target.dataset.cycleField) {
    state.cycleDraft[event.target.dataset.cycleField] = event.target.value;
    pruneOverlapDecisions();
    state.cycleErrors = [];
    state.cyclePeriodConflict = false;
    updateUrl(true);
    return;
  }
  if (event.target.dataset.newPlotField) {
    state.newPlot[event.target.dataset.newPlotField] = event.target.value;
    return;
  }
  if (event.target.dataset.plotSoilCode && event.target.dataset.plotSoilProperty) {
    const code = event.target.dataset.plotSoilCode;
    if (!state.inventoryDraft.plotSoilAdjustments[code]) state.inventoryDraft.plotSoilAdjustments[code] = {};
    state.inventoryDraft.plotSoilAdjustments[code][event.target.dataset.plotSoilProperty] = event.target.value;
    updateUrl(true);
    return;
  }
  if (event.target.dataset.inventorySoilProperty) {
    state.inventoryDraft.inventorySoilAdjustments[event.target.dataset.inventorySoilProperty] = event.target.value;
    updateUrl(true);
    return;
  }
  if (event.target.dataset.inventoryField) {
    state.inventoryDraft[event.target.dataset.inventoryField] = event.target.value;
    updateUrl(true);
    return;
  }
  if (event.target.id !== "global-search") return;
  state.searchTerm = event.target.value;
  render();
});

document.addEventListener("change", (event) => {
  if (!Object.hasOwn(event.target.dataset, "stageCopyInputName")
    && !Object.hasOwn(event.target.dataset, "stageCopyInputQuantity")) return;
  render();
});

window.addEventListener("popstate", () => {
  const next = new URLSearchParams(window.location.search);
  state.projectId = next.get("project");
  state.farmId = next.get("farm");
  state.tab = next.get("tab") ?? "overview";
  state.screen = next.get("screen");
  state.preparationStep = next.get("step") ?? "identity";
  state.inventoryDraft = createInventoryDraft(next);
  restoreCustomPlotsToFarm();
  state.dependentDataStarted = next.get("started") === "1";
  state.pendingMode = null;
  state.environmentAdjustmentOpen = next.get("adjust") === "1";
  state.inventorySection = inventorySectionFrom(next);
  state.resultPreview = null;
  state.exportPreviewId = null;
  state.revisionPreviewNumber = null;
  state.cycleStep = next.get("cycleStep") ?? "identification";
  state.cycleDraft = createCycleDraft(next);
  state.completedCycles = createCompletedCycles(next);
  state.stageCopies = createStageCopies(next);
  state.stageCopyDraft = null;
  state.cycleErrors = [];
  state.cyclePeriodConflict = false;
  state.cycleNumber = Math.max(1, Number(next.get("cycleNumber")) || 1);
  state.cycleOutcome = ["plot-completed", "entry-ended"].includes(next.get("cycleOutcome")) ? next.get("cycleOutcome") : null;
  state.revisionNumber = Math.max(1, Number(next.get("revision")) || 1);
  state.revisionStatus = revisionStatusFrom(next);
  state.currentFinalRevision = Math.max(0, Number(next.get("currentRevision")) || (state.revisionStatus === "final" ? state.revisionNumber : 0));
  state.revisionBase = Math.max(0, Number(next.get("revisionBase")) || 0);
  state.revisionNote = next.get("revisionNote") ?? "";
  state.revisionHistory = createRevisionHistory(next);
  state.exportDraft = createExportDraft(next);
  state.exportRecords = createExportRecords(next);
  state.lastExportId = null;
  render();
});

render();
