import { useEffect, useState } from "react";
import agricycleLogo from "../../agricycle-logo.svg";
import { api } from "./api";
import { EmissoesView } from "./emissionsWorkspace";
import { MeuTrabalho } from "./MeuTrabalho";
import type { CadastroEmissao, Cultura, Fazenda, IndicadorPeriodo, Talhao, Usuario } from "./types";
import type { ComposicaoFertilizante } from "./fertilizantesCatalog";

type View = "painel" | "fazendas" | "emissoes" | "dashboards" | "admin";
function App() {
  const [token, setToken] = useState(() => localStorage.getItem("agricycle-p03-token") ?? "");
  const [usuario, setUsuario] = useState<Usuario | null>(null);
  const [erro, setErro] = useState("");

  useEffect(() => {
    const expirar = () => {
      localStorage.removeItem("agricycle-p03-token");
      setToken(""); setUsuario(null);
      setErro("Sua sessão expirou. Entre novamente para continuar.");
    };
    window.addEventListener("agricycle-sessao-expirada", expirar);
    return () => window.removeEventListener("agricycle-sessao-expirada", expirar);
  }, []);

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

  return <MeuTrabalho key={usuario.id} token={token} usuario={usuario} onLogout={handleLogout}
    administracao={<AdminView token={token} />} />;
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
      onErro(error instanceof Error ? error.message : "Não foi possível entrar. Confira seu e-mail e sua senha e tente novamente.");
    } finally {
      setCarregando(false);
    }
  }

  return (
    <main className="login-page">
      <div className="login-landscape" aria-hidden="true">
        <span>solo</span>
        <span>ciclo</span>
        <span>resultado</span>
      </div>
      <section className="login-panel">
        <div className="login-brand">
          <img src={agricycleLogo} alt="AgriCycle" />
          <span>Gestão ambiental agrícola</span>
        </div>
        <div className="login-intro">
          <h1>Entre para acompanhar sua operação.</h1>
          <p>Dados do campo, cálculos ambientais e indicadores reunidos em um só lugar.</p>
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
          {erro && <p role="alert" className="error">{erro}</p>}
          <button className="primary-button" disabled={carregando}>{carregando ? "Entrando..." : "Entrar"}</button>
        </form>
        <p className="login-footnote">O acesso é criado pela administração da sua operação.</p>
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
      setErro(error instanceof Error ? error.message : "Não foi possível confirmar a troca de senha. Confira os campos e tente novamente.");
    }
  }

  return (
    <main className="login-page">
      <div className="login-landscape" aria-hidden="true">
        <span>acesso</span>
        <span>segurança</span>
        <span>continuidade</span>
      </div>
      <section className="login-panel">
        <div className="login-brand">
          <img src={agricycleLogo} alt="AgriCycle" />
          <span>Primeiro acesso</span>
        </div>
        <div className="login-intro">
          <h1>Proteja seu acesso.</h1>
          <p>Defina uma senha pessoal para continuar até Meu trabalho.</p>
        </div>
        <form className="form-grid" onSubmit={submit}>
          <label>
            <span>Senha temporaria</span>
            <input value={senhaAtual} onChange={(event) => setSenhaAtual(event.target.value)} type="password" required />
          </label>
          <label>
            <span>Nova senha</span>
            <input value={novaSenha} onChange={(event) => setNovaSenha(event.target.value)} type="password" minLength={8} required />
          </label>
          {erro && <p role="alert" className="error">{erro}</p>}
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
  const [fertilizantes, setFertilizantes] = useState<ComposicaoFertilizante[]>([]);
  const [cadastros, setCadastros] = useState<CadastroEmissao[]>([]);
  const [semestral, setSemestral] = useState<IndicadorPeriodo[]>([]);
  const [anual, setAnual] = useState<IndicadorPeriodo[]>([]);
  const [erro, setErro] = useState("");

  const isAdmin = usuario.papel === "ADMINISTRADOR";

  async function carregar() {
    if (isAdmin) return;
    const novasFazendas = await api.listarFazendas(token);
    const novasCulturas = await api.listarCulturas(token);
    const novosFertilizantes = await api.listarFertilizantes(token);
    const novosTalhoes = (await Promise.all(novasFazendas.map((fazenda) => api.listarTalhoes(token, fazenda.id)))).flat();
    const novosCadastros = await api.listarCadastros(token);
    const dashSemestral = await api.dashboardSemestral(token);
    const dashAnual = await api.dashboardAnual(token);
    setFazendas(novasFazendas);
    setCulturas(novasCulturas);
    setFertilizantes(novosFertilizantes);
    setTalhoes(novosTalhoes);
    setCadastros(novosCadastros);
    setSemestral(dashSemestral);
    setAnual(dashAnual);
  }

  useEffect(() => {
    carregar().catch((error) => setErro(error instanceof Error ? error.message : "Não foi possível carregar os dados. Confira sua conexão e tente novamente."));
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
        <div className="sidebar-brand">
          <img src={agricycleLogo} alt="AgriCycle" />
          <p>Inteligência ambiental para decisões no campo.</p>
        </div>
        <nav aria-label="Navegação principal">
          {nav.map((item, index) => (
            <button
              key={item.id}
              className={view === item.id ? "active" : ""}
              onClick={() => setView(item.id)}
              aria-current={view === item.id ? "page" : undefined}
            >
              <span>{String(index + 1).padStart(2, "0")}</span>
              <strong>{item.label}</strong>
            </button>
          ))}
        </nav>
        <div className="sidebar-account">
          <div>
            <span>Conta ativa</span>
            <strong>{usuario.nome}</strong>
            <small>{isAdmin ? "Administrador" : "Operação agrícola"}</small>
          </div>
          <button className="ghost-button" onClick={onLogout}>Encerrar sessão</button>
        </div>
      </aside>
      <section className="content">
        <div className="content-frame">
          {erro && <p role="alert" className="error">{erro}</p>}
          {view === "admin" && <AdminView token={token} />}
          {view === "painel" && <Painel fazendas={fazendas} talhoes={talhoes} cadastros={cadastros} />}
          {view === "fazendas" && <FazendasView token={token} fazendas={fazendas} talhoes={talhoes} culturas={culturas} onChange={carregar} />}
          {view === "emissoes" && <EmissoesView token={token} fazendas={fazendas} talhoes={talhoes} cadastros={cadastros} fertilizantes={fertilizantes} onChange={carregar} />}
          {view === "dashboards" && <DashboardsView semestral={semestral} anual={anual} />}
        </div>
      </section>
    </main>
  );
}

function Painel({ fazendas, talhoes, cadastros }: { fazendas: Fazenda[]; talhoes: Talhao[]; cadastros: CadastroEmissao[] }) {
  const calculados = cadastros.filter((cadastro) => cadastro.estado === "CALCULADO").length;
  const percentualCalculado = cadastros.length === 0 ? 0 : Math.round((calculados / cadastros.length) * 100);
  const hectaresProdutivos = fazendas.reduce((total, fazenda) => total + fazenda.hectaresProdutivos, 0);
  const recentes = cadastros.slice(0, 4);

  return (
    <section className="page-view">
      <Header title="Visão geral" subtitle="Uma leitura direta da sua operação ambiental." />
      <div className="overview-board">
        <div className="overview-copy">
          <p>{fazendas.length > 0 ? `${formatNumber(hectaresProdutivos)} hectares produtivos monitorados` : "Sua operação começa aqui"}</p>
          <h2>{fazendas.length > 0 ? "Do campo ao indicador." : "Seu inventário começa no campo."}</h2>
          <span>{cadastros.length > 0 ? `${calculados} de ${cadastros.length} cadastros ambientais já foram calculados.` : "Os resultados aparecerão aqui conforme os cadastros forem calculados."}</span>
        </div>
        <div className="calculation-progress" style={{ "--progress": `${percentualCalculado * 3.6}deg` } as React.CSSProperties}>
          <strong>{percentualCalculado}%</strong>
          <span>processado</span>
        </div>
      </div>
      <div className="kpi-grid">
        <Kpi index="01" label="Fazendas" value={fazendas.length} note="unidades acompanhadas" />
        <Kpi index="02" label="Talhões" value={talhoes.length} note="áreas produtivas mapeadas" />
        <Kpi index="03" label="Cálculos" value={calculados} note="cadastros concluídos" />
      </div>
      <div className="panel activity-panel">
        <div className="panel-heading">
          <div>
            <h2>Atividade recente</h2>
            <p>Últimos registros ambientais da operação.</p>
          </div>
          <span>{cadastros.length} registros</span>
        </div>
        <div className="table-list">
          {recentes.length === 0 && <div className="empty-inline">Nenhum cadastro ambiental registrado até agora.</div>}
          {recentes.map((cadastro) => (
            <article key={cadastro.id}>
              <strong>{cadastro.fazendaNome} · {cadastro.talhaoNome}</strong>
              <span>{cadastro.dataReferencia} · {cadastro.tipoCalculo.replace(/_/g, " ")}</span>
              <small>{cadastro.estado === "CALCULADO" ? "Resultado disponível" : "Aguardando cálculo"}</small>
            </article>
          ))}
        </div>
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
      setErro(error instanceof Error ? error.message : "Não foi possível confirmar o cadastro da Fazenda. Mantenha esta tela aberta e tente novamente.");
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
      setErro(error instanceof Error ? error.message : "Não foi possível confirmar o cadastro do Talhão. Mantenha esta tela aberta e tente novamente.");
    }
  }

  return (
    <section>
      <Header title="Fazendas" subtitle="Cadastre fazendas e pelo menos um talhao por fazenda." />
      {erro && <p role="alert" className="error">{erro}</p>}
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
    carregar().catch((error) => setErro(error instanceof Error ? error.message : "Não foi possível carregar os usuários. Confira sua conexão e tente novamente."));
  }, [token]);

  async function criar(event: React.FormEvent) {
    event.preventDefault();
    try {
      await api.criarUsuario(token, form);
      setForm({ nome: "", email: "", senhaTemporaria: "", papel: "USUARIO" });
      await carregar();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Não foi possível confirmar o cadastro do usuário. Confira os dados e tente novamente.");
    }
  }

  return (
    <section>
      <Header title="Administracao" subtitle="Crie e acompanhe usuarios do sistema." />
      {erro && <p role="alert" className="error">{erro}</p>}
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
  const maiorTotal = Math.max(...data.map((item) => item.totalKgNh3Talhao), 0);

  return (
    <div className="panel dashboard-panel">
      <h2>{title}</h2>
      <div className="table-list">
        {data.length === 0 && <span className="muted">Sem dados calculados.</span>}
        {data.map((item) => (
          <article className="dashboard-row" key={item.rotulo}>
            <div>
              <strong>{item.rotulo}</strong>
              <span>{formatNumber(item.totalKgNh3Talhao)} kg NH3</span>
            </div>
            <div className="data-track" aria-hidden="true">
              <i style={{ width: `${maiorTotal > 0 ? Math.max((item.totalKgNh3Talhao / maiorTotal) * 100, 3) : 0}%` }} />
            </div>
            <small>{formatNumber(item.totalKgNh3Ha)} kg NH3/ha · {formatNumber(item.porToneladaKgNh3)} kg NH3/t · {item.cadastros} cadastros</small>
          </article>
        ))}
      </div>
    </div>
  );
}

function Header({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <header className="page-header">
      <h1>{title}</h1>
      <p>{subtitle}</p>
    </header>
  );
}

function Kpi({ index, label, value, note }: { index: string; label: string; value: number; note: string }) {
  return (
    <div className="kpi">
      <span className="kpi-index">{index}</span>
      <div>
        <span>{label}</span>
        <strong>{value}</strong>
        <small>{note}</small>
      </div>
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

function formatNumber(value?: number | null) {
  if (value === null || value === undefined) return "-";
  return new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 }).format(value);
}

export default App;
