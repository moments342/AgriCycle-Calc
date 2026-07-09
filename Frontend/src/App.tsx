import { useEffect, useMemo, useState } from "react";
import { api } from "./api";
import { toEntradaAmoniaRequest } from "./amoniaIntake";
import {
  CATEGORIAS_FATOR_EMISSAO_BIOMASSA,
  criarBiomassaQueimadaIntakeInicial,
  TIPOS_RESIDUO_BIOMASSA,
  toEntradaBiomassaQueimadaRequest,
} from "./biomassaQueimadaIntake";
import {
  CULTURAS_FCR_CARBON_UPTAKE,
  criarCarbonUptakeIntakeInicial,
  toEntradaCarbonUptakeRequest,
} from "./carbonUptakeIntake";
import {
  criarCo2FossilIntakeInicial,
  toEntradaCo2FossilRequest,
} from "./co2FossilIntake";
import {
  criarFosforoAguaIntakeInicial,
  toEntradaFosforoAguaRequest,
} from "./fosforoAguaIntake";
import {
  criarLucBrlucIntakeInicial,
  toEntradaLucBrlucRequest,
} from "./lucBrlucIntake";
import {
  criarMetaisPesadosIntakeInicial,
  somaMetaisPesadosValores,
  toEntradaMetaisPesadosRequest,
} from "./metaisPesadosIntake";
import {
  CULTURAS_FCR_N2O_AR,
  criarN2OArIntakeInicial,
  somaCamposNumericosN2OAr,
  TIPOS_RESIDUO_COMBUSTAO_N2O_AR,
  TIPOS_SOLO_ORGANICO_N2O_AR,
  toEntradaN2OArRequest,
} from "./n2oArIntake";
import {
  CULTURAS_FCR_NITRATE_LEACHING,
  criarNitrateLeachingIntakeInicial,
  somaCamposNumericosNitrateLeaching,
  TIPOS_RESIDUO_COMBUSTAO_NITRATE_LEACHING,
  toEntradaNitrateLeachingRequest,
} from "./nitrateLeachingIntake";
import {
  criarNo2IntakeInicial,
  somaCamposNumericosNo2,
  toEntradaNo2Request,
} from "./no2Intake";
import type {
  AmoniaIntake,
  CondicaoClimatica,
  GrupoAnimal,
  GrupoFertilizante,
  TipoManure,
  UnidadeAplicacao,
} from "./amoniaIntake";
import type { BiomassaQueimadaIntake, CategoriaFatorEmissaoBiomassa, TipoResiduoBiomassa } from "./biomassaQueimadaIntake";
import type { CarbonUptakeIntake, CulturaFcrCarbonUptake } from "./carbonUptakeIntake";
import type { Co2FossilIntake } from "./co2FossilIntake";
import type { FosforoAguaIntake } from "./fosforoAguaIntake";
import type { LucBrlucIntake } from "./lucBrlucIntake";
import type { MetaisPesadosIntake, MetaisPesadosValoresIntake } from "./metaisPesadosIntake";
import type { CulturaFcrN2OAr, N2OArIntake, TipoResiduoCombustaoN2OAr, TipoSoloOrganicoN2OAr } from "./n2oArIntake";
import type { CulturaFcrNitrateLeaching, NitrateLeachingIntake, TipoResiduoCombustaoNitrateLeaching } from "./nitrateLeachingIntake";
import type { No2Intake } from "./no2Intake";
import type { CadastroEmissao, Cultura, Fazenda, IndicadorPeriodo, Talhao, TipoCalculoEmissao, Usuario } from "./types";

type View = "painel" | "fazendas" | "emissoes" | "dashboards" | "admin";
type SelectOption<T extends string> = { value: T; label: string };

const CONDICOES_CLIMATICAS: SelectOption<CondicaoClimatica>[] = [
  { value: "COOL", label: "Frio" },
  { value: "TEMPERATE", label: "Temperado" },
  { value: "WARM", label: "Quente" },
];

const GRUPOS_FERTILIZANTE: SelectOption<GrupoFertilizante>[] = [
  { value: "UREA", label: "Ureia" },
  { value: "AMMONIUM_NITRATE_AN", label: "Nitrato de amonio" },
  { value: "AMMONIUM_PHOSPHATE_AP", label: "Fosfato de amonio" },
  { value: "AMMONIUM_SULPHATE_AS", label: "Sulfato de amonio" },
  { value: "CALCIUM_AMMONIUM_NITRATE_CAN", label: "Nitrato de calcio e amonio" },
  { value: "NPK_FERTILIZER", label: "NPK" },
  { value: "NP_FERTILIZER", label: "NP" },
  { value: "NK_FERTILIZER", label: "NK" },
  { value: "N_SOLUTIONS", label: "Solucoes nitrogenadas" },
  { value: "ANHYDROUS_AMMONIA", label: "Amonia anidra" },
  { value: "OTHER_STRAIGHT_COMPOUNDS", label: "Outros compostos" },
];

const UNIDADES_FERTILIZANTE: SelectOption<UnidadeAplicacao>[] = [
  { value: "KG_HA", label: "kg/ha" },
  { value: "L_HA", label: "L/ha" },
];

const GRUPOS_ANIMAIS: SelectOption<GrupoAnimal>[] = [
  { value: "CATTLE", label: "Bovinos" },
  { value: "PIGS", label: "Suinos" },
  { value: "POULTRY", label: "Aves" },
];

const TIPOS_MANURE: Array<SelectOption<TipoManure> & { grupoAnimal: GrupoAnimal }> = [
  { grupoAnimal: "CATTLE", value: "LIQUID_MANURE", label: "Dejeto liquido" },
  { grupoAnimal: "CATTLE", value: "LOW_EXCREMENT_LIQUID_MANURE", label: "Dejeto liquido baixo excremento" },
  { grupoAnimal: "CATTLE", value: "STAPLE_MANURE", label: "Esterco empilhado" },
  { grupoAnimal: "CATTLE", value: "SOLID_MANURE_FORM_LOOSE_HOUSING", label: "Esterco solido alojamento livre" },
  { grupoAnimal: "PIGS", value: "LIQUID_MANURE", label: "Dejeto liquido" },
  { grupoAnimal: "PIGS", value: "SOLID_MANURE", label: "Esterco solido" },
  { grupoAnimal: "POULTRY", value: "BROILER_MANURE", label: "Cama de frango" },
  { grupoAnimal: "POULTRY", value: "LAYING_HEN_MANURE", label: "Dejeto de poedeiras" },
  { grupoAnimal: "POULTRY", value: "LAYING_HEN_LITTER", label: "Cama de poedeiras" },
  { grupoAnimal: "POULTRY", value: "DRIED_POULTRY_LITTER", label: "Cama de aves seca" },
];

const UNIDADES_MANURE: SelectOption<UnidadeAplicacao>[] = [
  { value: "KG_HA", label: "kg/ha" },
  { value: "TON_HA", label: "t/ha" },
  { value: "L_HA", label: "L/ha" },
  { value: "M3_HA", label: "m3/ha" },
];

const UNIDADES_VINHACA: SelectOption<UnidadeAplicacao>[] = [
  { value: "M3_HA", label: "m3/ha" },
  { value: "L_HA", label: "L/ha" },
  { value: "MM_LAMINA", label: "mm lamina" },
];

const TIPOS_CALCULO_EMISSAO: SelectOption<TipoCalculoEmissao>[] = [
  { value: "AMONIA_BR", label: "Amonia BR" },
  { value: "CARBON_UPTAKE", label: "Carbon Uptake" },
  { value: "CO2_FOSSIL", label: "CO2 fossil" },
  { value: "BIOMASSA_QUEIMADA", label: "Biomassa queimada" },
  { value: "FOSFORO_AGUA", label: "Fosforo agua" },
  { value: "LUC_BRLUC", label: "LUC BRLUC" },
  { value: "METAIS_PESADOS", label: "Metais Pesados" },
  { value: "N2O_AR", label: "N2O Ar" },
  { value: "NITRATE_LEACHING", label: "Nitrate Leaching" },
  { value: "NO2", label: "NO2 Ar" },
];

const METAIS_PESADOS_CAMPOS: Array<{ key: keyof MetaisPesadosValoresIntake; label: string }> = [
  { key: "cd", label: "Cd" },
  { key: "cu", label: "Cu" },
  { key: "pb", label: "Pb" },
  { key: "cr", label: "Cr" },
  { key: "hg", label: "Hg" },
  { key: "as", label: "As" },
];

function criarAmoniaIntakeInicial(): AmoniaIntake {
  return {
    contexto: {
      condicaoClimatica: "WARM",
      phSolo: 7,
    },
    fertilizantesMinerais: [
      {
        fertilizante: "Ureia",
        grupoCalculo: "UREA",
        quantidade: 0,
        unidade: "KG_HA",
        densidadeKgM3: null,
        percentualN: 45,
      },
    ],
    dejetosAnimais: [
      {
        grupoAnimal: "CATTLE",
        tipo: "LIQUID_MANURE",
        quantidade: 0,
        unidade: "M3_HA",
        densidadeKgM3: 1000,
        fatorSazonalPercentual: 100,
      },
    ],
    vinhacas: [
      {
        volume: 0,
        unidade: "M3_HA",
        nitrogenioTotalKgNM3: null,
      },
    ],
  };
}

function App() {
  const [token, setToken] = useState(() => localStorage.getItem("agricycle-p03-token") ?? "");
  const [usuario, setUsuario] = useState<Usuario | null>(null);
  const [erro, setErro] = useState("");

  useEffect(() => {
    if (!token) return;
    api
      .sessao(token)
      .then(setUsuario)
      .catch(() => {
        localStorage.removeItem("agricycle-p03-token");
        setToken("");
      });
  }, [token]);

  async function handleLogin(email: string, senha: string) {
    setErro("");
    const entrada = await api.entrar(email, senha);
    localStorage.setItem("agricycle-p03-token", entrada.token);
    setToken(entrada.token);
    setUsuario(entrada.usuario);
  }

  async function handleLogout() {
    if (token) await api.sair(token).catch(() => undefined);
    localStorage.removeItem("agricycle-p03-token");
    setToken("");
    setUsuario(null);
  }

  if (!token || !usuario) {
    return <LoginView erro={erro} onErro={setErro} onLogin={handleLogin} />;
  }

  if (usuario.senhaTemporaria) {
    return <TrocarSenhaView token={token} onUsuario={setUsuario} onLogout={handleLogout} />;
  }

  return <Shell token={token} usuario={usuario} onLogout={handleLogout} />;
}

