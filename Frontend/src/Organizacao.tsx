import { InputNumerico } from "./CampoDecimal";
import { useEffect, useRef, useState, type ReactNode } from "react";
import { ErroTrabalho, trabalhoApi, type FazendaTrabalho, type Projeto, type TalhaoTrabalho } from "./trabalhoApi";
import { useComando } from "./useComando";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";

const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";
type Cadastro = { id: string; nome: string; arquivado: boolean; versao: number };
type TipoCadastro = "Projeto" | "Fazenda" | "Inventário";
const operacoesArquivamento = {
  Projeto: { salvar: trabalhoApi.arquivarProjeto, carregar: trabalhoApi.projeto },
  Fazenda: { salvar: trabalhoApi.arquivarFazenda, carregar: trabalhoApi.fazenda },
  Inventário: { salvar: trabalhoApi.arquivarInventario, carregar: trabalhoApi.inventario },
};

export function Dialogo({ titulo, ocupado, onFechar, children, retornarFoco }: { titulo: string; ocupado: boolean; onFechar: () => void; children: ReactNode; retornarFoco?: () => HTMLElement | null }) {
  const ref = useRef<HTMLDialogElement>(null);
  const retorno = useRef(retornarFoco);
  retorno.current = retornarFoco;
  useEffect(() => {
    const origem = document.activeElement;
    const dialogo = ref.current;
    dialogo?.showModal();
    return () => {
      dialogo?.close();
      queueMicrotask(() => {
        // O destino pode mudar quando a confirmação remove o próprio acionador.
        if (dialogo?.isConnected && dialogo.open) return;
        const destino = retorno.current ? retorno.current() : origem;
        if (destino instanceof HTMLElement && destino.isConnected) destino.focus();
      });
    };
  }, []);
  return <dialog ref={ref} className="mt-dialog" aria-label={titulo} onCancel={e => { e.preventDefault(); if (!ocupado) onFechar(); }}>
    <div className="mt-dialog-head"><h2>{titulo}</h2><button aria-label="Fechar" onClick={onFechar} disabled={ocupado}>×</button></div>
    {children}
  </dialog>;
}

export function Arquivamento({ token, tipo, item, antesDeAbrir, onSalvo }: {
  token: string; tipo: TipoCadastro; item: Cadastro; antesDeAbrir: () => Promise<boolean>; onSalvo: () => void;
}) {
  const [aberto, setAberto] = useState(false);
  return <>
    <button onClick={async () => { if (await antesDeAbrir()) setAberto(true); }}>{item.arquivado ? "Desarquivar" : "Arquivar"} {tipo}</button>
    {aberto && <ArquivoForm token={token} tipo={tipo} item={item} onFechar={() => setAberto(false)} onSalvo={() => { setAberto(false); onSalvo(); }} />}
  </>;
}

function ArquivoForm({ token, tipo, item, onFechar, onSalvo }: { token: string; tipo: TipoCadastro; item: Cadastro; onFechar: () => void; onSalvo: () => void }) {
  const [atual, setAtual] = useState(item), [nome, setNome] = useState(item.nome);
  const [conflito, setConflito] = useState(false);
  const [aviso, setAviso] = useState("");
  const [erro, setErro] = useState(""), [ocupado, setOcupado] = useState(false);
  const comando = useComando();
  async function salvar(e: React.FormEvent) {
    e.preventDefault(); if (conflito) return;
    setOcupado(true); setErro(""); setAviso("");
    try {
      await operacoesArquivamento[tipo].salvar(token, atual.id, comando({ arquivado: !atual.arquivado, novoNome: atual.arquivado ? nome : "", versaoEsperada: atual.versao }));
      onSalvo();
    } catch (error) { setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409); } finally { setOcupado(false); }
  }
  return <Dialogo titulo={`${atual.arquivado ? "Desarquivar" : "Arquivar"} ${tipo}`} ocupado={ocupado} onFechar={onFechar}>
    <p>{atual.nome}</p>
    <p>{atual.arquivado ? "Este cadastro voltará a ficar ativo. Os demais cadastros arquivados e as Revisões finalizadas continuarão somente para consulta." : "O cadastro e seu conteúdo ficarão disponíveis apenas para consulta. Você poderá desarquivá-lo depois."}</p>
    <form onSubmit={salvar}>
      {atual.arquivado && <label>Nome ao desarquivar<input value={nome} onChange={e => setNome(e.target.value)} required maxLength={160} disabled={ocupado} /></label>}
      {aviso && <p role="status">{aviso}</p>}
      {erro && <><p role="alert" className="mt-error">{erro}</p><button type="button" disabled={ocupado} onClick={async () => {
        setOcupado(true);
        try {
          const salvo = await operacoesArquivamento[tipo].carregar(token, atual.id);
          if (salvo.arquivado !== item.arquivado) { onSalvo(); return; }
          setAtual(salvo); setConflito(false); setErro("");
          setAviso("Cadastro recarregado. Confira o nome antes de confirmar.");
        }
        catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
      }}>{atual.arquivado ? "Recarregar cadastro mantendo o nome" : "Recarregar cadastro"}</button></>}
      <div className="mt-actions"><button type="button" disabled={ocupado} onClick={onFechar}>Cancelar</button><button className="mt-primary" disabled={ocupado || conflito}>{ocupado ? "Salvando…" : atual.arquivado ? "Confirmar restauração" : "Confirmar arquivamento"}</button></div>
    </form>
  </Dialogo>;
}

