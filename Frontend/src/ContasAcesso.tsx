import { useEffect, useId, useRef, useState } from "react";
import { api } from "./api";
import { normalizarBusca } from "./formatacaoTrabalho";
import { Dialogo } from "./Organizacao";
import type { PapelUsuario, StatusUsuario, Usuario } from "./types";
import "./contasAcesso.css";

const perfis: Record<PapelUsuario, string> = { USUARIO: "Assistente técnico", ADMINISTRADOR: "Administrador" };
const permissoes: Record<PapelUsuario, string> = {
  USUARIO: "Cadastra Fazendas e preenche Inventários nos Projetos sob sua responsabilidade.",
  ADMINISTRADOR: "Gerencia contas e consulta todos os Projetos em somente leitura.",
};
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível carregar as contas. Tente novamente.";
const ordenar = (contas: Usuario[]) => [...contas].sort((a, b) => a.nome.localeCompare(b.nome, "pt-BR") || a.email.localeCompare(b.email));

export function ContasAcesso({ token, usuarioId }: { token: string; usuarioId: string }) {
  const [contas, setContas] = useState<Usuario[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [tentativa, setTentativa] = useState(0);
  const [busca, setBusca] = useState("");
  const [perfil, setPerfil] = useState<PapelUsuario | "">("");
  const [situacao, setSituacao] = useState<StatusUsuario | "">("");
  const [pendentes, setPendentes] = useState(false);
  const [filtrosAbertos, setFiltrosAbertos] = useState(false);
  const [criando, setCriando] = useState(false);
  const [editando, setEditando] = useState<Usuario | null>(null);
  const [aviso, setAviso] = useState("");
  const campoBusca = useRef<HTMLInputElement>(null);
  useEffect(() => {
    let ativo = true;
    setCarregando(true); setErro("");
    api.listarUsuarios(token).then(lista => { if (ativo) setContas(ordenar(lista)); })
      .catch(error => { if (ativo) setErro(mensagem(error)); })
      .finally(() => { if (ativo) setCarregando(false); });
    return () => { ativo = false; };
  }, [token, tentativa]);
  const termo = normalizarBusca(busca);
  const visiveis = contas.filter(conta => (!perfil || conta.papel === perfil) && (!situacao || conta.status === situacao)
    && (!pendentes || conta.senhaTemporaria)
    && normalizarBusca(`${conta.nome} ${conta.email}`).includes(termo));
  const quantidadeFiltros = [perfil, situacao, pendentes].filter(Boolean).length;
  const filtrosAtivos = Boolean(termo || quantidadeFiltros);
  function limpar() { setBusca(""); setPerfil(""); setSituacao(""); setPendentes(false); }
  function criada(conta: Usuario) {
    setContas(atuais => ordenar([...atuais.filter(item => item.id !== conta.id), conta]));
    limpar(); setCriando(false); setAviso(`Conta de ${conta.nome} criada. A senha temporária deve ser trocada no primeiro acesso.`);
  }
  function atualizada(conta: Usuario, redefiniuSenha: boolean) {
    setContas(atuais => ordenar(atuais.map(item => item.id === conta.id ? conta : item)));
    if (termo && !normalizarBusca(`${conta.nome} ${conta.email}`).includes(termo)) setBusca(conta.email);
    setEditando(null);
    setAviso(redefiniuSenha
      ? `Senha temporária redefinida para ${conta.nome}. A troca será obrigatória no próximo acesso.`
      : `Acesso de ${conta.nome} atualizado. ${perfis[conta.papel]} com conta ${conta.status === "ATIVO" ? "ativa" : "inativa"}.`);
  }
  return <section className="mt-access" aria-label="Contas cadastradas">
    <div className="mt-access-heading"><div><h2>Contas cadastradas</h2></div>
      <button className="mt-primary" onClick={() => { setAviso(""); setCriando(true); }}>Nova conta</button></div>
    {aviso && <p role="status" className="mt-access-success">{aviso}</p>}
    <div className="mt-access-toolbar">
      <label className="mt-access-search">Buscar contas<input ref={campoBusca} type="search" placeholder="Nome ou e-mail" value={busca} onChange={e => setBusca(e.target.value)} /></label>
      <div className={`mt-access-filters${filtrosAbertos ? " is-open" : ""}`}><button className="mt-access-filter-toggle" aria-expanded={filtrosAbertos} aria-controls="mt-access-filter-fields" onClick={() => setFiltrosAbertos(v => !v)}>Filtros{quantidadeFiltros > 0 && ` (${quantidadeFiltros})`}</button><div id="mt-access-filter-fields">
        <label>Perfil<select aria-label="Perfil" value={perfil} onChange={e => setPerfil(e.target.value as PapelUsuario | "")}><option value="">Todos</option><option value="USUARIO">Assistente técnico</option><option value="ADMINISTRADOR">Administrador</option></select></label>
        <label>Situação<select aria-label="Situação" value={situacao} onChange={e => setSituacao(e.target.value as StatusUsuario | "")}><option value="">Todas</option><option value="ATIVO">Ativa</option><option value="INATIVO">Inativa</option></select></label>
        <label className="mt-access-pending-filter"><input type="checkbox" checked={pendentes} onChange={e => setPendentes(e.target.checked)} />Troca de senha pendente</label>
      </div></div>
    </div>
    {!erro && <div className="mt-access-results"><p role="status">{carregando ? "Carregando contas…" : filtrosAtivos ? `${visiveis.length} de ${contas.length} ${contas.length === 1 ? "conta" : "contas"}` : `${contas.length} ${contas.length === 1 ? "conta cadastrada" : "contas cadastradas"}`}</p>
      {filtrosAtivos && <button className="mt-text" onClick={limpar}>Limpar busca e filtros</button>}</div>}
    {erro ? <div role="alert" className="mt-access-error"><p>{erro}</p><button onClick={() => setTentativa(v => v + 1)}>Tentar novamente</button></div>
      : <div className="mt-access-table-wrap" aria-busy={carregando}><table className="mt-access-table"><caption>Contas de acesso ao AgriCycle</caption><thead><tr><th scope="col">Conta</th><th scope="col">Perfil</th><th scope="col">Situação</th><th scope="col">Senha</th><th scope="col">Ações</th></tr></thead>
        <tbody>{visiveis.map(conta => <tr key={conta.id} data-conta-id={conta.id}><th scope="row"><strong>{conta.nome}</strong><span>{conta.email}</span></th><td data-label="Perfil">{perfis[conta.papel]}</td>
          <td data-label="Situação"><span className={`mt-access-status${conta.status === "INATIVO" ? " mt-access-inactive" : ""}`}>{conta.status === "ATIVO" ? "Ativa" : "Inativa"}</span></td>
          <td data-label="Senha">{conta.senhaTemporaria ? <span className="mt-access-pending">Troca de senha pendente</span> : "Senha definida"}</td>
          <td className="mt-access-row-actions"><button aria-label={conta.id === usuarioId ? undefined : `Editar acesso de ${conta.nome}, ${conta.email}`} onClick={() => { setAviso(""); setEditando(conta); }}>
            {conta.id === usuarioId ? "Ver meu acesso" : "Editar"}
          </button></td></tr>)}</tbody></table>
        {!carregando && !visiveis.length && <div className="mt-access-empty"><h3>{contas.length ? "Nenhuma conta encontrada" : "Nenhuma conta cadastrada"}</h3><p>{contas.length ? "Confira o nome, o e-mail ou os filtros selecionados." : "Crie a primeira conta para liberar o acesso ao sistema."}</p></div>}
      </div>}
    <p className="mt-access-scope">O Administrador gerencia contas e supervisiona os dados. Cada Assistente técnico mantém a responsabilidade por seus Projetos.</p>
    {criando && <NovaConta token={token} onFechar={() => setCriando(false)} onCriada={criada} />}
    {editando && <EditarAcesso token={token} conta={editando} propria={editando.id === usuarioId} onFechar={() => setEditando(null)} onSalva={atualizada}
      retornarFoco={() => document.querySelector<HTMLButtonElement>(`[data-conta-id="${editando.id}"] button`) || campoBusca.current} />}
  </section>;
}

function SenhaTemporaria({ senha, onChange, redefinicao = false }: {
  senha: string; onChange: (valor: string) => void; redefinicao?: boolean;
}) {
  const id = useId();
  const [mostrar, setMostrar] = useState(false);
  const campo = useRef<HTMLInputElement>(null);
  useEffect(() => { if (redefinicao) campo.current?.focus(); }, [redefinicao]);
  return <div className="mt-access-password">
    <label htmlFor={id}>Senha temporária</label>
    <div>
      <input id={id} ref={campo} type={mostrar ? "text" : "password"} required minLength={8} autoComplete="new-password"
        aria-describedby={`${id}-ajuda`} value={senha} onChange={e => onChange(e.target.value)} />
      <button type="button" aria-pressed={mostrar} onClick={() => setMostrar(v => !v)}>{mostrar ? "Ocultar" : "Mostrar"} senha</button>
    </div>
    <p id={`${id}-ajuda`}>Pelo menos 8 caracteres. A troca será obrigatória no {redefinicao ? "próximo" : "primeiro"} acesso.</p>
  </div>;
}

function Identificacao({ nome, email, onNome, onEmail }: {
  nome: string; email: string; onNome: (valor: string) => void; onEmail: (valor: string) => void;
}) {
  const inicial = useRef<HTMLInputElement>(null);
  // O diálogo abre no efeito do componente pai, após a montagem do campo.
  useEffect(() => { queueMicrotask(() => inicial.current?.focus()); }, []);
  return <>
    <label>Nome completo<input ref={inicial} required maxLength={160} autoComplete="off" value={nome} onChange={e => onNome(e.target.value)} /></label>
    <label>E-mail<input type="email" required maxLength={180} autoComplete="off" value={email} onChange={e => onEmail(e.target.value)} /></label>
  </>;
}

function PerfilAcesso({ perfil, onChange, anterior }: {
  perfil: PapelUsuario; onChange: (valor: PapelUsuario) => void; anterior?: PapelUsuario;
}) {
  const ajuda = useId();
  return <>
    <label>Perfil de acesso<select aria-label="Perfil de acesso" aria-describedby={ajuda} value={perfil} onChange={e => onChange(e.target.value as PapelUsuario)}>
      <option value="USUARIO">Assistente técnico</option><option value="ADMINISTRADOR">Administrador</option>
    </select></label>
    <p id={ajuda} className="mt-access-role-help">{permissoes[perfil]}{anterior === "USUARIO" && perfil === "ADMINISTRADOR"
      && " Os Projetos desta pessoa continuam sob sua responsabilidade, mas ela perde a permissão de editá-los."}</p>
  </>;
}

function EditarAcesso({ token, conta, propria, onFechar, onSalva, retornarFoco }: {
  token: string; conta: Usuario; propria: boolean; onFechar: () => void;
  onSalva: (conta: Usuario, redefiniuSenha: boolean) => void; retornarFoco: () => HTMLElement | null;
}) {
  const [nome, setNome] = useState(conta.nome);
  const [email, setEmail] = useState(conta.email);
  const [perfil, setPerfil] = useState<PapelUsuario>(conta.papel);
  const [situacao, setSituacao] = useState<StatusUsuario>(conta.status);
  const [redefinindo, setRedefinindo] = useState(false);
  const [senha, setSenha] = useState("");
  const [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const enviando = useRef(false);
  const mudouNome = nome.trim() !== conta.nome;
  const mudouEmail = email.trim().toLowerCase() !== conta.email;
  const alterado = mudouNome || mudouEmail || perfil !== conta.papel || situacao !== conta.status;
  const identidade = <div className="mt-access-edit-identity"><strong>{conta.nome}</strong><span>{conta.email}</span></div>;

  async function salvar(evento: React.FormEvent) {
    evento.preventDefault();
    if (propria || enviando.current || (redefinindo ? alterado : !alterado)) return;
    enviando.current = true; setOcupado(true); setErro("");
    try {
      const salva = redefinindo
        ? await api.redefinirSenhaTemporaria(token, conta.id, senha)
        : await api.atualizarUsuario(token, conta.id, {
            papel: perfil, status: situacao,
            nome: mudouNome ? nome.trim() : undefined, email: mudouEmail ? email.trim() : undefined,
          });
      onSalva(salva, redefinindo);
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Não foi possível atualizar o acesso. Mantenha esta tela aberta e tente novamente.");
    } finally { enviando.current = false; setOcupado(false); }
  }

  if (propria) return <Dialogo titulo="Meu acesso" ocupado={false} onFechar={onFechar} retornarFoco={retornarFoco}>
    {identidade}
    <p><strong>{perfis[conta.papel]}</strong> · {conta.status === "ATIVO" ? "Conta ativa" : "Conta inativa"}</p>
    <p>{permissoes[conta.papel]}</p>
    <p className="mt-access-edit-notice">Esta é sua própria conta. Para alterar seus dados ou permissões, peça a outro administrador.</p>
    <div className="mt-actions"><button onClick={onFechar}>Voltar às contas</button></div>
  </Dialogo>;

  return <Dialogo titulo={redefinindo ? "Redefinir senha" : "Editar acesso"} ocupado={ocupado} onFechar={onFechar} retornarFoco={retornarFoco}>
    <form className="mt-access-form" onSubmit={salvar}>
      {redefinindo ? <>
        {identidade}
        <p>A senha atual deixará de funcionar e as sessões abertas serão encerradas. Informe a senha temporária à pessoa por um canal privado.</p>
        <fieldset disabled={ocupado}><legend>Nova senha temporária</legend>
          <SenhaTemporaria senha={senha} onChange={setSenha} redefinicao />
        </fieldset>
      </> : <fieldset disabled={ocupado}><legend>Dados e permissões da conta</legend>
        <Identificacao nome={nome} email={email} onNome={setNome} onEmail={setEmail} />
        {mudouEmail && <p className="mt-access-role-help">A pessoa usará o novo e-mail para entrar. A senha continuará a mesma.</p>}
        <PerfilAcesso perfil={perfil} anterior={conta.papel} onChange={setPerfil} />
        <label>Situação da conta<select aria-label="Situação da conta" aria-describedby="mt-access-status-help" value={situacao} onChange={e => setSituacao(e.target.value as StatusUsuario)}>
          <option value="ATIVO">Ativa</option><option value="INATIVO">Inativa</option>
        </select></label>
        <p id="mt-access-status-help" className="mt-access-role-help">{situacao === "INATIVO"
          ? "A conta fica sem acesso ao sistema. Seus Projetos e históricos permanecem preservados, sem transferência de responsabilidade."
          : "A pessoa pode entrar com as permissões do perfil escolhido."}</p>
      </fieldset>}
      {erro && <p role="alert" className="mt-access-error">{erro}</p>}
      {redefinindo ? <div className="mt-actions">
        <button type="button" disabled={ocupado} onClick={() => { setSenha(""); setErro(""); setRedefinindo(false); }}>Voltar</button>
        <button className="mt-primary" disabled={ocupado}>{ocupado ? "Redefinindo senha…" : "Confirmar redefinição"}</button>
      </div> : <div className="mt-actions">
        {!alterado && <button type="button" className="mt-text mt-access-reset" onClick={() => { setErro(""); setRedefinindo(true); }}>Redefinir senha</button>}
        <button type="button" onClick={onFechar} disabled={ocupado}>Cancelar</button>
        <button className="mt-primary" disabled={ocupado || !alterado}>{ocupado ? "Salvando acesso…" : "Salvar alterações"}</button>
      </div>}
    </form>
  </Dialogo>;
}

function NovaConta({ token, onFechar, onCriada }: { token: string; onFechar: () => void; onCriada: (conta: Usuario) => void }) {
  const [nome, setNome] = useState("");
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [perfil, setPerfil] = useState<PapelUsuario>("USUARIO");
  const [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const enviando = useRef(false);
  async function criar(evento: React.FormEvent) {
    evento.preventDefault(); if (enviando.current) return;
    enviando.current = true; setOcupado(true); setErro("");
    try { onCriada(await api.criarUsuario(token, { nome: nome.trim(), email: email.trim(), senhaTemporaria: senha, papel: perfil })); }
    catch (error) { setErro(error instanceof Error ? error.message : "Não foi possível criar a conta. Confira os dados e tente novamente."); }
    finally { enviando.current = false; setOcupado(false); }
  }
  return <Dialogo titulo="Nova conta" ocupado={ocupado} onFechar={onFechar}><form className="mt-access-form" onSubmit={criar}>
    <p>A pessoa usará o e-mail e a senha temporária para entrar.</p>
    <fieldset disabled={ocupado}><legend>Dados da conta</legend>
      <Identificacao nome={nome} email={email} onNome={setNome} onEmail={setEmail} />
      <SenhaTemporaria senha={senha} onChange={setSenha} />
      <PerfilAcesso perfil={perfil} onChange={setPerfil} />
    </fieldset>
    {erro && <p role="alert" className="mt-access-error">{erro}</p>}
    <div className="mt-actions"><button type="button" onClick={onFechar} disabled={ocupado}>Cancelar</button><button className="mt-primary" disabled={ocupado}>{ocupado ? "Criando conta…" : "Criar conta"}</button></div>
  </form></Dialogo>;
}