function LoginView({ erro, onErro, onLogin }: { erro: string; onErro: (erro: string) => void; onLogin: (email: string, senha: string) => Promise<void> }) {
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [carregando, setCarregando] = useState(false);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setCarregando(true);
    try {
      await onLogin(email, senha);
    } catch (error) {
      onErro(error instanceof Error ? error.message : "Nao foi possivel entrar.");
    } finally {
      setCarregando(false);
    }
  }

  return (
    <main className="login-page">
      <section className="login-panel">
        <div>
          <p className="eyebrow">AgriCycle P0.3</p>
          <h1>Entrar</h1>
          <p className="muted">Acesso criado pela administracao.</p>
        </div>
        <form className="form-grid" onSubmit={submit}>
          <label>
            <span>E-mail</span>
            <input value={email} onChange={(event) => setEmail(event.target.value)} type="email" required />
          </label>
          <label>
            <span>Senha</span>
            <input value={senha} onChange={(event) => setSenha(event.target.value)} type="password" required />
          </label>
          {erro && <p className="error">{erro}</p>}
          <button className="primary-button" disabled={carregando}>{carregando ? "Entrando..." : "Entrar"}</button>
        </form>
      </section>
    </main>
  );
}

function TrocarSenhaView({ token, onUsuario, onLogout }: { token: string; onUsuario: (usuario: Usuario) => void; onLogout: () => void }) {
  const [senhaAtual, setSenhaAtual] = useState("");
  const [novaSenha, setNovaSenha] = useState("");
  const [erro, setErro] = useState("");

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    try {
      setErro("");
      onUsuario(await api.trocarSenha(token, senhaAtual, novaSenha));
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Nao foi possivel trocar a senha.");
    }
  }

  return (
    <main className="login-page">
      <section className="login-panel">
        <p className="eyebrow">Primeiro acesso</p>
        <h1>Trocar senha</h1>
        <form className="form-grid" onSubmit={submit}>
          <label>
            <span>Senha temporaria</span>
            <input value={senhaAtual} onChange={(event) => setSenhaAtual(event.target.value)} type="password" required />
          </label>
          <label>
            <span>Nova senha</span>
            <input value={novaSenha} onChange={(event) => setNovaSenha(event.target.value)} type="password" minLength={8} required />
          </label>
          {erro && <p className="error">{erro}</p>}
          <button className="primary-button">Salvar senha</button>
          <button className="ghost-button" type="button" onClick={onLogout}>Sair</button>
        </form>
      </section>
    </main>
  );
}

function Shell({ token, usuario, onLogout }: { token: string; usuario: Usuario; onLogout: () => void }) {
  const [view, setView] = useState<View>(usuario.papel === "ADMINISTRADOR" ? "admin" : "painel");
  const [fazendas, setFazendas] = useState<Fazenda[]>([]);
  const [talhoes, setTalhoes] = useState<Talhao[]>([]);
  const [culturas, setCulturas] = useState<Cultura[]>([]);
  const [cadastros, setCadastros] = useState<CadastroEmissao[]>([]);
  const [semestral, setSemestral] = useState<IndicadorPeriodo[]>([]);
  const [anual, setAnual] = useState<IndicadorPeriodo[]>([]);
  const [erro, setErro] = useState("");

  const isAdmin = usuario.papel === "ADMINISTRADOR";

  async function carregar() {
    if (isAdmin) return;
    const novasFazendas = await api.listarFazendas(token);
    const novasCulturas = await api.listarCulturas(token);
    const novosTalhoes = (await Promise.all(novasFazendas.map((fazenda) => api.listarTalhoes(token, fazenda.id)))).flat();
    const novosCadastros = await api.listarCadastros(token);
    const dashSemestral = await api.dashboardSemestral(token);
    const dashAnual = await api.dashboardAnual(token);
    setFazendas(novasFazendas);
    setCulturas(novasCulturas);
    setTalhoes(novosTalhoes);
    setCadastros(novosCadastros);
    setSemestral(dashSemestral);
    setAnual(dashAnual);
  }

  useEffect(() => {
    carregar().catch((error) => setErro(error instanceof Error ? error.message : "Nao foi possivel carregar os dados."));
  }, [token, isAdmin]);

  const nav = isAdmin
    ? [{ id: "admin" as View, label: "Administracao" }]
    : [
        { id: "painel" as View, label: "Painel" },
        { id: "fazendas" as View, label: "Fazendas" },
        { id: "emissoes" as View, label: "Emissoes" },
        { id: "dashboards" as View, label: "Dashboards" },
      ];

  return (
    <main className="app-shell">
      <aside className="sidebar">
        <div>
          <strong>AgriCycle</strong>
          <small>{usuario.nome}</small>
        </div>
        <nav>
          {nav.map((item) => (
            <button key={item.id} className={view === item.id ? "active" : ""} onClick={() => setView(item.id)}>
              {item.label}
            </button>
          ))}
        </nav>
        <button className="ghost-button" onClick={onLogout}>Sair</button>
      </aside>
      <section className="content">
        {erro && <p className="error">{erro}</p>}
        {view === "admin" && <AdminView token={token} />}
        {view === "painel" && <Painel fazendas={fazendas} talhoes={talhoes} cadastros={cadastros} />}
        {view === "fazendas" && <FazendasView token={token} fazendas={fazendas} talhoes={talhoes} culturas={culturas} onChange={carregar} />}
        {view === "emissoes" && <EmissoesView token={token} fazendas={fazendas} talhoes={talhoes} cadastros={cadastros} onChange={carregar} />}
        {view === "dashboards" && <DashboardsView semestral={semestral} anual={anual} />}
      </section>
    </main>
  );
}

function Painel({ fazendas, talhoes, cadastros }: { fazendas: Fazenda[]; talhoes: Talhao[]; cadastros: CadastroEmissao[] }) {
  return (
    <section>
      <Header title="Painel" subtitle="Resumo operacional do P0.3" />
      <div className="kpi-grid">
        <Kpi label="Fazendas" value={fazendas.length} />
        <Kpi label="Talhoes" value={talhoes.length} />
        <Kpi label="Cadastros calculados" value={cadastros.filter((cadastro) => cadastro.estado === "CALCULADO").length} />
      </div>
    </section>
  );
}

