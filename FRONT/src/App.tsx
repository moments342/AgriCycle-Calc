import {
  Activity,
  BarChart3,
  BookOpen,
  CheckCircle2,
  Database,
  FlaskConical,
  Layers3,
  Leaf,
  Loader2,
  LogOut,
  RefreshCw,
  Save,
  ShieldCheck,
  Sprout,
  TableProperties,
  TriangleAlert,
  UserRound,
} from "lucide-react";
import { useEffect, useMemo, useState, type FormEvent } from "react";
import {
  API_BASE_URL,
  AppSnapshot,
  AuthUser,
  BrCalcModule,
  BrInputValue,
  BrRunFlow,
  BrWorkbookField,
  BrWorkbookSection,
  CatalogItem,
  DashboardData,
  Farm,
  LciFlowResult,
  OperationalRecordItem,
  Plot,
  createBrRun,
  ensureDevScenario,
  loadBrInputValues,
  loadBrRunFlows,
  loadBrWorkbookFields,
  loadBrWorkbookSections,
  loadDashboard,
  login,
  logout as logoutRequest,
  saveBrInputValues,
  updateFarm,
  updatePlot,
} from "./lib/api";

type ViewKey = "overview" | "data" | "operational" | "brinput" | "brlci" | "catalogs";
type AuthSession = {
  token: string;
  user: AuthUser;
};

const SESSION_STORAGE_KEY = "agricycle.session";

const views: Array<{ key: ViewKey; label: string; icon: typeof Activity }> = [
  { key: "overview", label: "Painel", icon: Activity },
  { key: "data", label: "Dados", icon: Database },
  { key: "operational", label: "Operacional", icon: TableProperties },
  { key: "brinput", label: "BR Input", icon: Database },
  { key: "brlci", label: "BR + LCI", icon: FlaskConical },
  { key: "catalogs", label: "Catalogos", icon: BookOpen },
];

const catalogLabels: Record<string, string> = {
  fertilizers: "Corretivos e fertilizantes",
  pesticides: "Pesticidas",
  operations: "Operacoes agricolas",
  environmentalPropagation: "Ambiental e propagacao",
  sugarcaneResidues: "Residuos de cana",
  adjuvants: "Adjuvantes",
  packaging: "Embalagens",
  treatedWater: "Agua tratada",
  electricityHeat: "Eletricidade e calor",
  drying: "Secagem",
  vehicleFuels: "Combustiveis",
  brModules: "Modulos BR-Calc",
};

