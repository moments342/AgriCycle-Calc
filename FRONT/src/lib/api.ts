const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";
const DEV_SEED_TOKEN = import.meta.env.VITE_DEV_SEED_TOKEN ?? "dev-seed-token";

export type AuthUser = {
  id: string;
  fullName?: string;
  email: string;
};

export type AuthResponse = {
  accessToken: string;
  expiresAt: string;
  user: AuthUser;
};

export type CanonicalScenario = {
  email: string;
  userId: string;
  farmId: string;
  plotId: string;
  cropPeriodId: string;
  operationalRecordId: string;
  brCalcRunId: string;
  operationalRecordPath: string;
  compiledInputPath: string;
  brCalcRunPath: string;
  brCalcRunModulesPath: string;
  brCalcRunLciPath: string;
};

export type Farm = {
  id: string;
  ownerId: string;
  name: string;
  location?: string;
  totalAreaHectares: number;
  productiveAreaHectares: number;
};

export type Plot = {
  id: string;
  farmId: string;
  name: string;
  areaHectares: number;
  status: string;
};

export type CropPeriod = {
  id: string;
  plotId: string;
  cropName: string;
  startDate: string;
  endDate?: string;
  notes?: string;
};

export type OperationalRecordItem = {
  id: string;
  category: string;
  itemName?: string;
  catalogCode?: string;
  quantity: number;
  unit: string;
  densityKgPerM3?: number;
  benefitTimeYears?: number;
  activeIngredientName?: string;
  activeIngredientConcentration?: number;
  compositionNPercent?: number;
  compositionP2o5Percent?: number;
  compositionK2oPercent?: number;
  reliabilityScore?: number;
  completenessScore?: number;
  temporalDifferenceScore?: number;
  geographicalDifferenceScore?: number;
  technologicalDifferenceScore?: number;
  notes?: string;
};

export type OperationalRecord = {
  id: string;
  plotId: string;
  cropPeriodId: string;
  applicationDate: string;
  notes?: string;
  items: OperationalRecordItem[];
};

export type CompiledInputItem = {
  sourceItemId?: string;
  category?: string;
  normalizedName?: string;
  canonicalKey?: string;
  quantityPerHectare?: number;
  canonicalUnit?: string;
  [key: string]: unknown;
};

export type BrCompiledInput = {
  id?: string;
  operationalRecordId?: string;
  items?: CompiledInputItem[];
  [key: string]: unknown;
};

export type BrCalcModule = {
  id: string;
  moduleCode: string;
  moduleDisplayName: string;
  status: "COMPLETED" | "PENDING" | "FAILED";
  note?: string;
  resultPayload?: Record<string, unknown> | null;
  createdAt?: string;
};

export type BrCalcRun = {
  id: string;
  operationalRecordId: string;
  plotId: string;
  cropPeriodId: string;
  climateCondition: string;
  soilPh: number;
  phClass: string;
  status: "COMPLETED" | "PARTIAL" | "FAILED" | "STALE";
  totalModules: number;
  completedModules: number;
  pendingModules: number;
  failedModules: number;
  createdAt: string;
  modules: BrCalcModule[];
};

export type DashboardFlowTotal = {
  flowName: string;
  unit: string;
  totalQuantity: number;
};

export type DashboardModuleTotal = {
  moduleCode: string;
  unit: string;
  totalQuantity: number;
};

export type DashboardCategoryTotal = {
  categoryCode: string;
  unit: string;
  totalQuantity: number;
};

export type DashboardSummary = {
  farmsWithResults: number;
  plotsWithResults: number;
  runsWithResults: number;
  biosphereTotals: DashboardFlowTotal[];
  technosphereTotals: DashboardFlowTotal[];
  moduleTotals: DashboardModuleTotal[];
  categoryTotals: DashboardCategoryTotal[];
};

export type DashboardPeriodTotal = {
  year: number;
  month?: number;
  moduleCode: string;
  flowName: string;
  unit: string;
  totalQuantity: number;
};

export type DashboardPlotRanking = {
  plotId: string;
  plotName: string;
  totalQuantity: number;
};

export type DashboardFarmComparison = {
  farmId: string;
  farmName: string;
  totalQuantity: number;
};

export type DashboardData = {
  summary: DashboardSummary;
  monthly: DashboardPeriodTotal[];
  annual: DashboardPeriodTotal[];
  plotsRanking: DashboardPlotRanking[];
  farmsComparison: DashboardFarmComparison[];
};

export type LciFlowResult = {
  contractVersion: string;
  brCalcRunId: string;
  sourceRecordId: string;
  plotId: string;
  plotName: string;
  cropPeriodId: string;
  cropName: string;
  applicationDate: string;
  plotAreaHectares: number;
  runStatus: string;
  summary: {
    totalSourceItems: number;
    projectedTechnosphereFlows: number;
    projectedBiosphereFlows: number;
    completedModules: number;
    pendingModules: number;
  };
  technosphereCategories: Array<{
    code: string;
    displayName: string;
    workbookName: string;
    workbookSheetName: string;
    projectionStatus: string;
    flows: Array<{
      flowName: string;
      quantityPerHectare: number;
      unit: string;
      sourceWorkbook: string;
      sourceSheet: string;
      sourceItemIds: string[];
    }>;
  }>;
  biosphereModules: Array<{
    moduleCode: string;
    moduleDisplayName: string;
    workbookName: string;
    workbookSheetName: string;
    projectionStatus: string;
    note?: string;
    flows: Array<{
      flowName: string;
      quantityPerHectare: number;
      unit: string;
    }>;
  }>;
};