export function MovimentacaoFazenda({ token, fazenda, projetos, onSalvo }: { token: string; fazenda: FazendaTrabalho; projetos: Projeto[]; onSalvo: (item: FazendaTrabalho) => void }) {
  const [aberto, setAberto] = useState(false);
  return <><button onClick={() => setAberto(true)}>Mover Fazenda</button>{aberto && <MoverForm token={token} fazenda={fazenda} projetos={projetos} onFechar={() => setAberto(false)} onSalvo={item => { setAberto(false); onSalvo(item); }} />}</>;
}

function MoverForm({ token, fazenda, projetos, onFechar, onSalvo }: { token: string; fazenda: FazendaTrabalho; projetos: Projeto[]; onFechar: () => void; onSalvo: (item: FazendaTrabalho) => void }) {
  const [atual, setAtual] = useState(fazenda), [lista, setLista] = useState(projetos), [destino, setDestino] = useState("");
  const [conflito, setConflito] = useState(false);
  const [aviso, setAviso] = useState("");
  const [erro, setErro] = useState(""), [ocupado, setOcupado] = useState(false);
  const comando = useComando();
  const origem = lista.find(p => p.id === atual.projetoId);
  const opcoes = lista.filter(p => p.id !== atual.projetoId && p.responsavelId === origem?.responsavelId && !p.bloqueadoParaEdicao);
  async function salvar(e: React.FormEvent) {
    e.preventDefault(); if (conflito) return;
    const escolhido = opcoes.find(p => p.id === destino);
    if (!origem || !escolhido) { setErro("Selecione um Projeto disponível."); return; }
    setOcupado(true); setErro(""); setAviso("");
    try { onSalvo(await trabalhoApi.moverFazenda(token, atual.id, comando({ projetoDestinoId: escolhido.id, versaoEsperada: atual.versao, versaoProjetoOrigem: origem.versao, versaoProjetoDestino: escolhido.versao }))); }
    catch (error) { setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409); } finally { setOcupado(false); }
  }
  return <Dialogo titulo="Mover Fazenda" ocupado={ocupado} onFechar={onFechar}>
    <p>{atual.nome} · Projeto atual: {origem?.nome}</p><p>Os Talhões, Inventários e históricos acompanham a Fazenda. O responsável permanece o mesmo.</p>
    <form onSubmit={salvar}><label><span id="mt-destino-label">Projeto de destino</span><select aria-labelledby="mt-destino-label" value={destino} onChange={e => setDestino(e.target.value)} required disabled={ocupado}><option value="">Selecione o Projeto</option>{opcoes.map(p => <option key={p.id} value={p.id}>{p.nome}</option>)}</select></label>
      {!opcoes.length && <p>Em Meus projetos, crie ou desarquive outro Projeto para receber esta Fazenda.</p>}
      {aviso && <p role="status">{aviso}</p>}
      {erro && <><p role="alert" className="mt-error">{erro}</p><button type="button" disabled={ocupado} onClick={async () => {
        setOcupado(true);
        try {
          const [f, p] = await Promise.all([trabalhoApi.fazenda(token, atual.id), trabalhoApi.projetos(token)]);
          if (f.projetoId === destino) { onSalvo(f); return; }
          setAtual(f); setLista(p); setConflito(false); setErro("");
          if (!p.some(item => item.id === destino && !item.bloqueadoParaEdicao)) setDestino("");
          setAviso("Cadastros recarregados. Confira o Projeto de destino antes de confirmar.");
        }
        catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
      }}>Recarregar Fazenda e Projetos</button></>}
      <div className="mt-actions"><button type="button" disabled={ocupado} onClick={onFechar}>Cancelar</button><button className="mt-primary" disabled={ocupado || conflito || !opcoes.length}>{ocupado ? "Movendo…" : "Confirmar movimentação"}</button></div>
    </form>
  </Dialogo>;
}