function App() {
  const [session, setSession] = useState<AuthSession | null>(() => readStoredSession());
  const [activeView, setActiveView] = useState<ViewKey>("overview");
  const [snapshot, setSnapshot] = useState<AppSnapshot | null>(null);
  const [dashboardFilters, setDashboardFilters] = useState<Record<string, string>>({ year: "2026" });
  const [isLoading, setIsLoading] = useState(Boolean(session));
  const [error, setError] = useState<string | null>(null);

  async function refresh(activeSession = session, filters = dashboardFilters) {
    if (!activeSession) {
      return;
    }

    setIsLoading(true);
    setError(null);

    try {
      const nextSnapshot = await loadDashboard(activeSession.token, activeSession.user, filters);
      setSnapshot(nextSnapshot);
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "Falha ao carregar dados do backend.");
    } finally {
      setIsLoading(false);
    }
  }

  async function applyDashboardFilters(nextFilters: Record<string, string>) {
    setDashboardFilters(nextFilters);
    await refresh(session, nextFilters);
  }

  function handleLogin(nextSession: AuthSession) {
    storeSession(nextSession);
    setSession(nextSession);
    setSnapshot(null);
    setActiveView("overview");
  }

  async function handleLogout() {
    const activeSession = session;
    clearStoredSession();
    setSession(null);
    setSnapshot(null);
    setError(null);

    if (activeSession) {
      try {
        await logoutRequest(activeSession.token);
      } catch {
        // Local session is already cleared.
      }
    }
  }

  useEffect(() => {
    if (!session) {
      return;
    }

    void refresh(session);
  }, [session?.token]);

  if (!session) {
    return <LoginPage onLogin={handleLogin} />;
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <img src="/agricycle-logo.svg" alt="AgriCycle" />
        </div>

        <nav className="nav-list" aria-label="Navegacao principal">
          {views.map((view) => {
            const Icon = view.icon;
            return (
              <button
                key={view.key}
                className={activeView === view.key ? "nav-item active" : "nav-item"}
                onClick={() => setActiveView(view.key)}
                title={view.label}
              >
                <Icon size={18} />
                <span>{view.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="sidebar-card">
          <span className="eyebrow">Backend</span>
          <strong>{API_BASE_URL.replace(/^https?:\/\//, "")}</strong>
          <span className={error ? "status-pill danger" : "status-pill"}>
            {error ? "Atencao" : snapshot ? "Conectado" : "Sincronizando"}
          </span>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div>
            <p className="eyebrow">Inventario agricola brasileiro</p>
            <h1>Pipeline BR-Calc e LCI</h1>
          </div>
          <div className="topbar-actions">
            <div className="user-chip" title={session.user.email}>
              <UserRound size={17} />
              <span>{session.user.email}</span>
            </div>
            <button className="icon-button" onClick={() => refresh()} title="Atualizar dados" disabled={isLoading}>
              {isLoading ? <Loader2 className="spin" size={18} /> : <RefreshCw size={18} />}
              <span>Atualizar</span>
            </button>
            <button className="ghost-button" onClick={handleLogout} title="Sair">
              <LogOut size={18} />
              <span>Sair</span>
            </button>
          </div>
        </header>

        {error && <ErrorPanel message={error} onRetry={() => refresh()} />}
        {!error && isLoading && <LoadingPanel />}
        {!error && !isLoading && snapshot && (
          <>
            {activeView === "overview" && (
              <Overview snapshot={snapshot} filters={dashboardFilters} onFiltersChange={applyDashboardFilters} />
            )}
            {activeView === "data" && <DataManagementView snapshot={snapshot} session={session} onSaved={() => refresh()} />}
            {activeView === "operational" && <OperationalView snapshot={snapshot} />}
            {activeView === "brinput" && <BrWorkbookInputView snapshot={snapshot} session={session} onSaved={() => refresh()} />}
            {activeView === "brlci" && <BrLciView snapshot={snapshot} />}
            {activeView === "catalogs" && <CatalogsView snapshot={snapshot} />}
          </>
        )}
      </main>
    </div>
  );
}

function LoginPage({ onLogin }: { onLogin: (session: AuthSession) => void }) {
  const [email, setEmail] = useState("demo@agricycle.local");
  const [password, setPassword] = useState("AgriCycle123!");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isPreparingDemo, setIsPreparingDemo] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [demoReady, setDemoReady] = useState(false);

  async function submitLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsSubmitting(true);
    setError(null);

    try {
      const auth = await login(email, password);
      onLogin({ token: auth.accessToken, user: auth.user });
    } catch (loginError) {
      setError(loginError instanceof Error ? loginError.message : "Nao foi possivel autenticar.");
    } finally {
      setIsSubmitting(false);
    }
  }

  async function prepareDemo() {
    setIsPreparingDemo(true);
    setError(null);

    try {
      const scenario = await ensureDevScenario();
      setEmail(scenario.email);
      setPassword("AgriCycle123!");
      setDemoReady(true);
    } catch (demoError) {
      setError(demoError instanceof Error ? demoError.message : "Nao foi possivel preparar o cenario demo.");
    } finally {
      setIsPreparingDemo(false);
    }
  }

  return (
    <main className="login-page">
      <section className="login-panel">
        <div className="login-brand">
          <img src="/agricycle-logo.svg" alt="AgriCycle" />
        </div>

        <div className="login-copy">
          <p className="eyebrow">Inventario agricola brasileiro</p>
          <h1>Acesse os dashboards</h1>
          <p>Entre com sua conta para visualizar lancamentos, compilacao BR, resultados de calculo e projecao LCI.</p>
        </div>

        <form className="login-form" onSubmit={submitLogin}>
          <label>
            <span>E-mail</span>
            <input
              autoComplete="email"
              inputMode="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="usuario@empresa.com"
              required
            />
          </label>

          <label>
            <span>Senha</span>
            <input
              autoComplete="current-password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              placeholder="Sua senha"
              required
            />
          </label>

          {error && (
            <div className="login-error">
              <TriangleAlert size={17} />
              <span>{error}</span>
            </div>
          )}

          {demoReady && (
            <div className="login-ready">
              <ShieldCheck size={17} />
              <span>Cenario demo V2 pronto para login.</span>
            </div>
          )}

          <button className="login-button" type="submit" disabled={isSubmitting}>
            {isSubmitting ? <Loader2 className="spin" size={18} /> : <ShieldCheck size={18} />}
            <span>Entrar</span>
          </button>

          <button className="secondary-login-button" type="button" onClick={prepareDemo} disabled={isPreparingDemo}>
            {isPreparingDemo ? <Loader2 className="spin" size={18} /> : <RefreshCw size={18} />}
            <span>Preparar demo V2</span>
          </button>
        </form>
      </section>
    </main>
  );
}

function Overview({
  snapshot,
  filters,
  onFiltersChange,
}: {
  snapshot: AppSnapshot;
  filters: Record<string, string>;
  onFiltersChange: (nextFilters: Record<string, string>) => void;
}) {
  const plot = snapshot.plots.find((item) => item.id === snapshot.record.plotId);
  const farm = snapshot.farms.find((item) => item.id === plot?.farmId);
  const crop = snapshot.cropPeriods.find((item) => item.id === snapshot.record.cropPeriodId);
  const categoryCount = new Set(snapshot.record.items.map((item) => item.category)).size;
  const pendingModules = snapshot.run.modules.filter((module) => module.status === "PENDING");
  const dashboard = snapshot.dashboard;
  const topBiosphere = dashboard.summary.biosphereTotals[0];

  return (
    <section className="content-stack">
      <DashboardFilters snapshot={snapshot} filters={filters} onChange={onFiltersChange} />

      <div className="kpi-grid">
        <MetricCard icon={Sprout} label="Fazendas com resultado" value={dashboard.summary.farmsWithResults} helper={`${dashboard.summary.plotsWithResults} talhoes`} />
        <MetricCard icon={Layers3} label="Runs no dashboard" value={dashboard.summary.runsWithResults} helper="nao obsoletas" />
        <MetricCard icon={Leaf} label="Principal emissao" value={topBiosphere ? formatNumber(topBiosphere.totalQuantity) : "0"} helper={topBiosphere ? `${topBiosphere.flowName} (${topBiosphere.unit})` : "sem fluxo"} />
        <MetricCard icon={CheckCircle2} label="Modulos concluidos" value={`${snapshot.run.completedModules}/${snapshot.run.totalModules}`} helper={snapshot.run.status} />
      </div>

      <section className="section-band two-columns">
        <div>
          <div className="section-title">
            <Database size={18} />
            <h2>Cenario atual</h2>
          </div>
          <div className="detail-grid">
            <Detail label="Usuario" value={snapshot.user.email} />
            <Detail label="Fazenda" value={farm?.name ?? "-"} />
            <Detail label="Talhao" value={plot?.name ?? "-"} />
            <Detail label="Cultura" value={crop?.cropName ?? "-"} />
            <Detail label="Data" value={formatDate(snapshot.record.applicationDate)} />
            <Detail label="Registro" value={shortId(snapshot.record.id)} />
          </div>
        </div>

        <div>
          <div className="section-title">
            <Activity size={18} />
            <h2>Execucao</h2>
          </div>
          <div className="timeline">
            <PipelineStep label="Captura operacional" status="ok" value={`${snapshot.record.items.length} itens`} />
            <PipelineStep label="Compilacao BR" status="ok" value={`${snapshot.compiledInput.items?.length ?? 0} itens`} />
            <PipelineStep label="BR-Calc" status={pendingModules.length ? "warn" : "ok"} value={snapshot.run.status} />
            <PipelineStep label="LCI" status="ok" value={`${snapshot.lci.summary.projectedTechnosphereFlows + snapshot.lci.summary.projectedBiosphereFlows} fluxos`} />
          </div>
        </div>
      </section>

      <section className="section-band two-columns wide-first">
        <MonthlyDashboard dashboard={dashboard} />
        <RankingPanel dashboard={dashboard} />
      </section>

      <section className="section-band">
        <div className="section-title">
          <BarChart3 size={18} />
          <h2>Comparativo Anual</h2>
        </div>
        <div className="table-wrap compact">
          <table>
            <thead>
              <tr>
                <th>Ano</th>
                <th>Modulo</th>
                <th>Fluxo</th>
                <th>Total</th>
              </tr>
            </thead>
            <tbody>
              {dashboard.annual.map((item) => (
                <tr key={`${item.year}-${item.moduleCode}-${item.flowName}`}>
                  <td>{item.year}</td>
                  <td>{item.moduleCode}</td>
                  <td>{item.flowName}</td>
                  <td>{formatQuantity(item.totalQuantity, item.unit)}</td>
                </tr>
              ))}
              {!dashboard.annual.length && (
                <tr>
                  <td colSpan={4}>Sem resultados calculados para os filtros atuais.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="section-band">
        <div className="section-title">
          <BarChart3 size={18} />
          <h2>Cobertura por Categoria</h2>
        </div>
        <div className="category-grid">
          {snapshot.categories.map((category) => {
            const count = snapshot.record.items.filter((item) => item.category === category.code).length;
            return (
              <div className={count ? "category-tile filled" : "category-tile"} key={category.code}>
                <span>{category.displayName}</span>
                <strong>{count}</strong>
              </div>
            );
          })}
        </div>
      </section>
    </section>
  );
}

function DashboardFilters({
  snapshot,
  filters,
  onChange,
}: {
  snapshot: AppSnapshot;
  filters: Record<string, string>;
  onChange: (nextFilters: Record<string, string>) => void;
}) {
  function updateFilter(key: string, value: string) {
    const next = { ...filters, [key]: value };
    if (!value) {
      delete next[key];
    }
    if (key === "farmId") {
      delete next.plotId;
    }
    void onChange(next);
  }

  const filteredPlots = filters.farmId
    ? snapshot.plots.filter((plot) => plot.farmId === filters.farmId)
    : snapshot.plots;

  return (
    <section className="section-band filter-band">
      <label>
        <span>Fazenda</span>
        <select value={filters.farmId ?? ""} onChange={(event) => updateFilter("farmId", event.target.value)}>
          <option value="">Todas</option>
          {snapshot.farms.map((farm) => (
            <option key={farm.id} value={farm.id}>
              {farm.name}
            </option>
          ))}
        </select>
      </label>
      <label>
        <span>Talhao</span>
        <select value={filters.plotId ?? ""} onChange={(event) => updateFilter("plotId", event.target.value)}>
          <option value="">Todos</option>
          {filteredPlots.map((plot) => (
            <option key={plot.id} value={plot.id}>
              {plot.name}
            </option>
          ))}
        </select>
      </label>
      <label>
        <span>Ano</span>
        <input value={filters.year ?? ""} onChange={(event) => updateFilter("year", event.target.value)} inputMode="numeric" />
      </label>
    </section>
  );
}

function MonthlyDashboard({ dashboard }: { dashboard: DashboardData }) {
  const max = Math.max(...dashboard.monthly.map((item) => item.totalQuantity), 0);

  return (
    <div>
      <div className="section-title">
        <BarChart3 size={18} />
        <h2>Comparativo Mensal</h2>
      </div>
      <div className="bar-list">
        {dashboard.monthly.map((item) => (
          <div className="bar-row" key={`${item.year}-${item.month}-${item.moduleCode}-${item.flowName}`}>
            <span>{formatMonth(item.year, item.month)} - {item.moduleCode}</span>
            <div className="bar-track">
              <div style={{ width: `${max ? Math.max(6, (item.totalQuantity / max) * 100) : 0}%` }} />
            </div>
            <strong>{formatQuantity(item.totalQuantity, item.unit)}</strong>
          </div>
        ))}
        {!dashboard.monthly.length && <p className="muted">Sem resultados mensais para os filtros atuais.</p>}
      </div>
    </div>
  );
}

function RankingPanel({ dashboard }: { dashboard: DashboardData }) {
  return (
    <div>
      <div className="section-title">
        <Leaf size={18} />
        <h2>Ranking</h2>
      </div>
      <div className="flow-stack">
        <article className="flow-group">
          <header>
            <strong>Talhoes</strong>
            <span>{dashboard.plotsRanking.length}</span>
          </header>
          {dashboard.plotsRanking.slice(0, 5).map((plot) => (
            <div className="flow-row" key={plot.plotId}>
              <span>{plot.plotName}</span>
              <strong>{formatNumber(plot.totalQuantity)}</strong>
            </div>
          ))}
        </article>
        <article className="flow-group">
          <header>
            <strong>Fazendas</strong>
            <span>{dashboard.farmsComparison.length}</span>
          </header>
          {dashboard.farmsComparison.slice(0, 5).map((farm) => (
            <div className="flow-row" key={farm.farmId}>
              <span>{farm.farmName}</span>
              <strong>{formatNumber(farm.totalQuantity)}</strong>
            </div>
          ))}
        </article>
      </div>
    </div>
  );
}

function DataManagementView({
  snapshot,
  session,
  onSaved,
}: {
  snapshot: AppSnapshot;
  session: AuthSession;
  onSaved: () => void;
}) {
  const [farmDrafts, setFarmDrafts] = useState(() => Object.fromEntries(snapshot.farms.map((farm) => [farm.id, farm])));
  const [plotDrafts, setPlotDrafts] = useState(() => Object.fromEntries(snapshot.plots.map((plot) => [plot.id, plot])));
  const [savingId, setSavingId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  async function saveFarm(farm: Farm) {
    setSavingId(farm.id);
    setMessage(null);
    try {
      await updateFarm(session.token, farm);
      setMessage("Fazenda salva.");
      onSaved();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Falha ao salvar fazenda.");
    } finally {
      setSavingId(null);
    }
  }

  async function savePlot(plot: Plot) {
    setSavingId(plot.id);
    setMessage(null);
    try {
      await updatePlot(session.token, plot);
      setMessage("Talhao salvo.");
      onSaved();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Falha ao salvar talhao.");
    } finally {
      setSavingId(null);
    }
  }

  return (
    <section className="content-stack">
      {message && <div className="inline-message">{message}</div>}
      <section className="section-band">
        <div className="section-title">
          <Database size={18} />
          <h2>Editar Fazendas</h2>
        </div>
        <div className="edit-grid">
          {snapshot.farms.map((farm) => {
            const draft = farmDrafts[farm.id] ?? farm;
            return (
              <article className="edit-card" key={farm.id}>
                <label>
                  <span>Nome</span>
                  <input value={draft.name} onChange={(event) => setFarmDrafts({ ...farmDrafts, [farm.id]: { ...draft, name: event.target.value } })} />
                </label>
                <label>
                  <span>Local</span>
                  <input value={draft.location ?? ""} onChange={(event) => setFarmDrafts({ ...farmDrafts, [farm.id]: { ...draft, location: event.target.value } })} />
                </label>
                <label>
                  <span>Area total</span>
                  <input value={draft.totalAreaHectares} type="number" onChange={(event) => setFarmDrafts({ ...farmDrafts, [farm.id]: { ...draft, totalAreaHectares: Number(event.target.value) } })} />
                </label>
                <label>
                  <span>Area produtiva</span>
                  <input value={draft.productiveAreaHectares} type="number" onChange={(event) => setFarmDrafts({ ...farmDrafts, [farm.id]: { ...draft, productiveAreaHectares: Number(event.target.value) } })} />
                </label>
                <button className="icon-button" onClick={() => saveFarm(draft)} disabled={savingId === farm.id}>
                  <Save size={18} />
                  <span>Salvar</span>
                </button>
              </article>
            );
          })}
        </div>
      </section>

      <section className="section-band">
        <div className="section-title">
          <TableProperties size={18} />
          <h2>Editar Talhoes</h2>
        </div>
        <div className="edit-grid">
          {snapshot.plots.map((plot) => {
            const draft = plotDrafts[plot.id] ?? plot;
            return (
              <article className="edit-card" key={plot.id}>
                <label>
                  <span>Nome</span>
                  <input value={draft.name} onChange={(event) => setPlotDrafts({ ...plotDrafts, [plot.id]: { ...draft, name: event.target.value } })} />
                </label>
                <label>
                  <span>Area</span>
                  <input value={draft.areaHectares} type="number" onChange={(event) => setPlotDrafts({ ...plotDrafts, [plot.id]: { ...draft, areaHectares: Number(event.target.value) } })} />
                </label>
                <label>
                  <span>Status</span>
                  <select value={draft.status} onChange={(event) => setPlotDrafts({ ...plotDrafts, [plot.id]: { ...draft, status: event.target.value } })}>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                  </select>
                </label>
                <button className="icon-button" onClick={() => savePlot(draft)} disabled={savingId === plot.id}>
                  <Save size={18} />
                  <span>Salvar</span>
                </button>
              </article>
            );
          })}
        </div>
      </section>
    </section>
  );
}

function OperationalView({ snapshot }: { snapshot: AppSnapshot }) {
  const categoryMap = useMemo(
    () => Object.fromEntries(snapshot.categories.map((category) => [category.code, category.displayName])),
    [snapshot.categories],
  );
  const compiledItems = snapshot.compiledInput.items ?? [];

  return (
    <section className="content-stack">
      <section className="section-band">
        <div className="section-title">
          <TableProperties size={18} />
          <h2>Lancamento Operacional</h2>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Categoria</th>
                <th>Item</th>
                <th>Quantidade</th>
                <th>Catalogo</th>
                <th>Pedigree</th>
              </tr>
            </thead>
            <tbody>
              {snapshot.record.items.map((item) => (
                <tr key={item.id}>
                  <td>{categoryMap[item.category] ?? item.category}</td>
                  <td>
                    <strong>{item.itemName ?? item.activeIngredientName ?? "Item sem nome"}</strong>
                    {item.notes && <span>{item.notes}</span>}
                  </td>
                  <td>{formatQuantity(item.quantity, item.unit)}</td>
                  <td>{item.catalogCode ?? "-"}</td>
                  <td>{formatPedigree(item)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="section-band">
        <div className="section-title">
          <Layers3 size={18} />
          <h2>Entrada Compilada BR</h2>
        </div>
        <div className="table-wrap compact">
          <table>
            <thead>
              <tr>
                <th>Chave canonica</th>
                <th>Nome normalizado</th>
                <th>Categoria</th>
                <th>Quantidade/ha</th>
              </tr>
            </thead>
            <tbody>
              {compiledItems.map((item, index) => (
                <tr key={`${item.sourceItemId ?? item.canonicalKey ?? index}`}>
                  <td>{String(item.canonicalKey ?? "-")}</td>
                  <td>{String(item.normalizedName ?? "-")}</td>
                  <td>{String(item.category ?? "-")}</td>
                  <td>{formatQuantity(Number(item.quantityPerHectare ?? 0), String(item.canonicalUnit ?? ""))}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </section>
  );
}

function BrWorkbookInputView({
  snapshot,
  session,
  onSaved,
}: {
  snapshot: AppSnapshot;
  session: AuthSession;
  onSaved: () => Promise<void>;
}) {
  const [sections, setSections] = useState<BrWorkbookSection[]>([]);
  const [activeSection, setActiveSection] = useState("");
  const [fields, setFields] = useState<BrWorkbookField[]>([]);
  const [values, setValues] = useState<Record<string, string>>({});
  const [flows, setFlows] = useState<BrRunFlow[]>([]);
  const [status, setStatus] = useState<string | null>(null);
  const [isBusy, setIsBusy] = useState(false);

  const farmId = snapshot.record ? snapshot.plots.find((plot) => plot.id === snapshot.record.plotId)?.farmId ?? snapshot.farms[0]?.id : snapshot.farms[0]?.id;
  const plotId = snapshot.record?.plotId ?? snapshot.plots[0]?.id;
  const cropPeriodId = snapshot.record?.cropPeriodId ?? snapshot.cropPeriods[0]?.id;

  useEffect(() => {
    let mounted = true;
    async function loadBase() {
      if (!farmId || !plotId || !cropPeriodId) {
        return;
      }
      setIsBusy(true);
      try {
        const [nextSections, savedValues, runFlows] = await Promise.all([
          loadBrWorkbookSections(session.token, "Input Data"),
          loadBrInputValues(session.token, farmId, plotId, cropPeriodId),
          loadBrRunFlows(session.token, snapshot.run.id).catch(() => [] as BrRunFlow[]),
        ]);
        if (!mounted) {
          return;
        }
        setSections(nextSections);
        setActiveSection((current) => current || nextSections[0]?.section || "Farm Overview");
        setValues(Object.fromEntries(savedValues.map((value: BrInputValue) => [value.fieldKey, value.value ?? ""])));
        setFlows(runFlows);
      } catch (error) {
        if (mounted) {
          setStatus(error instanceof Error ? error.message : "Falha ao carregar BR Input Data.");
        }
      } finally {
        if (mounted) {
          setIsBusy(false);
        }
      }
    }
    void loadBase();
    return () => {
      mounted = false;
    };
  }, [session.token, farmId, plotId, cropPeriodId, snapshot.run.id]);

  useEffect(() => {
    let mounted = true;
    async function loadFields() {
      if (!activeSection) {
        return;
      }
      setIsBusy(true);
      try {
        const nextFields = await loadBrWorkbookFields(session.token, "Input Data", activeSection);
        if (mounted) {
          setFields(nextFields.slice(0, 120));
        }
      } catch (error) {
        if (mounted) {
          setStatus(error instanceof Error ? error.message : "Falha ao carregar campos da planilha.");
        }
      } finally {
        if (mounted) {
          setIsBusy(false);
        }
      }
    }
    void loadFields();
    return () => {
      mounted = false;
    };
  }, [session.token, activeSection]);

  async function saveSection() {
    if (!farmId || !plotId || !cropPeriodId) {
      return;
    }
    setIsBusy(true);
    setStatus(null);
    try {
      const payload = fields
        .filter((field) => !field.calculated)
        .map((field) => ({
          fieldKey: field.fieldKey,
          value: values[field.fieldKey] ?? "",
          unit: field.unit,
        }));
      await saveBrInputValues(session.token, farmId, plotId, cropPeriodId, payload);
      setStatus("BR Input Data salvo. Runs anteriores deste talhao ficam obsoletas quando os inputs mudam.");
      await onSaved();
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Falha ao salvar BR Input Data.");
    } finally {
      setIsBusy(false);
    }
  }

  async function runBr() {
    if (!farmId || !plotId || !cropPeriodId) {
      return;
    }
    setIsBusy(true);
    setStatus(null);
    try {
      await createBrRun(session.token, {
        farmId,
        plotId,
        cropPeriodId,
        periodStart: snapshot.record.applicationDate,
        periodEnd: snapshot.record.applicationDate,
        climateCondition: snapshot.run.climateCondition,
        soilPh: snapshot.run.soilPh,
      });
      setStatus("BR - Calc completo executado e fluxos BR - LCI projetados.");
      await onSaved();
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Falha ao executar BR - Calc.");
    } finally {
      setIsBusy(false);
    }
  }

  return (
    <section className="content-stack">
      {status && <div className="inline-message">{status}</div>}
      <section className="section-band filter-band">
        <label>
          <span>Secao Input Data</span>
          <select value={activeSection} onChange={(event) => setActiveSection(event.target.value)}>
            {sections.map((section) => (
              <option value={section.section} key={`${section.sheet}-${section.startRow}`}>
                {section.section}
              </option>
            ))}
          </select>
        </label>
        <button className="icon-button" onClick={saveSection} disabled={isBusy || !fields.length}>
          {isBusy ? <Loader2 className="spin" size={18} /> : <Save size={18} />}
          <span>Salvar secao</span>
        </button>
        <button className="icon-button" onClick={runBr} disabled={isBusy}>
          <FlaskConical size={18} />
          <span>Executar BR</span>
        </button>
      </section>

      <section className="section-band">
        <div className="section-title">
          <Database size={18} />
          <h2>BR Input Data</h2>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Celula</th>
                <th>Campo</th>
                <th>Unidade</th>
                <th>Valor</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {fields.map((field) => (
                <tr key={field.fieldKey}>
                  <td>{field.cell}</td>
                  <td>
                    <strong>{field.label}</strong>
                    <span>{field.section}</span>
                  </td>
                  <td>{field.unit || "-"}</td>
                  <td>
                    <input
                      value={values[field.fieldKey] ?? field.defaultValue ?? ""}
                      disabled={field.calculated}
                      onChange={(event) => setValues({ ...values, [field.fieldKey]: event.target.value })}
                    />
                  </td>
                  <td>{field.calculated ? "calculado" : field.required ? "obrigatorio" : "editavel"}</td>
                </tr>
              ))}
              {!fields.length && (
                <tr>
                  <td colSpan={5}>Nenhum campo carregado para esta secao.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="section-band">
        <div className="section-title">
          <Layers3 size={18} />
          <h2>Fluxos BR - LCI do Run Atual</h2>
        </div>
        <div className="table-wrap compact">
          <table>
            <thead>
              <tr>
                <th>Modulo</th>
                <th>Compartimento</th>
                <th>Fluxo</th>
                <th>Total</th>
                <th>Origem</th>
              </tr>
            </thead>
            <tbody>
              {flows.slice(0, 80).map((flow) => (
                <tr key={flow.id}>
                  <td>{flow.moduleCode ?? flow.categoryCode ?? flow.flowType}</td>
                  <td>{flow.compartment ?? flow.lciCategory ?? "-"}</td>
                  <td>{flow.flowName}</td>
                  <td>{formatQuantity(flow.quantity, flow.unit)}</td>
                  <td>{flow.sourceSheet ? `${flow.sourceSheet} ${flow.sourceCell ?? ""}` : "-"}</td>
                </tr>
              ))}
              {!flows.length && (
                <tr>
                  <td colSpan={5}>Execute um calculo para ver os fluxos normalizados.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </section>
  );
}

function BrLciView({ snapshot }: { snapshot: AppSnapshot }) {
  return (
    <section className="content-stack">
      {snapshot.run.status === "STALE" && (
        <section className="state-panel danger-panel">
          <TriangleAlert size={26} />
          <div>
            <h2>Calculo desatualizado</h2>
            <p>Este resultado foi mantido para auditoria, mas a entrada operacional mudou e precisa ser recalculada.</p>
          </div>
        </section>
      )}
      <section className="section-band">
        <div className="section-title">
          <FlaskConical size={18} />
          <h2>Modulos BR-Calc</h2>
        </div>
        <div className="module-grid">
          {snapshot.run.modules.map((module) => (
            <ModuleCard key={module.id} module={module} />
          ))}
        </div>
      </section>

      <section className="section-band two-columns wide-first">
        <LciTechnosphere lci={snapshot.lci} />
        <LciBiosphere lci={snapshot.lci} />
      </section>
    </section>
  );
}

function CatalogsView({ snapshot }: { snapshot: AppSnapshot }) {
  return (
    <section className="content-stack">
      <section className="section-band">
        <div className="section-title">
          <BookOpen size={18} />
          <h2>Categorias de Entrada</h2>
        </div>
        <div className="category-grid">
          {snapshot.categories.map((category) => (
            <div className="category-tile filled" key={category.code}>
              <span>{category.displayName}</span>
              <small>{category.suggestedUnits.join(", ")}</small>
            </div>
          ))}
        </div>
      </section>

      <section className="catalog-layout">
        {Object.entries(snapshot.catalogs).map(([key, items]) => (
          <CatalogPanel key={key} label={catalogLabels[key] ?? key} items={items} />
        ))}
      </section>
    </section>
  );
}

function LciTechnosphere({ lci }: { lci: LciFlowResult }) {
  return (
    <div>
      <div className="section-title">
        <Layers3 size={18} />
        <h2>Technosphere</h2>
      </div>
      <div className="flow-stack">
        {lci.technosphereCategories.map((category) => (
          <article className="flow-group" key={category.code}>
            <header>
              <strong>{category.displayName}</strong>
              <span>{category.flows.length} fluxos</span>
            </header>
            {category.flows.slice(0, 5).map((flow) => (
              <div className="flow-row" key={`${category.code}-${flow.flowName}`}>
                <span>{flow.flowName}</span>
                <strong>{formatQuantity(flow.quantityPerHectare, flow.unit)}</strong>
              </div>
            ))}
          </article>
        ))}
      </div>
    </div>
  );
}

function LciBiosphere({ lci }: { lci: LciFlowResult }) {
  return (
    <div>
      <div className="section-title">
        <Leaf size={18} />
        <h2>Biosphere</h2>
      </div>
      <div className="flow-stack">
        {lci.biosphereModules.map((module) => (
          <article className="flow-group" key={module.moduleCode}>
            <header>
              <strong>{module.moduleDisplayName}</strong>
              <StatusBadge status={module.projectionStatus} />
            </header>
            {module.flows.length ? (
              module.flows.map((flow) => (
                <div className="flow-row" key={`${module.moduleCode}-${flow.flowName}`}>
                  <span>{flow.flowName}</span>
                  <strong>{formatQuantity(flow.quantityPerHectare, flow.unit)}</strong>
                </div>
              ))
            ) : (
              <p className="muted">{module.note ?? "Sem fluxo projetado."}</p>
            )}
          </article>
        ))}
      </div>
    </div>
  );
}

function CatalogPanel({ label, items }: { label: string; items: CatalogItem[] }) {
  return (
    <article className="catalog-panel">
      <header>
        <strong>{label}</strong>
        <span>{items.length}</span>
      </header>
      <div className="catalog-list">
        {items.slice(0, 7).map((item, index) => (
          <div className="catalog-row" key={`${item.code ?? label}-${index}`}>
            <span>{item.displayName ?? item.code ?? "Item"}</span>
            <small>{item.defaultUnit ?? item.category ?? item.code ?? ""}</small>
          </div>
        ))}
      </div>
    </article>
  );
}

function ModuleCard({ module }: { module: BrCalcModule }) {
  return (
    <article className="module-card">
      <header>
        <StatusBadge status={module.status} />
        <span>{module.moduleCode}</span>
      </header>
      <strong>{module.moduleDisplayName}</strong>
      {module.note && <p>{module.note}</p>}
    </article>
  );
}

function MetricCard({ icon: Icon, label, value, helper }: { icon: typeof Activity; label: string; value: string | number; helper: string }) {
  return (
    <article className="metric-card">
      <div className="metric-icon">
        <Icon size={20} />
      </div>
      <span>{label}</span>
      <strong>{value}</strong>
      <small>{helper}</small>
    </article>
  );
}

function Detail({ label, value }: { label: string; value: string }) {
  return (
    <div className="detail-item">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function PipelineStep({ label, value, status }: { label: string; value: string; status: "ok" | "warn" }) {
  return (
    <div className="pipeline-step">
      <span className={status === "ok" ? "dot ok" : "dot warn"} />
      <div>
        <strong>{label}</strong>
        <span>{value}</span>
      </div>
    </div>
  );
}

function StatusBadge({ status }: { status: string }) {
  const normalized = status.toLowerCase();
  return <span className={`badge ${normalized}`}>{status}</span>;
}

function ErrorPanel({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <section className="state-panel danger-panel">
      <TriangleAlert size={28} />
      <div>
        <h2>Backend indisponivel</h2>
        <p>{message}</p>
      </div>
      <button className="icon-button" onClick={onRetry} title="Tentar novamente">
        <RefreshCw size={18} />
        <span>Tentar novamente</span>
      </button>
    </section>
  );
}

function LoadingPanel() {
  return (
    <section className="state-panel">
      <Loader2 className="spin" size={30} />
      <div>
        <h2>Carregando dashboard</h2>
        <p>Sincronizando sessao, inventario e resultados.</p>
      </div>
    </section>
  );
}

function readStoredSession(): AuthSession | null {
  try {
    const stored = window.localStorage.getItem(SESSION_STORAGE_KEY);
    if (!stored) {
      return null;
    }

    const parsed = JSON.parse(stored) as AuthSession;
    if (!parsed.token || !parsed.user?.email) {
      return null;
    }

    return parsed;
  } catch {
    return null;
  }
}

function storeSession(session: AuthSession) {
  window.localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
}

function clearStoredSession() {
  window.localStorage.removeItem(SESSION_STORAGE_KEY);
}

function shortId(id: string) {
  return id.slice(0, 8);
}

function formatDate(value: string) {
  return new Intl.DateTimeFormat("pt-BR", { dateStyle: "medium" }).format(new Date(`${value}T00:00:00`));
}

function formatMonth(year: number, month?: number) {
  if (!month) {
    return String(year);
  }
  return new Intl.DateTimeFormat("pt-BR", { month: "short", year: "numeric" }).format(new Date(year, month - 1, 1));
}

function formatNumber(value: number) {
  return new Intl.NumberFormat("pt-BR", {
    maximumFractionDigits: value < 1 ? 5 : 2,
  }).format(value);
}

function formatQuantity(value: number, unit: string) {
  return `${formatNumber(value)} ${unit}`.trim();
}

function formatPedigree(item: OperationalRecordItem) {
  const values = [
    item.reliabilityScore,
    item.completenessScore,
    item.temporalDifferenceScore,
    item.geographicalDifferenceScore,
    item.technologicalDifferenceScore,
  ].filter((value): value is number => typeof value === "number");

  if (!values.length) {
    return "-";
  }

  const average = values.reduce((sum, value) => sum + value, 0) / values.length;
  return average.toFixed(1);
}

export default App;