function FazendasView({ token, fazendas, talhoes, culturas, onChange }: { token: string; fazendas: Fazenda[]; talhoes: Talhao[]; culturas: Cultura[]; onChange: () => Promise<void> }) {
  const [fazendaId, setFazendaId] = useState("");
  const [fazendaForm, setFazendaForm] = useState({ nome: "", hectaresTotais: 0, hectaresProdutivos: 0, produtividadeTonHa: 0, localizacao: "" });
  const [talhaoForm, setTalhaoForm] = useState({ nome: "", hectares: 0, culturaId: "" });
  const [erro, setErro] = useState("");

  useEffect(() => {
    if (!fazendaId && fazendas[0]) setFazendaId(fazendas[0].id);
    if (!talhaoForm.culturaId && culturas[0]) setTalhaoForm((form) => ({ ...form, culturaId: culturas[0].id }));
  }, [fazendas, culturas]);

  async function criarFazenda(event: React.FormEvent) {
    event.preventDefault();
    try {
      await api.criarFazenda(token, fazendaForm);
      setFazendaForm({ nome: "", hectaresTotais: 0, hectaresProdutivos: 0, produtividadeTonHa: 0, localizacao: "" });
      await onChange();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Nao foi possivel criar a fazenda.");
    }
  }

  async function criarTalhao(event: React.FormEvent) {
    event.preventDefault();
    if (!fazendaId) return;
    try {
      await api.criarTalhao(token, fazendaId, talhaoForm);
      setTalhaoForm((form) => ({ ...form, nome: "", hectares: 0 }));
      await onChange();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Nao foi possivel criar o talhao.");
    }
  }

  return (
    <section>
      <Header title="Fazendas" subtitle="Cadastre fazendas e pelo menos um talhao por fazenda." />
      {erro && <p className="error">{erro}</p>}
      <div className="two-columns">
        <form className="panel form-grid" onSubmit={criarFazenda}>
          <h2>Nova fazenda</h2>
          <Input label="Nome" value={fazendaForm.nome} onChange={(nome) => setFazendaForm({ ...fazendaForm, nome })} />
          <NumberInput label="Hectares totais" value={fazendaForm.hectaresTotais} onChange={(hectaresTotais) => setFazendaForm({ ...fazendaForm, hectaresTotais })} />
          <NumberInput label="Hectares produtivos" value={fazendaForm.hectaresProdutivos} onChange={(hectaresProdutivos) => setFazendaForm({ ...fazendaForm, hectaresProdutivos })} />
          <NumberInput label="Produtividade (t/ha)" value={fazendaForm.produtividadeTonHa} onChange={(produtividadeTonHa) => setFazendaForm({ ...fazendaForm, produtividadeTonHa })} />
          <Input label="Localizacao" value={fazendaForm.localizacao} onChange={(localizacao) => setFazendaForm({ ...fazendaForm, localizacao })} />
          <button className="primary-button">Salvar fazenda</button>
        </form>
        <form className="panel form-grid" onSubmit={criarTalhao}>
          <h2>Novo talhao</h2>
          <label>
            <span>Fazenda</span>
            <select value={fazendaId} onChange={(event) => setFazendaId(event.target.value)} required>
              <option value="">Selecione</option>
              {fazendas.map((fazenda) => <option key={fazenda.id} value={fazenda.id}>{fazenda.nome}</option>)}
            </select>
          </label>
          <Input label="Nome" value={talhaoForm.nome} onChange={(nome) => setTalhaoForm({ ...talhaoForm, nome })} />
          <NumberInput label="Hectares" value={talhaoForm.hectares} onChange={(hectares) => setTalhaoForm({ ...talhaoForm, hectares })} />
          <label>
            <span>Cultura atual</span>
            <select value={talhaoForm.culturaId} onChange={(event) => setTalhaoForm({ ...talhaoForm, culturaId: event.target.value })} required>
              {culturas.map((cultura) => <option key={cultura.id} value={cultura.id}>{cultura.nome}</option>)}
            </select>
          </label>
          <button className="primary-button" disabled={!fazendaId}>Salvar talhao</button>
        </form>
      </div>
      <div className="panel">
        <h2>Cadastros ativos</h2>
        <div className="table-list">
          {fazendas.map((fazenda) => (
            <article key={fazenda.id}>
              <strong>{fazenda.nome}</strong>
              <span>{fazenda.hectaresProdutivos} ha produtivos | {fazenda.produtividadeTonHa} t/ha</span>
              <small>{talhoes.filter((talhao) => talhao.fazendaId === fazenda.id).map((talhao) => talhao.nome).join(", ") || "Sem talhoes"}</small>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}

function EmissoesView({ token, fazendas, talhoes, cadastros, onChange }: { token: string; fazendas: Fazenda[]; talhoes: Talhao[]; cadastros: CadastroEmissao[]; onChange: () => Promise<void> }) {
  const [talhaoId, setTalhaoId] = useState("");
  const [dataReferencia, setDataReferencia] = useState(() => new Date().toISOString().slice(0, 10));
  const [tipoCalculo, setTipoCalculo] = useState<TipoCalculoEmissao>("AMONIA_BR");
  const [cadastro, setCadastro] = useState<CadastroEmissao | null>(cadastros[0] ?? null);
  const [intake, setIntake] = useState<AmoniaIntake>(() => criarAmoniaIntakeInicial());
  const [carbonIntake, setCarbonIntake] = useState<CarbonUptakeIntake>(() => criarCarbonUptakeIntakeInicial());
  const [co2FossilIntake, setCo2FossilIntake] = useState<Co2FossilIntake>(() => criarCo2FossilIntakeInicial());
  const [biomassaQueimadaIntake, setBiomassaQueimadaIntake] = useState<BiomassaQueimadaIntake>(() => criarBiomassaQueimadaIntakeInicial());
  const [fosforoAguaIntake, setFosforoAguaIntake] = useState<FosforoAguaIntake>(() => criarFosforoAguaIntakeInicial());
  const [lucBrlucIntake, setLucBrlucIntake] = useState<LucBrlucIntake>(() => criarLucBrlucIntakeInicial());
  const [metaisPesadosIntake, setMetaisPesadosIntake] = useState<MetaisPesadosIntake>(() => criarMetaisPesadosIntakeInicial());
  const [n2oArIntake, setN2OArIntake] = useState<N2OArIntake>(() => criarN2OArIntakeInicial());
  const [nitrateLeachingIntake, setNitrateLeachingIntake] = useState<NitrateLeachingIntake>(() => criarNitrateLeachingIntakeInicial());
  const [no2Intake, setNo2Intake] = useState<No2Intake>(() => criarNo2IntakeInicial());
  const [erro, setErro] = useState("");

  useEffect(() => {
    if (!talhaoId && talhoes[0]) setTalhaoId(talhoes[0].id);
  }, [talhoes]);

  async function iniciar() {
    if (!talhaoId) return;
    try {
      setErro("");
      const novoCadastro = await api.criarCadastro(token, { talhaoId, dataReferencia });
      setCadastro(novoCadastro);
      setIntake(criarAmoniaIntakeInicial());
      setCarbonIntake(criarCarbonUptakeIntakeInicial());
      setCo2FossilIntake(criarCo2FossilIntakeInicial());
      setBiomassaQueimadaIntake(criarBiomassaQueimadaIntakeInicial());
      setFosforoAguaIntake(criarFosforoAguaIntakeInicial());
      setLucBrlucIntake(criarLucBrlucIntakeInicial());
      setMetaisPesadosIntake(criarMetaisPesadosIntakeInicial());
      setN2OArIntake(criarN2OArIntakeInicial());
      setNitrateLeachingIntake(criarNitrateLeachingIntakeInicial());
      setNo2Intake(criarNo2IntakeInicial());
      await onChange();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Nao foi possivel iniciar o cadastro.");
    }
  }

  async function salvarECalcular(event: React.FormEvent) {
    event.preventDefault();
    if (!cadastro) return;
    try {
      setErro("");
      if (tipoCalculo === "CARBON_UPTAKE") {
        const entradaCarbonUptake = toEntradaCarbonUptakeRequest(carbonIntake);
        if (!entradaCarbonUptake.culturaFcr && !entradaCarbonUptake.fracaoMateriaSecaManual) {
          setErro("Informe uma cultura FCR ou a fracao de materia seca manual.");
          return;
        }
        const atualizado = await api.salvarECalcularCarbonUptake(token, cadastro.id, entradaCarbonUptake);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "CO2_FOSSIL") {
        const entradaCo2Fossil = toEntradaCo2FossilRequest(co2FossilIntake);
        const totalAplicado = Object.values(entradaCo2Fossil).reduce((total, valor) => total + valor, 0);
        if (totalAplicado <= 0) {
          setErro("Informe pelo menos uma aplicacao para calcular CO2 fossil.");
          return;
        }
        const atualizado = await api.salvarECalcularCo2Fossil(token, cadastro.id, entradaCo2Fossil);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "BIOMASSA_QUEIMADA") {
        const entradaBiomassaQueimada = toEntradaBiomassaQueimadaRequest(biomassaQueimadaIntake);
        if (entradaBiomassaQueimada.areaQueimadaHa <= 0 || entradaBiomassaQueimada.massaCombustivelKgHa <= 0) {
          setErro("Informe area queimada e massa seca disponivel para calcular biomassa queimada.");
          return;
        }
        const atualizado = await api.salvarECalcularBiomassaQueimada(token, cadastro.id, entradaBiomassaQueimada);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "FOSFORO_AGUA") {
        const entradaFosforoAgua = toEntradaFosforoAguaRequest(fosforoAguaIntake);
        const temSoloMedido = entradaFosforoAgua.soloErodidoMedidoKgHaAno !== null && entradaFosforoAgua.soloErodidoMedidoKgHaAno > 0;
        const temFatoresErosao = [
          entradaFosforoAgua.kErodibilidade,
          entradaFosforoAgua.lsDeclividade,
          entradaFosforoAgua.c1FatorCultura,
          entradaFosforoAgua.c2FatorPreparoSolo,
          entradaFosforoAgua.rErosividade,
        ].every((valor) => valor !== null && valor > 0);
        if (!temSoloMedido && !temFatoresErosao) {
          setErro("Informe solo erodido medido ou os fatores de erosao para calcular fosforo.");
          return;
        }
        const atualizado = await api.salvarECalcularFosforoAgua(token, cadastro.id, entradaFosforoAgua);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "LUC_BRLUC") {
        const entradaLucBrluc = toEntradaLucBrlucRequest(lucBrlucIntake);
        const taxaLuc = entradaLucBrluc.emissaoLucTco2HaAno ?? 0;
        if (taxaLuc < 0) {
          setErro("Informe uma taxa de LUC maior ou igual a zero.");
          return;
        }
        if (taxaLuc > 0 && (!entradaLucBrluc.fonteLuc || !entradaLucBrluc.periodoBrluc || !entradaLucBrluc.produtoAgricola || !entradaLucBrluc.geografiaBrluc)) {
          setErro("Informe fonte, periodo, produto e geografia usados para obter a taxa LUC.");
          return;
        }
        const atualizado = await api.salvarECalcularLucBrluc(token, cadastro.id, entradaLucBrluc);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "METAIS_PESADOS") {
        const entradaMetaisPesados = toEntradaMetaisPesadosRequest(metaisPesadosIntake);
        const temSoloMedido = entradaMetaisPesados.soloErodidoMedidoKgHaAno !== null && entradaMetaisPesados.soloErodidoMedidoKgHaAno > 0;
        const temFatoresErosao = [
          entradaMetaisPesados.kErodibilidade,
          entradaMetaisPesados.lsDeclividade,
          entradaMetaisPesados.c1FatorCultura,
          entradaMetaisPesados.c2FatorPreparoSolo,
          entradaMetaisPesados.rErosividade,
        ].every((valor) => valor !== null && valor > 0);
        const somaEntradasSolo =
          somaMetaisPesadosValores(entradaMetaisPesados.entradaMineralMgHaAno) +
          somaMetaisPesadosValores(entradaMetaisPesados.entradaManureMgHaAno) +
          somaMetaisPesadosValores(entradaMetaisPesados.teorCropMgKgMateriaSeca);
        if (!temSoloMedido && !temFatoresErosao && somaEntradasSolo <= 0) {
          setErro("Informe solo erodido/fatores de erosao ou valores agregados por metal para calcular Metais Pesados.");
          return;
        }
        const atualizado = await api.salvarECalcularMetaisPesados(token, cadastro.id, entradaMetaisPesados);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "N2O_AR") {
        const entradaN2OAr = toEntradaN2OArRequest(n2oArIntake);
        const temFcrCalculavel = entradaN2OAr.culturaFcr !== null
          && entradaN2OAr.rendimentoFrescoKgHa !== null
          && entradaN2OAr.rendimentoFrescoKgHa > 0;
        if (somaCamposNumericosN2OAr(entradaN2OAr) <= 0 && !temFcrCalculavel) {
          setErro("Informe pelo menos uma entrada de nitrogenio, FCR, NH3 ou nitrato para calcular N2O Ar.");
          return;
        }
        const atualizado = await api.salvarECalcularN2OAr(token, cadastro.id, entradaN2OAr);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "NITRATE_LEACHING") {
        const entradaNitrateLeaching = toEntradaNitrateLeachingRequest(nitrateLeachingIntake);
        const temFcrCalculavel = entradaNitrateLeaching.culturaFcr !== null
          && entradaNitrateLeaching.rendimentoFrescoKgHa !== null
          && entradaNitrateLeaching.rendimentoFrescoKgHa > 0;
        if (somaCamposNumericosNitrateLeaching(entradaNitrateLeaching) <= 0 && !temFcrCalculavel) {
          setErro("Informe agua/solo/nitrogenio ou dados de residuos de cultura para calcular Nitrate Leaching.");
          return;
        }
        const atualizado = await api.salvarECalcularNitrateLeaching(token, cadastro.id, entradaNitrateLeaching);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      if (tipoCalculo === "NO2") {
        const entradaNo2 = toEntradaNo2Request(no2Intake);
        if (somaCamposNumericosNo2(entradaNo2) <= 0) {
          setErro("Informe fontes de nitrogenio ou emissoes de amonia para calcular NO2.");
          return;
        }
        const atualizado = await api.salvarECalcularNo2(token, cadastro.id, entradaNo2);
        setCadastro(atualizado);
        await onChange();
        return;
      }

      const entrada = toEntradaAmoniaRequest(intake);
      if (entrada.fertilizantesMinerais.length === 0 && entrada.manures.length === 0 && entrada.vinhacas.length === 0) {
        setErro("Informe pelo menos uma aplicacao para calcular amonia.");
        return;
      }
      const atualizado = await api.salvarECalcularAmonia(token, cadastro.id, entrada);
      setCadastro(atualizado);
      await onChange();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Nao foi possivel calcular.");
    }
  }

  const talhoesDisponiveis = talhoes.filter((talhao) => fazendas.some((fazenda) => fazenda.id === talhao.fazendaId));
  const fertilizante = intake.fertilizantesMinerais[0];
  const dejeto = intake.dejetosAnimais[0];
  const vinhaca = intake.vinhacas[0];
  const tiposManureDisponiveis = TIPOS_MANURE.filter((option) => option.grupoAnimal === dejeto.grupoAnimal);
  const nomeCalculoSelecionado =
    tipoCalculo === "AMONIA_BR"
      ? "amonia"
      : tipoCalculo === "CARBON_UPTAKE"
        ? "Carbon Uptake"
        : tipoCalculo === "CO2_FOSSIL"
          ? "CO2 fossil"
          : tipoCalculo === "BIOMASSA_QUEIMADA"
            ? "biomassa queimada"
            : tipoCalculo === "FOSFORO_AGUA"
              ? "Fosforo agua"
              : tipoCalculo === "LUC_BRLUC"
                ? "LUC BRLUC"
                : tipoCalculo === "METAIS_PESADOS"
                  ? "Metais Pesados"
                  : tipoCalculo === "N2O_AR"
                    ? "N2O Ar"
                    : tipoCalculo === "NITRATE_LEACHING"
                      ? "Nitrate Leaching"
                      : "NO2 Ar";

  return (
    <section>
      <Header title="Calculos ambientais" subtitle="Inicie um cadastro e calcule o bloco ambiental desejado." />
      {erro && <p className="error">{erro}</p>}
      {talhoesDisponiveis.length === 0 ? (
        <div className="empty">Crie uma fazenda e pelo menos um talhao antes de iniciar emissoes.</div>
      ) : (
        <div className="panel form-grid">
          <h2>Iniciar cadastro</h2>
          <label>
            <span>Talhao</span>
            <select value={talhaoId} onChange={(event) => setTalhaoId(event.target.value)}>
              {talhoesDisponiveis.map((talhao) => <option key={talhao.id} value={talhao.id}>{talhao.nome} | {talhao.culturaNome}</option>)}
            </select>
          </label>
          <label>
            <span>Data de referencia</span>
            <input type="date" value={dataReferencia} onChange={(event) => setDataReferencia(event.target.value)} />
          </label>
          <label>
            <span>Calculo</span>
            <select value={tipoCalculo} onChange={(event) => setTipoCalculo(event.target.value as TipoCalculoEmissao)}>
              {TIPOS_CALCULO_EMISSAO.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
            </select>
          </label>
          <button className="primary-button" type="button" onClick={iniciar}>Iniciar cadastro</button>
        </div>
      )}

      {cadastro && (
        <form className="panel" onSubmit={salvarECalcular}>
          <h2>Entrada de {nomeCalculoSelecionado}</h2>
          {tipoCalculo === "AMONIA_BR" ? (
            <>
          <div className="question-grid">
            <label>
              <span>Condicao climatica</span>
              <select
                value={intake.contexto.condicaoClimatica}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    contexto: { ...state.contexto, condicaoClimatica: event.target.value as CondicaoClimatica },
                  }))
                }
              >
                {CONDICOES_CLIMATICAS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="pH do solo"
              value={intake.contexto.phSolo}
              onChange={(phSolo) => setIntake((state) => ({ ...state, contexto: { ...state.contexto, phSolo } }))}
            />
          </div>

          <h3>Fertilizantes minerais</h3>
          <div className="question-grid">
            <Input
              label="Fertilizante aplicado"
              value={fertilizante.fertilizante}
              onChange={(fertilizanteAplicado) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], fertilizante: fertilizanteAplicado }],
                }))
              }
            />
            <label>
              <span>Grupo de calculo</span>
              <select
                value={fertilizante.grupoCalculo}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], grupoCalculo: event.target.value as GrupoFertilizante }],
                  }))
                }
              >
                {GRUPOS_FERTILIZANTE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="Quantidade"
              value={fertilizante.quantidade}
              required={false}
              onChange={(quantidade) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], quantidade }],
                }))
              }
            />
            <label>
              <span>Unidade</span>
              <select
                value={fertilizante.unidade}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], unidade: event.target.value as UnidadeAplicacao }],
                  }))
                }
              >
                {UNIDADES_FERTILIZANTE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="N (%)"
              value={fertilizante.percentualN ?? 0}
              onChange={(percentualN) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], percentualN }],
                }))
              }
            />
            <OptionalNumberInput
              label="Densidade se L/ha (kg/m3)"
              value={fertilizante.densidadeKgM3}
              onChange={(densidadeKgM3) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], densidadeKgM3 }],
                }))
              }
            />
          </div>

          <h3>Dejetos animais</h3>
          <div className="question-grid">
            <label>
              <span>Grupo animal</span>
              <select
                value={dejeto.grupoAnimal}
                onChange={(event) =>
                  setIntake((state) => {
                    const grupoAnimal = event.target.value as GrupoAnimal;
                    const tipo = TIPOS_MANURE.find((option) => option.grupoAnimal === grupoAnimal)?.value ?? state.dejetosAnimais[0].tipo;
                    return {
                      ...state,
                      dejetosAnimais: [{ ...state.dejetosAnimais[0], grupoAnimal, tipo }],
                    };
                  })
                }
              >
                {GRUPOS_ANIMAIS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <label>
              <span>Tipo</span>
              <select
                value={dejeto.tipo}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    dejetosAnimais: [{ ...state.dejetosAnimais[0], tipo: event.target.value as TipoManure }],
                  }))
                }
              >
                {tiposManureDisponiveis.map((option) => <option key={`${option.grupoAnimal}-${option.value}`} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="Quantidade"
              value={dejeto.quantidade}
              required={false}
              onChange={(quantidade) =>
                setIntake((state) => ({
                  ...state,
                  dejetosAnimais: [{ ...state.dejetosAnimais[0], quantidade }],
                }))
              }
            />
            <label>
              <span>Unidade</span>
              <select
                value={dejeto.unidade}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    dejetosAnimais: [{ ...state.dejetosAnimais[0], unidade: event.target.value as UnidadeAplicacao }],
                  }))
                }
              >
                {UNIDADES_MANURE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <OptionalNumberInput
              label="Densidade (kg/m3)"
              value={dejeto.densidadeKgM3}
              onChange={(densidadeKgM3) =>
                setIntake((state) => ({
                  ...state,
                  dejetosAnimais: [{ ...state.dejetosAnimais[0], densidadeKgM3 }],
                }))
              }
            />
            <NumberInput
              label="Fator sazonal (%)"
              value={dejeto.fatorSazonalPercentual ?? 100}
              onChange={(fatorSazonalPercentual) =>
                setIntake((state) => ({
                  ...state,
                  dejetosAnimais: [{ ...state.dejetosAnimais[0], fatorSazonalPercentual }],
                }))
              }
            />
          </div>

          <h3>Vinhaca</h3>
          <div className="question-grid">
            <NumberInput
              label="Volume"
              value={vinhaca.volume}
              required={false}
              onChange={(volume) =>
                setIntake((state) => ({
                  ...state,
                  vinhacas: [{ ...state.vinhacas[0], volume }],
                }))
              }
            />
            <label>
              <span>Unidade</span>
              <select
                value={vinhaca.unidade}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    vinhacas: [{ ...state.vinhacas[0], unidade: event.target.value as UnidadeAplicacao }],
                  }))
                }
              >
                {UNIDADES_VINHACA.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <OptionalNumberInput
              label="N total opcional (kg N/m3)"
              value={vinhaca.nitrogenioTotalKgNM3}
              onChange={(nitrogenioTotalKgNM3) =>
                setIntake((state) => ({
                  ...state,
                  vinhacas: [{ ...state.vinhacas[0], nitrogenioTotalKgNM3 }],
                }))
              }
            />
          </div>
            </>
          ) : tipoCalculo === "CARBON_UPTAKE" ? (
            <>
              <div className="question-grid">
                <label>
                  <span>Cultura FCR</span>
                  <select
                    value={carbonIntake.culturaFcr ?? ""}
                    onChange={(event) =>
                      setCarbonIntake((state) => ({
                        ...state,
                        culturaFcr: event.target.value === "" ? null : event.target.value as CulturaFcrCarbonUptake,
                      }))
                    }
                  >
                    <option value="">Usar fracao manual</option>
                    {CULTURAS_FCR_CARBON_UPTAKE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <NumberInput
                  label="Rendimento fresco (kg/ha)"
                  value={carbonIntake.rendimentoFrescoKgHa}
                  onChange={(rendimentoFrescoKgHa) => setCarbonIntake((state) => ({ ...state, rendimentoFrescoKgHa }))}
                />
                <OptionalNumberInput
                  label="Fracao materia seca"
                  value={carbonIntake.fracaoMateriaSecaManual}
                  onChange={(fracaoMateriaSecaManual) => setCarbonIntake((state) => ({ ...state, fracaoMateriaSecaManual }))}
                />
                <OptionalNumberInput
                  label="Fracao carbono"
                  value={carbonIntake.fracaoCarbonoMateriaSeca}
                  onChange={(fracaoCarbonoMateriaSeca) => setCarbonIntake((state) => ({ ...state, fracaoCarbonoMateriaSeca }))}
                />
              </div>
            </>
          ) : tipoCalculo === "CO2_FOSSIL" ? (
            <>
              <div className="question-grid">
                <NumberInput
                  label="Calcario nao dolomitico (kg)"
                  value={co2FossilIntake.calcarioNaoDolomiticoKg}
                  required={false}
                  onChange={(calcarioNaoDolomiticoKg) =>
                    setCo2FossilIntake((state) => ({ ...state, calcarioNaoDolomiticoKg }))
                  }
                />
                <NumberInput
                  label="Calcario dolomitico (kg)"
                  value={co2FossilIntake.calcarioDolomiticoKg}
                  required={false}
                  onChange={(calcarioDolomiticoKg) =>
                    setCo2FossilIntake((state) => ({ ...state, calcarioDolomiticoKg }))
                  }
                />
                <NumberInput
                  label="Ureia (kg)"
                  value={co2FossilIntake.ureiaKg}
                  required={false}
                  onChange={(ureiaKg) => setCo2FossilIntake((state) => ({ ...state, ureiaKg }))}
                />
                <NumberInput
                  label="UAN (kg)"
                  value={co2FossilIntake.uanKg}
                  required={false}
                  onChange={(uanKg) => setCo2FossilIntake((state) => ({ ...state, uanKg }))}
                />
                <NumberInput
                  label="UAS (kg)"
                  value={co2FossilIntake.uasKg}
                  required={false}
                  onChange={(uasKg) => setCo2FossilIntake((state) => ({ ...state, uasKg }))}
                />
              </div>
            </>
          ) : tipoCalculo === "BIOMASSA_QUEIMADA" ? (
            <>
              <div className="question-grid">
                <NumberInput
                  label="Area queimada (ha)"
                  value={biomassaQueimadaIntake.areaQueimadaHa}
                  onChange={(areaQueimadaHa) =>
                    setBiomassaQueimadaIntake((state) => ({ ...state, areaQueimadaHa }))
                  }
                />
                <NumberInput
                  label="Massa seca disponivel (kg/ha)"
                  value={biomassaQueimadaIntake.massaCombustivelKgHa}
                  onChange={(massaCombustivelKgHa) =>
                    setBiomassaQueimadaIntake((state) => ({ ...state, massaCombustivelKgHa }))
                  }
                />
                <label>
                  <span>Tipo de residuo</span>
                  <select
                    value={biomassaQueimadaIntake.tipoResiduo}
                    onChange={(event) =>
                      setBiomassaQueimadaIntake((state) => ({
                        ...state,
                        tipoResiduo: event.target.value as TipoResiduoBiomassa,
                      }))
                    }
                  >
                    {TIPOS_RESIDUO_BIOMASSA.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <label>
                  <span>Categoria de fator</span>
                  <select
                    value={biomassaQueimadaIntake.categoriaFatorEmissao}
                    onChange={(event) =>
                      setBiomassaQueimadaIntake((state) => ({
                        ...state,
                        categoriaFatorEmissao: event.target.value as CategoriaFatorEmissaoBiomassa,
                      }))
                    }
                  >
                    {CATEGORIAS_FATOR_EMISSAO_BIOMASSA.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
              </div>
            </>
          ) : tipoCalculo === "FOSFORO_AGUA" ? (
            <>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Solo erodido medido (kg/ha*ano)"
                  value={fosforoAguaIntake.soloErodidoMedidoKgHaAno}
                  onChange={(soloErodidoMedidoKgHaAno) =>
                    setFosforoAguaIntake((state) => ({ ...state, soloErodidoMedidoKgHaAno }))
                  }
                />
                <OptionalNumberInput
                  label="Teor P topsoil (kg P/kg solo)"
                  value={fosforoAguaIntake.teorFosforoTopsoilKgPKgSolo}
                  onChange={(teorFosforoTopsoilKgPKgSolo) =>
                    setFosforoAguaIntake((state) => ({ ...state, teorFosforoTopsoilKgPKgSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Fator enriquecimento P"
                  value={fosforoAguaIntake.fatorEnriquecimentoFosforo}
                  onChange={(fatorEnriquecimentoFosforo) =>
                    setFosforoAguaIntake((state) => ({ ...state, fatorEnriquecimentoFosforo }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao chega ao rio"
                  value={fosforoAguaIntake.fracaoSoloErodidoChegaRio}
                  onChange={(fracaoSoloErodidoChegaRio) =>
                    setFosforoAguaIntake((state) => ({ ...state, fracaoSoloErodidoChegaRio }))
                  }
                />
                <OptionalNumberInput
                  label="K erodibilidade"
                  value={fosforoAguaIntake.kErodibilidade}
                  onChange={(kErodibilidade) =>
                    setFosforoAguaIntake((state) => ({ ...state, kErodibilidade }))
                  }
                />
                <OptionalNumberInput
                  label="LS declividade"
                  value={fosforoAguaIntake.lsDeclividade}
                  onChange={(lsDeclividade) =>
                    setFosforoAguaIntake((state) => ({ ...state, lsDeclividade }))
                  }
                />
                <OptionalNumberInput
                  label="C1 cultura"
                  value={fosforoAguaIntake.c1FatorCultura}
                  onChange={(c1FatorCultura) =>
                    setFosforoAguaIntake((state) => ({ ...state, c1FatorCultura }))
                  }
                />
                <OptionalNumberInput
                  label="C2 preparo solo"
                  value={fosforoAguaIntake.c2FatorPreparoSolo}
                  onChange={(c2FatorPreparoSolo) =>
                    setFosforoAguaIntake((state) => ({ ...state, c2FatorPreparoSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Pratica conservacionista"
                  value={fosforoAguaIntake.fatorPraticaConservacionista}
                  onChange={(fatorPraticaConservacionista) =>
                    setFosforoAguaIntake((state) => ({ ...state, fatorPraticaConservacionista }))
                  }
                />
                <OptionalNumberInput
                  label="R erosividade"
                  value={fosforoAguaIntake.rErosividade}
                  onChange={(rErosividade) =>
                    setFosforoAguaIntake((state) => ({ ...state, rErosividade }))
                  }
                />
              </div>
            </>
          ) : tipoCalculo === "LUC_BRLUC" ? (
            <>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Taxa LUC (tCO2/ha*ano)"
                  value={lucBrlucIntake.emissaoLucTco2HaAno}
                  onChange={(emissaoLucTco2HaAno) =>
                    setLucBrlucIntake((state) => ({ ...state, emissaoLucTco2HaAno }))
                  }
                />
                <label>
                  <span>Fonte LUC</span>
                  <input
                    value={lucBrlucIntake.fonteLuc}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, fonteLuc: event.target.value }))}
                  />
                </label>
                <label>
                  <span>Periodo BRLUC</span>
                  <input
                    value={lucBrlucIntake.periodoBrluc}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, periodoBrluc: event.target.value }))}
                  />
                </label>
                <label>
                  <span>Produto agricola</span>
                  <input
                    value={lucBrlucIntake.produtoAgricola}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, produtoAgricola: event.target.value }))}
                  />
                </label>
                <label>
                  <span>Geografia BRLUC</span>
                  <input
                    value={lucBrlucIntake.geografiaBrluc}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, geografiaBrluc: event.target.value }))}
                  />
                </label>
              </div>
            </>
          ) : tipoCalculo === "N2O_AR" ? (
            <>
              <h3>Nitrogenio aplicado e residuos</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N fertilizantes minerais (kg N)"
                  value={n2oArIntake.nitrogenioFertilizantesMineraisKgN}
                  onChange={(nitrogenioFertilizantesMineraisKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioFertilizantesMineraisKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N fontes organicas (kg N)"
                  value={n2oArIntake.nitrogenioFontesOrganicasKgN}
                  onChange={(nitrogenioFontesOrganicasKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioFontesOrganicasKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N residuos cultura direto (kg N)"
                  value={n2oArIntake.nitrogenioResiduosCulturaKgN}
                  onChange={(nitrogenioResiduosCulturaKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioResiduosCulturaKgN }))
                  }
                />
                <label>
                  <span>Cultura FCR</span>
                  <select
                    value={n2oArIntake.culturaFcr ?? ""}
                    onChange={(event) =>
                      setN2OArIntake((state) => ({
                        ...state,
                        culturaFcr: event.target.value === "" ? null : (event.target.value as CulturaFcrN2OAr),
                      }))
                    }
                  >
                    <option value="">Nao calcular FCR</option>
                    {CULTURAS_FCR_N2O_AR.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Rendimento fresco (kg/ha)"
                  value={n2oArIntake.rendimentoFrescoKgHa}
                  onChange={(rendimentoFrescoKgHa) =>
                    setN2OArIntake((state) => ({ ...state, rendimentoFrescoKgHa }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao materia seca manual"
                  value={n2oArIntake.fracaoMateriaSecaManual}
                  onChange={(fracaoMateriaSecaManual) =>
                    setN2OArIntake((state) => ({ ...state, fracaoMateriaSecaManual }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao residuos removida"
                  value={n2oArIntake.fracaoResiduosRemovida}
                  onChange={(fracaoResiduosRemovida) =>
                    setN2OArIntake((state) => ({ ...state, fracaoResiduosRemovida }))
                  }
                />
                <OptionalNumberInput
                  label="Area queimada (ha)"
                  value={n2oArIntake.areaQueimadaHa}
                  onChange={(areaQueimadaHa) =>
                    setN2OArIntake((state) => ({ ...state, areaQueimadaHa }))
                  }
                />
                <OptionalNumberInput
                  label="Hectares produtivos"
                  value={n2oArIntake.hectaresProdutivos}
                  onChange={(hectaresProdutivos) =>
                    setN2OArIntake((state) => ({ ...state, hectaresProdutivos }))
                  }
                />
                <label>
                  <span>Residuo queimado</span>
                  <select
                    value={n2oArIntake.tipoResiduoQueimado ?? ""}
                    onChange={(event) =>
                      setN2OArIntake((state) => ({
                        ...state,
                        tipoResiduoQueimado: event.target.value === "" ? null : (event.target.value as TipoResiduoCombustaoN2OAr),
                      }))
                    }
                  >
                    <option value="">Sem queima no FCR</option>
                    {TIPOS_RESIDUO_COMBUSTAO_N2O_AR.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Fracao area renovada"
                  value={n2oArIntake.fracaoAreaRenovadaAnualmente}
                  onChange={(fracaoAreaRenovadaAnualmente) =>
                    setN2OArIntake((state) => ({ ...state, fracaoAreaRenovadaAnualmente }))
                  }
                />
              </div>

              <h3>Solo organico, FSOM e pastejo</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Perda carbono solo (t C)"
                  value={n2oArIntake.perdaCarbonoSoloTC}
                  onChange={(perdaCarbonoSoloTC) =>
                    setN2OArIntake((state) => ({ ...state, perdaCarbonoSoloTC }))
                  }
                />
                <OptionalNumberInput
                  label="Relacao C/N materia organica"
                  value={n2oArIntake.relacaoCnMateriaOrganicaSolo}
                  onChange={(relacaoCnMateriaOrganicaSolo) =>
                    setN2OArIntake((state) => ({ ...state, relacaoCnMateriaOrganicaSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Area solo organico (ha)"
                  value={n2oArIntake.areaSoloOrganicoHa}
                  onChange={(areaSoloOrganicoHa) =>
                    setN2OArIntake((state) => ({ ...state, areaSoloOrganicoHa }))
                  }
                />
                <label>
                  <span>Tipo solo organico</span>
                  <select
                    value={n2oArIntake.tipoSoloOrganico ?? "SELECT"}
                    onChange={(event) =>
                      setN2OArIntake((state) => ({ ...state, tipoSoloOrganico: event.target.value as TipoSoloOrganicoN2OAr }))
                    }
                  >
                    {TIPOS_SOLO_ORGANICO_N2O_AR.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="N pastejo CPP (kg N)"
                  value={n2oArIntake.nitrogenioUrinaEstercoCppKgN}
                  onChange={(nitrogenioUrinaEstercoCppKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioUrinaEstercoCppKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N pastejo SO (kg N)"
                  value={n2oArIntake.nitrogenioUrinaEstercoSoKgN}
                  onChange={(nitrogenioUrinaEstercoSoKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioUrinaEstercoSoKgN }))
                  }
                />
              </div>

              <h3>Emissao indireta</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="NH3 mineral (kg NH3)"
                  value={n2oArIntake.emissaoNh3MineralKg}
                  onChange={(emissaoNh3MineralKg) =>
                    setN2OArIntake((state) => ({ ...state, emissaoNh3MineralKg }))
                  }
                />
                <OptionalNumberInput
                  label="NH3 organico/vinhaca (kg NH3)"
                  value={n2oArIntake.emissaoNh3OrganicoVinhacaKg}
                  onChange={(emissaoNh3OrganicoVinhacaKg) =>
                    setN2OArIntake((state) => ({ ...state, emissaoNh3OrganicoVinhacaKg }))
                  }
                />
                <OptionalNumberInput
                  label="N organico volatilizacao (kg N)"
                  value={n2oArIntake.nitrogenioOrganicoAplicadoParaVolatilizacaoKgN}
                  onChange={(nitrogenioOrganicoAplicadoParaVolatilizacaoKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioOrganicoAplicadoParaVolatilizacaoKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N pastejo indireto (kg N)"
                  value={n2oArIntake.nitrogenioPastejoIndiretoKgN}
                  onChange={(nitrogenioPastejoIndiretoKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioPastejoIndiretoKgN }))
                  }
                />
                <OptionalNumberInput
                  label="Nitrato lixiviado total (kg NO3)"
                  value={n2oArIntake.nitratoLixiviadoTotalKgNo3}
                  onChange={(nitratoLixiviadoTotalKgNo3) =>
                    setN2OArIntake((state) => ({ ...state, nitratoLixiviadoTotalKgNo3 }))
                  }
                />
              </div>
            </>
          ) : tipoCalculo === "NITRATE_LEACHING" ? (
            <>
              <h3>Lixiviacao direta</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Irrigacao (mm/ano)"
                  value={nitrateLeachingIntake.irrigacaoMmAno}
                  onChange={(irrigacaoMmAno) =>
                    setNitrateLeachingIntake((state) => ({ ...state, irrigacaoMmAno }))
                  }
                />
                <OptionalNumberInput
                  label="Precipitacao (mm/ano)"
                  value={nitrateLeachingIntake.precipitacaoMmAno}
                  onChange={(precipitacaoMmAno) =>
                    setNitrateLeachingIntake((state) => ({ ...state, precipitacaoMmAno }))
                  }
                />
                <OptionalNumberInput
                  label="Argila (%)"
                  value={nitrateLeachingIntake.teorArgilaPercentual}
                  onChange={(teorArgilaPercentual) =>
                    setNitrateLeachingIntake((state) => ({ ...state, teorArgilaPercentual }))
                  }
                />
                <OptionalNumberInput
                  label="Profundidade raiz (m)"
                  value={nitrateLeachingIntake.profundidadeRaizM}
                  onChange={(profundidadeRaizM) =>
                    setNitrateLeachingIntake((state) => ({ ...state, profundidadeRaizM }))
                  }
                />
                <OptionalNumberInput
                  label="C organico solo"
                  value={nitrateLeachingIntake.carbonoOrganicoSolo}
                  onChange={(carbonoOrganicoSolo) =>
                    setNitrateLeachingIntake((state) => ({ ...state, carbonoOrganicoSolo }))
                  }
                />
                <OptionalNumberInput
                  label="N absorvido cultura (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioAbsorvidoCulturaKgNHa}
                  onChange={(nitrogenioAbsorvidoCulturaKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioAbsorvidoCulturaKgNHa }))
                  }
                />
              </div>

              <h3>Suprimento de nitrogenio</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="S manual (kg N/ha)"
                  value={nitrateLeachingIntake.suprimentoNitrogenioManualKgNHa}
                  onChange={(suprimentoNitrogenioManualKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, suprimentoNitrogenioManualKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="N mineral (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioMineralKgNHa}
                  onChange={(nitrogenioMineralKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioMineralKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino liquido (kg N/ha)"
                  value={nitrateLeachingIntake.cattleLiquidManureKgNHa}
                  onChange={(cattleLiquidManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino slurry (kg N/ha)"
                  value={nitrateLeachingIntake.cattleSlurryKgNHa}
                  onChange={(cattleSlurryKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleSlurryKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino empilhado (kg N/ha)"
                  value={nitrateLeachingIntake.cattleStapleManureKgNHa}
                  onChange={(cattleStapleManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleStapleManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino loose housing (kg N/ha)"
                  value={nitrateLeachingIntake.cattleLooseHousingManureKgNHa}
                  onChange={(cattleLooseHousingManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleLooseHousingManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama poedeiras (kg N/ha)"
                  value={nitrateLeachingIntake.layingHenLitterKgNHa}
                  onChange={(layingHenLitterKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, layingHenLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama frango (kg N/ha)"
                  value={nitrateLeachingIntake.broilerLitterKgNHa}
                  onChange={(broilerLitterKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, broilerLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Dejeto poedeiras (kg N/ha)"
                  value={nitrateLeachingIntake.layingHenManureKgNHa}
                  onChange={(layingHenManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, layingHenManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino liquido (kg N/ha)"
                  value={nitrateLeachingIntake.pigLiquidManureKgNHa}
                  onChange={(pigLiquidManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, pigLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino solido (kg N/ha)"
                  value={nitrateLeachingIntake.pigSolidManureKgNHa}
                  onChange={(pigSolidManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, pigSolidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama pullets (kg N/ha)"
                  value={nitrateLeachingIntake.pulletLitterKgNHa}
                  onChange={(pulletLitterKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, pulletLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Filter cake (kg N/ha)"
                  value={nitrateLeachingIntake.filterCakeKgNHa}
                  onChange={(filterCakeKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, filterCakeKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Vinhaca (kg N/ha)"
                  value={nitrateLeachingIntake.vinhacaKgNHa}
                  onChange={(vinhacaKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, vinhacaKgNHa }))
                  }
                />
              </div>

              <h3>Residuos, pastejo e solo</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N pastejo (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioPastejoKgNHa}
                  onChange={(nitrogenioPastejoKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioPastejoKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="N residuos cultura direto (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioResiduosCulturaKgNHa}
                  onChange={(nitrogenioResiduosCulturaKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioResiduosCulturaKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Perda carbono solo (t C)"
                  value={nitrateLeachingIntake.perdaCarbonoSoloTC}
                  onChange={(perdaCarbonoSoloTC) =>
                    setNitrateLeachingIntake((state) => ({ ...state, perdaCarbonoSoloTC }))
                  }
                />
                <OptionalNumberInput
                  label="Relacao C/N materia organica"
                  value={nitrateLeachingIntake.relacaoCnMateriaOrganicaSolo}
                  onChange={(relacaoCnMateriaOrganicaSolo) =>
                    setNitrateLeachingIntake((state) => ({ ...state, relacaoCnMateriaOrganicaSolo }))
                  }
                />
              </div>

              <h3>Residuos de cultura calculados</h3>
              <div className="question-grid">
                <label>
                  <span>Cultura para residuos</span>
                  <select
                    value={nitrateLeachingIntake.culturaFcr ?? ""}
                    onChange={(event) =>
                      setNitrateLeachingIntake((state) => ({
                        ...state,
                        culturaFcr: event.target.value === "" ? null : (event.target.value as CulturaFcrNitrateLeaching),
                      }))
                    }
                  >
                    <option value="">Nao calcular residuos por cultura</option>
                    {CULTURAS_FCR_NITRATE_LEACHING.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Rendimento fresco (kg/ha)"
                  value={nitrateLeachingIntake.rendimentoFrescoKgHa}
                  onChange={(rendimentoFrescoKgHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, rendimentoFrescoKgHa }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao materia seca manual"
                  value={nitrateLeachingIntake.fracaoMateriaSecaManual}
                  onChange={(fracaoMateriaSecaManual) =>
                    setNitrateLeachingIntake((state) => ({ ...state, fracaoMateriaSecaManual }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao residuos removida"
                  value={nitrateLeachingIntake.fracaoResiduosRemovida}
                  onChange={(fracaoResiduosRemovida) =>
                    setNitrateLeachingIntake((state) => ({ ...state, fracaoResiduosRemovida }))
                  }
                />
                <OptionalNumberInput
                  label="Area queimada (ha)"
                  value={nitrateLeachingIntake.areaQueimadaHa}
                  onChange={(areaQueimadaHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, areaQueimadaHa }))
                  }
                />
                <OptionalNumberInput
                  label="Hectares produtivos"
                  value={nitrateLeachingIntake.hectaresProdutivos}
                  onChange={(hectaresProdutivos) =>
                    setNitrateLeachingIntake((state) => ({ ...state, hectaresProdutivos }))
                  }
                />
                <label>
                  <span>Residuo queimado</span>
                  <select
                    value={nitrateLeachingIntake.tipoResiduoQueimado ?? ""}
                    onChange={(event) =>
                      setNitrateLeachingIntake((state) => ({
                        ...state,
                        tipoResiduoQueimado: event.target.value === "" ? null : (event.target.value as TipoResiduoCombustaoNitrateLeaching),
                      }))
                    }
                  >
                    <option value="">Sem queima nos residuos</option>
                    {TIPOS_RESIDUO_COMBUSTAO_NITRATE_LEACHING.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Fracao area renovada"
                  value={nitrateLeachingIntake.fracaoAreaRenovadaAnualmente}
                  onChange={(fracaoAreaRenovadaAnualmente) =>
                    setNitrateLeachingIntake((state) => ({ ...state, fracaoAreaRenovadaAnualmente }))
                  }
                />
              </div>
            </>
          ) : tipoCalculo === "NO2" ? (
            <>
              <h3>N aplicado no campo</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N mineral (kg N/ha)"
                  value={no2Intake.nitrogenioMineralKgNHa}
                  onChange={(nitrogenioMineralKgNHa) =>
                    setNo2Intake((state) => ({ ...state, nitrogenioMineralKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino liquido (kg N/ha)"
                  value={no2Intake.cattleLiquidManureKgNHa}
                  onChange={(cattleLiquidManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino slurry (kg N/ha)"
                  value={no2Intake.cattleSlurryKgNHa}
                  onChange={(cattleSlurryKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleSlurryKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino empilhado (kg N/ha)"
                  value={no2Intake.cattleStapleManureKgNHa}
                  onChange={(cattleStapleManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleStapleManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino loose housing (kg N/ha)"
                  value={no2Intake.cattleLooseHousingManureKgNHa}
                  onChange={(cattleLooseHousingManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleLooseHousingManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama poedeiras (kg N/ha)"
                  value={no2Intake.layingHenLitterKgNHa}
                  onChange={(layingHenLitterKgNHa) =>
                    setNo2Intake((state) => ({ ...state, layingHenLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama frango (kg N/ha)"
                  value={no2Intake.broilerLitterKgNHa}
                  onChange={(broilerLitterKgNHa) =>
                    setNo2Intake((state) => ({ ...state, broilerLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Dejeto poedeiras (kg N/ha)"
                  value={no2Intake.layingHenManureKgNHa}
                  onChange={(layingHenManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, layingHenManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino liquido (kg N/ha)"
                  value={no2Intake.pigLiquidManureKgNHa}
                  onChange={(pigLiquidManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, pigLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino solido (kg N/ha)"
                  value={no2Intake.pigSolidManureKgNHa}
                  onChange={(pigSolidManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, pigSolidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama pullets (kg N/ha)"
                  value={no2Intake.pulletLitterKgNHa}
                  onChange={(pulletLitterKgNHa) =>
                    setNo2Intake((state) => ({ ...state, pulletLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Filter cake (kg N/ha)"
                  value={no2Intake.filterCakeKgNHa}
                  onChange={(filterCakeKgNHa) =>
                    setNo2Intake((state) => ({ ...state, filterCakeKgNHa }))
                  }
                />
              </div>

              <h3>Vinhaca</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N vinhaca direto (kg N/ha)"
                  value={no2Intake.nitrogenioVinhacaKgNHa}
                  onChange={(nitrogenioVinhacaKgNHa) =>
                    setNo2Intake((state) => ({ ...state, nitrogenioVinhacaKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Volume vinhaca (m3/ha)"
                  value={no2Intake.volumeVinhacaM3Ha}
                  onChange={(volumeVinhacaM3Ha) =>
                    setNo2Intake((state) => ({ ...state, volumeVinhacaM3Ha }))
                  }
                />
                <OptionalNumberInput
                  label="N total vinhaca (kg N/m3)"
                  value={no2Intake.nitrogenioTotalVinhacaKgNM3}
                  onChange={(nitrogenioTotalVinhacaKgNM3) =>
                    setNo2Intake((state) => ({ ...state, nitrogenioTotalVinhacaKgNM3 }))
                  }
                />
              </div>

              <h3>Amonia ja emitida</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="NH3 mineral (kg NH3/ha)"
                  value={no2Intake.amoniaMineralKgNh3Ha}
                  onChange={(amoniaMineralKgNh3Ha) =>
                    setNo2Intake((state) => ({ ...state, amoniaMineralKgNh3Ha }))
                  }
                />
                <OptionalNumberInput
                  label="NH3 dejetos (kg NH3/ha)"
                  value={no2Intake.amoniaManureKgNh3Ha}
                  onChange={(amoniaManureKgNh3Ha) =>
                    setNo2Intake((state) => ({ ...state, amoniaManureKgNh3Ha }))
                  }
                />
                <OptionalNumberInput
                  label="NH3 vinhaca (kg NH3/ha)"
                  value={no2Intake.amoniaVinhacaKgNh3Ha}
                  onChange={(amoniaVinhacaKgNh3Ha) =>
                    setNo2Intake((state) => ({ ...state, amoniaVinhacaKgNh3Ha }))
                  }
                />
              </div>
            </>
          ) : (
            <>
              <h3>Erosao para agua superficial</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Solo erodido medido (kg/ha*ano)"
                  value={metaisPesadosIntake.soloErodidoMedidoKgHaAno}
                  onChange={(soloErodidoMedidoKgHaAno) =>
                    setMetaisPesadosIntake((state) => ({ ...state, soloErodidoMedidoKgHaAno }))
                  }
                />
                <OptionalNumberInput
                  label="Fator acumulacao a"
                  value={metaisPesadosIntake.fatorAcumulacao}
                  onChange={(fatorAcumulacao) =>
                    setMetaisPesadosIntake((state) => ({ ...state, fatorAcumulacao }))
                  }
                />
                <OptionalNumberInput
                  label="Fator erosao ate agua"
                  value={metaisPesadosIntake.fatorErosaoAteAgua}
                  onChange={(fatorErosaoAteAgua) =>
                    setMetaisPesadosIntake((state) => ({ ...state, fatorErosaoAteAgua }))
                  }
                />
                <OptionalNumberInput
                  label="K erodibilidade"
                  value={metaisPesadosIntake.kErodibilidade}
                  onChange={(kErodibilidade) =>
                    setMetaisPesadosIntake((state) => ({ ...state, kErodibilidade }))
                  }
                />
                <OptionalNumberInput
                  label="LS declividade"
                  value={metaisPesadosIntake.lsDeclividade}
                  onChange={(lsDeclividade) =>
                    setMetaisPesadosIntake((state) => ({ ...state, lsDeclividade }))
                  }
                />
                <OptionalNumberInput
                  label="C1 cultura"
                  value={metaisPesadosIntake.c1FatorCultura}
                  onChange={(c1FatorCultura) =>
                    setMetaisPesadosIntake((state) => ({ ...state, c1FatorCultura }))
                  }
                />
                <OptionalNumberInput
                  label="C2 preparo solo"
                  value={metaisPesadosIntake.c2FatorPreparoSolo}
                  onChange={(c2FatorPreparoSolo) =>
                    setMetaisPesadosIntake((state) => ({ ...state, c2FatorPreparoSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Pratica conservacionista"
                  value={metaisPesadosIntake.fatorPraticaConservacionista}
                  onChange={(fatorPraticaConservacionista) =>
                    setMetaisPesadosIntake((state) => ({ ...state, fatorPraticaConservacionista }))
                  }
                />
                <OptionalNumberInput
                  label="R erosividade"
                  value={metaisPesadosIntake.rErosividade}
                  onChange={(rErosividade) =>
                    setMetaisPesadosIntake((state) => ({ ...state, rErosividade }))
                  }
                />
              </div>

              <MetaisPesadosValoresInputs
                title="Entrada mineral agregada (mg/ha*ano)"
                values={metaisPesadosIntake.entradaMineralMgHaAno}
                onChange={(entradaMineralMgHaAno) =>
                  setMetaisPesadosIntake((state) => ({ ...state, entradaMineralMgHaAno }))
                }
              />
              <MetaisPesadosValoresInputs
                title="Entrada por dejetos agregada (mg/ha*ano)"
                values={metaisPesadosIntake.entradaManureMgHaAno}
                onChange={(entradaManureMgHaAno) =>
                  setMetaisPesadosIntake((state) => ({ ...state, entradaManureMgHaAno }))
                }
              />
              <h3>Retirada pela colheita</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Rendimento materia seca (kg/ha*ano)"
                  value={metaisPesadosIntake.rendimentoMateriaSecaKgHaAno}
                  onChange={(rendimentoMateriaSecaKgHaAno) =>
                    setMetaisPesadosIntake((state) => ({ ...state, rendimentoMateriaSecaKgHaAno }))
                  }
                />
                <label>
                  <span>Origem teor crop</span>
                  <input
                    value={metaisPesadosIntake.origemTeorCrop}
                    onChange={(event) => setMetaisPesadosIntake((state) => ({ ...state, origemTeorCrop: event.target.value }))}
                  />
                </label>
              </div>
              <MetaisPesadosValoresInputs
                title="Teor no crop (mg/kg MS)"
                values={metaisPesadosIntake.teorCropMgKgMateriaSeca}
                onChange={(teorCropMgKgMateriaSeca) =>
                  setMetaisPesadosIntake((state) => ({ ...state, teorCropMgKgMateriaSeca }))
                }
              />
            </>
          )}
          <div className="actions">
            <button className="primary-button">Salvar e calcular {nomeCalculoSelecionado}</button>
          </div>
        </form>
      )}

      <div className="panel">
        <h2>Resultados</h2>
        <div className="table-list">
          {cadastros.map((item) => (
            <article key={item.id}>
              <strong>{item.fazendaNome} | {item.talhaoNome}</strong>
              <span>{item.dataReferencia} | {item.estado}</span>
              {item.resultado ? (
                item.resultado.tipoCalculo === "BIOMASSA_QUEIMADA" ? (
                  <>
                    <small>
                      Queima: {formatNumber(item.resultado.biomassaQueimada?.massaQueimadaKg)} kg biomassa | CO2 bio: {formatNumber(item.resultado.biomassaQueimadaCo2BiogenicoKg)} kg | CO: {formatNumber(item.resultado.biomassaQueimadaCoKg)} kg
                    </small>
                    <small>
                      CH4: {formatNumber(item.resultado.biomassaQueimadaCh4Kg)} kg | N2O: {formatNumber(item.resultado.biomassaQueimadaN2oKg)} kg | NOx: {formatNumber(item.resultado.biomassaQueimadaNoxKg)} kg
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "FOSFORO_AGUA" ? (
                  <>
                    <small>
                      Fosforo: {formatNumber(item.resultado.fosforoAguaKgPHaAno)} kg P/ha*ano | talhao: {formatNumber(item.resultado.fosforoAguaKgPTalhaoAno)} kg P/ano | t: {formatNumber(item.resultado.fosforoAguaPorToneladaKgP)} kg P/t
                    </small>
                    <small>
                      Solo erodido: {formatNumber(item.resultado.fosforoAgua?.soloErodidoKgHaAno)} kg/ha*ano | origem: {item.resultado.fosforoAgua?.origemSoloErodido ?? "-"}
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "METAIS_PESADOS" ? (
                  <>
                    <small>
                      Agua kg/ha*ano: {formatMetalValues(item.resultado.metaisPesados?.erosaoAguaSuperficialKgHaAno)}
                    </small>
                    <small>
                      Solo kg/ha*ano: {formatMetalValues(item.resultado.metaisPesados?.soloAgricolaKgHaAno)}
                    </small>
                    <small>
                      Solo erodido: {formatNumber(item.resultado.metaisPesados?.soloErodidoKgHaAno)} kg/ha*ano | origem: {item.resultado.metaisPesados?.origemSoloErodido ?? "-"}
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "N2O_AR" ? (
                  <>
                    <small>
                      N2O total: {formatNumber(item.resultado.n2oAr?.n2oTotalKg)} kg | ha: {formatNumber(item.resultado.n2oAr?.n2oTotalKgHa)} kg/ha | t: {formatNumber(item.resultado.n2oAr?.n2oPorToneladaKg)} kg/t
                    </small>
                    <small>
                      Direto: {formatNumber(item.resultado.n2oAr?.n2oDiretoKg)} kg | indireto: {formatNumber(item.resultado.n2oAr?.n2oIndiretoKg)} kg | FCR: {item.resultado.n2oAr?.origemNitrogenioResiduosCultura ?? "-"}
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "NITRATE_LEACHING" ? (
                  <>
                    <small>
                      Nitrato tecnico: {formatNumber(item.resultado.nitrateLeaching?.nitratoTotalTecnicoKgNo3HaAno)} kg NO3/ha*ano | talhao: {formatNumber(item.resultado.nitrateLeaching?.nitratoTotalTecnicoKgNo3TalhaoAno)} kg NO3/ano | t: {formatNumber(item.resultado.nitrateLeaching?.nitratoTotalTecnicoPorToneladaKgNo3)} kg NO3/t
                    </small>
                    <small>
                      LCI direto: {formatNumber(item.resultado.nitrateLeaching?.nitratoLciKgNo3HaAno)} kg NO3/ha*ano | residuos/solo: {formatNumber(item.resultado.nitrateLeaching?.nitratoResiduosSoloKgNo3HaAno)} kg NO3/ha*ano | origem residuos: {item.resultado.nitrateLeaching?.origemNitrogenioResiduosCultura ?? "-"}
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "NO2" ? (
                  <>
                    <small>
                      NO2: {formatNumber(item.resultado.no2?.emissaoNo2KgHa)} kg/ha | talhao: {formatNumber(item.resultado.no2?.emissaoNo2KgTalhao)} kg | t: {formatNumber(item.resultado.no2?.emissaoNo2PorToneladaKg)} kg/t
                    </small>
                    <small>
                      N aplicado: {formatNumber(item.resultado.no2?.nitrogenioAplicadoTotalKgNHa)} kg N/ha | NH3 subtraido: {formatNumber(item.resultado.no2?.nitrogenioVolatilizadoComoNh3NKgNHa)} kg N/ha | vinhaca: {item.resultado.no2?.origemNitrogenioVinhaca ?? "-"}
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "LUC_BRLUC" ? (
                  <>
                    <small>
                      LUC: {formatNumber(item.resultado.lucBrlucCo2KgHaAno)} kg CO2/ha*ano | talhao: {formatNumber(item.resultado.lucBrlucCo2KgTalhaoAno)} kg CO2/ano | t: {formatNumber(item.resultado.lucBrlucCo2PorToneladaKg)} kg CO2/t
                    </small>
                    <small>
                      Fonte: {item.resultado.lucBrluc?.fonteLuc ?? "-"} | geografia: {item.resultado.lucBrluc?.geografiaBrluc ?? "-"}
                    </small>
                  </>
                ) : item.resultado.tipoCalculo === "CO2_FOSSIL" ? (
                  <>
                    <small>
                      Emissao: {formatNumber(item.resultado.co2FossilKg)} kg CO2 | ha: {formatNumber(item.resultado.co2FossilKgHa)} kg CO2/ha | t: {formatNumber(item.resultado.co2FossilPorToneladaKg)} kg CO2/t
                    </small>
                    {item.resultado.co2Fossil?.componentes && (
                      <small>
                        Componentes: calcario {formatNumber(item.resultado.co2Fossil.componentes.calcarioNaoDolomiticoKgCo2)} | dolomitico {formatNumber(item.resultado.co2Fossil.componentes.calcarioDolomiticoKgCo2)} | ureia {formatNumber(item.resultado.co2Fossil.componentes.ureiaKgCo2)} | UAN {formatNumber(item.resultado.co2Fossil.componentes.uanKgCo2)} | UAS {formatNumber(item.resultado.co2Fossil.componentes.uasKgCo2)} kg CO2
                      </small>
                    )}
                  </>
                ) : item.resultado.tipoCalculo === "CARBON_UPTAKE" ? (
                  <>
                    <small>
                      Captura: {formatNumber(item.resultado.co2CapturadoKgTalhao)} kg CO2 | ha: {formatNumber(item.resultado.co2CapturadoKgHa)} kg CO2/ha | t: {formatNumber(item.resultado.porToneladaKgCo2)} kg CO2/t
                    </small>
                    <small>
                      Materia seca: {formatNumber(item.resultado.carbonUptake?.rendimentoMateriaSecaKgHa)} kg/ha | carbono: {formatNumber(item.resultado.carbonUptake?.carbonoMateriaSecaKgHa)} kg C/ha
                    </small>
                  </>
                ) : (
                  <>
                    <small>
                      Total: {formatNumber(item.resultado.totalKgNh3Talhao)} kg NH3 | ha: {formatNumber(item.resultado.totalKgNh3Ha)} kg NH3/ha | t: {formatNumber(item.resultado.porToneladaKgNh3)} kg NH3/t
                    </small>
                    {item.resultado.componentes && (
                      <small>
                        Componentes: fertilizantes {formatNumber(item.resultado.componentes.fertilizantesMineraisKgNh3Ha)} | vinhaca {formatNumber(item.resultado.componentes.vinhacaKgNh3Ha)} | dejetos {formatNumber(item.resultado.componentes.manureKgNh3Ha)} kg NH3/ha
                      </small>
                    )}
                  </>
                )
              ) : (
                <small>Sem resultado calculado</small>
              )}
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}

function DashboardsView({ semestral, anual }: { semestral: IndicadorPeriodo[]; anual: IndicadorPeriodo[] }) {
  return (
    <section>
      <Header title="Dashboards" subtitle="Comparacao por semestre e por ano." />
      <div className="two-columns">
        <DashboardList title="Semestre a semestre" data={semestral} />
        <DashboardList title="Ano a ano" data={anual} />
      </div>
    </section>
  );
}

function AdminView({ token }: { token: string }) {
  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [form, setForm] = useState({ nome: "", email: "", senhaTemporaria: "", papel: "USUARIO" });
  const [erro, setErro] = useState("");

  async function carregar() {
    setUsuarios(await api.listarUsuarios(token));
  }

  useEffect(() => {
    carregar().catch((error) => setErro(error instanceof Error ? error.message : "Nao foi possivel carregar usuarios."));
  }, [token]);

  async function criar(event: React.FormEvent) {
    event.preventDefault();
    try {
      await api.criarUsuario(token, form);
      setForm({ nome: "", email: "", senhaTemporaria: "", papel: "USUARIO" });
      await carregar();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Nao foi possivel criar usuario.");
    }
  }

  return (
    <section>
      <Header title="Administracao" subtitle="Crie e acompanhe usuarios do sistema." />
      {erro && <p className="error">{erro}</p>}
      <form className="panel form-grid" onSubmit={criar}>
        <h2>Novo usuario</h2>
        <Input label="Nome" value={form.nome} onChange={(nome) => setForm({ ...form, nome })} />
        <Input label="E-mail" value={form.email} onChange={(email) => setForm({ ...form, email })} />
        <Input label="Senha temporaria" value={form.senhaTemporaria} onChange={(senhaTemporaria) => setForm({ ...form, senhaTemporaria })} />
        <label>
          <span>Papel</span>
          <select value={form.papel} onChange={(event) => setForm({ ...form, papel: event.target.value })}>
            <option value="USUARIO">Usuario</option>
            <option value="ADMINISTRADOR">Administrador</option>
          </select>
        </label>
        <button className="primary-button">Criar usuario</button>
      </form>
      <div className="panel table-list">
        {usuarios.map((item) => (
          <article key={item.id}>
            <strong>{item.nome}</strong>
            <span>{item.email}</span>
            <small>{item.papel} | {item.status} | {item.senhaTemporaria ? "senha temporaria" : "senha definida"}</small>
          </article>
        ))}
      </div>
    </section>
  );
}

function DashboardList({ title, data }: { title: string; data: IndicadorPeriodo[] }) {
  return (
    <div className="panel">
      <h2>{title}</h2>
      <div className="table-list">
        {data.length === 0 && <span className="muted">Sem dados calculados.</span>}
        {data.map((item) => (
          <article key={item.rotulo}>
            <strong>{item.rotulo}</strong>
            <span>Total: {formatNumber(item.totalKgNh3Talhao)} kg NH3</span>
            <small>ha: {formatNumber(item.totalKgNh3Ha)} kg NH3/ha | t: {formatNumber(item.porToneladaKgNh3)} kg NH3/t | cadastros: {item.cadastros}</small>
          </article>
        ))}
      </div>
    </div>
  );
}

function Header({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <header className="page-header">
      <p className="eyebrow">P0.3</p>
      <h1>{title}</h1>
      <p>{subtitle}</p>
    </header>
  );
}

function Kpi({ label, value }: { label: string; value: number }) {
  return (
    <div className="kpi">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function Input({ label, value, onChange }: { label: string; value: string; onChange: (value: string) => void }) {
  return (
    <label>
      <span>{label}</span>
      <input value={value} onChange={(event) => onChange(event.target.value)} required />
    </label>
  );
}

function NumberInput({ label, value, onChange, required = true }: { label: string; value: number; onChange: (value: number) => void; required?: boolean }) {
  return (
    <label>
      <span>{label}</span>
      <input type="number" step="0.01" value={value || ""} onChange={(event) => onChange(Number(event.target.value))} required={required} />
    </label>
  );
}

function OptionalNumberInput({ label, value, onChange }: { label: string; value: number | null; onChange: (value: number | null) => void }) {
  return (
    <label>
      <span>{label}</span>
      <input
        type="number"
        step="any"
        value={value ?? ""}
        onChange={(event) => onChange(event.target.value === "" ? null : Number(event.target.value))}
      />
    </label>
  );
}

function MetaisPesadosValoresInputs({
  title,
  values,
  onChange,
}: {
  title: string;
  values: MetaisPesadosValoresIntake;
  onChange: (values: MetaisPesadosValoresIntake) => void;
}) {
  return (
    <>
      <h3>{title}</h3>
      <div className="question-grid">
        {METAIS_PESADOS_CAMPOS.map((metal) => (
          <OptionalNumberInput
            key={metal.key}
            label={metal.label}
            value={values[metal.key]}
            onChange={(value) => onChange({ ...values, [metal.key]: value })}
          />
        ))}
      </div>
    </>
  );
}

function formatNumber(value?: number | null) {
  if (value === null || value === undefined) return "-";
  return new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 }).format(value);
}

function formatTraceNumber(value?: number | null) {
  if (value === null || value === undefined) return "-";
  return new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 6 }).format(value);
}

function formatMetalValues(values?: MetaisPesadosValoresIntake | null) {
  if (!values) return "-";
  return METAIS_PESADOS_CAMPOS.map((metal) => `${metal.label} ${formatTraceNumber(values[metal.key])}`).join(" | ");
}

export default App;