export type ItemCategory = {
  code: string;
  displayName: string;
  suggestedUnits: string[];
};

export type CatalogItem = {
  code: string;
  displayName: string;
  defaultUnit?: string;
  category?: string;
  [key: string]: unknown;
};

export type AppSnapshot = {
  user: AuthUser;
  farms: Farm[];
  plots: Plot[];
  cropPeriods: CropPeriod[];
  records: OperationalRecord[];
  record: OperationalRecord;
  compiledInput: BrCompiledInput;
  run: BrCalcRun;
  lci: LciFlowResult;
  categories: ItemCategory[];
  catalogs: Record<string, CatalogItem[]>;
  dashboard: DashboardData;
};

export type BrWorkbookField = {
  fieldKey: string;
  sourceVersion: string;
  sheet: string;
  cell: string;
  section: string;
  label: string;
  unit?: string;
  type: "NUMBER" | "TEXT" | "SELECT" | "DATE";
  required: boolean;
  calculated: boolean;
  defaultValue?: string;
  sourceFormula?: string;
  helpText?: string;
};

export type BrWorkbookSection = {
  sourceVersion: string;
  sheet: string;
  section: string;
  startRow: number;
  description?: string;
};

export type BrInputValue = {
  id: string;
  farmId: string;
  plotId: string;
  cropPeriodId: string;
  fieldKey: string;
  value?: string;
  unit?: string;
  comment?: string;
};

export type BrRunFlow = {
  id: string;
  flowType: string;
  moduleCode?: string;
  categoryCode?: string;
  lciCategory?: string;
  compartment?: string;
  flowName: string;
  quantity: number;
  unit: string;
  quantityPerHectare: number;
  quantityPerKg?: number;
  sourceSheet?: string;
  sourceCell?: string;
};

