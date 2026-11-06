import { useEffect, useRef, useState } from "react";
import { api } from "./api";
import { Dialogo } from "./Organizacao";
import type { PapelUsuario, StatusUsuario, Usuario } from "./types";
import "./contasAcesso.css";

const perfis: Record<PapelUsuario, string> = { USUARIO: "Assistente técnico", ADMINISTRADOR: "Administrador" };
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível carregar as contas. Tente novamente.";
const ordenar = (contas: Usuario[]) => [...contas].sort((a, b) => a.nome.localeCompare(b.nome, "pt-BR") || a.email.localeCompare(b.email));
const buscar = (texto: string) => texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("pt-BR").trim();

export function ContasAcesso({ token, usuarioId }: { token: string; usuarioId: string }) {
  const [contas, setContas] = useState<Usuario[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [tentativa, setTentativa] = useState(0);
  const [busca, setBusca] = useState("");
  const [perfil, setPerfil] = useState<PapelUsuario | "">("");
  const [situacao, setSituacao] = useState<StatusUsuario | "">("");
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
  const termo = buscar(busca);
  const visiveis = contas.filter(conta => (!perfil || conta.papel === perfil) && (!situacao || conta.status === situacao)
    && buscar(`${conta.nome} ${conta.email}`).includes(termo));
  const filtrosAtivos = Boolean(busca || perfil || situacao);
  function limpar() { setBusca(""); setPerfil(""); setSituacao(""); }
  function criada(conta: Usuario) {
    setContas(atuais => ordenar([...atuais.filter(item => item.id !== conta.id), conta]));
    limpar(); setCriando(false); setAviso(`Conta de ${conta.nome} criada. A senha temporária deve ser trocada no primeiro acesso.`);
  }
  function atualizada(conta: Usuario) {
    setContas(atuais => ordenar(atuais.map(item => item.id === conta.id ? conta : item)));
    setEditando(null); setAviso(`Acesso de ${conta.nome} atualizado. Perfil: ${perfis[conta.papel]}. Conta ${conta.status === "ATIVO" ? "ativa" : "inativa"}.`);
  }
  return <section className="mt-access" aria-label="Contas cadastradas">
    <div className="mt-access-heading"><div><h2>Contas cadastradas</h2></div>
      <button className="mt-primary" onClick={() => { setAviso(""); setCriando(true); }}>Nova conta</button></div>
    {aviso && <p role="status" className="mt-access-success">{aviso}</p>}
    <div className="mt-access-toolbar">
      <label className="mt-access-search">Buscar contas<input ref={campoBusca} type="search" placeholder="Nome ou e-mail" value={busca} onChange={e => setBusca(e.target.value)} /></label>
      <div className={`mt-access-filters${filtrosAbertos ? " is-open" : ""}`}><button className="mt-access-filter-toggle" aria-expanded={filtrosAbertos} aria-controls="mt-access-filter-fields" onClick={() => setFiltrosAbertos(v => !v)}>Filtros{(perfil || situacao) ? " aplicados" : ""}</button><div id="mt-access-filter-fields">
        <label>Perfil<select aria-label="Perfil" value={perfil} onChange={e => setPerfil(e.target.value as PapelUsuario | "")}><option value="">Todos os perfis</option><option value="USUARIO">Assistente técnico</option><option value="ADMINISTRADOR">Administrador</option></select></label>
        <label>Situação<select aria-label="Situação" value={situacao} onChange={e => setSituacao(e.target.value as StatusUsuario | "")}><option value="">Todas as situações</option><option value="ATIVO">Ativa</option><option value="INATIVO">Inativa</option></select></label>
      </div></div>
    </div>
    <div className="mt-access-results"><p role="status">{carregando ? "Carregando contas…" : erro ? "Consulta de contas indisponível." : filtrosAtivos ? `${visiveis.length} de ${contas.length} contas` : `${contas.length} ${contas.length === 1 ? "conta cadastrada" : "contas cadastradas"}`}</p>
      {filtrosAtivos && <button className="mt-text" onClick={limpar}>Limpar filtros</button>}</div>
    {erro ? <div role="alert" className="mt-access-error"><p>{erro}</p><button onClick={() => setTentativa(v => v + 1)}>Tentar novamente</button></div>
      : <div className="mt-access-table-wrap" aria-busy={carregando}><table className="mt-access-table"><caption>Contas de acesso ao Agricycle</caption><thead><tr><th scope="col">Conta</th><th scope="col">Perfil</th><th scope="col">Situação</th><th scope="col">Primeiro acesso</th><th scope="col">Ações</th></tr></thead>
        <tbody>{visiveis.map(conta => <tr key={conta.id} data-conta-id={conta.id}><th scope="row"><strong>{conta.nome}</strong><span>{conta.email}</span></th><td data-label="Perfil">{perfis[conta.papel]}</td>
          <td data-label="Situação"><span className={`mt-access-status${conta.status === "INATIVO" ? " mt-access-inactive" : ""}`}>{conta.status === "ATIVO" ? "Ativa" : "Inativa"}</span></td>
          <td data-label="Primeiro acesso">{conta.senhaTemporaria ? "Troca de senha pendente" : "Senha definida"}</td>
          <td className="mt-access-row-actions"><button aria-label={`Editar acesso de ${conta.nome}`} onClick={() => { setAviso(""); setEditando(conta); }}>Editar</button></td></tr>)}</tbody></table>
        {!carregando && !visiveis.length && <div className="mt-access-empty"><h3>{contas.length ? "Nenhuma conta encontrada" : "Nenhuma conta cadastrada"}</h3><p>{contas.length ? "Confira o nome, o e-mail ou os filtros selecionados." : "Crie a primeira conta para liberar o acesso ao sistema."}</p>{filtrosAtivos && <button onClick={limpar}>Limpar busca e filtros</button>}</div>}
      </div>}
    <p className="mt-access-scope">O Administrador gerencia contas e supervisiona os dados. Cada Assistente técnico mantém a responsabilidade por seus Projetos.</p>
    {criando && <NovaConta token={token} onFechar={() => setCriando(false)} onCriada={criada} />}
    {editando && <EditarAcesso token={token} conta={editando} propria={editando.id === usuarioId} onFechar={() => setEditando(null)} onSalva={atualizada}
      retornarFoco={() => document.querySelector<HTMLButtonElement>(`[data-conta-id="${editando.id}"] button`) || campoBusca.current} />}
  </section>;
}

function EditarAcesso({ token, conta, propria, onFechar, onSalva, retornarFoco }: {
  token: string; conta: Usuario; propria: boolean; onFechar: () => void; onSalva: (conta: Usuario) => void; retornarFoco: () => HTMLElement | null;
}) {
  const [perfil, setPerfil] = useState<PapelUsuario>(conta.papel);
  const [situacao, setSituacao] = useState<StatusUsuario>(conta.status);
  const [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const enviando = useRef(false);
  const perfilInicial = useRef<HTMLSelectElement>(null);
  useEffect(() => { if (!propria) perfilInicial.current?.focus(); }, [propria]);
  const alterado = perfil !== conta.papel || situacao !== conta.status;
  async function salvar(evento: React.FormEvent) {
    evento.preventDefault(); if (propria || !alterado || enviando.current) return;
    enviando.current = true; setOcupado(true); setErro("");
    try { onSalva(await api.atualizarUsuario(token, conta.id, { papel: perfil, status: situacao })); }
    catch (error) { setErro(error instanceof Error ? error.message : "Não foi possível atualizar o acesso. Mantenha esta tela aberta e tente novamente."); }
    finally { enviando.current = false; setOcupado(false); }
  }
  return <Dialogo titulo="Editar acesso" ocupado={ocupado} onFechar={onFechar} retornarFoco={retornarFoco}><form className="mt-access-form" onSubmit={salvar}>
    <div className="mt-access-edit-identity"><strong>{conta.nome}</strong><span>{conta.email}</span></div>
    {propria && <p className="mt-access-edit-notice">Esta é sua própria conta. Para alterar seu perfil ou desativar seu acesso, entre com outra conta de Administrador. Assim você mantém um acesso administrativo disponível.</p>}
    <fieldset disabled={ocupado || propria}><legend>Permissões da conta</legend>
      <label>Perfil de acesso<select ref={perfilInicial} aria-label="Perfil de acesso" value={perfil} onChange={e => setPerfil(e.target.value as PapelUsuario)}><option value="USUARIO">Assistente técnico</option><option value="ADMINISTRADOR">Administrador</option></select></label>
      <p className="mt-access-role-help">{perfil === "USUARIO" ? "Cadastra Fazendas, preenche Inventários e cuida dos próprios Projetos." : "Gerencia contas e consulta todos os Projetos em somente leitura."}</p>
      <label>Situação da conta<select aria-label="Situação da conta" value={situacao} onChange={e => setSituacao(e.target.value as StatusUsuario)}><option value="ATIVO">Ativa</option><option value="INATIVO">Inativa</option></select></label>
      <p className="mt-access-role-help">{situacao === "INATIVO" ? "A conta fica sem acesso ao sistema. Seus Projetos e históricos permanecem preservados, sem transferência de responsabilidade." : "A conta pode entrar no sistema com as permissões do perfil escolhido. A ativação mantém a senha cadastrada."}</p>
    </fieldset>
    {erro && <p role="alert" className="mt-access-error">{erro}</p>}
    <div className="mt-actions"><button type="button" onClick={onFechar} disabled={ocupado}>{propria ? "Voltar às contas" : "Cancelar"}</button>{!propria && <button className="mt-primary" disabled={ocupado || !alterado}>{ocupado ? "Salvando acesso…" : "Salvar alterações"}</button>}</div>
  </form></Dialogo>;
}

function NovaConta({ token, onFechar, onCriada }: { token: string; onFechar: () => void; onCriada: (conta: Usuario) => void }) {
  const [nome, setNome] = useState("");
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [perfil, setPerfil] = useState<PapelUsuario>("USUARIO");
  const [mostrarSenha, setMostrarSenha] = useState(false);
  const [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const enviando = useRef(false);
  const nomeInicial = useRef<HTMLInputElement>(null);
  useEffect(() => { nomeInicial.current?.focus(); }, []);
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
      <label>Nome completo<input ref={nomeInicial} required maxLength={160} autoComplete="name" value={nome} onChange={e => setNome(e.target.value)} /></label>
      <label>E-mail<input type="email" required maxLength={254} autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} /></label>
      <div className="mt-access-password"><label htmlFor="nova-conta-senha">Senha temporária</label><div><input id="nova-conta-senha" type={mostrarSenha ? "text" : "password"} required minLength={8} autoComplete="new-password" aria-describedby="nova-conta-senha-ajuda" value={senha} onChange={e => setSenha(e.target.value)} />
        <button type="button" aria-pressed={mostrarSenha} onClick={() => setMostrarSenha(v => !v)}>{mostrarSenha ? "Ocultar" : "Mostrar"} senha</button></div><p id="nova-conta-senha-ajuda">Pelo menos 8 caracteres. A troca será obrigatória no primeiro acesso.</p></div>
      <label>Perfil de acesso<select aria-label="Perfil de acesso" value={perfil} onChange={e => setPerfil(e.target.value as PapelUsuario)}><option value="USUARIO">Assistente técnico</option><option value="ADMINISTRADOR">Administrador</option></select></label>
      <p className="mt-access-role-help">{perfil === "USUARIO" ? "Cadastra Fazendas, preenche Inventários e cuida dos próprios Projetos." : "Gerencia contas e consulta todos os Projetos em somente leitura."}</p>
    </fieldset>
    {erro && <p role="alert" className="mt-access-error">{erro}</p>}
    <div className="mt-actions"><button type="button" onClick={onFechar} disabled={ocupado}>Cancelar</button><button className="mt-primary" disabled={ocupado}>{ocupado ? "Criando conta…" : "Criar conta"}</button></div>
  </form></Dialogo>;
}