export function TalhoesCadastro({ token, fazenda, somenteLeitura, onSalvo, onEditar }: { token: string; fazenda: FazendaTrabalho; somenteLeitura: boolean; onSalvo: () => void; onEditar: (id?: string) => void }) {
  const [acao, setAcao] = useState<{ talhao: TalhaoTrabalho; excluir: boolean } | null>(null);
  return <section className="mt-section"><div className="mt-section-head"><h2>Talhões <span>({fazenda.talhoes.length})</span></h2>{!somenteLeitura && <button onClick={() => onEditar()}>Adicionar Talhão</button>}</div>
    {!fazenda.talhoes.length ? <p>Esta Fazenda não tem Talhões cadastrados.</p> : <ul className="mt-plot-list mt-plot-management">{fazenda.talhoes.map(item => <li key={item.id}>
      <div><strong>{item.nome}</strong><span>{formatarDecimal(item.area)} ha</span></div>
      {!somenteLeitura && <div className="mt-actions"><button aria-label={`Editar Talhão ${item.nome}`} onClick={() => onEditar(item.id)}>Editar</button><button aria-label={`Excluir Talhão ${item.nome}`} onClick={() => setAcao({ talhao: item, excluir: true })}>Excluir</button></div>}
    </li>)}</ul>}
    {acao && <TalhaoForm token={token} fazenda={fazenda} talhao={acao.talhao} excluir={acao.excluir} onFechar={() => setAcao(null)} onSalvo={() => { setAcao(null); onSalvo(); }} />}
  </section>;
}

export function TalhaoForm({ token, fazenda, talhao, novo = false, excluir, onFechar, onSalvo }: { token: string; fazenda: FazendaTrabalho; talhao?: TalhaoTrabalho; novo?: boolean; excluir: boolean; onFechar: () => void; onSalvo: () => void }) {
  const [atual, setAtual] = useState(fazenda), [nome, setNome] = useState(talhao?.nome ?? ""), [area, setArea] = useState(talhao?.area ?? "");
  const [conflito, setConflito] = useState(false);
  const [aviso, setAviso] = useState("");
  const [erro, setErro] = useState(""), [ocupado, setOcupado] = useState(false);
  const comando = useComando();
  const selecionado = atual.talhoes.find(t => t.id === talhao?.id);
  async function salvar(e: React.FormEvent) {
    e.preventDefault(); if ((!novo && !selecionado) || conflito) return;
    setOcupado(true); setErro(""); setAviso("");
    try {
      const versoes = { versaoEsperada: selecionado?.versao ?? 0, versaoFazenda: atual.versao };
      if (novo) await trabalhoApi.criarTalhao(token, atual.id, comando({ nome, area, versaoEsperada: atual.versao }));
      else if (excluir && selecionado) await trabalhoApi.excluirTalhao(token, atual.id, selecionado.id, comando(versoes));
      else if (selecionado) await trabalhoApi.editarTalhao(token, atual.id, selecionado.id, comando({ ...versoes, nome, area }));
      onSalvo();
    } catch (error) { setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409); } finally { setOcupado(false); }
  }
  const conteudo = <>
    {excluir ? selecionado && <p>Excluir o Talhão “{selecionado.nome}”? Só é possível excluir Talhões que nunca foram usados em Inventários.</p>
      : <p>{novo ? "A soma das áreas dos Talhões não pode ultrapassar a área produtiva da Fazenda." : "As Revisões existentes mantêm o nome e a área que usaram para o Talhão."}</p>}
    <form onSubmit={salvar}>
      {!excluir && <fieldset disabled={ocupado} className="mt-plain-fields"><label>Nome do Talhão<input value={nome} onChange={e => setNome(e.target.value)} required maxLength={160} /></label><label>Área do Talhão (ha)<InputNumerico min="0.000001" step="0.000001" value={area} onChange={e => setArea(e.target.value)} required /></label></fieldset>}
      {!novo && !selecionado && <p role="alert">Este Talhão não está no cadastro atual. Volte à Fazenda e confira a lista.</p>}
      {aviso && <p role="status">{aviso}</p>}
      {erro && <><p role="alert" className="mt-error">{erro}</p><button type="button" disabled={ocupado} onClick={async () => {
        setOcupado(true);
        try {
          const salva = await trabalhoApi.fazenda(token, atual.id);
          const salvo = salva.talhoes.find(t => t.id === talhao?.id);
          setAtual(salva); setConflito(false); setErro("");
          if (novo) setAviso("Cadastro recarregado. Confira os campos antes de salvar.");
          else if (salvo) setAviso(`Cadastro recarregado. Dados atuais do Talhão “${salvo.nome}” · ${formatarDecimal(salvo.area)} ha.`);
        }
        catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
      }}>{excluir ? "Recarregar cadastro" : "Recarregar cadastro mantendo os campos"}</button></>}
      <div className="mt-actions"><button type="button" disabled={ocupado} onClick={onFechar}>{excluir ? "Cancelar" : "Voltar à Fazenda"}</button><button className="mt-primary" disabled={ocupado || conflito || (!novo && !selecionado)}>{ocupado ? "Salvando…" : excluir ? "Confirmar exclusão" : novo ? "Cadastrar Talhão" : "Salvar Talhão"}</button></div>
    </form>
  </>;
  return excluir ? <Dialogo titulo="Excluir Talhão" ocupado={ocupado} onFechar={onFechar}>{conteudo}</Dialogo> : <section className="mt-form-panel mt-plot-editor" aria-label={novo ? "Cadastro do Talhão" : "Edição do Talhão"}>{conteudo}</section>;
}