type RequestOptions = RequestInit & {
  token?: string;
};

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers = new Headers(options.headers);
  if (!headers.has("Content-Type") && options.body) {
    headers.set("Content-Type", "application/json");
  }
  if (options.token) {
    headers.set("Authorization", `Bearer ${options.token}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Erro ${response.status} em ${path}`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export async function login(email: string, password: string): Promise<AuthResponse> {
  return request<AuthResponse>("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });
}

export async function logout(token: string): Promise<void> {
  await request<void>("/api/auth/logout", {
    method: "POST",
    token,
  });
}

export async function getMe(token: string): Promise<AuthUser> {
  return request<AuthUser>("/api/auth/me", { token });
}

export async function ensureDevScenario(): Promise<CanonicalScenario> {
  return request<CanonicalScenario>("/api/dev/canonical-scenario", {
    headers: {
      "X-Dev-Seed-Token": DEV_SEED_TOKEN,
    },
  });
}

export async function loadDashboard(token: string, user: AuthUser, filters: Record<string, string> = {}): Promise<AppSnapshot> {
  const [
    farms,
    plots,
    cropPeriods,
    records,
    runs,
    categories,
    catalogs,
  ] = await Promise.all([
    request<Farm[]>("/api/farms", { token }),
    request<Plot[]>("/api/plots", { token }),
    request<CropPeriod[]>("/api/crop-periods", { token }),
    request<OperationalRecord[]>("/api/operational-records", { token }),
    request<BrCalcRun[]>("/api/br-calc/runs", { token }),
    request<ItemCategory[]>("/api/catalogs/item-categories", { token }),
    loadCatalogs(token),
  ]);

  const record = selectLatestRecord(records);
  if (!record) {
    throw new Error("Nenhum lançamento operacional encontrado para este usuário.");
  }

  const run = selectRunForRecord(runs, record.id);
  if (!run) {
    throw new Error("Nenhuma execução BR-Calc encontrada para o lançamento mais recente.");
  }

  const [compiledInput, lci, dashboard] = await Promise.all([
    request<BrCompiledInput>(`/api/br-compiled-inputs/${record.id}`, { token }),
    request<LciFlowResult>(`/api/br-calc/runs/${run.id}/lci`, { token }),
    loadDashboardData(token, filters),
  ]);

  return {
    user,
    farms,
    plots,
    cropPeriods,
    records,
    record,
    compiledInput,
    run,
    lci,
    categories,
    catalogs,
    dashboard,
  };
}

export async function loadDashboardData(token: string, filters: Record<string, string> = {}): Promise<DashboardData> {
  const query = toQuery(filters);
  const [summary, monthly, annual, plotsRanking, farmsComparison] = await Promise.all([
    request<DashboardSummary>(`/api/dashboard/summary${query}`, { token }),
    request<DashboardPeriodTotal[]>(`/api/dashboard/monthly${query}`, { token }),
    request<DashboardPeriodTotal[]>(`/api/dashboard/annual${query}`, { token }),
    request<DashboardPlotRanking[]>(`/api/dashboard/plots-ranking${query}`, { token }),
    request<DashboardFarmComparison[]>(`/api/dashboard/farms-comparison${query}`, { token }),
  ]);

  return {
    summary,
    monthly,
    annual,
    plotsRanking,
    farmsComparison,
  };
}

export async function updateFarm(token: string, farm: Farm): Promise<Farm> {
  return request<Farm>(`/api/farms/${farm.id}`, {
    method: "PUT",
    token,
    body: JSON.stringify({
      name: farm.name,
      location: farm.location,
      totalAreaHectares: farm.totalAreaHectares,
      productiveAreaHectares: farm.productiveAreaHectares,
    }),
  });
}

export async function updatePlot(token: string, plot: Plot): Promise<Plot> {
  return request<Plot>(`/api/plots/${plot.id}`, {
    method: "PUT",
    token,
    body: JSON.stringify({
      name: plot.name,
      areaHectares: plot.areaHectares,
      status: plot.status,
    }),
  });
}

export async function loadBrWorkbookSections(token: string, sheet = "Input Data"): Promise<BrWorkbookSection[]> {
  return request<BrWorkbookSection[]>(`/api/br-workbook/sections?sheet=${encodeURIComponent(sheet)}`, { token });
}

export async function loadBrWorkbookFields(token: string, sheet = "Input Data", section?: string): Promise<BrWorkbookField[]> {
  const params = new URLSearchParams({ sheet });
  if (section) {
    params.set("section", section);
  }
  return request<BrWorkbookField[]>(`/api/br-workbook/fields?${params.toString()}`, { token });
}

export async function loadBrInputValues(
  token: string,
  farmId: string,
  plotId: string,
  cropPeriodId: string,
): Promise<BrInputValue[]> {
  const params = new URLSearchParams({ farmId, plotId, cropPeriodId });
  return request<BrInputValue[]>(`/api/br-input-values?${params.toString()}`, { token });
}

export async function saveBrInputValues(
  token: string,
  farmId: string,
  plotId: string,
  cropPeriodId: string,
  values: Array<{ fieldKey: string; value?: string; unit?: string; comment?: string }>,
): Promise<BrInputValue[]> {
  return request<BrInputValue[]>("/api/br-input-values", {
    method: "PUT",
    token,
    body: JSON.stringify({ farmId, plotId, cropPeriodId, values }),
  });
}

export async function createBrRun(
  token: string,
  input: {
    farmId: string;
    plotId: string;
    cropPeriodId: string;
    periodStart: string;
    periodEnd?: string;
    climateCondition: string;
    soilPh: number;
  },
): Promise<BrCalcRun> {
  return request<BrCalcRun>("/api/br-runs", {
    method: "POST",
    token,
    body: JSON.stringify(input),
  });
}

export async function loadBrRunFlows(token: string, runId: string): Promise<BrRunFlow[]> {
  return request<BrRunFlow[]>(`/api/br-runs/${runId}/flows`, { token });
}

function selectLatestRecord(records: OperationalRecord[]) {
  const canonicalV2 = records.find((record) => record.notes === "CANONICAL_DEV_SCENARIO_V2");
  if (canonicalV2) {
    return canonicalV2;
  }

  return [...records].sort((left, right) => right.applicationDate.localeCompare(left.applicationDate))[0];
}

function selectRunForRecord(runs: BrCalcRun[], recordId: string) {
  return [...runs]
    .filter((run) => run.operationalRecordId === recordId)
    .sort((left, right) => right.createdAt.localeCompare(left.createdAt))[0];
}

async function loadCatalogs(token: string) {
  const endpoints = {
    fertilizers: "/api/catalogs/fertilizers",
    pesticides: "/api/catalogs/pesticides",
    operations: "/api/catalogs/operations",
    environmentalPropagation: "/api/catalogs/environmental-propagation",
    sugarcaneResidues: "/api/catalogs/sugarcane-residues",
    adjuvants: "/api/catalogs/adjuvants",
    packaging: "/api/catalogs/packaging",
    treatedWater: "/api/catalogs/treated-water",
    electricityHeat: "/api/catalogs/electricity-heat",
    drying: "/api/catalogs/drying",
    vehicleFuels: "/api/catalogs/vehicle-fuels",
    brModules: "/api/catalogs/br-modules",
  };

  const entries = await Promise.all(
    Object.entries(endpoints).map(async ([key, path]) => [
      key,
      await request<CatalogItem[]>(path, { token }),
    ]),
  );

  return Object.fromEntries(entries) as Record<string, CatalogItem[]>;
}

function toQuery(filters: Record<string, string>) {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value) {
      params.set(key, value);
    }
  });
  const query = params.toString();
  return query ? `?${query}` : "";
}

export { API_BASE_URL };
